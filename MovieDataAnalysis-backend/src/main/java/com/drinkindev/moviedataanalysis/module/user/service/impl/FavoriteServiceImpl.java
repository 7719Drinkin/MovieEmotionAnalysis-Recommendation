package com.drinkindev.moviedataanalysis.module.user.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.auth.support.CurrentUserContext;
import com.drinkindev.moviedataanalysis.module.user.dto.FavoriteCreateRequest;
import com.drinkindev.moviedataanalysis.module.user.dto.FavoriteDeleteRequest;
import com.drinkindev.moviedataanalysis.module.user.entity.FavoriteItemProjection;
import com.drinkindev.moviedataanalysis.module.user.mapper.FavoriteMapper;
import com.drinkindev.moviedataanalysis.module.user.service.FavoriteService;
import com.drinkindev.moviedataanalysis.module.user.vo.FavoriteItemVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {

    private static final String TARGET_MOVIE = "MOVIE";
    private static final Set<String> SUPPORTED_TARGET_TYPES = Set.of(TARGET_MOVIE);
    private static final int FAVORITE_GENRE_LIMIT = 5;
    private static final String BEHAVIOR_FAVORITE_MOVIE = "FAVORITE_MOVIE";
    private static final String BEHAVIOR_UNFAVORITE_MOVIE = "UNFAVORITE_MOVIE";

    private final FavoriteMapper favoriteMapper;
    private final CurrentUserContext currentUserContext;
    private final IdGenerator idGenerator;
    private final ObjectMapper objectMapper;
    private final CacheClient cacheClient;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FavoriteItemVO> pageMyFavorites(String targetType, Long pageNo, Long pageSize) {
        long userId = currentUserContext.requireCurrentUserId();
        String normalizedTargetType = normalizeOptionalTargetType(targetType);
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        long total = favoriteMapper.countFavorites(userId, normalizedTargetType);
        List<FavoriteItemVO> records = favoriteMapper
                .selectFavorites(userId, normalizedTargetType, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional
    public void addFavorite(FavoriteCreateRequest request) {
        long userId = currentUserContext.requireCurrentUserId();
        String targetType = normalizeRequiredTargetType(request.targetType());
        Long targetId = normalizeTargetId(request.targetId());
        requireTargetExists(targetType, targetId);
        boolean existed = favoriteMapper.countUserFavorite(userId, targetType, targetId) > 0;
        if (!existed) {
            favoriteMapper.insertFavorite(idGenerator.nextId(), userId, targetType, targetId);
            insertBehaviorLog(userId, BEHAVIOR_FAVORITE_MOVIE, targetType, targetId);
            refreshFavoriteGenres(userId);
            evictCaches(userId, targetType, targetId);
        }
    }

    @Override
    @Transactional
    public void deleteFavorite(FavoriteDeleteRequest request) {
        long userId = currentUserContext.requireCurrentUserId();
        String targetType = normalizeRequiredTargetType(request.targetType());
        Long targetId = normalizeTargetId(request.targetId());
        int deleted = favoriteMapper.deleteFavorite(userId, targetType, targetId);
        if (deleted > 0) {
            insertBehaviorLog(userId, BEHAVIOR_UNFAVORITE_MOVIE, targetType, targetId);
            refreshFavoriteGenres(userId);
            evictCaches(userId, targetType, targetId);
        }
    }

    private FavoriteItemVO toVO(FavoriteItemProjection projection) {
        return FavoriteItemVO.builder()
                .favoriteId(projection.getFavoriteId())
                .targetType(projection.getTargetType())
                .targetId(projection.getTargetId())
                .title(projection.getTitle())
                .coverUrl(projection.getCoverUrl())
                .createdAt(projection.getCreatedAt())
                .build();
    }

    private String normalizeOptionalTargetType(String targetType) {
        if (targetType == null || targetType.isBlank()) {
            return null;
        }
        return normalizeRequiredTargetType(targetType);
    }

    private String normalizeRequiredTargetType(String targetType) {
        if (targetType == null || targetType.isBlank()) {
            throw new BusinessException(ErrorCode.COMMON_001, "targetType 不能为空");
        }
        String normalized = targetType.trim().toUpperCase();
        if (!SUPPORTED_TARGET_TYPES.contains(normalized)) {
            throw new BusinessException(ErrorCode.COMMON_001, "当前版本暂仅支持收藏电影");
        }
        return normalized;
    }

    private Long normalizeTargetId(Long targetId) {
        if (targetId == null || targetId <= 0) {
            throw new BusinessException(ErrorCode.COMMON_001, "targetId 不合法");
        }
        return targetId;
    }

    private void requireTargetExists(String targetType, Long targetId) {
        if (TARGET_MOVIE.equals(targetType) && favoriteMapper.countOnlineMovie(targetId) == 0) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }
    }

    private void refreshFavoriteGenres(long userId) {
        try {
            favoriteMapper.updateFavoriteGenres(
                    userId,
                    objectMapper.writeValueAsString(favoriteMapper.selectTopMovieGenreIds(userId, FAVORITE_GENRE_LIMIT)));
        } catch (JsonProcessingException exception) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "用户偏好快照序列化失败");
        }
    }

    private void insertBehaviorLog(Long userId, String behaviorType, String targetType, Long targetId) {
        favoriteMapper.insertBehaviorLog(
                idGenerator.nextId(),
                userId,
                behaviorType,
                targetType,
                targetId,
                TraceIdContext.getTraceId(),
                "{\"source\":\"favorite\"}");
    }

    private void evictCaches(Long userId, String targetType, Long targetId) {
        cacheClient.delete(RedisKeys.recommendationForUser(userId));
        cacheClient.deleteAll(cacheClient.keys(RedisKeys.recommendationForUser(userId) + ":*"));
        if (TARGET_MOVIE.equals(targetType)) {
            cacheClient.delete(RedisKeys.movieDetail(targetId));
            cacheClient.deleteAll(cacheClient.keys("movie:search:*"));
            cacheClient.deleteAll(cacheClient.keys("movie:rank:*"));
            cacheClient.deleteAll(cacheClient.keys("rec:hot:*"));
        }
    }
}

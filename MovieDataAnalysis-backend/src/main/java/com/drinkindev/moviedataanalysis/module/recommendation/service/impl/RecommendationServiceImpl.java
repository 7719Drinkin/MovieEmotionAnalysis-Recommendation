package com.drinkindev.moviedataanalysis.module.recommendation.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.CacheTtlConstants;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.auth.service.CurrentUserService;
import com.drinkindev.moviedataanalysis.module.recommendation.dto.RecommendationFeedbackRequest;
import com.drinkindev.moviedataanalysis.module.recommendation.entity.RecommendationCandidateProjection;
import com.drinkindev.moviedataanalysis.module.recommendation.mapper.RecommendationMapper;
import com.drinkindev.moviedataanalysis.module.recommendation.service.RecommendationService;
import com.drinkindev.moviedataanalysis.module.recommendation.vo.PlaylistCardVO;
import com.drinkindev.moviedataanalysis.module.recommendation.vo.RecommendationItemVO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecommendationServiceImpl implements RecommendationService {

    private static final String DEFAULT_SCENE = "HOME";
    private static final int DEFAULT_LIMIT = 8;
    private static final int MAX_LIMIT = 30;
    private static final String TARGET_MOVIE = "MOVIE";
    private static final String TARGET_RECOMMENDATION = "RECOMMENDATION";
    private static final String BEHAVIOR_RECOMMENDATION_FEEDBACK = "RECOMMENDATION_FEEDBACK";
    private static final int USER_FILTER_BUFFER = 12;
    private static final Set<String> HOT_SCENES = Set.of("HOME", "POPULAR", "HIGH_SCORE", "LATEST");
    private static final Set<String> FEEDBACK_TYPES = Set.of(
            "CLICK",
            "EXPOSURE",
            "NOT_INTERESTED",
            "ALREADY_WATCHED",
            "FAVORITE",
            "DETAIL_VIEW");
    private static final Set<String> CACHE_EVICT_FEEDBACK_TYPES = Set.of(
            "NOT_INTERESTED",
            "ALREADY_WATCHED",
            "FAVORITE");

    private final RecommendationMapper recommendationMapper;
    private final CurrentUserService currentUserService;
    private final IdGenerator idGenerator;
    private final CacheClient cacheClient;

    @Override
    @Transactional(readOnly = true)
    public List<RecommendationItemVO> listHotRecommendations(String scene, Integer limit) {
        String normalizedScene = normalizeScene(scene);
        int normalizedLimit = normalizeLimit(limit);
        Set<Long> excludedMovieIds = activeNegativeFeedbackMovieIds(currentUserService.currentUserIdOrNull());
        int candidateLimit = candidateLimit(normalizedLimit, excludedMovieIds);
        String cacheKey = hotRecommendationKey(normalizedScene, candidateLimit);
        List<RecommendationItemVO> cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return filterAndLimit(cached, excludedMovieIds, normalizedLimit);
        }

        List<RecommendationItemVO> recommendations = recommendationMapper
                .selectHotCandidates(normalizedScene, candidateLimit)
                .stream()
                .map(candidate -> toVO(candidate, hotReason(normalizedScene, candidate)))
                .toList();
        cacheClient.put(cacheKey, recommendations, CacheTtlConstants.RECOMMENDATION);
        return filterAndLimit(recommendations, excludedMovieIds, normalizedLimit);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecommendationItemVO> listPersonalizedRecommendations(Integer limit) {
        long userId = currentUserService.requireCurrentUserId();
        int normalizedLimit = normalizeLimit(limit);
        Set<Long> excludedMovieIds = activeNegativeFeedbackMovieIds(userId);
        String cacheKey = userRecommendationKey(userId, normalizedLimit);
        List<RecommendationItemVO> cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return filterAndLimit(cached, excludedMovieIds, normalizedLimit);
        }

        int candidateLimit = candidateLimit(normalizedLimit, excludedMovieIds);
        List<RecommendationItemVO> recommendations = recommendationMapper
                .selectPersonalizedCandidates(userId, candidateLimit)
                .stream()
                .map(candidate -> toVO(candidate, personalizedReason(candidate)))
                .toList();
        if (recommendations.isEmpty()) {
            recommendations = recommendationMapper
                    .selectHotCandidates(DEFAULT_SCENE, candidateLimit)
                    .stream()
                    .map(candidate -> toVO(candidate, "行为数据不足，先按全站热门电影推荐"))
                    .toList();
        }
        recommendations = filterAndLimit(recommendations, excludedMovieIds, normalizedLimit);
        cacheClient.put(cacheKey, recommendations, CacheTtlConstants.RECOMMENDATION);
        return recommendations;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecommendationItemVO> listSimilarMovies(Long movieId, Integer limit) {
        Long normalizedMovieId = normalizeMovieId(movieId);
        requireOnlineMovie(normalizedMovieId);
        int normalizedLimit = normalizeLimit(limit);
        Set<Long> excludedMovieIds = activeNegativeFeedbackMovieIds(currentUserService.currentUserIdOrNull());
        int candidateLimit = candidateLimit(normalizedLimit, excludedMovieIds);
        String cacheKey = similarRecommendationKey(normalizedMovieId, candidateLimit);
        List<RecommendationItemVO> cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return filterAndLimit(cached, excludedMovieIds, normalizedLimit);
        }

        List<RecommendationItemVO> recommendations = recommendationMapper
                .selectSimilarCandidates(normalizedMovieId, candidateLimit)
                .stream()
                .map(candidate -> toVO(candidate, similarReason(candidate)))
                .toList();
        cacheClient.put(cacheKey, recommendations, CacheTtlConstants.RECOMMENDATION);
        return filterAndLimit(recommendations, excludedMovieIds, normalizedLimit);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlaylistCardVO> listFeaturedPlaylists(String scene, Integer limit) {
        return Collections.emptyList();
    }

    private Set<Long> activeNegativeFeedbackMovieIds(Long userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        List<Long> movieIds = recommendationMapper.selectActiveNegativeFeedbackMovieIds(userId);
        if (movieIds.isEmpty()) {
            return Collections.emptySet();
        }
        return new HashSet<>(movieIds);
    }

    private int candidateLimit(int normalizedLimit, Set<Long> excludedMovieIds) {
        if (excludedMovieIds.isEmpty() || normalizedLimit >= MAX_LIMIT) {
            return normalizedLimit;
        }
        return Math.min(MAX_LIMIT, normalizedLimit + USER_FILTER_BUFFER);
    }

    private List<RecommendationItemVO> filterAndLimit(
            List<RecommendationItemVO> recommendations,
            Set<Long> excludedMovieIds,
            int limit) {
        return recommendations.stream()
                .filter(item -> !excludedMovieIds.contains(item.getMovieId()))
                .limit(limit)
                .toList();
    }

    @Override
    @Transactional
    public void submitFeedback(RecommendationFeedbackRequest request) {
        long userId = currentUserService.requireCurrentUserId();
        String feedbackType = normalizeFeedbackType(request == null ? null : request.feedbackType());
        Long targetMovieId = request == null ? null : request.targetMovieId();
        Long recommendationId = request == null ? null : request.recommendationId();
        if (targetMovieId != null) {
            targetMovieId = normalizeMovieId(targetMovieId);
            requireOnlineMovie(targetMovieId);
        }
        if (recommendationId == null && targetMovieId == null) {
            throw new BusinessException(ErrorCode.COMMON_001, "recommendationId 与 targetMovieId 至少提供一个");
        }

        recommendationMapper.insertBehaviorLog(
                idGenerator.nextId(),
                userId,
                BEHAVIOR_RECOMMENDATION_FEEDBACK,
                targetMovieId == null ? TARGET_RECOMMENDATION : TARGET_MOVIE,
                targetMovieId == null ? recommendationId : targetMovieId,
                TraceIdContext.getTraceId(),
                feedbackExtraJson(recommendationId, feedbackType));
        if (CACHE_EVICT_FEEDBACK_TYPES.contains(feedbackType)) {
            cacheClient.delete(RedisKeys.recommendationForUser(userId));
            cacheClient.deleteAll(cacheClient.keys(RedisKeys.recommendationForUser(userId) + ":*"));
        }
    }

    private RecommendationItemVO toVO(RecommendationCandidateProjection candidate, String reason) {
        return RecommendationItemVO.builder()
                .movieId(candidate.getMovieId())
                .title(candidate.getTitle())
                .posterUrl(candidate.getPosterUrl())
                .releaseYear(candidate.getReleaseYear())
                .score(scaleScore(candidate.getRecommendationScore()))
                .avgScore(scaleScore(candidate.getAvgScore()))
                .genreNames(splitNames(candidate.getGenreNames()))
                .summary(candidate.getSummary())
                .reason(reason)
                .build();
    }

    private String hotReason(String scene, RecommendationCandidateProjection candidate) {
        return switch (scene) {
            case "HIGH_SCORE" -> "综合评分较高，已有 " + nullToZero(candidate.getScoreCount()) + " 次评分";
            case "LATEST" -> "近期入库或上映较新的电影";
            default -> "由评分、评分人数、收藏数和评论热度综合推荐";
        };
    }

    private String personalizedReason(RecommendationCandidateProjection candidate) {
        if (candidate.getPreferenceScore() == null || candidate.getPreferenceScore().compareTo(BigDecimal.ZERO) <= 0) {
            return "结合全站热度推荐";
        }
        return "匹配你的收藏、评分和评论形成的类型偏好";
    }

    private String similarReason(RecommendationCandidateProjection candidate) {
        return "共享 "
                + nullToZero(candidate.getGenreOverlap())
                + " 个类型、"
                + nullToZero(candidate.getTagOverlap())
                + " 个标签、"
                + nullToZero(candidate.getPersonOverlap())
                + " 位演职员";
    }

    private void requireOnlineMovie(Long movieId) {
        if (movieId == null || recommendationMapper.countOnlineMovie(movieId) == 0) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }
    }

    private Long normalizeMovieId(Long movieId) {
        if (movieId == null || movieId <= 0) {
            throw new BusinessException(ErrorCode.COMMON_001, "movieId 不合法");
        }
        return movieId;
    }

    private String normalizeScene(String scene) {
        if (scene == null || scene.isBlank()) {
            return DEFAULT_SCENE;
        }
        String normalized = scene.trim().toUpperCase();
        return HOT_SCENES.contains(normalized) ? normalized : DEFAULT_SCENE;
    }

    private String normalizeFeedbackType(String feedbackType) {
        if (feedbackType == null || feedbackType.isBlank()) {
            throw new BusinessException(ErrorCode.COMMON_001, "feedbackType 不能为空");
        }
        String normalized = feedbackType.trim().toUpperCase();
        if (!FEEDBACK_TYPES.contains(normalized)) {
            throw new BusinessException(ErrorCode.COMMON_001, "feedbackType 不合法");
        }
        return normalized;
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null || limit < 1) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }

    private String hotRecommendationKey(String scene, int limit) {
        return RedisKeys.hotRecommendation(scene) + ":" + limit;
    }

    private String userRecommendationKey(Long userId, int limit) {
        return RedisKeys.recommendationForUser(userId) + ":" + limit;
    }

    private String similarRecommendationKey(Long movieId, int limit) {
        return RedisKeys.similarMovies(movieId) + ":" + limit;
    }

    private String feedbackExtraJson(Long recommendationId, String feedbackType) {
        return "{\"recommendationId\":"
                + (recommendationId == null ? "null" : recommendationId)
                + ",\"feedbackType\":\""
                + feedbackType
                + "\"}";
    }

    private BigDecimal scaleScore(BigDecimal score) {
        return score == null ? BigDecimal.ZERO : score.setScale(2, RoundingMode.HALF_UP);
    }

    private long nullToZero(Long value) {
        return value == null ? 0L : value;
    }

    private List<String> splitNames(String names) {
        if (names == null || names.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(names.split(","))
                .map(String::trim)
                .filter(name -> !name.isBlank())
                .distinct()
                .toList();
    }
}

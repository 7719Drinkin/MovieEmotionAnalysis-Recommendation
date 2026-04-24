package com.drinkindev.moviedataanalysis.module.admin.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.admin.dto.GenreUpsertRequest;
import com.drinkindev.moviedataanalysis.module.admin.mapper.GenreAdminMapper;
import com.drinkindev.moviedataanalysis.module.admin.service.GenreAdminService;
import com.drinkindev.moviedataanalysis.module.auth.support.AuthenticatedUser;
import com.drinkindev.moviedataanalysis.module.auth.support.CurrentUserContext;
import com.drinkindev.moviedataanalysis.module.movie.entity.GenreEntity;
import com.drinkindev.moviedataanalysis.module.movie.service.GenreService;
import com.drinkindev.moviedataanalysis.module.movie.vo.GenreVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GenreAdminServiceImpl implements GenreAdminService {

    private static final String TARGET_GENRE = "GENRE";
    private static final String ROLE_ADMIN = "ADMIN";

    private final GenreAdminMapper genreAdminMapper;
    private final CurrentUserContext currentUserContext;
    private final IdGenerator idGenerator;
    private final ObjectMapper objectMapper;
    private final GenreService genreService;
    private final CacheClient cacheClient;

    @Override
    @Transactional(readOnly = true)
    public List<GenreVO> listGenres() {
        return genreAdminMapper.selectGenres().stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    @Transactional
    public IdVO createGenre(GenreUpsertRequest request) {
        AuthenticatedUser operator = requireOperator();
        String name = normalizeRequiredName(request.name());
        Long parentId = normalizeParentId(request.parentId());
        int sortNo = normalizeSortNo(request.sortNo());

        if (parentId != null) {
            ensureGenreExists(parentId);
        }
        if (genreAdminMapper.countByName(name, null) > 0) {
            throw new BusinessException(ErrorCode.COMMON_001, "类型名称已存在");
        }

        long genreId = idGenerator.nextId();
        int inserted = genreAdminMapper.insertGenre(genreId, name, parentId, sortNo);
        if (inserted == 0) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "新增类型失败");
        }

        refreshGenreCache();
        evictGenreRelatedCaches();
        insertAuditLog(operator, "CREATE_GENRE", genreId, Map.of(), genreSnapshot(genreId, name, parentId, sortNo));
        return new IdVO(genreId);
    }

    @Override
    @Transactional
    public void updateGenre(Long genreId, GenreUpsertRequest request) {
        Long normalizedGenreId = normalizeRequiredId(genreId, "genreId");
        AuthenticatedUser operator = requireOperator();
        GenreEntity before = ensureGenreExists(normalizedGenreId);

        String name = normalizeRequiredName(request.name());
        Long parentId = normalizeParentId(request.parentId());
        int sortNo = normalizeSortNo(request.sortNo());
        if (parentId != null) {
            if (normalizedGenreId.equals(parentId)) {
                throw new BusinessException(ErrorCode.COMMON_001, "parentId 不能等于当前类型");
            }
            ensureGenreExists(parentId);
        }
        if (genreAdminMapper.countByName(name, normalizedGenreId) > 0) {
            throw new BusinessException(ErrorCode.COMMON_001, "类型名称已存在");
        }

        int updated = genreAdminMapper.updateGenre(normalizedGenreId, name, parentId, sortNo);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.GENRE_001);
        }

        refreshGenreCache();
        evictGenreRelatedCaches();
        insertAuditLog(
                operator,
                "UPDATE_GENRE",
                normalizedGenreId,
                genreSnapshot(before),
                genreSnapshot(normalizedGenreId, name, parentId, sortNo));
    }

    @Override
    @Transactional
    public void deleteGenre(Long genreId) {
        Long normalizedGenreId = normalizeRequiredId(genreId, "genreId");
        AuthenticatedUser operator = requireOperator();
        GenreEntity before = ensureGenreExists(normalizedGenreId);
        if (genreAdminMapper.countByMovieRelation(normalizedGenreId) > 0) {
            throw new BusinessException(ErrorCode.COMMON_001, "当前类型已被电影引用，不能删除");
        }
        int deleted = genreAdminMapper.deleteGenre(normalizedGenreId);
        if (deleted == 0) {
            throw new BusinessException(ErrorCode.GENRE_001);
        }

        refreshGenreCache();
        evictGenreRelatedCaches();
        insertAuditLog(operator, "DELETE_GENRE", normalizedGenreId, genreSnapshot(before), Map.of("deleted", true));
    }

    @Override
    @Transactional(readOnly = true)
    public void refreshGenreCache() {
        genreService.refreshGenreCache();
    }

    private GenreVO toVO(GenreEntity entity) {
        return GenreVO.builder()
                .genreId(entity.getId())
                .name(entity.getName())
                .parentId(entity.getParentId())
                .sortNo(entity.getSortNo())
                .build();
    }

    private AuthenticatedUser requireOperator() {
        return currentUserContext.currentUser()
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_001));
    }

    private GenreEntity ensureGenreExists(Long genreId) {
        GenreEntity genre = genreAdminMapper.selectById(genreId);
        if (genre == null) {
            throw new BusinessException(ErrorCode.GENRE_001);
        }
        return genre;
    }

    private void evictGenreRelatedCaches() {
        cacheClient.delete(RedisKeys.dictGenre());
        deleteByPattern("movie:detail:*");
        deleteByPattern("movie:search:*");
        deleteByPattern("movie:rank:*");
        deleteByPattern("analytics:genre-distribution:*");
        deleteByPattern("analytics:release-trend:*");
        deleteByPattern("rec:hot:*");
        deleteByPattern("rec:similar:*");
        deleteByPattern("rec:user:*");
    }

    private void deleteByPattern(String pattern) {
        cacheClient.deleteAll(cacheClient.keys(pattern));
    }

    private void insertAuditLog(
            AuthenticatedUser operator,
            String actionType,
            Long targetId,
            Map<String, ?> before,
            Map<String, ?> after) {
        genreAdminMapper.insertAuditLog(
                idGenerator.nextId(),
                operator.userId(),
                operator.roleCode() == null ? ROLE_ADMIN : operator.roleCode(),
                actionType,
                TARGET_GENRE,
                targetId,
                toJson(before),
                toJson(after),
                TraceIdContext.getTraceId());
    }

    private String normalizeRequiredName(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(ErrorCode.COMMON_001, "name 不能为空");
        }
        return name.trim();
    }

    private Long normalizeParentId(Long parentId) {
        if (parentId == null) {
            return null;
        }
        return normalizeRequiredId(parentId, "parentId");
    }

    private int normalizeSortNo(Integer sortNo) {
        if (sortNo == null) {
            return 0;
        }
        if (sortNo < 0) {
            throw new BusinessException(ErrorCode.COMMON_001, "sortNo 不合法");
        }
        return sortNo;
    }

    private Long normalizeRequiredId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.COMMON_001, fieldName + " invalid");
        }
        return id;
    }

    private Map<String, Object> genreSnapshot(GenreEntity genre) {
        return genreSnapshot(genre.getId(), genre.getName(), genre.getParentId(), genre.getSortNo());
    }

    private Map<String, Object> genreSnapshot(Long genreId, String name, Long parentId, Integer sortNo) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("genreId", genreId);
        snapshot.put("name", name);
        snapshot.put("parentId", parentId);
        snapshot.put("sortNo", sortNo == null ? 0 : sortNo);
        return snapshot;
    }

    private String toJson(Map<String, ?> value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "审计日志序列化失败");
        }
    }
}


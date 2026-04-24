package com.drinkindev.moviedataanalysis.module.admin.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.admin.dto.TagUpsertRequest;
import com.drinkindev.moviedataanalysis.module.admin.entity.TagEntity;
import com.drinkindev.moviedataanalysis.module.admin.mapper.TagAdminMapper;
import com.drinkindev.moviedataanalysis.module.admin.service.TagAdminService;
import com.drinkindev.moviedataanalysis.module.admin.vo.TagVO;
import com.drinkindev.moviedataanalysis.module.auth.support.AuthenticatedUser;
import com.drinkindev.moviedataanalysis.module.auth.support.CurrentUserContext;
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
public class TagAdminServiceImpl implements TagAdminService {

    private static final String TARGET_TAG = "TAG";
    private static final String ROLE_ADMIN = "ADMIN";

    private final TagAdminMapper tagAdminMapper;
    private final CurrentUserContext currentUserContext;
    private final IdGenerator idGenerator;
    private final ObjectMapper objectMapper;
    private final CacheClient cacheClient;

    @Override
    @Transactional(readOnly = true)
    public List<TagVO> listTags(String tagType) {
        String normalizedTagType = normalizeCodeFilter(tagType);
        return tagAdminMapper.selectTags(normalizedTagType).stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    @Transactional
    public IdVO createTag(TagUpsertRequest request) {
        AuthenticatedUser operator = requireOperator();
        String name = normalizeRequiredName(request.name());
        String tagType = normalizeRequiredCode(request.tagType(), "tagType");
        if (tagAdminMapper.countByNameAndType(name, tagType, null) > 0) {
            throw new BusinessException(ErrorCode.COMMON_001, "标签名称已存在");
        }
        long tagId = idGenerator.nextId();
        int inserted = tagAdminMapper.insertTag(tagId, name, tagType);
        if (inserted == 0) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "新增标签失败");
        }

        evictTagRelatedCaches();
        insertAuditLog(operator, "CREATE_TAG", tagId, Map.of(), tagSnapshot(tagId, name, tagType));
        return new IdVO(tagId);
    }

    @Override
    @Transactional
    public void updateTag(Long tagId, TagUpsertRequest request) {
        Long normalizedTagId = normalizeRequiredId(tagId, "tagId");
        AuthenticatedUser operator = requireOperator();
        TagEntity before = ensureTagExists(normalizedTagId);

        String name = normalizeRequiredName(request.name());
        String tagType = normalizeRequiredCode(request.tagType(), "tagType");
        if (tagAdminMapper.countByNameAndType(name, tagType, normalizedTagId) > 0) {
            throw new BusinessException(ErrorCode.COMMON_001, "标签名称已存在");
        }
        int updated = tagAdminMapper.updateTag(normalizedTagId, name, tagType);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.TAG_001);
        }

        evictTagRelatedCaches();
        insertAuditLog(
                operator,
                "UPDATE_TAG",
                normalizedTagId,
                tagSnapshot(before),
                tagSnapshot(normalizedTagId, name, tagType));
    }

    @Override
    @Transactional
    public void deleteTag(Long tagId) {
        Long normalizedTagId = normalizeRequiredId(tagId, "tagId");
        AuthenticatedUser operator = requireOperator();
        TagEntity before = ensureTagExists(normalizedTagId);
        if (tagAdminMapper.countByMovieRelation(normalizedTagId) > 0) {
            throw new BusinessException(ErrorCode.COMMON_001, "当前标签已被电影引用，不能删除");
        }
        int deleted = tagAdminMapper.deleteTag(normalizedTagId);
        if (deleted == 0) {
            throw new BusinessException(ErrorCode.TAG_001);
        }

        evictTagRelatedCaches();
        insertAuditLog(operator, "DELETE_TAG", normalizedTagId, tagSnapshot(before), Map.of("deleted", true));
    }

    private AuthenticatedUser requireOperator() {
        return currentUserContext.currentUser()
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_001));
    }

    private TagEntity ensureTagExists(Long tagId) {
        TagEntity tag = tagAdminMapper.selectById(tagId);
        if (tag == null) {
            throw new BusinessException(ErrorCode.TAG_001);
        }
        return tag;
    }

    private TagVO toVO(TagEntity entity) {
        return TagVO.builder()
                .tagId(entity.getId())
                .name(entity.getName())
                .tagType(entity.getTagType())
                .build();
    }

    private void evictTagRelatedCaches() {
        cacheClient.delete(RedisKeys.dictTag());
        deleteByPattern("movie:detail:*");
        deleteByPattern("movie:search:*");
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
        tagAdminMapper.insertAuditLog(
                idGenerator.nextId(),
                operator.userId(),
                operator.roleCode() == null ? ROLE_ADMIN : operator.roleCode(),
                actionType,
                TARGET_TAG,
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

    private String normalizeRequiredCode(String code, String fieldName) {
        String normalized = normalizeCodeFilter(code);
        if (normalized == null) {
            throw new BusinessException(ErrorCode.COMMON_001, fieldName + " 不能为空");
        }
        return normalized;
    }

    private String normalizeCodeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toUpperCase();
    }

    private Long normalizeRequiredId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.COMMON_001, fieldName + " invalid");
        }
        return id;
    }

    private Map<String, Object> tagSnapshot(TagEntity tag) {
        return tagSnapshot(tag.getId(), tag.getName(), tag.getTagType());
    }

    private Map<String, Object> tagSnapshot(Long tagId, String name, String tagType) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("tagId", tagId);
        snapshot.put("name", name);
        snapshot.put("tagType", tagType);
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


package com.drinkindev.moviedataanalysis.module.admin.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.module.admin.dto.AuditActionRequest;
import com.drinkindev.moviedataanalysis.module.admin.entity.TopicAuditProjection;
import com.drinkindev.moviedataanalysis.module.admin.entity.TopicCommentAuditProjection;
import com.drinkindev.moviedataanalysis.module.admin.mapper.TopicAuditMapper;
import com.drinkindev.moviedataanalysis.module.admin.service.TopicAuditService;
import com.drinkindev.moviedataanalysis.module.admin.vo.TopicAuditVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.TopicCommentAuditVO;
import com.drinkindev.moviedataanalysis.module.auth.support.AuthenticatedUser;
import com.drinkindev.moviedataanalysis.module.auth.support.CurrentUserContext;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TopicAuditServiceImpl implements TopicAuditService {

    private static final Set<String> AUDIT_STATUSES = Set.of("PENDING", "APPROVED", "REJECTED", "DELETED");
    private static final String STATUS_OPEN = "OPEN";
    private static final String STATUS_DELETED = "DELETED";
    private static final String AUDIT_APPROVED = "APPROVED";
    private static final String AUDIT_REJECTED = "REJECTED";
    private static final String AUDIT_DELETED = "DELETED";
    private static final String TARGET_TOPIC = "TOPIC";
    private static final String TARGET_TOPIC_COMMENT = "TOPIC_COMMENT";
    private static final String ROLE_ADMIN = "ADMIN";

    private final TopicAuditMapper topicAuditMapper;
    private final CurrentUserContext currentUserContext;
    private final IdGenerator idGenerator;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TopicAuditVO> pageTopics(
            String auditStatus,
            String keyword,
            Long userId,
            Long pageNo,
            Long pageSize) {
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        String normalizedStatus = normalizeAuditStatus(auditStatus);
        String normalizedKeyword = normalizeKeyword(keyword);
        Long normalizedUserId = normalizeOptionalId(userId, "userId");
        long total = topicAuditMapper.countTopics(normalizedStatus, normalizedKeyword, normalizedUserId);
        var records = topicAuditMapper
                .selectTopics(normalizedStatus, normalizedKeyword, normalizedUserId,
                        pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toTopicVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional
    public void approveTopic(Long topicId, AuditActionRequest request) {
        updateTopicAuditStatus(topicId, AUDIT_APPROVED, STATUS_OPEN, "APPROVE_TOPIC", request);
    }

    @Override
    @Transactional
    public void rejectTopic(Long topicId, AuditActionRequest request) {
        updateTopicAuditStatus(topicId, AUDIT_REJECTED, STATUS_OPEN, "REJECT_TOPIC", request);
    }

    @Override
    @Transactional
    public void deleteTopic(Long topicId, AuditActionRequest request) {
        updateTopicAuditStatus(topicId, AUDIT_DELETED, STATUS_DELETED, "DELETE_TOPIC", request);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TopicCommentAuditVO> pageComments(
            String auditStatus,
            String keyword,
            Long userId,
            Long topicId,
            Long pageNo,
            Long pageSize) {
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        String normalizedStatus = normalizeAuditStatus(auditStatus);
        String normalizedKeyword = normalizeKeyword(keyword);
        Long normalizedUserId = normalizeOptionalId(userId, "userId");
        Long normalizedTopicId = normalizeOptionalId(topicId, "topicId");
        long total = topicAuditMapper.countComments(
                normalizedStatus, normalizedKeyword, normalizedUserId, normalizedTopicId);
        var records = topicAuditMapper
                .selectComments(normalizedStatus, normalizedKeyword, normalizedUserId, normalizedTopicId,
                        pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toCommentVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional
    public void approveComment(Long commentId, AuditActionRequest request) {
        updateCommentAuditStatus(commentId, AUDIT_APPROVED, "APPROVE_TOPIC_COMMENT", request);
    }

    @Override
    @Transactional
    public void rejectComment(Long commentId, AuditActionRequest request) {
        updateCommentAuditStatus(commentId, AUDIT_REJECTED, "REJECT_TOPIC_COMMENT", request);
    }

    @Override
    @Transactional
    public void deleteComment(Long commentId, AuditActionRequest request) {
        updateCommentAuditStatus(commentId, AUDIT_DELETED, "DELETE_TOPIC_COMMENT", request);
    }

    private void updateTopicAuditStatus(
            Long topicId,
            String targetAuditStatus,
            String targetStatus,
            String actionType,
            AuditActionRequest request) {
        AuthenticatedUser operator = requireOperator();
        TopicAuditProjection before = requireTopic(topicId);
        if (STATUS_DELETED.equals(before.getStatus()) && !AUDIT_DELETED.equals(targetAuditStatus)) {
            throw new BusinessException(ErrorCode.TOPIC_001, "topic already deleted");
        }
        int updated = topicAuditMapper.updateTopicAuditStatus(before.getTopicId(), targetAuditStatus, targetStatus);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.TOPIC_001);
        }
        insertTopicAuditLog(operator, before, targetAuditStatus, targetStatus, actionType, normalizeRemark(request));
    }

    private void updateCommentAuditStatus(
            Long commentId,
            String targetAuditStatus,
            String actionType,
            AuditActionRequest request) {
        AuthenticatedUser operator = requireOperator();
        TopicCommentAuditProjection before = requireComment(commentId);
        if (AUDIT_DELETED.equals(before.getAuditStatus()) && !AUDIT_DELETED.equals(targetAuditStatus)) {
            throw new BusinessException(ErrorCode.TOPIC_COMMENT_001, "topic comment already deleted");
        }
        int updated = topicAuditMapper.updateCommentAuditStatus(before.getCommentId(), targetAuditStatus);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.TOPIC_COMMENT_001);
        }
        syncCommentCount(before, targetAuditStatus);
        insertCommentAuditLog(operator, before, targetAuditStatus, actionType, normalizeRemark(request));
    }

    private void syncCommentCount(TopicCommentAuditProjection before, String targetAuditStatus) {
        boolean wasApproved = AUDIT_APPROVED.equals(before.getAuditStatus());
        boolean willBeApproved = AUDIT_APPROVED.equals(targetAuditStatus);
        if (!wasApproved && willBeApproved) {
            topicAuditMapper.incrementTopicCommentCount(before.getTopicId());
        } else if (wasApproved && !willBeApproved) {
            topicAuditMapper.decrementTopicCommentCount(before.getTopicId());
        }
    }

    private TopicAuditProjection requireTopic(Long topicId) {
        Long normalizedTopicId = normalizeRequiredId(topicId, "topicId");
        TopicAuditProjection topic = topicAuditMapper.selectTopicById(normalizedTopicId);
        if (topic == null) {
            throw new BusinessException(ErrorCode.TOPIC_001);
        }
        return topic;
    }

    private TopicCommentAuditProjection requireComment(Long commentId) {
        Long normalizedCommentId = normalizeRequiredId(commentId, "commentId");
        TopicCommentAuditProjection comment = topicAuditMapper.selectCommentById(normalizedCommentId);
        if (comment == null) {
            throw new BusinessException(ErrorCode.TOPIC_COMMENT_001);
        }
        return comment;
    }

    private AuthenticatedUser requireOperator() {
        return currentUserContext.currentUser()
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_001));
    }

    private void insertTopicAuditLog(
            AuthenticatedUser operator,
            TopicAuditProjection before,
            String targetAuditStatus,
            String targetStatus,
            String actionType,
            String auditRemark) {
        String beforeJson = toJson(Map.of(
                "topicId", before.getTopicId(),
                "auditStatus", before.getAuditStatus(),
                "status", before.getStatus()));
        String afterJson = toJson(Map.of(
                "topicId", before.getTopicId(),
                "auditStatus", targetAuditStatus,
                "status", targetStatus,
                "auditRemark", auditRemark == null ? "" : auditRemark));
        topicAuditMapper.insertAuditLog(
                idGenerator.nextId(),
                operator.userId(),
                operator.roleCode() == null ? ROLE_ADMIN : operator.roleCode(),
                actionType,
                TARGET_TOPIC,
                before.getTopicId(),
                beforeJson,
                afterJson,
                TraceIdContext.getTraceId());
    }

    private void insertCommentAuditLog(
            AuthenticatedUser operator,
            TopicCommentAuditProjection before,
            String targetAuditStatus,
            String actionType,
            String auditRemark) {
        String beforeJson = toJson(Map.of(
                "commentId", before.getCommentId(),
                "topicId", before.getTopicId(),
                "auditStatus", before.getAuditStatus()));
        String afterJson = toJson(Map.of(
                "commentId", before.getCommentId(),
                "topicId", before.getTopicId(),
                "auditStatus", targetAuditStatus,
                "auditRemark", auditRemark == null ? "" : auditRemark));
        topicAuditMapper.insertAuditLog(
                idGenerator.nextId(),
                operator.userId(),
                operator.roleCode() == null ? ROLE_ADMIN : operator.roleCode(),
                actionType,
                TARGET_TOPIC_COMMENT,
                before.getCommentId(),
                beforeJson,
                afterJson,
                TraceIdContext.getTraceId());
    }

    private String toJson(Map<String, ?> value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "audit log serialize failed");
        }
    }

    private TopicAuditVO toTopicVO(TopicAuditProjection projection) {
        return TopicAuditVO.builder()
                .topicId(projection.getTopicId())
                .userId(projection.getUserId())
                .username(projection.getUsername())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .title(projection.getTitle())
                .content(projection.getContent())
                .imageUrls(splitImageUrls(projection.getImageUrlsCsv()))
                .auditStatus(projection.getAuditStatus())
                .status(projection.getStatus())
                .likeCount(nullToZero(projection.getLikeCount()))
                .commentCount(nullToZero(projection.getCommentCount()))
                .favoriteCount(nullToZero(projection.getFavoriteCount()))
                .createdAt(projection.getCreatedAt())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private TopicCommentAuditVO toCommentVO(TopicCommentAuditProjection projection) {
        return TopicCommentAuditVO.builder()
                .commentId(projection.getCommentId())
                .topicId(projection.getTopicId())
                .topicTitle(projection.getTopicTitle())
                .parentCommentId(projection.getParentCommentId())
                .userId(projection.getUserId())
                .username(projection.getUsername())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .content(projection.getContent())
                .imageUrls(splitImageUrls(projection.getImageUrlsCsv()))
                .auditStatus(projection.getAuditStatus())
                .likeCount(nullToZero(projection.getLikeCount()))
                .createdAt(projection.getCreatedAt())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private String normalizeAuditStatus(String auditStatus) {
        if (auditStatus == null || auditStatus.isBlank()) {
            return null;
        }
        String normalized = auditStatus.trim().toUpperCase();
        if (!AUDIT_STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.COMMON_001, "auditStatus invalid");
        }
        return normalized;
    }

    private String normalizeKeyword(String keyword) {
        return keyword == null || keyword.isBlank() ? null : keyword.trim();
    }

    private Long normalizeOptionalId(Long id, String fieldName) {
        if (id == null) {
            return null;
        }
        return normalizeRequiredId(id, fieldName);
    }

    private Long normalizeRequiredId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.COMMON_001, fieldName + " invalid");
        }
        return id;
    }

    private String normalizeRemark(AuditActionRequest request) {
        if (request == null || request.auditRemark() == null || request.auditRemark().isBlank()) {
            return null;
        }
        return request.auditRemark().trim();
    }

    private int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }

    private List<String> splitImageUrls(String imageUrlsCsv) {
        if (imageUrlsCsv == null || imageUrlsCsv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(imageUrlsCsv.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .toList();
    }
}

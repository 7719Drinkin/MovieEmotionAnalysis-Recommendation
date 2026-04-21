package com.drinkindev.moviedataanalysis.module.admin.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.module.admin.dto.AuditActionRequest;
import com.drinkindev.moviedataanalysis.module.admin.entity.ReviewAuditProjection;
import com.drinkindev.moviedataanalysis.module.admin.mapper.ReviewAuditMapper;
import com.drinkindev.moviedataanalysis.module.admin.service.ReviewAuditService;
import com.drinkindev.moviedataanalysis.module.admin.vo.ReviewAuditVO;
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
public class ReviewAuditServiceImpl implements ReviewAuditService {

    private static final Set<String> AUDIT_STATUSES = Set.of("PENDING", "APPROVED", "REJECTED", "DELETED");
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String STATUS_DELETED = "DELETED";
    private static final String TARGET_REVIEW = "REVIEW";
    private static final String ROLE_ADMIN = "ADMIN";

    private final ReviewAuditMapper reviewAuditMapper;
    private final CurrentUserContext currentUserContext;
    private final CacheClient cacheClient;
    private final IdGenerator idGenerator;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReviewAuditVO> pageReviews(
            String auditStatus,
            String keyword,
            Long movieId,
            Long pageNo,
            Long pageSize) {
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        String normalizedStatus = normalizeAuditStatus(auditStatus);
        String normalizedKeyword = normalizeKeyword(keyword);
        long total = reviewAuditMapper.countPage(normalizedStatus, normalizedKeyword, movieId);
        List<ReviewAuditVO> records = reviewAuditMapper
                .selectPage(normalizedStatus, normalizedKeyword, movieId, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional
    public void approveReview(Long reviewId, AuditActionRequest request) {
        updateReviewAuditStatus(reviewId, STATUS_APPROVED, "APPROVE_REVIEW", request);
    }

    @Override
    @Transactional
    public void rejectReview(Long reviewId, AuditActionRequest request) {
        updateReviewAuditStatus(reviewId, STATUS_REJECTED, "REJECT_REVIEW", request);
    }

    @Override
    @Transactional
    public void deleteReview(Long reviewId, AuditActionRequest request) {
        updateReviewAuditStatus(reviewId, STATUS_DELETED, "DELETE_REVIEW", request);
    }

    private void updateReviewAuditStatus(
            Long reviewId,
            String targetStatus,
            String actionType,
            AuditActionRequest request) {
        AuthenticatedUser operator = currentUserContext.currentUser()
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_001));
        ReviewAuditProjection before = requireReview(reviewId);
        int updated = reviewAuditMapper.updateAuditStatus(reviewId, targetStatus);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.REVIEW_001);
        }
        reviewAuditMapper.refreshRatingSummarySentimentCounts(before.getMovieId());
        insertAuditLog(operator, before, targetStatus, actionType, normalizeRemark(request));
        evictCaches(before.getMovieId());
    }

    private ReviewAuditProjection requireReview(Long reviewId) {
        if (reviewId == null) {
            throw new BusinessException(ErrorCode.REVIEW_001);
        }
        ReviewAuditProjection review = reviewAuditMapper.selectById(reviewId);
        if (review == null) {
            throw new BusinessException(ErrorCode.REVIEW_001);
        }
        return review;
    }

    private void insertAuditLog(
            AuthenticatedUser operator,
            ReviewAuditProjection before,
            String targetStatus,
            String actionType,
            String auditRemark) {
        String beforeJson = toJson(Map.of(
                "reviewId", before.getReviewId(),
                "movieId", before.getMovieId(),
                "auditStatus", before.getAuditStatus()));
        String afterJson = toJson(Map.of(
                "reviewId", before.getReviewId(),
                "movieId", before.getMovieId(),
                "auditStatus", targetStatus,
                "auditRemark", auditRemark == null ? "" : auditRemark));
        reviewAuditMapper.insertAuditLog(
                idGenerator.nextId(),
                operator.userId(),
                operator.roleCode() == null ? ROLE_ADMIN : operator.roleCode(),
                actionType,
                TARGET_REVIEW,
                before.getReviewId(),
                beforeJson,
                afterJson,
                TraceIdContext.getTraceId());
    }

    private String toJson(Map<String, ?> value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "审计日志序列化失败");
        }
    }

    private ReviewAuditVO toVO(ReviewAuditProjection projection) {
        return ReviewAuditVO.builder()
                .reviewId(projection.getReviewId())
                .movieId(projection.getMovieId())
                .movieTitle(projection.getMovieTitle())
                .userId(projection.getUserId())
                .username(projection.getUsername())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .content(projection.getContent())
                .imageUrls(splitImageUrls(projection.getImageUrlsCsv()))
                .score(projection.getScore())
                .sentimentLabel(projection.getSentimentLabel())
                .likeCount(projection.getLikeCount() == null ? 0 : projection.getLikeCount())
                .auditStatus(projection.getAuditStatus())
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
            throw new BusinessException(ErrorCode.COMMON_001, "auditStatus 不合法");
        }
        return normalized;
    }

    private String normalizeKeyword(String keyword) {
        return keyword == null || keyword.isBlank() ? null : keyword.trim();
    }

    private String normalizeRemark(AuditActionRequest request) {
        if (request == null || request.auditRemark() == null || request.auditRemark().isBlank()) {
            return null;
        }
        return request.auditRemark().trim();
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

    private void evictCaches(Long movieId) {
        cacheClient.deleteAll(cacheClient.keys("movie:reviews:" + movieId + ":*"));
        cacheClient.deleteAll(cacheClient.keys("review:hot:*"));
        cacheClient.deleteAll(cacheClient.keys("analytics:overview:*"));
        cacheClient.deleteAll(cacheClient.keys("analytics:sentiment:*"));
        cacheClient.deleteAll(cacheClient.keys("movie:rank:*"));
        cacheClient.deleteAll(cacheClient.keys("rec:hot:*"));
    }
}

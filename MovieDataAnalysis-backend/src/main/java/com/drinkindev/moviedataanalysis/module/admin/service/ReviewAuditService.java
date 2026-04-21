package com.drinkindev.moviedataanalysis.module.admin.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.admin.dto.AuditActionRequest;
import com.drinkindev.moviedataanalysis.module.admin.vo.ReviewAuditVO;

public interface ReviewAuditService {

    PageResponse<ReviewAuditVO> pageReviews(
            String auditStatus,
            String keyword,
            Long movieId,
            Long pageNo,
            Long pageSize);

    void approveReview(Long reviewId, AuditActionRequest request);

    void rejectReview(Long reviewId, AuditActionRequest request);

    void deleteReview(Long reviewId, AuditActionRequest request);
}

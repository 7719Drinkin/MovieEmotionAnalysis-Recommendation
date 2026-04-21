package com.drinkindev.moviedataanalysis.module.admin.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.admin.dto.AuditActionRequest;
import com.drinkindev.moviedataanalysis.module.admin.service.ReviewAuditService;
import com.drinkindev.moviedataanalysis.module.admin.vo.ReviewAuditVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/reviews")
public class ReviewAuditAdminController {

    private final ReviewAuditService reviewAuditService;

    @GetMapping
    public ApiResponse<PageResponse<ReviewAuditVO>> pageReviews(
            @RequestParam(required = false) String auditStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(reviewAuditService.pageReviews(auditStatus, keyword, movieId, pageNo, pageSize));
    }

    @PostMapping("/{reviewId}/approve")
    public ApiResponse<Void> approveReview(
            @PathVariable Long reviewId,
            @Valid @RequestBody(required = false) AuditActionRequest request) {
        reviewAuditService.approveReview(reviewId, request);
        return ApiResponse.success();
    }

    @PostMapping("/{reviewId}/reject")
    public ApiResponse<Void> rejectReview(
            @PathVariable Long reviewId,
            @Valid @RequestBody(required = false) AuditActionRequest request) {
        reviewAuditService.rejectReview(reviewId, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/{reviewId}")
    public ApiResponse<Void> deleteReview(
            @PathVariable Long reviewId,
            @Valid @RequestBody(required = false) AuditActionRequest request) {
        reviewAuditService.deleteReview(reviewId, request);
        return ApiResponse.success();
    }
}

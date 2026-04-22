package com.drinkindev.moviedataanalysis.module.admin.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.admin.dto.AuditActionRequest;
import com.drinkindev.moviedataanalysis.module.admin.service.TopicAuditService;
import com.drinkindev.moviedataanalysis.module.admin.vo.TopicAuditVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.TopicCommentAuditVO;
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
@RequestMapping("/api/v1/admin")
public class TopicAuditAdminController {

    private final TopicAuditService topicAuditService;

    @GetMapping("/topics")
    public ApiResponse<PageResponse<TopicAuditVO>> pageTopics(
            @RequestParam(required = false) String auditStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(topicAuditService.pageTopics(auditStatus, keyword, userId, pageNo, pageSize));
    }

    @PostMapping("/topics/{topicId}/approve")
    public ApiResponse<Void> approveTopic(
            @PathVariable Long topicId,
            @Valid @RequestBody(required = false) AuditActionRequest request) {
        topicAuditService.approveTopic(topicId, request);
        return ApiResponse.success();
    }

    @PostMapping("/topics/{topicId}/reject")
    public ApiResponse<Void> rejectTopic(
            @PathVariable Long topicId,
            @Valid @RequestBody(required = false) AuditActionRequest request) {
        topicAuditService.rejectTopic(topicId, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/topics/{topicId}")
    public ApiResponse<Void> deleteTopic(
            @PathVariable Long topicId,
            @Valid @RequestBody(required = false) AuditActionRequest request) {
        topicAuditService.deleteTopic(topicId, request);
        return ApiResponse.success();
    }

    @GetMapping("/topic-comments")
    public ApiResponse<PageResponse<TopicCommentAuditVO>> pageComments(
            @RequestParam(required = false) String auditStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long topicId,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(topicAuditService.pageComments(
                auditStatus, keyword, userId, topicId, pageNo, pageSize));
    }

    @PostMapping("/topic-comments/{commentId}/approve")
    public ApiResponse<Void> approveComment(
            @PathVariable Long commentId,
            @Valid @RequestBody(required = false) AuditActionRequest request) {
        topicAuditService.approveComment(commentId, request);
        return ApiResponse.success();
    }

    @PostMapping("/topic-comments/{commentId}/reject")
    public ApiResponse<Void> rejectComment(
            @PathVariable Long commentId,
            @Valid @RequestBody(required = false) AuditActionRequest request) {
        topicAuditService.rejectComment(commentId, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/topic-comments/{commentId}")
    public ApiResponse<Void> deleteComment(
            @PathVariable Long commentId,
            @Valid @RequestBody(required = false) AuditActionRequest request) {
        topicAuditService.deleteComment(commentId, request);
        return ApiResponse.success();
    }
}

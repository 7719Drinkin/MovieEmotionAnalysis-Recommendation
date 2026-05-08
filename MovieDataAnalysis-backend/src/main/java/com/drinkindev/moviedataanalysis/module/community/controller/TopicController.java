package com.drinkindev.moviedataanalysis.module.community.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCommentCreateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCommentUpdateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCreateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicUpdateRequest;
import com.drinkindev.moviedataanalysis.module.community.service.TopicService;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicCardVO;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicCommentVO;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicDetailVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/topics")
public class TopicController {

    private final TopicService topicService;

    @GetMapping
    public ApiResponse<PageResponse<TopicCardVO>> pageTopics(
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(topicService.pageTopics(pageNo, pageSize));
    }

    @PostMapping
    public ApiResponse<IdVO> createTopic(@Valid @RequestBody TopicCreateRequest request) {
        return ApiResponse.success(topicService.createTopic(request));
    }

    @GetMapping("/{topicId}")
    public ApiResponse<TopicDetailVO> getTopicDetail(@PathVariable Long topicId) {
        return ApiResponse.success(topicService.getTopicDetail(topicId));
    }

    @PutMapping("/{topicId}")
    public ApiResponse<Void> updateTopic(
            @PathVariable Long topicId,
            @Valid @RequestBody TopicUpdateRequest request) {
        topicService.updateTopic(topicId, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/{topicId}")
    public ApiResponse<Void> deleteTopic(@PathVariable Long topicId) {
        topicService.deleteTopic(topicId);
        return ApiResponse.success();
    }

    @GetMapping("/{topicId}/comments")
    public ApiResponse<PageResponse<TopicCommentVO>> pageComments(
            @PathVariable Long topicId,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(topicService.pageComments(topicId, pageNo, pageSize));
    }

    @PostMapping("/{topicId}/comments")
    public ApiResponse<IdVO> createComment(
            @PathVariable Long topicId,
            @Valid @RequestBody TopicCommentCreateRequest request) {
        return ApiResponse.success(topicService.createComment(topicId, request));
    }

    @PutMapping("/{topicId}/comments/{commentId}")
    public ApiResponse<Void> updateComment(
            @PathVariable Long topicId,
            @PathVariable Long commentId,
            @Valid @RequestBody TopicCommentUpdateRequest request) {
        topicService.updateComment(topicId, commentId, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/{topicId}/comments/{commentId}")
    public ApiResponse<Void> deleteComment(
            @PathVariable Long topicId,
            @PathVariable Long commentId) {
        topicService.deleteComment(topicId, commentId);
        return ApiResponse.success();
    }

    @PostMapping("/{topicId}/likes")
    public ApiResponse<Void> likeTopic(@PathVariable Long topicId) {
        topicService.likeTopic(topicId);
        return ApiResponse.success();
    }

    @DeleteMapping("/{topicId}/likes")
    public ApiResponse<Void> unlikeTopic(@PathVariable Long topicId) {
        topicService.unlikeTopic(topicId);
        return ApiResponse.success();
    }

    @PostMapping("/{topicId}/favorites")
    public ApiResponse<Void> favoriteTopic(@PathVariable Long topicId) {
        topicService.favoriteTopic(topicId);
        return ApiResponse.success();
    }

    @DeleteMapping("/{topicId}/favorites")
    public ApiResponse<Void> unfavoriteTopic(@PathVariable Long topicId) {
        topicService.unfavoriteTopic(topicId);
        return ApiResponse.success();
    }

    @PostMapping("/{topicId}/comments/{commentId}/likes")
    public ApiResponse<Void> likeComment(
            @PathVariable Long topicId,
            @PathVariable Long commentId) {
        topicService.likeComment(topicId, commentId);
        return ApiResponse.success();
    }

    @DeleteMapping("/{topicId}/comments/{commentId}/likes")
    public ApiResponse<Void> unlikeComment(
            @PathVariable Long topicId,
            @PathVariable Long commentId) {
        topicService.unlikeComment(topicId, commentId);
        return ApiResponse.success();
    }
}

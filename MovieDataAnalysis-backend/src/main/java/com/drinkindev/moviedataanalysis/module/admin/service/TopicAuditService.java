package com.drinkindev.moviedataanalysis.module.admin.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.admin.dto.AuditActionRequest;
import com.drinkindev.moviedataanalysis.module.admin.vo.TopicAuditVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.TopicCommentAuditVO;

public interface TopicAuditService {

    PageResponse<TopicAuditVO> pageTopics(
            String auditStatus,
            String keyword,
            Long userId,
            Long pageNo,
            Long pageSize);

    void approveTopic(Long topicId, AuditActionRequest request);

    void rejectTopic(Long topicId, AuditActionRequest request);

    void deleteTopic(Long topicId, AuditActionRequest request);

    PageResponse<TopicCommentAuditVO> pageComments(
            String auditStatus,
            String keyword,
            Long userId,
            Long topicId,
            Long pageNo,
            Long pageSize);

    void approveComment(Long commentId, AuditActionRequest request);

    void rejectComment(Long commentId, AuditActionRequest request);

    void deleteComment(Long commentId, AuditActionRequest request);
}

package com.drinkindev.moviedataanalysis.module.admin.mapper;

import com.drinkindev.moviedataanalysis.module.admin.entity.TopicAuditProjection;
import com.drinkindev.moviedataanalysis.module.admin.entity.TopicCommentAuditProjection;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface TopicAuditMapper {

    long countTopics(
            @Param("auditStatus") String auditStatus,
            @Param("keyword") String keyword,
            @Param("userId") Long userId);

    List<TopicAuditProjection> selectTopics(
            @Param("auditStatus") String auditStatus,
            @Param("keyword") String keyword,
            @Param("userId") Long userId,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    TopicAuditProjection selectTopicById(@Param("topicId") Long topicId);

    int updateTopicAuditStatus(
            @Param("topicId") Long topicId,
            @Param("auditStatus") String auditStatus,
            @Param("status") String status);

    long countComments(
            @Param("auditStatus") String auditStatus,
            @Param("keyword") String keyword,
            @Param("userId") Long userId,
            @Param("topicId") Long topicId);

    List<TopicCommentAuditProjection> selectComments(
            @Param("auditStatus") String auditStatus,
            @Param("keyword") String keyword,
            @Param("userId") Long userId,
            @Param("topicId") Long topicId,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    TopicCommentAuditProjection selectCommentById(@Param("commentId") Long commentId);

    int updateCommentAuditStatus(
            @Param("commentId") Long commentId,
            @Param("auditStatus") String auditStatus);

    void incrementTopicCommentCount(@Param("topicId") Long topicId);

    void decrementTopicCommentCount(@Param("topicId") Long topicId);

    void insertAuditLog(
            @Param("id") Long id,
            @Param("operatorUserId") Long operatorUserId,
            @Param("operatorRole") String operatorRole,
            @Param("actionType") String actionType,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId,
            @Param("beforeJson") String beforeJson,
            @Param("afterJson") String afterJson,
            @Param("traceId") String traceId);
}

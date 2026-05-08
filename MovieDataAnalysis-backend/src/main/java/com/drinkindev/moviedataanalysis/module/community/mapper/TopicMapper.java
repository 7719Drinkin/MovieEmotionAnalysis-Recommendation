package com.drinkindev.moviedataanalysis.module.community.mapper;

import com.drinkindev.moviedataanalysis.module.community.entity.TopicCommentMediaInsertRow;
import com.drinkindev.moviedataanalysis.module.community.entity.TopicCommentProjection;
import com.drinkindev.moviedataanalysis.module.community.entity.TopicPostMediaInsertRow;
import com.drinkindev.moviedataanalysis.module.community.entity.TopicProjection;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface TopicMapper {

    long countApprovedOpenTopics();

    List<TopicProjection> selectApprovedOpenTopics(
            @Param("currentUserId") Long currentUserId,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    TopicProjection selectApprovedOpenTopicDetail(
            @Param("topicId") Long topicId,
            @Param("currentUserId") Long currentUserId);

    long countApprovedOpenTopic(@Param("topicId") Long topicId);

    long countOwnedOpenTopic(@Param("topicId") Long topicId, @Param("userId") Long userId);

    long countApprovedTopicComment(@Param("topicId") Long topicId, @Param("commentId") Long commentId);

    long countApprovedComments(@Param("topicId") Long topicId);

    List<TopicCommentProjection> selectApprovedComments(
            @Param("topicId") Long topicId,
            @Param("currentUserId") Long currentUserId,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    long countOwnedComment(
            @Param("topicId") Long topicId,
            @Param("commentId") Long commentId,
            @Param("userId") Long userId);

    String selectCommentAuditStatus(@Param("topicId") Long topicId, @Param("commentId") Long commentId);

    void insertTopic(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("title") String title,
            @Param("content") String content,
            @Param("auditStatus") String auditStatus);

    int updateTopic(
            @Param("topicId") Long topicId,
            @Param("userId") Long userId,
            @Param("title") String title,
            @Param("content") String content,
            @Param("auditStatus") String auditStatus);

    int insertTopicMedia(@Param("rows") List<TopicPostMediaInsertRow> rows);

    int deleteTopicMedia(@Param("topicId") Long topicId);

    int deleteTopic(@Param("topicId") Long topicId, @Param("userId") Long userId);

    void insertComment(
            @Param("id") Long id,
            @Param("topicId") Long topicId,
            @Param("parentCommentId") Long parentCommentId,
            @Param("userId") Long userId,
            @Param("content") String content,
            @Param("auditStatus") String auditStatus);

    int updateComment(
            @Param("commentId") Long commentId,
            @Param("topicId") Long topicId,
            @Param("userId") Long userId,
            @Param("content") String content,
            @Param("auditStatus") String auditStatus);

    int insertCommentMedia(@Param("rows") List<TopicCommentMediaInsertRow> rows);

    int deleteCommentMedia(@Param("commentId") Long commentId);

    int deleteComment(
            @Param("commentId") Long commentId,
            @Param("topicId") Long topicId,
            @Param("userId") Long userId);

    int insertTopicLike(
            @Param("id") Long id,
            @Param("topicId") Long topicId,
            @Param("userId") Long userId);

    int deleteTopicLike(@Param("topicId") Long topicId, @Param("userId") Long userId);

    void incrementTopicLikeCount(@Param("topicId") Long topicId);

    void decrementTopicLikeCount(@Param("topicId") Long topicId);

    int insertTopicFavorite(
            @Param("id") Long id,
            @Param("topicId") Long topicId,
            @Param("userId") Long userId);

    int deleteTopicFavorite(@Param("topicId") Long topicId, @Param("userId") Long userId);

    void incrementTopicFavoriteCount(@Param("topicId") Long topicId);

    void decrementTopicFavoriteCount(@Param("topicId") Long topicId);

    void decrementTopicCommentCount(@Param("topicId") Long topicId);

    int insertCommentLike(
            @Param("id") Long id,
            @Param("commentId") Long commentId,
            @Param("userId") Long userId);

    int deleteCommentLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    void incrementCommentLikeCount(@Param("commentId") Long commentId);

    void decrementCommentLikeCount(@Param("commentId") Long commentId);

    void insertBehaviorLog(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("behaviorType") String behaviorType,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId,
            @Param("traceId") String traceId,
            @Param("extraJson") String extraJson);
}

package com.drinkindev.moviedataanalysis.module.admin.mapper;

import com.drinkindev.moviedataanalysis.module.admin.entity.ReviewAuditProjection;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface ReviewAuditMapper {

    long countPage(
            @Param("auditStatus") String auditStatus,
            @Param("keyword") String keyword,
            @Param("movieId") Long movieId);

    List<ReviewAuditProjection> selectPage(
            @Param("auditStatus") String auditStatus,
            @Param("keyword") String keyword,
            @Param("movieId") Long movieId,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    ReviewAuditProjection selectById(@Param("reviewId") Long reviewId);

    int updateAuditStatus(
            @Param("reviewId") Long reviewId,
            @Param("auditStatus") String auditStatus);

    int refreshRatingSummarySentimentCounts(@Param("movieId") Long movieId);

    int insertAuditLog(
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

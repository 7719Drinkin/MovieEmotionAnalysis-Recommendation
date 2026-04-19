package com.drinkindev.moviedataanalysis.module.admin.mapper;

import com.drinkindev.moviedataanalysis.module.admin.entity.SourceSyncJobEntity;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface SourceSyncJobMapper {

    SourceSyncJobEntity selectById(@Param("id") Long id);

    long countPage(@Param("status") String status, @Param("sourceId") Long sourceId);

    List<SourceSyncJobEntity> selectPage(
            @Param("status") String status,
            @Param("sourceId") Long sourceId,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    long countActiveBySourceId(@Param("sourceId") Long sourceId);

    int insert(SourceSyncJobEntity entity);

    int updateStatus(
            @Param("id") Long id,
            @Param("status") String status,
            @Param("progress") Integer progress,
            @Param("errorCode") String errorCode,
            @Param("errorMessage") String errorMessage,
            @Param("finishedAt") LocalDateTime finishedAt);

    int updateFromCallback(
            @Param("id") Long id,
            @Param("status") String status,
            @Param("progress") Integer progress,
            @Param("successCount") Integer successCount,
            @Param("failedCount") Integer failedCount,
            @Param("errorCode") String errorCode,
            @Param("errorMessage") String errorMessage,
            @Param("startedAt") LocalDateTime startedAt,
            @Param("finishedAt") LocalDateTime finishedAt);
}

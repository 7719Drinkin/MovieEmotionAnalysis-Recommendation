package com.drinkindev.moviedataanalysis.module.admin.mapper;

import com.drinkindev.moviedataanalysis.module.admin.entity.EtlJobEntity;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface EtlJobMapper {

    EtlJobEntity selectById(@Param("id") Long id);

    long countPage(@Param("status") String status, @Param("jobType") String jobType);

    List<EtlJobEntity> selectPage(
            @Param("status") String status,
            @Param("jobType") String jobType,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    int insert(EtlJobEntity entity);

    int updateStatus(
            @Param("id") Long id,
            @Param("status") String status,
            @Param("errorCode") String errorCode,
            @Param("finishedAt") LocalDateTime finishedAt);

    int updateFromCallback(
            @Param("id") Long id,
            @Param("status") String status,
            @Param("stepCount") Integer stepCount,
            @Param("successCount") Integer successCount,
            @Param("failedCount") Integer failedCount,
            @Param("errorCode") String errorCode,
            @Param("qualityReportJson") String qualityReportJson,
            @Param("startedAt") LocalDateTime startedAt,
            @Param("finishedAt") LocalDateTime finishedAt);
}

package com.drinkindev.moviedataanalysis.module.admin.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class EtlJobEntity {

    private Long id;

    private Long parentJobId;

    private String jobName;

    private String runId;

    private String traceId;

    private String jobType;

    private String sourcePath;

    private String targetTable;

    private String etlConfigJson;

    private String status;

    private String errorCode;

    private String runMode;

    private Integer stepCount;

    private Integer successCount;

    private Integer failedCount;

    private String qualityReportJson;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;

    private Long createdBy;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

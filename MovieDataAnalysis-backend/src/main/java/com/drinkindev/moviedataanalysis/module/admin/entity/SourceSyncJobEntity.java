package com.drinkindev.moviedataanalysis.module.admin.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class SourceSyncJobEntity {

    private Long id;

    private Long sourceId;

    private String sourceName;

    private String jobName;

    private String runId;

    private String traceId;

    private String syncMode;

    private Integer batchSize;

    private Integer priority;

    private String taskRemark;

    private String status;

    private Integer progress;

    private Integer successCount;

    private Integer failedCount;

    private String triggerType;

    private String errorCode;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;

    private String errorMessage;

    private Long createdBy;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

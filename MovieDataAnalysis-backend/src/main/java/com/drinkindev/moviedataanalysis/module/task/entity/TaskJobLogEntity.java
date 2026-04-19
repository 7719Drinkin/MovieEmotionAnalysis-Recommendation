package com.drinkindev.moviedataanalysis.module.task.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class TaskJobLogEntity {

    private Long id;

    private String taskType;

    private Long jobId;

    private String runId;

    private String traceId;

    private Integer stepNo;

    private String logLevel;

    private String message;

    private String contextJson;

    private LocalDateTime createdAt;
}

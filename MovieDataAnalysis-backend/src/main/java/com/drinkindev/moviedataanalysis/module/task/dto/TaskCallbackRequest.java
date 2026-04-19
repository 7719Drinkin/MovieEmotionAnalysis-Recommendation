package com.drinkindev.moviedataanalysis.module.task.dto;

import java.time.LocalDateTime;

public record TaskCallbackRequest(
        String runId,
        String traceId,
        String eventType,
        String status,
        Integer progress,
        Integer stepNo,
        String stepName,
        String message,
        String logLevel,
        String errorCode,
        Integer successCount,
        Integer failedCount,
        String qualityReportJson,
        String metricsJson,
        String resourceUsageJson,
        String resultJson,
        LocalDateTime finishedAt
) {
}

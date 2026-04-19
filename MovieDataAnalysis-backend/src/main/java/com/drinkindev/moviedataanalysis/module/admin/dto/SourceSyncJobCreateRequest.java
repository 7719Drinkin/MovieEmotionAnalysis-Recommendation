package com.drinkindev.moviedataanalysis.module.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SourceSyncJobCreateRequest(
        @NotNull Long sourceId,
        @NotBlank String jobName,
        @NotBlank String syncMode,
        @Min(1) @Max(5000) Integer batchSize,
        @Min(1) @Max(10) Integer priority,
        String taskRemark
) {
}

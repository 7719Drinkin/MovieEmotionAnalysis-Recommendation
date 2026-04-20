package com.drinkindev.moviedataanalysis.module.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record EtlJobCreateRequest(
        @NotBlank String jobName,
        @NotBlank String jobType,
        String sourcePath,
        String targetTable,
        String etlConfigJson,
        String runMode,
        @Min(1) @Max(1000) Integer batchSize,
        Boolean forceReanalyze,
        Long movieId
) {
}

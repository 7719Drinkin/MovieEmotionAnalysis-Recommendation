package com.drinkindev.moviedataanalysis.module.admin.dto;

import jakarta.validation.constraints.NotBlank;

public record DataSourceCreateRequest(
        @NotBlank String sourceName,
        @NotBlank String sourceType,
        @NotBlank String baseUrl,
        @NotBlank String authMode,
        @NotBlank String defaultLanguage,
        String defaultRegion,
        String syncConfigJson
) {
}

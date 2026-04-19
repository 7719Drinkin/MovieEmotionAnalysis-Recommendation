package com.drinkindev.moviedataanalysis.module.admin.vo;

import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record DataSourceVO(
        Long sourceId,
        String sourceName,
        String sourceType,
        String baseUrl,
        String defaultLanguage,
        String defaultRegion,
        String status,
        LocalDateTime updatedAt
) {
}

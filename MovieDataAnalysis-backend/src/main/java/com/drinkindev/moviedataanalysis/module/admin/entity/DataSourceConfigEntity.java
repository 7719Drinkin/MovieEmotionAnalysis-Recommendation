package com.drinkindev.moviedataanalysis.module.admin.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class DataSourceConfigEntity {

    private Long id;

    private String sourceName;

    private String sourceType;

    private String baseUrl;

    private String authMode;

    private String defaultLanguage;

    private String defaultRegion;

    private String syncConfigJson;

    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

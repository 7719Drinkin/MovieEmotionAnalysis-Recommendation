package com.drinkindev.moviedataanalysis.config.properties;

import java.time.Duration;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.python-etl")
public class PythonEtlProperties {

    private String baseUrl = "http://127.0.0.1:9000";

    private String callbackSecret;

    private Duration connectTimeout = Duration.ofSeconds(5);

    private Duration readTimeout = Duration.ofSeconds(60);

    private String callbackPathPrefix = "/api/v1/internal/task-callbacks";
}

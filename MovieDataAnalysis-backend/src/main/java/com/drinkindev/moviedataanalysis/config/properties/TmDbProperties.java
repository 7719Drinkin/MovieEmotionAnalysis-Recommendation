package com.drinkindev.moviedataanalysis.config.properties;

import java.time.Duration;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.tmdb")
public class TmDbProperties {

    private String baseUrl = "https://api.themoviedb.org/3";

    private String imageBaseUrl = "https://image.tmdb.org/t/p";

    private String apiKey;

    private String bearerToken;

    private String defaultLanguage = "zh-CN";

    private String defaultRegion = "CN";

    private Duration connectTimeout = Duration.ofSeconds(5);

    private Duration readTimeout = Duration.ofSeconds(30);
}

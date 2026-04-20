package com.drinkindev.moviedataanalysis.config.properties;

import java.time.Duration;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.auth.jwt")
public class JwtProperties {

    private String issuer = "movie-data-analysis";

    private String secret = "movie-data-analysis-dev-secret-change-me-32bytes";

    private Duration accessTokenTtl = Duration.ofHours(2);

    private Duration refreshTokenTtl = Duration.ofDays(7);
}

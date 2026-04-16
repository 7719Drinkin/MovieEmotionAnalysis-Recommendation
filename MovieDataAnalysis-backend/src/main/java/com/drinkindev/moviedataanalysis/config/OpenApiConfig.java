package com.drinkindev.moviedataanalysis.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI movieDataAnalysisOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Movie Data Analysis API")
                .description("Spring Boot backend for movie data analysis and recommendation.")
                .version("v1"));
    }
}

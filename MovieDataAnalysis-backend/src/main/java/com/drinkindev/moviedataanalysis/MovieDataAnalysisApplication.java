package com.drinkindev.moviedataanalysis;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
@MapperScan({
        "com.drinkindev.moviedataanalysis.module.admin.mapper",
        "com.drinkindev.moviedataanalysis.module.analytics.mapper",
        "com.drinkindev.moviedataanalysis.module.community.mapper",
        "com.drinkindev.moviedataanalysis.module.file.mapper",
        "com.drinkindev.moviedataanalysis.module.movie.mapper",
        "com.drinkindev.moviedataanalysis.module.recommendation.mapper",
        "com.drinkindev.moviedataanalysis.module.task.mapper",
        "com.drinkindev.moviedataanalysis.module.user.mapper"
})
public class MovieDataAnalysisApplication {

    public static void main(String[] args) {
        SpringApplication.run(MovieDataAnalysisApplication.class, args);
    }
}

package com.drinkindev.moviedataanalysis.module.admin.entity;

import java.time.LocalDate;
import lombok.Data;

@Data
public class MovieAdminDetailProjection {

    private Long movieId;

    private String title;

    private String originalTitle;

    private String summary;

    private String posterUrl;

    private LocalDate releaseDate;

    private Integer runtimeMinutes;

    private String language;

    private String region;

    private String status;

    private String directorIdsCsv;

    private String actorIdsCsv;

    private String genreIdsCsv;

    private String tagIdsCsv;

    private String updatedAt;
}

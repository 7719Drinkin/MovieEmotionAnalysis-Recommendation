package com.drinkindev.moviedataanalysis.module.movie.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class MovieEntity {

    private Long id;

    private String sourceMovieCode;

    private String title;

    private String originalTitle;

    private String summary;

    private String posterUrl;

    private LocalDate releaseDate;

    private Integer releaseYear;

    private Integer runtimeMinutes;

    private String language;

    private String region;

    private String status;

    private Long sourceId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

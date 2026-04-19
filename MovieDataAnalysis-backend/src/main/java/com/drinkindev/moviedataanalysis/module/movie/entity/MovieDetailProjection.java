package com.drinkindev.moviedataanalysis.module.movie.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

@Data
public class MovieDetailProjection {

    private Long movieId;

    private String title;

    private String originalTitle;

    private String summary;

    private String posterUrl;

    private LocalDate releaseDate;

    private Integer runtimeMinutes;

    private String language;

    private String region;

    private BigDecimal avgScore;

    private Integer scoreCount;

    private String genreNames;

    private String tagNames;
}

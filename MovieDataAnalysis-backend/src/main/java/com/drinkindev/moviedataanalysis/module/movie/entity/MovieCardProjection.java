package com.drinkindev.moviedataanalysis.module.movie.entity;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class MovieCardProjection {

    private Long movieId;

    private String title;

    private String posterUrl;

    private Integer releaseYear;

    private BigDecimal avgScore;

    private String genreNames;

    private String summary;
}

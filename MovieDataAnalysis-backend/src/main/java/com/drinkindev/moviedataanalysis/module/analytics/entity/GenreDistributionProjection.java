package com.drinkindev.moviedataanalysis.module.analytics.entity;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class GenreDistributionProjection {

    private Long genreId;

    private String genreName;

    private Long movieCount;

    private BigDecimal avgScore;

    private BigDecimal ratio;
}

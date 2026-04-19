package com.drinkindev.moviedataanalysis.module.analytics.entity;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class MovieRankingProjection {

    private Long movieId;

    private String title;

    private BigDecimal metricValue;

    private String posterUrl;
}

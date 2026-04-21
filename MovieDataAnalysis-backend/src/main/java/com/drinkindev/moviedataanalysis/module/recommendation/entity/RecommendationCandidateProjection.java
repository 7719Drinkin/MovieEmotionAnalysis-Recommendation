package com.drinkindev.moviedataanalysis.module.recommendation.entity;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class RecommendationCandidateProjection {

    private Long movieId;

    private String title;

    private String posterUrl;

    private Integer releaseYear;

    private BigDecimal avgScore;

    private String genreNames;

    private String summary;

    private BigDecimal recommendationScore;

    private Long scoreCount;

    private Long favoriteCount;

    private Long reviewCount;

    private BigDecimal preferenceScore;

    private Long genreOverlap;

    private Long tagOverlap;

    private Long personOverlap;
}

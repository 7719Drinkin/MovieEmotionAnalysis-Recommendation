package com.drinkindev.moviedataanalysis.module.recommendation.vo;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RecommendationItemVO {

    private Long recommendationId;

    private Long movieId;

    private String title;

    private String posterUrl;

    private Integer releaseYear;

    private BigDecimal score;

    private BigDecimal avgScore;

    @Builder.Default
    private List<String> genreNames = Collections.emptyList();

    private String summary;

    private String reason;
}

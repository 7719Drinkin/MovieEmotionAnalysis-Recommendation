package com.drinkindev.moviedataanalysis.module.analytics.vo;

import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class MovieRankingItemVO {

    private Integer rank;

    private Long movieId;

    private String title;

    private BigDecimal metricValue;

    private String posterUrl;
}

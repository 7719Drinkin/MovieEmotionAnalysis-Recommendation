package com.drinkindev.moviedataanalysis.module.analytics.vo;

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
public class MovieSentimentVO {

    private Long movieId;

    private String title;

    private BigDecimal positiveRatio;

    private BigDecimal neutralRatio;

    private BigDecimal negativeRatio;

    private Long totalSampleCount;

    @Builder.Default
    private List<String> keywords = Collections.emptyList();
}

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
public class SentimentSummaryVO {

    private BigDecimal positiveRatio;

    private BigDecimal neutralRatio;

    private BigDecimal negativeRatio;

    private Long totalSampleCount;
}

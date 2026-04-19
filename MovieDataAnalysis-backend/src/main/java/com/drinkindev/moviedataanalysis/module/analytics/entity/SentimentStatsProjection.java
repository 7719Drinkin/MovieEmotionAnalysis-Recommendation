package com.drinkindev.moviedataanalysis.module.analytics.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SentimentStatsProjection {

    private Long movieId;

    private String title;

    private Long positiveCount;

    private Long neutralCount;

    private Long negativeCount;

    private Long totalSampleCount;
}

package com.drinkindev.moviedataanalysis.module.analytics.vo;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OverviewMetricsVO {

    private Long totalMovies;

    private Long totalUsers;

    private Long totalReviews;

    private Long totalRatings;

    private Long activeUsers;
}

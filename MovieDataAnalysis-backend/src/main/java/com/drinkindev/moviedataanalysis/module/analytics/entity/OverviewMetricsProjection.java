package com.drinkindev.moviedataanalysis.module.analytics.entity;

import lombok.Data;

@Data
public class OverviewMetricsProjection {

    private Long totalMovies;

    private Long totalUsers;

    private Long totalReviews;

    private Long totalRatings;

    private Long activeUsers;
}

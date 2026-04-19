package com.drinkindev.moviedataanalysis.module.analytics.dto;

public record MovieRankingQuery(String rankType, String timeRange, Integer limit) {
}

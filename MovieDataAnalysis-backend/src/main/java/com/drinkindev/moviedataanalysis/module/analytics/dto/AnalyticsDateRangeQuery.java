package com.drinkindev.moviedataanalysis.module.analytics.dto;

import java.time.LocalDate;

public record AnalyticsDateRangeQuery(LocalDate startDate, LocalDate endDate) {
}

package com.drinkindev.moviedataanalysis.module.analytics.dto;

import java.time.LocalDate;

public record ReleaseTrendQuery(String granularity, LocalDate startDate, LocalDate endDate, Boolean groupByGenre) {
}

package com.drinkindev.moviedataanalysis.module.analytics.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.module.analytics.dto.AnalyticsDateRangeQuery;
import com.drinkindev.moviedataanalysis.module.analytics.dto.MovieRankingQuery;
import com.drinkindev.moviedataanalysis.module.analytics.dto.ReleaseTrendQuery;
import com.drinkindev.moviedataanalysis.module.analytics.service.AnalyticsService;
import com.drinkindev.moviedataanalysis.module.analytics.vo.GenreDistributionVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.MovieRankingItemVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.MovieSentimentVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.OverviewMetricsVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.SentimentSummaryVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.TrendPointVO;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/overview")
    public ApiResponse<OverviewMetricsVO> getOverview(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(analyticsService.getOverview(new AnalyticsDateRangeQuery(startDate, endDate)));
    }

    @GetMapping("/rankings/movies")
    public ApiResponse<List<MovieRankingItemVO>> listMovieRankings(
            @RequestParam(required = false) String rankType,
            @RequestParam(required = false) String timeRange,
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(analyticsService.listMovieRankings(new MovieRankingQuery(rankType, timeRange, limit)));
    }

    @GetMapping("/distribution/genres")
    public ApiResponse<List<GenreDistributionVO>> listGenreDistribution(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(analyticsService.listGenreDistribution(new AnalyticsDateRangeQuery(startDate, endDate)));
    }

    @GetMapping("/trends/releases")
    public ApiResponse<List<TrendPointVO>> listReleaseTrends(
            @RequestParam(required = false) String granularity,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Boolean groupByGenre) {
        return ApiResponse.success(analyticsService.listReleaseTrends(
                new ReleaseTrendQuery(granularity, startDate, endDate, groupByGenre)));
    }

    @GetMapping("/sentiment/summary")
    public ApiResponse<SentimentSummaryVO> getSentimentSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(analyticsService.getSentimentSummary(new AnalyticsDateRangeQuery(startDate, endDate)));
    }

    @GetMapping("/sentiment/movies/{movieId}")
    public ApiResponse<MovieSentimentVO> getMovieSentiment(
            @PathVariable Long movieId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(analyticsService.getMovieSentiment(movieId, new AnalyticsDateRangeQuery(startDate, endDate)));
    }
}

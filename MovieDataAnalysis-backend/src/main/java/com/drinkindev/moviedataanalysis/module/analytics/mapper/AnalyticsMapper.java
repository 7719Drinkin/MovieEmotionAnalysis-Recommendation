package com.drinkindev.moviedataanalysis.module.analytics.mapper;

import com.drinkindev.moviedataanalysis.module.analytics.entity.GenreDistributionProjection;
import com.drinkindev.moviedataanalysis.module.analytics.entity.MovieRankingProjection;
import com.drinkindev.moviedataanalysis.module.analytics.entity.OverviewMetricsProjection;
import com.drinkindev.moviedataanalysis.module.analytics.entity.SentimentStatsProjection;
import com.drinkindev.moviedataanalysis.module.analytics.entity.TrendPointProjection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface AnalyticsMapper {

    OverviewMetricsProjection selectOverview(
            @Param("activeStartAt") LocalDateTime activeStartAt,
            @Param("activeEndAt") LocalDateTime activeEndAt);

    List<MovieRankingProjection> selectMovieRanking(
            @Param("rankType") String rankType,
            @Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt,
            @Param("limit") int limit);

    List<GenreDistributionProjection> selectGenreDistribution(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    List<TrendPointProjection> selectReleaseTrend(
            @Param("granularity") String granularity,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("groupByGenre") boolean groupByGenre);

    SentimentStatsProjection selectSentimentSummary(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    SentimentStatsProjection selectMovieSentiment(
            @Param("movieId") Long movieId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    List<String> selectMovieSentimentKeywords(@Param("movieId") Long movieId, @Param("limit") int limit);
}

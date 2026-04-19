package com.drinkindev.moviedataanalysis.module.analytics.service;

import com.drinkindev.moviedataanalysis.module.analytics.dto.AnalyticsDateRangeQuery;
import com.drinkindev.moviedataanalysis.module.analytics.dto.MovieRankingQuery;
import com.drinkindev.moviedataanalysis.module.analytics.dto.ReleaseTrendQuery;
import com.drinkindev.moviedataanalysis.module.analytics.vo.GenreDistributionVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.MovieRankingItemVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.MovieSentimentVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.OverviewMetricsVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.SentimentSummaryVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.TrendPointVO;
import java.util.List;

public interface AnalyticsService {

    OverviewMetricsVO getOverview(AnalyticsDateRangeQuery query);

    List<MovieRankingItemVO> listMovieRankings(MovieRankingQuery query);

    List<GenreDistributionVO> listGenreDistribution(AnalyticsDateRangeQuery query);

    List<TrendPointVO> listReleaseTrends(ReleaseTrendQuery query);

    SentimentSummaryVO getSentimentSummary(AnalyticsDateRangeQuery query);

    MovieSentimentVO getMovieSentiment(Long movieId, AnalyticsDateRangeQuery query);
}

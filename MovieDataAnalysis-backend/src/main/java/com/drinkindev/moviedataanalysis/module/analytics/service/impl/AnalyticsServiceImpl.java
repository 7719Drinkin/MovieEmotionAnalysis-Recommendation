package com.drinkindev.moviedataanalysis.module.analytics.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.CacheTtlConstants;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.analytics.dto.AnalyticsDateRangeQuery;
import com.drinkindev.moviedataanalysis.module.analytics.dto.MovieRankingQuery;
import com.drinkindev.moviedataanalysis.module.analytics.dto.ReleaseTrendQuery;
import com.drinkindev.moviedataanalysis.module.analytics.entity.GenreDistributionProjection;
import com.drinkindev.moviedataanalysis.module.analytics.entity.MovieRankingProjection;
import com.drinkindev.moviedataanalysis.module.analytics.entity.OverviewMetricsProjection;
import com.drinkindev.moviedataanalysis.module.analytics.entity.SentimentStatsProjection;
import com.drinkindev.moviedataanalysis.module.analytics.entity.TrendPointProjection;
import com.drinkindev.moviedataanalysis.module.analytics.mapper.AnalyticsMapper;
import com.drinkindev.moviedataanalysis.module.analytics.service.AnalyticsService;
import com.drinkindev.moviedataanalysis.module.analytics.vo.GenreDistributionVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.MovieRankingItemVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.MovieSentimentVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.OverviewMetricsVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.SentimentSummaryVO;
import com.drinkindev.moviedataanalysis.module.analytics.vo.TrendPointVO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 50;
    private static final String DEFAULT_RANK_TYPE = "SCORE";
    private static final String DEFAULT_TIME_RANGE = "ALL";
    private static final String DEFAULT_GRANULARITY = "YEAR";
    private static final int SENTIMENT_KEYWORD_LIMIT = 8;

    private final AnalyticsMapper analyticsMapper;
    private final CacheClient cacheClient;

    @Override
    @Transactional(readOnly = true)
    public OverviewMetricsVO getOverview(AnalyticsDateRangeQuery query) {
        AnalyticsDateRangeQuery normalizedQuery = normalizeDateRange(query);
        String cacheKey = RedisKeys.analyticsOverview(dateRangeKey(normalizedQuery));
        OverviewMetricsVO cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        LocalDate activeStartDate = normalizedQuery.startDate() == null ? LocalDate.now() : normalizedQuery.startDate();
        LocalDate activeEndDate = normalizedQuery.endDate() == null ? activeStartDate : normalizedQuery.endDate();
        OverviewMetricsVO overview = toOverviewVO(analyticsMapper.selectOverview(
                activeStartDate.atStartOfDay(),
                activeEndDate.plusDays(1).atStartOfDay()));
        cacheClient.put(cacheKey, overview, CacheTtlConstants.ANALYTICS);
        return overview;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovieRankingItemVO> listMovieRankings(MovieRankingQuery query) {
        String rankType = normalizeRankType(query == null ? null : query.rankType());
        String timeRange = normalizeTimeRange(query == null ? null : query.timeRange());
        int limit = normalizeLimit(query == null ? null : query.limit());
        String cacheKey = RedisKeys.movieRank(rankType, timeRange + ":" + limit);
        List<MovieRankingItemVO> cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        TimeWindow timeWindow = timeWindow(timeRange);
        List<MovieRankingProjection> projections =
                analyticsMapper.selectMovieRanking(rankType, timeWindow.startAt(), timeWindow.endAt(), limit);
        List<MovieRankingItemVO> rankings = toRankingVOs(projections);
        cacheClient.put(cacheKey, rankings, CacheTtlConstants.RANKING);
        return rankings;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GenreDistributionVO> listGenreDistribution(AnalyticsDateRangeQuery query) {
        AnalyticsDateRangeQuery normalizedQuery = normalizeDateRange(query);
        String cacheKey = RedisKeys.analyticsGenreDistribution(dateRangeKey(normalizedQuery));
        List<GenreDistributionVO> cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        List<GenreDistributionVO> distribution = analyticsMapper
                .selectGenreDistribution(normalizedQuery.startDate(), normalizedQuery.endDate())
                .stream()
                .map(this::toGenreDistributionVO)
                .toList();
        cacheClient.put(cacheKey, distribution, CacheTtlConstants.ANALYTICS);
        return distribution;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrendPointVO> listReleaseTrends(ReleaseTrendQuery query) {
        ReleaseTrendQuery normalizedQuery = normalizeReleaseTrendQuery(query);
        String dateKey = dateRangeKey(new AnalyticsDateRangeQuery(normalizedQuery.startDate(), normalizedQuery.endDate()));
        String groupKey = Boolean.TRUE.equals(normalizedQuery.groupByGenre()) ? "genre" : "total";
        String cacheKey = RedisKeys.analyticsReleaseTrend(normalizedQuery.granularity(), dateKey + ":" + groupKey);
        List<TrendPointVO> cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        List<TrendPointVO> trends = analyticsMapper
                .selectReleaseTrend(
                        normalizedQuery.granularity(),
                        normalizedQuery.startDate(),
                        normalizedQuery.endDate(),
                        Boolean.TRUE.equals(normalizedQuery.groupByGenre()))
                .stream()
                .map(this::toTrendPointVO)
                .toList();
        cacheClient.put(cacheKey, trends, CacheTtlConstants.ANALYTICS);
        return trends;
    }

    @Override
    @Transactional(readOnly = true)
    public SentimentSummaryVO getSentimentSummary(AnalyticsDateRangeQuery query) {
        AnalyticsDateRangeQuery normalizedQuery = normalizeDateRange(query);
        String cacheKey = RedisKeys.analyticsSentimentSummary(dateRangeKey(normalizedQuery));
        SentimentSummaryVO cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        SentimentSummaryVO summary = toSentimentSummaryVO(analyticsMapper.selectSentimentSummary(
                normalizedQuery.startDate(),
                normalizedQuery.endDate()));
        cacheClient.put(cacheKey, summary, CacheTtlConstants.ANALYTICS);
        return summary;
    }

    @Override
    @Transactional(readOnly = true)
    public MovieSentimentVO getMovieSentiment(Long movieId, AnalyticsDateRangeQuery query) {
        AnalyticsDateRangeQuery normalizedQuery = normalizeDateRange(query);
        String cacheKey = RedisKeys.analyticsMovieSentiment(movieId, dateRangeKey(normalizedQuery));
        MovieSentimentVO cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        SentimentStatsProjection projection = analyticsMapper.selectMovieSentiment(
                movieId,
                normalizedQuery.startDate(),
                normalizedQuery.endDate());
        if (projection == null || projection.getMovieId() == null) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }
        MovieSentimentVO sentiment = toMovieSentimentVO(
                projection,
                analyticsMapper.selectMovieSentimentKeywords(movieId, SENTIMENT_KEYWORD_LIMIT));
        cacheClient.put(cacheKey, sentiment, CacheTtlConstants.ANALYTICS);
        return sentiment;
    }

    private OverviewMetricsVO toOverviewVO(OverviewMetricsProjection projection) {
        return OverviewMetricsVO.builder()
                .totalMovies(defaultLong(projection.getTotalMovies()))
                .totalUsers(defaultLong(projection.getTotalUsers()))
                .totalReviews(defaultLong(projection.getTotalReviews()))
                .totalRatings(defaultLong(projection.getTotalRatings()))
                .activeUsers(defaultLong(projection.getActiveUsers()))
                .build();
    }

    private List<MovieRankingItemVO> toRankingVOs(List<MovieRankingProjection> projections) {
        return java.util.stream.IntStream.range(0, projections.size())
                .mapToObj(index -> toRankingVO(projections.get(index), index + 1))
                .toList();
    }

    private MovieRankingItemVO toRankingVO(MovieRankingProjection projection, int rank) {
        return MovieRankingItemVO.builder()
                .rank(rank)
                .movieId(projection.getMovieId())
                .title(projection.getTitle())
                .metricValue(projection.getMetricValue())
                .posterUrl(projection.getPosterUrl())
                .build();
    }

    private GenreDistributionVO toGenreDistributionVO(GenreDistributionProjection projection) {
        return GenreDistributionVO.builder()
                .genreId(projection.getGenreId())
                .genreName(projection.getGenreName())
                .movieCount(defaultLong(projection.getMovieCount()))
                .avgScore(projection.getAvgScore())
                .ratio(projection.getRatio())
                .build();
    }

    private TrendPointVO toTrendPointVO(TrendPointProjection projection) {
        return TrendPointVO.builder()
                .axisLabel(projection.getAxisLabel())
                .metricValue(projection.getMetricValue())
                .genreId(projection.getGenreId())
                .genreName(projection.getGenreName())
                .build();
    }

    private SentimentSummaryVO toSentimentSummaryVO(SentimentStatsProjection projection) {
        long total = defaultLong(projection == null ? null : projection.getTotalSampleCount());
        return SentimentSummaryVO.builder()
                .positiveRatio(ratio(defaultLong(projection == null ? null : projection.getPositiveCount()), total))
                .neutralRatio(ratio(defaultLong(projection == null ? null : projection.getNeutralCount()), total))
                .negativeRatio(ratio(defaultLong(projection == null ? null : projection.getNegativeCount()), total))
                .totalSampleCount(total)
                .build();
    }

    private MovieSentimentVO toMovieSentimentVO(SentimentStatsProjection projection, List<String> keywords) {
        long total = defaultLong(projection.getTotalSampleCount());
        return MovieSentimentVO.builder()
                .movieId(projection.getMovieId())
                .title(projection.getTitle())
                .positiveRatio(ratio(defaultLong(projection.getPositiveCount()), total))
                .neutralRatio(ratio(defaultLong(projection.getNeutralCount()), total))
                .negativeRatio(ratio(defaultLong(projection.getNegativeCount()), total))
                .totalSampleCount(total)
                .keywords(keywords == null ? List.of() : keywords)
                .build();
    }

    private AnalyticsDateRangeQuery normalizeDateRange(AnalyticsDateRangeQuery query) {
        if (query == null) {
            return new AnalyticsDateRangeQuery(null, null);
        }
        LocalDate startDate = query.startDate();
        LocalDate endDate = query.endDate();
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            return new AnalyticsDateRangeQuery(endDate, startDate);
        }
        return query;
    }

    private ReleaseTrendQuery normalizeReleaseTrendQuery(ReleaseTrendQuery query) {
        if (query == null) {
            return new ReleaseTrendQuery(DEFAULT_GRANULARITY, null, null, false);
        }
        AnalyticsDateRangeQuery dateRange = normalizeDateRange(
                new AnalyticsDateRangeQuery(query.startDate(), query.endDate()));
        String granularity = "MONTH".equalsIgnoreCase(query.granularity()) ? "MONTH" : DEFAULT_GRANULARITY;
        return new ReleaseTrendQuery(granularity, dateRange.startDate(), dateRange.endDate(), query.groupByGenre());
    }

    private String normalizeRankType(String rankType) {
        if (rankType == null || rankType.isBlank()) {
            return DEFAULT_RANK_TYPE;
        }
        return switch (rankType.trim().toUpperCase()) {
            case "SCORE", "SCORE_COUNT", "HEAT", "FAVORITE_COUNT" -> rankType.trim().toUpperCase();
            default -> DEFAULT_RANK_TYPE;
        };
    }

    private String normalizeTimeRange(String timeRange) {
        if (timeRange == null || timeRange.isBlank()) {
            return DEFAULT_TIME_RANGE;
        }
        return switch (timeRange.trim().toUpperCase()) {
            case "WEEK", "MONTH", "YEAR", "ALL" -> timeRange.trim().toUpperCase();
            default -> DEFAULT_TIME_RANGE;
        };
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null || limit < 1) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }

    private TimeWindow timeWindow(String timeRange) {
        LocalDateTime endAt = LocalDateTime.now();
        return switch (timeRange) {
            case "WEEK" -> new TimeWindow(endAt.minusWeeks(1), endAt);
            case "MONTH" -> new TimeWindow(endAt.minusMonths(1), endAt);
            case "YEAR" -> new TimeWindow(endAt.minusYears(1), endAt);
            default -> new TimeWindow(null, null);
        };
    }

    private String dateRangeKey(AnalyticsDateRangeQuery query) {
        String start = query.startDate() == null ? "all" : query.startDate().toString();
        String end = query.endDate() == null ? "all" : query.endDate().toString();
        return start + ":" + end;
    }

    private Long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal ratio(long count, long total) {
        if (total <= 0) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(count).divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP);
    }

    private record TimeWindow(LocalDateTime startAt, LocalDateTime endAt) {
    }
}

import { http, unwrapResponse } from '@/api/http'
import type {
  AnalyticsDateRangeParams,
  GenreDistributionVO,
  MovieSentimentVO,
  MovieRankingItemVO,
  MovieRankingParams,
  OverviewMetricsVO,
  ReleaseTrendParams,
  SentimentSummaryVO,
  TrendPointVO,
} from '@/types/api'

export function fetchAnalyticsOverview(params: AnalyticsDateRangeParams = {}): Promise<OverviewMetricsVO> {
  return unwrapResponse<OverviewMetricsVO>(http.get('/analytics/overview', { params }))
}

export function fetchMovieRankings(params: MovieRankingParams = {}): Promise<MovieRankingItemVO[]> {
  return unwrapResponse<MovieRankingItemVO[]>(http.get('/analytics/rankings/movies', { params }))
}

export function fetchGenreDistribution(params: AnalyticsDateRangeParams = {}): Promise<GenreDistributionVO[]> {
  return unwrapResponse<GenreDistributionVO[]>(http.get('/analytics/distribution/genres', { params }))
}

export function fetchReleaseTrends(params: ReleaseTrendParams = {}): Promise<TrendPointVO[]> {
  return unwrapResponse<TrendPointVO[]>(http.get('/analytics/trends/releases', { params }))
}

export function fetchSentimentSummary(params: AnalyticsDateRangeParams = {}): Promise<SentimentSummaryVO> {
  return unwrapResponse<SentimentSummaryVO>(http.get('/analytics/sentiment/summary', { params }))
}

export function fetchMovieSentiment(
  movieId: number,
  params: AnalyticsDateRangeParams = {},
): Promise<MovieSentimentVO> {
  return unwrapResponse<MovieSentimentVO>(http.get(`/analytics/sentiment/movies/${movieId}`, { params }))
}

import { http, unwrapResponse } from '@/api/http'
import type {
  PersonalizedRecommendationParams,
  RecommendationFeedbackRequest,
  RecommendationItemVO,
  RecommendationQueryParams,
} from '@/types/api'

export function fetchHotRecommendations(params: RecommendationQueryParams = {}): Promise<RecommendationItemVO[]> {
  return unwrapResponse<RecommendationItemVO[]>(http.get('/recommendations/hot', { params }))
}

export function fetchPersonalizedRecommendations(
  params: PersonalizedRecommendationParams = {},
): Promise<RecommendationItemVO[]> {
  return unwrapResponse<RecommendationItemVO[]>(http.get('/recommendations/personalized', { params }))
}

export function fetchSimilarMovies(movieId: number, params: RecommendationQueryParams = {}): Promise<RecommendationItemVO[]> {
  return unwrapResponse<RecommendationItemVO[]>(http.get(`/recommendations/movies/${movieId}/similar`, { params }))
}

export function submitRecommendationFeedback(payload: RecommendationFeedbackRequest): Promise<void> {
  return unwrapResponse<void>(http.post('/recommendations/feedback', payload))
}

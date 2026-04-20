import { http, unwrapResponse } from '@/api/http'
import type {
  HotReviewParams,
  IdVO,
  PageResponse,
  RatingUpsertRequest,
  RatingVO,
  ReviewCreateRequest,
  ReviewPageParams,
  ReviewVO,
} from '@/types/api'

export function upsertMovieRating(movieId: number, payload: RatingUpsertRequest): Promise<RatingVO> {
  return unwrapResponse<RatingVO>(http.post(`/movies/${movieId}/ratings`, payload))
}

export function fetchMovieReviews(movieId: number, params: ReviewPageParams = {}): Promise<PageResponse<ReviewVO>> {
  return unwrapResponse<PageResponse<ReviewVO>>(http.get(`/movies/${movieId}/reviews`, { params }))
}

export function createMovieReview(movieId: number, payload: ReviewCreateRequest): Promise<IdVO> {
  return unwrapResponse<IdVO>(http.post(`/movies/${movieId}/reviews`, payload))
}

export function fetchHotReviews(params: HotReviewParams = {}): Promise<ReviewVO[]> {
  return unwrapResponse<ReviewVO[]>(http.get('/reviews/hot', { params }))
}

export function likeReview(reviewId: number): Promise<void> {
  return unwrapResponse<void>(http.post(`/reviews/${reviewId}/likes`))
}

export function unlikeReview(reviewId: number): Promise<void> {
  return unwrapResponse<void>(http.delete(`/reviews/${reviewId}/likes`))
}

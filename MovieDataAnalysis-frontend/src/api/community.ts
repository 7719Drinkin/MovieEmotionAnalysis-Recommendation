import { http, unwrapResponse } from '@/api/http'
import type { HotReviewParams, PageResponse, ReviewPageParams, ReviewVO } from '@/types/api'

export function fetchMovieReviews(movieId: number, params: ReviewPageParams = {}): Promise<PageResponse<ReviewVO>> {
  return unwrapResponse<PageResponse<ReviewVO>>(http.get(`/movies/${movieId}/reviews`, { params }))
}

export function fetchHotReviews(params: HotReviewParams = {}): Promise<ReviewVO[]> {
  return unwrapResponse<ReviewVO[]>(http.get('/reviews/hot', { params }))
}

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
  TopicCardVO,
  TopicCommentCreateRequest,
  TopicCommentPageParams,
  TopicCommentUpdateRequest,
  TopicCommentVO,
  TopicCreateRequest,
  TopicDetailVO,
  TopicPageParams,
  TopicUpdateRequest,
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

export function fetchTopics(params: TopicPageParams = {}): Promise<PageResponse<TopicCardVO>> {
  return unwrapResponse<PageResponse<TopicCardVO>>(http.get('/topics', { params }))
}

export function createTopic(payload: TopicCreateRequest): Promise<IdVO> {
  return unwrapResponse<IdVO>(http.post('/topics', payload))
}

export function fetchTopicDetail(topicId: number): Promise<TopicDetailVO> {
  return unwrapResponse<TopicDetailVO>(http.get(`/topics/${topicId}`))
}

export function updateTopic(topicId: number, payload: TopicUpdateRequest): Promise<void> {
  return unwrapResponse<void>(http.put(`/topics/${topicId}`, payload))
}

export function deleteTopic(topicId: number): Promise<void> {
  return unwrapResponse<void>(http.delete(`/topics/${topicId}`))
}

export function fetchTopicComments(
  topicId: number,
  params: TopicCommentPageParams = {},
): Promise<PageResponse<TopicCommentVO>> {
  return unwrapResponse<PageResponse<TopicCommentVO>>(http.get(`/topics/${topicId}/comments`, { params }))
}

export function createTopicComment(topicId: number, payload: TopicCommentCreateRequest): Promise<IdVO> {
  return unwrapResponse<IdVO>(http.post(`/topics/${topicId}/comments`, payload))
}

export function updateTopicComment(
  topicId: number,
  commentId: number,
  payload: TopicCommentUpdateRequest,
): Promise<void> {
  return unwrapResponse<void>(http.put(`/topics/${topicId}/comments/${commentId}`, payload))
}

export function deleteTopicComment(topicId: number, commentId: number): Promise<void> {
  return unwrapResponse<void>(http.delete(`/topics/${topicId}/comments/${commentId}`))
}

export function likeTopic(topicId: number): Promise<void> {
  return unwrapResponse<void>(http.post(`/topics/${topicId}/likes`))
}

export function unlikeTopic(topicId: number): Promise<void> {
  return unwrapResponse<void>(http.delete(`/topics/${topicId}/likes`))
}

export function favoriteTopic(topicId: number): Promise<void> {
  return unwrapResponse<void>(http.post(`/topics/${topicId}/favorites`))
}

export function unfavoriteTopic(topicId: number): Promise<void> {
  return unwrapResponse<void>(http.delete(`/topics/${topicId}/favorites`))
}

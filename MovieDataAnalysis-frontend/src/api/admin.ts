import { http, unwrapResponse } from '@/api/http'
import type {
  AuditActionRequest,
  DataSourceVO,
  EntityId,
  EtlJobCreateRequest,
  EtlJobVO,
  GenreUpsertRequest,
  GenreVO,
  IdVO,
  JobSubmitVO,
  JobLogVO,
  MovieAdminPageParams,
  MovieAdminDetailVO,
  MovieAdminUpsertRequest,
  MovieAdminVO,
  PageResponse,
  ReviewAuditPageParams,
  ReviewAuditVO,
  SourceSyncJobCreateRequest,
  SourceSyncJobDetailVO,
  SourceSyncJobVO,
  TagUpsertRequest,
  TagVO,
  TopicAuditPageParams,
  TopicAuditVO,
  TopicCommentAuditPageParams,
  TopicCommentAuditVO,
  UserAdminDetailVO,
  UserAdminPageParams,
  UserAdminVO,
  UserBehaviorPageParams,
  UserBehaviorVO,
  UserRoleChangeRequest,
  UserStatusChangeRequest,
} from '@/types/api'

export function fetchDataSources(): Promise<PageResponse<DataSourceVO>> {
  return unwrapResponse<PageResponse<DataSourceVO>>(http.get('/admin/data-sources', { params: { pageNo: 1, pageSize: 20 } }))
}

export function fetchSourceSyncJobs(): Promise<PageResponse<SourceSyncJobVO>> {
  return unwrapResponse<PageResponse<SourceSyncJobVO>>(http.get('/admin/source-sync-jobs', { params: { pageNo: 1, pageSize: 10 } }))
}

export function fetchEtlJobs(): Promise<PageResponse<EtlJobVO>> {
  return unwrapResponse<PageResponse<EtlJobVO>>(
    http.get('/admin/etl-jobs', { params: { pageNo: 1, pageSize: 10 } }),
  )
}

export function createSourceSyncJob(payload: SourceSyncJobCreateRequest): Promise<JobSubmitVO> {
  return unwrapResponse<JobSubmitVO>(http.post('/admin/source-sync-jobs', payload))
}

export function createEtlJob(payload: EtlJobCreateRequest): Promise<JobSubmitVO> {
  return unwrapResponse<JobSubmitVO>(http.post('/admin/etl-jobs', payload))
}

export function fetchSourceSyncJobDetail(jobId: number): Promise<SourceSyncJobDetailVO> {
  return unwrapResponse<SourceSyncJobDetailVO>(http.get(`/admin/source-sync-jobs/${jobId}`))
}

export function fetchSourceSyncJobLogs(jobId: number, pageNo = 1, pageSize = 30): Promise<PageResponse<JobLogVO>> {
  return unwrapResponse<PageResponse<JobLogVO>>(
    http.get(`/admin/source-sync-jobs/${jobId}/logs`, { params: { pageNo, pageSize } }),
  )
}

export function stopSourceSyncJob(jobId: number): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/source-sync-jobs/${jobId}/stop`))
}

export function retrySourceSyncJob(jobId: number): Promise<JobSubmitVO> {
  return unwrapResponse<JobSubmitVO>(http.post(`/admin/source-sync-jobs/${jobId}/retry`))
}

export function fetchReviewAudits(params: ReviewAuditPageParams = {}): Promise<PageResponse<ReviewAuditVO>> {
  return unwrapResponse<PageResponse<ReviewAuditVO>>(
    http.get('/admin/reviews', { params: { pageNo: 1, pageSize: 10, ...params } }),
  )
}

export function approveReview(reviewId: number, payload: AuditActionRequest = {}): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/reviews/${reviewId}/approve`, payload))
}

export function rejectReview(reviewId: number, payload: AuditActionRequest = {}): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/reviews/${reviewId}/reject`, payload))
}

export function deleteReview(reviewId: number, payload: AuditActionRequest = {}): Promise<void> {
  return unwrapResponse<void>(http.delete(`/admin/reviews/${reviewId}`, { data: payload }))
}

export function fetchTopicAudits(params: TopicAuditPageParams = {}): Promise<PageResponse<TopicAuditVO>> {
  return unwrapResponse<PageResponse<TopicAuditVO>>(
    http.get('/admin/topics', { params: { pageNo: 1, pageSize: 10, ...params } }),
  )
}

export function approveTopic(topicId: EntityId, payload: AuditActionRequest = {}): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/topics/${topicId}/approve`, payload))
}

export function rejectTopic(topicId: EntityId, payload: AuditActionRequest = {}): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/topics/${topicId}/reject`, payload))
}

export function deleteTopic(topicId: EntityId, payload: AuditActionRequest = {}): Promise<void> {
  return unwrapResponse<void>(http.delete(`/admin/topics/${topicId}`, { data: payload }))
}

export function fetchTopicCommentAudits(
  params: TopicCommentAuditPageParams = {},
): Promise<PageResponse<TopicCommentAuditVO>> {
  return unwrapResponse<PageResponse<TopicCommentAuditVO>>(
    http.get('/admin/topic-comments', { params: { pageNo: 1, pageSize: 10, ...params } }),
  )
}

export function approveTopicComment(commentId: EntityId, payload: AuditActionRequest = {}): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/topic-comments/${commentId}/approve`, payload))
}

export function rejectTopicComment(commentId: EntityId, payload: AuditActionRequest = {}): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/topic-comments/${commentId}/reject`, payload))
}

export function deleteTopicComment(commentId: EntityId, payload: AuditActionRequest = {}): Promise<void> {
  return unwrapResponse<void>(http.delete(`/admin/topic-comments/${commentId}`, { data: payload }))
}

export function fetchAdminUsers(params: UserAdminPageParams = {}): Promise<PageResponse<UserAdminVO>> {
  return unwrapResponse<PageResponse<UserAdminVO>>(
    http.get('/admin/users', { params: { pageNo: 1, pageSize: 10, ...params } }),
  )
}

export function fetchAdminUserDetail(userId: EntityId): Promise<UserAdminDetailVO> {
  return unwrapResponse<UserAdminDetailVO>(http.get(`/admin/users/${userId}`))
}

export function enableAdminUser(userId: EntityId, payload: UserStatusChangeRequest = {}): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/users/${userId}/enable`, payload))
}

export function disableAdminUser(userId: EntityId, payload: UserStatusChangeRequest = {}): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/users/${userId}/disable`, payload))
}

export function changeAdminUserRole(userId: EntityId, payload: UserRoleChangeRequest): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/users/${userId}/role`, payload))
}

export function fetchAdminUserBehaviors(
  userId: EntityId,
  params: UserBehaviorPageParams = {},
): Promise<PageResponse<UserBehaviorVO>> {
  return unwrapResponse<PageResponse<UserBehaviorVO>>(
    http.get(`/admin/users/${userId}/behaviors`, { params: { pageNo: 1, pageSize: 10, ...params } }),
  )
}

export function fetchAdminMovies(params: MovieAdminPageParams = {}): Promise<PageResponse<MovieAdminVO>> {
  return unwrapResponse<PageResponse<MovieAdminVO>>(
    http.get('/admin/movies', { params: { pageNo: 1, pageSize: 10, ...params } }),
  )
}

export function fetchAdminMovieDetail(movieId: EntityId): Promise<MovieAdminDetailVO> {
  return unwrapResponse<MovieAdminDetailVO>(http.get(`/admin/movies/${movieId}`))
}

export function createAdminMovie(payload: MovieAdminUpsertRequest): Promise<IdVO> {
  return unwrapResponse<IdVO>(http.post('/admin/movies', payload))
}

export function updateAdminMovie(movieId: EntityId, payload: MovieAdminUpsertRequest): Promise<void> {
  return unwrapResponse<void>(http.put(`/admin/movies/${movieId}`, payload))
}

export function publishAdminMovie(movieId: EntityId): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/movies/${movieId}/publish`))
}

export function offlineAdminMovie(movieId: EntityId): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/movies/${movieId}/offline`))
}

export function deleteAdminMovie(movieId: EntityId): Promise<void> {
  return unwrapResponse<void>(http.delete(`/admin/movies/${movieId}`))
}

export function fetchAdminGenres(): Promise<GenreVO[]> {
  return unwrapResponse<GenreVO[]>(http.get('/admin/genres'))
}

export function createAdminGenre(payload: GenreUpsertRequest): Promise<IdVO> {
  return unwrapResponse<IdVO>(http.post('/admin/genres', payload))
}

export function updateAdminGenre(genreId: EntityId, payload: GenreUpsertRequest): Promise<void> {
  return unwrapResponse<void>(http.put(`/admin/genres/${genreId}`, payload))
}

export function deleteAdminGenre(genreId: EntityId): Promise<void> {
  return unwrapResponse<void>(http.delete(`/admin/genres/${genreId}`))
}

export function refreshAdminGenreCache(): Promise<void> {
  return unwrapResponse<void>(http.post('/admin/genres/refresh-cache'))
}

export function fetchAdminTags(tagType?: string): Promise<TagVO[]> {
  return unwrapResponse<TagVO[]>(http.get('/admin/tags', { params: { tagType: tagType || undefined } }))
}

export function createAdminTag(payload: TagUpsertRequest): Promise<IdVO> {
  return unwrapResponse<IdVO>(http.post('/admin/tags', payload))
}

export function updateAdminTag(tagId: EntityId, payload: TagUpsertRequest): Promise<void> {
  return unwrapResponse<void>(http.put(`/admin/tags/${tagId}`, payload))
}

export function deleteAdminTag(tagId: EntityId): Promise<void> {
  return unwrapResponse<void>(http.delete(`/admin/tags/${tagId}`))
}

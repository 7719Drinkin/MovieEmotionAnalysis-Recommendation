export interface ApiResponse<T> {
  code: string
  message: string
  data: T
  traceId: string
  timestamp: string
}

export type EntityId = string | number

export interface PageResponse<T> {
  pageNo: number
  pageSize: number
  total: number
  totalPages: number
  records: T[]
}

export interface IdVO {
  id: number
}

export interface AuthUserVO {
  userId: number
  username: string
  nickname: string
  avatarUrl?: string | null
  roleCode: string
  status: string
}

export interface TokenPairVO {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
}

export interface LoginResponseVO {
  tokenPair: TokenPairVO
  user: AuthUserVO
}

export interface RegisterRequest {
  username: string
  password: string
  nickname?: string
  email?: string
  phone?: string
}

export interface LoginRequest {
  account: string
  password: string
}

export interface RefreshTokenRequest {
  refreshToken: string
}

export interface UserProfileVO {
  userId: number
  username: string
  nickname: string
  avatarUrl?: string | null
  bio?: string | null
  gender?: string | null
  birthday?: string | null
  email?: string | null
  phone?: string | null
  roleCode: string
  status: string
  favoriteGenres: string[]
  reviewCount: number
  ratingCount: number
  favoriteCount: number
}

export interface UpdateProfileRequest {
  nickname: string
  avatarUrl?: string | null
  bio?: string | null
  gender?: string | null
  birthday?: string | null
  email?: string | null
  phone?: string | null
}

export interface ChangePasswordRequest {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

export interface FavoriteCreateRequest {
  targetType: string
  targetId: number
}

export interface FavoriteDeleteRequest {
  targetType: string
  targetId: number
}

export interface FavoriteItemVO {
  favoriteId: number
  targetType: string
  targetId: number
  title: string
  coverUrl?: string | null
  createdAt: string
}

export interface RecommendationItemVO {
  recommendationId?: number | null
  movieId: number
  title: string
  posterUrl?: string | null
  releaseYear?: number | null
  score: string | number
  avgScore: string | number
  genreNames: string[]
  summary?: string | null
  reason: string
}

export interface RecommendationFeedbackRequest {
  recommendationId?: number | null
  feedbackType: string
  targetMovieId?: number | null
}

export interface RecommendationQueryParams {
  scene?: string
  limit?: number
}

export interface PersonalizedRecommendationParams {
  limit?: number
}

export interface UserReviewVO {
  reviewId: number
  movieId: number
  movieTitle: string
  posterUrl?: string | null
  content: string
  imageUrls: string[]
  score?: string | number | null
  sentimentLabel?: string | null
  likeCount: number
  auditStatus: string
  createdAt: string
  updatedAt: string
}

export interface UserRatingVO {
  ratingId: number
  movieId: number
  movieTitle: string
  posterUrl?: string | null
  score: string | number
  createdAt: string
  updatedAt: string
}

export interface UserReviewPageParams {
  auditStatus?: string
  pageNo?: number
  pageSize?: number
}

export interface FavoritePageParams {
  targetType?: string
  pageNo?: number
  pageSize?: number
}

export interface GenreVO {
  genreId: number
  name: string
  parentId?: number | null
  sortNo?: number | null
}

export interface GenreUpsertRequest {
  name: string
  parentId?: number | null
  sortNo?: number
}

export interface TagVO {
  tagId: number
  name: string
  tagType: string
}

export interface TagUpsertRequest {
  name: string
  tagType: string
}

export interface MovieCardVO {
  movieId: number
  title: string
  posterUrl?: string | null
  releaseYear?: number | null
  avgScore: string | number
  genreNames: string[]
  summary?: string | null
}

export interface MovieDetailVO extends MovieCardVO {
  originalTitle?: string | null
  releaseDate?: string | null
  runtimeMinutes?: number | null
  language?: string | null
  region?: string | null
  scoreCount: number
  tagNames: string[]
  credits: MovieCreditVO[]
  userFavorite: boolean
  userRated: boolean
}

export interface MovieCreditVO {
  personId: number
  personName: string
  relationType: string
  avatarUrl?: string | null
  sortNo?: number | null
}

export interface MovieMediaVO {
  posterUrl?: string | null
  galleryUrls: string[]
}

export interface MoviePageParams {
  keyword?: string
  genreIds?: number
  yearStart?: number
  yearEnd?: number
  scoreMin?: number
  scoreMax?: number
  sortBy?: string
  sortDirection?: string
  pageNo?: number
  pageSize?: number
}

export interface DataSourceVO {
  sourceId: number
  sourceName: string
  sourceType: string
  baseUrl: string
  defaultLanguage: string
  defaultRegion: string
  status: string
  updatedAt: string
}

export interface SourceSyncJobVO {
  jobId: number
  jobName: string
  runId: string
  sourceName: string
  status: string
  progress: number
  startedAt?: string | null
  finishedAt?: string | null
}

export interface JobLogVO {
  logId: number
  runId: string
  traceId: string
  stepNo?: number | null
  logLevel: string
  message: string
  contextJson?: string | null
  createdAt: string
}

export interface SourceSyncJobDetailVO extends SourceSyncJobVO {
  traceId: string
  syncMode: string
  batchSize: number
  priority: number
  taskRemark?: string | null
  successCount: number
  failedCount: number
  errorCode?: string | null
  errorMessage?: string | null
  createdBy?: number | null
  logsPreview: JobLogVO[]
}

export interface JobSubmitVO {
  jobId: number
  runId: string
  status: string
  traceId: string
  acceptedAt: string
  message: string
}

export interface SourceSyncJobCreateRequest {
  sourceId: number
  jobName: string
  syncMode: string
  batchSize?: number
  priority?: number
  taskRemark?: string
}

export interface EtlJobVO {
  jobId: number
  jobName: string
  runId: string
  jobType: string
  status: string
  startedAt?: string | null
  finishedAt?: string | null
}

export interface EtlJobCreateRequest {
  jobName: string
  jobType: string
  sourcePath?: string
  targetTable?: string
  etlConfigJson?: string
  runMode?: string
  batchSize?: number
  forceReanalyze?: boolean
  movieId?: number
}

export interface AnalyticsDateRangeParams {
  startDate?: string
  endDate?: string
}

export interface OverviewMetricsVO {
  totalMovies: number
  totalUsers: number
  totalReviews: number
  totalRatings: number
  activeUsers: number
}

export interface MovieRankingParams {
  rankType?: string
  timeRange?: string
  limit?: number
}

export interface MovieRankingItemVO {
  rank: number
  movieId: number
  title: string
  metricValue: string | number
  posterUrl?: string | null
}

export interface GenreDistributionVO {
  genreId: number
  genreName: string
  movieCount: number
  avgScore: string | number
  ratio: string | number
}

export interface ReleaseTrendParams extends AnalyticsDateRangeParams {
  granularity?: string
  groupByGenre?: boolean
}

export interface TrendPointVO {
  axisLabel: string
  metricValue: string | number
  genreId?: number | null
  genreName?: string | null
}

export interface SentimentSummaryVO {
  positiveRatio: string | number
  neutralRatio: string | number
  negativeRatio: string | number
  totalSampleCount: number
}

export interface MovieSentimentVO extends SentimentSummaryVO {
  movieId: number
  title: string
  keywords: string[]
}

export interface ReviewVO {
  reviewId: number
  movieId: number
  movieTitle?: string | null
  userId: number
  nickname: string
  avatarUrl?: string | null
  content: string
  imageUrls: string[]
  score?: string | number | null
  sentimentLabel?: string | null
  likeCount: number
  likedByCurrentUser: boolean
  createdAt: string
}

export interface RatingUpsertRequest {
  score: number
}

export interface RatingVO {
  ratingId: number
  movieId: number
  userId: number
  score: string | number
  createdAt: string
  updatedAt: string
}

export interface ReviewCreateRequest {
  content: string
  imageUrls?: string[]
  score?: number
}

export interface ReviewPageParams {
  sortType?: string
  pageNo?: number
  pageSize?: number
}

export interface HotReviewParams {
  movieId?: number
  limit?: number
}

export interface TopicCardVO {
  topicId: EntityId
  userId: EntityId
  nickname: string
  avatarUrl?: string | null
  title: string
  summary: string
  imageUrls: string[]
  likeCount: number
  commentCount: number
  favoriteCount: number
  likedByCurrentUser: boolean
  favoritedByCurrentUser: boolean
  createdAt: string
  updatedAt: string
}

export interface TopicDetailVO {
  topicId: EntityId
  userId: EntityId
  nickname: string
  avatarUrl?: string | null
  title: string
  content: string
  imageUrls: string[]
  likeCount: number
  commentCount: number
  favoriteCount: number
  likedByCurrentUser: boolean
  favoritedByCurrentUser: boolean
  createdAt: string
  updatedAt: string
}

export interface TopicCommentVO {
  commentId: EntityId
  topicId: EntityId
  parentCommentId?: EntityId | null
  userId: EntityId
  nickname: string
  avatarUrl?: string | null
  content: string
  imageUrls: string[]
  likeCount: number
  likedByCurrentUser: boolean
  createdAt: string
  updatedAt: string
}

export interface TopicCreateRequest {
  title: string
  content: string
  imageUrls?: string[]
}

export interface TopicUpdateRequest {
  title: string
  content: string
  imageUrls?: string[]
}

export interface TopicCommentCreateRequest {
  parentCommentId?: EntityId | null
  content: string
  imageUrls?: string[]
}

export interface TopicCommentUpdateRequest {
  content: string
  imageUrls?: string[]
}

export interface TopicPageParams {
  pageNo?: number
  pageSize?: number
}

export interface TopicCommentPageParams {
  pageNo?: number
  pageSize?: number
}

export interface ReviewAuditVO {
  reviewId: number
  movieId: number
  movieTitle: string
  userId: number
  username?: string | null
  nickname: string
  avatarUrl?: string | null
  content: string
  imageUrls: string[]
  score?: string | number | null
  sentimentLabel?: string | null
  likeCount: number
  auditStatus: string
  createdAt: string
  updatedAt: string
}

export interface ReviewAuditPageParams {
  auditStatus?: string
  keyword?: string
  movieId?: number
  pageNo?: number
  pageSize?: number
}

export interface TopicAuditVO {
  topicId: EntityId
  userId: EntityId
  username?: string | null
  nickname: string
  avatarUrl?: string | null
  title: string
  content: string
  imageUrls: string[]
  auditStatus: string
  status: string
  likeCount: number
  commentCount: number
  favoriteCount: number
  createdAt: string
  updatedAt: string
}

export interface TopicAuditPageParams {
  auditStatus?: string
  keyword?: string
  userId?: EntityId
  pageNo?: number
  pageSize?: number
}

export interface TopicCommentAuditVO {
  commentId: EntityId
  topicId: EntityId
  topicTitle: string
  parentCommentId?: EntityId | null
  userId: EntityId
  username?: string | null
  nickname: string
  avatarUrl?: string | null
  content: string
  imageUrls: string[]
  auditStatus: string
  likeCount: number
  createdAt: string
  updatedAt: string
}

export interface TopicCommentAuditPageParams {
  auditStatus?: string
  keyword?: string
  userId?: EntityId
  topicId?: EntityId
  pageNo?: number
  pageSize?: number
}

export interface AuditActionRequest {
  auditRemark?: string
}

export interface UserAdminVO {
  userId: EntityId
  username: string
  nickname: string
  avatarUrl?: string | null
  email?: string | null
  phone?: string | null
  roleCode: string
  status: string
  reviewCount: number
  ratingCount: number
  favoriteCount: number
  topicCount: number
  behaviorCount: number
  lastLoginAt?: string | null
  createdAt: string
  updatedAt: string
}

export interface UserAdminDetailVO extends UserAdminVO {
  bio?: string | null
  gender?: string | null
  birthday?: string | null
  favoriteGenres: string[]
}

export interface UserBehaviorVO {
  behaviorId: EntityId
  userId: EntityId
  username?: string | null
  nickname?: string | null
  behaviorType: string
  targetType: string
  targetId?: EntityId | null
  traceId?: string | null
  extraJson?: string | null
  createdAt: string
}

export interface UserAdminPageParams {
  keyword?: string
  status?: string
  roleCode?: string
  pageNo?: number
  pageSize?: number
}

export interface UserBehaviorPageParams {
  behaviorType?: string
  targetType?: string
  pageNo?: number
  pageSize?: number
}

export interface MovieAdminVO {
  movieId: number
  title: string
  releaseYear?: number | null
  status: string
  avgScore: string | number
  updatedAt: string
}

export interface MovieAdminDetailVO {
  movieId: number
  title: string
  originalTitle?: string | null
  summary: string
  posterUrl?: string | null
  releaseDate?: string | null
  runtimeMinutes?: number | null
  language?: string | null
  region?: string | null
  status: string
  directorIds: number[]
  actorIds: number[]
  genreIds: number[]
  tagIds: number[]
  updatedAt: string
}

export interface MovieAdminPageParams {
  keyword?: string
  status?: string
  pageNo?: number
  pageSize?: number
}

export interface MovieAdminUpsertRequest {
  title: string
  originalTitle?: string
  summary: string
  posterUrl?: string
  releaseDate?: string | null
  runtimeMinutes?: number | null
  language?: string
  region?: string
  directorIds?: number[]
  actorIds?: number[]
  genreIds?: number[]
  tagIds?: number[]
  status?: string
}

export interface FileUploadVO {
  fileId: string
  fileName: string
  fileUrl: string
  fileSize: number
  contentType: string
}

export interface UserStatusChangeRequest {
  reason?: string
}

export interface UserRoleChangeRequest {
  targetRole: string
  reason?: string
}

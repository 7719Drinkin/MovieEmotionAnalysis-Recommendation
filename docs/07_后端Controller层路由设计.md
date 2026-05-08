# 后端 Controller 层路由设计

## 1. 路由约定
- 统一前缀：`/api/v1`
- 用户端、管理端、内部回调接口分区明确
- 返回结构统一使用 `ApiResponse<T>`
- 分页统一使用 `pageNo`、`pageSize`
- 管理端接口统一挂在 `/admin`
- Python ETL 内部回调统一挂在 `/internal`
- 已登录接口统一使用 `Authorization: Bearer <accessToken>` 传递 JWT；后端从 Spring Security 上下文解析当前用户。
- 管理端接口要求 JWT 用户角色为 `ADMIN`；普通用户角色为 `USER`。

## 2. 认证与账户路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| POST | `/auth/register` | 公开 | 用户注册 | `RegisterRequest` | `ApiResponse<AuthUserVO>` |
| POST | `/auth/login` | 公开 | 用户登录 | `LoginRequest` | `ApiResponse<LoginResponseVO>` |
| POST | `/auth/refresh` | 刷新令牌 | 刷新登录态 | `RefreshTokenRequest` | `ApiResponse<TokenPairVO>` |
| POST | `/auth/logout` | 已登录 | 退出登录并拉黑当前访问令牌 | `LogoutRequest?` | `ApiResponse<Void>` |
| GET | `/auth/me` | 已登录 | 获取当前 JWT 用户摘要 | 无 | `ApiResponse<AuthUserVO>` |
| GET | `/users/me/profile` | 已登录 | 查询个人资料、偏好和个人统计 | 无 | `ApiResponse<UserProfileVO>` |
| PUT | `/users/me/profile` | 已登录 | 更新个人资料 | `UpdateProfileRequest` | `ApiResponse<UserProfileVO>` |
| PUT | `/users/me/password` | 已登录 | 修改密码 | `ChangePasswordRequest` | `ApiResponse<Void>` |
| POST | `/users/me/avatar` | 已登录 | 上传头像 | `multipart/form-data` | `ApiResponse<FileUploadVO>` |
| POST | `/users/me/cancel` | 已登录 | 注销账号 | `CancelAccountRequest` | `ApiResponse<Void>` |

## 3. 收藏与个人中心路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| GET | `/users/me/reviews` | 已登录 | 查询我的评论和审核状态 | `auditStatus?` `pageNo` `pageSize` | `ApiResponse<PageResponse<UserReviewVO>>` |
| GET | `/users/me/ratings` | 已登录 | 查询我的评分记录 | `pageNo` `pageSize` | `ApiResponse<PageResponse<UserRatingVO>>` |
| GET | `/users/me/favorites` | 已登录 | 查询我的收藏 | `targetType?` `pageNo` `pageSize` | `ApiResponse<PageResponse<FavoriteItemVO>>` |
| POST | `/users/me/favorites` | 已登录 | 新增收藏 | `FavoriteCreateRequest` | `ApiResponse<Void>` |
| DELETE | `/users/me/favorites` | 已登录 | 取消收藏 | `FavoriteDeleteRequest` | `ApiResponse<Void>` |

说明：当前 `/users/me/favorites` 第一版仅管理 `targetType=MOVIE` 电影收藏；话题收藏通过话题路由写入 `favorite_record(targetType=TOPIC)`，电影单收藏会在电影单模块落地后复用同一张表扩展。

## 4. 电影与电影单路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| GET | `/movies` | 公开 | 电影搜索和筛选 | `MoviePageQuery` | `ApiResponse<PageResponse<MovieCardVO>>` |
| GET | `/movies/{movieId}` | 公开 | 获取电影详情 | `movieId` | `ApiResponse<MovieDetailVO>` |
| POST | `/movies/{movieId}/views` | 公开 | 写入电影详情浏览行为 | `movieId` | `ApiResponse<Void>` |
| GET | `/movies/{movieId}/credits` | 公开 | 获取演职员 | `movieId` | `ApiResponse<List<MovieCreditVO>>` |
| GET | `/movies/{movieId}/media` | 公开 | 获取海报和剧照 | `movieId` | `ApiResponse<MovieMediaVO>` |
| GET | `/genres` | 公开 | 获取类型字典 | 无 | `ApiResponse<List<GenreVO>>` |
| GET | `/playlists` | 公开 | 查询电影单列表 | `PlaylistPageQuery` | `ApiResponse<PageResponse<PlaylistCardVO>>` |
| POST | `/playlists` | 已登录 | 创建电影单 | `PlaylistCreateRequest` | `ApiResponse<IdVO>` |
| GET | `/playlists/{playlistId}` | 公开 | 获取电影单详情 | `playlistId` | `ApiResponse<PlaylistDetailVO>` |
| PUT | `/playlists/{playlistId}` | 已登录 | 编辑电影单 | `PlaylistUpdateRequest` | `ApiResponse<Void>` |
| DELETE | `/playlists/{playlistId}` | 已登录 | 删除电影单 | `playlistId` | `ApiResponse<Void>` |
| POST | `/playlists/{playlistId}/movies` | 已登录 | 向电影单添加电影 | `PlaylistItemCreateRequest` | `ApiResponse<Void>` |
| DELETE | `/playlists/{playlistId}/movies/{movieId}` | 已登录 | 从电影单移除电影 | `playlistId` `movieId` | `ApiResponse<Void>` |

## 5. 推荐路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| GET | `/recommendations/hot` | 公开 | 热门推荐 | `scene?` `limit?` | `ApiResponse<List<RecommendationItemVO>>` |
| GET | `/recommendations/personalized` | 已登录 | 个性化推荐 | `limit?` | `ApiResponse<List<RecommendationItemVO>>` |
| GET | `/recommendations/movies/{movieId}/similar` | 公开 | 相似电影推荐 | `movieId` `limit?` | `ApiResponse<List<RecommendationItemVO>>` |
| GET | `/recommendations/playlists/featured` | 公开 | 推荐电影单 | `scene?` `limit?` | `ApiResponse<List<PlaylistCardVO>>` |
| POST | `/recommendations/feedback` | 已登录 | 推荐反馈 | `RecommendationFeedbackRequest` | `ApiResponse<Void>` |

一期实现说明：
- 热门推荐、个性化推荐、相似电影推荐已实现规则推荐第一版，并接入 Redis 缓存。
- 推荐电影单接口保留路由契约，当前在电影单模块未实现前返回空列表。
- 推荐反馈写入 `user_behavior_log`，其中 `EXPOSURE`、`CLICK` 属于被动反馈，默认不立即清理个人推荐缓存。
- 首页推荐卡片和电影详情页相似推荐卡片已接入 `NOT_INTERESTED`、`ALREADY_WATCHED` 主动反馈入口，提交成功后前端从当前推荐列表中移除该电影。
- `NOT_INTERESTED`、`ALREADY_WATCHED`、`FAVORITE` 属于会触发 `rec:user:{userId}:*` 清理的主动反馈。
- 登录态请求热门推荐、个性化推荐、相似推荐时，后端会读取用户历史 `NOT_INTERESTED`、`ALREADY_WATCHED` 反馈并过滤对应电影；公开全局缓存仍只保存候选结果，不保存用户私有过滤结果。

## 6. 数据分析路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| GET | `/analytics/overview` | 公开 | 平台概览指标 | `OverviewQuery` | `ApiResponse<OverviewMetricsVO>` |
| GET | `/analytics/rankings/movies` | 公开 | 电影排行榜 | `MovieRankingQuery` | `ApiResponse<List<MovieRankingItemVO>>` |
| GET | `/analytics/distribution/genres` | 公开 | 类型分布 | `DistributionQuery` | `ApiResponse<List<GenreDistributionVO>>` |
| GET | `/analytics/trends/releases` | 公开 | 上映趋势 | `granularity` `startDate?` `endDate?` `groupByGenre?` | `ApiResponse<List<TrendPointVO>>` |
| GET | `/analytics/distribution/ratings` | 公开 | 评分分布 | `RatingDistributionQuery` | `ApiResponse<List<ScoreBucketVO>>` |
| GET | `/analytics/sentiment/summary` | 公开 | 全站情感分析概览 | `SentimentSummaryQuery` | `ApiResponse<SentimentSummaryVO>` |
| GET | `/analytics/sentiment/movies/{movieId}` | 公开 | 单片情感分析 | `movieId` `dateRange?` | `ApiResponse<MovieSentimentVO>` |
| GET | `/reviews/hot` | 公开 | 热门评论榜 | `HotReviewQuery` | `ApiResponse<List<ReviewVO>>` |

## 7. 评分与评论路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| POST | `/movies/{movieId}/ratings` | 已登录 | 新增或覆盖评分 | `RatingUpsertRequest` | `ApiResponse<RatingVO>` |
| PUT | `/movies/{movieId}/ratings/{ratingId}` | 已登录 | 修改评分 | `RatingUpsertRequest` | `ApiResponse<RatingVO>` |
| DELETE | `/movies/{movieId}/ratings/{ratingId}` | 已登录 | 删除评分 | `movieId` `ratingId` | `ApiResponse<Void>` |
| GET | `/movies/{movieId}/reviews` | 公开 | 评论分页列表 | `ReviewPageQuery` | `ApiResponse<PageResponse<ReviewVO>>` |
| POST | `/movies/{movieId}/reviews` | 已登录 | 发表评论 | `ReviewCreateRequest` | `ApiResponse<IdVO>` |
| PUT | `/movies/{movieId}/reviews/{reviewId}` | 已登录 | 编辑评论 | `ReviewUpdateRequest` | `ApiResponse<Void>` |
| DELETE | `/movies/{movieId}/reviews/{reviewId}` | 已登录 | 删除评论 | `movieId` `reviewId` | `ApiResponse<Void>` |
| POST | `/reviews/{reviewId}/likes` | 已登录 | 点赞评论 | `reviewId` | `ApiResponse<Void>` |
| DELETE | `/reviews/{reviewId}/likes` | 已登录 | 取消点赞评论 | `reviewId` | `ApiResponse<Void>` |

## 8. 话题社区路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| GET | `/topics` | 公开 | 话题列表 | `TopicPageQuery` | `ApiResponse<PageResponse<TopicCardVO>>` |
| POST | `/topics` | 已登录 | 发布话题 | `TopicCreateRequest` | `ApiResponse<IdVO>` |
| GET | `/topics/{topicId}` | 公开 | 话题详情 | `topicId` | `ApiResponse<TopicDetailVO>` |
| PUT | `/topics/{topicId}` | 已登录 | 编辑话题 | `TopicUpdateRequest` | `ApiResponse<Void>` |
| DELETE | `/topics/{topicId}` | 已登录 | 删除话题 | `topicId` | `ApiResponse<Void>` |
| GET | `/topics/{topicId}/comments` | 公开 | 话题回复列表 | `TopicCommentPageQuery` | `ApiResponse<PageResponse<TopicCommentVO>>` |
| POST | `/topics/{topicId}/comments` | 已登录 | 发布回复 | `TopicCommentCreateRequest` | `ApiResponse<IdVO>` |
| PUT | `/topics/{topicId}/comments/{commentId}` | 已登录 | 编辑回复 | `TopicCommentUpdateRequest` | `ApiResponse<Void>` |
| DELETE | `/topics/{topicId}/comments/{commentId}` | 已登录 | 删除回复 | `topicId` `commentId` | `ApiResponse<Void>` |
| POST | `/topics/{topicId}/comments/{commentId}/likes` | 已登录 | 点赞回复 | `topicId` `commentId` | `ApiResponse<Void>` |
| DELETE | `/topics/{topicId}/comments/{commentId}/likes` | 已登录 | 取消点赞回复 | `topicId` `commentId` | `ApiResponse<Void>` |
| POST | `/topics/{topicId}/likes` | 已登录 | 点赞话题 | `topicId` | `ApiResponse<Void>` |
| DELETE | `/topics/{topicId}/likes` | 已登录 | 取消点赞话题 | `topicId` | `ApiResponse<Void>` |
| POST | `/topics/{topicId}/favorites` | 已登录 | 收藏话题 | `topicId` | `ApiResponse<Void>` |
| DELETE | `/topics/{topicId}/favorites` | 已登录 | 取消收藏话题 | `topicId` | `ApiResponse<Void>` |

说明：
- `TopicCreateRequest`、`TopicUpdateRequest`、`TopicCommentCreateRequest`、`TopicCommentUpdateRequest` 当前均支持 `imageUrls`，图片 URL 必须来自 `/files/images`。
- 用户发布或编辑的话题、回复默认进入 `PENDING`，公开查询仅返回 `APPROVED + OPEN` 的话题及 `APPROVED` 的回复。
- 话题收藏复用 `favorite_record`，`targetType=TOPIC`；回复点赞使用 `topic_comment_like`。

## 9. 文件上传路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| POST | `/files/images` | 已登录 | 上传评论图、话题图、电影单封面 | `multipart/form-data` | `ApiResponse<FileUploadVO>` |
| GET | `/files/images/{storedFileName}` | 游客/用户/管理员 | 读取已上传图片 | `storedFileName` | `image/*` |

## 10. 管理端仪表盘与告警路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| GET | `/admin/dashboard/overview` | 管理员 | 管理端业务概览 | `dateRange?` | `ApiResponse<AdminOverviewVO>` |
| GET | `/admin/dashboard/health` | 管理员 | 系统健康指标 | `dateRange?` | `ApiResponse<SystemHealthVO>` |
| GET | `/admin/alerts` | 管理员 | 告警列表 | `status?` `pageNo` `pageSize` | `ApiResponse<PageResponse<AlertVO>>` |
| POST | `/admin/alerts/{alertId}/ack` | 管理员 | 确认告警 | `alertId` | `ApiResponse<Void>` |

## 11. 管理端数据源与同步任务路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| GET | `/admin/data-sources` | 管理员 | 数据源列表 | `keyword?` `status?` `pageNo` `pageSize` | `ApiResponse<PageResponse<DataSourceVO>>` |
| POST | `/admin/data-sources` | 管理员 | 新增数据源 | `DataSourceCreateRequest` | `ApiResponse<IdVO>` |
| PUT | `/admin/data-sources/{sourceId}` | 管理员 | 编辑数据源 | `DataSourceUpdateRequest` | `ApiResponse<Void>` |
| POST | `/admin/data-sources/{sourceId}/enable` | 管理员 | 启用数据源 | `sourceId` | `ApiResponse<Void>` |
| POST | `/admin/data-sources/{sourceId}/disable` | 管理员 | 停用数据源 | `sourceId` | `ApiResponse<Void>` |
| GET | `/admin/source-sync-jobs` | 管理员 | 数据同步任务列表 | `status?` `sourceId?` `pageNo` `pageSize` | `ApiResponse<PageResponse<SourceSyncJobVO>>` |
| POST | `/admin/source-sync-jobs` | 管理员 | 创建并执行数据同步任务 | `SourceSyncJobCreateRequest` | `ApiResponse<JobSubmitVO>` |
| GET | `/admin/source-sync-jobs/{jobId}` | 管理员 | 数据同步任务详情 | `jobId` | `ApiResponse<SourceSyncJobDetailVO>` |
| POST | `/admin/source-sync-jobs/{jobId}/stop` | 管理员 | 停止数据同步任务 | `jobId` | `ApiResponse<Void>` |
| POST | `/admin/source-sync-jobs/{jobId}/retry` | 管理员 | 重试数据同步任务 | `jobId` | `ApiResponse<JobSubmitVO>` |
| GET | `/admin/source-sync-jobs/{jobId}/logs` | 管理员 | 查询数据同步日志 | `jobId` `runId?` `pageNo` `pageSize` | `ApiResponse<PageResponse<JobLogVO>>` |
| GET | `/admin/source-sync-jobs/{jobId}/stream` | 管理员 | SSE 查看实时日志 | `jobId` | `text/event-stream` |

## 12. 管理端 ETL 路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| GET | `/admin/etl-jobs` | 管理员 | ETL 任务列表 | `status?` `jobType?` `pageNo` `pageSize` | `ApiResponse<PageResponse<EtlJobVO>>` |
| POST | `/admin/etl-jobs` | 管理员 | 创建并实时执行 ETL 任务 | `EtlJobCreateRequest` | `ApiResponse<JobSubmitVO>` |
| GET | `/admin/etl-jobs/{jobId}` | 管理员 | ETL 任务详情 | `jobId` | `ApiResponse<EtlJobDetailVO>` |
| POST | `/admin/etl-jobs/{jobId}/run` | 管理员 | 手动执行 ETL | `EtlJobRunRequest` | `ApiResponse<JobSubmitVO>` |
| POST | `/admin/etl-jobs/{jobId}/retry` | 管理员 | 重跑 ETL | `EtlJobRetryRequest` | `ApiResponse<JobSubmitVO>` |
| POST | `/admin/etl-jobs/{jobId}/stop` | 管理员 | 停止 ETL | `jobId` | `ApiResponse<Void>` |
| GET | `/admin/etl-jobs/{jobId}/logs` | 管理员 | 查询 ETL 日志 | `jobId` `runId?` `pageNo` `pageSize` | `ApiResponse<PageResponse<JobLogVO>>` |
| GET | `/admin/etl-jobs/{jobId}/stream` | 管理员 | SSE 查看 ETL 实时日志 | `jobId` | `text/event-stream` |

## 13. 管理端用户、电影、类型、标签路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| GET | `/admin/users` | 管理员 | 用户列表与检索 | `UserAdminPageQuery` | `ApiResponse<PageResponse<UserAdminVO>>` |
| GET | `/admin/users/{userId}` | 管理员 | 用户详情 | `userId` | `ApiResponse<UserAdminDetailVO>` |
| POST | `/admin/users/{userId}/enable` | 管理员 | 启用用户 | `UserStatusChangeRequest` | `ApiResponse<Void>` |
| POST | `/admin/users/{userId}/disable` | 管理员 | 禁用用户 | `UserStatusChangeRequest` | `ApiResponse<Void>` |
| POST | `/admin/users/{userId}/role` | 管理员 | 配置用户角色 | `UserRoleChangeRequest` | `ApiResponse<Void>` |
| GET | `/admin/users/{userId}/behaviors` | 管理员 | 用户行为轨迹 | `BehaviorPageQuery` | `ApiResponse<PageResponse<UserBehaviorVO>>` |
| GET | `/admin/movies` | 管理员 | 电影管理列表 | `MovieAdminPageQuery` | `ApiResponse<PageResponse<MovieAdminVO>>` |
| GET | `/admin/movies/{movieId}` | 管理员 | 电影管理详情，用于编辑回填 | `movieId` | `ApiResponse<MovieAdminDetailVO>` |
| POST | `/admin/movies` | 管理员 | 新增电影 | `MovieAdminUpsertRequest` | `ApiResponse<IdVO>` |
| PUT | `/admin/movies/{movieId}` | 管理员 | 编辑电影 | `MovieAdminUpsertRequest` | `ApiResponse<Void>` |
| POST | `/admin/movies/{movieId}/publish` | 管理员 | 上架电影 | `movieId` | `ApiResponse<Void>` |
| POST | `/admin/movies/{movieId}/offline` | 管理员 | 下架电影 | `movieId` | `ApiResponse<Void>` |
| DELETE | `/admin/movies/{movieId}` | 管理员 | 删除电影 | `movieId` | `ApiResponse<Void>` |
| GET | `/admin/genres` | 管理员 | 类型列表 | 无 | `ApiResponse<List<GenreVO>>` |
| POST | `/admin/genres` | 管理员 | 新增类型 | `GenreUpsertRequest` | `ApiResponse<IdVO>` |
| PUT | `/admin/genres/{genreId}` | 管理员 | 编辑类型 | `GenreUpsertRequest` | `ApiResponse<Void>` |
| DELETE | `/admin/genres/{genreId}` | 管理员 | 删除类型 | `genreId` | `ApiResponse<Void>` |
| GET | `/admin/tags` | 管理员 | 标签列表 | `tagType?` | `ApiResponse<List<TagVO>>` |
| POST | `/admin/tags` | 管理员 | 新增标签 | `TagUpsertRequest` | `ApiResponse<IdVO>` |
| PUT | `/admin/tags/{tagId}` | 管理员 | 编辑标签 | `TagUpsertRequest` | `ApiResponse<Void>` |
| DELETE | `/admin/tags/{tagId}` | 管理员 | 删除标签 | `tagId` | `ApiResponse<Void>` |

## 14. 管理端审核路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| GET | `/admin/reviews` | 管理员 | 评论审核列表 | `ReviewAuditPageQuery` | `ApiResponse<PageResponse<ReviewAuditVO>>` |
| POST | `/admin/reviews/{reviewId}/approve` | 管理员 | 审核通过评论 | `AuditActionRequest` | `ApiResponse<Void>` |
| POST | `/admin/reviews/{reviewId}/reject` | 管理员 | 驳回评论 | `AuditActionRequest` | `ApiResponse<Void>` |
| DELETE | `/admin/reviews/{reviewId}` | 管理员 | 删除评论 | `AuditActionRequest?` | `ApiResponse<Void>` |
| GET | `/admin/topics` | 管理员 | 话题审核列表 | `TopicAuditPageQuery` | `ApiResponse<PageResponse<TopicAuditVO>>` |
| POST | `/admin/topics/{topicId}/approve` | 管理员 | 审核通过话题 | `AuditActionRequest` | `ApiResponse<Void>` |
| POST | `/admin/topics/{topicId}/reject` | 管理员 | 驳回话题 | `AuditActionRequest` | `ApiResponse<Void>` |
| DELETE | `/admin/topics/{topicId}` | 管理员 | 删除话题 | `AuditActionRequest?` | `ApiResponse<Void>` |
| GET | `/admin/topic-comments` | 管理员 | 话题回复审核列表 | `TopicCommentAuditPageQuery` | `ApiResponse<PageResponse<TopicCommentAuditVO>>` |
| POST | `/admin/topic-comments/{commentId}/approve` | 管理员 | 审核通过话题回复 | `AuditActionRequest` | `ApiResponse<Void>` |
| POST | `/admin/topic-comments/{commentId}/reject` | 管理员 | 驳回话题回复 | `AuditActionRequest` | `ApiResponse<Void>` |
| DELETE | `/admin/topic-comments/{commentId}` | 管理员 | 删除话题回复 | `AuditActionRequest?` | `ApiResponse<Void>` |

## 15. 管理端模型训练路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| GET | `/admin/model-configs` | 管理员 | 模型配置列表 | `modelType?` | `ApiResponse<PageResponse<ModelConfigVO>>` |
| POST | `/admin/model-configs` | 管理员 | 新增模型配置 | `ModelConfigUpsertRequest` | `ApiResponse<IdVO>` |
| PUT | `/admin/model-configs/{configId}` | 管理员 | 编辑模型配置 | `ModelConfigUpsertRequest` | `ApiResponse<Void>` |
| GET | `/admin/model-training-jobs` | 管理员 | 训练任务列表 | `status?` `modelType?` `pageNo` `pageSize` | `ApiResponse<PageResponse<ModelTrainingJobVO>>` |
| POST | `/admin/model-training-jobs` | 管理员 | 创建并执行训练任务 | `ModelTrainingJobCreateRequest` | `ApiResponse<JobSubmitVO>` |
| GET | `/admin/model-training-jobs/{jobId}` | 管理员 | 训练任务详情 | `jobId` | `ApiResponse<ModelTrainingJobDetailVO>` |
| POST | `/admin/model-training-jobs/{jobId}/stop` | 管理员 | 停止训练任务 | `jobId` | `ApiResponse<Void>` |
| POST | `/admin/model-training-jobs/{jobId}/retry` | 管理员 | 重试训练任务 | `jobId` | `ApiResponse<JobSubmitVO>` |
| GET | `/admin/model-training-jobs/{jobId}/logs` | 管理员 | 查询训练日志 | `jobId` `runId?` `pageNo` `pageSize` | `ApiResponse<PageResponse<JobLogVO>>` |
| GET | `/admin/model-training-jobs/{jobId}/stream` | 管理员 | SSE 查看训练实时日志 | `jobId` | `text/event-stream` |
| GET | `/admin/model-versions` | 管理员 | 模型版本列表 | `modelType?` | `ApiResponse<PageResponse<ModelVersionVO>>` |
| POST | `/admin/model-versions/{versionId}/publish` | 管理员 | 发布模型版本 | `VersionActionRequest` | `ApiResponse<Void>` |
| POST | `/admin/model-versions/{versionId}/rollback` | 管理员 | 回滚模型版本 | `VersionActionRequest` | `ApiResponse<Void>` |

## 16. 内部回调路由

| Method | Path | 权限 | 说明 | 主要请求参数 | 主要返回 |
| --- | --- | --- | --- | --- | --- |
| POST | `/internal/task-callbacks/source-sync-jobs/{jobId}` | Python ETL 服务 | 回传数据同步任务状态与日志 | `TaskCallbackRequest` | `ApiResponse<Void>` |
| POST | `/internal/task-callbacks/etl-jobs/{jobId}` | Python ETL 服务 | 回传 ETL 状态与质量报告 | `TaskCallbackRequest` | `ApiResponse<Void>` |
| POST | `/internal/task-callbacks/model-training-jobs/{jobId}` | Python ETL 服务 | 回传模型训练结果 | `TaskCallbackRequest` | `ApiResponse<Void>` |

## 17. Controller 拆分建议
- `AuthController`
- `UserController`
- `MovieController`
- `PlaylistController`
- `RecommendationController`
- `AnalyticsController`
- `ReviewController`
- `TopicController`
- `FileController`
- `AdminDashboardController`
- `AdminDataSourceController`
- `AdminSourceSyncJobController`
- `AdminEtlJobController`
- `AdminUserController`
- `AdminMovieController`
- `AdminGenreController`
- `AdminTagController`
- `ReviewAuditAdminController`
- `TopicAuditAdminController`
- `AdminModelController`
- `InternalTaskCallbackController`

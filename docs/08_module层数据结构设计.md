# module 层数据结构设计

## 1. 设计目标
- 为 Spring Boot 业务模块提供稳定的领域对象模型。
- 严格区分实体、聚合根、枚举和接口传输对象。
- 支撑 MyBatis 持久化和 Service 业务编排。

## 2. 公共基类

### 2.1 `BaseEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| createdAt | LocalDateTime | 创建时间 |
| updatedAt | LocalDateTime | 更新时间 |

### 2.2 `OperatorTrace`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| operatorUserId | Long | 操作人 ID |
| operatorRole | String | 操作角色 |
| traceId | String | 链路追踪 ID |

## 3. 聚合根设计

| 聚合根 | 所属模块 | 包含对象 | 说明 |
| --- | --- | --- | --- |
| `UserAggregate` | `module.user` | `UserAccountEntity` `UserProfileEntity` `FavoriteRecordEntity` | 用户账户聚合 |
| `MovieAggregate` | `module.movie` | `MovieEntity` `MovieGenreEntity` `MovieTagEntity` `MoviePersonEntity` `MovieRatingSummaryEntity` | 电影主数据聚合 |
| `PlaylistAggregate` | `module.movie` | `PlaylistEntity` `PlaylistItemEntity` | 电影单聚合 |
| `ReviewAggregate` | `module.community` | `MovieRatingEntity` `MovieReviewEntity` `ReviewMediaEntity` `ReviewLikeEntity` | 评分评论聚合 |
| `TopicAggregate` | `module.community` | `TopicPostEntity` `TopicCommentEntity` `TopicLikeEntity` `TopicPostMediaEntity` `TopicCommentMediaEntity` `TopicCommentLikeEntity` | 话题聚合 |
| `FileAggregate` | `module.file` | `FileResourceEntity` | 上传文件资源聚合 |
| `TaskAggregate` | `module.task` | `DataSourceConfigEntity` `SourceSyncJobEntity` `EtlJobEntity` `TaskJobLogEntity` | 任务聚合 |
| `ModelAggregate` | `module.task` | `ModelConfigEntity` `ModelTrainingJobEntity` `ModelVersionEntity` | 模型配置聚合 |

## 4. 用户模块数据结构

### 4.1 `UserAccountEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 用户 ID |
| username | String | 用户名 |
| passwordHash | String | 密码哈希 |
| email | String | 邮箱 |
| phone | String | 手机号 |
| roleCode | RoleCodeEnum | 角色 |
| status | UserStatusEnum | 状态 |
| lastLoginAt | LocalDateTime | 最后登录时间 |

### 4.2 `UserProfileEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| userId | Long | 用户 ID |
| nickname | String | 昵称 |
| avatarUrl | String | 头像地址 |
| bio | String | 个性签名 |
| gender | GenderEnum | 性别 |
| birthday | LocalDate | 生日 |
| favoriteGenresJson | String | 偏好类型快照 |

### 4.3 `FavoriteRecordEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| userId | Long | 用户 ID |
| targetType | FavoriteTargetTypeEnum | 收藏对象类型 |
| targetId | Long | 目标 ID |

### 4.4 `UserBehaviorLogEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 日志 ID |
| userId | Long | 用户 ID |
| behaviorType | BehaviorTypeEnum | 行为类型 |
| targetType | String | 目标类型 |
| targetId | Long | 目标 ID |
| extraJson | String | 额外上下文 |
| traceId | String | 链路追踪 ID |

## 5. 电影模块数据结构

### 5.1 `MovieEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 电影 ID |
| sourceMovieCode | String | 来源侧编码 |
| title | String | 中文标题 |
| originalTitle | String | 原标题 |
| summary | String | 简介 |
| posterUrl | String | 海报 |
| releaseDate | LocalDate | 上映日期 |
| releaseYear | Integer | 上映年份 |
| runtimeMinutes | Integer | 时长 |
| language | String | 语言 |
| region | String | 地区 |
| status | MovieStatusEnum | 状态 |
| sourceId | Long | 来源配置 ID |

### 5.2 `PersonEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 人物 ID |
| name | String | 姓名 |
| foreignName | String | 外文名 |
| gender | GenderEnum | 性别 |
| birthday | LocalDate | 生日 |
| avatarUrl | String | 头像 |
| profile | String | 简介 |
| status | CommonStatusEnum | 状态 |

### 5.3 `MoviePersonEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| movieId | Long | 电影 ID |
| personId | Long | 人物 ID |
| relationType | MoviePersonRelationEnum | 导演/主演/演员 |
| sortNo | Integer | 展示顺序 |

### 5.4 `GenreEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 类型 ID |
| name | String | 类型名称 |
| parentId | Long | 父类型 ID |
| status | CommonStatusEnum | 状态 |
| sortNo | Integer | 排序值 |

### 5.5 `TagEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 标签 ID |
| name | String | 标签名称 |
| tagType | TagTypeEnum | 标签类型 |
| status | CommonStatusEnum | 状态 |

### 5.6 `MovieGenreEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| movieId | Long | 电影 ID |
| genreId | Long | 类型 ID |

### 5.7 `MovieTagEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| movieId | Long | 电影 ID |
| tagId | Long | 标签 ID |
| weight | BigDecimal | 标签权重 |

### 5.8 `PlaylistEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 电影单 ID |
| creatorUserId | Long | 创建人 |
| title | String | 标题 |
| summary | String | 简介 |
| coverUrl | String | 封面图 |
| sourceType | PlaylistSourceTypeEnum | 平台/用户 |
| auditStatus | AuditStatusEnum | 审核状态 |
| favoriteCount | Integer | 收藏数 |
| status | CommonStatusEnum | 状态 |

### 5.9 `PlaylistItemEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| playlistId | Long | 电影单 ID |
| movieId | Long | 电影 ID |
| sortNo | Integer | 顺序 |

## 6. 评论与社区模块数据结构

### 6.1 `MovieRatingEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 评分 ID |
| movieId | Long | 电影 ID |
| userId | Long | 用户 ID |
| score | BigDecimal | 评分 |
| status | CommonStatusEnum | 状态 |

### 6.2 `MovieRatingSummaryEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| movieId | Long | 电影 ID |
| avgScore | BigDecimal | 平均分 |
| scoreCount | Integer | 评分人数 |
| positiveReviewCount | Integer | 正向评论数 |
| negativeReviewCount | Integer | 负向评论数 |

### 6.3 `MovieReviewEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 评论 ID |
| movieId | Long | 电影 ID |
| userId | Long | 用户 ID |
| score | BigDecimal | 评论附带分值 |
| content | String | 评论正文 |
| sentimentLabel | SentimentLabelEnum | 情感标签 |
| sentimentScore | BigDecimal | 情感分值 |
| sentimentModelName | String | 模型名称 |
| sentimentModelVersion | String | 模型版本 |
| languageCode | String | 语种编码 |
| analyzedAt | LocalDateTime | 分析时间 |
| auditStatus | AuditStatusEnum | 审核状态 |
| likeCount | Integer | 点赞数 |
| replyCount | Integer | 回复数 |

### 6.4 `ReviewMediaEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| reviewId | Long | 评论 ID |
| mediaUrl | String | 图片地址 |
| sortNo | Integer | 顺序 |

### 6.5 `ReviewLikeEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| reviewId | Long | 评论 ID |
| userId | Long | 用户 ID |

### 6.6 `TopicPostEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 话题 ID |
| categoryId | Long | 分类 ID |
| userId | Long | 作者 ID |
| title | String | 标题 |
| content | String | 正文 |
| auditStatus | AuditStatusEnum | 审核状态 |
| likeCount | Integer | 点赞数 |
| commentCount | Integer | 回复数 |
| favoriteCount | Integer | 收藏数 |
| status | TopicStatusEnum | 状态 |

### 6.7 `TopicCommentEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 回复 ID |
| topicId | Long | 话题 ID |
| parentCommentId | Long | 父回复 ID |
| userId | Long | 用户 ID |
| content | String | 正文 |
| auditStatus | AuditStatusEnum | 审核状态 |
| likeCount | Integer | 点赞数 |

### 6.8 `TopicLikeEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| topicId | Long | 话题 ID |
| userId | Long | 用户 ID |

### 6.9 `TopicPostMediaEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| topicId | Long | 话题 ID |
| mediaUrl | String | 图片 URL |
| sortNo | Integer | 排序 |

### 6.10 `TopicCommentMediaEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| commentId | Long | 回复 ID |
| mediaUrl | String | 图片 URL |
| sortNo | Integer | 排序 |

### 6.11 `TopicCommentLikeEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| commentId | Long | 回复 ID |
| userId | Long | 用户 ID |

## 7. 文件模块数据结构

### 7.1 `FileResourceEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 文件 ID |
| ownerUserId | Long | 上传用户 ID |
| originalFileName | String | 原始文件名 |
| storedFileName | String | 存储文件名 |
| fileUrl | String | 对外访问 URL |
| fileSize | Long | 文件大小，单位字节 |
| contentType | String | MIME 类型 |
| fileCategory | String | 文件类别，如 `IMAGE` |
| storageType | String | 存储类型，如 `LOCAL` |
| storagePath | String | 服务端本地存储路径，不对前端暴露 |
| status | String | 状态，如 `ACTIVE` |

## 8. 推荐与分析模块数据结构

### 8.1 `RecommendationResultEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| recommendationType | RecommendationTypeEnum | 推荐类型 |
| sceneCode | String | 场景编码 |
| userId | Long | 用户 ID |
| movieId | Long | 源电影 ID |
| resultJson | String | 推荐结果 JSON |
| reasonJson | String | 推荐理由 JSON |
| version | String | 推荐版本 |
| generatedAt | LocalDateTime | 生成时间 |
| expiredAt | LocalDateTime | 失效时间 |

### 8.2 `DashboardMetricSnapshotEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键 |
| metricCode | String | 指标编码 |
| snapshotDate | LocalDate | 快照日期 |
| metricValue | BigDecimal | 指标值 |
| extraJson | String | 扩展维度 JSON |

## 9. 任务与管理模块数据结构

### 9.1 `DataSourceConfigEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 数据源 ID |
| sourceName | String | 名称 |
| sourceType | SourceTypeEnum | 类型 |
| baseUrl | String | 接口地址 |
| authMode | String | 认证方式 |
| defaultLanguage | String | 默认语言，如 `zh-CN` |
| defaultRegion | String | 默认区域 |
| syncConfigJson | String | 同步参数 |
| status | CommonStatusEnum | 状态 |

### 9.2 `SourceSyncJobEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 任务 ID |
| sourceId | Long | 数据源 ID |
| jobName | String | 名称 |
| runId | String | 运行实例 ID |
| traceId | String | 链路追踪 ID |
| syncMode | SyncModeEnum | 全量/增量 |
| batchSize | Integer | 批次大小 |
| priority | Integer | 优先级 |
| taskRemark | String | 任务备注 |
| status | TaskStatusEnum | 任务状态 |
| progress | Integer | 进度百分比 |
| successCount | Integer | 成功量 |
| failedCount | Integer | 失败量 |
| triggerType | TriggerTypeEnum | 手动/定时 |
| errorCode | String | 错误码 |
| errorMessage | String | 错误摘要 |
| createdBy | Long | 创建人 |
| startedAt | LocalDateTime | 开始时间 |
| finishedAt | LocalDateTime | 结束时间 |

### 9.3 `EtlJobEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 任务 ID |
| parentJobId | Long | 上级模板任务 ID |
| jobName | String | 名称 |
| runId | String | 运行实例 ID |
| traceId | String | 链路追踪 ID |
| jobType | EtlJobTypeEnum | 类型 |
| sourcePath | String | 输入路径 |
| targetTable | String | 目标表 |
| etlConfigJson | String | 配置 JSON |
| status | TaskStatusEnum | 状态 |
| errorCode | String | 错误码 |
| runMode | RunModeEnum | 运行模式 |
| stepCount | Integer | 总步骤数 |
| successCount | Integer | 成功量 |
| failedCount | Integer | 失败量 |
| qualityReportJson | String | 质量报告 JSON |
| createdBy | Long | 创建人 |
| startedAt | LocalDateTime | 开始时间 |
| finishedAt | LocalDateTime | 结束时间 |

### 9.4 `TaskJobLogEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 日志 ID |
| taskType | TaskTypeEnum | 任务类型 |
| jobId | Long | 任务 ID |
| runId | String | 运行实例 ID |
| traceId | String | 链路追踪 ID |
| stepNo | Integer | 步骤编号 |
| logLevel | LogLevelEnum | 级别 |
| message | String | 内容 |
| contextJson | String | 扩展上下文 |

### 9.5 `ModelConfigEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 配置 ID |
| modelType | ModelTypeEnum | 模型类型 |
| configJson | String | 配置 JSON |
| featureTable | String | 特征表 |
| labelTable | String | 标签表 |
| versionNo | String | 版本号 |

### 9.6 `ModelTrainingJobEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 训练任务 ID |
| runId | String | 运行实例 ID |
| traceId | String | 链路追踪 ID |
| modelType | ModelTypeEnum | 模型类型 |
| configId | Long | 配置 ID |
| configJson | String | 参数快照 |
| status | TaskStatusEnum | 状态 |
| errorCode | String | 错误码 |
| resourceUsageJson | String | 资源使用情况 |
| metricsJson | String | 训练指标 |
| createdBy | Long | 创建人 |
| startedAt | LocalDateTime | 开始时间 |
| finishedAt | LocalDateTime | 结束时间 |

### 9.7 `ModelVersionEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 版本 ID |
| modelType | ModelTypeEnum | 模型类型 |
| versionNo | String | 版本号 |
| artifactPath | String | 产物地址 |
| metricsJson | String | 指标 JSON |
| publishStatus | PublishStatusEnum | 发布状态 |
| publishedAt | LocalDateTime | 发布时间 |

### 9.8 `AuditLogEntity`
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 审计日志 ID |
| operatorUserId | Long | 操作人 |
| operatorRole | String | 角色 |
| actionType | String | 动作类型 |
| targetType | String | 目标类型 |
| targetId | Long | 目标 ID |
| beforeJson | String | 变更前 |
| afterJson | String | 变更后 |
| traceId | String | 链路追踪 ID |

## 9. 核心枚举

| 枚举 | 取值 |
| --- | --- |
| `RoleCodeEnum` | `USER` `ADMIN` |
| `UserStatusEnum` | `ACTIVE` `LOCKED` `DISABLED` `CANCELLED` |
| `MovieStatusEnum` | `DRAFT` `ONLINE` `OFFLINE` `DELETED` |
| `AuditStatusEnum` | `PENDING` `APPROVED` `REJECTED` `DELETED` |
| `TaskStatusEnum` | `PENDING` `RUNNING` `SUCCESS` `FAILED` `STOPPED` |
| `TaskTypeEnum` | `SOURCE_SYNC` `ETL` `MODEL_TRAINING` |
| `FavoriteTargetTypeEnum` | `MOVIE` `PLAYLIST` `TOPIC` |
| `RecommendationTypeEnum` | `HOT` `PERSONAL` `SIMILAR` `PLAYLIST` |
| `BehaviorTypeEnum` | `LOGIN` `VIEW_MOVIE` `RATE` `REVIEW` `FAVORITE` `LIKE_REVIEW` `POST_TOPIC` `RUN_ETL` |
| `ModelTypeEnum` | `HOT_RANK` `PERSONAL_RECOMMEND` `SIMILAR_MOVIE` `SENTIMENT` |
| `SourceTypeEnum` | `TMDB_API` `CUSTOM_API` `FILE_IMPORT` |
| `GenderEnum` | `UNKNOWN` `MALE` `FEMALE` |
| `CommonStatusEnum` | `ENABLED` `DISABLED` `DELETED` |
| `TagTypeEnum` | `STYLE` `THEME` `ERA` `REGION` `CUSTOM` |
| `PlaylistSourceTypeEnum` | `OFFICIAL` `USER` |
| `SentimentLabelEnum` | `POSITIVE` `NEUTRAL` `NEGATIVE` |
| `TopicStatusEnum` | `OPEN` `CLOSED` `DELETED` |
| `MoviePersonRelationEnum` | `DIRECTOR` `STARRING` `ACTOR` `WRITER` |
| `SyncModeEnum` | `FULL` `INCREMENTAL` |
| `TriggerTypeEnum` | `MANUAL` `SCHEDULE` |
| `EtlJobTypeEnum` | `FULL_LOAD` `INCREMENTAL_LOAD` `REBUILD_ADS` `REBUILD_RECOMMEND` |
| `RunModeEnum` | `SYNC_ACCEPT` `ASYNC_EXECUTE` |
| `LogLevelEnum` | `INFO` `WARN` `ERROR` |
| `PublishStatusEnum` | `DRAFT` `ONLINE` `ROLLED_BACK` |

## 10. 约束
- module 层对象不直接返回给前端
- 所有状态、类型、动作都要使用枚举，不允许散落魔法字符串
- 聚合查询读模型单独定义，不污染基础实体
- JSON 扩展字段统一通过工具类或 converter 处理，不在 Controller 手工解析

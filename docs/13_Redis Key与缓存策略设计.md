# Redis Key与缓存策略设计

## 1. 文档目的
本文档用于统一本项目 Redis 的 Key 命名、TTL、缓存对象边界、失效策略和辅助状态使用方式。

本文件细化以下文档：
- [01_软件需求规约.md](E:/python爬虫项目/MovieDataAnalysis/docs/01_软件需求规约.md)
- [02_软件设计文档.md](E:/python爬虫项目/MovieDataAnalysis/docs/02_软件设计文档.md)
- [03_数据库存储设计文档.md](E:/python爬虫项目/MovieDataAnalysis/docs/03_数据库存储设计文档.md)
- [04_后端Spring-Boot开发风格规约.md](E:/python爬虫项目/MovieDataAnalysis/docs/04_后端Spring-Boot开发风格规约.md)

## 2. 与原始需求文档的对齐原则
原始需求文档要求：
- 电影检索、详情、推荐、图表分析要有较快响应
- 管理员可查看任务状态
- 系统需支持监控、限流和高频读场景

因此 Redis 在本项目中的定位是：
- 热点读缓存
- 会话和登录辅助状态
- 幂等、限流、任务互斥辅助状态
- 不是业务真相源

## 3. 使用原则
- 统一采用 `Cache-Aside`
- 业务真相源仍为 MySQL/Hive
- 只缓存高频聚合结果，不缓存不稳定的底层实体明细列表
- 所有 Key 统一由后端缓存组件封装，不允许 Controller 手工拼接
- 所有缓存对象必须带 TTL，禁止永久缓存业务对象

## 4. Key 命名规则

### 4.1 命名格式
- 使用小写英文和冒号分隔
- 格式统一为：`业务域:对象:维度[:附加维度]`

### 4.2 示例
- `movie:detail:550`
- `movie:rank:score:30d`
- `rec:user:10001`
- `dict:genre`
- `analytics:overview:2026-04-16`
- `task:idempotency:admin:source-sync:abc123`

## 5. 一期缓存对象清单

### 5.1 电影与字典缓存

| Key 模式 | 说明 | 建议值结构 | 建议 TTL |
| --- | --- | --- | --- |
| `movie:detail:{movieId}` | 电影详情聚合结果 | `MovieDetailVO` JSON | 30 分钟 |
| `movie:credits:{movieId}` | 演职员列表 | `List<MovieCreditVO>` JSON | 30 分钟 |
| `movie:media:{movieId}` | 海报与剧照 | `MovieMediaVO` JSON | 1 小时 |
| `dict:genre` | 类型字典 | `List<GenreVO>` JSON | 12 小时 |
| `dict:tag` | 标签字典 | `List<TagVO>` JSON | 12 小时 |

### 5.2 搜索与榜单缓存

| Key 模式 | 说明 | 建议值结构 | 建议 TTL |
| --- | --- | --- | --- |
| `movie:search:{queryHash}` | 搜索结果页缓存 | `PageResponse<MovieCardVO>` JSON | 10 分钟 |
| `movie:rank:{rankType}:{timeRange}` | 电影排行榜 | `List<MovieRankingItemVO>` JSON | 30 分钟 |
| `movie:reviews:{movieId}:{sortType}:{pageNo}:{pageSize}` | 单片评论分页 | `PageResponse<ReviewVO>` JSON | 5 分钟 |
| `review:hot:{scope}:{limit}` | 热门评论榜 | `List<ReviewVO>` JSON | 5 分钟 |
| `playlist:featured:{scene}` | 推荐电影单 | `List<PlaylistCardVO>` JSON | 30 分钟 |

说明：
- `queryHash` 必须由查询条件规范化后再哈希
- 搜索结果缓存只用于高频相同查询，不要求强一致

### 5.3 推荐缓存

| Key 模式 | 说明 | 建议值结构 | 建议 TTL |
| --- | --- | --- | --- |
| `rec:hot:{scene}:{limit}` | 热门推荐 | 推荐 ID 列表或 `RecommendationItemVO` 列表 | 30 分钟 |
| `rec:user:{userId}:{limit}` | 用户个性化推荐 | 推荐 ID 列表或 `RecommendationItemVO` 列表 | 30 分钟 |
| `rec:similar:{movieId}:{limit}` | 相似电影推荐 | 推荐 ID 列表或 `RecommendationItemVO` 列表 | 30 分钟 |

推荐：
- Redis 中优先存“ID 列表 + 必要理由摘要”
- 详情信息由后端按 ID 二次聚合，避免推荐缓存过大
- `rec:hot:{scene}:{limit}`、`rec:similar:{movieId}:{limit}` 保存公开候选结果；登录用户的 `NOT_INTERESTED`、`ALREADY_WATCHED` 过滤在服务层返回前完成，不写入全局缓存。
- `rec:user:{userId}:{limit}` 保存已按当前用户主动负反馈过滤后的个性化推荐结果；主动反馈变化后必须清理该用户个人推荐缓存。

### 5.4 分析图表缓存

| Key 模式 | 说明 | 建议值结构 | 建议 TTL |
| --- | --- | --- | --- |
| `analytics:overview:{dateKey}` | 平台概览指标 | `OverviewMetricsVO` JSON | 1 小时 |
| `analytics:genre-distribution:{dateKey}` | 类型分布 | `List<GenreDistributionVO>` JSON | 1 小时 |
| `analytics:release-trend:{granularity}:{dateKey}` | 上映趋势 | `List<TrendPointVO>` JSON | 1 小时 |
| `analytics:rating-distribution:{dateKey}` | 评分分布 | `List<ScoreBucketVO>` JSON | 1 小时 |
| `analytics:sentiment:summary:{dateKey}` | 全站情感摘要 | `SentimentSummaryVO` JSON | 1 小时 |
| `analytics:sentiment:movie:{movieId}:{dateKey}` | 单片情感摘要 | `MovieSentimentVO` JSON | 1 小时 |

### 5.5 登录与安全辅助缓存

| Key 模式 | 说明 | 建议值结构 | 建议 TTL |
| --- | --- | --- | --- |
| `auth:refresh:{tokenId}` | 刷新令牌辅助状态 | token 摘要 | 与刷新令牌同寿命 |
| `auth:blacklist:{tokenId}` | 已失效访问令牌 | `1` | 到令牌自然过期 |
| `auth:login-fail:{account}` | 登录失败计数 | 整数 | 15 分钟 |
| `rate:login:{ip}` | 登录限流计数 | 整数 | 1 分钟 |
| `rate:publish:review:{userId}` | 评论发布限流 | 整数 | 1 分钟 |
| `rate:publish:topic:{userId}` | 话题发布限流 | 整数 | 1 分钟 |

### 5.6 任务型辅助缓存

| Key 模式 | 说明 | 建议值结构 | 建议 TTL |
| --- | --- | --- | --- |
| `task:idempotency:{scope}:{key}` | 任务幂等控制 | `jobId/runId` | 10 分钟 |
| `task:lock:{taskType}:{bizKey}` | 任务互斥锁 | `runId` | 5 分钟，自动续期 |
| `task:progress:{jobId}:{runId}` | 最新进度快照 | 进度 JSON | 2 小时 |
| `task:sse:last:{jobId}:{runId}` | 最近一条 SSE 推送摘要 | 日志/状态 JSON | 30 分钟 |

## 6. 不建议缓存的内容
- 管理员审核列表
- 评论编辑页草稿
- 论坛回复明细的全量列表
- 任务日志全量内容
- 原始 TMDb 响应
- 未设 TTL 的完整 Entity 列表

## 7. 缓存更新策略

### 7.1 电影相关

| 触发动作 | 需要删除的 Key |
| --- | --- |
| 管理员修改电影信息 | `movie:detail:{movieId}` `movie:media:{movieId}` `movie:credits:{movieId}` |
| TMDb 电影详情补全完成 | `movie:detail:{movieId}` `movie:media:{movieId}` `movie:credits:{movieId}` |
| 类型字典刷新 | `dict:genre` |
| 标签字典刷新 | `dict:tag` |

### 7.2 评论评分相关

| 触发动作 | 需要删除的 Key |
| --- | --- |
| 新增/修改评分 | `movie:detail:{movieId}` `movie:search:*` `movie:rank:*` `analytics:overview:*` `analytics:genre-distribution:*` |
| 新增/修改评论 | `movie:reviews:{movieId}:*` `review:hot:*` `analytics:overview:*` `analytics:sentiment:*` `movie:rank:*` |
| 评论点赞/取消点赞 | `movie:reviews:{movieId}:*` `review:hot:*` `movie:rank:*` |
| 评论审核通过/驳回/删除 | `movie:reviews:{movieId}:*` `review:hot:*` `analytics:overview:*` `analytics:sentiment:*` |

### 7.3 推荐相关

| 触发动作 | 需要删除的 Key |
| --- | --- |
| 推荐离线任务完成 | `rec:hot:*` `rec:user:{userId}:*` `rec:similar:{movieId}:*` `playlist:featured:*` |
| 用户收藏或评分变化 | `rec:user:{userId}:*` `rec:hot:*` |
| 用户主动推荐反馈变化 | `rec:user:{userId}:*` |
| 电影评分汇总变化 | `rec:hot:*` `rec:similar:*` |
| 用户详情浏览、推荐曝光、推荐点击 | 只写行为日志，不立即失效推荐缓存 |
| 用户关键行为变更 | `rec:user:{userId}:*` |
| 相似度模型重建完成 | `rec:similar:{movieId}:*` 批量失效 |

### 7.4 分析相关

| 触发动作 | 需要删除的 Key |
| --- | --- |
| ADS 汇总表重建完成 | `analytics:*` 批量按业务前缀失效 |
| 仪表盘快照更新 | `analytics:overview:*` |

## 8. 更新方式

### 8.1 默认策略
- 写 MySQL 成功后删除 Redis
- 下次查询按 Cache-Aside 重建

### 8.2 高风险场景
以下场景可采用“删除缓存 + 延时双删”：
- 电影详情被多个聚合接口复用
- 榜单更新后短时间内访问量高
- 推荐结果刚重建完，缓存穿透风险高

### 8.3 不做的事情
- 不在事务中同步等待 Redis 写入成功才提交业务事务
- 不通过 Redis 回写业务真相数据

## 9. 查询落库与序列化建议
- 缓存值统一使用 JSON 序列化
- 大对象缓存应开启压缩或拆分
- 推荐结果优先存 ID 列表，不直接存完整电影对象数组
- 搜索结果缓存只保存当前页数据，不缓存完整全量命中集合

## 10. Redis 在任务协议中的使用
- `task:idempotency:*` 用于管理员重复点击保护
- `task:lock:*` 用于同一资源互斥任务控制
- `task:progress:*` 用于详情页轮询和 SSE 兜底
- 这些辅助状态的详细协议以 [12_任务协议与错误码规约.md](E:/python爬虫项目/MovieDataAnalysis/docs/12_任务协议与错误码规约.md) 为准

## 11. 监控要求
需要监控以下指标：
- 命中率
- 平均响应时间
- 热 Key 分布
- 大 Key 数量
- 连接数
- 内存使用率
- 过期键速率

建议告警阈值：
- Redis 不可用立即告警
- 命中率持续低于 60% 告警
- 内存使用率高于 80% 告警

## 12. 开发限制
- 不允许在 Controller 直接拼 Redis Key
- 不允许不同模块为同一业务对象定义多套 Key 风格
- 不允许缓存敏感信息明文，如密码、完整令牌、TMDb 凭据
- 不允许把 Redis 当作唯一任务状态存储

## 13. 与其他文档的落地关系
- TMDb 数据同步完成后需要刷新哪些缓存，以 [11_TMDb字段映射与同步策略设计.md](E:/python爬虫项目/MovieDataAnalysis/docs/11_TMDb字段映射与同步策略设计.md) 为准
- 任务幂等、互斥、SSE 进度快照，以 [12_任务协议与错误码规约.md](E:/python爬虫项目/MovieDataAnalysis/docs/12_任务协议与错误码规约.md) 为准

# TMDb字段映射与同步策略设计

## 1. 文档目的
本文档用于细化一期 `TMDb API` 数据接入方案，明确：
- 哪些业务数据从 TMDb 获取
- 哪些业务数据不从 TMDb 获取
- TMDb 字段如何映射到现有 MySQL/Hive 结构
- 数据同步任务如何分层、分批、分频率执行

本文件是对以下文档的补充和细化：
- [01_软件需求规约.md](E:/python爬虫项目/MovieDataAnalysis/docs/01_软件需求规约.md)
- [02_软件设计文档.md](E:/python爬虫项目/MovieDataAnalysis/docs/02_软件设计文档.md)
- [03_数据库存储设计文档.md](E:/python爬虫项目/MovieDataAnalysis/docs/03_数据库存储设计文档.md)
- [07_后端Controller层路由设计.md](E:/python爬虫项目/MovieDataAnalysis/docs/07_后端Controller层路由设计.md)

## 2. 与原始需求文档的对齐原则
原始需求文档《基于Python的电影数据分析与推荐系统的设计与实现 需求文档.docx》的核心要求是：
- 电影信息维护
- 电影检索与筛选
- 热门推荐、个性化推荐、相似电影推荐、电影单推荐
- 核心数据概览、影片洞察、情感分析
- 评论评分、论坛话题、收藏
- 管理员可手动启动数据任务、查看 ETL 状态和日志

因此，一期 TMDb 接入只服务于“电影主数据”相关能力，不替代平台内的互动数据。

## 3. 一期数据边界

### 3.1 从 TMDb 获取的数据
- 电影基础信息
- 电影类型字典
- 演职员信息
- 电影与演职员关系
- 电影海报、剧照、人物头像
- 电影关键词，用于标签补充

### 3.2 不从 TMDb 获取的数据
- 平台用户
- 平台评分
- 平台评论
- 平台论坛话题和回复
- 平台收藏记录
- 平台用户行为日志
- 平台电影单

### 3.3 与分析和推荐的关系
- 电影主数据、类型、演员、导演、关键词由 TMDb 提供。
- 热门推荐、个性化推荐、情感分析、平台榜单中的用户行为指标，仍由平台业务数据产生。
- 情感分析的一期输入以平台内用户评论为主，不以 TMDb 外部评论作为主输入。

## 4. 接入口径
- 一期主要外部数据源固定为 `TMDb API`
- 默认请求语言使用 `language=zh-CN`
- 区域参数默认使用 `region=CN`
- 图片 URL 不直接存 `file_path`，而是通过 TMDb 图像配置标准化为完整 URL 后入库
- Spring Boot 不直接访问 TMDb，由 Python 数据采集与 ETL 服务统一对接

## 5. 资源清单与目标表映射

| 业务对象 | TMDb 资源/端点 | 关键参数 | 同步方式 | 目标表/目标层 |
| --- | --- | --- | --- | --- |
| 图像配置 | `/configuration` | 无 | 全量刷新 | `data_source_config.sync_config_json`、ODS |
| 类型字典 | `/genre/movie/list` | `language=zh-CN` | 全量刷新 | `genre`、`ods_movie_raw` |
| 种子电影列表 | `/movie/popular` `/movie/top_rated` `/movie/now_playing` `/movie/upcoming` `/discover/movie` | `language` `region` `page` | 分页拉取 | ODS、候选电影 ID 列表 |
| 电影详情 | `/movie/{movie_id}` | `language=zh-CN` | 明细补全 | `movie`、`dwd_movie_detail` |
| 演职员关系 | `/movie/{movie_id}/credits` | 无 | 明细补全 | `movie_person`、`person`、`dwd_movie_person_detail` |
| 图片信息 | `/movie/{movie_id}/images` | `include_image_language=zh-CN,null` | 明细补全 | `movie.poster_url`、媒体聚合结果 |
| 关键词 | `/movie/{movie_id}/keywords` | 无 | 明细补全 | `tag`、`movie_tag` |
| 人物详情 | `/person/{person_id}` | `language=zh-CN` | 按需补全 | `person` |

说明：
- 一期不使用 TMDb 的推荐结果端点作为平台正式推荐结果来源。
- 一期不依赖 TMDb 的评论端点构建平台评论、评分或情感分析主流程。

## 6. ID 与主键策略

### 6.1 一期策略
- `movie.id` 一期可直接复用 TMDb `movie_id`
- `person.id` 一期可直接复用 TMDb `person_id`
- `genre.id` 一期可直接复用 TMDb `genre_id`
- `tag.id` 一期优先复用 TMDb `keyword_id`

### 6.2 保留来源字段的原因
- `movie.source_movie_code` 继续保留，存储 TMDb 电影 ID 的字符串形式
- 保留来源编码字段是为了后续兼容多数据源和人工补录场景
- 即使一期主键与 TMDb ID 一致，也不取消来源编码语义

## 7. 字段映射设计

### 7.1 `movie` 表映射

| 目标字段 | TMDb 字段 | 映射规则 |
| --- | --- | --- |
| `id` | `id` | 一期直接复用 TMDb 电影 ID |
| `source_movie_code` | `id` | 转为字符串保存 |
| `title` | `title` | 直接映射 |
| `original_title` | `original_title` | 直接映射 |
| `summary` | `overview` | 为空时允许落空 |
| `poster_url` | `poster_path` | 用图像配置拼接完整 URL |
| `release_date` | `release_date` | 转换为 `date` |
| `release_year` | `release_date` | 截取年份 |
| `runtime_minutes` | `runtime` | 直接映射 |
| `language` | `original_language` | 直接映射 |
| `region` | `production_countries[*].iso_3166_1` | 多值时取主国家并保留扩展信息到 ODS/DWD |
| `status` | 无 | 同步入库默认 `ONLINE`，人工下架后不被同步覆盖 |
| `source_id` | 当前数据源配置 | 由任务上下文填充 |

### 7.2 `person` 表映射

| 目标字段 | TMDb 字段 | 映射规则 |
| --- | --- | --- |
| `id` | `id` | 一期直接复用 TMDb 人物 ID |
| `name` | `name` | 中文环境优先取返回名称 |
| `foreign_name` | `original_name` | 原名保存 |
| `gender` | `gender` | `1=FEMALE` `2=MALE` 其他为 `UNKNOWN` |
| `birthday` | `birthday` | 转换为 `date` |
| `avatar_url` | `profile_path` | 用图像配置拼接完整 URL |
| `profile` | `biography` | 直接映射 |
| `status` | 无 | 默认 `ENABLED` |

### 7.3 `movie_person` 表映射

| 目标字段 | TMDb 来源 | 映射规则 |
| --- | --- | --- |
| `movie_id` | `movie_id` | 当前电影 ID |
| `person_id` | `cast[*].id` / `crew[*].id` | 直接映射 |
| `relation_type` | `crew.job` / `cast.order` | `Director -> DIRECTOR`；编剧相关 -> `WRITER`；演员按排序映射 `STARRING/ACTOR` |
| `sort_no` | `cast.order` 或队列顺序 | 保留展示顺序 |

规则：
- `cast.order <= 2` 可映射为 `STARRING`
- 其他演员映射为 `ACTOR`
- `crew.job=Director` 映射为 `DIRECTOR`
- `crew.department=Writing` 或 `crew.job` 包含 `Writer/Screenplay` 映射为 `WRITER`

### 7.4 `genre` 与 `movie_genre` 表映射

| 目标字段 | TMDb 字段 | 映射规则 |
| --- | --- | --- |
| `genre.id` | `genres[*].id` | 直接复用 |
| `genre.name` | `genres[*].name` | 中文名称 |
| `movie_genre.movie_id` | `movie.id` | 当前电影 ID |
| `movie_genre.genre_id` | `genres[*].id` | 直接映射 |

### 7.5 `tag` 与 `movie_tag` 表映射

| 目标字段 | TMDb 字段 | 映射规则 |
| --- | --- | --- |
| `tag.id` | `keywords[*].id` | 优先复用 TMDb 关键词 ID |
| `tag.name` | `keywords[*].name` | 直接映射 |
| `tag.tag_type` | 无 | 一期统一写入 `THEME` |
| `movie_tag.movie_id` | 当前电影 ID | 直接映射 |
| `movie_tag.tag_id` | `keywords[*].id` | 直接映射 |
| `movie_tag.weight` | 无 | 一期默认 `1.0000` |

说明：
- 一期标签体系先以 TMDb 关键词作为自动标签来源。
- 后续如管理员手工维护标签，可继续写入 `tag` 表，但需与 TMDb 自动标签在 `tag_type` 上区分。

## 8. 图片 URL 标准化规则

### 8.1 标准化公式
- 海报：`secure_base_url + poster_size + poster_path`
- 人物头像：`secure_base_url + profile_size + profile_path`
- 剧照：`secure_base_url + backdrop_size + file_path`

### 8.2 入库规则
- `movie.poster_url` 存标准化后的海报 URL
- `MovieMediaVO.galleryUrls` 使用 ETL 聚合后的剧照 URL 列表
- `person.avatar_url` 存标准化后的头像 URL
- 不在数据库中保存 TMDb 原始 `file_path`

### 8.3 失效与重建
- 当 TMDb 图像配置变化时，允许管理员执行图片 URL 重建任务
- 重建任务不重新抓取电影业务字段，只更新图片类字段

## 9. 同步任务策略

### 9.1 一期推荐的任务类型

| 任务名称建议 | `syncMode` | 说明 |
| --- | --- | --- |
| `TMDB_GENRE_FULL_REFRESH` | `FULL` | 刷新类型字典和图像配置 |
| `TMDB_MOVIE_CATALOG_INIT` | `FULL` | 初始化电影种子列表与详情 |
| `TMDB_MOVIE_CATALOG_INCREMENTAL` | `INCREMENTAL` | 增量刷新热门、上映、发现类电影 |
| `TMDB_MOVIE_DETAIL_ENRICH` | `INCREMENTAL` | 按电影 ID 补全详情、演职员、关键词、图片 |
| `TMDB_PERSON_DETAIL_ENRICH` | `INCREMENTAL` | 按人物 ID 补全生日、简介、头像 |
| `TMDB_IMAGE_URL_REBUILD` | `FULL` | 根据图像配置重建图片 URL |

### 9.2 一期推荐执行顺序
1. 刷新图像配置和类型字典
2. 拉取种子电影列表
3. 根据种子列表补全电影详情
4. 补全演职员、关键词和图片
5. 回写 MySQL 主数据和 Hive 明细层
6. 刷新 Redis 热点详情、字典和榜单缓存

### 9.3 增量口径
- 一期增量不依赖网页抓取时间，而以“任务执行时间窗口 + TMDb 列表接口结果”控制
- 增量任务重点刷新：
  - 热门电影
  - 高分电影
  - 正在上映
  - 即将上映
- 详情补全按电影 ID 去重后执行

## 10. `sync_config_json` 建议结构

```json
{
  "defaultLanguage": "zh-CN",
  "defaultRegion": "CN",
  "seedEndpoints": [
    "movie/popular",
    "movie/top_rated",
    "movie/now_playing",
    "movie/upcoming",
    "discover/movie"
  ],
  "pageLimit": 20,
  "detailConcurrency": 4,
  "includeCredits": true,
  "includeImages": true,
  "includeKeywords": true,
  "includePersonProfile": true,
  "imageLanguage": "zh-CN,null"
}
```

## 11. 不同步 TMDb 评论的说明
- 原始需求文档中的评论、评分、论坛话题，主体都是平台用户行为。
- 平台情感分析也是针对“用户评论”展开，而不是针对第三方站点评论。
- 因此，一期不把 TMDb 评论接口作为平台评论主数据源。
- Hive 中的评论明细、情感宽表、情感摘要，应以平台 `movie_review` 数据抽取结果为准。

## 12. 数据质量与校验规则
- `movie.id`、`person.id`、`genre.id`、`tag.id` 不允许为空
- `title`、`name` 为空的记录不进入正式业务表
- 同一电影多次同步时，按 `updated_at` 和任务时间覆盖
- 图片 URL 生成失败时，允许业务字段先入库，图片字段置空
- 演职员关系必须基于已存在的 `movie` 和 `person`
- 关键词允许为空，不阻塞电影详情入库

## 13. 与其他文档的落地关系
- 数据源与同步任务结构：以 [03_数据库存储设计文档.md](E:/python爬虫项目/MovieDataAnalysis/docs/03_数据库存储设计文档.md) 为准
- 任务调用、回调和错误码：以 [12_任务协议与错误码规约.md](E:/python爬虫项目/MovieDataAnalysis/docs/12_任务协议与错误码规约.md) 为准
- Redis 缓存刷新：以 [13_Redis Key与缓存策略设计.md](E:/python爬虫项目/MovieDataAnalysis/docs/13_Redis Key与缓存策略设计.md) 为准

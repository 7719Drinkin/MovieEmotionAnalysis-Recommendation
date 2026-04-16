# TMDb API 接入说明

## 1. 官方文档
- Getting Started: <https://developer.themoviedb.org/docs/getting-started>
- API Reference: <https://developer.themoviedb.org/reference/getting-started>
- Languages: <https://developer.themoviedb.org/docs/languages>
- Image Basics: <https://developer.themoviedb.org/docs/image-basics>

## 2. 本项目接入口径
- 一期主要外部数据源使用 TMDb API。
- 数据接入不实现网页爬虫，统一通过官方 API 获取。
- 默认请求语言使用 `zh-CN`。
- 电影海报、剧照、人物头像等媒体信息统一保存完整 URL。
- 图片 URL 由 TMDb 图像配置和返回的 `file_path` 组合后标准化入库。

## 3. 鉴权方式
- 推荐优先使用 Bearer Token 方式访问。
- 如需兼容部分接口，也可按官方文档要求使用 API Key。
- 凭据必须通过环境变量或密钥管理系统注入，禁止写入代码仓库、文档仓库或前端代码。

建议环境变量命名：
- `TMDB_BASE_URL`
- `TMDB_IMAGE_BASE_URL`
- `TMDB_BEARER_TOKEN`
- `TMDB_API_KEY`
- `TMDB_DEFAULT_LANGUAGE`

## 4. 开发注意事项
- Spring Boot 不直接拼接 TMDb 请求细节，统一由 Python 数据采集/ETL 服务处理外部数据源访问。
- 业务表不直接保留 TMDb 原始响应结构，必须经过标准化映射。
- 外部接口请求失败时，应保留错误码、请求端点、资源主键和重试信息，便于任务追踪。
- 若 TMDb 图像配置发生变化，应允许通过数据同步任务重新标准化图片 URL。

## 5. 安全说明
- 本文件不再保存任何明文 API Key 或 Bearer Token。
- 若历史版本中出现过明文凭据，应尽快轮换对应凭据。

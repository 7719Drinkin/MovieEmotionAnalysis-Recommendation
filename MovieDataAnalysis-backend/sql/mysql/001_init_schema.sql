-- Active: 1776340651380@@127.0.0.1@3306@movie_data_analysis
-- Movie Data Analysis
-- MySQL 8.0+ initial schema
-- Strategy:
-- 1. Use utf8mb4 everywhere.
-- 2. Keep PK/UK/indexes in schema.
-- 3. Do not enforce foreign keys in phase 1; relationship integrity is maintained by service/ETL layers.

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS user_account (
    id BIGINT NOT NULL COMMENT '用户主键',
    username VARCHAR(64) NOT NULL COMMENT '用户名',
    password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希',
    email VARCHAR(128) NULL COMMENT '邮箱',
    phone VARCHAR(32) NULL COMMENT '手机号',
    role_code VARCHAR(32) NOT NULL COMMENT '角色编码',
    status VARCHAR(32) NOT NULL COMMENT '用户状态',
    last_login_at DATETIME NULL COMMENT '最后登录时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_account_username (username),
    UNIQUE KEY uk_user_account_email (email),
    UNIQUE KEY uk_user_account_phone (phone),
    KEY idx_user_account_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户账户表';

CREATE TABLE IF NOT EXISTS user_profile (
    user_id BIGINT NOT NULL COMMENT '用户ID',
    nickname VARCHAR(64) NOT NULL COMMENT '昵称',
    avatar_url VARCHAR(512) NULL COMMENT '头像地址',
    bio VARCHAR(255) NULL COMMENT '个性签名',
    gender VARCHAR(16) NULL COMMENT '性别',
    birthday DATE NULL COMMENT '生日',
    favorite_genres_json JSON NULL COMMENT '偏好类型快照',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户资料表';

CREATE TABLE IF NOT EXISTS user_behavior_log (
    id BIGINT NOT NULL COMMENT '行为日志主键',
    user_id BIGINT NULL COMMENT '用户ID',
    behavior_type VARCHAR(32) NOT NULL COMMENT '行为类型',
    target_type VARCHAR(32) NOT NULL COMMENT '目标类型',
    target_id BIGINT NULL COMMENT '目标ID',
    trace_id VARCHAR(64) NULL COMMENT '链路追踪ID',
    extra_json JSON NULL COMMENT '扩展数据',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_behavior_user_created (user_id, created_at),
    KEY idx_behavior_target (target_type, target_id),
    KEY idx_behavior_type_created (behavior_type, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户行为日志表';

CREATE TABLE IF NOT EXISTS data_source_config (
    id BIGINT NOT NULL COMMENT '数据源主键',
    source_name VARCHAR(128) NOT NULL COMMENT '数据源名称',
    source_type VARCHAR(32) NOT NULL COMMENT '数据源类型',
    base_url VARCHAR(255) NOT NULL COMMENT '基础URL',
    auth_mode VARCHAR(32) NOT NULL COMMENT '鉴权方式',
    default_language VARCHAR(16) NOT NULL COMMENT '默认语言',
    default_region VARCHAR(16) NOT NULL COMMENT '默认地区',
    sync_config_json JSON NULL COMMENT '同步配置',
    status VARCHAR(32) NOT NULL COMMENT '状态',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_data_source_name (source_name),
    KEY idx_data_source_type_status (source_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='外部数据源配置表';

CREATE TABLE IF NOT EXISTS movie (
    id BIGINT NOT NULL COMMENT '电影主键',
    source_movie_code VARCHAR(128) NOT NULL COMMENT '来源侧电影编码',
    title VARCHAR(256) NOT NULL COMMENT '标题',
    original_title VARCHAR(256) NULL COMMENT '原标题',
    summary TEXT NULL COMMENT '简介',
    poster_url VARCHAR(512) NULL COMMENT '海报地址',
    release_date DATE NULL COMMENT '上映日期',
    release_year INT NULL COMMENT '上映年份',
    runtime_minutes INT NULL COMMENT '时长分钟',
    language VARCHAR(64) NULL COMMENT '语言',
    region VARCHAR(64) NULL COMMENT '地区',
    status VARCHAR(32) NOT NULL COMMENT '电影状态',
    source_id BIGINT NOT NULL COMMENT '来源配置ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_movie_source_code_source (source_movie_code, source_id),
    KEY idx_movie_title (title),
    KEY idx_movie_release_year (release_year),
    KEY idx_movie_status (status),
    KEY idx_movie_source_id (source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电影主数据表';

CREATE TABLE IF NOT EXISTS person (
    id BIGINT NOT NULL COMMENT '人物主键',
    name VARCHAR(128) NOT NULL COMMENT '名称',
    foreign_name VARCHAR(128) NULL COMMENT '外文名',
    gender VARCHAR(16) NULL COMMENT '性别',
    birthday DATE NULL COMMENT '生日',
    avatar_url VARCHAR(512) NULL COMMENT '头像URL',
    profile TEXT NULL COMMENT '人物简介',
    status VARCHAR(32) NOT NULL DEFAULT 'ENABLED' COMMENT '状态',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_person_name (name),
    KEY idx_person_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='人物主数据表';

CREATE TABLE IF NOT EXISTS movie_person (
    id BIGINT NOT NULL COMMENT '关系主键',
    movie_id BIGINT NOT NULL COMMENT '电影ID',
    person_id BIGINT NOT NULL COMMENT '人物ID',
    relation_type VARCHAR(32) NOT NULL COMMENT '关系类型',
    sort_no INT NOT NULL DEFAULT 0 COMMENT '展示顺序',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_movie_person_relation (movie_id, person_id, relation_type),
    KEY idx_movie_person_movie_relation (movie_id, relation_type),
    KEY idx_movie_person_person_relation (person_id, relation_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电影与人物关系表';

CREATE TABLE IF NOT EXISTS genre (
    id BIGINT NOT NULL COMMENT '类型主键',
    name VARCHAR(64) NOT NULL COMMENT '类型名称',
    parent_id BIGINT NULL COMMENT '父级类型ID',
    status VARCHAR(32) NOT NULL DEFAULT 'ENABLED' COMMENT '状态',
    sort_no INT NOT NULL DEFAULT 0 COMMENT '排序号',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_genre_name (name),
    KEY idx_genre_status_sort (status, sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电影类型字典表';

CREATE TABLE IF NOT EXISTS movie_genre (
    id BIGINT NOT NULL COMMENT '关系主键',
    movie_id BIGINT NOT NULL COMMENT '电影ID',
    genre_id BIGINT NOT NULL COMMENT '类型ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_movie_genre (movie_id, genre_id),
    KEY idx_movie_genre_movie (movie_id),
    KEY idx_movie_genre_genre (genre_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电影与类型关系表';

CREATE TABLE IF NOT EXISTS tag (
    id BIGINT NOT NULL COMMENT '标签主键',
    name VARCHAR(128) NOT NULL COMMENT '标签名称',
    tag_type VARCHAR(32) NOT NULL COMMENT '标签类型',
    status VARCHAR(32) NOT NULL DEFAULT 'ENABLED' COMMENT '状态',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tag_name_type (name, tag_type),
    KEY idx_tag_status_type (status, tag_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标签字典表';

CREATE TABLE IF NOT EXISTS movie_tag (
    id BIGINT NOT NULL COMMENT '关系主键',
    movie_id BIGINT NOT NULL COMMENT '电影ID',
    tag_id BIGINT NOT NULL COMMENT '标签ID',
    weight DECIMAL(10,4) NOT NULL DEFAULT 1.0000 COMMENT '标签权重',
    PRIMARY KEY (id),
    UNIQUE KEY uk_movie_tag (movie_id, tag_id),
    KEY idx_movie_tag_movie (movie_id),
    KEY idx_movie_tag_tag (tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电影与标签关系表';

CREATE TABLE IF NOT EXISTS movie_rating (
    id BIGINT NOT NULL COMMENT '评分主键',
    movie_id BIGINT NOT NULL COMMENT '电影ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    score DECIMAL(3,1) NOT NULL COMMENT '评分',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_movie_rating_user_movie (movie_id, user_id),
    KEY idx_movie_rating_movie_status (movie_id, status),
    KEY idx_movie_rating_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电影评分表';

CREATE TABLE IF NOT EXISTS movie_rating_summary (
    movie_id BIGINT NOT NULL COMMENT '电影ID',
    avg_score DECIMAL(4,2) NOT NULL DEFAULT 0.00 COMMENT '平均分',
    score_count INT NOT NULL DEFAULT 0 COMMENT '评分数',
    positive_review_count INT NOT NULL DEFAULT 0 COMMENT '正向评论数',
    negative_review_count INT NOT NULL DEFAULT 0 COMMENT '负向评论数',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (movie_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电影评分汇总表';

CREATE TABLE IF NOT EXISTS movie_review (
    id BIGINT NOT NULL COMMENT '评论主键',
    movie_id BIGINT NOT NULL COMMENT '电影ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    score DECIMAL(3,1) NULL COMMENT '附带评分',
    content TEXT NOT NULL COMMENT '评论内容',
    sentiment_label VARCHAR(16) NULL COMMENT '情感标签',
    sentiment_score DECIMAL(5,4) NULL COMMENT '情感得分',
    sentiment_model_name VARCHAR(64) NULL COMMENT '情感模型名',
    sentiment_model_version VARCHAR(64) NULL COMMENT '情感模型版本',
    language_code VARCHAR(16) NULL COMMENT '语种编码',
    analyzed_at DATETIME NULL COMMENT '情感分析时间',
    audit_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态',
    like_count INT NOT NULL DEFAULT 0 COMMENT '点赞数',
    reply_count INT NOT NULL DEFAULT 0 COMMENT '回复数',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_movie_review_movie_status (movie_id, audit_status, created_at),
    KEY idx_movie_review_user_status (user_id, audit_status),
    KEY idx_movie_review_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电影评论表';

CREATE TABLE IF NOT EXISTS review_media (
    id BIGINT NOT NULL COMMENT '评论媒体主键',
    review_id BIGINT NOT NULL COMMENT '评论ID',
    media_url VARCHAR(512) NOT NULL COMMENT '媒体URL',
    sort_no INT NOT NULL DEFAULT 0 COMMENT '排序',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_review_media_review_sort (review_id, sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论图片表';

CREATE TABLE IF NOT EXISTS file_resource (
    id BIGINT NOT NULL COMMENT '文件资源主键',
    owner_user_id BIGINT NOT NULL COMMENT '上传用户ID',
    original_file_name VARCHAR(255) NOT NULL COMMENT '原始文件名',
    stored_file_name VARCHAR(255) NOT NULL COMMENT '存储文件名',
    file_url VARCHAR(512) NOT NULL COMMENT '对外访问URL',
    file_size BIGINT NOT NULL COMMENT '文件大小，单位字节',
    content_type VARCHAR(100) NOT NULL COMMENT 'MIME类型',
    file_category VARCHAR(32) NOT NULL COMMENT '文件类别',
    storage_type VARCHAR(32) NOT NULL DEFAULT 'LOCAL' COMMENT '存储类型',
    storage_path VARCHAR(512) NOT NULL COMMENT '存储路径',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_file_resource_stored_name (stored_file_name),
    KEY idx_file_resource_owner_created (owner_user_id, created_at),
    KEY idx_file_resource_category_status (file_category, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件资源表';

CREATE TABLE IF NOT EXISTS review_like (
    id BIGINT NOT NULL COMMENT '评论点赞主键',
    review_id BIGINT NOT NULL COMMENT '评论ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_review_like_review_user (review_id, user_id),
    KEY idx_review_like_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论点赞关系表';

CREATE TABLE IF NOT EXISTS playlist (
    id BIGINT NOT NULL COMMENT '电影单主键',
    creator_user_id BIGINT NOT NULL COMMENT '创建者用户ID',
    title VARCHAR(256) NOT NULL COMMENT '标题',
    summary VARCHAR(1000) NULL COMMENT '简介',
    cover_url VARCHAR(512) NULL COMMENT '封面URL',
    source_type VARCHAR(32) NOT NULL COMMENT '来源类型',
    audit_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态',
    favorite_count INT NOT NULL DEFAULT 0 COMMENT '收藏数',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_playlist_creator_status (creator_user_id, status),
    KEY idx_playlist_source_status (source_type, status),
    KEY idx_playlist_audit_status (audit_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电影单表';

CREATE TABLE IF NOT EXISTS playlist_item (
    id BIGINT NOT NULL COMMENT '电影单项目主键',
    playlist_id BIGINT NOT NULL COMMENT '电影单ID',
    movie_id BIGINT NOT NULL COMMENT '电影ID',
    sort_no INT NOT NULL DEFAULT 0 COMMENT '排序号',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_playlist_item (playlist_id, movie_id),
    KEY idx_playlist_item_playlist_sort (playlist_id, sort_no),
    KEY idx_playlist_item_movie (movie_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电影单项目表';

CREATE TABLE IF NOT EXISTS favorite_record (
    id BIGINT NOT NULL COMMENT '收藏主键',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    target_type VARCHAR(32) NOT NULL COMMENT '目标类型',
    target_id BIGINT NOT NULL COMMENT '目标ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_favorite_user_target (user_id, target_type, target_id),
    KEY idx_favorite_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='统一收藏表';

CREATE TABLE IF NOT EXISTS topic_post (
    id BIGINT NOT NULL COMMENT '话题主键',
    category_id BIGINT NULL COMMENT '分类ID',
    user_id BIGINT NOT NULL COMMENT '作者用户ID',
    title VARCHAR(256) NOT NULL COMMENT '标题',
    content TEXT NOT NULL COMMENT '正文',
    audit_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态',
    like_count INT NOT NULL DEFAULT 0 COMMENT '点赞数',
    comment_count INT NOT NULL DEFAULT 0 COMMENT '评论数',
    favorite_count INT NOT NULL DEFAULT 0 COMMENT '收藏数',
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN' COMMENT '状态',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_topic_post_user_status (user_id, status),
    KEY idx_topic_post_audit_status (audit_status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='论坛话题表';

CREATE TABLE IF NOT EXISTS topic_comment (
    id BIGINT NOT NULL COMMENT '话题评论主键',
    topic_id BIGINT NOT NULL COMMENT '话题ID',
    parent_comment_id BIGINT NULL COMMENT '父评论ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    content TEXT NOT NULL COMMENT '评论内容',
    audit_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态',
    like_count INT NOT NULL DEFAULT 0 COMMENT '点赞数',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_topic_comment_topic_created (topic_id, created_at),
    KEY idx_topic_comment_parent (parent_comment_id),
    KEY idx_topic_comment_user_audit (user_id, audit_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='话题评论表';

CREATE TABLE IF NOT EXISTS topic_like (
    id BIGINT NOT NULL COMMENT '话题点赞主键',
    topic_id BIGINT NOT NULL COMMENT '话题ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_topic_like_topic_user (topic_id, user_id),
    KEY idx_topic_like_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='话题点赞关系表';

CREATE TABLE IF NOT EXISTS topic_post_media (
    id BIGINT NOT NULL COMMENT '话题图片主键',
    topic_id BIGINT NOT NULL COMMENT '话题ID',
    media_url VARCHAR(512) NOT NULL COMMENT '图片URL',
    sort_no INT NOT NULL DEFAULT 0 COMMENT '排序号',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_topic_post_media_topic_sort (topic_id, sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='话题图片表';

CREATE TABLE IF NOT EXISTS topic_comment_media (
    id BIGINT NOT NULL COMMENT '话题回复图片主键',
    comment_id BIGINT NOT NULL COMMENT '回复ID',
    media_url VARCHAR(512) NOT NULL COMMENT '图片URL',
    sort_no INT NOT NULL DEFAULT 0 COMMENT '排序号',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_topic_comment_media_comment_sort (comment_id, sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='话题回复图片表';

CREATE TABLE IF NOT EXISTS topic_comment_like (
    id BIGINT NOT NULL COMMENT '话题回复点赞主键',
    comment_id BIGINT NOT NULL COMMENT '回复ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_topic_comment_like_comment_user (comment_id, user_id),
    KEY idx_topic_comment_like_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='话题回复点赞关系表';

CREATE TABLE IF NOT EXISTS recommendation_result (
    id BIGINT NOT NULL COMMENT '推荐结果主键',
    recommendation_type VARCHAR(32) NOT NULL COMMENT '推荐类型',
    scene_code VARCHAR(64) NULL COMMENT '场景编码',
    user_id BIGINT NULL COMMENT '用户ID',
    movie_id BIGINT NULL COMMENT '源电影ID',
    result_json JSON NOT NULL COMMENT '推荐结果JSON',
    reason_json JSON NULL COMMENT '推荐理由JSON',
    version VARCHAR(64) NOT NULL COMMENT '版本号',
    generated_at DATETIME NOT NULL COMMENT '生成时间',
    expired_at DATETIME NULL COMMENT '过期时间',
    PRIMARY KEY (id),
    KEY idx_recommendation_type_scene (recommendation_type, scene_code),
    KEY idx_recommendation_user_type (user_id, recommendation_type),
    KEY idx_recommendation_movie_type (movie_id, recommendation_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='推荐快照结果表';

CREATE TABLE IF NOT EXISTS dashboard_metric_snapshot (
    id BIGINT NOT NULL COMMENT '指标快照主键',
    metric_code VARCHAR(64) NOT NULL COMMENT '指标编码',
    snapshot_date DATE NOT NULL COMMENT '快照日期',
    metric_value DECIMAL(20,4) NOT NULL COMMENT '指标值',
    extra_json JSON NULL COMMENT '扩展信息',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dashboard_metric_snapshot (metric_code, snapshot_date),
    KEY idx_dashboard_snapshot_date (snapshot_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='仪表盘指标快照表';

CREATE TABLE IF NOT EXISTS source_sync_job (
    id BIGINT NOT NULL COMMENT '同步任务主键',
    source_id BIGINT NOT NULL COMMENT '数据源ID',
    job_name VARCHAR(128) NOT NULL COMMENT '任务名称',
    run_id VARCHAR(64) NOT NULL COMMENT '运行实例ID',
    trace_id VARCHAR(64) NOT NULL COMMENT '链路追踪ID',
    sync_mode VARCHAR(32) NOT NULL COMMENT '同步模式',
    batch_size INT NOT NULL DEFAULT 100 COMMENT '批次大小',
    priority INT NOT NULL DEFAULT 5 COMMENT '优先级',
    task_remark VARCHAR(255) NULL COMMENT '备注',
    status VARCHAR(32) NOT NULL COMMENT '状态',
    progress INT NOT NULL DEFAULT 0 COMMENT '进度百分比',
    success_count INT NOT NULL DEFAULT 0 COMMENT '成功数',
    failed_count INT NOT NULL DEFAULT 0 COMMENT '失败数',
    trigger_type VARCHAR(32) NOT NULL COMMENT '触发方式',
    error_code VARCHAR(32) NULL COMMENT '错误码',
    started_at DATETIME NULL COMMENT '开始时间',
    finished_at DATETIME NULL COMMENT '结束时间',
    error_message VARCHAR(500) NULL COMMENT '错误信息',
    created_by BIGINT NULL COMMENT '创建人',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_source_sync_job_run_id (run_id),
    KEY idx_source_sync_job_source_status (source_id, status),
    KEY idx_source_sync_job_trace_id (trace_id),
    KEY idx_source_sync_job_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据源同步任务表';

CREATE TABLE IF NOT EXISTS etl_job (
    id BIGINT NOT NULL COMMENT 'ETL任务主键',
    parent_job_id BIGINT NULL COMMENT '父任务ID',
    job_name VARCHAR(128) NOT NULL COMMENT '任务名称',
    run_id VARCHAR(64) NOT NULL COMMENT '运行实例ID',
    trace_id VARCHAR(64) NOT NULL COMMENT '链路追踪ID',
    job_type VARCHAR(32) NOT NULL COMMENT '任务类型',
    source_path VARCHAR(255) NULL COMMENT '来源路径',
    target_table VARCHAR(128) NULL COMMENT '目标表',
    etl_config_json JSON NULL COMMENT 'ETL配置',
    status VARCHAR(32) NOT NULL COMMENT '状态',
    error_code VARCHAR(32) NULL COMMENT '错误码',
    run_mode VARCHAR(32) NOT NULL COMMENT '运行模式',
    step_count INT NOT NULL DEFAULT 0 COMMENT '步骤数',
    success_count INT NOT NULL DEFAULT 0 COMMENT '成功数',
    failed_count INT NOT NULL DEFAULT 0 COMMENT '失败数',
    quality_report_json JSON NULL COMMENT '质量报告',
    started_at DATETIME NULL COMMENT '开始时间',
    finished_at DATETIME NULL COMMENT '结束时间',
    created_by BIGINT NULL COMMENT '创建人',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_etl_job_run_id (run_id),
    KEY idx_etl_job_parent (parent_job_id),
    KEY idx_etl_job_type_status (job_type, status),
    KEY idx_etl_job_trace_id (trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='ETL任务表';

CREATE TABLE IF NOT EXISTS task_job_log (
    id BIGINT NOT NULL COMMENT '任务日志主键',
    task_type VARCHAR(32) NOT NULL COMMENT '任务类型',
    job_id BIGINT NOT NULL COMMENT '任务ID',
    run_id VARCHAR(64) NOT NULL COMMENT '运行实例ID',
    trace_id VARCHAR(64) NOT NULL COMMENT '链路追踪ID',
    step_no INT NULL COMMENT '步骤号',
    log_level VARCHAR(16) NOT NULL COMMENT '日志级别',
    message VARCHAR(1000) NOT NULL COMMENT '日志内容',
    context_json JSON NULL COMMENT '上下文',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_task_job_log_job_run (job_id, run_id, created_at),
    KEY idx_task_job_log_task_type (task_type, created_at),
    KEY idx_task_job_log_trace_id (trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='统一任务日志表';

CREATE TABLE IF NOT EXISTS model_training_job (
    id BIGINT NOT NULL COMMENT '训练任务主键',
    run_id VARCHAR(64) NOT NULL COMMENT '运行实例ID',
    trace_id VARCHAR(64) NOT NULL COMMENT '链路追踪ID',
    model_type VARCHAR(32) NOT NULL COMMENT '模型类型',
    config_json JSON NULL COMMENT '配置JSON',
    feature_table VARCHAR(128) NULL COMMENT '特征表',
    label_table VARCHAR(128) NULL COMMENT '标签表',
    status VARCHAR(32) NOT NULL COMMENT '状态',
    error_code VARCHAR(32) NULL COMMENT '错误码',
    started_at DATETIME NULL COMMENT '开始时间',
    finished_at DATETIME NULL COMMENT '结束时间',
    resource_usage_json JSON NULL COMMENT '资源占用',
    created_by BIGINT NULL COMMENT '创建人',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_model_training_job_run_id (run_id),
    KEY idx_model_training_job_type_status (model_type, status),
    KEY idx_model_training_job_trace_id (trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='模型训练任务表';

CREATE TABLE IF NOT EXISTS model_version (
    id BIGINT NOT NULL COMMENT '模型版本主键',
    model_type VARCHAR(32) NOT NULL COMMENT '模型类型',
    version_no VARCHAR(64) NOT NULL COMMENT '版本号',
    artifact_path VARCHAR(255) NOT NULL COMMENT '模型产物路径',
    metrics_json JSON NULL COMMENT '指标JSON',
    publish_status VARCHAR(32) NOT NULL COMMENT '发布状态',
    published_at DATETIME NULL COMMENT '发布时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_model_version_type_no (model_type, version_no),
    KEY idx_model_version_publish_status (publish_status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='模型版本表';

CREATE TABLE IF NOT EXISTS audit_log (
    id BIGINT NOT NULL COMMENT '审计日志主键',
    operator_user_id BIGINT NULL COMMENT '操作人用户ID',
    operator_role VARCHAR(32) NOT NULL COMMENT '操作人角色',
    action_type VARCHAR(64) NOT NULL COMMENT '动作类型',
    target_type VARCHAR(32) NOT NULL COMMENT '目标类型',
    target_id BIGINT NULL COMMENT '目标ID',
    before_json JSON NULL COMMENT '变更前快照',
    after_json JSON NULL COMMENT '变更后快照',
    trace_id VARCHAR(64) NULL COMMENT '链路追踪ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_audit_log_operator_created (operator_user_id, created_at),
    KEY idx_audit_log_target (target_type, target_id),
    KEY idx_audit_log_trace_id (trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审计日志表';

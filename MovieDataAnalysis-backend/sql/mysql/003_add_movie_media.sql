-- Adds movie media resources produced by TMDb image synchronization.
-- Run after 001_init_schema.sql and 002_dev_seed.sql.

CREATE TABLE IF NOT EXISTS movie_media (
    id BIGINT NOT NULL COMMENT '电影媒体主键',
    movie_id BIGINT NOT NULL COMMENT '电影ID',
    media_type VARCHAR(32) NOT NULL COMMENT '媒体类型',
    media_url VARCHAR(512) NOT NULL COMMENT '媒体URL',
    sort_no INT NOT NULL DEFAULT 0 COMMENT '排序号',
    status VARCHAR(32) NOT NULL DEFAULT 'ENABLED' COMMENT '状态',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_movie_media_url (movie_id, media_url),
    KEY idx_movie_media_movie_type (movie_id, media_type, status, sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电影媒体资源表';

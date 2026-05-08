SET NAMES utf8mb4;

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

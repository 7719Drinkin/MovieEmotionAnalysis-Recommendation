-- Adds local uploaded file metadata for /api/v1/files/images.
-- Run after 001_init_schema.sql. Existing databases can apply this script independently.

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

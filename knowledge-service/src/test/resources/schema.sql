-- 知识库表
CREATE TABLE IF NOT EXISTS `knowledge_base` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '知识库 ID',
    `name` VARCHAR(255) NOT NULL COMMENT '知识库名称',
    `description` TEXT COMMENT '知识库描述',
    `owner_id` BIGINT NOT NULL COMMENT '所有者 ID',
    `visibility` TINYINT NOT NULL DEFAULT 1 COMMENT '可见性（1-公开，0-私有）',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（1-正常，0-删除）',
    `doc_count` INT NOT NULL DEFAULT 0 COMMENT '文档数量',
    `chunk_count` INT NOT NULL DEFAULT 0 COMMENT '切片数量',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    INDEX `idx_owner_id` (`owner_id`),
    INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库表';

-- 文档表
CREATE TABLE IF NOT EXISTS `document` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '文档 ID',
    `kb_id` BIGINT NOT NULL COMMENT '知识库 ID',
    `name` VARCHAR(255) NOT NULL COMMENT '文档名称',
    `file_path` VARCHAR(500) NOT NULL COMMENT 'MinIO 文件路径',
    `file_size` BIGINT NOT NULL COMMENT '文件大小（字节）',
    `file_type` VARCHAR(50) NOT NULL COMMENT '文件类型',
    `content` LONGTEXT COMMENT '解析后的内容',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '文档状态（PENDING, PROCESSING, COMPLETED, FAILED, DELETED）',
    `uploaded_by` BIGINT NOT NULL COMMENT '上传者 ID',
    `chunk_count` INT NOT NULL DEFAULT 0 COMMENT '切片数量',
    `error_message` TEXT COMMENT '错误信息',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    INDEX `idx_kb_id` (`kb_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_uploaded_by` (`uploaded_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档表';

-- 知识切片表
CREATE TABLE IF NOT EXISTS `knowledge_chunk` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '切片 ID',
    `kb_id` BIGINT NOT NULL COMMENT '知识库 ID',
    `doc_id` BIGINT NOT NULL COMMENT '文档 ID',
    `content` TEXT NOT NULL COMMENT '切片内容',
    `chunk_index` INT NOT NULL COMMENT '切片索引',
    `vector_id` VARCHAR(100) COMMENT '向量 ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    INDEX `idx_kb_id` (`kb_id`),
    INDEX `idx_doc_id` (`doc_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识切片表';

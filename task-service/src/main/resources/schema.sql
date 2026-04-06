-- 异步任务表
CREATE TABLE IF NOT EXISTS `async_task` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '任务 ID',
    `task_type` VARCHAR(50) NOT NULL COMMENT '任务类型（vectorize, rebuild, delete）',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '任务状态（PENDING, RUNNING, COMPLETED, FAILED, CANCELLED）',
    `target_id` BIGINT NOT NULL COMMENT '目标对象 ID（chunkId / docId / kbId）',
    `target_type` VARCHAR(20) NOT NULL COMMENT '目标类型（chunk, document, knowledge_base）',
    `priority` TINYINT NOT NULL DEFAULT 0 COMMENT '优先级（0-普通，1-高）',
    `retry_count` INT NOT NULL DEFAULT 0 COMMENT '重试次数',
    `max_retry` INT NOT NULL DEFAULT 3 COMMENT '最大重试次数',
    `error_message` TEXT COMMENT '错误信息',
    `start_time` DATETIME COMMENT '开始时间',
    `end_time` DATETIME COMMENT '结束时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_task_type` (`task_type`),
    INDEX `idx_target` (`target_type`, `target_id`),
    INDEX `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异步任务表';

-- 为 knowledge_chunk 表添加 vector_id 字段（如果不存在）
ALTER TABLE `knowledge_chunk` 
ADD COLUMN IF NOT EXISTS `vector_id` VARCHAR(100) COMMENT 'Elasticsearch 文档 ID';

CREATE INDEX IF NOT EXISTS `idx_vector_id` ON `knowledge_chunk` (`vector_id`);

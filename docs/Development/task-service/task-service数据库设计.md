# Task Service 数据库设计

## 1. 数据库表概览

Task Service 涉及两个数据源：

- **MySQL**：任务状态管理、元数据存储
- **Elasticsearch**：向量文档存储和检索

## 2. MySQL 表设计

### 2.1 async_task（异步任务表）

用于跟踪所有异步任务的生命周期。

```sql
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
```

**字段说明**：

| 字段 | 类型 | 说明 | 示例 |
|------|------|------|------|
| id | BIGINT | 任务 ID | 1 |
| task_type | VARCHAR(50) | 任务类型 | vectorize |
| status | VARCHAR(20) | 任务状态 | RUNNING |
| target_id | BIGINT | 目标对象 ID | 123 |
| target_type | VARCHAR(20) | 目标类型 | chunk |
| priority | TINYINT | 优先级 | 0 |
| retry_count | INT | 重试次数 | 2 |
| max_retry | INT | 最大重试次数 | 3 |
| error_message | TEXT | 错误信息 | Embedding timeout |
| start_time | DATETIME | 开始时间 | 2024-01-01 10:00:00 |
| end_time | DATETIME | 结束时间 | 2024-01-01 10:00:05 |

**索引设计**：

- `idx_status`：查询特定状态的任务（如查询所有 FAILED 任务）
- `idx_task_type`：按任务类型筛选
- `idx_target`：查询某个对象的所有任务
- `idx_create_time`：按时间范围查询

**状态流转**：

```
PENDING -> RUNNING -> COMPLETED
                  -> FAILED (可重试)
                  -> CANCELLED (用户取消)
```

### 2.2 knowledge_chunk（知识切片表 - 只读访问）

Task Service 需要回写 `vector_id` 字段，但不负责创建和删除该表（由 knowledge-service 管理）。

```sql
-- 该表由 knowledge-service 创建，task-service 只更新 vector_id 字段
ALTER TABLE `knowledge_chunk` 
ADD COLUMN `vector_id` VARCHAR(100) COMMENT 'Elasticsearch 文档 ID';

CREATE INDEX `idx_vector_id` ON `knowledge_chunk` (`vector_id`);
```

**Task Service 的操作**：

- **UPDATE**：向量化成功后更新 `vector_id`
- **SELECT**：重试时查询 chunk 的 content

## 3. Elasticsearch 索引设计

### 3.1 vector_document（向量文档索引）

用于存储文本片段及其向量表示，支持相似度检索。

```json
PUT /vector_document
{
  "settings": {
    "number_of_shards": 3,
    "number_of_replicas": 1,
    "refresh_interval": "5s"
  },
  "mappings": {
    "properties": {
      "id": {
        "type": "keyword"
      },
      "kb_id": {
        "type": "long"
      },
      "doc_id": {
        "type": "long"
      },
      "chunk_id": {
        "type": "long"
      },
      "content": {
        "type": "text",
        "analyzer": "ik_max_word",
        "search_analyzer": "ik_smart"
      },
      "vector": {
        "type": "dense_vector",
        "dims": 768,
        "index": true,
        "similarity": "cosine"
      },
      "metadata": {
        "type": "object",
        "properties": {
          "chunk_index": {
            "type": "integer"
          },
          "file_name": {
            "type": "keyword"
          },
          "page_number": {
            "type": "integer"
          }
        }
      },
      "create_time": {
        "type": "date"
      }
    }
  }
}
```

**字段说明**：

| 字段 | 类型 | 说明 | 用途 |
|------|------|------|------|
| id | keyword | ES 文档 ID | 唯一标识 |
| kb_id | long | 知识库 ID | 过滤检索范围 |
| doc_id | long | 文档 ID | 关联原文档 |
| chunk_id | long | 切片 ID | 关联 knowledge_chunk |
| content | text | 文本内容 | 全文检索 |
| vector | dense_vector | 向量表示 | 相似度检索 |
| metadata | object | 元数据 | 额外信息 |
| create_time | date | 创建时间 | 排序、过滤 |

**向量字段配置**：

- `dims`: 768（根据 Embedding 模型调整）
- `index`: true（启用向量索引）
- `similarity`: cosine（余弦相似度）

**其他相似度算法**：

- `cosine`：余弦相似度（推荐）
- `dot_product`：点积
- `l2_norm`：欧氏距离

### 3.2 索引优化建议

#### 分片策略

- **初始分片数**：3（根据数据量调整）
- **副本数**：1（生产环境建议）
- **刷新间隔**：5s（平衡实时性和性能）

#### 映射优化

- **keyword vs text**：不需要分词的字段用 keyword
- **禁用 _all**：ES 7.x 已默认禁用
- **合理设置 analyzer**：中文使用 ik 分词器

#### 生命周期管理

对于大量历史数据，可以使用 ILM（Index Lifecycle Management）：

```json
PUT _ilm/policy/vector_document_policy
{
  "policy": {
    "phases": {
      "hot": {
        "min_age": "0ms",
        "actions": {
          "rollover": {
            "max_age": "7d",
            "max_size": "50gb"
          }
        }
      },
      "delete": {
        "min_age": "90d",
        "actions": {
          "delete": {}
        }
      }
    }
  }
}
```

## 4. 数据一致性保证

### 4.1 ES 和 MySQL 的一致性

**问题**：ES 入库成功但 MySQL 回写失败，导致数据不一致。

**解决方案**：

1. **先 ES 后 MySQL**：确保向量数据已持久化
2. **失败回滚**：MySQL 失败时删除 ES 文档
3. **任务状态追踪**：通过 async_task 表记录最终状态
4. **定期校验**：定时任务检查 vector_id 为空的 chunk

### 4.2 幂等性保证

**场景**：同一条 Kafka 消息被重复消费。

**解决方案**：

```java
// 检查是否已向量化
KnowledgeChunk chunk = knowledgeChunkMapper.selectById(chunkId);
if (chunk.getVectorId() != null) {
    log.warn("Chunk {} already vectorized, skip", chunkId);
    acknowledgment.acknowledge();
    return;
}
```

## 5. 数据清理策略

### 5.1 过期任务清理

**定时任务**（第二阶段实现）：

```sql
-- 删除 30 天前的已完成任务
DELETE FROM async_task 
WHERE status = 'COMPLETED' 
  AND end_time < DATE_SUB(NOW(), INTERVAL 30 DAY);

-- 删除 90 天前的失败任务
DELETE FROM async_task 
WHERE status = 'FAILED' 
  AND create_time < DATE_SUB(NOW(), INTERVAL 90 DAY);
```

### 5.2 文档删除级联

当用户删除文档时，需要清理相关数据：

```java
// 1. 删除 ES 中的向量文档
elasticsearchService.deleteByDocId(docId);

// 2. 删除 MySQL 中的任务记录
asyncTaskMapper.deleteByTargetIdAndType(docId, "document");

// 3. knowledge-service 负责删除 knowledge_chunk
```

## 6. 性能优化

### 6.1 MySQL 索引优化

- **覆盖索引**：查询常用字段建立联合索引
- **避免全表扫描**：status、task_type 等高频查询字段加索引
- **定期分析**：`ANALYZE TABLE async_task`

### 6.2 ES 查询优化

- **路由优化**：使用 kb_id 作为 routing key，减少分片扫描
- **过滤器缓存**：频繁使用的 filter 条件会被缓存
- **批量操作**：使用 bulk API 批量写入

### 6.3 分页查询优化

**避免深分页**：

```java
// 不好：深分页性能差
Page<Task> page = taskMapper.selectPage(new Page<>(1000, 10));

// 好：使用 search_after
SearchQuery query = SearchQuery.builder()
    .size(10)
    .searchAfter(lastSortValue)
    .build();
```

## 7. 备份与恢复

### 7.1 MySQL 备份

```bash
# 每日全量备份
mysqldump -u root -p aetherkb > backup_$(date +%Y%m%d).sql

# 二进制日志增量备份
mysqlbinlog --start-datetime="2024-01-01 00:00:00" \
            --stop-datetime="2024-01-01 23:59:59" \
            mysql-bin.000001 > incremental_backup.sql
```

### 7.2 ES 快照备份

```json
PUT _snapshot/my_backup/snapshot_1
{
  "indices": "vector_document",
  "ignore_unavailable": true,
  "include_global_state": false
}
```

## 8. 监控指标

### 8.1 MySQL 监控

- 连接数
- QPS / TPS
- 慢查询数量
- 表空间大小

### 8.2 ES 监控

- 索引大小
- 文档数量
- 查询延迟
- JVM 堆内存使用率

## 9. 相关文档

- [task-service 模块概述](./task-service模块概述.md)
- [task-service 架构设计](./task-service架构设计.md)
- [task-service 核心功能实现](./task-service核心功能实现.md)

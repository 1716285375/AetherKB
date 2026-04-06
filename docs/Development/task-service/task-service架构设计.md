# Task Service 架构设计

## 1. 整体架构

### 1.1 系统架构图

```
┌─────────────────┐
│ Knowledge       │
│ Service         │
└────────┬────────┘
         │ Kafka: vectorize-task
         ▼
┌─────────────────────────────────────────┐
│         Task Service                    │
│  ┌──────────────────────────────────┐   │
│  │  VectorizeConsumer (Kafka)       │   │
│  └────────────┬─────────────────────┘   │
│               │                          │
│  ┌────────────▼─────────────────────┐   │
│  │  TaskService (任务管理)           │   │
│  └────────────┬─────────────────────┘   │
│               │                          │
│  ┌────────────▼─────────────────────┐   │
│  │  EmbeddingService (WebClient)    │   │
│  └────────────┬─────────────────────┘   │
│               │                          │
│  ┌────────────▼─────────────────────┐   │
│  │  ElasticsearchService (ES Client)│   │
│  └────────────┬─────────────────────┘   │
│               │                          │
│  ┌────────────▼─────────────────────┐   │
│  │  WebSocket Handler (进度推送)     │   │
│  └──────────────────────────────────┘   │
└──────────┬──────────┬──────────────────┘
           │          │
           ▼          ▼
    ┌──────────┐ ┌──────────┐
    │ MySQL    │ │ Elastic- │
    │ (任务)   │ │ search   │
    └──────────┘ └──────────┘
```

### 1.2 分层架构

```
Controller Layer
    ├── TaskController (任务查询、重试)
    
Service Layer
    ├── TaskService (任务业务逻辑)
    ├── EmbeddingService (向量服务调用)
    └── ElasticsearchService (ES 操作)

Consumer Layer
    └── VectorizeConsumer (Kafka 消息消费)

Repository Layer
    ├── AsyncTaskMapper (MyBatis-Plus)
    └── KnowledgeChunkMapper (MyBatis-Plus)

Entity Layer
    ├── AsyncTask (任务实体)
    └── VectorDocument (ES 文档)

Config Layer
    ├── KafkaConfig (Kafka 配置)
    ├── ElasticsearchConfig (ES 配置)
    ├── WebClientConfig (HTTP 客户端配置)
    └── WebSocketConfig (WebSocket 配置)
```

## 2. 核心业务流程

### 2.1 向量化主流程

```mermaid
sequenceDiagram
    participant KS as Knowledge Service
    participant K as Kafka
    participant VC as VectorizeConsumer
    participant TS as TaskService
    participant ES as EmbeddingService
    participant ESS as ElasticsearchService
    participant DB as MySQL
    participant WS as WebSocket

    KS->>K: 发送 VectorizeTaskMessage
    K->>VC: 消费消息
    VC->>TS: 创建任务(RUNNING)
    TS->>DB: 保存 async_task
    VC->>ES: 调用 getEmbedding(content)
    ES-->>VC: 返回 vector (List<Float>)
    VC->>ESS: 构建 VectorDocument
    ESS->>ESS: save(vectorDoc)
    ESS-->>VC: 返回 esDocId
    VC->>DB: 更新 knowledge_chunk.vectorId
    VC->>TS: 更新任务状态(COMPLETED)
    TS->>DB: 保存任务状态
    TS->>WS: 推送进度事件
    VC->>K: 手动 ack
```

### 2.2 异常处理流程

```mermaid
sequenceDiagram
    participant VC as VectorizeConsumer
    participant ES as EmbeddingService
    participant TS as TaskService
    participant WS as WebSocket
    participant K as Kafka

    VC->>ES: 调用 getEmbedding()
    ES-->>VC: 抛出异常(超时/失败)
    VC->>TS: 更新任务状态(FAILED)
    VC->>WS: 推送失败事件
    VC->>K: basicNack(requeue=false)
    Note over K: 消息进入死信队列
```

### 2.3 任务重试流程

```mermaid
sequenceDiagram
    participant User as 用户
    participant TC as TaskController
    participant TS as TaskService
    participant K as Kafka
    participant VC as VectorizeConsumer

    User->>TC: POST /api/task/{taskId}/retry
    TC->>TS: retryTask(taskId)
    TS->>TS: 查询原任务信息
    TS->>TS: 检查 retryCount < maxRetry
    TS->>TS: 构造 VectorizeTaskMessage
    TS->>K: 重新发送消息
    K->>VC: 重新消费
    Note over VC: 执行正常向量化流程
```

## 3. 关键设计决策

### 3.1 为什么使用手动 ACK

**问题**：Kafka 自动提交 offset 会导致消息丢失。

**场景**：
1. Consumer 收到消息
2. 自动提交 offset
3. Embedding 调用失败
4. 消息已提交，无法重试

**解决方案**：
- 设置 `enable-auto-commit: false`
- 设置 `ack-mode: manual_immediate`
- 在所有操作成功后才调用 `acknowledgment.acknowledge()`

### 3.2 为什么 ES 入库和 MySQL 回写要分开

**问题**：ES 和 MySQL 无法在一个事务中。

**设计原则**：
- **先 ES 后 MySQL**：确保向量数据已持久化
- **失败回滚**：如果 MySQL 回写失败，删除 ES 文档
- **最终一致性**：通过任务状态保证可追溯

**实现**：
```java
try {
    // 1. 写入 ES
    String esDocId = elasticsearchService.save(vectorDoc);
    
    // 2. 回写 MySQL
    knowledgeChunkMapper.updateVectorId(chunkId, esDocId);
    
    // 3. 更新任务状态
    taskService.updateTaskStatus(taskId, "COMPLETED");
    
    // 4. ACK
    acknowledgment.acknowledge();
} catch (Exception e) {
    // 回滚：删除 ES 文档
    elasticsearchService.deleteByChunkId(chunkId);
    throw e;
}
```

### 3.3 为什么需要 AsyncTask 表

**职责**：
- 跟踪每个向量化任务的生命周期
- 记录失败原因，便于排查
- 支持手动重试
- 提供任务查询接口

**字段设计**：
- `taskType`：任务类型（vectorize、rebuild 等）
- `status`：任务状态（PENDING、RUNNING、COMPLETED、FAILED）
- `targetId`：目标对象 ID（chunkId）
- `retryCount`：重试次数
- `errorMessage`：失败原因

### 3.4 为什么使用 WebClient 而不是 RestTemplate

**WebClient 优势**：
- **非阻塞 I/O**：Embedding 调用耗时长，不阻塞线程
- **响应式编程**：天然支持超时、重试
- **资源利用率高**：少量线程处理大量并发请求

**对比**：
| 特性 | WebClient | RestTemplate |
|------|-----------|--------------|
| I/O 模型 | 非阻塞 | 阻塞 |
| 超时控制 | 内置 | 需配置 |
| 重试支持 | 配合 Resilience4j | 需手动实现 |
| 性能 | 高并发友好 | 线程池限制 |

## 4. 并发设计

### 4.1 Kafka 消费者并发

```yaml
spring:
  kafka:
    listener:
      concurrency: 5  # 5 个消费者线程
      max-poll-records: 50  # 每次拉取 50 条消息
```

**说明**：
- 每个消费者线程独立处理消息
- 同一 partition 的消息顺序处理
- 不同 partition 的消息并行处理

### 4.2 Embedding 服务并发控制

**问题**：Embedding 服务可能有 QPS 限制。

**解决方案**：
- 使用 Resilience4j RateLimiter 限流
- 配置合理的 concurrency 值
- 监控 Embedding 服务响应时间

## 5. 可靠性设计

### 5.1 消息不丢失保证

**三层保障**：
1. **Kafka 层面**：手动 ACK，失败不提交 offset
2. **任务层面**：AsyncTask 表记录所有任务
3. **重试层面**：失败任务可手动重试

### 5.2 幂等性保证

**问题**：同一条消息可能被重复消费。

**解决方案**：
- 检查 `knowledge_chunk.vector_id` 是否已有值
- 如果已有值，跳过处理直接 ACK
- 或者删除旧 ES 文档后重新生成

### 5.3 超时处理

**Embedding 调用超时**：
```java
WebClient.builder()
    .baseUrl(embeddingUrl)
    .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
    .build()
    .post()
    .uri("/embed")
    .bodyValue(request)
    .retrieve()
    .bodyToMono(EmbeddingResponse.class)
    .timeout(Duration.ofSeconds(30))  // 30 秒超时
    .block();
```

## 6. 扩展性设计

### 6.1 多 Embedding 模型支持

**当前**：固定使用一个 Embedding 服务地址。

**未来扩展**：
- 在 `async_task` 表中添加 `model` 字段
- 根据 model 选择不同的 Embedding 服务
- 支持 A/B 测试不同模型效果

### 6.2 批量向量化优化

**当前**：单条处理。

**未来优化**：
- 批量拉取 Kafka 消息
- 批量调用 Embedding 服务（/embed/batch）
- 批量写入 ES（bulk API）

### 6.3 任务优先级

**当前**：FIFO 顺序处理。

**未来扩展**：
- 在 Kafka 消息中添加 priority 字段
- 使用多个 topic 区分优先级
- 高优先级任务优先消费

## 7. 监控与告警

### 7.1 关键指标

- **Kafka 消费延迟**：lag 大小
- **任务成功率**：COMPLETED / 总任务数
- **平均处理时长**：从消费到完成的时间
- **Embedding 调用耗时**：P95、P99
- **ES 写入耗时**：P95、P99

### 7.2 告警规则

- Kafka lag > 1000：消费积压
- 任务失败率 > 5%：Embedding 服务异常
- 平均处理时长 > 1s：性能下降
- ES 写入失败：ES 集群异常

## 8. 相关文档

- [task-service 模块概述](./task-service模块概述.md)
- [task-service 技术栈与依赖](./task-service技术栈与依赖.md)
- [task-service 数据库设计](./task-service数据库设计.md)
- [task-service 核心功能实现](./task-service核心功能实现.md)

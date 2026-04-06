# Task Service 开发坑点与最佳实践

## 1. 常见坑点

### 坑点 1：ES 入库成功但 chunk 没回写 vectorId

**现象**：
- ES 中有向量文档
- knowledge_chunk.vector_id 仍为 NULL
- 后续重试或删除操作混乱

**原因**：
- ES 保存和 MySQL 更新不是原子操作
- MySQL 更新失败时没有回滚 ES

**解决方案**：

```java
try {
    // 1. 先写入 ES
    String esDocId = elasticsearchService.save(vectorDoc);
    
    // 2. 回写 MySQL
    int updated = knowledgeChunkMapper.updateVectorId(chunkId, esDocId);
    if (updated == 0) {
        throw new RuntimeException("Failed to update chunk vector_id");
    }
    
    // 3. 更新任务状态
    taskService.completeTask(taskId);
    
} catch (Exception e) {
    // 回滚：删除 ES 文档
    elasticsearchService.deleteByChunkId(chunkId);
    throw e;
}
```

**预防措施**：
- 添加数据库唯一索引：`UNIQUE KEY uk_vector_id (vector_id)`
- 定期校验：扫描 vector_id 为空的 chunk

---

### 坑点 2：Kafka 提前 ACK

**现象**：
- 消息刚收到就提交 offset
- Embedding 调用失败后消息丢失
- 无法重试

**原因**：
- 自动提交 offset：`enable-auto-commit: true`
- 或在处理前就调用 `acknowledgment.acknowledge()`

**解决方案**：

```yaml
spring:
  kafka:
    consumer:
      enable-auto-commit: false  # 必须手动提交
    listener:
      ack-mode: manual_immediate
```

```java
@KafkaListener(topics = KafkaConfig.VECTORIZE_TOPIC)
public void handle(String message, Acknowledgment acknowledgment) {
    try {
        // 所有处理逻辑...
        
        // 成功后才 ACK
        acknowledgment.acknowledge();
        
    } catch (Exception e) {
        // 失败不 ACK，消息会重新投递
        acknowledgment.nack(Duration.ofSeconds(10));
    }
}
```

**验证方法**：

```bash
# 查看 consumer group lag
kafka-consumer-groups.sh --bootstrap-server localhost:9092 \
  --describe --group task-service-group
```

---

### 坑点 3：Embedding 服务不稳定

**现象**：
- 偶尔超时
- 连接被拒绝
- 响应缓慢

**原因**：
- 网络波动
- Embedding 服务负载高
- 未设置超时时间

**解决方案**：

#### 方案 1：WebClient 超时

```java
webClient.post()
    .uri(embeddingUrl + "/embed")
    .bodyValue(request)
    .retrieve()
    .bodyToMono(EmbeddingResponse.class)
    .timeout(Duration.ofSeconds(30))  // 30 秒超时
    .retryWhen(Retry.backoff(3, Duration.ofSeconds(1)))  // 重试 3 次
    .block();
```

#### 方案 2：Resilience4j 熔断

```yaml
resilience4j:
  timelimiter:
    instances:
      embeddingService:
        timeout-duration: 30s
  
  retry:
    instances:
      embeddingService:
        max-attempts: 3
        wait-duration: 1s
  
  circuitbreaker:
    instances:
      embeddingService:
        sliding-window-size: 10
        failure-rate-threshold: 50
        wait-duration-in-open-state: 60s
```

```java
@Service
public class EmbeddingServiceImpl implements EmbeddingService {
    
    @CircuitBreaker(name = "embeddingService", fallbackMethod = "fallback")
    @Retry(name = "embeddingService")
    @TimeLimiter(name = "embeddingService")
    public List<Float> getEmbedding(String text) {
        // 调用 Embedding 服务
    }
    
    public List<Float> fallback(String text, Exception e) {
        log.error("Embedding service fallback", e);
        throw new RuntimeException("Embedding service unavailable");
    }
}
```

---

### 坑点 4：向量维度不一致

**现象**：
- ES 索引冲突
- 插入时报错：`dimension mismatch`

**原因**：
- 不同模型返回的向量维度不同
- 配置错误导致混用模型

**解决方案**：

#### 启动时校验

```java
@Component
public class VectorDimensionValidator implements CommandLineRunner {
    
    @Value("${embedding.vector.dimension:768}")
    private int expectedDimension;
    
    @Override
    public void run(String... args) {
        // 测试向量化
        List<Float> testVector = embeddingService.getEmbedding("test");
        
        if (testVector.size() != expectedDimension) {
            throw new IllegalStateException(
                "Vector dimension mismatch: expected " + expectedDimension + 
                ", got " + testVector.size()
            );
        }
        
        log.info("Vector dimension validated: {}", expectedDimension);
    }
}
```

#### 保存前检查

```java
private VectorDocument buildVectorDocument(VectorizeTaskMessage message, List<Float> vector) {
    if (vector.size() != 768) {
        throw new IllegalArgumentException(
            "Invalid vector dimension: " + vector.size()
        );
    }
    
    VectorDocument doc = new VectorDocument();
    doc.setVector(vector);
    // ...
    return doc;
}
```

---

### 坑点 5：任务重试写得太随意

**现象**：
- `retryTask` 只是把状态改回 PENDING
- 没有重新发送 Kafka 消息
- 等于假重试

**正确做法**：

```java
@Transactional
public void retryTask(Long taskId) {
    AsyncTask task = asyncTaskMapper.selectById(taskId);
    
    if (task == null) {
        throw new RuntimeException("Task not found");
    }
    
    if (task.getRetryCount() >= task.getMaxRetry()) {
        throw new RuntimeException("Max retry count exceeded");
    }
    
    // 1. 查询原任务关联的 chunk
    KnowledgeChunk chunk = knowledgeChunkMapper.selectById(task.getTargetId());
    
    // 2. 重新构造消息
    VectorizeTaskMessage message = new VectorizeTaskMessage();
    message.setChunkId(chunk.getId());
    message.setContent(chunk.getContent());
    message.setKbId(chunk.getKbId());
    message.setDocId(chunk.getDocId());
    message.setChunkIndex(chunk.getChunkIndex());
    
    // 3. 重新发送 Kafka
    kafkaTemplate.send(KafkaConfig.VECTORIZE_TOPIC, objectMapper.writeValueAsString(message));
    
    // 4. 更新任务状态
    task.setRetryCount(task.getRetryCount() + 1);
    task.setStatus("PENDING");
    task.setErrorMessage(null);
    asyncTaskMapper.updateById(task);
}
```

---

### 坑点 6：WebSocket 推送和任务状态不同步

**现象**：
- 数据库还是 RUNNING
- 前端已收到 COMPLETED 事件

**原因**：
- 先推送 WebSocket，后更新数据库
- 数据库更新失败但已推送

**正确顺序**：

```java
// 1. 先写数据库
taskService.completeTask(taskId);

// 2. 再推送 WebSocket
webSocketHandler.sendProgress(taskId, "completed", Map.of(
    "taskId", taskId,
    "status", "COMPLETED"
));
```

---

### 坑点 7：Kafka 消息反序列化字段为空

**现象**：
- 收到消息但字段都是 null
- 没有报错

**原因**：
- JSON 字段名不匹配
- knowledge-service 发送的是 `chunk_id`，task-service 期望的是 `chunkId`

**解决方案**：

统一使用驼峰命名：

```json
{
  "chunkId": 123,
  "content": "...",
  "kbId": 1,
  "docId": 10,
  "chunkIndex": 0
}
```

或者在 DTO 中指定：

```java
@JsonProperty("chunk_id")
private Long chunkId;
```

**验证方法**：

```bash
# 查看原始消息
kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 \
  --topic vectorize-task \
  --from-beginning | jq .
```

---

### 坑点 8：Testcontainers 连接 Docker 失败（Windows）

**现象**：
```
Could not find a valid Docker environment
```

**原因**：
- Docker Desktop 未启动
- Docker socket 路径不正确

**解决方案**：

```powershell
# 1. 启动 Docker Desktop
Start-Process "C:\Program Files\Docker\Docker\Docker Desktop.exe"

# 2. 等待启动完成
Start-Sleep -Seconds 30

# 3. 验证 Docker
docker ps

# 4. 如果还不行，检查 Docker socket
# Windows 下 Testcontainers 会自动处理，无需额外配置
```

---

## 2. 最佳实践

### 2.1 代码组织

#### 分层清晰

```
Controller -> Service -> Mapper
     ↓
Consumer -> Service -> Mapper
```

- Controller 只负责参数校验和返回结果
- Service 包含业务逻辑
- Consumer 只负责消息接收和流程编排

#### 单一职责

每个类只做一件事：

- `EmbeddingService`：只负责调用 Embedding API
- `ElasticsearchService`：只负责 ES 操作
- `TaskService`：只负责任务管理
- `VectorizeConsumer`：只负责消息消费和流程编排

---

### 2.2 异常处理

#### 区分异常类型

```java
try {
    // 业务逻辑
} catch (BusinessException e) {
    // 业务异常：记录日志，更新任务状态
    taskService.failTask(taskId, e.getMessage());
    acknowledgment.acknowledge();  // ACK，不重试
    
} catch (TimeoutException e) {
    // 超时：可能重试成功
    acknowledgment.nack(Duration.ofSeconds(10));  // NACK，重新投递
    
} catch (Exception e) {
    // 未知异常：记录详细日志
    log.error("Unexpected error", e);
    acknowledgment.nack(Duration.ofSeconds(10));
}
```

#### 完整的错误信息

```java
catch (Exception e) {
    String errorMsg = String.format(
        "Vectorize failed for chunk %d, doc %d, kb %d: %s",
        chunkId, docId, kbId, e.getMessage()
    );
    log.error(errorMsg, e);
    taskService.failTask(taskId, errorMsg);
}
```

---

### 2.3 日志规范

#### 关键节点打日志

```java
log.info("Received vectorize task: chunkId={}, docId={}, kbId={}", 
    message.getChunkId(), message.getDocId(), message.getKbId());

log.debug("Calling embedding service for chunk {}", chunkId);

log.info("Embedding completed, vector size: {}", vector.size());

log.info("Saved to ES, docId: {}", esDocId);

log.info("Updated knowledge_chunk.vector_id for chunk {}", chunkId);

log.info("Task {} completed successfully", taskId);
```

#### 日志级别

- **ERROR**：系统异常、外部服务失败
- **WARN**：可恢复的错误、降级处理
- **INFO**：关键业务流程节点
- **DEBUG**：详细调试信息

---

### 2.4 性能优化

#### 批量操作

**当前**：单条处理

**优化**：批量拉取、批量向量化、批量写入

```java
// 批量调用 Embedding
List<String> texts = messages.stream()
    .map(VectorizeTaskMessage::getContent)
    .collect(Collectors.toList());

List<List<Float>> vectors = embeddingService.getEmbeddingsBatch(texts);

// 批量写入 ES
List<VectorDocument> docs = buildDocuments(messages, vectors);
elasticsearchService.batchSave(docs);
```

#### 异步处理

```java
// 使用 CompletableFuture 并行调用 Embedding
CompletableFuture<List<Float>> future1 = 
    CompletableFuture.supplyAsync(() -> embeddingService.getEmbedding(text1));

CompletableFuture<List<Float>> future2 = 
    CompletableFuture.supplyAsync(() -> embeddingService.getEmbedding(text2));

List<Float> vector1 = future1.get();
List<Float> vector2 = future2.get();
```

---

### 2.5 监控告警

#### 关键指标

```java
@Component
public class TaskMetrics {
    
    private final MeterRegistry meterRegistry;
    
    public void recordTaskCompleted() {
        meterRegistry.counter("task.completed").increment();
    }
    
    public void recordTaskFailed() {
        meterRegistry.counter("task.failed").increment();
    }
    
    public void recordEmbeddingDuration(long durationMs) {
        meterRegistry.timer("embedding.duration").record(durationMs, TimeUnit.MILLISECONDS);
    }
}
```

#### 告警规则

- Kafka lag > 1000：消费积压
- 任务失败率 > 5%：Embedding 服务异常
- 平均处理时长 > 1s：性能下降
- ES 写入失败：ES 集群异常

---

### 2.6 测试策略

#### 单元测试

- EmbeddingService：Mock WebClient
- ElasticsearchService：Mock ElasticsearchOperations
- TaskService：Mock Mapper

#### 集成测试

使用 Testcontainers：

```java
@SpringBootTest
@Testcontainers
class VectorizeConsumerIntegrationTest {
    
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");
    
    @Container
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));
    
    @Container
    static ElasticsearchContainer es = new ElasticsearchContainer(DockerImageName.parse("elasticsearch:8.11.0"));
    
    @Test
    void testFullVectorizeFlow() {
        // 1. 发送 Kafka 消息
        // 2. 等待消费完成
        // 3. 验证 ES 中有文档
        // 4. 验证 MySQL 中 vector_id 已更新
        // 5. 验证任务状态为 COMPLETED
    }
}
```

---

## 3. 代码审查清单

### 3.1 功能性

- [ ] Kafka 手动 ACK 是否正确
- [ ] ES 入库和 MySQL 回写的顺序是否正确
- [ ] 异常处理是否完整
- [ ] 重试逻辑是否正确
- [ ] 幂等性是否保证

### 3.2 性能

- [ ] 是否有 N+1 查询问题
- [ ] 是否使用了批量操作
- [ ] 超时时间是否合理
- [ ] 连接池配置是否合适

### 3.3 可靠性

- [ ] 是否有完整的日志
- [ ] 错误信息是否清晰
- [ ] 是否有监控指标
- [ ] 是否有降级策略

### 3.4 安全性

- [ ] 是否验证了输入参数
- [ ] 是否防止了 SQL 注入（MyBatis-Plus 自动处理）
- [ ] 敏感信息是否加密

---

## 4. 上线检查清单

### 4.1 配置检查

- [ ] 生产环境配置文件正确
- [ ] 数据库连接池大小合适
- [ ] Kafka consumer concurrency 合理
- [ ] ES 分片和副本配置正确
- [ ] 日志级别设置为 INFO

### 4.2 资源检查

- [ ] JVM 堆内存足够（建议 2-4GB）
- [ ] 磁盘空间充足（ES 数据目录）
- [ ] 网络连接正常

### 4.3 监控检查

- [ ] Actuator 端点可访问
- [ ] Prometheus 抓取正常
- [ ] 告警规则配置完成

### 4.4 备份检查

- [ ] MySQL 定时备份
- [ ] ES 快照策略
- [ ] 日志归档策略

---

## 5. 相关文档

- [task-service 模块概述](./task-service模块概述.md)
- [task-service 架构设计](./task-service架构设计.md)
- [task-service 核心功能实现](./task-service核心功能实现.md)
- [task-service 配置与集成](./task-service配置与集成.md)
- [task-service 测试指南](./task-service测试指南.md)

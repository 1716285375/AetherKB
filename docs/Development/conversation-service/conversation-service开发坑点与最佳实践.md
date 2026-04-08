# conversation-service 开发坑点与最佳实践

## 1. 常见开发坑点

### 1.1 消息保存与会话更新不一致

**问题描述：**

保存消息时，只更新了 message 表，但忘记更新 conversation 表的 lastMessage、messageCount 和 updateTime，导致：
- 会话列表显示的最后一条消息是旧的
- 消息数量不准确
- 会话排序错误（按 updateTime）

**错误示例：**

```java
@Transactional
public void saveMessage(Long userId, SaveMessageRequest request) {
    // 只插入了消息
    messageMapper.insert(message);
    // 忘记更新会话元数据！
}
```

**正确做法：**

```java
@Transactional(rollbackFor = Exception.class)
public void saveMessage(Long userId, SaveMessageRequest request) {
    // 1. 插入消息
    messageMapper.insert(message);
    
    // 2. 更新会话最后消息
    String lastMessage = truncateContent(request.getContent(), 100);
    conversationService.updateLastMessage(request.getConversationId(), lastMessage);
    
    // 3. 增加消息计数
    conversationService.increaseMessageCount(request.getConversationId());
    
    // 4. 刷新缓存
    contextService.refreshContextCache(request.getConversationId());
}
```

**预防措施：**
- 使用事务保证原子性
- 编写单元测试验证所有字段都更新
- Code Review 时重点检查

---

### 1.2 消息序号 sequence_no 冲突

**问题描述：**

并发保存消息时，多个请求同时查询最大序号，导致生成的 sequence_no 重复：

```
线程A: SELECT MAX(sequence_no) -> 5
线程B: SELECT MAX(sequence_no) -> 5
线程A: INSERT sequence_no = 6
线程B: INSERT sequence_no = 6  // 冲突！
```

**解决方案 1：数据库唯一约束**

```sql
ALTER TABLE message 
ADD UNIQUE INDEX uk_conv_seq (conversation_id, sequence_no);
```

配合重试机制：

```java
@Retryable(value = DuplicateKeyException.class, maxAttempts = 3)
public void saveMessage(Long userId, SaveMessageRequest request) {
    Integer sequenceNo = messageMapper.selectMaxSequenceNo(conversationId) + 1;
    // 插入消息，如果冲突会抛出 DuplicateKeyException
    messageMapper.insert(message);
}
```

**解决方案 2：分布式锁**

```java
public void saveMessage(Long userId, SaveMessageRequest request) {
    String lockKey = "lock:conversation:" + request.getConversationId();
    RLock lock = redissonClient.getLock(lockKey);
    
    try {
        lock.lock(5, TimeUnit.SECONDS);
        
        Integer sequenceNo = messageMapper.selectMaxSequenceNo(conversationId) + 1;
        message.setSequenceNo(sequenceNo);
        messageMapper.insert(message);
        
    } finally {
        lock.unlock();
    }
}
```

**推荐方案：**

对于一般场景，使用唯一约束 + 重试即可。高并发场景才需要分布式锁。

---

### 1.3 Redis 与 MySQL 数据不一致

**问题描述：**

- 消息写入 MySQL 成功，但更新 Redis 失败
- Redis 中有旧数据，MySQL 中是新数据
- 用户看到的历史消息不一致

**错误示例：**

```java
public void saveMessage(...) {
    messageMapper.insert(message);
    
    // 如果这里抛异常，Redis 就不会更新
    updateRedisCache(conversationId); // 可能失败
}
```

**正确做法：**

```java
@Transactional(rollbackFor = Exception.class)
public void saveMessage(...) {
    // 1. 先写 MySQL
    messageMapper.insert(message);
    conversationService.updateLastMessage(...);
    conversationService.increaseMessageCount(...);
    
    // 2. MySQL 成功后再更新 Redis
    // 注意：这里不能用 @Transactional，因为事务还没提交
}

// 使用 Spring 事件异步更新 Redis
@EventListener
@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
public void onMessageSaved(MessageSavedEvent event) {
    contextService.refreshContextCache(event.getConversationId());
}
```

**缓存策略选择：**

| 策略 | 优点 | 缺点 | 适用场景 |
|------|------|------|----------|
| Cache-Aside | 简单可靠 | 可能有短暂不一致 | 大多数场景 |
| Write-Through | 一致性好 | 性能较差 | 强一致性要求 |
| Write-Behind | 性能好 | 可能丢失数据 | 对一致性要求不高 |

**推荐：** Cache-Aside 模式，写操作删除缓存，读操作回填缓存。

---

### 1.4 越权访问漏洞

**问题描述：**

用户 A 可以通过修改请求中的 conversationId 访问用户 B 的会话：

```bash
# 用户 A (userId=1) 尝试访问用户 B 的会话
GET /api/conversation/999/messages
Header: X-User-Id: 1

# 如果没有校验，会返回用户 B 的消息！
```

**错误示例：**

```java
@GetMapping("/{id}/messages")
public Result<List<MessageVO>> listMessages(@PathVariable Long id) {
    // 没有验证会话归属！
    List<MessageVO> messages = messageService.listMessages(id);
    return Result.success(messages);
}
```

**正确做法：**

```java
@GetMapping("/{id}/messages")
public Result<List<MessageVO>> listMessages(
        @RequestHeader("X-User-Id") Long userId,
        @PathVariable Long id) {
    
    // 验证所有权
    if (!conversationService.validateOwnership(userId, id)) {
        throw new BusinessException(ErrorCode.FORBIDDEN, "无权访问该会话");
    }
    
    List<MessageVO> messages = messageService.listMessages(userId, id);
    return Result.success(messages);
}
```

**Service 层也要校验：**

```java
public List<MessageVO> listMessages(Long userId, Long conversationId) {
    // Service 层再次校验，防止绕过 Controller
    if (!conversationService.validateOwnership(userId, conversationId)) {
        throw new BusinessException(ErrorCode.FORBIDDEN, "无权访问该会话");
    }
    
    // 业务逻辑...
}
```

**防御措施：**
- Controller 层校验
- Service 层校验（双重保险）
- Mapper 查询时加上 userId 条件
- 编写权限测试用例

---

### 1.5 大文本内容存储问题

**问题描述：**

- 消息内容过长，超过 VARCHAR 限制
- 查询大量消息时内存溢出
- 网络传输慢

**解决方案：**

**1. 使用正确的数据类型**

```sql
content LONGTEXT NOT NULL  -- 支持 4GB 文本
```

**2. 分页查询**

```java
@GetMapping("/{id}/messages")
public Result<Page<MessageVO>> listMessages(
        @PathVariable Long id,
        @RequestParam(defaultValue = "1") Integer pageNum,
        @RequestParam(defaultValue = "20") Integer pageSize) {
    
    Page<Message> page = new Page<>(pageNum, pageSize);
    // 分页查询逻辑
    return Result.success(messagePage);
}
```

**3. 限制单次查询数量**

```java
public List<ContextVO> getConversationContext(Long userId, Long conversationId, Integer limit) {
    // 限制最大值
    if (limit > 100) {
        limit = 100;
    }
    // ...
}
```

**4. 内容截断展示**

```java
private String truncateContent(String content, int maxLength) {
    if (content == null || content.length() <= maxLength) {
        return content;
    }
    return content.substring(0, maxLength) + "...";
}
```

---

### 1.6 N+1 查询问题

**问题描述：**

查询会话列表时，对每个会话单独查询消息数量：

```java
List<Conversation> conversations = conversationMapper.selectList(wrapper);
for (Conversation conv : conversations) {
    // N 次额外查询！
    int count = messageMapper.countByConversationId(conv.getId());
    conv.setMessageCount(count);
}
```

**解决方案：**

**1. 冗余字段**

在 conversation 表中维护 message_count，保存消息时更新：

```java
@Update("UPDATE conversation SET message_count = message_count + 1 WHERE id = #{id}")
int increaseMessageCount(Long id);
```

**2. JOIN 查询**

```sql
SELECT c.*, COUNT(m.id) as message_count
FROM conversation c
LEFT JOIN message m ON c.id = m.conversation_id AND m.status = 1
WHERE c.user_id = #{userId}
GROUP BY c.id
```

**推荐：** 使用冗余字段，性能最好。

---

### 1.7 逻辑删除后仍可查询

**问题描述：**

设置了逻辑删除，但查询时忘记加 status 条件：

```java
// 错误：会查到已删除的会话
LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
wrapper.eq(Conversation::getUserId, userId);
```

**正确做法：**

```java
// 正确：过滤已删除的数据
LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
wrapper.eq(Conversation::getUserId, userId)
       .eq(Conversation::getStatus, 1); // 只查正常状态
```

**MyBatis-Plus 自动处理：**

```yaml
mybatis-plus:
  global-config:
    db-config:
      logic-delete-field: status
      logic-delete-value: 0
      logic-not-delete-value: 1
```

配置后，MP 会自动在查询时添加 `status = 1` 条件。

---

### 1.8 时区问题

**问题描述：**

- 数据库存储的时间与显示时间不一致
- 跨时区部署时时间混乱

**解决方案：**

**1. 统一使用时区**

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/aetherkb?serverTimezone=Asia/Shanghai
```

**2. 使用 LocalDateTime**

```java
private LocalDateTime createTime;  // 不要用 Date
```

**3. JSON 序列化格式**

```java
@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
private LocalDateTime createTime;
```

---

## 2. 最佳实践

### 2.1 代码组织

**分层清晰：**

```
controller  -> 接收请求、参数校验
service     -> 业务逻辑、事务管理
mapper      -> 数据库操作
entity      -> 数据模型
dto         -> 请求参数
vo          -> 响应数据
```

**职责单一：**

- Controller 不包含业务逻辑
- Service 不直接操作 HTTP 对象
- Mapper 只负责 SQL

---

### 2.2 异常处理

**统一定义异常码：**

```java
public enum ErrorCode {
    CONVERSATION_NOT_FOUND(10001, "会话不存在"),
    MESSAGE_SAVE_FAILED(10002, "消息保存失败"),
    FORBIDDEN(10003, "无权访问");
    
    private final int code;
    private final String message;
}
```

**全局异常处理器：**

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常: {}", e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }
    
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.error(ErrorCode.SYSTEM_ERROR);
    }
}
```

---

### 2.3 日志规范

**关键操作记录日志：**

```java
@Slf4j
@Service
public class ConversationServiceImpl {
    
    public Long createConversation(Long userId, CreateConversationRequest request) {
        log.info("创建会话, userId: {}, kbId: {}", userId, request.getKbId());
        
        try {
            Long conversationId = doCreate(userId, request);
            log.info("会话创建成功, conversationId: {}", conversationId);
            return conversationId;
        } catch (Exception e) {
            log.error("会话创建失败, userId: {}", userId, e);
            throw e;
        }
    }
}
```

**日志级别：**

- ERROR: 系统错误、异常
- WARN: 业务警告、降级
- INFO: 关键业务流程
- DEBUG: 详细调试信息

**敏感信息脱敏：**

```java
log.info("用户登录, userId: {}, phone: {}", userId, maskPhone(phone));

private String maskPhone(String phone) {
    return phone.replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2");
}
```

---

### 2.4 性能优化

**1. 合理使用索引**

```sql
-- 常用查询字段建立索引
INDEX idx_user_id (user_id)
INDEX idx_user_status_time (user_id, status, update_time)
```

**2. 避免 SELECT ***

```java
// 错误
@Select("SELECT * FROM conversation")

// 正确
@Select("SELECT id, title, last_message FROM conversation")
```

**3. 批量操作**

```java
// 批量插入消息
public void batchSaveMessages(List<Message> messages) {
    SqlSession sqlSession = sqlSessionFactory.openSession(ExecutorType.BATCH);
    MessageMapper mapper = sqlSession.getMapper(MessageMapper.class);
    
    for (Message msg : messages) {
        mapper.insert(msg);
    }
    
    sqlSession.flushStatements();
    sqlSession.close();
}
```

**4. 缓存热点数据**

```java
// Redis 缓存最近上下文
String cacheKey = "conversation:context:" + conversationId;
String cached = redisTemplate.opsForValue().get(cacheKey);
if (cached != null) {
    return parseFromCache(cached);
}
```

---

### 2.5 安全实践

**1. 参数校验**

```java
@Data
public class SaveMessageRequest {
    @NotNull(message = "会话ID不能为空")
    private Long conversationId;
    
    @NotBlank(message = "角色不能为空")
    private String role;
    
    @NotBlank(message = "内容不能为空")
    @Size(max = 10000, message = "消息内容不能超过10000字符")
    private String content;
}
```

**2. SQL 注入防护**

```java
// 使用参数化查询
@Select("SELECT * FROM message WHERE conversation_id = #{conversationId}")
List<Message> selectByConversationId(@Param("conversationId") Long conversationId);

// 不要拼接 SQL
// @Select("SELECT * FROM message WHERE conversation_id = " + conversationId) // 危险！
```

**3. XSS 防护**

前端展示时对内容进行转义，或使用富文本过滤库。

**4. 限流保护**

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: conversation-service
          filters:
            - name: RequestRateLimiter
              args:
                redis-rate-limiter.replenishRate: 10
                redis-rate-limiter.burstCapacity: 20
```

---

### 2.6 测试实践

**1. 测试命名规范**

```java
@Test
@DisplayName("创建会话 - 成功")
void testCreateConversation_Success() { }

@Test
@DisplayName("创建会话 - 参数为空")
void testCreateConversation_NullParameter() { }
```

**2. AAA 模式**

```java
@Test
void testExample() {
    // Arrange - 准备
    Given data...
    
    // Act - 执行
    When action...
    
    // Assert - 验证
    Then result...
}
```

**3. 使用 Testcontainers**

```java
@Testcontainers
@SpringBootTest
class IntegrationTest {
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");
    
    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
    }
}
```

---

### 2.7 部署实践

**1. 健康检查**

```yaml
livenessProbe:
  httpGet:
    path: /actuator/health
    port: 8085
  initialDelaySeconds: 60
  periodSeconds: 10
```

**2. 资源限制**

```yaml
resources:
  requests:
    memory: "512Mi"
    cpu: "500m"
  limits:
    memory: "1Gi"
    cpu: "1000m"
```

**3. 优雅停机**

```yaml
server:
  shutdown: graceful

spring:
  lifecycle:
    timeout-per-shutdown-phase: 30s
```

---

## 3. Code Review 检查清单

### 3.1 功能性

- [ ] 是否进行了用户权限校验？
- [ ] 事务边界是否正确？
- [ ] 异常是否正确处理？
- [ ] 边界条件是否考虑？

### 3.2 性能

- [ ] 是否有 N+1 查询问题？
- [ ] 是否合理使用索引？
- [ ] 是否有缓存机制？
- [ ] 大数据量是否分页？

### 3.3 安全

- [ ] 是否有 SQL 注入风险？
- [ ] 是否有越权访问风险？
- [ ] 敏感信息是否脱敏？
- [ ] 输入是否校验？

### 3.4 可维护性

- [ ] 代码是否清晰易读？
- [ ] 是否有必要的注释？
- [ ] 日志是否充分？
- [ ] 是否有单元测试？

---

## 4. 常见问题 FAQ

### Q1: 如何处理海量消息数据？

**A:** 
- 按时间分表（月度/季度）
- 冷热数据分离
- 历史数据归档到对象存储
- 使用 Elasticsearch 检索

### Q2: 如何保证消息顺序？

**A:**
- 使用 sequence_no 字段
- 数据库唯一约束防止冲突
- 高并发时使用分布式锁
- 客户端按 sequence_no 排序展示

### Q3: 如何实现会话搜索？

**A:**
- 同步消息到 Elasticsearch
- 使用 ES 的全文检索能力
- 支持按标题、内容搜索
- 返回相关度排序结果

### Q4: 如何处理消息撤回？

**A:**
- 增加 is_recalled 字段
- 撤回时标记而非删除
- 保留撤回记录用于审计
- 前端展示"消息已撤回"

### Q5: 如何优化长列表性能？

**A:**
- 虚拟滚动（前端）
- 游标分页代替偏移分页
- 增量加载
- 缓存已加载数据

---

## 5. 性能调优建议

### 5.1 数据库调优

```sql
-- 分析慢查询
EXPLAIN SELECT * FROM message WHERE conversation_id = 100;

-- 优化索引
ALTER TABLE message ADD INDEX idx_conv_seq (conversation_id, sequence_no);

-- 定期清理
DELETE FROM message WHERE status = 0 AND create_time < DATE_SUB(NOW(), INTERVAL 90 DAY);
```

### 5.2 JVM 调优

```bash
-Xms512m -Xmx1024m
-XX:+UseZGC
-XX:MaxGCPauseMillis=200
-XX:+HeapDumpOnOutOfMemoryError
```

### 5.3 Redis 调优

```yaml
maxmemory: 2gb
maxmemory-policy: allkeys-lru
tcp-keepalive: 300
```

---

## 6. 监控告警

### 6.1 关键指标

- API 响应时间 P95 < 500ms
- 错误率 < 0.1%
- 数据库连接池使用率 < 80%
- Redis 命中率 > 90%

### 6.2 告警规则

```yaml
groups:
  - name: conversation-service
    rules:
      - alert: HighErrorRate
        expr: rate(http_requests_total{status=~"5.."}[5m]) > 0.01
        for: 5m
        
      - alert: SlowAPI
        expr: histogram_quantile(0.95, rate(http_request_duration_seconds_bucket[5m])) > 0.5
        for: 10m
```

---

## 7. 总结

开发 conversation-service 时的核心原则：

1. **数据一致性优先**：事务保证、缓存策略
2. **安全性第一**：权限校验、防越权
3. **性能优化**：索引、缓存、分页
4. **可维护性**：清晰的代码、充分的测试
5. **可扩展性**：接口抽象、预留扩展点

遵循这些最佳实践，可以构建出稳定、高效、安全的会话管理服务。

---

## 8. 相关文档

- [模块概述](./conversation-service模块概述.md)
- [技术栈与依赖](./conversation-service技术栈与依赖.md)
- [架构设计](./conversation-service架构设计.md)
- [核心功能实现](./conversation-service核心功能实现.md)
- [配置与集成](./conversation-service配置与集成.md)
- [测试指南](./conversation-service测试指南.md)

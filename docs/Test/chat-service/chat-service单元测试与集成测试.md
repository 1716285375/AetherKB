# chat-service 单元测试与集成测试

## 1. 单元测试设计

### 1.1 服务类测试

#### EmbeddingService 测试要点

- getEmbedding() 方法是否正确调用 embedding 服务
- 空文本校验是否生效
- 文本截断逻辑是否正确（超过 512 字符）
- 超时和重试机制
- 异常处理和错误降级

**关键测试场景**：
1. 正常向量化请求
2. 空文本输入
3. 超长文本自动截断
4. 网络超时降级
5. 服务端错误处理

#### RetrievalService 测试要点

- 向量检索是否正确执行
- 全文检索是否正确执行
- RRF 融合排序算法是否正确
- kbId 过滤是否生效
- 空结果处理
- 分数阈值过滤

**关键测试场景**：
1. 纯向量检索
2. 纯全文检索
3. 混合检索 + RRF 融合
4. 同一文档在两个列表中的排名提升
5. 检索结果为空

#### LlmService 测试要点

- 同步调用是否正确返回结果
- 流式调用是否正确返回 Flux
- 超时降级是否生效
- 错误处理是否返回友好提示
- Prompt 构建是否正确
- 参数传递（temperature、max_tokens）

**关键测试场景**：
1. 同步聊天成功
2. 流式聊天成功
3. 请求超时降级
4. 服务端错误处理
5. 空响应处理

#### ChatService 测试要点

- 完整问答流程是否正确执行
- 会话创建逻辑
- 消息持久化
- Redis 上下文缓存
- Prompt 构建逻辑
- 引用溯源生成
- 多轮对话上下文保持

**关键测试场景**：
1. 首次对话（创建新会话）
2. 继续对话（使用已有会话）
3. 检索结果为空的问答
4. 上下文窗口限制
5. 引用溯源正确性

### 1.2 控制器测试

#### ChatController 测试要点

- 普通问答接口是否正确处理请求
- 流式问答接口是否返回 SSE 格式
- 参数校验是否生效（@Validated）
- 用户 ID 提取逻辑
- 异常处理和错误响应
- HTTP 状态码正确性

**关键测试场景**：
1. 正常问答请求
2. 流式问答请求
3. 参数校验失败（kbId 为空）
4. 缺少用户 ID header
5. 服务异常时的错误响应

## 2. 集成测试设计

### 2.1 Testcontainers 配置

#### MySQL Container

```java
@Container
static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
    .withDatabaseName("aetherkb_test")
    .withUsername("root")
    .withPassword("root123")
    .withInitScript("schema.sql");  // 自动初始化表结构
```

**注意事项**：
- 使用 `withInitScript` 自动创建表
- 数据库名称统一为 `aetherkb_test`
- 密码强度要符合 MySQL 要求

#### Redis Container

```java
@Container
static RedisContainer redis = new RedisContainer(
    DockerImageName.parse("redis:7-alpine")
);
```

**注意事项**：
- 使用 Alpine 镜像减小体积
- 默认端口 6379 会自动映射

#### Elasticsearch Container

```java
@Container
static ElasticsearchContainer elasticsearch = 
    new ElasticsearchContainer(
        DockerImageName.parse("elasticsearch:8.11.0")
    )
    .withEnv("discovery.type", "single-node")
    .withEnv("xpack.security.enabled", "false")
    .withStartupTimeout(Duration.ofMinutes(2));  // ES 启动较慢
```

**注意事项**：
- 禁用安全认证简化测试
- 增加启动超时时间（ES 启动需要 30-60 秒）
- 单节点模式减少资源消耗

### 2.2 动态属性注入

使用 `@DynamicPropertySource` 将容器信息注入 Spring 环境：

```java
@DynamicPropertySource
static void configureProperties(DynamicPropertyRegistry registry) {
    // MySQL
    registry.add("spring.datasource.url", mysql::getJdbcUrl);
    registry.add("spring.datasource.username", mysql::getUsername);
    registry.add("spring.datasource.password", mysql::getPassword);
    
    // Redis
    registry.add("spring.redis.host", redis::getHost);
    registry.add("spring.redis.port", () -> redis.getMappedPort(6379));
    
    // Elasticsearch
    registry.add("spring.elasticsearch.uris", () -> 
        Collections.singletonList("http://" + elasticsearch.getHttpHostAddress()));
}
```

### 2.3 完整问答流程测试

**测试目标**：验证从 HTTP 请求到数据库持久化的完整流程

**测试步骤**：
1. 准备 ES 测试数据（向量文档）
2. 发送问答请求
3. 验证检索结果正确性
4. 验证 LLM 调用
5. 验证会话创建
6. 验证消息保存
7. 验证 Redis 缓存更新

**示例代码**：

```java
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class ChatServiceIntegrationTest {
    
    @Autowired
    private ChatService chatService;
    
    @Autowired
    private ConversationMapper conversationMapper;
    
    @Autowired
    private MessageMapper messageMapper;
    
    @Autowired
    private ElasticsearchTemplate elasticsearchTemplate;
    
    @BeforeEach
    void setUp() {
        // 初始化 ES 索引
        elasticsearchTemplate.indexOps(VectorDocument.class).create();
        elasticsearchTemplate.indexOps(VectorDocument.class).putMapping();
        
        // 插入测试文档
        insertTestDocuments();
    }
    
    @Test
    @Transactional  // 测试结束后自动回滚
    void testFullChatFlow() {
        // 准备请求
        ChatRequest request = new ChatRequest();
        request.setKbId(1L);
        request.setMessage("Spring Boot 是什么？");
        Long userId = 1001L;
        
        // 执行问答
        ChatResponse response = chatService.chat(request, userId);
        
        // 验证响应
        assertNotNull(response);
        assertNotNull(response.getAnswer());
        assertNotNull(response.getConversationId());
        assertFalse(response.getCitations().isEmpty());
        
        // 验证会话创建
        Conversation conversation = conversationMapper.selectById(
            response.getConversationId()
        );
        assertNotNull(conversation);
        assertEquals(userId, conversation.getUserId());
        assertEquals("Spring Boot 是什么？", conversation.getLastMessage());
        
        // 验证消息保存
        List<Message> messages = messageMapper.selectList(
            new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, response.getConversationId())
                .orderByAsc(Message::getCreateTime)
        );
        assertEquals(2, messages.size());
        assertEquals("user", messages.get(0).getRole());
        assertEquals("assistant", messages.get(1).getRole());
    }
    
    private void insertTestDocuments() {
        VectorDocument doc = new VectorDocument();
        doc.setKbId(1L);
        doc.setDocId(100L);
        doc.setChunkId(1000L);
        doc.setContent("Spring Boot 是一个用于简化 Spring 应用开发的框架，提供自动配置和起步依赖");
        doc.setVector(Collections.nCopies(768, 0.1f));
        
        elasticsearchTemplate.save(doc);
        elasticsearchTemplate.indexOps(VectorDocument.class).refresh();
    }
}
```

### 2.4 多轮对话测试

**测试目标**：验证上下文缓存和多轮对话的连贯性

**测试步骤**：
1. 第一轮对话：询问 "什么是 Spring Boot？"
2. 第二轮对话：询问 "它有什么优点？"（依赖上下文）
3. 验证第二轮的 Prompt 包含第一轮的内容

**示例代码**：

```java
@Test
@Transactional
void testMultiTurnConversation() {
    Long userId = 1001L;
    
    // 第一轮对话
    ChatRequest request1 = new ChatRequest();
    request1.setKbId(1L);
    request1.setMessage("什么是 Spring Boot？");
    
    ChatResponse response1 = chatService.chat(request1, userId);
    Long conversationId = response1.getConversationId();
    
    // 第二轮对话（不指定 kbId，依赖上下文）
    ChatRequest request2 = new ChatRequest();
    request2.setConversationId(conversationId);
    request2.setMessage("它有什么优点？");
    
    ChatResponse response2 = chatService.chat(request2, userId);
    
    // 验证第二轮回答提到了 Spring Boot
    assertTrue(response2.getAnswer().contains("Spring Boot") || 
               response2.getAnswer().contains("框架"));
    
    // 验证消息历史
    List<Message> messages = messageMapper.selectList(
        new LambdaQueryWrapper<Message>()
            .eq(Message::getConversationId, conversationId)
            .orderByAsc(Message::getCreateTime)
    );
    assertEquals(4, messages.size());  // 2轮 * 2条消息
}
```

### 2.5 流式响应测试

**测试目标**：验证 SSE 格式和流式数据传输

**测试步骤**：
1. 使用 WebTestClient 发起流式请求
2. 验证 Content-Type 为 text/event-stream
3. 验证数据块格式为 "data: xxx\n\n"
4. 验证数据完整性

**示例代码**：

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ChatStreamIntegrationTest {
    
    @Autowired
    private WebTestClient webTestClient;
    
    @Test
    void testStreamResponseFormat() {
        ChatRequest request = new ChatRequest();
        request.setKbId(1L);
        request.setMessage("测试流式输出");
        
        List<String> chunks = webTestClient.post()
            .uri("/api/chat/stream")
            .header("X-User-Id", "1001")
            .bodyValue(request)
            .accept(MediaType.TEXT_EVENT_STREAM)
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM)
            .returnResult(String.class)
            .getResponseBody()
            .take(10)  // 只取前 10 个数据块
            .collectList()
            .block();
        
        assertNotNull(chunks);
        assertFalse(chunks.isEmpty());
        
        // 验证每个数据块格式
        for (String chunk : chunks) {
            assertTrue(chunk.startsWith("data: "), 
                "数据块格式错误: " + chunk);
        }
    }
}
```

## 3. Mock 策略详解

### 3.1 WebClient Mock

WebClient 是响应式 HTTP 客户端，Mock 较为复杂：

```java
@Mock
private WebClient webClient;

@Mock
private WebClient.RequestBodyUriSpec requestBodyUriSpec;

@Mock
private WebClient.RequestBodySpec requestBodySpec;

@Mock
private WebClient.ResponseSpec responseSpec;

@BeforeEach
void setUp() {
    // 链式调用 Mock
    when(webClient.post()).thenReturn(requestBodyUriSpec);
    when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
    when(requestBodySpec.contentType(any())).thenReturn(requestBodySpec);
    when(requestBodySpec.bodyValue(any())).thenReturn(requestBodySpec);
    when(requestBodySpec.retrieve()).thenReturn(responseSpec);
}

@Test
void testWebClientCall() {
    when(responseSpec.bodyToMono(String.class))
        .thenReturn(Mono.just("response"));
    
    String result = service.callExternalApi();
    
    assertEquals("response", result);
    verify(webClient).post();
}
```

### 3.2 ElasticsearchTemplate Mock

```java
@Mock
private ElasticsearchTemplate elasticsearchTemplate;

@Test
void testSearch() {
    // Mock SearchHits
    SearchHit<Map<String, Object>> hit = mock(SearchHit.class);
    when(hit.getContent()).thenReturn(createMockSource());
    when(hit.getScore()).thenReturn(0.85f);
    
    SearchHits<Map<String, Object>> searchHits = new SearchHitsImpl<>(
        1, TotalHitsRelation.EQUAL_TO, 1.0f, null,
        Collections.singletonList(hit), null, null
    );
    
    when(elasticsearchTemplate.search(any(Query.class), eq(Map.class)))
        .thenReturn(searchHits);
    
    List<RetrievalResult> results = retrievalService.retrieve("query", 1L);
    
    assertEquals(1, results.size());
}
```

### 3.3 Redis Mock

```java
@Mock
private StringRedisTemplate redisTemplate;

@Mock
private ListOperations<String, String> listOperations;

@BeforeEach
void setUp() {
    when(redisTemplate.opsForList()).thenReturn(listOperations);
}

@Test
void testContextCache() {
    when(listOperations.range(anyString(), anyLong(), anyLong()))
        .thenReturn(Arrays.asList(
            "{\"role\":\"user\",\"content\":\"问题\"}",
            "{\"role\":\"assistant\",\"content\":\"回答\"}"
        ));
    
    List<Map<String, String>> context = chatService.getContextFromRedis(1L);
    
    assertEquals(2, context.size());
}
```

## 4. 测试数据工厂

### 4.1 对象工厂类

创建 `TestDataFactory` 工具类：

```java
public class TestDataFactory {
    
    public static ChatRequest createChatRequest(Long kbId, String message) {
        ChatRequest request = new ChatRequest();
        request.setKbId(kbId);
        request.setMessage(message);
        return request;
    }
    
    public static RetrievalResult createRetrievalResult(
        Long chunkId, Long docId, String content, double score
    ) {
        RetrievalResult result = new RetrievalResult();
        result.setChunkId(chunkId);
        result.setDocId(docId);
        result.setContent(content);
        result.setScore(score);
        result.setSourceType("vector");
        return result;
    }
    
    public static VectorDocument createVectorDocument(
        Long kbId, Long docId, Long chunkId, String content
    ) {
        VectorDocument doc = new VectorDocument();
        doc.setKbId(kbId);
        doc.setDocId(docId);
        doc.setChunkId(chunkId);
        doc.setContent(content);
        doc.setVector(Collections.nCopies(768, 0.1f));
        doc.setMetadata(new HashMap<>());
        return doc;
    }
    
    public static Conversation createConversation(Long userId, String title) {
        Conversation conv = new Conversation();
        conv.setUserId(userId);
        conv.setTitle(title);
        conv.setLastMessage("最后一条消息");
        conv.setCreateTime(LocalDateTime.now());
        return conv;
    }
}
```

### 4.2 使用工厂简化测试

```java
@Test
void testChatWithFactory() {
    // 使用工厂创建测试数据
    ChatRequest request = TestDataFactory.createChatRequest(
        1L, "什么是 RAG？"
    );
    
    RetrievalResult result = TestDataFactory.createRetrievalResult(
        1L, 100L, "RAG 是检索增强生成", 0.9
    );
    
    when(retrievalService.retrieve(anyString(), anyLong()))
        .thenReturn(Arrays.asList(result));
    
    // 测试逻辑...
}
```

## 5. 断言最佳实践

### 5.1 使用 AssertJ

```java
import static org.assertj.core.api.Assertions.*;

@Test
void testAssertJExamples() {
    ChatResponse response = chatService.chat(request, userId);
    
    // 流畅断言
    assertThat(response)
        .isNotNull()
        .extracting(ChatResponse::getAnswer, ChatResponse::getConversationId)
        .doesNotContainNull();
    
    assertThat(response.getCitations())
        .isNotEmpty()
        .hasSize(3)
        .allMatch(citation -> citation.getChunkId() != null);
    
    // 集合断言
    assertThat(messages)
        .extracting(Message::getRole)
        .containsExactly("user", "assistant");
    
    // 异常断言
    assertThatThrownBy(() -> service.process(null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("不能为空");
}
```

### 5.2 自定义断言

对于复杂对象，创建自定义断言类：

```java
public class ChatResponseAssert extends AbstractAssert<ChatResponseAssert, ChatResponse> {
    
    public ChatResponseAssert(ChatResponse actual) {
        super(actual, ChatResponseAssert.class);
    }
    
    public static ChatResponseAssert assertThat(ChatResponse actual) {
        return new ChatResponseAssert(actual);
    }
    
    public ChatResponseAssert hasValidAnswer() {
        isNotNull();
        if (actual.getAnswer() == null || actual.getAnswer().isEmpty()) {
            failWithMessage("Expected answer to be not empty");
        }
        return this;
    }
    
    public ChatResponseAssert hasCitations(int expectedCount) {
        isNotNull();
        if (actual.getCitations().size() != expectedCount) {
            failWithMessage(
                "Expected %d citations but got %d",
                expectedCount, actual.getCitations().size()
            );
        }
        return this;
    }
}

// 使用
assertThat(response)
    .hasValidAnswer()
    .hasCitations(3);
```

## 6. 测试隔离与清理

### 6.1 事务回滚

```java
@SpringBootTest
@Transactional  // 测试结束后自动回滚所有数据库操作
class ChatServiceIntegrationTest {
    // 测试方法
}
```

### 6.2 手动清理

```java
@AfterEach
void tearDown() {
    // 清理 ES
    elasticsearchTemplate.indexOps(VectorDocument.class).delete();
    
    // 清理 Redis
    Set<String> keys = redisTemplate.keys("chat:context:*");
    if (keys != null && !keys.isEmpty()) {
        redisTemplate.delete(keys);
    }
}
```

### 6.3 唯一标识避免冲突

```java
@Test
void testConcurrentChats() {
    // 使用时间戳或 UUID 避免数据冲突
    Long uniqueKbId = System.currentTimeMillis();
    
    ChatRequest request1 = TestDataFactory.createChatRequest(
        uniqueKbId, "问题1"
    );
    ChatRequest request2 = TestDataFactory.createChatRequest(
        uniqueKbId, "问题2"
    );
    
    // 测试逻辑...
}
```

## 7. 相关文档

- [测试策略与环境](chat-service测试策略与环境.md) - 测试框架和配置
- [测试用例示例](chat-service测试用例示例.md) - 完整测试代码
- [测试执行与报告](chat-service测试执行与报告.md) - 测试运行和覆盖率

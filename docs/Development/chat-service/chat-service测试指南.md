# chat-service 测试指南

## 1. 单元测试

### 1.1 RetrievalService 测试

#### 测试向量检索

```java
@SpringBootTest
class RetrievalServiceTest {
    
    @Autowired
    private RetrievalService retrievalService;
    
    @Test
    void testVectorSearch() {
        // 准备测试数据
        String query = "如何配置 JWT 认证？";
        Long kbId = 1L;
        
        // 执行检索
        List<RetrievalResult> results = retrievalService.retrieve(query, kbId);
        
        // 验证结果
        assertNotNull(results);
        assertFalse(results.isEmpty());
        
        // 验证 kb_id 过滤生效
        for (RetrievalResult result : results) {
            assertEquals(kbId, result.getKbId());
        }
    }
    
    @Test
    void testRrfFusionRanking() {
        // 模拟向量检索结果
        List<RetrievalResult> vectorResults = Arrays.asList(
            createResult(1L, 0.9),
            createResult(2L, 0.8),
            createResult(3L, 0.7)
        );
        
        // 模拟全文检索结果
        List<RetrievalResult> textResults = Arrays.asList(
            createResult(2L, 0.85),
            createResult(4L, 0.75),
            createResult(5L, 0.65)
        );
        
        // 执行融合排序
        List<RetrievalResult> fused = retrievalService.fusionRank(vectorResults, textResults);
        
        // 验证 chunkId=2 的结果排名靠前（在两个列表中都出现）
        assertEquals(2L, fused.get(0).getChunkId());
    }
    
    private RetrievalResult createResult(Long chunkId, double score) {
        RetrievalResult result = new RetrievalResult();
        result.setChunkId(chunkId);
        result.setScore(score);
        return result;
    }
}
```

#### 测试边界情况

```java
@Test
void testEmptyQuery() {
    assertThrows(IllegalArgumentException.class, () -> {
        retrievalService.retrieve("", 1L);
    });
}

@Test
void testNonExistentKbId() {
    List<RetrievalResult> results = retrievalService.retrieve("test", 999L);
    assertTrue(results.isEmpty());
}
```

### 1.2 ChatService 测试

#### 测试正常问答流程

```java
@SpringBootTest
class ChatServiceTest {
    
    @Autowired
    private ChatService chatService;
    
    @MockBean
    private LlmService llmService;
    
    @Test
    void testChatSuccess() {
        // Mock LLM 返回
        when(llmService.chat(anyString()))
            .thenReturn("这是 AI 生成的答案");
        
        // 构建请求
        ChatRequest request = new ChatRequest();
        request.setKbId(1L);
        request.setMessage("什么是 RAG？");
        
        // 执行问答
        ChatResponse response = chatService.chat(request, 1001L);
        
        // 验证结果
        assertNotNull(response);
        assertNotNull(response.getAnswer());
        assertNotNull(response.getCitations());
    }
}
```

#### 测试检索为空的情况

```java
@Test
void testNoRetrievalResults() {
    ChatRequest request = new ChatRequest();
    request.setKbId(1L);
    request.setMessage("一个不存在的问题");
    
    ChatResponse response = chatService.chat(request, 1001L);
    
    assertEquals("根据当前知识库内容无法确定该问题的答案。", 
        response.getAnswer());
    assertTrue(response.getCitations().isEmpty());
}
```

#### 测试会话创建逻辑

```java
@Test
void testCreateConversationWhenNull() {
    ChatRequest request = new ChatRequest();
    request.setKbId(1L);
    request.setMessage("测试问题");
    request.setConversationId(null); // 不传会话 ID
    
    ChatResponse response = chatService.chat(request, 1001L);
    
    // 验证自动创建了会话
    assertNotNull(response);
    // 可通过数据库验证会话记录已创建
}
```

### 1.3 LlmService 测试

#### 测试正常调用

```java
@SpringBootTest
class LlmServiceTest {
    
    @Autowired
    private LlmService llmService;
    
    @Test
    void testChatSuccess() {
        String answer = llmService.chat("你好");
        
        assertNotNull(answer);
        assertFalse(answer.isEmpty());
    }
}
```

#### 测试超时降级

```java
@Test
void testTimeoutFallback() {
    // 模拟超时场景（可通过 WireMock 或 Testcontainers）
    String answer = llmService.chat("长时间运行的问题");
    
    assertEquals("当前服务繁忙，请稍后重试", answer);
}
```

### 1.4 PromptBuilder 测试

#### 测试正常拼接

```java
@Test
void testBuildPromptWithResults() {
    String question = "什么是微服务？";
    List<RetrievalResult> results = Arrays.asList(
        createResult("微服务是一种架构风格..."),
        createResult("每个微服务独立部署...")
    );
    
    String prompt = chatService.buildPrompt(question, results);
    
    assertTrue(prompt.contains("微服务是一种架构风格"));
    assertTrue(prompt.contains("每个微服务独立部署"));
    assertTrue(prompt.contains(question));
}
```

#### 测试超长截断

```java
@Test
void testPromptLengthLimit() {
    String question = "测试问题";
    List<RetrievalResult> results = IntStream.range(0, 20)
        .mapToObj(i -> createResult("重复内容 ".repeat(50)))
        .collect(Collectors.toList());
    
    String prompt = chatService.buildPrompt(question, results);
    
    assertTrue(prompt.length() <= 4000); // 总长度不超过限制
}
```

#### 测试空引用处理

```java
@Test
void testBuildPromptWithEmptyResults() {
    String prompt = chatService.buildPrompt("问题", Collections.emptyList());
    
    assertTrue(prompt.contains("根据当前知识库内容无法确定"));
}
```

## 2. 集成测试

### 2.1 完整问答链路测试

```java
@SpringBootTest
@AutoConfigureMockMvc
class ChatIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ElasticsearchRestTemplate esTemplate;
    
    @BeforeEach
    void setUp() {
        // 在 ES 中预置测试数据
        indexTestDocuments();
    }
    
    @Test
    void testFullChatFlow() throws Exception {
        // 构建请求
        ChatRequest request = new ChatRequest();
        request.setKbId(1L);
        request.setMessage("JWT 认证如何配置？");
        
        // 发送请求
        MvcResult result = mockMvc.perform(post("/api/chat/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonUtils.toJson(request))
                .header("X-User-Id", "1001"))
            .andExpect(status().isOk())
            .andReturn();
        
        // 解析响应
        String responseBody = result.getResponse().getContentAsString();
        Result<ChatResponse> apiResult = JsonUtils.fromJson(
            responseBody, 
            new TypeReference<Result<ChatResponse>>() {}
        );
        
        // 验证结果
        assertEquals(200, apiResult.getCode());
        assertNotNull(apiResult.getData());
        assertNotNull(apiResult.getData().getAnswer());
        assertFalse(apiResult.getData().getCitations().isEmpty());
    }
    
    private void indexTestDocuments() {
        // 向 ES 插入测试文档
        VectorDocument doc = new VectorDocument();
        doc.setKbId(1L);
        doc.setDocId(10L);
        doc.setChunkId(100L);
        doc.setContent("JWT 认证通过 API Gateway 实现...");
        doc.setVector(generateTestVector());
        
        esTemplate.save(doc);
        esTemplate.indexOps(VectorDocument.class).refresh();
    }
}
```

### 2.2 流式接口测试

```java
@Test
void testChatStream() throws Exception {
    ChatRequest request = new ChatRequest();
    request.setKbId(1L);
    request.setMessage("测试流式输出");
    
    mockMvc.perform(post("/api/chat/stream")
            .contentType(MediaType.APPLICATION_JSON)
            .content(JsonUtils.toJson(request))
            .header("X-User-Id", "1001")
            .accept(MediaType.TEXT_EVENT_STREAM))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM))
        .andExpect(result -> {
            String response = result.getResponse().getContentAsString();
            assertTrue(response.contains("data:")); // SSE 格式
        });
}
```

### 2.3 多轮对话测试

```java
@Test
void testMultiTurnConversation() throws Exception {
    Long conversationId = null;
    
    // 第一轮对话
    ChatRequest request1 = new ChatRequest();
    request1.setKbId(1L);
    request1.setMessage("什么是 Spring Boot？");
    
    MvcResult result1 = mockMvc.perform(post("/api/chat/ask")
            .contentType(MediaType.APPLICATION_JSON)
            .content(JsonUtils.toJson(request1))
            .header("X-User-Id", "1001"))
        .andExpect(status().isOk())
        .andReturn();
    
    ChatResponse response1 = extractResponse(result1);
    conversationId = response1.getConversationId();
    
    // 第二轮对话（使用上一轮的会话 ID）
    ChatRequest request2 = new ChatRequest();
    request2.setKbId(1L);
    request2.setMessage("它有什么优点？");
    request2.setConversationId(conversationId);
    
    MvcResult result2 = mockMvc.perform(post("/api/chat/ask")
            .contentType(MediaType.APPLICATION_JSON)
            .content(JsonUtils.toJson(request2))
            .header("X-User-Id", "1001"))
        .andExpect(status().isOk())
        .andReturn();
    
    ChatResponse response2 = extractResponse(result2);
    
    // 验证上下文连贯性
    assertNotNull(response2.getAnswer());
    // 答案应该能理解"它"指的是 Spring Boot
}
```

## 3. 手工联调测试

### 3.1 测试工具推荐

- **Postman**：适合测试 HTTP 接口
- **curl**：命令行快速测试
- **浏览器开发者工具**：测试 WebSocket/SSE
- **Kibana Console**：验证 ES 数据

### 3.2 典型测试场景

#### 场景 1：普通问答

**请求**：

```bash
curl -X POST http://localhost:8084/api/chat/ask \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1001" \
  -d '{
    "kbId": 1,
    "message": "这个项目的认证方式是什么？"
  }'
```

**验证点**：

- 返回状态码 200
- answer 字段非空
- citations 包含至少一条引用
- 引用中的 chunkId 和 docId 有效

#### 场景 2：流式问答

**请求**：

```bash
curl -X POST http://localhost:8084/api/chat/stream \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1001" \
  -H "Accept: text/event-stream" \
  -d '{
    "kbId": 1,
    "message": "请详细介绍一下 RAG 技术"
  }'
```

**验证点**：

- 首字返回延迟小于 2 秒
- 数据以 `data:` 格式逐块推送
- 最终能收到完整回答
- 无乱码或中断

#### 场景 3：无匹配结果

**请求**：

```bash
curl -X POST http://localhost:8084/api/chat/ask \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1001" \
  -d '{
    "kbId": 1,
    "message": "xyz123abc 这个完全不相关的内容"
  }'
```

**验证点**：

- 返回友好提示："根据当前知识库内容无法确定"
- citations 为空列表
- 不会返回模型编造的内容

#### 场景 4：多轮对话

**第一轮**：

```bash
curl -X POST http://localhost:8084/api/chat/ask \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1001" \
  -d '{
    "kbId": 1,
    "message": "什么是微服务？"
  }'
```

记录返回的 `conversationId`。

**第二轮**：

```bash
curl -X POST http://localhost:8084/api/chat/ask \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1001" \
  -d '{
    "kbId": 1,
    "conversationId": 12345,
    "message": "它有什么优缺点？"
  }'
```

**验证点**：

- 第二轮能理解"它"指代微服务
- Redis 中缓存了上下文
- MySQL 中保存了完整的对话历史

#### 场景 5：并发请求

使用 Apache Bench 或 JMeter 测试并发性能：

```bash
ab -n 100 -c 10 -p request.json -T application/json \
  http://localhost:8084/api/chat/ask
```

**验证点**：

- 平均响应时间可接受（如 < 3 秒）
- 无请求失败
- ES 和 LLM 服务无过载

### 3.3 调试技巧

#### 查看检索结果

在开发环境临时返回调试信息：

```java
@GetMapping("/debug/retrieve")
public List<RetrievalResult> debugRetrieve(@RequestParam String query, 
                                            @RequestParam Long kbId) {
    return retrievalService.retrieve(query, kbId);
}
```

#### 查看构建的 Prompt

```java
@GetMapping("/debug/prompt")
public String debugPrompt(@RequestParam String query, 
                          @RequestParam Long kbId) {
    List<RetrievalResult> results = retrievalService.retrieve(query, kbId);
    return chatService.buildPrompt(query, results);
}
```

#### 监控各环节耗时

在日志中观察：

```
2024-01-01 12:00:00.100 [http-nio-8084-exec-1] INFO  - 检索耗时: 150ms
2024-01-01 12:00:00.120 [http-nio-8084-exec-1] INFO  - Prompt 构建耗时: 20ms
2024-01-01 12:00:02.500 [http-nio-8084-exec-1] INFO  - LLM 调用耗时: 2380ms
```

## 4. 性能测试

### 4.1 压力测试指标

| 指标 | 目标值 |
|------|--------|
| 平均响应时间 | < 3 秒 |
| P95 响应时间 | < 5 秒 |
| QPS | > 10 |
| 错误率 | < 1% |

### 4.2 测试工具

- **JMeter**：图形化压测工具
- **wrk**：高性能 HTTP 压测工具
- **Gatling**：基于 Scala 的压测框架

### 4.3 JMeter 测试计划示例

1. 线程组：100 个用户， ramp-up 时间 10 秒
2. HTTP Request：POST /api/chat/ask
3. 监听器：查看结果树、聚合报告

## 5. 测试覆盖率要求

### 5.1 代码覆盖率目标

| 模块 | 行覆盖率 | 分支覆盖率 |
|------|----------|------------|
| RetrievalService | > 80% | > 70% |
| ChatService | > 75% | > 65% |
| EmbeddingService | > 70% | > 60% |
| LlmService | > 70% | > 60% |

### 5.2 生成覆盖率报告

```bash
mvn clean test jacoco:report
```

报告位置：`target/site/jacoco/index.html`

## 6. 常见问题排查

### 6.1 检索结果为空

**检查步骤**：

1. 确认 ES 中有数据：`curl localhost:9200/knowledge_chunks/_count`
2. 确认 kbId 正确
3. 确认 embedding 维度一致
4. 查看 ES 查询日志

### 6.2 LLM 调用超时

**检查步骤**：

1. 确认 LLM 服务正常运行
2. 检查网络连接
3. 查看 LLM 服务日志
4. 调整 timeout 配置

### 6.3 流式响应中断

**检查步骤**：

1. 检查 WebClient 配置
2. 确认 Content-Type 为 `text/event-stream`
3. 查看网关日志
4. 测试直连 chat-service（绕过网关）

## 7. 相关文档

- [核心功能实现](./chat-service核心功能实现.md)
- [开发坑点与最佳实践](./chat-service开发坑点与最佳实践.md)
- [模块概述](./chat-service模块概述.md)

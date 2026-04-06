# chat-service 架构设计

## 1. 模块目录结构

### 1.1 推荐目录结构

```text
chat-service
├── src/main/java/com/aetherkb/chat
│   ├── controller
│   │   └── ChatController.java
│   ├── service
│   │   ├── RetrievalService.java
│   │   ├── ChatService.java
│   │   ├── EmbeddingService.java
│   │   ├── LlmService.java
│   │   └── PythonLlmClient.java
│   ├── dto
│   │   ├── ChatRequest.java
│   │   ├── ChatResponse.java
│   │   ├── RetrievalResult.java
│   │   └── CitationDTO.java
│   ├── entity
│   │   └── VectorDocument.java
│   ├── mapper
│   │   ├── ConversationMapper.java
│   │   └── MessageMapper.java
│   ├── config
│   │   ├── WebClientConfig.java
│   │   ├── ElasticsearchConfig.java
│   │   └── ChatServiceConfig.java
│   ├── websocket
│   │   └── ChatWebSocketHandler.java
│   └── ChatServiceApplication.java
└── src/main/resources
    └── application.yml
```

### 1.2 目录说明

- **controller**：对外提供 REST API 接口
- **service**：核心业务逻辑层
- **dto**：数据传输对象
- **entity**：实体类（与数据库/ES 映射）
- **mapper**：MyBatis Plus Mapper 接口
- **config**：配置类
- **websocket**：WebSocket 处理器（第二阶段实现）

## 2. 核心组件设计

### 2.1 RetrievalService（检索服务）

#### 职责

负责从 Elasticsearch 中检索相关知识片段，支持向量检索、全文检索和融合排序。

#### 核心方法

```java
public interface RetrievalService {
    /**
     * 检索相关知识
     * @param query 用户问题
     * @param kbId 知识库 ID
     * @return 检索结果列表
     */
    List<RetrievalResult> retrieve(String query, Long kbId);
}
```

#### 检索流程

```text
query
 -> EmbeddingService.getEmbedding(query)
 -> vectorSearch(queryVector, kbId)
 -> textSearch(query, kbId)
 -> fusionRank(vectorResults, textResults)
 -> topK results
```

### 2.2 EmbeddingService（向量化服务）

#### 职责

将用户查询文本转换为向量表示，用于后续的向量检索。

#### 核心方法

```java
public interface EmbeddingService {
    /**
     * 获取文本的向量表示
     * @param text 输入文本
     * @return 向量列表
     */
    List<Float> getEmbedding(String text);
}
```

#### 注意事项

1. 空 query 要直接拒绝
2. 过长的 query 需要截断
3. 向量维度必须与 ES 中 `dense_vector.dims` 保持一致（768 维）
4. 添加超时控制和重试机制

### 2.3 LlmService（大模型服务）

#### 职责

封装对 Python LLM 服务的调用，支持同步和流式两种模式。

#### 核心方法

```java
public interface LlmService {
    /**
     * 同步调用 LLM
     * @param prompt 提示词
     * @return LLM 返回的答案
     */
    String chat(String prompt);
    
    /**
     * 流式调用 LLM
     * @param prompt 提示词
     * @return 流式响应
     */
    Flux<String> chatStream(String prompt);
}
```

#### 实现建议

参考大模型接入层文档，使用以下技术栈：

- 基于 WebClient 构建 HTTP 客户端
- 使用 LlmProperties 管理配置
- 集成 Resilience4j CircuitBreaker + Retry
- 出错时统一降级返回"当前服务繁忙，请稍后重试"

### 2.4 ChatService（问答服务）

#### 职责

编排完整的 RAG 流程，包括检索、Prompt 构建、LLM 调用、消息持久化等。

#### 核心方法

```java
public interface ChatService {
    /**
     * 同步问答
     * @param request 问答请求
     * @param userId 用户 ID
     * @return 问答响应
     */
    ChatResponse chat(ChatRequest request, Long userId);
    
    /**
     * 流式问答
     * @param request 问答请求
     * @param userId 用户 ID
     * @return 流式响应
     */
    Flux<String> chatStream(ChatRequest request, Long userId);
}
```

#### 处理流程（完整版本）

1. 获取或创建会话
2. 检索相关知识
3. 构建 Prompt
4. 保存用户消息
5. 更新会话最后消息
6. 流式调用 LLM
7. 完成后保存 assistant 回复
8. 更新上下文缓存

## 3. 数据模型设计

### 3.1 ChatRequest（问答请求）

```java
public class ChatRequest {
    private Long kbId;              // 知识库 ID
    private String message;         // 用户问题
    private Long conversationId;    // 会话 ID（可选）
}
```

### 3.2 ChatResponse（问答响应）

```java
public class ChatResponse {
    private String answer;                  // AI 回答
    private List<CitationDTO> citations;    // 引用来源
}
```

### 3.3 RetrievalResult（检索结果）

```java
public class RetrievalResult {
    private Long chunkId;           // 切片 ID
    private Long docId;             // 文档 ID
    private String content;         // 内容片段
    private Double score;           // 相似度分数
    private String sourceType;      // 来源类型（vector/text/fusion）
}
```

### 3.4 CitationDTO（引用溯源）

```java
public class CitationDTO {
    private Long chunkId;       // 切片 ID
    private Long docId;         // 文档 ID
    private String snippet;     // 内容摘要
    private Double score;       // 相似度分数
}
```

## 4. 会话管理策略

### 4.1 当前阶段方案（方案 A）

在 chat-service 内部完成基础会话能力：

- `conversationId == null` 时创建新会话
- 使用 `ConversationMapper` 和 `MessageMapper` 存储消息
- Redis 缓存最近上下文消息（默认保留 10 条）

**优点**：开发快速，容易形成最小闭环  
**缺点**：服务边界不够清晰

### 4.2 最终目标方案（方案 B）

将会话管理彻底交给 conversation-service：

- chat-service 通过 OpenFeign 调用 conversation-service
- chat-service 专注于 RAG 问答逻辑
- conversation-service 负责会话生命周期管理

**优点**：架构清晰，职责分明  
**缺点**：联调复杂度增加

### 4.3 实施建议

先用方案 A 快速跑通闭环，待问答链路稳定后再逐步重构为方案 B。

## 5. Redis 上下文缓存设计

### 5.1 缓存键设计

```text
chat:context:{conversationId}
```

### 5.2 缓存内容格式

```json
[
  {"role": "user", "content": "..."},
  {"role": "assistant", "content": "..."}
]
```

### 5.3 缓存策略

- 最大消息数：10 条
- 过期时间：根据业务需求设置（如 30 分钟）
- 更新策略：每次对话后追加新消息，超出限制则移除最早的消息

### 5.4 为什么使用 Redis

- MySQL 适合做永久历史存储
- Redis 适合放最近的热上下文，查询速度更快
- 减少数据库压力，提升响应性能

## 6. 流式响应架构

### 6.1 SSE（Server-Sent Events）

第一版推荐使用 SSE 实现流式输出：

```java
@PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<String> chatStream(@RequestBody ChatRequest request) {
    return chatService.chatStream(request, getUserId());
}
```

**优点**：实现简单，浏览器原生支持  
**适用场景**：单向流式推送

### 6.2 WebSocket

第二版可考虑升级为 WebSocket：

- 路径：`/ws/chat/**`
- Gateway 已预留路由：`lb:ws://chat-service`

**优点**：双向通信，更灵活  
**适用场景**：需要客户端主动推送的场景

### 6.3 实施节奏

1. 先实现 SSE（成本低，快速验证）
2. 再考虑 WebSocket（功能增强）

## 7. 引用溯源设计

### 7.1 必要性

引用溯源能显著提高：

- 用户信任感
- 答案可解释性
- 项目面试亮点

### 7.2 返回字段

每个引用应包含：

- chunkId：切片 ID
- docId：文档 ID
- snippet：内容摘要
- score：相似度分数
- sourceType：来源类型（vector / text / fusion）

### 7.3 实现要点

在 RetrievalService 返回结果时保留完整的元数据信息，ChatService 将其转换为 CitationDTO 返回给前端。

## 8. 相关文档

- [核心功能实现](./chat-service核心功能实现.md)
- [配置与集成](./chat-service配置与集成.md)
- [开发坑点与最佳实践](./chat-service开发坑点与最佳实践.md)

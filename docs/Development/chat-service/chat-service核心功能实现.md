# chat-service 核心功能实现

## 1. RetrievalService 实现

### 1.1 接口定义

```java
public interface RetrievalService {
    List<RetrievalResult> retrieve(String query, Long kbId);
}
```

### 1.2 实现步骤

#### 第一步：Query 向量化

调用 EmbeddingService 将用户问题转换为向量：

```java
List<Float> queryVector = embeddingService.getEmbedding(query);
```

#### 第二步：向量检索

使用 ES 的 `knn` 查询进行向量相似度搜索：

```java
NativeSearchQueryBuilder queryBuilder = new NativeSearchQueryBuilder();
queryBuilder.withQuery(
    QueryBuilders.knnQuery("vector", queryVector)
        .k(topK)
        .numCandidates(topK * 2)
        .filter(QueryBuilders.termQuery("kb_id", kbId))
);
```

**关键参数说明**：

- field：`vector`（ES 中的向量字段名）
- k：返回结果数量（topK）
- numCandidates：候选集大小（建议为 topK 的 2 倍）
- filter：按 `kb_id` 过滤，确保只检索指定知识库

#### 第三步：全文检索

对 `content` 字段执行 `match` 查询：

```java
NativeSearchQueryBuilder textQueryBuilder = new NativeSearchQueryBuilder();
textQueryBuilder.withQuery(
    QueryBuilders.boolQuery()
        .must(QueryBuilders.matchQuery("content", query))
        .filter(QueryBuilders.termQuery("kb_id", kbId))
);
```

#### 第四步：融合排序（RRF）

使用倒数排名融合（Reciprocal Rank Fusion）算法合并两种检索结果：

```java
private List<RetrievalResult> fusionRank(
    List<RetrievalResult> vectorResults,
    List<RetrievalResult> textResults
) {
    Map<String, Double> scoreMap = new HashMap<>();
    
    // 向量检索得分
    for (int i = 0; i < vectorResults.size(); i++) {
        String key = vectorResults.get(i).getChunkId().toString();
        double score = 1.0 / (60 + i + 1);
        scoreMap.merge(key, score, Double::sum);
    }
    
    // 全文检索得分
    for (int i = 0; i < textResults.size(); i++) {
        String key = textResults.get(i).getChunkId().toString();
        double score = 1.0 / (60 + i + 1);
        scoreMap.merge(key, score, Double::sum);
    }
    
    // 按融合得分排序
    return scoreMap.entrySet().stream()
        .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
        .limit(topK)
        .map(entry -> buildRetrievalResult(entry.getKey()))
        .collect(Collectors.toList());
}
```

**RRF 优势**：

- 比纯向量检索召回率更高
- 比纯全文检索语义理解更好
- 实现简单，无需训练重排模型

### 1.3 注意事项

- ES 字段名必须与 task-service 建索引时保持一致（使用下划线命名：`kb_id`、`chunk_id`）
- 向量维度必须一致（768 维）
- 检索结果需要做去重处理

## 2. EmbeddingService 实现

### 2.1 接口定义

```java
public interface EmbeddingService {
    List<Float> getEmbedding(String text);
}
```

### 2.2 实现要点

#### 调用 Python Embedding 服务

```java
@Service
public class EmbeddingServiceImpl implements EmbeddingService {
    
    @Autowired
    private WebClient webClient;
    
    @Value("${embedding.service.url}")
    private String embeddingUrl;
    
    @Override
    public List<Float> getEmbedding(String text) {
        if (StringUtils.isBlank(text)) {
            throw new IllegalArgumentException("文本不能为空");
        }
        
        // 截断过长文本
        if (text.length() > 512) {
            text = text.substring(0, 512);
        }
        
        return webClient.post()
            .uri(embeddingUrl)
            .bodyValue(Collections.singletonMap("text", text))
            .retrieve()
            .bodyToMono(new ParameterizedTypeReference<Map<String, List<Float>>>() {})
            .timeout(Duration.ofSeconds(5))
            .retry(2)
            .block()
            .get("embedding");
    }
}
```

### 2.3 关键检查点

1. **空值校验**：拒绝空 query
2. **长度截断**：避免超出模型最大输入长度
3. **维度一致性**：确保返回向量维度与 ES 索引一致（768 维）
4. **超时控制**：设置合理的超时时间（如 5 秒）
5. **重试机制**：网络波动时自动重试

## 3. LlmService 实现

### 3.1 接口定义

```java
public interface LlmService {
    String chat(String prompt);
    Flux<String> chatStream(String prompt);
}
```

### 3.2 PythonLlmClient 实现

参考大模型接入层文档，基于 WebClient 实现：

```java
@Service
public class PythonLlmClient implements LlmService {
    
    @Autowired
    private WebClient webClient;
    
    @Autowired
    private LlmProperties llmProperties;
    
    @Override
    public String chat(String prompt) {
        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("prompt", prompt);
            requestBody.put("max_tokens", llmProperties.getMaxTokens());
            requestBody.put("temperature", llmProperties.getTemperature());
            
            return webClient.post()
                .uri(llmProperties.getUrl() + "/chat")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofMillis(llmProperties.getTimeout()))
                .onErrorResume(e -> {
                    log.error("LLM 调用失败", e);
                    return Mono.just("当前服务繁忙，请稍后重试");
                })
                .block();
        } catch (Exception e) {
            log.error("LLM 调用异常", e);
            return "当前服务繁忙，请稍后重试";
        }
    }
    
    @Override
    public Flux<String> chatStream(String prompt) {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("prompt", prompt);
        requestBody.put("stream", true);
        
        return webClient.post()
            .uri(llmProperties.getUrl() + "/chat/stream")
            .bodyValue(requestBody)
            .retrieve()
            .bodyToFlux(String.class)
            .timeout(Duration.ofMillis(llmProperties.getTimeout()))
            .onErrorResume(e -> {
                log.error("LLM 流式调用失败", e);
                return Flux.just("当前服务繁忙，请稍后重试");
            });
    }
}
```

### 3.3 实施策略

**第一阶段**：先实现同步方法 `chat(String prompt)`  
**第二阶段**：再实现流式方法 `chatStream(String prompt)`

**原因**：同步版本更容易调试和验证整条 RAG 链路，等检索、Prompt、LLM 调用都稳定后再加流式输出会更轻松。

## 4. ChatService 实现

### 4.1 接口定义

```java
public interface ChatService {
    ChatResponse chat(ChatRequest request, Long userId);
    Flux<String> chatStream(ChatRequest request, Long userId);
}
```

### 4.2 最小闭环版实现

先实现不包含会话管理的简化版本：

```java
@Service
public class ChatServiceImpl implements ChatService {
    
    @Autowired
    private RetrievalService retrievalService;
    
    @Autowired
    private LlmService llmService;
    
    @Override
    public ChatResponse chat(ChatRequest request, Long userId) {
        // 1. 校验请求参数
        validateRequest(request);
        
        // 2. 检索相关知识
        List<RetrievalResult> results = retrievalService.retrieve(
            request.getMessage(), 
            request.getKbId()
        );
        
        // 3. 构建 Prompt
        String prompt = buildPrompt(request.getMessage(), results);
        
        // 4. 调用 LLM
        String answer = llmService.chat(prompt);
        
        // 5. 构建引用
        List<CitationDTO> citations = buildCitations(results);
        
        // 6. 返回结果
        ChatResponse response = new ChatResponse();
        response.setAnswer(answer);
        response.setCitations(citations);
        return response;
    }
    
    private String buildPrompt(String question, List<RetrievalResult> results) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一个专业的知识库助手。请严格基于以下参考信息回答用户问题。\n\n");
        sb.append("如果参考信息不足以回答，请明确说明\"根据当前知识库内容无法确定\"，不要编造。\n\n");
        sb.append("参考信息：\n");
        
        for (int i = 0; i < results.size(); i++) {
            sb.append("[").append(i + 1).append("] ")
              .append(truncateContent(results.get(i).getContent(), 200))
              .append("\n");
        }
        
        sb.append("\n用户问题：\n").append(question);
        sb.append("\n\n回答要求：\n");
        sb.append("1. 回答准确、简洁\n");
        sb.append("2. 优先基于参考信息\n");
        sb.append("3. 不要虚构未提供的信息");
        
        return sb.toString();
    }
    
    private String truncateContent(String content, int maxLength) {
        if (content == null || content.length() <= maxLength) {
            return content;
        }
        return content.substring(0, maxLength) + "...";
    }
    
    private List<CitationDTO> buildCitations(List<RetrievalResult> results) {
        return results.stream()
            .map(result -> {
                CitationDTO citation = new CitationDTO();
                citation.setChunkId(result.getChunkId());
                citation.setDocId(result.getDocId());
                citation.setSnippet(truncateContent(result.getContent(), 100));
                citation.setScore(result.getScore());
                return citation;
            })
            .collect(Collectors.toList());
    }
}
```

### 4.3 增强版实现（含会话管理）

在最小闭环基础上增加：

1. 会话创建与获取
2. 消息持久化到 MySQL
3. Redis 上下文缓存
4. 流式输出支持

```java
@Override
public Flux<String> chatStream(ChatRequest request, Long userId) {
    // 1. 获取或创建会话
    Long conversationId = getOrCreateConversation(request, userId);
    
    // 2. 保存用户消息
    saveUserMessage(conversationId, request.getMessage());
    
    // 3. 检索相关知识
    List<RetrievalResult> results = retrievalService.retrieve(
        request.getMessage(), 
        request.getKbId()
    );
    
    // 4. 获取历史上下文
    List<MessageContext> history = getContextFromRedis(conversationId);
    
    // 5. 构建 Prompt（含历史上下文）
    String prompt = buildPromptWithHistory(
        request.getMessage(), 
        results, 
        history
    );
    
    // 6. 流式调用 LLM
    StringBuilder fullAnswer = new StringBuilder();
    return llmService.chatStream(prompt)
        .doOnNext(chunk -> fullAnswer.append(chunk))
        .doOnComplete(() -> {
            // 7. 保存 assistant 回复
            saveAssistantMessage(conversationId, fullAnswer.toString());
            
            // 8. 更新 Redis 上下文
            updateContextCache(conversationId, request.getMessage(), fullAnswer.toString());
        });
}
```

### 4.4 重要注意事项

**消息持久化时机**：必须在流式响应完成后统一保存，避免边流式边持久化产生脏数据或半条消息。

**Prompt 长度控制**：

- 限制 topK 数量（如 10）
- 每条 chunk 做长度截断（如 200 字符）
- 设置总字符数上限（如 4000 字符）

**无结果处理**：当检索结果为空或低于阈值时，直接返回"根据当前知识库内容无法确定"，不要让模型自由发挥导致幻觉。

## 5. ChatController 实现

### 5.1 普通问答接口

```java
@RestController
@RequestMapping("/api/chat")
public class ChatController {
    
    @Autowired
    private ChatService chatService;
    
    @PostMapping("/ask")
    public Result<ChatResponse> ask(@RequestBody ChatRequest request) {
        Long userId = getCurrentUserId();
        ChatResponse response = chatService.chat(request, userId);
        return Result.success(response);
    }
}
```

**请求示例**：

```json
{
  "kbId": 1,
  "message": "这个项目的认证方式是什么？",
  "conversationId": 1001
}
```

**响应示例**：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "answer": "该项目采用 JWT + API Gateway 的统一鉴权方式，并通过 X-User-Id 透传用户身份。",
    "citations": [
      {
        "chunkId": 123,
        "docId": 10,
        "snippet": "API Gateway 负责 JWT 鉴权并透传 X-User-Id...",
        "score": 0.85
      }
    ]
  }
}
```

### 5.2 流式问答接口

```java
@PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<String> chatStream(@RequestBody ChatRequest request) {
    Long userId = getCurrentUserId();
    return chatService.chatStream(request, userId);
}
```

**为什么设计两个接口**：

- 方便分阶段开发（先跑通普通版，再扩展流式版）
- 满足不同场景需求（简单查询用普通版，长回答用流式版）

## 6. 相关文档

- [架构设计](./chat-service架构设计.md)
- [配置与集成](./chat-service配置与集成.md)
- [开发坑点与最佳实践](./chat-service开发坑点与最佳实践.md)

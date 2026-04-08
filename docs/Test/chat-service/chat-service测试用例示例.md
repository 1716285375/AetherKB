# chat-service 测试用例示例

## 1. 单元测试示例

### 1.1 EmbeddingServiceTest

```java
package com.aetherkb.chatservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("EmbeddingService 单元测试")
class EmbeddingServiceTest {
    
    @Mock
    private WebClient webClient;
    
    @InjectMocks
    private EmbeddingService embeddingService;
    
    private WebClient.RequestBodyUriSpec requestBodyUriSpec;
    private WebClient.RequestBodySpec requestBodySpec;
    private WebClient.ResponseSpec responseSpec;
    
    @BeforeEach
    void setUp() {
        requestBodyUriSpec = mock(WebClient.RequestBodyUriSpec.class);
        requestBodySpec = mock(WebClient.RequestBodySpec.class);
        responseSpec = mock(WebClient.ResponseSpec.class);
        
        when(webClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(any())).thenReturn(requestBodySpec);
        when(requestBodySpec.bodyValue(any())).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
    }
    
    @Test
    @DisplayName("正常向量化请求应返回向量")
    void testGetEmbeddingSuccess() {
        List<Float> expectedVector = Arrays.asList(0.1f, 0.2f, 0.3f);
        Map<String, Object> response = new HashMap<>();
        response.put("embedding", expectedVector);
        
        when(responseSpec.bodyToMono(any()))
            .thenReturn(Mono.just(response));
        
        List<Float> result = embeddingService.getEmbedding("test text");
        
        assertThat(result)
            .isNotNull()
            .hasSize(3)
            .containsExactly(0.1f, 0.2f, 0.3f);
    }
    
    @Test
    @DisplayName("空文本应抛出异常")
    void testGetEmbeddingWithEmptyText() {
        assertThatThrownBy(() -> embeddingService.getEmbedding(""))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("文本不能为空");
    }
    
    @Test
    @DisplayName("超长文本应自动截断")
    void testGetEmbeddingWithLongText() {
        String longText = "a".repeat(600);
        Map<String, Object> response = new HashMap<>();
        response.put("embedding", Arrays.asList(0.1f));
        
        when(responseSpec.bodyToMono(any())).thenReturn(Mono.just(response));
        
        assertThatCode(() -> embeddingService.getEmbedding(longText))
            .doesNotThrowAnyException();
        
        // 验证调用时文本被截断
        verify(requestBodySpec).bodyValue(argThat(body -> {
            Map<String, Object> map = (Map<String, Object>) body;
            String text = (String) map.get("text");
            return text.length() <= 512;
        }));
    }
}
```

### 1.2 RetrievalServiceTest

```java
package com.aetherkb.chatservice.service;

import com.aetherkb.chatservice.config.RetrievalProperties;
import com.aetherkb.chatservice.dto.RetrievalResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.core.ElasticsearchTemplate;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.SearchHitsImpl;
import org.springframework.data.elasticsearch.core.TotalHitsRelation;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RetrievalService 单元测试")
class RetrievalServiceTest {
    
    @Mock
    private EmbeddingService embeddingService;
    
    @Mock
    private ElasticsearchTemplate elasticsearchTemplate;
    
    @Mock
    private RetrievalProperties retrievalProperties;
    
    @InjectMocks
    private RetrievalService retrievalService;
    
    @BeforeEach
    void setUp() {
        when(retrievalProperties.getTopK()).thenReturn(10);
        when(retrievalProperties.getScoreThreshold()).thenReturn(0.7);
    }
    
    @Test
    @DisplayName("向量检索应返回相关结果")
    void testVectorSearch() {
        Long kbId = 1L;
        String query = "测试问题";
        List<Float> mockVector = Collections.nCopies(768, 0.1f);
        
        when(embeddingService.getEmbedding(query)).thenReturn(mockVector);
        
        SearchHits<?> vectorHits = mockSearchHits(5);
        when(elasticsearchTemplate.search(any(), eq(Map.class)))
            .thenReturn(vectorHits);
        
        List<RetrievalResult> results = retrievalService.retrieve(query, kbId);
        
        assertThat(results).isNotNull();
        verify(embeddingService).getEmbedding(query);
    }
    
    @Test
    @DisplayName("RRF 融合排序应提升多源结果排名")
    void testFusionRanking() {
        List<RetrievalResult> vectorResults = Arrays.asList(
            createResult(1L, 0.9),
            createResult(2L, 0.8),
            createResult(3L, 0.7)
        );
        
        List<RetrievalResult> textResults = Arrays.asList(
            createResult(2L, 0.85),
            createResult(4L, 0.75),
            createResult(5L, 0.65)
        );
        
        List<RetrievalResult> fused = retrievalService.fusionRank(
            vectorResults, textResults
        );
        
        assertThat(fused).isNotEmpty();
        // chunkId=2 在两个列表中都出现，应该排名第一
        assertThat(fused.get(0).getChunkId()).isEqualTo(2L);
        assertThat(fused.get(0).getSourceType()).isEqualTo("fusion");
    }
    
    @Test
    @DisplayName("检索结果为空应返回空列表")
    void testRetrieveWithNoResults() {
        when(embeddingService.getEmbedding(anyString()))
            .thenReturn(Collections.nCopies(768, 0.1f));
        when(elasticsearchTemplate.search(any(), eq(Map.class)))
            .thenReturn(mockSearchHits(0));
        
        List<RetrievalResult> results = retrievalService.retrieve("query", 1L);
        
        assertThat(results).isEmpty();
    }
    
    private SearchHits<?> mockSearchHits(int count) {
        return new SearchHitsImpl<>(
            count, TotalHitsRelation.EQUAL_TO, 1.0f, null,
            Collections.emptyList(), null, null
        );
    }
    
    private RetrievalResult createResult(Long chunkId, double score) {
        RetrievalResult result = new RetrievalResult();
        result.setChunkId(chunkId);
        result.setScore(score);
        return result;
    }
}
```

### 1.3 LlmServiceTest

```java
package com.aetherkb.chatservice.service;

import com.aetherkb.chatservice.config.LlmProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("LlmService 单元测试")
class LlmServiceTest {
    
    @Mock
    private WebClient webClient;
    
    @Mock
    private LlmProperties llmProperties;
    
    @InjectMocks
    private LlmService llmService;
    
    @BeforeEach
    void setUp() {
        when(llmProperties.getUrl()).thenReturn("http://localhost:8000");
        when(llmProperties.getMaxTokens()).thenReturn(2048);
        when(llmProperties.getTemperature()).thenReturn(0.7);
        when(llmProperties.getTimeout()).thenReturn(60000L);
    }
    
    @Test
    @DisplayName("同步聊天应返回答案")
    void testChatSuccess() {
        String prompt = "测试提示词";
        String expectedAnswer = "这是 AI 生成的答案";
        
        WebClient.RequestBodyUriSpec uriSpec = mock(WebClient.RequestBodyUriSpec.class);
        WebClient.RequestBodySpec bodySpec = mock(WebClient.RequestBodySpec.class);
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);
        
        when(webClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodySpec.bodyValue(any())).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(String.class)).thenReturn(Mono.just(expectedAnswer));
        
        String result = llmService.chat(prompt);
        
        assertThat(result).isEqualTo(expectedAnswer);
    }
    
    @Test
    @DisplayName("流式聊天应返回 Flux")
    void testChatStreamSuccess() {
        String prompt = "测试提示词";
        
        WebClient.RequestBodyUriSpec uriSpec = mock(WebClient.RequestBodyUriSpec.class);
        WebClient.RequestBodySpec bodySpec = mock(WebClient.RequestBodySpec.class);
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);
        
        when(webClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodySpec.bodyValue(any())).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToFlux(String.class))
            .thenReturn(Flux.just("第一部分", "第二部分"));
        
        StepVerifier.create(llmService.chatStream(prompt))
            .expectNext("第一部分")
            .expectNext("第二部分")
            .verifyComplete();
    }
    
    @Test
    @DisplayName("超时降级应返回友好提示")
    void testChatWithTimeout() {
        String prompt = "测试提示词";
        
        WebClient.RequestBodyUriSpec uriSpec = mock(WebClient.RequestBodyUriSpec.class);
        WebClient.RequestBodySpec bodySpec = mock(WebClient.RequestBodySpec.class);
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);
        
        when(webClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodySpec.bodyValue(any())).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(String.class))
            .thenReturn(Mono.error(new TimeoutException("超时")));
        
        String result = llmService.chat(prompt);
        
        assertThat(result).isEqualTo("当前服务繁忙，请稍后重试");
    }
}
```

### 1.4 ChatControllerTest

```java
package com.aetherkb.chatservice.controller;

import com.aetherkb.chatservice.dto.ChatRequest;
import com.aetherkb.chatservice.dto.ChatResponse;
import com.aetherkb.chatservice.service.ChatService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChatController.class)
@DisplayName("ChatController 单元测试")
class ChatControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockitoBean
    private ChatService chatService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Test
    @DisplayName("普通问答接口应返回成功响应")
    void testAskEndpoint() throws Exception {
        ChatRequest request = new ChatRequest();
        request.setKbId(1L);
        request.setMessage("测试问题");
        
        ChatResponse response = new ChatResponse();
        response.setAnswer("测试回答");
        response.setConversationId(1L);
        response.setCitations(Collections.emptyList());
        
        when(chatService.chat(any(ChatRequest.class), anyLong()))
            .thenReturn(response);
        
        mockMvc.perform(post("/api/chat/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Id", "1001")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.answer").value("测试回答"))
            .andExpect(jsonPath("$.data.conversationId").value(1));
        
        verify(chatService).chat(any(ChatRequest.class), eq(1001L));
    }
    
    @Test
    @DisplayName("参数校验失败应返回 400")
    void testAskWithInvalidRequest() throws Exception {
        ChatRequest request = new ChatRequest();
        // kbId 为空，触发校验失败
        
        mockMvc.perform(post("/api/chat/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Id", "1001")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }
    
    @Test
    @DisplayName("缺少用户 ID 应使用默认值")
    void testAskWithoutUserId() throws Exception {
        ChatRequest request = new ChatRequest();
        request.setKbId(1L);
        request.setMessage("测试问题");
        
        ChatResponse response = new ChatResponse();
        response.setAnswer("测试回答");
        response.setConversationId(1L);
        
        when(chatService.chat(any(ChatRequest.class), eq(1L)))
            .thenReturn(response);
        
        mockMvc.perform(post("/api/chat/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());
    }
}
```

## 2. 集成测试示例

### 2.1 ChatServiceIntegrationTest

```java
package com.aetherkb.chatservice;

import com.aetherkb.chatservice.dto.ChatRequest;
import com.aetherkb.chatservice.dto.ChatResponse;
import com.aetherkb.chatservice.entity.Conversation;
import com.aetherkb.chatservice.entity.Message;
import com.aetherkb.chatservice.entity.VectorDocument;
import com.aetherkb.chatservice.mapper.ConversationMapper;
import com.aetherkb.chatservice.mapper.MessageMapper;
import com.aetherkb.chatservice.service.ChatService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.elasticsearch.core.ElasticsearchTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.containers.RedisContainer;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
@Transactional
@DisplayName("ChatService 集成测试")
class ChatServiceIntegrationTest {
    
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
        .withDatabaseName("aetherkb_test")
        .withUsername("root")
        .withPassword("root123");
    
    @Container
    static RedisContainer redis = new RedisContainer(
        DockerImageName.parse("redis:7-alpine")
    );
    
    @Container
    static ElasticsearchContainer elasticsearch = 
        new ElasticsearchContainer(
            DockerImageName.parse("elasticsearch:8.11.0")
        )
        .withEnv("discovery.type", "single-node")
        .withEnv("xpack.security.enabled", "false");
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.redis.host", redis::getHost);
        registry.add("spring.redis.port", () -> redis.getMappedPort(6379));
        registry.add("spring.elasticsearch.uris", () -> 
            Collections.singletonList("http://" + elasticsearch.getHttpHostAddress()));
    }
    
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
        elasticsearchTemplate.indexOps(VectorDocument.class).create();
        elasticsearchTemplate.indexOps(VectorDocument.class).putMapping();
        insertTestDocuments();
    }
    
    @Test
    @DisplayName("完整问答流程应创建会话和消息")
    void testFullChatFlow() {
        ChatRequest request = new ChatRequest();
        request.setKbId(1L);
        request.setMessage("Spring Boot 是什么？");
        Long userId = 1001L;
        
        ChatResponse response = chatService.chat(request, userId);
        
        assertThat(response)
            .isNotNull()
            .extracting(ChatResponse::getAnswer, ChatResponse::getConversationId)
            .doesNotContainNull();
        
        Conversation conversation = conversationMapper.selectById(
            response.getConversationId()
        );
        assertThat(conversation)
            .isNotNull()
            .extracting(Conversation::getUserId)
            .isEqualTo(userId);
        
        List<Message> messages = messageMapper.selectList(
            new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, response.getConversationId())
        );
        assertThat(messages).hasSize(2);
    }
    
    @Test
    @DisplayName("多轮对话应保持上下文")
    void testMultiTurnConversation() {
        Long userId = 1001L;
        
        ChatRequest request1 = new ChatRequest();
        request1.setKbId(1L);
        request1.setMessage("什么是 Spring Boot？");
        
        ChatResponse response1 = chatService.chat(request1, userId);
        Long conversationId = response1.getConversationId();
        
        ChatRequest request2 = new ChatRequest();
        request2.setConversationId(conversationId);
        request2.setMessage("它有什么优点？");
        
        ChatResponse response2 = chatService.chat(request2, userId);
        
        assertThat(response2).isNotNull();
        
        List<Message> messages = messageMapper.selectList(
            new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId)
                .orderByAsc(Message::getCreateTime)
        );
        assertThat(messages).hasSize(4);  // 2轮 * 2条消息
    }
    
    private void insertTestDocuments() {
        VectorDocument doc = new VectorDocument();
        doc.setKbId(1L);
        doc.setDocId(100L);
        doc.setChunkId(1000L);
        doc.setContent("Spring Boot 是一个用于简化 Spring 应用开发的框架");
        doc.setVector(Collections.nCopies(768, 0.1f));
        
        elasticsearchTemplate.save(doc);
        elasticsearchTemplate.indexOps(VectorDocument.class).refresh();
    }
}
```

## 3. 测试数据工厂

```java
package com.aetherkb.chatservice.test;

import com.aetherkb.chatservice.dto.ChatRequest;
import com.aetherkb.chatservice.dto.RetrievalResult;
import com.aetherkb.chatservice.entity.Conversation;
import com.aetherkb.chatservice.entity.VectorDocument;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;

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

## 4. 相关文档

- [测试策略与环境](chat-service测试策略与环境.md) - 测试框架和配置
- [单元测试与集成测试](chat-service单元测试与集成测试.md) - 测试设计原则
- [测试执行与报告](chat-service测试执行与报告.md) - 测试运行和覆盖率

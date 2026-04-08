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
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * ChatService 集成测试
 * 使用 Testcontainers 模拟真实环境
 */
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
    static GenericContainer<?> redis = new GenericContainer<>(
        DockerImageName.parse("redis:7-alpine")
    ).withExposedPorts(6379);
    
    @Container
    static ElasticsearchContainer elasticsearch = 
        new ElasticsearchContainer(
            DockerImageName.parse("elasticsearch:8.11.0")
        )
        .withEnv("discovery.type", "single-node")
        .withEnv("xpack.security.enabled", "false")
        .withStartupTimeout(Duration.ofMinutes(3));
    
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
        // 初始化 ES 索引
        elasticsearchTemplate.indexOps(VectorDocument.class).create();
        elasticsearchTemplate.indexOps(VectorDocument.class).putMapping();
        
        // 插入测试文档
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
        
        // 验证会话创建
        Conversation conversation = conversationMapper.selectById(
            response.getConversationId()
        );
        assertThat(conversation)
            .isNotNull()
            .extracting(Conversation::getUserId)
            .isEqualTo(userId);
        
        // 验证消息保存
        List<Message> messages = messageMapper.selectList(
            new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, response.getConversationId())
        );
        assertThat(messages).hasSizeGreaterThanOrEqualTo(2);
    }
    
    @Test
    @DisplayName("多轮对话应保持上下文")
    void testMultiTurnConversation() {
        Long userId = 1001L;
        
        // 第一轮对话
        ChatRequest request1 = new ChatRequest();
        request1.setKbId(1L);
        request1.setMessage("什么是 Spring Boot？");
        
        ChatResponse response1 = chatService.chat(request1, userId);
        Long conversationId = response1.getConversationId();
        
        // 第二轮对话
        ChatRequest request2 = new ChatRequest();
        request2.setConversationId(conversationId);
        request2.setMessage("它有什么优点？");
        
        ChatResponse response2 = chatService.chat(request2, userId);
        
        assertThat(response2).isNotNull();
        
        // 验证消息历史
        List<Message> messages = messageMapper.selectList(
            new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId)
                .orderByAsc(Message::getCreateTime)
        );
        assertThat(messages).hasSizeGreaterThanOrEqualTo(4);  // 2轮 * 2条消息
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

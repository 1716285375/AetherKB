# conversation-service 测试指南

## 1. 测试概述

### 1.1 测试目标

- 确保会话管理功能正确性
- 验证消息存储和检索的准确性
- 保证缓存与数据库的一致性
- 验证权限控制和数据安全
- 确保服务集成的可靠性

### 1.2 测试策略

| 测试类型 | 覆盖范围 | 工具 |
|---------|---------|------|
| 单元测试 | Service 层业务逻辑 | JUnit 5 + Mockito |
| 集成测试 | 数据库操作、Redis 缓存 | Testcontainers |
| Controller 测试 | REST API 接口 | Spring MockMvc |
| 端到端测试 | 完整业务流程 | Testcontainers + Feign |

### 1.3 测试覆盖率目标

- 行覆盖率：>= 80%
- 分支覆盖率：>= 70%
- 方法覆盖率：>= 85%

## 2. 测试环境准备

### 2.1 测试依赖

```xml
<dependencies>
    <!-- Spring Boot Test -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- Testcontainers -->
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>mysql</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>redis</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- H2 Database (可选，用于快速单元测试) -->
    <dependency>
        <groupId>com.h2database</groupId>
        <artifactId>h2</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- Jakarta Validation (Spring Boot 4) -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>
</dependencies>
```

### 2.2 测试配置文件

`src/test/resources/application-test.yml`:

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:testdb;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
    username: sa
    password: 
    driver-class-name: org.h2.Driver
  
  data:
    redis:
      host: localhost
      port: 6379
      database: 0

mybatis-plus:
  configuration:
    log-impl: org.apache.ibatis.logging.slf4j.Slf4jImpl

logging:
  level:
    com.aetherkb.conversation: DEBUG
```

## 3. 单元测试

### 3.1 ConversationService 测试

```java
package com.aetherkb.conversation.service;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.conversation.dto.CreateConversationRequest;
import com.aetherkb.conversation.entity.Conversation;
import com.aetherkb.conversation.mapper.ConversationMapper;
import com.aetherkb.conversation.service.impl.ConversationServiceImpl;
import com.aetherkb.conversation.vo.ConversationVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConversationService 单元测试")
class ConversationServiceTest {
    
    @Mock
    private ConversationMapper conversationMapper;
    
    @InjectMocks
    private ConversationServiceImpl conversationService;
    
    private Long testUserId;
    private CreateConversationRequest request;
    
    @BeforeEach
    void setUp() {
        testUserId = 1L;
        request = new CreateConversationRequest();
        request.setKbId(100L);
        request.setTitle("测试会话");
    }
    
    @Test
    @DisplayName("创建会话 - 成功")
    void testCreateConversation_Success() {
        // Given
        when(conversationMapper.insert(any(Conversation.class))).thenAnswer(invocation -> {
            Conversation conv = invocation.getArgument(0);
            conv.setId(1L);
            return 1;
        });
        
        // When
        Long conversationId = conversationService.createConversation(testUserId, request);
        
        // Then
        assertNotNull(conversationId);
        assertEquals(1L, conversationId);
        verify(conversationMapper, times(1)).insert(any(Conversation.class));
    }
    
    @Test
    @DisplayName("查询会话列表 - 成功")
    void testListConversations_Success() {
        // Given
        Conversation conv1 = createConversation(1L, testUserId, "会话1");
        Conversation conv2 = createConversation(2L, testUserId, "会话2");
        
        when(conversationMapper.selectList(any(LambdaQueryWrapper.class)))
            .thenReturn(Arrays.asList(conv1, conv2));
        
        // When
        List<ConversationVO> conversations = conversationService.listConversations(testUserId);
        
        // Then
        assertNotNull(conversations);
        assertEquals(2, conversations.size());
        assertEquals("会话1", conversations.get(0).getTitle());
    }
    
    @Test
    @DisplayName("删除会话 - 成功")
    void testDeleteConversation_Success() {
        // Given
        Long conversationId = 1L;
        when(conversationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);
        when(conversationMapper.updateById(any(Conversation.class))).thenReturn(1);
        
        // When
        assertDoesNotThrow(() -> {
            conversationService.deleteConversation(testUserId, conversationId);
        });
        
        // Then
        verify(conversationMapper, times(1)).updateById(any(Conversation.class));
    }
    
    @Test
    @DisplayName("删除会话 - 无权访问")
    void testDeleteConversation_Forbidden() {
        // Given
        Long conversationId = 1L;
        when(conversationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        
        // When & Then
        assertThrows(BusinessException.class, () -> {
            conversationService.deleteConversation(testUserId, conversationId);
        });
    }
    
    @Test
    @DisplayName("验证所有权 - 存在")
    void testValidateOwnership_Exists() {
        // Given
        Long conversationId = 1L;
        when(conversationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);
        
        // When
        boolean result = conversationService.validateOwnership(testUserId, conversationId);
        
        // Then
        assertTrue(result);
    }
    
    @Test
    @DisplayName("验证所有权 - 不存在")
    void testValidateOwnership_NotExists() {
        // Given
        Long conversationId = 1L;
        when(conversationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        
        // When
        boolean result = conversationService.validateOwnership(testUserId, conversationId);
        
        // Then
        assertFalse(result);
    }
    
    private Conversation createConversation(Long id, Long userId, String title) {
        Conversation conv = new Conversation();
        conv.setId(id);
        conv.setUserId(userId);
        conv.setTitle(title);
        conv.setMessageCount(0);
        conv.setStatus(1);
        conv.setCreateTime(LocalDateTime.now());
        conv.setUpdateTime(LocalDateTime.now());
        return conv;
    }
}
```

### 3.2 MessageService 测试

```java
package com.aetherkb.conversation.service;

import com.aetherkb.conversation.dto.SaveMessageRequest;
import com.aetherkb.conversation.entity.Message;
import com.aetherkb.conversation.mapper.MessageMapper;
import com.aetherkb.conversation.service.impl.MessageServiceImpl;
import com.aetherkb.conversation.vo.ContextVO;
import com.aetherkb.conversation.vo.MessageVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MessageService 单元测试")
class MessageServiceTest {
    
    @Mock
    private MessageMapper messageMapper;
    
    @Mock
    private ConversationService conversationService;
    
    @Mock
    private ContextService contextService;
    
    @InjectMocks
    private MessageServiceImpl messageService;
    
    private Long testUserId;
    private Long testConversationId;
    
    @BeforeEach
    void setUp() {
        testUserId = 1L;
        testConversationId = 100L;
    }
    
    @Test
    @DisplayName("保存消息 - 成功")
    void testSaveMessage_Success() {
        // Given
        SaveMessageRequest request = new SaveMessageRequest();
        request.setConversationId(testConversationId);
        request.setRole("user");
        request.setContent("测试消息");
        
        when(conversationService.validateOwnership(testUserId, testConversationId)).thenReturn(true);
        when(messageMapper.selectMaxSequenceNo(testConversationId)).thenReturn(0);
        when(messageMapper.insert(any(Message.class))).thenReturn(1);
        doNothing().when(conversationService).updateLastMessage(any(), any());
        doNothing().when(conversationService).increaseMessageCount(any());
        doNothing().when(contextService).refreshContextCache(any());
        
        // When
        assertDoesNotThrow(() -> {
            messageService.saveMessage(testUserId, request);
        });
        
        // Then
        verify(messageMapper, times(1)).insert(any(Message.class));
        verify(conversationService, times(1)).updateLastMessage(any(), any());
        verify(conversationService, times(1)).increaseMessageCount(any());
    }
    
    @Test
    @DisplayName("保存消息 - 无权访问")
    void testSaveMessage_Forbidden() {
        // Given
        SaveMessageRequest request = new SaveMessageRequest();
        request.setConversationId(testConversationId);
        request.setRole("user");
        request.setContent("测试消息");
        
        when(conversationService.validateOwnership(testUserId, testConversationId)).thenReturn(false);
        
        // When & Then
        assertThrows(Exception.class, () -> {
            messageService.saveMessage(testUserId, request);
        });
    }
    
    @Test
    @DisplayName("查询消息历史 - 成功")
    void testListMessages_Success() {
        // Given
        Message msg1 = createMessage(1L, testConversationId, "user", "消息1", 1);
        Message msg2 = createMessage(2L, testConversationId, "assistant", "消息2", 2);
        
        when(conversationService.validateOwnership(testUserId, testConversationId)).thenReturn(true);
        when(messageMapper.selectMessagesByConversationId(testConversationId))
            .thenReturn(Arrays.asList(msg1, msg2));
        
        // When
        List<MessageVO> messages = messageService.listMessages(testUserId, testConversationId);
        
        // Then
        assertNotNull(messages);
        assertEquals(2, messages.size());
        assertEquals("消息1", messages.get(0).getContent());
    }
    
    @Test
    @DisplayName("获取最近上下文 - 成功")
    void testGetRecentContext_Success() {
        // Given
        Integer limit = 10;
        List<ContextVO> expectedContexts = Arrays.asList(
            new ContextVO("user", "问题"),
            new ContextVO("assistant", "回答")
        );
        
        when(conversationService.validateOwnership(testUserId, testConversationId)).thenReturn(true);
        when(contextService.getConversationContext(testUserId, testConversationId, limit))
            .thenReturn(expectedContexts);
        
        // When
        List<ContextVO> contexts = messageService.getRecentContext(testUserId, testConversationId, limit);
        
        // Then
        assertNotNull(contexts);
        assertEquals(2, contexts.size());
        assertEquals("问题", contexts.get(0).getContent());
    }
    
    private Message createMessage(Long id, Long convId, String role, String content, Integer seqNo) {
        Message msg = new Message();
        msg.setId(id);
        msg.setConversationId(convId);
        msg.setRole(role);
        msg.setContent(content);
        msg.setSequenceNo(seqNo);
        msg.setStatus(1);
        msg.setCreateTime(LocalDateTime.now());
        return msg;
    }
}
```

### 3.3 ContextService 测试

```java
package com.aetherkb.conversation.service;

import com.aetherkb.conversation.entity.Message;
import com.aetherkb.conversation.mapper.MessageMapper;
import com.aetherkb.conversation.service.impl.ContextServiceImpl;
import com.aetherkb.conversation.vo.ContextVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ContextService 单元测试")
class ContextServiceTest {
    
    @Mock
    private MessageMapper messageMapper;
    
    @Mock
    private StringRedisTemplate redisTemplate;
    
    @Mock
    private ValueOperations<String, String> valueOperations;
    
    @InjectMocks
    private ContextServiceImpl contextService;
    
    private ObjectMapper objectMapper;
    private Long testUserId;
    private Long testConversationId;
    
    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        testUserId = 1L;
        testConversationId = 100L;
        
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }
    
    @Test
    @DisplayName("获取上下文 - 缓存命中")
    void testGetConversationContext_CacheHit() throws Exception {
        // Given
        Integer limit = 10;
        List<ContextVO> expectedContexts = Arrays.asList(
            new ContextVO("user", "问题"),
            new ContextVO("assistant", "回答")
        );
        String cachedJson = objectMapper.writeValueAsString(expectedContexts);
        
        when(valueOperations.get("conversation:context:" + testConversationId)).thenReturn(cachedJson);
        
        // When
        List<ContextVO> contexts = contextService.getConversationContext(testUserId, testConversationId, limit);
        
        // Then
        assertNotNull(contexts);
        assertEquals(2, contexts.size());
        verify(messageMapper, never()).selectRecentMessages(any(), any());
    }
    
    @Test
    @DisplayName("获取上下文 - 缓存未命中")
    void testGetConversationContext_CacheMiss() throws Exception {
        // Given
        Integer limit = 10;
        Message msg1 = new Message();
        msg1.setRole("user");
        msg1.setContent("问题");
        
        Message msg2 = new Message();
        msg2.setRole("assistant");
        msg2.setContent("回答");
        
        List<Message> messages = Arrays.asList(msg2, msg1); // 倒序
        
        when(valueOperations.get(any())).thenReturn(null);
        when(messageMapper.selectRecentMessages(testConversationId, limit)).thenReturn(messages);
        
        // When
        List<ContextVO> contexts = contextService.getConversationContext(testUserId, testConversationId, limit);
        
        // Then
        assertNotNull(contexts);
        assertEquals(2, contexts.size());
        assertEquals("问题", contexts.get(0).getContent());
        assertEquals("回答", contexts.get(1).getContent());
        verify(valueOperations, times(1)).set(any(), any(), any(), any());
    }
    
    @Test
    @DisplayName("刷新缓存 - 成功")
    void testRefreshContextCache_Success() {
        // When
        contextService.refreshContextCache(testConversationId);
        
        // Then
        verify(valueOperations, times(1)).delete("conversation:context:" + testConversationId);
    }
}
```

## 4. 集成测试

### 4.1 测试基类

```java
package com.aetherkb.conversation;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {
    
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("test_aetherkb")
            .withUsername("test")
            .withPassword("test");
    
    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7.0")
            .withExposedPorts(6379);
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }
}
```

### 4.2 ConversationService 集成测试

```java
package com.aetherkb.conversation.service;

import com.aetherkb.conversation.BaseIntegrationTest;
import com.aetherkb.conversation.dto.CreateConversationRequest;
import com.aetherkb.conversation.entity.Conversation;
import com.aetherkb.conversation.mapper.ConversationMapper;
import com.aetherkb.conversation.vo.ConversationVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
class ConversationServiceIntegrationTest extends BaseIntegrationTest {
    
    @Autowired
    private ConversationService conversationService;
    
    @Autowired
    private ConversationMapper conversationMapper;
    
    @Test
    @DisplayName("创建会话 - 集成测试")
    void testCreateConversation_Integration() {
        // Given
        Long userId = 1L;
        CreateConversationRequest request = new CreateConversationRequest();
        request.setKbId(100L);
        request.setTitle("集成测试会话");
        
        // When
        Long conversationId = conversationService.createConversation(userId, request);
        
        // Then
        assertNotNull(conversationId);
        
        Conversation saved = conversationMapper.selectById(conversationId);
        assertNotNull(saved);
        assertEquals(userId, saved.getUserId());
        assertEquals("集成测试会话", saved.getTitle());
        assertEquals(100L, saved.getKbId());
    }
    
    @Test
    @DisplayName("查询会话列表 - 集成测试")
    void testListConversations_Integration() {
        // Given
        Long userId = 1L;
        
        CreateConversationRequest req1 = new CreateConversationRequest();
        req1.setTitle("会话1");
        Long conv1 = conversationService.createConversation(userId, req1);
        
        CreateConversationRequest req2 = new CreateConversationRequest();
        req2.setTitle("会话2");
        Long conv2 = conversationService.createConversation(userId, req2);
        
        // When
        List<ConversationVO> conversations = conversationService.listConversations(userId);
        
        // Then
        assertNotNull(conversations);
        assertTrue(conversations.size() >= 2);
    }
    
    @Test
    @DisplayName("删除会话 - 集成测试")
    void testDeleteConversation_Integration() {
        // Given
        Long userId = 1L;
        CreateConversationRequest request = new CreateConversationRequest();
        request.setTitle("待删除会话");
        Long conversationId = conversationService.createConversation(userId, request);
        
        // When
        conversationService.deleteConversation(userId, conversationId);
        
        // Then
        Conversation deleted = conversationMapper.selectById(conversationId);
        assertNotNull(deleted);
        assertEquals(0, deleted.getStatus()); // 逻辑删除
    }
    
    @Test
    @DisplayName("验证所有权 - 集成测试")
    void testValidateOwnership_Integration() {
        // Given
        Long userId = 1L;
        CreateConversationRequest request = new CreateConversationRequest();
        request.setTitle("测试会话");
        Long conversationId = conversationService.createConversation(userId, request);
        
        // When & Then
        assertTrue(conversationService.validateOwnership(userId, conversationId));
        assertFalse(conversationService.validateOwnership(999L, conversationId));
    }
}
```

### 4.3 MessageService 集成测试

```java
package com.aetherkb.conversation.service;

import com.aetherkb.conversation.BaseIntegrationTest;
import com.aetherkb.conversation.dto.SaveMessageRequest;
import com.aetherkb.conversation.entity.Message;
import com.aetherkb.conversation.mapper.MessageMapper;
import com.aetherkb.conversation.vo.ContextVO;
import com.aetherkb.conversation.vo.MessageVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
class MessageServiceIntegrationTest extends BaseIntegrationTest {
    
    @Autowired
    private MessageService messageService;
    
    @Autowired
    private ConversationService conversationService;
    
    @Autowired
    private MessageMapper messageMapper;
    
    @Test
    @DisplayName("保存消息 - 集成测试")
    void testSaveMessage_Integration() {
        // Given
        Long userId = 1L;
        Long conversationId = conversationService.createConversation(userId, 
                createRequest("测试会话"));
        
        SaveMessageRequest request = new SaveMessageRequest();
        request.setConversationId(conversationId);
        request.setRole("user");
        request.setContent("测试消息内容");
        
        // When
        messageService.saveMessage(userId, request);
        
        // Then
        List<Message> messages = messageMapper.selectMessagesByConversationId(conversationId);
        assertEquals(1, messages.size());
        assertEquals("user", messages.get(0).getRole());
        assertEquals("测试消息内容", messages.get(0).getContent());
        assertEquals(1, messages.get(0).getSequenceNo());
    }
    
    @Test
    @DisplayName("保存多条消息 - 序号递增")
    void testSaveMultipleMessages_SequenceIncrement() {
        // Given
        Long userId = 1L;
        Long conversationId = conversationService.createConversation(userId, 
                createRequest("测试会话"));
        
        // When
        for (int i = 1; i <= 3; i++) {
            SaveMessageRequest request = new SaveMessageRequest();
            request.setConversationId(conversationId);
            request.setRole(i % 2 == 0 ? "assistant" : "user");
            request.setContent("消息" + i);
            messageService.saveMessage(userId, request);
        }
        
        // Then
        List<Message> messages = messageMapper.selectMessagesByConversationId(conversationId);
        assertEquals(3, messages.size());
        
        for (int i = 0; i < 3; i++) {
            assertEquals(i + 1, messages.get(i).getSequenceNo());
        }
    }
    
    @Test
    @DisplayName("查询消息历史 - 集成测试")
    void testListMessages_Integration() {
        // Given
        Long userId = 1L;
        Long conversationId = conversationService.createConversation(userId, 
                createRequest("测试会话"));
        
        saveTestMessage(userId, conversationId, "user", "问题");
        saveTestMessage(userId, conversationId, "assistant", "回答");
        
        // When
        List<MessageVO> messages = messageService.listMessages(userId, conversationId);
        
        // Then
        assertNotNull(messages);
        assertEquals(2, messages.size());
        assertEquals("问题", messages.get(0).getContent());
        assertEquals("回答", messages.get(1).getContent());
    }
    
    @Test
    @DisplayName("获取上下文 - 集成测试")
    void testGetRecentContext_Integration() {
        // Given
        Long userId = 1L;
        Long conversationId = conversationService.createConversation(userId, 
                createRequest("测试会话"));
        
        saveTestMessage(userId, conversationId, "user", "问题1");
        saveTestMessage(userId, conversationId, "assistant", "回答1");
        saveTestMessage(userId, conversationId, "user", "问题2");
        
        // When
        List<ContextVO> contexts = messageService.getRecentContext(userId, conversationId, 10);
        
        // Then
        assertNotNull(contexts);
        assertEquals(3, contexts.size());
        assertEquals("问题1", contexts.get(0).getContent());
        assertEquals("回答1", contexts.get(1).getContent());
        assertEquals("问题2", contexts.get(2).getContent());
    }
    
    private com.aetherkb.conversation.dto.CreateConversationRequest createRequest(String title) {
        com.aetherkb.conversation.dto.CreateConversationRequest request = 
                new com.aetherkb.conversation.dto.CreateConversationRequest();
        request.setTitle(title);
        return request;
    }
    
    private void saveTestMessage(Long userId, Long conversationId, String role, String content) {
        SaveMessageRequest request = new SaveMessageRequest();
        request.setConversationId(conversationId);
        request.setRole(role);
        request.setContent(content);
        messageService.saveMessage(userId, request);
    }
}
```

### 4.4 Controller 集成测试

```java
package com.aetherkb.conversation.controller;

import com.aetherkb.conversation.BaseIntegrationTest;
import com.aetherkb.conversation.dto.CreateConversationRequest;
import com.aetherkb.conversation.dto.SaveMessageRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Transactional
class ConversationControllerIntegrationTest extends BaseIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Test
    @DisplayName("创建会话 API - 成功")
    void testCreateConversation_Success() throws Exception {
        // Given
        CreateConversationRequest request = new CreateConversationRequest();
        request.setKbId(100L);
        request.setTitle("API 测试会话");
        
        // When & Then
        mockMvc.perform(post("/api/conversation/create")
                .header("X-User-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isNumber());
    }
    
    @Test
    @DisplayName("查询会话列表 API - 成功")
    void testListConversations_Success() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/conversation/list")
                .header("X-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray());
    }
    
    @Test
    @DisplayName("保存消息 API - 成功")
    void testSaveMessage_Success() throws Exception {
        // Given
        CreateConversationRequest convRequest = new CreateConversationRequest();
        convRequest.setTitle("测试会话");
        
        String convResponse = mockMvc.perform(post("/api/conversation/create")
                .header("X-User-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(convRequest)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        
        Long conversationId = objectMapper.readTree(convResponse).get("data").asLong();
        
        SaveMessageRequest msgRequest = new SaveMessageRequest();
        msgRequest.setRole("user");
        msgRequest.setContent("测试消息");
        
        // When & Then
        mockMvc.perform(post("/api/conversation/{id}/message", conversationId)
                .header("X-User-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(msgRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
    
    @Test
    @DisplayName("删除会话 API - 成功")
    void testDeleteConversation_Success() throws Exception {
        // Given
        CreateConversationRequest convRequest = new CreateConversationRequest();
        convRequest.setTitle("待删除会话");
        
        String convResponse = mockMvc.perform(post("/api/conversation/create")
                .header("X-User-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(convRequest)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        
        Long conversationId = objectMapper.readTree(convResponse).get("data").asLong();
        
        // When & Then
        mockMvc.perform(delete("/api/conversation/{id}", conversationId)
                .header("X-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
    
    @Test
    @DisplayName("获取上下文 API - 成功")
    void testGetContext_Success() throws Exception {
        // Given
        CreateConversationRequest convRequest = new CreateConversationRequest();
        convRequest.setTitle("测试会话");
        
        String convResponse = mockMvc.perform(post("/api/conversation/create")
                .header("X-User-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(convRequest)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        
        Long conversationId = objectMapper.readTree(convResponse).get("data").asLong();
        
        // When & Then
        mockMvc.perform(get("/api/conversation/{id}/context", conversationId)
                .header("X-User-Id", 1L)
                .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray());
    }
}
```

## 5. 端到端测试

### 5.1 完整业务流程测试

```java
package com.aetherkb.conversation;

import com.aetherkb.conversation.dto.CreateConversationRequest;
import com.aetherkb.conversation.dto.SaveMessageRequest;
import com.aetherkb.conversation.vo.ConversationVO;
import com.aetherkb.conversation.vo.ContextVO;
import com.aetherkb.conversation.vo.MessageVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
class EndToEndTest extends BaseIntegrationTest {
    
    @Autowired
    private com.aetherkb.conversation.service.ConversationService conversationService;
    
    @Autowired
    private com.aetherkb.conversation.service.MessageService messageService;
    
    @Test
    @DisplayName("完整对话流程 - 端到端测试")
    void testCompleteConversationFlow() {
        Long userId = 1L;
        
        // 1. 创建会话
        CreateConversationRequest createRequest = new CreateConversationRequest();
        createRequest.setKbId(100L);
        createRequest.setTitle("Java 学习会话");
        Long conversationId = conversationService.createConversation(userId, createRequest);
        assertNotNull(conversationId);
        
        // 2. 发送用户消息
        SaveMessageRequest userMsg1 = new SaveMessageRequest();
        userMsg1.setConversationId(conversationId);
        userMsg1.setRole("user");
        userMsg1.setContent("什么是 Spring Boot?");
        messageService.saveMessage(userId, userMsg1);
        
        // 3. 保存助手回复
        SaveMessageRequest assistantMsg1 = new SaveMessageRequest();
        assistantMsg1.setConversationId(conversationId);
        assistantMsg1.setRole("assistant");
        assistantMsg1.setContent("Spring Boot 是一个简化 Spring 应用开发的框架...");
        messageService.saveMessage(userId, assistantMsg1);
        
        // 4. 继续对话
        SaveMessageRequest userMsg2 = new SaveMessageRequest();
        userMsg2.setConversationId(conversationId);
        userMsg2.setRole("user");
        userMsg2.setContent("它有哪些优点?");
        messageService.saveMessage(userId, userMsg2);
        
        SaveMessageRequest assistantMsg2 = new SaveMessageRequest();
        assistantMsg2.setConversationId(conversationId);
        assistantMsg2.setRole("assistant");
        assistantMsg2.setContent("Spring Boot 的优点包括：自动配置、起步依赖...");
        messageService.saveMessage(userId, assistantMsg2);
        
        // 5. 查询会话列表
        List<ConversationVO> conversations = conversationService.listConversations(userId);
        assertFalse(conversations.isEmpty());
        assertEquals(1, conversations.size());
        assertEquals("Java 学习会话", conversations.get(0).getTitle());
        assertEquals(4, conversations.get(0).getMessageCount());
        
        // 6. 查询消息历史
        List<MessageVO> messages = messageService.listMessages(userId, conversationId);
        assertEquals(4, messages.size());
        assertEquals("什么是 Spring Boot?", messages.get(0).getContent());
        assertEquals("它有哪些优点?", messages.get(2).getContent());
        
        // 7. 获取上下文（模拟 chat-service 调用）
        List<ContextVO> contexts = messageService.getRecentContext(userId, conversationId, 10);
        assertEquals(4, contexts.size());
        assertEquals("user", contexts.get(0).getRole());
        assertEquals("assistant", contexts.get(1).getRole());
        
        // 8. 验证上下文顺序
        assertEquals("什么是 Spring Boot?", contexts.get(0).getContent());
        assertEquals("Spring Boot 是一个简化 Spring 应用开发的框架...", contexts.get(1).getContent());
        assertEquals("它有哪些优点?", contexts.get(2).getContent());
        assertEquals("Spring Boot 的优点包括：自动配置、起步依赖...", contexts.get(3).getContent());
    }
    
    @Test
    @DisplayName("多轮对话上下文限制测试")
    void testContextLimit() {
        Long userId = 1L;
        
        // 创建会话
        CreateConversationRequest createRequest = new CreateConversationRequest();
        createRequest.setTitle("长对话测试");
        Long conversationId = conversationService.createConversation(userId, createRequest);
        
        // 保存 25 条消息
        for (int i = 1; i <= 25; i++) {
            SaveMessageRequest request = new SaveMessageRequest();
            request.setConversationId(conversationId);
            request.setRole(i % 2 == 0 ? "assistant" : "user");
            request.setContent("消息" + i);
            messageService.saveMessage(userId, request);
        }
        
        // 获取最近 10 条上下文
        List<ContextVO> contexts = messageService.getRecentContext(userId, conversationId, 10);
        
        // 验证只返回最近 10 条
        assertEquals(10, contexts.size());
        assertEquals("消息16", contexts.get(0).getContent());
        assertEquals("消息25", contexts.get(9).getContent());
    }
}
```

## 6. 性能测试

### 6.1 并发保存消息测试

```java
package com.aetherkb.conversation.performance;

import com.aetherkb.conversation.BaseIntegrationTest;
import com.aetherkb.conversation.dto.SaveMessageRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
class PerformanceTest extends BaseIntegrationTest {
    
    @Autowired
    private com.aetherkb.conversation.service.ConversationService conversationService;
    
    @Autowired
    private com.aetherkb.conversation.service.MessageService messageService;
    
    @Test
    @DisplayName("并发保存消息 - 性能测试")
    void testConcurrentMessageSave() throws InterruptedException {
        // Given
        Long userId = 1L;
        Long conversationId = conversationService.createConversation(userId, createRequest("性能测试"));
        
        int threadCount = 10;
        int messagesPerThread = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        
        long startTime = System.currentTimeMillis();
        
        // When
        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < messagesPerThread; j++) {
                        SaveMessageRequest request = new SaveMessageRequest();
                        request.setConversationId(conversationId);
                        request.setRole("user");
                        request.setContent("线程" + threadId + "-消息" + j);
                        messageService.saveMessage(userId, request);
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await(30, TimeUnit.SECONDS);
        long endTime = System.currentTimeMillis();
        
        // Then
        long totalTime = endTime - startTime;
        System.out.println("总耗时: " + totalTime + "ms");
        System.out.println("平均每条消息: " + (totalTime / (threadCount * messagesPerThread)) + "ms");
        
        assertTrue(totalTime < 10000, "应该在 10 秒内完成");
    }
    
    private com.aetherkb.conversation.dto.CreateConversationRequest createRequest(String title) {
        com.aetherkb.conversation.dto.CreateConversationRequest request = 
                new com.aetherkb.conversation.dto.CreateConversationRequest();
        request.setTitle(title);
        return request;
    }
}
```

## 7. 运行测试

### 7.1 使用 Maven 运行

```bash
# 运行所有测试
mvn test

# 运行特定测试类
mvn test -Dtest=ConversationServiceTest

# 运行特定测试方法
mvn test -Dtest=ConversationServiceTest#testCreateConversation_Success

# 生成测试报告
mvn surefire-report:report
```

### 7.2 使用 IDE 运行

- IntelliJ IDEA: 右键测试类或方法 -> Run
- Eclipse: 右键测试类或方法 -> Run As -> JUnit Test

### 7.3 查看测试报告

测试报告位于：
```
target/surefire-reports/
target/site/surefire-report.html
```

## 8. 测试最佳实践

### 8.1 命名规范

- 测试类名：`{ClassName}Test`
- 测试方法名：`test{MethodName}_{Scenario}_{ExpectedResult}`
- 使用 `@DisplayName` 提供可读的描述

### 8.2 测试结构

遵循 AAA 模式：
- **Arrange**: 准备测试数据
- **Act**: 执行被测试的操作
- **Assert**: 验证结果

### 8.3 隔离原则

- 每个测试方法独立
- 不依赖测试执行顺序
- 使用 `@Transactional` 自动回滚

### 8.4 Mock 使用

- 只 Mock 外部依赖
- 不要 Mock 被测试的类
- 验证关键方法的调用

## 9. 常见问题

### 9.1 Testcontainers 启动失败

**问题：** Docker 未启动或权限不足

**解决：**
```bash
# Windows/Mac
docker info

# Linux
sudo usermod -aG docker $USER
```

### 9.2 测试数据污染

**问题：** 测试之间数据相互影响

**解决：**
- 使用 `@Transactional` 自动回滚
- 每个测试使用独立的数据
- 清理测试数据

### 9.3 Redis 连接超时

**问题：** Testcontainers Redis 启动慢

**解决：**
```java
@Container
static RedisContainer redis = new RedisContainer("redis:6.0")
        .withStartupTimeout(Duration.ofMinutes(2));
```

## 10. 相关文档

- [模块概述](./conversation-service模块概述.md)
- [技术栈与依赖](./conversation-service技术栈与依赖.md)
- [架构设计](./conversation-service架构设计.md)
- [核心功能实现](./conversation-service核心功能实现.md)
- [开发坑点与最佳实践](./conversation-service开发坑点与最佳实践.md)

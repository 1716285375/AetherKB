# conversation-service 测试用例示例

## 1. Service 层测试示例

### 1.1 ConversationService 完整测试

```java
package com.aetherkb.conversationservice.service;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.conversationservice.dto.CreateConversationRequest;
import com.aetherkb.conversationservice.entity.Conversation;
import com.aetherkb.conversationservice.mapper.ConversationMapper;
import com.aetherkb.conversationservice.service.impl.ConversationServiceImpl;
import com.aetherkb.conversationservice.vo.ConversationVO;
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

### 1.2 MessageService 完整测试

```java
package com.aetherkb.conversationservice.service;

import com.aetherkb.conversationservice.dto.SaveMessageRequest;
import com.aetherkb.conversationservice.entity.Message;
import com.aetherkb.conversationservice.mapper.MessageMapper;
import com.aetherkb.conversationservice.service.impl.MessageServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MessageService 单元测试")
class MessageServiceTest {

    @Mock
    private MessageMapper messageMapper;

    @Mock
    private IConversationService conversationService;

    @Mock
    private IContextService contextService;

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
    }
}
```

## 2. Controller 层测试示例

```java
package com.aetherkb.conversationservice.controller;

import com.aetherkb.conversationservice.dto.CreateConversationRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ConversationController.class)
@DisplayName("ConversationController 单元测试")
class ConversationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private IConversationService conversationService;

    @MockBean
    private IMessageService messageService;

    @Test
    @DisplayName("创建会话 API - 成功")
    void testCreateConversation_Success() throws Exception {
        // Given
        CreateConversationRequest request = new CreateConversationRequest();
        request.setTitle("测试会话");

        when(conversationService.createConversation(any(), any())).thenReturn(1L);

        // When & Then
        mockMvc.perform(post("/api/conversation/create")
                .header("X-User-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(1));
    }
}
```

## 3. 集成测试示例

### 3.1 完整业务流程集成测试

```java
package com.aetherkb.conversationservice;

import com.aetherkb.conversationservice.dto.CreateConversationRequest;
import com.aetherkb.conversationservice.dto.SaveMessageRequest;
import com.aetherkb.conversationservice.vo.ConversationVO;
import com.aetherkb.conversationservice.vo.ContextVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
@DisplayName("端到端集成测试")
class EndToEndIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private IConversationService conversationService;

    @Autowired
    private IMessageService messageService;

    @Test
    @DisplayName("完整对话流程 - 集成测试")
    void testCompleteConversationFlow() {
        Long userId = 1L;

        // 1. 创建会话
        CreateConversationRequest createReq = new CreateConversationRequest();
        createReq.setKbId(100L);
        createReq.setTitle("Java 学习会话");
        Long convId = conversationService.createConversation(userId, createReq);
        assertNotNull(convId);

        // 2. 多轮对话
        for (int i = 1; i <= 3; i++) {
            SaveMessageRequest userMsg = new SaveMessageRequest();
            userMsg.setConversationId(convId);
            userMsg.setRole("user");
            userMsg.setContent("问题" + i);
            messageService.saveMessage(userId, userMsg);

            SaveMessageRequest assistantMsg = new SaveMessageRequest();
            assistantMsg.setConversationId(convId);
            assistantMsg.setRole("assistant");
            assistantMsg.setContent("回答" + i);
            messageService.saveMessage(userId, assistantMsg);
        }

        // 3. 验证结果
        List<ConversationVO> conversations = conversationService.listConversations(userId);
        assertEquals(1, conversations.size());
        assertEquals(6, conversations.get(0).getMessageCount());

        // 4. 验证上下文
        List<ContextVO> contexts = messageService.getRecentContext(userId, convId, 10);
        assertEquals(6, contexts.size());
    }
}
```

## 4. 最佳实践总结

### 4.1 测试命名

```java
// 推荐
@Test
@DisplayName("创建会话 - 成功")
void testCreateConversation_Success() { }

@Test
@DisplayName("删除会话 - 无权访问")
void testDeleteConversation_Forbidden() { }
```

### 4.2 AAA 模式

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

### 4.3 断言清晰

```java
// 推荐
assertThat(actual)
    .as("消息数量应该为 2")
    .isEqualTo(expected);

// 避免
assertEquals(expected, actual);
```

## 5. 相关文档

- [测试策略与环境](conversation-service测试策略与环境.md)
- [单元测试与集成测试](conversation-service单元测试与集成测试.md)
- [测试执行与报告](conversation-service测试执行与报告.md)

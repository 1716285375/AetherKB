# conversation-service 核心功能实现

## 1. 数据库表设计

### 1.1 conversation 表

#### 建表 SQL

```sql
CREATE TABLE conversation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '会话ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    kb_id BIGINT DEFAULT NULL COMMENT '默认知识库ID',
    title VARCHAR(255) DEFAULT NULL COMMENT '会话标题',
    last_message VARCHAR(500) DEFAULT NULL COMMENT '最后一条消息摘要',
    message_count INT NOT NULL DEFAULT 0 COMMENT '消息数量',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-正常 0-删除 2-归档',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_user_id (user_id),
    INDEX idx_kb_id (kb_id),
    INDEX idx_status (status),
    INDEX idx_user_status_time (user_id, status, update_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话表';
```

#### 字段说明

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 会话主键，自增 |
| user_id | BIGINT | 会话归属用户，必填 |
| kb_id | BIGINT | 默认绑定的知识库，可为空 |
| title | VARCHAR(255) | 会话标题，前期可人工生成 |
| last_message | VARCHAR(500) | 列表页展示最近一条消息摘要 |
| message_count | INT | 消息总数，用于快速展示 |
| status | TINYINT | 状态：1-正常 0-删除 2-归档 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间，自动更新 |

#### 索引说明

- `idx_user_id`: 加速按用户查询会话
- `idx_kb_id`: 支持按知识库筛选会话
- `idx_status`: 加速状态过滤
- `idx_user_status_time`: 复合索引，优化会话列表分页查询

### 1.2 message 表

#### 建表 SQL

```sql
CREATE TABLE message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '消息ID',
    conversation_id BIGINT NOT NULL COMMENT '会话ID',
    role VARCHAR(20) NOT NULL COMMENT '角色：user/assistant/system',
    content LONGTEXT NOT NULL COMMENT '消息内容',
    sequence_no INT NOT NULL COMMENT '消息序号',
    token_count INT DEFAULT NULL COMMENT 'token数，可选',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-正常 0-删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_conversation_id (conversation_id),
    INDEX idx_conversation_seq (conversation_id, sequence_no),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息表';
```

#### 字段说明

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 消息主键，自增 |
| conversation_id | BIGINT | 所属会话，必填 |
| role | VARCHAR(20) | 角色：user / assistant / system |
| content | LONGTEXT | 消息完整内容 |
| sequence_no | INT | 消息序号，保证顺序 |
| token_count | INT | token 数量，用于成本统计和上下文裁剪 |
| status | TINYINT | 状态：1-正常 0-删除 |
| create_time | DATETIME | 创建时间 |

#### 索引说明

- `idx_conversation_id`: 加速按会话查询消息
- `idx_conversation_seq`: 复合索引，优化按序号查询
- `idx_status`: 加速状态过滤

## 2. 实体类设计

### 2.1 Conversation 实体

```java
package com.aetherkb.conversation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("conversation")
public class Conversation {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    
    private Long kbId;
    
    private String title;
    
    private String lastMessage;
    
    private Integer messageCount;
    
    private Integer status;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
}
```

### 2.2 Message 实体

```java
package com.aetherkb.conversation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("message")
public class Message {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long conversationId;
    
    private String role;
    
    private String content;
    
    private Integer sequenceNo;
    
    private Integer tokenCount;
    
    private Integer status;
    
    private LocalDateTime createTime;
}
```

## 3. DTO 设计

### 3.1 CreateConversationRequest

```java
package com.aetherkb.conversation.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;

@Data
public class CreateConversationRequest {
    
    private Long kbId;
    
    private String title;
}
```

### 3.2 SaveMessageRequest

```java
package com.aetherkb.conversation.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
public class SaveMessageRequest {
    
    @NotNull(message = "会话ID不能为空")
    private Long conversationId;
    
    @NotBlank(message = "角色不能为空")
    private String role;
    
    @NotBlank(message = "内容不能为空")
    private String content;
    
    private Integer tokenCount;
}
```

### 3.3 UpdateConversationRequest

```java
package com.aetherkb.conversation.dto;

import lombok.Data;

@Data
public class UpdateConversationRequest {
    
    private String title;
    
    private Long kbId;
}
```

### 3.4 ConversationQueryRequest

```java
package com.aetherkb.conversation.dto;

import lombok.Data;

@Data
public class ConversationQueryRequest {
    
    private Long kbId;
    
    private Integer pageNum = 1;
    
    private Integer pageSize = 20;
}
```

## 4. VO 设计

### 4.1 ConversationVO

```java
package com.aetherkb.conversation.vo;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ConversationVO {
    
    private Long id;
    
    private Long kbId;
    
    private String title;
    
    private String lastMessage;
    
    private Integer messageCount;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
}
```

### 4.2 ConversationDetailVO

```java
package com.aetherkb.conversation.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ConversationDetailVO {
    
    private Long id;
    
    private Long userId;
    
    private Long kbId;
    
    private String title;
    
    private Integer messageCount;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
    
    private List<MessageVO> messages;
}
```

### 4.3 MessageVO

```java
package com.aetherkb.conversation.vo;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class MessageVO {
    
    private Long id;
    
    private Long conversationId;
    
    private String role;
    
    private String content;
    
    private Integer sequenceNo;
    
    private LocalDateTime createTime;
}
```

### 4.4 ContextVO

```java
package com.aetherkb.conversation.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ContextVO {
    
    private String role;
    
    private String content;
}
```

## 5. Mapper 设计

### 5.1 ConversationMapper

```java
package com.aetherkb.conversation.mapper;

import com.aetherkb.conversation.entity.Conversation;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;

@Mapper
public interface ConversationMapper extends BaseMapper<Conversation> {
    
    /**
     * 更新会话的最后一条消息
     */
    @Update("UPDATE conversation SET last_message = #{lastMessage}, " +
            "update_time = NOW() WHERE id = #{conversationId}")
    int updateLastMessage(@Param("conversationId") Long conversationId,
                          @Param("lastMessage") String lastMessage);
    
    /**
     * 增加会话消息计数
     */
    @Update("UPDATE conversation SET message_count = message_count + 1, " +
            "update_time = NOW() WHERE id = #{conversationId}")
    int increaseMessageCount(@Param("conversationId") Long conversationId);
    
    /**
     * 查询用户的会话列表
     */
    @Select("SELECT * FROM conversation WHERE user_id = #{userId} AND status = 1 " +
            "ORDER BY update_time DESC LIMIT #{limit}")
    List<Conversation> selectUserConversations(@Param("userId") Long userId,
                                               @Param("limit") Integer limit);
}
```

### 5.2 MessageMapper

```java
package com.aetherkb.conversation.mapper;

import com.aetherkb.conversation.entity.Message;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface MessageMapper extends BaseMapper<Message> {
    
    /**
     * 查询会话的最近 N 条消息
     */
    @Select("SELECT * FROM message WHERE conversation_id = #{conversationId} " +
            "AND status = 1 ORDER BY sequence_no DESC LIMIT #{limit}")
    List<Message> selectRecentMessages(@Param("conversationId") Long conversationId,
                                       @Param("limit") Integer limit);
    
    /**
     * 查询会话的最大序号
     */
    @Select("SELECT COALESCE(MAX(sequence_no), 0) FROM message " +
            "WHERE conversation_id = #{conversationId} AND status = 1")
    Integer selectMaxSequenceNo(@Param("conversationId") Long conversationId);
    
    /**
     * 查询会话的消息列表（按序号正序）
     */
    @Select("SELECT * FROM message WHERE conversation_id = #{conversationId} " +
            "AND status = 1 ORDER BY sequence_no ASC")
    List<Message> selectMessagesByConversationId(@Param("conversationId") Long conversationId);
}
```

## 6. Service 接口设计

### 6.1 ConversationService

```java
package com.aetherkb.conversation.service;

import com.aetherkb.conversation.dto.CreateConversationRequest;
import com.aetherkb.conversation.vo.ConversationDetailVO;
import com.aetherkb.conversation.vo.ConversationVO;
import java.util.List;

public interface ConversationService {
    
    /**
     * 创建会话
     *
     * @param userId 用户ID
     * @param request 创建请求
     * @return 会话ID
     */
    Long createConversation(Long userId, CreateConversationRequest request);
    
    /**
     * 查询用户的会话列表
     *
     * @param userId 用户ID
     * @return 会话列表
     */
    List<ConversationVO> listConversations(Long userId);
    
    /**
     * 查询会话详情
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @return 会话详情
     */
    ConversationDetailVO getConversationDetail(Long userId, Long conversationId);
    
    /**
     * 删除会话（逻辑删除）
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     */
    void deleteConversation(Long userId, Long conversationId);
    
    /**
     * 更新会话的最后一条消息
     *
     * @param conversationId 会话ID
     * @param lastMessage 最后一条消息
     */
    void updateLastMessage(Long conversationId, String lastMessage);
    
    /**
     * 增加会话消息计数
     *
     * @param conversationId 会话ID
     */
    void increaseMessageCount(Long conversationId);
    
    /**
     * 验证会话所有权
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @return 是否存在且属于该用户
     */
    boolean validateOwnership(Long userId, Long conversationId);
}
```

### 6.2 MessageService

```java
package com.aetherkb.conversation.service;

import com.aetherkb.conversation.dto.SaveMessageRequest;
import com.aetherkb.conversation.vo.ContextVO;
import com.aetherkb.conversation.vo.MessageVO;
import java.util.List;

public interface MessageService {
    
    /**
     * 保存消息
     *
     * @param userId 用户ID
     * @param request 保存请求
     */
    void saveMessage(Long userId, SaveMessageRequest request);
    
    /**
     * 查询会话的消息历史
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @return 消息列表
     */
    List<MessageVO> listMessages(Long userId, Long conversationId);
    
    /**
     * 获取最近的上下文（给 chat-service 使用）
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @param limit 消息数量限制
     * @return 上下文列表
     */
    List<ContextVO> getRecentContext(Long userId, Long conversationId, Integer limit);
}
```

### 6.3 ContextService

```java
package com.aetherkb.conversation.service;

import com.aetherkb.conversation.vo.ContextVO;
import java.util.List;

public interface ContextService {
    
    /**
     * 获取会话上下文
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @param limit 消息数量限制
     * @return 上下文列表
     */
    List<ContextVO> getConversationContext(Long userId, Long conversationId, Integer limit);
}
```

## 7. Service 实现

### 7.1 ConversationServiceImpl

```java
package com.aetherkb.conversation.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.result.ErrorCode;
import com.aetherkb.conversation.dto.CreateConversationRequest;
import com.aetherkb.conversation.entity.Conversation;
import com.aetherkb.conversation.mapper.ConversationMapper;
import com.aetherkb.conversation.service.ConversationService;
import com.aetherkb.conversation.vo.ConversationDetailVO;
import com.aetherkb.conversation.vo.ConversationVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {
    
    private final ConversationMapper conversationMapper;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createConversation(Long userId, CreateConversationRequest request) {
        log.info("创建会话, userId: {}, kbId: {}", userId, request.getKbId());
        
        Conversation conversation = new Conversation();
        conversation.setUserId(userId);
        conversation.setKbId(request.getKbId());
        conversation.setTitle(request.getTitle());
        conversation.setMessageCount(0);
        conversation.setStatus(1);
        conversation.setCreateTime(LocalDateTime.now());
        conversation.setUpdateTime(LocalDateTime.now());
        
        conversationMapper.insert(conversation);
        
        log.info("会话创建成功, conversationId: {}", conversation.getId());
        return conversation.getId();
    }
    
    @Override
    public List<ConversationVO> listConversations(Long userId) {
        log.info("查询会话列表, userId: {}", userId);
        
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getUserId, userId)
               .eq(Conversation::getStatus, 1)
               .orderByDesc(Conversation::getUpdateTime);
        
        List<Conversation> conversations = conversationMapper.selectList(wrapper);
        
        return conversations.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }
    
    @Override
    public ConversationDetailVO getConversationDetail(Long userId, Long conversationId) {
        log.info("查询会话详情, userId: {}, conversationId: {}", userId, conversationId);
        
        // 验证所有权
        if (!validateOwnership(userId, conversationId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权访问该会话");
        }
        
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        
        return convertToDetailVO(conversation);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteConversation(Long userId, Long conversationId) {
        log.info("删除会话, userId: {}, conversationId: {}", userId, conversationId);
        
        // 验证所有权
        if (!validateOwnership(userId, conversationId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权删除该会话");
        }
        
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setStatus(0); // 逻辑删除
        conversation.setUpdateTime(LocalDateTime.now());
        
        conversationMapper.updateById(conversation);
        
        log.info("会话删除成功, conversationId: {}", conversationId);
    }
    
    @Override
    public void updateLastMessage(Long conversationId, String lastMessage) {
        log.debug("更新会话最后消息, conversationId: {}", conversationId);
        conversationMapper.updateLastMessage(conversationId, lastMessage);
    }
    
    @Override
    public void increaseMessageCount(Long conversationId) {
        log.debug("增加会话消息计数, conversationId: {}", conversationId);
        conversationMapper.increaseMessageCount(conversationId);
    }
    
    @Override
    public boolean validateOwnership(Long userId, Long conversationId) {
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getId, conversationId)
               .eq(Conversation::getUserId, userId)
               .eq(Conversation::getStatus, 1);
        
        return conversationMapper.selectCount(wrapper) > 0;
    }
    
    private ConversationVO convertToVO(Conversation conversation) {
        ConversationVO vo = new ConversationVO();
        vo.setId(conversation.getId());
        vo.setKbId(conversation.getKbId());
        vo.setTitle(conversation.getTitle());
        vo.setLastMessage(conversation.getLastMessage());
        vo.setMessageCount(conversation.getMessageCount());
        vo.setCreateTime(conversation.getCreateTime());
        vo.setUpdateTime(conversation.getUpdateTime());
        return vo;
    }
    
    private ConversationDetailVO convertToDetailVO(Conversation conversation) {
        ConversationDetailVO vo = new ConversationDetailVO();
        vo.setId(conversation.getId());
        vo.setUserId(conversation.getUserId());
        vo.setKbId(conversation.getKbId());
        vo.setTitle(conversation.getTitle());
        vo.setMessageCount(conversation.getMessageCount());
        vo.setCreateTime(conversation.getCreateTime());
        vo.setUpdateTime(conversation.getUpdateTime());
        return vo;
    }
}
```

### 7.2 MessageServiceImpl

```java
package com.aetherkb.conversation.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.result.ErrorCode;
import com.aetherkb.conversation.dto.SaveMessageRequest;
import com.aetherkb.conversation.entity.Message;
import com.aetherkb.conversation.mapper.MessageMapper;
import com.aetherkb.conversation.service.ConversationService;
import com.aetherkb.conversation.service.ContextService;
import com.aetherkb.conversation.service.MessageService;
import com.aetherkb.conversation.vo.ContextVO;
import com.aetherkb.conversation.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {
    
    private final MessageMapper messageMapper;
    private final ConversationService conversationService;
    private final ContextService contextService;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMessage(Long userId, SaveMessageRequest request) {
        log.info("保存消息, userId: {}, conversationId: {}, role: {}", 
                userId, request.getConversationId(), request.getRole());
        
        // 验证会话所有权
        if (!conversationService.validateOwnership(userId, request.getConversationId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权访问该会话");
        }
        
        // 计算消息序号
        Integer sequenceNo = messageMapper.selectMaxSequenceNo(request.getConversationId()) + 1;
        
        // 创建消息
        Message message = new Message();
        message.setConversationId(request.getConversationId());
        message.setRole(request.getRole());
        message.setContent(request.getContent());
        message.setSequenceNo(sequenceNo);
        message.setTokenCount(request.getTokenCount());
        message.setStatus(1);
        message.setCreateTime(LocalDateTime.now());
        
        messageMapper.insert(message);
        
        // 更新会话元数据
        String lastMessage = request.getContent().length() > 100 
                ? request.getContent().substring(0, 100) + "..." 
                : request.getContent();
        conversationService.updateLastMessage(request.getConversationId(), lastMessage);
        conversationService.increaseMessageCount(request.getConversationId());
        
        // 更新 Redis 缓存
        contextService.refreshContextCache(request.getConversationId());
        
        log.info("消息保存成功, messageId: {}", message.getId());
    }
    
    @Override
    public List<MessageVO> listMessages(Long userId, Long conversationId) {
        log.info("查询消息历史, userId: {}, conversationId: {}", userId, conversationId);
        
        // 验证会话所有权
        if (!conversationService.validateOwnership(userId, conversationId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权访问该会话");
        }
        
        List<Message> messages = messageMapper.selectMessagesByConversationId(conversationId);
        
        return messages.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<ContextVO> getRecentContext(Long userId, Long conversationId, Integer limit) {
        log.info("获取最近上下文, userId: {}, conversationId: {}, limit: {}", 
                userId, conversationId, limit);
        
        // 验证会话所有权
        if (!conversationService.validateOwnership(userId, conversationId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权访问该会话");
        }
        
        return contextService.getConversationContext(userId, conversationId, limit);
    }
    
    private MessageVO convertToVO(Message message) {
        MessageVO vo = new MessageVO();
        vo.setId(message.getId());
        vo.setConversationId(message.getConversationId());
        vo.setRole(message.getRole());
        vo.setContent(message.getContent());
        vo.setSequenceNo(message.getSequenceNo());
        vo.setCreateTime(message.getCreateTime());
        return vo;
    }
}
```

### 7.3 ContextServiceImpl

```java
package com.aetherkb.conversation.service.impl;

import com.aetherkb.conversation.entity.Message;
import com.aetherkb.conversation.mapper.MessageMapper;
import com.aetherkb.conversation.service.ContextService;
import com.aetherkb.conversation.vo.ContextVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContextServiceImpl implements ContextService {
    
    private final MessageMapper messageMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    
    private static final String CONTEXT_CACHE_KEY_PREFIX = "conversation:context:";
    private static final int CACHE_TTL_MINUTES = 30;
    private static final int DEFAULT_CONTEXT_LIMIT = 20;
    
    @Override
    public List<ContextVO> getConversationContext(Long userId, Long conversationId, Integer limit) {
        if (limit == null || limit <= 0) {
            limit = DEFAULT_CONTEXT_LIMIT;
        }
        
        String cacheKey = CONTEXT_CACHE_KEY_PREFIX + conversationId;
        
        // 尝试从 Redis 获取
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                log.debug("上下文缓存命中, conversationId: {}", conversationId);
                return objectMapper.readValue(cached, new TypeReference<List<ContextVO>>() {});
            }
        } catch (JsonProcessingException e) {
            log.warn("解析缓存失败, conversationId: {}", conversationId, e);
        }
        
        // 从数据库查询
        log.debug("上下文缓存未命中，查询数据库, conversationId: {}", conversationId);
        List<Message> messages = messageMapper.selectRecentMessages(conversationId, limit);
        
        // 反转列表，使其按时间正序排列
        Collections.reverse(messages);
        
        List<ContextVO> contexts = messages.stream()
                .map(msg -> new ContextVO(msg.getRole(), msg.getContent()))
                .collect(Collectors.toList());
        
        // 写入缓存
        try {
            String json = objectMapper.writeValueAsString(contexts);
            redisTemplate.opsForValue().set(cacheKey, json, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        } catch (JsonProcessingException e) {
            log.warn("序列化上下文失败, conversationId: {}", conversationId, e);
        }
        
        return contexts;
    }
    
    /**
     * 刷新上下文缓存（内部方法）
     */
    public void refreshContextCache(Long conversationId) {
        String cacheKey = CONTEXT_CACHE_KEY_PREFIX + conversationId;
        redisTemplate.delete(cacheKey);
        log.debug("上下文缓存已失效, conversationId: {}", conversationId);
    }
}
```

## 8. Controller 实现

### 8.1 ConversationController

```java
package com.aetherkb.conversation.controller;

import com.aetherkb.common.result.Result;
import com.aetherkb.conversation.dto.CreateConversationRequest;
import com.aetherkb.conversation.dto.SaveMessageRequest;
import com.aetherkb.conversation.service.ConversationService;
import com.aetherkb.conversation.service.MessageService;
import com.aetherkb.conversation.vo.ConversationDetailVO;
import com.aetherkb.conversation.vo.ConversationVO;
import com.aetherkb.conversation.vo.ContextVO;
import com.aetherkb.conversation.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversation")
@RequiredArgsConstructor
@Validated
public class ConversationController {
    
    private final ConversationService conversationService;
    private final MessageService messageService;
    
    /**
     * 创建会话
     */
    @PostMapping("/create")
    public Result<Long> createConversation(
            @RequestBody @Validated CreateConversationRequest request,
            @RequestHeader("X-User-Id") Long userId) {
        Long conversationId = conversationService.createConversation(userId, request);
        return Result.success(conversationId);
    }
    
    /**
     * 查询会话列表
     */
    @GetMapping("/list")
    public Result<List<ConversationVO>> listConversations(
            @RequestHeader("X-User-Id") Long userId) {
        List<ConversationVO> conversations = conversationService.listConversations(userId);
        return Result.success(conversations);
    }
    
    /**
     * 查询会话详情
     */
    @GetMapping("/{id}")
    public Result<ConversationDetailVO> getConversationDetail(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id) {
        ConversationDetailVO detail = conversationService.getConversationDetail(userId, id);
        return Result.success(detail);
    }
    
    /**
     * 查询消息历史
     */
    @GetMapping("/{id}/messages")
    public Result<List<MessageVO>> listMessages(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id) {
        List<MessageVO> messages = messageService.listMessages(userId, id);
        return Result.success(messages);
    }
    
    /**
     * 保存消息
     */
    @PostMapping("/{id}/message")
    public Result<Void> saveMessage(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id,
            @RequestBody @Validated SaveMessageRequest request) {
        request.setConversationId(id);
        messageService.saveMessage(userId, request);
        return Result.success();
    }
    
    /**
     * 删除会话
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteConversation(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id) {
        conversationService.deleteConversation(userId, id);
        return Result.success();
    }
    
    /**
     * 获取会话上下文（供 chat-service 调用）
     */
    @GetMapping("/{id}/context")
    public Result<List<ContextVO>> getContext(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id,
            @RequestParam(defaultValue = "20") Integer limit) {
        List<ContextVO> contexts = messageService.getRecentContext(userId, id, limit);
        return Result.success(contexts);
    }
}
```

## 9. 配置类

### 9.1 RedisConfig

```java
package com.aetherkb.conversation.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {
    
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        
        // 使用 Jackson2JsonRedisSerializer 序列化值
        Jackson2JsonRedisSerializer<Object> serializer = new Jackson2JsonRedisSerializer<>(Object.class);
        ObjectMapper mapper = new ObjectMapper();
        mapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        mapper.activateDefaultTyping(LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL);
        serializer.setObjectMapper(mapper);
        
        // 使用 StringRedisSerializer 序列化键
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        
        template.setKeySerializer(stringSerializer);
        template.setValueSerializer(serializer);
        template.setHashKeySerializer(stringSerializer);
        template.setHashValueSerializer(serializer);
        
        template.afterPropertiesSet();
        return template;
    }
}
```

### 9.2 ConversationConfig

```java
package com.aetherkb.conversation.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "conversation")
public class ConversationConfig {
    
    /**
     * 默认上下文消息数量限制
     */
    private int defaultContextLimit = 20;
    
    /**
     * 上下文缓存 TTL（分钟）
     */
    private int contextCacheTtlMinutes = 30;
    
    /**
     * 最大消息数量限制
     */
    private int maxMessageLimit = 100;
}
```

## 10. 启动类

```java
package com.aetherkb.conversation;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
@MapperScan("com.aetherkb.conversation.mapper")
public class ConversationServiceApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(ConversationServiceApplication.class, args);
    }
}
```

## 11. 关键实现要点

### 11.1 事务管理

保存消息时必须保证原子性：

```java
@Transactional(rollbackFor = Exception.class)
public void saveMessage(Long userId, SaveMessageRequest request) {
    // 1. 插入消息
    messageMapper.insert(message);
    
    // 2. 更新会话最后消息
    conversationService.updateLastMessage(...);
    
    // 3. 增加消息计数
    conversationService.increaseMessageCount(...);
    
    // 4. 刷新缓存
    contextService.refreshContextCache(...);
}
```

### 11.2 序号生成

使用数据库查询确保序号唯一：

```java
Integer sequenceNo = messageMapper.selectMaxSequenceNo(conversationId) + 1;
```

### 11.3 缓存策略

- 写操作后删除缓存（Cache-Aside 模式）
- 读操作时先查缓存，miss 则查库并回填
- 设置合理的 TTL 避免内存泄漏

### 11.4 权限校验

所有操作都必须验证会话所有权：

```java
if (!conversationService.validateOwnership(userId, conversationId)) {
    throw new BusinessException(ErrorCode.FORBIDDEN, "无权访问该会话");
}
```

## 12. 相关文档

- [模块概述](./conversation-service模块概述.md)
- [技术栈与依赖](./conversation-service技术栈与依赖.md)
- [架构设计](./conversation-service架构设计.md)
- [配置与集成](./conversation-service配置与集成.md)
- [测试指南](./conversation-service测试指南.md)

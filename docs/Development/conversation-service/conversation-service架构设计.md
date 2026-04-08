# conversation-service 架构设计

## 1. 整体架构

### 1.1 系统上下文

```mermaid
graph TB
    Client[客户端] --> Gateway[API Gateway]
    Gateway --> ChatService[chat-service]
    Gateway --> ConversationService[conversation-service]
    ChatService --> ConversationService
    ConversationService --> MySQL[(MySQL)]
    ConversationService --> Redis[(Redis)]
    ConversationService --> Nacos[Nacos 注册中心]
    ChatService --> Nacos
```

### 1.2 架构层次

conversation-service 采用经典的三层架构：

```
┌─────────────────────────────────────┐
│         Controller Layer            │  REST API 接口层
├─────────────────────────────────────┤
│         Service Layer               │  业务逻辑层
├─────────────────────────────────────┤
│         Mapper/Repository Layer     │  数据访问层
├─────────────────────────────────────┤
│         Database & Cache            │  数据存储层
└─────────────────────────────────────┘
```

## 2. 模块目录结构

### 2.1 推荐目录组织

```
conversation-service
├── src/main/java/com/aetherkb/conversation
│   ├── controller
│   │   └── ConversationController.java
│   ├── service
│   │   ├── ConversationService.java
│   │   ├── MessageService.java
│   │   └── ContextService.java
│   ├── service/impl
│   │   ├── ConversationServiceImpl.java
│   │   ├── MessageServiceImpl.java
│   │   └── ContextServiceImpl.java
│   ├── mapper
│   │   ├── ConversationMapper.java
│   │   └── MessageMapper.java
│   ├── entity
│   │   ├── Conversation.java
│   │   └── Message.java
│   ├── dto
│   │   ├── CreateConversationRequest.java
│   │   ├── SaveMessageRequest.java
│   │   ├── UpdateConversationRequest.java
│   │   └── ConversationQueryRequest.java
│   ├── vo
│   │   ├── ConversationVO.java
│   │   ├── ConversationDetailVO.java
│   │   ├── MessageVO.java
│   │   └── ContextVO.java
│   ├── config
│   │   ├── RedisConfig.java
│   │   └── ConversationConfig.java
│   ├── client
│   │   └── ChatCallbackClient.java
│   └── ConversationServiceApplication.java
└── src/main/resources
    ├── application.yml
    └── mapper/
```

### 2.2 分层职责

#### Controller 层

- 接收 HTTP 请求
- 参数校验
- 调用 Service 层
- 返回统一响应格式

#### Service 层

- 业务逻辑处理
- 事务管理
- 调用 Mapper 层
- 缓存管理

#### Mapper 层

- 数据库 CRUD 操作
- 自定义 SQL 查询
- 结果集映射

#### Entity 层

- 数据库表映射
- 字段定义
- 注解配置

#### DTO 层

- 请求参数封装
- 数据传输对象
- 参数校验注解

#### VO 层

- 响应数据封装
- 视图对象
- 数据脱敏

## 3. 核心组件设计

### 3.1 会话管理组件

**ConversationService**

职责：
- 创建会话
- 查询会话列表
- 查询会话详情
- 删除/归档会话
- 更新会话元数据

关键方法：
```java
Long createConversation(Long userId, CreateConversationRequest request);
List<ConversationVO> listConversations(Long userId);
ConversationDetailVO getConversationDetail(Long userId, Long conversationId);
void deleteConversation(Long userId, Long conversationId);
void updateLastMessage(Long conversationId, String lastMessage);
void increaseMessageCount(Long conversationId);
```

### 3.2 消息管理组件

**MessageService**

职责：
- 保存消息
- 查询消息历史
- 批量读取最近消息
- 计算消息序号

关键方法：
```java
void saveMessage(Long userId, SaveMessageRequest request);
List<MessageVO> listMessages(Long userId, Long conversationId);
List<ContextVO> getRecentContext(Long userId, Long conversationId, Integer limit);
```

### 3.3 上下文服务组件

**ContextService**

职责：
- 提供上下文读取抽象
- Redis 缓存管理
- 上下文裁剪策略
- Token 预算控制

关键方法：
```java
List<ContextVO> getConversationContext(Long userId, Long conversationId, Integer limit);
```

设计优势：
- 独立的上下文管理层
- 便于实现缓存策略
- 支持多种上下文来源
- 易于扩展和优化

## 4. 数据流设计

### 4.1 创建会话流程

```mermaid
sequenceDiagram
    participant Client as 客户端
    participant Controller as Controller
    participant Service as ConversationService
    participant Mapper as ConversationMapper
    participant DB as MySQL

    Client->>Controller: POST /api/conversation/create
    Controller->>Service: createConversation(userId, request)
    Service->>Service: 参数校验
    Service->>Mapper: insert(conversation)
    Mapper->>DB: INSERT INTO conversation
    DB-->>Mapper: 返回会话ID
    Mapper-->>Service: 返回会话ID
    Service-->>Controller: 返回会话ID
    Controller-->>Client: Result.success(conversationId)
```

### 4.2 保存消息流程

```mermaid
sequenceDiagram
    participant Client as 客户端
    participant Controller as Controller
    participant MsgService as MessageService
    participant ConvService as ConversationService
    participant MsgMapper as MessageMapper
    participant ConvMapper as ConversationMapper
    participant Redis as Redis
    participant DB as MySQL

    Client->>Controller: POST /api/conversation/{id}/message
    Controller->>MsgService: saveMessage(userId, request)
    
    MsgService->>MsgService: 验证会话所有权
    MsgService->>MsgService: 计算 sequence_no
    
    MsgService->>MsgMapper: insert(message)
    MsgMapper->>DB: INSERT INTO message
    
    MsgService->>ConvService: updateLastMessage()
    ConvService->>ConvMapper: update conversation
    ConvMapper->>DB: UPDATE conversation
    
    MsgService->>ConvService: increaseMessageCount()
    ConvService->>ConvMapper: update conversation
    ConvMapper->>DB: UPDATE conversation
    
    MsgService->>Redis: 更新上下文缓存
    Redis-->>MsgService: OK
    
    MsgService-->>Controller: 成功
    Controller-->>Client: Result.success()
```

### 4.3 查询上下文流程

```mermaid
sequenceDiagram
    participant ChatService as chat-service
    participant ContextService as ContextService
    participant Redis as Redis
    participant MsgMapper as MessageMapper
    participant DB as MySQL

    ChatService->>ContextService: getConversationContext(userId, convId, limit)
    ContextService->>Redis: GET conversation:context:{convId}
    
    alt 缓存命中
        Redis-->>ContextService: 返回缓存的上下文
    else 缓存未命中
        ContextService->>MsgMapper: selectRecentMessages(convId, limit)
        MsgMapper->>DB: SELECT FROM message
        DB-->>MsgMapper: 返回消息列表
        MsgMapper-->>ContextService: 返回消息列表
        ContextService->>ContextService: 转换为 ContextVO
        ContextService->>Redis: SETEX conversation:context:{convId}
    end
    
    ContextService-->>ChatService: 返回上下文列表
```

## 5. 数据库设计

### 5.1 实体关系图

```mermaid
erDiagram
    CONVERSATION ||--o{ MESSAGE : contains
    CONVERSATION {
        bigint id PK
        bigint user_id FK
        bigint kb_id
        varchar title
        varchar last_message
        int message_count
        tinyint status
        datetime create_time
        datetime update_time
    }
    MESSAGE {
        bigint id PK
        bigint conversation_id FK
        varchar role
        longtext content
        int sequence_no
        int token_count
        tinyint status
        datetime create_time
    }
```

### 5.2 索引设计

**conversation 表索引：**
- `idx_user_id`: 加速用户会话查询
- `idx_kb_id`: 支持按知识库筛选
- `idx_status`: 加速状态过滤
- `idx_user_status_time`: 复合索引，优化列表查询

**message 表索引：**
- `idx_conversation_id`: 加速会话消息查询
- `idx_conversation_seq`: 复合索引，优化顺序查询
- `idx_status`: 加速状态过滤

### 5.3 分表策略（未来扩展）

当数据量增长时考虑：
- 按 `user_id` 哈希分表
- 按时间范围分表（月度/季度）
- 使用 ShardingSphere 实现

## 6. 缓存设计

### 6.1 缓存策略

**缓存内容：**
- 会话最近 N 条消息（上下文）
- 会话基本信息（可选）

**缓存 Key 设计：**
```
conversation:context:{conversationId}
conversation:info:{conversationId}
```

**TTL 设置：**
- 上下文缓存：30 分钟
- 会话信息缓存：1 小时

**更新策略：**
- 写操作：先更新数据库，再更新缓存
- 读操作：先查缓存，miss 则查数据库并回填缓存
- 删除操作：删除缓存

### 6.2 缓存一致性保障

```mermaid
graph LR
    A[写消息] --> B[更新 MySQL]
    B --> C{更新成功?}
    C -->|是| D[更新 Redis]
    C -->|否| E[回滚事务]
    D --> F[返回成功]
    E --> G[返回失败]
```

注意事项：
- 不使用 Cache-Aside 模式的延迟双删
- 保证最终一致性即可
- 缓存 miss 时自动回源

## 7. 安全设计

### 7.1 用户隔离

所有查询必须携带 `userId` 并作为查询条件：

```java
// 正确做法
LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
wrapper.eq(Conversation::getUserId, userId)
       .eq(Conversation::getId, conversationId);

// 错误做法 - 缺少 userId 校验
LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
wrapper.eq(Conversation::getId, conversationId);
```

### 7.2 权限校验流程

```mermaid
graph TD
    A[接收请求] --> B[提取 userId]
    B --> C[查询会话]
    C --> D{会话存在?}
    D -->|否| E[返回 404]
    D -->|是| F{userId 匹配?}
    F -->|否| G[返回 403]
    F -->|是| H[继续处理]
```

### 7.3 数据删除策略

- 使用逻辑删除（status 字段）
- 不直接物理删除数据
- 定期归档冷数据
- 保留审计日志

## 8. 异常处理

### 8.1 异常分类

**业务异常：**
- 会话不存在
- 无权访问会话
- 参数校验失败

**系统异常：**
- 数据库连接失败
- Redis 连接失败
- 网络超时

### 8.2 异常处理策略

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

## 9. 扩展性设计

### 9.1 接口抽象

通过接口隔离实现：

```java
public interface ContextService {
    List<ContextVO> getConversationContext(Long userId, Long conversationId, Integer limit);
}

// 当前实现
@Service
public class ContextServiceImpl implements ContextService {
    // MySQL + Redis 实现
}

// 未来可以实现
@Service
public class ElasticsearchContextService implements ContextService {
    // Elasticsearch 实现
}
```

### 9.2 策略模式应用

上下文裁剪策略：

```java
public interface ContextTrimStrategy {
    List<ContextVO> trim(List<ContextVO> contexts, int maxTokens);
}

@Service
public class TokenBasedTrimStrategy implements ContextTrimStrategy {
    // 基于 token 数量裁剪
}

@Service
public class CountBasedTrimStrategy implements ContextTrimStrategy {
    // 基于消息数量裁剪
}
```

## 10. 监控与日志

### 10.1 关键指标

- 会话创建 QPS
- 消息保存 QPS
- 上下文查询 RT
- Redis 命中率
- 数据库连接池使用情况

### 10.2 日志规范

```java
@Slf4j
@Service
public class ConversationServiceImpl implements ConversationService {
    
    public Long createConversation(Long userId, CreateConversationRequest request) {
        log.info("创建会话, userId: {}, kbId: {}", userId, request.getKbId());
        try {
            // 业务逻辑
            log.info("会话创建成功, conversationId: {}", conversationId);
            return conversationId;
        } catch (Exception e) {
            log.error("会话创建失败, userId: {}", userId, e);
            throw e;
        }
    }
}
```

## 11. 性能优化

### 11.1 数据库优化

- 合理使用索引
- 避免 SELECT *
- 批量操作代替循环
- 分页查询限制大小

### 11.2 缓存优化

- 热点数据预加载
- 缓存预热
- 合理设置 TTL
- 避免缓存穿透/击穿/雪崩

### 11.3 并发优化

- 使用乐观锁
- 异步更新非关键数据
- 连接池调优
- 线程池隔离

## 12. 相关文档

- [模块概述](./conversation-service模块概述.md)
- [技术栈与依赖](./conversation-service技术栈与依赖.md)
- [核心功能实现](./conversation-service核心功能实现.md)
- [配置与集成](./conversation-service配置与集成.md)

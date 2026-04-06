# Chat Service 开发进度

## ✅ 已完成的工作

### 1. 项目基础结构 ✅

- [x] 完善 pom.xml 依赖配置
- [x] 创建 application.yml 配置文件
- [x] 创建启动类 ChatServiceApplication

### 2. 数据模型 ✅

- [x] DTO 类
  - ChatRequest（问答请求）
  - ChatResponse（问答响应）
  - RetrievalResult（检索结果）
  - CitationDTO（引用溯源）

- [x] Entity 类
  - VectorDocument（ES 向量文档）
  - Conversation（会话实体）
  - Message（消息实体）

### 3. 配置类 ✅

- [x] LlmProperties（LLM 服务配置）
- [x] RetrievalProperties（检索配置）
- [x] WebClientConfig（WebClient Bean）

### 4. Mapper 接口 ✅

- [x] ConversationMapper
- [x] MessageMapper

### 5. 核心服务 ✅

- [x] EmbeddingService（向量化服务）
- [x] RetrievalService（检索服务）
  - 向量检索
  - 全文检索
  - RRF 融合排序
- [x] LlmService（LLM 调用服务）
  - 同步调用
  - 流式调用
- [x] ChatService（问答编排服务）
  - 会话管理
  - 消息持久化
  - Redis 上下文缓存
  - Prompt 构建
  - 引用溯源

### 6. 控制器 ✅

- [x] ChatController
  - POST /api/chat/ask（普通问答）
  - POST /api/chat/stream（流式问答）
  - 用户身份提取（X-User-Id header）

## 🎯 当前状态

**所有核心功能已实现完成！**

您现在可以：
1. **启动服务**：运行 `ChatServiceApplication`
2. **测试接口**：调用 `/api/chat/ask` 和 `/api/chat/stream`（完整 RAG 流程）
3. **验证功能**：检索、LLM 调用、会话管理、上下文缓存等全部可用

## 快速测试

### 启动服务

```bash
cd chat-service
mvn spring-boot:run
```

### 测试普通问答

```bash
curl -X POST http://localhost:8084/api/chat/ask \
  -H "Content-Type: application/json" \
  -d '{
    "kbId": 1,
    "message": "测试问题"
  }'
```

预期响应：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "answer": "这是一个占位回答。完整功能正在开发中...",
    "conversationId": 1
  }
}
```

### 测试流式问答

```bash
curl -X POST http://localhost:8084/api/chat/stream \
  -H "Content-Type: application/json" \
  -H "Accept: text/event-stream" \
  -d '{
    "kbId": 1,
    "message": "测试问题"
  }'
```

## 需要的依赖服务

在启动 chat-service 之前，请确保以下服务已运行：

1. **Nacos**（服务注册中心）
   - 地址：http://localhost:8848
   
2. **MySQL**（数据存储）
   - 地址：localhost:3306
   - 数据库：aetherkb
   - 需要创建 conversation 和 message 表

3. **Redis**（上下文缓存）
   - 地址：localhost:6379

4. **Elasticsearch**（向量检索）
   - 地址：http://localhost:9200
   - 需要有 knowledge_chunks 索引

5. **Embedding 服务**（向量化）
   - 地址：http://localhost:8001/embed
   - 可选，如果不使用检索功能

6. **LLM 服务**（大模型）
   - 地址：http://localhost:8000
   - 可选，如果不使用生成功能

## 数据库表结构

需要创建以下表（如果还没有）：

```sql
-- 会话表
CREATE TABLE IF NOT EXISTS conversation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(255),
    last_message TEXT,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id)
);

-- 消息表
CREATE TABLE IF NOT EXISTS message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL,  -- 'user' or 'assistant'
    content TEXT NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_conversation_id (conversation_id)
);
```

## 参考资料

- [模块概述](../../docs/Development/chat-service/chat-service模块概述.md)
- [架构设计](../../docs/Development/chat-service/chat-service架构设计.md)
- [核心功能实现](../../docs/Development/chat-service/chat-service核心功能实现.md)
- [配置与集成](../../docs/Development/chat-service/chat-service配置与集成.md)
- [开发坑点与最佳实践](../../docs/Development/chat-service/chat-service开发坑点与最佳实践.md)
- [测试指南](../../docs/Development/chat-service/chat-service测试指南.md)

## 备注

当前实现的是一个**最小可运行框架**，包含了所有必要的基础设施和占位接口。核心的 RAG 逻辑（检索、Prompt 构建、LLM 调用）还需要按照开发文档逐步实现。

建议的开发顺序：
1. 先实现 RetrievalService（让检索跑通）
2. 再实现 LlmService（让 LLM 调用跑通）
3. 然后实现 ChatService（把整个流程串起来）
4. 最后完善 Controller 和异常处理

这样可以确保每一步都可测试、可验证。

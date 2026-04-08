# conversation-service 模块概述

## 1. 模块定位

conversation-service 是 AetherKB 项目中的会话管理服务，负责对话生命周期的完整管理。该模块从 chat-service 中剥离出来，专门处理会话和消息的持久化、查询和管理。

### 核心职责

- 创建和管理用户会话
- 存储和检索消息历史
- 维护会话上下文信息
- 为 chat-service 提供上下文读取能力
- 支持会话的删除、归档等操作

### 职责边界

**conversation-service 负责：**
- 会话的创建、查询、更新、删除
- 消息的保存和检索
- 上下文的缓存和管理
- 会话元数据维护（标题、最后消息、消息数等）

**chat-service 负责：**
- RAG 知识检索
- AI 答案生成
- 流式响应处理
- 调用 conversation-service 获取上下文和保存消息

这种职责分离使得两个服务可以独立演进，符合微服务架构的最佳实践。

## 2. 设计目标

### 第一阶段 MVP

实现以下核心功能：

1. 服务启动并注册到 Nacos
2. 通过 API Gateway 路由访问 `/api/conversation/**`
3. 创建会话
4. 保存用户消息和助手消息
5. 查询会话列表
6. 查询会话详情和消息历史
7. 删除或归档会话
8. 为 chat-service 提供上下文读取接口

### 第二阶段增强

后续迭代计划：

1. 会话标题自动生成（基于首条消息）
2. 会话归档、置顶、收藏功能
3. 消息分页查询优化
4. Redis 热上下文缓存下沉
5. 会话搜索功能
6. 多知识库维度会话管理
7. 会话导出功能

## 3. 技术特性

### 数据持久化

- 使用 MySQL 存储会话和消息数据
- MyBatis-Plus 作为 ORM 框架
- 逻辑删除机制保证数据安全
- 索引优化查询性能

### 缓存策略

- Redis 缓存热点会话上下文
- TTL 过期机制避免内存泄漏
- 缓存与数据库一致性保障
- Miss 回源机制保证数据完整性

### 安全机制

- 用户级数据隔离
- 会话所有权校验
- 防止越权访问
- 逻辑删除而非物理删除

### 服务集成

- 通过 Feign Client 与 chat-service 通信
- 统一的 Result 响应格式
- 标准化的错误处理
- 支持服务发现和负载均衡

## 4. 模块价值

### 对系统的贡献

1. **职责清晰**：将会话管理与 AI 问答解耦
2. **可扩展性**：独立的会话管理能力便于功能扩展
3. **性能优化**：专门的缓存策略提升上下文读取速度
4. **数据一致性**：事务保证会话和消息的一致性

### 对开发的帮助

1. **独立测试**：可以单独测试会话管理逻辑
2. **易于维护**：清晰的边界降低维护成本
3. **复用性强**：其他服务也可复用会话管理能力
4. **演进灵活**：不影响 chat-service 的情况下独立升级

## 5. 快速开始

### 前置条件

- JDK 25+
- Maven 3.9+
- MySQL 8.0+
- Redis 6.0+
- Nacos 2.x

### 启动步骤

1. 配置 application.yml 中的数据库和 Redis 连接
2. 执行数据库建表脚本
3. 启动 Nacos 服务注册中心
4. 运行 `mvn spring-boot:run` 启动服务
5. 验证服务注册成功

### 验证方法

```bash
# 创建会话
curl -X POST http://localhost:8085/api/conversation/create \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{"kbId": 1, "title": "测试会话"}'

# 查询会话列表
curl http://localhost:8085/api/conversation/list \
  -H "X-User-Id: 1"
```

## 6. 相关文档

- [技术栈与依赖](./conversation-service技术栈与依赖.md)
- [架构设计](./conversation-service架构设计.md)
- [核心功能实现](./conversation-service核心功能实现.md)
- [配置与集成](./conversation-service配置与集成.md)
- [测试指南](./conversation-service测试指南.md)
- [开发坑点与最佳实践](./conversation-service开发坑点与最佳实践.md)

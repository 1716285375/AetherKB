# chat-service 模块概述

## 1. 模块定位

chat-service 是 AetherKB 的智能问答服务，负责将 Elasticsearch 中的知识向量转化为可用的 RAG（检索增强生成）问答能力。

### 1.1 核心职责

- 向量检索与全文检索
- RAG 流程编排
- 流式响应支持
- 多轮对话上下文管理
- 引用溯源展示

### 1.2 在系统中的位置

chat-service 在整个知识库链路中处于下游消费端：

```text
knowledge-service -> task-service -> Elasticsearch -> chat-service
```

其中 task-service 负责将文档切片向量化并存入 ES，chat-service 则消费这些向量数据完成检索和智能生成。没有前者的数据准备，后者无法正常工作。

## 2. 核心目标

### 2.1 第一阶段 MVP

实现以下基础能力：

1. 服务启动并注册到 Nacos
2. 接收问答请求
3. 用户问题向量化（embedding）
4. ES 向量检索与全文检索
5. 融合排序（RRF）
6. Prompt 构建
7. LLM 服务调用
8. 返回答案与引用来源
9. 支持流式返回

### 2.2 第二阶段增强

后续迭代功能：

1. 多轮上下文优化
2. Redis 上下文缓存
3. WebSocket 推送
4. 结果重排优化
5. 多知识库联合检索
6. 安全过滤与 prompt 注入防护

## 3. 开发顺序建议

根据项目整体规划，chat-service 应在 conversation-service 之后开发。推荐的分阶段实施计划如下：

### 第 1 天：基础骨架搭建

- 创建 chat-service 项目结构
- 配置 pom.xml 依赖
- 配置 application.yml
- 启动并注册到 Nacos

### 第 2 天：检索能力实现

- 实现 EmbeddingService（query 侧）
- 实现 RetrievalService
- 跑通 query embedding + ES vector search

### 第 3 天：检索优化

- 添加全文检索
- 实现 RRF 融合排序
- 返回标准化的 RetrievalResult

### 第 4 天：LLM 集成

- 实现 LlmService / PythonLlmClient
- 实现同步问答接口 `/api/chat/ask`

### 第 5 天：问答服务完善

- 实现 ChatService 核心逻辑
- Prompt 拼接与优化
- 消息持久化
- Redis 上下文缓存

### 第 6 天：流式支持

- 实现流式接口 `/api/chat/stream`
- 联调测试（Postman / curl / 前端）

### 第 7 天：优化与测试

- 完善引用溯源功能
- 补充单元测试与集成测试
- 调优检索参数和 Prompt 模板

## 4. 实施策略

当前最合理的实现顺序不是"先把所有高级功能都写上"，而是遵循渐进式开发原则：

1. **先做同步版 RAG**：确保核心链路跑通
2. **再做流式版**：提升用户体验
3. **再做多轮上下文**：增强对话连贯性
4. **最后把会话逻辑逐步剥离到 conversation-service**：优化服务边界

这种分阶段实施方式最稳健，也最符合"通过项目来学习"的节奏。

## 5. 相关文档

- [技术栈与依赖](./chat-service技术栈与依赖.md)
- [架构设计](./chat-service架构设计.md)
- [核心功能实现](./chat-service核心功能实现.md)
- [配置与集成](./chat-service配置与集成.md)
- [开发坑点与最佳实践](./chat-service开发坑点与最佳实践.md)
- [测试指南](./chat-service测试指南.md)

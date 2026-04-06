# Task Service 模块概述

## 1. 模块定位

Task Service 是 AetherKB 系统中的 AI 异步流水线计算执行层，负责将知识库服务产出的文本切片转换为可检索的向量数据。

### 1.1 核心职责

- **Kafka 消息消费**：消费 knowledge-service 发送的向量化任务消息
- **Embedding 服务调用**：调用外部 Embedding 服务获取文本向量
- **Elasticsearch 入库**：将向量文档写入 Elasticsearch 索引
- **任务状态管理**：跟踪异步任务生命周期，支持失败重试
- **WebSocket 进度推送**：实时推送任务处理进度

### 1.2 在系统中的位置

```
knowledge-service (文档解析、切片)
    ↓ Kafka: vectorize-task
task-service (向量化、ES入库)
    ↓ Elasticsearch
chat-service (向量检索、RAG问答)
```

## 2. 为什么需要 Task Service

### 2.1 解耦文档处理和向量化

Knowledge Service 只负责到"切片完成"阶段：

- 文档上传
- RabbitMQ 解析
- Tika 提取文本
- 文本切片
- 保存 knowledge_chunk
- 发送 Kafka 向量化任务

Knowledge Service 的职责到此结束，向量化由 Task Service 独立完成。

### 2.2 为智能问答提供数据基础

Chat Service 的智能问答链路依赖 ES 中的向量数据：

- 用户问题转 embedding
- 去 ES 做 KNN / Hybrid 检索
- 构造 RAG Prompt
- 调用大模型生成答案

如果 Task Service 不存在，ES 里没有向量文档，Chat Service 就无法进行知识检索。

### 2.3 工程亮点

Task Service 体现了企业级异步任务系统的核心能力：

- **Kafka 高吞吐流水线**：批量处理向量化任务
- **分布式任务调度**：支持多实例并行消费
- **手动重试机制**：失败任务可重新执行
- **实时进度推送**：WebSocket 推送任务状态
- **事务性保证**：ES 入库、MySQL 回写、任务更新的原子性

## 3. 核心业务流程

### 3.1 向量化主链路

```
knowledge-service
 -> Kafka topic: vectorize-task
 -> task-service VectorizeConsumer
 -> 创建 async_task 记录
 -> 调用 Embedding 服务
 -> 构建 VectorDocument
 -> 写入 Elasticsearch
 -> 回写 knowledge_chunk.vectorId
 -> 更新 async_task 为 COMPLETED / FAILED
 -> WebSocket 推送任务进度
```

### 3.2 任务重试链路

```
用户发起重试请求
 -> TaskController.retryTask()
 -> 查询原任务信息
 -> 重新构造 VectorizeTaskMessage
 -> 发送到 Kafka
 -> VectorizeConsumer 重新消费
```

## 4. 开发阶段划分

### 4.1 第一阶段（MVP）

必须完成的核心功能：

1. Task Service 能启动并注册到 Nacos
2. 能消费 Kafka 的 vectorize-task 消息
3. 能创建 async_task 记录
4. 能调用外部 Embedding 服务
5. 能把向量写进 Elasticsearch
6. 能回写 knowledge_chunk.vector_id
7. 能把任务状态从 RUNNING 更新为 COMPLETED / FAILED
8. 能提供任务列表、任务详情、重试接口
9. 能通过 WebSocket 推送进度

### 4.2 第二阶段（优化）

后续优化的功能：

1. 批量向量化优化
2. Kafka 重试 / 死信策略
3. XXL-Job 或 Quartz 调度清理任务
4. 任务取消功能
5. 文档级、知识库级批量重建向量索引
6. 多 Embedding 模型切换

## 5. 与其他模块的关系

### 5.1 与 Knowledge Service

- **上游依赖**：接收 knowledge-service 发送的向量化任务
- **消息格式兼容**：必须完全兼容 VectorizeTaskMessage 结构
- **数据回写**：更新 knowledge_chunk 表的 vector_id 字段

### 5.2 与 Chat Service

- **下游服务**：为 chat-service 提供 ES 向量数据
- **检索基础**：chat-service 通过 ES 检索相关文档片段

### 5.3 与 API Gateway

- **路由配置**：gateway 预留了 /api/task/** 路由
- **统一入口**：所有 task 接口通过 gateway 访问

## 6. 技术特点

### 6.1 异步处理

- 基于 Kafka 的异步消息驱动
- 手动提交 offset 保证消息不丢失
- 支持并发消费（concurrency = 5）

### 6.2 可靠性保证

- 任务状态持久化到 MySQL
- ES 入库和 MySQL 回写的逻辑原子性
- 失败任务支持手动重试
- 完整的错误日志记录

### 6.3 可扩展性

- 支持多实例部署
- Kafka 消费者组自动负载均衡
- Embedding 服务可配置化

## 7. 关键指标

### 7.1 性能指标

- 单条向量化耗时：< 500ms
- 批量向量化吞吐量：> 100 条/秒
- Kafka 消费延迟：< 1s

### 7.2 可靠性指标

- 消息不丢失率：100%
- 任务成功率：> 99%
- 重试成功率：> 95%

## 8. 相关文档

- [task-service 技术栈与依赖](./task-service技术栈与依赖.md)
- [task-service 架构设计](./task-service架构设计.md)
- [task-service 数据库设计](./task-service数据库设计.md)
- [task-service 核心功能实现](./task-service核心功能实现.md)
- [task-service 配置与集成](./task-service配置与集成.md)
- [task-service 开发坑点与最佳实践](./task-service开发坑点与最佳实践.md)
- [task-service 测试指南](./task-service测试指南.md)

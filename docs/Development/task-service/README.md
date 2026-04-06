# Task Service 开发文档

## 文档概览

本目录包含 Task Service 的完整开发文档，涵盖模块设计、技术选型、架构设计、数据库设计、核心功能实现、配置集成、开发坑点和测试指南。

## 文档列表

### 1. 模块概述

[task-service模块概述.md](./task-service模块概述.md)

- 模块定位和核心职责
- 在系统中的位置
- 为什么需要 Task Service
- 核心业务流程
- 开发阶段划分
- 与其他模块的关系
- 技术特点和关键指标

### 2. 技术栈与依赖

[task-service技术栈与依赖.md](./task-service技术栈与依赖.md)

- 核心技术栈（Spring Boot、Kafka、Elasticsearch 等）
- Maven 依赖配置
- 依赖说明和版本兼容性
- 构建配置
- 可选依赖

### 3. 架构设计

[task-service架构设计.md](./task-service架构设计.md)

- 整体架构图
- 分层架构
- 核心业务流程（向量化、异常处理、重试）
- 关键设计决策
- 并发设计
- 可靠性设计
- 扩展性设计
- 监控与告警

### 4. 数据库设计

[task-service数据库设计.md](./task-service数据库设计.md)

- MySQL 表设计（async_task、knowledge_chunk）
- Elasticsearch 索引设计（vector_document）
- 数据一致性保证
- 数据清理策略
- 性能优化
- 备份与恢复
- 监控指标

### 5. 核心功能实现

[task-service核心功能实现.md](./task-service核心功能实现.md)

- 开发顺序
- 基础骨架搭建
- 实体类设计
- Mapper 接口
- EmbeddingService 实现
- ElasticsearchService 实现
- KafkaConfig 配置
- VectorizeConsumer 核心实现
- TaskService 实现
- TaskController 实现
- 配置文件

### 6. 配置与集成

[task-service配置与集成.md](./task-service配置与集成.md)

- application.yml 完整配置
- 多环境配置
- 与 Knowledge Service 集成
- 与 API Gateway 集成
- 与 Embedding 服务集成
- 与 Elasticsearch 集成
- Docker Compose 配置
- 环境变量配置
- 集成测试清单
- 常见问题排查

### 7. 开发坑点与最佳实践

[task-service开发坑点与最佳实践.md](./task-service开发坑点与最佳实践.md)

- 8 个常见坑点及解决方案
- 代码组织最佳实践
- 异常处理规范
- 日志规范
- 性能优化建议
- 监控告警
- 测试策略
- 代码审查清单
- 上线检查清单

### 8. 测试指南

[task-service测试指南.md](./task-service测试指南.md)

- 测试策略和覆盖目标
- 单元测试示例
- 集成测试示例
- 端到端测试
- 性能测试
- 测试执行方法
- 测试数据管理
- Mock 最佳实践
- 常见问题

## 快速开始

### 1. 创建 task-service 模块

```bash
cd F:\MyProject\Java\AetherKB
mkdir task-service
cd task-service
```

### 2. 配置 pom.xml

参考 [task-service技术栈与依赖.md](./task-service技术栈与依赖.md)

### 3. 创建基础结构

参考 [task-service核心功能实现.md](./task-service核心功能实现.md) 第 2 节

### 4. 配置 application.yml

参考 [task-service配置与集成.md](./task-service配置与集成.md) 第 1 节

### 5. 实现核心功能

按照以下顺序：

1. 实体类和 Mapper
2. EmbeddingService
3. ElasticsearchService
4. KafkaConfig
5. VectorizeConsumer
6. TaskService
7. TaskController

参考 [task-service核心功能实现.md](./task-service核心功能实现.md)

### 6. 运行测试

```bash
mvn test -pl task-service
```

参考 [task-service测试指南.md](./task-service测试指南.md)

## 开发路线图

### 第一阶段（MVP）

- [x] 模块概述和架构设计
- [x] 数据库设计
- [x] 技术栈选型
- [ ] 基础骨架搭建
- [ ] 实体类和 Mapper
- [ ] EmbeddingService
- [ ] ElasticsearchService
- [ ] KafkaConfig
- [ ] VectorizeConsumer
- [ ] TaskService 和 TaskController
- [ ] 基本测试

### 第二阶段（优化）

- [ ] WebSocket 进度推送
- [ ] Resilience4j 熔断重试
- [ ] 批量向量化优化
- [ ] 完整的集成测试
- [ ] 性能调优
- [ ] 监控告警

### 第三阶段（高级特性）

- [ ] XXL-Job 定时任务
- [ ] 多 Embedding 模型支持
- [ ] 任务优先级
- [ ] 批量重建向量索引
- [ ] 任务取消功能

## 核心流程图

### 向量化主流程

```
Knowledge Service
    ↓ (Kafka: vectorize-task)
VectorizeConsumer
    ↓
创建 AsyncTask (RUNNING)
    ↓
调用 EmbeddingService
    ↓
构建 VectorDocument
    ↓
写入 Elasticsearch
    ↓
回写 knowledge_chunk.vector_id
    ↓
更新 AsyncTask (COMPLETED)
    ↓
WebSocket 推送进度
    ↓
手动 ACK
```

### 任务重试流程

```
用户发起重试
    ↓
TaskController.retryTask()
    ↓
查询原任务信息
    ↓
检查 retryCount < maxRetry
    ↓
重新构造 VectorizeTaskMessage
    ↓
发送到 Kafka
    ↓
VectorizeConsumer 重新消费
```

## 关键技术点

### 1. Kafka 手动 ACK

```yaml
spring:
  kafka:
    consumer:
      enable-auto-commit: false
    listener:
      ack-mode: manual_immediate
```

### 2. WebClient 超时控制

```java
webClient.post()
    .uri(embeddingUrl + "/embed")
    .bodyValue(request)
    .retrieve()
    .bodyToMono(EmbeddingResponse.class)
    .timeout(Duration.ofSeconds(30))
    .block();
```

### 3. ES 和 MySQL 一致性

```java
try {
    // 1. 先写 ES
    String esDocId = elasticsearchService.save(vectorDoc);
    
    // 2. 再写 MySQL
    knowledgeChunkMapper.updateVectorId(chunkId, esDocId);
    
    // 3. 更新任务状态
    taskService.completeTask(taskId);
    
} catch (Exception e) {
    // 回滚 ES
    elasticsearchService.deleteByChunkId(chunkId);
    throw e;
}
```

## 常见问题

### Q1: Kafka 消息消费不到？

**检查**：
- Topic 名称是否正确
- Consumer Group 是否配置
- 网络是否通畅

**解决**：
```bash
kafka-console-consumer.sh --bootstrap-server localhost:9092 \
  --topic vectorize-task --from-beginning
```

### Q2: Embedding 服务超时？

**解决**：
- 增加超时时间
- 添加重试机制
- 使用 Resilience4j 熔断

### Q3: ES 入库成功但 MySQL 没更新？

**原因**：未做事务回滚

**解决**：参考"关键技术点"第 3 条

## 相关文档

- [CLAUDE.md](../../CLAUDE.md) - 项目文档规范
- [Knowledge Service 开发文档](../knowledge-service/)
- [Chat Service 开发文档](../chat-service/)
- [API Gateway 开发文档](../api-gateway/)

## 维护说明

- 文档应与代码同步更新
- 新增功能需补充相应文档
- 定期审查和优化文档内容
- 保持文档风格一致

---

**文档版本**：1.0  
**最后更新**：2024-04-05  
**维护者**：AetherKB 开发团队

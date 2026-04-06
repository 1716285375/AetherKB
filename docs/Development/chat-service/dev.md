# chat-service 开发文档索引

本文档是 chat-service（智能问答服务）的开发文档索引，提供了模块的完整技术文档导航。

## 文档导航

### 1. 模块概述

[chat-service 模块概述](./chat-service模块概述.md)

- 模块定位与核心职责
- 在系统中的位置
- 核心目标（MVP 与增强阶段）
- 开发顺序建议（7天计划）
- 实施策略

### 2. 技术栈与依赖

[chat-service 技术栈与依赖](./chat-service技术栈与依赖.md)

- 核心依赖清单
- 依赖选择策略
- 版本兼容性说明
- 依赖冲突处理

### 3. 架构设计

[chat-service 架构设计](./chat-service架构设计.md)

- 模块目录结构
- 核心组件设计（RetrievalService、EmbeddingService、LlmService、ChatService）
- 数据模型设计
- 会话管理策略
- Redis 上下文缓存设计
- 流式响应架构
- 引用溯源设计

### 4. 核心功能实现

[chat-service 核心功能实现](./chat-service核心功能实现.md)

- RetrievalService 实现（向量检索、全文检索、RRF 融合排序）
- EmbeddingService 实现
- LlmService 实现（同步与流式）
- ChatService 实现（最小闭环版与增强版）
- ChatController 实现（普通问答与流式问答接口）

### 5. 配置与集成

[chat-service 配置与集成](./chat-service配置与集成.md)

- application.yml 配置详解
- 配置类实现
- API Gateway 集成
- Nacos 服务注册
- OpenFeign 服务调用
- Docker 部署配置
- 环境变量说明
- 日志配置
- 健康检查

### 6. 开发坑点与最佳实践

[chat-service 开发坑点与最佳实践](./chat-service开发坑点与最佳实践.md)

- Elasticsearch 检索相关坑点
- LLM 调用相关坑点
- 会话管理相关坑点
- 性能优化相关坑点
- 安全相关考虑
- 调试与监控技巧
- 最佳实践总结

### 7. 测试指南

[chat-service 测试指南](./chat-service测试指南.md)

- 单元测试（RetrievalService、ChatService、LlmService、PromptBuilder）
- 集成测试（完整问答链路、流式接口、多轮对话）
- 手工联调测试（典型场景）
- 性能测试
- 测试覆盖率要求
- 常见问题排查

## 快速开始

如果你是第一次开发 chat-service，建议按以下顺序阅读文档：

1. **模块概述**：了解模块定位和开发计划
2. **技术栈与依赖**：配置项目依赖
3. **架构设计**：理解整体架构和组件职责
4. **核心功能实现**：按照文档逐步实现各个 Service
5. **配置与集成**：完成配置文件和网关集成
6. **开发坑点与最佳实践**：避免常见陷阱
7. **测试指南**：编写测试并验证功能

## 开发阶段划分

### 第一阶段：MVP（最小可行产品）

目标：实现同步版 RAG 问答

参考文档：
- 核心功能实现 - RetrievalService
- 核心功能实现 - EmbeddingService
- 核心功能实现 - LlmService（同步方法）
- 核心功能实现 - ChatService（最小闭环版）

### 第二阶段：流式支持

目标：实现 SSE 流式输出

参考文档：
- 核心功能实现 - LlmService（流式方法）
- 核心功能实现 - ChatService（增强版）
- 架构设计 - 流式响应架构

### 第三阶段：会话与上下文

目标：完善多轮对话能力

参考文档：
- 架构设计 - 会话管理策略
- 架构设计 - Redis 上下文缓存设计
- 开发坑点与最佳实践 - 会话管理相关

### 第四阶段：优化与测试

目标：性能优化、安全防护、完善测试

参考文档：
- 开发坑点与最佳实践 - 性能优化相关
- 开发坑点与最佳实践 - 安全相关
- 测试指南 - 完整内容

## 相关模块文档

- [conversation-service](../conversation-service/)：会话管理服务
- [knowledge-service](../knowledge-service/)：知识库管理服务
- [task-service](../task-service/)：任务调度与向量入库服务
- [api-gateway](../api-gateway/)：API 网关

## 文档维护说明

- 本文档遵循 [CLAUDE.md](../../CLAUDE.md) 规范编写
- 使用中文撰写，语言简洁明了
- 代码示例准确可运行
- 避免使用表情符号等特殊符号
- 文档与代码版本保持一致

## 更新记录

- 2024-01-01：初始版本，拆分原有 dev.md 为多个专题文档

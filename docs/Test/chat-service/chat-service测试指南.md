# chat-service 模块测试文档

## 文档导航

本目录包含 chat-service 模块的完整测试文档，涵盖测试策略、测试设计、测试用例和测试执行等方面。

### 核心文档

- [测试策略与环境](chat-service测试策略与环境.md) - 测试层次、框架选择、环境配置
- [单元测试与集成测试](chat-service单元测试与集成测试.md) - 测试设计原则、Mock 策略、Testcontainers 使用
- [测试用例示例](chat-service测试用例示例.md) - 详细的测试代码示例和最佳实践
- [测试执行与报告](chat-service测试执行与报告.md) - 测试运行命令、覆盖率目标、问题排查

### 快速开始

如果您是第一次接触 chat-service 测试，建议按以下顺序阅读：

1. 阅读 [测试策略与环境](chat-service测试策略与环境.md) 了解整体测试架构
2. 查看 [测试用例示例](chat-service测试用例示例.md) 学习具体测试写法
3. 参考 [测试执行与报告](chat-service测试执行与报告.md) 运行测试并查看结果

## 模块概述

chat-service 是智能问答服务模块，负责：

- RAG（检索增强生成）流程编排
- 向量检索和全文检索融合
- LLM 同步和流式调用
- 多轮对话管理和上下文缓存
- SSE 流式响应推送

由于涉及多个外部依赖（Elasticsearch、Redis、MySQL、LLM 服务），需要采用分层的测试策略来确保代码质量。

## 测试覆盖范围

| 组件类型 | 类名 | 测试类型 |
|---------|------|----------|
| 配置类 | LlmProperties、RetrievalProperties、WebClientConfig | 单元测试 |
| DTO 类 | ChatRequest、ChatResponse、RetrievalResult、CitationDTO | 单元测试 |
| 实体类 | VectorDocument、Conversation、Message | 单元测试 |
| 服务类 | EmbeddingService、RetrievalService、LlmService、ChatService | 单元测试 + 集成测试 |
| 控制器 | ChatController | 单元测试 + 集成测试 |
| Mapper | ConversationMapper、MessageMapper | 集成测试 |

## 相关文档

### 开发文档

- [chat-service 模块概述](../../Development/chat-service/chat-service模块概述.md)
- [chat-service 技术栈与依赖](../../Development/chat-service/chat-service技术栈与依赖.md)
- [chat-service 架构设计](../../Development/chat-service/chat-service架构设计.md)
- [chat-service 核心功能实现](../../Development/chat-service/chat-service核心功能实现.md)
- [chat-service 配置与集成](../../Development/chat-service/chat-service配置与集成.md)
- [chat-service 开发坑点与最佳实践](../../Development/chat-service/chat-service开发坑点与最佳实践.md)

### 测试规范

- [项目测试规范](../README.md)
- [CLAUDE 文档规范](../../CLAUDE.md)

# chat-service 测试文档

## 概述

本目录包含 chat-service（智能问答服务）模块的完整测试文档。chat-service 负责 RAG 问答流程编排、向量检索、LLM 调用和多轮对话管理。

## 文档导航

### 核心文档

| 文档 | 说明 | 适用人群 |
|------|------|----------|
| [测试策略与环境](chat-service测试策略与环境.md) | 测试层次、框架选型、环境配置 | 所有开发者 |
| [单元测试与集成测试](chat-service单元测试与集成测试.md) | 测试设计原则、Mock 策略、Testcontainers 使用 | 测试开发人员 |
| [测试用例示例](chat-service测试用例示例.md) | 完整的测试代码示例和最佳实践 | 测试开发人员 |
| [测试执行与报告](chat-service测试执行与报告.md) | 测试运行命令、覆盖率目标、问题排查 | 所有开发者 |

### 快速开始

如果您是第一次接触 chat-service 测试，建议按以下顺序阅读：

1. **阅读测试策略** - 了解整体测试架构和框架选型
2. **查看测试用例** - 学习具体的测试写法和 Mock 技巧
3. **运行测试** - 按照执行指南运行测试并查看覆盖率报告

## 测试统计

### 测试覆盖范围

| 组件类型 | 类数量 | 测试类型 | 优先级 |
|---------|--------|----------|--------|
| 服务类 | 4 | 单元测试 + 集成测试 | 高 |
| 控制器 | 1 | 单元测试 + 集成测试 | 高 |
| 配置类 | 3 | 单元测试 | 中 |
| DTO/实体 | 6 | 单元测试 | 低 |
| Mapper | 2 | 集成测试 | 中 |

### 测试文件清单

```
src/test/java/com/aetherkb/chatservice/
├── service/
│   ├── EmbeddingServiceTest.java          # 向量化服务测试
│   ├── RetrievalServiceTest.java          # 检索服务测试
│   ├── LlmServiceTest.java                # LLM 服务测试
│   └── ChatServiceTest.java               # 问答编排服务测试
├── controller/
│   └── ChatControllerTest.java            # REST API 控制器测试
└── ChatServiceIntegrationTest.java        # 完整流程集成测试
```

### 预期测试数量

| 测试类型 | 测试类数量 | 测试方法数量 | 预计执行时间 |
|---------|-----------|-------------|-------------|
| 单元测试 | 5 | ~30 | < 10 秒 |
| 集成测试 | 2 | ~10 | 60-90 秒 |
| **总计** | **7** | **~40** | **< 2 分钟** |

## 技术栈

### 测试框架

- **JUnit 5**：单元测试框架
- **Mockito**：Mock 框架
- **AssertJ**：流畅断言库
- **Spring Boot Test**：集成测试支持
- **Reactor Test**：响应式流测试

### Testcontainers

- **MySQL 8.0**：数据库测试
- **Redis 7-alpine**：缓存测试
- **Elasticsearch 8.11.0**：向量检索测试

### 构建工具

- **Maven Surefire Plugin**：测试执行
- **JaCoCo**：代码覆盖率

## 环境要求

### 必需软件

- JDK 25+
- Maven 3.9+
- Docker Desktop（用于集成测试）

### Docker 资源要求

- 内存：至少 4GB 可用
- 磁盘：至少 2GB 可用空间
- CPU：2 核心以上

## 快速执行

### 运行所有测试

```bash
cd chat-service
mvn clean test
```

### 运行单个测试类

```bash
mvn test -Dtest=ChatServiceTest
```

### 生成覆盖率报告

```bash
mvn test jacoco:report
open target/site/jacoco/index.html  # macOS
start target/site/jacoco/index.html  # Windows
```

## 覆盖率目标

| 模块 | 行覆盖率 | 分支覆盖率 |
|------|----------|------------|
| EmbeddingService | >= 70% | >= 60% |
| RetrievalService | >= 80% | >= 70% |
| LlmService | >= 70% | >= 60% |
| ChatService | >= 75% | >= 65% |
| ChatController | >= 80% | >= 70% |
| **总体** | **>= 75%** | **>= 65%** |

## 常见问题

### Q1: Testcontainers 启动失败？

**A**: 确保 Docker Desktop 正在运行：
```bash
docker ps
```

### Q2: Elasticsearch 容器启动超时？

**A**: ES 启动较慢，增加超时时间：
```java
.withStartupTimeout(Duration.ofMinutes(3))
```

### Q3: 测试数据相互干扰？

**A**: 使用 `@Transactional` 自动回滚：
```java
@SpringBootTest
@Transactional
class MyTest { }
```

更多问题排查请参考：[测试执行与报告](chat-service测试执行与报告.md#3-常见问题排查)

## 相关文档

### 开发文档

- [chat-service 模块概述](../../Development/chat-service/chat-service模块概述.md)
- [chat-service 架构设计](../../Development/chat-service/chat-service架构设计.md)
- [chat-service 核心功能实现](../../Development/chat-service/chat-service核心功能实现.md)
- [chat-service 配置与集成](../../Development/chat-service/chat-service配置与集成.md)
- [chat-service 开发坑点与最佳实践](../../Development/chat-service/chat-service开发坑点与最佳实践.md)

### 项目规范

- [CLAUDE 文档规范](../../CLAUDE.md)
- [项目测试规范](../README.md)

## 维护者

- 测试框架搭建：开发团队
- 测试用例编写：开发团队
- 文档维护：开发团队

## 更新历史

| 日期 | 版本 | 说明 |
|------|------|------|
| 2026-04-07 | 1.0.0 | 初始版本，完成测试文档拆分和优化 |

# conversation-service 测试文档

## 概述

本目录包含 conversation-service（会话管理服务）模块的完整测试文档。conversation-service 负责对话生命周期管理、消息历史存储、上下文管理和缓存优化。

## 文档导航

### 核心文档

| 文档 | 说明 | 适用人群 |
|------|------|----------|
| [测试策略与环境](conversation-service测试策略与环境.md) | 测试层次、框架选型、环境配置 | 所有开发者 |
| [单元测试与集成测试](conversation-service单元测试与集成测试.md) | 测试设计原则、Mock 策略、Testcontainers 使用 | 测试开发人员 |
| [测试用例示例](conversation-service测试用例示例.md) | 完整的测试代码示例和最佳实践 | 测试开发人员 |
| [测试执行与报告](conversation-service测试执行与报告.md) | 测试运行命令、覆盖率目标、问题排查 | 所有开发者 |

### 快速开始

如果您是第一次接触 conversation-service 测试，建议按以下顺序阅读：

1. **阅读测试策略** - 了解整体测试架构和框架选型
2. **查看测试用例** - 学习具体的测试写法和 Mock 技巧
3. **运行测试** - 按照执行指南运行测试并查看覆盖率报告

## 测试统计

### 测试覆盖范围

| 组件类型 | 类数量 | 测试类型 | 优先级 |
|---------|--------|----------|--------|
| 服务类 | 3 | 单元测试 + 集成测试 | 高 |
| 控制器 | 1 | 单元测试 + 集成测试 | 高 |
| 配置类 | 2 | 单元测试 | 中 |
| Mapper | 2 | 集成测试 | 中 |
| DTO/实体 | 7 | 单元测试 | 低 |

### 测试文件清单

```
src/test/java/com/aetherkb/conversationservice/
├── service/
│   ├── ConversationServiceTest.java         # 会话服务测试
│   ├── MessageServiceTest.java              # 消息服务测试
│   └── ContextServiceTest.java              # 上下文服务测试
├── controller/
│   └── ConversationControllerTest.java      # REST API 控制器测试
├── mapper/
│   ├── ConversationMapperTest.java          # 会话 Mapper 测试
│   └── MessageMapperTest.java               # 消息 Mapper 测试
└── ConversationServiceIntegrationTest.java  # 完整流程集成测试
```

### 预期测试数量

| 测试类型 | 测试类数量 | 测试方法数量 | 预计执行时间 |
|---------|-----------|-------------|-------------|
| 单元测试 | 6 | ~35 | < 15 秒 |
| 集成测试 | 3 | ~15 | 60-90 秒 |
| **总计** | **9** | **~50** | **< 2 分钟** |

## 技术栈

### 测试框架

- **JUnit 5**：单元测试框架
- **Mockito**：Mock 框架
- **AssertJ**：流畅断言库
- **Spring Boot Test**：集成测试支持
- **Testcontainers**：容器化测试环境

### Testcontainers

- **MySQL 8.0**：数据库测试
- **Redis 7.0**：缓存测试

### 构建工具

- **Maven Surefire Plugin**：测试执行
- **JaCoCo**：代码覆盖率

## 环境要求

### 必需软件

- JDK 25+
- Maven 3.9+
- Docker Desktop（用于集成测试）

### Docker 资源要求

- 内存：至少 2GB 可用
- 磁盘：至少 1GB 可用空间
- CPU：2 核心以上

## 快速执行

### 运行所有测试

```bash
cd conversation-service
mvn clean test
```

### 运行单个测试类

```bash
mvn test -Dtest=ConversationServiceTest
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
| ConversationService | >= 80% | >= 70% |
| MessageService | >= 80% | >= 70% |
| ContextService | >= 75% | >= 65% |
| ConversationController | >= 80% | >= 70% |
| **总体** | **>= 80%** | **>= 70%** |

## 常见问题

### Q1: Testcontainers 启动失败？

**A**: 确保 Docker Desktop 正在运行：
```bash
docker ps
```

### Q2: Redis 容器连接超时？

**A**: 使用 GenericContainer 并确保端口映射正确：
```java
@Container
static GenericContainer<?> redis = new GenericContainer<>("redis:7.0")
        .withExposedPorts(6379);
```

### Q3: 测试数据相互干扰？

**A**: 使用 `@Transactional` 自动回滚：
```java
@SpringBootTest
@Transactional
class MyTest { }
```

更多问题排查请参考：[测试执行与报告](conversation-service测试执行与报告.md#3-常见问题排查)

## 相关文档

### 开发文档

- [conversation-service 模块概述](../../Development/conversation-service/conversation-service模块概述.md)
- [conversation-service 架构设计](../../Development/conversation-service/conversation-service架构设计.md)
- [conversation-service 核心功能实现](../../Development/conversation-service/conversation-service核心功能实现.md)
- [conversation-service 配置与集成](../../Development/conversation-service/conversation-service配置与集成.md)
- [conversation-service 开发坑点与最佳实践](../../Development/conversation-service/conversation-service开发坑点与最佳实践.md)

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
| 2026-04-07 | 1.0.0 | 初始版本，完成测试文档拆分和优化，适配 JDK 25 + Spring Boot 4.0.5 |

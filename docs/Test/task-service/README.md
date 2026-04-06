# task-service 测试文档

## 文档概述

本目录包含 task-service 模块的完整测试文档，涵盖测试策略、执行指南和用例示例。

## 文档列表

### 1. [task-service测试指南.md](./task-service测试指南.md)

**内容概要**：
- 测试策略和层次
- 测试框架推荐
- 单元测试设计（服务类、消费者、控制器）
- 集成测试设计（Elasticsearch、Kafka、数据库）
- 测试最佳实践
- 常见问题及解决方案
- 测试覆盖率目标

**适用人群**：开发人员、测试人员

**阅读建议**：首次接触 task-service 测试时必读

---

### 2. [task-service测试执行与报告.md](./task-service测试执行与报告.md)

**内容概要**：
- 测试环境准备
- 测试执行步骤（单元测试、集成测试）
- 测试报告生成（Surefire、JaCoCo）
- 测试结果解读
- 持续集成配置
- 故障排查指南
- 性能测试方法
- Maven 命令速查

**适用人群**：开发人员、CI/CD 工程师

**阅读建议**：执行测试前参考，遇到问题时查阅故障排查章节

---

### 3. [task-service测试用例示例.md](./task-service测试用例示例.md)

**内容概要**：
- ElasticsearchService 单元测试完整示例
- TaskService 单元测试完整示例
- Elasticsearch 集成测试示例
- TaskController 控制器测试示例
- VectorizeConsumer 消费者测试示例
- 测试数据工厂
- 自定义断言工具类
- 测试最佳实践总结

**适用人群**：开发人员

**阅读建议**：编写测试代码时作为参考模板

---

## 快速开始

### 运行测试

```bash
# 编译项目
mvn clean compile -pl task-service -am

# 运行单元测试
mvn test -pl task-service

# 运行所有测试（包括集成测试）
mvn verify -pl task-service

# 生成测试报告
mvn surefire-report:report -pl task-service
```

### 查看测试报告

测试报告位于：
- Surefire 报告：`task-service/target/site/surefire-report.html`
- JaCoCo 覆盖率报告：`task-service/target/site/jacoco/index.html`

---

## 测试覆盖范围

### 核心组件

- **配置类**：KafkaConfig、ElasticsearchConfig
- **实体类**：AsyncTask、VectorDocument、VectorizeTaskMessage
- **服务类**：ElasticsearchService、TaskService、EmbeddingService
- **消费者**：VectorizeConsumer
- **控制器**：TaskController
- **Mapper 接口**：AsyncTaskMapper、KnowledgeChunkMapper

### 测试类型

- **单元测试**：隔离测试各个组件的功能
- **集成测试**：测试组件间协作和外部依赖
- **端到端测试**：测试完整的任务处理流程

---

## 测试框架

- **JUnit 5**：单元测试框架
- **Mockito**：模拟测试
- **AssertJ**：流畅断言库
- **Spring Boot Test**：集成测试支持
- **Testcontainers**：容器化测试环境
  - MySQL Container
  - Kafka Container
  - Elasticsearch Container

---

## 测试覆盖率目标

- **行覆盖率**：不低于 80%
- **分支覆盖率**：不低于 70%
- **方法覆盖率**：不低于 85%
- **核心业务逻辑**：100% 覆盖

---

## 常见问题

### Q1: Testcontainers 启动失败怎么办？

**A**: 确保 Docker Desktop 正在运行，并有足够的资源分配。Windows 用户需要检查 WSL 2 配置。

### Q2: 集成测试执行很慢？

**A**: 使用静态 `@Container` 共享容器实例，避免每个测试类都启动新容器。

### Q3: 如何调试失败的测试？

**A**: 
1. 查看 `target/surefire-reports/` 下的日志文件
2. 在 IDE 中以调试模式运行测试
3. 使用 `-X` 参数获取详细输出：`mvn test -X`

### Q4: Kafka 消息消费延迟导致测试失败？

**A**: 增加等待时间或使用 `CountDownLatch` 等待消费完成。

---

## 贡献指南

### 添加新测试

1. 遵循现有的测试结构和命名规范
2. 确保测试覆盖新的功能和边界情况
3. 更新相关文档
4. 运行所有测试确保没有破坏现有功能

### 更新文档

1. 保持文档与代码同步
2. 添加新的测试用例示例
3. 记录遇到的问题和解决方案
4. 更新测试覆盖率统计

---

## 参考资料

- [JUnit 5 官方文档](https://junit.org/junit5/docs/current/user-guide/)
- [Mockito 文档](https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html)
- [Testcontainers 文档](https://www.testcontainers.org/)
- [Spring Boot Testing](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.testing)
- [AssertJ 断言库](https://assertj.github.io/doc/)

---

## 维护者

如有问题或建议，请联系项目维护者或提交 Issue。

**最后更新时间**：2026-04-05

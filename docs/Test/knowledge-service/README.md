# Knowledge Service 测试文档

## 文档概览

本目录包含 Knowledge Service 的完整测试文档，涵盖测试策略、单元测试、集成测试、接口测试等内容。

## 文档列表

### 1. 测试策略与环境

[knowledge-service测试策略与环境.md](./knowledge-service测试策略与环境.md)

- 测试目标和范围
- 测试环境配置
- 测试框架和工具
- 测试执行方法

### 2. 单元测试与集成测试

[knowledge-service单元测试与集成测试.md](./knowledge-service单元测试与集成测试.md)

- 测试架构设计
- 单元测试示例（工具类、Service 层）
- 集成测试示例（数据库、MinIO、RabbitMQ、Controller）
- 异步流程测试
- 异常场景测试
- 性能测试

### 3. 测试用例示例

[knowledge-service测试用例示例.md](./knowledge-service测试用例示例.md)

- 知识库管理测试用例
- 文档上传测试用例
- 权限控制测试用例
- 边界条件测试用例

### 4. 接口测试与 Postman 测试

[knowledge-service接口测试与Postman测试.md](./knowledge-service接口测试与Postman测试.md)

- REST API 接口清单
- Postman 集合配置
- 接口测试示例
- 自动化测试脚本

### 5. 测试执行与报告

[knowledge-service测试执行与报告.md](./knowledge-service测试执行与报告.md)

- 测试执行步骤
- 测试结果分析
- 覆盖率报告
- 问题跟踪

### 6. 测试指南

[knowledge-service测试指南.md](./knowledge-service测试指南.md)

- 快速开始
- 常见问题排查
- 最佳实践
- 调试技巧

## 快速开始

### 运行所有测试

```bash
cd F:\MyProject\Java\AetherKB
mvn test -pl knowledge-service
```

### 生成测试报告

```bash
mvn test jacoco:report -pl knowledge-service
```

查看报告：

```
knowledge-service/target/site/jacoco/index.html
```

## 测试覆盖的功能模块

1. **知识库管理**
   - 创建知识库
   - 查询知识库列表
   - 查询知识库详情
   - 删除知识库

2. **文档管理**
   - 上传文档到 MinIO
   - 查询文档列表
   - 查询文档详情
   - 删除文档

3. **消息队列**
   - RabbitMQ 消息发送
   - 文档解析消费者
   - Kafka 向量化任务发送

4. **工具类**
   - 文件类型验证
   - 文本切片

5. **权限控制**
   - 用户身份验证
   - 知识库访问控制
   - 文档操作权限

## 技术栈

- JUnit 5
- Mockito
- Spring Boot Test
- Testcontainers
- MyBatis-Plus
- MinIO Client
- RabbitMQ Client
- Kafka Client

## 相关文档

- [CLAUDE.md](../../CLAUDE.md) - 项目文档规范
- [user-service 测试文档](../user-service/) - 参考实现
- [api-gateway 测试文档](../api-gateway/) - 参考实现
- [Common 模块测试文档](../common/) - 基础组件测试

## 维护说明

- 测试文档应与代码同步更新
- 新增功能需补充相应测试用例
- 定期审查和优化测试代码
- 保持测试覆盖率在目标水平以上

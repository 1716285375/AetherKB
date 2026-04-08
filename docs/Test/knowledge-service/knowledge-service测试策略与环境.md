# Knowledge Service 测试策略与环境

## 1. 测试目标

Knowledge Service 是 AetherKB 的核心服务，负责知识库管理、文档上传、解析和向量化。测试目标是确保：

- 知识库 CRUD 操作正确性
- 文档上传和 MinIO 集成功能
- RabbitMQ 消息发送和消费
- Kafka 向量化任务发送
- 文本解析和切片逻辑
- 权限控制和数据隔离
- 异常处理和错误恢复

## 2. 测试范围

### 2.1 单元测试范围

- Service 层业务逻辑
- 工具类（FileTypeUtils、ChunkUtils）
- DTO 验证
- VO 转换

### 2.2 集成测试范围

- Controller 层 API 接口
- MyBatis-Plus 数据库操作
- MinIO 文件存储
- RabbitMQ 消息队列
- Kafka 消息发送
- 完整业务流程

### 2.3 端到端测试范围

- 知识库创建到文档上传完整流程
- 文档解析异步处理流程
- 多用户权限隔离

## 3. 测试环境

### 3.1 开发环境

- JDK 21
- Maven 3.9+
- MySQL 8.4
- Redis 8.0
- MinIO
- RabbitMQ
- Kafka
- Nacos

### 3.2 测试框架

- JUnit 5
- Mockito
- Spring Boot Test
- Testcontainers
- Reactor Test（响应式测试）

### 3.3 测试依赖

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers</artifactId>
    <version>1.20.4</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>1.20.4</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>mysql</artifactId>
    <version>1.20.4</version>
    <scope>test</scope>
</dependency>
```

## 4. 测试策略

### 4.1 测试金字塔

```
        /\
       /E2E\      端到端测试（少量）
      /------\
     /Integration\  集成测试（适量）
    /--------------\
   /   Unit Tests    \  单元测试（大量）
  /--------------------\
```

### 4.2 测试覆盖率目标

- 行覆盖率：大于等于 80%
- 分支覆盖率：大于等于 70%
- 方法覆盖率：大于等于 85%

### 4.3 测试数据管理

- 使用 Testcontainers 提供隔离的测试环境
- 每个测试方法独立的数据准备和清理
- 使用 @Transactional 自动回滚测试数据

## 5. 测试执行

### 5.1 本地测试

```bash
# 运行所有测试
mvn test -pl knowledge-service

# 运行单元测试
mvn test -pl knowledge-service -Dtest="*Test"

# 运行集成测试
mvn test -pl knowledge-service -Dtest="*IntegrationTest"

# 生成测试报告
mvn test jacoco:report -pl knowledge-service
```

### 5.2 CI/CD 测试

在 GitHub Actions 中自动执行：

```yaml
- name: Run Tests
  run: mvn test -pl knowledge-service --batch-mode
```

## 6. 测试注意事项

### 6.1 Docker 环境

集成测试需要 Docker 环境运行 Testcontainers：

- 确保 Docker Desktop 已启动
- 确保有足够的磁盘空间
- 首次运行会下载镜像（MySQL、MinIO、RabbitMQ、Kafka）

### 6.2 测试隔离

- 每个测试类使用独立的容器实例
- 使用 @DynamicPropertySource 动态配置连接信息
- 测试完成后自动清理容器和数据

### 6.3 异步测试

- 文档解析是异步过程，需要等待消费者处理
- 使用 CountDownLatch 或 Awaitility 等待异步完成
- 设置合理的超时时间

## 7. 常见问题

### 7.1 测试失败排查

1. 检查 Docker 是否运行
2. 检查端口是否被占用
3. 查看测试日志定位具体错误
4. 检查测试数据是否正确准备

### 7.2 性能优化

- 复用 Testcontainers 容器（withReuse(true)）
- 并行执行测试（JUnit 5 并行特性）
- 减少不必要的数据库操作

## 8. 参考文档

- user-service 测试文档
- api-gateway 测试文档
- Common 模块测试文档
- Spring Boot Testing 官方文档
- Testcontainers 官方文档

# task-service 测试执行与报告

## 1. 测试环境准备

### 1.1 本地环境要求

- JDK 21 或更高版本
- Maven 3.8+
- Docker Desktop（用于 Testcontainers）
- 至少 8GB 可用内存

### 1.2 Docker 配置

确保 Docker Desktop 正在运行，并且有足够的资源分配：

- CPU：至少 2 核
- 内存：至少 4GB
- Swap：至少 1GB

### 1.3 依赖服务

Testcontainers 会自动启动以下容器：

- MySQL 8.0
- Kafka 7.5.0
- Elasticsearch 8.11.0

## 2. 测试执行步骤

### 2.1 编译项目

```bash
cd F:\MyProject\Java\AetherKB
mvn clean compile -pl task-service -am
```

### 2.2 运行单元测试

```bash
mvn test -pl task-service
```

### 2.3 运行所有测试（包括集成测试）

```bash
mvn verify -pl task-service
```

### 2.4 运行特定测试类

```bash
mvn test -Dtest=ElasticsearchServiceTest -pl task-service
```

### 2.5 运行特定测试方法

```bash
mvn test -Dtest=ElasticsearchServiceTest#testSaveWithGeneratedId -pl task-service
```

### 2.6 跳过测试编译

```bash
mvn clean install -DskipTests -pl task-service
```

## 3. 测试报告生成

### 3.1 生成 Surefire 报告

```bash
mvn surefire-report:report -pl task-service
```

报告位置：`task-service/target/site/surefire-report.html`

### 3.2 生成 JaCoCo 覆盖率报告

在 `task-service/pom.xml` 中添加 JaCoCo 插件：

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.11</version>
    <executions>
        <execution>
            <goals>
                <goal>prepare-agent</goal>
            </goals>
        </execution>
        <execution>
            <id>report</id>
            <phase>test</phase>
            <goals>
                <goal>report</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

执行命令：

```bash
mvn test jacoco:report -pl task-service
```

报告位置：`task-service/target/site/jacoco/index.html`

### 3.3 查看测试报告

打开浏览器访问生成的 HTML 报告：

- Surefire 报告：`file:///F:/MyProject/Java/AetherKB/task-service/target/site/surefire-report.html`
- JaCoCo 报告：`file:///F:/MyProject/Java/AetherKB/task-service/target/site/jacoco/index.html`

## 4. 测试结果解读

### 4.1 测试通过标准

- 所有单元测试通过
- 所有集成测试通过
- 代码覆盖率满足要求
- 无测试失败或错误

### 4.2 常见测试结果

#### 成功示例

```
[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

#### 失败示例

```
[ERROR] Tests run: 15, Failures: 2, Errors: 1, Skipped: 0
[INFO] BUILD FAILURE
```

### 4.3 失败原因分析

**Failures**：断言失败，业务逻辑不符合预期
**Errors**：运行时异常，如 NullPointerException
**Skipped**：被跳过的测试，通常因为条件不满足

## 5. 持续集成中的测试

### 5.1 GitHub Actions 配置

在 `.github/workflows/ci.yml` 中添加：

```yaml
name: CI

on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest
    
    services:
      docker:
        image: docker:dind
        options: --privileged
    
    steps:
      - uses: actions/checkout@v3
      
      - name: Set up JDK 21
        uses: actions/setup-java@v3
        with:
          java-version: '25'
          distribution: 'temurin'
      
      - name: Cache Maven packages
        uses: actions/cache@v3
        with:
          path: ~/.m2
          key: ${{ runner.os }}-m2-${{ hashFiles('**/pom.xml') }}
      
      - name: Run Tests
        run: mvn clean test -pl task-service
      
      - name: Upload Test Results
        if: always()
        uses: actions/upload-artifact@v3
        with:
          name: test-results
          path: task-service/target/surefire-reports
      
      - name: Upload Coverage Report
        uses: actions/upload-artifact@v3
        with:
          name: coverage-report
          path: task-service/target/site/jacoco
```

### 5.2 质量门禁

配置 SonarQube 或其他代码质量工具：

```yaml
- name: SonarQube Scan
  uses: sonarsource/sonarqube-scan-action@master
  env:
    SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
    SONAR_HOST_URL: ${{ secrets.SONAR_HOST_URL }}
```

## 6. 性能测试

### 6.1 基准测试

使用 JMH 进行性能基准测试：

```java
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
public class ElasticsearchBenchmark {
    
    @Benchmark
    public void testSaveDocument() {
        // 性能测试代码
    }
}
```

### 6.2 负载测试

使用 JMeter 或 Gatling 进行负载测试：

- 并发用户数：10、50、100
- 请求持续时间：5 分钟
- 监控指标：响应时间、吞吐量、错误率

## 7. 故障排查

### 7.1 测试失败排查步骤

1. **查看测试日志**
   ```bash
   cat task-service/target/surefire-reports/*.txt
   ```

2. **检查异常堆栈**
   - 定位具体的错误行
   - 分析根本原因

3. **重现问题**
   ```bash
   mvn test -Dtest=FailedTestClass -X
   ```

4. **调试测试**
   - 在 IDE 中设置断点
   - 以调试模式运行测试

### 7.2 常见问题及解决方案

#### 问题 1：Testcontainers 启动失败

**症状**：
```
Could not find a valid Docker environment
```

**解决方案**：
- 确保 Docker Desktop 正在运行
- 检查 Docker 权限
- Windows 用户检查 WSL 2 配置

#### 问题 2：Elasticsearch 连接超时

**症状**：
```
Connection timed out: connect
```

**解决方案**：
- 增加容器启动等待时间
- 检查防火墙设置
- 验证端口是否被占用

#### 问题 3：Kafka 消息未消费

**症状**：
```
Expected message to be consumed but it was not
```

**解决方案**：
- 增加等待时间
- 检查消费者配置
- 验证 Topic 是否正确创建

#### 问题 4：数据库连接失败

**症状**：
```
Communications link failure
```

**解决方案**：
- 检查 MySQL 容器状态
- 验证数据库名称和凭据
- 检查网络连接

## 8. 测试优化建议

### 8.1 加快测试执行

- 并行执行测试：`mvn test -Dparallel=methods`
- 使用测试分组：`@Tag("fast")`、`@Tag("slow")`
- 共享 Testcontainers 实例：使用静态 `@Container`

### 8.2 提高测试稳定性

- 避免测试之间的状态依赖
- 使用随机数据避免冲突
- 添加重试机制处理不稳定测试

### 8.3 减少资源消耗

- 按需启动容器
- 及时清理测试数据
- 限制容器资源使用

## 9. 测试维护

### 9.1 定期审查

- 每月审查测试覆盖率
- 删除过时或冗余的测试
- 更新测试用例以反映业务变化

### 9.2 测试文档更新

- 测试失败时更新文档
- 新增功能时补充测试用例
- 保持文档与代码同步

### 9.3 技术债务管理

- 记录已知的问题测试
- 制定改进计划
- 优先修复关键测试

## 10. 附录

### 10.1 Maven 测试相关命令速查

```bash
# 运行所有测试
mvn test

# 跳过测试
mvn install -DskipTests

# 运行特定测试类
mvn test -Dtest=ClassName

# 运行特定测试方法
mvn test -Dtest=ClassName#methodName

# 重新运行失败的测试
mvn test -Dtest=ClassName -DfailIfNoTests=false

# 生成测试报告
mvn surefire-report:report

# 生成覆盖率报告
mvn test jacoco:report
```

### 10.2 有用的注解

- `@Test`：标记测试方法
- `@BeforeEach`：每个测试前执行
- `@AfterEach`：每个测试后执行
- `@BeforeAll`：所有测试前执行一次
- `@AfterAll`：所有测试后执行一次
- `@Disabled`：禁用测试
- `@Tag`：标记测试分组
- `@RepeatedTest`：重复执行测试
- `@ParameterizedTest`：参数化测试

### 10.3 参考资源

- JUnit 5 用户指南：https://junit.org/junit5/docs/current/user-guide/
- Mockito 文档：https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html
- Testcontainers 文档：https://www.testcontainers.org/
- Spring Boot Testing：https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.testing

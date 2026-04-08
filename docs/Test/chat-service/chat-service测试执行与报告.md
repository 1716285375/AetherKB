# chat-service 测试执行与报告

## 1. 测试执行命令

### 1.1 运行所有测试

```bash
cd chat-service
mvn clean test
```

**说明**：
- `clean`：清理之前的编译结果
- `test`：编译并运行所有测试

### 1.2 运行单元测试

```bash
# 运行所有单元测试（排除集成测试）
mvn test -Dtest='*Test' -DfailIfNoTests=false

# 运行指定测试类
mvn test -Dtest=ChatServiceTest

# 运行指定测试方法
mvn test -Dtest=ChatServiceTest#testChatSuccess
```

### 1.3 运行集成测试

```bash
# 运行所有集成测试
mvn test -Dtest='*IntegrationTest'

# 运行指定集成测试类
mvn test -Dtest=ChatServiceIntegrationTest
```

**注意**：集成测试需要 Docker 环境，请确保 Docker Desktop 正在运行。

### 1.4 跳过测试

```bash
# 编译时跳过测试
mvn clean install -DskipTests

# 打包时跳过测试
mvn package -DskipTests
```

## 2. 测试覆盖率

### 2.1 生成覆盖率报告

```bash
# 使用 JaCoCo 生成覆盖率报告
mvn test jacoco:report
```

报告位置：`chat-service/target/site/jacoco/index.html`

在浏览器中打开该文件查看详细的覆盖率报告。

### 2.2 覆盖率目标

| 模块 | 行覆盖率 | 分支覆盖率 | 当前状态 |
|------|----------|------------|----------|
| EmbeddingService | >= 70% | >= 60% | 待实现 |
| RetrievalService | >= 80% | >= 70% | 待实现 |
| LlmService | >= 70% | >= 60% | 待实现 |
| ChatService | >= 75% | >= 65% | 待实现 |
| ChatController | >= 80% | >= 70% | 待实现 |
| **总体** | **>= 75%** | **>= 65%** | **待实现** |

### 2.3 配置 JaCoCo

在 `pom.xml` 中添加 JaCoCo 插件：

```xml
<build>
    <plugins>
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
                <execution>
                    <id>check</id>
                    <goals>
                        <goal>check</goal>
                    </goals>
                    <configuration>
                        <rules>
                            <rule>
                                <element>BUNDLE</element>
                                <limits>
                                    <limit>
                                        <counter>LINE</counter>
                                        <value>COVEREDRATIO</value>
                                        <minimum>0.75</minimum>
                                    </limit>
                                    <limit>
                                        <counter>BRANCH</counter>
                                        <value>COVEREDRATIO</value>
                                        <minimum>0.65</minimum>
                                    </limit>
                                </limits>
                            </rule>
                        </rules>
                    </configuration>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

这样当覆盖率不达标时，构建会失败。

## 3. 常见问题排查

### 3.1 Testcontainers 启动失败

**错误信息**：
```
Could not find a valid Docker environment
```

**检查点**：
1. Docker Desktop 是否正在运行
2. Docker 是否有足够资源（内存、磁盘）
3. 用户是否有 Docker 权限

**解决方案**：

```bash
# Windows：检查 Docker 状态
docker ps

# 重启 Docker Desktop
# 1. 右键任务栏 Docker 图标
# 2. 选择 "Restart"

# 验证 Docker 正常
docker run hello-world
```

### 3.2 Elasticsearch 容器启动超时

**错误信息**：
```
Container did not start within timeout period
```

**原因**：ES 启动较慢，默认超时时间不足

**解决方案**：

```java
@Container
static ElasticsearchContainer elasticsearch = 
    new ElasticsearchContainer(
        DockerImageName.parse("elasticsearch:8.11.0")
    )
    .withEnv("discovery.type", "single-node")
    .withEnv("xpack.security.enabled", "false")
    .withStartupTimeout(Duration.ofMinutes(3));  // 增加到 3 分钟
```

### 3.3 Redis 连接失败

**错误信息**：
```
Cannot get Jedis connection; nested exception is redis.clients.jedis.exceptions.JedisConnectionException
```

**检查点**：
1. Redis 容器是否正常启动
2. 端口映射是否正确
3. 防火墙是否阻止连接

**解决方案**：

```java
@DynamicPropertySource
static void configureRedis(DynamicPropertyRegistry registry) {
    registry.add("spring.redis.host", redis::getHost);
    registry.add("spring.redis.port", () -> redis.getMappedPort(6379));
    
    // 添加连接超时配置
    registry.add("spring.redis.timeout", () -> "10000ms");
}
```

### 3.4 MySQL 初始化脚本失败

**错误信息**：
```
Table 'xxx' doesn't exist
```

**检查点**：
1. schema.sql 文件是否在 classpath 下
2. SQL 语法是否正确
3. 表名是否与实体类一致

**解决方案**：

```java
@Container
static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
    .withDatabaseName("aetherkb_test")
    .withUsername("root")
    .withPassword("root123")
    .withInitScript("schema.sql");  // 确保文件在 src/test/resources/
```

或者手动执行初始化：

```java
@BeforeAll
static void initDatabase() throws SQLException {
    try (Connection conn = DriverManager.getConnection(
        mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword()
    )) {
        // 执行建表语句
        Statement stmt = conn.createStatement();
        stmt.execute(new String(Files.readAllBytes(
            Paths.get("src/test/resources/schema.sql")
        )));
    }
}
```

### 3.5 Mock 设置无效

**问题**：Mock 返回值与预期不符

**常见原因**：
1. 参数匹配器使用错误
2. Mock 对象未正确注入
3. 链式调用未完整 Mock

**解决方案**：

```java
// 错误示例：混合使用精确值和匹配器
when(service.method("exact", anyString())).thenReturn(result);

// 正确示例：全部使用匹配器或全部使用精确值
when(service.method(eq("exact"), anyString())).thenReturn(result);
when(service.method("exact", "value")).thenReturn(result);

// 链式调用完整 Mock
when(webClient.post()).thenReturn(uriSpec);
when(uriSpec.uri(anyString())).thenReturn(bodySpec);
when(bodySpec.contentType(any())).thenReturn(bodySpec);
when(bodySpec.bodyValue(any())).thenReturn(bodySpec);
when(bodySpec.retrieve()).thenReturn(responseSpec);
when(responseSpec.bodyToMono(String.class)).thenReturn(Mono.just("result"));
```

### 3.6 测试数据冲突

**问题**：多个测试同时运行时数据相互干扰

**解决方案**：

1. 使用 `@Transactional` 自动回滚：
```java
@SpringBootTest
@Transactional
class ChatServiceIntegrationTest {
    // 测试结束后自动回滚
}
```

2. 使用唯一标识：
```java
@Test
void testConcurrentChats() {
    Long uniqueKbId = System.currentTimeMillis();
    // 使用唯一 ID 避免冲突
}
```

3. 在每个测试前清理数据：
```java
@AfterEach
void tearDown() {
    elasticsearchTemplate.indexOps(VectorDocument.class).delete();
    redisTemplate.getConnectionFactory().getConnection().flushAll();
}
```

## 4. CI/CD 集成

### 4.1 GitHub Actions 配置

创建 `.github/workflows/test.yml`：

```yaml
name: Test

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main ]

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
          cache: maven
      
      - name: Run tests
        run: mvn clean test
        working-directory: chat-service
      
      - name: Upload coverage to Codecov
        uses: codecov/codecov-action@v3
        with:
          file: chat-service/target/site/jacoco/jacoco.xml
          flags: chat-service
```

### 4.2 本地调试 CI 问题

```bash
# 使用 act 工具在本地运行 GitHub Actions
brew install act

# 运行测试工作流
act -j test
```

## 5. 测试性能优化

### 5.1 并行执行测试

在 `pom.xml` 中配置 Surefire 插件：

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <version>3.2.5</version>
    <configuration>
        <parallel>classes</parallel>
        <threadCount>4</threadCount>
        <perCoreThreadCount>true</perCoreThreadCount>
    </configuration>
</plugin>
```

**注意**：确保测试之间完全独立，没有共享状态。

### 5.2 重用 Testcontainers

默认情况下，每个测试类都会启动新的容器。可以配置容器重用以加速测试：

创建 `src/test/resources/testcontainers.properties`：

```properties
# 启用容器重用
testcontainers.reuse.enable=true
```

在容器定义中启用重用：

```java
@Container
static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
    .withReuse(true);  // 容器在测试间重用
```

**警告**：容器重用可能导致测试间数据污染，务必在 `@AfterEach` 中清理数据。

### 5.3 减少 ES 索引操作

ES 索引创建和刷新较慢，可以优化：

```java
@BeforeAll
static void createIndex() {
    // 所有测试共享一个索引
    elasticsearchTemplate.indexOps(VectorDocument.class).create();
    elasticsearchTemplate.indexOps(VectorDocument.class).putMapping();
}

@BeforeEach
void setUp() {
    // 只插入数据，不重复创建索引
    insertTestDocuments();
}

@AfterAll
static void deleteIndex() {
    elasticsearchTemplate.indexOps(VectorDocument.class).delete();
}
```

## 6. 测试报告解读

### 6.1 Surefire 报告

位置：`chat-service/target/surefire-reports/`

文件类型：
- `*.txt`：文本格式报告
- `*.xml`：XML 格式报告（用于 CI 集成）

查看失败的测试：
```bash
cat target/surefire-reports/*.txt | grep "FAILURE"
```

### 6.2 JaCoCo 报告

打开 `target/site/jacoco/index.html`，可以看到：

1. **包级别覆盖率**：各个包的覆盖率统计
2. **类级别覆盖率**：各个类的覆盖率详情
3. **行覆盖率**：哪些行被执行，哪些未执行
4. **分支覆盖率**：if-else 等分支的覆盖情况

**颜色说明**：
- 绿色：已覆盖
- 红色：未覆盖
- 黄色：部分覆盖（分支）

### 6.3 提升覆盖率的技巧

1. **边界条件测试**：
```java
@Test
void testEmptyList() {
    assertThat(service.process(Collections.emptyList())).isEmpty();
}

@Test
void testNullInput() {
    assertThatThrownBy(() -> service.process(null))
        .isInstanceOf(IllegalArgumentException.class);
}
```

2. **异常路径测试**：
```java
@Test
void testServiceError() {
    when(dependency.call()).thenThrow(new RuntimeException("error"));
    
    assertThatCode(() -> service.handle())
        .doesNotThrowAnyException();  // 应该有降级逻辑
}
```

3. **私有方法测试**：通过公共方法间接测试
```java
@Test
void testPrivateMethodIndirectly() {
    // 调用公共方法，它会使用私有方法
    Result result = service.publicMethod(input);
    
    // 验证结果符合预期，间接验证私有方法
    assertThat(result).matches(expectedCondition);
}
```

## 7. 最佳实践总结

### 7.1 测试编写

- 遵循 AAA 模式（Arrange-Act-Assert）
- 每个测试只验证一个场景
- 使用描述性的测试名称
- 保持测试简洁（不超过 20 行）

### 7.2 测试维护

- 定期清理废弃的测试
- 重构测试代码消除重复
- 使用测试数据工厂简化数据准备
- 保持测试与生产代码同步更新

### 7.3 测试执行

- 提交前运行完整测试套件
- CI 中强制执行测试和覆盖率检查
- 定期分析测试执行时间，优化慢测试
- 使用测试分组（单元测试、集成测试）按需执行

## 8. 相关文档

- [测试策略与环境](chat-service测试策略与环境.md) - 测试框架和配置
- [单元测试与集成测试](chat-service单元测试与集成测试.md) - 测试设计原则
- [测试用例示例](chat-service测试用例示例.md) - 完整测试代码

# chat-service 测试策略与环境

## 1. 测试策略

chat-service 模块负责智能问答服务，包括向量检索、RAG 流程编排、流式响应和多轮对话管理。由于涉及多个外部依赖（Elasticsearch、Redis、MySQL、LLM 服务），需要采用分层的测试策略来确保代码质量。

### 1.1 测试层次

#### 单元测试

- **目标**：测试各个组件的独立功能
- **方法**：使用 Mock 隔离外部依赖
- **覆盖范围**：服务类、工具类、DTO 验证逻辑
- **执行速度**：快速（毫秒级）
- **示例**：RetrievalService 的 RRF 融合排序算法测试

#### 集成测试

- **目标**：测试组件之间的协作
- **方法**：使用 Testcontainers 模拟真实环境
- **覆盖范围**：数据库操作、ES 检索、Redis 缓存、完整业务流程
- **执行速度**：较慢（秒级）
- **示例**：完整 RAG 问答流程测试

#### 端到端测试

- **目标**：测试完整的 RAG 问答流程
- **方法**：从 HTTP 请求到响应的全链路测试
- **覆盖范围**：控制器、服务层、数据访问层
- **执行速度**：慢（数十秒级）
- **示例**：多轮对话上下文保持测试

### 1.2 测试金字塔

```
        /\
       /  \  E2E Tests (5%)
      /----\
     /      \  Integration Tests (20%)
    /--------\
   /          \  Unit Tests (75%)
  /------------\
```

- **单元测试占 75%**：快速反馈，易于维护
- **集成测试占 20%**：验证组件协作
- **端到端测试占 5%**：验证完整流程

### 1.3 测试原则

1. **FIRST 原则**
   - Fast（快速）：测试应该快速执行
   - Independent（独立）：测试之间互不依赖
   - Repeatable（可重复）：在任何环境中都能得到相同结果
   - Self-validating（自验证）：测试结果应该是明确的通过或失败
   - Timely（及时）：在编写生产代码之前或同时编写测试

2. **AAA 模式**
   - Arrange（准备）：设置测试数据和 Mock 对象
   - Act（执行）：调用被测试的方法
   - Assert（断言）：验证结果是否符合预期

## 2. 测试框架选型

### 2.1 核心框架

| 框架 | 版本 | 用途 | 说明 |
|------|------|------|------|
| JUnit 5 | 5.10+ | 单元测试框架 | Spring Boot 4 默认集成 |
| Mockito | 5.10+ | Mock 框架 | 模拟外部依赖 |
| AssertJ | 3.25+ | 断言库 | 提供流畅的断言 API |
| Spring Boot Test | 4.0.5 | 集成测试 | 提供 @SpringBootTest 等注解 |

### 2.2 Testcontainers

Testcontainers 是一个 Java 库，支持 JUnit 测试，提供轻量级的、一次性的容器实例。

| 容器 | 版本 | 用途 | 说明 |
|------|------|------|------|
| MySQL Container | 8.0 | 数据库测试 | 替代本地 MySQL |
| Redis Container | 7-alpine | 缓存测试 | 替代本地 Redis |
| Elasticsearch Container | 8.11.0 | 向量检索测试 | 替代本地 ES |

**优势**：
- 与生产环境一致
- 无需手动安装和配置
- 测试结束后自动清理
- 支持并行执行

### 2.3 响应式测试

对于流式响应测试，使用 Reactor Test：

```xml
<dependency>
    <groupId>io.projectreactor</groupId>
    <artifactId>reactor-test</artifactId>
    <scope>test</scope>
</dependency>
```

**核心工具**：
- `StepVerifier`：验证 Flux/Mono 序列
- `VirtualTimeScheduler`：虚拟时间调度器

## 3. 测试环境配置

### 3.1 项目结构

```
chat-service/
├── src/
│   ├── main/
│   │   └── java/
│   └── test/
│       ├── java/com/aetherkb/chatservice/
│       │   ├── service/
│       │   │   ├── EmbeddingServiceTest.java
│       │   │   ├── RetrievalServiceTest.java
│       │   │   ├── LlmServiceTest.java
│       │   │   └── ChatServiceTest.java
│       │   ├── controller/
│       │   │   └── ChatControllerTest.java
│       │   └── ChatServiceIntegrationTest.java
│       └── resources/
│           └── application-test.yml
```

### 3.2 测试配置文件

创建 `src/test/resources/application-test.yml`：

```yaml
spring:
  # 数据源配置（由 Testcontainers 动态注入）
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
  
  # Redis 配置（由 Testcontainers 动态注入）
  redis:
    timeout: 5000ms
  
  # Elasticsearch 配置（由 Testcontainers 动态注入）
  elasticsearch:
    uris: http://localhost:9200

# LLM 服务配置（Mock）
llm:
  url: http://localhost:8000
  max-tokens: 2048
  temperature: 0.7
  timeout: 60000

# Embedding 服务配置（Mock）
embedding:
  service:
    url: http://localhost:8001
    dimension: 768

# 检索配置
retrieval:
  top-k: 10
  score-threshold: 0.7
  fusion:
    k: 60

# 日志配置
logging:
  level:
    com.aetherkb.chatservice: DEBUG
    org.springframework.test: INFO
```

### 3.3 Maven 依赖

在 `pom.xml` 中添加测试依赖：

```xml
<dependencies>
    <!-- JUnit 5 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- Testcontainers -->
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>mysql</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>elasticsearch</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- Reactor Test（用于流式响应测试） -->
    <dependency>
        <groupId>io.projectreactor</groupId>
        <artifactId>reactor-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

## 4. 测试数据管理

### 4.1 测试数据准备策略

1. **@BeforeEach 准备**：每个测试方法执行前准备数据
2. **@BeforeAll 准备**：所有测试方法执行前准备一次
3. **SQL 脚本**：使用 schema.sql 和 data.sql
4. **程序化生成**：通过代码动态生成测试数据

### 4.2 ES 测试数据

```java
@BeforeEach
void setUp() {
    // 创建索引
    elasticsearchTemplate.indexOps(VectorDocument.class).create();
    elasticsearchTemplate.indexOps(VectorDocument.class).putMapping();
    
    // 插入测试文档
    insertTestDocuments();
    
    // 刷新索引使数据立即可搜索
    elasticsearchTemplate.indexOps(VectorDocument.class).refresh();
}

private void insertTestDocuments() {
    List<VectorDocument> documents = Arrays.asList(
        createDocument(1L, "Spring Boot 是一个简化 Spring 开发的框架"),
        createDocument(2L, "MyBatis Plus 是 MyBatis 的增强工具"),
        createDocument(3L, "Redis 是一个高性能的键值存储系统")
    );
    
    elasticsearchTemplate.save(documents);
}
```

### 4.3 MySQL 测试数据

使用 `@Sql` 注解加载 SQL 脚本：

```java
@Test
@Sql(scripts = "/test-data/conversations.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
void testConversationHistory() {
    // 测试逻辑
}
```

或使用 Testcontainers 初始化脚本：

```java
@Container
static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
    .withDatabaseName("aetherkb_test")
    .withUsername("root")
    .withPassword("root123")
    .withInitScript("schema.sql");  // 自动执行初始化脚本
```

### 4.4 测试数据清理

```java
@AfterEach
void tearDown() {
    // 清理 ES 索引
    elasticsearchTemplate.indexOps(VectorDocument.class).delete();
    
    // 清理 Redis
    redisTemplate.getConnectionFactory().getConnection().flushAll();
    
    // MySQL 数据由 @Transactional 自动回滚
}
```

## 5. Mock 策略

### 5.1 Mock 原则

1. **只 Mock 外部依赖**：WebClient、Mapper、第三方服务
2. **不要 Mock 被测试类**：应该测试真实逻辑
3. **Mock 行为而非状态**：关注方法调用和返回值
4. **保持 Mock 简单**：避免过度复杂的 Mock 设置

### 5.2 Mock 示例

```java
@ExtendWith(MockitoExtension.class)
class ChatServiceTest {
    
    @Mock
    private RetrievalService retrievalService;  // Mock 外部服务
    
    @Mock
    private LlmService llmService;              // Mock 外部服务
    
    @Mock
    private ConversationMapper conversationMapper;  // Mock Mapper
    
    @InjectMocks
    private ChatService chatService;            // 被测试的真实对象
    
    @Test
    void testChatSuccess() {
        // 设置 Mock 行为
        when(retrievalService.retrieve(anyString(), anyLong()))
            .thenReturn(Arrays.asList(createResult(1L)));
        when(llmService.chat(anyString()))
            .thenReturn("AI 回答");
        
        // 执行测试
        ChatResponse response = chatService.chat(request, userId);
        
        // 验证结果
        assertNotNull(response);
        
        // 验证 Mock 被调用
        verify(retrievalService).retrieve(anyString(), anyLong());
        verify(llmService).chat(anyString());
    }
}
```

### 5.3 部分 Mock

对于需要测试部分真实逻辑的场景，使用 `@Spy`：

```java
@Spy
private ChatService chatService;  // 部分方法使用真实实现

@Test
void testBuildPrompt() {
    // buildPrompt 是私有方法，通过公共方法间接测试
    doReturn("mocked answer").when(chatService).callLlm(anyString());
    
    ChatResponse response = chatService.chat(request, userId);
    
    // 验证其他逻辑，但 callLlm 使用 Mock
}
```

## 6. 测试命名规范

### 6.1 测试类命名

- 单元测试：`[ClassName]Test`
  - 例如：`RetrievalServiceTest`、`ChatControllerTest`
- 集成测试：`[ClassName]IntegrationTest`
  - 例如：`ChatServiceIntegrationTest`

### 6.2 测试方法命名

格式：`test[MethodName][Scenario][ExpectedResult]`

示例：
- `testChatSuccess` - 测试聊天成功场景
- `testChatWithEmptyRetrievalResults` - 测试检索结果为空的场景
- `testGetEmbeddingWithNullTextShouldThrowException` - 测试空文本抛出异常
- `testFusionRankingShouldPrioritizeMultiSourceResults` - 测试融合排序优先多源结果

### 6.3 测试分组

使用 `@DisplayName` 提供可读的测试描述：

```java
@Test
@DisplayName("RAG 问答 - 正常流程应返回答案和引用")
void testChatSuccess() {
    // 测试代码
}

@Test
@DisplayName("RAG 问答 - 检索为空时应返回友好提示")
void testChatWithNoRetrievalResults() {
    // 测试代码
}
```

## 7. 测试执行策略

### 7.1 本地开发

```bash
# 运行所有测试
mvn test

# 运行单个测试类
mvn test -Dtest=ChatServiceTest

# 运行单个测试方法
mvn test -Dtest=ChatServiceTest#testChatSuccess
```

### 7.2 CI/CD 流水线

```yaml
# .github/workflows/test.yml
name: Test
on: [push, pull_request]
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - name: Set up JDK
        uses: actions/setup-java@v3
        with:
          java-version: '25'
      - name: Run tests
        run: mvn test
      - name: Upload coverage
        uses: codecov/codecov-action@v3
```

### 7.3 并行执行

在 `pom.xml` 中配置 Surefire 插件：

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <parallel>classes</parallel>
        <threadCount>4</threadCount>
    </configuration>
</plugin>
```

## 8. 相关文档

- [单元测试与集成测试](chat-service单元测试与集成测试.md) - 详细测试设计
- [测试用例示例](chat-service测试用例示例.md) - 完整测试代码
- [测试执行与报告](chat-service测试执行与报告.md) - 测试运行和覆盖率

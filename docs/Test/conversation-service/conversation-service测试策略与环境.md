# conversation-service 测试策略与环境

## 1. 测试层次

### 1.1 测试金字塔

conversation-service 采用经典的测试金字塔结构：

```
        /\
       /  \      E2E Tests (端到端测试) - 少量
      /----\
     /      \    Integration Tests (集成测试) - 适量
    /--------\
   /          \  Unit Tests (单元测试) - 大量
  /------------\
```

### 1.2 各层测试说明

| 测试层次 | 测试范围 | 执行速度 | 维护成本 | 数量占比 |
|---------|---------|---------|---------|---------|
| 单元测试 | 单个类/方法 | 快（毫秒级） | 低 | 60-70% |
| 集成测试 | 多个组件协作 | 中（秒级） | 中 | 20-30% |
| 端到端测试 | 完整业务流程 | 慢（分钟级） | 高 | 5-10% |

## 2. 测试框架选型

### 2.1 核心框架

**JUnit 5 (Jupiter)**
- 现代测试框架
- 支持参数化测试
- 丰富的断言方法
- 良好的 IDE 支持

**Mockito 5.x**
- Mock 对象创建
- 行为验证
- 参数捕获
- 适配 JDK 25

**AssertJ**
- 流畅的断言 API
- 丰富的断言方法
- 更好的错误信息

### 2.2 Spring Boot 测试支持

**Spring Boot Test**
- @SpringBootTest - 完整上下文加载
- @WebMvcTest - Controller 层测试
- @DataJpaTest - Repository 层测试
- @TestConfiguration - 测试配置

**Testcontainers**
- MySQL 8.0 容器
- Redis 7.0 容器（使用 GenericContainer）
- 自动管理容器生命周期

## 3. 测试环境配置

### 3.1 本地开发环境

**必需软件：**
- JDK 25+
- Maven 3.9+
- Docker Desktop 20.10+

**推荐配置：**
- IDE: IntelliJ IDEA 2024.3+
- 数据库工具: MySQL Workbench / DataGrip
- API 测试: Postman / Apifox

### 3.2 CI/CD 环境

**GitHub Actions 配置示例：**

```yaml
name: Conversation Service Tests

on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest
    
    services:
      docker:
        image: docker:dind
        
    steps:
      - uses: actions/checkout@v4
      
      - name: Set up JDK 25
        uses: actions/setup-java@v4
        with:
          java-version: '25'
          distribution: 'temurin'
          
      - name: Run tests
        run: mvn clean test
        working-directory: conversation-service
        
      - name: Upload coverage
        uses: codecov/codecov-action@v3
        with:
          files: conversation-service/target/site/jacoco/jacoco.xml
```

### 3.3 Testcontainers 配置

**基础测试类：**

```java
package com.aetherkb.conversationservice;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {
    
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("test_aetherkb")
            .withUsername("test")
            .withPassword("test");
    
    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7.0")
            .withExposedPorts(6379);
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }
}
```

## 4. 测试数据管理

### 4.1 测试数据策略

**单元测试：**
- 使用 Mockito 模拟数据
- 不依赖真实数据库
- 快速执行

**集成测试：**
- 使用 Testcontainers 提供真实环境
- 每个测试方法独立事务
- 自动回滚避免数据污染

### 4.2 测试数据准备

**SQL 脚本方式：**

```sql
-- src/test/resources/schema.sql
CREATE TABLE conversation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(255),
    status TINYINT DEFAULT 1
);

CREATE TABLE message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    conversation_id BIGINT NOT NULL,
    role VARCHAR(20),
    content LONGTEXT,
    sequence_no INT
);
```

**Java 代码方式：**

```java
@BeforeEach
void setUp() {
    // 准备测试数据
    conversation = new Conversation();
    conversation.setUserId(1L);
    conversation.setTitle("测试会话");
    conversationMapper.insert(conversation);
}
```

## 5. Mock 策略

### 5.1 何时使用 Mock

**应该 Mock：**
- 外部服务调用（LLM API、向量数据库）
- 第三方 SDK
- 复杂的依赖对象
- 耗时操作

**不应该 Mock：**
- 简单的 POJO/DTO
- JPA Repository（使用集成测试）
- 工具类方法
- 被测试的类本身

### 5.2 Mock 最佳实践

**基本 Mock：**

```java
@ExtendWith(MockitoExtension.class)
class ConversationServiceTest {
    
    @Mock
    private ConversationMapper conversationMapper;
    
    @InjectMocks
    private ConversationServiceImpl conversationService;
    
    @Test
    void testCreateConversation() {
        // Given
        when(conversationMapper.insert(any())).thenReturn(1);
        
        // When
        Long id = conversationService.createConversation(1L, request);
        
        // Then
        assertNotNull(id);
        verify(conversationMapper).insert(any());
    }
}
```

**参数捕获：**

```java
ArgumentCaptor<Conversation> captor = ArgumentCaptor.forClass(Conversation.class);
verify(conversationMapper).insert(captor.capture());
Conversation saved = captor.getValue();
assertEquals("测试会话", saved.getTitle());
```

## 6. 测试隔离

### 6.1 事务隔离

```java
@SpringBootTest
@Transactional  // 每个测试方法结束后自动回滚
class ConversationServiceIntegrationTest {
    
    @Test
    void testCreateConversation() {
        // 测试数据会在方法结束后回滚
    }
}
```

### 6.2 测试方法独立

```java
// 正确：每个测试方法独立
@Test
void testCreate() { /* ... */ }

@Test
void testDelete() { /* ... */ }

// 错误：测试方法之间有依赖
@Test
void testStep1() { /* ... */ }

@Test
void testStep2() { // 依赖 testStep1 的数据
    /* ... */
}
```

## 7. 异步测试

### 7.1 Reactor 测试

如果未来引入响应式编程：

```java
@Test
void testAsyncOperation() {
    Mono<Result> result = service.asyncMethod();
    
    StepVerifier.create(result)
        .expectNextMatches(r -> r.isSuccess())
        .verifyComplete();
}
```

## 8. 性能测试

### 8.1 简单性能测试

```java
@Test
void testPerformance() {
    long start = System.currentTimeMillis();
    
    // 执行操作
    for (int i = 0; i < 1000; i++) {
        service.doSomething();
    }
    
    long duration = System.currentTimeMillis() - start;
    assertTrue(duration < 5000, "应该在 5 秒内完成");
}
```

## 9. 测试命名规范

### 9.1 测试类命名

```
{ClassName}Test           // 单元测试
{ClassName}IntegrationTest // 集成测试
```

### 9.2 测试方法命名

```
test{MethodName}_{Scenario}_{ExpectedResult}
```

**示例：**

```java
@Test
@DisplayName("创建会话 - 成功")
void testCreateConversation_Success() { }

@Test
@DisplayName("创建会话 - 参数为空")
void testCreateConversation_NullParameter() { }

@Test
@DisplayName("删除会话 - 无权访问")
void testDeleteConversation_Forbidden() { }
```

## 10. 覆盖率要求

### 10.1 覆盖率目标

| 指标 | 最低要求 | 理想目标 |
|------|---------|---------|
| 行覆盖率 | 75% | 85% |
| 分支覆盖率 | 65% | 75% |
| 方法覆盖率 | 80% | 90% |
| 类覆盖率 | 90% | 100% |

### 10.2 JaCoCo 配置

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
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
</plugin>
```

## 11. 持续集成

### 11.1 测试执行流程

```mermaid
graph LR
    A[代码提交] --> B[编译]
    B --> C[单元测试]
    C --> D[集成测试]
    D --> E[覆盖率检查]
    E --> F{通过?}
    F -->|是| G[合并代码]
    F -->|否| H[修复问题]
```

### 11.2 质量门禁

- 所有测试必须通过
- 代码覆盖率 >= 75%
- 无严重代码异味
- 无安全漏洞

## 12. 相关文档

- [单元测试与集成测试](conversation-service单元测试与集成测试.md)
- [测试用例示例](conversation-service测试用例示例.md)
- [测试执行与报告](conversation-service测试执行与报告.md)

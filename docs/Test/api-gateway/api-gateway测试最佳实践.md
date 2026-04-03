# api-gateway 测试最佳实践

## 1. 测试策略

### 1.1 测试金字塔

遵循测试金字塔原则，合理分配不同类型测试的比例：

```
        /\
       /  \
      / E2E \       10%
     /--------\
    / 集成测试 \     30%
   /------------\
  /   单元测试    \   60%
 /----------------\
```

- **单元测试**：60% - 测试单个组件和函数
- **集成测试**：30% - 测试组件之间的交互
- **端到端测试**：10% - 测试完整的业务流程

### 1.2 测试分层

#### 1.2.1 单元测试层
- 测试目标：单个类、方法、函数
- 测试范围：不依赖外部服务
- 测试工具：JUnit 5、Mockito、AssertJ
- 执行频率：每次代码提交

#### 1.2.2 集成测试层
- 测试目标：多个组件的交互
- 测试范围：依赖外部服务（使用测试容器）
- 测试工具：Spring Boot Test、TestContainers、RestAssured
- 执行频率：每次代码合并

#### 1.2.3 端到端测试层
- 测试目标：完整的业务流程
- 测试范围：从用户请求到响应的完整流程
- 测试工具：Postman、Newman、Selenium
- 执行频率：每次发布前

## 2. 测试设计原则

### 2.1 FIRST 原则

- **F**ast（快速）：测试应该快速执行
- **I**ndependent（独立）：测试之间应该相互独立
- **R**epeatable（可重复）：测试应该可以重复执行
- **S**elf-Validating（自验证）：测试应该有明确的通过/失败标准
- **T**imely（及时）：测试应该及时编写

### 2.2 AAA 模式

每个测试用例应该遵循 AAA 模式：

```java
@Test
void testValidateToken_ValidToken() {
    // Arrange（准备）：准备测试数据和环境
    String validToken = jwtUtil.generateToken(1L, "testuser", "USER");
    
    // Act（执行）：执行被测试的方法
    boolean isValid = jwtUtil.validateToken(validToken);
    
    // Assert（断言）：验证结果是否符合预期
    assertTrue(isValid);
}
```

### 2.3 测试命名规范

- **测试类名**：`{被测试类名}Test`
- **测试方法名**：`test{测试场景}_{预期结果}`
- **测试方法名示例**：
  - `testValidateToken_ValidToken_ReturnsTrue`
  - `testValidateToken_InvalidToken_ReturnsFalse`
  - `testFilter_WhiteListPath_AllowsAccess`

## 3. 单元测试最佳实践

### 3.1 使用 Mock 对象

```java
@Test
void testFilter_ValidToken_AllowsAccess() {
    // 使用 Mock 对象模拟依赖
    when(jwtUtil.validateToken(anyString())).thenReturn(true);
    when(jwtUtil.getUserIdFromToken(anyString())).thenReturn(1L);
    when(redisTemplate.hasKey(anyString())).thenReturn(Mono.just(false));
    
    // 执行测试
    authFilter.filter(exchange, chain).block();
    
    // 验证 Mock 对象的调用
    verify(jwtUtil, times(1)).validateToken(anyString());
    verify(jwtUtil, times(1)).getUserIdFromToken(anyString());
}
```

### 3.2 测试边界条件

```java
@Test
void testValidateToken_EmptyToken_ReturnsFalse() {
    // 测试空字符串
    assertFalse(jwtUtil.validateToken(""));
    
    // 测试 null
    assertFalse(jwtUtil.validateToken(null));
    
    // 测试无效格式
    assertFalse(jwtUtil.validateToken("invalid-token"));
}
```

### 3.3 测试异常情况

```java
@Test
void testGetUserIdFromToken_InvalidToken_ThrowsException() {
    // 测试无效令牌是否抛出异常
    assertThrows(Exception.class, () -> {
        jwtUtil.getUserIdFromToken("invalid-token");
    });
}
```

### 3.4 使用参数化测试

```java
@ParameterizedTest
@ValueSource(strings = {"valid-token-1", "valid-token-2", "valid-token-3"})
void testValidateToken_ValidTokens(String token) {
    // 使用参数化测试测试多个有效令牌
    when(jwtUtil.validateToken(anyString())).thenReturn(true);
    assertTrue(jwtUtil.validateToken(token));
}
```

## 4. 集成测试最佳实践

### 4.1 使用 TestContainers

```java
@Testcontainers
class GatewayIntegrationTest {
    
    @Container
    private static final GenericContainer<?> redisContainer = new GenericContainer<>(
            DockerImageName.parse("redis:7.0-alpine"))
            .withExposedPorts(6379);
    
    @Test
    void testRedisConnection() {
        // 使用 TestContainers 启动真实的 Redis 容器
        assertTrue(redisContainer.isRunning());
    }
}
```

### 4.2 使用测试配置

```yaml
# application-test.yml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
      config:
        server-addr: localhost:8848
        file-extension: yaml
  redis:
    host: localhost
    port: 6379
    database: 1

jwt:
  secret: test-secret-key-for-testing-only

logging:
  level:
    com.aetherkb.apigateway: DEBUG
```

### 4.3 使用 @SpringBootTest

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayIntegrationTest {
    
    @LocalServerPort
    private int port;
    
    @Test
    void testGatewayEndpoint() {
        // 使用 @SpringBootTest 启动完整的 Spring 上下文
        RestAssured.baseURI = "http://localhost:" + port;
        
        given()
            .contentType(ContentType.JSON)
            .body("{\"username\": \"testuser\", \"password\": \"password123\"}")
        .when()
            .post("/api/user/login")
        .then()
            .statusCode(200);
    }
}
```

### 4.4 测试数据库操作

```java
@DataJpaTest
class UserRepositoryTest {
    
    @Autowired
    private UserRepository userRepository;
    
    @Test
    void testFindById() {
        // 使用 @DataJpaTest 测试数据库操作
        User user = new User();
        user.setUsername("testuser");
        user.setPassword("password123");
        user.setEmail("test@example.com");
        
        userRepository.save(user);
        
        User foundUser = userRepository.findById(user.getId()).orElse(null);
        assertNotNull(foundUser);
        assertEquals("testuser", foundUser.getUsername());
    }
}
```

## 5. 接口测试最佳实践

### 5.1 使用 Postman 集合

- 将相关的接口测试组织到同一个集合中
- 使用环境变量管理不同环境的配置
- 使用预请求脚本和测试脚本自动化测试

### 5.2 使用环境变量

```javascript
// 在 Pre-request Script 中设置环境变量
pm.environment.set("timestamp", Date.now());

// 在 Tests 中验证环境变量
pm.test("Timestamp is set", function () {
    pm.expect(pm.environment.get("timestamp")).to.exist;
});
```

### 5.3 使用断言验证响应

```javascript
// 验证状态码
pm.test("Status code is 200", function () {
    pm.response.to.have.status(200);
});

// 验证响应体
pm.test("Response has correct structure", function () {
    var jsonData = pm.response.json();
    pm.expect(jsonData.code).to.eql(200);
    pm.expect(jsonData.data).to.have.property("token");
});

// 验证响应时间
pm.test("Response time is less than 200ms", function () {
    pm.expect(pm.response.responseTime).to.be.below(200);
});
```

### 5.4 使用 Newman 自动化测试

```bash
# 使用 Newman 执行 Postman 集合
newman run api-gateway-tests.json -e environment.json -r htmlextra

# 集成到 CI/CD 流程
- name: Run API tests
  run: newman run api-gateway-tests.json -r htmlextra
```

## 6. 性能测试最佳实践

### 6.1 使用 JMeter 进行性能测试

- 创建测试计划
- 配置线程组
- 配置 HTTP 请求
- 添加监听器
- 执行测试
- 分析结果

### 6.2 设置合理的性能目标

| 接口 | 平均响应时间 | 最大响应时间 | 吞吐量 | 错误率 |
|------|------------|------------|--------|--------|
| 登录接口 | < 50ms | < 200ms | > 100 req/s | < 1% |
| 获取用户信息 | < 30ms | < 150ms | > 200 req/s | < 1% |
| 注册接口 | < 100ms | < 300ms | > 50 req/s | < 1% |

### 6.3 使用基准测试

```java
@State(Scope.Benchmark)
public class JwtUtilBenchmark {
    
    private JwtUtil jwtUtil;
    private String token;
    
    @Setup
    public void setup() {
        jwtUtil = new JwtUtil();
        token = jwtUtil.generateToken(1L, "testuser", "USER");
    }
    
    @Benchmark
    public void benchmarkValidateToken() {
        jwtUtil.validateToken(token);
    }
}
```

## 7. 测试覆盖率

### 7.1 覆盖率目标

| 类型 | 覆盖率目标 |
|------|-----------|
| 行覆盖率 | > 85% |
| 分支覆盖率 | > 80% |
| 方法覆盖率 | > 90% |
| 类覆盖率 | 100% |

### 7.2 使用 Jacoco 生成覆盖率报告

```bash
# 生成 Jacoco 覆盖率报告
mvn clean test jacoco:report

# 查看报告
# 报告路径：api-gateway/target/site/jacoco/index.html
```

### 7.3 集成到 CI/CD

```yaml
# .github/workflows/test.yml
- name: Run tests with coverage
  run: mvn clean test jacoco:report

- name: Upload coverage to Codecov
  uses: codecov/codecov-action@v2
  with:
    files: ./api-gateway/target/site/jacoco/jacoco.xml
```

## 8. 持续集成

### 8.1 CI/CD 流程

1. 代码提交
2. 触发 CI 流程
3. 执行单元测试
4. 执行集成测试
5. 生成测试报告
6. 检查测试覆盖率
7. 部署到测试环境
8. 执行接口测试
9. 执行性能测试
10. 生成测试报告

### 8.2 GitHub Actions 配置

```yaml
name: API Gateway CI/CD

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main, develop ]

jobs:
  test:
    runs-on: ubuntu-latest
    
    steps:
    - uses: actions/checkout@v2
    
    - name: Set up JDK 25
      uses: actions/setup-java@v2
      with:
        java-version: '25'
        distribution: 'temurin'
    
    - name: Cache Maven packages
      uses: actions/cache@v2
      with:
        path: ~/.m2
        key: ${{ runner.os }}-m2-${{ hashFiles('**/pom.xml') }}
        restore-keys: ${{ runner.os }}-m2
    
    - name: Start services
      run: docker-compose up -d
    
    - name: Wait for services
      run: sleep 30
    
    - name: Run unit tests
      run: mvn clean test
    
    - name: Run integration tests
      run: mvn verify
    
    - name: Generate coverage report
      run: mvn jacoco:report
    
    - name: Upload coverage to Codecov
      uses: codecov/codecov-action@v2
      with:
        files: ./api-gateway/target/site/jacoco/jacoco.xml
    
    - name: Upload test results
      uses: actions/upload-artifact@v2
      with:
        name: test-results
        path: api-gateway/target/surefire-reports/
```

## 9. 测试数据管理

### 9.1 使用测试数据文件

```json
// test-data.json
{
  "users": [
    {
      "username": "testuser1",
      "password": "password123",
      "email": "test1@example.com"
    },
    {
      "username": "testuser2",
      "password": "password456",
      "email": "test2@example.com"
    }
  ]
}
```

### 9.2 使用数据库初始化脚本

```sql
-- test-data.sql
INSERT INTO user (username, password, email, status) VALUES
('testuser1', 'password123', 'test1@example.com', 1),
('testuser2', 'password456', 'test2@example.com', 1);
```

### 9.3 清理测试数据

```java
@AfterEach
void tearDown() {
    // 清理测试数据
    userRepository.deleteAll();
    redisTemplate.getConnectionFactory().getConnection().flushDb();
}
```

## 10. 测试文档

### 10.1 测试用例文档

- 记录所有测试用例
- 包含测试步骤、预期结果、实际结果
- 定期更新测试用例

### 10.2 测试报告文档

- 记录测试结果
- 包含测试覆盖率、性能指标
- 分析测试结果，提出改进建议

### 10.3 测试知识库

- 记录测试经验
- 分享测试技巧
- 建立测试最佳实践库

## 11. 测试团队协作

### 11.1 代码审查

- 审查测试代码
- 确保测试质量
- 分享测试经验

### 11.2 测试评审

- 定期评审测试用例
- 优化测试策略
- 提高测试效率

### 11.3 测试培训

- 定期培训测试团队
- 分享测试工具使用技巧
- 提高测试技能

## 12. 常见问题与解决方案

### 12.1 测试执行慢

**问题**：测试执行时间过长

**解决方案**：
- 使用并行测试
- 优化测试代码
- 减少外部依赖
- 使用 Mock 对象

### 12.2 测试不稳定

**问题**：测试时好时坏

**解决方案**：
- 确保测试之间相互独立
- 使用固定的测试数据
- 避免依赖外部服务
- 增加重试机制

### 12.3 测试覆盖率低

**问题**：测试覆盖率不达标

**解决方案**：
- 分析覆盖率报告
- 补充缺失的测试用例
- 优化测试策略
- 提高测试质量

### 12.4 测试维护困难

**问题**：测试用例难以维护

**解决方案**：
- 使用 Page Object 模式
- 提取公共测试方法
- 使用测试数据驱动
- 定期重构测试代码

## 13. 总结

本文档提供了 api-gateway 模块的测试最佳实践，包括测试策略、测试设计原则、单元测试、集成测试、接口测试、性能测试、测试覆盖率、持续集成、测试数据管理、测试文档、测试团队协作和常见问题与解决方案等内容。通过遵循这些最佳实践，可以提高测试质量、测试效率和测试覆盖率，确保 api-gateway 模块的质量和稳定性。
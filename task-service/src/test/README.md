# task-service 测试代码

## 测试文件列表

### 单元测试

1. **ElasticsearchServiceImplTest.java**
   - 测试 ElasticsearchService 的所有方法
   - 使用 Mockito Mock ElasticsearchOperations
   - 覆盖保存、批量保存、删除等操作

2. **TaskServiceImplTest.java**
   - 测试 TaskService 的所有方法
   - 使用 Mockito Mock AsyncTaskMapper
   - 覆盖任务查询、重试、完成、失败等操作

3. **TaskControllerTest.java**
   - 测试 TaskController 的 REST API
   - 使用 @WebMvcTest 和 MockMvc
   - 覆盖分页查询、详情查询、重试等接口

### 集成测试

4. **TaskServiceIntegrationTest.java**
   - 测试 TaskService 与数据库的真实交互
   - 使用 @SpringBootTest 加载完整 Spring 上下文
   - 需要配置测试数据库（H2 或 MySQL）

### 配置文件

5. **application-test.yml**
   - 测试环境配置
   - 使用 H2 内存数据库
   - 禁用外部依赖（Kafka、Elasticsearch）

## 运行测试

### 运行所有单元测试

```bash
mvn test -pl task-service
```

### 运行特定测试类

```bash
mvn test -Dtest=ElasticsearchServiceImplTest -pl task-service
```

### 运行特定测试方法

```bash
mvn test -Dtest=TaskServiceImplTest#testRetryTask -pl task-service
```

### 运行集成测试

```bash
mvn verify -pl task-service
```

## 测试覆盖率

运行测试并生成覆盖率报告：

```bash
mvn test jacoco:report -pl task-service
```

报告位置：`task-service/target/site/jacoco/index.html`

## 测试依赖

确保 `pom.xml` 中包含以下测试依赖：

```xml
<dependencies>
    <!-- JUnit 5 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- H2 Database (用于集成测试) -->
    <dependency>
        <groupId>com.h2database</groupId>
        <artifactId>h2</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- Testcontainers (可选，用于真实环境测试) -->
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>junit-jupiter</artifactId>
        <version>1.19.3</version>
        <scope>test</scope>
    </dependency>
</dependencies>
```

## 编写新测试

### 单元测试模板

```java
@ExtendWith(MockitoExtension.class)
@DisplayName("XXXService 单元测试")
class XXXServiceTest {
    
    @Mock
    private DependencyClass dependency;
    
    @InjectMocks
    private XXXService service;
    
    @Test
    @DisplayName("测试场景描述")
    void testScenario() {
        // Given - 准备测试数据
        // When - 执行被测方法
        // Then - 验证结果
    }
}
```

### 集成测试模板

```java
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("XXXService 集成测试")
class XXXServiceIntegrationTest {
    
    @Autowired
    private XXXService service;
    
    @Test
    @DisplayName("测试场景描述")
    void testScenario() {
        // Given - 准备测试数据
        // When - 执行业务操作
        // Then - 验证数据库状态
    }
}
```

## 注意事项

1. **单元测试**应该快速、独立、可重复
2. **集成测试**需要数据库支持，可以使用 H2 或 Testcontainers
3. 每个测试方法应该有清晰的 `@DisplayName`
4. 遵循 AAA 模式：Arrange（准备）、Act（执行）、Assert（断言）
5. 使用 AssertJ 提供流畅的断言语法
6. Mock 外部依赖，不要 Mock 被测对象

## 常见问题

### Q: 测试失败提示找不到 Bean？

A: 确保使用了正确的注解：
- 单元测试：`@ExtendWith(MockitoExtension.class)` + `@Mock` + `@InjectMocks`
- 集成测试：`@SpringBootTest` + `@Autowired`

### Q: 集成测试数据库连接失败？

A: 检查 `application-test.yml` 配置，确保 H2 依赖已添加

### Q: 如何调试测试？

A: 在 IDE 中右键点击测试方法，选择 "Debug"

## 参考资料

- [JUnit 5 用户指南](https://junit.org/junit5/docs/current/user-guide/)
- [Mockito 文档](https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html)
- [Spring Boot Testing](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.testing)
- [AssertJ 断言库](https://assertj.github.io/doc/)

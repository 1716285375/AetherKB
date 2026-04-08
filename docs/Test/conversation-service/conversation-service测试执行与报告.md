# conversation-service 测试执行与报告

## 1. 测试执行

### 1.1 Maven 命令

**运行所有测试：**

```bash
cd conversation-service
mvn clean test
```

**跳过测试：**

```bash
mvn clean install -DskipTests
```

**运行特定测试类：**

```bash
mvn test -Dtest=ConversationServiceTest
```

**运行特定测试方法：**

```bash
mvn test -Dtest=ConversationServiceTest#testCreateConversation_Success
```

**运行集成测试：**

```bash
mvn test -Dtest=*IntegrationTest
```

### 1.2 IDE 中运行

**IntelliJ IDEA：**
- 右键测试类 -> Run 'ConversationServiceTest'
- 右键测试方法 -> Run 'testCreateConversation_Success()'
- 使用快捷键：Ctrl+Shift+F10 (Windows) / Cmd+Shift+R (Mac)

**运行配置：**
- VM options: `-Dspring.profiles.active=test`
- Environment variables: `JAVA_HOME=/path/to/jdk25`

## 2. 覆盖率报告

### 2.1 生成报告

```bash
mvn clean test jacoco:report
```

报告位置：`target/site/jacoco/index.html`

**在浏览器中打开：**

```bash
# macOS
open target/site/jacoco/index.html

# Windows
start target/site/jacoco/index.html

# Linux
xdg-open target/site/jacoco/index.html
```

### 2.2 覆盖率目标

| 模块 | 行覆盖率 | 分支覆盖率 | 状态 |
|------|----------|------------|------|
| ConversationService | >= 80% | >= 70% | 必须达到 |
| MessageService | >= 80% | >= 70% | 必须达到 |
| ContextService | >= 75% | >= 65% | 必须达到 |
| ConversationController | >= 80% | >= 70% | 必须达到 |
| **总体** | **>= 80%** | **>= 70%** | **必须达到** |

### 2.3 覆盖率检查

在 CI/CD 中自动检查覆盖率：

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <executions>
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
                                <minimum>0.80</minimum>
                            </limit>
                            <limit>
                                <counter>BRANCH</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.70</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

## 3. 常见问题排查

### 3.1 Testcontainers 启动失败

**问题：** Docker 未启动或权限不足

**解决方案：**

```bash
# 检查 Docker 是否运行
docker ps

# Windows/Mac: 启动 Docker Desktop
# Linux: 
sudo systemctl start docker
sudo usermod -aG docker $USER
```

**验证：**

```bash
docker run hello-world
```

### 3.2 Redis 容器连接超时

**问题：** GenericContainer 启动慢或端口冲突

**解决方案：**

```java
@Container
static GenericContainer<?> redis = new GenericContainer<>("redis:7.0")
        .withExposedPorts(6379)
        .withStartupTimeout(Duration.ofMinutes(2)); // 增加超时时间
```

**检查端口占用：**

```bash
# Windows
netstat -ano | findstr :6379

# Linux/Mac
lsof -i :6379
```

### 3.3 MySQL 容器初始化失败

**问题：** 数据库脚本执行错误

**解决方案：**

1. 检查 schema.sql 语法
2. 增加容器启动超时时间
3. 查看容器日志

```java
@Container
static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
        .withDatabaseName("test_aetherkb")
        .withUsername("test")
        .withPassword("test")
        .withInitScript("schema.sql")
        .withStartupTimeout(Duration.ofMinutes(2));
```

**查看日志：**

```java
mysql.start();
System.out.println(mysql.getLogs());
```

### 3.4 测试数据相互干扰

**问题：** 测试之间数据污染

**解决方案：**

使用 `@Transactional` 自动回滚：

```java
@SpringBootTest
@Transactional
class MyIntegrationTest {
    
    @Test
    void test1() {
        // 测试数据会在方法结束后回滚
    }
    
    @Test
    void test2() {
        // 不受 test1 影响
    }
}
```

### 3.5 Mock 对象未生效

**问题：** Mockito 注解未正确处理

**解决方案：**

确保添加扩展：

```java
@ExtendWith(MockitoExtension.class)
class MyUnitTest {
    @Mock
    private SomeService someService;
    
    @InjectMocks
    private TargetService targetService;
}
```

**检查依赖：**

```xml
<dependency>
    <groupId>org.mockito</groupId>
    <artifactId>mockito-junit-jupiter</artifactId>
    <scope>test</scope>
</dependency>
```

### 3.6 Jakarta Validation 失效

**问题：** Spring Boot 4 使用 Jakarta EE，验证注解不生效

**解决方案：**

确保导入正确的包：

```java
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
```

**添加依赖：**

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

## 4. 性能优化

### 4.1 加速测试执行

**并行执行测试：**

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <parallel>methods</parallel>
        <threadCount>4</threadCount>
    </configuration>
</plugin>
```

**复用 Testcontainers：**

```java
// 使用静态容器，类级别复用
@Container
static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");
```

**禁用不必要的日志：**

```yaml
# src/test/resources/application-test.yml
logging:
  level:
    root: WARN
    com.aetherkb: ERROR
```

### 4.2 内存优化

**调整 JVM 参数：**

```bash
export MAVEN_OPTS="-Xms512m -Xmx2048m"
mvn test
```

## 5. CI/CD 集成

### 5.1 GitHub Actions

```yaml
name: Conversation Service Tests

on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest
    
    steps:
      - uses: actions/checkout@v4
      
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '25'
          distribution: 'temurin'
          cache: maven
          
      - name: Run tests
        run: mvn clean test
        working-directory: conversation-service
        
      - name: Upload coverage to Codecov
        uses: codecov/codecov-action@v3
        with:
          files: conversation-service/target/site/jacoco/jacoco.xml
          flags: conversation-service
```

### 5.2 GitLab CI

```yaml
test:conversation-service:
  stage: test
  image: maven:3.9-eclipse-temurin-25
  services:
    - docker:dind
  script:
    - cd conversation-service
    - mvn clean test jacoco:report
  artifacts:
    reports:
      junit: conversation-service/target/surefire-reports/TEST-*.xml
    paths:
      - conversation-service/target/site/jacoco/
  coverage: '/Total.*?([0-9]{1,3})%/'
```

## 6. 测试报告分析

### 6.1 Surefire 报告

位置：`target/surefire-reports/`

**查看失败的测试：**

```bash
cat target/surefire-reports/*.txt | grep "FAILURE"
```

### 6.2 JaCoCo 报告

位置：`target/site/jacoco/index.html`

**关键指标：**
- Line Coverage: 行覆盖率
- Branch Coverage: 分支覆盖率
- Complexity: 圈复杂度
- Lines Covered: 覆盖的行数

### 6.3 解读覆盖率报告

**绿色（>= 80%）：** 良好
**黄色（60-80%）：** 需要改进
**红色（< 60%）：** 必须补充测试

**重点关注：**
- 核心业务逻辑
- 异常处理分支
- 边界条件

## 7. 调试技巧

### 7.1 调试单个测试

**IDEA 中调试：**
- 右键测试方法 -> Debug 'testMethod()'
- 设置断点
- 逐步执行

**Maven 远程调试：**

```bash
mvn test -Dmaven.surefire.debug -Dtest=ConversationServiceTest
```

然后在 IDEA 中配置 Remote JVM Debug。

### 7.2 查看测试日志

```bash
# 实时查看日志
tail -f logs/test.log

# 搜索错误
grep "ERROR" target/surefire-reports/*.txt
```

### 7.3 打印测试数据

```java
@Test
void testDebug() {
    // 打印测试数据
    System.out.println("Request: " + objectMapper.writeValueAsString(request));
    System.out.println("Response: " + result);
    
    // 或使用 logger
    log.info("Testing with userId: {}", userId);
}
```

## 8. 最佳实践总结

### 8.1 测试执行

- 本地开发时运行相关测试
- 提交前运行完整测试套件
- CI/CD 中自动执行所有测试
- 定期审查覆盖率报告

### 8.2 问题排查

- 优先查看测试日志
- 检查 Docker 容器状态
- 验证环境变量配置
- 确认依赖版本兼容

### 8.3 持续改进

- 每次修复 bug 时补充测试
- 定期重构测试代码
- 更新过时的测试用例
- 分享测试经验和技巧

## 9. 相关文档

- [测试策略与环境](conversation-service测试策略与环境.md)
- [单元测试与集成测试](conversation-service单元测试与集成测试.md)
- [测试用例示例](conversation-service测试用例示例.md)
- [README](README.md)

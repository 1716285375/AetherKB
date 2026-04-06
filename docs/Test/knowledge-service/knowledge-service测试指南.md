# Knowledge Service 测试指南

## 1. 快速开始

### 1.1 前置条件

确保已安装：

- JDK 25
- Maven 3.9+
- Docker Desktop
- Git

### 1.2 克隆项目

```bash
git clone <repository-url>
cd AetherKB
```

### 1.3 运行测试

```bash
# 编译项目
mvn clean compile -pl knowledge-service -am

# 运行所有测试
mvn test -pl knowledge-service

# 生成覆盖率报告
mvn test jacoco:report -pl knowledge-service
```

### 1.4 查看报告

在浏览器中打开：

```
knowledge-service/target/site/jacoco/index.html
```

## 2. 常见问题排查

### 2.1 编译失败

#### 问题：找不到 common 模块的类

**原因**：common 模块未编译

**解决方案**：
```bash
mvn clean install -pl common -DskipTests
mvn clean compile -pl knowledge-service -am
```

#### 问题：MyBatis-Plus 依赖缺失

**原因**：pom.xml 配置错误

**解决方案**：
检查 pom.xml 中是否包含：
```xml
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>mybatis-plus-boot-starter</artifactId>
    <version>3.5.5</version>
</dependency>
```

### 2.2 测试执行失败

#### 问题：Docker 未启动

**症状**：
```
Could not find a valid Docker environment
```

**解决方案**：
```powershell
# Windows
Start-Process "C:\Program Files\Docker\Docker\Docker Desktop.exe"
Start-Sleep -Seconds 30
docker ps
```

#### 问题：端口冲突

**症状**：
```
Bind for 0.0.0.0:3306 failed: port is already allocated
```

**解决方案**：
```bash
# 查找占用端口的进程
netstat -ano | findstr :3306

# 停止占用的服务
taskkill /PID <pid> /F

# 或者修改 Testcontainers 配置使用随机端口
```

#### 问题：Testcontainers 镜像下载慢

**解决方案**：
配置国内镜像加速器：

编辑 `~/.testcontainers.properties`：
```properties
hub.image.name.prefix=docker.mirrors.ustc.edu.cn/
```

### 2.3 集成测试问题

#### 问题：数据库连接超时

**症状**：
```
Communications link failure
```

**排查步骤**：
1. 检查 MySQL 容器是否运行：`docker ps | grep mysql`
2. 查看容器日志：`docker logs <container_id>`
3. 验证网络连接：`docker exec -it <container_id> mysql -uroot -proot123`

**解决方案**：
```bash
# 重启 MySQL 容器
docker restart <container_id>

# 增加连接超时时间
spring.datasource.hikari.connection-timeout=30000
```

#### 问题：RabbitMQ 消息未消费

**排查步骤**：
1. 检查 RabbitMQ 管理界面：http://localhost:15672
2. 查看队列是否有消息积压
3. 检查消费者日志

**解决方案**：
```bash
# 查看死信队列
docker exec -it rabbitmq rabbitmqctl list_queues name messages

# 重启消费者应用
```

### 2.4 权限问题

#### 问题：访问被拒绝

**症状**：
```
BusinessException: 无权访问该知识库
```

**排查步骤**：
1. 确认 X-User-Id 请求头是否正确
2. 检查知识库的 ownerId
3. 验证 visibility 设置

**解决方案**：
确保测试中使用正确的用户 ID：
```java
@RequestHeader("X-User-Id") Long userId = 1L;
```

## 3. 调试技巧

### 3.1 启用详细日志

在 `application-test.yml` 中配置：

```yaml
logging:
  level:
    com.aetherkb.knowledgeservice: DEBUG
    org.springframework.test: DEBUG
    org.testcontainers: DEBUG
```

### 3.2 断点调试测试

在 IDE 中：

1. 在测试方法中设置断点
2. 右键点击测试方法
3. 选择 "Debug 'testMethodName()'"
4. 使用调试工具查看变量

### 3.3 查看 Testcontainers 日志

```java
// 在测试类中添加
@Container
static GenericContainer<?> container = new GenericContainer<>("image:tag")
        .withLogConsumer(outputFrame -> 
            System.out.println(outputFrame.getUtf8String())
        );
```

### 3.4 数据库查询调试

启用 MyBatis-Plus SQL 日志：

```yaml
mybatis-plus:
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
```

## 4. 最佳实践

### 4.1 测试命名规范

**推荐格式**：
```
test<方法名>_<场景>_<预期结果>
```

**示例**：
```java
@Test
void testCreateKnowledgeBase_Success() { }

@Test
void testCreateKnowledgeBase_NameEmpty_ShouldThrowException() { }

@Test
void testDeleteKnowledgeBase_NotOwner_ShouldThrowException() { }
```

### 4.2 测试数据准备

**使用 @BeforeEach**：
```java
@BeforeEach
void setUp() {
    // 清理测试数据
    jdbcTemplate.execute("DELETE FROM knowledge_base");
    jdbcTemplate.execute("DELETE FROM document");
}
```

**使用测试工厂方法**：
```java
private CreateKBRequest createRequest(String name, int visibility) {
    CreateKBRequest request = new CreateKBRequest();
    request.setName(name);
    request.setVisibility(visibility);
    return request;
}
```

### 4.3 断言最佳实践

**使用具体的断言消息**：
```java
assertEquals("知识库名称不匹配", "测试库", kb.getName());
```

**避免过度断言**：
```java
// 好：只验证关键点
assertNotNull(kbId);
assertEquals(1, kb.getVisibility());

// 不好：验证所有字段
assertEquals(1, kb.getId());
assertEquals("测试", kb.getName());
assertEquals("描述", kb.getDescription());
// ... 太多断言
```

### 4.4 测试隔离

**每个测试独立**：
```java
@Test
@Transactional  // 自动回滚
void testExample() {
    // 测试逻辑
}
```

**避免测试间依赖**：
```java
// 不好：测试 B 依赖测试 A 的结果
@Test
void testA() { /* 创建数据 */ }

@Test
void testB() { /* 使用测试 A 的数据 */ }

// 好：每个测试自己准备数据
@Test
void testA() {
    // 创建自己的数据
}

@Test
void testB() {
    // 创建自己的数据
}
```

## 5. 性能优化

### 5.1 加速测试执行

**复用 Testcontainers**：
```java
@Container
static GenericContainer<?> container = new GenericContainer<>("image:tag")
        .withReuse(true);  // 测试间复用容器
```

**并行执行测试**：

在 `pom.xml` 中配置：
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

### 5.2 减少不必要的操作

**使用 Mock 代替真实调用**：
```java
@MockBean
private MinioClient minioClient;

when(minioClient.putObject(any())).thenReturn(null);
```

**缓存测试数据**：
```java
private static KnowledgeBase cachedKb;

@BeforeAll
static void init() {
    cachedKb = createTestKnowledgeBase();
}
```

## 6. 持续改进

### 6.1 定期审查

**每周检查**：
- 测试通过率
- 新增的失败测试
- 测试执行时间趋势

**每月检查**：
- 覆盖率变化
- 冗余测试
- 过时的测试用例

### 6.2 收集反馈

**团队回顾会议**：
- 讨论测试遇到的问题
- 分享测试技巧
- 改进测试流程

**文档更新**：
- 记录常见问题
- 更新最佳实践
- 补充新的测试场景

## 7. 学习资源

### 7.1 官方文档

- [JUnit 5 用户指南](https://junit.org/junit5/docs/current/user-guide/)
- [Mockito 文档](https://javadoc.io/doc/org.mockito/mockito-core/latest/org.mockito/org/mockito/Mockito.html)
- [Testcontainers 文档](https://www.testcontainers.org/)
- [Spring Boot Testing](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.testing)

### 7.2 教程和文章

- Spring Boot 测试最佳实践
- Testcontainers 入门指南
- JUnit 5 新特性介绍
- Mockito 高级用法

### 7.3 社区资源

- Stack Overflow 标签：junit5, mockito, testcontainers
- GitHub Issues：报告问题和查找解决方案
- 技术博客：分享测试经验

## 8. 联系和支持

### 8.1 内部支持

- 项目负责人：[姓名]
- 技术支持邮箱：[email]
- 内部 Wiki：[链接]

### 8.2 外部资源

- GitHub Issues：提交 Bug 和功能请求
- 社区论坛：讨论技术问题
- 官方文档：查阅最新信息

## 9. 附录

### 9.1 常用命令速查

```bash
# 编译
mvn clean compile -pl knowledge-service -am

# 运行测试
mvn test -pl knowledge-service

# 运行特定测试
mvn test -pl knowledge-service -Dtest=ClassName

# 生成报告
mvn test jacoco:report -pl knowledge-service

# 清理
mvn clean -pl knowledge-service
```

### 9.2 环境变量

| 变量名 | 说明 | 默认值 |
|--------|------|--------|
| JAVA_HOME | JDK 路径 | - |
| MAVEN_OPTS | Maven JVM 参数 | - |
| DOCKER_HOST | Docker 守护进程地址 | unix:///var/run/docker.sock |

### 9.3 版本兼容性

| 组件 | 版本 | 备注 |
|------|------|------|
| JDK | 25 | 必需 |
| Spring Boot | 4.0.5 | 父 POM 管理 |
| MyBatis-Plus | 3.5.5 | ORM 框架 |
| Testcontainers | 1.20.4 | 集成测试 |
| JUnit | 5.x | 测试框架 |

---

**文档版本**：1.0  
**最后更新**：2024-04-05  
**维护者**：AetherKB 开发团队

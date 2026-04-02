# user-service测试代码说明

## 测试代码清单

### 1. 单元测试

#### 1.1 UserServiceImplTest.java
- **路径**: `src/test/java/com/aetherkb/userservice/service/impl/UserServiceImplTest.java`
- **测试内容**: 
  - 用户注册（成功、用户名已存在）
  - 用户登录（成功、用户不存在、密码错误、用户已禁用）
  - 获取当前用户信息（成功、用户不存在）
  - 更新用户信息（成功、用户不存在）
  - 重置密码（成功、用户不存在、旧密码错误）
  - 根据用户名查找用户
- **测试工具**: JUnit 5 + Mockito
- **执行命令**: 
  ```bash
  mvn -f user-service/pom.xml test -Dtest=UserServiceImplTest
  ```

#### 1.2 TokenServiceImplTest.java
- **路径**: `src/test/java/com/aetherkb/userservice/service/impl/TokenServiceImplTest.java`
- **测试内容**:
  - 刷新令牌（成功、令牌无效、用户不存在）
  - 登出功能
  - 验证令牌（有效、在黑名单、无效）
  - 从令牌中获取用户 ID
- **测试工具**: JUnit 5 + Mockito
- **执行命令**: 
  ```bash
  mvn -f user-service/pom.xml test -Dtest=TokenServiceImplTest
  ```

### 2. 集成测试

#### 2.1 UserControllerTest.java
- **路径**: `src/test/java/com/aetherkb/userservice/controller/UserControllerTest.java`
- **测试内容**:
  - 注册接口
  - 登录接口（成功、失败）
  - 获取用户信息接口
  - 更新用户信息接口
  - 登出接口
- **测试工具**: Spring Boot Test + MockMvc
- **执行命令**: 
  ```bash
  mvn -f user-service/pom.xml test -Dtest=UserControllerTest
  ```

#### 2.2 UserServiceIntegrationTest.java
- **路径**: `src/test/java/com/aetherkb/userservice/UserServiceIntegrationTest.java`
- **测试内容**:
  - 使用 TestContainers 进行真实数据库测试
  - 完整的用户注册流程
  - 完整的用户登录流程
  - 用户信息更新
  - 用户删除
- **测试工具**: Spring Boot Test + TestContainers + MySQL
- **执行命令**: 
  ```bash
  mvn -f user-service/pom.xml test -Dtest=UserServiceIntegrationTest
  ```

## 测试覆盖率

### 服务层测试覆盖
- UserServiceImpl: 16 个测试用例
- TokenServiceImpl: 9 个测试用例

### 控制层测试覆盖
- UserController: 6 个测试用例

### 集成测试覆盖
- 完整业务流程：6 个测试用例

**总计**: 37 个测试用例

## 测试执行

### 运行所有测试
```bash
mvn -f user-service/pom.xml test
```

### 运行特定测试类
```bash
# 运行服务层单元测试
mvn -f user-service/pom.xml test -Dtest=UserServiceImplTest,TokenServiceImplTest

# 运行控制器层测试
mvn -f user-service/pom.xml test -Dtest=UserControllerTest

# 运行集成测试
mvn -f user-service/pom.xml test -Dtest=UserServiceIntegrationTest
```

### 生成测试报告
```bash
# 生成 JaCoCo 代码覆盖率报告
mvn -f user-service/pom.xml test jacoco:report

# 报告生成位置：target/site/jacoco/index.html
```

## 测试数据说明

### 单元测试
- 使用 Mockito 模拟所有外部依赖
- 不需要真实的数据库连接
- 测试速度快，适合频繁执行

### 集成测试
- 使用 TestContainers 启动临时 MySQL 容器
- 每个测试方法独立执行，互不影响
- 测试完成后自动清理数据
- 需要 Docker 环境支持

## 测试最佳实践

### 1. 测试命名规范
- 使用描述性的方法名，如 `testRegister_Success`
- 清晰表达测试场景和预期结果

### 2. 测试独立性
- 每个测试方法只测试一个功能点
- 测试之间不共享状态
- 使用 `@BeforeEach` 准备测试数据

### 3. 断言使用
- 使用 JUnit 5 的断言方法
- 验证返回值、状态、交互次数
- 对异常情况进行验证

### 4. Mock 使用
- 只模拟外部依赖，不模拟被测试类
- 使用 `@Mock` 和 `@InjectMocks` 注解
- 验证 Mock 对象的交互行为

## 常见问题

### Q1: TestContainers 测试失败
**原因**: Docker 未启动或权限不足
**解决方案**: 
```bash
# 确保 Docker 正在运行
docker ps

# 如果使用 Windows，确保 Docker Desktop 已启动
```

### Q2: 测试执行时间过长
**原因**: TestContainers 需要拉取 MySQL 镜像
**解决方案**: 
```bash
# 预先拉取镜像
docker pull mysql:8.4

# 或者只运行单元测试，跳过集成测试
mvn -f user-service/pom.xml test -Dtest='!UserServiceIntegrationTest'
```

### Q3: 测试数据污染
**原因**: 测试之间共享数据
**解决方案**: 
- 使用 `@Transactional` 注解，测试完成后自动回滚
- 在 `@BeforeEach` 中清理数据
- 每个测试使用独立的用户名

## 后续改进建议

1. **增加边界测试**: 添加更多边界条件和异常场景的测试
2. **性能测试**: 使用 Gatling 或 JMeter 进行性能测试
3. **安全测试**: 增加 SQL 注入、XSS 等安全测试
4. **API 文档测试**: 使用 Swagger 进行 API 文档一致性测试
5. **契约测试**: 使用 Spring Cloud Contract 进行微服务契约测试

## 参考文档

- [JUnit 5 官方文档](https://junit.org/junit5/docs/current/user-guide/)
- [Mockito 官方文档](https://site.mockito.org/)
- [TestContainers 官方文档](https://www.testcontainers.org/)
- [Spring Boot Test 官方文档](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.testing)

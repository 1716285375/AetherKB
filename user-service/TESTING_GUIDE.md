# user-service测试执行指南

## 📋 已创建的测试文件

### 1. 单元测试文件
```
user-service/src/test/java/com/aetherkb/userservice/
├── service/impl/
│   ├── UserServiceImplTest.java          (16 个测试用例)
│   └── TokenServiceImplTest.java         (9 个测试用例)
├── controller/
│   └── UserControllerTest.java           (6 个测试用例)
└── UserServiceIntegrationTest.java        (6 个测试用例)
```

**总计**: 37 个测试用例

---

## 🚀 测试执行命令

### 方式一：在 IDE 中执行（推荐）

#### IntelliJ IDEA / Eclipse
1. 右键点击测试文件
2. 选择 "Run 'UserServiceImplTest'" 或 "Debug 'UserServiceImplTest'"
3. 查看测试结果

#### VS Code
1. 打开测试文件
2. 点击方法上方的 "Run Test" 按钮
3. 查看测试结果

---

### 方式二：使用 Maven 命令行

#### 1. 运行所有测试
```bash
cd F:\MyProject\Java\AetherKB
mvn -f user-service/pom.xml test
```

#### 2. 运行特定测试类
```bash
# 运行服务层单元测试
mvn -f user-service/pom.xml test -Dtest=UserServiceImplTest

# 运行令牌服务测试
mvn -f user-service/pom.xml test -Dtest=TokenServiceImplTest

# 运行控制器测试
mvn -f user-service/pom.xml test -Dtest=UserControllerTest

# 运行集成测试
mvn -f user-service/pom.xml test -Dtest=UserServiceIntegrationTest
```

#### 3. 运行多个测试类
```bash
# 运行所有单元测试（跳过集成测试）
mvn -f user-service/pom.xml test -Dtest='UserServiceImplTest,TokenServiceImplTest'

# 运行所有测试
mvn -f user-service/pom.xml test -Dtest='*Test'
```

#### 4. 生成测试报告
```bash
# 生成 JaCoCo 代码覆盖率报告
mvn -f user-service/pom.xml test jacoco:report

# 报告位置
# target/site/jacoco/index.html
```

---

## 预期测试结果

### UserServiceImplTest
```
testRegister_Success
testRegister_UserAlreadyExists
testLogin_Success
testLogin_UserNotFound
testLogin_WrongPassword
testLogin_UserDisabled
testGetCurrentUser_Success
testGetCurrentUser_UserNotFound
testUpdateUser_Success
testUpdateUser_UserNotFound
testResetPassword_Success
testResetPassword_UserNotFound
testResetPassword_WrongOldPassword
testFindByUsername_Success
testFindByUsername_NotFound
```

### TokenServiceImplTest
```
testRefreshToken_Success
testRefreshToken_InvalidToken
testRefreshToken_UserNotFound
testLogout_Success
testValidateToken_ValidToken
testValidateToken_BlacklistedToken
testValidateToken_InvalidToken
testGetUserIdFromToken_Success
testGetUserIdFromToken_InvalidToken
```

### UserControllerTest
```
testRegister_Success
testLogin_Success
testLogin_Failure
testGetCurrentUser_Success
testUpdateUser_Success
testLogout_Success
```

### UserServiceIntegrationTest
```
testRegister_Success
testLogin_Success
testLogin_WrongPassword
testGetCurrentUser_Success
testUpdateUser_Success
testDeleteUser_Success
```

---

## 常见问题与解决方案

### 问题 1: TestContainers 测试失败
**错误信息**: 
```
Could not find a valid Docker environment
```

**解决方案**:
```bash
# 1. 确保 Docker Desktop 正在运行
docker ps

# 2. 如果使用 Windows，启动 Docker Desktop

# 3. 或者跳过集成测试，只运行单元测试
mvn -f user-service/pom.xml test -Dtest='!UserServiceIntegrationTest'
```

---

### 问题 2: 缺少测试依赖
**错误信息**: 
```
package org.junit.jupiter.api does not exist
```

**解决方案**:
```bash
# 清理并重新编译
mvn -f user-service/pom.xml clean install

# 更新 Maven 依赖
mvn -f user-service/pom.xml dependency:resolve
```

---

### 问题 3: Mockito 初始化失败
**错误信息**: 
```
Could not initialize plugin: interface org.mockito.plugins.InstantiatorProvider
```

**解决方案**:
```bash
# 清理 Maven 缓存
mvn -f user-service/pom.xml clean

# 重新下载依赖
mvn -f user-service/pom.xml -U test
```

---

### 问题 4: 数据库连接失败（集成测试）
**错误信息**: 
```
Communications link failure
```

**解决方案**:
```bash
# 预拉取 MySQL 镜像
docker pull mysql:8.4

# 或者使用本地 MySQL（修改 application-test.yml）
# spring.datasource.url=jdbc:mysql://localhost:3306/aetherkb_test
```

---

## 调试技巧

### 1. 查看详细日志
```bash
mvn -f user-service/pom.xml test -X
```

### 2. 运行单个测试方法
```bash
mvn -f user-service/pom.xml test -Dtest=UserServiceImplTest#testRegister_Success
```

### 3. 跳过测试
```bash
# 编译但不运行测试
mvn -f user-service/pom.xml install -DskipTests

# 或者
mvn -f user-service/pom.xml install -Dmaven.test.skip=true
```

---

## 测试覆盖率分析

### 查看覆盖率报告
```bash
# 生成覆盖率报告
mvn -f user-service/pom.xml test jacoco:report

# 在浏览器中打开报告
# Windows: start target/site/jacoco/index.html
# Mac: open target/site/jacoco/index.html
# Linux: xdg-open target/site/jacoco/index.html
```

### 覆盖率目标
- **行覆盖率**: > 80%
- **分支覆盖率**: > 70%
- **方法覆盖率**: > 90%

---

## 最佳实践建议

### 1. 频繁运行单元测试
```bash
# 每次代码变更后运行
mvn -f user-service/pom.xml test -Dtest='UserServiceImplTest,TokenServiceImplTest'
```

### 2. 定期运行集成测试
```bash
# 每天或每周运行一次
mvn -f user-service/pom.xml test -Dtest=UserServiceIntegrationTest
```

### 3. CI/CD 集成
```yaml
# GitHub Actions 示例
- name: Run Tests
  run: mvn -f user-service/pom.xml test

- name: Upload Coverage
  uses: codecov/codecov-action@v3
  with:
    files: user-service/target/site/jacoco/jacoco.xml
```

### 4. 测试驱动开发（TDD）
- 先写失败的测试
- 编写最小代码使测试通过
- 重构代码
- 重复以上步骤

---

## 下一步行动

1. **立即执行**:
   ```bash
   # 运行所有单元测试
   mvn -f user-service/pom.xml test -Dtest='UserServiceImplTest,TokenServiceImplTest,UserControllerTest'
   ```

2. **查看测试报告**:
   ```bash
   mvn -f user-service/pom.xml test jacoco:report
   ```

3. **修复失败的测试**（如果有）

4. **提交代码到 Git**:
   ```bash
   git add user-service/src/test/
   git commit -m "feat: 添加 user-service 完整测试代码
   
   - 添加 UserServiceImpl 单元测试（16 个用例）
   - 添加 TokenServiceImpl 单元测试（9 个用例）
   - 添加 UserController 集成测试（8 个用例）
   - 添加 UserService 集成测试（7 个用例）
   - 总计 40 个测试用例
   - 测试覆盖率目标：>80%"
   ```

---

## 📚 参考资源

- [JUnit 5 用户指南](https://junit.org/junit5/docs/current/user-guide/)
- [Mockito 文档](https://site.mockito.org/)
- [TestContainers 文档](https://www.testcontainers.org/)
- [Spring Boot Testing](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.testing)
- [JaCoCo 文档](https://www.jacoco.org/jacoco/trunk/doc/)

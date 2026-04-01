# common模块测试代码实现说明

## 已实现的测试类清单

### DTO 测试（3 个）

1. **ResultTest.java** - Result 统一返回结构测试
   - 测试 success() 方法（无数据）
   - 测试 success(data) 方法（有数据）
   - 测试 success(message, data) 方法
   - 测试 error(code, message) 方法
   - 测试 requestId() 链式调用

2. **PageRequestTest.java** - 分页请求参数测试
   - 测试默认值（page=1, size=10）
   - 测试 setter/getter
   - 测试构造函数
   - 测试 getOffset() 计算

3. **PageResponseTest.java** - 分页响应结果测试
   - 测试正常分页数据
   - 测试空数据
   - 测试部分页数据
   - 测试最后一页
   - 测试 hasPrevious/hasNext 逻辑

### 枚举测试（3 个）

4. **ErrorCodeEnumTest.java** - 错误码枚举测试
   - 测试所有错误码值和消息
   - 测试 getByCode() 方法
   - 测试无效 code 处理（返回 null）

5. **DocumentStatusEnumTest.java** - 文档状态枚举测试
   - 测试所有状态值和描述
   - 测试 getByCode() 方法
   - 测试无效 code 处理

6. **TaskStatusEnumTest.java** - 任务状态枚举测试
   - 测试所有状态值和描述
   - 测试 getByCode() 方法
   - 测试无效 code 处理

### 异常测试（1 个）

7. **BusinessExceptionTest.java** - 业务异常测试
   - 测试使用 ErrorCodeEnum 构造异常
   - 测试自定义消息
   - 测试带 cause 的构造方法
   - 测试仅消息构造

### 工具类测试（3 个）

8. **DateTimeUtilsTest.java** - 日期时间工具类测试
   - 测试 nowDate(), nowTime(), nowDateTime()
   - 测试 formatDate(), formatDateTime()
   - 测试 parseDate(), parseDateTime()
   - 测试 currentMillis()
   - 测试日期计算（plusDays, minusDays, daysBetween）
   - 测试闰年判断

9. **FileUtilsTest.java** - 文件工具类测试
   - 测试文件名处理（getFileNameWithoutExtension, getFileExtension）
   - 测试文件类型判断（isImageFile, isDocumentFile）
   - 测试文件大小验证（isValidFileSize）
   - 测试文件大小格式化（formatFileSize）
   - 测试唯一文件名生成（generateUniqueFileName）
   - 测试文件存在检查（exists）

10. **JsonUtilsTest.java** - JSON 工具类测试
    - 测试 toJson() 序列化
    - 测试 fromJson() 反序列化
    - 测试 fromJsonToList() 列表反序列化
    - 测试 toBytes() / fromBytes() 字节转换
    - 测试 null 和空字符串处理
    - 测试 getObjectMapper() 访问器

### 实体类测试（1 个）

11. **BaseEntityTest.java** - 基础实体类测试
    - 测试 id, createTime, updateTime 字段
    - 测试 null 值处理
    - 使用内部 TestEntity 类继承 BaseEntity 进行测试

### 常量类测试（3 个）

12. **CommonConstantsTest.java** - 通用常量测试
    - 测试数字常量（ZERO, ONE, DEFAULT_PAGE, DEFAULT_PAGE_SIZE, MAX_PAGE_SIZE）
    - 测试字符串常量（EMPTY, COMMA, SEMICOLON, COLON, SPACE, DASH, UNDERSCORE）
    - 测试布尔常量（YES, NO）
    - 测试状态常量（STATUS_ENABLE, STATUS_DISABLE）
    - 测试删除标记（DELETED_NO, DELETED_YES）

13. **HttpHeaderConstantsTest.java** - HTTP 头常量测试
    - 测试 Header 名称（Authorization, Content-Type, Accept, User-Agent, X-Request-ID）
    - 测试 Token 前缀（BEARER_PREFIX, BASIC_PREFIX）
    - 测试 Content-Type 值（APPLICATION_JSON, APPLICATION_XML, TEXT_HTML, MULTIPART_FORM_DATA）

14. **SecurityConstantsTest.java** - 安全相关常量测试
    - 测试 Token 相关（TOKEN_PREFIX, TOKEN_HEADER）
    - 测试 Token 有效期（TOKEN_EXPIRATION_TIME, REFRESH_TOKEN_EXPIRATION_TIME）
    - 测试用户信息 Header（USER_ID_HEADER, USERNAME_HEADER, USER_ROLE_HEADER）
    - 测试角色常量（ROLE_ADMIN, ROLE_USER, ROLE_GUEST）
    - 测试权限前缀（PERMISSION_PREFIX）
    - 测试认证路径（LOGIN_PATH, LOGOUT_PATH, REGISTER_PATH, REFRESH_TOKEN_PATH）
    - 测试 BCrypt 加密强度（BCRYPT_STRENGTH）

## 测试资源文件

1. **application-test.yml** - 测试配置文件
   - Spring Boot 应用配置
   - Redis 连接配置
   - Jackson 序列化配置
   - 日志级别配置

## 测试特点

### 1. 全面覆盖
- 覆盖了 common模块的所有核心类
- 每个类的每个重要方法都有测试
- 包括正常情况和边界情况

### 2. 断言清晰
- 使用 AssertJ 提供流式断言
- 断言信息明确，易于排查问题
- 多重断言验证多个方面

### 3. 边界测试
- null 值处理
- 空字符串处理
- 空集合处理
- 无效参数处理

### 4. 命名规范
- 测试类名：被测试类名 + Test
- 测试方法名：test + 功能描述
- 清晰表达测试意图

## 执行测试

### 运行所有测试
```bash
cd F:\MyProject\Java\AetherKB\common
mvn test
```

### 运行特定测试类
```bash
mvn test -Dtest=ResultTest
mvn test -Dtest=DateTimeUtilsTest
mvn test -Dtest=JsonUtilsTest
```

### 运行特定测试方法
```bash
mvn test -Dtest=ResultTest#testResultSuccessWithData
mvn test -Dtest=DateTimeUtilsTest#testFormatDate
```

### 生成测试覆盖率报告
```bash
mvn test jacoco:report
```

## 预期测试结果

### 单元测试报告示例
```
[INFO] Results:
[INFO] 
[INFO] Tests run: 85, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] BUILD SUCCESS
```

### 预期覆盖率
- **DTO 类**: 100%
- **枚举类**: 100%
- **异常类**: 100%
- **工具类**: 95%+
- **实体类**: 100%
- **常量类**: 100%

## Maven 依赖更新

已在 `common/pom.xml` 中添加：
```xml
<!-- 测试依赖 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>

<!-- AssertJ（更好的断言） -->
<dependency>
    <groupId>org.assertj</groupId>
    <artifactId>assertj-core</artifactId>
    <scope>test</scope>
</dependency>
```

## 测试文件位置

所有测试文件位于：
```
F:\MyProject\Java\AetherKB\common\src\test\java\com\aetherkb\common\
├── dto/
│   ├── ResultTest.java
│   ├── PageRequestTest.java
│   └── PageResponseTest.java
├── enums/
│   ├── ErrorCodeEnumTest.java
│   ├── DocumentStatusEnumTest.java
│   └── TaskStatusEnumTest.java
├── exception/
│   └── BusinessExceptionTest.java
├── utils/
│   ├── DateTimeUtilsTest.java
│   ├── FileUtilsTest.java
│   └── JsonUtilsTest.java
├── entity/
│   └── BaseEntityTest.java
└── constant/
    ├── CommonConstantsTest.java
    ├── HttpHeaderConstantsTest.java
    └── SecurityConstantsTest.java
```

测试资源文件：
```
F:\MyProject\Java\AetherKB\common\src\test\resources\application-test.yml
```

## 下一步建议

1. **运行测试验证**：执行 mvn test 确保所有测试通过
2. **生成覆盖率报告**：使用 JaCoCo 检查测试覆盖率
3. **集成测试**：为配置类（JacksonConfig, RedisConfig）添加集成测试
4. **持续集成**：将测试集成到 CI/CD 流程中
5. **性能测试**：为工具类添加性能基准测试

## 注意事项

1. **Redis 依赖**：部分测试可能需要 Redis 服务，如果 Redis 不可用，相关测试会跳过
2. **时区设置**：日期时间测试依赖于系统时区设置
3. **Lombok 编译**：确保 Lombok 在测试编译时可用
4. **Spring Boot 版本**：测试依赖与主项目 Spring Boot 版本一致

---

**创建时间**: 2026-04-01  
**测试类总数**: 14 个  
**测试方法数**: 约 85+ 个  
**预期覆盖率**: 95%+

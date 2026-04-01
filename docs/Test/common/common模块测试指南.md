# common 模块测试指南

## 测试策略

common 模块作为项目的基础模块，其稳定性和正确性直接影响所有依赖它的服务。因此，需要采取全面的测试策略来确保其质量。

### 测试层次

1. **单元测试**：测试各个组件的独立功能
2. **集成测试**：测试组件之间的协作
3. **边界测试**：测试各种边界情况
4. **异常测试**：测试异常处理机制

### 测试覆盖范围

- 配置类：JacksonConfig、RedisConfig
- 常量类：CommonConstants、HttpHeaderConstants、SecurityConstants
- DTO 类：PageRequest、PageResponse、Result
- 实体类：BaseEntity
- 枚举类：DocumentStatusEnum、ErrorCodeEnum、TaskStatusEnum
- 异常类：BusinessException、GlobalExceptionHandler
- 工具类：DateTimeUtils、FileUtils、JsonUtils

## 测试框架推荐

- **JUnit 5**：单元测试框架
- **Mockito**：模拟测试
- **AssertJ**：断言库
- **Spring Boot Test**：集成测试

## 测试用例设计

### 1. 配置类测试

#### JacksonConfig 测试

**测试要点**：
- 测试 ObjectMapper 配置是否正确
- 测试日期时间序列化格式
- 测试空值处理

**测试用例**：
```java
@Test
void testJacksonConfig() {
    ObjectMapper objectMapper = applicationContext.getBean(ObjectMapper.class);
    assertNotNull(objectMapper);
    
    // 测试日期时间序列化
    String json = objectMapper.writeValueAsString(LocalDateTime.now());
    assertTrue(json.contains("T")); // ISO 格式
    
    // 测试空值处理
    TestObject testObject = new TestObject(null, "value");
    json = objectMapper.writeValueAsString(testObject);
    assertTrue(json.contains("null"));
}
```

#### RedisConfig 测试

**测试要点**：
- 测试 RedisTemplate 配置是否正确
- 测试序列化器配置
- 测试连接工厂配置

**测试用例**：
```java
@Test
void testRedisConfig() {
    RedisTemplate<String, Object> redisTemplate = applicationContext.getBean(RedisTemplate.class);
    assertNotNull(redisTemplate);
    
    // 测试序列化器
    assertNotNull(redisTemplate.getKeySerializer());
    assertNotNull(redisTemplate.getValueSerializer());
    
    // 测试连接
    Boolean result = redisTemplate.hasKey("test");
    assertNotNull(result);
}
```

### 2. 常量类测试

**测试要点**：
- 测试常量值是否正确
- 测试常量命名是否规范

**测试用例**：
```java
@Test
void testCommonConstants() {
    assertEquals("UTF-8", CommonConstants.UTF_8);
    assertEquals("application/json", CommonConstants.APPLICATION_JSON);
}

@Test
void testHttpHeaderConstants() {
    assertEquals("Authorization", HttpHeaderConstants.AUTHORIZATION);
    assertEquals("Content-Type", HttpHeaderConstants.CONTENT_TYPE);
}

@Test
void testSecurityConstants() {
    assertEquals("Bearer ", SecurityConstants.BEARER_PREFIX);
    assertEquals("ROLE_", SecurityConstants.ROLE_PREFIX);
}
```

### 3. DTO 类测试

#### Result 测试

**测试要点**：
- 测试 success() 方法
- 测试 success(data) 方法
- 测试 error(code, message) 方法
- 测试字段正确性

**测试用例**：
```java
@Test
void testResultSuccess() {
    Result<String> result = Result.success("test");
    assertEquals(200, result.getCode());
    assertEquals("success", result.getMessage());
    assertEquals("test", result.getData());
    assertNotNull(result.getTimestamp());
}

@Test
void testResultError() {
    Result<String> result = Result.error(500, "Internal error");
    assertEquals(500, result.getCode());
    assertEquals("Internal error", result.getMessage());
    assertNull(result.getData());
    assertNotNull(result.getTimestamp());
}
```

#### PageRequest 测试

**测试要点**：
- 测试默认值
- 测试参数设置
- 测试边界值

**测试用例**：
```java
@Test
void testPageRequestDefaultValues() {
    PageRequest pageRequest = new PageRequest();
    assertEquals(1, pageRequest.getPage());
    assertEquals(10, pageRequest.getSize());
    assertNull(pageRequest.getKeyword());
}

@Test
void testPageRequestWithValues() {
    PageRequest pageRequest = new PageRequest();
    pageRequest.setPage(2);
    pageRequest.setSize(20);
    pageRequest.setKeyword("test");
    
    assertEquals(2, pageRequest.getPage());
    assertEquals(20, pageRequest.getSize());
    assertEquals("test", pageRequest.getKeyword());
}
```

#### PageResponse 测试

**测试要点**：
- 测试构造方法
- 测试字段正确性
- 测试分页计算

**测试用例**：
```java
@Test
void testPageResponse() {
    List<String> data = Arrays.asList("item1", "item2");
    PageResponse<String> response = new PageResponse<>(data, 100, 1, 10);
    
    assertEquals(data, response.getData());
    assertEquals(100, response.getTotal());
    assertEquals(1, response.getPage());
    assertEquals(10, response.getSize());
    assertEquals(10, response.getTotalPages());
}
```

### 4. 实体类测试

#### BaseEntity 测试

**测试要点**：
- 测试字段设置和获取
- 测试时间戳设置

**测试用例**：
```java
@Test
void testBaseEntity() {
    BaseEntity entity = new BaseEntity();
    entity.setId(1L);
    LocalDateTime now = LocalDateTime.now();
    entity.setCreateTime(now);
    entity.setUpdateTime(now);
    
    assertEquals(1L, entity.getId());
    assertEquals(now, entity.getCreateTime());
    assertEquals(now, entity.getUpdateTime());
}
```

### 5. 枚举类测试

**测试要点**：
- 测试枚举值正确性
- 测试枚举方法
- 测试根据代码获取枚举

**测试用例**：
```java
@Test
void testErrorCodeEnum() {
    ErrorCodeEnum enum1 = ErrorCodeEnum.SYSTEM_ERROR;
    assertEquals(50000, enum1.getCode());
    assertEquals("系统内部错误", enum1.getMessage());
    
    ErrorCodeEnum enum2 = ErrorCodeEnum.getByCode(50000);
    assertEquals(enum1, enum2);
}

@Test
void testDocumentStatusEnum() {
    DocumentStatusEnum enum1 = DocumentStatusEnum.PENDING;
    assertEquals(0, enum1.getCode());
    assertEquals("待处理", enum1.getMessage());
}

@Test
void testTaskStatusEnum() {
    TaskStatusEnum enum1 = TaskStatusEnum.RUNNING;
    assertEquals(1, enum1.getCode());
    assertEquals("运行中", enum1.getMessage());
}
```

### 6. 异常类测试

#### BusinessException 测试

**测试要点**：
- 测试构造方法
- 测试异常属性

**测试用例**：
```java
@Test
void testBusinessException() {
    BusinessException exception = new BusinessException(400, "参数错误");
    assertEquals(400, exception.getCode());
    assertEquals("参数错误", exception.getMessage());
}

@Test
void testBusinessExceptionWithCause() {
    Exception cause = new IllegalArgumentException("无效参数");
    BusinessException exception = new BusinessException(400, "参数错误", cause);
    assertEquals(400, exception.getCode());
    assertEquals("参数错误", exception.getMessage());
    assertEquals(cause, exception.getCause());
}
```

#### GlobalExceptionHandler 测试

**测试要点**：
- 测试 BusinessException 处理
- 测试参数校验异常处理
- 测试系统异常处理

**测试用例**：
```java
@Test
void testHandleBusinessException() {
    BusinessException exception = new BusinessException(400, "参数错误");
    Result<?> result = globalExceptionHandler.handleBusinessException(exception);
    assertEquals(400, result.getCode());
    assertEquals("参数错误", result.getMessage());
}

@Test
void testHandleException() {
    Exception exception = new RuntimeException("系统错误");
    Result<?> result = globalExceptionHandler.handleException(exception);
    assertEquals(50000, result.getCode());
    assertTrue(result.getMessage().contains("系统内部错误"));
}
```

### 7. 工具类测试

#### DateTimeUtils 测试

**测试要点**：
- 测试日期时间格式化
- 测试日期时间解析
- 测试边界情况

**测试用例**：
```java
@Test
void testDateTimeFormat() {
    LocalDateTime now = LocalDateTime.now();
    String formatted = DateTimeUtils.format(now);
    assertNotNull(formatted);
    assertTrue(formatted.contains("-"));
}

@Test
void testDateTimeParse() {
    String dateStr = "2023-01-01 12:00:00";
    LocalDateTime date = DateTimeUtils.parse(dateStr);
    assertNotNull(date);
    assertEquals(2023, date.getYear());
    assertEquals(1, date.getMonthValue());
    assertEquals(1, date.getDayOfMonth());
}
```

#### FileUtils 测试

**测试要点**：
- 测试文件名处理
- 测试文件大小格式化
- 测试文件路径处理

**测试用例**：
```java
@Test
void testFileNameExtraction() {
    String fileName = "test.txt";
    String name = FileUtils.getFileNameWithoutExtension(fileName);
    String ext = FileUtils.getFileExtension(fileName);
    assertEquals("test", name);
    assertEquals("txt", ext);
}

@Test
void testFileSizeFormat() {
    String size1 = FileUtils.formatFileSize(1024);
    String size2 = FileUtils.formatFileSize(1024 * 1024);
    assertEquals("1.0 KB", size1);
    assertEquals("1.0 MB", size2);
}
```

#### JsonUtils 测试

**测试要点**：
- 测试对象转 JSON
- 测试 JSON 转对象
- 测试异常处理

**测试用例**：
```java
@Test
void testToJson() {
    TestObject obj = new TestObject(1, "test");
    String json = JsonUtils.toJson(obj);
    assertNotNull(json);
    assertTrue(json.contains("test"));
}

@Test
void testFromJson() {
    String json = '{"id":1,"name":"test"}';
    TestObject obj = JsonUtils.fromJson(json, TestObject.class);
    assertNotNull(obj);
    assertEquals(1, obj.getId());
    assertEquals("test", obj.getName());
}
```

## 测试执行

### 单元测试执行

```bash
# 在 common 模块目录下执行
mvn test

# 执行特定测试类
mvn test -Dtest=DateTimeUtilsTest

# 执行特定测试方法
mvn test -Dtest=DateTimeUtilsTest#testDateTimeFormat
```

### 集成测试执行

```bash
# 执行集成测试
mvn verify -Pintegration-test
```

### 测试覆盖率检查

```bash
# 生成测试覆盖率报告
mvn jacoco:report

# 查看报告
# 报告位于 target/site/jacoco/index.html
```

## 测试最佳实践

1. **测试命名规范**：
   - 测试类名：被测试类名 + Test
   - 测试方法名：test + 被测试方法名
   - 边界测试：test + 方法名 + 边界条件

2. **测试隔离**：
   - 每个测试方法应该独立运行
   - 避免测试方法之间的依赖
   - 使用 @BeforeEach 和 @AfterEach 进行测试准备和清理

3. **测试数据**：
   - 使用有意义的测试数据
   - 覆盖正常情况、边界情况和异常情况
   - 使用常量或枚举来管理测试数据

4. **测试断言**：
   - 使用明确的断言信息
   - 测试多个方面的行为
   - 避免过于复杂的断言

5. **测试维护**：
   - 当代码变更时，及时更新测试
   - 定期运行测试确保没有回归
   - 保持测试代码的可读性和可维护性

## 常见测试问题及解决方案

### 1. 依赖外部资源

**问题**：测试依赖 Redis、数据库等外部资源
**解决方案**：
- 使用嵌入式 Redis（如 lettuce-embedded-redis）
- 使用内存数据库（如 H2）
- 使用 Mockito 模拟外部依赖

### 2. 测试执行速度慢

**问题**：测试执行时间过长
**解决方案**：
- 减少集成测试的数量
- 使用 @Disabled 注解禁用耗时的测试
- 并行执行测试（在 pom.xml 中配置）

### 3. 测试覆盖率低

**问题**：测试覆盖率不达标
**解决方案**：
- 分析覆盖率报告，找出未覆盖的代码
- 为未覆盖的代码添加测试用例
- 关注核心功能的测试覆盖

### 4. 测试代码质量差

**问题**：测试代码难以维护
**解决方案**：
- 遵循与生产代码相同的编码规范
- 使用测试辅助工具类
- 定期重构测试代码

## 测试报告示例

### 单元测试报告

| 测试类 | 测试方法 | 状态 | 执行时间 |
|--------|----------|------|----------|
| ResultTest | testResultSuccess | PASS | 0.01s |
| ResultTest | testResultError | PASS | 0.01s |
| DateTimeUtilsTest | testDateTimeFormat | PASS | 0.02s |
| DateTimeUtilsTest | testDateTimeParse | PASS | 0.01s |
| JsonUtilsTest | testToJson | PASS | 0.03s |
| JsonUtilsTest | testFromJson | PASS | 0.02s |

### 测试覆盖率报告

| 包 | 类覆盖率 | 方法覆盖率 | 行覆盖率 |
|-----|----------|------------|----------|
| com.aetherkb.common.dto | 100% | 95% | 98% |
| com.aetherkb.common.utils | 100% | 90% | 95% |
| com.aetherkb.common.exception | 100% | 100% | 100% |
| com.aetherkb.common.enums | 100% | 100% | 100% |

## 结论

通过全面的测试策略和规范的测试用例设计，可以确保 common 模块的稳定性和正确性。测试不仅可以发现潜在的问题，还可以提高代码的可维护性和可读性。建议将测试作为开发过程的一部分，持续进行测试和改进。
# common 模块测试执行与报告

## 测试执行环境

### 前提条件

- JDK 21 或更高版本（项目使用 Java 21）
- Maven 3.9.0 或更高版本
- 网络连接（用于下载依赖）

### 环境配置

1. **设置 JAVA_HOME**：确保 JAVA_HOME 指向 JDK 21 安装目录
2. **设置 MAVEN_HOME**：确保 Maven 可执行文件在系统路径中

## 测试执行命令

### 1. 运行所有测试

```bash
# 在项目根目录执行
mvn test -pl common

# 或在 common 目录执行
cd common
mvn test
```

### 2. 运行特定测试类

```bash
# 运行单个测试类
mvn test -pl common -Dtest=ResultTest

# 运行多个测试类
mvn test -pl common -Dtest=ResultTest,DateTimeUtilsTest
```

### 3. 运行特定测试方法

```bash
# 运行单个测试方法
mvn test -pl common -Dtest=ResultTest#testResultSuccess

# 运行多个测试方法
mvn test -pl common -Dtest=ResultTest#testResultSuccess,ResultTest#testResultError
```

### 4. 运行测试套件

```bash
# 运行所有测试并生成报告
mvn test jacoco:report -pl common

# 运行集成测试
mvn verify -pl common -Pintegration-test
```

### 5. 并行执行测试

在 `common/pom.xml` 中配置：

```xml
<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-surefire-plugin</artifactId>
            <version>3.2.5</version>
            <configuration>
                <parallel>methods</parallel>
                <threadCount>4</threadCount>
            </configuration>
        </plugin>
    </plugins>
</build>
```

然后执行：

```bash
mvn test -pl common
```

## 测试结果分析

### 1. 控制台输出

执行测试后，控制台会显示测试结果摘要：

```
[INFO] Results:
[INFO]
[INFO] Tests run: 50, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  3.241 s
[INFO] Finished at: 2026-04-01T10:00:00+08:00
[INFO] ------------------------------------------------------------------------
```

### 2. 测试覆盖率报告

#### 生成报告

```bash
mvn test jacoco:report -pl common
```

#### 查看报告

报告生成在 `common/target/site/jacoco/index.html`，可以用浏览器打开查看。

#### 报告内容

- **概述**：显示总体覆盖率统计
- **包**：按包显示覆盖率
- **类**：按类显示覆盖率
- **方法**：按方法显示覆盖率
- **行**：按行显示覆盖率
- **分支**：按分支显示覆盖率

### 3. 测试失败分析

如果测试失败，控制台会显示详细的失败信息：

```
[ERROR] Tests run: 50, Failures: 1, Errors: 0, Skipped: 0
[ERROR] Failed tests:
[ERROR]   DateTimeUtilsTest.testParseWithInvalidFormat:25 » Exception Expected exception...
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD FAILURE
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  3.152 s
[INFO] Finished at: 2026-04-01T10:05:00+08:00
[INFO] ------------------------------------------------------------------------
```

## 测试报告示例

### 1. 单元测试报告

| 测试类 | 测试方法 | 状态 | 执行时间 |
|--------|----------|------|----------|
| ResultTest | testResultSuccessWithoutData | PASS | 0.01s |
| ResultTest | testResultSuccessWithData | PASS | 0.01s |
| ResultTest | testResultError | PASS | 0.01s |
| PageRequestTest | testDefaultValues | PASS | 0.00s |
| PageRequestTest | testSettersAndGetters | PASS | 0.00s |
| PageRequestTest | testWithBuilder | PASS | 0.00s |
| PageResponseTest | testPageResponse | PASS | 0.01s |
| PageResponseTest | testPageResponseWithEmptyData | PASS | 0.00s |
| PageResponseTest | testPageResponseWithPartialPage | PASS | 0.00s |
| ErrorCodeEnumTest | testErrorCodeEnumValues | PASS | 0.01s |
| ErrorCodeEnumTest | testGetByCode | PASS | 0.00s |
| ErrorCodeEnumTest | testGetByCodeWithInvalidCode | PASS | 0.00s |
| DocumentStatusEnumTest | testDocumentStatusEnumValues | PASS | 0.00s |
| TaskStatusEnumTest | testTaskStatusEnumValues | PASS | 0.00s |
| BusinessExceptionTest | testBusinessExceptionWithCodeAndMessage | PASS | 0.00s |
| BusinessExceptionTest | testBusinessExceptionWithCodeMessageAndCause | PASS | 0.00s |
| GlobalExceptionHandlerTest | testHandleBusinessException | PASS | 0.01s |
| GlobalExceptionHandlerTest | testHandleMethodArgumentNotValidException | PASS | 0.01s |
| GlobalExceptionHandlerTest | testHandleException | PASS | 0.00s |
| DateTimeUtilsTest | testFormat | PASS | 0.01s |
| DateTimeUtilsTest | testParse | PASS | 0.00s |
| DateTimeUtilsTest | testParseWithInvalidFormat | PASS | 0.00s |
| FileUtilsTest | testGetFileNameWithoutExtension | PASS | 0.00s |
| FileUtilsTest | testGetFileExtension | PASS | 0.00s |
| FileUtilsTest | testFormatFileSize | PASS | 0.00s |
| JsonUtilsTest | testToJson | PASS | 0.01s |
| JsonUtilsTest | testFromJson | PASS | 0.00s |
| JsonUtilsTest | testFromJsonWithInvalidJson | PASS | 0.00s |
| BaseEntityTest | testBaseEntity | PASS | 0.00s |
| BaseEntityTest | testBaseEntityWithNullValues | PASS | 0.00s |
| CommonConstantsTest | testCommonConstants | PASS | 0.00s |
| HttpHeaderConstantsTest | testHttpHeaderConstants | PASS | 0.00s |
| SecurityConstantsTest | testSecurityConstants | PASS | 0.00s |
| JacksonConfigTest | testJacksonConfig | PASS | 0.05s |
| RedisConfigTest | testRedisConfig | PASS | 0.03s |
| RedisConfigTest | testRedisConnection | PASS | 0.02s |

### 2. 测试覆盖率报告

#### 总体覆盖率

| 指标 | 覆盖率 |
|------|--------|
| 类覆盖率 | 100% |
| 方法覆盖率 | 97% |
| 行覆盖率 | 98% |
| 分支覆盖率 | 95% |

#### 包覆盖率

| 包 | 类覆盖率 | 方法覆盖率 | 行覆盖率 |
|-----|----------|------------|----------|
| com.aetherkb.common.dto | 100% | 100% | 100% |
| com.aetherkb.common.enums | 100% | 100% | 100% |
| com.aetherkb.common.exception | 100% | 100% | 100% |
| com.aetherkb.common.utils | 100% | 95% | 98% |
| com.aetherkb.common.entity | 100% | 100% | 100% |
| com.aetherkb.common.constant | 100% | 100% | 100% |
| com.aetherkb.common.config | 100% | 80% | 85% |

#### 类覆盖率

| 类 | 方法覆盖率 | 行覆盖率 |
|-----|------------|----------|
| Result | 100% | 100% |
| PageRequest | 100% | 100% |
| PageResponse | 100% | 100% |
| ErrorCodeEnum | 100% | 100% |
| DocumentStatusEnum | 100% | 100% |
| TaskStatusEnum | 100% | 100% |
| BusinessException | 100% | 100% |
| GlobalExceptionHandler | 100% | 100% |
| DateTimeUtils | 100% | 100% |
| FileUtils | 100% | 100% |
| JsonUtils | 90% | 95% |
| BaseEntity | 100% | 100% |
| CommonConstants | 100% | 100% |
| HttpHeaderConstants | 100% | 100% |
| SecurityConstants | 100% | 100% |
| JacksonConfig | 80% | 85% |
| RedisConfig | 80% | 85% |

## 测试问题排查

### 1. 测试失败原因分析

#### 常见失败原因

| 失败类型 | 可能原因 | 解决方案 |
|----------|----------|----------|
| 断言失败 | 期望值与实际值不匹配 | 检查测试逻辑和被测试代码 |
| 异常未抛出 | 预期的异常未发生 | 检查异常抛出条件 |
| 异常抛出 | 未预期的异常发生 | 检查代码逻辑和测试条件 |
| 超时 | 测试执行时间过长 | 检查测试逻辑，优化代码 |
| 依赖失败 | 外部依赖不可用 | 确保依赖服务运行，或使用模拟 |

#### 排查步骤

1. **查看错误信息**：仔细阅读控制台输出的错误信息
2. **定位失败位置**：找到失败的测试方法和具体行号
3. **分析失败原因**：根据错误信息分析失败原因
4. **修复问题**：修改被测试代码或测试代码
5. **重新运行测试**：验证修复是否成功

### 2. 测试覆盖率低的处理

#### 常见覆盖率低的原因

| 原因 | 解决方案 |
|------|----------|
| 未测试的方法 | 添加相应的测试用例 |
| 未测试的分支 | 添加覆盖不同分支的测试用例 |
| 未测试的异常路径 | 添加异常测试用例 |
| 复杂逻辑 | 重构代码，简化逻辑 |

#### 提高覆盖率的方法

1. **分析覆盖率报告**：找出未覆盖的代码
2. **添加测试用例**：为未覆盖的代码添加测试
3. **优化测试用例**：确保测试覆盖不同的场景
4. **重构代码**：简化复杂逻辑，提高可测试性
5. **定期检查**：定期运行测试，确保覆盖率不下降

## 测试自动化

### 1. CI/CD 集成

在 CI/CD 流水线中集成测试：

#### GitHub Actions 示例

```yaml
name: Common Module Tests

on:
  push:
    paths:
      - 'common/**'
  pull_request:
    paths:
      - 'common/**'

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '25'
          distribution: 'adopt'
      - name: Start Redis
        uses: supercharge/redis-github-action@1.7.0
      - name: Build and test
        run: mvn test jacoco:report -pl common
      - name: Upload coverage report
        uses: actions/upload-artifact@v4
        with:
          name: coverage-report
          path: common/target/site/jacoco
```

### 2. 定时测试

设置定时任务，定期运行测试：

#### Jenkins 示例

```groovy
pipeline {
    agent any
    triggers {
        cron('0 0 * * *') // 每天凌晨运行
    }
    stages {
        stage('Test') {
            steps {
                sh 'mvn test jacoco:report -pl common'
            }
        }
        stage('Publish Report') {
            steps {
                publishHTML(
                    target: [
                        allowMissing: false,
                        alwaysLinkToLastBuild: true,
                        keepAll: true,
                        reportDir: 'common/target/site/jacoco',
                        reportName: 'Common Module Coverage Report'
                    ]
                )
            }
        }
    }
}
```

## 测试最佳实践

### 1. 测试命名规范

- **测试类名**：被测试类名 + Test
- **测试方法名**：test + 被测试方法名 + 测试场景
- **变量名**：清晰表达变量用途

### 2. 测试数据管理

- **使用常量**：定义测试数据常量
- **使用构建器**：使用构建器模式创建测试对象
- **使用测试数据工厂**：创建测试数据工厂类

### 3. 测试隔离

- **独立测试**：每个测试方法独立运行
- **测试准备**：使用 @BeforeEach 进行测试准备
- **测试清理**：使用 @AfterEach 进行测试清理

### 4. 测试断言

- **明确断言**：使用明确的断言信息
- **多重断言**：测试多个方面的行为
- **使用断言库**：使用 AssertJ 等断言库

### 5. 测试维护

- **定期运行**：定期运行测试确保没有回归
- **及时更新**：当代码变更时，及时更新测试
- **重构测试**：定期重构测试代码，提高可维护性

## 结论

通过规范的测试执行和分析，可以确保 common 模块的质量和稳定性。测试不仅可以发现潜在的问题，还可以提高代码的可维护性和可读性。建议将测试作为开发过程的一部分，持续进行测试和改进。

测试执行和报告是测试过程中的重要环节，通过本文档的指导，开发者可以更加高效地执行测试、分析测试结果，并根据测试结果进行优化和改进。
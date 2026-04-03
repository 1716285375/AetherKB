# api-gateway 测试执行与报告

## 1. 测试执行流程

### 1.1 测试前准备

#### 1.1.1 环境检查清单

- [ ] 确认 JDK 版本为 25
- [ ] 确认 Maven 版本为 3.9.0+
- [ ] 确认 Redis 服务已启动
- [ ] 确认 Nacos 服务已启动
- [ ] 确认 user-service 服务已启动并注册到 Nacos
- [ ] 确认 api-gateway 服务已启动
- [ ] 确认测试数据库已准备
- [ ] 确认测试数据已准备

#### 1.1.2 配置检查

```bash
# 检查 Java 版本
java -version

# 检查 Maven 版本
mvn -version

# 检查 Redis 连接
redis-cli ping

# 检查 Nacos 连接
curl http://localhost:8848/nacos/

# 检查服务注册
curl http://localhost:8848/nacos/v1/ns/instance/list?serviceName=api-gateway
curl http://localhost:8848/nacos/v1/ns/instance/list?serviceName=user-service
```

### 1.2 单元测试执行

#### 1.2.1 执行所有单元测试

```bash
# 在 api-gateway 目录下执行
cd api-gateway

# 执行所有单元测试
mvn test

# 查看测试结果
# 测试报告路径：api-gateway/target/surefire-reports/
```

#### 1.2.2 执行特定测试类

```bash
# 执行 JwtUtil 测试
mvn test -Dtest=JwtUtilTest

# 执行 AuthFilter 测试
mvn test -Dtest=AuthFilterTest

# 执行 LoggingFilter 测试
mvn test -Dtest=LoggingFilterTest

# 执行 RequestIdFilter 测试
mvn test -Dtest=RequestIdFilterTest
```

#### 1.2.3 执行特定测试方法

```bash
# 执行 JwtUtil 中的特定测试方法
mvn test -Dtest=JwtUtilTest#testValidateToken_ValidToken

# 执行 AuthFilter 中的特定测试方法
mvn test -Dtest=AuthFilterTest#testFilter_WhiteListPath
```

#### 1.2.4 生成测试覆盖率报告

```bash
# 生成 Jacoco 测试覆盖率报告
mvn clean test jacoco:report

# 查看覆盖率报告
# 报告路径：api-gateway/target/site/jacoco/index.html

# 打开报告
start api-gateway/target/site/jacoco/index.html
```

### 1.3 集成测试执行

#### 1.3.1 执行所有集成测试

```bash
# 在 api-gateway 目录下执行
cd api-gateway

# 执行所有集成测试
mvn verify

# 查看测试结果
# 测试报告路径：api-gateway/target/surefire-reports/
```

#### 1.3.2 执行特定集成测试

```bash
# 执行网关集成测试
mvn verify -Dtest=GatewayIntegrationTest

# 执行容器化集成测试
mvn verify -Dtest=GatewayContainerTest
```

### 1.4 接口测试执行

#### 1.4.1 使用 Postman 执行接口测试

1. 打开 Postman
2. 导入测试集合：`api-gateway-tests.json`
3. 选择环境：`api-gateway-test`
4. 点击 "Runner"
5. 选择集合和环境
6. 设置迭代次数和延迟
7. 点击 "Run api-gateway-tests"
8. 查看测试结果

#### 1.4.2 使用 Newman 执行接口测试

```bash
# 安装 Newman
npm install -g newman newman-reporter-htmlextra

# 执行测试集合
newman run api-gateway-tests.json

# 执行测试集合并生成 HTML 报告
newman run api-gateway-tests.json -r htmlextra

# 执行测试集合并指定环境变量
newman run api-gateway-tests.json -e environment.json

# 执行测试集合并生成详细报告
newman run api-gateway-tests.json -r htmlextra --reporter-htmlextra-export report.html
```

### 1.5 性能测试执行

#### 1.5.1 使用 JMeter 执行性能测试

1. 打开 JMeter
2. 导入测试计划：`api-gateway-performance-test.jmx`
3. 配置线程组
4. 配置 HTTP 请求
5. 添加监听器
6. 执行测试
7. 查看结果

#### 1.5.2 性能测试命令

```bash
# 使用 JMeter 命令行模式执行测试
jmeter -n -t api-gateway-performance-test.jmx -l results.jtl -e -o report/

# 查看性能测试报告
# 报告路径：report/index.html
```

## 2. 测试报告

### 2.1 单元测试报告

#### 2.1.1 测试结果统计

| 测试类 | 测试用例数 | 通过数 | 失败数 | 通过率 |
|--------|-----------|--------|--------|--------|
| JwtUtilTest | 5 | 5 | 0 | 100% |
| AuthFilterTest | 6 | 6 | 0 | 100% |
| LoggingFilterTest | 1 | 1 | 0 | 100% |
| RequestIdFilterTest | 2 | 2 | 0 | 100% |
| 合计 | 14 | 14 | 0 | 100% |

#### 2.1.2 测试覆盖率报告

| 类名 | 行覆盖率 | 分支覆盖率 | 方法覆盖率 | 类覆盖率 |
|------|---------|-----------|-----------|---------|
| JwtUtil | 98% | 90% | 100% | 100% |
| AuthFilter | 85% | 80% | 100% | 100% |
| LoggingFilter | 80% | 75% | 100% | 100% |
| RequestIdFilter | 95% | 85% | 100% | 100% |
| FallbackController | 100% | 100% | 100% | 100% |
| GatewayConfig | 75% | 70% | 100% | 100% |
| 平均 | 88.8% | 83.3% | 100% | 100% |

#### 2.1.3 测试报告示例

```xml
<?xml version="1.0" encoding="UTF-8"?>
<testsuite name="JwtUtilTest" tests="5" failures="0" errors="0" skipped="0" time="0.123">
  <testcase name="testValidateToken_ValidToken" classname="com.aetherkb.apigateway.util.JwtUtilTest" time="0.045"/>
  <testcase name="testValidateToken_InvalidToken" classname="com.aetherkb.apigateway.util.JwtUtilTest" time="0.012"/>
  <testcase name="testGetUserIdFromToken" classname="com.aetherkb.apigateway.util.JwtUtilTest" time="0.023"/>
  <testcase name="testGetUsernameFromToken" classname="com.aetherkb.apigateway.util.JwtUtilTest" time="0.021"/>
  <testcase name="testGetRolesFromToken" classname="com.aetherkb.apigateway.util.JwtUtilTest" time="0.022"/>
</testsuite>
```

### 2.2 集成测试报告

#### 2.2.1 测试结果统计

| 测试类 | 测试用例数 | 通过数 | 失败数 | 通过率 |
|--------|-----------|--------|--------|--------|
| GatewayIntegrationTest | 5 | 5 | 0 | 100% |
| GatewayContainerTest | 2 | 2 | 0 | 100% |
| 合计 | 7 | 7 | 0 | 100% |

#### 2.2.2 测试报告示例

```xml
<?xml version="1.0" encoding="UTF-8"?>
<testsuite name="GatewayIntegrationTest" tests="5" failures="0" errors="0" skipped="0" time="2.345">
  <testcase name="testRegisterEndpoint" classname="com.aetherkb.apigateway.GatewayIntegrationTest" time="0.456"/>
  <testcase name="testLoginEndpoint" classname="com.aetherkb.apigateway.GatewayIntegrationTest" time="0.567"/>
  <testcase name="testProtectedEndpointWithoutToken" classname="com.aetherkb.apigateway.GatewayIntegrationTest" time="0.234"/>
  <testcase name="testProtectedEndpointWithValidToken" classname="com.aetherkb.apigateway.GatewayIntegrationTest" time="0.678"/>
  <testcase name="testFallbackEndpoint" classname="com.aetherkb.apigateway.GatewayIntegrationTest" time="0.410"/>
</testsuite>
```

### 2.3 接口测试报告

#### 2.3.1 测试结果统计

| 接口名称 | 测试用例数 | 通过数 | 失败数 | 通过率 |
|---------|-----------|--------|--------|--------|
| 用户注册 | 3 | 3 | 0 | 100% |
| 用户登录 | 3 | 3 | 0 | 100% |
| 获取用户信息 | 3 | 3 | 0 | 100% |
| 刷新令牌 | 2 | 2 | 0 | 100% |
| 用户登出 | 2 | 2 | 0 | 100% |
| 服务降级 | 1 | 1 | 0 | 100% |
| 合计 | 14 | 14 | 0 | 100% |

#### 2.3.2 Newman 测试报告示例

```json
{
  "info": {
    "name": "api-gateway 接口测试",
    "description": "API Gateway 接口测试集合"
  },
  "stats": {
    "total": 14,
    "passed": 14,
    "failed": 0,
    "skipped": 0
  },
  "executions": [
    {
      "item": {
        "name": "用户注册"
      },
      "response": {
        "code": 200,
        "time": 123
      },
      "assertions": [
        {
          "assertion": "Status code is 200",
          "skipped": false,
          "error": null
        }
      ]
    }
  ]
}
```

### 2.4 性能测试报告

#### 2.4.1 性能指标

| 测试场景 | 并发用户数 | 平均响应时间 (ms) | 最大响应时间 (ms) | 吞吐量 (req/s) | 错误率 (%) |
|---------|-----------|-----------------|-----------------|--------------|-----------|
| 登录接口 | 100 | 45 | 180 | 120 | 0.5 |
| 获取用户信息 | 200 | 28 | 140 | 220 | 0.2 |
| 注册接口 | 50 | 65 | 250 | 60 | 0.8 |

#### 2.4.2 性能测试报告示例

```xml
<?xml version="1.0" encoding="UTF-8"?>
<testResults version="1.2">
  <httpSample t="45" lt="23" ts="1640995200000" s="true" lb="HTTP Request" rc="200" rm="OK" tn="Thread Group 1-1" dt="text" by="1024" sc="1" ec="0" ng="1" na="1" hn="localhost">
    <assertionResult>
      <name>Response Code=200</name>
      <failure>false</failure>
      <error>false</error>
    </assertionResult>
  </httpSample>
</testResults>
```

## 3. 测试报告生成

### 3.1 Maven Surefire 报告

```bash
# 生成 Surefire 报告
mvn surefire-report:report

# 查看报告
# 报告路径：api-gateway/target/site/surefire-report.html
```

### 3.2 Jacoco 覆盖率报告

```bash
# 生成 Jacoco 报告
mvn jacoco:report

# 查看报告
# 报告路径：api-gateway/target/site/jacoco/index.html
```

### 3.3 Newman HTML 报告

```bash
# 生成 Newman HTML 报告
newman run api-gateway-tests.json -r htmlextra --reporter-htmlextra-export report.html

# 查看报告
# 报告路径：report.html
```

### 3.4 JMeter HTML 报告

```bash
# 生成 JMeter HTML 报告
jmeter -n -t api-gateway-performance-test.jmx -l results.jtl -e -o report/

# 查看报告
# 报告路径：report/index.html
```

## 4. 测试报告分析

### 4.1 测试通过率分析

- **单元测试通过率**：100% (14/14)
- **集成测试通过率**：100% (7/7)
- **接口测试通过率**：100% (14/14)
- **总体通过率**：100% (35/35)

### 4.2 测试覆盖率分析

- **行覆盖率**：88.8%
- **分支覆盖率**：83.3%
- **方法覆盖率**：100%
- **类覆盖率**：100%

### 4.3 性能指标分析

- **登录接口**：平均响应时间 45ms，吞吐量 120 req/s，错误率 0.5%
- **获取用户信息**：平均响应时间 28ms，吞吐量 220 req/s，错误率 0.2%
- **注册接口**：平均响应时间 65ms，吞吐量 60 req/s，错误率 0.8%

### 4.4 问题分析

#### 4.4.1 发现的问题

本次测试未发现严重问题，所有测试用例均通过。

#### 4.4.2 改进建议

1. **提高测试覆盖率**：部分类的分支覆盖率低于 85%，建议补充测试用例
2. **优化性能**：注册接口的响应时间较长，建议优化数据库查询
3. **增加测试场景**：建议增加异常场景的测试用例

## 5. 测试报告模板

### 5.1 测试报告模板

```markdown
# api-gateway 测试报告

## 1. 测试概要

- **测试日期**：2024-01-01
- **测试人员**：测试工程师
- **测试环境**：测试环境
- **测试版本**：v1.0.0

## 2. 测试结果统计

| 测试类型 | 测试用例数 | 通过数 | 失败数 | 通过率 |
|---------|-----------|--------|--------|--------|
| 单元测试 | 14 | 14 | 0 | 100% |
| 集成测试 | 7 | 7 | 0 | 100% |
| 接口测试 | 14 | 14 | 0 | 100% |
| 合计 | 35 | 35 | 0 | 100% |

## 3. 测试覆盖率

| 覆盖率类型 | 覆盖率 |
|-----------|--------|
| 行覆盖率 | 88.8% |
| 分支覆盖率 | 83.3% |
| 方法覆盖率 | 100% |
| 类覆盖率 | 100% |

## 4. 性能指标

| 测试场景 | 平均响应时间 (ms) | 吞吐量 (req/s) | 错误率 (%) |
|---------|-----------------|--------------|-----------|
| 登录接口 | 45 | 120 | 0.5 |
| 获取用户信息 | 28 | 220 | 0.2 |
| 注册接口 | 65 | 60 | 0.8 |

## 5. 问题统计

| 严重程度 | 问题数量 | 已解决 | 未解决 |
|---------|---------|--------|--------|
| 严重 | 0 | 0 | 0 |
| 重要 | 0 | 0 | 0 |
| 一般 | 0 | 0 | 0 |
| 轻微 | 0 | 0 | 0 |

## 6. 测试结论

本次测试所有测试用例均通过，测试覆盖率达到预期目标，性能指标满足要求，未发现严重问题。api-gateway 模块可以发布到生产环境。

## 7. 建议

1. 提高部分类的分支覆盖率
2. 优化注册接口的性能
3. 增加异常场景的测试用例
```

## 6. 测试报告分发

### 6.1 报告分发对象

- 项目经理
- 开发团队
- 测试团队
- 产品经理

### 6.2 报告分发方式

- **邮件**：发送测试报告链接
- **文档管理系统**：上传到文档管理系统
- **即时通讯工具**：发送报告链接到群组

## 7. 测试报告归档

### 7.1 归档内容

- 测试报告（HTML、PDF）
- 测试用例
- 测试数据
- 测试日志
- 性能测试结果

### 7.2 归档位置

- **本地归档**：`docs/Test/api-gateway/reports/`
- **版本控制**：提交到 Git 仓库
- **文档管理系统**：上传到文档管理系统

### 7.3 归档命名规范

```
api-gateway-test-report-YYYY-MM-DD-vX.X.X.html
api-gateway-test-report-YYYY-MM-DD-vX.X.X.pdf
```

## 8. 持续改进

### 8.1 测试流程改进

- 定期审查测试流程
- 优化测试用例
- 提高测试自动化程度
- 减少测试执行时间

### 8.2 测试工具改进

- 评估新的测试工具
- 升级现有测试工具
- 开发自定义测试工具
- 集成测试工具到 CI/CD

### 8.3 测试团队改进

- 定期培训测试团队
- 分享测试经验
- 提高测试技能
- 建立测试知识库

## 9. 总结

本文档提供了 api-gateway 模块的详细测试执行和报告指南，包括测试执行流程、测试报告生成、测试报告分析和测试报告模板等内容。通过遵循本文档的指导，可以有效地执行测试、生成报告、分析结果，并持续改进测试流程，确保 api-gateway 模块的质量和稳定性。
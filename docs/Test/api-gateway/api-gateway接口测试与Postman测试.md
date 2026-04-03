# api-gateway 接口测试与 Postman 测试

## 1. 接口测试概述

### 1.1 测试目标
- 验证网关接口的功能正确性
- 验证接口的输入输出是否符合预期
- 验证接口的错误处理是否正确
- 验证接口的性能是否满足要求

### 1.2 测试工具
- **Postman**：接口测试工具
- **Apifox**：接口管理和测试工具
- **curl**：命令行接口测试工具

### 1.3 测试环境
- **网关地址**：http://localhost:8080
- **Nacos 地址**：localhost:8848
- **Redis 地址**：localhost:6379
- **user-service 地址**：http://localhost:8081

## 2. Postman 环境配置

### 2.1 创建环境变量

在 Postman 中创建环境变量，方便管理不同环境的配置：

```json
{
  "gateway_url": "http://localhost:8080",
  "nacos_url": "localhost:8848",
  "redis_url": "localhost:6379",
  "user_service_url": "http://localhost:8081"
}
```

### 2.2 创建全局变量

在 Postman 中创建全局变量，用于存储测试过程中需要共享的数据：

```json
{
  "access_token": "",
  "refresh_token": "",
  "user_id": ""
}
```

## 3. 接口测试用例

### 3.1 用户注册接口

#### 接口信息
- **接口名称**：用户注册
- **请求方法**：POST
- **请求路径**：/api/user/register
- **Content-Type**：application/json

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| username | String | 是 | 用户名 |
| password | String | 是 | 密码 |
| email | String | 是 | 邮箱 |

#### 请求示例

```json
{
  "username": "testuser",
  "password": "password123",
  "email": "test@example.com"
}
```

#### 响应示例

```json
{
  "code": 200,
  "message": "注册成功",
  "data": {
    "id": 1,
    "username": "testuser",
    "email": "test@example.com",
    "status": 1,
    "createTime": "2024-01-01T00:00:00",
    "updateTime": "2024-01-01T00:00:00"
  }
}
```

#### Postman 测试步骤

1. 创建 POST 请求
2. 设置 URL：`{{gateway_url}}/api/user/register`
3. 设置请求头：`Content-Type: application/json`
4. 设置请求体：
   ```json
   {
     "username": "testuser",
     "password": "password123",
     "email": "test@example.com"
   }
   ```
5. 发送请求
6. 验证响应状态码为 200
7. 验证响应数据包含用户信息

#### Postman 测试脚本

```javascript
// 验证响应状态码
pm.test("Status code is 200", function () {
    pm.response.to.have.status(200);
});

// 验证响应数据
pm.test("Response has correct structure", function () {
    var jsonData = pm.response.json();
    pm.expect(jsonData.code).to.eql(200);
    pm.expect(jsonData.message).to.eql("注册成功");
    pm.expect(jsonData.data).to.have.property("id");
    pm.expect(jsonData.data).to.have.property("username");
    pm.expect(jsonData.data).to.have.property("email");
});

// 保存用户 ID 到环境变量
pm.test("Save user ID", function () {
    var jsonData = pm.response.json();
    pm.environment.set("user_id", jsonData.data.id);
});
```

### 3.2 用户登录接口

#### 接口信息
- **接口名称**：用户登录
- **请求方法**：POST
- **请求路径**：/api/user/login
- **Content-Type**：application/json

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| username | String | 是 | 用户名 |
| password | String | 是 | 密码 |

#### 请求示例

```json
{
  "username": "testuser",
  "password": "password123"
}
```

#### 响应示例

```json
{
  "code": 200,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "user": {
      "id": 1,
      "username": "testuser",
      "email": "test@example.com",
      "status": 1
    }
  }
}
```

#### Postman 测试步骤

1. 创建 POST 请求
2. 设置 URL：`{{gateway_url}}/api/user/login`
3. 设置请求头：`Content-Type: application/json`
4. 设置请求体：
   ```json
   {
     "username": "testuser",
     "password": "password123"
   }
   ```
5. 发送请求
6. 验证响应状态码为 200
7. 验证响应数据包含令牌和用户信息
8. 保存令牌到环境变量

#### Postman 测试脚本

```javascript
// 验证响应状态码
pm.test("Status code is 200", function () {
    pm.response.to.have.status(200);
});

// 验证响应数据
pm.test("Response has correct structure", function () {
    var jsonData = pm.response.json();
    pm.expect(jsonData.code).to.eql(200);
    pm.expect(jsonData.message).to.eql("登录成功");
    pm.expect(jsonData.data).to.have.property("token");
    pm.expect(jsonData.data).to.have.property("refreshToken");
    pm.expect(jsonData.data).to.have.property("user");
});

// 保存令牌到环境变量
pm.test("Save tokens", function () {
    var jsonData = pm.response.json();
    pm.environment.set("access_token", jsonData.data.token);
    pm.environment.set("refresh_token", jsonData.data.refreshToken);
});
```

### 3.3 获取用户信息接口

#### 接口信息
- **接口名称**：获取用户信息
- **请求方法**：GET
- **请求路径**：/api/user/info
- **需要认证**：是

#### 请求头

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| Authorization | String | 是 | Bearer Token |

#### 响应示例

```json
{
  "code": 200,
  "message": "获取成功",
  "data": {
    "id": 1,
    "username": "testuser",
    "email": "test@example.com",
    "status": 1,
    "createTime": "2024-01-01T00:00:00",
    "updateTime": "2024-01-01T00:00:00"
  }
}
```

#### Postman 测试步骤

1. 创建 GET 请求
2. 设置 URL：`{{gateway_url}}/api/user/info`
3. 设置请求头：`Authorization: Bearer {{access_token}}`
4. 发送请求
5. 验证响应状态码为 200
6. 验证响应数据包含用户信息

#### Postman 测试脚本

```javascript
// 验证响应状态码
pm.test("Status code is 200", function () {
    pm.response.to.have.status(200);
});

// 验证响应数据
pm.test("Response has correct structure", function () {
    var jsonData = pm.response.json();
    pm.expect(jsonData.code).to.eql(200);
    pm.expect(jsonData.message).to.eql("获取成功");
    pm.expect(jsonData.data).to.have.property("id");
    pm.expect(jsonData.data).to.have.property("username");
    pm.expect(jsonData.data).to.have.property("email");
});
```

### 3.4 刷新令牌接口

#### 接口信息
- **接口名称**：刷新令牌
- **请求方法**：POST
- **请求路径**：/api/user/refresh
- **Content-Type**：application/json

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| refreshToken | String | 是 | 刷新令牌 |

#### 请求示例

```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

#### 响应示例

```json
{
  "code": 200,
  "message": "刷新成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
  }
}
```

#### Postman 测试步骤

1. 创建 POST 请求
2. 设置 URL：`{{gateway_url}}/api/user/refresh`
3. 设置请求头：`Content-Type: application/json`
4. 设置请求体：
   ```json
   {
     "refreshToken": "{{refresh_token}}"
   }
   ```
5. 发送请求
6. 验证响应状态码为 200
7. 验证响应数据包含新的令牌
8. 更新环境变量中的令牌

#### Postman 测试脚本

```javascript
// 验证响应状态码
pm.test("Status code is 200", function () {
    pm.response.to.have.status(200);
});

// 验证响应数据
pm.test("Response has correct structure", function () {
    var jsonData = pm.response.json();
    pm.expect(jsonData.code).to.eql(200);
    pm.expect(jsonData.message).to.eql("刷新成功");
    pm.expect(jsonData.data).to.have.property("token");
    pm.expect(jsonData.data).to.have.property("refreshToken");
});

// 更新令牌
pm.test("Update tokens", function () {
    var jsonData = pm.response.json();
    pm.environment.set("access_token", jsonData.data.token);
    pm.environment.set("refresh_token", jsonData.data.refreshToken);
});
```

### 3.5 用户登出接口

#### 接口信息
- **接口名称**：用户登出
- **请求方法**：POST
- **请求路径**：/api/user/logout
- **需要认证**：是

#### 请求头

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| Authorization | String | 是 | Bearer Token |

#### 响应示例

```json
{
  "code": 200,
  "message": "登出成功",
  "data": null
}
```

#### Postman 测试步骤

1. 创建 POST 请求
2. 设置 URL：`{{gateway_url}}/api/user/logout`
3. 设置请求头：`Authorization: Bearer {{access_token}}`
4. 发送请求
5. 验证响应状态码为 200
6. 验证响应数据
7. 使用相同的令牌再次访问受保护接口，验证令牌是否失效

#### Postman 测试脚本

```javascript
// 验证响应状态码
pm.test("Status code is 200", function () {
    pm.response.to.have.status(200);
});

// 验证响应数据
pm.test("Response has correct structure", function () {
    var jsonData = pm.response.json();
    pm.expect(jsonData.code).to.eql(200);
    pm.expect(jsonData.message).to.eql("登出成功");
});
```

### 3.6 服务降级接口

#### 接口信息
- **接口名称**：服务降级
- **请求方法**：GET
- **请求路径**：/fallback/{service}

#### 响应示例

```json
{
  "code": 503,
  "message": "Service unavailable: user",
  "data": null
}
```

#### Postman 测试步骤

1. 创建 GET 请求
2. 设置 URL：`{{gateway_url}}/fallback/user`
3. 发送请求
4. 验证响应状态码为 200
5. 验证响应数据

#### Postman 测试脚本

```javascript
// 验证响应状态码
pm.test("Status code is 200", function () {
    pm.response.to.have.status(200);
});

// 验证响应数据
pm.test("Response has correct structure", function () {
    var jsonData = pm.response.json();
    pm.expect(jsonData.code).to.eql(503);
    pm.expect(jsonData.message).to.include("Service unavailable");
});
```

## 4. Postman 集合

### 4.1 创建集合

在 Postman 中创建一个集合，包含所有接口测试用例：

1. 点击 "Collections" -> "New Collection"
2. 命名集合为 "api-gateway 接口测试"
3. 添加以下文件夹：
   - 用户管理
   - 认证授权
   - 服务降级

### 4.2 集合结构

```
api-gateway 接口测试
├── 用户管理
│   ├── 用户注册
│   ├── 获取用户信息
│   └── 用户登出
├── 认证授权
│   ├── 用户登录
│   └── 刷新令牌
└── 服务降级
    └── user-service 降级
```

### 4.3 集合变量

在集合级别设置变量，方便管理：

```json
{
  "gateway_url": "http://localhost:8080",
  "access_token": "",
  "refresh_token": "",
  "user_id": ""
}
```

## 5. 自动化测试

### 5.1 Newman 简介

Newman 是 Postman 的命令行工具，可以用于自动化执行 Postman 集合。

### 5.2 安装 Newman

```bash
# 安装 Newman
npm install -g newman

# 安装 Newman 报告器
npm install -g newman-reporter-html
npm install -g newman-reporter-htmlextra
```

### 5.3 导出集合

1. 在 Postman 中选择集合
2. 点击 "..." -> "Export"
3. 选择格式为 "Collection v2.1"
4. 保存为 `api-gateway-tests.json`

### 5.4 执行测试

```bash
# 执行集合
newman run api-gateway-tests.json

# 执行集合并生成 HTML 报告
newman run api-gateway-tests.json -r htmlextra

# 执行集合并指定环境变量
newman run api-gateway-tests.json -e environment.json

# 执行集合并生成详细报告
newman run api-gateway-tests.json -r htmlextra --reporter-htmlextra-export report.html
```

### 5.5 集成到 CI/CD

在 CI/CD 流程中集成 Newman 自动化测试：

```yaml
# .github/workflows/api-test.yml
name: API Gateway Tests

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
    
    - name: Set up Node.js
      uses: actions/setup-node@v2
      with:
        node-version: '16'
    
    - name: Install Newman
      run: npm install -g newman newman-reporter-htmlextra
    
    - name: Start services
      run: docker-compose up -d
    
    - name: Wait for services
      run: sleep 30
    
    - name: Run API tests
      run: newman run docs/Test/api-gateway/api-gateway-tests.json -r htmlextra
    
    - name: Upload test report
      uses: actions/upload-artifact@v2
      with:
        name: test-report
        path: newman/
```

## 6. 性能测试

### 6.1 使用 Postman 进行性能测试

Postman 本身不支持性能测试，但可以通过以下方式进行简单的性能测试：

1. 使用 Postman Runner
2. 设置迭代次数
3. 设置延迟时间
4. 查看响应时间统计

### 6.2 使用 JMeter 进行性能测试

对于更专业的性能测试，建议使用 JMeter：

1. 创建测试计划
2. 添加 HTTP 请求
3. 设置线程组
4. 添加监听器
5. 执行测试
6. 分析结果

## 7. 测试报告

### 7.1 Newman 报告

Newman 可以生成多种格式的报告：

- **HTML 报告**：使用 `newman-reporter-htmlextra` 生成
- **JSON 报告**：使用 `newman-reporter-json` 生成
- **JUnit 报告**：使用 `newman-reporter-junit` 生成

### 7.2 报告内容

测试报告应包含以下内容：

- 测试概要
- 测试环境
- 测试用例执行情况
- 测试结果统计
- 失败用例详情
- 性能指标
- 测试结论

## 8. 最佳实践

### 8.1 测试用例管理
- 使用集合和文件夹组织测试用例
- 使用环境变量管理不同环境的配置
- 使用全局变量共享测试数据
- 定期更新测试用例

### 8.2 测试数据管理
- 使用预定义的测试数据
- 避免使用生产数据
- 定期清理测试数据
- 使用数据驱动测试

### 8.3 测试执行
- 定期执行测试
- 集成到 CI/CD 流程
- 及时处理失败的测试用例
- 持续优化测试用例

## 9. 常见问题

### 9.1 令牌过期
- **问题**：测试过程中令牌过期
- **解决方案**：在测试前执行登录接口获取新令牌，或使用刷新令牌

### 9.2 环境变量未设置
- **问题**：环境变量未设置导致测试失败
- **解决方案**：在执行测试前确保环境变量已正确设置

### 9.3 服务不可用
- **问题**：测试过程中服务不可用
- **解决方案**：确保所有依赖服务已启动，或使用 Mock 服务

## 10. 总结

本文档提供了 api-gateway 模块的详细接口测试和 Postman 测试指南，包括测试用例、测试步骤、测试脚本、自动化测试和性能测试等内容。通过执行这些测试，可以全面验证 api-gateway 模块的接口功能和性能，确保其质量和稳定性。
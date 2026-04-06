# Knowledge Service 接口测试与 Postman 测试

## 1. API 接口清单

### 1.1 知识库管理接口

#### 创建知识库

- **接口路径**：POST /api/knowledge/base/create
- **请求头**：
  - X-User-Id: Long（必需）
  - Content-Type: application/json
- **请求体**：
```json
{
  "name": "知识库名称",
  "description": "知识库描述",
  "visibility": 1
}
```
- **响应**：
```json
{
  "code": 200,
  "message": "success",
  "data": 1
}
```

#### 查询知识库列表

- **接口路径**：GET /api/knowledge/base/list
- **请求头**：
  - X-User-Id: Long（必需）
- **查询参数**：
  - publicOnly: boolean（可选，默认 false）
- **响应**：
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "name": "知识库名称",
      "description": "描述",
      "ownerId": 1,
      "visibility": 1,
      "docCount": 10,
      "chunkCount": 100,
      "createTime": "2024-01-01T00:00:00"
    }
  ]
}
```

#### 查询知识库详情

- **接口路径**：GET /api/knowledge/base/{id}
- **请求头**：
  - X-User-Id: Long（必需）
- **路径参数**：
  - id: Long（知识库 ID）
- **响应**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "name": "知识库名称",
    "description": "描述",
    "ownerId": 1,
    "visibility": 1,
    "status": 1,
    "docCount": 10,
    "chunkCount": 100,
    "createTime": "2024-01-01T00:00:00",
    "updateTime": "2024-01-01T00:00:00"
  }
}
```

#### 删除知识库

- **接口路径**：DELETE /api/knowledge/base/{id}
- **请求头**：
  - X-User-Id: Long（必需）
- **路径参数**：
  - id: Long（知识库 ID）
- **响应**：
```json
{
  "code": 200,
  "message": "success",
  "data": true
}
```

### 1.2 文档管理接口

#### 上传文档

- **接口路径**：POST /api/knowledge/document/upload
- **请求头**：
  - X-User-Id: Long（必需）
  - Content-Type: multipart/form-data
- **表单参数**：
  - kbId: Long（知识库 ID）
  - file: MultipartFile（文件）
- **支持的文件类型**：pdf, doc, docx, xls, xlsx, txt, md, ppt, pptx
- **响应**：
```json
{
  "code": 200,
  "message": "success",
  "data": 1
}
```

#### 查询文档详情

- **接口路径**：GET /api/knowledge/document/{id}
- **请求头**：
  - X-User-Id: Long（必需）
- **路径参数**：
  - id: Long（文档 ID）
- **响应**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "kbId": 1,
    "name": "document.pdf",
    "fileSize": 1024000,
    "fileType": "pdf",
    "status": "COMPLETED",
    "uploadedBy": 1,
    "chunkCount": 50,
    "errorMessage": null,
    "createTime": "2024-01-01T00:00:00",
    "updateTime": "2024-01-01T00:00:00"
  }
}
```

#### 查询文档列表

- **接口路径**：GET /api/knowledge/document/list
- **请求头**：
  - X-User-Id: Long（必需）
- **查询参数**：
  - kbId: Long（知识库 ID，必需）
- **响应**：
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "kbId": 1,
      "name": "document.pdf",
      "fileSize": 1024000,
      "fileType": "pdf",
      "status": "COMPLETED",
      "uploadedBy": 1,
      "chunkCount": 50,
      "createTime": "2024-01-01T00:00:00"
    }
  ]
}
```

#### 删除文档

- **接口路径**：DELETE /api/knowledge/document/{id}
- **请求头**：
  - X-User-Id: Long（必需）
- **路径参数**：
  - id: Long（文档 ID）
- **响应**：
```json
{
  "code": 200,
  "message": "success",
  "data": true
}
```

## 2. Postman 集合配置

### 2.1 环境变量

在 Postman 中创建环境 "AetherKB-Knowledge-Service"：

```json
{
  "base_url": "http://localhost:8082",
  "user_id": "1",
  "kb_id": "",
  "doc_id": ""
}
```

### 2.2 集合结构

```
Knowledge Service API
├── 知识库管理
│   ├── 创建知识库
│   ├── 查询知识库列表
│   ├── 查询知识库详情
│   └── 删除知识库
└── 文档管理
    ├── 上传文档
    ├── 查询文档详情
    ├── 查询文档列表
    └── 删除文档
```

### 2.3 请求示例配置

#### 创建知识库

**Method**: POST  
**URL**: {{base_url}}/api/knowledge/base/create  
**Headers**:
- X-User-Id: {{user_id}}
- Content-Type: application/json

**Body** (raw JSON):
```json
{
  "name": "测试知识库",
  "description": "用于测试的知识库",
  "visibility": 1
}
```

**Tests**:
```javascript
pm.test("Status code is 200", function () {
    pm.response.to.have.status(200);
});

pm.test("Response has kb_id", function () {
    var jsonData = pm.response.json();
    pm.expect(jsonData.data).to.be.a('number');
    pm.environment.set("kb_id", jsonData.data);
});
```

#### 上传文档

**Method**: POST  
**URL**: {{base_url}}/api/knowledge/document/upload  
**Headers**:
- X-User-Id: {{user_id}}

**Body** (form-data):
- kbId: {{kb_id}}
- file: [选择文件]

**Tests**:
```javascript
pm.test("Status code is 200", function () {
    pm.response.to.have.status(200);
});

pm.test("Response has doc_id", function () {
    var jsonData = pm.response.json();
    pm.expect(jsonData.data).to.be.a('number');
    pm.environment.set("doc_id", jsonData.data);
});
```

## 3. 自动化测试脚本

### 3.1 Newman 命令行测试

安装 Newman：

```bash
npm install -g newman
```

运行测试集合：

```bash
newman run knowledge-service.postman_collection.json \
  -e knowledge-service.postman_environment.json \
  --reporters cli,junit \
  --reporter-junit-export test-results.xml
```

### 3.2 CI/CD 集成

在 GitHub Actions 中使用 Newman：

```yaml
- name: Run API Tests
  run: |
    npm install -g newman
    newman run docs/Test/knowledge-service/knowledge-service.postman_collection.json \
      -e docs/Test/knowledge-service/knowledge-service.postman_environment.json
```

## 4. cURL 测试示例

### 4.1 创建知识库

```bash
curl -X POST http://localhost:8082/api/knowledge/base/create \
  -H "X-User-Id: 1" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "技术文档",
    "description": "技术相关文档",
    "visibility": 1
  }'
```

### 4.2 上传文档

```bash
curl -X POST http://localhost:8082/api/knowledge/document/upload \
  -H "X-User-Id: 1" \
  -F "kbId=1" \
  -F "file=@/path/to/document.pdf"
```

### 4.3 查询文档列表

```bash
curl -X GET "http://localhost:8082/api/knowledge/document/list?kbId=1" \
  -H "X-User-Id: 1"
```

## 5. 错误码说明

| 错误码 | 说明 | 示例场景 |
|--------|------|----------|
| 200 | 成功 | 正常操作 |
| 400 | 请求参数错误 | 文件类型不支持、名称为空 |
| 403 | 权限不足 | 访问他人私有知识库 |
| 404 | 资源不存在 | 知识库或文档不存在 |
| 500 | 服务器内部错误 | 系统异常 |

## 6. 性能测试

### 6.1 使用 Apache Bench

测试知识库列表接口：

```bash
ab -n 1000 -c 10 \
  -H "X-User-Id: 1" \
  http://localhost:8082/api/knowledge/base/list
```

### 6.2 使用 JMeter

创建 JMeter 测试计划：

1. 添加线程组（100 用户，循环 10 次）
2. 添加 HTTP 请求采样器
3. 添加断言
4. 添加监听器查看结果

## 7. 接口版本管理

当前版本：v1

未来如有 Breaking Changes，通过 URL 路径区分：

- /api/v1/knowledge/base/create
- /api/v2/knowledge/base/create

## 8. 安全注意事项

### 8.1 身份验证

所有接口都需要 X-User-Id 请求头，由 API Gateway 透传。

### 8.2 输入验证

- 文件名长度限制
- 文件大小限制
- 文件类型白名单
- SQL 注入防护（MyBatis-Plus 自动处理）

### 8.3 速率限制

建议在 API Gateway 层配置限流策略：

- 单用户每秒最多 10 次请求
- 上传接口每分钟最多 20 次

## 9. 监控和日志

### 9.1 关键指标

- 接口响应时间
- 错误率
- 吞吐量
- 活跃用户数

### 9.2 日志记录

每个接口调用记录：

- 请求参数
- 用户 ID
- 响应时间
- 错误信息（如果有）

## 10. 常见问题

### 10.1 上传大文件超时

**解决方案**：
- 增加 Spring Boot 配置：spring.servlet.multipart.max-file-size
- 增加 Nginx 超时时间
- 考虑分片上传

### 10.2 文档状态一直为 PENDING

**排查步骤**：
1. 检查 RabbitMQ 是否运行
2. 查看消费者日志
3. 检查死信队列是否有消息
4. 验证 MinIO 连接

### 10.3 权限校验失败

**排查步骤**：
1. 确认 X-User-Id 是否正确传递
2. 检查知识库的 ownerId
3. 验证 visibility 设置

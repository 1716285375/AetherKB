# Chat Service 启动和测试指南

## 📋 启动前准备

### 1. 确保依赖服务已运行

在启动 chat-service 之前，请确保以下服务正在运行：

#### Nacos（服务注册中心）
```bash
# 如果未启动，请先启动 Nacos
cd nacos/bin
startup.cmd -m standalone  # Windows
```
访问：http://localhost:8848/nacos

#### MySQL（数据存储）
```bash
# 确保 MySQL 正在运行
docker ps | findstr mysql
# 或
net start MySQL80  # Windows
```

**创建必要的数据库表：**
```sql
-- 连接到 MySQL
mysql -u root -p

-- 使用数据库
USE aetherkb;

-- 创建会话表
CREATE TABLE IF NOT EXISTS conversation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(255),
    last_message TEXT,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 创建消息表
CREATE TABLE IF NOT EXISTS message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_conversation_id (conversation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### Redis（上下文缓存）
```bash
# 启动 Redis
docker run -d --name redis -p 6379:6379 redis:latest
# 或
redis-server
```

#### Elasticsearch（向量检索）
```bash
# 启动 Elasticsearch
docker run -d --name elasticsearch -p 9200:9200 -e "discovery.type=single-node" elasticsearch:8.11.0
```

**注意**：Elasticsearch 中需要有 `knowledge_chunks` 索引，这通常由 task-service 创建。如果只是测试 chat-service 的基本功能，可以暂时跳过，但检索功能会返回空结果。

---

## 🚀 启动 chat-service

### 方法 1：使用 Maven 启动

```bash
cd F:\MyProject\Java\AetherKB\chat-service
mvn spring-boot:run
```

### 方法 2：使用 IDE 启动

1. 打开 [ChatServiceApplication.java](src/main/java/com/aetherkb/chatservice/ChatServiceApplication.java)
2. 右键点击文件
3. 选择 "Run 'ChatServiceApplication'"

### 方法 3：打包后运行

```bash
cd F:\MyProject\Java\AetherKB\chat-service
mvn clean package -DskipTests
java -jar target/chat-service-1.0.0-SNAPSHOT.jar
```

---

## ✅ 验证服务启动

### 1. 检查控制台日志

看到以下日志表示启动成功：
```
Started ChatServiceApplication in X.XXX seconds
Registered service chat-service to nacos
```

### 2. 检查 Nacos 控制台

访问 http://localhost:8848/nacos，在"服务管理" -> "服务列表"中应该能看到 `chat-service`。

### 3. 健康检查

```bash
curl http://localhost:8084/actuator/health
```

预期响应：
```json
{
  "status": "UP"
}
```

---

## 🧪 测试接口

### 测试 1：普通问答接口

```bash
curl -X POST http://localhost:8084/api/chat/ask ^
  -H "Content-Type: application/json" ^
  -H "X-User-Id: 1001" ^
  -d "{\"kbId\": 1, \"message\": \"什么是 RAG？\"}"
```

**PowerShell 版本：**
```powershell
Invoke-RestMethod -Uri "http://localhost:8084/api/chat/ask" `
  -Method Post `
  -Headers @{"Content-Type"="application/json"; "X-User-Id"="1001"} `
  -Body '{"kbId": 1, "message": "什么是 RAG？"}'
```

**预期响应（如果 ES 中没有数据）：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "answer": "根据当前知识库内容无法确定该问题的答案。",
    "citations": [],
    "conversationId": 1
  }
}
```

### 测试 2：流式问答接口

```bash
curl -X POST http://localhost:8084/api/chat/stream ^
  -H "Content-Type: application/json" ^
  -H "X-User-Id: 1001" ^
  -H "Accept: text/event-stream" ^
  -d "{\"kbId\": 1, \"message\": \"介绍一下微服务\"}"
```

**预期响应：**
```
data: 这是 AI 生成的回答内容...

data: 继续输出...

```

### 测试 3：多轮对话

**第一轮：**
```bash
curl -X POST http://localhost:8084/api/chat/ask ^
  -H "Content-Type: application/json" ^
  -H "X-User-Id: 1001" ^
  -d "{\"kbId\": 1, \"message\": \"什么是 Spring Boot？\"}"
```

记录返回的 `conversationId`（例如：1）。

**第二轮（使用相同的 conversationId）：**
```bash
curl -X POST http://localhost:8084/api/chat/ask ^
  -H "Content-Type: application/json" ^
  -H "X-User-Id: 1001" ^
  -d "{\"kbId\": 1, \"conversationId\": 1, \"message\": \"它有什么优点？\"}"
```

---

## 🔍 调试和排查问题

### 问题 1：服务启动失败

**检查点：**
1. 端口 8084 是否被占用
   ```bash
   netstat -ano | findstr :8084
   ```

2. MySQL、Redis、Nacos 是否正常运行

3. 查看完整错误日志
   ```bash
   # 日志位置
   chat-service/logs/chat-service.log
   ```

### 问题 2：检索结果为空

**原因：**
- Elasticsearch 中没有 `knowledge_chunks` 索引
- 或者索引中没有数据

**解决方案：**
1. 先运行 task-service 导入知识数据
2. 或者手动在 ES 中创建测试数据

**验证 ES 中是否有数据：**
```bash
curl http://localhost:9200/knowledge_chunks/_count
```

### 问题 3：LLM 调用失败

**原因：**
- Python LLM 服务未启动
- 地址配置错误（默认 http://localhost:8000）

**临时解决方案：**
修改 [LlmService.java](src/main/java/com/aetherkb/chatservice/service/LlmService.java)，在异常时返回固定回答用于测试。

### 问题 4：Embedding 服务调用失败

**原因：**
- Python Embedding 服务未启动
- 地址配置错误（默认 http://localhost:8001/embed）

**临时解决方案：**
可以先注释掉向量化逻辑，仅测试全文检索部分。

---

## 📊 监控和日志

### 查看实时日志

```bash
# Maven 启动时会直接在控制台输出日志

# 如果使用 jar 包运行
tail -f logs/chat-service.log
```

### 关键日志说明

```
INFO  - 收到问答请求: userId=1001, kbId=1, message=xxx
INFO  - 开始检索: query=xxx, kbId=1
INFO  - 向量检索结果数量: 5
INFO  - 全文检索结果数量: 3
INFO  - 融合排序后结果数量: 5
INFO  - 创建新会话: id=1
INFO  - 问答完成: conversationId=1
```

---

## 🎯 完整测试流程

### 场景 1：基本问答（无知识库数据）

1. 启动所有依赖服务（MySQL、Redis、Nacos）
2. 启动 chat-service
3. 调用 `/api/chat/ask` 接口
4. 验证返回"无法确定"的友好提示

### 场景 2：完整 RAG 流程（有知识库数据）

1. 确保 task-service 已向 ES 导入数据
2. 启动 chat-service
3. 调用 `/api/chat/ask` 接口
4. 验证：
   - 返回 AI 生成的答案
   - 包含引用溯源（citations）
   - 创建了会话记录（MySQL）
   - 缓存了上下文（Redis）

### 场景 3：流式输出

1. 调用 `/api/chat/stream` 接口
2. 观察首字返回时间（应 < 2 秒）
3. 验证数据逐块推送
4. 验证最终完整性

### 场景 4：多轮对话

1. 第一轮提问，记录 conversationId
2. 第二轮使用相同 conversationId 提问
3. 验证 AI 能理解上下文（如"它"指代什么）
4. 检查 Redis 中的上下文缓存
5. 检查 MySQL 中的消息历史

---

## 🛠️ 常用命令

### 重启服务
```bash
# 停止（Ctrl+C）
# 重新启动
mvn spring-boot:run
```

### 清理并重新编译
```bash
mvn clean compile
```

### 查看服务状态
```bash
# 检查端口
netstat -ano | findstr :8084

# 检查 Nacos 注册
curl http://localhost:8848/nacos/v1/ns/instance/list?serviceName=chat-service
```

### 清空测试数据
```sql
-- 清空会话和消息
DELETE FROM message;
DELETE FROM conversation;

-- 清空 Redis 缓存
redis-cli FLUSHDB
```

---

## 📝 注意事项

1. **首次启动较慢**：Spring Boot 应用首次启动需要加载大量类，可能需要 10-30 秒

2. **ES 字段命名**：代码中使用下划线命名（`kb_id`），确保与 task-service 创建的索引一致

3. **向量维度**：默认 768 维，需与 embedding 服务和 ES 索引保持一致

4. **用户 ID**：开发环境下如果未传递 `X-User-Id` header，会使用默认值 1

5. **超时设置**：LLM 调用默认超时 60 秒，可根据实际情况调整

---

## 🎉 测试成功标志

✅ 服务成功注册到 Nacos  
✅ `/api/chat/ask` 接口返回正确格式  
✅ `/api/chat/stream` 接口支持 SSE 流式输出  
✅ MySQL 中创建了会话和消息记录  
✅ Redis 中缓存了对话上下文  
✅ 日志中无 ERROR 级别的异常  

祝您测试顺利！如有问题，请查看日志或参考开发文档。

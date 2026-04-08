# AetherKB

企业级 AI 知识库与智能问答平台

## 项目简介

AetherKB 是一个基于微服务架构的企业级 AI 知识库系统，支持文档管理、智能检索、RAG 问答和会话管理。

## 技术栈

- **JDK**: 21 (LTS)
- **Spring Boot**: 4.0.5
- **Spring Cloud**: 2025.1.1
- **Spring Cloud Alibaba**: 2025.1.0.0
- **MyBatis-Plus**: 3.5.16
- **MySQL**: 8.0
- **Redis**: 7.0
- **Elasticsearch**: 8.11.0
- **Nacos**: 2.2.3

## 模块说明

| 模块 | 端口 | 说明 |
|------|------|------|
| api-gateway | 8080 | API 网关（统一入口、鉴权、路由） |
| user-service | 8081 | 用户服务（注册、登录、权限管理） |
| knowledge-service | 8082 | 知识库服务（文档上传、解析、切片） |
| task-service | 8083 | 任务调度服务（向量化任务、异步处理） |
| chat-service | 8084 | 智能问答服务（RAG 检索、LLM 调用） |
| conversation-service | 8085 | 会话管理服务（对话历史、上下文缓存） |
| common | - | 公共模块（工具类、异常处理、统一响应） |

## 快速开始

### 方式一：Docker Compose 部署（推荐）

```bash
# 启动所有服务（包括基础设施）
docker-compose -f docker-compose-full.yml up -d --build

# 查看服务状态
docker-compose -f docker-compose-full.yml ps

# 查看日志
docker-compose -f docker-compose-full.yml logs -f
```

访问地址：
- API Gateway: http://localhost:8080
- Nacos Console: http://localhost:8848/nacos (nacos/nacos)

### 方式二：本地开发

1. **启动基础设施**
```bash
docker-compose -f docker-compose-full.yml up -d mysql redis elasticsearch nacos
```

2. **启动应用服务**（按顺序）
```bash
# 在各自模块目录执行
mvn spring-boot:run
```

推荐启动顺序：common → user-service → knowledge-service → task-service → conversation-service → chat-service → api-gateway

## 项目结构

```
AetherKB/
├── api-gateway/          # API 网关
├── user-service/         # 用户服务
├── knowledge-service/    # 知识库服务
├── task-service/         # 任务调度服务
├── chat-service/         # 智能问答服务
├── conversation-service/ # 会话管理服务
├── common/               # 公共模块
├── docs/                 # 项目文档
│   ├── Development/      # 开发文档（按模块组织）
│   ├── Test/            # 测试文档
│   └── TODO/            # 待办事项和路线图
├── k8s/                  # Kubernetes 部署配置
├── docker-compose-full.yml  # Docker Compose 编排
└── DEPLOYMENT_GUIDE.md   # 部署指南
```

## 核心功能

### 1. 文档管理
- 支持多种格式文档上传（PDF、Word、TXT、Markdown）
- 自动解析和文本切片
- 向量化存储到 Elasticsearch

### 2. 智能问答
- RAG（检索增强生成）架构
- 多轮对话上下文管理
- 引用来源标注（Citations）
- 流式响应支持

### 3. 会话管理
- 对话历史持久化
- Redis 上下文缓存
- 会话列表和详情查询
- 逻辑删除保护

### 4. 任务调度
- 异步向量化任务
- Kafka 消息队列
- 任务状态追踪
- 失败重试机制

## API 示例

### 创建会话
```bash
curl -X POST http://localhost:8080/api/conversation/create \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{"kbId": 100, "title": "测试会话"}'
```

### 智能问答
```bash
curl -X POST http://localhost:8080/api/chat/ask \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{"kbId": 100, "message": "什么是 RAG？"}'
```

### 查询会话列表
```bash
curl http://localhost:8080/api/conversation/list \
  -H "X-User-Id: 1"
```

## 监控与观测

### 健康检查
```bash
curl http://localhost:8084/actuator/health  # Chat Service
curl http://localhost:8085/actuator/health  # Conversation Service
```

### Prometheus 指标
```bash
curl http://localhost:8084/actuator/prometheus
```

## 测试

### 运行单元测试
```bash
mvn test
```

### 运行集成测试
```bash
mvn verify
```

### 生成覆盖率报告
```bash
mvn test jacoco:report
open target/site/jacoco/index.html
```

## 文档

- [部署指南](DEPLOYMENT_GUIDE.md) - Docker Compose 完整部署说明
- [开发文档](docs/Development/) - 各模块详细开发文档
- [测试文档](docs/Test/) - 测试策略和用例
- [CLAUDE 规范](docs/CLAUDE.md) - 项目文档编写规范

## 贡献指南

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'feat: add some feature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 提交 Pull Request

## 许可证

本项目采用 MIT 许可证 - 详见 [LICENSE](LICENSE) 文件

## 联系方式

- 项目主页: [GitHub Repository](https://github.com/your-org/aetherkb)
- 问题反馈: [Issues](https://github.com/your-org/aetherkb/issues)

---

**最后更新**: 2026-04-07
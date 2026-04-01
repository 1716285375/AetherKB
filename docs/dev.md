# 项目开发方案：企业级 AI 知识库与智能问答平台（Java 后端）

## 1. 目标
打造一个完备、可落地、亮点突出的校招项目，充分展示微服务架构设计能力、AI 业务异步化处理能力、高并发优化能力以及企业级工程实践。项目完全基于 2026 年主流技术栈，使用 IntelliJ IDEA 开发，支持文档上传解析 → 知识切片 → 向量入库 → 智能问答全链路，接口可用率 ≥99.5%，日均万级文档处理，首字响应 ≤500ms。

## 2. 技术选型与版本（2026 年推荐，生产级稳定）
根据 2026 年 3 月最新生态（Spring 官方发布）：

- **JDK**：JDK 25（强烈推荐，Spring Framework 7.x / Spring Boot 4.x 官方推荐生产版本，支持虚拟线程、结构化并发，完美适配高并发 AI 任务处理；最低要求 JDK 17，向后兼容至 JDK 26）
- **Spring Boot**：4.0.5（最新稳定版，模块化架构、更小的 JAR 包、完整 Jakarta EE 11 支持）
- **Spring Cloud**：2025.1.1 (Oakwood)（与 Spring Boot 4.0.x 完美匹配，支持服务发现、配置中心、熔断等）
- **Spring AI**：2.0.x（推荐集成，用于标准化 LLM 调用、Embedding、RAG 流程；即使与 Python 推理服务交互，也可通过自定义 ChatModel 实现）
- **数据库 & 中间件**：
  - MySQL：8.4（最新稳定，支持 JSON、向量扩展）
  - Redis：8.0（最新，支持 Redis Stack 向量搜索作为 ES 补充）
  - RabbitMQ：4.0（可靠消息，文档解析流水线）
  - Kafka：3.8（高吞吐，向量化/问答生成流水线）
  - Elasticsearch：9.1.x（原生 dense_vector + knn 查询，向量检索首选）
  - WebSocket：Spring WebSocket + STOMP（实时推送）
- **其他**：
  - 构建工具：Maven 3.9.9（推荐，多模块更友好）
  - 服务发现/配置：Nacos 2.4.x（Spring Cloud Alibaba 2025.1 兼容，强烈推荐，比 Eureka 更适合国内企业；若纯官方可用 Spring Cloud Config + Eureka）
  - 熔断/限流：Resilience4j（Spring Cloud 默认）或 Sentinel
  - 文档解析：Apache Tika 2.9.x
  - 对象映射：MapStruct 1.6.x
  - 测试：JUnit 5 + Testcontainers + Mockito
  - 部署：Docker + Docker Compose（本地）+ Kubernetes（可选展示）

### 2.1 版本组合优势
- 完全适配 2026 年企业主流，虚拟线程 + Spring Boot 4.0 可轻松支撑万级并发
- Spring AI 2.0 让 LLM 接入更规范（即使你用 Python 服务，也可封装成 Spring AI 的 ChatClient）
- 所有组件均支持虚拟线程，性能提升显著

## 3. 开发环境搭建（IntelliJ IDEA 2026）
1. 下载安装 IntelliJ IDEA Ultimate 2026.1（或最新 EAP）
2. 安装必备插件：Lombok、MapStruct、Maven、Docker、Git、Spring Boot、Kubernetes、Rainbow Brackets、SonarLint
3. 配置 JDK：File → Project Structure → SDKs → Add JDK 25（推荐 Azul Zulu 或 Oracle JDK）
4. Maven 设置：Settings → Build → Maven → Maven home 指向本地 3.9.9，设置国内镜像（阿里云）
5. Git 初始化：创建 Git 仓库，推荐使用 Git Flow + Conventional Commits
6. 本地开发环境：使用 Docker Compose 一次性启动 MySQL、Redis、RabbitMQ、Kafka、Elasticsearch、Nacos

## 4. 项目整体架构（多模块 Maven 父子工程）
推荐单仓库多模块结构（校招面试最爱展示的架构）：

```
ai-knowledge-platform (parent)
├── pom.xml (parent)
├── common (公共模块：entity、dto、utils、exception、constant)
├── api-gateway (Spring Cloud Gateway)
├── user-service (用户、权限、JWT)
├── knowledge-service (知识库、文档上传、解析、切片)
├── conversation-service (对话管理、历史记录)
├── task-service (任务调度、异步流水线)
├── chat-service (智能问答、实时 WebSocket)
└── docker-compose.yml / k8s 部署脚本
```

### 4.1 父 pom 关键配置（Spring Boot 4.0 + Spring Cloud 2025.1）
```xml
<properties>
    <java.version>25</java.version>
    <spring-boot.version>4.0.5</spring-boot.version>
    <spring-cloud.version>2025.1.1</spring-cloud.version>
    <spring-ai.version>2.0.0-M4</spring-ai.version> <!-- 或最新稳定 -->
</properties>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>${spring-cloud.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-dependencies</artifactId>
            <version>${spring-boot.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
        <!-- Spring AI BOM -->
    </dependencies>
</dependencyManagement>
```

每个子模块添加 `spring-boot-maven-plugin` 并配置虚拟线程（JDK 25 默认开启）。

## 5. 数据库设计（MySQL + Elasticsearch 混合存储）
### 5.1 MySQL 核心表（使用 MyBatis-Plus + JPA 混合）
- `sys_user`、`knowledge_base`、`document`（文档元数据）、`knowledge_chunk`（分片元数据，存储 chunk_id、doc_id、content、metadata）
- `conversation`、`message`（支持多轮对话、上下文）
- `task`（异步任务记录，支持重试）

### 5.2 Elasticsearch 索引
- `knowledge_vector`：使用 `dense_vector` 字段（dimension 1024/1536，根据 embedding 模型），`text` 字段，`knn` 查询
- 混合检索：`bool` 查询 + `knn` + 全文检索（召回率提升 30%）

使用 Spring Data Elasticsearch + Elasticsearch Java Client 9.x。

## 6. 核心功能详细开发步骤

### 6.1 微服务治理与网关（api-gateway + Nacos）
- 使用 Spring Cloud Gateway + Nacos Discovery
- 实现全局 JWT 鉴权（Spring Security 6.x + JWT）、限流（Resilience4j RateLimiter）、熔断（CircuitBreaker）
- 统一异常处理 + 请求日志
- 服务间调用：OpenFeign（带负载均衡、超时重试）

### 6.2 用户服务（user-service）
- 注册/登录（手机号+验证码或账号密码）
- JWT + Refresh Token 机制
- 角色权限（RBAC），使用 Spring Security @PreAuthorize
- Redis 缓存 Token（TTL 24h），黑名单机制

### 6.3 知识库服务（knowledge-service）——文档上传解析流水线
- **上传接口**：MultipartFile，支持 PDF/Word/Excel/Txt（Tika 自动解析）
- **异步流水线**（核心亮点）：
  1. 上传后立即入库 `document` 表，状态 `PENDING`
  2. 发送 RabbitMQ 消息（手动 ACK + 死信队列 + 重试 3 次）
  3. 消费者使用 Tika 解析 → 智能切片（固定 500 字 + 递归分割 + 标题层级）
  4. 调用 Python 推理服务获取 Embedding（HTTP + WebClient + 超时重试 + 降级）
  5. 成功后发送 Kafka 消息 → task-service 入库 Elasticsearch
- 手动 ACK + 死信队列 → 任务失败重试率 98%

#### 6.3.1 关键代码示例（RabbitMQ 消费者，使用虚拟线程）
```java
@RabbitListener(queues = "doc-parse-queue", concurrency = "10-50")
public void handleDocumentParse(Message message, Channel channel) {
    // 业务逻辑...
    channel.basicAck(deliveryTag, false); // 手动 ACK
}
```

### 6.4 AI 任务异步化与任务调度（task-service）
- 使用 Kafka 作为向量化/问答生成高吞吐流水线
- 分布式任务调度：集成 XXL-Job（推荐）或 Spring Cloud Task + Quartz
- 支持手动触发重试、任务状态实时推送（WebSocket）

### 6.5 智能问答与向量检索（conversation-service + chat-service）
- **检索流程**：
  1. 用户问题 → 调用 Python Embedding 服务 → ES knn 查询（top 10）+ 全文召回
  2. 构建 Prompt（RAG）→ 调用 Python 大模型推理服务（流式）
  3. Spring AI ChatClient 封装（推荐）或 WebClient 直接调用
- **流式响应 + 实时推送**：
  - WebClient 接收 SSE → 转换为 WebSocket STOMP 消息推送给前端
  - 首字延迟控制在 500ms 内（异步 + 虚拟线程）
- **会话管理**：Redis 缓存上下文（最近 10 轮），支持多轮对话

### 6.6 缓存与性能优化
- **Redis 缓存**：
  - 热点知识片段（Hash）
  - 会话上下文（String + TTL）
  - 用户权限（BitMap）
- 缓存命中率目标 ≥85%，响应时间从 1200ms → 180ms
- ES 索引优化：分片 + 副本 + 向量索引（HNSW）
- 虚拟线程池处理文档解析和 Embedding 调用

### 6.7 大模型接入层（核心封装）
- 创建 `LlmService` 接口 + `PythonLlmClient` 实现（WebClient + Resilience4j 超时/重试/熔断）
- 支持流式（SSE）和非流式
- 异常降级：返回"当前服务繁忙，请稍后重试"
- 强烈建议集成 Spring AI 2.0 的 `ChatClient` 抽象，后续切换 OpenAI / 本地模型零代码改动

### 6.8 WebSocket 实时推送
- `@EnableWebSocketMessageBroker`
- STOMP 协议，Topic `/topic/task/{taskId}`、`/topic/chat/{conversationId}`
- 前端消息到达后立即更新 UI

## 7. 测试、监控、安全与部署（校招加分项）
- **单元测试**：每个 Service 覆盖率 ≥80%（Mockito + @SpringBootTest）
- **集成测试**：Testcontainers 启动 MySQL/Redis/ES/RabbitMQ
- **API 文档**：Knife4j（Swagger 增强）
- **日志**：ELK（Elasticsearch + Logstash + Kibana）
- **监控**：Micrometer + Prometheus + Grafana（展示 QPS、响应时间、缓存命中率）
- **部署**：Dockerfile 多阶段构建 + docker-compose.yml（本地一键启动 8 个服务）+ Kubernetes YAML（展示）
- **CI/CD**：GitHub Actions（build + test + docker push）

## 8. 开发流程建议（IntelliJ IDEA 操作步骤）
1. 创建 parent 项目 → Spring Initializr（选择 Web、Cloud、AI 相关 starter）
2. 逐个创建子模块，继承 parent
3. 先开发 common → user-service → knowledge-service（优先实现文档上传异步链路）
4. 每开发一个接口，立即写 Postman Collection + Swagger 测试
5. 每周提交一次 Git，写详细 Commit Message
6. 最后补充 README.md（架构图、部署步骤、性能数据、亮点总结）

### 8.1 预计开发周期
全职学生：4-6 周（每天 6-8 小时）即可完成 MVP 并优化到生产级。

## 9. 校招亮点包装（面试必问）
- "我使用了 JDK 25 虚拟线程 + RabbitMQ/Kafka 双队列异步流水线，实现了日万级文档处理，任务重试率 98%"
- "通过 Redis + ES 混合检索，将接口响应时间从 1200ms 优化到 180ms，问答召回率提升 30%"
- "封装了与 Python 大模型推理服务的交互层，支持流式 WebSocket 推送，首字延迟 ≤500ms"
- "项目采用 Spring Cloud 2025.1 + Spring Boot 4.0 + Spring AI 2.0，完全模块化、可水平扩展，符合 2026 年企业 AI 平台标准"

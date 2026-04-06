# Knowledge Service 设计指南

## 1. 模块定位

knowledge-service 是 AetherKB 的核心服务，负责：

- 知识库管理
- 文档上传
- 文件存储到 MinIO
- 文档解析任务投递到 RabbitMQ
- 消费 RabbitMQ 进行文档解析
- 文本清洗与切片
- 保存 `knowledge_chunk`
- 发送向量化任务到 Kafka
- 跟踪文档状态和数量统计

**核心价值**：文档上传、解析、切片和向量化流程的核心服务，采用异步流水线设计，支持高并发文档处理。

## 2. 整体链路

```text
客户端
 -> api-gateway
 -> knowledge-service Controller
 -> 上传文件到 MinIO
 -> 写 document 表，状态=PENDING
 -> RabbitMQ 发送解析消息
 -> DocumentParseConsumer 消费消息
 -> 从 MinIO 下载文件
 -> Tika 解析文本
 -> 清洗文本
 -> 切片
 -> 写 knowledge_chunk 表
 -> 更新 document 状态=COMPLETED
 -> 发送 Kafka 向量化任务
```

## 3. 模块目录设计

```text
knowledge-service
├── src/main/java/com/aetherkb/knowledge
│   ├── controller
│   │   ├── KnowledgeBaseController.java
│   │   └── DocumentController.java
│   ├── service
│   │   ├── KnowledgeBaseService.java
│   │   ├── DocumentService.java
│   │   └── ChunkService.java
│   ├── service/impl
│   ├── mapper
│   │   ├── KnowledgeBaseMapper.java
│   │   ├── DocumentMapper.java
│   │   └── KnowledgeChunkMapper.java
│   ├── entity
│   │   ├── KnowledgeBase.java
│   │   ├── Document.java
│   │   └── KnowledgeChunk.java
│   ├── dto
│   │   ├── CreateKBRequest.java
│   │   ├── UploadDocumentRequest.java
│   │   └── PageParam.java
│   ├── vo
│   │   ├── KnowledgeBaseVO.java
│   │   ├── KnowledgeBaseDetailVO.java
│   │   └── DocumentVO.java
│   ├── config
│   │   ├── MinioConfig.java
│   │   ├── RabbitMQConfig.java
│   │   └── KafkaProducerConfig.java
│   ├── mq
│   │   ├── ParseTaskMessage.java
│   │   ├── VectorizeTaskMessage.java
│   │   └── DocumentParseConsumer.java
│   ├── util
│   │   ├── FileTypeUtils.java
│   │   └── ChunkUtils.java
│   └── KnowledgeServiceApplication.java
├── src/main/resources
│   ├── application.yml
│   └── mapper/
└── pom.xml
```

## 4. 数据模型设计

### 4.1 KnowledgeBase 实体

| 字段名 | 类型 | 描述 |
|-------|------|------|
| id | Long | 知识库 ID |
| name | String | 知识库名称 |
| description | String | 知识库描述 |
| ownerId | Long | 所有者 ID |
| visibility | Integer | 可见性（1-公开，0-私有） |
| status | Integer | 状态（1-正常，0-删除） |
| docCount | Integer | 文档数量 |
| chunkCount | Integer | 切片数量 |
| createTime | LocalDateTime | 创建时间 |
| updateTime | LocalDateTime | 更新时间 |

### 4.2 Document 实体

| 字段名 | 类型 | 描述 |
|-------|------|------|
| id | Long | 文档 ID |
| kbId | Long | 知识库 ID |
| name | String | 文档名称 |
| filePath | String | MinIO 文件路径 |
| fileSize | Long | 文件大小 |
| fileType | String | 文件类型 |
| content | String | 解析后的内容 |
| status | String | 文档状态 |
| uploadedBy | Long | 上传者 ID |
| chunkCount | Integer | 切片数量 |
| errorMessage | String | 错误信息 |
| createTime | LocalDateTime | 创建时间 |
| updateTime | LocalDateTime | 更新时间 |

### 4.3 KnowledgeChunk 实体

| 字段名 | 类型 | 描述 |
|-------|------|------|
| id | Long | 切片 ID |
| kbId | Long | 知识库 ID |
| docId | Long | 文档 ID |
| content | String | 切片内容 |
| chunkIndex | Integer | 切片索引 |
| vectorId | String | 向量 ID |
| createTime | LocalDateTime | 创建时间 |

## 5. 数据状态机设计

### 5.1 文档状态

- `PENDING`：待处理
- `PROCESSING`：处理中
- `COMPLETED`：处理完成
- `FAILED`：处理失败
- `DELETED`：已删除

### 5.2 状态流转

```text
上传完成 -> PENDING
消费者开始处理 -> PROCESSING
处理成功 -> COMPLETED
处理失败 -> FAILED
删除 -> DELETED
```

## 6. 依赖配置

### 6.1 核心依赖

- common
- spring-boot-starter-web
- spring-boot-starter-amqp
- Apache Tika
- MySQL
- MyBatis-Plus
- MinIO
- Nacos Discovery

### 6.2 推荐依赖

- spring-kafka
- spring-boot-starter-validation
- lombok
- mapstruct
- spring-boot-starter-actuator

## 7. 配置文件设计

### 7.1 application.yml 配置

```yaml
server:
  port: 8082

spring:
  application:
    name: knowledge-service
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848

  datasource:
    url: jdbc:mysql://localhost:3306/aetherkb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: root
    password: root123
    driver-class-name: com.mysql.cj.jdbc.Driver

  rabbitmq:
    host: localhost
    port: 5672
    username: guest
    password: guest

  kafka:
    bootstrap-servers: localhost:9092

mybatis-plus:
  mapper-locations: classpath:/mapper/*.xml
  type-aliases-package: com.aetherkb.knowledge.entity

minio:
  endpoint: http://localhost:9000
  access-key: minioadmin
  secret-key: minioadmin
  bucket-name: aetherkb-docs

logging:
  level:
    com.aetherkb.knowledge: DEBUG
```

## 8. 消息队列设计

### 8.1 RabbitMQ 配置

- 主交换机：`doc.exchange`
- 主队列：`doc.parse.queue`
- 路由键：`doc.parse`
- 死信交换机：`doc.dlx.exchange`
- 死信队列：`doc.dlq.queue`
- TTL：5 分钟

### 8.2 消息格式

#### ParseTaskMessage

```java
public class ParseTaskMessage {
    private Long documentId;
    private String filePath;
    private String fileType;
    private Long kbId;
    // getters and setters
}
```

#### VectorizeTaskMessage

```java
public class VectorizeTaskMessage {
    private Long chunkId;
    private String content;
    private Long kbId;
    private Long docId;
    private Integer chunkIndex;
    // getters and setters
}
```

## 9. 与其他服务的集成

### 9.1 与 API Gateway 集成

- 路由路径：`/api/knowledge/**`
- 服务名：`knowledge-service`
- 透传 `X-User-Id` 头部

### 9.2 与 Task Service 集成

- 通过 Kafka 发送向量化任务
- Task Service 消费 Kafka 消息进行向量化处理

## 10. 关键设计决策

### 10.1 异步处理策略

- 上传接口快速返回，耗时操作由 MQ 消费者处理
- 使用 RabbitMQ 保证消息可靠性
- 使用 Kafka 处理高吞吐的向量化任务

### 10.2 切片策略

- 固定窗口长度 500
- 50 字重叠
- 优先句号、问号、换行边界切割
- 去掉空 chunk

### 10.3 存储策略

- MinIO 存储原始文件
- MySQL 存储元数据和解析后的内容
- 文件名使用 UUID + 扩展名，避免冲突

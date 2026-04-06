# Task Service 配置与集成

## 1. 配置文件详解

### 1.1 application.yml 完整配置

```yaml
server:
  port: 8083

spring:
  application:
    name: task-service
  
  # Nacos 服务注册
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
        namespace: dev  # 可选：命名空间
        group: DEFAULT_GROUP
  
  # MySQL 数据源
  datasource:
    url: jdbc:mysql://localhost:3306/aetherkb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false
    username: root
    password: root123
    driver-class-name: com.mysql.cj.jdbc.Driver
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
      idle-timeout: 600000
      max-lifetime: 1800000
  
  # Kafka 配置
  kafka:
    bootstrap-servers: localhost:9092
    consumer:
      group-id: task-service-group
      auto-offset-reset: earliest
      enable-auto-commit: false
      max-poll-records: 50
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.apache.kafka.common.serialization.StringDeserializer
    listener:
      ack-mode: manual_immediate
      concurrency: 5
      missing-topics-fatal: false
  
  # Elasticsearch 配置
  elasticsearch:
    uris: http://localhost:9200
    username: elastic  # 如果启用了认证
    password: changeme
    connection-timeout: 5s
    socket-timeout: 30s

# Embedding 服务配置
embedding:
  service:
    url: http://localhost:9002
    timeout: 30s
    retry:
      max-attempts: 3
      backoff-delay: 1s

# MyBatis-Plus 配置
mybatis-plus:
  mapper-locations: classpath:/mapper/*.xml
  type-aliases-package: com.aetherkb.task.entity
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl  # 开发环境打印 SQL
  global-config:
    db-config:
      id-type: auto
      logic-delete-field: deleted
      logic-delete-value: 1
      logic-not-delete-value: 0

# WebSocket 配置
websocket:
  path: /ws/task
  allowed-origins: "*"

# Actuator 监控
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      show-details: always

# 日志配置
logging:
  level:
    root: INFO
    com.aetherkb.task: DEBUG
    org.springframework.kafka: WARN
    org.elasticsearch: WARN
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n"
  file:
    name: logs/task-service.log
    max-size: 100MB
    max-history: 30
```

### 1.2 多环境配置

#### application-dev.yml（开发环境）

```yaml
spring:
  datasource:
    url: jdbc:mysql://dev-mysql:3306/aetherkb_dev
  kafka:
    bootstrap-servers: dev-kafka:9092
  elasticsearch:
    uris: http://dev-es:9200

embedding:
  service:
    url: http://dev-embedding:9002

logging:
  level:
    com.aetherkb.task: DEBUG
```

#### application-prod.yml（生产环境）

```yaml
spring:
  datasource:
    url: jdbc:mysql://prod-mysql:3306/aetherkb_prod
    hikari:
      maximum-pool-size: 50
  kafka:
    bootstrap-servers: prod-kafka1:9092,prod-kafka2:9092,prod-kafka3:9092
  elasticsearch:
    uris: http://prod-es1:9200,http://prod-es2:9200

embedding:
  service:
    url: http://prod-embedding:9002

logging:
  level:
    com.aetherkb.task: INFO
```

## 2. 与 Knowledge Service 集成

### 2.1 Kafka Topic 对齐

**Knowledge Service 发送**：

```java
// knowledge-service
rabbitTemplate.convertAndSend(
    "doc.exchange",
    "doc.parse.routing.key",
    parseTaskJson
);

// 解析完成后发送 Kafka
kafkaTemplate.send("vectorize-task", vectorizeTaskJson);
```

**Task Service 消费**：

```java
// task-service
@KafkaListener(topics = "vectorize-task", groupId = "task-service-group")
public void handleVectorizeTask(String message) {
    // 处理消息
}
```

**检查点**：
- Topic 名称必须一致：`vectorize-task`
- 消息格式必须兼容：JSON 字段名相同

### 2.2 消息格式验证

**Knowledge Service 发送的消息**：

```json
{
  "chunkId": 123,
  "content": "这是文本内容",
  "kbId": 1,
  "docId": 10,
  "chunkIndex": 0
}
```

**Task Service 接收的 DTO**：

```java
@Data
public class VectorizeTaskMessage {
    private Long chunkId;
    private String content;
    private Long kbId;
    private Long docId;
    private Integer chunkIndex;
}
```

**验证方法**：

```bash
# 查看 Kafka 消息
kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 \
  --topic vectorize-task \
  --from-beginning
```

### 2.3 数据库表共享

Task Service 需要访问 knowledge-service 创建的 `knowledge_chunk` 表：

**方案 1：共享 common 模块**

在 common 模块中定义 KnowledgeChunk 实体，两个服务都依赖。

**方案 2：单独定义**

在 task-service 中重新定义 KnowledgeChunk 实体（只包含需要的字段）。

**推荐方案 1**，避免重复定义。

## 3. 与 API Gateway 集成

### 3.1 Gateway 路由配置

在 api-gateway 的 application.yml 中添加：

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: task-service
          uri: lb://task-service
          predicates:
            - Path=/api/task/**
          filters:
            - StripPrefix=0
            - AddRequestHeader=X-User-Id, #{principal.id}
```

### 3.2 服务注册验证

启动 task-service 后，检查 Nacos 控制台：

1. 访问 http://localhost:8848/nacos
2. 进入"服务管理" -> "服务列表"
3. 确认 `task-service` 已注册
4. 查看实例数量和状态

### 3.3 通过 Gateway 访问

```bash
# 直接访问 task-service
curl http://localhost:8083/api/task/list

# 通过 gateway 访问
curl http://localhost:8080/api/task/list
```

## 4. 与 Embedding 服务集成

### 4.1 Embedding 服务接口规范

**请求格式**：

```json
POST /embed
Content-Type: application/json

{
  "text": "这是需要向量化的文本"
}
```

**响应格式**：

```json
{
  "vector": [0.1, 0.2, 0.3, ..., 0.768],
  "dimension": 768,
  "model": "text-embedding-ada-002"
}
```

### 4.2 超时和重试配置

```yaml
embedding:
  service:
    url: http://localhost:9002
    timeout: 30s
    retry:
      max-attempts: 3
      backoff-delay: 1s
```

**WebClient 超时设置**：

```java
webClient.post()
    .uri(embeddingUrl + "/embed")
    .bodyValue(request)
    .retrieve()
    .bodyToMono(EmbeddingResponse.class)
    .timeout(Duration.ofSeconds(30))
    .block();
```

### 4.3 降级策略

如果 Embedding 服务不可用：

1. **快速失败**：立即返回错误，不等待超时
2. **记录日志**：保存失败原因
3. **任务标记为 FAILED**：支持后续重试
4. **告警通知**：发送告警给运维

## 5. 与 Elasticsearch 集成

### 5.1 ES 索引初始化

启动时自动创建索引：

```java
package com.aetherkb.task.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.document.Document;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ElasticsearchInitializer implements CommandLineRunner {
    
    private final ElasticsearchOperations elasticsearchOperations;
    
    @Override
    public void run(String... args) {
        IndexOperations indexOps = elasticsearchOperations.indexOps(VectorDocument.class);
        
        if (!indexOps.exists()) {
            log.info("Creating vector_document index");
            indexOps.create();
            indexOps.putMapping(indexOps.createMapping());
            log.info("Index created successfully");
        } else {
            log.info("Index already exists");
        }
    }
}
```

### 5.2 连接池配置

```yaml
spring:
  elasticsearch:
    uris: http://localhost:9200
    connection-timeout: 5s
    socket-timeout: 30s
```

### 5.3 健康检查

```java
@Component
public class ElasticsearchHealthIndicator implements HealthIndicator {
    
    @Autowired
    private ElasticsearchOperations elasticsearchOperations;
    
    @Override
    public Health health() {
        try {
            elasticsearchOperations.indexOps(VectorDocument.class).exists();
            return Health.up().build();
        } catch (Exception e) {
            return Health.down(e).build();
        }
    }
}
```

## 6. Docker Compose 配置

### 6.1 本地开发环境

```yaml
version: '3.8'

services:
  task-service:
    build: ./task-service
    ports:
      - "8083:8083"
    environment:
      - SPRING_PROFILES_ACTIVE=dev
      - SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/aetherkb
      - SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9092
      - SPRING_ELASTICSEARCH_URIS=http://elasticsearch:9200
    depends_on:
      - mysql
      - kafka
      - elasticsearch
    networks:
      - aetherkb-network

  mysql:
    image: mysql:8.4
    environment:
      MYSQL_ROOT_PASSWORD: root123
      MYSQL_DATABASE: aetherkb
    ports:
      - "3306:3306"
    volumes:
      - mysql-data:/var/lib/mysql
    networks:
      - aetherkb-network

  kafka:
    image: confluentinc/cp-kafka:7.5.0
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092
    ports:
      - "9092:9092"
    depends_on:
      - zookeeper
    networks:
      - aetherkb-network

  zookeeper:
    image: confluentinc/cp-zookeeper:7.5.0
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
    networks:
      - aetherkb-network

  elasticsearch:
    image: elasticsearch:8.11.0
    environment:
      - discovery.type=single-node
      - "ES_JAVA_OPTS=-Xms512m -Xmx512m"
    ports:
      - "9200:9200"
    volumes:
      - es-data:/usr/share/elasticsearch/data
    networks:
      - aetherkb-network

volumes:
  mysql-data:
  es-data:

networks:
  aetherkb-network:
    driver: bridge
```

### 6.2 启动命令

```bash
# 启动所有服务
docker-compose up -d

# 查看日志
docker-compose logs -f task-service

# 停止服务
docker-compose down
```

## 7. 环境变量配置

### 7.1 必需的环境变量

```bash
# 服务端口
SERVER_PORT=8083

# Nacos
NACOS_SERVER_ADDR=localhost:8848

# MySQL
SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/aetherkb
SPRING_DATASOURCE_USERNAME=root
SPRING_DATASOURCE_PASSWORD=root123

# Kafka
SPRING_KAFKA_BOOTSTRAP_SERVERS=localhost:9092

# Elasticsearch
SPRING_ELASTICSEARCH_URIS=http://localhost:9200

# Embedding Service
EMBEDDING_SERVICE_URL=http://localhost:9002
```

### 7.2 Docker 环境变量

```dockerfile
FROM eclipse-temurin:25-jre

WORKDIR /app

COPY target/task-service.jar app.jar

ENV SERVER_PORT=8083
ENV SPRING_PROFILES_ACTIVE=prod

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "app.jar"]
```

## 8. 集成测试清单

### 8.1 启动顺序

1. MySQL
2. Kafka（Zookeeper）
3. Elasticsearch
4. Nacos
5. Knowledge Service
6. Task Service
7. API Gateway

### 8.2 验证步骤

```bash
# 1. 检查服务注册
curl http://localhost:8848/nacos/v1/ns/instance/list?serviceName=task-service

# 2. 上传文档到 knowledge-service
curl -X POST http://localhost:8080/api/knowledge/document/upload \
  -H "X-User-Id: 1" \
  -F "kbId=1" \
  -F "file=@test.pdf"

# 3. 查看 Kafka 消息
docker exec -it kafka kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 \
  --topic vectorize-task \
  --from-beginning

# 4. 查询任务列表
curl http://localhost:8080/api/task/list

# 5. 查询 ES 中的向量文档
curl http://localhost:9200/vector_document/_search?pretty

# 6. 检查 knowledge_chunk.vector_id
mysql -u root -proot123 -e "SELECT id, vector_id FROM knowledge_chunk LIMIT 5;"
```

## 9. 常见问题排查

### 9.1 服务无法注册到 Nacos

**检查**：
- Nacos 是否启动
- 网络是否通畅
- 配置是否正确

**解决**：
```bash
# 检查 Nacos 状态
curl http://localhost:8848/nacos/v1/console/health

# 检查 task-service 日志
tail -f logs/task-service.log | grep "nacos"
```

### 9.2 Kafka 消费不到消息

**检查**：
- Topic 是否存在
- Consumer Group 是否正确
- Offset 是否已提交

**解决**：
```bash
# 查看 topic 列表
kafka-topics.sh --list --bootstrap-server localhost:9092

# 查看 consumer group
kafka-consumer-groups.sh --bootstrap-server localhost:9092 --list

# 重置 offset
kafka-consumer-groups.sh --bootstrap-server localhost:9092 \
  --group task-service-group \
  --topic vectorize-task \
  --reset-offsets --to-earliest --execute
```

### 9.3 ES 连接失败

**检查**：
- ES 是否启动
- 端口是否正确
- 认证信息是否正确

**解决**：
```bash
# 测试 ES 连接
curl http://localhost:9200

# 查看 ES 日志
docker logs elasticsearch
```

## 10. 相关文档

- [task-service 模块概述](./task-service模块概述.md)
- [task-service 架构设计](./task-service架构设计.md)
- [task-service 核心功能实现](./task-service核心功能实现.md)
- [task-service 开发坑点与最佳实践](./task-service开发坑点与最佳实践.md)

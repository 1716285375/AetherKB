# chat-service 配置与集成

## 1. application.yml 配置

### 1.1 基础配置

```yaml
server:
  port: 8084

spring:
  application:
    name: chat-service
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
  datasource:
    url: jdbc:mysql://localhost:3306/aetherkb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: root
    password: root123
    driver-class-name: com.mysql.cj.jdbc.Driver
  redis:
    host: localhost
    port: 6379
    database: 0
  elasticsearch:
    uris: http://localhost:9200
```

### 1.2 LLM 服务配置

```yaml
llm:
  service:
    url: http://localhost:8000
    timeout: 60000
    max-tokens: 2048
    temperature: 0.7
```

**配置说明**：

- `url`：Python LLM 服务地址
- `timeout`：调用超时时间（毫秒）
- `max-tokens`：最大生成 token 数
- `temperature`：温度参数，控制回答的随机性（0-1，越高越随机）

### 1.3 检索参数配置

```yaml
retrieval:
  top-k: 10
  similarity-threshold: 0.7
```

**配置说明**：

- `top-k`：每次检索返回的最大结果数
- `similarity-threshold`：相似度阈值，低于此值的结果会被过滤

### 1.4 MyBatis Plus 配置

```yaml
mybatis-plus:
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
  mapper-locations: classpath*:/mapper/**/*.xml
  type-aliases-package: com.aetherkb.chat.entity
```

### 1.5 Embedding 服务配置

```yaml
embedding:
  service:
    url: http://localhost:8001/embed
    timeout: 5000
```

## 2. 配置类实现

### 2.1 LlmProperties

```java
@Component
@ConfigurationProperties(prefix = "llm.service")
@Data
public class LlmProperties {
    private String url;
    private Long timeout;
    private Integer maxTokens;
    private Double temperature;
}
```

### 2.2 RetrievalProperties

```java
@Component
@ConfigurationProperties(prefix = "retrieval")
@Data
public class RetrievalProperties {
    private Integer topK;
    private Double similarityThreshold;
}
```

### 2.3 WebClientConfig

```java
@Configuration
public class WebClientConfig {
    
    @Bean
    public WebClient webClient() {
        return WebClient.builder()
            .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
            .build();
    }
}
```

### 2.4 ElasticsearchConfig（可选）

如果使用 Spring Data Elasticsearch 默认配置即可，如需自定义：

```java
@Configuration
@EnableElasticsearchRepositories(basePackages = "com.aetherkb.chat.repository")
public class ElasticsearchConfig {
    
    @Bean
    public RestHighLevelClient elasticsearchClient() {
        return new RestHighLevelClient(
            RestClient.builder(HttpHost.create("http://localhost:9200"))
        );
    }
}
```

## 3. API Gateway 集成

### 3.1 HTTP 路由配置

在 api-gateway 的 application.yml 中添加：

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: chat-service-http
          uri: lb://chat-service
          predicates:
            - Path=/api/chat/**
          filters:
            - StripPrefix=0
```

### 3.2 WebSocket 路由配置

```yaml
        - id: chat-service-ws
          uri: lb:ws://chat-service
          predicates:
            - Path=/ws/chat/**
```

**说明**：

- `lb://chat-service`：通过 Nacos 负载均衡调用 chat-service
- `lb:ws://chat-service`：WebSocket 协议的负载均衡路由
- Gateway 已为 chat-service 预留了 WebSocket 路由

### 3.3 完整路由示例

```yaml
spring:
  cloud:
    gateway:
      routes:
        # chat-service HTTP 接口
        - id: chat-service-http
          uri: lb://chat-service
          predicates:
            - Path=/api/chat/**
          
        # chat-service WebSocket 接口
        - id: chat-service-ws
          uri: lb:ws://chat-service
          predicates:
            - Path=/ws/chat/**
```

## 4. Nacos 服务注册

### 4.1 自动注册

引入 `spring-cloud-starter-alibaba-nacos-discovery` 依赖后，服务会自动注册到 Nacos。

### 4.2 验证注册

访问 Nacos 控制台：`http://localhost:8848/nacos`

在"服务管理" -> "服务列表"中应能看到 `chat-service`。

### 4.3 配置中心（可选）

如果需要使用 Nacos Config 管理配置：

```xml
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-nacos-config</artifactId>
</dependency>
```

在 `bootstrap.yml` 中配置：

```yaml
spring:
  cloud:
    nacos:
      config:
        server-addr: localhost:8848
        file-extension: yaml
```

## 5. OpenFeign 服务调用

### 5.1 启用 Feign

在启动类上添加注解：

```java
@SpringBootApplication
@EnableFeignClients
public class ChatServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatServiceApplication.class, args);
    }
}
```

### 5.2 定义 Feign Client

如果将来需要调用 conversation-service：

```java
@FeignClient(name = "conversation-service")
public interface ConversationClient {
    
    @PostMapping("/api/conversation/create")
    Result<Long> createConversation(@RequestBody CreateConversationRequest request);
    
    @GetMapping("/api/conversation/{id}/messages")
    Result<List<Message>> getMessages(@PathVariable("id") Long conversationId);
}
```

## 6. Docker 部署配置

### 6.1 Dockerfile

```dockerfile
FROM openjdk:17-jdk-slim

WORKDIR /app

COPY target/chat-service-*.jar app.jar

EXPOSE 8084

ENTRYPOINT ["java", "-jar", "app.jar"]
```

### 6.2 docker-compose 配置

```yaml
services:
  chat-service:
    build: ./chat-service
    ports:
      - "8084:8084"
    environment:
      - SPRING_CLOUD_NACOS_DISCOVERY_SERVER_ADDR=nacos:8848
      - SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/aetherkb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
      - SPRING_REDIS_HOST=redis
      - SPRING_ELASTICSEARCH_URIS=http://elasticsearch:9200
      - LLM_SERVICE_URL=http://llm-service:8000
    depends_on:
      - nacos
      - mysql
      - redis
      - elasticsearch
```

## 7. 环境变量说明

### 7.1 必需环境变量

| 变量名 | 说明 | 示例值 |
|--------|------|--------|
| SPRING_CLOUD_NACOS_DISCOVERY_SERVER_ADDR | Nacos 地址 | nacos:8848 |
| SPRING_DATASOURCE_URL | MySQL 连接串 | jdbc:mysql://mysql:3306/aetherkb |
| SPRING_DATASOURCE_USERNAME | MySQL 用户名 | root |
| SPRING_DATASOURCE_PASSWORD | MySQL 密码 | root123 |
| SPRING_REDIS_HOST | Redis 主机 | redis |
| SPRING_REDIS_PORT | Redis 端口 | 6379 |
| SPRING_ELASTICSEARCH_URIS | ES 地址 | http://elasticsearch:9200 |
| LLM_SERVICE_URL | LLM 服务地址 | http://llm-service:8000 |

### 7.2 可选环境变量

| 变量名 | 说明 | 默认值 |
|--------|------|--------|
| RETRIEVAL_TOP_K | 检索返回数量 | 10 |
| RETRIEVAL_SIMILARITY_THRESHOLD | 相似度阈值 | 0.7 |
| LLM_SERVICE_TIMEOUT | LLM 超时时间 | 60000 |
| LLM_SERVICE_MAX_TOKENS | 最大 token 数 | 2048 |
| LLM_SERVICE_TEMPERATURE | 温度参数 | 0.7 |

## 8. 日志配置

### 8.1 logback-spring.xml

```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <include resource="org/springframework/boot/logging/logback/defaults.xml"/>
    
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>
    
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/chat-service.log</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
            <fileNamePattern>logs/chat-service.%d{yyyy-MM-dd}.log</fileNamePattern>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>
    
    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
        <appender-ref ref="FILE"/>
    </root>
    
    <logger name="com.aetherkb.chat" level="DEBUG"/>
</configuration>
```

## 9. 健康检查

### 9.1 Actuator 配置

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: always
```

### 9.2 访问健康检查

```bash
curl http://localhost:8084/actuator/health
```

响应示例：

```json
{
  "status": "UP",
  "components": {
    "db": {"status": "UP"},
    "redis": {"status": "UP"},
    "elasticsearch": {"status": "UP"}
  }
}
```

## 10. 相关文档

- [技术栈与依赖](./chat-service技术栈与依赖.md)
- [核心功能实现](./chat-service核心功能实现.md)
- [开发坑点与最佳实践](./chat-service开发坑点与最佳实践.md)

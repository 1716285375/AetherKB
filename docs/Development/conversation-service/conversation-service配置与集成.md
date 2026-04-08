# conversation-service 配置与集成

## 1. 应用配置

### 1.1 application.yml

```yaml
server:
  port: 8085
  servlet:
    context-path: /

spring:
  application:
    name: conversation-service
  
  # Nacos 服务注册
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
        namespace: dev
        group: DEFAULT_GROUP
        metadata:
          version: 1.0.0
  
  # 数据源配置
  datasource:
    type: com.alibaba.druid.pool.DruidDataSource
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/aetherkb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: root
    password: root123
    
    # Druid 连接池配置
    druid:
      initial-size: 5
      min-idle: 5
      max-active: 20
      max-wait: 60000
      time-between-eviction-runs-millis: 60000
      min-evictable-idle-time-millis: 300000
      validation-query: SELECT 1
      test-while-idle: true
      test-on-borrow: false
      test-on-return: false
      pool-prepared-statements: true
      max-pool-prepared-statement-per-connection-size: 20
      filters: stat,wall
      connection-properties: druid.stat.mergeSql=true;druid.stat.slowSqlMillis=5000
  
  # Redis 配置
  data:
    redis:
      host: localhost
      port: 6379
      password: 
      database: 1
      timeout: 3000ms
      lettuce:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 0
          max-wait: -1ms

# MyBatis-Plus 配置
mybatis-plus:
  configuration:
    # 开发环境开启 SQL 日志
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
    map-underscore-to-camel-case: true
  global-config:
    db-config:
      # 逻辑删除配置
      logic-delete-field: status
      logic-delete-value: 0
      logic-not-delete-value: 1
      # 主键类型
      id-type: auto
  mapper-locations: classpath:mapper/**/*.xml

# 会话服务自定义配置
conversation:
  default-context-limit: 20
  context-cache-ttl-minutes: 30
  max-message-limit: 100

# 日志配置
logging:
  level:
    com.aetherkb.conversation: INFO
    com.aetherkb.conversation.mapper: DEBUG
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{50} - %msg%n"
  file:
    name: logs/conversation-service.log
    max-size: 10MB
    max-history: 30

# Actuator 监控配置
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      show-details: when-authorized
```

### 1.2 application-dev.yml（开发环境）

```yaml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848

logging:
  level:
    com.aetherkb.conversation: DEBUG
    com.aetherkb.conversation.mapper: DEBUG
```

### 1.3 application-prod.yml（生产环境）

```yaml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: nacos-cluster:8848
        namespace: prod

logging:
  level:
    com.aetherkb.conversation: INFO
    com.aetherkb.conversation.mapper: WARN
  file:
    name: /var/logs/aetherkb/conversation-service.log

management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus
```

## 2. API Gateway 路由配置

### 2.1 gateway application.yml

在 api-gateway 模块的 application.yml 中添加：

```yaml
spring:
  cloud:
    gateway:
      routes:
        # conversation-service 路由
        - id: conversation-service
          uri: lb://conversation-service
          predicates:
            - Path=/api/conversation/**
          filters:
            - StripPrefix=0
            - name: RequestRateLimiter
              args:
                redis-rate-limiter.replenishRate: 10
                redis-rate-limiter.burstCapacity: 20
```

### 2.2 路由说明

| 配置项 | 说明 |
|--------|------|
| id | 路由唯一标识 |
| uri | 目标服务地址，lb:// 表示负载均衡 |
| predicates | 路由断言，匹配路径 |
| filters | 过滤器，限流、鉴权等 |

### 2.3 访问方式

通过网关访问：
```
http://gateway-host:gateway-port/api/conversation/**
```

直接访问服务：
```
http://conversation-service-host:8085/api/conversation/**
```

## 3. 与 chat-service 集成

### 3.1 chat-service 依赖配置

在 chat-service 的 pom.xml 中添加：

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>
```

### 3.2 chat-service 启动类配置

```java
package com.aetherkb.chatservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients  // 启用 Feign 客户端
public class ChatServiceApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(ChatServiceApplication.class, args);
    }
}
```

### 3.3 定义 Feign Client

在 chat-service 中创建：

```java
package com.aetherkb.chatservice.client;

import com.aetherkb.common.result.Result;
import com.aetherkb.chatservice.dto.SaveMessageRequest;
import com.aetherkb.chatservice.vo.ContextVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "conversation-service", path = "/api/conversation")
public interface ConversationClient {
    
    /**
     * 创建会话
     */
    @PostMapping("/create")
    Result<Long> createConversation(@RequestBody CreateConversationRequest request,
                                    @RequestHeader("X-User-Id") Long userId);
    
    /**
     * 获取会话上下文
     */
    @GetMapping("/{id}/context")
    Result<List<ContextVO>> getContext(@PathVariable("id") Long conversationId,
                                       @RequestHeader("X-User-Id") Long userId,
                                       @RequestParam(defaultValue = "20") Integer limit);
    
    /**
     * 保存消息
     */
    @PostMapping("/{id}/message")
    Result<Void> saveMessage(@PathVariable("id") Long conversationId,
                             @RequestBody SaveMessageRequest request,
                             @RequestHeader("X-User-Id") Long userId);
}
```

### 3.4 chat-service 中的 DTO

**CreateConversationRequest.java**

```java
package com.aetherkb.chatservice.dto;

import lombok.Data;

@Data
public class CreateConversationRequest {
    private Long kbId;
    private String title;
}
```

**SaveMessageRequest.java**

```java
package com.aetherkb.chatservice.dto;

import lombok.Data;

@Data
public class SaveMessageRequest {
    private String role;
    private String content;
    private Integer tokenCount;
}
```

**ContextVO.java**

```java
package com.aetherkb.chatservice.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ContextVO {
    private String role;
    private String content;
}
```

### 3.5 chat-service 中使用 Feign Client

```java
package com.aetherkb.chatservice.service.impl;

import com.aetherkb.chatservice.client.ConversationClient;
import com.aetherkb.chatservice.dto.CreateConversationRequest;
import com.aetherkb.chatservice.dto.SaveMessageRequest;
import com.aetherkb.chatservice.vo.ContextVO;
import com.aetherkb.common.result.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {
    
    private final ConversationClient conversationClient;
    
    @Override
    public Long createConversation(Long userId, Long kbId) {
        CreateConversationRequest request = new CreateConversationRequest();
        request.setKbId(kbId);
        
        Result<Long> result = conversationClient.createConversation(request, userId);
        
        if (!result.isSuccess()) {
            throw new RuntimeException("创建会话失败: " + result.getMessage());
        }
        
        return result.getData();
    }
    
    @Override
    public List<ContextVO> getConversationContext(Long userId, Long conversationId, Integer limit) {
        Result<List<ContextVO>> result = conversationClient.getContext(conversationId, userId, limit);
        
        if (!result.isSuccess()) {
            throw new RuntimeException("获取上下文失败: " + result.getMessage());
        }
        
        return result.getData();
    }
    
    @Override
    public void saveUserMessage(Long userId, Long conversationId, String content) {
        SaveMessageRequest request = new SaveMessageRequest();
        request.setRole("user");
        request.setContent(content);
        
        Result<Void> result = conversationClient.saveMessage(conversationId, request, userId);
        
        if (!result.isSuccess()) {
            throw new RuntimeException("保存用户消息失败: " + result.getMessage());
        }
    }
    
    @Override
    public void saveAssistantMessage(Long userId, Long conversationId, String content) {
        SaveMessageRequest request = new SaveMessageRequest();
        request.setRole("assistant");
        request.setContent(content);
        
        Result<Void> result = conversationClient.saveMessage(conversationId, request, userId);
        
        if (!result.isSuccess()) {
            throw new RuntimeException("保存助手消息失败: " + result.getMessage());
        }
    }
}
```

### 3.6 Feign 配置优化

在 chat-service 的 application.yml 中添加：

```yaml
feign:
  client:
    config:
      conversation-service:
        connectTimeout: 5000
        readTimeout: 10000
        loggerLevel: basic
  compression:
    request:
      enabled: true
    response:
      enabled: true

# 开启 Feign 日志
logging:
  level:
    com.aetherkb.chatservice.client.ConversationClient: DEBUG
```

## 4. Docker 配置

### 4.1 Dockerfile

```dockerfile
FROM openjdk:25-jdk-slim

LABEL maintainer="aetherkb-team"
LABEL description="AetherKB Conversation Service"

WORKDIR /app

# 复制 JAR 包
COPY target/conversation-service-1.0.0-SNAPSHOT.jar app.jar

# 创建日志目录
RUN mkdir -p /app/logs

# 暴露端口
EXPOSE 8085

# JVM 参数
ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:MaxGCPauseMillis=200"

# 启动命令
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Djava.security.egd=file:/dev/./urandom -jar app.jar"]
```

### 4.2 docker-compose.yml

```yaml
version: '3.8'

services:
  conversation-service:
    build:
      context: ./conversation-service
      dockerfile: Dockerfile
    container_name: conversation-service
    ports:
      - "8085:8085"
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - SPRING_CLOUD_NACOS_DISCOVERY_SERVER_ADDR=nacos:8848
      - SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/aetherkb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
      - SPRING_DATASOURCE_USERNAME=root
      - SPRING_DATASOURCE_PASSWORD=root123
      - SPRING_DATA_REDIS_HOST=redis
      - SPRING_DATA_REDIS_PORT=6379
    depends_on:
      - mysql
      - redis
      - nacos
    networks:
      - aetherkb-network
    restart: unless-stopped
    volumes:
      - ./logs/conversation-service:/app/logs

networks:
  aetherkb-network:
    driver: bridge
```

## 5. Kubernetes 配置

### 5.1 deployment.yaml

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: conversation-service
  namespace: aetherkb
  labels:
    app: conversation-service
spec:
  replicas: 2
  selector:
    matchLabels:
      app: conversation-service
  template:
    metadata:
      labels:
        app: conversation-service
    spec:
      containers:
        - name: conversation-service
          image: aetherkb/conversation-service:latest
          ports:
            - containerPort: 8085
          env:
            - name: SPRING_PROFILES_ACTIVE
              value: "prod"
            - name: SPRING_CLOUD_NACOS_DISCOVERY_SERVER_ADDR
              value: "nacos:8848"
            - name: SPRING_DATASOURCE_URL
              valueFrom:
                secretKeyRef:
                  name: db-secret
                  key: url
            - name: SPRING_DATASOURCE_USERNAME
              valueFrom:
                secretKeyRef:
                  name: db-secret
                  key: username
            - name: SPRING_DATASOURCE_PASSWORD
              valueFrom:
                secretKeyRef:
                  name: db-secret
                  key: password
            - name: SPRING_DATA_REDIS_HOST
              value: "redis"
          resources:
            requests:
              memory: "512Mi"
              cpu: "500m"
            limits:
              memory: "1Gi"
              cpu: "1000m"
          livenessProbe:
            httpGet:
              path: /actuator/health
              port: 8085
            initialDelaySeconds: 60
            periodSeconds: 10
          readinessProbe:
            httpGet:
              path: /actuator/health
              port: 8085
            initialDelaySeconds: 30
            periodSeconds: 5
          volumeMounts:
            - name: logs
              mountPath: /app/logs
      volumes:
        - name: logs
          emptyDir: {}
```

### 5.2 service.yaml

```yaml
apiVersion: v1
kind: Service
metadata:
  name: conversation-service
  namespace: aetherkb
spec:
  selector:
    app: conversation-service
  ports:
    - protocol: TCP
      port: 8085
      targetPort: 8085
  type: ClusterIP
```

## 6. 环境变量配置

### 6.1 必需环境变量

| 变量名 | 说明 | 示例值 |
|--------|------|--------|
| SPRING_PROFILES_ACTIVE | 激活的配置文件 | dev/prod |
| SPRING_CLOUD_NACOS_DISCOVERY_SERVER_ADDR | Nacos 地址 | localhost:8848 |
| SPRING_DATASOURCE_URL | 数据库 URL | jdbc:mysql://... |
| SPRING_DATASOURCE_USERNAME | 数据库用户名 | root |
| SPRING_DATASOURCE_PASSWORD | 数据库密码 | root123 |
| SPRING_DATA_REDIS_HOST | Redis 主机 | localhost |
| SPRING_DATA_REDIS_PORT | Redis 端口 | 6379 |
| JAVA_HOME | Java 安装路径 | /usr/lib/jvm/java-25 |

### 6.2 可选环境变量

| 变量名 | 说明 | 默认值 |
|--------|------|--------|
| SERVER_PORT | 服务端口 | 8085 |
| JAVA_OPTS | JVM 参数 | -Xms512m -Xmx1024m |
| CONVERSATION_DEFAULT_CONTEXT_LIMIT | 默认上下文限制 | 20 |
| CONVERSATION_CONTEXT_CACHE_TTL_MINUTES | 缓存 TTL | 30 |

## 7. Nacos 配置中心（可选）

### 7.1 添加依赖

```xml
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-nacos-config</artifactId>
</dependency>
```

### 7.2 bootstrap.yml

```yaml
spring:
  application:
    name: conversation-service
  cloud:
    nacos:
      config:
        server-addr: localhost:8848
        file-extension: yaml
        shared-configs:
          - data-id: common-config.yaml
            refresh: true
```

### 7.3 Nacos 配置示例

在 Nacos 控制台创建配置：
- Data ID: `conversation-service.yaml`
- Group: `DEFAULT_GROUP`
- 配置内容：

```yaml
conversation:
  default-context-limit: 20
  context-cache-ttl-minutes: 30
  max-message-limit: 100

spring:
  datasource:
    url: jdbc:mysql://mysql:3306/aetherkb?...
    username: root
    password: root123
  data:
    redis:
      host: redis
      port: 6379
```

## 8. 健康检查

### 8.1 Actuator 端点

```bash
# 健康检查
curl http://localhost:8085/actuator/health

# 应用信息
curl http://localhost:8085/actuator/info

# 指标数据
curl http://localhost:8085/actuator/metrics
```

### 8.2 自定义健康指示器

```java
package com.aetherkb.conversation.config;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisHealthIndicator implements HealthIndicator {
    
    private final StringRedisTemplate redisTemplate;
    
    public RedisHealthIndicator(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }
    
    @Override
    public Health health() {
        try {
            redisTemplate.opsForValue().get("health-check");
            return Health.up().withDetail("redis", "connected").build();
        } catch (Exception e) {
            return Health.down(e).withDetail("redis", "disconnected").build();
        }
    }
}
```

## 9. 日志配置

### 9.1 Logback 配置

`src/main/resources/logback-spring.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <include resource="org/springframework/boot/logging/logback/defaults.xml"/>
    
    <property name="LOG_FILE" value="logs/conversation-service.log"/>
    
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>${CONSOLE_LOG_PATTERN}</pattern>
        </encoder>
    </appender>
    
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>${LOG_FILE}</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
            <fileNamePattern>logs/conversation-service.%d{yyyy-MM-dd}.%i.log</fileNamePattern>
            <maxFileSize>10MB</maxFileSize>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
        <encoder>
            <pattern>${FILE_LOG_PATTERN}</pattern>
        </encoder>
    </appender>
    
    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
        <appender-ref ref="FILE"/>
    </root>
    
    <logger name="com.aetherkb.conversation" level="DEBUG"/>
    <logger name="com.aetherkb.conversation.mapper" level="DEBUG"/>
</configuration>
```

## 10. 安全配置

### 10.1 敏感信息加密

使用 Jasypt 加密敏感配置：

```xml
<dependency>
    <groupId>com.github.ulisesbocchio</groupId>
    <artifactId>jasypt-spring-boot-starter</artifactId>
    <version>3.0.5</version>
</dependency>
```

```yaml
spring:
  datasource:
    password: ENC(encrypted_password_here)

jasypt:
  encryptor:
    password: ${JASYPT_ENCRYPTOR_PASSWORD}
```

### 10.2 CORS 配置

```java
package com.aetherkb.conversation.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class CorsConfig {
    
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOriginPattern("*");
        config.addAllowedMethod("*");
        config.addAllowedHeader("*");
        config.setAllowCredentials(true);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        
        return new CorsFilter(source);
    }
}
```

## 11. 性能调优

### 11.1 JVM 参数

```bash
-Xms512m -Xmx1024m
-XX:+UseG1GC
-XX:MaxGCPauseMillis=200
-XX:+HeapDumpOnOutOfMemoryError
-XX:HeapDumpPath=/app/logs/heapdump.hprof
```

### 11.2 数据库连接池调优

根据实际负载调整：

```yaml
spring:
  datasource:
    druid:
      initial-size: 10
      min-idle: 10
      max-active: 50
      max-wait: 30000
```

### 11.3 Redis 连接池调优

```yaml
spring:
  data:
    redis:
      lettuce:
        pool:
          max-active: 20
          max-idle: 10
          min-idle: 5
```

## 12. 监控集成

### 12.1 Prometheus 配置

```yaml
management:
  endpoints:
    web:
      exposure:
        include: prometheus
  metrics:
    export:
      prometheus:
        enabled: true
```

### 12.2 关键监控指标

- JVM 内存使用
- GC 次数和耗时
- 数据库连接池状态
- Redis 连接数
- API 请求 QPS 和 RT
- 错误率

## 13. 相关文档

- [模块概述](./conversation-service模块概述.md)
- [技术栈与依赖](./conversation-service技术栈与依赖.md)
- [架构设计](./conversation-service架构设计.md)
- [核心功能实现](./conversation-service核心功能实现.md)
- [测试指南](./conversation-service测试指南.md)

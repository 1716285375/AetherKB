# user-service 配置与集成

## 1. 应用配置

### 1.1 基础配置
在 `application.yml` 中配置：

```yaml
spring:
  application:
    name: user-service
  
  # 数据库配置
  datasource:
    url: jdbc:mysql://localhost:3306/aetherkb?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=UTC
    username: aetherkb
    password: password
    driver-class-name: com.mysql.cj.jdbc.Driver
  
  # Redis 配置
  redis:
    host: localhost
    port: 6379
    password:
    database: 0
  
  # MyBatis-Plus 配置
mybatis-plus:
  mapper-locations: classpath:mapper/**/*.xml
  type-aliases-package: com.aetherkb.user.entity
  global-config:
    db-config:
      id-type: auto
      logic-delete-field: deleted
      logic-delete-value: 1
      logic-not-delete-value: 0

# 服务器配置
server:
  port: 8081
  servlet:
    context-path: /

# JWT 配置
jwt:
  secret: your-secret-key
  access-token-expire: 3600
  refresh-token-expire: 604800

# 日志配置
logging:
  level:
    com.aetherkb.user: info
```

### 1.2 环境配置

#### 开发环境配置 (`application-dev.yml`)
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/aetherkb_dev?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=UTC
  redis:
    host: localhost
```

#### 测试环境配置 (`application-test.yml`)
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/aetherkb_test?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=UTC
  redis:
    host: localhost
```

#### 生产环境配置 (`application-prod.yml`)
```yaml
spring:
  datasource:
    url: jdbc:mysql://mysql:3306/aetherkb?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=UTC
  redis:
    host: redis

jwt:
  secret: ${JWT_SECRET}
```

## 2. 服务集成

### 2.1 服务注册与发现

#### Nacos 配置
在 `application.yml` 中添加 Nacos 配置：

```yaml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
        namespace: aetherkb
        group: DEFAULT_GROUP
      config:
        server-addr: localhost:8848
        namespace: aetherkb
        group: DEFAULT_GROUP
        file-extension: yaml
```

### 2.2 API 网关集成

#### 网关路由配置
在 API 网关的 `application.yml` 中配置路由：

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: user-service
          uri: lb://user-service
          predicates:
            - Path=/api/user/**
          filters:
            - StripPrefix=0
```

### 2.3 数据库集成

#### 数据库连接池配置
在 `application.yml` 中配置 Hikari 连接池：

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 10
      minimum-idle: 5
      connection-timeout: 30000
      idle-timeout: 600000
      max-lifetime: 1800000
```

### 2.4 缓存集成

#### Redis 连接池配置
在 `application.yml` 中配置 Redis 连接池：

```yaml
spring:
  redis:
    jedis:
      pool:
        max-active: 8
        max-wait: -1
        max-idle: 8
        min-idle: 0
```

## 3. 集成测试

### 3.1 依赖配置
在 `pom.xml` 中添加测试依赖：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>mybatis-plus-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.mockito</groupId>
    <artifactId>mockito-core</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.assertj</groupId>
    <artifactId>assertj-core</artifactId>
    <scope>test</scope>
</dependency>
```

### 3.2 测试配置
创建 `application-test.yml` 配置文件：

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:testdb
    driver-class-name: org.h2.Driver
    username: sa
    password:
  redis:
    host: localhost
    port: 6379
    database: 1

mybatis-plus:
  global-config:
    db-config:
      id-type: auto

jwt:
  secret: test-secret-key
  access-token-expire: 3600
  refresh-token-expire: 604800
```

### 3.3 测试用例
编写集成测试用例，测试用户注册、登录、获取用户信息等功能。

## 4. 部署配置

### 4.1 Docker 配置

#### Dockerfile
```dockerfile
FROM openjdk:25-jdk-alpine

WORKDIR /app

COPY target/user-service-1.0.0-SNAPSHOT.jar user-service.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "user-service.jar"]
```

#### docker-compose 配置
在 `docker-compose.yml` 中添加 user-service 服务：

```yaml
version: '3.8'
services:
  user-service:
    build: ./user-service
    ports:
      - "8081:8081"
    depends_on:
      - mysql
      - redis
      - nacos
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - JWT_SECRET=your-secret-key
    restart: always
```

### 4.2 环境变量配置
在生产环境中，使用环境变量配置敏感信息：

- `DB_URL`: 数据库连接 URL
- `DB_USERNAME`: 数据库用户名
- `DB_PASSWORD`: 数据库密码
- `REDIS_HOST`: Redis 主机地址
- `REDIS_PORT`: Redis 端口
- `JWT_SECRET`: JWT 密钥
- `NACOS_SERVER_ADDR`: Nacos 服务地址

## 5. 监控与告警

### 5.1 Spring Boot Actuator 配置
在 `application.yml` 中配置 Actuator：

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      show-details: always
```

### 5.2 Prometheus 集成
配置 Prometheus 抓取 user-service 的指标：

```yaml
scrape_configs:
  - job_name: 'user-service'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['user-service:8081']
```

### 5.3 Grafana 监控面板
创建 Grafana 监控面板，监控用户服务的各项指标：
- 请求量
- 响应时间
- 错误率
- 内存使用情况
- CPU 使用情况

## 6. 日志配置

### 6.1 日志级别配置
在 `application.yml` 中配置日志级别：

```yaml
logging:
  level:
    com.aetherkb.user: info
    org.springframework.security: warn
    org.springframework.web: warn
    com.baomidou.mybatisplus: warn

  # 日志文件配置
  file:
    name: logs/user-service.log
  pattern:
    console: '%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n'
    file: '%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n'
```

### 6.2 日志收集
集成 ELK 或 Loki 收集和分析日志：
- 配置 Logstash 或 Fluentd 收集日志
- 使用 Elasticsearch 存储日志
- 使用 Kibana 或 Grafana 查看日志
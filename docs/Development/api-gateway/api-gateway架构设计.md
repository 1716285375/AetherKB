# api-gateway 架构设计

## 1. 系统架构

api-gateway 作为整个系统的统一入口，采用分层架构设计，与其他微服务通过服务注册与发现进行交互。

### 1.1 整体架构

```mermaid
flowchart TD
    Client[客户端] --> Gateway[API Gateway]
    Gateway --> UserService[user-service]
    Gateway --> KnowledgeService[knowledge-service]
    Gateway --> TaskService[task-service]
    Gateway --> ChatService[chat-service]
    Gateway --> ConversationService[conversation-service]
    Gateway --> Nacos[Nacos 服务注册中心]
    UserService --> Nacos
    KnowledgeService --> Nacos
    TaskService --> Nacos
    ChatService --> Nacos
    ConversationService --> Nacos
    Gateway --> Redis[Redis 缓存]
    UserService --> Redis
```

### 1.2 网关内部架构

```mermaid
flowchart TD
    Client[客户端请求] --> Gateway
    Gateway --> RequestIdFilter[RequestId 过滤器]
    RequestIdFilter --> LoggingFilter[日志过滤器]
    LoggingFilter --> AuthFilter[认证过滤器]
    AuthFilter --> Route[路由转发]
    Route --> UserService[user-service]
    Route --> KnowledgeService[knowledge-service]
    Route --> OtherServices[其他服务]
    UserService --> Fallback[Fallback 处理]
    KnowledgeService --> Fallback
    OtherServices --> Fallback
    Fallback --> Response[响应返回]
```

## 2. 目录结构

```text
api-gateway
├── src/main/java/com/aetherkb/gateway
│   ├── config
│   │   ├── GatewayConfig.java         # 网关配置
│   │   └── SecurityIgnoreConfig.java  # 白名单配置
│   ├── filter
│   │   ├── AuthFilter.java            # 认证过滤器
│   │   ├── LoggingFilter.java         # 日志过滤器
│   │   └── RequestIdFilter.java       # 请求 ID 过滤器
│   ├── util
│   │   └── JwtUtil.java               # JWT 工具类
│   ├── controller
│   │   └── FallbackController.java    # 降级控制器
│   └── GatewayApplication.java        # 主启动类
├── src/main/resources
│   ├── application.yml                # 应用配置
│   └── bootstrap.yml                 # 启动配置
└── pom.xml                            # Maven 配置
```

## 3. 核心流程图

### 3.1 请求处理流程

```mermaid
sequenceDiagram
    participant Client as 客户端
    participant Gateway as API Gateway
    participant Filter as 过滤器链
    participant Route as 路由
    participant Service as 微服务
    participant Fallback as 降级处理

    Client->>Gateway: 发送请求
    Gateway->>Filter: 执行 RequestId 过滤器
    Filter->>Filter: 执行日志过滤器
    Filter->>Filter: 执行认证过滤器
    
    alt 请求在白名单
        Filter->>Route: 直接放行
    else 请求需要认证
        Filter->>Filter: 验证 JWT 令牌
        alt 令牌有效
            Filter->>Route: 解析 userId 并透传
        else 令牌无效
            Filter-->>Client: 返回 401 未授权
        end
    end
    
    Route->>Service: 转发请求到微服务
    
    alt 微服务正常
        Service-->>Gateway: 返回响应
        Gateway-->>Client: 返回响应
    else 微服务异常
        Service-->>Fallback: 触发降级
        Fallback-->>Gateway: 返回降级响应
        Gateway-->>Client: 返回降级响应
    end
```

### 3.2 认证流程

```mermaid
sequenceDiagram
    participant Client as 客户端
    participant Gateway as API Gateway
    participant Redis as Redis
    participant Service as user-service

    Client->>Gateway: 发送请求（带 token）
    Gateway->>Gateway: 解析 token
    alt token 格式正确
        Gateway->>Redis: 检查 token 是否在黑名单
        alt token 不在黑名单
            Gateway->>Gateway: 验证 token 签名
            alt token 有效
                Gateway->>Gateway: 解析 userId
                Gateway->>Service: 透传 X-User-Id
                Service-->>Gateway: 处理请求
                Gateway-->>Client: 返回响应
            else token 无效
                Gateway-->>Client: 返回 401 未授权
            end
        else token 在黑名单
            Gateway-->>Client: 返回 401 未授权
        end
    else token 格式错误
        Gateway-->>Client: 返回 401 未授权
    end
```

## 4. 配置设计

### 4.1 应用配置 (`application.yml`)

```yaml
server:
  port: 8080

spring:
  application:
    name: api-gateway
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
      config:
        server-addr: localhost:8848
        file-extension: yaml
    gateway:
      discovery:
        locator:
          enabled: false
      routes:
        - id: user-service
          uri: lb://user-service
          predicates:
            - Path=/api/user/**
          filters:
            - name: CircuitBreaker
              args:
                name: userService
                fallbackUri: forward:/fallback/user

logging:
  level:
    org.springframework.cloud.gateway: INFO
    com.aetherkb.gateway: DEBUG

jwt:
  secret: ${JWT_SECRET:your-secret-key}
```

### 4.2 白名单配置

```java
public final class SecurityIgnoreConfig {
    public static final List<String> WHITE_LIST = List.of(
        "/api/user/login",
        "/api/user/register",
        "/api/user/refresh",
        "/fallback",
        "/actuator"
    );
}
```

## 5. 核心组件设计

### 5.1 JwtUtil
- **功能**：解析和验证 JWT 令牌
- **核心方法**：
  - `parseToken(String token)`：解析令牌
  - `validateToken(String token)`：验证令牌
  - `getUserIdFromToken(String token)`：从令牌中获取用户 ID

### 5.2 AuthFilter
- **功能**：认证过滤器，验证用户身份
- **核心逻辑**：
  - 检查请求是否在白名单
  - 验证 JWT 令牌
  - 解析用户 ID 并透传

### 5.3 LoggingFilter
- **功能**：记录请求日志
- **核心字段**：
  - requestId
  - path
  - method
  - clientIp
  - userId（如果有）
  - statusCode
  - duration

### 5.4 RequestIdFilter
- **功能**：为每个请求生成唯一的 requestId
- **核心逻辑**：
  - 生成 UUID 作为 requestId
  - 将 requestId 放入请求头

### 5.5 FallbackController
- **功能**：处理服务降级
- **核心方法**：
  - `/fallback/user`：user-service 降级处理
  - `/fallback/knowledge`：knowledge-service 降级处理

## 6. 服务发现与注册

### 6.1 注册到 Nacos
- 网关启动时自动注册到 Nacos
- 其他微服务也注册到 Nacos
- 网关通过服务名发现并调用微服务

### 6.2 负载均衡
- 使用 Spring Cloud LoadBalancer 实现负载均衡
- 支持多种负载均衡策略
- 提高系统可用性和扩展性

## 7. 容错机制

### 7.1 熔断
- 使用 Resilience4j 实现熔断
- 当下游服务异常时，触发熔断，返回降级响应
- 避免级联失败

### 7.2 降级
- 实现 FallbackController 处理降级逻辑
- 为不同服务提供不同的降级策略
- 提高系统稳定性

## 8. 安全性设计

### 8.1 JWT 认证
- 使用 JWT 进行身份验证
- 令牌包含用户信息，无状态设计
- 支持令牌过期和刷新

### 8.2 黑名单机制
- 使用 Redis 存储已注销的令牌
- 防止令牌被重复使用
- 提高系统安全性

### 8.3 白名单管理
- 对公开接口进行白名单配置
- 无需令牌即可访问的接口管理
- 提高系统灵活性
# api-gateway 测试策略与环境

## 1. 测试目标

### 1.1 功能测试目标
- 验证网关的路由转发功能是否正常
- 验证 JWT 认证和授权机制是否有效
- 验证白名单配置是否正确
- 验证用户身份透传是否正常
- 验证服务降级和熔断机制是否有效

### 1.2 性能测试目标
- 验证网关的并发处理能力
- 测试网关在高负载下的性能表现
- 确定网关的最大吞吐量
- 验证网关的响应时间是否符合要求

### 1.3 安全测试目标
- 验证 JWT 令牌的安全性
- 测试认证和授权机制
- 检查是否存在安全漏洞
- 验证黑名单机制是否有效

## 2. 测试类型

### 2.1 单元测试
- **测试范围**：测试网关的核心组件，如 JwtUtil、过滤器等
- **测试工具**：JUnit 5、Mockito、AssertJ
- **测试目标**：确保每个组件的功能正确性

### 2.2 集成测试
- **测试范围**：测试网关与其他微服务的集成
- **测试工具**：Spring Boot Test、TestContainers、RestAssured
- **测试目标**：确保网关与其他服务的交互正常

### 2.3 接口测试
- **测试范围**：测试网关的 HTTP 接口
- **测试工具**：Postman、Apifox
- **测试目标**：验证接口的输入输出是否符合预期

### 2.4 性能测试
- **测试范围**：测试网关的并发处理能力
- **测试工具**：JMeter、Gatling
- **测试目标**：验证网关的性能指标

### 2.5 安全测试
- **测试范围**：测试网关的安全性
- **测试工具**：OWASP ZAP、Burp Suite
- **测试目标**：发现和修复安全漏洞

## 3. 测试环境

### 3.1 本地开发环境
- **操作系统**：Windows 10/11、macOS、Linux
- **JDK**：JDK 21
- **Maven**：3.9.0+
- **Redis**：7.0+
- **Nacos**：2.3.0+
- **Docker**：20.10+（可选）

### 3.2 测试工具
- **JUnit 5**：单元测试框架
- **Mockito**：模拟测试
- **AssertJ**：断言库
- **Spring Boot Test**：集成测试
- **TestContainers**：容器化测试
- **RestAssured**：API 测试
- **JMeter**：性能测试
- **Postman**：接口测试

### 3.3 环境配置

#### 3.3.1 本地开发环境配置

```yaml
# application.yml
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
        namespace: aetherkb
        group: DEFAULT_GROUP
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
      default-filters:
        - name: Retry
          args:
            retries: 1
            statuses: BAD_GATEWAY,SERVICE_UNAVAILABLE
            methods: GET,POST
            backoff:
              firstBackoff: 50ms
              maxBackoff: 200ms
              factor: 2
              basedOnPreviousValue: false
  
  redis:
    host: localhost
    port: 6379
    password:
    database: 0
    timeout: 5000ms

logging:
  level:
    root: INFO
    org.springframework.cloud.gateway: DEBUG
    com.aetherkb.gateway: DEBUG
    org.springframework.data.redis: INFO

jwt:
  secret: your-secret-key-change-in-production

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: when_authorized
```

#### 3.3.2 Docker 测试环境配置

```yaml
# docker-compose.yml
version: '3.8'
services:
  nacos:
    image: nacos/nacos-server:v2.3.0
    ports:
      - "8848:8848"
    environment:
      - MODE=standalone
    volumes:
      - nacos-data:/home/nacos/data

  redis:
    image: redis:7.0-alpine
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data

  user-service:
    build: ./user-service
    ports:
      - "8081:8081"
    depends_on:
      - nacos
      - redis
    environment:
      - SPRING_PROFILES_ACTIVE=docker
      - NACOS_SERVER_ADDR=nacos:8848
      - REDIS_HOST=redis
      - REDIS_PORT=6379

  api-gateway:
    build: ./api-gateway
    ports:
      - "8080:8080"
    depends_on:
      - nacos
      - redis
      - user-service
    environment:
      - SPRING_PROFILES_ACTIVE=docker
      - NACOS_SERVER_ADDR=nacos:8848
      - REDIS_HOST=redis
      - REDIS_PORT=6379
      - JWT_SECRET=your-secret-key

volumes:
  nacos-data:
  redis-data:
```

## 4. 测试数据准备

### 4.1 用户数据
```sql
-- 创建测试用户
INSERT INTO user (id, username, password, email, status, create_time, update_time)
VALUES 
(1, 'testuser', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', 'test@example.com', 1, NOW(), NOW());
```

### 4.2 测试令牌
- **有效令牌**：通过登录接口获取
- **过期令牌**：使用过期时间已过的令牌
- **无效令牌**：使用格式错误的令牌
- **黑名单令牌**：已注销的令牌

## 5. 测试覆盖率目标

| 测试类型 | 覆盖率目标 | 说明 |
|---------|-----------|------|
| 单元测试 | > 90% | 核心组件的测试覆盖率 |
| 集成测试 | > 80% | 集成场景的测试覆盖率 |
| 接口测试 | 100% | 所有接口的测试覆盖率 |
| 性能测试 | 符合要求 | 满足性能指标要求 |
| 安全测试 | 无高危漏洞 | 无高危安全漏洞 |

## 6. 测试执行计划

### 6.1 测试阶段
1. **单元测试阶段**：开发完成后立即执行
2. **集成测试阶段**：单元测试通过后执行
3. **接口测试阶段**：集成测试通过后执行
4. **性能测试阶段**：功能测试通过后执行
5. **安全测试阶段**：性能测试通过后执行

### 6.2 测试频率
- **单元测试**：每次代码提交后执行
- **集成测试**：每天执行一次
- **接口测试**：每次代码提交后执行
- **性能测试**：每周执行一次
- **安全测试**：每月执行一次

## 7. 测试报告

### 7.1 测试报告内容
- 测试概要
- 测试环境
- 测试用例执行情况
- 测试结果统计
- 缺陷统计
- 性能指标
- 安全评估
- 测试结论

### 7.2 测试报告格式
- **HTML 格式**：便于查看和分享
- **PDF 格式**：便于归档和打印
- **Excel 格式**：便于数据分析

## 8. 测试最佳实践

### 8.1 测试编写原则
- **独立性**：每个测试用例应该独立，不依赖其他测试用例
- **可重复性**：测试用例应该可以重复执行，结果一致
- **可读性**：测试用例应该清晰易懂，便于维护
- **完整性**：测试用例应该覆盖所有关键场景

### 8.2 测试数据管理
- **测试数据隔离**：测试数据应该与生产数据隔离
- **测试数据清理**：测试完成后应该清理测试数据
- **测试数据版本控制**：测试数据应该纳入版本控制

### 8.3 测试环境管理
- **环境一致性**：测试环境应该与生产环境保持一致
- **环境可复现**：测试环境应该可以快速复现
- **环境监控**：测试环境应该进行监控，确保稳定运行

## 9. 测试问题处理

### 9.1 问题分类
- **功能问题**：功能不符合预期
- **性能问题**：性能不满足要求
- **安全问题**：存在安全漏洞
- **环境问题**：测试环境配置问题

### 9.2 问题处理流程
1. **问题发现**：测试过程中发现问题
2. **问题记录**：记录问题的详细信息
3. **问题分析**：分析问题的根本原因
4. **问题修复**：修复问题
5. **问题验证**：验证问题是否已修复
6. **问题关闭**：关闭问题

### 9.3 问题优先级
- **P0**：严重问题，立即修复
- **P1**：重要问题，尽快修复
- **P2**：一般问题，计划修复
- **P3**：轻微问题，有时间再修复

## 10. 测试总结

通过制定详细的测试策略和准备完善的测试环境，可以确保 api-gateway 模块的质量和稳定性。测试过程中应该遵循测试最佳实践，及时发现和解决问题，不断提高测试效率和测试质量。
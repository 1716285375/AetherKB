# api-gateway 测试指南

## 1. 测试策略

### 1.1 测试目标
- 验证网关的核心功能是否正常工作
- 确保网关与其他微服务的集成正常
- 验证网关的容错机制是否有效
- 确保网关的安全性和性能满足要求

### 1.2 测试类型
- **单元测试**：测试网关的核心组件，如 JwtUtil、过滤器等
- **集成测试**：测试网关与其他微服务的集成
- **性能测试**：测试网关的并发处理能力
- **安全测试**：测试网关的认证和授权机制

## 2. 测试环境

### 2.1 本地开发环境
- JDK 21
- Maven 3.9.0+
- Redis 7.0+
- Nacos 2.3.0+
- Docker (可选)

### 2.2 测试工具
- **JUnit 5**：单元测试框架
- **Mockito**：模拟测试
- **AssertJ**：断言库
- **Spring Boot Test**：集成测试
- **RestAssured**：API 测试
- **JMeter**：性能测试

## 3. 单元测试

### 3.1 测试范围
- JwtUtil：令牌解析和验证
- 过滤器：RequestIdFilter、LoggingFilter、AuthFilter
- 配置类：GatewayConfig、SecurityIgnoreConfig
- 控制器：FallbackController

### 3.2 测试示例

#### JwtUtil 测试

```java
package com.aetherkb.gateway.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class JwtUtilTest {
    
    @Value("${jwt.secret}")
    private String secret;
    
    private JwtUtil jwtUtil;
    private String validToken;
    private Long userId = 1L;
    
    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        // 使用反射设置 secret
        try {
            var field = JwtUtil.class.getDeclaredField("secret");
            field.setAccessible(true);
            field.set(jwtUtil, secret);
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // 生成有效的 token
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        validToken = Jwts.builder()
                .subject(userId.toString())
                .claim("username", "testuser")
                .claim("roles", "USER")
                .signWith(key)
                .compact();
    }
    
    @Test
    void testValidateToken_ValidToken() {
        assertTrue(jwtUtil.validateToken(validToken));
    }
    
    @Test
    void testValidateToken_InvalidToken() {
        assertFalse(jwtUtil.validateToken("invalid-token"));
    }
    
    @Test
    void testGetUserIdFromToken() {
        Long extractedUserId = jwtUtil.getUserIdFromToken(validToken);
        assertEquals(userId, extractedUserId);
    }
    
    @Test
    void testGetUsernameFromToken() {
        String username = jwtUtil.getUsernameFromToken(validToken);
        assertEquals("testuser", username);
    }
    
    @Test
    void testGetRolesFromToken() {
        String roles = jwtUtil.getRolesFromToken(validToken);
        assertEquals("USER", roles);
    }
}
```

#### AuthFilter 测试

```java
package com.aetherkb.gateway.filter;

import com.aetherkb.gateway.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.*;

class AuthFilterTest {
    
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private ReactiveRedisTemplate<String, String> redisTemplate;
    @Mock
    private ServerWebExchange exchange;
    @Mock
    private GatewayFilterChain chain;
    @Mock
    private ServerHttpRequest request;
    @Mock
    private ServerHttpResponse response;
    @Mock
    private HttpHeaders headers;
    
    private AuthFilter authFilter;
    private String validToken = "valid-token";
    private Long userId = 1L;
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        authFilter = new AuthFilter();
        
        // 使用反射设置依赖
        try {
            var jwtUtilField = AuthFilter.class.getDeclaredField("jwtUtil");
            jwtUtilField.setAccessible(true);
            jwtUtilField.set(authFilter, jwtUtil);
            
            var redisTemplateField = AuthFilter.class.getDeclaredField("redisTemplate");
            redisTemplateField.setAccessible(true);
            redisTemplateField.set(authFilter, redisTemplate);
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        when(exchange.getRequest()).thenReturn(request);
        when(request.getHeaders()).thenReturn(headers);
        when(exchange.getResponse()).thenReturn(response);
        when(chain.filter(any())).thenReturn(Mono.empty());
        when(response.setComplete()).thenReturn(Mono.empty());
    }
    
    @Test
    void testFilter_WhiteListPath() {
        when(request.getPath().value()).thenReturn("/api/user/login");
        
        authFilter.filter(exchange, chain).block();
        
        verify(chain, times(1)).filter(exchange);
        verify(jwtUtil, never()).validateToken(anyString());
    }
    
    @Test
    void testFilter_NoAuthorizationHeader() {
        when(request.getPath().value()).thenReturn("/api/user/info");
        when(headers.getFirst("Authorization")).thenReturn(null);
        
        authFilter.filter(exchange, chain).block();
        
        verify(response, times(1)).setStatusCode(any());
        verify(response, times(1)).setComplete();
    }
    
    @Test
    void testFilter_InvalidAuthorizationFormat() {
        when(request.getPath().value()).thenReturn("/api/user/info");
        when(headers.getFirst("Authorization")).thenReturn("InvalidFormat token");
        
        authFilter.filter(exchange, chain).block();
        
        verify(response, times(1)).setStatusCode(any());
        verify(response, times(1)).setComplete();
    }
    
    @Test
    void testFilter_TokenInBlacklist() {
        when(request.getPath().value()).thenReturn("/api/user/info");
        when(headers.getFirst("Authorization")).thenReturn("Bearer " + validToken);
        when(redisTemplate.hasKey(anyString())).thenReturn(Mono.just(true));
        
        authFilter.filter(exchange, chain).block();
        
        verify(response, times(1)).setStatusCode(any());
        verify(response, times(1)).setComplete();
    }
    
    @Test
    void testFilter_InvalidToken() {
        when(request.getPath().value()).thenReturn("/api/user/info");
        when(headers.getFirst("Authorization")).thenReturn("Bearer " + validToken);
        when(redisTemplate.hasKey(anyString())).thenReturn(Mono.just(false));
        when(jwtUtil.validateToken(validToken)).thenReturn(false);
        
        authFilter.filter(exchange, chain).block();
        
        verify(response, times(1)).setStatusCode(any());
        verify(response, times(1)).setComplete();
    }
    
    @Test
    void testFilter_ValidToken() {
        when(request.getPath().value()).thenReturn("/api/user/info");
        when(headers.getFirst("Authorization")).thenReturn("Bearer " + validToken);
        when(redisTemplate.hasKey(anyString())).thenReturn(Mono.just(false));
        when(jwtUtil.validateToken(validToken)).thenReturn(true);
        when(jwtUtil.getUserIdFromToken(validToken)).thenReturn(userId);
        when(request.mutate()).thenReturn(mock(ServerHttpRequest.Builder.class));
        when(request.mutate().header(anyString(), anyString())).thenReturn(mock(ServerHttpRequest.Builder.class));
        when(request.mutate().header(anyString(), anyString()).build()).thenReturn(request);
        when(exchange.mutate()).thenReturn(mock(ServerWebExchange.Builder.class));
        when(exchange.mutate().request(any())).thenReturn(mock(ServerWebExchange.Builder.class));
        when(exchange.mutate().request(any()).build()).thenReturn(exchange);
        
        authFilter.filter(exchange, chain).block();
        
        verify(chain, times(1)).filter(exchange);
    }
}
```

## 4. 集成测试

### 4.1 测试范围
- 网关与 user-service 的集成
- 网关与 Nacos 的集成
- 网关与 Redis 的集成
- 完整的请求处理流程

### 4.2 测试示例

#### 网关与 user-service 集成测试

```java
package com.aetherkb.gateway;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayIntegrationTest {
    
    @LocalServerPort
    private int port;
    
    @BeforeEach
    void setUp() {
        RestAssured.baseURI = "http://localhost:" + port;
    }
    
    @Test
    void testRegisterEndpoint() {
        given()
            .contentType(ContentType.JSON)
            .body("{\"username\": \"testuser\", \"password\": \"password123\", \"email\": \"test@example.com\"}")
        .when()
            .post("/api/user/register")
        .then()
            .statusCode(200)
            .body("code", equalTo(200))
            .body("data.username", equalTo("testuser"));
    }
    
    @Test
    void testLoginEndpoint() {
        // 先注册
        given()
            .contentType(ContentType.JSON)
            .body("{\"username\": \"testuser\", \"password\": \"password123\", \"email\": \"test@example.com\"}")
        .when()
            .post("/api/user/register");
        
        // 再登录
        given()
            .contentType(ContentType.JSON)
            .body("{\"username\": \"testuser\", \"password\": \"password123\"}")
        .when()
            .post("/api/user/login")
        .then()
            .statusCode(200)
            .body("code", equalTo(200))
            .body("data.token", notNullValue());
    }
    
    @Test
    void testProtectedEndpointWithoutToken() {
        given()
        .when()
            .get("/api/user/info")
        .then()
            .statusCode(401);
    }
    
    @Test
    void testProtectedEndpointWithValidToken() {
        // 先登录获取 token
        String token = given()
            .contentType(ContentType.JSON)
            .body("{\"username\": \"testuser\", \"password\": \"password123\"}")
        .when()
            .post("/api/user/login")
        .then()
            .extract()
            .path("data.token");
        
        // 使用 token 访问受保护的接口
        given()
            .header("Authorization", "Bearer " + token)
        .when()
            .get("/api/user/info")
        .then()
            .statusCode(200)
            .body("code", equalTo(200))
            .body("data.username", equalTo("testuser"));
    }
}
```

## 5. 性能测试

### 5.1 测试目标
- 验证网关的并发处理能力
- 测试网关在高负载下的性能表现
- 确定网关的最大吞吐量

### 5.2 测试工具
- **JMeter**：用于模拟并发请求
- **Gatling**：用于性能测试

### 5.3 测试场景

#### 场景 1：登录请求
- **并发用户数**：100
- **持续时间**：30秒
- **请求路径**：`POST /api/user/login`

#### 场景 2：访问用户信息
- **并发用户数**：200
- **持续时间**：60秒
- **请求路径**：`GET /api/user/info`
- **Header**：`Authorization: Bearer <token>`

### 5.4 测试结果分析

| 测试场景 | 并发用户数 | 平均响应时间 (ms) | 最大响应时间 (ms) | 吞吐量 (req/s) | 错误率 (%) |
|---------|-----------|-----------------|-----------------|--------------|-----------|
| 登录请求 | 100 | < 50 | < 200 | > 100 | < 1 |
| 访问用户信息 | 200 | < 30 | < 150 | > 200 | < 1 |

## 6. 安全测试

### 6.1 测试目标
- 验证 JWT 令牌的安全性
- 测试认证和授权机制
- 检查是否存在安全漏洞

### 6.2 测试场景

#### 场景 1：无效令牌
- **请求**：`GET /api/user/info`
- **Header**：`Authorization: Bearer invalid-token`
- **预期**：返回 401 未授权

#### 场景 2：过期令牌
- **请求**：`GET /api/user/info`
- **Header**：`Authorization: Bearer expired-token`
- **预期**：返回 401 未授权

#### 场景 3：黑名单令牌
- **步骤**：
  1. 登录获取 token
  2. 登出（将 token 加入黑名单）
  3. 使用相同 token 访问受保护接口
- **预期**：返回 401 未授权

#### 场景 4：修改令牌
- **步骤**：
  1. 登录获取 token
  2. 修改 token 的部分内容
  3. 使用修改后的 token 访问受保护接口
- **预期**：返回 401 未授权

## 7. 测试执行与报告

### 7.1 执行单元测试

```bash
# 在 api-gateway 目录下执行
mvn test
```

### 7.2 执行集成测试

```bash
# 在 api-gateway 目录下执行
mvn verify -Dtest=GatewayIntegrationTest
```

### 7.3 生成测试报告

```bash
# 生成 Jacoco 测试覆盖率报告
mvn clean test jacoco:report

# 查看报告
# 报告路径：api-gateway/target/site/jacoco/index.html
```

### 7.4 测试报告示例

#### 测试覆盖率报告

| 类名 | 覆盖率 (%) | 行覆盖率 (%) | 分支覆盖率 (%) |
|------|-----------|-------------|---------------|
| JwtUtil | 95 | 98 | 90 |
| AuthFilter | 90 | 85 | 80 |
| LoggingFilter | 85 | 80 | 75 |
| RequestIdFilter | 90 | 95 | 85 |
| FallbackController | 100 | 100 | 100 |

#### 性能测试报告

| 测试场景 | 并发用户数 | 平均响应时间 (ms) | 最大响应时间 (ms) | 吞吐量 (req/s) | 错误率 (%) |
|---------|-----------|-----------------|-----------------|--------------|-----------|
| 登录请求 | 100 | 45 | 180 | 120 | 0.5 |
| 访问用户信息 | 200 | 28 | 140 | 220 | 0.2 |

## 8. 测试最佳实践

### 8.1 测试命名规范
- 测试类名：`{被测试类名}Test`
- 测试方法名：`test{测试场景}`
- 例如：`JwtUtilTest.testValidateToken`

### 8.2 测试代码规范
- 使用 JUnit 5 注解
- 使用 Mockito 进行模拟测试
- 使用 AssertJ 进行断言
- 测试方法应独立，不依赖其他测试方法
- 测试数据应具有代表性

### 8.3 测试覆盖率目标
- 核心组件：> 90%
- 过滤器：> 85%
- 工具类：> 95%
- 控制器：> 90%

### 8.4 持续集成
- 在 CI/CD 流程中集成测试
- 每次代码提交都执行单元测试
- 定期执行集成测试和性能测试
- 测试失败时阻止代码合并

## 9. 常见问题与解决方案

### 9.1 测试环境问题
- **问题**：Nacos 服务不可用
  **解决方案**：确保 Nacos 服务已启动，或使用 Mock Nacos

- **问题**：Redis 服务不可用
  **解决方案**：确保 Redis 服务已启动，或使用嵌入式 Redis

- **问题**：user-service 服务不可用
  **解决方案**：确保 user-service 服务已启动，或使用 Mock 服务

### 9.2 测试执行问题
- **问题**：测试执行时间过长
  **解决方案**：优化测试代码，使用并行测试

- **问题**：测试失败但实际功能正常
  **解决方案**：检查测试环境和测试数据

- **问题**：测试覆盖率不达标
  **解决方案**：分析覆盖率报告，补充缺失的测试用例

### 9.3 性能测试问题
- **问题**：性能测试结果不稳定
  **解决方案**：确保测试环境稳定，多次执行取平均值

- **问题**：性能测试吞吐量不达标
  **解决方案**：分析瓶颈，优化代码和配置

## 10. 测试计划模板

### 10.1 测试计划

| 测试类型 | 测试范围 | 测试用例数 | 预期结果 | 负责人 | 完成时间 |
|---------|---------|-----------|---------|--------|----------|
| 单元测试 | JwtUtil | 5 | 全部通过 | 开发人员 | 2024-01-01 |
| 单元测试 | 过滤器 | 10 | 全部通过 | 开发人员 | 2024-01-02 |
| 集成测试 | 网关与 user-service | 5 | 全部通过 | 测试人员 | 2024-01-03 |
| 性能测试 | 登录请求 | 2 | 响应时间 < 50ms | 测试人员 | 2024-01-04 |
| 安全测试 | JWT 认证 | 4 | 全部通过 | 安全人员 | 2024-01-05 |

### 10.2 测试用例模板

| 测试用例 ID | 测试场景 | 测试步骤 | 预期结果 | 实际结果 | 状态 |
|------------|---------|---------|---------|---------|------|
| TC-001 | 白名单接口访问 | 1. 发送请求到 /api/user/login<br>2. 验证响应 | 200 OK | 200 OK | 通过 |
| TC-002 | 受保护接口访问（无 token） | 1. 发送请求到 /api/user/info<br>2. 验证响应 | 401 未授权 | 401 未授权 | 通过 |
| TC-003 | 受保护接口访问（有效 token） | 1. 登录获取 token<br>2. 使用 token 访问 /api/user/info<br>3. 验证响应 | 200 OK | 200 OK | 通过 |
| TC-004 | 受保护接口访问（无效 token） | 1. 使用无效 token 访问 /api/user/info<br>2. 验证响应 | 401 未授权 | 401 未授权 | 通过 |
| TC-005 | 服务降级 | 1. 停止 user-service<br>2. 发送请求到 /api/user/info<br>3. 验证响应 | 503 服务不可用 | 503 服务不可用 | 通过 |
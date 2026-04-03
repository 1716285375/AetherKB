# api-gateway 单元测试与集成测试

## 1. 单元测试

### 1.1 JwtUtil 单元测试

#### 测试类：JwtUtilTest

```java
package com.aetherkb.apigateway.util;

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

### 1.2 AuthFilter 单元测试

#### 测试类：AuthFilterTest

```java
package com.aetherkb.apigateway.filter;

import com.aetherkb.apigateway.config.SecurityIgnoreConfig;
import com.aetherkb.apigateway.util.JwtUtil;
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

### 1.3 LoggingFilter 单元测试

#### 测试类：LoggingFilterTest

```java
package com.aetherkb.apigateway.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.*;

class LoggingFilterTest {
    
    @Mock
    private ServerWebExchange exchange;
    @Mock
    private GatewayFilterChain chain;
    @Mock
    private ServerHttpRequest request;
    @Mock
    private ServerHttpResponse response;
    
    private LoggingFilter loggingFilter;
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        loggingFilter = new LoggingFilter();
        
        when(exchange.getRequest()).thenReturn(request);
        when(chain.filter(any())).thenReturn(Mono.empty());
        when(request.getPath()).thenReturn(mock(org.springframework.http.server.PathContainer.class));
        when(request.getPath().value()).thenReturn("/api/user/info");
        when(request.getMethod()).thenReturn(org.springframework.http.HttpMethod.GET);
        when(request.getHeaders()).thenReturn(mock(org.springframework.http.HttpHeaders.class));
        when(request.getHeaders().getFirst(anyString())).thenReturn("test-request-id");
        when(request.getRemoteAddress()).thenReturn(mock(java.net.InetSocketAddress.class));
        when(request.getRemoteAddress().getAddress()).thenReturn(mock(java.net.InetAddress.class));
        when(request.getRemoteAddress().getAddress().getHostAddress()).thenReturn("127.0.0.1");
        when(exchange.getResponse()).thenReturn(response);
        when(response.getStatusCode()).thenReturn(org.springframework.http.HttpStatus.OK);
    }
    
    @Test
    void testFilter_LogsRequestInformation() {
        loggingFilter.filter(exchange, chain).block();
        
        verify(chain, times(1)).filter(exchange);
        // 验证日志输出（可以通过捕获 System.out 来验证）
    }
}
```

### 1.4 RequestIdFilter 单元测试

#### 测试类：RequestIdFilterTest

```java
package com.aetherkb.apigateway.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.*;

class RequestIdFilterTest {
    
    @Mock
    private ServerWebExchange exchange;
    @Mock
    private GatewayFilterChain chain;
    @Mock
    private ServerHttpRequest request;
    
    private RequestIdFilter requestIdFilter;
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        requestIdFilter = new RequestIdFilter();
        
        when(exchange.getRequest()).thenReturn(request);
        when(chain.filter(any())).thenReturn(Mono.empty());
        when(request.mutate()).thenReturn(mock(ServerHttpRequest.Builder.class));
        when(request.mutate().header(anyString(), anyString())).thenReturn(mock(ServerHttpRequest.Builder.class));
        when(request.mutate().header(anyString(), anyString()).build()).thenReturn(request);
        when(exchange.mutate()).thenReturn(mock(ServerWebExchange.Builder.class));
        when(exchange.mutate().request(any())).thenReturn(mock(ServerWebExchange.Builder.class));
        when(exchange.mutate().request(any()).build()).thenReturn(exchange);
    }
    
    @Test
    void testFilter_AddsRequestId() {
        requestIdFilter.filter(exchange, chain).block();
        
        verify(request, times(1)).mutate();
        verify(chain, times(1)).filter(exchange);
    }
    
    @Test
    void testGetOrder_HighestPrecedence() {
        assertEquals(org.springframework.core.Ordered.HIGHEST_PRECEDENCE, requestIdFilter.getOrder());
    }
}
```

## 2. 集成测试

### 2.1 网关集成测试

#### 测试类：GatewayIntegrationTest

```java
package com.aetherkb.apigateway;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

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
    
    @Test
    void testFallbackEndpoint() {
        given()
        .when()
            .get("/fallback/user")
        .then()
            .statusCode(200)
            .body("code", equalTo(503))
            .body("message", equalTo("User service temporarily unavailable"));
    }
}
```

### 2.2 容器化集成测试

#### 测试类：GatewayContainerTest

```java
package com.aetherkb.apigateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class GatewayContainerTest {
    
    @Container
    private static final GenericContainer<?> redisContainer = new GenericContainer<>(
            DockerImageName.parse("redis:7.0-alpine"))
            .withExposedPorts(6379);
    
    @Container
    private static final GenericContainer<?> nacosContainer = new GenericContainer<>(
            DockerImageName.parse("nacos/nacos-server:v2.3.0"))
            .withExposedPorts(8848)
            .withEnv("MODE", "standalone");
    
    @Test
    void testRedisConnection() {
        assertTrue(redisContainer.isRunning());
        assertNotNull(redisContainer.getMappedPort(6379));
    }
    
    @Test
    void testNacosConnection() {
        assertTrue(nacosContainer.isRunning());
        assertNotNull(nacosContainer.getMappedPort(8848));
    }
}
```

## 3. 测试配置

### 3.1 Maven 依赖配置

```xml
<dependencies>
    <!-- 测试依赖 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- Reactor Test -->
    <dependency>
        <groupId>io.projectreactor</groupId>
        <artifactId>reactor-test</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- Mockito -->
    <dependency>
        <groupId>org.mockito</groupId>
        <artifactId>mockito-core</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- AssertJ -->
    <dependency>
        <groupId>org.assertj</groupId>
        <artifactId>assertj-core</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- RestAssured -->
    <dependency>
        <groupId>io.rest-assured</groupId>
        <artifactId>rest-assured</artifactId>
        <scope>test</scope>
    </dependency>
    
    <!-- TestContainers -->
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>testcontainers</artifactId>
        <scope>test</scope>
    </dependency>
    
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

### 3.2 测试配置文件

```yaml
# application-test.yml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
      config:
        server-addr: localhost:8848
        file-extension: yaml
  redis:
    host: localhost
    port: 6379
    database: 1

jwt:
  secret: test-secret-key-for-testing-only

logging:
  level:
    com.aetherkb.apigateway: DEBUG
```

## 4. 测试执行

### 4.1 执行单元测试

```bash
# 执行所有单元测试
mvn test

# 执行特定测试类
mvn test -Dtest=JwtUtilTest

# 执行特定测试方法
mvn test -Dtest=JwtUtilTest#testValidateToken_ValidToken
```

### 4.2 执行集成测试

```bash
# 执行所有集成测试
mvn verify

# 执行特定集成测试
mvn verify -Dtest=GatewayIntegrationTest
```

### 4.3 生成测试报告

```bash
# 生成 Jacoco 测试覆盖率报告
mvn clean test jacoco:report

# 查看报告
# 报告路径：api-gateway/target/site/jacoco/index.html
```

## 5. 测试覆盖率

### 5.1 覆盖率目标

| 类名 | 覆盖率目标 | 行覆盖率 | 分支覆盖率 |
|------|-----------|---------|-----------|
| JwtUtil | 95% | 98% | 90% |
| AuthFilter | 90% | 85% | 80% |
| LoggingFilter | 85% | 80% | 75% |
| RequestIdFilter | 90% | 95% | 85% |
| FallbackController | 100% | 100% | 100% |
| GatewayConfig | 80% | 75% | 70% |

### 5.2 覆盖率报告

```bash
# 生成覆盖率报告
mvn clean test jacoco:report

# 查看覆盖率报告
# 报告路径：api-gateway/target/site/jacoco/index.html
```

## 6. 测试最佳实践

### 6.1 测试命名规范
- 测试类名：`{被测试类名}Test`
- 测试方法名：`test{测试场景}`
- 例如：`JwtUtilTest.testValidateToken`

### 6.2 测试代码规范
- 使用 JUnit 5 注解
- 使用 Mockito 进行模拟测试
- 使用 AssertJ 进行断言
- 测试方法应独立，不依赖其他测试方法
- 测试数据应具有代表性

### 6.3 测试覆盖率目标
- 核心组件：> 90%
- 过滤器：> 85%
- 工具类：> 95%
- 控制器：> 90%

### 6.4 持续集成
- 在 CI/CD 流程中集成测试
- 每次代码提交都执行单元测试
- 定期执行集成测试
- 测试失败时阻止代码合并

## 7. 常见问题与解决方案

### 7.1 测试环境问题
- **问题**：Nacos 服务不可用
  **解决方案**：确保 Nacos 服务已启动，或使用 Mock Nacos

- **问题**：Redis 服务不可用
  **解决方案**：确保 Redis 服务已启动，或使用嵌入式 Redis

- **问题**：user-service 服务不可用
  **解决方案**：确保 user-service 服务已启动，或使用 Mock 服务

### 7.2 测试执行问题
- **问题**：测试执行时间过长
  **解决方案**：优化测试代码，使用并行测试

- **问题**：测试失败但实际功能正常
  **解决方案**：检查测试环境和测试数据

- **问题**：测试覆盖率不达标
  **解决方案**：分析覆盖率报告，补充缺失的测试用例

## 8. 总结

本文档提供了 api-gateway 模块的详细单元测试和集成测试实现，包括测试代码示例、测试配置、测试执行和测试覆盖率等内容。通过执行这些测试，可以全面验证 api-gateway 模块的功能正确性和稳定性，确保其质量和可靠性。
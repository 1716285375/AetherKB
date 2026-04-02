# api-gateway 核心功能实现

## 1. 主启动类

### 1.1 GatewayApplication

```java
package com.aetherkb.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
```

## 2. 配置类

### 2.1 GatewayConfig

```java
package com.aetherkb.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {
    
    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("user-service", r -> r
                        .path("/api/user/**")
                        .uri("lb://user-service")
                        .filter(f -> f.circuitBreaker(c -> c
                                .name("userService")
                                .fallbackUri("forward:/fallback/user")))
                )
                .build();
    }
}
```

### 2.2 SecurityIgnoreConfig

```java
package com.aetherkb.gateway.config;

import java.util.List;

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

## 3. 工具类

### 3.1 JwtUtil

```java
package com.aetherkb.gateway.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Component
public class JwtUtil {
    
    @Value("${jwt.secret}")
    private String secret;
    
    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
    
    /**
     * 解析令牌
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSecretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
    
    /**
     * 验证令牌
     */
    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * 从令牌中获取用户 ID
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = parseToken(token);
        return Long.valueOf(claims.getSubject());
    }
    
    /**
     * 从令牌中获取用户名
     */
    public String getUsernameFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.get("username", String.class);
    }
    
    /**
     * 从令牌中获取角色
     */
    public String getRolesFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.get("roles", String.class);
    }
}
```

## 4. 过滤器

### 4.1 RequestIdFilter

```java
package com.aetherkb.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
public class RequestIdFilter implements GlobalFilter, Ordered {
    
    private static final String REQUEST_ID_HEADER = "X-Request-Id";
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String requestId = UUID.randomUUID().toString();
        ServerHttpRequest request = exchange.getRequest().mutate()
                .header(REQUEST_ID_HEADER, requestId)
                .build();
        return chain.filter(exchange.mutate().request(request).build());
    }
    
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
```

### 4.2 LoggingFilter

```java
package com.aetherkb.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;

@Component
public class LoggingFilter implements GlobalFilter, Ordered {
    
    private static final String START_TIME = "startTime";
    private static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final String USER_ID_HEADER = "X-User-Id";
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String requestId = request.getHeaders().getFirst(REQUEST_ID_HEADER);
        String path = request.getPath().value();
        String method = request.getMethodValue();
        String clientIp = request.getRemoteAddress().getAddress().getHostAddress();
        
        exchange.getAttributes().put(START_TIME, Instant.now());
        
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            ServerHttpResponse response = exchange.getResponse();
            int statusCode = response.getStatusCode().value();
            Instant startTime = exchange.getAttribute(START_TIME);
            long duration = Duration.between(startTime, Instant.now()).toMillis();
            
            String userId = exchange.getRequest().getHeaders().getFirst(USER_ID_HEADER);
            
            System.out.printf("[Gateway] RequestId: %s, Path: %s, Method: %s, ClientIp: %s, UserId: %s, Status: %d, Duration: %dms%n",
                    requestId, path, method, clientIp, userId, statusCode, duration);
        }));
    }
    
    @Override
    public int getOrder() {
        return Ordered.HIGH_PRECEDENCE;
    }
}
```

### 4.3 AuthFilter

```java
package com.aetherkb.gateway.filter;

import com.aetherkb.gateway.config.SecurityIgnoreConfig;
import com.aetherkb.gateway.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class AuthFilter implements GlobalFilter, Ordered {
    
    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String USER_ID_HEADER = "X-User-Id";
    
    @Autowired
    private JwtUtil jwtUtil;
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        
        // 检查是否在白名单
        if (isInWhiteList(path)) {
            return chain.filter(exchange);
        }
        
        // 检查 Authorization 头
        String authorization = request.getHeaders().getFirst(AUTHORIZATION_HEADER);
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return unauthorized(exchange);
        }
        
        // 提取 token
        String token = authorization.substring(BEARER_PREFIX.length());
        
        // 验证 token
        if (!jwtUtil.validateToken(token)) {
            return unauthorized(exchange);
        }
        
        // 解析 userId
        Long userId = jwtUtil.getUserIdFromToken(token);
        
        // 透传 userId
        ServerHttpRequest mutatedRequest = request.mutate()
                .header(USER_ID_HEADER, userId.toString())
                .build();
        
        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }
    
    private boolean isInWhiteList(String path) {
        return SecurityIgnoreConfig.WHITE_LIST.stream()
                .anyMatch(whitePath -> path.startsWith(whitePath));
    }
    
    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        return response.setComplete();
    }
    
    @Override
    public int getOrder() {
        return Ordered.LOW_PRECEDENCE;
    }
}
```

## 5. 控制器

### 5.1 FallbackController

```java
package com.aetherkb.gateway.controller;

import com.aetherkb.common.dto.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FallbackController {
    
    @GetMapping("/fallback/{service}")
    public Result<String> fallback(@PathVariable String service) {
        return Result.error(503, "Service unavailable: " + service);
    }
}
```

## 6. 配置文件

### 6.1 application.yml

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

### 6.2 bootstrap.yml

```yaml
spring:
  cloud:
    nacos:
      config:
        server-addr: localhost:8848
        namespace: aetherkb
        group: DEFAULT_GROUP
        name: api-gateway
        file-extension: yaml
```

## 7. 集成 Redis 黑名单

### 7.1 添加 Redis 依赖

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis-reactive</artifactId>
</dependency>
```

### 7.2 配置 Redis

```yaml
spring:
  redis:
    host: localhost
    port: 6379
    password:
    database: 0
```

### 7.3 实现 Redis 黑名单检查

```java
package com.aetherkb.gateway.filter;

import com.aetherkb.gateway.config.SecurityIgnoreConfig;
import com.aetherkb.gateway.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class AuthFilter implements GlobalFilter, Ordered {
    
    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String BLACKLIST_PREFIX = "blacklist:";
    
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private ReactiveRedisTemplate<String, String> redisTemplate;
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        
        // 检查是否在白名单
        if (isInWhiteList(path)) {
            return chain.filter(exchange);
        }
        
        // 检查 Authorization 头
        String authorization = request.getHeaders().getFirst(AUTHORIZATION_HEADER);
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return unauthorized(exchange);
        }
        
        // 提取 token
        String token = authorization.substring(BEARER_PREFIX.length());
        
        // 检查是否在黑名单
        return redisTemplate.hasKey(BLACKLIST_PREFIX + token)
                .flatMap(inBlacklist -> {
                    if (inBlacklist) {
                        return unauthorized(exchange);
                    }
                    
                    // 验证 token
                    if (!jwtUtil.validateToken(token)) {
                        return unauthorized(exchange);
                    }
                    
                    // 解析 userId
                    Long userId = jwtUtil.getUserIdFromToken(token);
                    
                    // 透传 userId
                    ServerHttpRequest mutatedRequest = request.mutate()
                            .header(USER_ID_HEADER, userId.toString())
                            .build();
                    
                    return chain.filter(exchange.mutate().request(mutatedRequest).build());
                });
    }
    
    private boolean isInWhiteList(String path) {
        return SecurityIgnoreConfig.WHITE_LIST.stream()
                .anyMatch(whitePath -> path.startsWith(whitePath));
    }
    
    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        return response.setComplete();
    }
    
    @Override
    public int getOrder() {
        return Ordered.LOW_PRECEDENCE;
    }
}
```

## 8. 测试用例

### 8.1 JwtUtil 测试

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

### 8.2 AuthFilter 测试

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
import reactor.core.publisher.MonoSink;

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

## 9. 联调测试

### 9.1 测试场景

#### 场景 1：注册
- **请求**：`POST /api/user/register`
- **预期**：成功注册，返回用户信息

#### 场景 2：登录
- **请求**：`POST /api/user/login`
- **预期**：成功登录，返回 token

#### 场景 3：访问当前用户信息
- **请求**：`GET /api/user/info`
- **Header**：`Authorization: Bearer <accessToken>`
- **预期**：成功返回用户信息

#### 场景 4：登出
- **请求**：`POST /api/user/logout`
- **Header**：`Authorization: Bearer <accessToken>`
- **预期**：成功登出

#### 场景 5：使用登出前 token 再访问 info
- **请求**：`GET /api/user/info`
- **Header**：`Authorization: Bearer <accessToken>`
- **预期**：返回 401 未授权

### 9.2 测试工具

推荐使用 Postman 或 Apifox 进行测试：

1. **Postman**：https://www.postman.com/
2. **Apifox**：https://www.apifox.cn/

### 9.3 测试步骤

1. 启动 Nacos 服务
2. 启动 user-service 服务
3. 启动 api-gateway 服务
4. 使用测试工具发送请求
5. 验证响应结果

## 10. 部署与集成

### 10.1 Docker 配置

#### Dockerfile

```dockerfile
FROM openjdk:25-jdk-alpine

WORKDIR /app

COPY target/api-gateway-1.0.0-SNAPSHOT.jar api-gateway.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "api-gateway.jar"]
```

#### docker-compose.yml

```yaml
version: '3.8'
services:
  api-gateway:
    build: ./api-gateway
    ports:
      - "8080:8080"
    depends_on:
      - nacos
      - redis
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - JWT_SECRET=your-secret-key
    restart: always
```

### 10.2 环境变量

| 环境变量 | 描述 | 默认值 |
|---------|------|--------|
| `JWT_SECRET` | JWT 密钥 | your-secret-key |
| `SPRING_PROFILES_ACTIVE` | 环境配置 | prod |
| `SPRING_CLOUD_NACOS_DISCOVERY_SERVER_ADDR` | Nacos 服务地址 | localhost:8848 |
| `SPRING_CLOUD_NACOS_CONFIG_SERVER_ADDR` | Nacos 配置中心地址 | localhost:8848 |
| `SPRING_REDIS_HOST` | Redis 主机地址 | localhost |
| `SPRING_REDIS_PORT` | Redis 端口 | 6379 |

### 10.3 集成到 CI/CD

在 CI/CD 流程中，需要：
1. 构建 api-gateway 镜像
2. 推送镜像到镜像仓库
3. 更新 docker-compose 配置
4. 重启服务
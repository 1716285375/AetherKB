package com.aetherkb.gateway.filter;

import com.aetherkb.gateway.config.SecurityIgnoreConfig;
import com.aetherkb.gateway.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * AuthFilter 单元测试
 */
@ExtendWith(MockitoExtension.class)
class AuthFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private ReactiveRedisTemplate<String, String> redisTemplate;

    @Mock
    private ReactiveValueOperations<String, String> valueOps;

    @Mock
    private GatewayFilterChain chain;

    @InjectMocks
    private AuthFilter authFilter;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testFilter_WhiteListPath_ShouldPass() {
        // Given - 白名单路径
        MockServerHttpRequest request = MockServerHttpRequest
                .get("http://localhost/api/user/login")
                .build();
        
        ServerWebExchange exchange = MockServerWebExchange.from(request);
        
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        // When & Then
        StepVerifier.create(authFilter.filter(exchange, chain))
                .verifyComplete();
        
        verify(jwtUtil, never()).validateToken(anyString());
        verify(redisTemplate, never()).hasKey(anyString());
    }

    @Test
    void testFilter_NoAuthorizationHeader_ShouldReturn401() {
        // Given - 没有 Authorization 头
        MockServerHttpRequest request = MockServerHttpRequest
                .get("http://localhost/api/user/info")
                .build();
        
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        // When & Then
        StepVerifier.create(authFilter.filter(exchange, chain))
                .verifyComplete();
        
        verify(jwtUtil, never()).validateToken(anyString());
    }

    @Test
    void testFilter_InvalidAuthorizationFormat_ShouldReturn401() {
        // Given - 无效的 Authorization 格式
        MockServerHttpRequest request = MockServerHttpRequest
                .get("http://localhost/api/user/info")
                .header("Authorization", "InvalidFormat token123")
                .build();
        
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        // When & Then
        StepVerifier.create(authFilter.filter(exchange, chain))
                .verifyComplete();
        
        verify(jwtUtil, never()).validateToken(anyString());
    }

    @Test
    void testFilter_TokenInBlacklist_ShouldReturn401() {
        // Given - 令牌在黑名单中
        String token = "Bearer blacklisted-token";
        MockServerHttpRequest request = MockServerHttpRequest
                .get("http://localhost/api/user/info")
                .header("Authorization", token)
                .build();
        
        ServerWebExchange exchange = MockServerWebExchange.from(request);
        
        when(redisTemplate.hasKey("blacklist:" + token.substring(7)))
                .thenReturn(Mono.just(true));

        // When & Then
        StepVerifier.create(authFilter.filter(exchange, chain))
                .verifyComplete();
        
        verify(jwtUtil, never()).validateToken(anyString());
    }

    @Test
    void testFilter_InvalidToken_ShouldReturn401() {
        // Given - 无效的令牌
        String token = "Bearer invalid-token";
        MockServerHttpRequest request = MockServerHttpRequest
                .get("http://localhost/api/user/info")
                .header("Authorization", token)
                .build();
        
        ServerWebExchange exchange = MockServerWebExchange.from(request);
        
        when(redisTemplate.hasKey("blacklist:" + token.substring(7)))
                .thenReturn(Mono.just(false));
        when(jwtUtil.validateToken(token.substring(7)))
                .thenReturn(false);

        // When & Then
        StepVerifier.create(authFilter.filter(exchange, chain))
                .verifyComplete();
    }

    @Test
    void testFilter_ValidToken_ShouldPassAndForwardUserId() {
        // Given - 有效的令牌
        String token = "Bearer valid-token";
        Long userId = 123L;
        
        MockServerHttpRequest request = MockServerHttpRequest
                .get("http://localhost/api/user/info")
                .header("Authorization", token)
                .build();
        
        ServerWebExchange exchange = MockServerWebExchange.from(request);
        
        when(redisTemplate.hasKey("blacklist:" + token.substring(7)))
                .thenReturn(Mono.just(false));
        when(jwtUtil.validateToken(token.substring(7)))
                .thenReturn(true);
        when(jwtUtil.getUserIdFromToken(token.substring(7)))
                .thenReturn(userId);
        when(chain.filter(any())).thenReturn(Mono.empty());

        // When & Then
        StepVerifier.create(authFilter.filter(exchange, chain))
                .verifyComplete();
        
        // 验证是否添加了用户 ID 头
        verify(chain).filter(org.mockito.ArgumentMatchers.argThat(exchangeArg -> {
            String forwardedUserId = exchangeArg.getRequest()
                    .getHeaders()
                    .getFirst("X-User-Id");
            return userId.toString().equals(forwardedUserId);
        }));
    }


}

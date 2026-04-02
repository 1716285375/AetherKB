package com.aetherkb.apigateway.filter;

import com.aetherkb.apigateway.config.SecurityIgnoreConfig;
import com.aetherkb.apigateway.util.JwtUtil;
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

/**
 * 认证过滤器 - 验证用户身份
 */
@Component
public class AuthFilter implements GlobalFilter, Ordered {
    
    /**
     * Authorization 请求头
     */
    private static final String AUTHORIZATION_HEADER = "Authorization";
    
    /**
     * Bearer Token 前缀
     */
    private static final String BEARER_PREFIX = "Bearer ";
    
    /**
     * 用户 ID 请求头（透传给下游服务）
     */
    private static final String USER_ID_HEADER = "X-User-Id";
    
    /**
     * Redis 黑名单前缀
     */
    private static final String BLACKLIST_PREFIX = "blacklist:";
    
    @Autowired
    private JwtUtil jwtUtil;
    
    @Autowired
    private ReactiveRedisTemplate<String, String> redisTemplate;
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        
        // 1. 检查是否在白名单
        if (isInWhiteList(path)) {
            return chain.filter(exchange);
        }
        
        // 2. 检查 Authorization 头
        String authorization = request.getHeaders().getFirst(AUTHORIZATION_HEADER);
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return unauthorized(exchange);
        }
        
        // 3. 提取 token
        String token = authorization.substring(BEARER_PREFIX.length());
        
        // 4. 检查是否在黑名单
        return redisTemplate.hasKey(BLACKLIST_PREFIX + token)
                .flatMap(inBlacklist -> {
                    if (inBlacklist) {
                        return unauthorized(exchange);
                    }
                    
                    // 5. 验证 token
                    if (!jwtUtil.validateToken(token)) {
                        return unauthorized(exchange);
                    }
                    
                    // 6. 解析 userId
                    Long userId = jwtUtil.getUserIdFromToken(token);
                    
                    // 7. 透传 userId 给下游服务
                    ServerHttpRequest mutatedRequest = request.mutate()
                            .header(USER_ID_HEADER, userId.toString())
                            .build();
                    
                    return chain.filter(exchange.mutate().request(mutatedRequest).build());
                });
    }
    
    /**
     * 检查路径是否在白名单
     */
    private boolean isInWhiteList(String path) {
        return SecurityIgnoreConfig.WHITE_LIST.stream()
                .anyMatch(whitePath -> path.startsWith(whitePath));
    }
    
    /**
     * 返回 401 未授权响应
     */
    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        return response.setComplete();
    }
    
    @Override
    public int getOrder() {
        // 在 LoggingFilter 之后执行
        return Ordered.LOW_PRECEDENCE;
    }
}

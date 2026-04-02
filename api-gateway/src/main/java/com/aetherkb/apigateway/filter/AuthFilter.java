package com.aetherkb.apigateway.filter;

import com.aetherkb.apigateway.config.SecurityIgnoreConfig;
import com.aetherkb.apigateway.util.JwtUtil;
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

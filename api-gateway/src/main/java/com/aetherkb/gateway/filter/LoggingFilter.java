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

/**
 * 日志过滤器 - 记录请求的详细信息
 */
@Component
public class LoggingFilter implements GlobalFilter, Ordered {
    
    private static final String START_TIME = "startTime";
    private static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final String USER_ID_HEADER = "X-User-Id";
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        
        // 获取请求信息
        String requestId = request.getHeaders().getFirst(REQUEST_ID_HEADER);
        String path = request.getPath().value();
        String method = request.getMethod() != null ? request.getMethod().name() : "unknown";
        String clientIp = request.getRemoteAddress() != null 
                ? request.getRemoteAddress().getAddress().getHostAddress() 
                : "unknown";
        
        // 记录开始时间
        exchange.getAttributes().put(START_TIME, Instant.now());
        
        // 执行请求并记录响应信息
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            ServerHttpResponse response = exchange.getResponse();
            int statusCode = response.getStatusCode() != null ? response.getStatusCode().value() : 0;
            Instant startTime = exchange.getAttribute(START_TIME);
            long duration = Duration.between(startTime, Instant.now()).toMillis();
            
            // 获取用户 ID（如果有）
            String userId = exchange.getRequest().getHeaders().getFirst(USER_ID_HEADER);
            
            // 打印日志
            System.out.printf("[Gateway] RequestId: %s, Path: %s, Method: %s, ClientIp: %s, UserId: %s, Status: %d, Duration: %dms%n",
                    requestId, path, method, clientIp, userId, statusCode, duration);
        }));
    }
    
    @Override
    public int getOrder() {
        // 在 RequestIdFilter 之后执行
        return 0;
    }
}

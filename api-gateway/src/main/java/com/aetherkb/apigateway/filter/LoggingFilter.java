package com.aetherkb.apigateway.filter;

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

package com.aetherkb.apigateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 网关路由配置
 */
@Configuration
public class GatewayConfig {
    
    /**
     * 自定义路由配置
     */
    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // user-service 路由
                .route("user-service", r -> r
                        .path("/api/user/**")
                        .uri("lb://user-service")
                        .filter(f -> f.circuitBreaker(c -> c
                                .name("userService")
                                .fallbackUri("forward:/fallback/user"))))
                // 后续添加其他服务的路由
                // .route("knowledge-service", r -> r
                //         .path("/api/knowledge/**")
                //         .uri("lb://knowledge-service")
                //         .filter(f -> f.circuitBreaker(c -> c
                //                 .name("knowledgeService")
                //                 .fallbackUri("forward:/fallback/knowledge"))))
                .build();
    }
}

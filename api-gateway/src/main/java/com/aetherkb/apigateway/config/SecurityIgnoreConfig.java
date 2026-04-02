package com.aetherkb.apigateway.config;

import java.util.List;

/**
 * 安全忽略配置 - 白名单
 */
public final class SecurityIgnoreConfig {
    
    /**
     * 白名单路径列表（无需认证）
     */
    public static final List<String> WHITE_LIST = List.of(
        "/api/user/login",
        "/api/user/register",
        "/api/user/refresh",
        "/fallback",
        "/actuator"
    );
    
    private SecurityIgnoreConfig() {
        // 防止实例化
    }
}

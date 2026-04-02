package com.aetherkb.apigateway.config;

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

package com.aetherkb.gateway.controller;

import com.aetherkb.common.dto.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * 降级处理控制器
 */
@RestController
public class FallbackController {
    
    /**
     * 通用服务降级处理
     */
    @GetMapping("/fallback/{service}")
    public Result<String> fallback(@PathVariable("service") String service) {
        return Result.error(503, "Service unavailable: " + service);
    }
    
    /**
     * user-service 降级处理
     */
    @GetMapping("/fallback/user")
    public Result<String> userFallback() {
        return Result.error(503, "User service temporarily unavailable");
    }
}

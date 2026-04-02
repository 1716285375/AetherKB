package com.aetherkb.apigateway.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class FallbackController {
    
    @GetMapping("/fallback/{service}")
    public Map<String, Object> fallback(@PathVariable String service) {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 503);
        result.put("message", "Service unavailable: " + service);
        result.put("data", null);
        return result;
    }
}

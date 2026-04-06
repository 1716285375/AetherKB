package com.aetherkb.chatservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * LLM 服务配置属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "llm.service")
public class LlmProperties {
    
    /**
     * LLM 服务地址
     */
    private String url;
    
    /**
     * 超时时间（毫秒）
     */
    private Long timeout;
    
    /**
     * 最大 token 数
     */
    private Integer maxTokens;
    
    /**
     * 温度参数
     */
    private Double temperature;
}

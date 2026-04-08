package com.aetherkb.conversationservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 会话服务配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "conversation")
public class ConversationConfig {

    /**
     * 默认上下文消息数量限制
     */
    private int defaultContextLimit = 20;

    /**
     * 上下文缓存 TTL（分钟）
     */
    private int contextCacheTtlMinutes = 30;

    /**
     * 最大消息数量限制
     */
    private int maxMessageLimit = 100;
}

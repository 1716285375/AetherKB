package com.aetherkb.chatservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 检索配置属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "retrieval")
public class RetrievalProperties {
    
    /**
     * 返回结果数量
     */
    private Integer topK;
    
    /**
     * 相似度阈值
     */
    private Double similarityThreshold;
}

package com.aetherkb.chatservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Embedding 服务实现
 */
@Slf4j
@Service
public class EmbeddingService {
    
    @Autowired
    private WebClient webClient;
    
    @Value("${embedding.service.url}")
    private String embeddingUrl;
    
    @Value("${embedding.service.timeout:5000}")
    private Long timeout;
    
    /**
     * 获取文本的向量表示
     */
    public List<Float> getEmbedding(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("文本不能为空");
        }
        
        // 截断过长文本
        if (text.length() > 512) {
            text = text.substring(0, 512);
        }
        
        try {
            Map<String, Object> response = webClient.post()
                .uri(embeddingUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Collections.singletonMap("text", text))
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                .timeout(Duration.ofMillis(timeout))
                .retry(2)
                .block();
            
            if (response != null && response.containsKey("embedding")) {
                @SuppressWarnings("unchecked")
                List<Float> embedding = (List<Float>) response.get("embedding");
                return embedding;
            }
            
            throw new RuntimeException("Embedding 服务返回格式错误");
        } catch (Exception e) {
            log.error("调用 Embedding 服务失败", e);
            throw new RuntimeException("Embedding 服务调用失败: " + e.getMessage(), e);
        }
    }
}

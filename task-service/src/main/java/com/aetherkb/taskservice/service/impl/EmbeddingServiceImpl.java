package com.aetherkb.taskservice.service.impl;

import com.aetherkb.taskservice.service.EmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Embedding 服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingServiceImpl implements EmbeddingService {
    
    private final WebClient webClient;
    
    @Value("${embedding.service.url:http://localhost:9002}")
    private String embeddingUrl;
    
    @Override
    public List<Float> getEmbedding(String text) {
        if (text == null || text.trim().isEmpty()) {
            log.warn("Empty text, return empty vector");
            return Collections.emptyList();
        }
        
        try {
            // 构造请求体
            Map<String, String> requestBody = Map.of("text", text);
            
            // 调用 Embedding 服务
            @SuppressWarnings("unchecked")
            Map<String, Object> response = webClient.post()
                .uri(embeddingUrl + "/embed")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .timeout(Duration.ofSeconds(30))
                .block();
            
            if (response == null || !response.containsKey("vector")) {
                throw new RuntimeException("Embedding service returned invalid response");
            }
            
            @SuppressWarnings("unchecked")
            List<Float> vector = (List<Float>) response.get("vector");
            
            log.debug("Got embedding vector with size: {}", vector.size());
            return vector;
            
        } catch (Exception e) {
            log.error("Failed to get embedding for text length: {}", text.length(), e);
            throw new RuntimeException("Embedding failed: " + e.getMessage(), e);
        }
    }
}

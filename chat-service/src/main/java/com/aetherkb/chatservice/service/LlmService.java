package com.aetherkb.chatservice.service;

import com.aetherkb.chatservice.config.LlmProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * LLM 服务实现
 */
@Slf4j
@Service
public class LlmService {
    
    @Autowired
    private WebClient webClient;
    
    @Autowired
    private LlmProperties llmProperties;
    
    /**
     * 同步调用 LLM
     */
    public String chat(String prompt) {
        try {
            log.debug("调用 LLM，prompt 长度: {}", prompt.length());
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("prompt", prompt);
            requestBody.put("max_tokens", llmProperties.getMaxTokens());
            requestBody.put("temperature", llmProperties.getTemperature());
            
            String response = webClient.post()
                .uri(llmProperties.getUrl() + "/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofMillis(llmProperties.getTimeout()))
                .onErrorResume(e -> {
                    log.error("LLM 调用失败", e);
                    return Mono.just("当前服务繁忙，请稍后重试");
                })
                .block();
            
            return response != null ? response : "当前服务繁忙，请稍后重试";
            
        } catch (Exception e) {
            log.error("LLM 调用异常", e);
            return "当前服务繁忙，请稍后重试";
        }
    }
    
    /**
     * 流式调用 LLM
     */
    public Flux<String> chatStream(String prompt) {
        try {
            log.debug("流式调用 LLM，prompt 长度: {}", prompt.length());
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("prompt", prompt);
            requestBody.put("max_tokens", llmProperties.getMaxTokens());
            requestBody.put("temperature", llmProperties.getTemperature());
            requestBody.put("stream", true);
            
            return webClient.post()
                .uri(llmProperties.getUrl() + "/chat/stream")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToFlux(String.class)
                .timeout(Duration.ofMillis(llmProperties.getTimeout()))
                .onErrorResume(e -> {
                    log.error("LLM 流式调用失败", e);
                    return Flux.just("当前服务繁忙，请稍后重试");
                });
                
        } catch (Exception e) {
            log.error("LLM 流式调用异常", e);
            return Flux.just("当前服务繁忙，请稍后重试");
        }
    }
}

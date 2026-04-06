package com.aetherkb.chatservice.controller;

import com.aetherkb.chatservice.dto.ChatRequest;
import com.aetherkb.chatservice.dto.ChatResponse;
import com.aetherkb.chatservice.service.ChatService;
import com.aetherkb.common.dto.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 聊天控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/chat")
public class ChatController {
    
    @Autowired
    private ChatService chatService;
    
    /**
     * 普通问答接口
     */
    @PostMapping("/ask")
    public Result<ChatResponse> ask(@Validated @RequestBody ChatRequest request, HttpServletRequest httpRequest) {
        // 从 header 获取用户 ID
        Long userId = getUserIdFromHeader(httpRequest);
        
        log.info("收到问答请求: userId={}, kbId={}, message={}", userId, request.getKbId(), request.getMessage());
        
        try {
            ChatResponse response = chatService.chat(request, userId);
            return Result.success(response);
        } catch (Exception e) {
            log.error("问答处理失败", e);
            return Result.error(500, "问答处理失败: " + e.getMessage());
        }
    }
    
    /**
     * 流式问答接口
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(@Validated @RequestBody ChatRequest request, HttpServletRequest httpRequest) {
        // 从 header 获取用户 ID
        Long userId = getUserIdFromHeader(httpRequest);
        
        log.info("收到流式问答请求: userId={}, kbId={}, message={}", userId, request.getKbId(), request.getMessage());
        
        return chatService.chatStream(request, userId)
            .map(chunk -> "data: " + chunk + "\n\n")
            .onErrorResume(e -> {
                log.error("流式问答处理失败", e);
                return Flux.just("data: 问答处理失败: " + e.getMessage() + "\n\n");
            });
    }
    
    /**
     * 从 HTTP header 获取用户 ID
     */
    private Long getUserIdFromHeader(HttpServletRequest request) {
        String userIdHeader = request.getHeader("X-User-Id");
        if (userIdHeader == null || userIdHeader.isEmpty()) {
            // 开发环境默认返回 1
            log.warn("未找到 X-User-Id header，使用默认值 1");
            return 1L;
        }
        return Long.parseLong(userIdHeader);
    }
}

package com.aetherkb.chatservice.client;

import com.aetherkb.chatservice.dto.CreateConversationRequest;
import com.aetherkb.chatservice.dto.SaveMessageRequest;
import com.aetherkb.chatservice.vo.ContextVO;
import com.aetherkb.common.dto.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Conversation Service Feign 客户端
 */
@FeignClient(name = "conversation-service", path = "/api/conversation")
public interface ConversationClient {

    /**
     * 创建会话
     */
    @PostMapping("/create")
    Result<Long> createConversation(@RequestBody CreateConversationRequest request,
                                    @RequestHeader("X-User-Id") Long userId);

    /**
     * 获取会话上下文
     */
    @GetMapping("/{id}/context")
    Result<List<ContextVO>> getContext(@PathVariable("id") Long conversationId,
                                       @RequestHeader("X-User-Id") Long userId,
                                       @RequestParam(defaultValue = "20") Integer limit);

    /**
     * 保存消息
     */
    @PostMapping("/{id}/message")
    Result<Void> saveMessage(@PathVariable("id") Long conversationId,
                             @RequestBody SaveMessageRequest request,
                             @RequestHeader("X-User-Id") Long userId);
}

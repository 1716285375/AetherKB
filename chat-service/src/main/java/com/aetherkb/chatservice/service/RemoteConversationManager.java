package com.aetherkb.chatservice.service;

import com.aetherkb.chatservice.client.ConversationClient;
import com.aetherkb.chatservice.dto.CreateConversationRequest;
import com.aetherkb.chatservice.dto.SaveMessageRequest;
import com.aetherkb.chatservice.vo.ContextVO;
import com.aetherkb.common.dto.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 远程会话管理器（通过 Feign 调用 conversation-service）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RemoteConversationManager implements ConversationManager {

    private final ConversationClient conversationClient;

    @Override
    public Long getOrCreateConversation(Long userId, Long kbId) {
        log.info("创建会话, userId: {}, kbId: {}", userId, kbId);

        CreateConversationRequest request = new CreateConversationRequest();
        request.setKbId(kbId);
        request.setTitle("新对话");

        try {
            Result<Long> result = conversationClient.createConversation(request, userId);
            if (result != null && result.isSuccess()) {
                Long conversationId = result.getData();
                log.info("会话创建成功, conversationId: {}", conversationId);
                return conversationId;
            } else {
                log.error("创建会话失败: {}", result != null ? result.getMessage() : "null response");
                throw new RuntimeException("创建会话失败");
            }
        } catch (Exception e) {
            log.error("调用 conversation-service 创建会话异常", e);
            throw new RuntimeException("创建会话异常: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ContextVO> getContext(Long userId, Long conversationId, Integer limit) {
        log.debug("获取会话上下文, userId: {}, conversationId: {}, limit: {}", 
                userId, conversationId, limit);

        try {
            Result<List<ContextVO>> result = conversationClient.getContext(conversationId, userId, limit);
            if (result != null && result.isSuccess()) {
                List<ContextVO> contexts = result.getData();
                log.debug("获取上下文成功, 消息数量: {}", contexts != null ? contexts.size() : 0);
                return contexts != null ? contexts : Collections.emptyList();
            } else {
                log.warn("获取上下文失败: {}", result != null ? result.getMessage() : "null response");
                return Collections.emptyList();
            }
        } catch (Exception e) {
            log.error("调用 conversation-service 获取上下文异常", e);
            return Collections.emptyList();
        }
    }

    @Override
    public void saveUserMessage(Long userId, Long conversationId, String content) {
        log.debug("保存用户消息, userId: {}, conversationId: {}", userId, conversationId);

        SaveMessageRequest request = new SaveMessageRequest();
        request.setRole("user");
        request.setContent(content);

        try {
            Result<Void> result = conversationClient.saveMessage(conversationId, request, userId);
            if (result != null && result.isSuccess()) {
                log.debug("用户消息保存成功");
            } else {
                log.warn("保存用户消息失败: {}", result != null ? result.getMessage() : "null response");
            }
        } catch (Exception e) {
            log.error("调用 conversation-service 保存用户消息异常", e);
            // 不抛出异常，避免影响主流程
        }
    }

    @Override
    public void saveAssistantMessage(Long userId, Long conversationId, String content) {
        log.debug("保存助手消息, userId: {}, conversationId: {}", userId, conversationId);

        SaveMessageRequest request = new SaveMessageRequest();
        request.setRole("assistant");
        request.setContent(content);

        try {
            Result<Void> result = conversationClient.saveMessage(conversationId, request, userId);
            if (result != null && result.isSuccess()) {
                log.debug("助手消息保存成功");
            } else {
                log.warn("保存助手消息失败: {}", result != null ? result.getMessage() : "null response");
            }
        } catch (Exception e) {
            log.error("调用 conversation-service 保存助手消息异常", e);
            // 不抛出异常，避免影响主流程
        }
    }
}

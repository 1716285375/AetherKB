package com.aetherkb.conversationservice.controller;

import com.aetherkb.common.dto.Result;
import com.aetherkb.conversationservice.dto.CreateConversationRequest;
import com.aetherkb.conversationservice.dto.SaveMessageRequest;
import com.aetherkb.conversationservice.service.IConversationService;
import com.aetherkb.conversationservice.service.IMessageService;
import com.aetherkb.conversationservice.vo.ConversationDetailVO;
import com.aetherkb.conversationservice.vo.ConversationVO;
import com.aetherkb.conversationservice.vo.ContextVO;
import com.aetherkb.conversationservice.vo.MessageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 会话控制器
 */
@RestController
@RequestMapping("/api/conversation")
@RequiredArgsConstructor
public class ConversationController {

    private final IConversationService conversationService;
    private final IMessageService messageService;

    /**
     * 创建会话
     */
    @PostMapping("/create")
    public Result<Long> createConversation(
            @RequestBody @Valid CreateConversationRequest request,
            @RequestHeader("X-User-Id") Long userId) {
        Long conversationId = conversationService.createConversation(userId, request);
        return Result.success(conversationId);
    }

    /**
     * 查询会话列表
     */
    @GetMapping("/list")
    public Result<List<ConversationVO>> listConversations(
            @RequestHeader("X-User-Id") Long userId) {
        List<ConversationVO> conversations = conversationService.listConversations(userId);
        return Result.success(conversations);
    }

    /**
     * 查询会话详情
     */
    @GetMapping("/{id}")
    public Result<ConversationDetailVO> getConversationDetail(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id) {
        ConversationDetailVO detail = conversationService.getConversationDetail(userId, id);
        return Result.success(detail);
    }

    /**
     * 查询消息历史
     */
    @GetMapping("/{id}/messages")
    public Result<List<MessageVO>> listMessages(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id) {
        List<MessageVO> messages = messageService.listMessages(userId, id);
        return Result.success(messages);
    }

    /**
     * 保存消息
     */
    @PostMapping("/{id}/message")
    public Result<Void> saveMessage(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id,
            @RequestBody @Valid SaveMessageRequest request) {
        request.setConversationId(id);
        messageService.saveMessage(userId, request);
        return Result.success();
    }

    /**
     * 删除会话
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteConversation(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id) {
        conversationService.deleteConversation(userId, id);
        return Result.success();
    }

    /**
     * 获取会话上下文（供 chat-service 调用）
     */
    @GetMapping("/{id}/context")
    public Result<List<ContextVO>> getContext(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id,
            @RequestParam(defaultValue = "20") Integer limit) {
        List<ContextVO> contexts = messageService.getRecentContext(userId, id, limit);
        return Result.success(contexts);
    }
}

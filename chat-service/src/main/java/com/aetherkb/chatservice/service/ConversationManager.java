package com.aetherkb.chatservice.service;

import com.aetherkb.chatservice.vo.ContextVO;

import java.util.List;

/**
 * 会话管理器接口（抽象层，便于切换本地/远程实现）
 */
public interface ConversationManager {

    /**
     * 获取或创建会话
     *
     * @param userId 用户ID
     * @param kbId 知识库ID
     * @return 会话ID
     */
    Long getOrCreateConversation(Long userId, Long kbId);

    /**
     * 获取会话上下文
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @param limit 消息数量限制
     * @return 上下文列表
     */
    List<ContextVO> getContext(Long userId, Long conversationId, Integer limit);

    /**
     * 保存用户消息
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @param content 消息内容
     */
    void saveUserMessage(Long userId, Long conversationId, String content);

    /**
     * 保存助手消息
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @param content 消息内容
     */
    void saveAssistantMessage(Long userId, Long conversationId, String content);
}

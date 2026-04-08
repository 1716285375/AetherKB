package com.aetherkb.conversationservice.service;

import com.aetherkb.conversationservice.dto.CreateConversationRequest;
import com.aetherkb.conversationservice.vo.ConversationDetailVO;
import com.aetherkb.conversationservice.vo.ConversationVO;

import java.util.List;

/**
 * 会话服务接口
 */
public interface IConversationService {

    /**
     * 创建会话
     */
    Long createConversation(Long userId, CreateConversationRequest request);

    /**
     * 查询用户的会话列表
     */
    List<ConversationVO> listConversations(Long userId);

    /**
     * 查询会话详情
     */
    ConversationDetailVO getConversationDetail(Long userId, Long conversationId);

    /**
     * 删除会话（逻辑删除）
     */
    void deleteConversation(Long userId, Long conversationId);

    /**
     * 更新会话的最后一条消息
     */
    void updateLastMessage(Long conversationId, String lastMessage);

    /**
     * 增加会话消息计数
     */
    void increaseMessageCount(Long conversationId);

    /**
     * 验证会话所有权
     */
    boolean validateOwnership(Long userId, Long conversationId);
}

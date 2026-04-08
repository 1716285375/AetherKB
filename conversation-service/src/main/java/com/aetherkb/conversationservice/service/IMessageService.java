package com.aetherkb.conversationservice.service;

import com.aetherkb.conversationservice.dto.SaveMessageRequest;
import com.aetherkb.conversationservice.vo.ContextVO;
import com.aetherkb.conversationservice.vo.MessageVO;

import java.util.List;

/**
 * 消息服务接口
 */
public interface IMessageService {

    /**
     * 保存消息
     */
    void saveMessage(Long userId, SaveMessageRequest request);

    /**
     * 查询会话的消息历史
     */
    List<MessageVO> listMessages(Long userId, Long conversationId);

    /**
     * 获取最近的上下文（给 chat-service 使用）
     */
    List<ContextVO> getRecentContext(Long userId, Long conversationId, Integer limit);
}

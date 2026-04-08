package com.aetherkb.conversationservice.service;

import com.aetherkb.conversationservice.vo.ContextVO;

import java.util.List;

/**
 * 上下文服务接口
 */
public interface IContextService {

    /**
     * 获取会话上下文
     */
    List<ContextVO> getConversationContext(Long userId, Long conversationId, Integer limit);

    /**
     * 刷新上下文缓存
     */
    void refreshContextCache(Long conversationId);
}

package com.aetherkb.chatservice.dto;

import lombok.Data;

import java.util.List;

/**
 * 问答响应
 */
@Data
public class ChatResponse {
    
    /**
     * AI 回答
     */
    private String answer;
    
    /**
     * 引用来源列表
     */
    private List<CitationDTO> citations;
    
    /**
     * 会话 ID
     */
    private Long conversationId;
}

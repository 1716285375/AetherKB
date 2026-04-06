package com.aetherkb.chatservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 问答请求
 */
@Data
public class ChatRequest {
    
    /**
     * 知识库 ID
     */
    @NotNull(message = "知识库ID不能为空")
    private Long kbId;
    
    /**
     * 用户问题
     */
    @NotBlank(message = "问题不能为空")
    private String message;
    
    /**
     * 会话 ID（可选，为空时自动创建新会话）
     */
    private Long conversationId;
}

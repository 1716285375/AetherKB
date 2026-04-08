package com.aetherkb.chatservice.dto;

import lombok.Data;

/**
 * 创建会话请求（用于调用 conversation-service）
 */
@Data
public class CreateConversationRequest {

    private Long kbId;

    private String title;
}

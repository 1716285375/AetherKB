package com.aetherkb.conversationservice.dto;

import lombok.Data;

/**
 * 创建会话请求
 */
@Data
public class CreateConversationRequest {

    private Long kbId;

    private String title;
}

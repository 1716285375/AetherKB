package com.aetherkb.conversationservice.dto;

import lombok.Data;

/**
 * 更新会话请求
 */
@Data
public class UpdateConversationRequest {

    private String title;

    private Long kbId;
}

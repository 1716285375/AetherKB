package com.aetherkb.chatservice.dto;

import lombok.Data;

/**
 * 保存消息请求（用于调用 conversation-service）
 */
@Data
public class SaveMessageRequest {

    private String role;

    private String content;

    private Integer tokenCount;
}

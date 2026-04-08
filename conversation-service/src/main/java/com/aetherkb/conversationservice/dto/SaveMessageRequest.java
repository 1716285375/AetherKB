package com.aetherkb.conversationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 保存消息请求
 */
@Data
public class SaveMessageRequest {

    @NotNull(message = "会话ID不能为空")
    private Long conversationId;

    @NotBlank(message = "角色不能为空")
    private String role;

    @NotBlank(message = "内容不能为空")
    private String content;

    private Integer tokenCount;
}

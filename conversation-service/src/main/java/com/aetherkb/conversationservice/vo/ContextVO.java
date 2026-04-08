package com.aetherkb.conversationservice.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 上下文视图对象（用于 chat-service）
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ContextVO {

    private String role;

    private String content;
}

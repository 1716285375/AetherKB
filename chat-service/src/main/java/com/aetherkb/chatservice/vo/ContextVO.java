package com.aetherkb.chatservice.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 上下文视图对象（从 conversation-service 获取）
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ContextVO {

    private String role;

    private String content;
}

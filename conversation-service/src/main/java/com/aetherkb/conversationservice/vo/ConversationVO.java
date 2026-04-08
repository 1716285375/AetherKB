package com.aetherkb.conversationservice.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话视图对象
 */
@Data
public class ConversationVO {

    private Long id;

    private Long kbId;

    private String title;

    private String lastMessage;

    private Integer messageCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

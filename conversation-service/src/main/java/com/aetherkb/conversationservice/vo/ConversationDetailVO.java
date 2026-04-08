package com.aetherkb.conversationservice.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 会话详情视图对象
 */
@Data
public class ConversationDetailVO {

    private Long id;

    private Long userId;

    private Long kbId;

    private String title;

    private Integer messageCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private List<MessageVO> messages;
}

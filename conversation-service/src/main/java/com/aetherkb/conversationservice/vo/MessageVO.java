package com.aetherkb.conversationservice.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息视图对象
 */
@Data
public class MessageVO {

    private Long id;

    private Long conversationId;

    private String role;

    private String content;

    private Integer sequenceNo;

    private LocalDateTime createTime;
}

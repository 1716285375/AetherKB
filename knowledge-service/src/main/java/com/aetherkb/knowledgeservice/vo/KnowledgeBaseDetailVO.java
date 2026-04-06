package com.aetherkb.knowledgeservice.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 知识库详情视图对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class KnowledgeBaseDetailVO extends KnowledgeBaseVO {

    /**
     * 状态（1-正常，0-删除）
     */
    private Integer status;

    /**
     * 更新时间
     */
    private java.time.LocalDateTime updateTime;
}

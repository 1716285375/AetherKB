package com.aetherkb.knowledgeservice.dto;

import lombok.Data;

/**
 * 分页参数
 */
@Data
public class PageParam {

    /**
     * 页码（从1开始）
     */
    private Integer pageNum = 1;

    /**
     * 每页大小
     */
    private Integer pageSize = 10;
}

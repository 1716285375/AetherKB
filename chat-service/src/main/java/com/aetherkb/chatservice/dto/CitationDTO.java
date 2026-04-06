package com.aetherkb.chatservice.dto;

import lombok.Data;

/**
 * 引用溯源
 */
@Data
public class CitationDTO {
    
    /**
     * 切片 ID
     */
    private Long chunkId;
    
    /**
     * 文档 ID
     */
    private Long docId;
    
    /**
     * 内容摘要
     */
    private String snippet;
    
    /**
     * 相似度分数
     */
    private Double score;
}

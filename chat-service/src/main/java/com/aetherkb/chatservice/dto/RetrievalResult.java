package com.aetherkb.chatservice.dto;

import lombok.Data;

/**
 * 检索结果
 */
@Data
public class RetrievalResult {
    
    /**
     * 切片 ID
     */
    private Long chunkId;
    
    /**
     * 文档 ID
     */
    private Long docId;
    
    /**
     * 知识库 ID
     */
    private Long kbId;
    
    /**
     * 内容片段
     */
    private String content;
    
    /**
     * 相似度分数
     */
    private Double score;
    
    /**
     * 来源类型（vector/text/fusion）
     */
    private String sourceType;
}

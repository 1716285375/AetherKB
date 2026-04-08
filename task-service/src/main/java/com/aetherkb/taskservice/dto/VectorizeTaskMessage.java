package com.aetherkb.taskservice.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 向量化任务消息（与 knowledge-service 发送的格式一致）
 */
@Data
public class VectorizeTaskMessage implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 切片 ID
     */
    private Long chunkId;
    
    /**
     * 文本内容
     */
    private String content;
    
    /**
     * 知识库 ID
     */
    private Long kbId;
    
    /**
     * 文档 ID
     */
    private Long docId;
    
    /**
     * 切片索引
     */
    private Integer chunkIndex;
}

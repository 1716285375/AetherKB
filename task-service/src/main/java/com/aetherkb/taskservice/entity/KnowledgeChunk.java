package com.aetherkb.taskservice.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 知识切片实体（简化版，只包含 task-service 需要的字段）
 */
@Data
@TableName("knowledge_chunk")
public class KnowledgeChunk {
    
    private Long id;
    
    private Long kbId;
    
    private Long docId;
    
    private String content;
    
    private Integer chunkIndex;
    
    private String vectorId;
}

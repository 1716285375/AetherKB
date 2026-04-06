package com.aetherkb.knowledgeservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识切片实体
 */
@Data
@TableName("knowledge_chunk")
public class KnowledgeChunk {

    /**
     * 切片 ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 知识库 ID
     */
    private Long kbId;

    /**
     * 文档 ID
     */
    private Long docId;

    /**
     * 切片内容
     */
    private String content;

    /**
     * 切片索引
     */
    private Integer chunkIndex;

    /**
     * 向量 ID
     */
    private String vectorId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}

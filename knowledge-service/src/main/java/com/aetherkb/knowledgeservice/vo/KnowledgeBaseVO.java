package com.aetherkb.knowledgeservice.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识库视图对象
 */
@Data
public class KnowledgeBaseVO {

    /**
     * 知识库 ID
     */
    private Long id;

    /**
     * 知识库名称
     */
    private String name;

    /**
     * 知识库描述
     */
    private String description;

    /**
     * 所有者 ID
     */
    private Long ownerId;

    /**
     * 可见性（1-公开，0-私有）
     */
    private Integer visibility;

    /**
     * 文档数量
     */
    private Integer docCount;

    /**
     * 切片数量
     */
    private Integer chunkCount;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}

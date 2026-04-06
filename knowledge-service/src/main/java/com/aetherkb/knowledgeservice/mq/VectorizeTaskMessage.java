package com.aetherkb.knowledgeservice.mq;

import lombok.Data;

/**
 * 向量化任务消息
 */
@Data
public class VectorizeTaskMessage {

    /**
     * 切片 ID
     */
    private Long chunkId;

    /**
     * 切片内容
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

package com.aetherkb.knowledgeservice.mq;

import lombok.Data;

/**
 * 文档解析任务消息
 */
@Data
public class ParseTaskMessage {

    /**
     * 文档 ID
     */
    private Long documentId;

    /**
     * MinIO 文件路径
     */
    private String filePath;

    /**
     * 文件类型
     */
    private String fileType;

    /**
     * 知识库 ID
     */
    private Long kbId;
}

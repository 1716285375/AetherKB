package com.aetherkb.knowledgeservice.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档视图对象
 */
@Data
public class DocumentVO {

    /**
     * 文档 ID
     */
    private Long id;

    /**
     * 知识库 ID
     */
    private Long kbId;

    /**
     * 文档名称
     */
    private String name;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * 文件类型
     */
    private String fileType;

    /**
     * 文档状态（PENDING, PROCESSING, COMPLETED, FAILED, DELETED）
     */
    private String status;

    /**
     * 上传者 ID
     */
    private Long uploadedBy;

    /**
     * 切片数量
     */
    private Integer chunkCount;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}

package com.aetherkb.knowledgeservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档实体
 */
@Data
@TableName("document")
public class Document {

    /**
     * 文档 ID
     */
    @TableId(type = IdType.AUTO)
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
     * MinIO 文件路径
     */
    private String filePath;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * 文件类型
     */
    private String fileType;

    /**
     * 解析后的内容
     */
    private String content;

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

package com.aetherkb.knowledgeservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 创建知识库请求
 */
@Data
public class CreateKBRequest {

    /**
     * 知识库名称
     */
    @NotBlank(message = "知识库名称不能为空")
    private String name;

    /**
     * 知识库描述
     */
    private String description;

    /**
     * 可见性（1-公开，0-私有）
     */
    private Integer visibility = 1;
}

package com.aetherkb.taskservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 异步任务实体
 */
@Data
@TableName("async_task")
public class AsyncTask {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /**
     * 任务类型（vectorize, rebuild, delete）
     */
    private String taskType;
    
    /**
     * 任务状态（PENDING, RUNNING, COMPLETED, FAILED, CANCELLED）
     */
    private String status;
    
    /**
     * 目标对象 ID（chunkId / docId / kbId）
     */
    private Long targetId;
    
    /**
     * 目标类型（chunk, document, knowledge_base）
     */
    private String targetType;
    
    /**
     * 优先级（0-普通，1-高）
     */
    private Integer priority;
    
    /**
     * 重试次数
     */
    private Integer retryCount;
    
    /**
     * 最大重试次数
     */
    private Integer maxRetry;
    
    /**
     * 错误信息
     */
    private String errorMessage;
    
    /**
     * 开始时间
     */
    private LocalDateTime startTime;
    
    /**
     * 结束时间
     */
    private LocalDateTime endTime;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    
    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}

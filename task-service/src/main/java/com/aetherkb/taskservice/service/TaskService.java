package com.aetherkb.taskservice.service;

import com.aetherkb.taskservice.entity.AsyncTask;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * 任务管理服务接口
 */
public interface TaskService {
    
    /**
     * 分页查询任务列表
     *
     * @param taskType 任务类型
     * @param status   任务状态
     * @param page     页码
     * @param size     每页大小
     * @return 任务分页列表
     */
    Page<AsyncTask> listTasks(String taskType, String status, int page, int size);
    
    /**
     * 查询任务详情
     *
     * @param taskId 任务 ID
     * @return 任务详情
     */
    AsyncTask getTaskDetail(Long taskId);
    
    /**
     * 重试任务
     *
     * @param taskId 任务 ID
     */
    void retryTask(Long taskId);
    
    /**
     * 完成任务
     *
     * @param taskId 任务 ID
     */
    void completeTask(Long taskId);
    
    /**
     * 失败任务
     *
     * @param taskId       任务 ID
     * @param errorMessage 错误信息
     */
    void failTask(Long taskId, String errorMessage);
}

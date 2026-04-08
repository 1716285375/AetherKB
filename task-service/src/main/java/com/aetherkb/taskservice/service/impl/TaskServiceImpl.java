package com.aetherkb.taskservice.service.impl;

import com.aetherkb.taskservice.entity.AsyncTask;
import com.aetherkb.taskservice.mapper.AsyncTaskMapper;
import com.aetherkb.taskservice.service.TaskService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 任务管理服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {
    
    private final AsyncTaskMapper asyncTaskMapper;
    
    @Override
    public Page<AsyncTask> listTasks(String taskType, String status, int page, int size) {
        Page<AsyncTask> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<AsyncTask> wrapper = new LambdaQueryWrapper<>();
        
        if (taskType != null) {
            wrapper.eq(AsyncTask::getTaskType, taskType);
        }
        if (status != null) {
            wrapper.eq(AsyncTask::getStatus, status);
        }
        
        wrapper.orderByDesc(AsyncTask::getCreateTime);
        return asyncTaskMapper.selectPage(pageParam, wrapper);
    }
    
    @Override
    public AsyncTask getTaskDetail(Long taskId) {
        return asyncTaskMapper.selectById(taskId);
    }
    
    @Override
    @Transactional
    public void retryTask(Long taskId) {
        AsyncTask task = asyncTaskMapper.selectById(taskId);
        if (task == null) {
            throw new RuntimeException("Task not found: " + taskId);
        }
        
        if (task.getRetryCount() >= task.getMaxRetry()) {
            throw new RuntimeException("Max retry count exceeded: " + task.getMaxRetry());
        }
        
        // 增加重试次数
        task.setRetryCount(task.getRetryCount() + 1);
        task.setStatus("PENDING");
        task.setErrorMessage(null);
        task.setStartTime(null);
        task.setEndTime(null);
        
        asyncTaskMapper.updateById(task);
        
        log.info("Task {} retried, count: {}/{}", taskId, task.getRetryCount(), task.getMaxRetry());
        
        // TODO: 重新发送 Kafka 消息
        // kafkaTemplate.send(KafkaConfig.VECTORIZE_TOPIC, reconstructMessage(task));
    }
    
    @Override
    @Transactional
    public void completeTask(Long taskId) {
        AsyncTask task = asyncTaskMapper.selectById(taskId);
        if (task != null) {
            task.setStatus("COMPLETED");
            task.setEndTime(LocalDateTime.now());
            asyncTaskMapper.updateById(task);
            log.info("Task {} completed", taskId);
        }
    }
    
    @Override
    @Transactional
    public void failTask(Long taskId, String errorMessage) {
        AsyncTask task = asyncTaskMapper.selectById(taskId);
        if (task != null) {
            task.setStatus("FAILED");
            task.setErrorMessage(errorMessage);
            task.setEndTime(LocalDateTime.now());
            asyncTaskMapper.updateById(task);
            log.error("Task {} failed: {}", taskId, errorMessage);
        }
    }
}

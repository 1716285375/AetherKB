package com.aetherkb.taskservice.controller;

import com.aetherkb.common.dto.Result;
import com.aetherkb.taskservice.entity.AsyncTask;
import com.aetherkb.taskservice.mapper.AsyncTaskMapper;
import com.aetherkb.taskservice.service.TaskService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 任务管理 Controller
 */
@RestController
@RequestMapping("/api/task")
@RequiredArgsConstructor
public class TaskController {
    
    private final AsyncTaskMapper asyncTaskMapper;
    private final TaskService taskService;
    
    /**
     * 分页查询任务列表
     */
    @GetMapping("/list")
    public Result<Page<AsyncTask>> listTasks(
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        Page<AsyncTask> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<AsyncTask> wrapper = new LambdaQueryWrapper<>();
        
        if (taskType != null) {
            wrapper.eq(AsyncTask::getTaskType, taskType);
        }
        if (status != null) {
            wrapper.eq(AsyncTask::getStatus, status);
        }
        
        wrapper.orderByDesc(AsyncTask::getCreateTime);
        Page<AsyncTask> tasks = asyncTaskMapper.selectPage(pageParam, wrapper);
        
        return Result.success(tasks);
    }
    
    /**
     * 查询任务详情
     */
    @GetMapping("/{taskId}")
    public Result<AsyncTask> getTaskDetail(@PathVariable Long taskId) {
        AsyncTask task = taskService.getTaskDetail(taskId);
        if (task == null) {
            return Result.error(404, "Task not found");
        }
        return Result.success(task);
    }
    
    /**
     * 重试任务
     */
    @PostMapping("/{taskId}/retry")
    public Result<Void> retryTask(@PathVariable Long taskId) {
        try {
            taskService.retryTask(taskId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(400, e.getMessage());
        }
    }
}

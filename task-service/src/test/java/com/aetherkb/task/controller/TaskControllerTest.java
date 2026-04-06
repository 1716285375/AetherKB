package com.aetherkb.task.controller;

import com.aetherkb.task.entity.AsyncTask;
import com.aetherkb.task.service.TaskService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TaskController 单元测试
 * 
 * 注意：Spring Boot 4 需要 spring-boot-test-autoconfigure 依赖
 * 如果编译失败，请确保 pom.xml 中包含该依赖
 */
@WebMvcTest(TaskController.class)
@DisplayName("TaskController 单元测试")
class TaskControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private TaskService taskService;
    
    @Test
    @DisplayName("分页查询任务列表")
    void testListTasks() throws Exception {
        // Given
        Page<AsyncTask> page = new Page<>(1, 10);
        page.setTotal(1);
        when(taskService.listTasks(any(), any(), eq(1), eq(10))).thenReturn(page);
        
        // When & Then
        mockMvc.perform(get("/api/tasks")
                .param("taskType", "VECTORIZE")
                .param("status", "PENDING")
                .param("page", "1")
                .param("size", "10")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.total").value(1));
    }
    
    @Test
    @DisplayName("查询任务详情")
    void testGetTaskDetail() throws Exception {
        // Given
        AsyncTask task = createTask();
        when(taskService.getTaskDetail(1L)).thenReturn(task);
        
        // When & Then
        mockMvc.perform(get("/api/tasks/1")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.id").value(1));
    }
    
    @Test
    @DisplayName("重试任务")
    void testRetryTask() throws Exception {
        // Given
        doNothing().when(taskService).retryTask(1L);
        
        // When & Then
        mockMvc.perform(post("/api/tasks/1/retry")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.message").value("success"));
    }
    
    @Test
    @DisplayName("查询不存在的任务返回404")
    void testGetNonExistentTask() throws Exception {
        // Given
        when(taskService.getTaskDetail(999L)).thenReturn(null);
        
        // When & Then
        mockMvc.perform(get("/api/tasks/999")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound());
    }
    
    private AsyncTask createTask() {
        AsyncTask task = new AsyncTask();
        task.setId(1L);
        task.setTaskType("VECTORIZE");
        task.setStatus("PENDING");
        task.setChunkId(1000L);
        task.setCreateTime(LocalDateTime.now());
        return task;
    }
}

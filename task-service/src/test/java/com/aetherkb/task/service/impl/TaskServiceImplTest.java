package com.aetherkb.task.service.impl;

import com.aetherkb.task.entity.AsyncTask;
import com.aetherkb.task.mapper.AsyncTaskMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * TaskService 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TaskService 单元测试")
class TaskServiceImplTest {
    
    @Mock
    private AsyncTaskMapper taskMapper;
    
    @InjectMocks
    private TaskServiceImpl taskService;
    
    private AsyncTask testTask;
    
    @BeforeEach
    void setUp() {
        testTask = new AsyncTask();
        testTask.setId(1L);
        testTask.setTaskType("VECTORIZE");
        testTask.setStatus("PENDING");
        testTask.setChunkId(1000L);
        testTask.setCreateTime(LocalDateTime.now());
    }
    
    @Test
    @DisplayName("分页查询任务列表")
    void testListTasks() {
        // Given
        Page<AsyncTask> expectedPage = new Page<>(1, 10);
        expectedPage.setRecords(Arrays.asList(testTask));
        expectedPage.setTotal(1);
        
        when(taskMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
            .thenReturn(expectedPage);
        
        // When
        Page<AsyncTask> result = taskService.listTasks("VECTORIZE", "PENDING", 1, 10);
        
        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTotal()).isEqualTo(1);
        assertThat(result.getRecords()).hasSize(1);
        verify(taskMapper).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
    }
    
    @Test
    @DisplayName("查询任务详情")
    void testGetTaskDetail() {
        // Given
        when(taskMapper.selectById(1L)).thenReturn(testTask);
        
        // When
        AsyncTask result = taskService.getTaskDetail(1L);
        
        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStatus()).isEqualTo("PENDING");
        verify(taskMapper).selectById(1L);
    }
    
    @Test
    @DisplayName("重试失败的任务")
    void testRetryTask() {
        // Given
        testTask.setStatus("FAILED");
        testTask.setErrorMessage("Previous error");
        when(taskMapper.selectById(1L)).thenReturn(testTask);
        
        // When
        taskService.retryTask(1L);
        
        // Then
        assertThat(testTask.getStatus()).isEqualTo("PENDING");
        assertThat(testTask.getErrorMessage()).isNull();
        assertThat(testTask.getUpdateTime()).isNotNull();
        verify(taskMapper).updateById(testTask);
    }
    
    @Test
    @DisplayName("完成任务")
    void testCompleteTask() {
        // Given
        testTask.setStatus("PROCESSING");
        when(taskMapper.selectById(1L)).thenReturn(testTask);
        
        // When
        taskService.completeTask(1L);
        
        // Then
        assertThat(testTask.getStatus()).isEqualTo("COMPLETED");
        assertThat(testTask.getCompleteTime()).isNotNull();
        verify(taskMapper).updateById(testTask);
    }
    
    @Test
    @DisplayName("标记任务失败")
    void testFailTask() {
        // Given
        testTask.setStatus("PROCESSING");
        String errorMessage = "Processing failed";
        when(taskMapper.selectById(1L)).thenReturn(testTask);
        
        // When
        taskService.failTask(1L, errorMessage);
        
        // Then
        assertThat(testTask.getStatus()).isEqualTo("FAILED");
        assertThat(testTask.getErrorMessage()).isEqualTo(errorMessage);
        assertThat(testTask.getUpdateTime()).isNotNull();
        verify(taskMapper).updateById(testTask);
    }
    
    @Test
    @DisplayName("重试不存在的任务抛出异常")
    void testRetryNonExistentTask() {
        // Given
        when(taskMapper.selectById(999L)).thenReturn(null);
        
        // When & Then
        assertThatThrownBy(() -> taskService.retryTask(999L))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("任务不存在");
    }
    
    @Test
    @DisplayName("完成不存在的任务抛出异常")
    void testCompleteNonExistentTask() {
        // Given
        when(taskMapper.selectById(999L)).thenReturn(null);
        
        // When & Then
        assertThatThrownBy(() -> taskService.completeTask(999L))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("任务不存在");
    }
}

package com.aetherkb.task;

import com.aetherkb.task.entity.AsyncTask;
import com.aetherkb.task.mapper.AsyncTaskMapper;
import com.aetherkb.task.service.TaskService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TaskService 集成测试
 * 
 * 注意：此测试需要 MySQL 数据库
 * 可以使用 Testcontainers 或本地数据库
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("TaskService 集成测试")
class TaskServiceIntegrationTest {
    
    @Autowired
    private TaskService taskService;
    
    @Autowired
    private AsyncTaskMapper taskMapper;
    
    @Test
    @DisplayName("创建和查询任务")
    void testCreateAndQueryTask() {
        // Given
        AsyncTask task = new AsyncTask();
        task.setTaskType("VECTORIZE");
        task.setStatus("PENDING");
        task.setChunkId(1000L);
        task.setKbId(1L);
        task.setDocId(100L);
        task.setCreateTime(LocalDateTime.now());
        
        // When
        taskMapper.insert(task);
        AsyncTask found = taskService.getTaskDetail(task.getId());
        
        // Then
        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(task.getId());
        assertThat(found.getStatus()).isEqualTo("PENDING");
        assertThat(found.getTaskType()).isEqualTo("VECTORIZE");
    }
    
    @Test
    @DisplayName("更新任务状态")
    void testUpdateTaskStatus() {
        // Given
        AsyncTask task = new AsyncTask();
        task.setTaskType("VECTORIZE");
        task.setStatus("PENDING");
        task.setChunkId(1000L);
        task.setCreateTime(LocalDateTime.now());
        taskMapper.insert(task);
        
        // When
        taskService.completeTask(task.getId());
        AsyncTask updated = taskService.getTaskDetail(task.getId());
        
        // Then
        assertThat(updated.getStatus()).isEqualTo("COMPLETED");
        assertThat(updated.getCompleteTime()).isNotNull();
    }
    
    @Test
    @DisplayName("重试失败的任务")
    void testRetryFailedTask() {
        // Given
        AsyncTask task = new AsyncTask();
        task.setTaskType("VECTORIZE");
        task.setStatus("FAILED");
        task.setErrorMessage("Previous error");
        task.setChunkId(1000L);
        task.setCreateTime(LocalDateTime.now());
        taskMapper.insert(task);
        
        // When
        taskService.retryTask(task.getId());
        AsyncTask retried = taskService.getTaskDetail(task.getId());
        
        // Then
        assertThat(retried.getStatus()).isEqualTo("PENDING");
        assertThat(retried.getErrorMessage()).isNull();
        assertThat(retried.getUpdateTime()).isNotNull();
    }
    
    @Test
    @DisplayName("分页查询任务")
    void testListTasksWithPagination() {
        // Given - 插入多个任务
        for (int i = 0; i < 5; i++) {
            AsyncTask task = new AsyncTask();
            task.setTaskType("VECTORIZE");
            task.setStatus("PENDING");
            task.setChunkId((long) (1000 + i));
            task.setCreateTime(LocalDateTime.now());
            taskMapper.insert(task);
        }
        
        // When
        var page = taskService.listTasks("VECTORIZE", "PENDING", 1, 3);
        
        // Then
        assertThat(page).isNotNull();
        assertThat(page.getTotal()).isGreaterThanOrEqualTo(5);
        assertThat(page.getRecords()).hasSize(3);
        assertThat(page.getCurrent()).isEqualTo(1);
        assertThat(page.getSize()).isEqualTo(3);
    }
}

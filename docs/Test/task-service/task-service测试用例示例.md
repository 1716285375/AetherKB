# task-service 测试用例示例

## 1. 单元测试用例

### 1.1 ElasticsearchService 单元测试

#### 测试类：ElasticsearchServiceImplTest

```java
package com.aetherkb.task.service.impl;

import com.aetherkb.task.entity.VectorDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.SearchHitsImpl;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ElasticsearchService 单元测试")
class ElasticsearchServiceImplTest {
    
    @Mock
    private ElasticsearchOperations elasticsearchOperations;
    
    @InjectMocks
    private ElasticsearchServiceImpl elasticsearchService;
    
    private VectorDocument testDocument;
    
    @BeforeEach
    void setUp() {
        testDocument = new VectorDocument();
        testDocument.setKbId(1L);
        testDocument.setDocId(100L);
        testDocument.setChunkId(1000L);
        testDocument.setContent("测试内容");
        testDocument.setVector(Arrays.asList(0.1f, 0.2f, 0.3f));
    }
    
    @Test
    @DisplayName("保存文档时自动生成ID")
    void testSaveWithGeneratedId() {
        // Given
        when(elasticsearchOperations.save(any(VectorDocument.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        
        // When
        String id = elasticsearchService.save(testDocument);
        
        // Then
        assertThat(id).isNotNull();
        assertThat(testDocument.getId()).isEqualTo(id);
        verify(elasticsearchOperations).save(testDocument);
    }
    
    @Test
    @DisplayName("保存已存在ID的文档")
    void testSaveWithExistingId() {
        // Given
        testDocument.setId("existing-id");
        when(elasticsearchOperations.save(testDocument)).thenReturn(testDocument);
        
        // When
        String id = elasticsearchService.save(testDocument);
        
        // Then
        assertThat(id).isEqualTo("existing-id");
        verify(elasticsearchOperations).save(testDocument);
    }
    
    @Test
    @DisplayName("批量保存文档")
    void testBatchSave() {
        // Given
        List<VectorDocument> documents = Arrays.asList(
            createDocument(1L),
            createDocument(2L),
            createDocument(3L)
        );
        
        // When
        elasticsearchService.batchSave(documents);
        
        // Then
        verify(elasticsearchOperations).save(documents);
        assertThat(documents).allMatch(doc -> doc.getId() != null);
    }
    
    @Test
    @DisplayName("批量保存空列表")
    void testBatchSaveEmptyList() {
        // When
        elasticsearchService.batchSave(Collections.emptyList());
        
        // Then
        verify(elasticsearchOperations, never()).save(anyList());
    }
    
    @Test
    @DisplayName("批量保存null列表")
    void testBatchSaveNullList() {
        // When
        elasticsearchService.batchSave(null);
        
        // Then
        verify(elasticsearchOperations, never()).save(anyList());
    }
    
    @Test
    @DisplayName("根据chunkId删除文档")
    void testDeleteByChunkId() {
        // Given
        Long chunkId = 1000L;
        SearchHits<VectorDocument> searchHits = createMockSearchHits(2);
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(VectorDocument.class)))
            .thenReturn(searchHits);
        
        // When
        elasticsearchService.deleteByChunkId(chunkId);
        
        // Then
        verify(elasticsearchOperations).search(any(NativeQuery.class), eq(VectorDocument.class));
        verify(elasticsearchOperations, times(2)).delete(anyString(), eq(VectorDocument.class));
    }
    
    @Test
    @DisplayName("根据docId删除文档")
    void testDeleteByDocId() {
        // Given
        Long docId = 100L;
        SearchHits<VectorDocument> searchHits = createMockSearchHits(1);
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(VectorDocument.class)))
            .thenReturn(searchHits);
        
        // When
        elasticsearchService.deleteByDocId(docId);
        
        // Then
        verify(elasticsearchOperations).search(any(NativeQuery.class), eq(VectorDocument.class));
        verify(elasticsearchOperations).delete(anyString(), eq(VectorDocument.class));
    }
    
    @Test
    @DisplayName("删除不存在的文档")
    void testDeleteNonExistentDocument() {
        // Given
        SearchHits<VectorDocument> emptySearchHits = createMockSearchHits(0);
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(VectorDocument.class)))
            .thenReturn(emptySearchHits);
        
        // When
        elasticsearchService.deleteByChunkId(999L);
        
        // Then
        verify(elasticsearchOperations, never()).delete(anyString(), eq(VectorDocument.class));
    }
    
    // 辅助方法
    private VectorDocument createDocument(Long chunkId) {
        VectorDocument doc = new VectorDocument();
        doc.setChunkId(chunkId);
        doc.setContent("content " + chunkId);
        return doc;
    }
    
    @SuppressWarnings("unchecked")
    private SearchHits<VectorDocument> createMockSearchHits(int count) {
        List<SearchHit<VectorDocument>> hits = Collections.emptyList();
        return new SearchHitsImpl<>(count, null, null, null, hits, null);
    }
}
```

### 1.2 TaskService 单元测试

#### 测试类：TaskServiceImplTest

```java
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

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
}
```

## 2. 集成测试用例

### 2.1 Elasticsearch 集成测试

```java
package com.aetherkb.task.service.impl;

import com.aetherkb.task.entity.VectorDocument;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
@DisplayName("ElasticsearchService 集成测试")
class ElasticsearchServiceIntegrationTest {
    
    @Container
    static ElasticsearchContainer elasticsearch = new ElasticsearchContainer(
        DockerImageName.parse("docker.elastic.co/elasticsearch/elasticsearch:8.11.0")
    );
    
    @Autowired
    private ElasticsearchService elasticsearchService;
    
    @Autowired
    private ElasticsearchOperations elasticsearchOperations;
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.elasticsearch.uris", 
            () -> List.of(elasticsearch.getHttpHostAddress()));
    }
    
    @BeforeEach
    void setUp() {
        // 创建索引
        elasticsearchOperations.indexOps(VectorDocument.class).create();
    }
    
    @AfterEach
    void tearDown() {
        // 清理索引
        elasticsearchOperations.indexOps(VectorDocument.class).delete();
    }
    
    @Test
    @DisplayName("保存和查询文档")
    void testSaveAndQuery() {
        // Given
        VectorDocument document = new VectorDocument();
        document.setKbId(1L);
        document.setDocId(100L);
        document.setChunkId(1000L);
        document.setContent("测试内容");
        document.setVector(Arrays.asList(0.1f, 0.2f, 0.3f));
        
        // When
        String id = elasticsearchService.save(document);
        
        // Then
        assertThat(id).isNotNull();
        assertThat(document.getId()).isEqualTo(id);
    }
    
    @Test
    @DisplayName("批量保存文档")
    void testBatchSave() {
        // Given
        List<VectorDocument> documents = Arrays.asList(
            createDocument(1L, 1000L),
            createDocument(1L, 1001L),
            createDocument(1L, 1002L)
        );
        
        // When
        elasticsearchService.batchSave(documents);
        
        // Then
        assertThat(documents).allMatch(doc -> doc.getId() != null);
    }
    
    @Test
    @DisplayName("根据chunkId删除文档")
    void testDeleteByChunkId() {
        // Given
        VectorDocument doc1 = createDocument(1L, 1000L);
        VectorDocument doc2 = createDocument(1L, 1001L);
        elasticsearchService.save(doc1);
        elasticsearchService.save(doc2);
        
        // When
        elasticsearchService.deleteByChunkId(1000L);
        
        // Then
        // 验证删除操作执行（实际验证需要查询）
    }
    
    private VectorDocument createDocument(Long docId, Long chunkId) {
        VectorDocument doc = new VectorDocument();
        doc.setKbId(1L);
        doc.setDocId(docId);
        doc.setChunkId(chunkId);
        doc.setContent("Content for chunk " + chunkId);
        doc.setVector(Arrays.asList(0.1f, 0.2f, 0.3f));
        return doc;
    }
}
```

## 3. 控制器测试用例

### 3.1 TaskController 测试

```java
package com.aetherkb.task.controller;

import com.aetherkb.task.entity.AsyncTask;
import com.aetherkb.task.service.TaskService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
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

@WebMvcTest(TaskController.class)
@DisplayName("TaskController 单元测试")
class TaskControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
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
```

## 4. 消费者测试用例

### 4.1 VectorizeConsumer 测试

```java
package com.aetherkb.task.consumer;

import com.aetherkb.task.dto.VectorizeTaskMessage;
import com.aetherkb.task.entity.AsyncTask;
import com.aetherkb.task.entity.KnowledgeChunk;
import com.aetherkb.task.entity.VectorDocument;
import com.aetherkb.task.mapper.AsyncTaskMapper;
import com.aetherkb.task.mapper.KnowledgeChunkMapper;
import com.aetherkb.task.service.ElasticsearchService;
import com.aetherkb.task.service.EmbeddingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("VectorizeConsumer 单元测试")
class VectorizeConsumerTest {
    
    @Mock
    private ObjectMapper objectMapper;
    
    @Mock
    private EmbeddingService embeddingService;
    
    @Mock
    private ElasticsearchService elasticsearchService;
    
    @Mock
    private KnowledgeChunkMapper knowledgeChunkMapper;
    
    @Mock
    private AsyncTaskMapper taskMapper;
    
    @InjectMocks
    private VectorizeConsumer consumer;
    
    private VectorizeTaskMessage taskMessage;
    private String messageJson;
    
    @BeforeEach
    void setUp() throws Exception {
        taskMessage = new VectorizeTaskMessage();
        taskMessage.setChunkId(1000L);
        taskMessage.setKbId(1L);
        taskMessage.setDocId(100L);
        taskMessage.setContent("测试内容");
        taskMessage.setChunkIndex(0);
        
        messageJson = "{\"chunkId\":1000,\"kbId\":1,\"docId\":100,\"content\":\"测试内容\",\"chunkIndex\":0}";
    }
    
    @Test
    @DisplayName("成功处理向量化任务")
    void testHandleVectorizeTaskSuccess() throws Exception {
        // Given
        List<Float> vector = Arrays.asList(0.1f, 0.2f, 0.3f);
        String esDocId = "es-doc-123";
        AsyncTask task = new AsyncTask();
        task.setId(1L);
        
        when(objectMapper.readValue(messageJson, VectorizeTaskMessage.class)).thenReturn(taskMessage);
        when(knowledgeChunkMapper.selectById(1000L)).thenReturn(null); // 未向量化
        when(taskMapper.insert(any(AsyncTask.class))).thenAnswer(invocation -> {
            AsyncTask t = invocation.getArgument(0);
            t.setId(1L);
            return 1;
        });
        when(embeddingService.getEmbedding("测试内容")).thenReturn(vector);
        when(elasticsearchService.save(any(VectorDocument.class))).thenReturn(esDocId);
        
        Acknowledgment acknowledgment = mock(Acknowledgment.class);
        
        // When
        consumer.handleVectorizeTask(messageJson, acknowledgment);
        
        // Then
        verify(acknowledgment).acknowledge();
        verify(elasticsearchService).save(any(VectorDocument.class));
        verify(knowledgeChunkMapper).updateVectorId(eq(1000L), eq(esDocId));
        
        // 验证向量文档内容
        ArgumentCaptor<VectorDocument> captor = ArgumentCaptor.forClass(VectorDocument.class);
        verify(elasticsearchService).save(captor.capture());
        VectorDocument savedDoc = captor.getValue();
        assertThat(savedDoc.getChunkId()).isEqualTo(1000L);
        assertThat(savedDoc.getVector()).isEqualTo(vector);
    }
    
    @Test
    @DisplayName("幂等性检查 - 已向量化的chunk跳过处理")
    void testHandleVectorizeTaskIdempotent() throws Exception {
        // Given
        KnowledgeChunk existingChunk = new KnowledgeChunk();
        existingChunk.setId(1000L);
        existingChunk.setVectorId("existing-vector-id");
        
        when(objectMapper.readValue(messageJson, VectorizeTaskMessage.class)).thenReturn(taskMessage);
        when(knowledgeChunkMapper.selectById(1000L)).thenReturn(existingChunk);
        
        Acknowledgment acknowledgment = mock(Acknowledgment.class);
        
        // When
        consumer.handleVectorizeTask(messageJson, acknowledgment);
        
        // Then
        verify(acknowledgment).acknowledge();
        verify(embeddingService, never()).getEmbedding(anyString());
        verify(elasticsearchService, never()).save(any(VectorDocument.class));
    }
    
    @Test
    @DisplayName("处理失败时记录错误并NACK")
    void testHandleVectorizeTaskFailure() throws Exception {
        // Given
        when(objectMapper.readValue(messageJson, VectorizeTaskMessage.class)).thenReturn(taskMessage);
        when(knowledgeChunkMapper.selectById(1000L)).thenReturn(null);
        when(taskMapper.insert(any(AsyncTask.class))).thenAnswer(invocation -> {
            AsyncTask t = invocation.getArgument(0);
            t.setId(1L);
            return 1;
        });
        when(embeddingService.getEmbedding(anyString())).thenThrow(new RuntimeException("Embedding failed"));
        
        Acknowledgment acknowledgment = mock(Acknowledgment.class);
        
        // When
        consumer.handleVectorizeTask(messageJson, acknowledgment);
        
        // Then
        verify(acknowledgment).nack(any(java.time.Duration.class));
        verify(taskMapper).updateById(argThat(task -> 
            "FAILED".equals(task.getStatus()) && 
            task.getErrorMessage().contains("Embedding failed")
        ));
    }
}
```

## 5. 测试数据工厂

### 5.1 测试数据工厂类

```java
package com.aetherkb.task.test.factory;

import com.aetherkb.task.entity.AsyncTask;
import com.aetherkb.task.entity.VectorDocument;
import com.aetherkb.task.dto.VectorizeTaskMessage;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.UUID;

public class TestDataFactory {
    
    public static AsyncTask createTask() {
        AsyncTask task = new AsyncTask();
        task.setId(System.currentTimeMillis());
        task.setTaskType("VECTORIZE");
        task.setStatus("PENDING");
        task.setChunkId(1000L);
        task.setKbId(1L);
        task.setDocId(100L);
        task.setCreateTime(LocalDateTime.now());
        return task;
    }
    
    public static VectorDocument createVectorDocument() {
        VectorDocument document = new VectorDocument();
        document.setId(UUID.randomUUID().toString());
        document.setKbId(1L);
        document.setDocId(100L);
        document.setChunkId(1000L);
        document.setContent("测试内容");
        document.setVector(Arrays.asList(0.1f, 0.2f, 0.3f));
        document.setCreateTime(LocalDateTime.now());
        return document;
    }
    
    public static VectorizeTaskMessage createTaskMessage() {
        VectorizeTaskMessage message = new VectorizeTaskMessage();
        message.setChunkId(1000L);
        message.setKbId(1L);
        message.setDocId(100L);
        message.setContent("测试内容");
        message.setChunkIndex(0);
        return message;
    }
}
```

## 6. 断言工具类

### 6.1 自定义断言

```java
package com.aetherkb.task.test.assertion;

import com.aetherkb.task.entity.AsyncTask;
import org.assertj.core.api.AbstractAssert;

public class AsyncTaskAssert extends AbstractAssert<AsyncTaskAssert, AsyncTask> {
    
    public AsyncTaskAssert(AsyncTask actual) {
        super(actual, AsyncTaskAssert.class);
    }
    
    public static AsyncTaskAssert assertThat(AsyncTask actual) {
        return new AsyncTaskAssert(actual);
    }
    
    public AsyncTaskAssert hasStatus(String expectedStatus) {
        isNotNull();
        if (!expectedStatus.equals(actual.getStatus())) {
            failWithMessage("Expected task status to be <%s> but was <%s>", 
                expectedStatus, actual.getStatus());
        }
        return this;
    }
    
    public AsyncTaskAssert hasTaskType(String expectedType) {
        isNotNull();
        if (!expectedType.equals(actual.getTaskType())) {
            failWithMessage("Expected task type to be <%s> but was <%s>", 
                expectedType, actual.getTaskType());
        }
        return this;
    }
    
    public AsyncTaskAssert hasChunkId(Long expectedChunkId) {
        isNotNull();
        if (!expectedChunkId.equals(actual.getChunkId())) {
            failWithMessage("Expected chunk ID to be <%d> but was <%d>", 
                expectedChunkId, actual.getChunkId());
        }
        return this;
    }
}
```

使用示例：

```java
@Test
void testTaskCreation() {
    AsyncTask task = taskService.createTask(...);
    
    AsyncTaskAssert.assertThat(task)
        .hasStatus("PENDING")
        .hasTaskType("VECTORIZE")
        .hasChunkId(1000L);
}
```

## 7. 测试最佳实践总结

### 7.1 命名规范

- 测试类名：`[ClassName]Test` 或 `[ClassName]IntegrationTest`
- 测试方法名：`test[MethodName][Scenario][ExpectedResult]`
- 使用 `@DisplayName` 提供中文描述

### 7.2 测试结构

遵循 AAA 模式：
- **Arrange**：准备测试数据和环境
- **Act**：执行被测方法
- **Assert**：验证结果

### 7.3 断言策略

- 每个测试至少一个断言
- 优先使用 AssertJ 流畅断言
- 断言信息清晰明确

### 7.4 Mock 使用

- 只 Mock 外部依赖
- 明确指定 Mock 行为
- 验证关键方法调用
- 避免过度 Mock

### 7.5 测试隔离

- 每个测试独立运行
- 使用 `@BeforeEach` 准备数据
- 使用 `@AfterEach` 清理资源
- 避免测试间状态依赖

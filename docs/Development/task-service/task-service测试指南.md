# Task Service 测试指南

## 1. 测试策略

### 1.1 测试金字塔

```
        /\
       /E2E\      端到端测试（少量）
      /------\
     /Integration\  集成测试（适量）
    /--------------\
   /   Unit Tests    \  单元测试（大量）
  /--------------------\
```

### 1.2 测试覆盖目标

- **行覆盖率**：>= 80%
- **分支覆盖率**：>= 70%
- **方法覆盖率**：>= 85%

### 1.3 测试范围

#### 单元测试

- EmbeddingService
- ElasticsearchService
- TaskService
- VectorizeConsumer（Mock 外部依赖）

#### 集成测试

- Kafka 消息消费完整流程
- ES 写入和查询
- MySQL 任务管理
- 完整向量化链路

#### 端到端测试

- Knowledge Service 发送消息 -> Task Service 消费 -> ES 入库

## 2. 单元测试

### 2.1 EmbeddingServiceTest

```java
package com.aetherkb.task.service;

import com.aetherkb.task.dto.EmbeddingRequest;
import com.aetherkb.task.dto.EmbeddingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmbeddingServiceTest {
    
    private EmbeddingService embeddingService;
    private WebTestClient webTestClient;
    
    @BeforeEach
    void setUp() {
        WebClient webClient = WebClient.builder()
            .baseUrl("http://localhost:9002")
            .build();
        
        embeddingService = new EmbeddingServiceImpl(webClient);
        webTestClient = WebTestClient.bindToServer().baseUrl("http://localhost:9002").build();
    }
    
    @Test
    void testGetEmbedding_Success() {
        // Mock 响应
        EmbeddingResponse mockResponse = new EmbeddingResponse();
        mockResponse.setVector(Arrays.asList(0.1f, 0.2f, 0.3f));
        
        // TODO: 使用 WireMock 或 MockWebServer 模拟 Embedding 服务
        
        List<Float> vector = embeddingService.getEmbedding("test text");
        
        assertNotNull(vector);
        assertEquals(3, vector.size());
    }
    
    @Test
    void testGetEmbedding_EmptyText() {
        List<Float> vector = embeddingService.getEmbedding("");
        
        assertTrue(vector.isEmpty());
    }
    
    @Test
    void testGetEmbedding_NullText() {
        List<Float> vector = embeddingService.getEmbedding(null);
        
        assertTrue(vector.isEmpty());
    }
    
    @Test
    void testGetEmbedding_Timeout() {
        // TODO: 模拟超时场景
        assertThrows(RuntimeException.class, () -> {
            embeddingService.getEmbedding("test");
        });
    }
}
```

### 2.2 ElasticsearchServiceTest

```java
package com.aetherkb.task.service;

import com.aetherkb.task.entity.VectorDocument;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
class ElasticsearchServiceTest {
    
    @Autowired
    private ElasticsearchService elasticsearchService;
    
    @MockitoBean
    private ElasticsearchOperations elasticsearchOperations;
    
    @Test
    void testSave_Success() {
        VectorDocument doc = new VectorDocument();
        doc.setContent("test");
        doc.setVector(Arrays.asList(0.1f, 0.2f));
        
        when(elasticsearchOperations.save(any(VectorDocument.class))).thenReturn(doc);
        
        String id = elasticsearchService.save(doc);
        
        assertNotNull(id);
        verify(elasticsearchOperations, times(1)).save(any(VectorDocument.class));
    }
    
    @Test
    void testDeleteByChunkId() {
        elasticsearchService.deleteByChunkId(123L);
        
        verify(elasticsearchOperations, times(1)).delete(any(), eq(VectorDocument.class));
    }
}
```

### 2.3 TaskServiceTest

```java
package com.aetherkb.task.service;

import com.aetherkb.task.entity.AsyncTask;
import com.aetherkb.task.mapper.AsyncTaskMapper;
import com.aetherkb.task.service.impl.TaskServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {
    
    @Mock
    private AsyncTaskMapper asyncTaskMapper;
    
    @InjectMocks
    private TaskServiceImpl taskService;
    
    private AsyncTask testTask;
    
    @BeforeEach
    void setUp() {
        testTask = new AsyncTask();
        testTask.setId(1L);
        testTask.setTaskType("vectorize");
        testTask.setStatus("RUNNING");
        testTask.setRetryCount(0);
        testTask.setMaxRetry(3);
    }
    
    @Test
    void testListTasks_Success() {
        Page<AsyncTask> mockPage = new Page<>(1, 10);
        mockPage.setRecords(Arrays.asList(testTask));
        
        when(asyncTaskMapper.selectPage(any(), any())).thenReturn(mockPage);
        
        Page<AsyncTask> result = taskService.listTasks("vectorize", "RUNNING", 1, 10);
        
        assertNotNull(result);
        assertEquals(1, result.getRecords().size());
    }
    
    @Test
    void testGetTaskDetail_Success() {
        when(asyncTaskMapper.selectById(1L)).thenReturn(testTask);
        
        AsyncTask task = taskService.getTaskDetail(1L);
        
        assertNotNull(task);
        assertEquals(1L, task.getId());
    }
    
    @Test
    void testRetryTask_Success() {
        when(asyncTaskMapper.selectById(1L)).thenReturn(testTask);
        when(asyncTaskMapper.updateById(any(AsyncTask.class))).thenReturn(1);
        
        taskService.retryTask(1L);
        
        verify(asyncTaskMapper, times(1)).updateById(any(AsyncTask.class));
    }
    
    @Test
    void testRetryTask_ExceedMaxRetry() {
        testTask.setRetryCount(3);
        
        when(asyncTaskMapper.selectById(1L)).thenReturn(testTask);
        
        assertThrows(RuntimeException.class, () -> {
            taskService.retryTask(1L);
        });
    }
    
    @Test
    void testCompleteTask() {
        when(asyncTaskMapper.selectById(1L)).thenReturn(testTask);
        when(asyncTaskMapper.updateById(any(AsyncTask.class))).thenReturn(1);
        
        taskService.completeTask(1L);
        
        verify(asyncTaskMapper, times(1)).updateById(argThat(task -> 
            "COMPLETED".equals(task.getStatus())
        ));
    }
}
```

## 3. 集成测试

### 3.1 VectorizeConsumerIntegrationTest

```java
package com.aetherkb.task.consumer;

import com.aetherkb.task.config.KafkaConfig;
import com.aetherkb.task.dto.VectorizeTaskMessage;
import com.aetherkb.task.entity.AsyncTask;
import com.aetherkb.task.entity.VectorDocument;
import com.aetherkb.task.mapper.AsyncTaskMapper;
import com.aetherkb.task.mapper.KnowledgeChunkMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class VectorizeConsumerIntegrationTest {
    
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4")
        .withDatabaseName("aetherkb_test")
        .withUsername("root")
        .withPassword("root123");
    
    @Container
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));
    
    @Container
    static ElasticsearchContainer es = new ElasticsearchContainer(DockerImageName.parse("elasticsearch:8.11.0"))
        .withEnv("discovery.type", "single-node")
        .withEnv("ES_JAVA_OPTS", "-Xms512m -Xmx512m");
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.elasticsearch.uris", () -> "http://" + es.getHttpHostAddress());
    }
    
    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
    
    @Autowired
    private AsyncTaskMapper asyncTaskMapper;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @MockitoBean
    private EmbeddingService embeddingService;
    
    @Test
    void testFullVectorizeFlow() throws Exception {
        // 1. Mock Embedding 服务
        when(embeddingService.getEmbedding(anyString()))
            .thenReturn(Arrays.asList(0.1f, 0.2f, 0.3f));
        
        // 2. 准备测试数据
        VectorizeTaskMessage message = new VectorizeTaskMessage();
        message.setChunkId(1L);
        message.setContent("测试文本");
        message.setKbId(1L);
        message.setDocId(1L);
        message.setChunkIndex(0);
        
        // 3. 发送 Kafka 消息
        String json = objectMapper.writeValueAsString(message);
        kafkaTemplate.send(KafkaConfig.VECTORIZE_TOPIC, json).get();
        
        // 4. 等待处理完成
        await().atMost(30, TimeUnit.SECONDS)
            .until(() -> asyncTaskMapper.selectCount(null) > 0);
        
        // 5. 验证任务创建
        AsyncTask task = asyncTaskMapper.selectOne(null);
        assertNotNull(task);
        assertEquals("vectorize", task.getTaskType());
        
        // 6. 验证任务状态
        await().atMost(30, TimeUnit.SECONDS)
            .until(() -> "COMPLETED".equals(task.getStatus()));
    }
}
```

### 3.2 ElasticsearchIntegrationTest

```java
package com.aetherkb.task.service;

import com.aetherkb.task.entity.VectorDocument;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class ElasticsearchIntegrationTest {
    
    @Container
    static ElasticsearchContainer es = new ElasticsearchContainer(DockerImageName.parse("elasticsearch:8.11.0"))
        .withEnv("discovery.type", "single-node");
    
    @DynamicPropertySource
    static void configureEs(DynamicPropertyRegistry registry) {
        registry.add("spring.elasticsearch.uris", () -> "http://" + es.getHttpHostAddress());
    }
    
    @Autowired
    private ElasticsearchService elasticsearchService;
    
    @Autowired
    private ElasticsearchOperations elasticsearchOperations;
    
    @Test
    void testSaveAndQuery() {
        // 1. 保存文档
        VectorDocument doc = new VectorDocument();
        doc.setKbId(1L);
        doc.setDocId(1L);
        doc.setChunkId(1L);
        doc.setContent("测试内容");
        doc.setVector(Arrays.asList(0.1f, 0.2f, 0.3f));
        
        String id = elasticsearchService.save(doc);
        assertNotNull(id);
        
        // 2. 查询文档
        VectorDocument found = elasticsearchOperations.get(id, VectorDocument.class);
        assertNotNull(found);
        assertEquals("测试内容", found.getContent());
    }
    
    @Test
    void testDeleteByChunkId() {
        // 1. 保存文档
        VectorDocument doc = new VectorDocument();
        doc.setChunkId(123L);
        doc.setContent("测试");
        doc.setVector(Arrays.asList(0.1f));
        elasticsearchService.save(doc);
        
        // 2. 删除
        elasticsearchService.deleteByChunkId(123L);
        
        // 3. 验证已删除
        long count = elasticsearchOperations.count(
            new CriteriaQuery(Criteria.where("chunkId").is(123L)),
            VectorDocument.class
        );
        assertEquals(0, count);
    }
}
```

## 4. 端到端测试

### 4.1 KnowledgeToTaskFlowTest

```java
package com.aetherkb.task.e2e;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 端到端测试：Knowledge Service -> Kafka -> Task Service
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class KnowledgeToTaskFlowTest {
    
    @Container
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));
    
    @DynamicPropertySource
    static void configureKafka(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }
    
    @Autowired
    private TestRestTemplate restTemplate;
    
    @Test
    void testEndToEndFlow() {
        // 1. 通过 Gateway 调用 Knowledge Service 上传文档
        // 2. Knowledge Service 发送 Kafka 消息
        // 3. Task Service 消费消息
        // 4. 验证 ES 中有向量文档
        // 5. 验证任务状态为 COMPLETED
        
        // TODO: 实现完整的 E2E 测试
        assertTrue(true);
    }
}
```

## 5. 性能测试

### 5.1 批量向量化性能测试

```java
@Test
void testBatchVectorizePerformance() {
    int batchSize = 100;
    
    long startTime = System.currentTimeMillis();
    
    for (int i = 0; i < batchSize; i++) {
        VectorizeTaskMessage message = new VectorizeTaskMessage();
        message.setChunkId((long) i);
        message.setContent("测试文本" + i);
        message.setKbId(1L);
        message.setDocId(1L);
        
        kafkaTemplate.send(KafkaConfig.VECTORIZE_TOPIC, toJson(message));
    }
    
    // 等待所有任务完成
    await().atMost(60, TimeUnit.SECONDS)
        .until(() -> asyncTaskMapper.selectCount(
            new LambdaQueryWrapper<AsyncTask>()
                .eq(AsyncTask::getStatus, "COMPLETED")
        ) == batchSize);
    
    long endTime = System.currentTimeMillis();
    long duration = endTime - startTime;
    
    System.out.println("Batch size: " + batchSize);
    System.out.println("Total time: " + duration + "ms");
    System.out.println("Average time per task: " + (duration / batchSize) + "ms");
    
    assertTrue(duration < 60000, "Should complete within 60 seconds");
}
```

## 6. 测试执行

### 6.1 运行所有测试

```bash
cd F:\MyProject\Java\AetherKB
mvn test -pl task-service
```

### 6.2 运行特定测试类

```bash
mvn test -pl task-service -Dtest=EmbeddingServiceTest
```

### 6.3 生成覆盖率报告

```bash
mvn test jacoco:report -pl task-service
```

查看报告：

```
task-service/target/site/jacoco/index.html
```

### 6.4 跳过测试编译

```bash
mvn clean install -pl task-service -DskipTests
```

## 7. 测试数据管理

### 7.1 测试数据清理

```java
@AfterEach
void tearDown() {
    // 清理测试数据
    asyncTaskMapper.delete(null);
    elasticsearchOperations.indexOps(VectorDocument.class).delete();
}
```

### 7.2 使用 @Transactional 自动回滚

```java
@Test
@Transactional  // 测试结束后自动回滚
void testWithTransaction() {
    // 测试逻辑
}
```

## 8. Mock 最佳实践

### 8.1 Mock 外部服务

```java
@MockitoBean
private EmbeddingService embeddingService;

@BeforeEach
void setUp() {
    when(embeddingService.getEmbedding(anyString()))
        .thenReturn(Arrays.asList(0.1f, 0.2f, 0.3f));
}
```

### 8.2 验证 Mock 调用

```java
verify(embeddingService, times(1)).getEmbedding(eq("test text"));
verify(elasticsearchOperations, never()).delete(any(), any());
```

## 9. 常见问题

### 9.1 Testcontainers 启动慢

**解决方案**：

```java
// 复用容器
@Container
static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.0"))
    .withReuse(true);
```

### 9.2 Kafka 消息未消费

**检查**：

- Consumer Group 是否正确
- Topic 是否存在
- Offset 是否已提交

### 9.3 ES 连接失败

**检查**：

- ES 容器是否启动
- 端口映射是否正确
- 等待 ES 就绪：

```java
await().atMost(30, TimeUnit.SECONDS)
    .until(() -> es.isRunning());
```

## 10. 相关文档

- [task-service 模块概述](./task-service模块概述.md)
- [task-service 架构设计](./task-service架构设计.md)
- [task-service 核心功能实现](./task-service核心功能实现.md)
- [task-service 开发坑点与最佳实践](./task-service开发坑点与最佳实践.md)

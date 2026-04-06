# Task Service 核心功能实现

## 1. 开发顺序

按照以下顺序逐步实现功能：

1. **基础骨架**：创建模块、配置依赖
2. **实体和 Mapper**：AsyncTask、VectorDocument
3. **EmbeddingService**：调用外部向量服务
4. **ElasticsearchService**：ES 操作封装
5. **KafkaConfig**：Kafka 消费者配置
6. **VectorizeConsumer**：核心消费逻辑
7. **TaskService**：任务管理业务逻辑
8. **TaskController**：REST API 接口
9. **WebSocket**：进度推送

## 2. 基础骨架搭建

### 2.1 项目结构

```
task-service/
├── src/main/java/com/aetherkb/task/
│   ├── TaskServiceApplication.java
│   ├── controller/
│   │   └── TaskController.java
│   ├── service/
│   │   ├── TaskService.java
│   │   ├── EmbeddingService.java
│   │   └── ElasticsearchService.java
│   ├── service/impl/
│   │   ├── TaskServiceImpl.java
│   │   ├── EmbeddingServiceImpl.java
│   │   └── ElasticsearchServiceImpl.java
│   ├── consumer/
│   │   └── VectorizeConsumer.java
│   ├── mapper/
│   │   ├── AsyncTaskMapper.java
│   │   └── KnowledgeChunkMapper.java
│   ├── entity/
│   │   └── AsyncTask.java
│   ├── dto/
│   │   ├── VectorizeTaskMessage.java
│   │   ├── EmbeddingRequest.java
│   │   └── RetryTaskRequest.java
│   ├── vo/
│   │   └── TaskProgressVO.java
│   ├── config/
│   │   ├── KafkaConfig.java
│   │   ├── ElasticsearchConfig.java
│   │   ├── WebClientConfig.java
│   │   └── WebSocketConfig.java
│   └── websocket/
│       └── TaskWebSocketHandler.java
└── src/main/resources/
    └── application.yml
```

### 2.2 启动类

```java
package com.aetherkb.task;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class TaskServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(TaskServiceApplication.class, args);
    }
}
```

## 3. 实体类设计

### 3.1 AsyncTask 实体

```java
package com.aetherkb.task.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("async_task")
public class AsyncTask {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String taskType;
    
    private String status;
    
    private Long targetId;
    
    private String targetType;
    
    private Integer priority;
    
    private Integer retryCount;
    
    private Integer maxRetry;
    
    private String errorMessage;
    
    private LocalDateTime startTime;
    
    private LocalDateTime endTime;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
}
```

### 3.2 VectorizeTaskMessage DTO

与 knowledge-service 发送的消息格式完全一致：

```java
package com.aetherkb.task.dto;

import lombok.Data;
import java.io.Serializable;

@Data
public class VectorizeTaskMessage implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private Long chunkId;
    
    private String content;
    
    private Long kbId;
    
    private Long docId;
    
    private Integer chunkIndex;
}
```

### 3.3 VectorDocument ES 文档

```java
package com.aetherkb.task.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Document(indexName = "vector_document")
public class VectorDocument {
    
    @Id
    private String id;
    
    @Field(type = FieldType.Long)
    private Long kbId;
    
    @Field(type = FieldType.Long)
    private Long docId;
    
    @Field(type = FieldType.Long)
    private Long chunkId;
    
    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    private String content;
    
    @Field(type = FieldType.Dense_Vector, dims = 768)
    private List<Float> vector;
    
    @Field(type = FieldType.Object)
    private Map<String, Object> metadata;
    
    @Field(type = FieldType.Date)
    private LocalDateTime createTime;
}
```

## 4. Mapper 接口

### 4.1 AsyncTaskMapper

```java
package com.aetherkb.task.mapper;

import com.aetherkb.task.entity.AsyncTask;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AsyncTaskMapper extends BaseMapper<AsyncTask> {
}
```

### 4.2 KnowledgeChunkMapper

```java
package com.aetherkb.task.mapper;

import com.aetherkb.knowledgeservice.entity.KnowledgeChunk;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface KnowledgeChunkMapper extends BaseMapper<KnowledgeChunk> {
    
    @Update("UPDATE knowledge_chunk SET vector_id = #{vectorId} WHERE id = #{chunkId}")
    int updateVectorId(Long chunkId, String vectorId);
}
```

**注意**：KnowledgeChunk 实体来自 knowledge-service 的 common 模块或共享包。

## 5. EmbeddingService 实现

### 5.1 接口定义

```java
package com.aetherkb.task.service;

import java.util.List;

public interface EmbeddingService {
    
    /**
     * 获取单条文本的向量
     */
    List<Float> getEmbedding(String text);
    
    /**
     * 批量获取向量
     */
    List<List<Float>> getEmbeddingsBatch(List<String> texts);
}
```

### 5.2 实现类

```java
package com.aetherkb.task.service.impl;

import com.aetherkb.task.dto.EmbeddingRequest;
import com.aetherkb.task.dto.EmbeddingResponse;
import com.aetherkb.task.service.EmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingServiceImpl implements EmbeddingService {
    
    private final WebClient webClient;
    
    @Value("${embedding.service.url:http://localhost:9002}")
    private String embeddingUrl;
    
    @Override
    public List<Float> getEmbedding(String text) {
        if (text == null || text.trim().isEmpty()) {
            log.warn("Empty text, return empty vector");
            return Collections.emptyList();
        }
        
        try {
            EmbeddingRequest request = new EmbeddingRequest();
            request.setText(text);
            
            EmbeddingResponse response = webClient.post()
                .uri(embeddingUrl + "/embed")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(EmbeddingResponse.class)
                .timeout(Duration.ofSeconds(30))
                .block();
            
            if (response == null || response.getVector() == null) {
                throw new RuntimeException("Embedding service returned null");
            }
            
            return response.getVector();
            
        } catch (Exception e) {
            log.error("Failed to get embedding for text length: {}", text.length(), e);
            throw new RuntimeException("Embedding failed: " + e.getMessage(), e);
        }
    }
    
    @Override
    public List<List<Float>> getEmbeddingsBatch(List<String> texts) {
        // TODO: 实现批量向量化
        throw new UnsupportedOperationException("Batch embedding not implemented yet");
    }
}
```

### 5.3 WebClient 配置

```java
package com.aetherkb.task.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {
    
    @Bean
    public WebClient webClient() {
        return WebClient.builder()
            .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
            .build();
    }
}
```

## 6. ElasticsearchService 实现

### 6.1 接口定义

```java
package com.aetherkb.task.service;

import com.aetherkb.task.entity.VectorDocument;
import java.util.List;

public interface ElasticsearchService {
    
    /**
     * 保存向量文档
     */
    String save(VectorDocument document);
    
    /**
     * 批量保存
     */
    void batchSave(List<VectorDocument> documents);
    
    /**
     * 根据 chunkId 删除
     */
    void deleteByChunkId(Long chunkId);
    
    /**
     * 根据 docId 删除
     */
    void deleteByDocId(Long docId);
}
```

### 6.2 实现类

```java
package com.aetherkb.task.service.impl;

import com.aetherkb.task.entity.VectorDocument;
import com.aetherkb.task.service.ElasticsearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ElasticsearchServiceImpl implements ElasticsearchService {
    
    private final ElasticsearchOperations elasticsearchOperations;
    
    @Override
    public String save(VectorDocument document) {
        if (document.getId() == null) {
            document.setId(UUID.randomUUID().toString());
        }
        
        VectorDocument saved = elasticsearchOperations.save(document);
        log.info("Saved vector document: {}", saved.getId());
        return saved.getId();
    }
    
    @Override
    public void batchSave(List<VectorDocument> documents) {
        elasticsearchOperations.save(documents);
        log.info("Batch saved {} vector documents", documents.size());
    }
    
    @Override
    public void deleteByChunkId(Long chunkId) {
        Query query = new CriteriaQuery(Criteria.where("chunkId").is(chunkId));
        elasticsearchOperations.delete(query, VectorDocument.class);
        log.info("Deleted vector documents for chunkId: {}", chunkId);
    }
    
    @Override
    public void deleteByDocId(Long docId) {
        Query query = new CriteriaQuery(Criteria.where("docId").is(docId));
        elasticsearchOperations.delete(query, VectorDocument.class);
        log.info("Deleted vector documents for docId: {}", docId);
    }
}
```

## 7. KafkaConfig 配置

```java
package com.aetherkb.task.config;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConfig {
    
    public static final String VECTORIZE_TOPIC = "vectorize-task";
    public static final String VECTORIZE_GROUP = "task-service-group";
    
    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;
    
    @Bean
    public ConsumerFactory<String, String> consumerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, VECTORIZE_GROUP);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 50);
        return new DefaultKafkaConsumerFactory<>(props);
    }
    
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, String> factory = 
            new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory());
        factory.setConcurrency(5);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        return factory;
    }
}
```

## 8. VectorizeConsumer 核心实现

这是整个 task-service 的核心类：

```java
package com.aetherkb.task.consumer;

import com.aetherkb.task.config.KafkaConfig;
import com.aetherkb.task.dto.VectorizeTaskMessage;
import com.aetherkb.task.entity.AsyncTask;
import com.aetherkb.task.entity.VectorDocument;
import com.aetherkb.task.mapper.AsyncTaskMapper;
import com.aetherkb.task.mapper.KnowledgeChunkMapper;
import com.aetherkb.task.service.ElasticsearchService;
import com.aetherkb.task.service.EmbeddingService;
import com.aetherkb.task.service.TaskService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class VectorizeConsumer {
    
    private final ObjectMapper objectMapper;
    private final AsyncTaskMapper asyncTaskMapper;
    private final KnowledgeChunkMapper knowledgeChunkMapper;
    private final EmbeddingService embeddingService;
    private final ElasticsearchService elasticsearchService;
    private final TaskService taskService;
    
    @KafkaListener(topics = KafkaConfig.VECTORIZE_TOPIC, groupId = KafkaConfig.VECTORIZE_GROUP)
    public void handleVectorizeTask(String message, Acknowledgment acknowledgment,
                                    @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                                    @Header(KafkaHeaders.OFFSET) long offset) {
        log.info("Received vectorize task from partition: {}, offset: {}", partition, offset);
        
        try {
            // 1. 反序列化消息
            VectorizeTaskMessage taskMessage = objectMapper.readValue(message, VectorizeTaskMessage.class);
            Long chunkId = taskMessage.getChunkId();
            
            // 2. 检查是否已向量化（幂等性）
            if (isAlreadyVectorized(chunkId)) {
                log.warn("Chunk {} already vectorized, skip", chunkId);
                acknowledgment.acknowledge();
                return;
            }
            
            // 3. 创建任务记录
            AsyncTask task = createTask(taskMessage);
            
            // 4. 调用 Embedding 服务
            List<Float> vector = embeddingService.getEmbedding(taskMessage.getContent());
            
            // 5. 构建 VectorDocument
            VectorDocument vectorDoc = buildVectorDocument(taskMessage, vector);
            
            // 6. 写入 Elasticsearch
            String esDocId = elasticsearchService.save(vectorDoc);
            
            // 7. 回写 knowledge_chunk.vectorId
            knowledgeChunkMapper.updateVectorId(chunkId, esDocId);
            
            // 8. 更新任务状态为 COMPLETED
            taskService.completeTask(task.getId());
            
            // 9. 推送 WebSocket 进度
            // webSocketHandler.sendProgress(...);
            
            // 10. 手动 ACK
            acknowledgment.acknowledge();
            log.info("Vectorize task completed for chunk: {}", chunkId);
            
        } catch (Exception e) {
            log.error("Failed to process vectorize task", e);
            
            // 更新任务状态为 FAILED
            try {
                // 尝试提取 taskId 并更新
                // taskService.failTask(taskId, e.getMessage());
            } catch (Exception ex) {
                log.error("Failed to update task status", ex);
            }
            
            // 不 ACK，消息会重新投递
            // 或者 basicNack(requeue=false) 进入死信队列
            acknowledgment.nack(Duration.ofSeconds(10));
        }
    }
    
    private boolean isAlreadyVectorized(Long chunkId) {
        // 查询 knowledge_chunk 表
        // 如果 vector_id 不为空，说明已向量化
        return false; // TODO: 实现
    }
    
    private AsyncTask createTask(VectorizeTaskMessage message) {
        AsyncTask task = new AsyncTask();
        task.setTaskType("vectorize");
        task.setStatus("RUNNING");
        task.setTargetId(message.getChunkId());
        task.setTargetType("chunk");
        task.setPriority(0);
        task.setRetryCount(0);
        task.setMaxRetry(3);
        task.setStartTime(LocalDateTime.now());
        
        asyncTaskMapper.insert(task);
        return task;
    }
    
    private VectorDocument buildVectorDocument(VectorizeTaskMessage message, List<Float> vector) {
        VectorDocument doc = new VectorDocument();
        doc.setId(UUID.randomUUID().toString());
        doc.setKbId(message.getKbId());
        doc.setDocId(message.getDocId());
        doc.setChunkId(message.getChunkId());
        doc.setContent(message.getContent());
        doc.setVector(vector);
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("chunk_index", message.getChunkIndex());
        doc.setMetadata(metadata);
        
        doc.setCreateTime(LocalDateTime.now());
        return doc;
    }
}
```

## 9. TaskService 实现

### 9.1 接口定义

```java
package com.aetherkb.task.service;

import com.aetherkb.task.entity.AsyncTask;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

public interface TaskService {
    
    /**
     * 分页查询任务列表
     */
    Page<AsyncTask> listTasks(String taskType, String status, int page, int size);
    
    /**
     * 查询任务详情
     */
    AsyncTask getTaskDetail(Long taskId);
    
    /**
     * 重试任务
     */
    void retryTask(Long taskId);
    
    /**
     * 完成任务
     */
    void completeTask(Long taskId);
    
    /**
     * 失败任务
     */
    void failTask(Long taskId, String errorMessage);
}
```

### 9.2 实现类（部分）

```java
package com.aetherkb.task.service.impl;

import com.aetherkb.task.entity.AsyncTask;
import com.aetherkb.task.mapper.AsyncTaskMapper;
import com.aetherkb.task.service.TaskService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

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
            throw new RuntimeException("Max retry count exceeded");
        }
        
        // 增加重试次数
        task.setRetryCount(task.getRetryCount() + 1);
        task.setStatus("PENDING");
        task.setErrorMessage(null);
        task.setStartTime(null);
        task.setEndTime(null);
        
        asyncTaskMapper.updateById(task);
        
        // TODO: 重新发送 Kafka 消息
        log.info("Task {} retried, count: {}", taskId, task.getRetryCount());
    }
    
    @Override
    @Transactional
    public void completeTask(Long taskId) {
        AsyncTask task = asyncTaskMapper.selectById(taskId);
        if (task != null) {
            task.setStatus("COMPLETED");
            task.setEndTime(LocalDateTime.now());
            asyncTaskMapper.updateById(task);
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
        }
    }
}
```

## 10. TaskController 实现

```java
package com.aetherkb.task.controller;

import com.aetherkb.common.dto.Result;
import com.aetherkb.task.entity.AsyncTask;
import com.aetherkb.task.service.TaskService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/task")
@RequiredArgsConstructor
public class TaskController {
    
    private final TaskService taskService;
    
    @GetMapping("/list")
    public Result<Page<AsyncTask>> listTasks(
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        Page<AsyncTask> tasks = taskService.listTasks(taskType, status, page, size);
        return Result.success(tasks);
    }
    
    @GetMapping("/{taskId}")
    public Result<AsyncTask> getTaskDetail(@PathVariable Long taskId) {
        AsyncTask task = taskService.getTaskDetail(taskId);
        if (task == null) {
            return Result.error(404, "Task not found");
        }
        return Result.success(task);
    }
    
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
```

## 11. 配置文件

### application.yml

```yaml
server:
  port: 8083

spring:
  application:
    name: task-service
  
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
  
  datasource:
    url: jdbc:mysql://localhost:3306/aetherkb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: root
    password: root123
    driver-class-name: com.mysql.cj.jdbc.Driver
  
  kafka:
    bootstrap-servers: localhost:9092
    consumer:
      group-id: task-service-group
      auto-offset-reset: earliest
      enable-auto-commit: false
      max-poll-records: 50
    listener:
      ack-mode: manual_immediate
      concurrency: 5
  
  elasticsearch:
    uris: http://localhost:9200

embedding:
  service:
    url: http://localhost:9002

mybatis-plus:
  mapper-locations: classpath:/mapper/*.xml
  type-aliases-package: com.aetherkb.task.entity
  configuration:
    map-underscore-to-camel-case: true

logging:
  level:
    com.aetherkb.task: DEBUG
```

## 12. 下一步

完成以上代码后，继续实现：

1. **WebSocket 进度推送**
2. **单元测试和集成测试**
3. **Resilience4j 熔断重试**
4. **批量向量化优化**
5. **与 knowledge-service 联调**

## 13. 相关文档

- [task-service 模块概述](./task-service模块概述.md)
- [task-service 架构设计](./task-service架构设计.md)
- [task-service 数据库设计](./task-service数据库设计.md)
- [task-service 配置与集成](./task-service配置与集成.md)

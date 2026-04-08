package com.aetherkb.taskservice.consumer;

import com.aetherkb.taskservice.config.KafkaConfig;
import com.aetherkb.taskservice.dto.VectorizeTaskMessage;
import com.aetherkb.taskservice.entity.AsyncTask;
import com.aetherkb.taskservice.entity.VectorDocument;
import com.aetherkb.taskservice.mapper.AsyncTaskMapper;
import com.aetherkb.taskservice.mapper.KnowledgeChunkMapper;
import com.aetherkb.taskservice.service.ElasticsearchService;
import com.aetherkb.taskservice.service.EmbeddingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 向量化任务消费者
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VectorizeConsumer {
    
    private final ObjectMapper objectMapper;
    private final AsyncTaskMapper asyncTaskMapper;
    private final KnowledgeChunkMapper knowledgeChunkMapper;
    private final EmbeddingService embeddingService;
    private final ElasticsearchService elasticsearchService;
    
    @KafkaListener(topics = KafkaConfig.VECTORIZE_TOPIC, groupId = KafkaConfig.VECTORIZE_GROUP)
    public void handleVectorizeTask(String message, Acknowledgment acknowledgment) {
        log.info("Received vectorize task message");
        
        AsyncTask task = null;
        
        try {
            // 1. 反序列化消息
            VectorizeTaskMessage taskMessage = objectMapper.readValue(message, VectorizeTaskMessage.class);
            Long chunkId = taskMessage.getChunkId();
            
            log.info("Processing vectorize task for chunk: {}", chunkId);
            
            // 2. 检查是否已向量化（幂等性）
            if (isAlreadyVectorized(chunkId)) {
                log.warn("Chunk {} already vectorized, skip", chunkId);
                acknowledgment.acknowledge();
                return;
            }
            
            // 3. 创建任务记录
            task = createTask(taskMessage);
            
            // 4. 调用 Embedding 服务
            log.debug("Calling embedding service for chunk {}", chunkId);
            List<Float> vector = embeddingService.getEmbedding(taskMessage.getContent());
            log.info("Embedding completed, vector size: {}", vector.size());
            
            // 5. 构建 VectorDocument
            VectorDocument vectorDoc = buildVectorDocument(taskMessage, vector);
            
            // 6. 写入 Elasticsearch
            String esDocId = elasticsearchService.save(vectorDoc);
            log.info("Saved to ES, docId: {}", esDocId);
            
            // 7. 回写 knowledge_chunk.vectorId
            knowledgeChunkMapper.updateVectorId(chunkId, esDocId);
            log.info("Updated knowledge_chunk.vector_id for chunk {}", chunkId);
            
            // 8. 更新任务状态为 COMPLETED
            completeTask(task.getId());
            
            // 9. TODO: 推送 WebSocket 进度
            // webSocketHandler.sendProgress(...);
            
            // 10. 手动 ACK
            acknowledgment.acknowledge();
            log.info("Vectorize task completed successfully for chunk: {}", chunkId);
            
        } catch (Exception e) {
            log.error("Failed to process vectorize task", e);
            
            // 更新任务状态为 FAILED
            if (task != null) {
                failTask(task.getId(), e.getMessage());
            }
            
            // NACK，消息会重新投递（10秒后）
            acknowledgment.nack(Duration.ofSeconds(10));
        }
    }
    
    private boolean isAlreadyVectorized(Long chunkId) {
        // 查询 knowledge_chunk 表，检查 vector_id 是否已有值
        var chunk = knowledgeChunkMapper.selectById(chunkId);
        return chunk != null && chunk.getVectorId() != null && !chunk.getVectorId().isEmpty();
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
        log.info("Created async task: {}", task.getId());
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
    
    private void completeTask(Long taskId) {
        AsyncTask task = asyncTaskMapper.selectById(taskId);
        if (task != null) {
            task.setStatus("COMPLETED");
            task.setEndTime(LocalDateTime.now());
            asyncTaskMapper.updateById(task);
            log.info("Task {} completed", taskId);
        }
    }
    
    private void failTask(Long taskId, String errorMessage) {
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

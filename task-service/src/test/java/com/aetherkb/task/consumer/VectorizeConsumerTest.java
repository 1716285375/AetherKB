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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * VectorizeConsumer 单元测试
 */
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
    
    @Test
    @DisplayName("消息反序列化失败时NACK")
    void testHandleVectorizeTaskDeserializationFailure() throws Exception {
        // Given
        when(objectMapper.readValue(messageJson, VectorizeTaskMessage.class))
            .thenThrow(new RuntimeException("JSON parse error"));
        
        Acknowledgment acknowledgment = mock(Acknowledgment.class);
        
        // When
        consumer.handleVectorizeTask(messageJson, acknowledgment);
        
        // Then
        verify(acknowledgment).nack(any(java.time.Duration.class));
        verify(embeddingService, never()).getEmbedding(anyString());
    }
    
    @Test
    @DisplayName("ES保存失败时回滚并NACK")
    void testHandleVectorizeTaskESSaveFailure() throws Exception {
        // Given
        List<Float> vector = Arrays.asList(0.1f, 0.2f, 0.3f);
        AsyncTask task = new AsyncTask();
        task.setId(1L);
        
        when(objectMapper.readValue(messageJson, VectorizeTaskMessage.class)).thenReturn(taskMessage);
        when(knowledgeChunkMapper.selectById(1000L)).thenReturn(null);
        when(taskMapper.insert(any(AsyncTask.class))).thenAnswer(invocation -> {
            AsyncTask t = invocation.getArgument(0);
            t.setId(1L);
            return 1;
        });
        when(embeddingService.getEmbedding("测试内容")).thenReturn(vector);
        when(elasticsearchService.save(any(VectorDocument.class)))
            .thenThrow(new RuntimeException("ES save failed"));
        
        Acknowledgment acknowledgment = mock(Acknowledgment.class);
        
        // When
        consumer.handleVectorizeTask(messageJson, acknowledgment);
        
        // Then
        verify(acknowledgment).nack(any(java.time.Duration.class));
        verify(taskMapper).updateById(argThat(t -> "FAILED".equals(t.getStatus())));
    }
}

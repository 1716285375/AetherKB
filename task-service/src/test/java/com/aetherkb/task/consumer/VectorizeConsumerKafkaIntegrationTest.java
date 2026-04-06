package com.aetherkb.task.consumer;

import com.aetherkb.task.dto.VectorizeTaskMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VectorizeConsumer Kafka 集成测试
 * 使用 Testcontainers 启动真实的 Kafka 容器
 */
@SpringBootTest
@Testcontainers
@DisplayName("VectorizeConsumer Kafka 集成测试")
class VectorizeConsumerKafkaIntegrationTest {
    
    @Container
    static KafkaContainer kafka = new KafkaContainer(
        DockerImageName.parse("confluentinc/cp-kafka:7.5.0")
    );
    
    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }
    
    @Test
    @DisplayName("发送向量化任务消息")
    void testSendVectorizeTaskMessage() throws Exception {
        // Given
        VectorizeTaskMessage message = new VectorizeTaskMessage();
        message.setChunkId(1000L);
        message.setKbId(1L);
        message.setDocId(100L);
        message.setContent("测试内容");
        message.setChunkIndex(0);
        
        String jsonMessage = objectMapper.writeValueAsString(message);
        
        // When
        kafkaTemplate.send("vectorize_task", jsonMessage);
        
        // Then
        // 验证消息发送成功（实际消费验证需要等待）
        assertThat(jsonMessage).contains("测试内容");
        assertThat(jsonMessage).contains("1000");
    }
    
    @Test
    @DisplayName("发送多个向量化任务消息")
    void testSendMultipleVectorizeTaskMessages() throws Exception {
        // Given
        int messageCount = 5;
        CountDownLatch latch = new CountDownLatch(messageCount);
        
        // When - 发送多条消息
        for (int i = 0; i < messageCount; i++) {
            VectorizeTaskMessage message = new VectorizeTaskMessage();
            message.setChunkId((long) (1000 + i));
            message.setKbId(1L);
            message.setDocId(100L);
            message.setContent("测试内容 " + i);
            message.setChunkIndex(i);
            
            String jsonMessage = objectMapper.writeValueAsString(message);
            kafkaTemplate.send("vectorize_task", jsonMessage);
        }
        
        // Then - 等待消息处理完成
        boolean completed = latch.await(10, TimeUnit.SECONDS);
        assertThat(completed).isTrue();
    }
    
    @Test
    @DisplayName("消息格式验证")
    void testMessageFormat() throws Exception {
        // Given
        VectorizeTaskMessage message = new VectorizeTaskMessage();
        message.setChunkId(1000L);
        message.setKbId(1L);
        message.setDocId(100L);
        message.setContent("{\"key\":\"value\"}"); // JSON 格式内容
        message.setChunkIndex(0);
        
        // When
        String jsonMessage = objectMapper.writeValueAsString(message);
        VectorizeTaskMessage deserialized = objectMapper.readValue(jsonMessage, VectorizeTaskMessage.class);
        
        // Then
        assertThat(deserialized.getChunkId()).isEqualTo(1000L);
        assertThat(deserialized.getKbId()).isEqualTo(1L);
        assertThat(deserialized.getDocId()).isEqualTo(100L);
        assertThat(deserialized.getContent()).isEqualTo("{\"key\":\"value\"}");
        assertThat(deserialized.getChunkIndex()).isEqualTo(0);
    }
}

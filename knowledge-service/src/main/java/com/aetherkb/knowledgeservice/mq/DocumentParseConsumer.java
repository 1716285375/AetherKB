package com.aetherkb.knowledgeservice.mq;

import com.aetherkb.knowledgeservice.config.RabbitMQConfig;
import com.aetherkb.knowledgeservice.entity.Document;
import com.aetherkb.knowledgeservice.entity.KnowledgeBase;
import com.aetherkb.knowledgeservice.entity.KnowledgeChunk;
import com.aetherkb.knowledgeservice.mapper.DocumentMapper;
import com.aetherkb.knowledgeservice.mapper.KnowledgeBaseMapper;
import com.aetherkb.knowledgeservice.mapper.KnowledgeChunkMapper;
import com.aetherkb.knowledgeservice.util.ChunkUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 文档解析消费者
 * 从 RabbitMQ 消费解析任务，解析文档并发送向量化任务到 Kafka
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentParseConsumer {

    private final MinioClient minioClient;
    private final DocumentMapper documentMapper;
    private final KnowledgeChunkMapper knowledgeChunkMapper;
    private final KnowledgeBaseMapper knowledgeBaseMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${minio.bucket-name}")
    private String bucketName;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Tika tika = new Tika();

    /**
     * 处理文档解析任务
     *
     * @param message RabbitMQ 消息
     * @param channel 通道
     */
    @RabbitListener(queues = RabbitMQConfig.DOC_PARSE_QUEUE, concurrency = "10-50")
    public void handleParseTask(Message message, Channel channel) {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();

        try {
            // 1. 解析消息
            byte[] body = message.getBody();
            ParseTaskMessage task = objectMapper.readValue(body, ParseTaskMessage.class);

            log.info("开始处理文档解析任务: documentId={}", task.getDocumentId());

            // 2. 更新文档状态为 PROCESSING
            updateDocumentStatus(task.getDocumentId(), "PROCESSING", null);

            // 3. 从 MinIO 下载文件
            InputStream inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(task.getFilePath())
                            .build()
            );

            // 4. 使用 Tika 解析文本
            String content = tika.parseToString(inputStream);
            inputStream.close();

            log.info("文档解析成功: documentId={}, contentLength={}", 
                    task.getDocumentId(), content.length());

            // 5. 清洗文本
            content = cleanText(content);

            // 6. 切片
            List<String> chunks = ChunkUtils.splitText(content);

            log.info("文档切片完成: documentId={}, chunkCount={}", 
                    task.getDocumentId(), chunks.size());

            // 7. 保存切片
            saveChunks(task.getKbId(), task.getDocumentId(), chunks);

            // 8. 更新文档状态为 COMPLETED
            updateDocumentStatus(task.getDocumentId(), "COMPLETED", null);

            // 9. 发送 Kafka 向量化任务
            sendVectorizeTasks(task.getKbId(), task.getDocumentId(), chunks);

            // 10. 手动 ACK
            channel.basicAck(deliveryTag, false);

            log.info("文档解析任务处理完成: documentId={}", task.getDocumentId());

        } catch (Exception e) {
            log.error("文档解析任务处理失败", e);

            try {
                // 解析消息获取 documentId
                byte[] body = message.getBody();
                ParseTaskMessage task = objectMapper.readValue(body, ParseTaskMessage.class);

                // 更新文档状态为 FAILED
                updateDocumentStatus(task.getDocumentId(), "FAILED", e.getMessage());

            } catch (Exception ex) {
                log.error("更新文档失败状态失败", ex);
            }

            // 手动 NACK，进入死信队列
            try {
                channel.basicNack(deliveryTag, false, false);
            } catch (Exception e2) {
                log.error("NACK 失败", e2);
            }
        }
    }

    /**
     * 更新文档状态
     */
    private void updateDocumentStatus(Long documentId, String status, String errorMessage) {
        Document document = documentMapper.selectById(documentId);
        if (document != null) {
            document.setStatus(status);
            if (errorMessage != null) {
                document.setErrorMessage(errorMessage);
            }
            document.setUpdateTime(LocalDateTime.now());
            documentMapper.updateById(document);
        }
    }

    /**
     * 清洗文本
     */
    private String cleanText(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        // 去除多余空白字符
        return text.replaceAll("\\s+|\\n+|\\r+|\\t+", " ").trim();
    }

    /**
     * 保存切片
     */
    private void saveChunks(Long kbId, Long docId, List<String> chunks) {
        for (int i = 0; i < chunks.size(); i++) {
            KnowledgeChunk chunk = new KnowledgeChunk();
            chunk.setKbId(kbId);
            chunk.setDocId(docId);
            chunk.setContent(chunks.get(i));
            chunk.setChunkIndex(i);
            chunk.setCreateTime(LocalDateTime.now());
            knowledgeChunkMapper.insert(chunk);
        }

        // 更新文档和知识库的切片数量
        updateChunkCounts(kbId, docId, chunks.size());
    }

    /**
     * 更新切片数量统计
     */
    private void updateChunkCounts(Long kbId, Long docId, int chunkCount) {
        // 更新文档的切片数量
        Document document = documentMapper.selectById(docId);
        if (document != null) {
            document.setChunkCount(chunkCount);
            document.setUpdateTime(LocalDateTime.now());
            documentMapper.updateById(document);
        }

        // 更新知识库的切片数量
        KnowledgeBase knowledgeBase = knowledgeBaseMapper.selectById(kbId);
        if (knowledgeBase != null) {
            knowledgeBase.setChunkCount(knowledgeBase.getChunkCount() + chunkCount);
            knowledgeBase.setUpdateTime(LocalDateTime.now());
            knowledgeBaseMapper.updateById(knowledgeBase);
        }
    }

    /**
     * 发送向量化任务到 Kafka
     */
    private void sendVectorizeTasks(Long kbId, Long docId, List<String> chunks) {
        try {
            // 查询刚插入的 chunks，获取它们的 ID
            List<KnowledgeChunk> savedChunks = knowledgeChunkMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<KnowledgeChunk>()
                            .eq(KnowledgeChunk::getDocId, docId)
                            .orderByAsc(KnowledgeChunk::getChunkIndex)
            );

            for (int i = 0; i < savedChunks.size(); i++) {
                KnowledgeChunk chunk = savedChunks.get(i);

                VectorizeTaskMessage message = new VectorizeTaskMessage();
                message.setChunkId(chunk.getId());
                message.setKbId(kbId);
                message.setDocId(docId);
                message.setContent(chunk.getContent());
                message.setChunkIndex(chunk.getChunkIndex());

                String json = objectMapper.writeValueAsString(message);
                kafkaTemplate.send("vectorize-task", json);

                log.debug("发送向量化任务: chunkId={}", chunk.getId());
            }

            log.info("向量化任务发送完成: docId={}, taskCount={}", docId, savedChunks.size());

        } catch (Exception e) {
            log.error("发送向量化任务失败: docId={}", docId, e);
            // 不抛出异常，避免影响主流程
        }
    }
}

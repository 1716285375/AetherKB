package com.aetherkb.knowledgeservice.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.knowledgeservice.config.RabbitMQConfig;
import com.aetherkb.knowledgeservice.entity.Document;
import com.aetherkb.knowledgeservice.entity.KnowledgeBase;
import com.aetherkb.knowledgeservice.mapper.DocumentMapper;
import com.aetherkb.knowledgeservice.mapper.KnowledgeBaseMapper;
import com.aetherkb.knowledgeservice.mq.ParseTaskMessage;
import com.aetherkb.knowledgeservice.service.DocumentService;
import com.aetherkb.knowledgeservice.util.FileTypeUtils;
import com.aetherkb.knowledgeservice.vo.DocumentVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 文档服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private final DocumentMapper documentMapper;
    private final KnowledgeBaseMapper knowledgeBaseMapper;
    private final MinioClient minioClient;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${minio.bucket-name}")
    private String bucketName;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long uploadDocument(Long kbId, MultipartFile file, Long userId) {
        log.info("上传文档: kbId={}, fileName={}, userId={}", kbId, file.getOriginalFilename(), userId);

        // 1. 验证知识库是否存在
        KnowledgeBase knowledgeBase = knowledgeBaseMapper.selectById(kbId);
        if (knowledgeBase == null) {
            throw new BusinessException("知识库不存在");
        }

        // 2. 权限校验：只有所有者才能上传
        if (!knowledgeBase.getOwnerId().equals(userId)) {
            throw new BusinessException("无权在该知识库中上传文档");
        }

        // 3. 检查知识库状态
        if (knowledgeBase.getStatus() == 0) {
            throw new BusinessException("知识库已删除");
        }

        // 4. 验证文件类型
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !FileTypeUtils.isAllowedType(originalFilename)) {
            throw new BusinessException("不支持的文件类型");
        }

        // 5. 生成唯一文件名
        String uniqueFileName = FileTypeUtils.generateUniqueFileName(originalFilename);
        String filePath = "documents/" + kbId + "/" + uniqueFileName;

        try {
            // 6. 上传文件到 MinIO
            InputStream inputStream = file.getInputStream();
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(filePath)
                            .stream(inputStream, file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );
            inputStream.close();

            log.info("文件上传到 MinIO 成功: {}", filePath);

            // 7. 创建文档记录
            Document document = new Document();
            document.setKbId(kbId);
            document.setName(originalFilename);
            document.setFilePath(filePath);
            document.setFileSize(file.getSize());
            document.setFileType(FileTypeUtils.getExtension(originalFilename));
            document.setStatus("PENDING"); // 待处理
            document.setUploadedBy(userId);
            document.setChunkCount(0);
            document.setCreateTime(LocalDateTime.now());
            document.setUpdateTime(LocalDateTime.now());

            documentMapper.insert(document);

            // 8. 更新知识库文档数量
            knowledgeBase.setDocCount(knowledgeBase.getDocCount() + 1);
            knowledgeBase.setUpdateTime(LocalDateTime.now());
            knowledgeBaseMapper.updateById(knowledgeBase);

            // 9. 发送 RabbitMQ 消息，触发文档解析
            sendParseTask(document);

            log.info("文档上传成功: id={}", document.getId());
            return document.getId();

        } catch (Exception e) {
            log.error("文档上传失败", e);
            throw new BusinessException("文档上传失败: " + e.getMessage());
        }
    }

    @Override
    public DocumentVO getDocumentDetail(Long id, Long userId) {
        log.info("查询文档详情: id={}, userId={}", id, userId);

        // 查询文档
        Document document = documentMapper.selectById(id);
        if (document == null) {
            throw new BusinessException("文档不存在");
        }

        // 权限校验：查询知识库的所有者
        KnowledgeBase knowledgeBase = knowledgeBaseMapper.selectById(document.getKbId());
        if (knowledgeBase == null) {
            throw new BusinessException("所属知识库不存在");
        }

        // 只有所有者或公开知识库的成员才能查看
        if (!knowledgeBase.getOwnerId().equals(userId) && knowledgeBase.getVisibility() == 0) {
            throw new BusinessException("无权查看该文档");
        }

        // 转换为 VO
        DocumentVO vo = new DocumentVO();
        BeanUtils.copyProperties(document, vo);

        return vo;
    }

    @Override
    public List<DocumentVO> listDocuments(Long kbId, Long userId) {
        log.info("查询文档列表: kbId={}, userId={}", kbId, userId);

        // 验证知识库是否存在
        KnowledgeBase knowledgeBase = knowledgeBaseMapper.selectById(kbId);
        if (knowledgeBase == null) {
            throw new BusinessException("知识库不存在");
        }

        // 权限校验
        if (!knowledgeBase.getOwnerId().equals(userId) && knowledgeBase.getVisibility() == 0) {
            throw new BusinessException("无权查看该知识库的文档");
        }

        // 查询文档列表（排除已删除的）
        LambdaQueryWrapper<Document> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Document::getKbId, kbId)
                .ne(Document::getStatus, "DELETED")
                .orderByDesc(Document::getCreateTime);

        List<Document> documents = documentMapper.selectList(wrapper);

        // 转换为 VO
        return documents.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteDocument(Long id, Long userId) {
        log.info("删除文档: id={}, userId={}", id, userId);

        // 查询文档
        Document document = documentMapper.selectById(id);
        if (document == null) {
            throw new BusinessException("文档不存在");
        }

        // 权限校验：查询知识库的所有者
        KnowledgeBase knowledgeBase = knowledgeBaseMapper.selectById(document.getKbId());
        if (knowledgeBase == null) {
            throw new BusinessException("所属知识库不存在");
        }

        // 只有所有者才能删除
        if (!knowledgeBase.getOwnerId().equals(userId)) {
            throw new BusinessException("无权删除该文档");
        }

        // 软删除：更新状态
        document.setStatus("DELETED");
        document.setUpdateTime(LocalDateTime.now());
        documentMapper.updateById(document);

        // 更新知识库文档数量
        if (knowledgeBase.getDocCount() > 0) {
            knowledgeBase.setDocCount(knowledgeBase.getDocCount() - 1);
            knowledgeBase.setUpdateTime(LocalDateTime.now());
            knowledgeBaseMapper.updateById(knowledgeBase);
        }

        log.info("文档删除成功: id={}", id);
        return true;
    }

    /**
     * 转换为 VO
     */
    private DocumentVO convertToVO(Document document) {
        DocumentVO vo = new DocumentVO();
        BeanUtils.copyProperties(document, vo);
        return vo;
    }

    /**
     * 发送解析任务到 RabbitMQ
     */
    private void sendParseTask(Document document) {
        try {
            ParseTaskMessage message = new ParseTaskMessage();
            message.setDocumentId(document.getId());
            message.setFilePath(document.getFilePath());
            message.setFileType(document.getFileType());
            message.setKbId(document.getKbId());

            String json = objectMapper.writeValueAsString(message);
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.DOC_EXCHANGE,
                    RabbitMQConfig.DOC_PARSE_ROUTING_KEY,
                    json
            );

            log.info("发送解析任务成功: documentId={}", document.getId());
        } catch (Exception e) {
            log.error("发送解析任务失败: documentId={}", document.getId(), e);
            // 不抛出异常，避免影响上传流程
        }
    }
}

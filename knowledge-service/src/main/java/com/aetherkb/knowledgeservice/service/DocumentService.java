package com.aetherkb.knowledgeservice.service;

import com.aetherkb.knowledgeservice.vo.DocumentVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文档服务接口
 */
public interface DocumentService {

    /**
     * 上传文档
     *
     * @param kbId   知识库 ID
     * @param file   文件
     * @param userId 用户 ID
     * @return 文档 ID
     */
    Long uploadDocument(Long kbId, MultipartFile file, Long userId);

    /**
     * 查询文档详情
     *
     * @param id     文档 ID
     * @param userId 用户 ID
     * @return 文档详情
     */
    DocumentVO getDocumentDetail(Long id, Long userId);

    /**
     * 查询文档列表
     *
     * @param kbId   知识库 ID
     * @param userId 用户 ID
     * @return 文档列表
     */
    List<DocumentVO> listDocuments(Long kbId, Long userId);

    /**
     * 删除文档
     *
     * @param id     文档 ID
     * @param userId 用户 ID
     * @return 是否成功
     */
    boolean deleteDocument(Long id, Long userId);
}

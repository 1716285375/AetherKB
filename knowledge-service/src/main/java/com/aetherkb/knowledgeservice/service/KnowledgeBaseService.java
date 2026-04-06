package com.aetherkb.knowledgeservice.service;

import com.aetherkb.knowledgeservice.dto.CreateKBRequest;
import com.aetherkb.knowledgeservice.vo.KnowledgeBaseDetailVO;
import com.aetherkb.knowledgeservice.vo.KnowledgeBaseVO;

import java.util.List;

/**
 * 知识库服务接口
 */
public interface KnowledgeBaseService {

    /**
     * 创建知识库
     *
     * @param request 创建请求
     * @param userId  用户 ID
     * @return 知识库 ID
     */
    Long createKnowledgeBase(CreateKBRequest request, Long userId);

    /**
     * 查询知识库列表
     *
     * @param userId     用户 ID
     * @param publicOnly 是否只查询公开的
     * @return 知识库列表
     */
    List<KnowledgeBaseVO> listKnowledgeBases(Long userId, boolean publicOnly);

    /**
     * 查询知识库详情
     *
     * @param id     知识库 ID
     * @param userId 用户 ID
     * @return 知识库详情
     */
    KnowledgeBaseDetailVO getKnowledgeBaseDetail(Long id, Long userId);

    /**
     * 删除知识库
     *
     * @param id     知识库 ID
     * @param userId 用户 ID
     * @return 是否成功
     */
    boolean deleteKnowledgeBase(Long id, Long userId);
}

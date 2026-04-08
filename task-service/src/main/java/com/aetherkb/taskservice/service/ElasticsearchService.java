package com.aetherkb.taskservice.service;

import com.aetherkb.taskservice.entity.VectorDocument;

import java.util.List;

/**
 * Elasticsearch 服务接口
 */
public interface ElasticsearchService {
    
    /**
     * 保存向量文档
     *
     * @param document 向量文档
     * @return ES 文档 ID
     */
    String save(VectorDocument document);
    
    /**
     * 批量保存
     *
     * @param documents 向量文档列表
     */
    void batchSave(List<VectorDocument> documents);
    
    /**
     * 根据 chunkId 删除
     *
     * @param chunkId 切片 ID
     */
    void deleteByChunkId(Long chunkId);
    
    /**
     * 根据 docId 删除
     *
     * @param docId 文档 ID
     */
    void deleteByDocId(Long docId);
}

package com.aetherkb.taskservice.service;

import java.util.List;

/**
 * Embedding 服务接口
 */
public interface EmbeddingService {
    
    /**
     * 获取单条文本的向量
     *
     * @param text 文本内容
     * @return 向量表示
     */
    List<Float> getEmbedding(String text);
}

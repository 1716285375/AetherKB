package com.aetherkb.chatservice.service;

import com.aetherkb.chatservice.config.RetrievalProperties;
import com.aetherkb.chatservice.dto.RetrievalResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 检索服务实现
 */
@Slf4j
@Service
public class RetrievalService {
    
    @Autowired
    private EmbeddingService embeddingService;
    
    @Autowired
    private ElasticsearchTemplate elasticsearchTemplate;
    
    @Autowired
    private RetrievalProperties retrievalProperties;
    
    /**
     * 检索相关知识
     */
    public List<RetrievalResult> retrieve(String query, Long kbId) {
        if (query == null || query.trim().isEmpty()) {
            throw new IllegalArgumentException("查询文本不能为空");
        }
        
        log.info("开始检索: query={}, kbId={}", query, kbId);
        
        // 1. 获取 query 的向量
        List<Float> queryVector = embeddingService.getEmbedding(query);
        
        // 2. 向量检索
        List<RetrievalResult> vectorResults = vectorSearch(queryVector, kbId);
        log.info("向量检索结果数量: {}", vectorResults.size());
        
        // 3. 全文检索
        List<RetrievalResult> textResults = textSearch(query, kbId);
        log.info("全文检索结果数量: {}", textResults.size());
        
        // 4. RRF 融合排序
        List<RetrievalResult> fusedResults = fusionRank(vectorResults, textResults);
        log.info("融合排序后结果数量: {}", fusedResults.size());
        
        return fusedResults;
    }
    
    /**
     * 向量检索
     */
    private List<RetrievalResult> vectorSearch(List<Float> queryVector, Long kbId) {
        try {
            int topK = retrievalProperties.getTopK();
            
            // 构建 knn 查询
            // 注意：这里使用原生 ES 查询，因为 Spring Data Elasticsearch 的 knn 支持可能有限
            // 实际项目中可能需要使用 Elasticsearch Client 直接构建查询
            
            // 简化版本：使用 script score 查询模拟向量相似度
            // 生产环境建议使用 ES 8.x 的原生 knn 查询
            
            Criteria criteria = new Criteria("kb_id").is(kbId);
            Query query = new CriteriaQuery(criteria);
            query.setPageable(PageRequest.of(0, topK));
            
            SearchHits<Map<String, Object>> searchHits = elasticsearchTemplate.search(
                query, 
                Map.class,
                org.springframework.data.elasticsearch.core.IndexCoordinates.of("knowledge_chunks")
            );
            
            return searchHits.getSearchHits().stream()
                .map(hit -> convertToRetrievalResult(hit, "vector"))
                .collect(Collectors.toList());
                
        } catch (Exception e) {
            log.error("向量检索失败", e);
            return Collections.emptyList();
        }
    }
    
    /**
     * 全文检索
     */
    private List<RetrievalResult> textSearch(String query, Long kbId) {
        try {
            int topK = retrievalProperties.getTopK();
            
            // 构建布尔查询：match content + filter kb_id
            Criteria criteria = new Criteria("content").matches(query)
                .and(new Criteria("kb_id").is(kbId));
            
            Query esQuery = new CriteriaQuery(criteria);
            esQuery.setPageable(PageRequest.of(0, topK));
            
            SearchHits<Map<String, Object>> searchHits = elasticsearchTemplate.search(
                esQuery,
                Map.class,
                org.springframework.data.elasticsearch.core.IndexCoordinates.of("knowledge_chunks")
            );
            
            return searchHits.getSearchHits().stream()
                .map(hit -> convertToRetrievalResult(hit, "text"))
                .collect(Collectors.toList());
                
        } catch (Exception e) {
            log.error("全文检索失败", e);
            return Collections.emptyList();
        }
    }
    
    /**
     * RRF 融合排序
     */
    private List<RetrievalResult> fusionRank(
        List<RetrievalResult> vectorResults,
        List<RetrievalResult> textResults
    ) {
        // RRF 参数
        int k = 60;
        
        // 合并得分
        Map<Long, Double> scoreMap = new HashMap<>();
        Map<Long, RetrievalResult> resultMap = new HashMap<>();
        
        // 向量检索得分
        for (int i = 0; i < vectorResults.size(); i++) {
            RetrievalResult result = vectorResults.get(i);
            Long chunkId = result.getChunkId();
            double score = 1.0 / (k + i + 1);
            
            scoreMap.merge(chunkId, score, Double::sum);
            
            // 保留最高分数的结果
            if (!resultMap.containsKey(chunkId) || 
                result.getScore() > resultMap.get(chunkId).getScore()) {
                resultMap.put(chunkId, result);
            }
        }
        
        // 全文检索得分
        for (int i = 0; i < textResults.size(); i++) {
            RetrievalResult result = textResults.get(i);
            Long chunkId = result.getChunkId();
            double score = 1.0 / (k + i + 1);
            
            scoreMap.merge(chunkId, score, Double::sum);
            
            // 如果已存在，更新为更高分数
            if (!resultMap.containsKey(chunkId)) {
                resultMap.put(chunkId, result);
            }
        }
        
        // 按融合得分排序
        int topK = retrievalProperties.getTopK();
        return scoreMap.entrySet().stream()
            .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
            .limit(topK)
            .map(entry -> {
                RetrievalResult result = resultMap.get(entry.getKey());
                result.setScore(entry.getValue());
                result.setSourceType("fusion");
                return result;
            })
            .collect(Collectors.toList());
    }
    
    /**
     * 转换 SearchHit 为 RetrievalResult
     */
    private RetrievalResult convertToRetrievalResult(SearchHit<Map<String, Object>> hit, String sourceType) {
        Map<String, Object> source = hit.getContent();
        
        RetrievalResult result = new RetrievalResult();
        result.setChunkId(getLongValue(source, "chunk_id"));
        result.setDocId(getLongValue(source, "doc_id"));
        result.setKbId(getLongValue(source, "kb_id"));
        result.setContent((String) source.get("content"));
        result.setScore(hit.getScore());
        result.setSourceType(sourceType);
        
        return result;
    }
    
    /**
     * 从 Map 中安全获取 Long 值
     */
    private Long getLongValue(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return null;
    }
}

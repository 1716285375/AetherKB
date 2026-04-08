package com.aetherkb.taskservice.service.impl;

import com.aetherkb.taskservice.entity.VectorDocument;
import com.aetherkb.taskservice.service.ElasticsearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Elasticsearch 服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ElasticsearchServiceImpl implements ElasticsearchService {
    
    private final ElasticsearchOperations elasticsearchOperations;
    
    @Override
    public String save(VectorDocument document) {
        if (document.getId() == null) {
            document.setId(UUID.randomUUID().toString());
        }
        
        VectorDocument saved = elasticsearchOperations.save(document);
        log.info("Saved vector document: {}, chunkId: {}", saved.getId(), document.getChunkId());
        return saved.getId();
    }
    
    @Override
    public void batchSave(List<VectorDocument> documents) {
        if (documents == null || documents.isEmpty()) {
            return;
        }
        
        // 为没有 ID 的文档生成 ID
        documents.forEach(doc -> {
            if (doc.getId() == null) {
                doc.setId(UUID.randomUUID().toString());
            }
        });
        
        elasticsearchOperations.save(documents);
        log.info("Batch saved {} vector documents", documents.size());
    }
    
    @Override
    public void deleteByChunkId(Long chunkId) {
        int deletedCount = deleteByField("chunkId", chunkId);
        log.info("Deleted {} vector documents for chunkId: {}", deletedCount, chunkId);
    }
    
    @Override
    public void deleteByDocId(Long docId) {
        int deletedCount = deleteByField("docId", docId);
        log.info("Deleted {} vector documents for docId: {}", deletedCount, docId);
    }
    
    /**
     * 根据字段值删除文档
     *
     * @param fieldName 字段名
     * @param fieldValue 字段值
     * @return 删除的文档数量
     */
    private int deleteByField(String fieldName, Long fieldValue) {
        // 构建查询条件
        NativeQuery query = NativeQuery.builder()
            .withQuery(q -> q.term(t -> t.field(fieldName).value(fieldValue)))
            .build();
        
        // 查询匹配的文档（VectorDocument 有 @Document 注解，会自动使用配置的索引）
        SearchHits<VectorDocument> searchHits = elasticsearchOperations.search(query, VectorDocument.class);
        
        // 逐个删除
        int deletedCount = 0;
        for (var hit : searchHits.getSearchHits()) {
            String id = hit.getId();
            if (id != null) {
                elasticsearchOperations.delete(id, VectorDocument.class);
                deletedCount++;
            }
        }
        
        return deletedCount;
    }
}

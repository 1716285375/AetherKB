package com.aetherkb.task.service.impl;

import com.aetherkb.task.entity.VectorDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.SearchHitsImpl;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * ElasticsearchService 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ElasticsearchService 单元测试")
class ElasticsearchServiceImplTest {
    
    @Mock
    private ElasticsearchOperations elasticsearchOperations;
    
    @InjectMocks
    private ElasticsearchServiceImpl elasticsearchService;
    
    private VectorDocument testDocument;
    
    @BeforeEach
    void setUp() {
        testDocument = new VectorDocument();
        testDocument.setKbId(1L);
        testDocument.setDocId(100L);
        testDocument.setChunkId(1000L);
        testDocument.setContent("测试内容");
        testDocument.setVector(Arrays.asList(0.1f, 0.2f, 0.3f));
    }
    
    @Test
    @DisplayName("保存文档时自动生成ID")
    void testSaveWithGeneratedId() {
        // Given
        when(elasticsearchOperations.save(any(VectorDocument.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        
        // When
        String id = elasticsearchService.save(testDocument);
        
        // Then
        assertThat(id).isNotNull();
        assertThat(testDocument.getId()).isEqualTo(id);
        verify(elasticsearchOperations).save(testDocument);
    }
    
    @Test
    @DisplayName("保存已存在ID的文档")
    void testSaveWithExistingId() {
        // Given
        testDocument.setId("existing-id");
        when(elasticsearchOperations.save(testDocument)).thenReturn(testDocument);
        
        // When
        String id = elasticsearchService.save(testDocument);
        
        // Then
        assertThat(id).isEqualTo("existing-id");
        verify(elasticsearchOperations).save(testDocument);
    }
    
    @Test
    @DisplayName("批量保存文档")
    void testBatchSave() {
        // Given
        List<VectorDocument> documents = Arrays.asList(
            createDocument(1L),
            createDocument(2L),
            createDocument(3L)
        );
        
        // When
        elasticsearchService.batchSave(documents);
        
        // Then
        verify(elasticsearchOperations).save(documents);
        assertThat(documents).allMatch(doc -> doc.getId() != null);
    }
    
    @Test
    @DisplayName("批量保存空列表")
    void testBatchSaveEmptyList() {
        // When
        elasticsearchService.batchSave(Collections.emptyList());
        
        // Then
        verify(elasticsearchOperations, never()).save(anyList());
    }
    
    @Test
    @DisplayName("批量保存null列表")
    void testBatchSaveNullList() {
        // When
        elasticsearchService.batchSave(null);
        
        // Then
        verify(elasticsearchOperations, never()).save(anyList());
    }
    
    @Test
    @DisplayName("根据chunkId删除文档")
    void testDeleteByChunkId() {
        // Given
        Long chunkId = 1000L;
        SearchHits<VectorDocument> searchHits = createMockSearchHits(2);
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(VectorDocument.class)))
            .thenReturn(searchHits);
        
        // When
        elasticsearchService.deleteByChunkId(chunkId);
        
        // Then
        verify(elasticsearchOperations).search(any(NativeQuery.class), eq(VectorDocument.class));
        verify(elasticsearchOperations, times(2)).delete(anyString(), eq(VectorDocument.class));
    }
    
    @Test
    @DisplayName("根据docId删除文档")
    void testDeleteByDocId() {
        // Given
        Long docId = 100L;
        SearchHits<VectorDocument> searchHits = createMockSearchHits(1);
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(VectorDocument.class)))
            .thenReturn(searchHits);
        
        // When
        elasticsearchService.deleteByDocId(docId);
        
        // Then
        verify(elasticsearchOperations).search(any(NativeQuery.class), eq(VectorDocument.class));
        verify(elasticsearchOperations).delete(anyString(), eq(VectorDocument.class));
    }
    
    @Test
    @DisplayName("删除不存在的文档")
    void testDeleteNonExistentDocument() {
        // Given
        SearchHits<VectorDocument> emptySearchHits = createMockSearchHits(0);
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(VectorDocument.class)))
            .thenReturn(emptySearchHits);
        
        // When
        elasticsearchService.deleteByChunkId(999L);
        
        // Then
        verify(elasticsearchOperations, never()).delete(anyString(), eq(VectorDocument.class));
    }
    
    // 辅助方法
    private VectorDocument createDocument(Long chunkId) {
        VectorDocument doc = new VectorDocument();
        doc.setChunkId(chunkId);
        doc.setContent("content " + chunkId);
        return doc;
    }
    
    @SuppressWarnings("unchecked")
    private SearchHits<VectorDocument> createMockSearchHits(int count) {
        List<SearchHit<VectorDocument>> hits = Collections.emptyList();
        return new SearchHitsImpl<>(count, null, null, null, hits, null, null, null, null, null);
    }
}

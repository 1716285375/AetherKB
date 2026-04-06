package com.aetherkb.chatservice.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.util.List;
import java.util.Map;

/**
 * Elasticsearch 向量文档
 */
@Data
@Document(indexName = "knowledge_chunks")
public class VectorDocument {
    
    @Id
    private String id;
    
    /**
     * 知识库 ID
     */
    @Field(name = "kb_id", type = FieldType.Long)
    private Long kbId;
    
    /**
     * 文档 ID
     */
    @Field(name = "doc_id", type = FieldType.Long)
    private Long docId;
    
    /**
     * 切片 ID
     */
    @Field(name = "chunk_id", type = FieldType.Long)
    private Long chunkId;
    
    /**
     * 内容
     */
    @Field(type = FieldType.Text)
    private String content;
    
    /**
     * 向量
     */
    @Field(name = "vector", type = FieldType.Dense_Vector, dims = 768)
    private List<Float> vector;
    
    /**
     * 元数据
     */
    @Field(type = FieldType.Object)
    private Map<String, Object> metadata;
}

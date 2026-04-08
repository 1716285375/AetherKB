package com.aetherkb.taskservice.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 向量文档实体（Elasticsearch）
 */
@Data
@Document(indexName = "vector_document")
public class VectorDocument {
    
    @Id
    private String id;
    
    @Field(type = FieldType.Long)
    private Long kbId;
    
    @Field(type = FieldType.Long)
    private Long docId;
    
    @Field(type = FieldType.Long)
    private Long chunkId;
    
    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    private String content;
    
    @Field(type = FieldType.Dense_Vector, dims = 768)
    private List<Float> vector;
    
    @Field(type = FieldType.Object)
    private Map<String, Object> metadata;
    
    @Field(type = FieldType.Date)
    private LocalDateTime createTime;
}

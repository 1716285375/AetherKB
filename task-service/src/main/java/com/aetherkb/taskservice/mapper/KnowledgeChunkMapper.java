package com.aetherkb.taskservice.mapper;

import com.aetherkb.taskservice.entity.KnowledgeChunk;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface KnowledgeChunkMapper extends BaseMapper<KnowledgeChunk> {
    
    @Update("UPDATE knowledge_chunk SET vector_id = #{vectorId} WHERE id = #{chunkId}")
    int updateVectorId(Long chunkId, String vectorId);
}

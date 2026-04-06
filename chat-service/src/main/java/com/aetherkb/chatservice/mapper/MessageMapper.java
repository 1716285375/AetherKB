package com.aetherkb.chatservice.mapper;

import com.aetherkb.chatservice.entity.Message;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 消息 Mapper
 */
@Mapper
public interface MessageMapper extends BaseMapper<Message> {
    
    /**
     * 查询最近的 messages
     */
    @Select("SELECT * FROM message WHERE conversation_id = #{conversationId} ORDER BY create_time DESC LIMIT #{limit}")
    List<Message> selectRecentMessages(@Param("conversationId") Long conversationId, @Param("limit") int limit);
}

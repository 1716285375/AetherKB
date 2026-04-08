package com.aetherkb.conversationservice.mapper;

import com.aetherkb.conversationservice.entity.Message;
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
     * 查询会话的最近 N 条消息
     */
    @Select("SELECT * FROM message WHERE conversation_id = #{conversationId} AND status = 1 ORDER BY sequence_no DESC LIMIT #{limit}")
    List<Message> selectRecentMessages(@Param("conversationId") Long conversationId,
                                       @Param("limit") Integer limit);

    /**
     * 查询会话的最大序号
     */
    @Select("SELECT COALESCE(MAX(sequence_no), 0) FROM message WHERE conversation_id = #{conversationId} AND status = 1")
    Integer selectMaxSequenceNo(@Param("conversationId") Long conversationId);

    /**
     * 查询会话的消息列表（按序号正序）
     */
    @Select("SELECT * FROM message WHERE conversation_id = #{conversationId} AND status = 1 ORDER BY sequence_no ASC")
    List<Message> selectMessagesByConversationId(@Param("conversationId") Long conversationId);
}

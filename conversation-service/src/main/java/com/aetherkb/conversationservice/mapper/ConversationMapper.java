package com.aetherkb.conversationservice.mapper;

import com.aetherkb.conversationservice.entity.Conversation;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 会话 Mapper
 */
@Mapper
public interface ConversationMapper extends BaseMapper<Conversation> {

    /**
     * 更新会话的最后一条消息
     */
    @Update("UPDATE conversation SET last_message = #{lastMessage}, update_time = NOW() WHERE id = #{conversationId}")
    int updateLastMessage(@Param("conversationId") Long conversationId,
                          @Param("lastMessage") String lastMessage);

    /**
     * 增加会话消息计数
     */
    @Update("UPDATE conversation SET message_count = message_count + 1, update_time = NOW() WHERE id = #{conversationId}")
    int increaseMessageCount(@Param("conversationId") Long conversationId);

    /**
     * 查询用户的会话列表
     */
    @Select("SELECT * FROM conversation WHERE user_id = #{userId} AND status = 1 ORDER BY update_time DESC LIMIT #{limit}")
    List<Conversation> selectUserConversations(@Param("userId") Long userId,
                                               @Param("limit") Integer limit);
}

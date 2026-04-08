package com.aetherkb.conversationservice.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.enums.ErrorCodeEnum;
import com.aetherkb.conversationservice.dto.CreateConversationRequest;
import com.aetherkb.conversationservice.entity.Conversation;
import com.aetherkb.conversationservice.mapper.ConversationMapper;
import com.aetherkb.conversationservice.service.IConversationService;
import com.aetherkb.conversationservice.vo.ConversationDetailVO;
import com.aetherkb.conversationservice.vo.ConversationVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 会话服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements IConversationService {

    private final ConversationMapper conversationMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createConversation(Long userId, CreateConversationRequest request) {
        log.info("创建会话, userId: {}, kbId: {}", userId, request.getKbId());

        Conversation conversation = new Conversation();
        conversation.setUserId(userId);
        conversation.setKbId(request.getKbId());
        conversation.setTitle(request.getTitle());
        conversation.setMessageCount(0);
        conversation.setStatus(1);
        conversation.setCreateTime(LocalDateTime.now());
        conversation.setUpdateTime(LocalDateTime.now());

        conversationMapper.insert(conversation);

        log.info("会话创建成功, conversationId: {}", conversation.getId());
        return conversation.getId();
    }

    @Override
    public List<ConversationVO> listConversations(Long userId) {
        log.info("查询会话列表, userId: {}", userId);

        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getUserId, userId)
                .eq(Conversation::getStatus, 1)
                .orderByDesc(Conversation::getUpdateTime);

        List<Conversation> conversations = conversationMapper.selectList(wrapper);

        return conversations.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    public ConversationDetailVO getConversationDetail(Long userId, Long conversationId) {
        log.info("查询会话详情, userId: {}, conversationId: {}", userId, conversationId);

        if (!validateOwnership(userId, conversationId)) {
            throw new BusinessException(ErrorCodeEnum.FORBIDDEN, "无权访问该会话");
        }

        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(ErrorCodeEnum.NOT_FOUND, "会话不存在");
        }

        return convertToDetailVO(conversation);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteConversation(Long userId, Long conversationId) {
        log.info("删除会话, userId: {}, conversationId: {}", userId, conversationId);

        if (!validateOwnership(userId, conversationId)) {
            throw new BusinessException(ErrorCodeEnum.FORBIDDEN, "无权删除该会话");
        }

        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setStatus(0);
        conversation.setUpdateTime(LocalDateTime.now());

        conversationMapper.updateById(conversation);

        log.info("会话删除成功, conversationId: {}", conversationId);
    }

    @Override
    public void updateLastMessage(Long conversationId, String lastMessage) {
        log.debug("更新会话最后消息, conversationId: {}", conversationId);
        conversationMapper.updateLastMessage(conversationId, lastMessage);
    }

    @Override
    public void increaseMessageCount(Long conversationId) {
        log.debug("增加会话消息计数, conversationId: {}", conversationId);
        conversationMapper.increaseMessageCount(conversationId);
    }

    @Override
    public boolean validateOwnership(Long userId, Long conversationId) {
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getId, conversationId)
                .eq(Conversation::getUserId, userId)
                .eq(Conversation::getStatus, 1);

        return conversationMapper.selectCount(wrapper) > 0;
    }

    private ConversationVO convertToVO(Conversation conversation) {
        ConversationVO vo = new ConversationVO();
        vo.setId(conversation.getId());
        vo.setKbId(conversation.getKbId());
        vo.setTitle(conversation.getTitle());
        vo.setLastMessage(conversation.getLastMessage());
        vo.setMessageCount(conversation.getMessageCount());
        vo.setCreateTime(conversation.getCreateTime());
        vo.setUpdateTime(conversation.getUpdateTime());
        return vo;
    }

    private ConversationDetailVO convertToDetailVO(Conversation conversation) {
        ConversationDetailVO vo = new ConversationDetailVO();
        vo.setId(conversation.getId());
        vo.setUserId(conversation.getUserId());
        vo.setKbId(conversation.getKbId());
        vo.setTitle(conversation.getTitle());
        vo.setMessageCount(conversation.getMessageCount());
        vo.setCreateTime(conversation.getCreateTime());
        vo.setUpdateTime(conversation.getUpdateTime());
        return vo;
    }
}

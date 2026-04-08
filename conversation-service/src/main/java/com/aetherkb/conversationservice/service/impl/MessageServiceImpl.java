package com.aetherkb.conversationservice.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.enums.ErrorCodeEnum;
import com.aetherkb.conversationservice.dto.SaveMessageRequest;
import com.aetherkb.conversationservice.entity.Message;
import com.aetherkb.conversationservice.mapper.MessageMapper;
import com.aetherkb.conversationservice.service.IContextService;
import com.aetherkb.conversationservice.service.IConversationService;
import com.aetherkb.conversationservice.service.IMessageService;
import com.aetherkb.conversationservice.vo.ContextVO;
import com.aetherkb.conversationservice.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 消息服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements IMessageService {

    private final MessageMapper messageMapper;
    private final IConversationService conversationService;
    private final IContextService contextService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMessage(Long userId, SaveMessageRequest request) {
        log.info("保存消息, userId: {}, conversationId: {}, role: {}",
                userId, request.getConversationId(), request.getRole());

        if (!conversationService.validateOwnership(userId, request.getConversationId())) {
            throw new BusinessException(ErrorCodeEnum.FORBIDDEN, "无权访问该会话");
        }

        Integer sequenceNo = messageMapper.selectMaxSequenceNo(request.getConversationId()) + 1;

        Message message = new Message();
        message.setConversationId(request.getConversationId());
        message.setRole(request.getRole());
        message.setContent(request.getContent());
        message.setSequenceNo(sequenceNo);
        message.setTokenCount(request.getTokenCount());
        message.setStatus(1);
        message.setCreateTime(LocalDateTime.now());

        messageMapper.insert(message);

        String lastMessage = request.getContent().length() > 100
                ? request.getContent().substring(0, 100) + "..."
                : request.getContent();
        conversationService.updateLastMessage(request.getConversationId(), lastMessage);
        conversationService.increaseMessageCount(request.getConversationId());

        contextService.refreshContextCache(request.getConversationId());

        log.info("消息保存成功, messageId: {}", message.getId());
    }

    @Override
    public List<MessageVO> listMessages(Long userId, Long conversationId) {
        log.info("查询消息历史, userId: {}, conversationId: {}", userId, conversationId);

        if (!conversationService.validateOwnership(userId, conversationId)) {
            throw new BusinessException(ErrorCodeEnum.FORBIDDEN, "无权访问该会话");
        }

        List<Message> messages = messageMapper.selectMessagesByConversationId(conversationId);

        return messages.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    public List<ContextVO> getRecentContext(Long userId, Long conversationId, Integer limit) {
        log.info("获取最近上下文, userId: {}, conversationId: {}, limit: {}",
                userId, conversationId, limit);

        if (!conversationService.validateOwnership(userId, conversationId)) {
            throw new BusinessException(ErrorCodeEnum.FORBIDDEN, "无权访问该会话");
        }

        return contextService.getConversationContext(userId, conversationId, limit);
    }

    private MessageVO convertToVO(Message message) {
        MessageVO vo = new MessageVO();
        vo.setId(message.getId());
        vo.setConversationId(message.getConversationId());
        vo.setRole(message.getRole());
        vo.setContent(message.getContent());
        vo.setSequenceNo(message.getSequenceNo());
        vo.setCreateTime(message.getCreateTime());
        return vo;
    }
}

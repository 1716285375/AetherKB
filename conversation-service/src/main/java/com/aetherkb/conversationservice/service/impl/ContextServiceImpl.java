package com.aetherkb.conversationservice.service.impl;

import com.aetherkb.conversationservice.entity.Message;
import com.aetherkb.conversationservice.mapper.MessageMapper;
import com.aetherkb.conversationservice.service.IContextService;
import com.aetherkb.conversationservice.vo.ContextVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 上下文服务实现（带 Redis 缓存）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContextServiceImpl implements IContextService {

    private final MessageMapper messageMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String CONTEXT_CACHE_KEY_PREFIX = "conversation:context:";
    private static final int CACHE_TTL_MINUTES = 30;
    private static final int DEFAULT_CONTEXT_LIMIT = 20;

    @Override
    public List<ContextVO> getConversationContext(Long userId, Long conversationId, Integer limit) {
        if (limit == null || limit <= 0) {
            limit = DEFAULT_CONTEXT_LIMIT;
        }

        String cacheKey = CONTEXT_CACHE_KEY_PREFIX + conversationId;

        // 尝试从 Redis 获取
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                log.debug("上下文缓存命中, conversationId: {}", conversationId);
                return objectMapper.readValue(cached, new TypeReference<List<ContextVO>>() {});
            }
        } catch (JsonProcessingException e) {
            log.warn("解析缓存失败, conversationId: {}", conversationId, e);
        }

        // 从数据库查询
        log.debug("上下文缓存未命中，查询数据库, conversationId: {}", conversationId);
        List<Message> messages = messageMapper.selectRecentMessages(conversationId, limit);

        // 反转列表，使其按时间正序排列
        Collections.reverse(messages);

        List<ContextVO> contexts = messages.stream()
                .map(msg -> new ContextVO(msg.getRole(), msg.getContent()))
                .collect(Collectors.toList());

        // 写入缓存
        try {
            String json = objectMapper.writeValueAsString(contexts);
            redisTemplate.opsForValue().set(cacheKey, json, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        } catch (JsonProcessingException e) {
            log.warn("序列化上下文失败, conversationId: {}", conversationId, e);
        }

        return contexts;
    }

    @Override
    public void refreshContextCache(Long conversationId) {
        String cacheKey = CONTEXT_CACHE_KEY_PREFIX + conversationId;
        redisTemplate.delete(cacheKey);
        log.debug("上下文缓存已失效, conversationId: {}", conversationId);
    }
}

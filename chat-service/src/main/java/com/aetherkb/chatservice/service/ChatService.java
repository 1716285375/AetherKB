package com.aetherkb.chatservice.service;

import com.aetherkb.chatservice.config.RetrievalProperties;
import com.aetherkb.chatservice.dto.*;
import com.aetherkb.chatservice.vo.ContextVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 聊天服务实现（已接入 conversation-service）
 */
@Slf4j
@Service
public class ChatService {
    
    @Autowired
    private RetrievalService retrievalService;
    
    @Autowired
    private LlmService llmService;
    
    @Autowired
    private EmbeddingService embeddingService;
    
    @Autowired
    private ConversationManager conversationManager;
    
    @Autowired
    private RetrievalProperties retrievalProperties;
    
    /**
     * 同步问答
     */
    public ChatResponse chat(ChatRequest request, Long userId) {
        log.info("处理问答请求: userId={}, kbId={}, message={}", userId, request.getKbId(), request.getMessage());
        
        // 1. 校验请求参数
        validateRequest(request);
        
        // 2. 获取或创建会话（远程调用 conversation-service）
        Long conversationId = conversationManager.getOrCreateConversation(userId, request.getKbId());
        
        // 3. 保存用户消息（远程调用）
        conversationManager.saveUserMessage(userId, conversationId, request.getMessage());
        
        // 4. 检索相关知识
        List<RetrievalResult> results = retrievalService.retrieve(
            request.getMessage(), 
            request.getKbId()
        );
        
        // 5. 获取历史上下文（远程调用）
        List<ContextVO> contexts = conversationManager.getContext(userId, conversationId, 20);
        List<Map<String, String>> history = convertContextToHistory(contexts);
        
        // 6. 构建 Prompt
        String prompt = buildPrompt(request.getMessage(), results, history);
        
        // 7. 调用 LLM
        String answer = llmService.chat(prompt);
        
        // 8. 保存 assistant 回复（远程调用）
        conversationManager.saveAssistantMessage(userId, conversationId, answer);
        
        // 9. 构建引用
        List<CitationDTO> citations = buildCitations(results);
        
        // 10. 返回结果
        ChatResponse response = new ChatResponse();
        response.setAnswer(answer);
        response.setCitations(citations);
        response.setConversationId(conversationId);
        
        log.info("问答完成: conversationId={}", conversationId);
        return response;
    }
    
    /**
     * 流式问答
     */
    public Flux<String> chatStream(ChatRequest request, Long userId) {
        log.info("处理流式问答请求: userId={}, kbId={}, message={}", userId, request.getKbId(), request.getMessage());
        
        // 1. 校验请求参数
        validateRequest(request);
        
        // 2. 获取或创建会话（远程调用 conversation-service）
        Long conversationId = conversationManager.getOrCreateConversation(userId, request.getKbId());
        
        // 3. 保存用户消息（远程调用）
        conversationManager.saveUserMessage(userId, conversationId, request.getMessage());
        
        // 4. 检索相关知识
        List<RetrievalResult> results = retrievalService.retrieve(
            request.getMessage(), 
            request.getKbId()
        );
        
        // 5. 获取历史上下文（远程调用）
        List<ContextVO> contexts = conversationManager.getContext(userId, conversationId, 20);
        List<Map<String, String>> history = convertContextToHistory(contexts);
        
        // 6. 构建 Prompt
        String prompt = buildPrompt(request.getMessage(), results, history);
        
        // 7. 流式调用 LLM
        StringBuilder fullAnswer = new StringBuilder();
        return llmService.chatStream(prompt)
            .doOnNext(chunk -> fullAnswer.append(chunk))
            .doOnComplete(() -> {
                // 8. 保存 assistant 回复（远程调用）
                conversationManager.saveAssistantMessage(userId, conversationId, fullAnswer.toString());
                
                log.info("流式问答完成: conversationId={}", conversationId);
            })
            .doOnError(e -> {
                log.error("流式问答失败", e);
            });
    }
    
    /**
     * 校验请求参数
     */
    private void validateRequest(ChatRequest request) {
        if (request.getKbId() == null) {
            throw new IllegalArgumentException("知识库ID不能为空");
        }
        if (request.getMessage() == null || request.getMessage().trim().isEmpty()) {
            throw new IllegalArgumentException("问题不能为空");
        }
    }
    
    /**
     * 将 ContextVO 列表转换为历史消息格式
     */
    private List<Map<String, String>> convertContextToHistory(List<ContextVO> contexts) {
        if (contexts == null || contexts.isEmpty()) {
            return Collections.emptyList();
        }
        
        return contexts.stream()
            .map(ctx -> {
                Map<String, String> map = new HashMap<>();
                map.put("role", ctx.getRole());
                map.put("content", ctx.getContent());
                return map;
            })
            .collect(Collectors.toList());
    }
    
    /**
     * 构建 Prompt
     */
    private String buildPrompt(String question, List<RetrievalResult> results, List<Map<String, String>> history) {
        StringBuilder sb = new StringBuilder();
        
        // 系统提示
        sb.append("你是一个专业的知识库助手。请严格基于以下参考信息回答用户问题。\n\n");
        sb.append("如果参考信息不足以回答，请明确说明\"根据当前知识库内容无法确定\"，不要编造。\n\n");
        
        // 参考信息
        if (results != null && !results.isEmpty()) {
            sb.append("参考信息：\n");
            for (int i = 0; i < results.size(); i++) {
                String content = truncateContent(results.get(i).getContent(), 200);
                sb.append("[").append(i + 1).append("] ").append(content).append("\n");
            }
            sb.append("\n");
        } else {
            sb.append("参考信息：无\n\n");
        }
        
        // 历史上下文
        if (history != null && !history.isEmpty()) {
            sb.append("对话历史：\n");
            for (Map<String, String> msg : history) {
                sb.append(msg.get("role")).append(": ").append(msg.get("content")).append("\n");
            }
            sb.append("\n");
        }
        
        // 用户问题
        sb.append("用户问题：\n").append(question).append("\n\n");
        
        // 回答要求
        sb.append("回答要求：\n");
        sb.append("1. 回答准确、简洁\n");
        sb.append("2. 优先基于参考信息\n");
        sb.append("3. 不要虚构未提供的信息");
        
        return sb.toString();
    }
    
    /**
     * 截断内容
     */
    private String truncateContent(String content, int maxLength) {
        if (content == null || content.length() <= maxLength) {
            return content;
        }
        return content.substring(0, maxLength) + "...";
    }
    
    /**
     * 构建引用列表
     */
    private List<CitationDTO> buildCitations(List<RetrievalResult> results) {
        if (results == null || results.isEmpty()) {
            return Collections.emptyList();
        }
        
        return results.stream()
            .map(result -> {
                CitationDTO citation = new CitationDTO();
                citation.setChunkId(result.getChunkId());
                citation.setDocId(result.getDocId());
                citation.setSnippet(truncateContent(result.getContent(), 100));
                citation.setScore(result.getScore());
                return citation;
            })
            .collect(Collectors.toList());
    }
}

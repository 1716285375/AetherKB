package com.aetherkb.chatservice.test;

import com.aetherkb.chatservice.dto.ChatRequest;
import com.aetherkb.chatservice.dto.RetrievalResult;
import com.aetherkb.chatservice.entity.Conversation;
import com.aetherkb.chatservice.entity.VectorDocument;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;

/**
 * 测试数据工厂
 * 用于快速创建测试对象
 */
public class TestDataFactory {
    
    public static ChatRequest createChatRequest(Long kbId, String message) {
        ChatRequest request = new ChatRequest();
        request.setKbId(kbId);
        request.setMessage(message);
        return request;
    }
    
    public static ChatRequest createChatRequestWithConversation(Long conversationId, String message) {
        ChatRequest request = new ChatRequest();
        request.setConversationId(conversationId);
        request.setMessage(message);
        return request;
    }
    
    public static RetrievalResult createRetrievalResult(
        Long chunkId, Long docId, String content, double score
    ) {
        RetrievalResult result = new RetrievalResult();
        result.setChunkId(chunkId);
        result.setDocId(docId);
        result.setContent(content);
        result.setScore(score);
        result.setSourceType("vector");
        return result;
    }
    
    public static VectorDocument createVectorDocument(
        Long kbId, Long docId, Long chunkId, String content
    ) {
        VectorDocument doc = new VectorDocument();
        doc.setKbId(kbId);
        doc.setDocId(docId);
        doc.setChunkId(chunkId);
        doc.setContent(content);
        doc.setVector(Collections.nCopies(768, 0.1f));
        doc.setMetadata(new HashMap<>());
        return doc;
    }
    
    public static Conversation createConversation(Long userId, String title) {
        Conversation conv = new Conversation();
        conv.setUserId(userId);
        conv.setTitle(title);
        conv.setLastMessage("最后一条消息");
        conv.setCreateTime(LocalDateTime.now());
        return conv;
    }
}

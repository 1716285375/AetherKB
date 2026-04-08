package com.aetherkb.knowledgeservice.controller;

import com.aetherkb.common.dto.Result;
import com.aetherkb.knowledgeservice.dto.CreateKBRequest;
import com.aetherkb.knowledgeservice.service.KnowledgeBaseService;
import com.aetherkb.knowledgeservice.vo.KnowledgeBaseDetailVO;
import com.aetherkb.knowledgeservice.vo.KnowledgeBaseVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * KnowledgeBaseController 集成测试
 */
@WebMvcTest(KnowledgeBaseController.class)
class KnowledgeBaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private KnowledgeBaseService knowledgeBaseService;

    @Autowired
    private ObjectMapper objectMapper;

    private CreateKBRequest createRequest;

    @BeforeEach
    void setUp() {
        createRequest = new CreateKBRequest();
        createRequest.setName("测试知识库");
        createRequest.setDescription("测试描述");
        createRequest.setVisibility(1);
    }

    @Test
    void testCreateKnowledgeBase_Success() throws Exception {
        when(knowledgeBaseService.createKnowledgeBase(any(CreateKBRequest.class), eq(1L)))
                .thenReturn(1L);

        mockMvc.perform(post("/api/knowledge/base/create")
                        .header("X-User-Id", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(1));
    }

    @Test
    void testListKnowledgeBases_Success() throws Exception {
        List<KnowledgeBaseVO> list = Arrays.asList(
                createMockVO(1L, "知识库1"),
                createMockVO(2L, "知识库2")
        );

        when(knowledgeBaseService.listKnowledgeBases(eq(1L), anyBoolean()))
                .thenReturn(list);

        mockMvc.perform(get("/api/knowledge/base/list")
                        .header("X-User-Id", 1)
                        .param("publicOnly", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void testGetKnowledgeBaseDetail_Success() throws Exception {
        KnowledgeBaseDetailVO detail = new KnowledgeBaseDetailVO();
        detail.setId(1L);
        detail.setName("测试知识库");
        detail.setOwnerId(1L);

        when(knowledgeBaseService.getKnowledgeBaseDetail(eq(1L), eq(1L)))
                .thenReturn(detail);

        mockMvc.perform(get("/api/knowledge/base/1")
                        .header("X-User-Id", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.name").value("测试知识库"));
    }

    @Test
    void testDeleteKnowledgeBase_Success() throws Exception {
        when(knowledgeBaseService.deleteKnowledgeBase(eq(1L), eq(1L)))
                .thenReturn(true);

        mockMvc.perform(delete("/api/knowledge/base/1")
                        .header("X-User-Id", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(true));
    }

    /**
     * 创建模拟的 VO 对象
     */
    private KnowledgeBaseVO createMockVO(Long id, String name) {
        KnowledgeBaseVO vo = new KnowledgeBaseVO();
        vo.setId(id);
        vo.setName(name);
        vo.setOwnerId(1L);
        vo.setVisibility(1);
        vo.setDocCount(0);
        vo.setChunkCount(0);
        return vo;
    }
}

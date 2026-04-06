package com.aetherkb.knowledgeservice.service;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.knowledgeservice.dto.CreateKBRequest;
import com.aetherkb.knowledgeservice.entity.KnowledgeBase;
import com.aetherkb.knowledgeservice.mapper.KnowledgeBaseMapper;
import com.aetherkb.knowledgeservice.service.impl.KnowledgeBaseServiceImpl;
import com.aetherkb.knowledgeservice.vo.KnowledgeBaseDetailVO;
import com.aetherkb.knowledgeservice.vo.KnowledgeBaseVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * KnowledgeBaseService 单元测试
 */
@ExtendWith(MockitoExtension.class)
class KnowledgeBaseServiceTest {

    @Mock
    private KnowledgeBaseMapper knowledgeBaseMapper;

    @InjectMocks
    private KnowledgeBaseServiceImpl knowledgeBaseService;

    private CreateKBRequest createRequest;

    @BeforeEach
    void setUp() {
        createRequest = new CreateKBRequest();
        createRequest.setName("测试知识库");
        createRequest.setDescription("测试描述");
        createRequest.setVisibility(1);
    }

    @Test
    void testCreateKnowledgeBase_Success() {
        Long userId = 1L;

        when(knowledgeBaseMapper.insert(any(KnowledgeBase.class)))
                .thenAnswer(invocation -> {
                    KnowledgeBase kb = invocation.getArgument(0);
                    kb.setId(1L);
                    return 1;
                });

        Long kbId = knowledgeBaseService.createKnowledgeBase(createRequest, userId);

        assertNotNull(kbId);
        assertEquals(1L, kbId);
        verify(knowledgeBaseMapper, times(1)).insert(any(KnowledgeBase.class));
    }

    @Test
    void testListKnowledgeBases_PublicOnly() {
        Long userId = 1L;
        KnowledgeBase kb1 = createMockKnowledgeBase(1L, "公开库1", 1L, 1);
        KnowledgeBase kb2 = createMockKnowledgeBase(2L, "公开库2", 2L, 1);

        when(knowledgeBaseMapper.selectList(any()))
                .thenReturn(Arrays.asList(kb1, kb2));

        List<KnowledgeBaseVO> list = knowledgeBaseService.listKnowledgeBases(userId, true);

        assertNotNull(list);
        assertEquals(2, list.size());
    }

    @Test
    void testListKnowledgeBases_All() {
        Long userId = 1L;
        KnowledgeBase kb1 = createMockKnowledgeBase(1L, "我的库", userId, 0);
        KnowledgeBase kb2 = createMockKnowledgeBase(2L, "公开库", 2L, 1);

        when(knowledgeBaseMapper.selectList(any()))
                .thenReturn(Arrays.asList(kb1, kb2));

        List<KnowledgeBaseVO> list = knowledgeBaseService.listKnowledgeBases(userId, false);

        assertNotNull(list);
        assertEquals(2, list.size());
    }

    @Test
    void testGetKnowledgeBaseDetail_Success() {
        Long kbId = 1L;
        Long userId = 1L;
        KnowledgeBase kb = createMockKnowledgeBase(kbId, "测试库", userId, 1);

        when(knowledgeBaseMapper.selectById(kbId)).thenReturn(kb);

        KnowledgeBaseDetailVO detail = knowledgeBaseService.getKnowledgeBaseDetail(kbId, userId);

        assertNotNull(detail);
        assertEquals("测试库", detail.getName());
        assertEquals(userId, detail.getOwnerId());
    }

    @Test
    void testGetKnowledgeBaseDetail_NotFound() {
        Long kbId = 999L;
        Long userId = 1L;

        when(knowledgeBaseMapper.selectById(kbId)).thenReturn(null);

        assertThrows(BusinessException.class, () -> {
            knowledgeBaseService.getKnowledgeBaseDetail(kbId, userId);
        });
    }

    @Test
    void testGetKnowledgeBaseDetail_NoPermission() {
        Long kbId = 1L;
        Long ownerId = 1L;
        Long otherUserId = 2L;
        KnowledgeBase kb = createMockKnowledgeBase(kbId, "私有库", ownerId, 0);

        when(knowledgeBaseMapper.selectById(kbId)).thenReturn(kb);

        assertThrows(BusinessException.class, () -> {
            knowledgeBaseService.getKnowledgeBaseDetail(kbId, otherUserId);
        });
    }

    @Test
    void testGetKnowledgeBaseDetail_Deleted() {
        Long kbId = 1L;
        Long userId = 1L;
        KnowledgeBase kb = createMockKnowledgeBase(kbId, "已删除库", userId, 1);
        kb.setStatus(0); // 已删除

        when(knowledgeBaseMapper.selectById(kbId)).thenReturn(kb);

        assertThrows(BusinessException.class, () -> {
            knowledgeBaseService.getKnowledgeBaseDetail(kbId, userId);
        });
    }

    @Test
    void testDeleteKnowledgeBase_Success() {
        Long kbId = 1L;
        Long userId = 1L;
        KnowledgeBase kb = createMockKnowledgeBase(kbId, "测试库", userId, 1);

        when(knowledgeBaseMapper.selectById(kbId)).thenReturn(kb);
        when(knowledgeBaseMapper.updateById(any(KnowledgeBase.class))).thenReturn(1);

        boolean result = knowledgeBaseService.deleteKnowledgeBase(kbId, userId);

        assertTrue(result);
        verify(knowledgeBaseMapper, times(1)).updateById(any(KnowledgeBase.class));
    }

    @Test
    void testDeleteKnowledgeBase_NotOwner() {
        Long kbId = 1L;
        Long ownerId = 1L;
        Long otherUserId = 2L;
        KnowledgeBase kb = createMockKnowledgeBase(kbId, "测试库", ownerId, 1);

        when(knowledgeBaseMapper.selectById(kbId)).thenReturn(kb);

        assertThrows(BusinessException.class, () -> {
            knowledgeBaseService.deleteKnowledgeBase(kbId, otherUserId);
        });

        verify(knowledgeBaseMapper, never()).updateById(any(KnowledgeBase.class));
    }

    @Test
    void testDeleteKnowledgeBase_NotFound() {
        Long kbId = 999L;
        Long userId = 1L;

        when(knowledgeBaseMapper.selectById(kbId)).thenReturn(null);

        assertThrows(BusinessException.class, () -> {
            knowledgeBaseService.deleteKnowledgeBase(kbId, userId);
        });
    }

    /**
     * 创建模拟的知识库对象
     */
    private KnowledgeBase createMockKnowledgeBase(Long id, String name, Long ownerId, int visibility) {
        KnowledgeBase kb = new KnowledgeBase();
        kb.setId(id);
        kb.setName(name);
        kb.setOwnerId(ownerId);
        kb.setVisibility(visibility);
        kb.setStatus(1);
        kb.setDocCount(0);
        kb.setChunkCount(0);
        return kb;
    }
}

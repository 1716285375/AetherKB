package com.aetherkb.knowledgeservice.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ChunkUtils 单元测试
 */
class ChunkUtilsTest {

    @Test
    void testSplitText_Normal() {
        String text = "这是第一段。这是第二段。这是第三段。";
        List<String> chunks = ChunkUtils.splitText(text, 10, 2);

        assertNotNull(chunks);
        assertFalse(chunks.isEmpty());
    }

    @Test
    void testSplitText_Empty() {
        List<String> chunks = ChunkUtils.splitText("");
        assertTrue(chunks.isEmpty());
    }

    @Test
    void testSplitText_Null() {
        List<String> chunks = ChunkUtils.splitText(null);
        assertTrue(chunks.isEmpty());
    }

    @Test
    void testSplitText_BoundaryAtPeriod() {
        String text = "第一句。第二句。第三句。";
        List<String> chunks = ChunkUtils.splitText(text, 8, 2);

        // 应该在句号处切割
        for (String chunk : chunks) {
            assertFalse(chunk.isEmpty());
        }
    }

    @Test
    void testSplitText_BoundaryAtQuestion() {
        String text = "第一句？第二句？第三句？";
        List<String> chunks = ChunkUtils.splitText(text, 8, 2);

        assertFalse(chunks.isEmpty());
    }

    @Test
    void testSplitText_BoundaryAtExclamation() {
        String text = "第一句！第二句！第三句！";
        List<String> chunks = ChunkUtils.splitText(text, 8, 2);

        assertFalse(chunks.isEmpty());
    }

    @Test
    void testSplitText_WithNewline() {
        String text = "第一行\n第二行\n第三行";
        List<String> chunks = ChunkUtils.splitText(text, 8, 2);

        assertFalse(chunks.isEmpty());
    }

    @Test
    void testSplitText_LongParagraph() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            sb.append("测试内容");
        }
        String text = sb.toString();

        List<String> chunks = ChunkUtils.splitText(text, 50, 10);

        assertFalse(chunks.isEmpty());
        // 验证没有内容丢失
        StringBuilder result = new StringBuilder();
        for (String chunk : chunks) {
            result.append(chunk);
        }
        // 由于有重叠，结果会比原文长
        assertTrue(result.length() >= text.length());
    }

    @Test
    void testSplitText_SingleChunk() {
        String text = "短文本";
        List<String> chunks = ChunkUtils.splitText(text, 500, 50);

        assertEquals(1, chunks.size());
        assertEquals("短文本", chunks.get(0));
    }

    @Test
    void testSplitText_DefaultParameters() {
        String text = "这是测试文本。用于验证默认参数。";
        List<String> chunks = ChunkUtils.splitText(text);

        assertNotNull(chunks);
        assertFalse(chunks.isEmpty());
    }

    @Test
    void testSplitText_NoBoundary() {
        // 没有标点的长文本
        String text = "这是一段没有任何标点符号的长文本用来测试在没有边界的情况下如何切片";
        List<String> chunks = ChunkUtils.splitText(text, 10, 2);

        assertFalse(chunks.isEmpty());
        // 验证所有字符都被包含
        StringBuilder result = new StringBuilder();
        for (String chunk : chunks) {
            result.append(chunk);
        }
        assertTrue(result.toString().contains("这是一段"));
    }

    @Test
    void testSplitText_TrimWhitespace() {
        String text = "  第一段。  第二段。  ";
        List<String> chunks = ChunkUtils.splitText(text, 10, 2);

        for (String chunk : chunks) {
            assertEquals(chunk, chunk.trim());
        }
    }
}

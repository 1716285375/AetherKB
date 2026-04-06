package com.aetherkb.knowledgeservice.util;

import java.util.ArrayList;
import java.util.List;

/**
 * 文本切片工具类
 */
public class ChunkUtils {

    /**
     * 默认切片大小
     */
    private static final int DEFAULT_CHUNK_SIZE = 500;

    /**
     * 默认重叠大小
     */
    private static final int DEFAULT_OVERLAP = 50;

    /**
     * 文本切片（使用默认参数）
     *
     * @param text 文本内容
     * @return 切片列表
     */
    public static List<String> splitText(String text) {
        return splitText(text, DEFAULT_CHUNK_SIZE, DEFAULT_OVERLAP);
    }

    /**
     * 文本切片
     *
     * @param text      文本内容
     * @param chunkSize 切片大小
     * @param overlap   重叠大小
     * @return 切片列表
     */
    public static List<String> splitText(String text, int chunkSize, int overlap) {
        List<String> chunks = new ArrayList<>();

        if (text == null || text.isEmpty()) {
            return chunks;
        }

        for (int i = 0; i < text.length(); i += chunkSize - overlap) {
            int end = Math.min(i + chunkSize, text.length());

            // 尝试在句号、问号、感叹号边界切割
            int lastBoundary = findLastBoundary(text, i, end);
            if (lastBoundary > i + chunkSize - overlap * 2) {
                end = lastBoundary + 1;
            }

            String chunk = text.substring(i, end).trim();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }
        }

        return chunks;
    }

    /**
     * 查找最后一个句子边界
     *
     * @param text 文本
     * @param start 起始位置
     * @param end 结束位置
     * @return 边界位置，未找到返回 -1
     */
    private static int findLastBoundary(String text, int start, int end) {
        // 优先查找句号
        int lastPeriod = text.lastIndexOf('.', end - 1);
        if (lastPeriod > start + DEFAULT_CHUNK_SIZE / 2) {
            return lastPeriod;
        }

        // 其次查找问号
        int lastQuestion = text.lastIndexOf('?', end - 1);
        if (lastQuestion > start + DEFAULT_CHUNK_SIZE / 2) {
            return lastQuestion;
        }

        // 再查找感叹号
        int lastExclamation = text.lastIndexOf('!', end - 1);
        if (lastExclamation > start + DEFAULT_CHUNK_SIZE / 2) {
            return lastExclamation;
        }

        // 最后查找换行符
        int lastNewline = text.lastIndexOf('\n', end - 1);
        if (lastNewline > start + DEFAULT_CHUNK_SIZE / 2) {
            return lastNewline;
        }

        return -1;
    }
}

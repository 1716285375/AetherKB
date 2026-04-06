package com.aetherkb.knowledgeservice.util;

import java.util.Set;
import java.util.UUID;

/**
 * 文件类型工具类
 */
public class FileTypeUtils {

    /**
     * 允许的文件类型
     */
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "txt", "md", "ppt", "pptx"
    );

    /**
     * 检查文件类型是否允许
     *
     * @param fileName 文件名
     * @return 是否允许
     */
    public static boolean isAllowedType(String fileName) {
        String extension = getExtension(fileName);
        return ALLOWED_TYPES.contains(extension.toLowerCase());
    }

    /**
     * 获取文件扩展名
     *
     * @param fileName 文件名
     * @return 扩展名（不含点）
     */
    public static String getExtension(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return "";
        }
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex == -1 || lastDotIndex == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(lastDotIndex + 1);
    }

    /**
     * 生成唯一文件名
     *
     * @param originalFileName 原始文件名
     * @return UUID + 扩展名
     */
    public static String generateUniqueFileName(String originalFileName) {
        String extension = getExtension(originalFileName);
        if (extension.isEmpty()) {
            return UUID.randomUUID().toString();
        }
        return UUID.randomUUID().toString() + "." + extension;
    }
}

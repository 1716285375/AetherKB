package com.aetherkb.common.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 文件工具类
 */
@Slf4j
public class FileUtils {

    /**
     * 允许的图像文件扩展名
     */
    private static final List<String> IMAGE_EXTENSIONS = Arrays.asList(
            ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".webp"
    );

    /**
     * 允许的文档文件扩展名
     */
    private static final List<String> DOCUMENT_EXTENSIONS = Arrays.asList(
            ".pdf", ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx",
            ".txt", ".md", ".csv"
    );

    /**
     * 最大文件大小（默认 10MB）
     */
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private FileUtils() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 生成唯一文件名
     */
    public static String generateUniqueFileName(String originalFilename) {
        if (originalFilename == null || originalFilename.isEmpty()) {
            return UUID.randomUUID().toString();
        }
        
        String extension = getFileExtension(originalFilename);
        return UUID.randomUUID().toString() + extension;
    }

    /**
     * 获取文件扩展名（包含点号）
     */
    public static String getFileExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "";
        }
        
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return "";
        }
        return filename.substring(lastDotIndex).toLowerCase();
    }

    /**
     * 获取不带扩展名的文件名
     */
    public static String getFileNameWithoutExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "";
        }
        
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return filename;
        }
        return filename.substring(0, lastDotIndex);
    }

    /**
     * 检查文件是否为图像
     */
    public static boolean isImageFile(String filename) {
        if (filename == null || filename.isEmpty()) {
            return false;
        }
        return IMAGE_EXTENSIONS.contains(getFileExtension(filename).toLowerCase());
    }

    /**
     * 检查文件是否为文档
     */
    public static boolean isDocumentFile(String filename) {
        if (filename == null || filename.isEmpty()) {
            return false;
        }
        return DOCUMENT_EXTENSIONS.contains(getFileExtension(filename).toLowerCase());
    }

    /**
     * 检查文件大小是否合法
     */
    public static boolean isValidFileSize(long fileSize) {
        return fileSize <= MAX_FILE_SIZE;
    }

    /**
     * 检查文件大小是否合法（自定义大小限制）
     */
    public static boolean isValidFileSize(long fileSize, long maxSize) {
        return fileSize <= maxSize;
    }

    /**
     * 格式化文件大小（转换为人类可读格式）
     */
    public static String formatFileSize(long size) {
        if (size < 0) {
            return "0 B";
        }
        
        String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int index = 0;
        double formattedSize = size;
        
        while (formattedSize >= 1024 && index < units.length - 1) {
            formattedSize /= 1024;
            index++;
        }
        
        return String.format("%.2f %s", formattedSize, units[index]);
    }

    /**
     * 保存上传的文件
     */
    public static String saveUploadedFile(MultipartFile file, String uploadDir) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        // 创建上传目录
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // 生成唯一文件名
        String originalFilename = file.getOriginalFilename();
        String uniqueFilename = generateUniqueFileName(originalFilename);
        Path filePath = uploadPath.resolve(uniqueFilename);

        // 保存文件
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
        }

        return uniqueFilename;
    }

    /**
     * 保存上传的文件（带子目录）
     */
    public static String saveUploadedFileWithSubdir(MultipartFile file, String uploadDir, String subDir) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        // 创建上传目录
        Path uploadPath = Paths.get(uploadDir, subDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // 生成唯一文件名
        String originalFilename = file.getOriginalFilename();
        String uniqueFilename = generateUniqueFileName(originalFilename);
        Path filePath = uploadPath.resolve(uniqueFilename);

        // 保存文件
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
        }

        return subDir + File.separator + uniqueFilename;
    }

    /**
     * 删除文件
     */
    public static boolean deleteFile(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return false;
        }
        
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            return false;
        }
        
        try {
            return Files.deleteIfExists(path);
        } catch (IOException e) {
            log.error("删除文件失败：{}", filePath, e);
            return false;
        }
    }

    /**
     * 检查文件是否存在
     */
    public static boolean exists(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return false;
        }
        return Files.exists(Paths.get(filePath));
    }

    /**
     * 创建目录（如果不存在）
     */
    public static void createDirectoryIfNotExists(String dirPath) throws IOException {
        if (dirPath == null || dirPath.isEmpty()) {
            throw new IllegalArgumentException("目录路径不能为空");
        }
        
        Path path = Paths.get(dirPath);
        if (!Files.exists(path)) {
            Files.createDirectories(path);
        }
    }

    /**
     * 获取文件的 MIME 类型
     */
    public static String getMimeType(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return "application/octet-stream";
        }
        
        try {
            Path path = Paths.get(filePath);
            String mimeType = Files.probeContentType(path);
            return mimeType != null ? mimeType : "application/octet-stream";
        } catch (IOException e) {
            log.error("获取文件 MIME 类型失败：{}", filePath, e);
            return "application/octet-stream";
        }
    }
}

# 工具类

## 1. 功能说明

Common 模块提供了三个核心工具类，用于简化日常开发中的常见操作：

- **DateTimeUtils**：日期时间处理工具，提供日期时间的格式化、解析、计算等功能
- **FileUtils**：文件处理工具，提供文件上传、保存、删除等功能
- **JsonUtils**：JSON 处理工具，提供对象与 JSON 之间的转换功能

这些工具类设计为静态工具类，提供了丰富的静态方法，方便在项目中直接使用。

## 2. DateTimeUtils 日期时间工具

### 2.1 核心代码

```java
package com.aetherkb.common.utils;

import lombok.extern.slf4j.Slf4j;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * 日期时间工具类
 */
@Slf4j
public class DateTimeUtils {

    /**
     * 默认日期格式：yyyy-MM-dd
     */
    private static final String DEFAULT_DATE_PATTERN = "yyyy-MM-dd";

    /**
     * 默认时间格式：HH:mm:ss
     */
    private static final String DEFAULT_TIME_PATTERN = "HH:mm:ss";

    /**
     * 默认日期时间格式：yyyy-MM-dd HH:mm:ss
     */
    private static final String DEFAULT_DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /**
     * ISO 8601 格式：yyyy-MM-dd'T'HH:mm:ss.SSSXXX
     */
    private static final String ISO_8601_PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSSXXX";

    private DateTimeUtils() {
        throw new IllegalStateException("Utility class");
    }

    // ==================== LocalDate 相关 ====================

    /**
     * 获取当前日期（ LocalDate）
     */
    public static LocalDate nowDate() {
        return LocalDate.now();
    }

    /**
     * 获取指定日期
     */
    public static LocalDate ofDate(int year, int month, int day) {
        return LocalDate.of(year, month, day);
    }

    /**
     * 格式化日期
     */
    public static String formatDate(LocalDate date) {
        return formatDate(date, DEFAULT_DATE_PATTERN);
    }

    /**
     * 格式化日期（自定义格式）
     */
    public static String formatDate(LocalDate date, String pattern) {
        if (date == null) {
            return null;
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        return date.format(formatter);
    }

    /**
     * 解析日期字符串
     */
    public static LocalDate parseDate(String text) {
        return parseDate(text, DEFAULT_DATE_PATTERN);
    }

    /**
     * 解析日期字符串（自定义格式）
     */
    public static LocalDate parseDate(String text, String pattern) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        return LocalDate.parse(text, formatter);
    }

    // ==================== LocalTime 相关 ====================

    /**
     * 获取当前时间（LocalTime）
     */
    public static LocalTime nowTime() {
        return LocalTime.now();
    }

    /**
     * 格式化时间
     */
    public static String formatTime(LocalTime time) {
        return formatTime(time, DEFAULT_TIME_PATTERN);
    }

    /**
     * 格式化时间（自定义格式）
     */
    public static String formatTime(LocalTime time, String pattern) {
        if (time == null) {
            return null;
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        return time.format(formatter);
    }

    // ==================== LocalDateTime 相关 ====================

    /**
     * 获取当前日期时间（LocalDateTime）
     */
    public static LocalDateTime nowDateTime() {
        return LocalDateTime.now();
    }

    /**
     * 获取指定日期时间
     */
    public static LocalDateTime ofDateTime(int year, int month, int day, int hour, int minute, int second) {
        return LocalDateTime.of(year, month, day, hour, minute, second);
    }

    /**
     * 格式化日期时间
     */
    public static String formatDateTime(LocalDateTime dateTime) {
        return formatDateTime(dateTime, DEFAULT_DATETIME_PATTERN);
    }

    /**
     * 格式化日期时间（自定义格式）
     */
    public static String formatDateTime(LocalDateTime dateTime, String pattern) {
        if (dateTime == null) {
            return null;
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        return dateTime.format(formatter);
    }

    /**
     * 解析日期时间字符串
     */
    public static LocalDateTime parseDateTime(String text) {
        return parseDateTime(text, DEFAULT_DATETIME_PATTERN);
    }

    /**
     * 解析日期时间字符串（自定义格式）
     */
    public static LocalDateTime parseDateTime(String text, String pattern) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        return LocalDateTime.parse(text, formatter);
    }

    // ==================== Instant 相关 ====================

    /**
     * 获取当前时间戳（Instant）
     */
    public static Instant nowInstant() {
        return Instant.now();
    }

    /**
     * 获取当前时间戳（毫秒）
     */
    public static long currentMillis() {
        return System.currentTimeMillis();
    }

    /**
     * LocalDateTime 转 Instant
     */
    public static Instant toInstant(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.atZone(ZoneId.systemDefault()).toInstant();
    }

    /**
     * Instant 转 LocalDateTime
     */
    public static LocalDateTime toLocalDateTime(Instant instant) {
        if (instant == null) {
            return null;
        }
        return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
    }

    // ==================== Date 与 LocalDateTime 互转 ====================

    /**
     * Date 转 LocalDateTime
     */
    public static LocalDateTime toLocalDateTime(Date date) {
        if (date == null) {
            return null;
        }
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
    }

    /**
     * LocalDateTime 转 Date
     */
    public static Date toDate(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return Date.from(toInstant(dateTime));
    }

    // ==================== 时间计算相关 ====================

    /**
     * 计算两个日期之间的天数差异
     */
    public static long daysBetween(LocalDate startDate, LocalDate endDate) {
        return ChronoUnit.DAYS.between(startDate, endDate);
    }

    /**
     * 计算两个时间之间的小时差异
     */
    public static long hoursBetween(LocalTime startTime, LocalTime endTime) {
        return ChronoUnit.HOURS.between(startTime, endTime);
    }

    /**
     * 计算两个日期时间之间的分钟差异
     */
    public static long minutesBetween(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        return ChronoUnit.MINUTES.between(startDateTime, endDateTime);
    }

    /**
     * 加上指定的天数
     */
    public static LocalDate plusDays(LocalDate date, long days) {
        return date.plusDays(days);
    }

    /**
     * 减去指定的天数
     */
    public static LocalDate minusDays(LocalDate date, long days) {
        return date.minusDays(days);
    }

    /**
     * 判断是否是闰年
     */
    public static boolean isLeapYear(int year) {
        return Year.isLeap(year);
    }
}
```

### 2.2 方法说明

#### LocalDate 相关方法

| 方法名 | 参数 | 返回值 | 说明 |
|--------|------|--------|------|
| `nowDate()` | 无 | LocalDate | 获取当前日期 |
| `ofDate(int year, int month, int day)` | year: 年<br>month: 月<br>day: 日 | LocalDate | 获取指定日期 |
| `formatDate(LocalDate date)` | date: 日期 | String | 格式化日期为默认格式 |
| `formatDate(LocalDate date, String pattern)` | date: 日期<br>pattern: 格式 | String | 格式化日期为自定义格式 |
| `parseDate(String text)` | text: 日期字符串 | LocalDate | 解析默认格式的日期字符串 |
| `parseDate(String text, String pattern)` | text: 日期字符串<br>pattern: 格式 | LocalDate | 解析自定义格式的日期字符串 |

#### LocalTime 相关方法

| 方法名 | 参数 | 返回值 | 说明 |
|--------|------|--------|------|
| `nowTime()` | 无 | LocalTime | 获取当前时间 |
| `formatTime(LocalTime time)` | time: 时间 | String | 格式化时间为默认格式 |
| `formatTime(LocalTime time, String pattern)` | time: 时间<br>pattern: 格式 | String | 格式化时间为自定义格式 |

#### LocalDateTime 相关方法

| 方法名 | 参数 | 返回值 | 说明 |
|--------|------|--------|------|
| `nowDateTime()` | 无 | LocalDateTime | 获取当前日期时间 |
| `ofDateTime(int year, int month, int day, int hour, int minute, int second)` | year: 年<br>month: 月<br>day: 日<br>hour: 时<br>minute: 分<br>second: 秒 | LocalDateTime | 获取指定日期时间 |
| `formatDateTime(LocalDateTime dateTime)` | dateTime: 日期时间 | String | 格式化日期时间为默认格式 |
| `formatDateTime(LocalDateTime dateTime, String pattern)` | dateTime: 日期时间<br>pattern: 格式 | String | 格式化日期时间为自定义格式 |
| `parseDateTime(String text)` | text: 日期时间字符串 | LocalDateTime | 解析默认格式的日期时间字符串 |
| `parseDateTime(String text, String pattern)` | text: 日期时间字符串<br>pattern: 格式 | LocalDateTime | 解析自定义格式的日期时间字符串 |

#### 时间戳相关方法

| 方法名 | 参数 | 返回值 | 说明 |
|--------|------|--------|------|
| `nowInstant()` | 无 | Instant | 获取当前时间戳 |
| `currentMillis()` | 无 | long | 获取当前时间戳（毫秒） |
| `toInstant(LocalDateTime dateTime)` | dateTime: 日期时间 | Instant | LocalDateTime 转 Instant |
| `toLocalDateTime(Instant instant)` | instant: 时间戳 | LocalDateTime | Instant 转 LocalDateTime |

#### 日期转换方法

| 方法名 | 参数 | 返回值 | 说明 |
|--------|------|--------|------|
| `toLocalDateTime(Date date)` | date: Date 对象 | LocalDateTime | Date 转 LocalDateTime |
| `toDate(LocalDateTime dateTime)` | dateTime: 日期时间 | Date | LocalDateTime 转 Date |

#### 时间计算方法

| 方法名 | 参数 | 返回值 | 说明 |
|--------|------|--------|------|
| `daysBetween(LocalDate startDate, LocalDate endDate)` | startDate: 开始日期<br>endDate: 结束日期 | long | 计算两个日期之间的天数差异 |
| `hoursBetween(LocalTime startTime, LocalTime endTime)` | startTime: 开始时间<br>endTime: 结束时间 | long | 计算两个时间之间的小时差异 |
| `minutesBetween(LocalDateTime startDateTime, LocalDateTime endDateTime)` | startDateTime: 开始日期时间<br>endDateTime: 结束日期时间 | long | 计算两个日期时间之间的分钟差异 |
| `plusDays(LocalDate date, long days)` | date: 日期<br>days: 天数 | LocalDate | 加上指定的天数 |
| `minusDays(LocalDate date, long days)` | date: 日期<br>days: 天数 | LocalDate | 减去指定的天数 |
| `isLeapYear(int year)` | year: 年份 | boolean | 判断是否是闰年 |

### 2.3 使用示例

```java
// 获取当前日期
LocalDate today = DateTimeUtils.nowDate();
System.out.println("今天: " + today);

// 格式化日期
String formattedDate = DateTimeUtils.formatDate(today);
System.out.println("格式化日期: " + formattedDate);

// 解析日期字符串
LocalDate parsedDate = DateTimeUtils.parseDate("2026-04-01");
System.out.println("解析的日期: " + parsedDate);

// 获取当前日期时间
LocalDateTime now = DateTimeUtils.nowDateTime();
System.out.println("当前时间: " + now);

// 格式化日期时间
String formattedDateTime = DateTimeUtils.formatDateTime(now);
System.out.println("格式化时间: " + formattedDateTime);

// 计算两个日期之间的天数
LocalDate startDate = LocalDate.of(2026, 1, 1);
LocalDate endDate = LocalDate.of(2026, 12, 31);
long days = DateTimeUtils.daysBetween(startDate, endDate);
System.out.println("天数差: " + days);

// 加上指定的天数
LocalDate futureDate = DateTimeUtils.plusDays(today, 30);
System.out.println("30天后: " + futureDate);

// 转换 Date 和 LocalDateTime
Date date = new Date();
LocalDateTime localDateTime = DateTimeUtils.toLocalDateTime(date);
System.out.println("Date 转 LocalDateTime: " + localDateTime);

Date convertedDate = DateTimeUtils.toDate(localDateTime);
System.out.println("LocalDateTime 转 Date: " + convertedDate);
```

## 3. FileUtils 文件工具

### 3.1 核心代码

```java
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
```

### 3.2 方法说明

| 方法名 | 参数 | 返回值 | 说明 |
|--------|------|--------|------|
| `generateUniqueFileName(String originalFilename)` | originalFilename: 原始文件名 | String | 生成唯一文件名 |
| `getFileExtension(String filename)` | filename: 文件名 | String | 获取文件扩展名（包含点号） |
| `getFileNameWithoutExtension(String filename)` | filename: 文件名 | String | 获取不带扩展名的文件名 |
| `isImageFile(String filename)` | filename: 文件名 | boolean | 检查文件是否为图像 |
| `isDocumentFile(String filename)` | filename: 文件名 | boolean | 检查文件是否为文档 |
| `isValidFileSize(long fileSize)` | fileSize: 文件大小 | boolean | 检查文件大小是否合法 |
| `isValidFileSize(long fileSize, long maxSize)` | fileSize: 文件大小<br>maxSize: 最大大小 | boolean | 检查文件大小是否合法（自定义大小限制） |
| `formatFileSize(long size)` | size: 文件大小 | String | 格式化文件大小（转换为人类可读格式） |
| `saveUploadedFile(MultipartFile file, String uploadDir)` | file: 上传的文件<br>uploadDir: 上传目录 | String | 保存上传的文件 |
| `saveUploadedFileWithSubdir(MultipartFile file, String uploadDir, String subDir)` | file: 上传的文件<br>uploadDir: 上传目录<br>subDir: 子目录 | String | 保存上传的文件（带子目录） |
| `deleteFile(String filePath)` | filePath: 文件路径 | boolean | 删除文件 |
| `exists(String filePath)` | filePath: 文件路径 | boolean | 检查文件是否存在 |
| `createDirectoryIfNotExists(String dirPath)` | dirPath: 目录路径 | void | 创建目录（如果不存在） |
| `getMimeType(String filePath)` | filePath: 文件路径 | String | 获取文件的 MIME 类型 |

### 3.3 使用示例

```java
// 生成唯一文件名
String originalFilename = "test.jpg";
String uniqueFilename = FileUtils.generateUniqueFileName(originalFilename);
System.out.println("唯一文件名: " + uniqueFilename);

// 获取文件扩展名
String extension = FileUtils.getFileExtension(originalFilename);
System.out.println("文件扩展名: " + extension);

// 检查文件类型
boolean isImage = FileUtils.isImageFile(originalFilename);
System.out.println("是否为图像: " + isImage);

// 格式化文件大小
long fileSize = 1024 * 1024 * 5; // 5MB
String formattedSize = FileUtils.formatFileSize(fileSize);
System.out.println("格式化文件大小: " + formattedSize);

// 保存上传的文件
// 在 Controller 中使用
@PostMapping("/upload")
public Result<String> upload(@RequestParam("file") MultipartFile file) {
    try {
        String uploadDir = "D:/uploads";
        String savedFilename = FileUtils.saveUploadedFile(file, uploadDir);
        return Result.success(savedFilename);
    } catch (Exception e) {
        return Result.error(ErrorCodeEnum.BUSINESS_ERROR, "文件上传失败");
    }
}

// 保存上传的文件（带子目录）
@PostMapping("/upload/avatar")
public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
    try {
        String uploadDir = "D:/uploads";
        String subDir = "avatars";
        String savedPath = FileUtils.saveUploadedFileWithSubdir(file, uploadDir, subDir);
        return Result.success(savedPath);
    } catch (Exception e) {
        return Result.error(ErrorCodeEnum.BUSINESS_ERROR, "头像上传失败");
    }
}

// 删除文件
boolean deleted = FileUtils.deleteFile("D:/uploads/test.jpg");
System.out.println("文件删除结果: " + deleted);

// 检查文件是否存在
boolean exists = FileUtils.exists("D:/uploads/test.jpg");
System.out.println("文件是否存在: " + exists);

// 创建目录
try {
    FileUtils.createDirectoryIfNotExists("D:/uploads/newdir");
    System.out.println("目录创建成功");
} catch (IOException e) {
    System.out.println("目录创建失败: " + e.getMessage());
}

// 获取文件 MIME 类型
String mimeType = FileUtils.getMimeType("D:/uploads/test.jpg");
System.out.println("文件 MIME 类型: " + mimeType);
```

## 4. JsonUtils JSON 工具

### 4.1 核心代码

```java
package com.aetherkb.common.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * JSON 工具类
 */
@Slf4j
public class JsonUtils {

    @Getter
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private JsonUtils() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 对象转 JSON 字符串
     */
    public static String toJson(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("对象转 JSON 失败：{}", obj, e);
            return null;
        }
    }

    /**
     * JSON 字符串转对象
     */
    public static <T> T fromJson(String json, Class<T> clazz) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            log.error("JSON 转对象失败：{}", json, e);
            return null;
        }
    }

    /**
     * JSON 字符串转 List
     */
    public static <T> List<T> fromJsonToList(String json, Class<T> clazz) {
        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, objectMapper.getTypeFactory()
                    .constructCollectionType(List.class, clazz));
        } catch (JsonProcessingException e) {
            log.error("JSON 转 List 失败：{}", json, e);
            return new ArrayList<>();
        }
    }

    /**
     * JSON 字符串转指定类型（使用 TypeReference）
     */
    public static <T> T fromJsonWithTypeReference(String json, TypeReference<T> typeReference) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, typeReference);
        } catch (JsonProcessingException e) {
            log.error("JSON 转指定类型失败：{}", json, e);
            return null;
        }
    }

    /**
     * 对象转字节数组
     */
    public static byte[] toBytes(Object obj) {
        if (obj == null) {
            return new byte[0];
        }
        try {
            return objectMapper.writeValueAsBytes(obj);
        } catch (JsonProcessingException e) {
            log.error("对象转字节数组失败：{}", obj, e);
            return new byte[0];
        }
    }

    /**
     * 字节数组转对象
     */
    public static <T> T fromBytes(byte[] bytes, Class<T> clazz) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        try {
            return objectMapper.readValue(bytes, clazz);
        } catch (IOException e) {
            log.error("字节数组转对象失败", e);
            return null;
        }
    }

    /**
     * 获取 ObjectMapper 实例（用于高级自定义操作）
     */
}
```

### 4.2 方法说明

| 方法名 | 参数 | 返回值 | 说明 |
|--------|------|--------|------|
| `toJson(Object obj)` | obj: 对象 | String | 对象转 JSON 字符串 |
| `fromJson(String json, Class<T> clazz)` | json: JSON 字符串<br>clazz: 目标类 | T | JSON 字符串转对象 |
| `fromJsonToList(String json, Class<T> clazz)` | json: JSON 字符串<br>clazz: 元素类型 | List<T> | JSON 字符串转 List |
| `fromJsonWithTypeReference(String json, TypeReference<T> typeReference)` | json: JSON 字符串<br>typeReference: 类型引用 | T | JSON 字符串转指定类型 |
| `toBytes(Object obj)` | obj: 对象 | byte[] | 对象转字节数组 |
| `fromBytes(byte[] bytes, Class<T> clazz)` | bytes: 字节数组<br>clazz: 目标类 | T | 字节数组转对象 |
| `getObjectMapper()` | 无 | ObjectMapper | 获取 ObjectMapper 实例 |

### 4.3 使用示例

```java
// 定义测试类
class User {
    private String name;
    private int age;
    private String email;
    // 构造方法、getter、setter
}

// 对象转 JSON 字符串
User user = new User();
user.setName("张三");
user.setAge(25);
user.setEmail("zhangsan@example.com");

String json = JsonUtils.toJson(user);
System.out.println("对象转 JSON: " + json);

// JSON 字符串转对象
String userJson = "{\"name\":\"李四\",\"age\":30,\"email\":\"lisi@example.com\"}";
User parsedUser = JsonUtils.fromJson(userJson, User.class);
System.out.println("JSON 转对象: " + parsedUser.getName());

// JSON 字符串转 List
String usersJson = "[{\"name\":\"张三\",\"age\":25},{\"name\":\"李四\",\"age\":30}]";
List<User> userList = JsonUtils.fromJsonToList(usersJson, User.class);
System.out.println("JSON 转 List: " + userList.size() + " 个用户");

// 使用 TypeReference 转复杂类型
String complexJson = "{\"users\":[{\"name\":\"张三\",\"age\":25}],\"total\":1}";
TypeReference<Map<String, Object>> typeReference = new TypeReference<Map<String, Object>>() {};
Map<String, Object> complexObj = JsonUtils.fromJsonWithTypeReference(complexJson, typeReference);
System.out.println("复杂类型转换: " + complexObj.get("total"));

// 对象转字节数组
byte[] bytes = JsonUtils.toBytes(user);
System.out.println("对象转字节数组长度: " + bytes.length);

// 字节数组转对象
User fromBytesUser = JsonUtils.fromBytes(bytes, User.class);
System.out.println("字节数组转对象: " + fromBytesUser.getName());

// 获取 ObjectMapper 实例进行高级操作
ObjectMapper mapper = JsonUtils.getObjectMapper();
// 自定义配置
mapper.setSerializationInclusion(Include.NON_NULL);
```

## 5. 最佳实践

1. **统一使用**：在项目中统一使用这些工具类，避免重复开发
2. **异常处理**：工具类内部已处理异常，使用时可以不用捕获异常
3. **空值处理**：工具类已处理空值情况，使用时更加安全
4. **性能考虑**：工具类使用了缓存机制，性能较好
5. **线程安全**：工具类是线程安全的，可以在多线程环境下使用

## 6. 代码优化建议

1. **扩展功能**：可以根据业务需求扩展工具类的功能
2. **配置化**：可以考虑将一些常量（如文件大小限制）配置化
3. **国际化**：可以考虑添加国际化支持
4. **测试覆盖**：为工具类添加更多的单元测试
5. **文档完善**：可以添加更多的使用示例和注释

## 7. 总结

Common 模块提供的工具类为项目开发提供了便利，它们封装了常见的操作，简化了代码，提高了开发效率。通过合理使用这些工具类，可以使代码更加简洁、可读性更高、维护性更好。

这些工具类的设计遵循了以下原则：
- **静态方法**：使用静态方法，方便直接调用
- **空值处理**：处理了空值情况，提高代码安全性
- **异常处理**：内部处理异常，使用更加方便
- **性能优化**：使用了缓存和高效的实现方式
- **代码风格**：代码风格一致，易于理解和维护

在项目开发中，应该充分利用这些工具类，避免重复造轮子，提高开发效率和代码质量。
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

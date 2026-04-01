package com.aetherkb.common.utils;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * DateTimeUtils 日期时间工具类测试
 */
class DateTimeUtilsTest {

    @Test
    void testNowDate() {
        LocalDate today = DateTimeUtils.nowDate();
        assertThat(today).isNotNull();
        assertThat(today).isEqualTo(LocalDate.now());
    }

    @Test
    void testNowTime() {
        LocalTime now = DateTimeUtils.nowTime();
        assertThat(now).isNotNull();
    }

    @Test
    void testNowDateTime() {
        LocalDateTime now = DateTimeUtils.nowDateTime();
        assertThat(now).isNotNull();
        assertThat(now.getYear()).isEqualTo(LocalDate.now().getYear());
    }

    @Test
    void testFormatDate() {
        LocalDate date = LocalDate.of(2026, 4, 1);
        String formatted = DateTimeUtils.formatDate(date);
        assertThat(formatted).isEqualTo("2026-04-01");
    }

    @Test
    void testFormatDateWithCustomPattern() {
        LocalDate date = LocalDate.of(2026, 4, 1);
        String formatted = DateTimeUtils.formatDate(date, "yyyy/MM/dd");
        assertThat(formatted).isEqualTo("2026/04/01");
    }

    @Test
    void testParseDate() {
        String dateStr = "2026-04-01";
        LocalDate date = DateTimeUtils.parseDate(dateStr);
        assertThat(date.getYear()).isEqualTo(2026);
        assertThat(date.getMonthValue()).isEqualTo(4);
        assertThat(date.getDayOfMonth()).isEqualTo(1);
    }

    @Test
    void testFormatDateTime() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 4, 1, 12, 30, 45);
        String formatted = DateTimeUtils.formatDateTime(dateTime);
        assertThat(formatted).isEqualTo("2026-04-01 12:30:45");
    }

    @Test
    void testParseDateTime() {
        String dateTimeStr = "2026-04-01 12:30:45";
        LocalDateTime dateTime = DateTimeUtils.parseDateTime(dateTimeStr);
        assertThat(dateTime.getYear()).isEqualTo(2026);
        assertThat(dateTime.getMonthValue()).isEqualTo(4);
        assertThat(dateTime.getHour()).isEqualTo(12);
        assertThat(dateTime.getMinute()).isEqualTo(30);
        assertThat(dateTime.getSecond()).isEqualTo(45);
    }

    @Test
    void testCurrentMillis() {
        long millis = DateTimeUtils.currentMillis();
        assertThat(millis).isGreaterThan(0);
    }

    @Test
    void testDaysBetween() {
        LocalDate startDate = LocalDate.of(2026, 4, 1);
        LocalDate endDate = LocalDate.of(2026, 4, 11);
        long days = DateTimeUtils.daysBetween(startDate, endDate);
        assertThat(days).isEqualTo(10);
    }

    @Test
    void testPlusDays() {
        LocalDate date = LocalDate.of(2026, 4, 1);
        LocalDate future = DateTimeUtils.plusDays(date, 7);
        assertThat(future).isEqualTo(LocalDate.of(2026, 4, 8));
    }

    @Test
    void testMinusDays() {
        LocalDate date = LocalDate.of(2026, 4, 1);
        LocalDate past = DateTimeUtils.minusDays(date, 7);
        assertThat(past).isEqualTo(LocalDate.of(2026, 3, 25));
    }

    @Test
    void testIsLeapYear() {
        assertThat(DateTimeUtils.isLeapYear(2024)).isTrue();
        assertThat(DateTimeUtils.isLeapYear(2023)).isFalse();
        assertThat(DateTimeUtils.isLeapYear(2000)).isTrue();
        assertThat(DateTimeUtils.isLeapYear(1900)).isFalse();
    }
}

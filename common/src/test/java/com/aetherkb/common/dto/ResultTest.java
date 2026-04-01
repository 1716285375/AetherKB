package com.aetherkb.common.dto;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Result 统一返回结构测试
 */
class ResultTest {

    @Test
    void testResultSuccessWithoutData() {
        Result<?> result = Result.success();
        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getMessage()).isEqualTo("success");
        assertThat(result.getData()).isNull();
        assertThat(result.getTimestamp()).isNotNull();
        assertThat(result.getRequestId()).isNotNull();
    }

    @Test
    void testResultSuccessWithData() {
        String testData = "test data";
        Result<String> result = Result.success(testData);
        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getMessage()).isEqualTo("success");
        assertThat(result.getData()).isEqualTo(testData);
        assertThat(result.getTimestamp()).isNotNull();
        assertThat(result.getRequestId()).isNotNull();
    }

    @Test
    void testResultSuccessWithMessageAndData() {
        String testMessage = "操作成功";
        String testData = "test data";
        Result<String> result = Result.success(testMessage, testData);
        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getMessage()).isEqualTo(testMessage);
        assertThat(result.getData()).isEqualTo(testData);
    }

    @Test
    void testResultError() {
        int errorCode = 400;
        String errorMessage = "Bad request";
        Result<?> result = Result.error(errorCode, errorMessage);
        assertThat(result.getCode()).isEqualTo(errorCode);
        assertThat(result.getMessage()).isEqualTo(errorMessage);
        assertThat(result.getData()).isNull();
        assertThat(result.getTimestamp()).isNotNull();
    }

    @Test
    void testResultRequestId() {
        String requestId = "test-request-id-123";
        Result<?> result = Result.success("data").requestId(requestId);
        assertThat(result.getRequestId()).isEqualTo(requestId);
    }
}

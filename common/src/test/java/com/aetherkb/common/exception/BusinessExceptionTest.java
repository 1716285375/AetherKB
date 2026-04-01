package com.aetherkb.common.exception;

import com.aetherkb.common.enums.ErrorCodeEnum;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * BusinessException 业务异常测试
 */
class BusinessExceptionTest {

    @Test
    void testBusinessExceptionWithErrorCodeEnum() {
        BusinessException exception = new BusinessException(ErrorCodeEnum.USER_NOT_FOUND);
        
        assertThat(exception.getCode()).isEqualTo(40401);
        assertThat(exception.getMessage()).isEqualTo("用户不存在");
        assertThat(exception.getCause()).isNull();
    }

    @Test
    void testBusinessExceptionWithErrorCodeEnumAndCustomMessage() {
        String customMessage = "自定义错误消息";
        BusinessException exception = new BusinessException(ErrorCodeEnum.USER_NOT_FOUND, customMessage);
        
        assertThat(exception.getCode()).isEqualTo(40401);
        assertThat(exception.getMessage()).isEqualTo(customMessage);
        assertThat(exception.getCause()).isNull();
    }

    @Test
    void testBusinessExceptionWithCodeAndMessage() {
        int code = 400;
        String message = "参数错误";
        BusinessException exception = new BusinessException(code, message);
        
        assertThat(exception.getCode()).isEqualTo(code);
        assertThat(exception.getMessage()).isEqualTo(message);
        assertThat(exception.getCause()).isNull();
    }

    @Test
    void testBusinessExceptionWithMessageOnly() {
        String message = "系统繁忙";
        BusinessException exception = new BusinessException(message);
        
        assertThat(exception.getCode()).isEqualTo(50000);
        assertThat(exception.getMessage()).isEqualTo(message);
    }

    @Test
    void testBusinessExceptionWithCause() {
        Exception cause = new IllegalArgumentException("无效参数");
        BusinessException exception = new BusinessException(ErrorCodeEnum.INVALID_ARGUMENT, cause);
        
        assertThat(exception.getCode()).isEqualTo(40000);
        assertThat(exception.getMessage()).isEqualTo("参数不合法");
        assertThat(exception.getCause()).isEqualTo(cause);
    }

    @Test
    void testBusinessExceptionWithCodeMessageAndCause() {
        int code = 500;
        String message = "内部错误";
        Exception cause = new RuntimeException("根本原因");
        BusinessException exception = new BusinessException(code, message, cause);
        
        assertThat(exception.getCode()).isEqualTo(code);
        assertThat(exception.getMessage()).isEqualTo(message);
        assertThat(exception.getCause()).isEqualTo(cause);
    }
}

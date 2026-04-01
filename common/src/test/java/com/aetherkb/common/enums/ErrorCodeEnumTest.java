package com.aetherkb.common.enums;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * ErrorCodeEnum 错误码枚举测试
 */
class ErrorCodeEnumTest {

    @Test
    void testErrorCodeEnumValues() {
        // 系统级错误
        assertThat(ErrorCodeEnum.SUCCESS.getCode()).isEqualTo(200);
        assertThat(ErrorCodeEnum.SUCCESS.getMessage()).isEqualTo("操作成功");
        
        assertThat(ErrorCodeEnum.INTERNAL_ERROR.getCode()).isEqualTo(50000);
        assertThat(ErrorCodeEnum.INTERNAL_ERROR.getMessage()).isEqualTo("系统内部错误");
        
        // 通用错误
        assertThat(ErrorCodeEnum.INVALID_ARGUMENT.getCode()).isEqualTo(40000);
        assertThat(ErrorCodeEnum.INVALID_ARGUMENT.getMessage()).isEqualTo("参数不合法");
        
        // 认证鉴权错误
        assertThat(ErrorCodeEnum.UNAUTHORIZED.getCode()).isEqualTo(40100);
        assertThat(ErrorCodeEnum.UNAUTHORIZED.getMessage()).isEqualTo("未授权访问");
        
        assertThat(ErrorCodeEnum.FORBIDDEN.getCode()).isEqualTo(40300);
        assertThat(ErrorCodeEnum.FORBIDDEN.getMessage()).isEqualTo("无权限访问");
        
        // 资源相关错误
        assertThat(ErrorCodeEnum.NOT_FOUND.getCode()).isEqualTo(40400);
        assertThat(ErrorCodeEnum.NOT_FOUND.getMessage()).isEqualTo("资源不存在");
        
        // 用户业务错误
        assertThat(ErrorCodeEnum.USER_ALREADY_EXISTS.getCode()).isEqualTo(10001);
        assertThat(ErrorCodeEnum.USER_ALREADY_EXISTS.getMessage()).isEqualTo("用户已存在");
        
        assertThat(ErrorCodeEnum.USERNAME_OR_PASSWORD_ERROR.getCode()).isEqualTo(10002);
        assertThat(ErrorCodeEnum.USERNAME_OR_PASSWORD_ERROR.getMessage()).isEqualTo("用户名或密码错误");
        
        // 知识库业务错误
        assertThat(ErrorCodeEnum.KNOWLEDGE_BASE_NOT_FOUND.getCode()).isEqualTo(20002);
        assertThat(ErrorCodeEnum.KNOWLEDGE_BASE_NOT_FOUND.getMessage()).isEqualTo("知识库不存在");
        
        // 任务业务错误
        assertThat(ErrorCodeEnum.TASK_NOT_FOUND.getCode()).isEqualTo(30001);
        assertThat(ErrorCodeEnum.TASK_NOT_FOUND.getMessage()).isEqualTo("任务不存在");
        
        // 聊天业务错误
        assertThat(ErrorCodeEnum.CONVERSATION_NOT_EXIST.getCode()).isEqualTo(41001);
        assertThat(ErrorCodeEnum.CONVERSATION_NOT_EXIST.getMessage()).isEqualTo("会话不存在");
        
        // 数据校验错误
        assertThat(ErrorCodeEnum.VALIDATION_ERROR.getCode()).isEqualTo(42200);
        assertThat(ErrorCodeEnum.VALIDATION_ERROR.getMessage()).isEqualTo("数据校验失败");
    }

    @Test
    void testGetByCode() {
        ErrorCodeEnum enum1 = ErrorCodeEnum.getByCode(50000);
        assertThat(enum1).isEqualTo(ErrorCodeEnum.INTERNAL_ERROR);
        
        ErrorCodeEnum enum2 = ErrorCodeEnum.getByCode(40000);
        assertThat(enum2).isEqualTo(ErrorCodeEnum.INVALID_ARGUMENT);
        
        ErrorCodeEnum enum3 = ErrorCodeEnum.getByCode(10001);
        assertThat(enum3).isEqualTo(ErrorCodeEnum.USER_ALREADY_EXISTS);
    }

    @Test
    void testGetByCodeWithInvalidCode() {
        ErrorCodeEnum result = ErrorCodeEnum.getByCode(99999);
        assertThat(result).isNull();
    }
}

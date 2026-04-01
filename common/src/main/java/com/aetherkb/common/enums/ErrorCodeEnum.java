package com.aetherkb.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 错误码枚举
 * 错误码分层设计：
 * - 系统错误：500xx
 * - 参数错误：400xx
 * - 认证鉴权：401xx / 403xx
 * - 用户业务：100xx
 * - 知识库业务：200xx
 * - 任务业务：300xx
 * - 聊天业务：400xx
 */
@Getter
@AllArgsConstructor
public enum ErrorCodeEnum {

    // ==================== 系统级错误 (500xx) ====================
    SUCCESS(200, "操作成功"),
    INTERNAL_ERROR(50000, "系统内部错误"),
    SERVICE_UNAVAILABLE(50300, "服务暂时不可用"),

    // ==================== 通用错误 (400xx) ====================
    INVALID_ARGUMENT(40000, "参数不合法"),
    REQUEST_BODY_MISSING(40001, "请求体不能为空"),
    CONTENT_TYPE_NOT_SUPPORTED(40002, "不支持的 Content-Type"),
    MEDIA_TYPE_NOT_SUPPORTED(40003, "不支持的媒体类型"),

    // ==================== 认证鉴权错误 (401xx/403xx) ====================
    UNAUTHORIZED(40100, "未授权访问"),
    TOKEN_EXPIRED(40101, "Token 已过期"),
    TOKEN_INVALID(40102, "Token 无效"),
    FORBIDDEN(40300, "无权限访问"),

    // ==================== 资源相关错误 (404xx) ====================
    NOT_FOUND(40400, "资源不存在"),
    USER_NOT_FOUND(40401, "用户不存在"),
    DOCUMENT_NOT_FOUND(40402, "文档不存在"),
    CONVERSATION_NOT_FOUND(40403, "会话不存在"),
    MESSAGE_NOT_FOUND(40404, "消息不存在"),

    // ==================== 用户业务错误 (100xx) ====================
    USER_ALREADY_EXISTS(10001, "用户已存在"),
    USERNAME_OR_PASSWORD_ERROR(10002, "用户名或密码错误"),
    PASSWORD_TOO_SIMPLE(10003, "密码过于简单"),
    OLD_PASSWORD_ERROR(10004, "原密码错误"),
    EMAIL_ALREADY_EXISTS(10005, "邮箱已被注册"),
    PHONE_ALREADY_EXISTS(10006, "手机号已被注册"),

    // ==================== 知识库业务错误 (200xx) ====================
    KNOWLEDGE_BASE_ALREADY_EXISTS(20001, "知识库已存在"),
    KNOWLEDGE_BASE_NOT_FOUND(20002, "知识库不存在"),
    DOCUMENT_ALREADY_EXISTS(20003, "文档已存在"),
    DOCUMENT_PROCESSING_FAILED(20004, "文档处理失败"),
    DOCUMENT_STATUS_ERROR(20005, "文档状态错误"),
    CHUNK_NOT_FOUND(20006, "知识片段不存在"),

    // ==================== 任务业务错误 (300xx) ====================
    TASK_NOT_FOUND(30001, "任务不存在"),
    TASK_STATUS_ERROR(30002, "任务状态错误"),
    TASK_TIMEOUT(30003, "任务执行超时"),
    TASK_CANCELLED(30004, "任务已取消"),

    // ==================== 聊天业务错误 (410xx) ====================
    CONVERSATION_NOT_EXIST(41001, "会话不存在"),
    MESSAGE_SEND_FAILED(41002, "消息发送失败"),
    AI_SERVICE_UNAVAILABLE(41003, "AI 服务不可用"),
    MESSAGE_TOO_LONG(41004, "消息内容过长"),

    // ==================== 数据校验错误 ====================
    VALIDATION_ERROR(42200, "数据校验失败"),
    DATA_INTEGRITY_VIOLATION(42201, "数据完整性校验失败");

    /**
     * 错误码
     */
    private final Integer code;

    /**
     * 错误消息
     */
    private final String message;

    /**
     * 根据错误码获取枚举
     *
     * @param code 错误码
     * @return 错误码枚举
     */
    public static ErrorCodeEnum getByCode(Integer code) {
        for (ErrorCodeEnum errorCode : values()) {
            if (errorCode.getCode().equals(code)) {
                return errorCode;
            }
        }
        return null;
    }
}

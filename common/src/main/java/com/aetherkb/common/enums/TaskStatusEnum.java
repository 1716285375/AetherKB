package com.aetherkb.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 任务状态枚举
 */
@Getter
@AllArgsConstructor
public enum TaskStatusEnum {

    /**
     * 等待中
     */
    WAITING(0, "等待中"),

    /**
     * 执行中
     */
    RUNNING(1, "执行中"),

    /**
     * 已完成
     */
    COMPLETED(2, "已完成"),

    /**
     * 失败
     */
    FAILED(3, "失败"),

    /**
     * 已取消
     */
    CANCELLED(4, "已取消"),

    /**
     * 超时
     */
    TIMEOUT(5, "超时");

    private final Integer code;
    private final String description;

    /**
     * 根据 code 获取枚举
     */
    public static TaskStatusEnum getByCode(Integer code) {
        for (TaskStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }
}

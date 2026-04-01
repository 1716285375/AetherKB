package com.aetherkb.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 文档状态枚举
 */
@Getter
@AllArgsConstructor
public enum DocumentStatusEnum {

    /**
     * 待处理
     */
    PENDING(0, "待处理"),

    /**
     * 处理中
     */
    PROCESSING(1, "处理中"),

    /**
     * 已完成
     */
    COMPLETED(2, "已完成"),

    /**
     * 失败
     */
    FAILED(3, "失败"),

    /**
     * 已删除
     */
    DELETED(4, "已删除");

    private final Integer code;
    private final String description;

    /**
     * 根据 code 获取枚举
     */
    public static DocumentStatusEnum getByCode(Integer code) {
        for (DocumentStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }
}

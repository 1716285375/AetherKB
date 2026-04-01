package com.aetherkb.common.constant;

/**
 * 通用常量
 */
public final class CommonConstants {

    private CommonConstants() {
        throw new IllegalStateException("Constant class");
    }

    // ==================== 数字常量 ====================
    /**
     * 零
     */
    public static final Integer ZERO = 0;

    /**
     * 一
     */
    public static final Integer ONE = 1;

    /**
     * 默认页码
     */
    public static final Integer DEFAULT_PAGE = 1;

    /**
     * 默认每页大小
     */
    public static final Integer DEFAULT_PAGE_SIZE = 10;

    /**
     * 最大每页大小
     */
    public static final Integer MAX_PAGE_SIZE = 100;

    // ==================== 字符串常量 ====================
    /**
     * 空字符串
     */
    public static final String EMPTY = "";

    /**
     * 逗号
     */
    public static final String COMMA = ",";

    /**
     * 分号
     */
    public static final String SEMICOLON = ";";

    /**
     * 冒号
     */
    public static final String COLON = ":";

    /**
     * 空格
     */
    public static final String SPACE = " ";

    /**
     * 连接符 -
     */
    public static final String DASH = "-";

    /**
     * 连接符 _
     */
    public static final String UNDERSCORE = "_";

    /**
     * 斜杠
     */
    public static final String SLASH = "/";

    /**
     * 反斜杠
     */
    public static final String BACKSLASH = "\\";

    /**
     * 点
     */
    public static final String DOT = ".";

    /**
     * @符号
     */
    public static final String AT = "@";

    // ==================== 布尔常量 ====================
    /**
     * 是/真
     */
    public static final Integer YES = 1;

    /**
     * 否/假
     */
    public static final Integer NO = 0;

    // ==================== 状态常量 ====================
    /**
     * 启用状态
     */
    public static final Integer STATUS_ENABLE = 1;

    /**
     * 禁用状态
     */
    public static final Integer STATUS_DISABLE = 0;

    // ==================== 删除标记常量 ====================
    /**
     * 未删除
     */
    public static final Integer DELETED_NO = 0;

    /**
     * 已删除
     */
    public static final Integer DELETED_YES = 1;
}

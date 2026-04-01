package com.aetherkb.common.constant;

/**
 * 安全相关常量
 */
public final class SecurityConstants {

    private SecurityConstants() {
        throw new IllegalStateException("Constant class");
    }

    // ==================== Token 相关常量 ====================
    /**
     * Token 前缀
     */
    public static final String TOKEN_PREFIX = "Bearer ";

    /**
     * Token header 名称
     */
    public static final String TOKEN_HEADER = "Authorization";

    /**
     * Token 密钥（实际使用中应从配置文件读取）
     */
    public static final String TOKEN_SECRET_KEY = "aetherkb-secret-key-2026";

    /**
     * Token 过期时间（默认 7 天，单位：毫秒）
     */
    public static final long TOKEN_EXPIRATION_TIME = 7 * 24 * 60 * 60 * 1000L;

    /**
     * Refresh Token 过期时间（默认 30 天，单位：毫秒）
     */
    public static final long REFRESH_TOKEN_EXPIRATION_TIME = 30 * 24 * 60 * 60 * 1000L;

    // ==================== 用户信息常量 ====================
    /**
     * 用户 ID header
     */
    public static final String USER_ID_HEADER = "X-User-ID";

    /**
     * 用户名 header
     */
    public static final String USERNAME_HEADER = "X-Username";

    /**
     * 用户角色 header
     */
    public static final String USER_ROLE_HEADER = "X-User-Role";

    // ==================== 权限相关常量 ====================
    /**
     * 管理员角色
     */
    public static final String ROLE_ADMIN = "ADMIN";

    /**
     * 普通用户角色
     */
    public static final String ROLE_USER = "USER";

    /**
     * 访客角色
     */
    public static final String ROLE_GUEST = "GUEST";

    /**
     * 权限前缀
     */
    public static final String PERMISSION_PREFIX = "permission:";

    // ==================== 认证相关常量 ====================
    /**
     * 登录接口
     */
    public static final String LOGIN_PATH = "/api/auth/login";

    /**
     * 登出接口
     */
    public static final String LOGOUT_PATH = "/api/auth/logout";

    /**
     * 注册接口
     */
    public static final String REGISTER_PATH = "/api/auth/register";

    /**
     * 刷新 Token 接口
     */
    public static final String REFRESH_TOKEN_PATH = "/api/auth/refresh";

    // ==================== BCrypt 密码加密常量 ====================
    /**
     * BCrypt 强度（4-31，推荐 10）
     */
    public static final int BCRYPT_STRENGTH = 10;
}

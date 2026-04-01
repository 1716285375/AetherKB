package com.aetherkb.common.constant;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * SecurityConstants 安全相关常量测试
 */
class SecurityConstantsTest {

    @Test
    void testSecurityConstants() {
        // Token 相关
        assertThat(SecurityConstants.TOKEN_PREFIX).isEqualTo("Bearer ");
        assertThat(SecurityConstants.TOKEN_HEADER).isEqualTo("Authorization");
        
        // Token 过期时间（毫秒）
        assertThat(SecurityConstants.TOKEN_EXPIRATION_TIME).isEqualTo(7 * 24 * 60 * 60 * 1000L);
        assertThat(SecurityConstants.REFRESH_TOKEN_EXPIRATION_TIME).isEqualTo(30 * 24 * 60 * 60 * 1000L);
        
        // 用户信息 Header
        assertThat(SecurityConstants.USER_ID_HEADER).isEqualTo("X-User-ID");
        assertThat(SecurityConstants.USERNAME_HEADER).isEqualTo("X-Username");
        assertThat(SecurityConstants.USER_ROLE_HEADER).isEqualTo("X-User-Role");
        
        // 角色常量
        assertThat(SecurityConstants.ROLE_ADMIN).isEqualTo("ADMIN");
        assertThat(SecurityConstants.ROLE_USER).isEqualTo("USER");
        assertThat(SecurityConstants.ROLE_GUEST).isEqualTo("GUEST");
        
        // 权限前缀
        assertThat(SecurityConstants.PERMISSION_PREFIX).isEqualTo("permission:");
        
        // 认证路径
        assertThat(SecurityConstants.LOGIN_PATH).isEqualTo("/api/auth/login");
        assertThat(SecurityConstants.LOGOUT_PATH).isEqualTo("/api/auth/logout");
        assertThat(SecurityConstants.REGISTER_PATH).isEqualTo("/api/auth/register");
        assertThat(SecurityConstants.REFRESH_TOKEN_PATH).isEqualTo("/api/auth/refresh");
        
        // BCrypt 加密强度
        assertThat(SecurityConstants.BCRYPT_STRENGTH).isEqualTo(10);
    }
}

package com.aetherkb.userservice.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.enums.ErrorCodeEnum;
import com.aetherkb.userservice.dto.RefreshTokenRequest;
import com.aetherkb.userservice.entity.User;
import com.aetherkb.userservice.mapper.UserMapper;
import com.aetherkb.userservice.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * TokenServiceImpl 单元测试
 */
class TokenServiceImplTest {

    @Mock
    private com.aetherkb.userservice.utils.JwtUtils jwtUtils;

    @Mock
    private UserMapper userMapper;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private TokenServiceImpl tokenService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void testRefreshToken_Success() {
        // 准备测试数据
        String refreshToken = "valid-refresh-token";
        Long userId = 1L;

        Claims claims = mock(Claims.class);
        when(claims.get("userId")).thenReturn(userId);
        when(claims.getExpiration()).thenReturn(new Date(System.currentTimeMillis() + 3600000));
        
        User user = new User();
        user.setId(userId);
        user.setUsername("testuser");

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken(refreshToken);

        // 模拟行为
        when(jwtUtils.validateToken(anyString())).thenReturn(true);
        when(jwtUtils.parseToken(anyString())).thenReturn(claims);
        when(userMapper.selectById(userId)).thenReturn(user);
        when(jwtUtils.generateAccessToken(any())).thenReturn("new-access-token");
        when(jwtUtils.generateRefreshToken(any())).thenReturn("new-refresh-token");
        when(valueOperations.get(anyString())).thenReturn(null);

        // 执行测试
        var result = tokenService.refreshToken(request);

        // 验证结果
        assertNotNull(result);
        assertEquals("new-access-token", result.getAccessToken());
        assertEquals("new-refresh-token", result.getRefreshToken());
        assertNotNull(result.getUser());
        assertEquals("testuser", result.getUser().getUsername());

        verify(jwtUtils, times(1)).validateToken(refreshToken);
        verify(jwtUtils, times(1)).parseToken(refreshToken);
        verify(userMapper, times(1)).selectById(userId);
        verify(jwtUtils, times(1)).generateAccessToken(any());
        verify(jwtUtils, times(1)).generateRefreshToken(any());
    }

    @Test
    void testRefreshToken_InvalidToken() {
        // 准备测试数据
        String refreshToken = "invalid-refresh-token";

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken(refreshToken);

        // 模拟行为
        when(jwtUtils.validateToken(refreshToken)).thenReturn(false);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            tokenService.refreshToken(request);
        });

        assertEquals(ErrorCodeEnum.UNAUTHORIZED.getCode(), exception.getCode());
        verify(jwtUtils, times(1)).validateToken(refreshToken);
        verify(jwtUtils, never()).parseToken(anyString());
        verify(userMapper, never()).selectById(anyLong());
    }

    @Test
    void testRefreshToken_UserNotFound() {
        // 准备测试数据
        String refreshToken = "valid-refresh-token";
        Long userId = 999L;

        Claims claims = mock(Claims.class);
        when(claims.get("userId")).thenReturn(userId);

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken(refreshToken);

        // 模拟行为
        when(jwtUtils.validateToken(refreshToken)).thenReturn(true);
        when(jwtUtils.parseToken(refreshToken)).thenReturn(claims);
        when(userMapper.selectById(userId)).thenReturn(null);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            tokenService.refreshToken(request);
        });

        assertEquals(ErrorCodeEnum.USER_NOT_FOUND.getCode(), exception.getCode());
        verify(jwtUtils, times(1)).validateToken(refreshToken);
        verify(jwtUtils, times(1)).parseToken(refreshToken);
        verify(userMapper, times(1)).selectById(userId);
    }

    @Test
    void testLogout_Success() {
        // 准备测试数据
        String accessToken = "valid-access-token";

        Claims claims = mock(Claims.class);
        Date expiration = new Date(System.currentTimeMillis() + 3600000); // 1 小时后过期
        when(claims.getExpiration()).thenReturn(expiration);

        // 模拟行为
        when(jwtUtils.parseToken(accessToken)).thenReturn(claims);
        doNothing().when(valueOperations).set(anyString(), any(), anyLong(), any(TimeUnit.class));

        // 执行测试
        tokenService.logout(accessToken);

        // 验证行为
        verify(jwtUtils, times(1)).parseToken(accessToken);
        verify(valueOperations, times(1)).set(anyString(), any(), anyLong(), any(TimeUnit.class));
    }

    @Test
    void testValidateToken_ValidToken() {
        // 准备测试数据
        String token = "valid-token";

        // 模拟行为
        when(redisTemplate.hasKey(anyString())).thenReturn(false);
        when(jwtUtils.validateToken(token)).thenReturn(true);

        // 执行测试
        boolean result = tokenService.validateToken(token);

        // 验证结果
        assertTrue(result);
        verify(redisTemplate, times(1)).hasKey(anyString());
        verify(jwtUtils, times(1)).validateToken(token);
    }

    @Test
    void testValidateToken_BlacklistedToken() {
        // 准备测试数据
        String token = "blacklisted-token";

        // 模拟行为
        when(redisTemplate.hasKey(anyString())).thenReturn(true);

        // 执行测试
        boolean result = tokenService.validateToken(token);

        // 验证结果
        assertFalse(result);
        verify(redisTemplate, times(1)).hasKey(anyString());
        verify(jwtUtils, never()).validateToken(anyString());
    }

    @Test
    void testValidateToken_InvalidToken() {
        // 准备测试数据
        String token = "invalid-token";

        // 模拟行为
        when(redisTemplate.hasKey(anyString())).thenReturn(false);
        when(jwtUtils.validateToken(token)).thenReturn(false);

        // 执行测试
        boolean result = tokenService.validateToken(token);

        // 验证结果
        assertFalse(result);
        verify(redisTemplate, times(1)).hasKey(anyString());
        verify(jwtUtils, times(1)).validateToken(token);
    }

    @Test
    void testGetUserIdFromToken_Success() {
        // 准备测试数据
        String token = "valid-token";
        Long userId = 1L;

        Claims claims = mock(Claims.class);
        when(claims.get("userId")).thenReturn(userId);

        // 模拟行为
        when(jwtUtils.parseToken(token)).thenReturn(claims);

        // 执行测试
        Long result = tokenService.getUserIdFromToken(token);

        // 验证结果
        assertEquals(userId, result);
        verify(jwtUtils, times(1)).parseToken(token);
    }

    @Test
    void testGetUserIdFromToken_InvalidToken() {
        // 准备测试数据
        String token = "invalid-token";

        // 模拟行为
        when(jwtUtils.parseToken(token)).thenThrow(new RuntimeException("Invalid token"));

        // 执行测试并验证异常
        assertThrows(RuntimeException.class, () -> {
            tokenService.getUserIdFromToken(token);
        });

        verify(jwtUtils, times(1)).parseToken(token);
    }
}

# user-service 单元测试与集成测试

## 1. 单元测试示例

### 1.1 UserService 单元测试

```java
package com.aetherkb.userservice.service.impl;

import com.aetherkb.userservice.entity.User;
import com.aetherkb.userservice.mapper.UserMapper;
import com.aetherkb.userservice.service.impl.UserServiceImpl;
import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.enums.ErrorCodeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testRegister_Success() {
        // 准备测试数据
        User user = new User();
        user.setUsername("testuser");
        user.setPassword("password123");
        user.setEmail("test@example.com");

        // 模拟行为
        when(userMapper.selectByUsername("testuser")).thenReturn(null);
        when(userMapper.insert(any(User.class))).thenReturn(1);

        // 执行测试
        User result = userService.register(user);

        // 验证结果
        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        verify(userMapper, times(1)).selectByUsername("testuser");
        verify(userMapper, times(1)).insert(any(User.class));
    }

    @Test
    void testRegister_UserExists() {
        // 准备测试数据
        User user = new User();
        user.setUsername("existinguser");

        // 模拟行为
        when(userMapper.selectByUsername("existinguser")).thenReturn(new User());

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.register(user);
        });

        assertEquals(ErrorCodeEnum.USER_EXIST.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectByUsername("existinguser");
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void testLogin_Success() {
        // 准备测试数据
        String username = "testuser";
        String password = "password123";

        User user = new User();
        user.setId(1L);
        user.setUsername(username);
        user.setPassword("$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW"); // 加密后的密码

        // 模拟行为
        when(userMapper.selectByUsername(username)).thenReturn(user);

        // 执行测试
        User result = userService.login(username, password);

        // 验证结果
        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(userMapper, times(1)).selectByUsername(username);
    }

    @Test
    void testLogin_UserNotFound() {
        // 准备测试数据
        String username = "nonexistent";
        String password = "password123";

        // 模拟行为
        when(userMapper.selectByUsername(username)).thenReturn(null);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.login(username, password);
        });

        assertEquals(ErrorCodeEnum.USER_NOT_FOUND.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectByUsername(username);
    }

    @Test
    void testLogin_PasswordError() {
        // 准备测试数据
        String username = "testuser";
        String password = "wrongpassword";

        User user = new User();
        user.setUsername(username);
        user.setPassword("$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW"); // 加密后的密码

        // 模拟行为
        when(userMapper.selectByUsername(username)).thenReturn(user);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.login(username, password);
        });

        assertEquals(ErrorCodeEnum.PASSWORD_ERROR.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectByUsername(username);
    }

    @Test
    void testGetUserById_Success() {
        // 准备测试数据
        Long userId = 1L;

        User user = new User();
        user.setId(userId);
        user.setUsername("testuser");

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(user);

        // 执行测试
        User result = userService.getUserById(userId);

        // 验证结果
        assertNotNull(result);
        assertEquals(userId, result.getId());
        verify(userMapper, times(1)).selectById(userId);
    }

    @Test
    void testGetUserById_UserNotFound() {
        // 准备测试数据
        Long userId = 999L;

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(null);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.getUserById(userId);
        });

        assertEquals(ErrorCodeEnum.USER_NOT_FOUND.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectById(userId);
    }

    @Test
    void testUpdateUser_Success() {
        // 准备测试数据
        Long userId = 1L;

        User user = new User();
        user.setId(userId);
        user.setUsername("updateduser");
        user.setEmail("updated@example.com");

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(new User());
        when(userMapper.updateById(any(User.class))).thenReturn(1);

        // 执行测试
        User result = userService.updateUser(userId, user);

        // 验证结果
        assertNotNull(result);
        assertEquals("updateduser", result.getUsername());
        verify(userMapper, times(1)).selectById(userId);
        verify(userMapper, times(1)).updateById(any(User.class));
    }

    @Test
    void testUpdateUser_UserNotFound() {
        // 准备测试数据
        Long userId = 999L;

        User user = new User();
        user.setId(userId);

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(null);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.updateUser(userId, user);
        });

        assertEquals(ErrorCodeEnum.USER_NOT_FOUND.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectById(userId);
        verify(userMapper, never()).updateById(any(User.class));
    }

    @Test
    void testResetPassword_Success() {
        // 准备测试数据
        Long userId = 1L;
        String newPassword = "newpassword123";

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(new User());
        when(userMapper.updateById(any(User.class))).thenReturn(1);

        // 执行测试
        boolean result = userService.resetPassword(userId, newPassword);

        // 验证结果
        assertTrue(result);
        verify(userMapper, times(1)).selectById(userId);
        verify(userMapper, times(1)).updateById(any(User.class));
    }

    @Test
    void testResetPassword_UserNotFound() {
        // 准备测试数据
        Long userId = 999L;
        String newPassword = "newpassword123";

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(null);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.resetPassword(userId, newPassword);
        });

        assertEquals(ErrorCodeEnum.USER_NOT_FOUND.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectById(userId);
        verify(userMapper, never()).updateById(any(User.class));
    }
}
```

### 1.2 TokenService 单元测试

```java
package com.aetherkb.userservice.service.impl;

import com.aetherkb.userservice.service.impl.TokenServiceImpl;
import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.enums.ErrorCodeEnum;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.Date;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TokenServiceImplTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @InjectMocks
    private TokenServiceImpl tokenService;

    private final String secret = "test-secret-key";
    private final long accessTokenExpiration = 3600000L; // 1小时
    private final long refreshTokenExpiration = 86400000L; // 24小时

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // 设置测试用的配置
        tokenService.setSecret(secret);
        tokenService.setAccessTokenExpiration(accessTokenExpiration);
        tokenService.setRefreshTokenExpiration(refreshTokenExpiration);
    }

    @Test
    void testGenerateAccessToken_Success() {
        // 准备测试数据
        Long userId = 1L;

        // 执行测试
        String token = tokenService.generateAccessToken(userId);

        // 验证结果
        assertNotNull(token);
        // 验证令牌是否有效
        Claims claims = Jwts.parser().setSigningKey(secret.getBytes()).parseClaimsJws(token).getBody();
        assertEquals(userId, claims.get("userId", Long.class));
        assertNotNull(claims.getExpiration());
    }

    @Test
    void testGenerateRefreshToken_Success() {
        // 准备测试数据
        Long userId = 1L;

        // 执行测试
        String token = tokenService.generateRefreshToken(userId);

        // 验证结果
        assertNotNull(token);
        // 验证令牌是否有效
        Claims claims = Jwts.parser().setSigningKey(secret.getBytes()).parseClaimsJws(token).getBody();
        assertEquals(userId, claims.get("userId", Long.class));
        assertNotNull(claims.getExpiration());
    }

    @Test
    void testValidateToken_ValidToken() {
        // 准备测试数据
        Long userId = 1L;
        String token = tokenService.generateAccessToken(userId);

        // 执行测试
        Long result = tokenService.validateToken(token);

        // 验证结果
        assertEquals(userId, result);
    }

    @Test
    void testValidateToken_InvalidToken() {
        // 准备测试数据
        String invalidToken = "invalid-token";

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            tokenService.validateToken(invalidToken);
        });

        assertEquals(ErrorCodeEnum.TOKEN_INVALID.getCode(), exception.getCode());
    }

    @Test
    void testValidateToken_ExpiredToken() {
        // 准备测试数据
        Long userId = 1L;
        // 生成过期令牌
        String expiredToken = Jwts.builder()
                .setSubject(userId.toString())
                .claim("userId", userId)
                .setExpiration(new Date(System.currentTimeMillis() - 1000))
                .signWith(SignatureAlgorithm.HS256, secret.getBytes())
                .compact();

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            tokenService.validateToken(expiredToken);
        });

        assertEquals(ErrorCodeEnum.TOKEN_EXPIRED.getCode(), exception.getCode());
    }

    @Test
    void testRefreshToken_Success() {
        // 准备测试数据
        Long userId = 1L;
        String refreshToken = tokenService.generateRefreshToken(userId);

        // 模拟行为
        when(redisTemplate.hasKey(anyString())).thenReturn(false);
        doNothing().when(redisTemplate).opsForValue().set(anyString(), any(), anyLong(), any(TimeUnit.class));

        // 执行测试
        String newAccessToken = tokenService.refreshToken(refreshToken);

        // 验证结果
        assertNotNull(newAccessToken);
        verify(redisTemplate, times(1)).hasKey(anyString());
        verify(redisTemplate, times(1)).opsForValue().set(anyString(), any(), anyLong(), any(TimeUnit.class));
    }

    @Test
    void testRefreshToken_BlacklistedToken() {
        // 准备测试数据
        Long userId = 1L;
        String refreshToken = tokenService.generateRefreshToken(userId);

        // 模拟行为
        when(redisTemplate.hasKey(anyString())).thenReturn(true);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            tokenService.refreshToken(refreshToken);
        });

        assertEquals(ErrorCodeEnum.TOKEN_INVALID.getCode(), exception.getCode());
        verify(redisTemplate, times(1)).hasKey(anyString());
    }

    @Test
    void testLogout_Success() {
        // 准备测试数据
        String token = tokenService.generateAccessToken(1L);

        // 模拟行为
        doNothing().when(redisTemplate).opsForValue().set(anyString(), any(), anyLong(), any(TimeUnit.class));

        // 执行测试
        boolean result = tokenService.logout(token);

        // 验证结果
        assertTrue(result);
        verify(redisTemplate, times(1)).opsForValue().set(anyString(), any(), anyLong(), any(TimeUnit.class));
    }
}
```

## 2. 集成测试示例

### 2.1 UserController 集成测试

```java
package com.aetherkb.userservice.controller;

import com.aetherkb.userservice.dto.LoginRequest;
import com.aetherkb.userservice.dto.RegisterRequest;
import com.aetherkb.userservice.dto.UserUpdateRequest;
import com.aetherkb.userservice.entity.User;
import com.aetherkb.userservice.service.UserService;
import com.aetherkb.userservice.service.TokenService;
import com.aetherkb.common.dto.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private TokenService tokenService;

    @Autowired
    private ObjectMapper objectMapper;

    private User testUser;
    private String testToken;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setEmail("test@example.com");

        testToken = "Bearer test-token";
    }

    @Test
    void testRegister_Success() throws Exception {
        // 准备测试数据
        RegisterRequest request = new RegisterRequest();
        request.setUsername("testuser");
        request.setPassword("password123");
        request.setEmail("test@example.com");

        // 模拟行为
        when(userService.register(any(User.class))).thenReturn(testUser);
        when(tokenService.generateAccessToken(anyLong())).thenReturn("access-token");
        when(tokenService.generateRefreshToken(anyLong())).thenReturn("refresh-token");

        // 执行测试
        mockMvc.perform(post("/user/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("testuser"))
                .andExpect(jsonPath("$.data.token").exists())
                .andExpect(jsonPath("$.data.refreshToken").exists());
    }

    @Test
    void testLogin_Success() throws Exception {
        // 准备测试数据
        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("password123");

        // 模拟行为
        when(userService.login(anyString(), anyString())).thenReturn(testUser);
        when(tokenService.generateAccessToken(anyLong())).thenReturn("access-token");
        when(tokenService.generateRefreshToken(anyLong())).thenReturn("refresh-token");

        // 执行测试
        mockMvc.perform(post("/user/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("testuser"))
                .andExpect(jsonPath("$.data.token").exists())
                .andExpect(jsonPath("$.data.refreshToken").exists());
    }

    @Test
    void testGetUserInfo_Success() throws Exception {
        // 模拟行为
        when(userService.getUserById(anyLong())).thenReturn(testUser);

        // 执行测试
        mockMvc.perform(get("/user/info")
                .header("Authorization", testToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("testuser"))
                .andExpect(jsonPath("$.data.email").value("test@example.com"));
    }

    @Test
    void testUpdateUser_Success() throws Exception {
        // 准备测试数据
        UserUpdateRequest request = new UserUpdateRequest();
        request.setUsername("updateduser");
        request.setEmail("updated@example.com");

        User updatedUser = new User();
        updatedUser.setId(1L);
        updatedUser.setUsername("updateduser");
        updatedUser.setEmail("updated@example.com");

        // 模拟行为
        when(userService.updateUser(anyLong(), any(User.class))).thenReturn(updatedUser);

        // 执行测试
        mockMvc.perform(put("/user/update")
                .header("Authorization", testToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("updateduser"))
                .andExpect(jsonPath("$.data.email").value("updated@example.com"));
    }

    @Test
    void testResetPassword_Success() throws Exception {
        // 准备测试数据
        String newPassword = "newpassword123";

        // 模拟行为
        when(userService.resetPassword(anyLong(), anyString())).thenReturn(true);

        // 执行测试
        mockMvc.perform(post("/user/reset-password")
                .header("Authorization", testToken)
                .param("newPassword", newPassword))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("密码重置成功"));
    }

    @Test
    void testLogout_Success() throws Exception {
        // 模拟行为
        when(tokenService.logout(anyString())).thenReturn(true);

        // 执行测试
        mockMvc.perform(post("/user/logout")
                .header("Authorization", testToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("登出成功"));
    }
}
```

## 3. 测试执行脚本

### 3.1 单元测试执行脚本

```bash
# 运行 user-service 单元测试
mvn -f user-service/pom.xml test

# 运行 user-service 单元测试并生成覆盖率报告
mvn -f user-service/pom.xml test jacoco:report
```

### 3.2 集成测试执行脚本

```bash
# 运行 user-service 集成测试
mvn -f user-service/pom.xml verify -Dtest=UserControllerTest

# 运行所有测试（单元测试 + 集成测试）
mvn -f user-service/pom.xml verify
```
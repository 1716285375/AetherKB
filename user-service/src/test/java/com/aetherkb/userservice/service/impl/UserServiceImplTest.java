package com.aetherkb.userservice.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.enums.ErrorCodeEnum;
import com.aetherkb.userservice.dto.LoginRequest;
import com.aetherkb.userservice.dto.RegisterRequest;
import com.aetherkb.userservice.dto.UserUpdateRequest;
import com.aetherkb.userservice.entity.User;
import com.aetherkb.userservice.mapper.UserMapper;
import com.aetherkb.userservice.utils.PasswordUtils;
import com.aetherkb.userservice.utils.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * UserServiceImpl 单元测试
 */
class UserServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private com.aetherkb.userservice.utils.PasswordUtils passwordUtils;

    @Mock
    private com.aetherkb.userservice.utils.JwtUtils jwtUtils;

    @InjectMocks
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testRegister_Success() {
        // 准备测试数据
        RegisterRequest request = new RegisterRequest();
        request.setUsername("testuser");
        request.setPassword("password123");
        request.setEmail("test@example.com");

        User savedUser = new User();
        savedUser.setId(1L);
        savedUser.setUsername("testuser");
        savedUser.setEmail("test@example.com");

        // 模拟行为
        when(userMapper.selectByUsername("testuser")).thenReturn(null);
        when(passwordUtils.encrypt("password123")).thenReturn("$2a$10$encryptedPassword");
        when(userMapper.insert(any(User.class))).thenReturn(1);
        when(userMapper.selectById(1L)).thenReturn(savedUser);

        // 执行测试
        var result = userService.register(request);

        // 验证结果
        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        assertEquals("test@example.com", result.getEmail());
        verify(userMapper, times(1)).selectByUsername("testuser");
        verify(passwordUtils, times(1)).encrypt("password123");
        verify(userMapper, times(1)).insert(any(User.class));
    }

    @Test
    void testRegister_UserAlreadyExists() {
        // 准备测试数据
        RegisterRequest request = new RegisterRequest();
        request.setUsername("existinguser");
        request.setPassword("password123");

        // 模拟行为
        when(userMapper.selectByUsername("existinguser")).thenReturn(new User());

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.register(request);
        });

        assertEquals(ErrorCodeEnum.USER_ALREADY_EXISTS.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectByUsername("existinguser");
        verify(passwordUtils, never()).encrypt(anyString());
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void testLogin_Success() {
        // 准备测试数据
        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("password123");

        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setPassword("$2a$10$encryptedPassword");
        user.setStatus(1);

        // 模拟行为
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(passwordUtils.matches("password123", "$2a$10$encryptedPassword")).thenReturn(true);
        when(jwtUtils.generateAccessToken(any())).thenReturn("access-token");
        when(jwtUtils.generateRefreshToken(any())).thenReturn("refresh-token");

        // 执行测试
        var result = userService.login(request);

        // 验证结果
        assertNotNull(result);
        assertNotNull(result.getAccessToken());
        assertNotNull(result.getRefreshToken());
        assertNotNull(result.getUser());
        assertEquals("testuser", result.getUser().getUsername());
        verify(userMapper, times(1)).selectByUsername("testuser");
        verify(passwordUtils, times(1)).matches(anyString(), anyString());
        verify(jwtUtils, times(1)).generateAccessToken(any());
        verify(jwtUtils, times(1)).generateRefreshToken(any());
    }

    @Test
    void testLogin_UserNotFound() {
        // 准备测试数据
        LoginRequest request = new LoginRequest();
        request.setUsername("nonexistent");
        request.setPassword("password123");

        // 模拟行为
        when(userMapper.selectByUsername("nonexistent")).thenReturn(null);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.login(request);
        });

        assertEquals(ErrorCodeEnum.USER_NOT_FOUND.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectByUsername("nonexistent");
    }

    @Test
    void testLogin_WrongPassword() {
        // 准备测试数据
        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("wrongpassword");

        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setPassword("$2a$10$encryptedPassword");
        user.setStatus(1);

        // 模拟行为
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(passwordUtils.matches("wrongpassword", "$2a$10$encryptedPassword")).thenReturn(false);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.login(request);
        });

        assertEquals(ErrorCodeEnum.USERNAME_OR_PASSWORD_ERROR.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectByUsername("testuser");
        verify(passwordUtils, times(1)).matches(anyString(), anyString());
    }

    @Test
    void testLogin_UserDisabled() {
        // 准备测试数据
        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("password123");

        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setPassword("$2a$10$encryptedPassword");
        user.setStatus(0); // 禁用状态

        // 模拟行为
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(passwordUtils.matches("password123", "$2a$10$encryptedPassword")).thenReturn(true);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.login(request);
        });

        assertEquals(ErrorCodeEnum.FORBIDDEN.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectByUsername("testuser");
    }

    @Test
    void testGetCurrentUser_Success() {
        // 准备测试数据
        Long userId = 1L;
        User user = new User();
        user.setId(userId);
        user.setUsername("testuser");
        user.setEmail("test@example.com");

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(user);

        // 执行测试
        var result = userService.getCurrentUser(userId);

        // 验证结果
        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        assertEquals("test@example.com", result.getEmail());
        verify(userMapper, times(1)).selectById(userId);
    }

    @Test
    void testGetCurrentUser_UserNotFound() {
        // 准备测试数据
        Long userId = 999L;

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(null);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.getCurrentUser(userId);
        });

        assertEquals(ErrorCodeEnum.USER_NOT_FOUND.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectById(userId);
    }

    @Test
    void testUpdateUser_Success() {
        // 准备测试数据
        Long userId = 1L;
        UserUpdateRequest request = new UserUpdateRequest();
        request.setNickname("updateduser");
        request.setEmail("updated@example.com");

        User existingUser = new User();
        existingUser.setId(userId);
        existingUser.setUsername("testuser");
        existingUser.setEmail("old@example.com");

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(existingUser);
        when(userMapper.updateById(any(User.class))).thenReturn(1);

        // 执行测试
        var result = userService.updateUser(userId, request);

        // 验证结果
        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        assertEquals("updated@example.com", result.getEmail());
        verify(userMapper, times(1)).selectById(userId);
        verify(userMapper, times(1)).updateById(any(User.class));
    }

    @Test
    void testUpdateUser_UserNotFound() {
        // 准备测试数据
        Long userId = 999L;
        UserUpdateRequest request = new UserUpdateRequest();
        request.setNickname("updateduser");

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(null);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.updateUser(userId, request);
        });

        assertEquals(ErrorCodeEnum.USER_NOT_FOUND.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectById(userId);
        verify(userMapper, never()).updateById(any(User.class));
    }

    @Test
    void testResetPassword_Success() {
        // 准备测试数据
        Long userId = 1L;
        String oldPassword = "oldpassword123";
        String newPassword = "newpassword123";

        User user = new User();
        user.setId(userId);
        user.setPassword("$2a$10$encryptedOldPassword");

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(user);
        when(passwordUtils.matches(oldPassword, "$2a$10$encryptedOldPassword")).thenReturn(true);
        when(passwordUtils.encrypt(newPassword)).thenReturn("$2a$10$encryptedNewPassword");
        when(userMapper.updateById(any(User.class))).thenReturn(1);

        // 执行测试
        userService.resetPassword(userId, oldPassword, newPassword);

        // 验证结果
        verify(userMapper, times(1)).selectById(userId);
        verify(passwordUtils, times(1)).matches(anyString(), anyString());
        verify(passwordUtils, times(1)).encrypt(newPassword);
        verify(userMapper, times(1)).updateById(any(User.class));
    }

    @Test
    void testResetPassword_UserNotFound() {
        // 准备测试数据
        Long userId = 999L;
        String oldPassword = "oldpassword123";
        String newPassword = "newpassword123";

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(null);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.resetPassword(userId, oldPassword, newPassword);
        });

        assertEquals(ErrorCodeEnum.USER_NOT_FOUND.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectById(userId);
        verify(passwordUtils, never()).matches(anyString(), anyString());
        verify(passwordUtils, never()).encrypt(anyString());
    }

    @Test
    void testResetPassword_WrongOldPassword() {
        // 准备测试数据
        Long userId = 1L;
        String oldPassword = "wrongpassword";
        String newPassword = "newpassword123";

        User user = new User();
        user.setId(userId);
        user.setPassword("$2a$10$encryptedOldPassword");

        // 模拟行为
        when(userMapper.selectById(userId)).thenReturn(user);
        when(passwordUtils.matches(anyString(), anyString())).thenReturn(false);

        // 执行测试并验证异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            userService.resetPassword(userId, oldPassword, newPassword);
        });

        assertEquals(ErrorCodeEnum.OLD_PASSWORD_ERROR.getCode(), exception.getCode());
        verify(userMapper, times(1)).selectById(userId);
        verify(passwordUtils, times(1)).matches(anyString(), anyString());
        verify(passwordUtils, never()).encrypt(anyString());
    }

    @Test
    void testFindByUsername_Success() {
        // 准备测试数据
        String username = "testuser";
        User user = new User();
        user.setId(1L);
        user.setUsername(username);

        // 模拟行为
        when(userMapper.selectByUsername(username)).thenReturn(user);

        // 执行测试
        var result = userService.findByUsername(username);

        // 验证结果
        assertNotNull(result);
        assertEquals(username, result.getUsername());
        verify(userMapper, times(1)).selectByUsername(username);
    }

    @Test
    void testFindByUsername_NotFound() {
        // 准备测试数据
        String username = "nonexistent";

        // 模拟行为
        when(userMapper.selectByUsername(username)).thenReturn(null);

        // 执行测试
        var result = userService.findByUsername(username);

        // 验证结果
        assertNull(result);
        verify(userMapper, times(1)).selectByUsername(username);
    }
}

package com.aetherkb.userservice.controller;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.exception.GlobalExceptionHandler;
import com.aetherkb.userservice.dto.LoginRequest;
import com.aetherkb.userservice.dto.RegisterRequest;
import com.aetherkb.userservice.dto.UserUpdateRequest;
import com.aetherkb.userservice.service.TokenService;
import com.aetherkb.userservice.service.UserService;
import com.aetherkb.userservice.vo.LoginVO;
import com.aetherkb.userservice.vo.UserVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * UserController 单元测试
 */
@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    private MockMvc mockMvc;

    @Mock
    private UserService userService;

    @Mock
    private TokenService tokenService;

    @InjectMocks
    private UserController userController;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(userController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        // 模拟已认证用户：principal=userId, credentials=token
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                1L, "test-token", Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testRegister_Success() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("testuser");
        request.setPassword("password123");
        request.setEmail("test@example.com");

        UserVO userVO = new UserVO();
        userVO.setId(1L);
        userVO.setUsername("testuser");
        userVO.setEmail("test@example.com");

        when(userService.register(any(RegisterRequest.class))).thenReturn(userVO);

        mockMvc.perform(post("/api/user/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("testuser"))
                .andExpect(jsonPath("$.data.email").value("test@example.com"));
    }

    @Test
    void testLogin_Success() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("password123");

        UserVO userVO = new UserVO();
        userVO.setId(1L);
        userVO.setUsername("testuser");
        userVO.setEmail("test@example.com");

        LoginVO loginVO = new LoginVO();
        loginVO.setUser(userVO);
        loginVO.setAccessToken("access-token");
        loginVO.setRefreshToken("refresh-token");

        when(userService.login(any(LoginRequest.class))).thenReturn(loginVO);

        mockMvc.perform(post("/api/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.user.username").value("testuser"))
                .andExpect(jsonPath("$.data.accessToken").value("access-token"))
                .andExpect(jsonPath("$.data.refreshToken").value("refresh-token"));
    }

    @Test
    void testLogin_Failure() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("wrongpassword");

        when(userService.login(any(LoginRequest.class)))
                .thenThrow(new BusinessException(401, "用户名或密码错误"));

        // GlobalExceptionHandler 处理 BusinessException 时返回 HTTP 200，错误码在响应体中
        mockMvc.perform(post("/api/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void testGetCurrentUser_Success() throws Exception {
        UserVO userVO = new UserVO();
        userVO.setId(1L);
        userVO.setUsername("testuser");
        userVO.setEmail("test@example.com");

        when(userService.getCurrentUser(anyLong())).thenReturn(userVO);

        // 创建认证对象
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                1L, "test-token", Collections.emptyList());

        mockMvc.perform(get("/api/user/info")
                        .principal(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("testuser"))
                .andExpect(jsonPath("$.data.email").value("test@example.com"));
    }

    @Test
    void testUpdateUser_Success() throws Exception {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setNickname("newnickname");
        request.setEmail("updated@example.com");

        UserVO updatedUserVO = new UserVO();
        updatedUserVO.setId(1L);
        updatedUserVO.setUsername("testuser");
        updatedUserVO.setEmail("updated@example.com");

        when(userService.updateUser(anyLong(), any(UserUpdateRequest.class))).thenReturn(updatedUserVO);

        // 创建认证对象
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                1L, "test-token", Collections.emptyList());

        mockMvc.perform(put("/api/user/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .principal(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.email").value("updated@example.com"));
    }

    @Test
    void testLogout_Success() throws Exception {
        doNothing().when(tokenService).logout(anyString());

        // 创建认证对象
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                1L, "test-token", Collections.emptyList());

        mockMvc.perform(post("/api/user/logout")
                        .principal(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
}

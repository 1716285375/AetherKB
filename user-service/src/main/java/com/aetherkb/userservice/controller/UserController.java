package com.aetherkb.userservice.controller;

import com.aetherkb.common.dto.Result;
import com.aetherkb.userservice.dto.LoginRequest;
import com.aetherkb.userservice.dto.RegisterRequest;
import com.aetherkb.userservice.dto.RefreshTokenRequest;
import com.aetherkb.userservice.dto.UserUpdateRequest;
import com.aetherkb.userservice.service.TokenService;
import com.aetherkb.userservice.service.UserService;
import com.aetherkb.userservice.vo.LoginVO;
import com.aetherkb.userservice.vo.UserVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * 用户控制器
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private TokenService tokenService;

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result<UserVO> register(@RequestBody RegisterRequest request) {
        UserVO userVO = userService.register(request);
        return Result.success(userVO);
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody LoginRequest request) {
        LoginVO loginVO = userService.login(request);
        return Result.success(loginVO);
    }

    /**
     * 刷新令牌
     */
    @PostMapping("/refresh")
    public Result<LoginVO> refresh(@RequestBody RefreshTokenRequest request) {
        LoginVO loginVO = tokenService.refreshToken(request);
        return Result.success(loginVO);
    }

    /**
     * 用户登出
     */
    @PostMapping("/logout")
    public Result<Void> logout(Authentication authentication) {
        // 从认证信息中获取令牌
        String token = authentication.getCredentials().toString();
        tokenService.logout(token);
        return Result.success();
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/info")
    public Result<UserVO> getCurrentUser(Authentication authentication) {
        // 从认证信息中获取用户 ID
        Long userId = (Long) authentication.getPrincipal();
        UserVO userVO = userService.getCurrentUser(userId);
        return Result.success(userVO);
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/update")
    public Result<UserVO> updateUser(@RequestBody UserUpdateRequest request, Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        UserVO userVO = userService.updateUser(userId, request);
        return Result.success(userVO);
    }
}

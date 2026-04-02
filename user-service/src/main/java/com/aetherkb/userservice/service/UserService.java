package com.aetherkb.userservice.service;

import com.aetherkb.userservice.dto.LoginRequest;
import com.aetherkb.userservice.dto.RegisterRequest;
import com.aetherkb.userservice.dto.UserUpdateRequest;
import com.aetherkb.userservice.entity.User;
import com.aetherkb.userservice.vo.LoginVO;
import com.aetherkb.userservice.vo.UserVO;

/**
 * 用户服务接口
 */
public interface UserService {

    /**
     * 用户注册
     *
     * @param request 注册请求
     * @return 用户信息
     */
    UserVO register(RegisterRequest request);

    /**
     * 用户登录
     *
     * @param request 登录请求
     * @return 登录响应（包含令牌）
     */
    LoginVO login(LoginRequest request);

    /**
     * 获取当前用户信息
     *
     * @param userId 用户 ID
     * @return 用户信息
     */
    UserVO getCurrentUser(Long userId);

    /**
     * 更新用户信息
     *
     * @param userId 用户 ID
     * @param request 更新请求
     * @return 更新后的用户信息
     */
    UserVO updateUser(Long userId, UserUpdateRequest request);

    /**
     * 重置密码
     *
     * @param userId 用户 ID
     * @param oldPassword 旧密码
     * @param newPassword 新密码
     */
    void resetPassword(Long userId, String oldPassword, String newPassword);

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户实体
     */
    User findByUsername(String username);
}

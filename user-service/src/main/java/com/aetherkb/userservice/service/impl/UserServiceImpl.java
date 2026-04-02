package com.aetherkb.userservice.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.enums.ErrorCodeEnum;
import com.aetherkb.userservice.dto.LoginRequest;
import com.aetherkb.userservice.dto.RegisterRequest;
import com.aetherkb.userservice.dto.UserUpdateRequest;
import com.aetherkb.userservice.entity.User;
import com.aetherkb.userservice.mapper.UserMapper;
import com.aetherkb.userservice.service.UserService;
import com.aetherkb.userservice.utils.JwtUtils;
import com.aetherkb.userservice.utils.PasswordUtils;
import com.aetherkb.userservice.vo.LoginVO;
import com.aetherkb.userservice.vo.UserVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户服务实现类
 */
@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordUtils passwordUtils;

    @Autowired
    private JwtUtils jwtUtils;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO register(RegisterRequest request) {
        // 检查用户名是否已存在
        if (userMapper.selectByUsername(request.getUsername()) != null) {
            throw new BusinessException(ErrorCodeEnum.USER_ALREADY_EXISTS.getCode(), "用户名已存在");
        }

        // 创建用户
        User user = new User();
        BeanUtils.copyProperties(request, user);
        user.setPassword(passwordUtils.encrypt(request.getPassword()));
        user.setStatus(1); // 启用状态
        userMapper.insert(user);

        // 转换为 VO
        return convertToVO(user);
    }

    @Override
    public LoginVO login(LoginRequest request) {
        // 查找用户
        User user = userMapper.selectByUsername(request.getUsername());
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 验证密码
        if (!passwordUtils.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCodeEnum.USERNAME_OR_PASSWORD_ERROR.getCode(), "密码错误");
        }

        // 验证用户状态
        if (user.getStatus() != 1) {
            throw new BusinessException(ErrorCodeEnum.FORBIDDEN.getCode(), "用户已禁用");
        }

        // 生成令牌
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("username", user.getUsername());

        String accessToken = jwtUtils.generateAccessToken(claims);
        String refreshToken = jwtUtils.generateRefreshToken(claims);

        // 构建响应
        LoginVO loginVO = new LoginVO();
        loginVO.setAccessToken(accessToken);
        loginVO.setRefreshToken(refreshToken);
        loginVO.setUser(convertToVO(user));

        return loginVO;
    }

    @Override
    public UserVO getCurrentUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        return convertToVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO updateUser(Long userId, UserUpdateRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 更新用户信息
        BeanUtils.copyProperties(request, user);
        userMapper.updateById(user);

        return convertToVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 验证旧密码
        if (!passwordUtils.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(ErrorCodeEnum.OLD_PASSWORD_ERROR.getCode(), "旧密码错误");
        }

        // 更新密码
        user.setPassword(passwordUtils.encrypt(newPassword));
        userMapper.updateById(user);
    }

    @Override
    public User findByUsername(String username) {
        return userMapper.selectByUsername(username);
    }

    /**
     * 将 User 实体转换为 UserVO
     *
     * @param user 用户实体
     * @return 用户视图对象
     */
    private UserVO convertToVO(User user) {
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        if (user.getCreateTime() != null) {
            userVO.setCreateTime(user.getCreateTime().toString());
        }
        return userVO;
    }
}

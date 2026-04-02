package com.aetherkb.userservice.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.enums.ErrorCodeEnum;
import com.aetherkb.userservice.dto.RefreshTokenRequest;
import com.aetherkb.userservice.entity.User;
import com.aetherkb.userservice.mapper.UserMapper;
import com.aetherkb.userservice.service.TokenService;
import com.aetherkb.userservice.utils.JwtUtils;
import com.aetherkb.userservice.vo.LoginVO;
import com.aetherkb.userservice.vo.UserVO;
import io.jsonwebtoken.Claims;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 令牌服务实现类
 */
@Service
public class TokenServiceImpl implements TokenService {

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String TOKEN_PREFIX = "token:";
    private static final String BLACKLIST_PREFIX = "blacklist:";

    @Override
    public LoginVO refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();

        // 验证 refresh token
        if (!jwtUtils.validateToken(refreshToken)) {
            throw new BusinessException(ErrorCodeEnum.UNAUTHORIZED.getCode(), "刷新令牌无效");
        }

        // 解析令牌
        Claims claims = jwtUtils.parseToken(refreshToken);
        Long userId = Long.parseLong(claims.get("userId").toString());

        // 查找用户
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 生成新的令牌
        Map<String, Object> newClaims = new HashMap<>();
        newClaims.put("userId", user.getId());
        newClaims.put("username", user.getUsername());

        String accessToken = jwtUtils.generateAccessToken(newClaims);
        String newRefreshToken = jwtUtils.generateRefreshToken(newClaims);

        // 存储到 Redis
        storeToken(accessToken, userId);
        storeToken(newRefreshToken, userId);

        // 构建响应
        UserVO userVO = convertToVO(user);
        LoginVO loginVO = new LoginVO();
        loginVO.setAccessToken(accessToken);
        loginVO.setRefreshToken(newRefreshToken);
        loginVO.setUser(userVO);

        return loginVO;
    }

    @Override
    public void logout(String accessToken) {
        try {
            // 添加到黑名单
            Claims claims = jwtUtils.parseToken(accessToken);
            long expiration = claims.getExpiration().getTime() - System.currentTimeMillis();
            redisTemplate.opsForValue().set(
                BLACKLIST_PREFIX + accessToken, 
                "1", 
                expiration > 0 ? expiration : 1, 
                TimeUnit.MILLISECONDS
            );

            // 从 Redis 中删除
            redisTemplate.delete(TOKEN_PREFIX + accessToken);
        } catch (Exception e) {
            // 忽略异常，确保登出操作不会失败
        }
    }

    @Override
    public boolean validateToken(String token) {
        // 检查是否在黑名单中
        Boolean isBlacklisted = redisTemplate.hasKey(BLACKLIST_PREFIX + token);
        if (Boolean.TRUE.equals(isBlacklisted)) {
            return false;
        }

        // 检查令牌是否有效
        return jwtUtils.validateToken(token);
    }

    @Override
    public Long getUserIdFromToken(String token) {
        Claims claims = jwtUtils.parseToken(token);
        return Long.parseLong(claims.get("userId").toString());
    }

    /**
     * 存储令牌到 Redis
     *
     * @param token 令牌
     * @param userId 用户 ID
     */
    private void storeToken(String token, Long userId) {
        Claims claims = jwtUtils.parseToken(token);
        long expiration = claims.getExpiration().getTime() - System.currentTimeMillis();
        redisTemplate.opsForValue().set(
            TOKEN_PREFIX + token, 
            userId, 
            expiration > 0 ? expiration : 1, 
            TimeUnit.MILLISECONDS
        );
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

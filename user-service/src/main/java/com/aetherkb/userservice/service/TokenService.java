package com.aetherkb.userservice.service;

import com.aetherkb.userservice.dto.RefreshTokenRequest;
import com.aetherkb.userservice.vo.LoginVO;

/**
 * 令牌服务接口
 */
public interface TokenService {

    /**
     * 刷新令牌
     *
     * @param request 刷新令牌请求
     * @return 登录响应（包含新令牌）
     */
    LoginVO refreshToken(RefreshTokenRequest request);

    /**
     * 登出
     *
     * @param accessToken 访问令牌
     */
    void logout(String accessToken);

    /**
     * 验证令牌
     *
     * @param token 令牌
     * @return true-有效，false-无效
     */
    boolean validateToken(String token);

    /**
     * 从令牌中获取用户 ID
     *
     * @param token 令牌
     * @return 用户 ID
     */
    Long getUserIdFromToken(String token);
}

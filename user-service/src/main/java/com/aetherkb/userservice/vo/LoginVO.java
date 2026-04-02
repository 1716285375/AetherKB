package com.aetherkb.userservice.vo;

import lombok.Data;

/**
 * 登录响应视图对象
 */
@Data
public class LoginVO {

    /**
     * 访问令牌
     */
    private String accessToken;

    /**
     * 刷新令牌
     */
    private String refreshToken;

    /**
     * 用户信息
     */
    private UserVO user;
}

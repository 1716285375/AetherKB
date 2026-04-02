package com.aetherkb.userservice.dto;

import lombok.Data;

/**
 * 更新用户信息请求 DTO
 */
@Data
public class UserUpdateRequest {

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 手机号
     */
    private String phone;
}

package com.aetherkb.userservice.dto;

import lombok.Data;

/**
 * 刷新令牌请求 DTO
 */
@Data
public class RefreshTokenRequest {

    /**
     * 刷新令牌
     */
    private String refreshToken;
}

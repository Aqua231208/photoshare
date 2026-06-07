package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 用户注册响应VO
 */
@Data
public class RegisterResponse {
    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 登录Token
     */
    private String token;
}


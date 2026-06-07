package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 用户登录响应VO
 */
@Data
public class LoginResponse {
    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 用户头像URL
     */
    private String avatar;

    /**
     * 登录Token
     */
    private String token;

    /**
     * 用户角色（0=普通用户，1=管理员）
     */
    private Integer role;
}


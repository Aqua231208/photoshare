package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 登录请求DTO
 */
@Data
public class LoginRequest {
    /**
     * 登录类型（1=手机号+密码，2=用户名+密码）
     */
    private Integer loginType;

    /**
     * 用户名（loginType=2时必填）
     */
    private String username;

    /**
     * 手机号（loginType=1时必填）
     */
    private String phone;

    /**
     * 密码
     */
    private String password;
}


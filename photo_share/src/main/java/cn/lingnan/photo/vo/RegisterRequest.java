package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 用户注册请求VO
 */
@Data
public class RegisterRequest {
    /**
     * 用户名（唯一，2-20位，可包含中文、字母、数字、下划线）
     */
    private String username;

    /**
     * 密码（8-20位，含大小写字母+数字）
     */
    private String password;

    /**
     * 手机号（唯一，11位有效手机号）
     */
    private String phone;

    /**
     * 邮箱（可选，格式正确）
     */
    private String email;
}


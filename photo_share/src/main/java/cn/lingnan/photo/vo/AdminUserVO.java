package cn.lingnan.photo.vo;

import lombok.Data;

import java.util.Date;

/**
 * 管理员用户列表VO
 */
@Data
public class AdminUserVO {
    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 头像URL
     */
    private String avatar;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 实名认证状态（0=未认证，1=已认证）
     */
    private Integer isCertified;

    /**
     * 账号状态（0=禁用，1=正常）
     */
    private Integer status;

    /**
     * 用户角色（0=普通用户，1=管理员）
     */
    private Integer role;

    /**
     * 注册时间
     */
    private String createTime;

    /**
     * 更新时间
     */
    private String updateTime;
}


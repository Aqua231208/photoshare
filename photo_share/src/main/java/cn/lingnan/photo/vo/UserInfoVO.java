package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 用户信息VO
 */
@Data
public class UserInfoVO {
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
     * 手机号（脱敏显示）
     */
    private String phone;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 真实姓名（未认证则为空）
     */
    private String realName;

    /**
     * 实名认证状态（0=未认证，1=已认证）
     */
    private Integer isCertified;

    /**
     * 用户简介
     */
    private String userDesc;

    /**
     * 用户角色（0=普通用户，1=管理员）
     */
    private Integer role;

    /**
     * 注册时间
     */
    private String createTime;
}


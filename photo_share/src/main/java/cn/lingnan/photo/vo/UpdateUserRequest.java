package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 更新用户信息请求VO
 */
@Data
public class UpdateUserRequest {
    /**
     * 新用户名（唯一）
     */
    private String username;

    /**
     * 新头像URL（上传图片后返回的地址）
     */
    private String avatar;

    /**
     * 用户简介
     */
    private String userDesc;

    /**
     * 新邮箱
     */
    private String email;
}


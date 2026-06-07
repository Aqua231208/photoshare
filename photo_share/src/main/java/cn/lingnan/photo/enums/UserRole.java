package cn.lingnan.photo.enums;

import lombok.Getter;

/**
 * 用户角色枚举
 */
@Getter
public enum UserRole {
    /**
     * 普通用户
     */
    USER(0, "普通用户"),

    /**
     * 管理员
     */
    ADMIN(1, "管理员");

    private final Integer code;
    private final String desc;

    UserRole(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据code获取角色
     */
    public static UserRole getByCode(Integer code) {
        if (code == null) {
            return USER;
        }
        for (UserRole role : values()) {
            if (role.getCode().equals(code)) {
                return role;
            }
        }
        return USER;
    }

    /**
     * 判断是否为管理员
     */
    public static boolean isAdmin(Integer roleCode) {
        return ADMIN.getCode().equals(roleCode);
    }
}


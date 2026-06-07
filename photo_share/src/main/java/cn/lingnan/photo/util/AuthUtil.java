package cn.lingnan.photo.util;

import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.enums.UserRole;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.service.TpUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 权限检查工具类
 */
@Slf4j
@Component
public class AuthUtil {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TpUserService userService;

    /**
     * 从Token中获取用户ID
     *
     * @param token 认证Token
     * @return 用户ID
     */
    public Integer getUserIdFromToken(String token) {
        if (token == null || token.isEmpty()) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED, "未登录，请先登录");
        }
        // 移除 "Bearer " 前缀
        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (!jwtUtil.validateToken(token)) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED, "Token已过期或无效");
        }
        Integer userId = jwtUtil.getUserIdFromToken(token);
        if (userId == null) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED, "Token无效");
        }
        return userId;
    }

    /**
     * 从Token中获取用户信息
     *
     * @param token 认证Token
     * @return 用户信息
     */
    public TpUser getUserFromToken(String token) {
        Integer userId = getUserIdFromToken(token);
        TpUser user = userService.getById(userId);
        if (user == null || user.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED, "用户不存在");
        }
        return user;
    }

    /**
     * 检查是否为管理员
     *
     * @param token 认证Token
     * @return 是否为管理员
     */
    public boolean isAdmin(String token) {
        Integer role = getRoleFromToken(token);
        return UserRole.isAdmin(role);
    }

    /**
     * 从Token中获取用户角色
     *
     * @param token 认证Token
     * @return 用户角色：0=普通用户，1=管理员
     */
    public Integer getRoleFromToken(String token) {
        if (token == null || token.isEmpty()) {
            return 0; // 默认普通用户
        }
        // 移除 "Bearer " 前缀
        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        return jwtUtil.getRoleFromToken(token);
    }

    /**
     * 验证管理员权限（如果不是管理员则抛出异常）
     *
     * @param token 认证Token
     */
    public void requireAdmin(String token) {
        if (!isAdmin(token)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限访问，需要管理员权限");
        }
    }

    /**
     * 验证管理员权限（从用户对象验证）
     *
     * @param user 用户对象
     */
    public void requireAdmin(TpUser user) {
        if (user == null) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED, "用户不存在");
        }
        if (!UserRole.isAdmin(user.getRole())) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限访问，需要管理员权限");
        }
    }
}


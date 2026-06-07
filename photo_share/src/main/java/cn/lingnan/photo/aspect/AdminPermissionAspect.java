package cn.lingnan.photo.aspect;

import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.util.ResultCodeEnum;
import cn.lingnan.photo.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 管理员权限校验切面
 */
@Aspect
@Component
public class AdminPermissionAspect {

    private final JwtUtil jwtUtil;

    public AdminPermissionAspect(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Before("@annotation(cn.lingnan.photo.annotation.RequireAdmin)")
    public void checkAdminPermission() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "无法获取请求上下文");
        }
        HttpServletRequest request = attributes.getRequest();
        String token = request.getHeader("Authorization");
        if (token == null || token.isEmpty()) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED, "未登录");
        }
        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        Integer role = jwtUtil.getRoleFromToken(token);
        if (role == null || role != 1) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限访问，需要管理员权限");
        }
    }
}

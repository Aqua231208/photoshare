package cn.lingnan.photo.resolver;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.util.JwtUtil;
import cn.lingnan.photo.util.ResultCodeEnum;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

public class LoginUserArgumentResolver implements HandlerMethodArgumentResolver {

    private final JwtUtil jwtUtil;

    public LoginUserArgumentResolver(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(LoginUser.class)
                && parameter.getParameterType().equals(Integer.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        LoginUser annotation = parameter.getParameterAnnotation(LoginUser.class);
        boolean required = annotation != null && annotation.required();

        String token = webRequest.getHeader("Authorization");
        if (token == null || token.isEmpty()) {
            if (required) {
                throw new BusinessException(ResultCodeEnum.UNAUTHORIZED, "未登录，请先登录");
            }
            return null;
        }
        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (!jwtUtil.validateToken(token)) {
            if (required) {
                throw new BusinessException(ResultCodeEnum.UNAUTHORIZED, "Token已过期或无效");
            }
            return null;
        }
        Integer userId = jwtUtil.getUserIdFromToken(token);
        if (userId == null && required) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED, "Token无效");
        }
        return userId;
    }
}

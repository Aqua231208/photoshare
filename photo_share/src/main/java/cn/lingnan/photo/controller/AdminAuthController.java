package cn.lingnan.photo.controller;

import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.AuthUtil;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.util.ResultCodeEnum;
import cn.lingnan.photo.vo.LoginRequest;
import cn.lingnan.photo.vo.LoginResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员认证相关接口
 */
@Tag(name = "管理员认证接口")
@RestController
@RequestMapping("/api/v1/admin")
public class AdminAuthController {

    @Autowired
    private TpUserService userService;

    @Autowired
    private AuthUtil authUtil;

    @Operation(summary = "管理员登录")
    @PostMapping("/login")
    public Result<LoginResponse> adminLogin(@RequestBody LoginRequest loginRequest) {
        LoginResponse response = userService.login(loginRequest);

        // 强制校验管理员角色（role=1）
        if (response == null || response.getToken() == null || response.getToken().trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "登录失败");
        }
        if (!authUtil.isAdmin(response.getToken())) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "需要管理员账号登录");
        }
        return Result.ok(response);
    }
}



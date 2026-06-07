package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.annotation.RateLimit;
import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.MinIOUtil;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.CertifyRequest;
import cn.lingnan.photo.vo.LoginRequest;
import cn.lingnan.photo.vo.LoginResponse;
import cn.lingnan.photo.vo.RegisterRequest;
import cn.lingnan.photo.vo.RegisterResponse;
import cn.lingnan.photo.vo.UpdateUserRequest;
import cn.lingnan.photo.vo.UserInfoVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@Tag(name = "用户相关接口")
@RestController
@RequestMapping("/api/v1/user")
public class UserController {

    @Autowired
    private TpUserService userService;

    @Autowired
    private MinIOUtil minIOUtil;

    @Operation(summary = "用户注册")
    @PostMapping("/register")
    @RateLimit(maxRequests = 3, windowSeconds = 60)
    public Result<RegisterResponse> register(@RequestBody RegisterRequest request) {
        RegisterResponse response = userService.register(request);
        return Result.ok(response);
    }

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    @RateLimit(maxRequests = 10, windowSeconds = 60)
    public Result<LoginResponse> login(@RequestBody LoginRequest loginRequest) {
        LoginResponse response = userService.login(loginRequest);
        return Result.ok(response);
    }

    @Operation(summary = "获取个人信息")
    @GetMapping("/info")
    public Result<UserInfoVO> getUserInfo(@LoginUser Integer userId) {
        UserInfoVO userInfo = userService.getUserInfo(userId);
        return Result.ok(userInfo);
    }

    @Operation(summary = "更新个人信息")
    @PostMapping("/update")
    public Result<?> updateUserInfo(@RequestBody UpdateUserRequest request,
                                     @LoginUser Integer userId) {
        userService.updateUserInfo(userId, request);
        return Result.ok();
    }

    @Operation(summary = "实名认证")
    @PostMapping("/certify")
    public Result<?> certify(@RequestBody CertifyRequest request,
                            @LoginUser Integer userId) {
        userService.certify(userId, request.getRealName(), request.getIdCard(),
                          request.getIdCardFront(), request.getIdCardBack());
        return Result.ok();
    }

    @Operation(summary = "上传用户头像")
    @PostMapping("/avatar/upload")
    public Result<Map<String, String>> uploadAvatar(
            @Parameter(description = "头像文件", required = true)
            @RequestParam("avatarFile") MultipartFile avatarFile,
            @LoginUser Integer userId) {
        // 头像验证和上传
        String avatarUrl = minIOUtil.uploadAvatar(avatarFile);
        userService.updateAvatar(userId, avatarUrl);

        Map<String, String> result = new java.util.HashMap<>();
        result.put("avatarUrl", avatarUrl);
        return Result.ok(result);
    }
}

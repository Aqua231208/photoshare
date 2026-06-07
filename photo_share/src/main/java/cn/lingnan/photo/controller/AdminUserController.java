package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.annotation.RequireAdmin;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.AdminUserVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "管理员用户管理接口")
@RestController
@RequestMapping("/api/v1/admin/user")
public class AdminUserController {

    @Autowired
    private TpUserService userService;

    @Operation(summary = "获取用户列表")
    @GetMapping("/list")
    @RequireAdmin
    public Result<IPage<AdminUserVO>> getUserList(
            @Parameter(description = "用户名模糊搜索") @RequestParam(required = false) String username,
            @Parameter(description = "手机号模糊搜索") @RequestParam(required = false) String phone,
            @Parameter(description = "账号状态") @RequestParam(required = false) Integer status,
            @Parameter(description = "用户角色") @RequestParam(required = false) Integer role,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.ok(userService.getUserList(username, phone, status, role, pageNum, pageSize));
    }

    @Operation(summary = "修改用户状态")
    @PostMapping("/status")
    @RequireAdmin
    public Result<?> updateUserStatus(
            @Parameter(description = "用户ID") @RequestParam Integer userId,
            @Parameter(description = "账号状态") @RequestParam Integer status,
            @LoginUser Integer adminId) {
        userService.updateUserStatus(adminId, userId, status);
        return Result.ok();
    }

    @Operation(summary = "删除用户")
    @PostMapping("/delete")
    @RequireAdmin
    public Result<?> deleteUser(
            @Parameter(description = "用户ID") @RequestParam Integer userId,
            @LoginUser Integer adminId) {
        userService.deleteUser(adminId, userId);
        return Result.ok();
    }
}

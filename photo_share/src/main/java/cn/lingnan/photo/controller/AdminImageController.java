package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.annotation.RequireAdmin;
import cn.lingnan.photo.service.TpImageService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.AdminImageAuditVO;
import cn.lingnan.photo.vo.AuditImageRequest;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "管理员图片审核接口")
@RestController
@RequestMapping("/api/v1/admin/image")
public class AdminImageController {

    @Autowired
    private TpImageService imageService;

    @Operation(summary = "获取待审核图片列表")
    @GetMapping("/audit/list")
    @RequireAdmin
    public Result<IPage<AdminImageAuditVO>> getImageAuditList(
            @Parameter(description = "审核状态") @RequestParam(required = false) Integer auditStatus,
            @Parameter(description = "图片标题模糊搜索") @RequestParam(required = false) String title,
            @Parameter(description = "上传用户ID") @RequestParam(required = false) Integer userId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.ok(imageService.getImageAuditList(auditStatus, title, userId, pageNum, pageSize));
    }

    @Operation(summary = "审核图片")
    @PostMapping("/audit")
    @RequireAdmin
    public Result<?> auditImage(
            @RequestBody AuditImageRequest request,
            @LoginUser Integer adminId) {
        imageService.auditImage(adminId, request.getImageId(), request.getAuditStatus(), request.getAuditRemark());
        return Result.ok();
    }

    @Operation(summary = "全量重建 ES 索引")
    @PostMapping("/reindex")
    @RequireAdmin
    public Result<Map<String, Object>> reindexES() {
        int count = imageService.reindexAllToES();
        return Result.ok(Map.of("synced", count));
    }
}

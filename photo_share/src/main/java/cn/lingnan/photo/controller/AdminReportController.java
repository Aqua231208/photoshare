package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.annotation.RequireAdmin;
import cn.lingnan.photo.service.TpReportService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.AdminReportVO;
import cn.lingnan.photo.vo.HandleReportRequest;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "管理员举报处理接口")
@RestController
@RequestMapping("/api/v1/admin/report")
public class AdminReportController {

    @Autowired
    private TpReportService reportService;

    @Operation(summary = "获取举报列表")
    @GetMapping("/list")
    @RequireAdmin
    public Result<IPage<AdminReportVO>> getReportList(
            @Parameter(description = "举报状态") @RequestParam(required = false) Integer reportStatus,
            @Parameter(description = "举报类型") @RequestParam(required = false) Integer reportType,
            @Parameter(description = "被举报的图片ID") @RequestParam(required = false) Integer imageId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.ok(reportService.getAdminReportList(reportStatus, reportType, imageId, pageNum, pageSize));
    }

    @Operation(summary = "处理举报")
    @PostMapping("/handle")
    @RequireAdmin
    public Result<?> handleReport(
            @RequestBody HandleReportRequest request,
            @LoginUser Integer handlerId) {
        reportService.handleReport(handlerId, request);
        return Result.ok();
    }
}

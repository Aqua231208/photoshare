package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.service.TpReportService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.ReportRequest;
import cn.lingnan.photo.vo.ReportVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "举报相关接口")
@RestController
@RequestMapping("/api/v1/report")
public class ReportController {

    @Autowired
    private TpReportService reportService;

    @Operation(summary = "提交举报")
    @PostMapping("/submit")
    public Result<?> submitReport(@RequestBody ReportRequest request,
                                   @LoginUser Integer userId) {
        reportService.submitReport(userId, request);
        return Result.ok();
    }

    @Operation(summary = "获取我的举报列表")
    @GetMapping("/my/list")
    public Result<IPage<ReportVO>> getMyReportList(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize,
            @LoginUser Integer userId) {
        return Result.ok(reportService.getMyReportList(userId, pageNum, pageSize));
    }
}

package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.annotation.RequireAdmin;
import cn.lingnan.photo.service.TpOrderComplaintService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.AdminComplaintVO;
import cn.lingnan.photo.vo.HandleComplaintRequest;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "管理员投诉处理接口")
@RestController
@RequestMapping("/api/v1/admin/complaint")
public class AdminComplaintController {

    @Autowired
    private TpOrderComplaintService complaintService;

    @Operation(summary = "获取投诉列表")
    @GetMapping("/list")
    @RequireAdmin
    public Result<IPage<AdminComplaintVO>> getComplaintList(
            @Parameter(description = "投诉状态") @RequestParam(required = false) Integer complaintStatus,
            @Parameter(description = "投诉类型") @RequestParam(required = false) Integer complaintType,
            @Parameter(description = "被投诉的订单ID") @RequestParam(required = false) Integer orderId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.ok(complaintService.getAdminComplaintList(complaintStatus, complaintType, orderId, pageNum, pageSize));
    }

    @Operation(summary = "处理投诉")
    @PostMapping("/handle")
    @RequireAdmin
    public Result<?> handleComplaint(
            @RequestBody HandleComplaintRequest request,
            @LoginUser Integer handlerId) {
        complaintService.handleComplaint(handlerId, request.getComplaintId(), request.getHandleAction(), request.getHandleRemark());
        return Result.ok();
    }
}

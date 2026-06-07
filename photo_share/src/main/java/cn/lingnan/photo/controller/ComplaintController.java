package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.service.TpOrderComplaintService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.ComplaintRequest;
import cn.lingnan.photo.vo.ComplaintVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "订单投诉相关接口")
@RestController
@RequestMapping("/api/v1/complaint")
public class ComplaintController {

    @Autowired
    private TpOrderComplaintService complaintService;

    @Operation(summary = "提交订单投诉")
    @PostMapping("/submit")
    public Result<?> submitComplaint(@RequestBody ComplaintRequest request,
                                      @LoginUser Integer userId) {
        complaintService.submitComplaint(userId, request);
        return Result.ok();
    }

    @Operation(summary = "获取我的投诉列表")
    @GetMapping("/my/list")
    public Result<IPage<ComplaintVO>> getMyComplaintList(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize,
            @LoginUser Integer userId) {
        return Result.ok(complaintService.getMyComplaintList(userId, pageNum, pageSize));
    }
}

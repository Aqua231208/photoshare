package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.service.TpOrderService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.OrderCreateResponse;
import cn.lingnan.photo.vo.OrderDetailVO;
import cn.lingnan.photo.vo.OrderListItemVO;
import cn.lingnan.photo.vo.PayOrderResponse;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "订单相关接口")
@RestController
@RequestMapping("/api/v1/order")
public class OrderController {

    @Autowired
    private TpOrderService orderService;

    @Operation(summary = "创建订单")
    @PostMapping("/create")
    public Result<OrderCreateResponse> createOrder(@RequestParam Integer imageId,
                                                    @LoginUser Integer buyerId) {
        OrderCreateResponse response = orderService.createOrder(buyerId, imageId);
        return Result.ok(response);
    }

    @Operation(summary = "获取订单详情")
    @GetMapping("/detail")
    public Result<OrderDetailVO> getOrderDetail(
            @Parameter(description = "订单ID", required = true) @RequestParam Integer orderId,
            @LoginUser Integer userId) {
        OrderDetailVO detail = orderService.getOrderDetail(userId, orderId);
        return Result.ok(detail);
    }

    @Operation(summary = "支付订单")
    @PostMapping("/pay")
    public Result<PayOrderResponse> payOrder(
            @Parameter(description = "订单ID", required = true) @RequestParam Integer orderId,
            @Parameter(description = "支付方式", required = true) @RequestParam Integer payType,
            @LoginUser Integer buyerId) {
        PayOrderResponse response = orderService.payOrder(buyerId, orderId, payType);
        return Result.ok(response);
    }

    @Operation(summary = "取消订单")
    @PostMapping("/cancel")
    public Result<?> cancelOrder(
            @Parameter(description = "订单ID", required = true) @RequestParam Integer orderId,
            @LoginUser Integer buyerId) {
        orderService.cancelOrder(buyerId, orderId);
        return Result.ok();
    }

    @Operation(summary = "获取订单列表")
    @GetMapping("/list")
    public Result<IPage<OrderListItemVO>> getOrderList(
            @Parameter(description = "订单类型", required = true) @RequestParam Integer orderType,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize,
            @LoginUser Integer userId) {
        IPage<OrderListItemVO> page = orderService.getOrderList(userId, orderType, pageNum, pageSize);
        return Result.ok(page);
    }
}

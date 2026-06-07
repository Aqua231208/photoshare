package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 支付订单响应VO
 */
@Data
public class PayOrderResponse {
    private String payUrl;
    private Integer orderStatus;
}


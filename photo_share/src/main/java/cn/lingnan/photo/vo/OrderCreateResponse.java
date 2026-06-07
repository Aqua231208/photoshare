package cn.lingnan.photo.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 创建订单响应VO
 */
@Data
public class OrderCreateResponse {
    private Integer orderId;
    private String orderNo;
    private BigDecimal amount;
    private String expireTime;
    private Long countdown;
}


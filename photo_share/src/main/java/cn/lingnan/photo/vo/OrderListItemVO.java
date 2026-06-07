package cn.lingnan.photo.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单列表项VO
 */
@Data
public class OrderListItemVO {
    private Integer orderId;
    private String orderNo;
    private BigDecimal amount;
    private Integer orderStatus;
    private String createTime;
    private String expireTime;
    private Long countdown;

    private ImageSimple image;
    private UserSimple otherUser;

    @Data
    public static class ImageSimple {
        private Integer imageId;
        private String thumbUrl;
    }

    @Data
    public static class UserSimple {
        private Integer userId;
        private String username;
        private String avatar;
    }
}


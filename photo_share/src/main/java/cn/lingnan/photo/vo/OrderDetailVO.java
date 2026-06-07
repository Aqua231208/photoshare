package cn.lingnan.photo.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单详情VO
 */
@Data
public class OrderDetailVO {
    private Integer orderId;
    private String orderNo;
    private BigDecimal amount;
    private Integer orderStatus;
    private String createTime;
    private String expireTime;
    private Long countdown;
    private String payTime;

    private UserSimple buyer;
    private UserSimple seller;
    private ImageSimple image;

    @Data
    public static class UserSimple {
        private Integer userId;
        private String username;
        private String avatar;
    }

    @Data
    public static class ImageSimple {
        private Integer imageId;
        private String thumbUrl;
        private String title;
        private String tags;
    }
}


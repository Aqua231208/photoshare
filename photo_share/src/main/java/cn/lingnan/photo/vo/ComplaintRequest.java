package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 订单投诉请求VO
 */
@Data
public class ComplaintRequest {
    /**
     * 被投诉的订单ID
     */
    private Integer orderId;

    /**
     * 投诉类型：1=商品不符，2=质量问题，3=未发货，4=其他
     */
    private Integer complaintType;

    /**
     * 投诉原因/详细描述（可选）
     */
    private String complaintReason;
}


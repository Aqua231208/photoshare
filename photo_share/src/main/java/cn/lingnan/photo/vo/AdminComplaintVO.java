package cn.lingnan.photo.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 管理员投诉列表VO
 */
@Data
public class AdminComplaintVO {
    /**
     * 投诉ID
     */
    private Long complaintId;

    /**
     * 被投诉的订单ID
     */
    private Integer orderId;

    /**
     * 订单编号
     */
    private String orderNo;

    /**
     * 订单金额
     */
    private BigDecimal orderAmount;

    /**
     * 订单状态（0=待支付，1=已支付，2=已取消，3=已完成）
     */
    private Integer orderStatus;

    /**
     * 订单状态描述
     */
    private String orderStatusDesc;

    /**
     * 关联图片ID
     */
    private Integer imageId;

    /**
     * 图片标题
     */
    private String imageTitle;

    /**
     * 图片缩略图URL
     */
    private String imageThumbUrl;

    /**
     * 投诉人ID（买家）
     */
    private Integer complainantId;

    /**
     * 投诉人用户名
     */
    private String complainantName;

    /**
     * 被投诉人ID（卖家）
     */
    private Integer respondentId;

    /**
     * 被投诉人用户名
     */
    private String respondentName;

    /**
     * 投诉类型
     */
    private Integer complaintType;

    /**
     * 投诉类型描述
     */
    private String complaintTypeDesc;

    /**
     * 投诉原因
     */
    private String complaintReason;

    /**
     * 投诉状态（0=待处理，1=已处理，2=已驳回）
     */
    private Integer complaintStatus;

    /**
     * 投诉状态描述
     */
    private String complaintStatusDesc;

    /**
     * 处理人ID
     */
    private Integer handlerId;

    /**
     * 处理人用户名
     */
    private String handlerName;

    /**
     * 处理时间
     */
    private String handleTime;

    /**
     * 处理备注
     */
    private String handleRemark;

    /**
     * 创建时间
     */
    private String createTime;
}


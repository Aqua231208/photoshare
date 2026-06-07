package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 管理员举报列表VO
 */
@Data
public class AdminReportVO {
    /**
     * 举报ID
     */
    private Long reportId;

    /**
     * 被举报的图片ID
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
     * 举报人ID
     */
    private Integer reporterId;

    /**
     * 举报人用户名
     */
    private String reporterName;

    /**
     * 举报类型
     */
    private Integer reportType;

    /**
     * 举报类型描述
     */
    private String reportTypeDesc;

    /**
     * 举报原因
     */
    private String reportReason;

    /**
     * 举报状态（0=待处理，1=已处理，2=已驳回）
     */
    private Integer reportStatus;

    /**
     * 举报状态描述
     */
    private String reportStatusDesc;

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


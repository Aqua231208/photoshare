package cn.lingnan.photo.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 管理员图片审核列表VO
 */
@Data
public class AdminImageAuditVO {
    /**
     * 图片ID
     */
    private Integer imageId;

    /**
     * 图片标题
     */
    private String title;

    /**
     * 缩略图URL
     */
    private String thumbUrl;

    /**
     * 原图URL
     */
    private String originalUrl;

    /**
     * 图片价格
     */
    private BigDecimal price;

    /**
     * 图片标签
     */
    private String tags;

    /**
     * 上传用户ID
     */
    private Integer userId;

    /**
     * 上传用户名
     */
    private String username;

    /**
     * 审核状态（0=待审核，1=审核通过，2=审核驳回）
     */
    private Integer auditStatus;

    /**
     * 审核状态描述
     */
    private String auditStatusDesc;

    /**
     * 审核驳回原因
     */
    private String auditRemark;

    /**
     * 上传时间
     */
    private String createTime;

    /**
     * 更新时间
     */
    private String updateTime;
}


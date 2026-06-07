package cn.lingnan.photo.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 我的分享图片列表VO
 */
@Data
public class MyShareImageVO {
    private Integer imageId;
    private String thumbUrl;
    private String title;
    private String tags;
    private BigDecimal price;
    private Integer auditStatus;
    private String auditRemark;
    private Integer viewCount;
    private Integer collectCount;
    private String shareTime;
}



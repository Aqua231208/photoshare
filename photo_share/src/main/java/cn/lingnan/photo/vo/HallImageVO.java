package cn.lingnan.photo.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 分享大厅图片列表VO
 */
@Data
public class HallImageVO {
    private Integer imageId;
    private String thumbUrl;
    private String title;
    private String tags;
    private BigDecimal price;
    private Integer authorId;
    private String authorName;
    private String authorAvatar;
    private Integer viewCount;
    private Integer collectCount;
}




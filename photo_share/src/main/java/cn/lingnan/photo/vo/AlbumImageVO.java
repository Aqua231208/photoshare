package cn.lingnan.photo.vo;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 相册内图片信息VO
 */
@Data
public class AlbumImageVO {
    /**
     * 图片ID
     */
    private Integer imageId;

    /**
     * 缩略图URL
     */
    private String thumbUrl;

    /**
     * 图片标题
     */
    private String title;

    /**
     * 标签
     */
    private String tags;

    /**
     * 价格
     */
    private BigDecimal price;

    /**
     * 是否分享至大厅（0=否，1=是）
     */
    private Integer isShare;

    /**
     * 上传时间
     */
    private String createTime;
}


package cn.lingnan.photo.vo;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 更新图片信息请求VO
 */
@Data
public class UpdateImageRequest {
    /**
     * 图片ID
     */
    private Integer imageId;

    /**
     * 新标题
     */
    private String title;

    /**
     * 新描述
     */
    private String desc;

    /**
     * 新标签
     */
    private String tags;

    /**
     * 新价格
     */
    private BigDecimal price;

    /**
     * 是否分享至大厅（0=否，1=是）
     */
    private Integer isShare;
}


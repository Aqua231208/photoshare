package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 相册信息VO
 */
@Data
public class AlbumVO {
    /**
     * 相册ID
     */
    private Integer albumId;

    /**
     * 相册名称
     */
    private String name;

    /**
     * 相册描述
     */
    private String desc;

    /**
     * 隐私状态（0=公开，1=仅自己可见）
     */
    private Integer privacy;

    /**
     * 图片数量
     */
    private Integer picCount;

    /**
     * 创建时间
     */
    private String createTime;
}


package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 更新相册请求VO
 */
@Data
public class UpdateAlbumRequest {
    /**
     * 相册ID
     */
    private Integer albumId;

    /**
     * 新相册名称
     */
    private String name;

    /**
     * 新相册描述
     */
    private String desc;

    /**
     * 新隐私状态
     */
    private Integer privacy;
}


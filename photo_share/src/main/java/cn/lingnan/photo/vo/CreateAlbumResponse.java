package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 创建相册响应VO
 */
@Data
public class CreateAlbumResponse {
    /**
     * 相册ID
     */
    private Integer albumId;

    /**
     * 相册名称
     */
    private String name;
}


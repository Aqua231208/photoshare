package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 创建相册请求VO
 */
@Data
public class CreateAlbumRequest {
    /**
     * 相册名称（2-50位）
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
}


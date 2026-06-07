package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 上传图片响应VO
 */
@Data
public class UploadImageResponse {
    /**
     * 图片ID
     */
    private Integer imageId;

    /**
     * 高清原图URL
     */
    private String originalUrl;

    /**
     * 缩略图URL
     */
    private String thumbUrl;

    /**
     * 审核状态（0=待审核，1=审核通过，2=审核驳回）
     */
    private Integer auditStatus;
}


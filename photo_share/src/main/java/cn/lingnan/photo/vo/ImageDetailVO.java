package cn.lingnan.photo.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 分享大厅图片详情VO
 */
@Data
public class ImageDetailVO {
    private Integer albumId;
    private String albumName;
    private Integer imageId;
    private String originalUrl;
    private String thumbUrl;
    private String title;
    private String desc;
    private String tags;
    private BigDecimal price;
    private Boolean isCollect;
    private Integer viewCount;
    private Integer collectCount;
    private Integer sellCount;
    private String createTime;
    private AuthorVO author;

    @Data
    public static class AuthorVO {
        private Integer userId;
        private String username;
        private String avatar;
        private Integer isCertified;
    }
}




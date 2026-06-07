package cn.lingnan.photo.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 相册图片详情VO
 */
@Data
public class AlbumImageDetailVO {
    private Integer albumId;
    private String albumName;
    private Integer imageId;
    private String originalUrl;
    private String thumbUrl;
    private String title;
    private String desc;
    private String tags;
    private BigDecimal price;
    private Integer isShare;           // 是否分享到大厅：0=否，1=是
    private Integer auditStatus;       // 审核状态：0=待审核，1=审核通过，2=审核驳回
    private String auditRemark;        // 审核备注
    private Boolean isCollect;         // 是否已收藏
    private Boolean isPurchased;       // 是否已购买
    private Boolean isOwner;           // 是否是图片拥有者
    private Integer viewCount;
    private Integer collectCount;
    private Integer sellCount;
    private String createTime;
    private String updateTime;
    private AuthorVO author;

    @Data
    public static class AuthorVO {
        private Integer userId;
        private String username;
        private String avatar;
        private Integer isCertified;
    }
}


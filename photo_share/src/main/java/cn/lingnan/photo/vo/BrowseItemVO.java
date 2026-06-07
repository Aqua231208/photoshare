package cn.lingnan.photo.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 浏览历史项VO
 */
@Data
public class BrowseItemVO {
    private Integer imageId;
    private String thumbUrl;
    private String title;
    private BigDecimal price;
    private String browseTime;
    private AuthorSimple author;

    @Data
    public static class AuthorSimple {
        private Integer userId;
        private String username;
        private String avatar;
    }
}


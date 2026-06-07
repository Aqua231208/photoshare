package cn.lingnan.photo.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 收藏列表项VO
 */
@Data
public class CollectItemVO {
    private Integer imageId;
    private String thumbUrl;
    private String title;
    private BigDecimal price;
    private String collectTime;
    private AuthorSimple author;

    @Data
    public static class AuthorSimple {
        private Integer userId;
        private String username;
        private String avatar;
    }
}


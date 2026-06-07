package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 评论VO
 */
@Data
public class CommentVO {
    private Integer commentId;
    private Integer userId;
    private String username;
    private String avatar;
    private String content;
    private String createTime;
}


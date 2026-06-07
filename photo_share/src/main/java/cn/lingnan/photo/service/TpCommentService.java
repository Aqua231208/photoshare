package cn.lingnan.photo.service;

import cn.lingnan.photo.entity.TpComment;
import cn.lingnan.photo.vo.CommentVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;

/**
@author 86183
@description 针对表【tp_comment(评论表)】的数据库操作Service
@createDate 2026-01-12 09:06:01
*/
public interface TpCommentService extends IService<TpComment> {

    /**
     * 提交评论
     */
    CommentVO addComment(Integer userId, Integer imageId, String content);

    /**
     * 评论列表
     */
    IPage<CommentVO> getCommentList(Integer imageId, Integer pageNum, Integer pageSize);

    /**
     * 删除评论
     */
    void deleteComment(Integer userId, Integer commentId);
}

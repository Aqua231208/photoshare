package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpComment;
import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpCommentMapper;
import cn.lingnan.photo.service.TpCommentService;
import cn.lingnan.photo.service.TpImageService;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.ResultCodeEnum;
import cn.lingnan.photo.vo.CommentVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
@author 86183
@description 针对表【tp_comment(评论表)】的数据库操作Service实现
@createDate 2026-01-12 09:06:01
*/
@Service
public class TpCommentServiceImpl extends ServiceImpl<TpCommentMapper, TpComment>
    implements TpCommentService{

    @Autowired
    private TpImageService imageService;

    @Autowired
    private TpUserService userService;

    @Override
    public CommentVO addComment(Integer userId, Integer imageId, String content) {
        if (content == null || content.trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "评论内容不能为空");
        }
        if (content.length() > 500) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "评论内容最长500字");
        }
        TpImage image = imageService.getById(imageId);
        if (image == null || image.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "图片不存在");
        }
        TpComment comment = new TpComment();
        comment.setUserId(userId);
        comment.setImageId(imageId);
        comment.setContent(content);
        comment.setCreateTime(new Date());
        comment.setIsDeleted(0);
        this.save(comment);
        return buildVO(comment, userService.getById(userId));
    }

    @Override
    public IPage<CommentVO> getCommentList(Integer imageId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpComment::getImageId, imageId);
        wrapper.eq(TpComment::getIsDeleted, 0);
        wrapper.orderByDesc(TpComment::getCreateTime);
        Page<TpComment> page = new Page<>(pageNum, pageSize);
        IPage<TpComment> cPage = this.page(page, wrapper);
        return cPage.convert(c -> buildVO(c, userService.getById(c.getUserId())));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Integer userId, Integer commentId) {
        TpComment comment = this.getById(commentId);
        if (comment == null || comment.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "评论不存在");
        }
        // 只能删除自己的评论
        if (!comment.getUserId().equals(userId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权删除他人的评论");
        }
        // 软删除
        comment.setIsDeleted(1);
        this.updateById(comment);
    }

    private CommentVO buildVO(TpComment c, TpUser user) {
        CommentVO vo = new CommentVO();
        vo.setCommentId(c.getId());
        vo.setUserId(c.getUserId());
        vo.setContent(c.getContent());
        if (c.getCreateTime() != null) {
            vo.setCreateTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(c.getCreateTime()));
        }
        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setAvatar(user.getAvatar());
        }
        return vo;
    }
}





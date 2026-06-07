package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.service.TpCommentService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.CommentVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "评论相关接口")
@RestController
@RequestMapping("/api/v1/comment")
public class CommentController {

    @Autowired
    private TpCommentService commentService;

    @Operation(summary = "提交图片评论")
    @PostMapping("/add")
    public Result<CommentVO> addComment(@RequestParam Integer imageId,
                                   @RequestParam String content,
                                   @LoginUser Integer userId) {
        return Result.ok(commentService.addComment(userId, imageId, content));
    }

    @Operation(summary = "获取图片评论列表")
    @GetMapping("/list")
    public Result<IPage<CommentVO>> getCommentList(
            @Parameter(description = "图片ID", required = true) @RequestParam Integer imageId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.ok(commentService.getCommentList(imageId, pageNum, pageSize));
    }

    @Operation(summary = "删除图片评论")
    @DeleteMapping("/delete")
    public Result<?> deleteComment(
            @Parameter(description = "评论ID", required = true) @RequestParam Integer commentId,
            @LoginUser Integer userId) {
        commentService.deleteComment(userId, commentId);
        return Result.ok();
    }
}

package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.service.TpCollectionService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.CollectItemVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "收藏相关接口")
@RestController
@RequestMapping("/api/v1/collect")
public class CollectController {

    @Autowired
    private TpCollectionService collectionService;

    @Operation(summary = "收藏图片")
    @PostMapping("/add")
    public Result<?> addCollect(
            @Parameter(description = "图片ID", required = true) @RequestParam Integer imageId,
            @LoginUser Integer userId) {
        collectionService.addCollect(userId, imageId);
        return Result.ok();
    }

    @Operation(summary = "取消收藏")
    @PostMapping("/remove")
    public Result<?> removeCollect(
            @Parameter(description = "图片ID", required = true) @RequestParam Integer imageId,
            @LoginUser Integer userId) {
        collectionService.removeCollect(userId, imageId);
        return Result.ok();
    }

    @Operation(summary = "获取收藏列表")
    @GetMapping("/list")
    public Result<IPage<CollectItemVO>> getCollectList(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize,
            @LoginUser Integer userId) {
        return Result.ok(collectionService.getCollectList(userId, pageNum, pageSize));
    }
}

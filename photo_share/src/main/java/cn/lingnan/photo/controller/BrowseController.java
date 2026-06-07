package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.service.TpBrowseService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.BrowseItemVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "浏览相关接口")
@RestController
@RequestMapping("/api/v1/browse")
public class BrowseController {

    @Autowired
    private TpBrowseService browseService;

    @Operation(summary = "记录浏览历史")
    @PostMapping("/record")
    public Result<?> recordBrowse(
            @Parameter(description = "图片ID", required = true) @RequestParam Integer imageId,
            @LoginUser Integer userId) {
        browseService.recordBrowse(userId, imageId);
        return Result.ok();
    }

    @Operation(summary = "获取浏览历史列表")
    @GetMapping("/list")
    public Result<IPage<BrowseItemVO>> getBrowseList(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize,
            @LoginUser Integer userId) {
        return Result.ok(browseService.getBrowseList(userId, pageNum, pageSize));
    }
}

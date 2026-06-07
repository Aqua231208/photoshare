package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.service.ImageSearchService;
import cn.lingnan.photo.service.TpImageService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.HallImageVO;
import cn.lingnan.photo.vo.ImageDetailVO;
import cn.lingnan.photo.vo.MyShareImageVO;
import cn.lingnan.photo.vo.PageResult;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Tag(name = "分享大厅接口")
@RestController
@RequestMapping("/api/v1/hall")
public class HallController {

    @Autowired
    private TpImageService imageService;

    @Autowired
    private ImageSearchService searchService;

    @Operation(summary = "获取图片列表")
    @GetMapping("/image/list")
    public Result<IPage<HallImageVO>> getImageList(
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "是否免费") @RequestParam(required = false) Integer isFree,
            @Parameter(description = "排序类型") @RequestParam(required = false) Integer sortType,
            @Parameter(description = "最低价格") @RequestParam(required = false) Double priceMin,
            @Parameter(description = "最高价格") @RequestParam(required = false) Double priceMax,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.ok(imageService.getHallImageList(keyword, isFree, sortType, priceMin, priceMax, pageNum, pageSize));
    }

    @Operation(summary = "全文搜索图片（Elasticsearch，不可用时自动回退 MySQL）")
    @GetMapping("/image/search")
    public Result<Map<String, Object>> searchImages(
            @Parameter(description = "搜索关键词") @RequestParam String keyword,
            @Parameter(description = "是否免费") @RequestParam(required = false) Integer isFree,
            @Parameter(description = "排序类型") @RequestParam(required = false) Integer sortType,
            @Parameter(description = "最低价格") @RequestParam(required = false) Double priceMin,
            @Parameter(description = "最高价格") @RequestParam(required = false) Double priceMax,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize) {
        // 优先 ES 搜索，不可用时回退 MySQL
        try {
            ImageSearchService.SearchResult result = searchService.search(
                    keyword, isFree, sortType,
                    priceMin != null ? BigDecimal.valueOf(priceMin) : null,
                    priceMax != null ? BigDecimal.valueOf(priceMax) : null,
                    pageNum, pageSize);
            Map<String, Object> resp = new HashMap<>();
            resp.put("total", result.total());
            resp.put("list", result.list());
            return Result.ok(resp);
        } catch (Exception e) {
            log.warn("ES 搜索不可用，回退 MySQL: keyword={}", keyword, e);
            IPage<HallImageVO> page = imageService.getHallImageList(
                    keyword, isFree, sortType, priceMin, priceMax, pageNum, pageSize);
            Map<String, Object> resp = new HashMap<>();
            resp.put("total", page.getTotal());
            resp.put("list", page.getRecords());
            return Result.ok(resp);
        }
    }

    @Operation(summary = "搜索建议（自动补全）")
    @GetMapping("/image/suggest")
    public Result<List<String>> suggest(
            @Parameter(description = "输入前缀") @RequestParam String prefix,
            @Parameter(description = "返回条数") @RequestParam(defaultValue = "5") Integer limit) {
        return Result.ok(searchService.suggest(prefix, limit));
    }

    @Operation(summary = "获取图片详情")
    @GetMapping("/image/detail")
    public Result<ImageDetailVO> getImageDetail(
            @Parameter(description = "图片ID", required = true) @RequestParam Integer imageId,
            @LoginUser(required = false) Integer userId) {
        return Result.ok(imageService.getHallImageDetail(imageId, userId));
    }

    @Operation(summary = "获取我分享的图片列表")
    @GetMapping("/image/my/list")
    public Result<IPage<MyShareImageVO>> getMyShareImageList(
            @Parameter(description = "审核状态") @RequestParam(required = false) Integer auditStatus,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize,
            @LoginUser Integer userId) {
        return Result.ok(imageService.getMyShareImageList(userId, auditStatus, pageNum, pageSize));
    }
}

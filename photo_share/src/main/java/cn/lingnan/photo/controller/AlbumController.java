package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.service.TpAlbumService;
import cn.lingnan.photo.service.TpImageService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.AlbumImageDetailVO;
import cn.lingnan.photo.vo.AlbumImageVO;
import cn.lingnan.photo.vo.AlbumVO;
import cn.lingnan.photo.vo.CreateAlbumRequest;
import cn.lingnan.photo.vo.CreateAlbumResponse;
import cn.lingnan.photo.vo.UpdateAlbumRequest;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import cn.lingnan.photo.vo.PageResult;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "相册相关接口")
@RestController
@RequestMapping("/api/v1/album")
public class AlbumController {

    @Autowired
    private TpAlbumService albumService;

    @Autowired
    private TpImageService imageService;

    @Operation(summary = "创建相册")
    @PostMapping("/create")
    public Result<CreateAlbumResponse> createAlbum(@RequestBody CreateAlbumRequest request,
                                                    @LoginUser Integer userId) {
        CreateAlbumResponse response = albumService.createAlbum(userId, request);
        return Result.ok(response);
    }

    @Operation(summary = "获取用户相册列表")
    @GetMapping("/list")
    public Result<List<AlbumVO>> getAlbumList(@LoginUser Integer userId) {
        List<AlbumVO> albumList = albumService.getAlbumList(userId);
        return Result.ok(albumList);
    }

    @Operation(summary = "获取相册内图片列表")
    @GetMapping("/image/list")
    public Result<?> getAlbumImageList(
            @Parameter(description = "相册ID", required = true) @RequestParam Integer albumId,
            @Parameter(description = "相册所属用户ID") @RequestParam(required = false) Integer userId,
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize,
            @LoginUser(required = false) Integer currentUserId) {

        Integer targetUserId = userId != null ? userId : currentUserId;
        if (targetUserId == null) {
            return Result.fail(401, "请先登录或指定用户ID");
        }

        albumService.getAlbumById(albumId, targetUserId);

        IPage<TpImage> imagePage = imageService.getAlbumImageList(albumId, targetUserId, keyword, pageNum, pageSize);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        List<AlbumImageVO> imageList = imagePage.getRecords().stream().map(image -> {
            AlbumImageVO vo = new AlbumImageVO();
            vo.setImageId(image.getId());
            vo.setThumbUrl(image.getThumbUrl());
            vo.setTitle(image.getTitle());
            vo.setTags(image.getTags());
            vo.setPrice(image.getPrice());
            vo.setIsShare(image.getIsShare());
            if (image.getCreateTime() != null) {
                vo.setCreateTime(sdf.format(image.getCreateTime()));
            }
            return vo;
        }).collect(Collectors.toList());

        return Result.ok(PageResult.of(imagePage, imageList));
    }

    @Operation(summary = "获取相册内图片详情")
    @GetMapping("/image/detail")
    public Result<AlbumImageDetailVO> getAlbumImageDetail(
            @Parameter(description = "图片ID", required = true) @RequestParam Integer imageId,
            @LoginUser(required = false) Integer currentUserId) {
        AlbumImageDetailVO detail = imageService.getAlbumImageDetail(imageId, currentUserId);
        return Result.ok(detail);
    }

    @Operation(summary = "编辑相册信息")
    @PostMapping("/update")
    public Result<?> updateAlbum(@RequestBody UpdateAlbumRequest request,
                                  @LoginUser Integer userId) {
        albumService.updateAlbum(userId, request);
        return Result.ok();
    }

    @Operation(summary = "删除相册")
    @PostMapping("/delete")
    public Result<?> deleteAlbum(
            @Parameter(description = "相册ID", required = true) @RequestParam Integer albumId,
            @LoginUser Integer userId) {
        albumService.deleteAlbum(userId, albumId);
        return Result.ok();
    }
}

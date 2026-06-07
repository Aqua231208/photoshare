package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.service.TpImageService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.util.ResultCodeEnum;
import cn.lingnan.photo.vo.UpdateImageRequest;
import cn.lingnan.photo.vo.UploadImageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;

@Tag(name = "图片相关接口")
@RestController
@RequestMapping("/api/v1/image")
public class ImageController {

    @Autowired
    private TpImageService imageService;

    @Operation(summary = "上传图片")
    @PostMapping("/upload")
    public Result<UploadImageResponse> uploadImage(
            @Parameter(description = "图片文件", required = true) @RequestParam("imageFile") MultipartFile imageFile,
            @Parameter(description = "所属相册ID", required = true) @RequestParam Integer albumId,
            @Parameter(description = "图片标题", required = true) @RequestParam String title,
            @Parameter(description = "详细描述") @RequestParam(required = false) String desc,
            @Parameter(description = "标签") @RequestParam(required = false) String tags,
            @Parameter(description = "价格") @RequestParam Double price,
            @Parameter(description = "是否分享至大厅") @RequestParam Integer isShare,
            @LoginUser Integer userId) {
        UploadImageResponse response = imageService.uploadImage(userId, imageFile, albumId, title,
                desc, tags, BigDecimal.valueOf(price), isShare);
        return Result.ok(response);
    }

    @Operation(summary = "编辑图片信息")
    @PostMapping("/update")
    public Result<?> updateImage(@RequestBody UpdateImageRequest request,
                                  @LoginUser Integer userId) {
        imageService.updateImage(userId, request);
        return Result.ok();
    }

    @Operation(summary = "删除图片")
    @PostMapping("/delete")
    public Result<?> deleteImage(
            @Parameter(description = "图片ID", required = true) @RequestParam Integer imageId,
            @LoginUser Integer userId) {
        imageService.deleteImage(userId, imageId);
        return Result.ok();
    }

    @Operation(summary = "下载图片")
    @GetMapping("/download")
    public ResponseEntity<byte[]> downloadImage(
            @Parameter(description = "图片ID", required = true) @RequestParam Integer imageId,
            @LoginUser Integer userId) {
        InputStream inputStream = imageService.downloadImage(userId, imageId);
        try {
            byte[] bytes = inputStream.readAllBytes();
            inputStream.close();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.IMAGE_JPEG);
            headers.setContentDispositionFormData("attachment", "image.jpg");
            headers.setContentLength(bytes.length);

            return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "下载图片失败");
        }
    }
}

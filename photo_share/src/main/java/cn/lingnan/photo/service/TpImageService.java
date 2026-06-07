package cn.lingnan.photo.service;

import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.vo.HallImageVO;
import cn.lingnan.photo.vo.ImageDetailVO;
import cn.lingnan.photo.vo.MyShareImageVO;
import cn.lingnan.photo.vo.UpdateImageRequest;
import cn.lingnan.photo.vo.UploadImageResponse;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
* @author 86183
* @description 针对表【tp_image(图片表)】的数据库操作Service
* @createDate 2026-01-12 09:06:01
*/
public interface TpImageService extends IService<TpImage> {

    /**
     * 上传图片
     */
    UploadImageResponse uploadImage(Integer userId, MultipartFile imageFile, Integer albumId, 
                                    String title, String desc, String tags, 
                                    java.math.BigDecimal price, Integer isShare);

    /**
     * 更新图片信息
     */
    void updateImage(Integer userId, UpdateImageRequest request);

    /**
     * 删除图片
     */
    void deleteImage(Integer userId, Integer imageId);

    /**
     * 获取图片输入流（用于下载）
     */
    InputStream downloadImage(Integer userId, Integer imageId);

    /**
     * 获取相册内图片列表（分页）
     */
    IPage<TpImage> getAlbumImageList(Integer albumId, Integer userId, String keyword, 
                                     Integer pageNum, Integer pageSize);

    /**
     * 根据ID获取图片（检查权限）
     */
    TpImage getImageById(Integer imageId, Integer userId);

    /**
     * 分享大厅图片列表
     */
    IPage<HallImageVO> getHallImageList(String keyword, Integer isFree, Integer sortType,
                                        Double priceMin, Double priceMax, Integer pageNum, Integer pageSize);

    /**
     * 我的分享图片列表
     */
    IPage<MyShareImageVO> getMyShareImageList(Integer userId, Integer auditStatus, Integer pageNum, Integer pageSize);

    /**
     * 分享大厅图片详情
     */
    ImageDetailVO getHallImageDetail(Integer imageId, Integer userId);

    /**
     * 相册图片详情
     */
    cn.lingnan.photo.vo.AlbumImageDetailVO getAlbumImageDetail(Integer imageId, Integer currentUserId);

    /**
     * 获取图片审核列表（管理员）
     */
    IPage<cn.lingnan.photo.vo.AdminImageAuditVO> getImageAuditList(
            Integer auditStatus, String title, Integer userId,
            Integer pageNum, Integer pageSize);

    /**
     * 审核图片（管理员）
     */
    void auditImage(Integer adminId, Integer imageId, Integer auditStatus, String auditRemark);

    /** 全量重建 ES 索引，返回同步数量 */
    int reindexAllToES();
}

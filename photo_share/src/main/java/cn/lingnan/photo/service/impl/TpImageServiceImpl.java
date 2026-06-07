package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.document.PhotoImageDocument;
import cn.lingnan.photo.entity.TpAlbum;
import cn.lingnan.photo.entity.TpCollection;
import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.entity.TpOrder;
import cn.lingnan.photo.entity.TpUser;
import lombok.extern.slf4j.Slf4j;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpCollectionMapper;
import cn.lingnan.photo.mapper.TpImageMapper;
import cn.lingnan.photo.mapper.TpOrderMapper;
import cn.lingnan.photo.repository.PhotoImageSearchRepository;
import cn.lingnan.photo.service.TpAlbumService;
import cn.lingnan.photo.service.TpImageService;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.MinIOUtil;
import cn.lingnan.photo.util.ResultCodeEnum;
import cn.lingnan.photo.vo.AdminImageAuditVO;
import cn.lingnan.photo.vo.AlbumImageDetailVO;
import cn.lingnan.photo.vo.HallImageVO;
import cn.lingnan.photo.vo.ImageDetailVO;
import cn.lingnan.photo.vo.MyShareImageVO;
import cn.lingnan.photo.vo.UpdateImageRequest;
import cn.lingnan.photo.vo.UploadImageResponse;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.io.ByteArrayOutputStream;
import net.coobird.thumbnailator.Thumbnails;
import java.util.List;

/**
* @author 86183
* @description 针对表【tp_image(图片表)】的数据库操作Service实现
* @createDate 2026-01-12 09:06:01
*/
@Slf4j
@Service
public class TpImageServiceImpl extends ServiceImpl<TpImageMapper, TpImage>
    implements TpImageService{

    @Autowired
    private MinIOUtil minIOUtil;

    @Autowired
    private TpAlbumService albumService;

    @Autowired
    private TpOrderMapper orderMapper;

    @Autowired
    private TpUserService userService;

    @Autowired
    private TpCollectionMapper collectionMapper;

    @Autowired
    private PhotoImageSearchRepository esRepository;

    // 支持的图片格式
    private static final String[] ALLOWED_EXTENSIONS = {".jpg", ".jpeg", ".png", ".raw", ".JPG", ".JPEG", ".PNG", ".RAW"};
    // 最大文件大小：20MB
    private static final long MAX_FILE_SIZE = 20 * 1024 * 1024;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UploadImageResponse uploadImage(Integer userId, MultipartFile imageFile, Integer albumId,
                                          String title, String desc, String tags,
                                          BigDecimal price, Integer isShare) {
        // 1. 参数验证
        validateUploadParams(imageFile, albumId, title, price, isShare);

        // 2. 验证相册是否存在且属于当前用户
        TpAlbum album = albumService.getById(albumId);
        if (album == null || album.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "相册不存在");
        }
        if (!album.getUserId().equals(userId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限在此相册上传图片");
        }

        // 3. 验证标签数量（最多5个）
        if (tags != null && !tags.trim().isEmpty()) {
            String[] tagArray = tags.split(",");
            if (tagArray.length > 5) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "标签最多5个");
            }
        }

        // 4. 上传原图到MinIO
        String originalUrl = minIOUtil.uploadImage(imageFile);

        // 5. 生成缩略图：等比压缩，限制最长边不超过 800 像素
        String thumbUrl;
        try {
            String originalFilename = imageFile.getOriginalFilename();
            String extension = ".jpg";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            String contentType = imageFile.getContentType();
            if (contentType == null || contentType.isEmpty()) {
                // 默认使用通用图片类型
                contentType = "image/jpeg";
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Thumbnails.of(imageFile.getInputStream())
                    .size(800, 800)
                    .keepAspectRatio(true)
                    .toOutputStream(baos);
            byte[] thumbBytes = baos.toByteArray();
            thumbUrl = minIOUtil.uploadThumbBytes(thumbBytes, contentType, extension);
        } catch (Exception e) {
            // 缩略图生成失败不影响主流程，降级为使用原图
            thumbUrl = originalUrl;
        }

        // 6. 保存图片信息到数据库
        TpImage image = new TpImage();
        image.setUserId(userId);
        image.setAlbumId(albumId);
        image.setTitle(title);
        image.setDesc(desc);
        image.setTags(tags);
        image.setOriginalUrl(originalUrl);
        image.setThumbUrl(thumbUrl);
        image.setPrice(price);
        image.setIsShare(isShare);
        image.setAuditStatus(0); // 待审核
        image.setViewCount(0);
        image.setCollectCount(0);
        image.setSellCount(0);
        image.setIsDeleted(0);
        image.setCreateTime(new Date());
        image.setUpdateTime(new Date());
        this.save(image);

        // 7. 更新相册图片数量
        album.setPicCount((album.getPicCount() != null ? album.getPicCount() : 0) + 1);
        album.setUpdateTime(new Date());
        albumService.updateById(album);

        // 8. 同步到 Elasticsearch
        syncToES(image);

        // 9. 构建响应
        UploadImageResponse response = new UploadImageResponse();
        response.setImageId(image.getId());
        response.setOriginalUrl(originalUrl);
        response.setThumbUrl(thumbUrl);
        response.setAuditStatus(0);

        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateImage(Integer userId, UpdateImageRequest request) {
        // 1. 参数验证
        if (request.getImageId() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "图片ID不能为空");
        }

        // 2. 获取图片并验证权限
        TpImage image = getImageById(request.getImageId(), userId);
        if (!image.getUserId().equals(userId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限操作此图片");
        }

        // 3. 更新图片信息
        boolean needUpdate = false;
        boolean needReAudit = false;

        if (request.getTitle() != null && !request.getTitle().trim().isEmpty()) {
            if (request.getTitle().length() < 2 || request.getTitle().length() > 100) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "图片标题长度必须在2-100位之间");
            }
            image.setTitle(request.getTitle());
            needUpdate = true;
        }

        if (request.getDesc() != null) {
            image.setDesc(request.getDesc());
            needUpdate = true;
        }

        if (request.getTags() != null) {
            String[] tagArray = request.getTags().split(",");
            if (tagArray.length > 5) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "标签最多5个");
            }
            image.setTags(request.getTags());
            needUpdate = true;
        }

        if (request.getPrice() != null) {
            if (request.getPrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "价格不能为负数");
            }
            image.setPrice(request.getPrice());
            needUpdate = true;
        }

        if (request.getIsShare() != null) {
            if (request.getIsShare() != 0 && request.getIsShare() != 1) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "分享状态错误（0=否，1=是）");
            }
            // 如果修改了分享状态，需要重新审核
            if (!request.getIsShare().equals(image.getIsShare()) && image.getIsShare() == 1) {
                needReAudit = true;
            }
            image.setIsShare(request.getIsShare());
            needUpdate = true;
        }

        if (needUpdate) {
            // 如果图片已分享至大厅，修改后需重新审核
            if (needReAudit || (image.getIsShare() == 1 && image.getAuditStatus() == 1)) {
                image.setAuditStatus(0); // 待审核
            }
            image.setUpdateTime(new Date());
            this.updateById(image);

            // 同步到 ES
            syncToES(this.getById(request.getImageId()));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteImage(Integer userId, Integer imageId) {
        // 1. 获取图片并验证权限
        TpImage image = getImageById(imageId, userId);
        if (!image.getUserId().equals(userId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限删除此图片");
        }

        // 2. 检查是否已卖出（已卖出的图片仅删除展示，保留订单记录）
        LambdaQueryWrapper<TpOrder> orderWrapper = new LambdaQueryWrapper<>();
        orderWrapper.eq(TpOrder::getImageId, imageId);
        orderWrapper.eq(TpOrder::getOrderStatus, 1); // 已支付
        orderWrapper.eq(TpOrder::getIsDeleted, 0);
        long orderCount = orderMapper.selectCount(orderWrapper);

        // 3. 逻辑删除图片
        image.setIsDeleted(1);
        image.setUpdateTime(new Date());
        this.updateById(image);

        // 从 ES 移除
        try { esRepository.deleteById(imageId); } catch (Exception ignored) {}

        // 4. 如果图片未卖出，可以删除MinIO中的文件（已卖出的保留文件供下载）
        if (orderCount == 0) {
            // 删除原图
            if (image.getOriginalUrl() != null) {
                minIOUtil.deleteFileByUrl(image.getOriginalUrl());
            }
            // 删除缩略图
            if (image.getThumbUrl() != null && !image.getThumbUrl().equals(image.getOriginalUrl())) {
                minIOUtil.deleteFileByUrl(image.getThumbUrl());
            }
        }

        // 5. 更新相册图片数量
        TpAlbum album = albumService.getById(image.getAlbumId());
        if (album != null) {
            album.setPicCount(Math.max(0, (album.getPicCount() != null ? album.getPicCount() : 0) - 1));
            album.setUpdateTime(new Date());
            albumService.updateById(album);
        }
    }

    @Override
    public InputStream downloadImage(Integer userId, Integer imageId) {
        // 1. 获取图片
        TpImage image = this.getById(imageId);
        if (image == null || image.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "图片不存在");
        }

        // 2. 检查下载权限
        // 免费图片或已购买的收费图片可下载
        boolean canDownload = false;
        if (image.getPrice() == null || image.getPrice().compareTo(BigDecimal.ZERO) == 0) {
            // 免费图片
            canDownload = true;
        } else {
            // 收费图片，检查是否已购买
            LambdaQueryWrapper<TpOrder> orderWrapper = new LambdaQueryWrapper<>();
            orderWrapper.eq(TpOrder::getImageId, imageId);
            orderWrapper.eq(TpOrder::getBuyerId, userId);
            orderWrapper.eq(TpOrder::getOrderStatus, 1); // 已支付
            orderWrapper.eq(TpOrder::getIsDeleted, 0);
            canDownload = orderMapper.selectCount(orderWrapper) > 0;
        }

        if (!canDownload) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限下载此图片，请先购买");
        }

        // 3. 从MinIO获取文件流
        return minIOUtil.getFileInputStreamByUrl(image.getOriginalUrl());
    }

    @Override
    public IPage<TpImage> getAlbumImageList(Integer albumId, Integer userId, String keyword,
                                           Integer pageNum, Integer pageSize) {
        // 1. 验证相册权限
        albumService.getAlbumById(albumId, userId);

        // 2. 构建查询条件
        LambdaQueryWrapper<TpImage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpImage::getAlbumId, albumId);
        wrapper.eq(TpImage::getIsDeleted, 0);
        
        // 关键词搜索（匹配描述或标签）
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like(TpImage::getDesc, keyword)
                    .or()
                    .like(TpImage::getTags, keyword));
        }

        wrapper.orderByDesc(TpImage::getCreateTime);

        // 3. 分页查询
        Page<TpImage> page = new Page<>(pageNum, pageSize);
        return this.page(page, wrapper);
    }

    @Override
    public TpImage getImageById(Integer imageId, Integer userId) {
        TpImage image = this.getById(imageId);
        if (image == null || image.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "图片不存在");
        }
        return image;
    }

    @Override
    public IPage<HallImageVO> getHallImageList(String keyword, Integer isFree, Integer sortType,
                                               Double priceMin, Double priceMax, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpImage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpImage::getIsShare, 1);
        wrapper.eq(TpImage::getAuditStatus, 1);
        wrapper.eq(TpImage::getIsDeleted, 0);

        // 关键词搜索（匹配描述、标签、标题）
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like(TpImage::getDesc, keyword)
                    .or()
                    .like(TpImage::getTags, keyword)
                    .or()
                    .like(TpImage::getTitle, keyword));
        }

        // 是否免费筛选
        if (isFree != null) {
            if (isFree == 1) {
                wrapper.eq(TpImage::getPrice, BigDecimal.ZERO);
            } else if (isFree == 2) {
                wrapper.gt(TpImage::getPrice, BigDecimal.ZERO);
                if (priceMin != null) {
                    wrapper.ge(TpImage::getPrice, BigDecimal.valueOf(priceMin));
                }
                if (priceMax != null) {
                    wrapper.le(TpImage::getPrice, BigDecimal.valueOf(priceMax));
                }
            }
        } else {
            // 未指定isFree，但设置了价格区间
            if (priceMin != null) {
                wrapper.ge(TpImage::getPrice, BigDecimal.valueOf(priceMin));
            }
            if (priceMax != null) {
                wrapper.le(TpImage::getPrice, BigDecimal.valueOf(priceMax));
            }
        }

        // 排序：1=最新上传，2=最热收藏，3=最热浏览
        if (sortType != null && sortType == 2) {
            wrapper.orderByDesc(TpImage::getCollectCount).orderByDesc(TpImage::getCreateTime);
        } else if (sortType != null && sortType == 3) {
            wrapper.orderByDesc(TpImage::getViewCount).orderByDesc(TpImage::getCreateTime);
        } else {
            wrapper.orderByDesc(TpImage::getCreateTime);
        }

        Page<TpImage> page = new Page<>(pageNum, pageSize);
        IPage<TpImage> imagePage = this.page(page, wrapper);

        return imagePage.convert(image -> {
            HallImageVO vo = new HallImageVO();
            vo.setImageId(image.getId());
            vo.setThumbUrl(image.getThumbUrl());
            vo.setTitle(image.getTitle());
            vo.setTags(image.getTags());
            vo.setPrice(image.getPrice());
            vo.setAuthorId(image.getUserId());
            vo.setCollectCount(image.getCollectCount());
            vo.setViewCount(image.getViewCount());
            // 作者信息
            TpUser author = userService.getById(image.getUserId());
            if (author != null) {
                vo.setAuthorName(author.getUsername());
                vo.setAuthorAvatar(author.getAvatar());
            }
            return vo;
        });
    }

    @Override
    public IPage<MyShareImageVO> getMyShareImageList(Integer userId, Integer auditStatus,
                                                     Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpImage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpImage::getUserId, userId);
        wrapper.eq(TpImage::getIsDeleted, 0);
        wrapper.eq(TpImage::getIsShare, 1);
        if (auditStatus != null) {
            wrapper.eq(TpImage::getAuditStatus, auditStatus);
        }
        wrapper.orderByDesc(TpImage::getCreateTime);

        Page<TpImage> page = new Page<>(pageNum, pageSize);
        IPage<TpImage> imagePage = this.page(page, wrapper);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        return imagePage.convert(image -> {
            MyShareImageVO vo = new MyShareImageVO();
            vo.setImageId(image.getId());
            vo.setThumbUrl(image.getThumbUrl());
            vo.setTitle(image.getTitle());
            vo.setTags(image.getTags());
            vo.setPrice(image.getPrice());
            vo.setAuditStatus(image.getAuditStatus());
            vo.setAuditRemark(image.getAuditRemark());
            vo.setViewCount(image.getViewCount());
            vo.setCollectCount(image.getCollectCount());
            vo.setShareTime(image.getCreateTime() != null ? sdf.format(image.getCreateTime()) : null);
            return vo;
        });
    }

    @Override
    public ImageDetailVO getHallImageDetail(Integer imageId, Integer userId) {
        TpImage image = this.getById(imageId);
        if (image == null || image.getIsDeleted() == 1 || image.getIsShare() == null || image.getIsShare() != 1 || image.getAuditStatus() == null || image.getAuditStatus() != 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "图片不存在或未通过审核");
        }

        // 构建详情
        ImageDetailVO vo = new ImageDetailVO();
        vo.setImageId(image.getId());
        vo.setThumbUrl(image.getThumbUrl());
        vo.setTitle(image.getTitle());
        vo.setDesc(image.getDesc());
        vo.setTags(image.getTags());
        vo.setPrice(image.getPrice());
        vo.setViewCount(image.getViewCount());
        vo.setCollectCount(image.getCollectCount());
        vo.setSellCount(image.getSellCount());
        if (image.getCreateTime() != null) {
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            vo.setCreateTime(sdf.format(image.getCreateTime()));
        }

        // 作者信息
        TpUser author = userService.getById(image.getUserId());
        if (author != null) {
            ImageDetailVO.AuthorVO authorVO = new ImageDetailVO.AuthorVO();
            authorVO.setUserId(author.getId());
            authorVO.setUsername(author.getUsername());
            authorVO.setAvatar(author.getAvatar());
            authorVO.setIsCertified(author.getIsCertified());
            vo.setAuthor(authorVO);
        }

        // 是否收藏
        boolean isCollect = false;
        if (userId != null) {
            LambdaQueryWrapper<TpCollection> collectionWrapper = new LambdaQueryWrapper<>();
            collectionWrapper.eq(TpCollection::getUserId, userId);
            collectionWrapper.eq(TpCollection::getImageId, imageId);
            collectionWrapper.eq(TpCollection::getIsDeleted, 0);
            isCollect = collectionMapper.selectCount(collectionWrapper) > 0;
        }
        vo.setIsCollect(isCollect);

        // 原图URL：免费或已购买的收费图片可返回
        boolean canDownload = false;
        if (image.getPrice() == null || image.getPrice().compareTo(BigDecimal.ZERO) == 0) {
            canDownload = true;
        } else if (userId != null) {
            LambdaQueryWrapper<TpOrder> orderWrapper = new LambdaQueryWrapper<>();
            orderWrapper.eq(TpOrder::getImageId, imageId);
            orderWrapper.eq(TpOrder::getBuyerId, userId);
            orderWrapper.eq(TpOrder::getOrderStatus, 1);
            orderWrapper.eq(TpOrder::getIsDeleted, 0);
            canDownload = orderMapper.selectCount(orderWrapper) > 0;
        }
        vo.setOriginalUrl(canDownload ? image.getOriginalUrl() : null);

        // 原子增加浏览量
        LambdaUpdateWrapper<TpImage> viewWrapper = new LambdaUpdateWrapper<>();
        viewWrapper.eq(TpImage::getId, image.getId())
                .setSql("view_count = view_count + 1");
        this.update(viewWrapper);

        return vo;
    }

    @Override
    public AlbumImageDetailVO getAlbumImageDetail(Integer imageId, Integer currentUserId) {
        // 1. 查询图片
        TpImage image = this.getById(imageId);
        if (image == null || image.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "图片不存在");
        }

        // 2. 查询相册信息
        TpAlbum album = albumService.getById(image.getAlbumId());
        if (album == null || album.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "相册不存在");
        }

        // 3. 判断是否是拥有者
        boolean isOwner = currentUserId != null && currentUserId.equals(image.getUserId());

        // 4. 权限检查：非拥有者只能查看已分享到大厅且审核通过的图片，或者公开相册的图片
        if (!isOwner) {
            // 检查相册是否公开
            if (album.getPrivacy() != null && album.getPrivacy() == 0) {
                // 仅自己可见的相册
                throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限查看该图片");
            }
            // 如果图片分享到大厅，需要审核通过
            if (image.getIsShare() != null && image.getIsShare() == 1) {
                if (image.getAuditStatus() == null || image.getAuditStatus() != 1) {
                    throw new BusinessException(ResultCodeEnum.FORBIDDEN, "图片未通过审核，无法查看");
                }
            }
        }

        // 5. 构建详情
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        AlbumImageDetailVO vo = new AlbumImageDetailVO();
        vo.setAlbumId(album.getId());
        vo.setAlbumName(album.getName());
        vo.setImageId(image.getId());
        vo.setThumbUrl(image.getThumbUrl());
        vo.setTitle(image.getTitle());
        vo.setDesc(image.getDesc());
        vo.setTags(image.getTags());
        vo.setPrice(image.getPrice());
        vo.setIsShare(image.getIsShare());
        vo.setAuditStatus(image.getAuditStatus());
        vo.setAuditRemark(image.getAuditRemark());
        vo.setViewCount(image.getViewCount());
        vo.setCollectCount(image.getCollectCount());
        vo.setSellCount(image.getSellCount());
        vo.setIsOwner(isOwner);
        if (image.getCreateTime() != null) {
            vo.setCreateTime(sdf.format(image.getCreateTime()));
        }
        if (image.getUpdateTime() != null) {
            vo.setUpdateTime(sdf.format(image.getUpdateTime()));
        }

        // 6. 作者信息
        TpUser author = userService.getById(image.getUserId());
        if (author != null) {
            AlbumImageDetailVO.AuthorVO authorVO = new AlbumImageDetailVO.AuthorVO();
            authorVO.setUserId(author.getId());
            authorVO.setUsername(author.getUsername());
            authorVO.setAvatar(author.getAvatar());
            authorVO.setIsCertified(author.getIsCertified());
            vo.setAuthor(authorVO);
        }

        // 7. 是否收藏
        boolean isCollect = false;
        if (currentUserId != null) {
            LambdaQueryWrapper<TpCollection> collectionWrapper = new LambdaQueryWrapper<>();
            collectionWrapper.eq(TpCollection::getUserId, currentUserId);
            collectionWrapper.eq(TpCollection::getImageId, imageId);
            collectionWrapper.eq(TpCollection::getIsDeleted, 0);
            isCollect = collectionMapper.selectCount(collectionWrapper) > 0;
        }
        vo.setIsCollect(isCollect);

        // 8. 是否已购买
        boolean isPurchased = false;
        if (currentUserId != null && !isOwner) {
            LambdaQueryWrapper<TpOrder> orderWrapper = new LambdaQueryWrapper<>();
            orderWrapper.eq(TpOrder::getImageId, imageId);
            orderWrapper.eq(TpOrder::getBuyerId, currentUserId);
            orderWrapper.eq(TpOrder::getOrderStatus, 1);
            orderWrapper.eq(TpOrder::getIsDeleted, 0);
            isPurchased = orderMapper.selectCount(orderWrapper) > 0;
        }
        vo.setIsPurchased(isPurchased);

        // 9. 原图URL：拥有者、免费图片、已购买的收费图片可返回
        boolean canViewOriginal = isOwner || 
                                 (image.getPrice() == null || image.getPrice().compareTo(BigDecimal.ZERO) == 0) ||
                                 isPurchased;
        vo.setOriginalUrl(canViewOriginal ? image.getOriginalUrl() : null);

        // 10. 增加浏览量（仅非拥有者查看时增加，原子操作）
        if (!isOwner) {
            LambdaUpdateWrapper<TpImage> viewWrapper = new LambdaUpdateWrapper<>();
            viewWrapper.eq(TpImage::getId, image.getId())
                    .setSql("view_count = view_count + 1");
            this.update(viewWrapper);
        }

        return vo;
    }

    /**
     * 验证上传参数
     */
    private void validateUploadParams(MultipartFile imageFile, Integer albumId, String title, 
                                     BigDecimal price, Integer isShare) {
        if (imageFile == null || imageFile.isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "图片文件不能为空");
        }

        // 验证文件大小
        if (imageFile.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "图片文件大小不能超过20MB");
        }

        // 验证文件格式
        String originalFilename = imageFile.getOriginalFilename();
        if (originalFilename == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "文件名不能为空");
        }
        String extension = "";
        if (originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        boolean validFormat = false;
        for (String allowedExt : ALLOWED_EXTENSIONS) {
            if (extension.equalsIgnoreCase(allowedExt)) {
                validFormat = true;
                break;
            }
        }
        if (!validFormat) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "图片格式不支持（支持格式：JPG/PNG/RAW）");
        }

        if (albumId == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "相册ID不能为空");
        }

        if (title == null || title.trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "图片标题不能为空");
        }
        if (title.length() < 2 || title.length() > 100) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "图片标题长度必须在2-100位之间");
        }

        if (price == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "价格不能为空");
        }
        if (price.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "价格不能为负数");
        }
        if (price.compareTo(BigDecimal.ZERO) > 0 && price.compareTo(new BigDecimal("0.1")) < 0) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "收费图片价格不能低于0.1元");
        }

        if (isShare == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "是否分享至大厅不能为空");
        }
        if (isShare != 0 && isShare != 1) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "分享状态错误（0=否，1=是）");
        }
    }

    @Override
    public IPage<AdminImageAuditVO> getImageAuditList(Integer auditStatus, String title, Integer userId,
                                                      Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpImage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpImage::getIsShare, 1); // 只查询分享至大厅的图片
        wrapper.eq(TpImage::getIsDeleted, 0);

        // 审核状态筛选
        if (auditStatus != null) {
            wrapper.eq(TpImage::getAuditStatus, auditStatus);
        }

        // 标题模糊搜索
        if (title != null && !title.trim().isEmpty()) {
            wrapper.like(TpImage::getTitle, title);
        }

        // 上传用户ID筛选
        if (userId != null) {
            wrapper.eq(TpImage::getUserId, userId);
        }

        wrapper.orderByDesc(TpImage::getCreateTime);

        // 分页查询
        Page<TpImage> page = new Page<>(pageNum, pageSize);
        IPage<TpImage> imagePage = this.page(page, wrapper);

        // 转换为VO
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return imagePage.convert(image -> {
            AdminImageAuditVO vo = new AdminImageAuditVO();
            vo.setImageId(image.getId());
            vo.setTitle(image.getTitle());
            vo.setThumbUrl(image.getThumbUrl());
            vo.setOriginalUrl(image.getOriginalUrl());
            vo.setPrice(image.getPrice());
            vo.setTags(image.getTags());
            vo.setUserId(image.getUserId());
            vo.setAuditStatus(image.getAuditStatus());
            vo.setAuditRemark(image.getAuditRemark());

            // 审核状态描述
            if (image.getAuditStatus() != null) {
                switch (image.getAuditStatus()) {
                    case 0:
                        vo.setAuditStatusDesc("待审核");
                        break;
                    case 1:
                        vo.setAuditStatusDesc("审核通过");
                        break;
                    case 2:
                        vo.setAuditStatusDesc("审核驳回");
                        break;
                    default:
                        vo.setAuditStatusDesc("未知");
                }
            }

            // 上传用户信息
            TpUser user = userService.getById(image.getUserId());
            if (user != null) {
                vo.setUsername(user.getUsername());
            }

            // 时间格式化
            if (image.getCreateTime() != null) {
                vo.setCreateTime(sdf.format(image.getCreateTime()));
            }
            if (image.getUpdateTime() != null) {
                vo.setUpdateTime(sdf.format(image.getUpdateTime()));
            }

            return vo;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditImage(Integer adminId, Integer imageId, Integer auditStatus, String auditRemark) {
        // 1. 验证管理员权限
        TpUser admin = userService.getById(adminId);
        if (admin == null || admin.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "管理员不存在");
        }
        if (admin.getRole() == null || admin.getRole() != 1) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限操作");
        }

        // 2. 验证图片
        TpImage image = this.getById(imageId);
        if (image == null || image.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "图片不存在");
        }

        // 3. 验证审核状态值
        if (auditStatus == null || (auditStatus != 1 && auditStatus != 2)) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "审核状态错误（1=审核通过，2=审核驳回）");
        }

        // 4. 更新审核状态
        image.setAuditStatus(auditStatus);
        image.setAuditRemark(auditRemark);
        image.setUpdateTime(new Date());
        this.updateById(image);

        // 审核通过后同步到 ES
        if (auditStatus == 1) {
            syncToES(this.getById(imageId));
        }
    }

    @Override
    public int reindexAllToES() {
        LambdaQueryWrapper<TpImage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpImage::getIsShare, 1);
        wrapper.eq(TpImage::getIsDeleted, 0);
        wrapper.eq(TpImage::getAuditStatus, 1);
        List<TpImage> images = this.list(wrapper);
        int count = 0;
        for (TpImage image : images) {
            try {
                syncToES(image);
                count++;
            } catch (Exception e) {
                log.warn("ES 索引失败: imageId={}", image.getId(), e);
            }
        }
        log.info("ES 全量索引完成: {}/{}", count, images.size());
        return count;
    }

    /** 同步图片到 Elasticsearch */
    private void syncToES(TpImage image) {
        if (image == null || image.getIsShare() == null || image.getIsShare() != 1) {
            return;
        }
        try {
            PhotoImageDocument doc = new PhotoImageDocument();
            doc.setImageId(image.getId());
            doc.setTitle(image.getTitle());
            doc.setDesc(image.getDesc());
            doc.setTags(image.getTags());
            doc.setThumbUrl(image.getThumbUrl());
            doc.setPrice(image.getPrice());
            doc.setIsFree(image.getPrice() == null || image.getPrice().compareTo(java.math.BigDecimal.ZERO) == 0);
            doc.setAuthorId(image.getUserId());
            doc.setAuditStatus(image.getAuditStatus());
            doc.setViewCount(image.getViewCount());
            doc.setCollectCount(image.getCollectCount());
            doc.setSellCount(image.getSellCount());
            if (image.getCreateTime() != null) {
                doc.setCreateTime(image.getCreateTime().toInstant()
                        .atZone(java.time.ZoneId.systemDefault()).toLocalDateTime());
            }

            TpUser author = userService.getById(image.getUserId());
            if (author != null) {
                doc.setAuthorName(author.getUsername());
                doc.setAuthorAvatar(author.getAvatar());
            }

            esRepository.save(doc);
        } catch (Exception e) {
            log.warn("同步 ES 失败，不影响主流程: imageId={}", image.getId(), e);
        }
    }
}





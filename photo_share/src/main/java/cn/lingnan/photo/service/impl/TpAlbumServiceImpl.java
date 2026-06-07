package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpAlbum;
import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpAlbumMapper;
import cn.lingnan.photo.service.TpAlbumService;
import cn.lingnan.photo.util.ResultCodeEnum;
import cn.lingnan.photo.vo.AlbumVO;
import cn.lingnan.photo.vo.CreateAlbumRequest;
import cn.lingnan.photo.vo.CreateAlbumResponse;
import cn.lingnan.photo.vo.UpdateAlbumRequest;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
* @author 86183
* @description 针对表【tp_album(相册表)】的数据库操作Service实现
* @createDate 2026-01-12 09:06:01
*/
@Service
public class TpAlbumServiceImpl extends ServiceImpl<TpAlbumMapper, TpAlbum>
    implements TpAlbumService{

    @Autowired
    private cn.lingnan.photo.mapper.TpImageMapper imageMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CreateAlbumResponse createAlbum(Integer userId, CreateAlbumRequest request) {
        // 1. 参数验证
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "相册名称不能为空");
        }
        if (request.getName().length() < 2 || request.getName().length() > 50) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "相册名称长度必须在2-50位之间");
        }
        if (request.getPrivacy() == null || (request.getPrivacy() != 0 && request.getPrivacy() != 1)) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "隐私状态错误（0=公开，1=仅自己可见）");
        }

        // 2. 创建相册
        TpAlbum album = new TpAlbum();
        album.setUserId(userId);
        album.setName(request.getName());
        album.setDesc(request.getDesc());
        album.setPrivacy(request.getPrivacy());
        album.setPicCount(0);
        album.setIsDeleted(0);
        album.setCreateTime(new Date());
        album.setUpdateTime(new Date());
        this.save(album);

        // 3. 构建响应
        CreateAlbumResponse response = new CreateAlbumResponse();
        response.setAlbumId(album.getId());
        response.setName(album.getName());

        return response;
    }

    @Override
    public List<AlbumVO> getAlbumList(Integer userId) {
        LambdaQueryWrapper<TpAlbum> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpAlbum::getUserId, userId);
        wrapper.eq(TpAlbum::getIsDeleted, 0);
        wrapper.orderByDesc(TpAlbum::getCreateTime);
        List<TpAlbum> albums = this.list(wrapper);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return albums.stream().map(album -> {
            AlbumVO vo = new AlbumVO();
            vo.setAlbumId(album.getId());
            vo.setName(album.getName());
            vo.setDesc(album.getDesc());
            vo.setPrivacy(album.getPrivacy());
            vo.setPicCount(album.getPicCount() != null ? album.getPicCount() : 0);
            if (album.getCreateTime() != null) {
                vo.setCreateTime(sdf.format(album.getCreateTime()));
            }
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAlbum(Integer userId, UpdateAlbumRequest request) {
        // 1. 参数验证
        if (request.getAlbumId() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "相册ID不能为空");
        }

        // 2. 获取相册并验证权限
        TpAlbum album = getAlbumById(request.getAlbumId(), userId);
        if (!album.getUserId().equals(userId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限操作此相册");
        }

        // 3. 更新相册信息
        boolean needUpdate = false;
        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            if (request.getName().length() < 2 || request.getName().length() > 50) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "相册名称长度必须在2-50位之间");
            }
            album.setName(request.getName());
            needUpdate = true;
        }
        if (request.getDesc() != null) {
            album.setDesc(request.getDesc());
            needUpdate = true;
        }
        if (request.getPrivacy() != null) {
            if (request.getPrivacy() != 0 && request.getPrivacy() != 1) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "隐私状态错误（0=公开，1=仅自己可见）");
            }
            album.setPrivacy(request.getPrivacy());
            needUpdate = true;
        }

        if (needUpdate) {
            album.setUpdateTime(new Date());
            this.updateById(album);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAlbum(Integer userId, Integer albumId) {
        // 1. 获取相册并验证权限
        TpAlbum album = getAlbumById(albumId, userId);
        if (!album.getUserId().equals(userId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限删除此相册");
        }

        // 2. 逻辑删除相册
        album.setIsDeleted(1);
        album.setUpdateTime(new Date());
        this.updateById(album);

        // 3. 删除相册内所有图片（逻辑删除）
        LambdaQueryWrapper<TpImage> imageWrapper = new LambdaQueryWrapper<>();
        imageWrapper.eq(TpImage::getAlbumId, albumId);
        imageWrapper.eq(TpImage::getIsDeleted, 0);
        List<TpImage> images = imageMapper.selectList(imageWrapper);

        // 注意：已卖出的图片仅删除关联，保留订单记录（这里简单处理，实际应该检查订单）
        for (TpImage image : images) {
            image.setIsDeleted(1);
            image.setUpdateTime(new Date());
            imageMapper.updateById(image);
        }

        // 4. 更新相册图片数量
        album.setPicCount(0);
        this.updateById(album);
    }

    @Override
    public TpAlbum getAlbumById(Integer albumId, Integer userId) {
        TpAlbum album = this.getById(albumId);
        if (album == null || album.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "相册不存在");
        }
        // 如果是查看他人相册，需要检查隐私设置
        if (!album.getUserId().equals(userId)) {
            if (album.getPrivacy() == 1) {
                throw new BusinessException(ResultCodeEnum.FORBIDDEN, "该相册为私密相册，无权访问");
            }
        }
        return album;
    }
}





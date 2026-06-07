package cn.lingnan.photo.service;

import cn.lingnan.photo.entity.TpAlbum;
import cn.lingnan.photo.vo.AlbumVO;
import cn.lingnan.photo.vo.CreateAlbumRequest;
import cn.lingnan.photo.vo.CreateAlbumResponse;
import cn.lingnan.photo.vo.UpdateAlbumRequest;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author 86183
* @description 针对表【tp_album(相册表)】的数据库操作Service
* @createDate 2026-01-12 09:06:01
*/
public interface TpAlbumService extends IService<TpAlbum> {

    /**
     * 创建相册
     */
    CreateAlbumResponse createAlbum(Integer userId, CreateAlbumRequest request);

    /**
     * 获取用户相册列表
     */
    List<AlbumVO> getAlbumList(Integer userId);

    /**
     * 更新相册信息
     */
    void updateAlbum(Integer userId, UpdateAlbumRequest request);

    /**
     * 删除相册
     */
    void deleteAlbum(Integer userId, Integer albumId);

    /**
     * 根据ID获取相册（检查权限）
     */
    TpAlbum getAlbumById(Integer albumId, Integer userId);
}

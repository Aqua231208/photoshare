package cn.lingnan.photo.service;

import cn.lingnan.photo.entity.TpCollection;
import cn.lingnan.photo.vo.CollectItemVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author 86183
* @description 针对表【tp_collection(收藏表)】的数据库操作Service
* @createDate 2026-01-12 09:06:01
*/
public interface TpCollectionService extends IService<TpCollection> {

    /**
     * 收藏图片
     */
    void addCollect(Integer userId, Integer imageId);

    /**
     * 取消收藏
     */
    void removeCollect(Integer userId, Integer imageId);

    /**
     * 收藏列表
     */
    IPage<CollectItemVO> getCollectList(Integer userId, Integer pageNum, Integer pageSize);
}

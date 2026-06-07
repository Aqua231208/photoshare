package cn.lingnan.photo.service;

import cn.lingnan.photo.entity.TpBrowse;
import cn.lingnan.photo.vo.BrowseItemVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author 86183
* @description 针对表【tp_browse(历史浏览记录表)】的数据库操作Service
* @createDate 2026-01-12 09:06:01
*/
public interface TpBrowseService extends IService<TpBrowse> {

    /**
     * 记录浏览
     */
    void recordBrowse(Integer userId, Integer imageId);

    /**
     * 浏览列表
     */
    IPage<BrowseItemVO> getBrowseList(Integer userId, Integer pageNum, Integer pageSize);
}

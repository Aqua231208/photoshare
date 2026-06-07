package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpCollection;
import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpCollectionMapper;
import cn.lingnan.photo.mapper.TpImageMapper;
import cn.lingnan.photo.service.TpCollectionService;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.ResultCodeEnum;
import cn.lingnan.photo.vo.CollectItemVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
* @author 86183
* @description 针对表【tp_collection(收藏表)】的数据库操作Service实现
* @createDate 2026-01-12 09:06:01
*/
@Service
public class TpCollectionServiceImpl extends ServiceImpl<TpCollectionMapper, TpCollection>
    implements TpCollectionService{

    @Autowired
    private TpImageMapper imageMapper;

    @Autowired
    private TpUserService userService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addCollect(Integer userId, Integer imageId) {
        TpImage image = imageMapper.selectById(imageId);
        if (image == null || image.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "图片不存在");
        }

        // 先查询是否存在任何记录（包括已删除的）
        LambdaQueryWrapper<TpCollection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpCollection::getUserId, userId);
        wrapper.eq(TpCollection::getImageId, imageId);
        // 不限制 isDeleted，查询所有记录
        TpCollection exist = this.getOne(wrapper);
        
        if (exist != null) {
            // 如果记录已存在
            if (exist.getIsDeleted() == 0) {
                // 已经是收藏状态，直接返回
                return;
            } else {
                // 是已删除的记录，恢复它
                exist.setIsDeleted(0);
                exist.setCreateTime(new Date());
                this.updateById(exist);

                // 原子增加收藏数
                incrementCollectCount(image.getId());
                return;
            }
        }

        // 不存在任何记录，插入新记录
        TpCollection c = new TpCollection();
        c.setUserId(userId);
        c.setImageId(imageId);
        c.setCreateTime(new Date());
        c.setIsDeleted(0);
        this.save(c);

        // 原子增加收藏数
        incrementCollectCount(image.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeCollect(Integer userId, Integer imageId) {
        LambdaQueryWrapper<TpCollection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpCollection::getUserId, userId);
        wrapper.eq(TpCollection::getImageId, imageId);
        wrapper.eq(TpCollection::getIsDeleted, 0);
        TpCollection exist = this.getOne(wrapper);
        if (exist == null) {
            return;
        }
        exist.setIsDeleted(1);
        this.updateById(exist);

        // 原子减少收藏数（不低于0）
        LambdaUpdateWrapper<TpImage> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(TpImage::getId, imageId)
                .gt(TpImage::getCollectCount, 0)
                .setSql("collect_count = collect_count - 1");
        imageMapper.update(updateWrapper);
    }

    /** 原子增加收藏数 */
    private void incrementCollectCount(Integer imageId) {
        LambdaUpdateWrapper<TpImage> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(TpImage::getId, imageId)
                .setSql("collect_count = collect_count + 1");
        imageMapper.update(wrapper);
    }

    @Override
    public IPage<CollectItemVO> getCollectList(Integer userId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpCollection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpCollection::getUserId, userId);
        wrapper.eq(TpCollection::getIsDeleted, 0);
        wrapper.orderByDesc(TpCollection::getCreateTime);
        Page<TpCollection> page = new Page<>(pageNum, pageSize);
        IPage<TpCollection> cPage = this.page(page, wrapper);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        // 过滤掉不在分享大厅中的图片（未分享、未通过审核、已删除）
        List<CollectItemVO> voList = new ArrayList<>();
        for (TpCollection c : cPage.getRecords()) {
            TpImage image = imageMapper.selectById(c.getImageId());
            // 只保留：未删除、已分享、审核通过 的图片（分享大厅可见）
            if (image == null
                    || image.getIsDeleted() != null && image.getIsDeleted() == 1
                    || image.getIsShare() == null || image.getIsShare() == 0
                    || image.getAuditStatus() == null || image.getAuditStatus() != 1) {
                // 这条收藏记录对应的图片不在分享大厅，跳过
                continue;
            }

            CollectItemVO vo = new CollectItemVO();
            vo.setImageId(c.getImageId());
            vo.setCollectTime(c.getCreateTime() != null ? sdf.format(c.getCreateTime()) : null);

            vo.setThumbUrl(image.getThumbUrl());
            vo.setTitle(image.getTitle());
            vo.setPrice(image.getPrice());

            TpUser author = userService.getById(image.getUserId());
            if (author != null) {
                CollectItemVO.AuthorSimple au = new CollectItemVO.AuthorSimple();
                au.setUserId(author.getId());
                au.setUsername(author.getUsername());
                au.setAvatar(author.getAvatar());
                vo.setAuthor(au);
            }

            voList.add(vo);
        }

        // 构造新的分页结果，分页信息沿用原分页，仅当前页记录过滤
        Page<CollectItemVO> voPage = new Page<>(pageNum, pageSize);
        voPage.setCurrent(cPage.getCurrent());
        voPage.setSize(cPage.getSize());
        voPage.setTotal(cPage.getTotal());
        voPage.setRecords(voList);
        return voPage;
    }
}





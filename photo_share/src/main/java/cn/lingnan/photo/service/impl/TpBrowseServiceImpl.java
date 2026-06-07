package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpBrowse;
import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpBrowseMapper;
import cn.lingnan.photo.service.TpBrowseService;
import cn.lingnan.photo.service.TpImageService;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.ResultCodeEnum;
import cn.lingnan.photo.vo.BrowseItemVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
* @author 86183
* @description 针对表【tp_browse(历史浏览记录表)】的数据库操作Service实现
* @createDate 2026-01-12 09:06:01
*/
@Service
public class TpBrowseServiceImpl extends ServiceImpl<TpBrowseMapper, TpBrowse>
    implements TpBrowseService{

    @Autowired
    private TpImageService imageService;

    @Autowired
    private TpUserService userService;

    @Override
    public void recordBrowse(Integer userId, Integer imageId) {
        TpImage image = imageService.getById(imageId);
        if (image == null || image.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "图片不存在");
        }

        // 查找最近一条浏览记录，存在则更新时间，不存在则插入
        LambdaQueryWrapper<TpBrowse> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpBrowse::getUserId, userId);
        wrapper.eq(TpBrowse::getImageId, imageId);
        wrapper.orderByDesc(TpBrowse::getBrowseTime);
        wrapper.last("LIMIT 1");
        TpBrowse exist = this.getOne(wrapper);

        if (exist != null) {
            exist.setBrowseTime(new Date());
            exist.setIsDeleted(0);
            this.updateById(exist);
        } else {
            TpBrowse browse = new TpBrowse();
            browse.setUserId(userId);
            browse.setImageId(imageId);
            browse.setBrowseTime(new Date());
            browse.setIsDeleted(0);
            this.save(browse);
        }
    }

    @Override
    public IPage<BrowseItemVO> getBrowseList(Integer userId, Integer pageNum, Integer pageSize) {
        // 按图片去重：同一张图片只保留最后一次浏览时间
        QueryWrapper<TpBrowse> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.eq("is_deleted", 0);
        // 只查询需要的字段，browse_time 取最大值作为该图片最后一次浏览时间
        wrapper.select("user_id", "image_id", "MAX(browse_time) AS browse_time");
        // 按用户+图片分组去重
        wrapper.groupBy("user_id", "image_id");
        // 按最近浏览时间倒序
        wrapper.orderByDesc("MAX(browse_time)");

        Page<TpBrowse> page = new Page<>(pageNum, pageSize);
        IPage<TpBrowse> bPage = this.page(page, wrapper);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        // 将不在分享大厅中的图片（未分享、未通过审核、已删除）过滤掉
        List<BrowseItemVO> voList = new ArrayList<>();
        for (TpBrowse b : bPage.getRecords()) {
            TpImage image = imageService.getById(b.getImageId());
            // 只保留：未删除、已分享、审核通过 的图片（分享大厅可见）
            if (image == null
                    || image.getIsDeleted() != null && image.getIsDeleted() == 1
                    || image.getIsShare() == null || image.getIsShare() == 0
                    || image.getAuditStatus() == null || image.getAuditStatus() != 1) {
                // 这条浏览记录对应的图片不在分享大厅，跳过
                continue;
            }

            BrowseItemVO vo = new BrowseItemVO();
            vo.setImageId(b.getImageId());
            vo.setBrowseTime(b.getBrowseTime() != null ? sdf.format(b.getBrowseTime()) : null);

            vo.setThumbUrl(image.getThumbUrl());
            vo.setTitle(image.getTitle());
            vo.setPrice(image.getPrice());

            TpUser author = userService.getById(image.getUserId());
            if (author != null) {
                BrowseItemVO.AuthorSimple au = new BrowseItemVO.AuthorSimple();
                au.setUserId(author.getId());
                au.setUsername(author.getUsername());
                au.setAvatar(author.getAvatar());
                vo.setAuthor(au);
            }

            voList.add(vo);
        }

        // 构造新的分页结果，分页信息沿用原分页，仅当前页记录过滤
        Page<BrowseItemVO> voPage = new Page<>(pageNum, pageSize);
        voPage.setCurrent(bPage.getCurrent());
        voPage.setSize(bPage.getSize());
        voPage.setTotal(bPage.getTotal());
        voPage.setRecords(voList);
        return voPage;
    }
}





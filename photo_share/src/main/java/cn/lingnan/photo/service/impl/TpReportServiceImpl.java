package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.entity.TpReport;
import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpReportMapper;
import cn.lingnan.photo.service.TpImageService;
import cn.lingnan.photo.service.TpReportService;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.ResultCodeEnum;
import cn.lingnan.photo.vo.AdminReportVO;
import cn.lingnan.photo.vo.HandleReportRequest;
import cn.lingnan.photo.vo.ReportRequest;
import cn.lingnan.photo.vo.ReportVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
* @author 86183
* @description 针对表【tp_report(图片举报表)】的数据库操作Service实现
* @createDate 2026-01-12 21:42:28
*/
@Slf4j
@Service
public class TpReportServiceImpl extends ServiceImpl<TpReportMapper, TpReport>
    implements TpReportService{

    @Autowired
    private TpImageService imageService;

    @Autowired
    private TpUserService userService;

    // 举报类型映射
    private static final Map<Integer, String> REPORT_TYPE_MAP = new HashMap<>();
    static {
        REPORT_TYPE_MAP.put(1, "色情低俗");
        REPORT_TYPE_MAP.put(2, "暴力血腥");
        REPORT_TYPE_MAP.put(3, "违法违规");
        REPORT_TYPE_MAP.put(4, "侵权盗版");
        REPORT_TYPE_MAP.put(5, "虚假信息");
        REPORT_TYPE_MAP.put(6, "其他");
    }

    // 举报状态映射
    private static final Map<Integer, String> REPORT_STATUS_MAP = new HashMap<>();
    static {
        REPORT_STATUS_MAP.put(0, "待处理");
        REPORT_STATUS_MAP.put(1, "已处理");
        REPORT_STATUS_MAP.put(2, "已驳回");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitReport(Integer reporterId, ReportRequest request) {
        // 1. 参数验证
        if (request.getImageId() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "图片ID不能为空");
        }
        if (request.getReportType() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "举报类型不能为空");
        }
        if (request.getReportType() < 1 || request.getReportType() > 6) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "举报类型错误（1-6）");
        }
        if (request.getReportReason() != null && request.getReportReason().length() > 500) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "举报原因不能超过500字");
        }

        // 2. 验证图片是否存在且已分享至大厅
        TpImage image = imageService.getById(request.getImageId());
        if (image == null || image.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "图片不存在");
        }
        if (image.getIsShare() == null || image.getIsShare() != 1) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "该图片未分享至大厅，无法举报");
        }

        // 3. 验证举报人是否存在
        TpUser reporter = userService.getById(reporterId);
        if (reporter == null || reporter.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "举报人不存在");
        }

        // 4. 检查是否已经举报过该图片
        LambdaQueryWrapper<TpReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpReport::getImageId, request.getImageId());
        wrapper.eq(TpReport::getReporterId, reporterId);
        wrapper.eq(TpReport::getIsDeleted, 0);
        long count = this.count(wrapper);
        if (count > 0) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "您已经举报过该图片");
        }

        // 5. 不能举报自己的图片
        if (image.getUserId().equals(reporterId)) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "不能举报自己的图片");
        }

        // 6. 保存举报记录
        TpReport report = new TpReport();
        report.setImageId(request.getImageId());
        report.setReporterId(reporterId);
        report.setReportType(request.getReportType());
        report.setReportReason(request.getReportReason());
        report.setReportStatus(0); // 待处理
        report.setIsDeleted(0);
        report.setCreateTime(new Date());
        report.setUpdateTime(new Date());
        this.save(report);

        log.info("用户提交举报：reporterId={}, imageId={}, reportType={}", reporterId, request.getImageId(), request.getReportType());
    }

    @Override
    public IPage<ReportVO> getMyReportList(Integer reporterId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpReport::getReporterId, reporterId);
        wrapper.eq(TpReport::getIsDeleted, 0);
        wrapper.orderByDesc(TpReport::getCreateTime);

        Page<TpReport> page = new Page<>(pageNum, pageSize);
        IPage<TpReport> reportPage = this.page(page, wrapper);

        return convertToVO(reportPage);
    }

    @Override
    public IPage<ReportVO> getReportList(Integer reportStatus, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpReport::getIsDeleted, 0);
        if (reportStatus != null) {
            wrapper.eq(TpReport::getReportStatus, reportStatus);
        }
        wrapper.orderByDesc(TpReport::getCreateTime);

        Page<TpReport> page = new Page<>(pageNum, pageSize);
        IPage<TpReport> reportPage = this.page(page, wrapper);

        return convertToVO(reportPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleReport(Integer handlerId, HandleReportRequest request) {
        // 1. 参数验证
        if (request.getReportId() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "举报ID不能为空");
        }
        if (request.getHandleAction() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "处理操作不能为空");
        }
        if (request.getHandleAction() != 1 && request.getHandleAction() != 2) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "处理操作错误（1=已处理，2=已驳回）");
        }

        // 2. 查询举报记录
        TpReport report = this.getById(request.getReportId());
        if (report == null || report.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "举报记录不存在");
        }

        // 3. 检查是否已处理
        if (report.getReportStatus() != 0) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "该举报已处理，不能重复处理");
        }

        // 4. 验证处理人是否存在
        TpUser handler = userService.getById(handlerId);
        if (handler == null || handler.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "处理人不存在");
        }

        // 5. 更新举报记录
        report.setReportStatus(request.getHandleAction()); // 1=已处理，2=已驳回
        report.setHandlerId(handlerId);
        report.setHandleTime(new Date());
        report.setHandleRemark(request.getHandleRemark());
        report.setUpdateTime(new Date());
        this.updateById(report);

        // 6. 如果处理通过，下架图片
        if (request.getHandleAction() == 1) {
            TpImage image = imageService.getById(report.getImageId());
            if (image != null && image.getIsDeleted() == 0) {
                image.setIsShare(0); // 下架图片
                image.setAuditStatus(0);
                image.setUpdateTime(new Date());
                imageService.updateById(image);
                log.info("处理举报通过，已下架图片：imageId={}", report.getImageId());
            }
        }

        log.info("管理员处理举报：handlerId={}, reportId={}, action={}", handlerId, request.getReportId(), request.getHandleAction());
    }

    /**
     * 转换为VO
     */
    private IPage<ReportVO> convertToVO(IPage<TpReport> reportPage) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        
        return reportPage.convert(report -> {
            ReportVO vo = new ReportVO();
            vo.setReportId(report.getId());
            vo.setImageId(report.getImageId());
            vo.setReporterId(report.getReporterId());
            vo.setReportType(report.getReportType());
            vo.setReportTypeDesc(REPORT_TYPE_MAP.get(report.getReportType()));
            vo.setReportReason(report.getReportReason());
            vo.setReportStatus(report.getReportStatus());
            vo.setReportStatusDesc(REPORT_STATUS_MAP.get(report.getReportStatus()));
            vo.setHandlerId(report.getHandlerId());
            vo.setHandleRemark(report.getHandleRemark());
            
            if (report.getCreateTime() != null) {
                vo.setCreateTime(sdf.format(report.getCreateTime()));
            }
            if (report.getHandleTime() != null) {
                vo.setHandleTime(sdf.format(report.getHandleTime()));
            }

            // 获取图片信息
            TpImage image = imageService.getById(report.getImageId());
            if (image != null) {
                vo.setImageTitle(image.getTitle());
                vo.setImageThumbUrl(image.getThumbUrl());
            }

            // 获取举报人信息
            TpUser reporter = userService.getById(report.getReporterId());
            if (reporter != null) {
                vo.setReporterName(reporter.getUsername());
            }

            // 获取处理人信息
            if (report.getHandlerId() != null) {
                TpUser handler = userService.getById(report.getHandlerId());
                if (handler != null) {
                    vo.setHandlerName(handler.getUsername());
                }
            }

            return vo;
        });
    }

    @Override
    public IPage<AdminReportVO> getAdminReportList(Integer reportStatus, Integer reportType, Integer imageId,
                                                     Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpReport::getIsDeleted, 0);

        // 举报状态筛选
        if (reportStatus != null) {
            wrapper.eq(TpReport::getReportStatus, reportStatus);
        }

        // 举报类型筛选
        if (reportType != null) {
            wrapper.eq(TpReport::getReportType, reportType);
        }

        // 图片ID筛选
        if (imageId != null) {
            wrapper.eq(TpReport::getImageId, imageId);
        }

        wrapper.orderByDesc(TpReport::getCreateTime);

        // 分页查询
        Page<TpReport> page = new Page<>(pageNum, pageSize);
        IPage<TpReport> reportPage = this.page(page, wrapper);

        // 转换为AdminReportVO
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return reportPage.convert(report -> {
            AdminReportVO vo = new AdminReportVO();
            vo.setReportId(report.getId());
            vo.setImageId(report.getImageId());
            vo.setReporterId(report.getReporterId());
            vo.setReportType(report.getReportType());
            vo.setReportTypeDesc(REPORT_TYPE_MAP.get(report.getReportType()));
            vo.setReportReason(report.getReportReason());
            vo.setReportStatus(report.getReportStatus());
            vo.setReportStatusDesc(REPORT_STATUS_MAP.get(report.getReportStatus()));
            vo.setHandlerId(report.getHandlerId());
            vo.setHandleRemark(report.getHandleRemark());

            // 时间格式化
            if (report.getCreateTime() != null) {
                vo.setCreateTime(sdf.format(report.getCreateTime()));
            }
            if (report.getHandleTime() != null) {
                vo.setHandleTime(sdf.format(report.getHandleTime()));
            }

            // 获取图片信息
            TpImage image = imageService.getById(report.getImageId());
            if (image != null) {
                vo.setImageTitle(image.getTitle());
                vo.setImageThumbUrl(image.getThumbUrl());
            }

            // 获取举报人信息
            TpUser reporter = userService.getById(report.getReporterId());
            if (reporter != null) {
                vo.setReporterName(reporter.getUsername());
            }

            // 获取处理人信息
            if (report.getHandlerId() != null) {
                TpUser handler = userService.getById(report.getHandlerId());
                if (handler != null) {
                    vo.setHandlerName(handler.getUsername());
                }
            }

            return vo;
        });
    }
}





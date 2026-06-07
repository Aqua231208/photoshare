package cn.lingnan.photo.service;

import cn.lingnan.photo.entity.TpReport;
import cn.lingnan.photo.vo.HandleReportRequest;
import cn.lingnan.photo.vo.ReportRequest;
import cn.lingnan.photo.vo.ReportVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author 86183
* @description 针对表【tp_report(图片举报表)】的数据库操作Service
* @createDate 2026-01-12 21:42:28
*/
public interface TpReportService extends IService<TpReport> {

    /**
     * 提交举报
     * @param reporterId 举报人ID
     * @param request 举报请求
     */
    void submitReport(Integer reporterId, ReportRequest request);

    /**
     * 获取我的举报列表
     * @param reporterId 举报人ID
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 举报列表
     */
    IPage<ReportVO> getMyReportList(Integer reporterId, Integer pageNum, Integer pageSize);

    /**
     * 获取举报列表（管理员使用）
     * @param reportStatus 举报状态（可选，0=待处理，1=已处理，2=已驳回）
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 举报列表
     */
    IPage<ReportVO> getReportList(Integer reportStatus, Integer pageNum, Integer pageSize);

    /**
     * 处理举报（管理员使用）
     * @param handlerId 处理人ID
     * @param request 处理请求
     */
    void handleReport(Integer handlerId, HandleReportRequest request);

    /**
     * 获取举报列表（管理员，返回AdminReportVO）
     */
    IPage<cn.lingnan.photo.vo.AdminReportVO> getAdminReportList(
            Integer reportStatus, Integer reportType, Integer imageId,
            Integer pageNum, Integer pageSize);
}

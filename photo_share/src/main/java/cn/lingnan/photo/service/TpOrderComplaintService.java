package cn.lingnan.photo.service;

import cn.lingnan.photo.entity.TpOrderComplaint;
import cn.lingnan.photo.vo.ComplaintRequest;
import cn.lingnan.photo.vo.ComplaintVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author 86183
* @description 针对表【tp_order_complaint(订单投诉表)】的数据库操作Service
* @createDate 2026-01-12 22:28:39
*/
public interface TpOrderComplaintService extends IService<TpOrderComplaint> {

    /**
     * 提交订单投诉
     * @param complainantId 投诉人ID（买家）
     * @param request 投诉请求
     */
    void submitComplaint(Integer complainantId, ComplaintRequest request);

    /**
     * 获取我的投诉列表
     * @param complainantId 投诉人ID
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 投诉列表
     */
    IPage<ComplaintVO> getMyComplaintList(Integer complainantId, Integer pageNum, Integer pageSize);

    /**
     * 获取投诉列表（管理员）
     */
    IPage<cn.lingnan.photo.vo.AdminComplaintVO> getAdminComplaintList(
            Integer complaintStatus, Integer complaintType, Integer orderId,
            Integer pageNum, Integer pageSize);

    /**
     * 处理投诉（管理员）
     */
    void handleComplaint(Integer handlerId, Long complaintId, Integer handleAction, String handleRemark);
}

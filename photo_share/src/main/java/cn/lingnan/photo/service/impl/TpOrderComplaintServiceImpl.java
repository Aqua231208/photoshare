package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.entity.TpOrder;
import cn.lingnan.photo.entity.TpOrderComplaint;
import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpImageMapper;
import cn.lingnan.photo.mapper.TpOrderComplaintMapper;
import cn.lingnan.photo.mapper.TpOrderMapper;
import cn.lingnan.photo.service.TpOrderComplaintService;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.ResultCodeEnum;
import cn.lingnan.photo.vo.AdminComplaintVO;
import cn.lingnan.photo.vo.ComplaintRequest;
import cn.lingnan.photo.vo.ComplaintVO;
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
* @description 针对表【tp_order_complaint(订单投诉表)】的数据库操作Service实现
* @createDate 2026-01-12 22:28:39
*/
@Slf4j
@Service
public class TpOrderComplaintServiceImpl extends ServiceImpl<TpOrderComplaintMapper, TpOrderComplaint>
    implements TpOrderComplaintService{

    @Autowired
    private TpOrderMapper orderMapper;

    @Autowired
    private TpImageMapper imageMapper;

    @Autowired
    private TpUserService userService;

    // 投诉类型映射
    private static final Map<Integer, String> COMPLAINT_TYPE_MAP = new HashMap<>();
    static {
        COMPLAINT_TYPE_MAP.put(1, "商品不符");
        COMPLAINT_TYPE_MAP.put(2, "质量问题");
        COMPLAINT_TYPE_MAP.put(3, "未发货");
        COMPLAINT_TYPE_MAP.put(4, "其他");
    }

    // 投诉状态映射
    private static final Map<Integer, String> COMPLAINT_STATUS_MAP = new HashMap<>();
    static {
        COMPLAINT_STATUS_MAP.put(0, "待处理");
        COMPLAINT_STATUS_MAP.put(1, "已处理");
        COMPLAINT_STATUS_MAP.put(2, "已驳回");
    }

    // 订单状态映射
    private static final Map<Integer, String> ORDER_STATUS_MAP = new HashMap<>();
    static {
        ORDER_STATUS_MAP.put(0, "待支付");
        ORDER_STATUS_MAP.put(1, "已支付");
        ORDER_STATUS_MAP.put(2, "已取消");
        ORDER_STATUS_MAP.put(3, "已完成");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitComplaint(Integer complainantId, ComplaintRequest request) {
        // 1. 参数验证
        if (request.getOrderId() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "订单ID不能为空");
        }
        if (request.getComplaintType() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "投诉类型不能为空");
        }
        if (request.getComplaintType() < 1 || request.getComplaintType() > 4) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "投诉类型错误（1-4）");
        }
        if (request.getComplaintReason() != null && request.getComplaintReason().length() > 500) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "投诉原因不能超过500字");
        }

        // 2. 验证订单是否存在且属于当前用户（买家）
        TpOrder order = orderMapper.selectById(request.getOrderId());
        if (order == null || order.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "订单不存在");
        }
        if (!order.getBuyerId().equals(complainantId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "只能投诉自己购买的订单");
        }

        // 3. 验证订单状态（只有已支付的订单才能投诉）
        if (order.getOrderStatus() == null || order.getOrderStatus() != 1) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "只能投诉已支付的订单");
        }

        // 4. 验证投诉人是否存在
        TpUser complainant = userService.getById(complainantId);
        if (complainant == null || complainant.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "投诉人不存在");
        }

        // 5. 检查是否已经投诉过该订单
        LambdaQueryWrapper<TpOrderComplaint> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpOrderComplaint::getOrderId, request.getOrderId());
        wrapper.eq(TpOrderComplaint::getComplainantId, complainantId);
        wrapper.eq(TpOrderComplaint::getIsDeleted, 0);
        long count = this.count(wrapper);
        if (count > 0) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "您已经投诉过该订单");
        }

        // 6. 保存投诉记录
        TpOrderComplaint complaint = new TpOrderComplaint();
        complaint.setOrderId(request.getOrderId());
        complaint.setComplainantId(complainantId);
        complaint.setRespondentId(order.getSellerId());
        complaint.setComplaintType(request.getComplaintType());
        complaint.setComplaintReason(request.getComplaintReason());
        complaint.setComplaintStatus(0); // 待处理
        complaint.setIsDeleted(0);
        complaint.setCreateTime(new Date());
        complaint.setUpdateTime(new Date());
        this.save(complaint);

        log.info("用户提交订单投诉：complainantId={}, orderId={}, complaintType={}", 
                complainantId, request.getOrderId(), request.getComplaintType());
    }

    @Override
    public IPage<ComplaintVO> getMyComplaintList(Integer complainantId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpOrderComplaint> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpOrderComplaint::getComplainantId, complainantId);
        wrapper.eq(TpOrderComplaint::getIsDeleted, 0);
        wrapper.orderByDesc(TpOrderComplaint::getCreateTime);

        Page<TpOrderComplaint> page = new Page<>(pageNum, pageSize);
        IPage<TpOrderComplaint> complaintPage = this.page(page, wrapper);

        return convertToVO(complaintPage);
    }

    /**
     * 转换为VO
     */
    private IPage<ComplaintVO> convertToVO(IPage<TpOrderComplaint> complaintPage) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        
        return complaintPage.convert(complaint -> {
            ComplaintVO vo = new ComplaintVO();
            vo.setComplaintId(complaint.getId());
            vo.setOrderId(complaint.getOrderId());
            vo.setComplainantId(complaint.getComplainantId());
            vo.setRespondentId(complaint.getRespondentId());
            vo.setComplaintType(complaint.getComplaintType());
            vo.setComplaintTypeDesc(COMPLAINT_TYPE_MAP.get(complaint.getComplaintType()));
            vo.setComplaintReason(complaint.getComplaintReason());
            vo.setComplaintStatus(complaint.getComplaintStatus());
            vo.setComplaintStatusDesc(COMPLAINT_STATUS_MAP.get(complaint.getComplaintStatus()));
            vo.setHandlerId(complaint.getHandlerId());
            vo.setHandleRemark(complaint.getHandleRemark());
            
            if (complaint.getCreateTime() != null) {
                vo.setCreateTime(sdf.format(complaint.getCreateTime()));
            }
            if (complaint.getHandleTime() != null) {
                vo.setHandleTime(sdf.format(complaint.getHandleTime()));
            }

            // 获取订单信息
            TpOrder order = orderMapper.selectById(complaint.getOrderId());
            if (order != null) {
                vo.setOrderNo(order.getOrderNo());
                vo.setOrderAmount(order.getAmount());
                vo.setOrderStatus(order.getOrderStatus());
                vo.setOrderStatusDesc(ORDER_STATUS_MAP.get(order.getOrderStatus()));
                vo.setImageId(order.getImageId());

                // 获取图片信息
                if (order.getImageId() != null) {
                    TpImage image = imageMapper.selectById(order.getImageId());
                    if (image != null) {
                        vo.setImageTitle(image.getTitle());
                        vo.setImageThumbUrl(image.getThumbUrl());
                    }
                }
            }

            // 获取投诉人信息
            TpUser complainant = userService.getById(complaint.getComplainantId());
            if (complainant != null) {
                vo.setComplainantName(complainant.getUsername());
            }

            // 获取被投诉人信息
            TpUser respondent = userService.getById(complaint.getRespondentId());
            if (respondent != null) {
                vo.setRespondentName(respondent.getUsername());
            }

            // 获取处理人信息
            if (complaint.getHandlerId() != null) {
                TpUser handler = userService.getById(complaint.getHandlerId());
                if (handler != null) {
                    vo.setHandlerName(handler.getUsername());
                }
            }

            return vo;
        });
    }

    @Override
    public IPage<AdminComplaintVO> getAdminComplaintList(Integer complaintStatus, Integer complaintType, Integer orderId,
                                                          Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpOrderComplaint> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpOrderComplaint::getIsDeleted, 0);

        // 投诉状态筛选
        if (complaintStatus != null) {
            wrapper.eq(TpOrderComplaint::getComplaintStatus, complaintStatus);
        }

        // 投诉类型筛选
        if (complaintType != null) {
            wrapper.eq(TpOrderComplaint::getComplaintType, complaintType);
        }

        // 订单ID筛选
        if (orderId != null) {
            wrapper.eq(TpOrderComplaint::getOrderId, orderId);
        }

        wrapper.orderByDesc(TpOrderComplaint::getCreateTime);

        // 分页查询
        Page<TpOrderComplaint> page = new Page<>(pageNum, pageSize);
        IPage<TpOrderComplaint> complaintPage = this.page(page, wrapper);

        // 转换为AdminComplaintVO
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return complaintPage.convert(complaint -> {
            AdminComplaintVO vo = new AdminComplaintVO();
            vo.setComplaintId(complaint.getId());
            vo.setOrderId(complaint.getOrderId());
            vo.setComplainantId(complaint.getComplainantId());
            vo.setRespondentId(complaint.getRespondentId());
            vo.setComplaintType(complaint.getComplaintType());
            vo.setComplaintTypeDesc(COMPLAINT_TYPE_MAP.get(complaint.getComplaintType()));
            vo.setComplaintReason(complaint.getComplaintReason());
            vo.setComplaintStatus(complaint.getComplaintStatus());
            vo.setComplaintStatusDesc(COMPLAINT_STATUS_MAP.get(complaint.getComplaintStatus()));
            vo.setHandlerId(complaint.getHandlerId());
            vo.setHandleRemark(complaint.getHandleRemark());

            // 时间格式化
            if (complaint.getCreateTime() != null) {
                vo.setCreateTime(sdf.format(complaint.getCreateTime()));
            }
            if (complaint.getHandleTime() != null) {
                vo.setHandleTime(sdf.format(complaint.getHandleTime()));
            }

            // 获取订单信息
            TpOrder order = orderMapper.selectById(complaint.getOrderId());
            if (order != null) {
                vo.setOrderNo(order.getOrderNo());
                vo.setOrderAmount(order.getAmount());
                vo.setOrderStatus(order.getOrderStatus());
                vo.setOrderStatusDesc(ORDER_STATUS_MAP.get(order.getOrderStatus()));
                vo.setImageId(order.getImageId());

                // 获取图片信息
                if (order.getImageId() != null) {
                    TpImage image = imageMapper.selectById(order.getImageId());
                    if (image != null) {
                        vo.setImageTitle(image.getTitle());
                        vo.setImageThumbUrl(image.getThumbUrl());
                    }
                }
            }

            // 获取投诉人信息（买家）
            TpUser complainant = userService.getById(complaint.getComplainantId());
            if (complainant != null) {
                vo.setComplainantName(complainant.getUsername());
            }

            // 获取被投诉人信息（卖家）
            TpUser respondent = userService.getById(complaint.getRespondentId());
            if (respondent != null) {
                vo.setRespondentName(respondent.getUsername());
            }

            // 获取处理人信息
            if (complaint.getHandlerId() != null) {
                TpUser handler = userService.getById(complaint.getHandlerId());
                if (handler != null) {
                    vo.setHandlerName(handler.getUsername());
                }
            }

            return vo;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleComplaint(Integer handlerId, Long complaintId, Integer handleAction, String handleRemark) {
        // 1. 验证管理员权限
        TpUser admin = userService.getById(handlerId);
        if (admin == null || admin.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "管理员不存在");
        }
        if (admin.getRole() == null || admin.getRole() != 1) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限操作");
        }

        // 2. 验证投诉
        TpOrderComplaint complaint = this.getById(complaintId);
        if (complaint == null || complaint.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "投诉不存在");
        }

        // 3. 验证处理操作
        if (handleAction == null || (handleAction != 1 && handleAction != 2)) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "处理操作错误（1=处理通过，2=驳回投诉）");
        }

        // 4. 更新投诉状态
        if (handleAction == 1) {
            complaint.setComplaintStatus(1); // 已处理
        } else {
            complaint.setComplaintStatus(2); // 已驳回
        }
        complaint.setHandlerId(handlerId);
        complaint.setHandleRemark(handleRemark);
        complaint.setHandleTime(new Date());
        complaint.setUpdateTime(new Date());
        this.updateById(complaint);
    }
}





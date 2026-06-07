package cn.lingnan.photo.service;

import cn.lingnan.photo.entity.TpOrder;
import cn.lingnan.photo.vo.OrderCreateResponse;
import cn.lingnan.photo.vo.OrderDetailVO;
import cn.lingnan.photo.vo.OrderListItemVO;
import cn.lingnan.photo.vo.PayOrderResponse;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author 86183
* @description 针对表【tp_order(订单表)】的数据库操作Service
* @createDate 2026-01-12 09:06:01
*/
public interface TpOrderService extends IService<TpOrder> {

    /**
     * 创建订单（下单）
     */
    OrderCreateResponse createOrder(Integer buyerId, Integer imageId);

    /**
     * 获取订单详情
     */
    OrderDetailVO getOrderDetail(Integer userId, Integer orderId);

    /**
     * 支付订单
     */
    PayOrderResponse payOrder(Integer buyerId, Integer orderId, Integer payType);

    /**
     * 取消订单
     */
    void cancelOrder(Integer buyerId, Integer orderId);

    /**
     * 获取订单列表
     * orderType：0=待支付，1=我卖出的，2=我买到的，3=待评价
     */
    IPage<OrderListItemVO> getOrderList(Integer userId, Integer orderType, Integer pageNum, Integer pageSize);
}

package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.entity.TpOrder;
import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpImageMapper;
import cn.lingnan.photo.mapper.TpOrderMapper;
import cn.lingnan.photo.service.TpChatMsgService;
import cn.lingnan.photo.service.TpOrderService;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.config.RabbitMQConfig;
import lombok.extern.slf4j.Slf4j;
import cn.lingnan.photo.util.ResultCodeEnum;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import cn.lingnan.photo.vo.OrderCreateResponse;
import cn.lingnan.photo.vo.OrderDetailVO;
import cn.lingnan.photo.vo.OrderListItemVO;
import cn.lingnan.photo.vo.PayOrderResponse;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.UUID;

/**
* @author 86183
* @description 针对表【tp_order(订单表)】的数据库操作Service实现
* @createDate 2026-01-12 09:06:01
*/
@Slf4j
@Service
public class TpOrderServiceImpl extends ServiceImpl<TpOrderMapper, TpOrder>
    implements TpOrderService{

    @Autowired
    private TpImageMapper imageMapper;

    @Autowired
    private TpUserService userService;

    @Autowired
    private TpChatMsgService chatMsgService;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    private static final long EXPIRE_MILLIS = 24 * 60 * 60 * 1000L; // 24小时

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderCreateResponse createOrder(Integer buyerId, Integer imageId) {
        // 校验图片
        TpImage image = imageMapper.selectById(imageId);
        if (image == null || image.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "图片不存在");
        }
        if (image.getUserId().equals(buyerId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "不能购买自己的图片");
        }
        if (image.getPrice() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "图片价格异常");
        }

        // 检查是否已有待支付订单
        LambdaQueryWrapper<TpOrder> pendingWrapper = new LambdaQueryWrapper<>();
        pendingWrapper.eq(TpOrder::getBuyerId, buyerId);
        pendingWrapper.eq(TpOrder::getImageId, imageId);
        pendingWrapper.eq(TpOrder::getOrderStatus, 0);
        pendingWrapper.eq(TpOrder::getIsDeleted, 0);
        TpOrder existPending = this.getOne(pendingWrapper);
        if (existPending != null) {
            return buildCreateResponse(existPending);
        }

        // 免费图片直接生成已支付订单
        TpOrder order = new TpOrder();
        order.setOrderNo(generateOrderNo());
        order.setBuyerId(buyerId);
        order.setSellerId(image.getUserId());
        order.setImageId(imageId);
        order.setAmount(image.getPrice());
        order.setCreateTime(new Date());
        order.setUpdateTime(new Date());
        order.setIsDeleted(0);

        if (image.getPrice().compareTo(BigDecimal.ZERO) == 0) {
            order.setOrderStatus(1);
            order.setPayTime(new Date());
            order.setExpireTime(new Date(order.getCreateTime().getTime() + EXPIRE_MILLIS));
        } else {
            order.setOrderStatus(0);
            order.setExpireTime(new Date(order.getCreateTime().getTime() + EXPIRE_MILLIS));
        }

        this.save(order);

        // 收费订单发送延迟消息，24h 后自动取消
        if (image.getPrice().compareTo(BigDecimal.ZERO) > 0) {
            rabbitTemplate.convertAndSend(
                    "order.delay.exchange",
                    RabbitMQConfig.ORDER_DELAY_KEY,
                    order.getId());
        }

        return buildCreateResponse(order);
    }

    @Override
    public OrderDetailVO getOrderDetail(Integer userId, Integer orderId) {
        TpOrder order = this.getById(orderId);
        if (order == null || order.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "订单不存在");
        }
        // 权限：买家或卖家
        if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限查看此订单");
        }
        return buildDetailVO(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PayOrderResponse payOrder(Integer buyerId, Integer orderId, Integer payType) {
        TpOrder order = this.getById(orderId);
        if (order == null || order.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "订单不存在");
        }
        if (!order.getBuyerId().equals(buyerId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限支付此订单");
        }
        if (order.getOrderStatus() != 0) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "订单状态已变更，无法支付");
        }
        // 支付方式校验
        if (payType == null || payType != 1) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "支付方式错误（1=支付宝）");
        }

        // 模拟支付成功
        order.setOrderStatus(1);
        order.setPayTime(new Date());
        order.setUpdateTime(new Date());
        this.updateById(order);

        // 增加图片销量
        TpImage image = imageMapper.selectById(order.getImageId());
        if (image != null) {
            TpImage update = new TpImage();
            update.setId(image.getId());
            update.setSellCount((image.getSellCount() != null ? image.getSellCount() : 0) + 1);
            update.setUpdateTime(new Date());
            imageMapper.updateById(update);
        }

        // 支付成功后自动发送订单卡片消息给卖家
        try {
            chatMsgService.sendOrderCard(buyerId, order.getSellerId(), orderId);
        } catch (Exception e) {
            // 发送消息失败不影响支付流程，只记录日志
            log.error("支付成功后发送订单卡片消息失败", e);
        }

        PayOrderResponse response = new PayOrderResponse();
        response.setPayUrl("https://pay.mock.com/alipay?orderNo=" + order.getOrderNo());
        response.setOrderStatus(order.getOrderStatus());
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Integer buyerId, Integer orderId) {
        TpOrder order = this.getById(orderId);
        if (order == null || order.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "订单不存在");
        }
        if (!order.getBuyerId().equals(buyerId)) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN, "无权限取消此订单");
        }
        if (order.getOrderStatus() != 0) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "仅待支付订单可取消");
        }
        order.setOrderStatus(2); // 取消
        order.setUpdateTime(new Date());
        this.updateById(order);
    }

    @Override
    public IPage<OrderListItemVO> getOrderList(Integer userId, Integer orderType, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TpOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpOrder::getIsDeleted, 0);

        // orderType：0=待支付，1=我卖出的，2=我买到的，3=待评价（此处同买到已支付）
        if (orderType == 0) {
            wrapper.eq(TpOrder::getBuyerId, userId);
            wrapper.eq(TpOrder::getOrderStatus, 0);
        } else if (orderType == 1) {
            wrapper.eq(TpOrder::getSellerId, userId);
        } else if (orderType == 2 || orderType == 3) {
            wrapper.eq(TpOrder::getBuyerId, userId);
            wrapper.eq(TpOrder::getOrderStatus, 1);
        } else {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "订单类型错误");
        }

        wrapper.orderByDesc(TpOrder::getCreateTime);
        Page<TpOrder> page = new Page<>(pageNum, pageSize);
        IPage<TpOrder> orderPage = this.page(page, wrapper);

        return orderPage.convert(order -> buildListItem(order, userId, orderType));
    }

    // ---------- helper ----------

    private OrderCreateResponse buildCreateResponse(TpOrder order) {
        OrderCreateResponse resp = new OrderCreateResponse();
        resp.setOrderId(order.getId());
        resp.setOrderNo(order.getOrderNo());
        resp.setAmount(order.getAmount());
        resp.setExpireTime(format(order.getExpireTime()));
        resp.setCountdown(calcCountdown(order.getExpireTime()));
        return resp;
    }

    private OrderDetailVO buildDetailVO(TpOrder order) {
        OrderDetailVO vo = new OrderDetailVO();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setAmount(order.getAmount());
        vo.setOrderStatus(order.getOrderStatus());
        vo.setCreateTime(format(order.getCreateTime()));
        vo.setExpireTime(format(order.getExpireTime()));
        vo.setCountdown(calcCountdown(order.getExpireTime()));
        vo.setPayTime(format(order.getPayTime()));

        // buyer
        TpUser buyer = userService.getById(order.getBuyerId());
        if (buyer != null) {
            OrderDetailVO.UserSimple u = new OrderDetailVO.UserSimple();
            u.setUserId(buyer.getId());
            u.setUsername(buyer.getUsername());
            u.setAvatar(buyer.getAvatar());
            vo.setBuyer(u);
        }
        // seller
        TpUser seller = userService.getById(order.getSellerId());
        if (seller != null) {
            OrderDetailVO.UserSimple u = new OrderDetailVO.UserSimple();
            u.setUserId(seller.getId());
            u.setUsername(seller.getUsername());
            u.setAvatar(seller.getAvatar());
            vo.setSeller(u);
        }
        // image
        TpImage image = imageMapper.selectById(order.getImageId());
        if (image != null) {
            OrderDetailVO.ImageSimple img = new OrderDetailVO.ImageSimple();
            img.setImageId(image.getId());
            img.setThumbUrl(image.getThumbUrl());
            img.setTitle(image.getTitle());
            img.setTags(image.getTags());
            vo.setImage(img);
        }
        return vo;
    }

    private OrderListItemVO buildListItem(TpOrder order, Integer userId, Integer orderType) {
        OrderListItemVO vo = new OrderListItemVO();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setAmount(order.getAmount());
        vo.setOrderStatus(order.getOrderStatus());
        vo.setCreateTime(format(order.getCreateTime()));
        vo.setExpireTime(format(order.getExpireTime()));
        vo.setCountdown(calcCountdown(order.getExpireTime()));

        TpImage image = imageMapper.selectById(order.getImageId());
        if (image != null) {
            OrderListItemVO.ImageSimple img = new OrderListItemVO.ImageSimple();
            img.setImageId(image.getId());
            img.setThumbUrl(image.getThumbUrl());
            vo.setImage(img);
        }

        // 对方用户信息
        Integer otherUserId = (orderType != null && orderType == 1) ? order.getBuyerId() : order.getSellerId();
        TpUser other = userService.getById(otherUserId);
        if (other != null) {
            OrderListItemVO.UserSimple ou = new OrderListItemVO.UserSimple();
            ou.setUserId(other.getId());
            ou.setUsername(other.getUsername());
            ou.setAvatar(other.getAvatar());
            vo.setOtherUser(ou);
        }
        return vo;
    }

    private String generateOrderNo() {
        return DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneId.systemDefault()).format(Instant.now())
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private String format(Date date) {
        if (date == null) return null;
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
    }

    private Long calcCountdown(Date expireTime) {
        if (expireTime == null) return null;
        long diff = expireTime.getTime() - System.currentTimeMillis();
        return diff > 0 ? diff / 1000 : 0;
    }
}





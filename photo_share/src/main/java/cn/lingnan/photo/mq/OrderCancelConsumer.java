package cn.lingnan.photo.mq;

import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.entity.TpOrder;
import cn.lingnan.photo.mapper.TpImageMapper;
import cn.lingnan.photo.mapper.TpOrderMapper;
import cn.lingnan.photo.service.TpChatMsgService;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Date;

/**
 * 订单超时取消消费者
 */
@Slf4j
@Component
public class OrderCancelConsumer {

    private final TpOrderMapper orderMapper;
    private final TpImageMapper imageMapper;
    private final TpChatMsgService chatMsgService;

    public OrderCancelConsumer(TpOrderMapper orderMapper, TpImageMapper imageMapper,
                               TpChatMsgService chatMsgService) {
        this.orderMapper = orderMapper;
        this.imageMapper = imageMapper;
        this.chatMsgService = chatMsgService;
    }

    @RabbitListener(queues = "order.cancel.queue")
    @Transactional(rollbackFor = Exception.class)
    public void handleOrderCancel(Integer orderId, Channel channel,
                                   @Header(AmqpHeaders.DELIVERY_TAG) long tag) {
        try {
            TpOrder order = orderMapper.selectById(orderId);
            if (order == null || order.getIsDeleted() == 1) {
                channel.basicAck(tag, false);
                return;
            }

            // 仅取消仍为待支付的订单
            if (order.getOrderStatus() != 0) {
                log.info("订单已处理，跳过取消: orderId={}, status={}", orderId, order.getOrderStatus());
                channel.basicAck(tag, false);
                return;
            }

            order.setOrderStatus(2);
            order.setUpdateTime(new Date());
            orderMapper.updateById(order);

            log.info("订单超时自动取消: orderId={}, orderNo={}", orderId, order.getOrderNo());

            // 通知买家订单已取消
            try {
                chatMsgService.sendOrderCard(0, order.getBuyerId(), orderId);
            } catch (Exception e) {
                log.warn("发送取消通知失败: orderId={}", orderId);
            }

            channel.basicAck(tag, false);
        } catch (Exception e) {
            log.error("处理订单取消失败: orderId={}", orderId, e);
            try {
                channel.basicNack(tag, false, true);
            } catch (IOException ex) {
                log.error("Nack失败", ex);
            }
        }
    }
}

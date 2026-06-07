package cn.lingnan.photo.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置：订单延迟队列 + 死信队列实现超时自动取消
 */
@Configuration
public class RabbitMQConfig {

    public static final String ORDER_DELAY_QUEUE = "order.delay.queue";
    public static final String ORDER_CANCEL_QUEUE = "order.cancel.queue";
    public static final String ORDER_DLX = "order.dlx";
    public static final String ORDER_DELAY_KEY = "order.delay";
    public static final String ORDER_CANCEL_KEY = "order.cancel";

    /** 延迟队列：消息 TTL 24 小时后转入死信 */
    @Bean
    public Queue orderDelayQueue() {
        return QueueBuilder.durable(ORDER_DELAY_QUEUE)
                .ttl(24 * 60 * 60 * 1000)
                .deadLetterExchange(ORDER_DLX)
                .deadLetterRoutingKey(ORDER_CANCEL_KEY)
                .build();
    }

    /** 死信队列：实际执行取消订单 */
    @Bean
    public Queue orderCancelQueue() {
        return new Queue(ORDER_CANCEL_QUEUE, true);
    }

    @Bean
    public DirectExchange orderDelayExchange() {
        return new DirectExchange("order.delay.exchange");
    }

    @Bean
    public DirectExchange orderDlx() {
        return new DirectExchange(ORDER_DLX);
    }

    @Bean
    public Binding delayBinding() {
        return BindingBuilder.bind(orderDelayQueue())
                .to(orderDelayExchange()).with(ORDER_DELAY_KEY);
    }

    @Bean
    public Binding cancelBinding() {
        return BindingBuilder.bind(orderCancelQueue())
                .to(orderDlx()).with(ORDER_CANCEL_KEY);
    }
}

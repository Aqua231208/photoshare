package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.entity.TpOrder;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpImageMapper;
import cn.lingnan.photo.mapper.TpOrderMapper;
import cn.lingnan.photo.service.TpChatMsgService;
import cn.lingnan.photo.service.TpUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("订单服务测试")
class TpOrderServiceImplTest {

    @Mock
    private TpOrderMapper orderMapper;
    @Mock
    private TpImageMapper imageMapper;
    @Mock
    private TpUserService userService;
    @Mock
    private TpChatMsgService chatMsgService;

    @InjectMocks
    private TpOrderServiceImpl orderService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(orderService, "baseMapper", orderMapper);
    }

    @Nested
    @DisplayName("创建订单")
    class CreateOrderTests {

        @Test
        @DisplayName("不能购买自己的图片")
        void shouldRejectBuyOwnImage() {
            TpImage image = new TpImage();
            image.setId(1);
            image.setUserId(1);
            image.setIsDeleted(0);
            image.setPrice(BigDecimal.valueOf(10));

            when(imageMapper.selectById(1)).thenReturn(image);

            BusinessException ex = assertThrows(BusinessException.class, () ->
                    orderService.createOrder(1, 1));
            assertTrue(ex.getMessage().contains("自己"));
        }

        @Test
        @DisplayName("免费图片自动完成支付")
        void shouldAutoCompleteFreeOrder() {
            TpImage image = new TpImage();
            image.setId(1);
            image.setUserId(2);
            image.setIsDeleted(0);
            image.setPrice(BigDecimal.ZERO);

            when(imageMapper.selectById(1)).thenReturn(image);
            when(orderMapper.selectCount(any())).thenReturn(0L);
            when(orderMapper.insert(any(TpOrder.class))).thenReturn(1);

            var resp = orderService.createOrder(1, 1);

            assertNotNull(resp);
            assertNotNull(resp.getOrderNo());
        }
    }

    @Nested
    @DisplayName("支付订单")
    class PayOrderTests {

        @Test
        @DisplayName("非买家不能支付订单")
        void shouldRejectNonBuyerPayment() {
            TpOrder order = new TpOrder();
            order.setId(1);
            order.setBuyerId(2);
            order.setOrderStatus(0);
            order.setIsDeleted(0);

            when(orderMapper.selectById(1)).thenReturn(order);

            BusinessException ex = assertThrows(BusinessException.class, () ->
                    orderService.payOrder(1, 1, 1));
            assertTrue(ex.getMessage().contains("无权限"));
        }
    }

    @Nested
    @DisplayName("取消订单")
    class CancelOrderTests {

        @Test
        @DisplayName("只能取消待支付订单")
        void shouldRejectCancelPaidOrder() {
            TpOrder order = new TpOrder();
            order.setId(1);
            order.setBuyerId(1);
            order.setOrderStatus(1);
            order.setIsDeleted(0);

            when(orderMapper.selectById(1)).thenReturn(order);

            BusinessException ex = assertThrows(BusinessException.class, () ->
                    orderService.cancelOrder(1, 1));
            assertTrue(ex.getMessage().contains("待支付"));
        }
    }
}

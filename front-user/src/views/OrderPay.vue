<template>
  <div class="order-pay-page">
    <van-nav-bar title="支付订单" left-arrow @click-left="$router.back()" />

    <div v-if="order" class="pay-content">
      <!-- 订单信息 -->
      <div class="order-info">
        <div class="amount">¥{{ order.amount.toFixed(2) }}</div>
        <div class="order-no">订单号：{{ order.orderNo }}</div>
        <div v-if="countdownText" class="pay-countdown">
          <van-icon name="clock-o" />
          {{ countdownUrgent ? '即将超时：' : '支付剩余：' }}
          <span :class="countdownUrgent ? 'urgent' : ''">{{ countdownText }}</span>
        </div>
      </div>

      <!-- 支付方式 -->
      <van-cell-group inset>
        <van-cell title="支付方式">
          <template #value>
            <van-icon name="alipay" size="20" color="#1677ff" />
            <span style="margin-left: 0.5rem">支付宝</span>
          </template>
        </van-cell>
      </van-cell-group>

      <!-- 商品信息 -->
      <div class="product-info">
        <van-image :src="order.image.thumbUrl" fit="cover" class="product-thumb" />
        <div class="product-details">
          <div class="product-title">{{ order.image.title }}</div>
          <div class="product-price">¥{{ order.amount.toFixed(2) }}</div>
        </div>
      </div>

      <!-- 支付按钮 -->
      <div class="pay-button">
        <van-button type="primary" block round size="large" @click="handlePay" :loading="paying">
          确认支付
        </van-button>
      </div>
    </div>

    <van-loading v-else class="loading" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getOrderDetail, payOrder } from '@/api/order'
import { sendImageCard } from '@/api/chat'
import type { Order } from '@/types/order'
import { showSuccessToast, showFailToast, showLoadingToast, closeToast } from 'vant'

const route = useRoute()
const router = useRouter()

const orderId = Number(route.params.id)
const order = ref<Order | null>(null)
const paying = ref(false)
const countdown = ref(0)
let countdownTimer: number | null = null

const countdownUrgent = computed(() => countdown.value > 0 && countdown.value < 3600)
const countdownText = computed(() => {
  if (countdown.value <= 0) return ''
  const h = Math.floor(countdown.value / 3600)
  const m = Math.floor((countdown.value % 3600) / 60)
  const s = countdown.value % 60
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
})

const startCountdown = (seconds: number) => {
  countdown.value = seconds
  if (seconds <= 0) return
  countdownTimer = window.setInterval(() => {
    countdown.value--
    if (countdown.value <= 0 && countdownTimer) {
      clearInterval(countdownTimer)
      countdownTimer = null
      showFailToast('订单已超时取消')
      router.replace(`/order/${orderId}`)
    }
  }, 1000)
}

const loadOrderDetail = async () => {
  try {
    const res = await getOrderDetail(orderId)
    order.value = res
    if (res.orderStatus !== 0) {
      showFailToast('订单状态已变更')
      router.replace(`/order/${orderId}`)
      return
    }
    if (res.countdown && res.countdown > 0) {
      startCountdown(res.countdown)
    }
  } catch (error) {
    showFailToast('加载订单详情失败')
  }
}

const handlePay = async () => {
  paying.value = true
  showLoadingToast('支付中...')

  try {
    // 模拟支付流程
    await new Promise(resolve => setTimeout(resolve, 2000))
    
    // 调用支付接口
    const res = await payOrder({
      orderId,
      payType: 1 // 支付宝
    })

    // 支付成功后，发送订单信息卡片给卖家
    if (order.value?.seller?.userId) {
      try {
        await sendImageCard(order.value.seller.userId, order.value.image.imageId)
      } catch (error) {
        console.error('发送消息失败', error)
      }
    }

    showSuccessToast('支付成功')
    closeToast()
    
    // 跳转到订单详情
    router.replace(`/order/${orderId}`)
  } catch (error) {
    showFailToast('支付失败')
    closeToast()
  } finally {
    paying.value = false
  }
}

onMounted(() => {
  loadOrderDetail()
})

onUnmounted(() => {
  if (countdownTimer) clearInterval(countdownTimer)
})
</script>

<style scoped>
.order-pay-page {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.pay-content {
  padding-bottom: 100px;
}

.order-info {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 2rem;
  text-align: center;
  color: #fff;
}

.amount {
  font-size: 2.5rem;
  font-weight: 500;
  margin-bottom: 0.5rem;
}

.order-no {
  font-size: 0.875rem;
  opacity: 0.9;
}

.pay-countdown {
  margin-top: 0.75rem;
  font-size: 0.875rem;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.25rem;
}
.pay-countdown .urgent {
  color: #ff0;
  font-weight: bold;
  animation: blink 1s infinite;
}
@keyframes blink {
  50% { opacity: 0.5; }
}

.product-info {
  display: flex;
  gap: 1rem;
  padding: 1rem;
  background-color: #fff;
  margin-top: 0.5rem;
}

.product-thumb {
  width: 100px;
  height: 100px;
  border-radius: 0.5rem;
  flex-shrink: 0;
}

.product-details {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.product-title {
  font-size: 0.875rem;
  color: #333;
}

.product-price {
  font-size: 1.125rem;
  font-weight: 500;
  color: #ff6b35;
}

.pay-button {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 1rem;
  background-color: #fff;
  border-top: 1px solid #eee;
}

.loading {
  display: flex;
  justify-content: center;
  padding: 4rem 0;
}
</style>


<template>
  <div class="order-detail-page">
    <van-nav-bar title="订单详情" left-arrow @click-left="$router.back()" />

    <div v-if="order" class="detail-content">
      <!-- 订单信息 -->
      <van-cell-group inset>
        <van-cell title="订单编号" :value="order.orderNo" />
        <van-cell title="订单状态">
          <template #value>
            <van-tag :type="getStatusType(order.orderStatus)">
              {{ getStatusText(order.orderStatus) }}
            </van-tag>
          </template>
        </van-cell>
        <van-cell title="订单金额" :value="`¥${order.amount.toFixed(2)}`" />
        <van-cell title="下单时间" :value="formatTime(order.createTime)" />
        <van-cell
          v-if="order.expireTime"
          title="失效时间"
          :value="formatTime(order.expireTime)"
        />
        <van-cell
          v-if="order.payTime"
          title="支付时间"
          :value="formatTime(order.payTime)"
        />
        <!-- 待支付订单：实时倒计时 -->
        <van-cell
          v-if="order.orderStatus === 0 && countdown > 0"
          title="支付倒计时"
        >
          <template #value>
            <span :class="countdownUrgent ? 'countdown-urgent' : 'countdown-normal'">
              {{ countdownText }}
            </span>
          </template>
        </van-cell>
      </van-cell-group>

      <!-- 图片信息 -->
      <div class="image-section">
        <div class="section-title">商品信息</div>
        <div class="image-card">
          <AppImage :src="order.image.thumbUrl" fit="cover" class="thumb" />
          <div class="image-info">
            <div class="image-title">{{ order.image.title || `图片 ${order.image.imageId}` }}</div>
            <div class="image-tags" v-if="order.image.tags">
              <van-tag
                v-for="tag in splitTags(order.image.tags)"
                :key="tag"
                size="small"
                type="primary"
              >
                {{ tag }}
              </van-tag>
            </div>
          </div>
        </div>
      </div>

      <!-- 用户信息 -->
      <div class="user-section">
        <div class="section-title">交易信息</div>
        <div class="user-card">
          <div class="user-item">
            <div class="user-label">卖家</div>
            <div class="user-info">
              <AppImage
                :src="order.seller?.avatar"
                round
                width="32"
                height="32"
                :is-avatar="true"
                class="avatar"
              />
              <span>{{ order.seller?.username }}</span>
            </div>
          </div>
          <div class="user-item">
            <div class="user-label">买家</div>
            <div class="user-info">
              <AppImage
                :src="order.buyer?.avatar"
                round
                width="32"
                height="32"
                :is-avatar="true"
                class="avatar"
              />
              <span>{{ order.buyer?.username }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 操作按钮 -->
      <div class="action-buttons" v-if="order.orderStatus === 0">
        <van-button type="danger" block @click="handleCancel">取消订单</van-button>
        <van-button type="primary" block @click="handlePay">立即支付</van-button>
      </div>

      <!-- 已支付订单操作按钮（仅买家显示） -->
      <div class="action-buttons" v-if="order.orderStatus === 1 && !isSeller">
        <van-button block @click="showComplaintPopup = true">订单投诉</van-button>
        <van-button type="primary" block @click="handleDownload">下载图片</van-button>
      </div>
    </div>

    <van-loading v-else class="loading" />

    <!-- 投诉弹窗 -->
    <van-popup v-model:show="showComplaintPopup" position="bottom" :style="{ height: '60%' }">
      <div class="complaint-popup">
        <div class="popup-header">
          <span class="popup-title">订单投诉</span>
          <van-icon name="cross" @click="showComplaintPopup = false" />
        </div>
        <van-form @submit="handleComplaint">
          <van-cell-group inset>
            <van-field
              :model-value="getComplaintTypeText(complaintForm.complaintType)"
              label="投诉类型"
              readonly
              is-link
              placeholder="请选择投诉类型"
              @click="showTypePicker = true"
              :rules="[{ required: true, message: '请选择投诉类型' }]"
            />
            <van-field
              v-model="complaintForm.complaintReason"
              label="投诉原因"
              type="textarea"
              rows="4"
              placeholder="请详细描述投诉原因（可选，最多500字）"
              maxlength="500"
              show-word-limit
            />
          </van-cell-group>
          <div class="popup-buttons">
            <van-button block type="primary" native-type="submit" :loading="complaintLoading">
              提交投诉
            </van-button>
          </div>
        </van-form>
      </div>
    </van-popup>

    <!-- 投诉类型选择器 -->
    <van-popup v-model:show="showTypePicker" position="bottom">
      <van-picker
        :columns="complaintTypeOptions"
        @confirm="onConfirmComplaintType"
        @cancel="showTypePicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, reactive, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getOrderDetail, cancelOrder } from '@/api/order'
import { submitComplaint } from '@/api/complaint'
import { downloadImage } from '@/api/image'
import type { Order } from '@/types/order'
import { showSuccessToast, showFailToast, showDialog, showLoadingToast, closeToast } from 'vant'
import dayjs from 'dayjs'
import AppImage from '@/components/AppImage.vue'
import { useUserStore } from '@/stores/user'
import { splitTags } from '@/utils/image'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const orderId = Number(route.params.id)
const order = ref<Order | null>(null)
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
  stopCountdown()
  countdown.value = seconds
  if (seconds <= 0) return
  countdownTimer = window.setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) {
      stopCountdown()
      loadOrderDetail()
    }
  }, 1000)
}

const stopCountdown = () => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
  }
}

// 判断是否是卖家（我卖出的订单）
const isSeller = computed(() => {
  if (!order.value || !userStore.userInfo) return false
  return order.value.seller?.userId === userStore.userInfo.userId
})
const showComplaintPopup = ref(false)
const showTypePicker = ref(false)
const complaintLoading = ref(false)

const complaintForm = reactive({
  complaintType: 0,
  complaintReason: ''
})

const complaintTypeOptions = [
  { text: '商品不符', value: 1 },
  { text: '质量问题', value: 2 },
  { text: '未发货', value: 3 },
  { text: '其他', value: 4 }
]

const getComplaintTypeText = (type: number) => {
  const option = complaintTypeOptions.find(opt => opt.value === type)
  return option ? option.text : ''
}

const onConfirmComplaintType = ({ selectedOptions }: any) => {
  complaintForm.complaintType = selectedOptions[0].value
  showTypePicker.value = false
}

const loadOrderDetail = async () => {
  try {
    const res = await getOrderDetail(orderId)
    order.value = res
    if (res.orderStatus === 0 && res.countdown && res.countdown > 0) {
      startCountdown(res.countdown)
    }
  } catch (error) {
    showFailToast('加载订单详情失败')
  }
}

const getStatusText = (status: number) => {
  const map: Record<number, string> = {
    0: '待支付',
    1: '已支付',
    2: '已取消',
    3: '已完成'
  }
  return map[status] || '未知'
}

const getStatusType = (status: number) => {
  const map: Record<number, string> = {
    0: 'warning',
    1: 'success',
    2: 'default',
    3: 'success'
  }
  return map[status] || 'default'
}

const formatTime = (time: string) => {
  if (!time) return ''
  return dayjs(time).format('YYYY-MM-DD HH:mm:ss')
}

const handlePay = () => {
  router.push(`/order/pay/${orderId}`)
}

const handleCancel = () => {
  showDialog({
    title: '取消订单',
    message: '确定要取消这个订单吗？',
    showCancelButton: true,
    cancelButtonText: '取消',
    confirmButtonText: '确定',
    confirmButtonColor: '#ee0a24'
  }).then(async () => {
    try {
      await cancelOrder(orderId)
      showSuccessToast('取消成功')
      loadOrderDetail()
    } catch (error) {
      showFailToast('取消失败')
    }
  })
}

const handleDownload = async () => {
  if (!order.value) return

  showLoadingToast('下载中...')
  try {
    const imageId = order.value.image.imageId
    const blob = await downloadImage(imageId)
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `image-${imageId}.jpg`
    link.click()
    window.URL.revokeObjectURL(url)
    showSuccessToast('下载成功')
  } catch (error) {
    showFailToast('下载失败')
  } finally {
    closeToast()
  }
}

const handleComplaint = async () => {
  if (!complaintForm.complaintType) {
    showFailToast('请选择投诉类型')
    return
  }

  complaintLoading.value = true
  try {
    await submitComplaint({
      orderId,
      complaintType: complaintForm.complaintType,
      complaintReason: complaintForm.complaintReason || undefined
    })
    showSuccessToast('投诉提交成功')
    showComplaintPopup.value = false
    // 重置表单
    complaintForm.complaintType = 0
    complaintForm.complaintReason = ''
  } catch (error) {
    showFailToast('投诉提交失败')
  } finally {
    complaintLoading.value = false
  }
}

onMounted(() => {
  loadOrderDetail()
})

onUnmounted(() => {
  stopCountdown()
})
</script>

<style scoped>
.order-detail-page {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.detail-content {
  padding-bottom: 80px;
}

.image-section,
.user-section {
  margin-top: 0.5rem;
  background-color: #fff;
  padding: 1rem;
}

.section-title {
  font-size: 1rem;
  font-weight: 500;
  margin-bottom: 1rem;
}

.image-card {
  display: flex;
  gap: 1rem;
}

.thumb {
  width: 100px;
  height: 100px;
  border-radius: 0.5rem;
  flex-shrink: 0;
}

.image-info {
  flex: 1;
}

.image-title {
  font-size: 0.875rem;
  font-weight: 500;
  margin-bottom: 0.5rem;
}

.image-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.25rem;
}

.user-card {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.user-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.user-label {
  font-size: 0.875rem;
  color: #666;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.action-buttons {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 1rem;
  background-color: #fff;
  border-top: 1px solid #eee;
  display: flex;
  gap: 0.5rem;
}

.action-buttons .van-button {
  flex: 1;
}

.loading {
  display: flex;
  justify-content: center;
  padding: 4rem 0;
}

.complaint-popup {
  padding: 1rem;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.popup-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.5rem 0 1rem;
  border-bottom: 1px solid #eee;
  margin-bottom: 1rem;
}

.popup-title {
  font-size: 1.125rem;
  font-weight: 500;
}

.popup-buttons {
  padding: 1rem;
}

.popup-buttons .van-button {
  margin-top: 1rem;
}

.countdown-normal {
  color: #1989fa;
  font-weight: 500;
}
.countdown-urgent {
  color: #ee0a24;
  font-weight: 600;
  animation: blink 1s infinite;
}
@keyframes blink {
  50% { opacity: 0.5; }
}
</style>


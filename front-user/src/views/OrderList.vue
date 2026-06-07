<template>
  <div class="order-list-page">
    <van-nav-bar :title="title" left-arrow @click-left="$router.back()" />

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多了"
        @load="onLoad"
      >
        <div v-if="orders.length === 0" class="empty">
          <van-empty description="暂无订单" />
        </div>
        <!-- 待支付订单特殊布局 -->
        <template v-if="orderType === 0">
          <div
            v-for="order in orders"
            :key="order.orderId"
            class="order-card pending-payment"
            @click="goToDetail(order.orderId)"
          >
            <!-- 顶部：卖家信息和倒计时 -->
            <div class="card-header">
              <div class="seller-info" v-if="order.otherUser">
                <AppImage
                  :src="order.otherUser.avatar"
                  round
                  width="24"
                  height="24"
                  :is-avatar="true"
                  class="seller-avatar"
                />
                <span class="seller-name">{{ order.otherUser.username }}</span>
              </div>
              <div v-if="getRemainingSeconds(order, currentTime) > 0" class="countdown-header">
                <van-icon name="clock-o" size="16" color="#ff6b35" />
                <span class="countdown-text">倒计时 {{ formatCountdownMMSS(getRemainingSeconds(order, currentTime)) }}</span>
              </div>
            </div>

            <!-- 中间：图片和详情 -->
            <div class="card-content">
              <AppImage :src="order.image.thumbUrl" fit="cover" class="order-thumb-large" />
              <div class="order-details">
                <div class="order-title-large">{{ order.image.title || `订单 ${order.orderNo}` }}</div>
                <div class="price-large" :class="{ 'price-free': order.amount === 0 }">
                  ¥{{ order.amount.toFixed(2) }}
                </div>
                <div class="order-time">下单时间:{{ formatTime(order.createTime) }}</div>
                <div class="license-info">全高清商业授权</div>
              </div>
            </div>

            <!-- 底部：操作按钮 -->
            <div class="card-actions">
              <van-button
                class="cancel-btn"
                @click.stop="handleCancel(order.orderId)"
              >
                取消订单
              </van-button>
              <van-button
                type="primary"
                class="pay-btn"
                @click.stop="handlePay(order.orderId)"
              >
                立即支付
              </van-button>
            </div>
          </div>
        </template>

        <!-- 我卖出的订单特殊布局 -->
        <template v-else-if="orderType === 1">
          <div
            v-for="order in orders"
            :key="order.orderId"
            class="order-card my-sold"
            @click="goToDetail(order.orderId)"
          >
            <!-- 顶部：买家信息 -->
            <div class="card-header">
              <div class="buyer-info" v-if="order.otherUser">
                <AppImage
                  :src="order.otherUser.avatar"
                  round
                  width="24"
                  height="24"
                  :is-avatar="true"
                  class="buyer-avatar"
                />
                <span class="buyer-name">{{ order.otherUser.username }}</span>
              </div>
            </div>

            <!-- 中间：图片和详情 -->
            <div class="card-content">
              <AppImage :src="order.image.thumbUrl" fit="cover" class="order-thumb-large" />
              <div class="order-details">
                <div class="order-title-large">订单 {{ order.orderNo }}</div>
                <div class="price-large" :class="{ 'price-free': order.amount === 0 }">
                  ¥{{ order.amount.toFixed(2) }}
                </div>
                <div class="order-time">下单时间:{{ formatTime(order.createTime) }}</div>
                <div class="order-time" v-if="order.payTime">支付时间:{{ formatTime(order.payTime) }}</div>
                <div class="license-info">全高清商业授权</div>
              </div>
            </div>
          </div>
        </template>

        <!-- 我买到的订单特殊布局 -->
        <template v-else-if="orderType === 2">
          <div
            v-for="order in orders"
            :key="order.orderId"
            class="order-card my-purchased"
            @click="goToDetail(order.orderId)"
          >
            <!-- 顶部：卖家信息 -->
            <div class="card-header">
              <div class="seller-info" v-if="order.otherUser">
                <AppImage
                  :src="order.otherUser.avatar"
                  round
                  width="24"
                  height="24"
                  :is-avatar="true"
                  class="seller-avatar"
                />
                <span class="seller-name">{{ order.otherUser.username }}</span>
              </div>
            </div>

            <!-- 中间：图片和详情 -->
            <div class="card-content">
              <AppImage :src="order.image.thumbUrl" fit="cover" class="order-thumb-large" />
              <div class="order-details">
                <div class="order-title-large">订单 {{ order.orderNo }}</div>
                <div class="price-large" :class="{ 'price-free': order.amount === 0 }">
                  ¥{{ order.amount.toFixed(2) }}
                </div>
                <div class="order-time">下单时间:{{ formatTime(order.createTime) }}</div>
                <div class="order-time" v-if="order.payTime">支付时间:{{ formatTime(order.payTime) }}</div>
                <div class="license-info">全高清商业授权</div>
              </div>
            </div>

            <!-- 底部：操作按钮 -->
            <div class="card-actions">
              <van-button
                class="complaint-btn"
                @click.stop="handleComplaintClick(order.orderId)"
              >
                订单投诉
              </van-button>
              <van-button
                type="primary"
                class="download-btn"
                @click.stop="handleDownloadClick(order)"
              >
                下载图片
              </van-button>
            </div>
          </div>
        </template>

        <!-- 其他订单类型保持原布局 -->
        <template v-else>
          <div
            v-for="order in orders"
            :key="order.orderId"
            class="order-card"
            @click="goToDetail(order.orderId)"
          >
            <AppImage :src="order.image.thumbUrl" fit="cover" class="order-thumb" />
            <div class="order-info">
              <div class="order-header">
                <div class="order-title">{{ order.image.title || `订单 ${order.orderNo}` }}</div>
                <van-tag :type="getStatusType(order.orderStatus)" size="small">
                  {{ getStatusText(order.orderStatus) }}
                </van-tag>
              </div>
              <div class="order-meta">
                <div class="user-info" v-if="order.otherUser">
                  <AppImage
                    :src="order.otherUser.avatar"
                    round
                    width="20"
                    height="20"
                    :is-avatar="true"
                    class="avatar"
                  />
                  <span>{{ order.otherUser.username }}</span>
                </div>
                <div class="price">¥{{ order.amount.toFixed(2) }}</div>
              </div>
              <div class="order-footer">
                <span class="time">{{ formatTime(order.createTime) }}</span>
                <span v-if="order.countdown && order.countdown > 0" class="countdown">
                  剩余 {{ formatCountdown(order.countdown) }}
                </span>
              </div>
            </div>
          </div>
        </template>
      </van-list>
    </van-pull-refresh>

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
import { ref, computed, onMounted, onUnmounted, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getOrderList, cancelOrder } from '@/api/order'
import { submitComplaint } from '@/api/complaint'
import { downloadImage } from '@/api/image'
import type { Order } from '@/types/order'
import { showFailToast, showSuccessToast, showDialog, showLoadingToast, closeToast } from 'vant'
import dayjs from 'dayjs'
import AppImage from '@/components/AppImage.vue'

const route = useRoute()
const router = useRouter()

const orderType = Number(route.params.type)
const orders = ref<Order[]>([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
const pageNum = ref(1)
const pageSize = 20
const currentTime = ref(Date.now())
let countdownTimer: number | null = null

// 投诉相关状态
const showComplaintPopup = ref(false)
const showTypePicker = ref(false)
const complaintLoading = ref(false)
const currentComplaintOrderId = ref<number | null>(null)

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

const title = computed(() => {
  const titles: Record<number, string> = {
    0: '待支付',
    1: '我卖出的',
    2: '我买到的',
    3: '待评价'
  }
  return titles[orderType] || '订单列表'
})

const loadOrders = async (isRefresh = false) => {
  if (isRefresh) {
    pageNum.value = 1
    orders.value = []
  }

  loading.value = true
  try {
    const res = await getOrderList({
      orderType,
      pageNum: pageNum.value,
      pageSize
    })

    // 适配多种响应数据结构
    let list: Order[] = []

    // 如果 res 本身就是数组
    if (Array.isArray(res)) {
      list = res
    }
    // MyBatis-Plus 分页：records（优先，因为接口文档返回的是这种格式）
    else if (res.records && Array.isArray(res.records)) {
      list = res.records
    }
    // 通用 list 字段
    else if (res.list && Array.isArray(res.list)) {
      list = res.list
    }
    // data 为数组
    else if (res.data && Array.isArray(res.data)) {
      list = res.data
    }
    // data.list
    else if (res.data && res.data.list && Array.isArray(res.data.list)) {
      list = res.data.list
    }
    // data.records
    else if (res.data && res.data.records && Array.isArray(res.data.records)) {
      list = res.data.records
    }
    else {
      console.warn('无法识别的订单列表数据结构:', res)
      list = []
    }

    // 我卖出的订单仅显示已支付的订单（orderStatus === 1）
    if (orderType === 1) {
      list = list.filter(order => order.orderStatus === 1)
    }

    if (isRefresh) {
      orders.value = list
    } else {
      orders.value.push(...list)
    }

    if (list.length < pageSize) {
      finished.value = true
    } else {
      pageNum.value++
    }
  } catch (error) {
    console.error('加载订单列表失败', error)
    showFailToast('加载订单列表失败')
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

const onLoad = () => {
  loadOrders()
}

const onRefresh = () => {
  finished.value = false
  loadOrders(true)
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

const formatCountdown = (seconds: number) => {
  if (!seconds || seconds <= 0) return ''
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  const secs = seconds % 60
  if (hours > 0) {
    return `${hours}小时${minutes}分钟`
  } else if (minutes > 0) {
    return `${minutes}分钟${secs}秒`
  } else {
    return `${secs}秒`
  }
}

const formatTime = (time: string) => {
  if (!time) return ''
  return dayjs(time).format('YYYY/MM/DD HH:mm')
}

const formatCountdownMMSS = (seconds: number) => {
  if (!seconds || seconds <= 0) return '00:00:00'
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  const secs = seconds % 60
  // 显示小时:分钟:秒格式（如 23:47:42）
  return `${String(hours).padStart(2, '0')}:${String(minutes).padStart(2, '0')}:${String(secs).padStart(2, '0')}`
}

// 计算剩余秒数（基于过期时间）
const calculateRemainingSeconds = (order: Order): number => {
  // 优先使用 expireTime 实时计算
  if (order.expireTime) {
    const expire = dayjs(order.expireTime)
    const now = dayjs()
    const diff = expire.diff(now, 'second')
    if (diff > 0) {
      return diff
    }
    return 0
  }
  // 如果没有 expireTime，使用 countdown
  if (order.countdown && order.countdown > 0) {
    return order.countdown
  }
  return 0
}

const handlePay = (orderId: number) => {
  router.push(`/order/pay/${orderId}`)
}

const handleCancel = (orderId: number) => {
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
      loadOrders(true)
    } catch (error) {
      showFailToast('取消失败')
    }
  })
}

const goToDetail = (orderId: number) => {
  router.push(`/order/${orderId}`)
}

// 投诉相关函数
const getComplaintTypeText = (type: number) => {
  const option = complaintTypeOptions.find(opt => opt.value === type)
  return option ? option.text : ''
}

const onConfirmComplaintType = ({ selectedOptions }: any) => {
  complaintForm.complaintType = selectedOptions[0].value
  showTypePicker.value = false
}

const handleComplaintClick = (orderId: number) => {
  currentComplaintOrderId.value = orderId
  complaintForm.complaintType = 0
  complaintForm.complaintReason = ''
  showComplaintPopup.value = true
}

const handleComplaint = async () => {
  if (!complaintForm.complaintType) {
    showFailToast('请选择投诉类型')
    return
  }

  if (!currentComplaintOrderId.value) return

  complaintLoading.value = true
  try {
    await submitComplaint({
      orderId: currentComplaintOrderId.value,
      complaintType: complaintForm.complaintType,
      complaintReason: complaintForm.complaintReason || undefined
    })
    showSuccessToast('投诉提交成功')
    showComplaintPopup.value = false
    currentComplaintOrderId.value = null
    // 重置表单
    complaintForm.complaintType = 0
    complaintForm.complaintReason = ''
  } catch (error) {
    showFailToast('投诉提交失败')
  } finally {
    complaintLoading.value = false
  }
}

// 下载图片
const handleDownloadClick = async (order: Order) => {
  showLoadingToast('下载中...')
  try {
    const imageId = order.image.imageId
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

// 获取剩余秒数（用于显示）
const getRemainingSeconds = (order: Order, trigger?: number): number => {
  // trigger 参数用于触发响应式更新
  return calculateRemainingSeconds(order)
}

// 更新倒计时
const updateCountdown = () => {
  if (orderType === 0 && orders.value.length > 0) {
    // 更新当前时间以触发响应式更新
    currentTime.value = Date.now()
  }
}

onMounted(() => {
  loadOrders(true)
  // 如果是待支付订单，启动倒计时更新
  if (orderType === 0) {
    countdownTimer = window.setInterval(updateCountdown, 1000)
  }
})

onUnmounted(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
  }
})
</script>

<style scoped>
.order-list-page {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.empty {
  padding: 4rem 0;
}

.order-card {
  display: flex;
  gap: 1rem;
  padding: 1rem;
  background-color: #fff;
  margin-bottom: 0.5rem;
  cursor: pointer;
  transition: background-color 0.2s;
}

.order-card:active {
  background-color: #f8f8f8;
}

.order-thumb {
  width: 100px;
  height: 100px;
  border-radius: 0.5rem;
  flex-shrink: 0;
}

.order-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 0.5rem;
}

.order-title {
  font-size: 0.875rem;
  font-weight: 500;
  color: #333;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.5rem;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 0.25rem;
}

.avatar {
  flex-shrink: 0;
}

.user-info span {
  font-size: 0.75rem;
  color: #666;
}

.price {
  font-size: 1rem;
  font-weight: 500;
  color: #ff6b35;
}

.order-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 0.75rem;
  color: #999;
}

.countdown {
  color: #ff6b35;
}

/* 待支付订单特殊样式 */
.pending-payment {
  flex-direction: column;
  padding: 1rem;
  border-radius: 0.5rem;
  margin-bottom: 0.75rem;
  cursor: pointer;
  transition: background-color 0.2s;
}

.pending-payment:active {
  background-color: #f8f8f8;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.75rem;
}

.seller-info {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.seller-avatar {
  flex-shrink: 0;
}

.seller-name {
  font-size: 0.875rem;
  color: #333;
  font-weight: 500;
}

.countdown-header {
  display: flex;
  align-items: center;
  gap: 0.25rem;
}

.countdown-text {
  font-size: 0.875rem;
  color: #ff6b35;
  font-weight: 500;
}

.card-content {
  display: flex;
  gap: 0.75rem;
  margin-bottom: 1rem;
  align-items: flex-start;
}

.order-thumb-large {
  width: 80px;
  height: 80px;
  min-width: 80px;
  max-width: 80px;
  border-radius: 0.5rem;
  flex-shrink: 0;
  object-fit: cover;
}

.order-details {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}

.order-title-large {
  font-size: 0.9375rem;
  font-weight: 600;
  color: #333;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  word-break: break-word;
  margin-bottom: 0.25rem;
}

.price-large {
  font-size: 1.125rem;
  font-weight: 600;
  color: #7232dd;
  margin-bottom: 0.25rem;
}

.price-large.price-free {
  color: #07c160;
}

.order-time {
  font-size: 0.75rem;
  color: #999;
  margin-bottom: 0.125rem;
}

.license-info {
  font-size: 0.75rem;
  color: #999;
}

.card-actions {
  display: flex;
  gap: 0.75rem;
  padding-top: 0.75rem;
  border-top: 1px solid #f0f0f0;
}

.cancel-btn {
  flex: 1;
  height: 40px;
  background-color: #f5f5f5;
  color: #666;
  border: none;
  border-radius: 0.5rem;
  font-size: 0.875rem;
}

.pay-btn {
  flex: 1;
  height: 40px;
  background-color: #7232dd;
  border: none;
  border-radius: 0.5rem;
  font-size: 0.875rem;
}

/* 我卖出的订单样式 */
.my-sold {
  flex-direction: column;
  padding: 1rem;
  border-radius: 0.5rem;
  margin-bottom: 0.75rem;
  cursor: pointer;
  transition: background-color 0.2s;
}

.my-sold:active {
  background-color: #f8f8f8;
}

.buyer-info {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.buyer-avatar {
  flex-shrink: 0;
}

.buyer-name {
  font-size: 0.875rem;
  color: #333;
  font-weight: 500;
}

/* 我买到的订单样式 */
.my-purchased {
  flex-direction: column;
  padding: 1rem;
  border-radius: 0.5rem;
  margin-bottom: 0.75rem;
  cursor: pointer;
  transition: background-color 0.2s;
}

.my-purchased:active {
  background-color: #f8f8f8;
}

.complaint-btn {
  flex: 1;
  height: 40px;
  background-color: #f5f5f5;
  color: #666;
  border: none;
  border-radius: 0.5rem;
  font-size: 0.875rem;
}

.download-btn {
  flex: 1;
  height: 40px;
  background-color: #7232dd;
  border: none;
  border-radius: 0.5rem;
  font-size: 0.875rem;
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
</style>


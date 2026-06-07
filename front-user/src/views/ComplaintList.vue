<template>
  <div class="complaint-list-page">
    <van-nav-bar title="投诉订单" left-arrow @click-left="$router.back()" />

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多了"
        @load="onLoad"
      >
        <div
          v-for="complaint in complaints"
          :key="complaint.complaintId"
          class="complaint-card"
          @click="goToComplaintDetail(complaint)"
        >
          <!-- 顶部：投诉状态标签 -->
          <div class="card-header">
            <van-tag
              :type="getStatusTagType(complaint.complaintStatus)"
              size="medium"
            >
              {{ complaint.complaintStatusDesc }}
            </van-tag>
            <span class="complaint-time">{{ formatTime(complaint.createTime) }}</span>
          </div>

          <!-- 中间：图片和订单信息 -->
          <div class="card-content">
            <AppImage
              :src="complaint.imageThumbUrl"
              fit="cover"
              class="complaint-thumb"
            />
            <div class="complaint-details">
              <div class="order-title">{{ complaint.imageTitle || `订单 ${complaint.orderNo}` }}</div>
              <div class="order-info">
                <span class="order-no">订单号: {{ complaint.orderNo }}</span>
                <span class="order-price">¥{{ complaint.orderAmount.toFixed(2) }}</span>
              </div>
              <div v-if="complaint.orderStatusDesc" class="order-status">
                <span class="status-label">订单状态:</span>
                <span class="status-value">{{ complaint.orderStatusDesc }}</span>
              </div>
              <div class="complaint-type">
                <span class="type-label">投诉类型:</span>
                <span class="type-value">{{ complaint.complaintTypeDesc }}</span>
              </div>
              <div v-if="complaint.complaintReason" class="complaint-reason">
                <span class="reason-label">投诉原因:</span>
                <span class="reason-value">{{ complaint.complaintReason }}</span>
              </div>
              <div v-if="complaint.respondentName" class="respondent-info">
                <span class="respondent-label">被投诉方:</span>
                <span class="respondent-value">{{ complaint.respondentName }}</span>
              </div>
              <!-- 处理结果 -->
              <div v-if="complaint.complaintStatus !== 0" class="handle-result">
                <div v-if="complaint.handlerName" class="handler-info">
                  <span class="handler-label">处理人:</span>
                  <span class="handler-value">{{ complaint.handlerName }}</span>
                </div>
                <div v-if="complaint.handleTime" class="handle-time">
                  <span class="time-label">处理时间:</span>
                  <span class="time-value">{{ formatTime(complaint.handleTime) }}</span>
                </div>
                <div v-if="complaint.handleRemark" class="handle-remark">
                  <span class="remark-label">处理备注:</span>
                  <span class="remark-value">{{ complaint.handleRemark }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
        
        <div v-if="complaints.length === 0 && finished && !loading" class="empty">
          <van-empty description="暂无投诉记录" />
        </div>
      </van-list>
    </van-pull-refresh>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { getMyComplaintList } from '@/api/complaint'
import type { Complaint } from '@/types/complaint'
import { showFailToast } from 'vant'
import dayjs from 'dayjs'
import AppImage from '@/components/AppImage.vue'

const router = useRouter()

const complaints = ref<Complaint[]>([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
const pageNum = ref(1)
const pageSize = 20

const loadComplaints = async (isRefresh = false) => {
  if (isRefresh) {
    pageNum.value = 1
    complaints.value = []
    finished.value = false
  }

  loading.value = true
  try {
    const res: any = await getMyComplaintList({
      pageNum: pageNum.value,
      pageSize
    })

    // 根据接口文档，响应结构为：
    // { code: 0, message: "", data: { size, total, pages, records: [...], current } }
    // 响应拦截器会返回 data 部分，所以 res 应该是分页对象
    let list: Complaint[] = []

    // MyBatis-Plus 分页格式：records（优先，接口文档返回的是这种格式）
    if (res && res.records && Array.isArray(res.records)) {
      list = res.records
    }
    // 如果 res 本身就是数组
    else if (Array.isArray(res)) {
      list = res
    }
    // 通用 list 字段
    else if (res && res.list && Array.isArray(res.list)) {
      list = res.list
    }
    // data 为数组（兼容处理）
    else if (res && res.data && Array.isArray(res.data)) {
      list = res.data
    }
    // data.list（兼容处理）
    else if (res && res.data && res.data.list && Array.isArray(res.data.list)) {
      list = res.data.list
    }
    // data.records（兼容处理）
    else if (res && res.data && res.data.records && Array.isArray(res.data.records)) {
      list = res.data.records
    }

    // 去重处理：根据 complaintId 去重
    if (isRefresh) {
      complaints.value = list
    } else {
      // 获取现有的 complaintId 集合
      const existingIds = new Set(complaints.value.map(c => c.complaintId))
      // 只添加不存在的记录
      const newList = list.filter(c => !existingIds.has(c.complaintId))
      complaints.value.push(...newList)
    }

    // 判断是否还有更多数据
    if (list.length < pageSize) {
      finished.value = true
    } else {
      pageNum.value++
    }
  } catch (error: any) {
    console.error('加载投诉列表失败:', error)
    showFailToast(error?.message || '加载投诉列表失败')
    finished.value = true
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

const onLoad = () => {
  loadComplaints()
}

const onRefresh = () => {
  finished.value = false
  loadComplaints(true)
}

const formatTime = (time: string) => {
  if (!time) return ''
  return dayjs(time).format('YYYY-MM-DD HH:mm')
}

const getStatusTagType = (status: number): 'default' | 'primary' | 'success' | 'warning' | 'danger' => {
  // 0=待处理，1=已处理，2=已驳回
  switch (status) {
    case 0:
      return 'warning'
    case 1:
      return 'success'
    case 2:
      return 'danger'
    default:
      return 'default'
  }
}

const goToComplaintDetail = (complaint: Complaint) => {
  // 将投诉数据编码后通过路由参数传递
  const complaintData = encodeURIComponent(JSON.stringify(complaint))
  router.push({
    path: `/complaint/detail/${complaint.complaintId}`,
    query: { complaint: complaintData }
  })
}
</script>

<style scoped>
.complaint-list-page {
  min-height: 100vh;
  background-color: #f5f5f5;
  padding-bottom: 1rem;
}

.empty {
  padding: 4rem 0;
}

.complaint-card {
  background-color: #fff;
  margin: 0.75rem 1rem;
  padding: 1rem;
  border-radius: 0.5rem;
  cursor: pointer;
  transition: background-color 0.2s;
}

.complaint-card:active {
  background-color: #f8f8f8;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.75rem;
  padding-bottom: 0.75rem;
  border-bottom: 1px solid #f0f0f0;
}

.complaint-time {
  font-size: 0.75rem;
  color: #999;
}

.card-content {
  display: flex;
  gap: 0.75rem;
  align-items: flex-start;
}

.complaint-thumb {
  width: 80px;
  height: 80px;
  border-radius: 0.5rem;
  flex-shrink: 0;
  min-width: 80px;
  max-width: 80px;
}

.complaint-details {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 0.375rem;
}

.order-title {
  font-size: 0.9375rem;
  font-weight: 600;
  color: #333;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  word-break: break-word;
  margin-bottom: 0.25rem;
}

.order-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.25rem;
}

.order-no {
  font-size: 0.75rem;
  color: #666;
}

.order-price {
  font-size: 1rem;
  font-weight: 600;
  color: #7232dd;
}

.order-status,
.complaint-type,
.complaint-reason,
.respondent-info {
  font-size: 0.75rem;
  color: #666;
  line-height: 1.5;
}

.status-label {
  color: #999;
  margin-right: 0.25rem;
}

.status-value {
  color: #333;
}

.type-label,
.reason-label,
.respondent-label {
  color: #999;
  margin-right: 0.25rem;
}

.type-value,
.reason-value,
.respondent-value {
  color: #333;
}

.handle-result {
  margin-top: 0.5rem;
  padding-top: 0.5rem;
  border-top: 1px solid #f0f0f0;
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}

.handler-info,
.handle-time,
.handle-remark {
  font-size: 0.75rem;
  color: #666;
  line-height: 1.5;
}

.handler-label,
.time-label,
.remark-label {
  color: #999;
  margin-right: 0.25rem;
}

.handler-value,
.time-value,
.remark-value {
  color: #333;
}
</style>


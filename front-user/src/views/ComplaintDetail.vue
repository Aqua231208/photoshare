<template>
  <div class="complaint-detail-page">
    <van-nav-bar title="投诉详情" left-arrow @click-left="$router.back()" />

    <div v-if="complaint" class="detail-content">
      <!-- 投诉状态 -->
      <van-cell-group inset>
        <van-cell title="投诉状态">
          <template #value>
            <van-tag :type="getStatusTagType(complaint.complaintStatus)" size="medium">
              {{ complaint.complaintStatusDesc }}
            </van-tag>
          </template>
        </van-cell>
        <van-cell title="投诉时间" :value="formatTime(complaint.createTime)" />
      </van-cell-group>

      <!-- 订单信息 -->
      <div class="section">
        <div class="section-title">订单信息</div>
        <van-cell-group inset>
          <van-cell title="订单编号" :value="complaint.orderNo" />
          <van-cell title="订单状态">
            <template #value>
              <van-tag :type="getOrderStatusType(complaint.orderStatus)">
                {{ complaint.orderStatusDesc }}
              </van-tag>
            </template>
          </van-cell>
          <van-cell title="订单金额" :value="`¥${complaint.orderAmount.toFixed(2)}`" />
        </van-cell-group>
      </div>

      <!-- 商品信息 -->
      <div class="section">
        <div class="section-title">商品信息</div>
        <div class="image-section">
          <AppImage
            :src="complaint.imageThumbUrl"
            fit="cover"
            class="image-thumb"
            @click="previewImage"
          />
          <div class="image-info">
            <div class="image-title">{{ complaint.imageTitle }}</div>
            <div class="image-id">图片ID: {{ complaint.imageId }}</div>
          </div>
        </div>
      </div>

      <!-- 投诉信息 -->
      <div class="section">
        <div class="section-title">投诉信息</div>
        <van-cell-group inset>
          <van-cell title="投诉类型" :value="complaint.complaintTypeDesc" />
          <van-cell
            v-if="complaint.complaintReason"
            title="投诉原因"
            :value="complaint.complaintReason"
            :label="complaint.complaintReason"
          >
            <template #value>
              <div class="complaint-reason-text">{{ complaint.complaintReason }}</div>
            </template>
          </van-cell>
        </van-cell-group>
      </div>

      <!-- 相关人员信息 -->
      <div class="section">
        <div class="section-title">相关人员</div>
        <van-cell-group inset>
          <van-cell title="投诉人" :value="complaint.complainantName" />
          <van-cell title="被投诉方" :value="complaint.respondentName" />
        </van-cell-group>
      </div>

      <!-- 处理结果（如果有） -->
      <div v-if="complaint.complaintStatus !== 0" class="section">
        <div class="section-title">处理结果</div>
        <van-cell-group inset>
          <van-cell
            v-if="complaint.handlerName"
            title="处理人"
            :value="complaint.handlerName"
          />
          <van-cell
            v-if="complaint.handleTime"
            title="处理时间"
            :value="formatTime(complaint.handleTime)"
          />
          <van-cell
            v-if="complaint.handleRemark"
            title="处理备注"
            :value="complaint.handleRemark"
            :label="complaint.handleRemark"
          >
            <template #value>
              <div class="handle-remark-text">{{ complaint.handleRemark }}</div>
            </template>
          </van-cell>
        </van-cell-group>
      </div>

    </div>

    <van-loading v-else class="loading" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { Complaint } from '@/types/complaint'
import { showFailToast, showImagePreview } from 'vant'
import dayjs from 'dayjs'
import AppImage from '@/components/AppImage.vue'

const route = useRoute()
const router = useRouter()

const complaintId = Number(route.params.id)
const complaint = ref<Complaint | null>(null)

const loadComplaintDetail = async () => {
  try {
    // 从路由参数中获取投诉数据（从列表页面传递过来的）
    const complaintData = route.query.complaint as string
    if (complaintData) {
      complaint.value = JSON.parse(decodeURIComponent(complaintData))
      return
    }

    // 如果没有传递数据，尝试从列表接口获取
    // 这里可以扩展为调用单独的详情接口
    showFailToast('投诉详情数据不存在')
    router.back()
  } catch (error: any) {
    console.error('加载投诉详情失败:', error)
    showFailToast(error?.message || '加载投诉详情失败')
    router.back()
  }
}

const formatTime = (time: string) => {
  if (!time) return ''
  return dayjs(time).format('YYYY-MM-DD HH:mm:ss')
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

const getOrderStatusType = (status: number): 'default' | 'primary' | 'success' | 'warning' | 'danger' => {
  // 0=待支付，1=已支付，2=已取消，3=已完成
  switch (status) {
    case 0:
      return 'warning'
    case 1:
      return 'success'
    case 2:
      return 'default'
    case 3:
      return 'success'
    default:
      return 'default'
  }
}

const previewImage = () => {
  if (complaint.value?.imageThumbUrl) {
    showImagePreview([complaint.value.imageThumbUrl])
  }
}


onMounted(() => {
  loadComplaintDetail()
})
</script>

<style scoped>
.complaint-detail-page {
  min-height: 100vh;
  background-color: #f5f5f5;
  padding-bottom: 1rem;
}

.detail-content {
  padding: 0.5rem 0;
}

.section {
  margin-top: 0.5rem;
}

.section-title {
  font-size: 1rem;
  font-weight: 500;
  padding: 0.75rem 1rem 0.5rem;
  color: #333;
}

.image-section {
  background-color: #fff;
  padding: 1rem;
  display: flex;
  gap: 1rem;
  align-items: flex-start;
}

.image-thumb {
  width: 120px;
  height: 120px;
  border-radius: 0.5rem;
  flex-shrink: 0;
  cursor: pointer;
}

.image-info {
  flex: 1;
  min-width: 0;
}

.image-title {
  font-size: 1rem;
  font-weight: 600;
  color: #333;
  margin-bottom: 0.5rem;
  word-break: break-word;
}

.image-id {
  font-size: 0.875rem;
  color: #999;
}

.complaint-reason-text,
.handle-remark-text {
  font-size: 0.875rem;
  color: #333;
  line-height: 1.6;
  word-break: break-word;
  white-space: pre-wrap;
}

.loading {
  display: flex;
  justify-content: center;
  padding: 4rem 0;
}
</style>


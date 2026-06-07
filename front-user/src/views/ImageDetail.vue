<template>
  <div class="image-detail-page">
    <van-nav-bar title="图片详情" left-arrow @click-left="$router.back()" fixed placeholder>
      <template #right>
        <van-icon
          v-if="userStore.token && !isAlbumMode && actions.length"
          name="ellipsis"
          size="20"
          @click="showActionSheet = true"
        />
      </template>
    </van-nav-bar>

    <div v-if="imageDetail" class="detail-content">
      <!-- 图片 -->
      <div class="image-container" @click="previewImage">
        <AppImage
          :src="imageDetail.thumbUrl || imageDetail.originalUrl"
          fit="contain"
          class="main-image"
        />
      </div>

      <!-- 图片信息 -->
      <div class="image-info">
        <div class="title">{{ imageDetail.title }}</div>
        <div class="desc" v-if="imageDetail.desc">{{ imageDetail.desc }}</div>
        <div class="tags" v-if="imageDetail.tags">
          <van-tag
            v-for="tag in splitTags(imageDetail.tags)"
            :key="tag"
            size="small"
            type="primary"
            class="tag-item"
          >
            {{ tag }}
          </van-tag>
        </div>

        <!-- 相册模式：显示价格、分享状态、上传时间 -->
        <div v-if="isAlbumMode" class="album-info">
          <div class="info-row">
            <span class="info-label">价格：</span>
            <span class="info-value">
              <span v-if="imageDetail.price === 0" class="free">免费</span>
              <span v-else class="paid">¥{{ imageDetail.price.toFixed(2) }}</span>
            </span>
          </div>
          <div class="info-row">
            <span class="info-label">分享状态：</span>
            <van-tag v-if="imageDetail.isShare === 1" size="small" type="success">已分享</van-tag>
            <van-tag v-else size="small" type="default">未分享</van-tag>
          </div>
          <div class="info-row">
            <span class="info-label">上传时间：</span>
            <span class="info-value">{{ formatTime(imageDetail.createTime) }}</span>
          </div>
        </div>

        <!-- 大厅模式：显示作者信息和统计数据 -->
        <template v-else>
          <!-- 作者信息 -->
          <div class="author-section">
            <AppImage
              :src="imageDetail.author.avatar"
              round
              width="40"
              height="40"
              :is-avatar="true"
              class="author-avatar"
              @click="goToChat"
            />
            <div class="author-info">
              <div class="author-name">{{ imageDetail.author.username }}</div>
              <van-tag v-if="imageDetail.author.isCertified === 1" size="mini" type="success">
                已认证
              </van-tag>
            </div>
          </div>

          <!-- 统计数据 -->
          <div class="stats">
            <span>浏览 {{ imageDetail.viewCount }}</span>
            <span>收藏 {{ imageDetail.collectCount }}</span>
            <span>销量 {{ imageDetail.sellCount }}</span>
          </div>
        </template>
      </div>

      <!-- 操作按钮 -->
      <!-- 相册模式：只显示下载/编辑/删除按钮 -->
      <div v-if="isAlbumMode" class="album-action-buttons">
        <van-button
          v-if="isOwner || imageDetail.price === 0 || imageDetail.isPurchased"
          type="primary"
          size="large"
          @click="handleDownload"
        >
          <van-icon name="down" /> 下载
        </van-button>
        <van-button
          v-if="isOwner"
          type="default"
          size="large"
          @click="goToEdit"
        >
          <van-icon name="edit" /> 编辑
        </van-button>
        <van-button
          v-if="isOwner"
          type="danger"
          size="large"
          @click="handleDelete"
        >
          <van-icon name="delete-o" /> 删除
        </van-button>
      </div>

      <!-- 大厅模式：显示完整操作按钮 -->
      <template v-else>
        <div class="action-buttons" v-if="userStore.token">
          <van-button
            v-if="imageDetail.price === 0"
            type="primary"
            block
            @click="handleDownload"
          >
            免费下载
          </van-button>
          <van-button
            v-else
            type="primary"
            block
            @click="handleOrder"
          >
            购买 ¥{{ imageDetail.price.toFixed(2) }}
          </van-button>
          <div class="action-icons">
            <van-icon
              :name="imageDetail.isCollect ? 'star' : 'star-o'"
              :color="imageDetail.isCollect ? '#ffd21e' : '#666'"
              size="24"
              @click="handleCollect"
            />
            <van-icon name="chat-o" size="24" @click="goToChat" />
          </div>
        </div>
        <div class="action-buttons" v-else>
          <van-button type="primary" block @click="router.push('/login')">
            登录后下载/购买
          </van-button>
          <div class="action-icons">
            <van-icon
              name="star-o"
              color="#999"
              size="24"
              @click="router.push('/login')"
            />
            <van-icon
              name="chat-o"
              color="#999"
              size="24"
              @click="router.push('/login')"
            />
          </div>
        </div>
      </template>

      <!-- 评论区域（仅大厅模式显示） -->
      <div v-if="!isAlbumMode" class="comments-section">
        <div class="section-title">评论 ({{ commentTotal }})</div>
        <div v-if="comments.length === 0" class="no-comments">暂无评论</div>
        <div v-else class="comments-list">
          <div
            v-for="comment in comments"
            :key="comment.commentId"
            class="comment-item"
          >
            <AppImage
              :src="comment.avatar"
              round
              width="32"
              height="32"
              :is-avatar="true"
              class="comment-avatar"
            />
            <div class="comment-content">
              <div class="comment-header">
                <span class="comment-username">{{ comment.username }}</span>
                <div class="comment-header-right">
                  <span class="comment-time">{{ formatTime(comment.createTime) }}</span>
                  <van-icon
                    v-if="userStore.token && comment.userId === userStore.userInfo?.userId"
                    name="delete-o"
                    size="16"
                    color="#999"
                    class="delete-icon"
                    @click="handleDeleteComment(comment.commentId)"
                  />
                </div>
              </div>
              <div class="comment-text">{{ comment.content }}</div>
            </div>
          </div>
        </div>
        <van-button
          v-if="hasMoreComments"
          block
          plain
          @click="loadMoreComments"
        >
          加载更多评论
        </van-button>
      </div>

      <!-- 评论输入（仅大厅模式显示） -->
      <div v-if="!isAlbumMode && userStore.token" class="comment-input">
        <van-field
          v-model="commentText"
          placeholder="写评论..."
          @keyup.enter="submitComment"
        >
          <template #button>
            <van-button size="small" type="primary" @click="submitComment">发送</van-button>
          </template>
        </van-field>
      </div>
    </div>

    <van-loading v-else class="loading" />

    <!-- 举报弹窗 -->
    <van-popup v-model:show="showReportPopup" position="bottom" round>
      <div class="report-popup">
        <div class="report-title">举报图片</div>
        <div class="report-subtitle">请选择举报类型</div>
        <van-radio-group v-model="selectedReportType">
          <van-radio
            v-for="item in reportTypeOptions"
            :key="item.value"
            :name="item.value"
            class="report-radio"
          >
            {{ item.label }}
          </van-radio>
        </van-radio-group>

        <div class="report-subtitle">补充说明（可选）</div>
        <van-field
          v-model="reportReason"
          type="textarea"
          rows="3"
          maxlength="500"
          show-word-limit
          placeholder="请描述具体问题，最多500字"
        />

        <div class="report-actions">
          <van-button type="default" block @click="showReportPopup = false">取消</van-button>
          <van-button type="danger" block @click="submitReportForm">提交举报</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 操作菜单 -->
    <van-action-sheet
      v-model:show="showActionSheet"
      :actions="actions"
      @select="onActionSelect"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getImageDetail, deleteImage } from '@/api/image'
import { getAlbumImageDetail } from '@/api/album'
import { addCollect, removeCollect } from '@/api/collect'
import { downloadImage } from '@/api/image'
import { recordBrowse } from '@/api/browse'
import { getCommentList, addComment, deleteComment } from '@/api/comment'
import { createOrder } from '@/api/order'
import { sendImageCard } from '@/api/chat'
import { submitReport } from '@/api/report'
import {
  showImagePreview,
  showSuccessToast,
  showFailToast,
  showDialog,
  showLoadingToast,
  closeToast
} from 'vant'
import type { ImageDetail } from '@/types/image'
import type { Comment } from '@/types/comment'
import dayjs from 'dayjs'
import AppImage from '@/components/AppImage.vue'
import { splitTags } from '@/utils/image'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 判断是否是相册模式（简化版）
const isAlbumMode = computed(() => !!route.query.albumId)

const imageId = computed(() => {
  const id = route.params.id
  if (typeof id === 'string') {
    const numId = Number(id)
    if (isNaN(numId)) {
      console.error('无效的图片ID:', id)
      return 0
    }
    return numId
  }
  return Number(id) || 0
})
const imageDetail = ref<ImageDetail | null>(null)
const comments = ref<Comment[]>([])
const commentTotal = ref(0)
const commentPageNum = ref(1)
const commentPageSize = 20
const hasMoreComments = ref(true)
const commentText = ref('')
const showActionSheet = ref(false)
const showReportPopup = ref(false)
const selectedReportType = ref<number | null>(1)
const reportReason = ref('')
const reportTypeOptions = [
  { value: 1, label: '色情低俗' },
  { value: 2, label: '暴力血腥' },
  { value: 3, label: '违法违规' },
  { value: 4, label: '侵权盗版' },
  { value: 5, label: '虚假信息' },
  { value: 6, label: '其他' }
]
const isOwner = computed(() => {
  if (!imageDetail.value || !userStore.userInfo) return false
  const detailOwnerId = (imageDetail.value as any).userId || imageDetail.value.author?.userId
  return detailOwnerId === userStore.userInfo.userId
})

const actions = computed(() => {
  const list: any[] = []

  // 相册模式：只显示编辑和删除（如果是owner）
  if (isAlbumMode.value) {
    if (userStore.token && isOwner.value) {
      list.push({ name: '编辑', key: 'edit' })
      list.push({ name: '删除', key: 'delete', color: '#ee0a24' })
    }
  } else {
    // 大厅模式：只允许举报，不允许编辑和删除，且不能举报自己的图片
    if (userStore.token && !isOwner.value) {
      list.push({ name: '举报', key: 'report', color: '#ee0a24' })
    }
  }

  return list
})

const loadImageDetail = async () => {
  const id = imageId.value
  if (!id) {
    showFailToast('图片ID无效')
    router.back()
    return
  }
  
  const fromChat = route.query.fromChat === 'true'
  
  try {
    console.log('加载图片详情，ID:', id)
    
    // 如果是从相册进入的，使用相册图片详情接口
    const albumId = route.query.albumId
    if (albumId) {
      console.log('从相册进入，使用相册图片详情接口，albumId:', albumId)
      const res = await getAlbumImageDetail(id)
      imageDetail.value = res
    } else {
      // 否则使用普通图片详情接口
      const res = await getImageDetail(id)
      imageDetail.value = res
    }
    
    // 如果能成功加载图片详情，说明图片还在大厅分享，不需要显示提醒
    // 记录浏览历史
    if (userStore.token) {
      recordBrowse(id).catch(() => {})
    }
  } catch (error: any) {
    console.error('加载图片详情失败', error)
    
    // 如果是从聊天跳转过来的，且加载失败，说明图片已不在大厅分享
    if (fromChat) {
      showFailToast('图片已不在分享')
      // 3秒后返回聊天页面
      setTimeout(() => {
        router.back()
      }, 3000)
    } else {
      // 其他情况显示普通错误提示
      showFailToast('加载图片详情失败')
    }
  }
}

const loadComments = async () => {
  try {
    const res = await getCommentList({
      imageId: imageId.value,
      pageNum: commentPageNum.value,
      pageSize: commentPageSize
    })
    
    console.log('评论列表响应数据:', res)
    
    // 处理不同的响应数据结构
    let list: Comment[] = []
    
    // 优先检查 records（MyBatis-Plus分页格式）
    if (res.records && Array.isArray(res.records)) {
      list = res.records
      console.log('使用 records 字段，数量:', list.length)
    }
    // 如果res本身就是数组
    else if (Array.isArray(res)) {
      list = res
      console.log('res 本身就是数组，数量:', list.length)
    }
    // 如果res有list属性
    else if (res.list && Array.isArray(res.list)) {
      list = res.list
      console.log('使用 list 字段，数量:', list.length)
    }
    // 如果res有data属性且data是数组
    else if (res.data && Array.isArray(res.data)) {
      list = res.data
      console.log('使用 data 数组，数量:', list.length)
    }
    // 如果res有data.list
    else if (res.data && res.data.list && Array.isArray(res.data.list)) {
      list = res.data.list
      console.log('使用 data.list 字段，数量:', list.length)
    }
    // 如果res有data.records
    else if (res.data && res.data.records && Array.isArray(res.data.records)) {
      list = res.data.records
      console.log('使用 data.records 字段，数量:', list.length)
    }
    else {
      console.warn('无法识别的评论数据结构:', res)
      console.warn('res 的键:', Object.keys(res || {}))
      list = []
    }
    
    // 获取总数
    commentTotal.value = res.total || res.data?.total || list.length || 0
    
    if (commentPageNum.value === 1) {
      comments.value = list
    } else {
      comments.value.push(...list)
    }
    
    if (list.length < commentPageSize) {
      hasMoreComments.value = false
    } else {
      commentPageNum.value++
    }
  } catch (error) {
    console.error('加载评论失败', error)
    comments.value = []
    commentTotal.value = 0
  }
}

const loadMoreComments = () => {
  loadComments()
}

const handleCollect = async () => {
  if (!userStore.token) {
    router.push('/login')
    return
  }

  const id = imageId.value
  if (!id || id === 0) {
    console.error('无效的图片ID:', id)
    showFailToast('图片ID无效')
    return
  }

  // 防止重复操作
  if (!imageDetail.value) {
    showFailToast('图片信息未加载')
    return
  }

  const isCurrentlyCollect = imageDetail.value.isCollect
  const targetState = !isCurrentlyCollect // 目标状态：如果当前已收藏，则要取消收藏；如果未收藏，则要收藏

  try {
    console.log('收藏操作，图片ID:', id, '当前状态:', isCurrentlyCollect, '目标状态:', targetState)
    
    if (isCurrentlyCollect) {
      // 取消收藏
      await removeCollect(id)
      showSuccessToast('取消收藏成功')
    } else {
      // 收藏
      await addCollect(id)
      showSuccessToast('收藏成功')
    }
    
    // 操作成功后，重新加载图片详情以确保状态同步
    // 这样可以避免后端逻辑删除导致的状态不一致问题
    await loadImageDetail()
    
  } catch (error: any) {
    console.error('收藏操作失败:', error)
    let errorMsg = error?.message || '操作失败'
    
    // 处理数据库唯一约束冲突错误
    if (errorMsg.includes('Duplicate entry') || errorMsg.includes('唯一约束')) {
      errorMsg = '该图片已收藏，请刷新页面'
      // 如果是因为重复收藏导致的错误，重新加载详情以同步状态
      loadImageDetail().catch(() => {})
    }
    
    showFailToast(errorMsg)
  }
}

const handleDownload = async () => {
  if (!userStore.token) {
    router.push('/login')
    return
  }

  showLoadingToast('下载中...')
  try {
    const id = imageId.value
    const blob = await downloadImage(id)
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `image-${id}.jpg`
    link.click()
    window.URL.revokeObjectURL(url)
    showSuccessToast('下载成功')
  } catch (error) {
    showFailToast('下载失败')
  } finally {
    closeToast()
  }
}

const handleOrder = async () => {
  if (!userStore.token) {
    router.push('/login')
    return
  }

  try {
    const res = await createOrder({ imageId: imageId.value })
    router.push(`/order/${res.orderId}`)
  } catch (error) {
    showFailToast('创建订单失败')
  }
}

const goToChat = async () => {
  if (!userStore.token) {
    router.push('/login')
    return
  }

  if (!imageDetail.value) return

  try {
    // 发送图片卡片
    await sendImageCard(imageDetail.value.author.userId, imageId.value)
    router.push(`/chat/${imageDetail.value.author.userId}`)
  } catch (error) {
    showFailToast('发送失败')
  }
}

const previewImage = () => {
  if (imageDetail.value) {
    const url = imageDetail.value.thumbUrl || imageDetail.value.originalUrl
    if (!url) return
    showImagePreview({
      images: [url],
      startPosition: 0
    })
  }
}

const submitComment = async () => {
  if (!userStore.token) {
    router.push('/login')
    return
  }

  if (!commentText.value.trim()) {
    showFailToast('请输入评论内容')
    return
  }

  try {
    await addComment({
      imageId: imageId.value,
      content: commentText.value
    })
    commentText.value = ''
    showSuccessToast('评论成功')
    // 重新加载评论
    commentPageNum.value = 1
    hasMoreComments.value = true
    loadComments()
  } catch (error) {
    showFailToast('评论失败')
  }
}

const handleDeleteComment = async (commentId: number) => {
  if (!userStore.token) {
    router.push('/login')
    return
  }

  try {
    await showDialog({
      title: '删除评论',
      message: '确定要删除这条评论吗？',
      confirmButtonColor: '#ee0a24',
      showCancelButton: true,
      cancelButtonText: '取消',
      confirmButtonText: '删除'
    })

    await deleteComment(commentId)
    showSuccessToast('删除成功')
    // 重新加载评论
    commentPageNum.value = 1
    hasMoreComments.value = true
    comments.value = []
    loadComments()
  } catch (error: any) {
    // 如果用户取消了对话框，不显示错误
    if (error?.message !== 'cancel') {
      console.error('删除评论失败', error)
      showFailToast(error?.message || '删除失败')
    }
  }
}

const onActionSelect = (action: any) => {
  if (action.key === 'edit') {
    goToEdit()
    return
  }

  if (action.key === 'delete') {
    handleDelete()
    return
  }

  if (action.key === 'report' || action.name === '举报') {
    if (!userStore.token) {
      router.push('/login')
      return
    }

    if (isOwner.value) {
      showFailToast('不能举报自己的图片')
      return
    }

    // 打开举报弹窗，由用户选择举报类型和填写原因
    selectedReportType.value = 1
    reportReason.value = ''
    showReportPopup.value = true
  }
}

const submitReportForm = async () => {
  if (!userStore.token) {
    router.push('/login')
    return
  }

  if (!imageDetail.value) {
    showFailToast('图片信息未加载')
    return
  }

  if (!selectedReportType.value) {
    showFailToast('请选择举报类型')
    return
  }

  try {
    await submitReport({
      imageId: imageId.value,
      reportType: selectedReportType.value,
      reportReason: reportReason.value?.trim() || undefined
    })
    showSuccessToast('举报提交成功')
    showReportPopup.value = false
  } catch (error: any) {
    console.error('提交举报失败', error)
    showFailToast(error?.message || '举报失败')
  }
}

const goToEdit = () => {
  const albumId = route.query.albumId
  if (albumId) {
    router.push(`/image/edit/${imageId.value}?albumId=${albumId}`)
  } else {
    router.push(`/image/edit/${imageId.value}`)
  }
}

const handleDelete = () => {
  if (!isOwner.value) {
    showFailToast('仅作者可删除')
    return
  }

  showDialog({
    title: '删除图片',
    message: '确定要删除这张图片吗？删除后不可恢复',
    confirmButtonColor: '#ee0a24',
    showCancelButton: true,
    cancelButtonText: '取消',
    confirmButtonText: '删除'
  }).then(async () => {
    try {
      await deleteImage(imageId.value)
      showSuccessToast('删除成功')
      router.back()
    } catch (error) {
      console.error('删除图片失败', error)
      showFailToast('删除失败')
    }
  })
}

const formatTime = (time: string) => {
  return dayjs(time).format('YYYY-MM-DD HH:mm')
}

onMounted(() => {
  loadImageDetail()
  // 相册模式不加载评论
  if (!isAlbumMode.value) {
    loadComments()
  }
})
</script>

<style scoped>
.image-detail-page {
  min-height: 100vh;
  background-color: #fff;
}

.detail-content {
  padding-bottom: 60px;
}

.image-container {
  width: 100%;
  background-color: #000;
  display: flex;
  justify-content: center;
  align-items: center;
}

.main-image {
  width: 100%;
  max-height: 70vh;
}

.image-info {
  padding: 1rem;
}

.title {
  font-size: 1.125rem;
  font-weight: 500;
  color: #333;
  margin-bottom: 0.5rem;
}

.desc {
  font-size: 0.875rem;
  color: #666;
  line-height: 1.5;
  margin-bottom: 0.5rem;
}

.tags {
  margin-bottom: 1rem;
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.author-section {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  padding: 1rem 0;
  border-top: 1px solid #eee;
  border-bottom: 1px solid #eee;
}

.author-info {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.author-name {
  font-size: 0.875rem;
  color: #333;
}

.stats {
  display: flex;
  gap: 1rem;
  padding: 0.75rem 0;
  font-size: 0.75rem;
  color: #999;
}

.action-buttons {
  padding: 1rem;
  display: flex;
  gap: 0.5rem;
  align-items: center;
}

.action-icons {
  display: flex;
  gap: 1rem;
}

.comments-section {
  padding: 1rem;
  border-top: 8px solid #f5f5f5;
}

.section-title {
  font-size: 1rem;
  font-weight: 500;
  margin-bottom: 1rem;
}

.no-comments {
  text-align: center;
  color: #999;
  padding: 2rem 0;
}

.comments-list {
  margin-bottom: 1rem;
}

.comment-item {
  display: flex;
  gap: 0.75rem;
  margin-bottom: 1rem;
}

.comment-content {
  flex: 1;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.25rem;
}

.comment-header-right {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.delete-icon {
  cursor: pointer;
  padding: 0.25rem;
  transition: color 0.2s;
}

.delete-icon:hover {
  color: #ee0a24 !important;
}

.delete-icon:active {
  opacity: 0.7;
}

.comment-username {
  font-size: 0.875rem;
  color: #333;
  font-weight: 500;
}

.comment-time {
  font-size: 0.75rem;
  color: #999;
}

.comment-text {
  font-size: 0.875rem;
  color: #666;
  line-height: 1.5;
}

.comment-input {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background-color: #fff;
  border-top: 1px solid #eee;
  padding: 0.5rem;
}

.loading {
  display: flex;
  justify-content: center;
  padding: 4rem 0;
}

/* 相册模式样式 */
.album-info {
  padding: 1rem 0;
  border-top: 1px solid #eee;
  border-bottom: 1px solid #eee;
}

.info-row {
  display: flex;
  align-items: center;
  margin-bottom: 0.75rem;
  font-size: 0.875rem;
}

.info-row:last-child {
  margin-bottom: 0;
}

.info-label {
  color: #666;
  min-width: 5rem;
}

.info-value {
  color: #333;
  font-weight: 500;
}

.album-action-buttons {
  padding: 1rem;
  display: flex;
  gap: 0.75rem;
  justify-content: center;
  flex-wrap: wrap;
}

.album-action-buttons .van-button {
  flex: 1;
  min-width: 100px;
}

.report-popup {
  padding: 1rem;
}

.report-title {
  font-size: 1rem;
  font-weight: 500;
  text-align: center;
  margin-bottom: 0.75rem;
}

.report-subtitle {
  font-size: 0.875rem;
  color: #666;
  margin: 0.75rem 0 0.5rem;
}

.report-radio {
  display: block;
  padding: 0.25rem 0;
}

.report-actions {
  display: flex;
  gap: 0.75rem;
  margin-top: 1rem;
}

.report-actions .van-button {
  flex: 1;
}
</style>


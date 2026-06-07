<template>
  <div class="profile-page">
    <van-nav-bar title="个人中心" fixed placeholder>
      <template #right>
        <van-icon
          v-if="userStore.token"
          name="setting-o"
          size="20"
          @click="handleLogout"
        />
      </template>
    </van-nav-bar>

    <!-- 用户信息 -->
    <div class="user-header" @click="goToProfileInfo">
      <AppImage
        :src="userStore.userInfo?.avatar"
        :is-avatar="true"
        round
        width="60"
        height="60"
        class="avatar"
      />
      <div class="user-info">
        <div class="username">{{ userStore.userInfo?.username || '未登录' }}</div>
        <div class="user-desc" v-if="userStore.userInfo?.userDesc">
          {{ userStore.userInfo.userDesc }}
        </div>
      </div>
      <van-icon name="arrow" />
    </div>

    <!-- 功能菜单 -->
    <van-cell-group inset>
      <van-cell title="我的收藏" is-link @click="$router.push('/collect')">
        <template #icon>
          <van-icon name="star-o" />
        </template>
      </van-cell>
      <van-cell title="历史浏览" is-link @click="$router.push('/browse')">
        <template #icon>
          <van-icon name="clock-o" />
        </template>
      </van-cell>
    </van-cell-group>

    <!-- 订单管理 -->
    <div class="order-section">
      <div class="section-title">订单管理</div>
      <van-grid :column-num="4" :border="false">
        <van-grid-item @click="$router.push('/orders/0')">
          <van-icon name="clock-o" size="24" />
          <span>待支付</span>
        </van-grid-item>
        <van-grid-item @click="$router.push('/orders/1')">
          <van-icon name="shop-o" size="24" />
          <span>我卖出的</span>
        </van-grid-item>
        <van-grid-item @click="$router.push('/orders/2')">
          <van-icon name="shopping-cart-o" size="24" />
          <span>我买到的</span>
        </van-grid-item>
        <van-grid-item @click="$router.push('/complaints')">
          <van-icon name="warning-o" size="24" />
          <span>投诉订单</span>
        </van-grid-item>
      </van-grid>
    </div>

    <!-- 我的相册 -->
    <div class="album-section">
      <div class="section-header">
        <span class="section-title">我的相册</span>
        <span class="more" @click="$router.push('/albums')">查看全部</span>
      </div>
      <div class="albums-list" v-if="albums.length > 0">
        <div
          v-for="album in albums.slice(0, 3)"
          :key="album.albumId"
          class="album-item"
          @click="$router.push(`/album/${album.albumId}`)"
        >
          <div class="album-name">{{ album.name }}</div>
          <div class="album-count">{{ album.picCount }} 张</div>
        </div>
      </div>
      <div v-else class="empty-albums">
        <van-empty description="还没有相册" />
      </div>
    </div>

    <!-- 动态 -->
    <div class="shared-images-section">
      <div class="section-title">动态</div>
      <div v-if="sharedImages.length === 0" class="empty">
        <van-empty description="还没有分享图片" />
      </div>
      <div v-else class="image-grid">
        <div
          v-for="item in sharedImages"
          :key="item.imageId"
          class="image-card"
        >
          <div class="image-thumb-wrapper">
            <AppImage :src="item.thumbUrl" fit="cover" lazy-load class="image-thumb" />
            <van-tag
              v-if="item.auditStatus !== undefined && item.auditStatus !== 1"
              :type="getAuditStatusType(item.auditStatus)"
              class="audit-status-tag"
            >
              {{ getAuditStatusText(item.auditStatus) }}
            </van-tag>
          </div>
          <div class="card-info">
            <div class="card-title">{{ item.title }}</div>
            
            <!-- 审核驳回原因 -->
            <div v-if="item.auditStatus === 2 && item.auditRemark" class="audit-remark">
              <van-icon name="warning-o" size="14" />
              <span>驳回原因：{{ item.auditRemark }}</span>
            </div>

            <div v-if="item.tags" class="card-tags">
              <van-tag
                v-for="tag in splitTags(item.tags)"
                :key="tag"
                size="small"
                type="primary"
                class="tag-item"
              >
                {{ tag }}
              </van-tag>
            </div>

            <div class="card-stats" v-if="item.viewCount !== undefined || item.collectCount !== undefined">
              <span v-if="item.viewCount !== undefined" class="stat-item">
                <van-icon name="eye-o" size="14" />
                {{ item.viewCount }}
              </span>
              <span v-if="item.collectCount !== undefined" class="stat-item">
                <van-icon name="star-o" size="14" />
                {{ item.collectCount }}
              </span>
            </div>

            <div class="card-footer">
              <div class="author-info">
                <AppImage
                  :src="userStore.userInfo?.avatar"
                  round
                  width="20"
                  height="20"
                  :is-avatar="true"
                  class="author-avatar"
                />
                <span class="author-name">{{ userStore.userInfo?.username || '我' }}</span>
              </div>
              <div class="price">
                <span v-if="item.price === 0" class="free">免费</span>
                <span v-else class="paid">¥{{ item.price.toFixed(2) }}</span>
              </div>
            </div>

            <div v-if="item.shareTime" class="share-time">
              {{ formatTime(item.shareTime) }}
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 登录按钮（未登录时在底部显示） -->
    <div class="action-buttons" v-if="!userStore.token">
      <van-button
        type="primary"
        block
        @click="$router.push('/login')"
      >
        登录
      </van-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getAlbumList } from '@/api/album'
import { getMySharedImages } from '@/api/image'
import type { Album } from '@/types/album'
import type { ImageItem } from '@/types/image'
import { showDialog } from 'vant'
import dayjs from 'dayjs'
import AppImage from '@/components/AppImage.vue'
import { splitTags } from '@/utils/image'

const router = useRouter()
const userStore = useUserStore()

const albums = ref<Album[]>([])
const sharedImages = ref<ImageItem[]>([])

const loadAlbums = async () => {
  try {
    const res = await getAlbumList()
    
    // 处理不同的响应数据结构
    let list: Album[] = []
    
    // 如果res本身就是数组
    if (Array.isArray(res)) {
      list = res
    }
    // 如果res有records属性（MyBatis-Plus分页格式）
    else if (res.records && Array.isArray(res.records)) {
      list = res.records
    }
    // 如果res有list属性
    else if (res.list && Array.isArray(res.list)) {
      list = res.list
    }
    // 如果res有data属性且data是数组
    else if (res.data && Array.isArray(res.data)) {
      list = res.data
    }
    else {
      console.warn('无法识别的相册列表数据结构:', res)
      list = []
    }
    
    albums.value = list
  } catch (error) {
    console.error('加载相册失败', error)
    albums.value = []
  }
}

const loadSharedImages = async () => {
  if (!userStore.token) return

  try {
    // 调用获取我分享的图片列表接口
    const res: any = await getMySharedImages({
      pageNum: 1,
      pageSize: 6
    })
    
    // 处理不同的响应数据结构
    let list: any[] = []
    
    // 优先检查 data.records（用户提供的接口返回格式）
    if (res && res.data && res.data.records && Array.isArray(res.data.records)) {
      list = res.data.records
    }
    // 如果res有records属性（MyBatis-Plus分页格式）
    else if (res && res.records && Array.isArray(res.records)) {
      list = res.records
    }
    // 如果res本身就是数组
    else if (Array.isArray(res)) {
      list = res
    }
    // 如果res有list属性
    else if (res && res.list && Array.isArray(res.list)) {
      list = res.list
    }
    // 如果res有data属性且data是数组
    else if (res && res.data && Array.isArray(res.data)) {
      list = res.data
    }
    // 如果res有data.list
    else if (res && res.data && res.data.list && Array.isArray(res.data.list)) {
      list = res.data.list
    }
    else {
      console.warn('无法识别的响应数据结构:', res)
      list = []
    }
    
    // 规范化字段，确保所有字段被正确保留
    const mapped: ImageItem[] = list.map((item: any) => ({
      ...item,
      thumbUrl: item.thumbUrl || item.originalUrl || '',
      title: item.title || '',
      tags: item.tags || '',
      price: item.price || 0,
      shareTime: item.shareTime || '',
      viewCount: item.viewCount !== undefined ? item.viewCount : 0,
      collectCount: item.collectCount !== undefined ? item.collectCount : 0,
      auditStatus: item.auditStatus !== undefined ? item.auditStatus : 0,
      auditRemark: item.auditRemark || ''
    }))
    
    sharedImages.value = mapped
  } catch (error) {
    console.error('加载动态失败', error)
    sharedImages.value = []
  }
}

const goToProfileInfo = () => {
  if (userStore.token) {
    router.push('/profile/info')
  } else {
    router.push('/login')
  }
}

const handleLogout = () => {
  showDialog({
    title: '退出登录',
    message: '确定要退出登录吗？',
    showCancelButton: true,
    cancelButtonText: '取消',
    confirmButtonText: '确定'
  }).then(() => {
    userStore.logout()
    router.push('/hall')
  })
}

const formatTime = (time: string) => {
  return dayjs(time).format('YYYY-MM-DD HH:mm')
}

// 获取审核状态文本
const getAuditStatusText = (status?: number) => {
  const map: Record<number, string> = {
    0: '待审核',
    1: '审核通过',
    2: '审核驳回'
  }
  return status !== undefined ? map[status] || '未知' : ''
}

// 获取审核状态标签类型
const getAuditStatusType = (status?: number): 'default' | 'primary' | 'success' | 'warning' | 'danger' => {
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

onMounted(async () => {
  if (userStore.token) {
    // 获取最新的用户信息
    try {
      await userStore.getUserInfoAction()
    } catch (error) {
      console.error('获取用户信息失败:', error)
      // 如果获取失败，可能是 token 过期，清除本地状态
      if (error && typeof error === 'object' && 'response' in error) {
        const response = (error as any).response
        if (response?.status === 401) {
          userStore.logout()
        }
      }
    }
    // 加载相册和分享图片
    loadAlbums()
    loadSharedImages()
  }
})
</script>

<style scoped>
.profile-page {
  min-height: 100vh;
  background-color: #f5f5f5;
  padding-bottom: 80px;
}

.user-header {
  display: flex;
  align-items: center;
  gap: 1rem;
  padding: 1.5rem;
  background-color: #fff;
  margin-bottom: 0.5rem;
}

.user-info {
  flex: 1;
}

.username {
  font-size: 1.125rem;
  font-weight: 500;
  color: #333;
  margin-bottom: 0.25rem;
}

.user-desc {
  font-size: 0.875rem;
  color: #666;
}

.order-section,
.album-section,
.shared-images-section {
  background-color: #fff;
  margin-top: 0.5rem;
  padding: 1rem;
}

.section-title {
  font-size: 1rem;
  font-weight: 500;
  margin-bottom: 1rem;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1rem;
}

.more {
  font-size: 0.875rem;
  color: #1989fa;
}

.albums-list {
  display: flex;
  gap: 0.5rem;
}

.album-item {
  flex: 1;
  padding: 1rem;
  background-color: #f5f5f5;
  border-radius: 0.5rem;
  text-align: center;
}

.album-name {
  font-size: 0.875rem;
  font-weight: 500;
  margin-bottom: 0.25rem;
}

.album-count {
  font-size: 0.75rem;
  color: #999;
}

.empty-albums,
.empty {
  padding: 2rem 0;
}

.image-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 0.5rem;
}

.image-card {
  background-color: #fff;
  border-radius: 0.5rem;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  display: flex;
  flex-direction: column;
  cursor: default;
}

.image-thumb-wrapper {
  position: relative;
  width: 100%;
  height: 200px;
}

.image-thumb {
  width: 100%;
  height: 200px;
  display: block;
}

.audit-status-tag {
  position: absolute;
  top: 0.5rem;
  right: 0.5rem;
  z-index: 1;
}

.card-info {
  padding: 0.75rem;
  background-color: #fff;
}

.card-title {
  font-size: 0.875rem;
  font-weight: 500;
  color: #333;
  margin-bottom: 0.5rem;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.audit-remark {
  display: flex;
  align-items: center;
  gap: 0.25rem;
  padding: 0.5rem;
  margin-bottom: 0.5rem;
  background-color: #fff2f0;
  border-left: 3px solid #ee0a24;
  border-radius: 0.25rem;
  font-size: 0.75rem;
  color: #ee0a24;
  line-height: 1.4;
}

.card-tags {
  margin-bottom: 0.5rem;
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.card-tags .tag-item {
  margin-right: 0;
}

.card-stats {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 0.5rem;
  font-size: 0.75rem;
  color: #666;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 0.25rem;
}

.tag-pill {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 999px;
  background-color: #1989fa;
  color: #fff;
  font-size: 12px;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 4px;
}

.author-avatar {
  flex-shrink: 0;
}

.author-name {
  font-size: 12px;
}

.price {
  font-size: 0.875rem;
  font-weight: 500;
}

.free {
  color: #07c160;
}

.paid {
  color: #ff6b35;
}

.share-time {
  margin-top: 0.25rem;
  font-size: 12px;
  color: #999;
}

.action-buttons {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 1rem;
  background-color: #fff;
  border-top: 1px solid #eee;
}
</style>


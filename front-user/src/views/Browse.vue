<template>
  <div class="browse-page">
    <van-nav-bar title="历史浏览" left-arrow @click-left="$router.back()" />

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多了"
        @load="onLoad"
      >
        <div v-if="imageList.length === 0 && !loading" class="empty">
          <van-empty description="还没有浏览记录" />
        </div>
        <div v-else class="image-grid">
          <div
            v-for="item in imageList"
            :key="item.imageId"
            class="image-card"
            @click="goToDetail(item.imageId)"
          >
            <AppImage :src="item.thumbUrl" fit="cover" class="image-thumb" />
            <div class="card-info">
              <div class="card-title">{{ item.title }}</div>

              <div class="card-footer">
                <div class="author-info">
                  <AppImage
                    :src="item.authorAvatar"
                    round
                    width="20"
                    height="20"
                    :is-avatar="true"
                    class="author-avatar"
                  />
                  <span class="author-name">{{ item.authorName }}</span>
                </div>
                <div class="price">
                  <span v-if="item.price === 0" class="free">免费</span>
                  <span v-else class="paid">¥{{ item.price.toFixed(2) }}</span>
                </div>
              </div>

              <div class="browse-time">
                浏览时间：{{ item.browseTime ? formatTime(item.browseTime) : '-' }}
              </div>
            </div>
          </div>
        </div>
      </van-list>
    </van-pull-refresh>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getBrowseList } from '@/api/browse'
import type { ImageItem } from '@/types/image'
import { showFailToast } from 'vant'
import AppImage from '@/components/AppImage.vue'
import dayjs from 'dayjs'

const router = useRouter()

const imageList = ref<ImageItem[]>([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
const pageNum = ref(1)
const pageSize = 20

const loadImages = async (isRefresh = false) => {
  if (isRefresh) {
    pageNum.value = 1
    imageList.value = []
  }

  loading.value = true
  try {
    const res: any = await getBrowseList({
      pageNum: pageNum.value,
      pageSize
    })

    console.log('历史浏览列表接口响应:', res)

    // 适配多种返回结构，优先 MyBatis-Plus 的 records
    let list: any[] = []

    if (Array.isArray(res)) {
      list = res
    } else if (res && res.records && Array.isArray(res.records)) {
      list = res.records
    } else if (res && res.list && Array.isArray(res.list)) {
      list = res.list
    } else if (res && res.data && Array.isArray(res.data)) {
      list = res.data
    } else if (res && res.data && res.data.list && Array.isArray(res.data.list)) {
      list = res.data.list
    } else if (res && res.data && res.data.records && Array.isArray(res.data.records)) {
      list = res.data.records
    } else {
      console.warn('无法识别的浏览记录数据结构:', res)
      list = []
    }

    // 规范化字段（后端 author 嵌套，保留 browseTime）
    const mapped: ImageItem[] = list.map((item: any) => ({
      ...item,
      imageId: item.imageId,
      thumbUrl: item.thumbUrl || item.originalUrl || '',
      title: item.title || '',
      price: item.price || 0,
      browseTime: item.browseTime || '',
      authorName: item.authorName || item.author?.username || '',
      authorAvatar: item.authorAvatar || item.author?.avatar || ''
    }))

    if (isRefresh) {
      imageList.value = mapped
    } else {
      imageList.value.push(...mapped)
    }

    if (list.length < pageSize) {
      finished.value = true
    } else {
      pageNum.value++
    }
  } catch (error) {
    console.error('加载浏览记录失败', error)
    showFailToast('加载浏览记录失败')
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

const onLoad = () => {
  loadImages()
}

const onRefresh = () => {
  finished.value = false
  loadImages(true)
}

const goToDetail = (imageId: number) => {
  router.push(`/image/${imageId}`)
}

const formatTime = (time: string) => {
  return dayjs(time).format('YYYY-MM-DD HH:mm')
}

onMounted(() => {
  loadImages(true)
})
</script>

<style scoped>
.browse-page {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.empty {
  padding: 4rem 0;
}

.image-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 0.5rem;
  padding: 0.5rem;
}

.image-card {
  background-color: #fff;
  border-radius: 0.5rem;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  display: flex;
  flex-direction: column;
}

.image-thumb {
  width: 100%;
  height: 200px;
  display: block;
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

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 0.25rem;
}

.author-avatar {
  flex-shrink: 0;
}

.author-name {
  font-size: 0.75rem;
  color: #666;
}

.price {
  font-size: 0.875rem;
  font-weight: 500;
}

.browse-time {
  margin-top: 0.25rem;
  font-size: 12px;
  color: #999;
}

.free {
  color: #07c160;
}

.paid {
  color: #ff6b35;
}
</style>


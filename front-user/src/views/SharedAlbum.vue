<template>
  <div class="shared-album-page">
    <van-nav-bar title="已分享" left-arrow @click-left="$router.back()" />

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多了"
        @load="onLoad"
      >
        <div v-if="imageList.length === 0 && !loading" class="empty">
          <van-empty description="还没有已分享的图片" />
        </div>
        <div v-else class="image-grid">
          <div
            v-for="item in imageList"
            :key="item.imageId"
            class="image-card"
            @click="goToDetail(item.imageId)"
          >
            <div class="image-thumb-wrapper">
              <AppImage :src="item.thumbUrl" fit="cover" lazy-load class="image-thumb" />
            </div>
            <div class="card-info">
              <div class="card-title">{{ item.title }}</div>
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
              <div class="card-footer">
                <div class="price">
                  <span v-if="item.price === 0" class="free">免费</span>
                  <span v-else class="paid">¥{{ item.price.toFixed(2) }}</span>
                </div>
                <div class="stats">
                  <span v-if="item.viewCount !== undefined" class="stat-item">
                    <van-icon name="eye-o" size="14" />
                    {{ item.viewCount }}
                  </span>
                  <span v-if="item.collectCount !== undefined" class="stat-item">
                    <van-icon name="star-o" size="14" />
                    {{ item.collectCount }}
                  </span>
                </div>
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
import { getMySharedImages } from '@/api/image'
import type { ImageItem } from '@/types/image'
import { showFailToast } from 'vant'
import AppImage from '@/components/AppImage.vue'
import { splitTags } from '@/utils/image'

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
    finished.value = false
  }

  if (finished.value && !isRefresh) {
    loading.value = false
    return
  }

  loading.value = true
  try {
    const res: any = await getMySharedImages({
      auditStatus: 1, // 只获取审核通过的图片
      pageNum: pageNum.value,
      pageSize
    })

    let list: ImageItem[] = []
    
    // 处理不同的响应数据结构
    if (res && res.data && res.data.records && Array.isArray(res.data.records)) {
      list = res.data.records
    } else if (res && res.records && Array.isArray(res.records)) {
      list = res.records
    } else if (Array.isArray(res)) {
      list = res
    } else if (res && res.list && Array.isArray(res.list)) {
      list = res.list
    } else if (res && res.data && Array.isArray(res.data)) {
      list = res.data
    } else if (res && res.data && res.data.list && Array.isArray(res.data.list)) {
      list = res.data.list
    }

    if (isRefresh) {
      imageList.value = list
    } else {
      const existingIds = new Set(imageList.value.map(img => img.imageId))
      const newList = list.filter(img => !existingIds.has(img.imageId))
      imageList.value.push(...newList)
    }

    if (list.length === 0 || list.length < pageSize) {
      finished.value = true
    } else {
      pageNum.value++
    }
  } catch (error: any) {
    console.error('加载已分享图片失败:', error)
    showFailToast(error?.message || '加载已分享图片失败')
    finished.value = true
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

const onLoad = () => {
  if (finished.value || loading.value) {
    return
  }
  loadImages()
}

const onRefresh = () => {
  finished.value = false
  loadImages(true)
}

const goToDetail = (imageId: number) => {
  router.push(`/image/edit/${imageId}`)
}

onMounted(() => {
  loadImages(true)
})
</script>

<style scoped>
.shared-album-page {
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
  cursor: pointer;
  user-select: none;
}

.image-thumb-wrapper {
  width: 100%;
  height: 200px;
  overflow: hidden;
  background-color: #f5f5f5;
}

.image-thumb {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.card-info {
  padding: 0.75rem;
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

.card-tags {
  margin-bottom: 0.5rem;
  display: flex;
  flex-wrap: wrap;
  gap: 0.25rem;
}

.tag-item {
  margin-right: 0.25rem;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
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

.stats {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  font-size: 0.75rem;
  color: #666;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 0.25rem;
}
</style>


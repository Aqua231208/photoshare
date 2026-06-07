<template>
  <div class="collect-page">
    <van-nav-bar title="我的收藏" left-arrow @click-left="$router.back()" />

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多了"
        @load="onLoad"
      >
        <div v-if="imageList.length === 0 && !loading" class="empty">
          <van-empty description="还没有收藏" />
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

              <div v-if="item.tags" class="card-tags">
                <span class="tag-pill">{{ item.tags }}</span>
              </div>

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

              <div class="collect-time">
                收藏时间：{{ item.collectTime ? formatTime(item.collectTime) : '-' }}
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
import { getCollectList } from '@/api/collect'
import { showFailToast } from 'vant'
import dayjs from 'dayjs'
import AppImage from '@/components/AppImage.vue'

const router = useRouter()

const imageList = ref<any[]>([])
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
    const res: any = await getCollectList({
      pageNum: pageNum.value,
      pageSize
    })

    console.log('收藏列表接口响应:', res)

    // 适配多种返回结构
    // request.ts 拦截器在 code === 200 时返回 data，所以 res 就是 { records: [...], total: 0, ... }
    let list: any[] = []

    // 如果 res 本身就是数组
    if (Array.isArray(res)) {
      list = res
      console.log('使用数组格式，数量:', list.length)
    }
    // MyBatis-Plus 分页：records（最优先，因为接口返回的就是这种格式）
    else if (res && res.records && Array.isArray(res.records)) {
      list = res.records
      console.log('使用 records 格式，数量:', list.length)
    }
    // 通用 list 字段
    else if (res && res.list && Array.isArray(res.list)) {
      list = res.list
      console.log('使用 list 格式，数量:', list.length)
    }
    // data 为数组（如果拦截器没有处理）
    else if (res && res.data && Array.isArray(res.data)) {
      list = res.data
      console.log('使用 data 数组格式，数量:', list.length)
    }
    // data.list（如果拦截器没有处理）
    else if (res && res.data && res.data.list && Array.isArray(res.data.list)) {
      list = res.data.list
      console.log('使用 data.list 格式，数量:', list.length)
    }
    // data.records（如果拦截器没有处理）
    else if (res && res.data && res.data.records && Array.isArray(res.data.records)) {
      list = res.data.records
      console.log('使用 data.records 格式，数量:', list.length)
    } else {
      console.warn('无法识别的收藏列表数据结构:', res)
      console.warn('res 的键:', Object.keys(res || {}))
      list = []
    }

    // 规范化字段（后端 author 嵌套，保留 collectTime、tags）
    const mapped: any[] = list.map((item: any) => {
      const mappedItem = {
        ...item,
        imageId: item.imageId,
        thumbUrl: item.thumbUrl || item.originalUrl || '',
        title: item.title || '',
        price: item.price || 0,
        tags: item.tags || '',
        collectTime: item.collectTime || '', // 保留收藏时间
        authorName: item.authorName || item.author?.username || '',
        authorAvatar: item.authorAvatar || item.author?.avatar || ''
      }
      console.log('映射后的项:', mappedItem)
      return mappedItem
    })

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
    console.error('加载收藏列表失败', error)
    showFailToast('加载收藏列表失败')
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
.collect-page {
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

.card-tags {
  margin-bottom: 0.5rem;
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

.collect-time {
  margin-top: 0.25rem;
  font-size: 12px;
  color: #999;
}
</style>


<template>
  <div class="hall-page">
    <van-nav-bar title="分享大厅" fixed placeholder />

    <!-- 搜索栏（带自动补全） -->
    <div class="search-wrapper">
      <van-search
        v-model="searchKeyword"
        placeholder="搜索图片、标签"
        @search="onSearch"
        @clear="onClear"
        @update:model-value="onKeywordChange"
        class="search-bar"
      />
      <!-- 搜索建议列表 -->
      <div v-if="suggestions.length > 0 && searchKeyword" class="suggestions-dropdown">
        <div
          v-for="(s, index) in suggestions"
          :key="index"
          class="suggestion-item"
          @click="selectSuggestion(s)"
          v-html="highlightMatch(s)"
        />
      </div>
    </div>

    <!-- 筛选栏 -->
    <div class="filter-bar">
      <van-dropdown-menu>
        <van-dropdown-item
          v-model="filters.isFree"
          :options="freeOptions"
          :title="priceTitle"
          @change="onFilterChange"
        />
        <van-dropdown-item
          v-model="filters.sortType"
          :options="sortOptions"
          :title="sortTitle"
          @change="onFilterChange"
        />
      </van-dropdown-menu>
    </div>

    <!-- 图片列表 -->
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多了"
        @load="onLoad"
      >
        <div v-if="searchResultHint" class="search-hint">
          搜索 "<em>{{ searchKeyword }}</em>" 找到 {{ totalCount }} 个结果
        </div>
        <div v-if="imageList.length === 0 && !loading" class="empty-state">
          <van-empty description="暂无图片" />
        </div>
        <div v-else class="image-grid">
          <div
            v-for="item in imageList"
            :key="item.imageId"
            class="image-card"
            @click.stop="goToDetail(item.imageId)"
          >
            <div class="image-thumb-wrapper">
              <AppImage
                :src="item.thumbUrl"
                fit="cover"
                :lazy-load="false"
                class="image-thumb"
              />
            </div>
            <div class="card-info">
              <div class="card-title" v-html="item._highlightTitle || item.title" />
              <div class="card-tags" v-if="item.tags">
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
            </div>
          </div>
        </div>
      </van-list>
    </van-pull-refresh>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getImageList, searchImages, getSuggestions } from '@/api/image'
import type { ImageItem } from '@/types/image'
import { showFailToast } from 'vant'
import AppImage from '@/components/AppImage.vue'
import { splitTags } from '@/utils/image'

interface ImageItemEx extends ImageItem {
  _highlightTitle?: string
}

const router = useRouter()
const route = useRoute()

const searchKeyword = ref('')
const imageList = ref<ImageItemEx[]>([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
const pageNum = ref(1)
const pageSize = 20
const useEsSearch = ref(false)
const totalCount = ref(0)
const searchResultHint = ref(false)

// 搜索建议
const suggestions = ref<string[]>([])
let suggestTimer: number | null = null

const initFiltersFromQuery = () => {
  const isFree = route.query.isFree
  const sortType = route.query.sortType
  const keyword = route.query.keyword
  if (isFree !== undefined) filters.isFree = Number(isFree)
  if (sortType !== undefined) filters.sortType = Number(sortType)
  if (keyword !== undefined) {
    searchKeyword.value = String(keyword)
    useEsSearch.value = true
  }
}

const filters = reactive({
  isFree: 0,
  sortType: 1
})

initFiltersFromQuery()

const freeOptions = [
  { text: '全部', value: 0 },
  { text: '免费', value: 1 },
  { text: '收费', value: 2 }
]
const sortOptions = [
  { text: '最新上传', value: 1 },
  { text: '最热收藏', value: 2 },
  { text: '最热浏览', value: 3 }
]

const priceTitle = computed(() => freeOptions.find(o => o.value === filters.isFree)?.text || '价格')
const sortTitle = computed(() => sortOptions.find(o => o.value === filters.sortType)?.text || '排序')

// 搜索建议（防抖 300ms）
const onKeywordChange = (val: string) => {
  if (suggestTimer) clearTimeout(suggestTimer)
  if (!val || val.trim().length < 1) {
    suggestions.value = []
    return
  }
  suggestTimer = window.setTimeout(async () => {
    try {
      const res = await getSuggestions(val.trim(), 5)
      suggestions.value = Array.isArray(res) ? res : (res as any)?.data || []
    } catch {
      suggestions.value = []
    }
  }, 300)
}

const selectSuggestion = (text: string) => {
  searchKeyword.value = text
  suggestions.value = []
  useEsSearch.value = true
  searchResultHint.value = true
  updateRouteQuery()
  finished.value = false
  loadImages(true)
}

const highlightMatch = (text: string) => {
  if (!searchKeyword.value) return text
  const escaped = searchKeyword.value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  return text.replace(new RegExp(`(${escaped})`, 'gi'), '<em>$1</em>')
}

const loadImages = async (isRefresh = false) => {
  if (isRefresh) {
    pageNum.value = 1
    imageList.value = []
    totalCount.value = 0
  }

  loading.value = true
  try {
    const params = {
      keyword: searchKeyword.value || undefined,
      isFree: filters.isFree || undefined,
      sortType: filters.sortType,
      pageNum: pageNum.value,
      pageSize
    }

    // 有关键词时使用 ES 搜索，否则使用 MySQL 分页
    if (useEsSearch.value && searchKeyword.value) {
      const res = await searchImages(params)
      const list = Array.isArray(res?.list) ? res.list : []
      totalCount.value = res?.total || 0
      if (isRefresh) imageList.value = list
      else imageList.value.push(...list)
      if (list.length < pageSize) finished.value = true
      else pageNum.value++
    } else {
      const res = await getImageList(params)
      let list: ImageItemEx[] = []
      if (res?.records && Array.isArray(res.records)) list = res.records
      else if (Array.isArray(res)) list = res
      else if (res?.list && Array.isArray(res.list)) list = res.list
      else if (res?.data && Array.isArray(res.data)) list = res.data
      if (isRefresh) imageList.value = list
      else imageList.value.push(...list)
      if (list.length < pageSize) finished.value = true
      else pageNum.value++
    }
  } catch (error: any) {
    if (!refreshing.value) showFailToast(error?.message || '加载失败')
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

const onLoad = () => loadImages()
const onRefresh = () => { finished.value = false; loadImages(true) }

const onSearch = () => {
  suggestions.value = []
  useEsSearch.value = !!searchKeyword.value
  searchResultHint.value = !!searchKeyword.value
  updateRouteQuery()
  finished.value = false
  loadImages(true)
}

const onClear = () => {
  suggestions.value = []
  useEsSearch.value = false
  searchResultHint.value = false
  searchKeyword.value = ''
  updateRouteQuery()
  finished.value = false
  loadImages(true)
}

const updateRouteQuery = () => {
  const query: any = {}
  if (filters.isFree !== 0) query.isFree = filters.isFree
  if (filters.sortType !== 1) query.sortType = filters.sortType
  if (searchKeyword.value) query.keyword = searchKeyword.value
  router.replace({ path: route.path, query: Object.keys(query).length > 0 ? query : {} }).catch(() => {})
}

// 筛选条件变化：只通过 watch 触发，避免与 @change 事件重复
const onFilterChange = () => {
  updateRouteQuery()
  finished.value = false
  loadImages(true)
}

const goToDetail = (imageId: number) => {
  if (!imageId) return
  updateRouteQuery()
  router.push(`/image/${imageId}`).catch(() => showFailToast('跳转失败'))
}

onMounted(() => { initFiltersFromQuery(); loadImages(true) })
</script>

<style scoped>
.hall-page {
  min-height: 100vh;
  background-color: #f5f5f5;
}
.search-wrapper {
  position: relative;
}
.search-bar {
  padding: 0.5rem 0;
  background-color: #fff;
}
.suggestions-dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  z-index: 100;
  background: #fff;
  border-top: 1px solid #eee;
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
  max-height: 240px;
  overflow-y: auto;
}
.suggestion-item {
  padding: 0.75rem 1rem;
  font-size: 0.875rem;
  color: #333;
  border-bottom: 1px solid #f5f5f5;
  cursor: pointer;
}
.suggestion-item:active {
  background-color: #f7f8fa;
}
.suggestion-item :deep(em) {
  color: #1989fa;
  font-style: normal;
}
.search-hint {
  padding: 0.5rem 1rem;
  font-size: 0.75rem;
  color: #999;
}
.search-hint em {
  color: #1989fa;
  font-style: normal;
}
.filter-bar {
  background-color: #fff;
  margin-bottom: 0.5rem;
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
}
.image-thumb-wrapper {
  width: 100%;
  height: 200px;
  overflow: hidden;
  background-color: #f5f5f5;
  display: flex;
  align-items: center;
  justify-content: center;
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
.card-title :deep(em) {
  color: #ee0a24;
  font-style: normal;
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
.free {
  color: #07c160;
}
.paid {
  color: #ff6b35;
}
.empty-state {
  padding: 4rem 0;
  text-align: center;
}
</style>

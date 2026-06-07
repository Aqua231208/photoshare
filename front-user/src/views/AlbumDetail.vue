<template>
  <div class="album-detail-page">
    <van-nav-bar :title="albumName" left-arrow @click-left="$router.back()" fixed placeholder>
      <template #right>
        <van-icon name="edit" size="18" style="margin-right: 0.5rem" @click="openEditDialog" />
        <van-icon name="plus" size="20" @click="goToUpload" />
      </template>
    </van-nav-bar>

    <!-- 搜索栏 -->
    <van-search
      v-model="searchKeyword"
      placeholder="搜索图片、标签"
      @search="onSearch"
      @clear="onClear"
      class="search-bar"
    />

    <!-- 图片列表 -->
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多了"
        @load="onLoad"
      >
        <div v-if="imageList.length === 0 && !loading" class="empty-state">
          <van-empty description="暂无图片" />
        </div>
        <div v-else class="image-grid">
          <div
            v-for="item in imageList"
            :key="item.imageId"
            class="image-card"
            @click="goToDetail(item.imageId)"
          >
            <AppImage
              :src="item.thumbUrl"
              fit="cover"
              :lazy-load="false"
              class="image-thumb"
            />
            <div class="card-info">
              <div class="card-title">{{ item.title }}</div>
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
              <div class="card-footer">
                <van-tag v-if="item.isShare === 1" size="mini" type="success">已分享</van-tag>
                <span class="price">
                  <span v-if="item.price === 0" class="free">免费</span>
                  <span v-else class="paid">¥{{ item.price.toFixed(2) }}</span>
                </span>
              </div>
            </div>
          </div>
        </div>
      </van-list>
    </van-pull-refresh>

    <!-- 编辑相册对话框 -->
    <van-dialog
      v-model:show="showEditDialog"
      title="编辑相册"
      show-cancel-button
      @confirm="updateAlbumHandler"
    >
      <van-form>
        <van-cell-group inset>
          <van-field
            v-model="editAlbum.name"
            label="相册名称"
            placeholder="请输入相册名称（2-50位）"
            :rules="[{ required: true, message: '请输入相册名称' }]"
          />
          <van-field
            v-model="editAlbum.desc"
            label="相册描述"
            placeholder="请输入相册描述（可选）"
            type="textarea"
            rows="3"
          />
          <van-field
            :model-value="getPrivacyText(editAlbum.privacy)"
            label="隐私设置"
            placeholder="请选择"
            readonly
            is-link
            @click="showPrivacyPicker = true"
          />
        </van-cell-group>
      </van-form>
    </van-dialog>

    <van-popup v-model:show="showPrivacyPicker" position="bottom">
      <van-picker
        :columns="privacyOptions"
        @confirm="onConfirmPrivacy"
        @cancel="showPrivacyPicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getAlbumImageList, getAlbumList, updateAlbum as updateAlbumApi } from '@/api/album'
import type { ImageItem, ImageListResponse } from '@/types/image'
import { showFailToast, showSuccessToast } from 'vant'
import AppImage from '@/components/AppImage.vue'
import { splitTags } from '@/utils/image'

const route = useRoute()
const router = useRouter()

const albumId = Number(route.params.id)
const albumName = ref('相册')
const searchKeyword = ref('')
const imageList = ref<ImageItem[]>([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
const pageNum = ref(1)
const pageSize = 20
const showEditDialog = ref(false)
const showPrivacyPicker = ref(false)

const editAlbum = reactive({
  albumId: 0,
  name: '',
  desc: '',
  privacy: 0
})

const privacyOptions = [
  { text: '公开', value: 0 },
  { text: '仅自己可见', value: 1 }
]

const getPrivacyText = (privacy: number) => {
  return privacyOptions.find(opt => opt.value === privacy)?.text || '公开'
}

const loadImages = async (isRefresh = false) => {
  if (isRefresh) {
    pageNum.value = 1
    imageList.value = []
  }

  loading.value = true
  try {
    const res = await getAlbumImageList({
      albumId,
      keyword: searchKeyword.value || undefined,
      pageNum: pageNum.value,
      pageSize
    })

    let list: ImageItem[] = []

    if ((res as ImageListResponse).records && Array.isArray((res as ImageListResponse).records)) {
      list = (res as ImageListResponse).records
    } else if ((res as ImageListResponse).list && Array.isArray((res as ImageListResponse).list)) {
      list = (res as ImageListResponse).list
    } else if (Array.isArray(res)) {
      list = res
    } else if ((res as any).data && Array.isArray((res as any).data)) {
      list = (res as any).data
    } else if ((res as any).data && Array.isArray((res as any).data.list)) {
      list = (res as any).data.list
    } else if ((res as any).data && Array.isArray((res as any).data.records)) {
      list = (res as any).data.records
    } else {
      console.warn('无法识别的相册图片列表数据结构:', res)
      list = []
    }

    if (isRefresh) {
      imageList.value = list
    } else {
      imageList.value.push(...list)
    }

    if (list.length < pageSize) {
      finished.value = true
    } else {
      pageNum.value++
    }
  } catch (error) {
    showFailToast('加载图片列表失败')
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

const onSearch = () => {
  finished.value = false
  loadImages(true)
}

const onClear = () => {
  finished.value = false
  loadImages(true)
}

const goToDetail = (imageId: number) => {
  router.push(`/image/${imageId}?albumId=${albumId}`)
}

const goToUpload = () => {
  router.push(`/upload?albumId=${albumId}`)
}

const loadAlbumInfo = async () => {
  try {
    const albums = await getAlbumList()
    const album = albums.find(a => a.albumId === albumId)
    if (album) {
      albumName.value = album.name
      editAlbum.albumId = album.albumId
      editAlbum.name = album.name
      editAlbum.desc = album.desc || ''
      editAlbum.privacy = album.privacy
    }
  } catch (error) {
    console.error('加载相册信息失败', error)
  }
}

const openEditDialog = () => {
  loadAlbumInfo()
  showEditDialog.value = true
}

const onConfirmPrivacy = ({ selectedOptions }: any) => {
  editAlbum.privacy = selectedOptions[0].value
  showPrivacyPicker.value = false
}

const updateAlbumHandler = async () => {
  if (!editAlbum.name.trim()) {
    showFailToast('请输入相册名称')
    return
  }

  try {
    await updateAlbumApi({
      albumId: editAlbum.albumId,
      name: editAlbum.name,
      desc: editAlbum.desc || undefined,
      privacy: editAlbum.privacy
    })
    showSuccessToast('更新成功')
    showEditDialog.value = false
    // 重新加载相册信息以更新标题
    await loadAlbumInfo()
  } catch (error) {
    showFailToast('更新失败')
  }
}

onMounted(() => {
  loadAlbumInfo()
  loadImages(true)
})
</script>

<style scoped>
.album-detail-page {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.search-bar {
  padding: 0.5rem 0;
  background-color: #fff;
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
}

.image-thumb {
  width: 100%;
  height: 200px;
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

.empty-state {
  padding: 4rem 0;
  text-align: center;
}
</style>


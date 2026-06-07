<template>
  <div class="upload-page">
    <van-nav-bar title="上传图片" left-arrow @click-left="$router.back()" />

    <van-form @submit="onSubmit">
      <van-cell-group inset>
        <van-field label="选择相册" readonly is-link @click="showAlbumPicker = true">
          <template #input>
            <span v-if="selectedAlbum">{{ selectedAlbum.name }}</span>
            <span v-else style="color: #999">请选择相册</span>
          </template>
        </van-field>
        <van-field
          v-model="form.title"
          label="图片标题"
          placeholder="请输入图片标题（2-100位）"
          :rules="[{ required: true, message: '请输入图片标题' }]"
        />
        <van-field
          v-model="form.desc"
          label="图片描述"
          placeholder="请输入图片描述（可选）"
          type="textarea"
          rows="3"
        />
        <van-field
          v-model="form.tags"
          label="标签"
          placeholder="请输入标签，用中文或英文逗号分隔（最多5个）"
          :rules="[{ message: '多个标签请用中文逗号（，）或英文逗号（,）分隔' }]"
        />
        <van-field
          v-model="form.price"
          label="价格"
          placeholder="请输入价格（0为免费，≥0.1元）"
          type="number"
          :rules="[{ required: true, message: '请输入价格' }]"
        />
        <van-field label="分享到大厅">
          <template #input>
            <van-switch v-model="form.isShare" />
          </template>
        </van-field>
      </van-cell-group>

      <!-- 图片上传 -->
      <div class="upload-section">
        <van-uploader
          v-model="fileList"
          :max-count="1"
          :max-size="20 * 1024 * 1024"
          :after-read="afterRead"
          :before-delete="beforeDelete"
          accept="image/*"
        >
          <template #preview-cover="{ file }">
            <div class="preview-cover">
              <van-icon name="eye-o" />
            </div>
          </template>
        </van-uploader>
      </div>

      <div class="submit-btn">
        <van-button round block type="primary" native-type="submit" :loading="loading">
          上传
        </van-button>
      </div>
    </van-form>

    <!-- 相册选择器 -->
    <van-popup v-model:show="showAlbumPicker" position="bottom">
      <van-picker
        :columns="albumOptions"
        @confirm="onConfirmAlbum"
        @cancel="showAlbumPicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getAlbumList } from '@/api/album'
import { uploadImage } from '@/api/image'
import type { Album } from '@/types/album'
import { showSuccessToast, showFailToast, showLoadingToast, closeToast } from 'vant'

const route = useRoute()
const router = useRouter()

const fileList = ref<any[]>([])
const selectedAlbum = ref<Album | null>(null)
const albums = ref<Album[]>([])
const showAlbumPicker = ref(false)
const loading = ref(false)

const form = reactive({
  title: '',
  desc: '',
  tags: '',
  price: 0,
  isShare: false
})

const albumOptions = computed(() => {
  return albums.value.map(album => ({ text: album.name, value: album.albumId }))
})

const loadAlbums = async () => {
  try {
    const res = await getAlbumList()
    albums.value = res
    // 如果有URL参数指定相册
    const albumId = route.query.albumId
    if (albumId) {
      const album = res.find(a => a.albumId === Number(albumId))
      if (album) {
        selectedAlbum.value = album
      }
    }
  } catch (error) {
    showFailToast('加载相册列表失败')
  }
}

const afterRead = (file: any) => {
  // 文件读取完成
}

const beforeDelete = () => {
  return true
}

const onConfirmAlbum = ({ selectedOptions }: any) => {
  const albumId = selectedOptions[0].value
  const album = albums.value.find(a => a.albumId === albumId)
  if (album) {
    selectedAlbum.value = album
  }
  showAlbumPicker.value = false
}

const onSubmit = async () => {
  if (!selectedAlbum.value) {
    showFailToast('请选择相册')
    return
  }

  if (fileList.value.length === 0) {
    showFailToast('请选择图片')
    return
  }

  if (!form.title.trim()) {
    showFailToast('请输入图片标题')
    return
  }

  if (form.price < 0) {
    showFailToast('价格不能为负数')
    return
  }

  loading.value = true
  showLoadingToast('上传中...')
  try {
    await uploadImage({
      imageFile: fileList.value[0].file,
      albumId: selectedAlbum.value.albumId,
      title: form.title,
      desc: form.desc || undefined,
      tags: form.tags || undefined,
      price: form.price,
      isShare: form.isShare ? 1 : 0
    })
    showSuccessToast('上传成功，等待审核')
    router.back()
  } catch (error) {
    showFailToast('上传失败')
  } finally {
    loading.value = false
    closeToast()
  }
}

onMounted(() => {
  loadAlbums()
})
</script>

<style scoped>
.upload-page {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.upload-section {
  padding: 1rem;
  background-color: #fff;
  margin: 0.5rem 0;
}

.submit-btn {
  padding: 1rem;
}
</style>


<template>
  <div class="image-edit-page">
    <van-nav-bar :title="isAlbumMode ? '编辑相册图片' : '编辑图片'" left-arrow @click-left="$router.back()" />

    <div v-if="imageDetail" class="edit-content">
      <!-- 图片预览 -->
      <div class="image-preview">
        <AppImage :src="imageDetail.thumbUrl || imageDetail.originalUrl" fit="contain" />
      </div>

      <van-form @submit="onSubmit">
        <van-cell-group inset>
          <van-field
            v-model="form.title"
            label="图片标题"
            placeholder="请输入图片标题"
            required
          />
          <van-field
            v-model="form.desc"
            label="图片描述"
            placeholder="请输入图片描述"
            type="textarea"
            rows="3"
          />
          <van-field
            v-model="form.tags"
            label="标签"
            placeholder="请输入标签，用中文或英文逗号分隔"
            :rules="[{ message: '多个标签请用中文逗号（，）或英文逗号（,）分隔' }]"
          />
          <van-field
            v-model.number="form.price"
            label="价格"
            placeholder="请输入价格（0为免费）"
            type="number"
          />
          <van-field label="分享到大厅">
            <template #input>
              <van-switch v-model="form.isShare" />
            </template>
          </van-field>
        </van-cell-group>

        <div class="submit-btn">
          <van-button round block type="primary" native-type="submit" :loading="loading">
            保存
          </van-button>
        </div>
      </van-form>
    </div>

    <van-loading v-else class="loading" />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getImageDetail, updateImage } from '@/api/image'
import { getAlbumImageDetail } from '@/api/album'
import type { ImageDetail } from '@/types/image'
import { showSuccessToast, showFailToast } from 'vant'
import AppImage from '@/components/AppImage.vue'

const route = useRoute()
const router = useRouter()

const imageId = Number(route.params.id)
const albumId = computed(() => {
  const id = route.query.albumId
  if (!id) return undefined
  const num = Number(id)
  return Number.isNaN(num) ? undefined : num
})
const isAlbumMode = computed(() => !!albumId.value)

const imageDetail = ref<ImageDetail | null>(null)
const loading = ref(false)

// 保存原始数据，用于比较是否有修改
const originalData = ref<{
  title: string
  desc: string
  tags: string
  price: number
  isShare: boolean
} | null>(null)

const form = reactive({
  title: '',
  desc: '',
  tags: '',
  price: 0,
  isShare: false
})

const loadImageDetail = async () => {
  try {
    // 优先使用相册图片详情接口（如果是从相册进入或从已分享相册进入）
    // 因为相册图片详情接口会返回 isShare 和 auditStatus 字段
    let res: any
    if (isAlbumMode.value) {
      res = await getAlbumImageDetail(imageId)
    } else {
      // 如果不是从相册进入，先尝试使用相册图片详情接口（可能包含更多字段）
      // 如果失败，再使用大厅图片详情接口
      try {
        res = await getAlbumImageDetail(imageId)
      } catch {
        res = await getImageDetail(imageId)
      }
    }

    imageDetail.value = res
    
    // 处理分享状态：
    // 1. 如果图片已通过审核（auditStatus === 1），说明已经分享，设置为 true
    // 2. 否则根据 isShare 字段判断（可能是 0/1 或 true/false）
    let isShareValue = false
    if (res.auditStatus === 1) {
      isShareValue = true
    } else if (res.isShare !== undefined) {
      isShareValue = res.isShare === 1 || res.isShare === true
    }
    
    // 设置表单数据
    form.title = res.title
    form.desc = res.desc || ''
    form.tags = res.tags || ''
    form.price = res.price
    form.isShare = isShareValue
    
    // 保存原始数据
    originalData.value = {
      title: res.title,
      desc: res.desc || '',
      tags: res.tags || '',
      price: res.price,
      isShare: isShareValue
    }
  } catch (error) {
    showFailToast('加载图片详情失败')
  }
}

// 检查是否有修改
const hasChanges = () => {
  if (!originalData.value) return true
  
  return (
    form.title !== originalData.value.title ||
    form.desc !== originalData.value.desc ||
    form.tags !== originalData.value.tags ||
    form.price !== originalData.value.price ||
    form.isShare !== originalData.value.isShare
  )
}

const onSubmit = async () => {
  if (!form.title.trim()) {
    showFailToast('请填写图片标题')
    return
  }
  if (form.price < 0) {
    showFailToast('价格不能为负数')
    return
  }

  // 如果没有修改，直接返回，不调用更新接口
  // 这样可以避免图片被重新设置为待审核状态
  if (!hasChanges()) {
    showSuccessToast('没有修改')
    router.back()
    return
  }

  loading.value = true
  try {
    await updateImage({
      imageId,
      title: form.title,
      desc: form.desc || undefined,
      tags: form.tags || undefined,
      price: form.price,
      isShare: form.isShare ? 1 : 0
    })
    showSuccessToast('保存成功')
    router.back()
  } catch (error) {
    showFailToast('保存失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadImageDetail()
})
</script>

<style scoped>
.image-edit-page {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.edit-content {
  padding-bottom: 1rem;
}

.image-preview {
  width: 100%;
  height: 300px;
  background-color: #000;
  display: flex;
  justify-content: center;
  align-items: center;
  margin-bottom: 0.5rem;
}

.submit-btn {
  padding: 1rem;
}

.loading {
  display: flex;
  justify-content: center;
  padding: 4rem 0;
}
</style>


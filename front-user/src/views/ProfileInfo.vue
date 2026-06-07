<template>
  <div class="profile-info-page">
    <van-nav-bar title="个人信息" left-arrow @click-left="$router.back()" />

    <van-form @submit="onSubmit">
      <van-cell-group inset>
        <van-cell title="头像">
          <template #value>
            <van-uploader
              v-model="fileList"
              :max-count="1"
              :max-size="2 * 1024 * 1024"
              :after-read="afterRead"
              :before-delete="beforeDelete"
              accept="image/*"
            >
              <template #preview-cover>
                <div class="preview-cover">
                  <van-icon name="eye-o" />
                </div>
              </template>
            </van-uploader>
          </template>
        </van-cell>
        <van-field
          v-model="form.username"
          label="用户名"
          placeholder="请输入用户名"
        />
        <van-field
          v-model="form.userDesc"
          label="个人简介"
          placeholder="请输入个人简介"
          type="textarea"
          rows="3"
        />
        <van-field
          v-model="form.email"
          label="邮箱"
          placeholder="请输入邮箱"
        />
        <van-cell title="手机号" :value="userStore.userInfo?.phone" />
        <van-cell
          title="实名认证"
          :value="userStore.userInfo?.isCertified === 1 ? '已认证' : '未认证'"
        />
      </van-cell-group>

      <div class="submit-btn">
        <van-button round block type="primary" native-type="submit" :loading="loading">
          保存
        </van-button>
      </div>
    </van-form>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { updateUserInfo, uploadAvatar, getUserInfo } from '@/api/user'
import { showSuccessToast, showFailToast, showLoadingToast, closeToast } from 'vant'

const router = useRouter()
const userStore = useUserStore()

const fileList = ref<any[]>([])
const loading = ref(false)

const form = reactive({
  username: '',
  userDesc: '',
  email: ''
})

const loadUserInfo = async () => {
  try {
    const res = await getUserInfo()
    form.username = res.username
    form.userDesc = res.userDesc || ''
    form.email = res.email || ''
    if (res.avatar) {
      fileList.value = [{ url: res.avatar }]
    }
  } catch (error) {
    showFailToast('加载用户信息失败')
  }
}

const afterRead = async (file: any) => {
  showLoadingToast('上传中...')
  try {
    const res = await uploadAvatar(file.file)
    console.log('头像上传响应:', res)
    
    // 根据接口文档，响应data是一个Map<String, String>，可能包含avatarUrl字段
    // 处理不同的响应数据结构
    let avatarUrl = ''
    
    if (typeof res === 'string') {
      // 如果直接返回字符串URL
      avatarUrl = res
    } else if (res && typeof res === 'object') {
      // 如果返回对象，尝试获取avatarUrl字段
      // 可能的字段名：avatarUrl, avatar, url, imageUrl
      avatarUrl = 
        (res as any).avatarUrl || 
        (res as any).avatar || 
        (res as any).url || 
        (res as any).imageUrl ||
        (res as any).data?.avatarUrl ||
        (res as any).data?.avatar ||
        ''
      
      // 如果res是Map类型，尝试遍历获取第一个值
      if (!avatarUrl && Object.keys(res).length > 0) {
        const values = Object.values(res)
        avatarUrl = values.find((v: any) => typeof v === 'string' && v.startsWith('http')) as string || ''
      }
    }
    
    if (!avatarUrl) {
      console.error('无法从响应中获取头像URL，响应数据:', res)
      showFailToast('上传成功，但未获取到头像URL，请刷新页面查看')
      // 即使没有获取到URL，也更新fileList以显示上传的文件
      fileList.value = [{ url: file.content || file.url }]
      return
    }
    
    fileList.value = [{ url: avatarUrl }]
    
    // ✅ 立即保存头像URL到数据库，防止MinIO临时文件被清理
    try {
      showLoadingToast('保存中...')
      await updateUserInfo({
        username: form.username,
        avatar: avatarUrl,
        userDesc: form.userDesc,
        email: form.email
      })
      
      // 重新获取用户信息以同步状态
      await userStore.getUserInfoAction()
      
      closeToast()
      showSuccessToast('上传并保存成功')
    } catch (saveError: any) {
      console.error('保存头像失败:', saveError)
      closeToast()
      // 即使保存失败，也更新本地状态，用户可以稍后点击保存按钮
      if (userStore.userInfo) {
        userStore.userInfo.avatar = avatarUrl
      }
      showFailToast('上传成功，但保存失败，请点击保存按钮重试')
    }
  } catch (error: any) {
    console.error('头像上传失败:', error)
    const errorMsg = error?.message || '上传失败'
    showFailToast(errorMsg)
    // 上传失败时，移除文件
    fileList.value = []
    closeToast()
  }
}

const beforeDelete = () => {
  return true
}

const onSubmit = async () => {
  loading.value = true
  try {
    const avatarUrl = fileList.value[0]?.url
    await updateUserInfo({
      username: form.username,
      avatar: avatarUrl,
      userDesc: form.userDesc,
      email: form.email
    })
    // 重新获取用户信息
    await userStore.getUserInfoAction()
    showSuccessToast('保存成功')
    router.back()
  } catch (error) {
    showFailToast('保存失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (userStore.userInfo) {
    form.username = userStore.userInfo.username
    form.userDesc = userStore.userInfo.userDesc || ''
    form.email = userStore.userInfo.email || ''
    if (userStore.userInfo.avatar) {
      fileList.value = [{ url: userStore.userInfo.avatar }]
    }
  } else {
    loadUserInfo()
  }
})
</script>

<style scoped>
.profile-info-page {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.submit-btn {
  padding: 1rem;
}
</style>


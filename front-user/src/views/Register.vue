<template>
  <div class="register-page">
    <van-nav-bar title="注册" left-arrow @click-left="$router.back()" />
    
    <div class="register-form">
      <van-form @submit="onSubmit">
        <van-cell-group inset>
          <van-field
            v-model="form.username"
            name="username"
            label="用户名"
            placeholder="请输入用户名（2-20位）"
            :rules="[{ required: true, message: '请填写用户名' }]"
          />
          <van-field
            v-model="form.password"
            type="password"
            name="password"
            label="密码"
            placeholder="请输入密码（8-20位，含大小写字母+数字）"
            :rules="[{ required: true, message: '请填写密码' }]"
          />
          <van-field
            v-model="form.phone"
            name="phone"
            label="手机号"
            placeholder="请输入手机号"
            :rules="[{ required: true, message: '请填写手机号' }]"
          />
          <van-field
            v-model="form.email"
            name="email"
            label="邮箱"
            placeholder="请输入邮箱（可选）"
          />
        </van-cell-group>

        <div class="register-btn">
          <van-button round block type="primary" native-type="submit" :loading="loading">
            注册
          </van-button>
        </div>
      </van-form>

      <div class="login-link">
        <span @click="$router.push('/login')">已有账号？立即登录</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { register } from '@/api/user'
import { showSuccessToast, showFailToast } from 'vant'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
  phone: '',
  email: ''
})

const onSubmit = async () => {
  // 表单验证
  if (!form.username.trim()) {
    showFailToast('请输入用户名')
    return
  }
  if (!form.password.trim()) {
    showFailToast('请输入密码')
    return
  }
  if (!form.phone.trim()) {
    showFailToast('请输入手机号')
    return
  }

  loading.value = true
  try {
    const res = await register({
      username: form.username.trim(),
      password: form.password,
      phone: form.phone.trim(),
      email: form.email?.trim() || undefined
    })
    // 注册成功后，使用返回的token登录
    userStore.token = res.token
    userStore.userInfo = {
      userId: res.userId,
      username: res.username,
      avatar: '',
      phone: form.phone.trim(),
      email: form.email?.trim() || '',
      realName: '',
      isCertified: 0,
      userDesc: '',
      createTime: ''
    }
    localStorage.setItem('token', res.token)
    localStorage.setItem('userInfo', JSON.stringify(userStore.userInfo))
    showSuccessToast('注册成功')
    router.push('/profile')
  } catch (error: any) {
    console.error('注册错误:', error)
    const errorMsg = error?.message || error?.response?.data?.msg || '注册失败，请检查网络连接'
    showFailToast(errorMsg)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  position: relative;
}

.register-page::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: url('data:image/svg+xml,<svg width="100" height="100" xmlns="http://www.w3.org/2000/svg"><defs><pattern id="grid" width="100" height="100" patternUnits="userSpaceOnUse"><path d="M 100 0 L 0 0 0 100" fill="none" stroke="rgba(255,255,255,0.05)" stroke-width="1"/></pattern></defs><rect width="100" height="100" fill="url(%23grid)"/></svg>');
  opacity: 0.3;
}

.register-form {
  padding: 2rem 1rem;
  position: relative;
  z-index: 1;
}

.register-form :deep(.van-cell-group) {
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  background: #fff;
}

.register-form :deep(.van-cell) {
  padding: 16px;
}

.register-form :deep(.van-field__label) {
  width: 80px;
  color: #333;
  font-weight: 500;
}

.register-form :deep(.van-field__control) {
  color: #333;
}

.register-btn {
  margin-top: 2rem;
}

.register-btn :deep(.van-button) {
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
}

.register-btn :deep(.van-button--loading) {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-link {
  text-align: center;
  margin-top: 1.5rem;
}

.login-link span {
  color: #fff;
  font-size: 0.875rem;
  cursor: pointer;
  text-decoration: underline;
  opacity: 0.9;
  transition: opacity 0.3s;
}

.login-link span:hover {
  opacity: 1;
}

.login-link span:active {
  opacity: 0.7;
}
</style>


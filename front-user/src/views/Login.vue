<template>
  <div class="login-page">
    <van-nav-bar title="登录" left-arrow @click-left="$router.back()" />
    
    <div class="login-form">
      <van-form @submit="onSubmit">
        <van-cell-group inset>
          <van-field
            :model-value="getLoginTypeText(loginType)"
            label="登录方式"
            placeholder="请选择"
            readonly
            is-link
            @click="showPicker = true"
          />
          <van-field
            v-if="loginType === 1"
            v-model="form.phone"
            name="phone"
            label="手机号"
            placeholder="请输入手机号"
            :rules="[{ required: true, message: '请填写手机号' }]"
          />
          <van-field
            v-else
            v-model="form.username"
            name="username"
            label="用户名"
            placeholder="请输入用户名"
            :rules="[{ required: true, message: '请填写用户名' }]"
          />
          <van-field
            v-model="form.password"
            type="password"
            name="password"
            label="密码"
            placeholder="请输入密码"
            :rules="[{ required: true, message: '请填写密码' }]"
          />
        </van-cell-group>

        <div class="login-btn">
          <van-button round block type="primary" native-type="submit" :loading="loading">
            登录
          </van-button>
        </div>
      </van-form>

      <div class="register-link">
        <span @click="$router.push('/register')">还没有账号？立即注册</span>
      </div>
    </div>

    <van-popup v-model:show="showPicker" position="bottom">
      <van-picker
        :columns="loginTypeOptions"
        @confirm="onConfirmLoginType"
        @cancel="showPicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { showSuccessToast, showFailToast } from 'vant'

const router = useRouter()
const userStore = useUserStore()

const loginType = ref(1)
const showPicker = ref(false)
const loading = ref(false)

const form = reactive({
  phone: '',
  username: '',
  password: ''
})

const loginTypeOptions = [
  { text: '手机号登录', value: 1 },
  { text: '用户名登录', value: 2 }
]

const getLoginTypeText = (type: number) => {
  const option = loginTypeOptions.find(opt => opt.value === type)
  return option ? option.text : '手机号登录'
}

const onConfirmLoginType = ({ selectedOptions }: any) => {
  loginType.value = selectedOptions[0].value
  showPicker.value = false
}

const onSubmit = async () => {
  // 表单验证
  if (loginType.value === 1 && !form.phone.trim()) {
    showFailToast('请输入手机号')
    return
  }
  if (loginType.value === 2 && !form.username.trim()) {
    showFailToast('请输入用户名')
    return
  }
  if (!form.password.trim()) {
    showFailToast('请输入密码')
    return
  }

  loading.value = true
  try {
    // 构建登录参数，确保必填字段存在
    const loginParams: any = {
      loginType: loginType.value,
      password: form.password
    }
    
    if (loginType.value === 1) {
      loginParams.phone = form.phone.trim()
    } else {
      loginParams.username = form.username.trim()
    }
    
    console.log('登录参数:', loginParams)
    
    await userStore.loginAction(loginParams)
    showSuccessToast('登录成功')
    router.push('/profile')
  } catch (error: any) {
    console.error('登录错误:', error)
    const errorMsg = error?.message || error?.response?.data?.msg || '登录失败，请检查网络连接'
    showFailToast(errorMsg)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  position: relative;
}

.login-page::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: url('data:image/svg+xml,<svg width="100" height="100" xmlns="http://www.w3.org/2000/svg"><defs><pattern id="grid" width="100" height="100" patternUnits="userSpaceOnUse"><path d="M 100 0 L 0 0 0 100" fill="none" stroke="rgba(255,255,255,0.05)" stroke-width="1"/></pattern></defs><rect width="100" height="100" fill="url(%23grid)"/></svg>');
  opacity: 0.3;
}

.login-form {
  padding: 2rem 1rem;
  position: relative;
  z-index: 1;
}

.login-form :deep(.van-cell-group) {
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  background: #fff;
}

.login-form :deep(.van-cell) {
  padding: 16px;
}

.login-form :deep(.van-field__label) {
  width: 80px;
  color: #333;
  font-weight: 500;
}

.login-form :deep(.van-field__control) {
  color: #333;
}

.login-btn {
  margin-top: 2rem;
}

.login-btn :deep(.van-button) {
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
}

.login-btn :deep(.van-button--loading) {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.register-link {
  text-align: center;
  margin-top: 1.5rem;
}

.register-link span {
  color: #fff;
  font-size: 0.875rem;
  cursor: pointer;
  text-decoration: underline;
  opacity: 0.9;
  transition: opacity 0.3s;
}

.register-link span:hover {
  opacity: 1;
}

.register-link span:active {
  opacity: 0.7;
}
</style>


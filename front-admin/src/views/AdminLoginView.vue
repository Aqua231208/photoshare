<template>
  <div class="login-container">
    <div class="login-box">
      <h1 class="login-title">图片交易平台 - 管理员登录</h1>
      <el-form
        :model="loginForm"
        :rules="rules"
        ref="loginFormRef"
        label-width="80px"
        class="login-form"
      >
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="请输入用户名"
            prefix-icon="User"
          ></el-input>
        </el-form-item>
        
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密码"
            prefix-icon="Lock"
            show-password
          ></el-input>
        </el-form-item>
        
        <el-form-item>
          <el-button
            type="primary"
            @click="handleLogin"
            :loading="loading"
            style="width: 100%"
          >
            登录
          </el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { setSessionStorage } from '../common'
import axios from '../axios'

const router = useRouter()
const loading = ref(false)
const loginFormRef = ref()

const loginForm = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ]
}

const handleLogin = async () => {
  try {
    const valid = await loginFormRef.value.validate()
    if (!valid) return
    
    loading.value = true
    
    // 使用管理员专用登录接口，会自动校验管理员角色
    const response = await axios.post('/admin/login', {
      loginType: 2,
      username: loginForm.username,
      password: loginForm.password
    })
    
    const { code, msg, data } = response.data
    if (code === 200 && data) {
      // 保存管理员信息和token
      const adminInfo = {
        userId: data.userId,
        username: data.username,
        avatar: data.avatar,
        role: 1 // 管理员角色
      }
      
      setSessionStorage('admin', adminInfo)
      setSessionStorage('token', data.token)
      
      ElMessage.success(msg || '登录成功')
      router.push('/dashboard')
    } else {
      ElMessage.error(msg || '登录失败')
    }
    
  } catch (error) {
    ElMessage.error('登录失败: ' + (error.message || '网络错误'))
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  justify-content: center;
  align-items: center;
}

.login-box {
  width: 400px;
  background: white;
  border-radius: 10px;
  padding: 40px;
  box-shadow: 0 15px 35px rgba(0, 0, 0, 0.1);
}

.login-title {
  text-align: center;
  margin-bottom: 30px;
  color: #333;
  font-size: 24px;
  font-weight: 500;
}

.login-form {
  width: 100%;
}

:deep(.el-input__inner) {
  height: 45px;
}

:deep(.el-form-item__label) {
  font-weight: 500;
}
</style>

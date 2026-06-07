import { defineStore } from 'pinia'
import { ref } from 'vue'
import { login, getUserInfo } from '@/api/user'
import type { LoginRequest, UserInfo } from '@/types/user'

export const useUserStore = defineStore('user', () => {
  const token = ref<string>('')
  const userInfo = ref<UserInfo | null>(null)
  const role = ref<number>(0) // 0=普通用户，1=管理员

  // 登录
  const loginAction = async (params: LoginRequest) => {
    const res = await login(params)
    token.value = res.token
    role.value = res.role ?? 0
    userInfo.value = {
      userId: res.userId,
      username: res.username,
      avatar: res.avatar,
      phone: '',
      email: '',
      realName: '',
      isCertified: 0,
      role: res.role ?? 0,
      userDesc: '',
      createTime: ''
    }
    // 存储到 localStorage
    localStorage.setItem('token', res.token)
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  // 获取用户信息
  const getUserInfoAction = async () => {
    const res = await getUserInfo()
    userInfo.value = res
    role.value = res.role ?? 0
    // 保存到 localStorage 以持久化
    localStorage.setItem('userInfo', JSON.stringify(res))
  }

  // 退出登录
  const logout = () => {
    token.value = ''
    userInfo.value = null
    role.value = 0
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  // 初始化（从 localStorage 恢复）
  const init = () => {
    const savedToken = localStorage.getItem('token')
    const savedUserInfo = localStorage.getItem('userInfo')
    if (savedToken) {
      token.value = savedToken
      if (savedUserInfo) {
        try {
          userInfo.value = JSON.parse(savedUserInfo)
        } catch (e) {
          console.error('解析用户信息失败', e)
        }
      }
    }
  }

  return {
    token,
    userInfo,
    role,
    loginAction,
    getUserInfoAction,
    logout,
    init
  }
})


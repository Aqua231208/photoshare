import request from '@/utils/request'
import type { LoginRequest, RegisterRequest, UserInfo, LoginResponse, RegisterResponse } from '@/types/user'

// 用户注册
export function register(params: RegisterRequest) {
  return request.post<RegisterResponse>('/user/register', params)
}

// 用户登录
export function login(params: LoginRequest) {
  return request.post<LoginResponse>('/user/login', params)
}

// 获取个人信息
export function getUserInfo() {
  return request.get<UserInfo>('/user/info')
}

// 更新个人信息
export function updateUserInfo(params: Partial<UserInfo>) {
  return request.post('/user/update', params)
}

// 上传用户头像
export function uploadAvatar(file: File) {
  const formData = new FormData()
  formData.append('avatarFile', file)
  return request.post<{ avatarUrl?: string }>('/user/avatar/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

// 实名认证
export function certify(params: {
  realName: string
  idCard: string
  idCardFront: string
  idCardBack: string
}) {
  return request.post('/user/certify', params)
}


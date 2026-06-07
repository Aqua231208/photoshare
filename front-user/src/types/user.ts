export interface LoginRequest {
  loginType: number // 1=手机号+密码，2=用户名+密码
  username?: string
  phone?: string
  password: string
}

export interface RegisterRequest {
  username: string
  password: string
  phone: string
  email?: string
}

export interface UserInfo {
  userId: number
  username: string
  avatar: string
  phone: string
  email: string
  realName: string
  isCertified: number
  role: number
  userDesc: string
  createTime: string
}

export interface LoginResponse {
  userId: number
  username: string
  avatar: string
  token: string
  role: number
}

export interface RegisterResponse {
  userId: number
  username: string
  token: string
}


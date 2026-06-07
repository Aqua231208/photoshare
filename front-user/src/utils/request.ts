import axios from 'axios'
import { useUserStore } from '@/stores/user'
import { showFailToast } from 'vant'

// 获取环境变量
const getBaseURL = () => {
  const baseURL = import.meta.env.VITE_API_BASE_URL
  if (!baseURL) {
    console.warn('VITE_API_BASE_URL 未配置，使用默认值')
    return 'http://localhost:8080/api/v1'
  }
  return baseURL
}

const request = axios.create({
  baseURL: getBaseURL(),
  timeout: 10000
})

// 开发环境打印配置信息
if (import.meta.env.DEV) {
  console.log('API Base URL:', getBaseURL())
}

// 请求拦截器
request.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers.Authorization = `Bearer ${userStore.token}`
    }
    
    // 开发环境打印请求信息
    if (import.meta.env.DEV) {
      console.log('请求:', {
        method: config.method?.toUpperCase(),
        url: config.url,
        baseURL: config.baseURL,
        fullURL: `${config.baseURL}${config.url}`,
        params: config.params,
        data: config.data
      })
      
      // 如果是POST请求，确保data不为空
      if (config.method?.toUpperCase() === 'POST' && config.data) {
        console.log('POST请求体:', JSON.stringify(config.data, null, 2))
      }
    }
    
    return config
  },
  (error) => {
    console.error('请求拦截器错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
request.interceptors.response.use(
  (response) => {
    // 开发环境打印响应信息
    if (import.meta.env.DEV) {
      console.log('响应:', {
        url: response.config.url,
        status: response.status,
        data: response.data
      })
    }
    
    // 检查响应数据结构
    if (response.data && typeof response.data === 'object') {
      const { code, data, msg, message } = response.data
      
      // 如果响应数据包含code字段，说明是统一格式
      if (code !== undefined) {
        if (code === 200) {
          // 对于成功响应，如果data为null或undefined，返回一个成功标识对象
          // 这样可以让调用方知道操作成功，即使没有返回数据
          if (data === null || data === undefined) {
            if (import.meta.env.DEV) {
              console.log('响应data为null或undefined，返回成功标识')
            }
            // 返回一个简单的成功标识，而不是整个response.data
            // 这样调用方可以简单地判断操作是否成功
            return { success: true, msg: msg || message || '操作成功' }
          }
          return data
        } else if (code === 401) {
          // Token过期，跳转登录
          const userStore = useUserStore()
          userStore.logout()
          const errorMsg = msg || message || '未登录'
          showFailToast(errorMsg)
          return Promise.reject(new Error(errorMsg))
        } else {
          // 其他错误码
          const errorMsg = msg || message || '请求失败'
          if (import.meta.env.DEV) {
            console.error('请求失败，响应数据:', {
              url: response.config.url,
              code,
              msg: msg || message,
              fullResponse: response.data
            })
          }
          showFailToast(errorMsg)
          return Promise.reject(new Error(errorMsg))
        }
      }
    }
    
    // 如果没有code字段，直接返回响应数据
    return response.data
  },
  (error) => {
    // 处理网络错误等
    let errorMessage = '网络错误'
    
    if (error.response) {
      // 服务器返回了错误状态码
      const { data, status } = error.response
      if (data && data.msg) {
        errorMessage = data.msg
      } else if (data && data.message) {
        errorMessage = data.message
      } else {
        errorMessage = `请求失败 (${status})`
      }
    } else if (error.request) {
      // 请求已发出但没有收到响应
      errorMessage = '网络连接失败，请检查网络'
    } else if (error.message) {
      // 其他错误
      errorMessage = error.message
    }
    
    // 只在非401错误时显示toast（401已在上面处理）
    if (error.response?.status !== 401) {
      showFailToast(errorMessage)
    }
    
    return Promise.reject(new Error(errorMessage))
  }
)

export default request


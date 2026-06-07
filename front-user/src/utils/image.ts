/**
 * 图片工具函数
 */

// 默认占位图
export const DEFAULT_AVATAR = 'https://via.placeholder.com/100x100?text=Avatar'
export const DEFAULT_IMAGE = 'https://via.placeholder.com/400x300?text=Image'

/**
 * 处理图片URL
 * @param url 图片URL
 * @param defaultUrl 默认URL
 * @returns 处理后的URL
 */
export function getImageUrl(url: string | undefined | null, defaultUrl = DEFAULT_IMAGE): string {
  if (!url || url.trim() === '') {
    return defaultUrl
  }
  
  const trimmedUrl = url.trim()
  
  // 如果是完整URL，直接返回
  if (trimmedUrl.startsWith('http://') || trimmedUrl.startsWith('https://')) {
    return trimmedUrl
  }
  
  // 如果是相对路径，尝试添加基础URL
  // 从环境变量获取基础URL，去掉/api/v1后缀
  let baseUrl = import.meta.env.VITE_API_BASE_URL || ''
  
  // 如果baseUrl包含/api/v1，去掉它
  if (baseUrl.includes('/api/v1')) {
    baseUrl = baseUrl.replace('/api/v1', '')
  }
  
  // 如果baseUrl为空，尝试使用当前域名
  if (!baseUrl) {
    baseUrl = window.location.origin
  }
  
  // 确保baseUrl不以/结尾
  baseUrl = baseUrl.replace(/\/$/, '')
  
  // 拼接URL
  const path = trimmedUrl.startsWith('/') ? trimmedUrl : '/' + trimmedUrl
  return `${baseUrl}${path}`
}

/**
 * 图片加载错误处理
 */
export function handleImageError(event: Event) {
  const img = event.target as HTMLImageElement
  if (img && img.src !== DEFAULT_IMAGE && img.src !== DEFAULT_AVATAR) {
    img.src = DEFAULT_IMAGE
  }
}

/**
 * 分割标签字符串，支持中文逗号（，）和英文逗号（,）
 * @param tags 标签字符串
 * @returns 标签数组
 */
export function splitTags(tags: string | undefined | null): string[] {
  if (!tags || tags.trim() === '') {
    return []
  }
  
  // 使用正则表达式同时匹配中文逗号和英文逗号
  // 先替换中文逗号为英文逗号，然后分割
  // 或者直接使用正则表达式分割
  return tags
    .split(/[,，]/)
    .map(tag => tag.trim())
    .filter(tag => tag.length > 0)
}


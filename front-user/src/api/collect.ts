import request from '@/utils/request'
import type { ImageListResponse } from '@/types/image'

// 收藏图片
export function addCollect(imageId: number) {
  // 确保 imageId 是整数
  const id = Number.parseInt(String(imageId), 10)
  if (isNaN(id) || id <= 0) {
    return Promise.reject(new Error('无效的图片ID'))
  }
  if (import.meta.env.DEV) {
    console.log('收藏图片，imageId:', id, '类型:', typeof id)
  }
  // 后端使用 @RequestParam，需要作为查询参数传递
  return request.post('/collect/add', null, { params: { imageId: id } })
}

// 取消收藏
export function removeCollect(imageId: number) {
  // 确保 imageId 是整数
  const id = Number.parseInt(String(imageId), 10)
  if (isNaN(id) || id <= 0) {
    return Promise.reject(new Error('无效的图片ID'))
  }
  if (import.meta.env.DEV) {
    console.log('取消收藏，imageId:', id, '类型:', typeof id)
  }
  // 后端使用 @RequestParam，需要作为查询参数传递
  return request.post('/collect/remove', null, { params: { imageId: id } })
}

// 获取收藏列表
export function getCollectList(params: { pageNum: number; pageSize: number }) {
  return request.get<ImageListResponse>('/collect/list', { params })
}


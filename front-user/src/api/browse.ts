import request from '@/utils/request'
import type { ImageListResponse } from '@/types/image'

// 记录浏览历史
export function recordBrowse(imageId: number) {
  // 后端使用 @RequestParam，需要作为查询参数传递
  return request.post('/browse/record', null, { params: { imageId } })
}

// 获取浏览历史列表
export function getBrowseList(params: { pageNum: number; pageSize: number }) {
  return request.get<ImageListResponse>('/browse/list', { params })
}


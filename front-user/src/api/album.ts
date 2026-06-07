import request from '@/utils/request'
import type { Album, CreateAlbumParams, UpdateAlbumParams } from '@/types/album'
import type { ImageListResponse } from '@/types/image'

// 创建相册
export function createAlbum(params: CreateAlbumParams) {
  return request.post<{ albumId: number; name: string }>('/album/create', params)
}

// 获取用户相册列表
export function getAlbumList() {
  return request.get<Album[]>('/album/list')
}

// 获取相册内图片列表
export function getAlbumImageList(params: {
  albumId: number
  userId?: number
  keyword?: string
  pageNum: number
  pageSize: number
}) {
  return request.get<ImageListResponse>('/album/image/list', { params })
}

// 编辑相册信息
export function updateAlbum(params: UpdateAlbumParams) {
  return request.post('/album/update', params)
}

// 删除相册
export function deleteAlbum(albumId: number) {
  // 后端使用 @RequestParam，需要作为查询参数传递
  return request.post('/album/delete', null, { params: { albumId } })
}

// 获取相册内图片详情
export function getAlbumImageDetail(imageId: number) {
  return request.get('/album/image/detail', { params: { imageId } })
}


import request from '@/utils/request'
import type {
  ImageListParams,
  ImageListResponse,
  ImageDetail,
  SearchParams,
  SearchResponse,
  UploadImageParams,
  UpdateImageParams
} from '@/types/image'

// 获取图片列表（MySQL 分页）
export function getImageList(params: ImageListParams) {
  return request.get<ImageListResponse>('/hall/image/list', { params })
}

// ES 全文搜索
export function searchImages(params: SearchParams) {
  return request.get<SearchResponse>('/hall/image/search', { params })
}

// ES 搜索建议/自动补全
export function getSuggestions(prefix: string, limit = 5) {
  return request.get<string[]>('/hall/image/suggest', { params: { prefix, limit } })
}

// 获取图片详情
export function getImageDetail(imageId: number) {
  return request.get<ImageDetail>('/hall/image/detail', { params: { imageId } })
}

// 上传图片
export function uploadImage(params: UploadImageParams) {
  const formData = new FormData()
  formData.append('imageFile', params.imageFile)
  formData.append('albumId', String(params.albumId))
  formData.append('title', params.title)
  if (params.desc) formData.append('desc', params.desc)
  if (params.tags) formData.append('tags', params.tags)
  formData.append('price', String(params.price))
  formData.append('isShare', String(params.isShare))

  return request.post<{
    imageId: number
    originalUrl: string
    thumbUrl: string
    auditStatus: number
  }>('/image/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

// 编辑图片信息
export function updateImage(params: UpdateImageParams) {
  return request.post('/image/update', params)
}

// 删除图片
export function deleteImage(imageId: number) {
  // 后端使用 @RequestParam，需要作为查询参数传递
  return request.post('/image/delete', null, { params: { imageId } })
}

// 下载图片
export function downloadImage(imageId: number) {
  return request.get('/image/download', {
    params: { imageId },
    responseType: 'blob'
  })
}

// 获取我分享的图片列表
export function getMySharedImages(params: {
  auditStatus?: number // 0=待审核，1=审核通过，2=审核驳回
  pageNum: number
  pageSize: number
}) {
  return request.get<ImageListResponse>('/hall/image/my/list', { params })
}


export interface ImageItem {
  imageId: number
  thumbUrl: string
  originalUrl?: string
  title: string
  desc?: string
  tags: string
  price: number
  authorId?: number
  authorName: string
  authorAvatar: string
  viewCount?: number
  collectCount?: number
  isCollect?: boolean
  isShare?: number
  createTime?: string
  collectTime?: string // 收藏时间
  browseTime?: string // 浏览时间
  shareTime?: string // 分享时间
  auditStatus?: number // 审核状态：0=待审核，1=审核通过，2=审核驳回
  auditRemark?: string // 审核驳回原因
}

export interface ImageDetail extends ImageItem {
  sellCount: number
  author: {
    userId: number
    username: string
    avatar: string
    isCertified: number
  }
}

export interface ImageListParams {
  keyword?: string
  isFree?: number // 0=全部，1=免费，2=收费
  sortType?: number // 1=最新上传，2=最热收藏，3=最热浏览
  priceMin?: number
  priceMax?: number
  pageNum: number
  pageSize: number
}

export interface ImageListResponse {
  total: number
  pages: number
  list: ImageItem[]
}

// ES 搜索响应
export interface SearchResponse {
  total: number
  list: ImageItem[]
}

// ES 搜索参数
export interface SearchParams {
  keyword: string
  isFree?: number
  sortType?: number
  priceMin?: number
  priceMax?: number
  pageNum: number
  pageSize: number
}

export interface UploadImageParams {
  imageFile: File
  albumId: number
  title: string
  desc?: string
  tags?: string
  price: number
  isShare: number
}

export interface UpdateImageParams {
  imageId: number
  title?: string
  desc?: string
  tags?: string
  price?: number
  isShare?: number
}


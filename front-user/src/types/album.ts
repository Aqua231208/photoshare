export interface Album {
  albumId: number
  name: string
  desc?: string
  privacy: number // 0=公开，1=仅自己可见
  picCount: number
  createTime: string
}

export interface CreateAlbumParams {
  name: string
  desc?: string
  privacy: number
}

export interface UpdateAlbumParams {
  albumId: number
  name?: string
  desc?: string
  privacy?: number
}


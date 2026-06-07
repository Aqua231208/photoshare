export interface Comment {
  commentId: number
  userId: number
  username: string
  avatar: string
  content: string
  createTime: string
}

export interface CommentListParams {
  imageId: number
  pageNum: number
  pageSize: number
}

export interface CommentListResponse {
  total: number
  pages: number
  list: Comment[]
}

export interface AddCommentParams {
  imageId: number
  content: string
}


import request from '@/utils/request'
import type { CommentListParams, CommentListResponse, AddCommentParams } from '@/types/comment'

// 提交图片评论
export function addComment(params: AddCommentParams) {
  // 后端使用 @RequestParam，需要作为查询参数传递
  return request.post<{ commentId: number; createTime: string }>(
    '/comment/add',
    null,
    { params }
  )
}

// 获取图片评论列表
export function getCommentList(params: CommentListParams) {
  return request.get<CommentListResponse>('/comment/list', { params })
}

// 删除图片评论
export function deleteComment(commentId: number) {
  return request.delete('/comment/delete', {
    params: { commentId }
  })
}


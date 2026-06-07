import request from '@/utils/request'
import type {
  SendMessageParams,
  ChatListParams,
  ChatListResponse,
  ChatSession
} from '@/types/chat'

// 发送消息
export function sendMessage(params: SendMessageParams) {
  return request.post('/chat/send', params)
}

// 发送图片卡片消息
export function sendImageCard(recvUserId: number, imageId: number) {
  return request.post('/chat/send/image', null, {
    params: { recvUserId, imageId }
  })
}

// 获取聊天消息列表
export function getChatList(params: ChatListParams) {
  return request.get<ChatListResponse>('/chat/list', { params })
}

// 获取聊天会话列表
export function getChatSessionList() {
  return request.get<ChatSession[]>('/chat/session/list')
}

// 标记消息为已读
export function markMessageRead(params: { msgId?: number; targetUserId?: number }) {
  return request.post<{ markedCount: number }>('/chat/read', null, { params })
}


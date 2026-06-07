export interface ChatMessage {
  msgId: number
  sendUserId: number
  sendUsername: string
  sendAvatar: string
  recvUserId: number
  msgType: number // 0=文字，1=图片卡片，2=订单卡片
  content: string
  relateId?: number
  isRead: number
  sendTime: string
}

export interface ChatSession {
  userId: number
  username: string
  avatar: string
  lastMessage: string
  lastMessageTime: string
  lastMsgType: number
  unreadCount: number
}

export interface SendMessageParams {
  recvUserId: number
  msgType: number
  content?: string
  relateId?: number
}

export interface ChatListParams {
  targetUserId: number
  pageNum: number
  pageSize: number
}

export interface ChatListResponse {
  total: number
  pages: number
  list: ChatMessage[]
}


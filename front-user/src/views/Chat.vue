<template>
  <div class="chat-page">
    <van-nav-bar left-arrow @click-left="$router.back()" fixed placeholder>
      <template #title>
        <div class="nav-title">
          <AppImage
            v-if="targetUser?.avatar"
            :src="targetUser.avatar"
            round
            width="32"
            height="32"
            :is-avatar="true"
            class="nav-avatar"
          />
          <span class="nav-username">{{ targetUser?.username || '聊天' }}</span>
        </div>
      </template>
    </van-nav-bar>

    <div class="chat-content" ref="chatContentRef">
      <div
        v-for="message in messages"
        :key="message.msgId"
        class="message-item"
        :class="{ 'message-right': message.sendUserId === currentUserId }"
      >
        <AppImage
          :src="message.sendUserId === currentUserId ? currentUserAvatar : message.sendAvatar"
          round
          width="32"
          height="32"
          :is-avatar="true"
          class="message-avatar"
        />
        <div class="message-content">
          <div v-if="message.msgType === 0" class="message-text">
            {{ message.content }}
          </div>
          <div
            v-else-if="message.msgType === 1"
            class="message-image-card"
            @click="goToImageDetail(getImageCardData(message)?.imageId)"
          >
            <div class="card-image-wrapper">
              <AppImage
                :src="getImageCardData(message)?.thumbUrl"
                fit="cover"
                class="card-image"
              />
            </div>
            <div class="card-info">
              <div class="card-title">{{ getImageCardData(message)?.title || '图片卡片' }}</div>
              <div class="card-desc">点击查看图片详情</div>
              <div v-if="getImageCardData(message)?.price !== undefined" class="card-price">
                ¥{{ getImageCardData(message)?.price?.toFixed(2) }}
              </div>
            </div>
          </div>
          <div
            v-else-if="message.msgType === 2"
            class="message-order-card"
            @click="goToOrderDetail(getOrderCardData(message)?.orderId)"
          >
            <div class="order-card-content">
              <div class="card-title">订单卡片</div>
              <div class="card-desc">点击查看订单详情</div>
              <div v-if="getOrderCardData(message)?.orderNo" class="card-order-no">
                订单号: {{ getOrderCardData(message)?.orderNo }}
              </div>
              <div class="order-card-footer">
                <div v-if="getOrderCardData(message)?.amount !== undefined" class="card-amount">
                  ¥{{ getOrderCardData(message)?.amount?.toFixed(2) }}
                </div>
                <div v-if="getOrderCardData(message)?.orderStatus !== undefined" class="card-status">
                  {{ getOrderStatusText(getOrderCardData(message)?.orderStatus) }}
                </div>
              </div>
            </div>
          </div>
          <div class="message-time">{{ formatTime(message.sendTime) }}</div>
        </div>
      </div>
    </div>

    <!-- 输入框 -->
    <div class="chat-input">
      <van-field
        v-model="inputText"
        placeholder="输入消息..."
        @keyup.enter="sendMessage"
      >
        <template #button>
          <van-button size="small" type="primary" @click="sendMessage">发送</van-button>
        </template>
      </van-field>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getChatList, sendMessage as sendMessageApi, markMessageRead } from '@/api/chat'
import { useWebSocket } from '@/composables/useWebSocket'
import type { ChatMessage } from '@/types/chat'
import { showFailToast } from 'vant'
import dayjs from 'dayjs'
import AppImage from '@/components/AppImage.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const targetUserId = Number(route.params.userId)
const currentUserId = userStore.userInfo?.userId || 0
const currentUserAvatar = userStore.userInfo?.avatar || ''

const messages = ref<ChatMessage[]>([])
const targetUser = ref<{ userId: number; username: string; avatar: string } | null>(null)
const inputText = ref('')
const chatContentRef = ref<HTMLElement | null>(null)
const pageNum = ref(1)
const pageSize = 20
const hasMore = ref(true)

const { connect, disconnect, messages: wsMessages } = useWebSocket()

const loadMessages = async (isLoadMore = false) => {
  try {
    const res: any = await getChatList({
      targetUserId,
      pageNum: pageNum.value,
      pageSize
    })

    // 适配多种响应数据结构
    let list: ChatMessage[] = []
    if (Array.isArray(res)) {
      list = res
    } else if (res && res.list && Array.isArray(res.list)) {
      list = res.list
    } else if (res && res.records && Array.isArray(res.records)) {
      list = res.records
    } else if (res && res.data && Array.isArray(res.data)) {
      list = res.data
    } else if (res && res.data && res.data.list && Array.isArray(res.data.list)) {
      list = res.data.list
    } else if (res && res.data && res.data.records && Array.isArray(res.data.records)) {
      list = res.data.records
    }

    if (isLoadMore) {
      messages.value = [...list.reverse(), ...messages.value]
    } else {
      messages.value = list.reverse()
      scrollToBottom()
    }

    if (list.length < pageSize) {
      hasMore.value = false
    } else {
      pageNum.value++
    }

    // 标记为已读
    if (messages.value.length > 0) {
      markMessageRead({ targetUserId }).catch(() => {})
    }
  } catch (error) {
    console.error('加载消息失败', error)
  }
}

const sendMessage = async () => {
  if (!inputText.value.trim()) {
    return
  }

  try {
    await sendMessageApi({
      recvUserId: targetUserId,
      msgType: 0,
      content: inputText.value
    })
    inputText.value = ''
    // 重新加载最新消息
    pageNum.value = 1
    hasMore.value = true
    loadMessages()
  } catch (error) {
    showFailToast('发送失败')
  }
}

const scrollToBottom = () => {
  nextTick(() => {
    if (chatContentRef.value) {
      chatContentRef.value.scrollTop = chatContentRef.value.scrollHeight
    }
  })
}

const formatTime = (time: string) => {
  return dayjs(time).format('HH:mm')
}

// 解析图片卡片数据
const getImageCardData = (message: ChatMessage) => {
  try {
    if (message.msgType === 1 && message.content) {
      return JSON.parse(message.content) as {
        imageId: number
        price: number
        thumbUrl: string
        title: string
      }
    }
  } catch (error) {
    console.error('解析图片卡片数据失败:', error)
  }
  return null
}

// 解析订单卡片数据
const getOrderCardData = (message: ChatMessage) => {
  try {
    if (message.msgType === 2 && message.content) {
      return JSON.parse(message.content) as {
        amount: number
        orderNo: string
        orderId: number
        orderStatus: number
      }
    }
  } catch (error) {
    console.error('解析订单卡片数据失败:', error)
  }
  return null
}

// 获取订单状态文本
const getOrderStatusText = (status?: number) => {
  const map: Record<number, string> = {
    0: '待支付',
    1: '已支付',
    2: '已取消',
    3: '已完成'
  }
  return status !== undefined ? map[status] || '未知' : ''
}

// 跳转到图片详情（分享大厅）
const goToImageDetail = (imageId?: number) => {
  if (imageId) {
    // 跳转到分享大厅的图片详情页，添加 fromChat 标记
    router.push(`/image/${imageId}?fromChat=true`)
  } else {
    showFailToast('图片信息不完整')
  }
}

// 跳转到订单详情
const goToOrderDetail = (orderId?: number) => {
  if (orderId) {
    router.push(`/order/${orderId}`)
  } else {
    showFailToast('订单信息不完整')
  }
}

// 从消息中获取目标用户信息
const initTargetUser = () => {
  if (messages.value.length > 0) {
    // 优先查找对方发送的消息（包含对方的用户名和头像）
    const otherUserMessage = messages.value.find(
      msg => msg.sendUserId !== currentUserId
    )
    
    if (otherUserMessage) {
      // 如果找到对方发送的消息，使用对方的用户名和头像
      targetUser.value = {
        userId: otherUserMessage.sendUserId,
        username: otherUserMessage.sendUsername,
        avatar: otherUserMessage.sendAvatar
      }
    } else {
      // 如果所有消息都是当前用户发送的，从第一条消息获取目标用户ID
      const firstMessage = messages.value[0]
      if (firstMessage) {
        // 目标用户ID应该是recvUserId（当前用户发送的消息，接收者就是目标用户）
        const targetId = firstMessage.sendUserId === currentUserId 
          ? firstMessage.recvUserId 
          : firstMessage.sendUserId
        
        // 尝试从会话列表获取用户信息
        loadTargetUserFromSession(targetId)
      }
    }
  } else {
    // 如果没有消息，使用路由参数中的targetUserId，并从会话列表获取用户信息
    loadTargetUserFromSession(targetUserId)
  }
}

// 从会话列表加载目标用户信息
const loadTargetUserFromSession = async (userId: number) => {
  try {
    const { getChatSessionList } = await import('@/api/chat')
    const sessions: any = await getChatSessionList()
    
    // 适配不同的响应结构
    let sessionList: any[] = []
    if (Array.isArray(sessions)) {
      sessionList = sessions
    } else if (sessions && Array.isArray(sessions.list)) {
      sessionList = sessions.list
    } else if (sessions && Array.isArray(sessions.records)) {
      sessionList = sessions.records
    } else if (sessions && sessions.data && Array.isArray(sessions.data)) {
      sessionList = sessions.data
    }
    
    // 查找目标用户的会话
    const targetSession = sessionList.find((s: any) => s.userId === userId)
    if (targetSession) {
      targetUser.value = {
        userId: targetSession.userId,
        username: targetSession.username,
        avatar: targetSession.avatar
      }
    } else {
      // 如果找不到，至少设置用户ID
      targetUser.value = {
        userId: userId,
        username: `用户${userId}`,
        avatar: ''
      }
    }
  } catch (error) {
    console.error('从会话列表加载用户信息失败:', error)
    // 如果加载失败，至少设置用户ID
    targetUser.value = {
      userId: userId,
      username: `用户${userId}`,
      avatar: ''
    }
  }
}

onMounted(() => {
  // 先加载消息，然后初始化目标用户信息
  loadMessages().then(() => {
    initTargetUser()
  })

  // 连接WebSocket
  if (userStore.token) {
    connect()
  }
})

// 监听 WebSocket 新消息，实时追加到当前会话
watch(
  () => wsMessages.value,
  (newList, oldList) => {
    if (!newList || newList.length === 0) return

    const lastMessage = newList[newList.length - 1]
    if (!lastMessage) return

    // 只处理当前会话相关的消息：我发给对方 或 对方发给我
    const isCurrentConversation =
      (lastMessage.sendUserId === currentUserId && lastMessage.recvUserId === targetUserId) ||
      (lastMessage.sendUserId === targetUserId && lastMessage.recvUserId === currentUserId)

    if (!isCurrentConversation) return

    // 去重：如果本地已经有这条消息（例如刚刷新过列表），则不再添加
    if (messages.value.some(msg => msg.msgId === lastMessage.msgId)) {
      return
    }

    messages.value.push(lastMessage)
    scrollToBottom()

    // 收到新消息后标记为已读（只在我作为接收方时）
    if (lastMessage.recvUserId === currentUserId) {
      markMessageRead({ targetUserId }).catch(() => {})
    }
  },
  { deep: true }
)

onUnmounted(() => {
  disconnect()
})
</script>

<style scoped>
.chat-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background-color: #f5f5f5;
}

.chat-content {
  flex: 1;
  overflow-y: auto;
  padding: 1rem;
}

.message-item {
  display: flex;
  gap: 0.75rem;
  margin-bottom: 1rem;
}

.message-right {
  flex-direction: row-reverse;
}

.message-avatar {
  flex-shrink: 0;
}

.message-content {
  max-width: 70%;
  display: flex;
  flex-direction: column;
}

.message-right .message-content {
  align-items: flex-end;
}

.message-text {
  background-color: #fff;
  padding: 0.75rem;
  border-radius: 0.5rem;
  word-break: break-word;
}

.message-right .message-text {
  background-color: #1989fa;
  color: #fff;
}

.message-image-card,
.message-order-card {
  background-color: #fff;
  padding: 0.75rem;
  border-radius: 0.5rem;
  border: 1px solid #eee;
  cursor: pointer;
  transition: background-color 0.2s;
  max-width: 280px;
}

.message-image-card:active,
.message-order-card:active {
  background-color: #f5f5f5;
}

.message-right .message-image-card,
.message-right .message-order-card {
  background-color: #1989fa;
  color: #fff;
  border-color: #1989fa;
}

.message-right .message-image-card:active,
.message-right .message-order-card:active {
  background-color: #1677d9;
}

/* 图片卡片样式 */
.message-image-card {
  display: flex;
  gap: 0.75rem;
  align-items: flex-start;
  user-select: none;
  -webkit-user-select: none;
}

.card-image-wrapper {
  width: 80px;
  height: 80px;
  flex-shrink: 0;
  border-radius: 0.375rem;
  overflow: hidden;
}

.card-image {
  width: 100%;
  height: 100%;
}

.card-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}

.card-title {
  font-size: 0.875rem;
  font-weight: 500;
  margin-bottom: 0.125rem;
  word-break: break-word;
}

.card-desc {
  font-size: 0.75rem;
  opacity: 0.8;
}

.card-price {
  font-size: 0.875rem;
  font-weight: 600;
  color: #7232dd;
  margin-top: 0.25rem;
}

.message-right .card-price {
  color: #fff;
}

/* 订单卡片样式 */
.message-order-card {
  display: flex;
  flex-direction: column;
  user-select: none;
  -webkit-user-select: none;
  cursor: pointer;
}

.order-card-content {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.message-order-card .card-title {
  font-size: 0.875rem;
  font-weight: 500;
  margin-bottom: 0;
}

.message-order-card .card-desc {
  font-size: 0.75rem;
  opacity: 0.8;
  margin-bottom: 0;
}

.card-order-no {
  font-size: 0.75rem;
  opacity: 0.85;
  word-break: break-all;
  line-height: 1.4;
}

.order-card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  margin-top: 0.25rem;
}

.card-amount {
  font-size: 0.875rem;
  font-weight: 600;
  color: #7232dd;
  flex-shrink: 0;
}

.message-right .card-amount {
  color: #fff;
}

.card-status {
  font-size: 0.75rem;
  opacity: 0.9;
  font-weight: 500;
  flex-shrink: 0;
}

.message-right .card-status {
  opacity: 1;
}

.message-time {
  font-size: 0.75rem;
  color: #999;
  margin-top: 0.25rem;
  padding: 0 0.5rem;
}

.chat-input {
  background-color: #fff;
  border-top: 1px solid #eee;
  padding: 0.5rem;
}

.nav-title {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.nav-avatar {
  flex-shrink: 0;
}

.nav-username {
  font-size: 1rem;
  font-weight: 500;
  color: #323233;
}
</style>


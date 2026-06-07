<template>
  <div class="messages-page">
    <van-nav-bar title="消息" fixed placeholder />

    <van-pull-refresh v-model="refreshing" @refresh="loadSessions">
      <div v-if="sessions.length === 0" class="empty">
        <van-empty description="暂无消息" />
      </div>
      <van-list v-else>
        <div
          v-for="session in sessions"
          :key="session.userId"
          class="session-item"
          @click="goToChat(session.userId)"
        >
          <AppImage
            :src="session.avatar"
            round
            width="48"
            height="48"
            :is-avatar="true"
            class="session-avatar"
          />
          <div class="session-content">
            <div class="session-header">
              <div class="session-username">{{ session.username }}</div>
              <div class="session-time">{{ formatTime(session.lastMessageTime) }}</div>
            </div>
            <div class="session-message">
              <span v-if="session.lastMsgType === 1" class="message-type">[图片]</span>
              <span v-else-if="session.lastMsgType === 2" class="message-type">[订单]</span>
              {{ session.lastMessage }}
            </div>
          </div>
          <van-badge
            v-if="session.unreadCount > 0"
            :content="session.unreadCount > 99 ? '99+' : session.unreadCount"
            class="unread-badge"
          />
        </div>
      </van-list>
    </van-pull-refresh>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getChatSessionList } from '@/api/chat'
import { useWebSocket } from '@/composables/useWebSocket'
import type { ChatSession } from '@/types/chat'
import { showFailToast } from 'vant'
import dayjs from 'dayjs'
import 'dayjs/locale/zh-cn'

dayjs.locale('zh-cn')
import AppImage from '@/components/AppImage.vue'

const router = useRouter()
const userStore = useUserStore()

const sessions = ref<ChatSession[]>([])
const refreshing = ref(false)

const { connect, disconnect, isConnected, messages: wsMessages, unreadCount } = useWebSocket()

const loadSessions = async () => {
  refreshing.value = true
  try {
    const res = await getChatSessionList()
    
    // 处理不同的响应数据结构
    if (Array.isArray(res)) {
      sessions.value = res
    } else if (res && Array.isArray(res.records)) {
      sessions.value = res.records
    } else if (res && Array.isArray(res.list)) {
      sessions.value = res.list
    } else if (res && res.data && Array.isArray(res.data)) {
      sessions.value = res.data
    } else {
      sessions.value = []
    }
    
    console.log('会话列表:', sessions.value)
  } catch (error) {
    console.error('加载会话列表失败', error)
    showFailToast('加载失败')
  } finally {
    refreshing.value = false
  }
}

const formatTime = (time: string) => {
  const now = dayjs()
  const msgTime = dayjs(time)
  const diff = now.diff(msgTime, 'day')
  
  if (diff === 0) {
    return msgTime.format('HH:mm')
  } else if (diff === 1) {
    return '昨天'
  } else if (diff < 7) {
    const weekdays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
    return weekdays[msgTime.day()]
  } else {
    return msgTime.format('MM-DD')
  }
}

const goToChat = (userId: number) => {
  router.push(`/chat/${userId}`)
}

onMounted(() => {
  loadSessions()
  // 连接WebSocket以接收实时消息
  if (userStore.token) {
    connect()
  }
})

// 收到 WebSocket 新消息时，实时更新会话列表的未读数和最后一条消息
watch(
  () => wsMessages.value,
  (newList, oldList) => {
    if (!newList || newList.length === 0) return

    const lastMessage = newList[newList.length - 1]
    if (!lastMessage) return

    const currentUserId = userStore.userInfo?.userId
    if (!currentUserId) return

    // 只关心与当前用户相关的消息
    if (
      lastMessage.sendUserId !== currentUserId &&
      lastMessage.recvUserId !== currentUserId
    ) {
      return
    }

    // 计算会话对应的对方 userId
    const otherUserId =
      lastMessage.sendUserId === currentUserId
        ? lastMessage.recvUserId
        : lastMessage.sendUserId

    const sessionIndex = sessions.value.findIndex(
      (s) => s.userId === otherUserId
    )

    const isMeSender = lastMessage.sendUserId === currentUserId

    // 推断 lastMessage 文本
    let lastMsgText = lastMessage.content || ''
    if (lastMessage.msgType === 1) {
      lastMsgText = '[图片]'
    } else if (lastMessage.msgType === 2) {
      lastMsgText = '[订单]'
    }

    if (sessionIndex >= 0) {
      const session = sessions.value[sessionIndex]
      const newUnread =
        !isMeSender && lastMessage.recvUserId === currentUserId
          ? (session.unreadCount || 0) + 1
          : session.unreadCount || 0

      const updated: ChatSession = {
        ...session,
        lastMessage: lastMsgText,
        lastMessageTime: lastMessage.sendTime,
        lastMsgType: lastMessage.msgType,
        unreadCount: newUnread
      }

      // 将最新会话移动到顶部
      const newSessions = [...sessions.value]
      newSessions.splice(sessionIndex, 1)
      sessions.value = [updated, ...newSessions]
    } else {
      // 新会话：插入到顶部
      const newSession: ChatSession = {
        userId: otherUserId,
        username: `用户${otherUserId}`,
        avatar: '',
        lastMessage: lastMsgText,
        lastMessageTime: lastMessage.sendTime,
        lastMsgType: lastMessage.msgType,
        unreadCount:
          !isMeSender && lastMessage.recvUserId === currentUserId ? 1 : 0
      }
      sessions.value = [newSession, ...sessions.value]
    }
  },
  { deep: true }
)

onUnmounted(() => {
  disconnect()
})
</script>

<style scoped>
.messages-page {
  min-height: 100vh;
  background-color: #f5f5f5;
  padding-bottom: 60px;
}

.empty {
  padding: 4rem 0;
}

.session-item {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  padding: 1rem;
  background-color: #fff;
  border-bottom: 1px solid #eee;
  position: relative;
}

.session-avatar {
  flex-shrink: 0;
}

.session-content {
  flex: 1;
  min-width: 0;
}

.session-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.25rem;
}

.session-username {
  font-size: 0.875rem;
  font-weight: 500;
  color: #333;
}

.session-time {
  font-size: 0.75rem;
  color: #999;
  flex-shrink: 0;
}

.session-message {
  font-size: 0.75rem;
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.message-type {
  color: #1989fa;
  margin-right: 0.25rem;
}

.unread-badge {
  position: absolute;
  top: 0.75rem;
  right: 1rem;
}
</style>


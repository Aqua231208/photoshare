<template>
  <van-tabbar v-model="active" route>
    <van-tabbar-item icon="photo-o" to="/hall">大厅</van-tabbar-item>
    <van-tabbar-item
      icon="photo"
      :to="userStore.token ? '/albums' : '/login'"
      @click="handleTabClick('/albums')"
    >
      相册
    </van-tabbar-item>
    <van-tabbar-item
      icon="plus"
      :to="userStore.token ? '/upload' : '/login'"
      @click="handleTabClick('/upload')"
    >
      上传
    </van-tabbar-item>
    <van-tabbar-item
      icon="chat-o"
      :to="userStore.token ? '/messages' : '/login'"
      @click="handleTabClick('/messages')"
    >
      消息
      <template #badge>
        <van-badge
          v-if="userStore.token && unreadCount > 0"
          :content="unreadCount > 99 ? '99+' : unreadCount"
        />
      </template>
    </van-tabbar-item>
    <van-tabbar-item
      icon="user-o"
      :to="userStore.token ? '/profile' : '/login'"
      @click="handleTabClick('/profile')"
    >
      我的
    </van-tabbar-item>
  </van-tabbar>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getChatSessionList } from '@/api/chat'
import { useWebSocket } from '@/composables/useWebSocket'
import { showFailToast } from 'vant'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const active = ref(0)
const unreadCount = ref(0)

const { connect, disconnect, isConnected, unreadCount: wsUnreadCount } = useWebSocket()

// 处理需要登录的标签页点击
const handleTabClick = (path: string) => {
  if (!userStore.token) {
    showFailToast('请先登录')
    router.push('/login')
  }
}

// 加载未读消息数
const loadUnreadCount = async () => {
  if (!userStore.token) {
    unreadCount.value = 0
    return
  }

  try {
    const res = await getChatSessionList()
    
    // 处理不同的响应数据结构
    let sessionsList: any[] = []
    if (Array.isArray(res)) {
      sessionsList = res
    } else if (res && Array.isArray(res.records)) {
      sessionsList = res.records
    } else if (res && Array.isArray(res.list)) {
      sessionsList = res.list
    } else if (res && res.data && Array.isArray(res.data)) {
      sessionsList = res.data
    }
    
    unreadCount.value = sessionsList.reduce((total, session) => total + (session.unreadCount || 0), 0)
  } catch (error) {
    console.error('加载未读消息数失败', error)
  }
}

watch(
  () => route.path,
  (path) => {
    if (path.startsWith('/hall')) {
      active.value = 0
    } else if (path.startsWith('/albums') || path.startsWith('/album/')) {
      active.value = 1
    } else if (path.startsWith('/upload')) {
      active.value = 2
    } else if (path.startsWith('/messages') || path.startsWith('/chat/')) {
      active.value = 3
    } else if (
      path.startsWith('/profile') ||
      path.startsWith('/collect') ||
      path.startsWith('/browse') ||
      path.startsWith('/orders')
    ) {
      active.value = 4
    }
  },
  { immediate: true }
)

let unreadTimer: number | null = null

onMounted(() => {
  if (userStore.token) {
    loadUnreadCount()
    connect()
    // 定期刷新未读消息数
    unreadTimer = window.setInterval(() => {
      loadUnreadCount()
    }, 30000) // 每30秒刷新一次
  }
})

// 监听 WebSocket 推送的未读总数，实时更新底部消息红点
watch(
  () => wsUnreadCount.value,
  (val) => {
    if (!userStore.token) {
      unreadCount.value = 0
      return
    }
    if (typeof val === 'number' && val >= 0) {
      unreadCount.value = val
    }
  }
)

onUnmounted(() => {
  if (unreadTimer) {
    clearInterval(unreadTimer)
    unreadTimer = null
  }
  disconnect()
})
</script>


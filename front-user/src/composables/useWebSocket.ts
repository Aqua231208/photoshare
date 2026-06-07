import { ref, onUnmounted } from 'vue'
import { useUserStore } from '@/stores/user'
import type { ChatMessage } from '@/types/chat'

export function useWebSocket() {
  const ws = ref<WebSocket | null>(null)
  const isConnected = ref(false)
  const messages = ref<ChatMessage[]>([])
  const unreadCount = ref(0)
  let heartbeatTimer: number | null = null
  let reconnectTimer: number | null = null
  let isDestroyed = false

  const connect = () => {
    if (isDestroyed) return

    const userStore = useUserStore()
    const token = userStore.token
    if (!token) {
      console.warn('未登录，无法建立WebSocket连接')
      return
    }

    let wsUrl = ''
    const wsBaseUrl = import.meta.env.VITE_WS_URL

    if (import.meta.env.DEV) {
      const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
      const host = window.location.host
      wsUrl = `${protocol}//${host}/ws/chat`
    } else if (wsBaseUrl) {
      wsUrl = `${wsBaseUrl}/ws/chat`
    } else {
      const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
      const host = window.location.hostname
      const port = window.location.port || (protocol === 'wss:' ? '443' : '8080')
      wsUrl = `${protocol}//${host}:${port}/ws/chat`
    }

    try {
      ws.value = new WebSocket(wsUrl)

      ws.value.onopen = () => {
        if (isDestroyed) {
          ws.value?.close()
          return
        }
        // 连接建立后首条消息发送认证
        ws.value!.send(JSON.stringify({
          type: 'AUTH',
          data: token
        }))
      }

      ws.value.onmessage = (event) => {
        if (isDestroyed) return
        try {
          const data = JSON.parse(event.data)
          if (data.type === 'PONG') {
            // 认证成功或心跳响应
            if (!isConnected.value) {
              isConnected.value = true
              console.log('WebSocket认证成功')
              startHeartbeat()
            }
          } else if (data.type === 'NEW_MESSAGE') {
            const msg = data.data as ChatMessage
            messages.value.push(msg)
            const currentUserId = userStore.userInfo?.userId
            if (currentUserId && msg.recvUserId === currentUserId) {
              unreadCount.value += 1
            }
          } else if (data.type === 'UNREAD_COUNT') {
            const total = typeof data.data === 'number' ? data.data : data.data?.total
            if (typeof total === 'number') {
              unreadCount.value = total
            }
          }
        } catch (e) {
          console.error('解析WebSocket消息失败', e)
        }
      }

      ws.value.onerror = (error) => {
        console.error('WebSocket错误:', error)
      }

      ws.value.onclose = () => {
        isConnected.value = false
        if (heartbeatTimer) {
          clearInterval(heartbeatTimer)
          heartbeatTimer = null
        }
        if (!isDestroyed) {
          reconnectTimer = window.setTimeout(() => {
            if (!isDestroyed && userStore.token) {
              connect()
            }
          }, 3000)
        }
      }
    } catch (error) {
      console.error('WebSocket连接失败:', error)
    }
  }

  const startHeartbeat = () => {
    if (heartbeatTimer) {
      clearInterval(heartbeatTimer)
    }
    heartbeatTimer = window.setInterval(() => {
      if (isDestroyed) {
        if (heartbeatTimer) {
          clearInterval(heartbeatTimer)
          heartbeatTimer = null
        }
        return
      }
      if (ws.value && ws.value.readyState === WebSocket.OPEN) {
        ws.value.send(JSON.stringify({ type: 'PING', data: null }))
      }
    }, 30000)
  }

  const disconnect = () => {
    isDestroyed = true
    if (reconnectTimer) {
      clearTimeout(reconnectTimer)
      reconnectTimer = null
    }
    if (heartbeatTimer) {
      clearInterval(heartbeatTimer)
      heartbeatTimer = null
    }
    if (ws.value) {
      ws.value.onclose = null
      ws.value.close()
      ws.value = null
    }
    isConnected.value = false
  }

  onUnmounted(() => {
    disconnect()
  })

  return {
    connect,
    disconnect,
    isConnected,
    messages,
    unreadCount
  }
}

import { createApp } from 'vue'
import { createPinia } from 'pinia'
import router from './router'
import App from './App.vue'

// Vant
import Vant from 'vant'
import 'vant/lib/index.css'

// 样式
import './styles/index.css'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)
app.use(Vant)

// 初始化用户信息
import { useUserStore } from './stores/user'
const userStore = useUserStore()
userStore.init()

// 全局错误处理 - 防止未捕获的错误导致应用崩溃
app.config.errorHandler = (err, instance, info) => {
  console.error('全局错误:', err, info)
}

// 页面卸载时清理资源
window.addEventListener('beforeunload', () => {
  // 清理所有定时器
  const highestTimeoutId = setTimeout(() => {}, 0)
  for (let i = 0; i < highestTimeoutId; i++) {
    clearTimeout(i)
    clearInterval(i)
  }
})

app.mount('#app')

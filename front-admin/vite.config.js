import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  server:{
    port:5183,
    
    cors: true,
    proxy: {
      '/api': {
        target: "http://localhost:8080",
        changeOrigin: true,
        ws: true,
        // 按文档保留 /api/v1 前缀，避免被重写成 /v1
        rewrite: (path) => path
      }
    }
  

  },
  plugins: [
    vue(),
    vueDevTools(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
})

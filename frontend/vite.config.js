import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'
import { fileURLToPath, URL } from 'node:url'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  resolve: {
    // 用 @ 指向 src，避免 ./../../ 这种相对路径
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5173,
    // 开发期跨域用代理解决：前端请求 /api/xxx，实际转发到后端 8080
    // 后端接口本身就以 /api 开头，所以不需要 rewrite，直接把 /api 透传过去
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})

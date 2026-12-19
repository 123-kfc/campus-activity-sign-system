import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const request = axios.create({
  // 配合 vite 的 proxy：/api/user/login → http://localhost:8080/api/user/login
  baseURL: '/api',
  timeout: 10000
})

/** 请求拦截：有 token 就自动带在 Authorization 头里 */
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

/** 令牌失效的两个提示语，后端抛出这两种时要把本地登录态清掉 */
function isAuthError(msg) {
  return msg.includes('未登录') || msg.includes('登录已失效')
}

function clearAuth() {
  localStorage.removeItem('token')
  localStorage.removeItem('userInfo')
}

/**
 * 统一处理业务失败。
 *
 * 后端约定：HTTP 200 + { code: 0, msg } 表示业务失败，
 * 参数格式错误才返回 HTTP 400，但响应体仍是同一个 Result 结构，所以两种都要覆盖。
 */
function handleBusinessError(body) {
  const msg = body?.msg || '操作失败'
  if (isAuthError(msg)) {
    clearAuth()
    const current = router.currentRoute.value
    if (current.path !== '/login') {
      router.push({ path: '/login', query: { redirect: current.fullPath } })
    }
  }
  ElMessage.error(msg)
  return Promise.reject(new Error(msg))
}

request.interceptors.response.use(
  (response) => {
    const body = response.data
    // 成功时直接把整个 Result 返回，页面里用 const { data } = await api() 取值
    if (body && body.code === 1) {
      return body
    }
    return handleBusinessError(body)
  },
  (error) => {
    const body = error.response?.data
    if (body && typeof body.code !== 'undefined') {
      return handleBusinessError(body)
    }
    ElMessage.error('网络异常，请检查后端是否已启动')
    return Promise.reject(error)
  }
)

export default request

import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { login as loginApi, logout as logoutApi } from '@/api/user'

/**
 * 当前登录用户状态。
 *
 * token 和 userInfo 同时存 localStorage，刷新页面后路由守卫才能拿到 token，
 * 所以不要只存在内存里。
 */
export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  const isLogin = computed(() => !!token.value)
  const role = computed(() => userInfo.value?.role || '')
  const isAdmin = computed(() => role.value === 'admin')
  // 管理员也能发布活动，所以这里一起放开
  const isPublisher = computed(() => role.value === 'publisher' || role.value === 'admin')

  /** 角色中文名，菜单和标签上直接用 */
  const roleText = computed(() => {
    const map = { student: '学生', publisher: '发布者', admin: '管理员' }
    return map[role.value] || '未登录'
  })

  /** 角色对应的 el-tag 颜色 */
  const roleTagType = computed(() => {
    const map = { student: 'info', publisher: 'warning', admin: 'danger' }
    return map[role.value] || 'info'
  })

  /**
   * 登录，成功后把令牌和用户信息落到本地
   * @param {{ username: string, password: string }} form
   */
  async function login(form) {
    const { data } = await loginApi(form)
    token.value = data.token
    userInfo.value = data.userInfo
    localStorage.setItem('token', data.token)
    localStorage.setItem('userInfo', JSON.stringify(data.userInfo))
    return data
  }

  /** 退出登录：接口失败也照样清本地状态 */
  async function logout() {
    try {
      await logoutApi()
    } catch {
      // 后端 logout 只是占位，出错不影响前端退出
    }
    reset()
  }

  /** 清空登录态 */
  function reset() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  return {
    token,
    userInfo,
    isLogin,
    role,
    roleText,
    roleTagType,
    isAdmin,
    isPublisher,
    login,
    logout,
    reset
  }
})

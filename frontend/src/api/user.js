import request from '@/utils/request'

/**
 * 登录
 * @param {{ username: string, password: string }} data
 * @returns {Promise<{ code: number, msg: string, data: { token: string, userInfo: object } }>}
 */
export function login(data) {
  return request.post('/user/login', data)
}

/** 注册 */
export function register(data) {
  return request.post('/user/register', data)
}

/** 退出登录（后端只是占位，前端删掉本地 token 即可） */
export function logout() {
  return request.post('/user/logout')
}

/** 当前登录用户信息 */
export function getUserInfo() {
  return request.get('/user/info')
}

/** 修改自己的昵称 / 密码 */
export function updateUser(data) {
  return request.post('/user/update', data)
}

/**
 * 注销自己的账号，需要提供登录密码做二次确认
 * @param {string} password
 */
export function cancelUser(password) {
  return request.post('/user/cancel', { password })
}

/**
 * 用户分页查询（管理员）
 * @param {{ pageNum?: number, pageSize?: number, keyword?: string, role?: string, status?: number }} params
 */
export function pageUser(params) {
  return request.get('/user/page', { params })
}

/**
 * 管理员修改指定用户（改角色 / 状态 / 昵称 / 重置密码）
 * @param {{ id: number, nickname?: string, role?: string, status?: number, newPassword?: string }} data
 */
export function adminUpdateUser(data) {
  return request.post('/user/admin/update', data)
}

/** 管理员注销指定账号 */
export function adminDeleteUser(id) {
  return request.post('/user/admin/delete', { id })
}

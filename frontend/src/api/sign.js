import request from '@/utils/request'

/**
 * 活动报名
 * @param {number} activityId 活动 ID
 */
export function signActivity(activityId) {
  return request.post('/sign', { activityId })
}

/** 取消报名 */
export function cancelSign(signId) {
  return request.put(`/sign/${signId}/cancel`)
}

/** 我的报名记录 */
export function pageMySign(params) {
  return request.get('/sign/mine', { params })
}

/**
 * 某个活动的报名名单（发布者 / 管理员）
 * @param {{ activityId: number, pageNum?: number, pageSize?: number, signStatus?: number, userId?: number }} params
 */
export function pageActivitySign(params) {
  return request.get('/sign/page', { params })
}

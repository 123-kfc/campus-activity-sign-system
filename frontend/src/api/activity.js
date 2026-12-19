import request from '@/utils/request'

/**
 * 活动分页列表
 * @param {{ pageNum?: number, pageSize?: number, keyword?: string, activityStatus?: number, publisherId?: number }} params
 */
export function pageActivity(params) {
  return request.get('/activity/page', { params })
}

/** 活动详情 */
export function getActivity(id) {
  return request.get(`/activity/${id}`)
}

/** 发布活动 */
export function publishActivity(data) {
  return request.post('/activity', data)
}

/** 修改活动 */
export function updateActivity(data) {
  return request.put('/activity', data)
}

/**
 * 上架 / 下架
 * @param {number} id 活动 ID
 * @param {number} activityStatus 1 上架，2 下架
 */
export function updateActivityStatus(id, activityStatus) {
  return request.put(`/activity/${id}/status`, null, { params: { activityStatus } })
}

/** 删除活动（逻辑删除） */
export function deleteActivity(id) {
  return request.delete(`/activity/${id}`)
}

/** 我发布的活动 */
export function pageMyActivity(params) {
  return request.get('/activity/mine', { params })
}

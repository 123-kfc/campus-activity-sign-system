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

/**
 * 上传活动封面，返回图片访问地址
 * 不要手动设置 Content-Type，axios 会自动带上 multipart 的 boundary
 * @param {File} file 图片文件
 */
export function uploadCover(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/activity/cover', formData, { timeout: 30000 })
}

/**
 * 上传活动附件，返回附件元信息 { fileName, fileUrl, fileSize, fileExt }
 * 拿到后放进活动表单的 attachments 列表一起提交
 * @param {File} file 附件文件
 */
export function uploadAttachment(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/activity/attachment', formData, { timeout: 60000 })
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

/**
 * 我的活动统计：进行中 / 草稿 / 下架场次与累计报名人次
 * 供「我的活动」页统计卡展示，数字为当前登录用户的真实聚合
 */
export function getMineStats() {
  return request.get('/activity/mine/stats')
}

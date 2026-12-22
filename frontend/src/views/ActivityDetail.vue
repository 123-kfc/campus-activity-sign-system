<template>
  <div v-loading="loading" class="detail-page">
    <div class="top-bar">
      <el-button link class="back-btn" @click="router.push('/activity')">← 返回活动列表</el-button>

      <!-- 发布者本人或管理员才会看到这条管理工具栏 -->
      <div v-if="activity && canManage" class="manage-bar">
        <span class="manage-label">管理</span>
        <el-tooltip
          :disabled="activity.activityStatus !== 2"
          content="活动已下架，无法修改"
          placement="top"
        >
          <span>
            <el-button size="small" :disabled="activity.activityStatus === 2" @click="openEdit">
              编辑
            </el-button>
          </span>
        </el-tooltip>
        <el-button
          size="small"
          :type="activity.activityStatus === 1 ? 'warning' : 'success'"
          :loading="statusUpdating"
          @click="handleToggleStatus"
        >
          {{ activity.activityStatus === 1 ? '下架' : '上架' }}
        </el-button>
        <el-button size="small" @click="goSignList">报名名单</el-button>
        <el-button size="small" type="danger" plain :loading="deleting" @click="handleDelete">
          删除
        </el-button>
      </div>
    </div>

    <template v-if="activity">
      <!-- 上传了封面才显示横幅，没上传时下面 hero 的渐变配色保持原样 -->
      <div v-if="activity.coverUrl" class="hero-cover">
        <img :src="activity.coverUrl" :alt="activity.title" />
      </div>

      <!-- 顶部主视觉：配色与列表页卡片同源，标题与剩余名额一眼可见 -->
      <section class="hero" :style="coverStyle">
        <div class="hero-main">
          <span class="hero-badge" :class="statusClass">{{ activity.activityStatusDesc }}</span>
          <h1 class="hero-title">{{ activity.title }}</h1>
          <p class="hero-meta">
            {{ activity.publisherName }} · 报名 {{ formatTime(activity.signStartTime) }} 至
            {{ formatTime(activity.signEndTime) }}
          </p>
        </div>
        <div class="hero-quota">
          <div class="hero-quota-num">{{ activity.remainingQuota }}</div>
          <div class="hero-quota-label">剩余名额</div>
        </div>
      </section>

      <div class="detail-body">
        <div class="main-col">
          <div class="panel">
            <h3 class="panel-title">活动详情</h3>
            <p class="description">{{ activity.description || '暂无描述' }}</p>
          </div>

          <div v-if="activity.attachments && activity.attachments.length" class="panel">
            <h3 class="panel-title">活动附件</h3>
            <div class="attach-list">
              <a
                v-for="(item, index) in activity.attachments"
                :key="item.id || item.fileUrl || index"
                class="attach-item"
                :href="item.fileUrl"
                :download="item.fileName"
                target="_blank"
                rel="noopener noreferrer"
              >
                <span class="attach-ext">{{ (item.fileExt || '').toUpperCase() }}</span>
                <span class="attach-meta">
                  <span class="attach-name" :title="item.fileName">{{ item.fileName }}</span>
                  <span class="attach-size">{{ formatFileSize(item.fileSize) }}</span>
                </span>
                <span class="attach-download">下载</span>
              </a>
            </div>
          </div>

          <div class="panel">
            <h3 class="panel-title">基本信息</h3>
            <div class="info-grid">
              <div class="info-item">
                <span class="info-label">发布者</span>
                <span class="info-value">{{ activity.publisherName }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">活动状态</span>
                <span class="info-value">{{ activity.activityStatusDesc }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">总名额</span>
                <span class="info-value">{{ activity.totalQuota }} 人</span>
              </div>
              <div class="info-item">
                <span class="info-label">已报名</span>
                <span class="info-value">{{ activity.signedCount }} 人</span>
              </div>
              <div class="info-item">
                <span class="info-label">创建时间</span>
                <span class="info-value">{{ activity.createTime }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">更新时间</span>
                <span class="info-value">{{ activity.updateTime }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧操作栏吸顶，长描述滚动时报名按钮始终可见 -->
        <aside class="side-col">
          <div class="panel action-panel">
            <div class="quota-block">
              <div class="quota-row">
                <span class="quota-label">已报名</span>
                <strong class="quota-value">{{ activity.signedCount }} / {{ activity.totalQuota }}</strong>
              </div>
              <div class="quota-bar">
                <div
                  class="quota-bar-inner"
                  :class="{ 'is-full': activity.remainingQuota <= 0 }"
                  :style="{ width: quotaPercent + '%' }"
                ></div>
              </div>
              <div class="quota-hint">
                {{ activity.remainingQuota > 0 ? `还剩 ${activity.remainingQuota} 个名额` : '名额已满' }}
              </div>
            </div>

            <div class="time-block">
              <div class="time-row">
                <span class="time-label">报名开始</span>
                <span class="time-value">{{ activity.signStartTime }}</span>
              </div>
              <div class="time-row">
                <span class="time-label">报名截止</span>
                <span class="time-value">{{ activity.signEndTime }}</span>
              </div>
            </div>

            <div class="action-area">
              <template v-if="activity.signed">
                <div class="signed-banner">
                  <span class="signed-title">你已报名此活动</span>
                  <span class="signed-desc">名额已为你保留</span>
                </div>
                <el-button
                  type="danger"
                  plain
                  class="action-btn"
                  :loading="submitting"
                  :disabled="!signRecordId"
                  @click="handleCancel"
                >
                  取消报名
                </el-button>
              </template>

              <template v-else-if="userStore.isAdmin">
                <div class="hint-block">管理员不参与报名，可在此查看活动信息</div>
              </template>

              <template v-else-if="!userStore.isLogin">
                <el-button type="primary" class="action-btn" @click="goLogin">登录后报名</el-button>
                <div class="action-tip">登录后即可报名，名额先到先得</div>
              </template>

              <template v-else>
                <el-button
                  type="primary"
                  class="action-btn"
                  :loading="submitting"
                  :disabled="!canSign"
                  @click="handleSign"
                >
                  立即报名
                </el-button>
                <div v-if="signTip" class="action-tip">{{ signTip }}</div>
                <div v-else class="action-tip">报名成功后可在「我的报名」中查看</div>
              </template>
            </div>
          </div>
        </aside>
      </div>
    </template>

    <div v-else-if="!loading" class="panel empty-panel">
      <el-result icon="warning" title="活动不存在" sub-title="可能已被删除，或者还没有上架">
        <template #extra>
          <el-button type="primary" @click="router.push('/activity')">返回活动列表</el-button>
        </template>
      </el-result>
    </div>

    <!-- 编辑弹窗与「我的活动」页共用同一个组件 -->
    <ActivityFormDialog
      v-model="dialogVisible"
      :activity-id="activity?.id"
      :signed-count-hint="activity?.signedCount"
      @success="load"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import ActivityFormDialog from '@/components/ActivityFormDialog.vue'
import { deleteActivity, getActivity, updateActivityStatus } from '@/api/activity'
import { cancelSign as cancelSignApi, pageMySign, signActivity } from '@/api/sign'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activity = ref(null)
const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const statusUpdating = ref(false)
const deleting = ref(false)
/** 取消报名需要报名记录 ID，详情接口不返回，所以单独查一次 */
const signRecordId = ref(null)

/** 与列表页卡片同一套配色，保证同一条活动两处颜色一致 */
const COVERS = [
  'linear-gradient(135deg, #4c7dff, #7aa5ff)',
  'linear-gradient(135deg, #7a6bf5, #9d8ffb)',
  'linear-gradient(135deg, #12b48a, #3fd0a8)',
  'linear-gradient(135deg, #f0913a, #f7b267)',
  'linear-gradient(135deg, #e8638f, #f08fab)',
  'linear-gradient(135deg, #4b5cd6, #6f7ee6)'
]

const coverStyle = computed(() => {
  const id = Number(activity.value?.id || 0)
  return { background: COVERS[id % COVERS.length] }
})

const statusClass = computed(
  () => ({ 0: 'badge-draft', 1: 'badge-open', 2: 'badge-off' }[activity.value?.activityStatus] || 'badge-open')
)

const quotaPercent = computed(() => {
  const a = activity.value
  if (!a || !a.totalQuota) return 0
  const percent = Math.round((a.signedCount / a.totalQuota) * 100)
  return Math.min(100, Math.max(0, percent))
})

const canSign = computed(() => {
  const a = activity.value
  if (!a) return false
  return a.activityStatus === 1 && a.signTimeAvailable && a.remainingQuota > 0 && !a.signed
})

/**
 * 能不能管理这个活动：管理员任意活动，发布者只能管自己的。
 * 后端也会校验一遍，这里只决定按钮显不显示。
 */
const canManage = computed(() => {
  const a = activity.value
  if (!a) return false
  if (userStore.isAdmin) return true
  return userStore.role === 'publisher' && a.publisherId === userStore.userInfo?.id
})

/** 按钮不能点的时候，告诉用户为什么 */
const signTip = computed(() => {
  const a = activity.value
  if (!a) return ''
  if (a.activityStatus === 0) return '活动还是草稿，尚未上架'
  if (a.activityStatus === 2) return '活动已下架，无法报名'
  if (a.remainingQuota <= 0) return '名额已满'
  if (!a.signTimeAvailable) {
    const now = Date.now()
    return now < parseTime(a.signStartTime) ? '报名尚未开始' : '报名已结束'
  }
  return ''
})

/** 后端返回的格式是 yyyy-MM-dd HH:mm:ss，部分浏览器直接 new Date 会得到 Invalid Date */
function parseTime(str) {
  return str ? new Date(str.replace(' ', 'T')).getTime() : 0
}

/** 头部只留月日时分，完整时间在右侧操作栏里展示 */
function formatTime(value) {
  if (!value) return '-'
  return String(value).slice(5, 16)
}

/** 附件大小展示成 B / KB / MB */
function formatFileSize(size) {
  if (!size) return ''
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

async function load() {
  loading.value = true
  try {
    const { data } = await getActivity(route.params.id)
    activity.value = data
    if (userStore.isLogin && data.signed) {
      await loadSignRecord(data.id)
    }
  } catch {
    // 不存在或无权查看（草稿/下架对其他人按不存在处理）
    activity.value = null
  } finally {
    loading.value = false
  }
}

async function loadSignRecord(activityId) {
  try {
    const { data } = await pageMySign({ activityId, signStatus: 1, pageNum: 1, pageSize: 1 })
    signRecordId.value = data.list[0]?.id ?? null
  } catch {
    signRecordId.value = null
  }
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

async function handleSign() {
  try {
    await ElMessageBox.confirm(`确认报名「${activity.value.title}」吗？`, '报名确认', {
      confirmButtonText: '确认报名',
      cancelButtonText: '取消',
      type: 'info'
    })
  } catch {
    return
  }
  submitting.value = true
  try {
    await signActivity(activity.value.id)
    ElMessage.success('报名成功')
    await load()
  } catch {
    // 失败提示由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

async function handleCancel() {
  try {
    await ElMessageBox.confirm('确认取消报名吗？取消后名额会释放给其他人。', '取消报名', {
      confirmButtonText: '确认取消',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch {
    return
  }
  submitting.value = true
  try {
    await cancelSignApi(signRecordId.value)
    ElMessage.success('已取消报名')
    signRecordId.value = null
    await load()
  } catch {
    // 同上
  } finally {
    submitting.value = false
  }
}

function openEdit() {
  dialogVisible.value = true
}

/** 报名名单和「我的活动」页里点进去是同一个页面 */
function goSignList() {
  router.push(`/publisher/activities/${activity.value.id}/signs`)
}

async function handleToggleStatus() {
  const target = activity.value.activityStatus === 1 ? 2 : 1
  const actionText = target === 1 ? '上架' : '下架'

  try {
    await ElMessageBox.confirm(`确认${actionText}「${activity.value.title}」吗？`, `${actionText}确认`, {
      confirmButtonText: `确认${actionText}`,
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }

  statusUpdating.value = true
  try {
    await updateActivityStatus(activity.value.id, target)
    ElMessage.success(`${actionText}成功`)
    await load()
  } catch {
    // 比如"报名已结束，无法上架"，提示由拦截器处理
  } finally {
    statusUpdating.value = false
  }
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm(
      `确认删除「${activity.value.title}」吗？删除后活动不会再出现在任何列表里。` +
        '已有用户报名的活动不能删除。',
      '删除确认',
      { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }

  deleting.value = true
  try {
    await deleteActivity(activity.value.id)
    ElMessage.success('删除成功')
    // 活动已经没了，留在详情页没有意义，回列表
    router.replace('/activity')
  } catch {
    // 有有效报名时后端拒绝，提示由拦截器处理
  } finally {
    deleting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.detail-page {
  min-height: 300px;
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.back-btn {
  font-size: 13px;
  color: var(--app-text-secondary);
}

.manage-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px 6px 14px;
  background-color: #fff;
  border: var(--app-border);
  border-radius: var(--app-radius-control);
}

.manage-label {
  margin-right: 2px;
  font-size: 12px;
  color: var(--app-text-tertiary);
}

.hero-cover {
  height: 220px;
  margin-bottom: 16px;
  overflow: hidden;
  border-radius: var(--app-radius-card);
}

.hero-cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.hero {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 32px 32px;
  color: #fff;
  border-radius: var(--app-radius-card);
}

.hero-main {
  flex: 1;
  min-width: 0;
}

.hero-badge {
  display: inline-block;
  padding: 2px 10px;
  margin-bottom: 12px;
  font-size: 12px;
  border-radius: 4px;
  background-color: rgba(255, 255, 255, 0.22);
}

.badge-open {
  color: #0f6e56;
  background-color: rgba(255, 255, 255, 0.95);
}

.badge-draft {
  color: #646a73;
  background-color: rgba(255, 255, 255, 0.95);
}

.badge-off {
  color: #b26a00;
  background-color: #fff7e6;
}

.hero-title {
  margin: 0 0 10px;
  font-size: 26px;
  font-weight: 600;
  line-height: 1.35;
}

.hero-meta {
  margin: 0;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.86);
}

.hero-quota {
  flex: none;
  padding-left: 28px;
  text-align: center;
  border-left: 1px solid rgba(255, 255, 255, 0.28);
}

.hero-quota-num {
  font-size: 38px;
  font-weight: 600;
  line-height: 1.1;
}

.hero-quota-label {
  margin-top: 4px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.82);
}

.detail-body {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  margin-top: 16px;
}

.main-col {
  flex: 1;
  min-width: 0;
}

.side-col {
  flex: none;
  width: 320px;
}

.panel {
  padding: 20px 22px;
  margin-bottom: 16px;
  background-color: #fff;
  border: var(--app-border);
  border-radius: var(--app-radius-card);
  box-shadow: var(--app-shadow-card);
}

.panel-title {
  margin: 0 0 14px;
  font-size: 15px;
  font-weight: 600;
  color: var(--app-text-primary);
}

.description {
  margin: 0;
  font-size: 14px;
  line-height: 1.9;
  color: #4e5762;
  white-space: pre-wrap;
}

.attach-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.attach-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  color: inherit;
  text-decoration: none;
  background-color: #fafbfc;
  border: 1px solid #eef0f3;
  border-radius: var(--app-radius-control);
  transition: background-color 0.2s, border-color 0.2s;
}

.attach-item:hover {
  background-color: #f4f7ff;
  border-color: #c9d8ff;
}

.attach-ext {
  flex: none;
  min-width: 40px;
  padding: 3px 6px;
  font-size: 11px;
  font-weight: 600;
  text-align: center;
  color: var(--el-color-primary);
  background-color: #eef4ff;
  border-radius: 4px;
}

.attach-meta {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.attach-name {
  overflow: hidden;
  font-size: 14px;
  color: var(--app-text-primary);
  white-space: nowrap;
  text-overflow: ellipsis;
}

.attach-size {
  font-size: 12px;
  color: var(--app-text-tertiary);
}

.attach-download {
  flex: none;
  font-size: 13px;
  color: var(--el-color-primary);
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px 24px;
}

.info-item {
  display: flex;
  gap: 12px;
  font-size: 13px;
}

.info-label {
  flex: none;
  width: 62px;
  color: var(--app-text-tertiary);
}

.info-value {
  color: var(--app-text-primary);
}

.action-panel {
  position: sticky;
  top: 80px;
  padding: 22px;
}

.quota-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 8px;
}

.quota-label {
  font-size: 13px;
  color: var(--app-text-secondary);
}

.quota-value {
  font-size: 18px;
  font-weight: 600;
  color: var(--app-text-primary);
}

.quota-bar {
  height: 6px;
  margin-bottom: 8px;
  overflow: hidden;
  background-color: #f0f2f5;
  border-radius: 3px;
}

.quota-bar-inner {
  height: 100%;
  background-color: var(--el-color-primary);
  border-radius: 3px;
  transition: width 0.3s ease;
}

.quota-bar-inner.is-full {
  background-color: #b9bfc9;
}

.quota-hint {
  margin-bottom: 18px;
  font-size: 12px;
  color: var(--app-text-tertiary);
}

.time-block {
  padding-top: 16px;
  margin-bottom: 18px;
  border-top: 1px solid #f0f2f5;
}

.time-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
  font-size: 13px;
}

.time-label {
  color: var(--app-text-tertiary);
}

.time-value {
  color: var(--app-text-primary);
}

.action-area {
  padding-top: 4px;
}

.action-btn {
  width: 100%;
}

.action-tip {
  margin-top: 10px;
  font-size: 12px;
  text-align: center;
  color: var(--app-text-tertiary);
}

.signed-banner {
  padding: 14px 16px;
  margin-bottom: 12px;
  background-color: #edf9f3;
  border: 1px solid #cdead9;
  border-radius: var(--app-radius-control);
}

.signed-title {
  display: block;
  margin-bottom: 4px;
  font-size: 14px;
  font-weight: 600;
  color: #0f6e56;
}

.signed-desc {
  font-size: 12px;
  color: #3f8f74;
}

.hint-block {
  padding: 12px 14px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--app-text-secondary);
  background-color: #fafbfc;
  border-radius: var(--app-radius-control);
}

.empty-panel {
  padding: 40px 20px;
}

@media (max-width: 900px) {
  .hero-cover {
    height: 160px;
  }

  .detail-body {
    flex-direction: column;
  }

  .side-col {
    width: 100%;
  }

  .action-panel {
    position: static;
  }

  .hero {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
    padding: 24px;
  }

  .hero-quota {
    padding-left: 0;
    text-align: left;
    border-left: none;
  }

  .info-grid {
    grid-template-columns: 1fr;
  }
}
</style>

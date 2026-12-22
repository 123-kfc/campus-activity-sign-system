<template>
  <div class="activity-list">
    <div class="page-header">
      <h2 class="page-title">活动列表</h2>
      <p class="page-desc">学生只看上架活动，发布者还能看到自己未上架的</p>
    </div>

    <div class="filter-bar">
      <el-input
        v-model="query.keyword"
        class="filter-keyword"
        placeholder="搜索活动名称"
        clearable
        @keyup.enter="handleSearch"
      />
      <el-select
        v-if="userStore.isPublisher"
        v-model="query.activityStatus"
        class="filter-status"
        placeholder="全部状态"
        clearable
      >
        <el-option label="草稿" :value="0" />
        <el-option label="上架" :value="1" />
        <el-option label="下架" :value="2" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </div>

    <!-- 首次加载用骨架屏占位，避免页面空白跳动 -->
    <div v-if="loading && !list.length" class="card-grid">
      <div v-for="i in 6" :key="i" class="activity-card skeleton-card">
        <div class="cover cover-placeholder"></div>
        <div class="card-body">
          <el-skeleton animated :rows="3" />
        </div>
      </div>
    </div>

    <div v-else v-loading="loading" class="card-grid-wrap">
      <div v-if="list.length" class="card-grid">
        <article
          v-for="row in list"
          :key="row.id"
          class="activity-card"
          @click="goDetail(row.id)"
        >
          <div class="cover" :style="coverStyle(row.id)">
            <img
              v-if="row.coverUrl"
              class="cover-img"
              :src="row.coverUrl"
              :alt="row.title"
              loading="lazy"
            />
            <div v-if="row.coverUrl" class="cover-shade"></div>
            <span class="cover-publisher">{{ row.publisherName }}</span>
            <span class="status-badge" :class="statusInfo(row).cls">
              {{ statusInfo(row).text }}
            </span>
          </div>

          <div class="card-body">
            <h3 class="card-title" :title="row.title">{{ row.title }}</h3>

            <div class="quota">
              <div class="quota-text">
                <span>已报名 {{ row.signedCount }} / {{ row.totalQuota }}</span>
                <span class="quota-tip">{{ quotaTip(row) }}</span>
              </div>
              <div class="quota-bar">
                <div
                  class="quota-bar-inner"
                  :class="{ 'is-full': row.remainingQuota <= 0 }"
                  :style="{ width: quotaPercent(row) + '%' }"
                ></div>
              </div>
            </div>

            <div class="card-meta">
              <span>报名截止 {{ formatTime(row.signEndTime) }}</span>
            </div>

            <div class="card-footer">
              <el-button size="small" @click.stop="goDetail(row.id)">详情</el-button>
              <el-button
                v-if="canSign(row)"
                size="small"
                type="primary"
                :loading="signingId === row.id"
                @click.stop="handleSign(row)"
              >
                立即报名
              </el-button>
              <el-button v-else-if="row.remainingQuota <= 0" size="small" disabled>
                名额已满
              </el-button>
            </div>
          </div>
        </article>
      </div>

      <el-empty v-else description="暂无活动" />
    </div>

    <el-pagination
      v-model:current-page="query.pageNum"
      v-model:page-size="query.pageSize"
      class="pagination"
      :total="total"
      :page-sizes="[9, 12, 24]"
      layout="total, sizes, prev, pager, next"
      @size-change="load"
      @current-change="load"
    />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageActivity } from '@/api/activity'
import { signActivity } from '@/api/sign'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const list = ref([])
const total = ref(0)
const loading = ref(false)
const signingId = ref(null)

const query = reactive({
  pageNum: 1,
  pageSize: 9,
  keyword: '',
  activityStatus: null
})

/**
 * 封面配色：按活动 ID 取色，保证同一个活动每次打开颜色一致，
 * 没有真实封面图时也能有辨识度，不出现灰色占位图
 */
const COVERS = [
  'linear-gradient(135deg, #4c7dff, #7aa5ff)',
  'linear-gradient(135deg, #7a6bf5, #9d8ffb)',
  'linear-gradient(135deg, #12b48a, #3fd0a8)',
  'linear-gradient(135deg, #f0913a, #f7b267)',
  'linear-gradient(135deg, #e8638f, #f08fab)',
  'linear-gradient(135deg, #4b5cd6, #6f7ee6)'
]

function coverStyle(id) {
  return { background: COVERS[Number(id || 0) % COVERS.length] }
}

/** 状态角标：草稿、下架优先，其次是名额是否已满 */
function statusInfo(row) {
  if (row.activityStatus === 0) return { text: '草稿', cls: 'badge-draft' }
  if (row.activityStatus === 2) return { text: '已下架', cls: 'badge-off' }
  if (row.remainingQuota <= 0) return { text: '已满', cls: 'badge-full' }
  return { text: '报名中', cls: 'badge-open' }
}

function quotaPercent(row) {
  if (!row.totalQuota) return 0
  const percent = (row.signedCount / row.totalQuota) * 100
  return Math.min(100, Math.round(percent))
}

function quotaTip(row) {
  if (row.remainingQuota <= 0) return '名额已满'
  return `剩 ${row.remainingQuota} 个名额`
}

/** 后端返回的是 "yyyy-MM-dd HH:mm:ss"，卡片上只留月日时分 */
function formatTime(value) {
  if (!value) return '-'
  return String(value).slice(5, 16)
}

/** 只有上架、还有名额、且当前身份能报名时才显示报名按钮 */
function canSign(row) {
  if (userStore.isAdmin) return false
  return row.activityStatus === 1 && row.remainingQuota > 0
}

async function load() {
  loading.value = true
  try {
    const params = {
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword || undefined,
      activityStatus: query.activityStatus ?? undefined
    }
    const { data } = await pageActivity(params)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  load()
}

function handleReset() {
  query.keyword = ''
  query.activityStatus = null
  query.pageNum = 1
  load()
}

function goDetail(id) {
  router.push(`/activity/${id}`)
}

async function handleSign(row) {
  if (!userStore.isLogin) {
    // 未登录先跳登录，登录后回到当前页
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  try {
    await ElMessageBox.confirm(`确认报名「${row.title}」吗？`, '报名确认', {
      confirmButtonText: '确认报名',
      cancelButtonText: '取消',
      type: 'info'
    })
  } catch {
    return
  }

  signingId.value = row.id
  try {
    await signActivity(row.id)
    ElMessage.success('报名成功')
    // 名额变了，重新拉一次列表
    load()
  } catch {
    // 失败提示由拦截器统一处理，比如"活动名额已满"、"请勿重复报名"
  } finally {
    signingId.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.filter-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  margin-bottom: 18px;
  background-color: #fff;
  border: var(--app-border);
  border-radius: var(--app-radius-card);
}

.filter-keyword {
  width: 240px;
}

.filter-status {
  width: 130px;
}

.card-grid-wrap {
  min-height: 240px;
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(290px, 1fr));
  gap: 16px;
}

.activity-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background-color: #fff;
  border: var(--app-border);
  border-radius: var(--app-radius-card);
  box-shadow: var(--app-shadow-card);
  cursor: pointer;
  transition: transform var(--app-transition), box-shadow var(--app-transition),
    border-color var(--app-transition);
}

.activity-card:hover {
  transform: translateY(-3px);
  border-color: #d6e2ff;
  box-shadow: var(--app-shadow-hover);
}

.skeleton-card {
  cursor: default;
}

.skeleton-card:hover {
  transform: none;
  border-color: #e8ebf0;
  box-shadow: var(--app-shadow-card);
}

.cover {
  position: relative;
  display: flex;
  align-items: flex-end;
  height: 96px;
  padding: 12px 14px;
}

.cover-placeholder {
  background-color: #f2f4f7;
}

/* 上传了封面就铺满整个封面区；没上传时下面的渐变色块保持原样 */
.cover-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* 压一层深色渐变，保证白色发布者文字在浅色图片上仍然可读 */
.cover-shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(0, 0, 0, 0.5), rgba(0, 0, 0, 0) 70%);
}

.cover-publisher {
  position: relative;
  z-index: 1;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.92);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.status-badge {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 1;
  padding: 2px 8px;
  font-size: 12px;
  border-radius: 4px;
  background-color: rgba(255, 255, 255, 0.22);
  color: #fff;
  backdrop-filter: blur(2px);
}

.badge-open {
  background-color: rgba(255, 255, 255, 0.95);
  color: #0f6e56;
}

.badge-full {
  background-color: #fff1f0;
  color: #c0392b;
}

.badge-draft {
  background-color: rgba(255, 255, 255, 0.95);
  color: #646a73;
}

.badge-off {
  background-color: #fff7e6;
  color: #b26a00;
}

.card-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  padding: 14px;
}

.card-title {
  display: -webkit-box;
  height: 42px;
  margin: 0 0 12px;
  overflow: hidden;
  font-size: 15px;
  font-weight: 600;
  line-height: 21px;
  color: var(--app-text-primary);
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.quota-text {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 6px;
  font-size: 12px;
  color: var(--app-text-secondary);
}

.quota-tip {
  color: var(--app-text-tertiary);
}

.quota-bar {
  height: 4px;
  margin-bottom: 12px;
  overflow: hidden;
  background-color: #f0f2f5;
  border-radius: 2px;
}

.quota-bar-inner {
  height: 100%;
  background-color: var(--el-color-primary);
  border-radius: 2px;
  transition: width 0.3s ease;
}

.quota-bar-inner.is-full {
  background-color: #b9bfc9;
}

.card-meta {
  margin-bottom: 14px;
  font-size: 12px;
  color: var(--app-text-tertiary);
}

.card-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: auto;
}

.card-footer .el-button + .el-button {
  margin-left: 0;
}

.pagination {
  margin-top: 20px;
  justify-content: flex-end;
}
</style>

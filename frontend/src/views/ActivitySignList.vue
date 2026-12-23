<template>
  <div class="sign-list-page">
    <div class="page-head">
      <el-button link class="back-btn" @click="router.back()">← 返回</el-button>
      <p class="page-title">报名名单</p>
    </div>

    <!-- 活动信息条：数据来自详情接口，进度条用真实报名数 -->
    <div class="activity-banner" v-loading="activityLoading">
      <div class="banner-info">
        <p class="banner-title">
          {{ activity.title || '加载中…' }}
          <el-tag v-if="activity.activityStatusDesc" size="small" :type="statusTagType">
            {{ activity.activityStatusDesc }}
          </el-tag>
        </p>
        <p class="banner-meta">
          报名窗口 {{ activity.signStartTime || '—' }} ~ {{ activity.signEndTime || '—' }}
        </p>
      </div>
      <div class="banner-quota">
        <div class="banner-quota-nums">
          <span>已报名 {{ activity.signedCount ?? 0 }}</span>
          <span class="banner-quota-total">/ {{ activity.totalQuota ?? 0 }}</span>
        </div>
        <div class="quota-bar">
          <div
            class="quota-bar-inner"
            :class="{ 'is-full': (activity.remainingQuota ?? 1) <= 0 }"
            :style="{ width: bannerPercent + '%' }"
          ></div>
        </div>
      </div>
    </div>

    <div class="filter-card">
      <el-radio-group v-model="query.signStatus" class="filter-radio" @change="handleSearch">
        <el-radio-button :value="1">已报名</el-radio-button>
        <el-radio-button :value="2">已取消</el-radio-button>
        <el-radio-button :value="null">全部</el-radio-button>
      </el-radio-group>
      <el-input
        v-model="query.userId"
        placeholder="按用户 ID 精确查询"
        clearable
        class="filter-select"
        @keyup.enter="handleSearch"
      />
      <div class="filter-spacer"></div>
      <el-button :loading="exporting" @click="handleExportCsv">导出名单 CSV</el-button>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="list">
        <el-table-column label="报名人" min-width="200">
          <template #default="{ row }">
            <span class="avatar-dot">{{ avatarChar(row.nickname || row.username) }}</span>
            <span class="nickname">{{ row.nickname }}</span>
            <span class="username">（{{ row.username }}）</span>
          </template>
        </el-table-column>
        <el-table-column prop="userId" label="用户 ID" width="90" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.signStatus === 1 ? 'success' : 'info'">
              {{ row.signStatusDesc }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="signTime" label="报名时间" width="160" />
        <el-table-column label="取消时间" width="160">
          <template #default="{ row }">{{ row.cancelTime || '—' }}</template>
        </el-table-column>
        <template #empty>
          <el-empty description="还没有人报名" />
        </template>
      </el-table>

      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        class="pagination"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="load"
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getActivity } from '@/api/activity'
import { pageActivitySign } from '@/api/sign'

const route = useRoute()
const router = useRouter()

const activityId = Number(route.params.id)

const activity = ref({})
const list = ref([])
const total = ref(0)
const loading = ref(false)
const activityLoading = ref(false)
const exporting = ref(false)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  // 名单默认只看已报名的，取消的人不占名额
  signStatus: 1,
  userId: ''
})

const statusTagType = computed(
  () => ({ 0: 'info', 1: 'success', 2: 'warning' }[activity.value.activityStatus] || 'info')
)

const bannerPercent = computed(() => {
  const a = activity.value
  if (!a || !a.totalQuota) return 0
  return Math.min(100, Math.max(0, Math.round(((a.signedCount || 0) / a.totalQuota) * 100)))
})

function avatarChar(name) {
  return (name || '?').slice(0, 1).toUpperCase()
}

async function loadActivity() {
  activityLoading.value = true
  try {
    const { data } = await getActivity(activityId)
    activity.value = data
  } catch {
    // 活动不存在或无权查看时，提示由拦截器处理
  } finally {
    activityLoading.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const { data } = await pageActivitySign({
      activityId,
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      signStatus: query.signStatus ?? undefined,
      userId: query.userId ? Number(query.userId) : undefined
    })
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
  query.signStatus = 1
  query.userId = ''
  query.pageNum = 1
  load()
}

/**
 * 导出名单 CSV：按当前筛选条件分页拉全量，前端拼 CSV 下载。
 * 带 BOM 头，Excel 打开中文不乱码；超过 2000 条提示缩小范围。
 */
async function handleExportCsv() {
  if (total.value === 0) {
    ElMessage.info('当前筛选条件下没有可导出的记录')
    return
  }
  if (total.value > 2000) {
    ElMessage.warning('记录超过 2000 条，请先按状态筛选缩小范围再导出')
    return
  }

  exporting.value = true
  try {
    const pageSize = 100
    const pageCount = Math.ceil(total.value / pageSize)
    const rows = []
    for (let page = 1; page <= pageCount; page++) {
      const { data } = await pageActivitySign({
        activityId,
        pageNum: page,
        pageSize,
        signStatus: query.signStatus ?? undefined,
        userId: query.userId ? Number(query.userId) : undefined
      })
      rows.push(...data.list)
    }

    const header = ['昵称', '账号', '用户ID', '状态', '报名时间', '取消时间']
    const lines = rows.map((r) =>
      [
        r.nickname,
        r.username,
        r.userId,
        r.signStatusDesc,
        r.signTime,
        r.cancelTime || ''
      ]
        .map((cell) => `"${String(cell ?? '').replaceAll('"', '""')}"`)
        .join(',')
    )
    // BOM 头让 Excel 正确识别 UTF-8
    const csv = '\uFEFF' + header.join(',') + '\n' + lines.join('\n')
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `报名名单-${activity.value.title || activityId}.csv`
    link.click()
    URL.revokeObjectURL(url)
    ElMessage.success(`已导出 ${rows.length} 条记录`)
  } catch {
    ElMessage.error('导出失败，请稍后重试')
  } finally {
    exporting.value = false
  }
}

onMounted(() => {
  loadActivity()
  load()
})
</script>

<style scoped>
.sign-list-page {
  min-height: 300px;
}

.page-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--app-text-primary);
}

.back-btn {
  font-size: 13px;
  color: var(--app-text-tertiary);
}

.activity-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 14px 18px;
  margin-bottom: 16px;
  background-color: #fff;
  border: var(--app-border);
  border-radius: var(--app-radius-card);
}

.banner-title {
  margin: 0 0 6px;
  font-size: 15px;
  font-weight: 600;
  color: var(--app-text-primary);
}

.banner-meta {
  margin: 0;
  font-size: 12px;
  color: var(--app-text-tertiary);
}

.banner-quota {
  flex: none;
  width: 220px;
}

.banner-quota-nums {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: var(--app-text-secondary);
}

.banner-quota-total {
  color: var(--app-text-tertiary);
}

.banner-quota .quota-bar {
  height: 6px;
  margin-top: 6px;
}

.nickname {
  color: var(--app-text-primary);
}

.username {
  font-size: 12px;
  color: var(--app-text-tertiary);
}

.filter-spacer {
  flex: 1;
}

.pagination {
  margin-top: 14px;
  justify-content: flex-end;
}
</style>

<template>
  <div class="mine-page">
    <div class="page-head">
      <p class="page-title">我的活动</p>
      <el-button type="primary" @click="openCreate">+ 新建活动</el-button>
    </div>

    <!-- 统计卡：数字来自 /api/activity/mine/stats，当前登录用户的真实聚合 -->
    <div class="stats-row" v-loading="statsLoading">
      <div class="stat-card">
        <p class="stat-label">进行中</p>
        <p class="stat-value is-ongoing">{{ stats.ongoingCount ?? 0 }}<span class="stat-unit">场</span></p>
      </div>
      <div class="stat-card">
        <p class="stat-label">草稿</p>
        <p class="stat-value is-draft">{{ stats.draftCount ?? 0 }}<span class="stat-unit">场</span></p>
      </div>
      <div class="stat-card">
        <p class="stat-label">下架</p>
        <p class="stat-value is-offline">{{ stats.offlineCount ?? 0 }}<span class="stat-unit">场</span></p>
      </div>
      <div class="stat-card">
        <p class="stat-label">累计报名</p>
        <p class="stat-value is-signs">{{ stats.totalSigns ?? 0 }}<span class="stat-unit">人次</span></p>
      </div>
    </div>

    <div class="filter-card">
      <el-input
        v-model="query.keyword"
        placeholder="搜索活动名称"
        clearable
        class="filter-input"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="query.activityStatus" placeholder="全部状态" clearable class="filter-select">
        <el-option label="草稿" :value="0" />
        <el-option label="上架" :value="1" />
        <el-option label="下架" :value="2" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="list">
        <el-table-column prop="title" label="活动名称" min-width="180" show-overflow-tooltip />
        <el-table-column label="名额" width="130">
          <template #default="{ row }">
            <div class="quota-cell">
              <div class="quota-bar">
                <div
                  class="quota-bar-inner"
                  :class="{ 'is-full': row.remainingQuota <= 0 }"
                  :style="{ width: quotaPercent(row) + '%' }"
                ></div>
              </div>
              <p class="quota-text">{{ row.signedCount }} / {{ row.totalQuota }}</p>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="报名时间" min-width="260">
          <template #default="{ row }">
            <span class="time-range">{{ row.signStartTime }} ~ {{ row.signEndTime }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.activityStatus)">
              {{ row.activityStatusDesc }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <!-- 已下架的活动后端不允许修改，这里直接禁用 -->
            <el-tooltip
              :disabled="row.activityStatus !== 2"
              content="活动已下架，无法修改"
              placement="top"
            >
              <span>
                <el-button link type="primary" :disabled="row.activityStatus === 2" @click="openEdit(row)">
                  编辑
                </el-button>
              </span>
            </el-tooltip>
            <el-button
              link
              :type="row.activityStatus === 1 ? 'warning' : 'success'"
              :loading="statusUpdatingId === row.id"
              @click="handleToggleStatus(row)"
            >
              {{ row.activityStatus === 1 ? '下架' : '上架' }}
            </el-button>
            <el-button link type="primary" @click="goSignList(row)">名单</el-button>
            <el-button link type="danger" :loading="deletingId === row.id" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="还没有发布过活动">
            <el-button type="primary" @click="openCreate">发布第一个活动</el-button>
          </el-empty>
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

    <!-- 发布 / 编辑，表单项抽成了公共组件，详情页也用同一个 -->
    <ActivityFormDialog
      v-model="dialogVisible"
      :activity-id="editingId"
      @success="loadStats"
    />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import ActivityFormDialog from '@/components/ActivityFormDialog.vue'
import { deleteActivity, getMineStats, pageMyActivity, updateActivityStatus } from '@/api/activity'

const router = useRouter()

const list = ref([])
const total = ref(0)
const loading = ref(false)
const statsLoading = ref(false)
const stats = ref({})
const statusUpdatingId = ref(null)
const deletingId = ref(null)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  activityStatus: null
})

const dialogVisible = ref(false)
/** 编辑时传活动 id，null 表示新增 */
const editingId = ref(null)

function statusTagType(status) {
  return { 0: 'info', 1: 'success', 2: 'warning' }[status] || 'info'
}

function quotaPercent(row) {
  if (!row.totalQuota) return 0
  const percent = Math.round(((row.signedCount || 0) / row.totalQuota) * 100)
  return Math.min(100, Math.max(0, percent))
}

async function loadStats() {
  statsLoading.value = true
  try {
    const { data } = await getMineStats()
    stats.value = data
  } catch {
    // 统计拿不到就保持 0 展示，不影响列表
  } finally {
    statsLoading.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const { data } = await pageMyActivity({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword || undefined,
      activityStatus: query.activityStatus ?? undefined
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
  query.keyword = ''
  query.activityStatus = null
  query.pageNum = 1
  load()
}

function openCreate() {
  editingId.value = null
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  dialogVisible.value = true
}

async function handleToggleStatus(row) {
  const target = row.activityStatus === 1 ? 2 : 1
  const actionText = target === 1 ? '上架' : '下架'

  try {
    await ElMessageBox.confirm(`确认${actionText}「${row.title}」吗？`, `${actionText}确认`, {
      confirmButtonText: `确认${actionText}`,
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }

  statusUpdatingId.value = row.id
  try {
    await updateActivityStatus(row.id, target)
    ElMessage.success(`${actionText}成功`)
    load()
    loadStats()
  } catch {
    // 比如"报名已结束，无法上架"，提示由拦截器处理
  } finally {
    statusUpdatingId.value = null
  }
}

/** 跳到该活动的报名名单 */
function goSignList(row) {
  router.push(`/publisher/activities/${row.id}/signs`)
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确认删除「${row.title}」吗？删除后活动不会再出现在任何列表里。` +
        '已有用户报名的活动不能删除。',
      '删除确认',
      { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }

  deletingId.value = row.id
  try {
    await deleteActivity(row.id)
    ElMessage.success('删除成功')
    // 删的是当前页最后一条时，往后退一页，避免停在空页
    if (list.value.length === 1 && query.pageNum > 1) {
      query.pageNum -= 1
    }
    load()
    loadStats()
  } catch {
    // 有有效报名时后端返回"该活动已有用户报名，无法删除"，提示由拦截器处理
  } finally {
    deletingId.value = null
  }
}

onMounted(() => {
  load()
  loadStats()
})
</script>

<style scoped>
.mine-page {
  min-height: 300px;
}

.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--app-text-primary);
}

.time-range {
  font-size: 13px;
  color: var(--app-text-secondary);
}

.pagination {
  margin-top: 14px;
  justify-content: flex-end;
}
</style>

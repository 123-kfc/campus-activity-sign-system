<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <div class="title-area">
          <span>报名名单</span>
          <el-divider direction="vertical" />
          <span class="activity-title">{{ activity.title || '加载中…' }}</span>
          <el-tag v-if="activity.activityStatusDesc" size="small" :type="statusTagType">
            {{ activity.activityStatusDesc }}
          </el-tag>
        </div>
        <el-button @click="router.back()">返回</el-button>
      </div>
    </template>

    <div class="summary">
      已报名 <strong>{{ activity.signedCount ?? 0 }}</strong> 人 ·
      总名额 <strong>{{ activity.totalQuota ?? 0 }}</strong> ·
      剩余 <strong>{{ activity.remainingQuota ?? 0 }}</strong>
    </div>

    <el-form :inline="true" class="filter" @submit.prevent>
      <el-form-item label="报名状态">
        <el-radio-group v-model="query.signStatus" @change="handleSearch">
          <el-radio-button :value="1">已报名</el-radio-button>
          <el-radio-button :value="2">已取消</el-radio-button>
          <el-radio-button :value="null">全部</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="用户 ID">
        <el-input
          v-model="query.userId"
          placeholder="精确查询某个用户"
          clearable
          style="width: 180px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="list" border stripe>
      <el-table-column label="报名人" min-width="180">
        <template #default="{ row }">
          <span class="nickname">{{ row.nickname }}</span>
          <span class="username">（{{ row.username }}）</span>
        </template>
      </el-table-column>
      <el-table-column prop="userId" label="用户 ID" width="100" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag size="small" :type="row.signStatus === 1 ? 'success' : 'info'">
            {{ row.signStatusDesc }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="signTime" label="报名时间" width="170" />
      <el-table-column label="取消时间" width="170">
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
  </el-card>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getActivity } from '@/api/activity'
import { pageActivitySign } from '@/api/sign'

const route = useRoute()
const router = useRouter()

const activityId = Number(route.params.id)

const activity = ref({})
const list = ref([])
const total = ref(0)
const loading = ref(false)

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

async function loadActivity() {
  try {
    const { data } = await getActivity(activityId)
    activity.value = data
  } catch {
    // 活动不存在或无权查看时，提示由拦截器处理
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

onMounted(() => {
  loadActivity()
  load()
})
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.title-area {
  display: flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
}

.activity-title {
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 320px;
}

.summary {
  margin-bottom: 16px;
  padding: 10px 14px;
  font-size: 13px;
  color: #606266;
  background-color: #f5f7fa;
  border-radius: 6px;
}

.filter {
  margin-bottom: 8px;
}

.nickname {
  color: #303133;
}

.username {
  color: #909399;
  font-size: 12px;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>

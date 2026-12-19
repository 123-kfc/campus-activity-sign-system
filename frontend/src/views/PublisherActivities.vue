<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>我的活动</span>
        <el-button type="primary" @click="openCreate">发布活动</el-button>
      </div>
    </template>

    <el-form :inline="true" class="filter" @submit.prevent>
      <el-form-item label="关键字">
        <el-input
          v-model="query.keyword"
          placeholder="活动名称"
          clearable
          style="width: 200px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.activityStatus" placeholder="全部" clearable style="width: 120px">
          <el-option label="草稿" :value="0" />
          <el-option label="上架" :value="1" />
          <el-option label="下架" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="list" border stripe>
      <el-table-column prop="title" label="活动名称" min-width="180" show-overflow-tooltip />
      <el-table-column label="名额" width="110">
        <template #default="{ row }">{{ row.signedCount }} / {{ row.totalQuota }}</template>
      </el-table-column>
      <el-table-column label="报名时间" min-width="300">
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
      <el-table-column label="操作" width="300" fixed="right">
        <template #default="{ row }">
          <!-- 已下架的活动后端不允许修改，这里直接禁用 -->
          <el-tooltip
            :disabled="row.activityStatus !== 2"
            content="活动已下架，无法修改"
            placement="top"
          >
            <span>
              <el-button size="small" :disabled="row.activityStatus === 2" @click="openEdit(row)">
                编辑
              </el-button>
            </span>
          </el-tooltip>

          <el-button
            size="small"
            :type="row.activityStatus === 1 ? 'warning' : 'success'"
            :loading="statusUpdatingId === row.id"
            @click="handleToggleStatus(row)"
          >
            {{ row.activityStatus === 1 ? '下架' : '上架' }}
          </el-button>

          <el-button size="small" @click="goSignList(row)">名单</el-button>

          <el-button
            size="small"
            type="danger"
            plain
            :loading="deletingId === row.id"
            @click="handleDelete(row)"
          >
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

    <!-- 发布 / 编辑，表单项抽成了公共组件，详情页也用同一个 -->
    <ActivityFormDialog
      v-model="dialogVisible"
      :activity-id="editingId"
      @success="load"
    />
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import ActivityFormDialog from '@/components/ActivityFormDialog.vue'
import { deleteActivity, pageMyActivity, updateActivityStatus } from '@/api/activity'

const router = useRouter()

const list = ref([])
const total = ref(0)
const loading = ref(false)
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
  } catch {
    // 有有效报名时后端返回"该活动已有用户报名，无法删除"，提示由拦截器处理
  } finally {
    deletingId.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.filter {
  margin-bottom: 8px;
}

.time-range {
  font-size: 13px;
  color: #606266;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>

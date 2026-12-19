<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>我的报名</span>
        <span class="tip">取消后名额会立即释放，报名结束的活动不能取消</span>
      </div>
    </template>

    <el-radio-group v-model="query.signStatus" class="filter" @change="handleFilterChange">
      <el-radio-button :value="null">全部</el-radio-button>
      <el-radio-button :value="1">已报名</el-radio-button>
      <el-radio-button :value="2">已取消</el-radio-button>
    </el-radio-group>

    <el-table v-loading="loading" :data="list" border stripe>
      <el-table-column label="活动名称" min-width="200">
        <template #default="{ row }">
          <!-- 活动被删除时后端会把标题兜底成"活动已删除"，这种就别给链接了 -->
          <span v-if="row.activityTitle === DELETED_TITLE" class="deleted-title">
            {{ row.activityTitle }}
          </span>
          <el-link v-else type="primary" :underline="false" @click="goDetail(row.activityId)">
            {{ row.activityTitle }}
          </el-link>
        </template>
      </el-table-column>
      <el-table-column label="报名状态" width="110">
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
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.signStatus === 1"
            size="small"
            type="danger"
            plain
            :loading="cancelingId === row.id"
            @click="handleCancel(row)"
          >
            取消报名
          </el-button>
          <el-button v-else size="small" disabled>已取消</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="还没有报名记录，去活动列表看看吧">
          <el-button type="primary" @click="router.push('/activity')">浏览活动</el-button>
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
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { cancelSign, pageMySign } from '@/api/sign'

/** 与后端 ActivitySignServiceImpl.ACTIVITY_DELETED_TITLE 保持一致 */
const DELETED_TITLE = '活动已删除'

const router = useRouter()

const list = ref([])
const total = ref(0)
const loading = ref(false)
const cancelingId = ref(null)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  // null 表示不筛选，后端会把 null 当成"不过滤状态"
  signStatus: null
})

async function load() {
  loading.value = true
  try {
    const { data } = await pageMySign({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      signStatus: query.signStatus ?? undefined
    })
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function handleFilterChange() {
  query.pageNum = 1
  load()
}

function goDetail(activityId) {
  router.push(`/activity/${activityId}`)
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm(`确认取消「${row.activityTitle}」的报名吗？`, '取消报名', {
      confirmButtonText: '确认取消',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch {
    return
  }

  cancelingId.value = row.id
  try {
    await cancelSign(row.id)
    ElMessage.success('已取消报名')
    load()
  } catch {
    // 失败提示由请求拦截器统一处理，比如"报名已结束，无法取消报名"
  } finally {
    cancelingId.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
}

.tip {
  font-size: 12px;
  font-weight: normal;
  color: #909399;
}

.filter {
  margin-bottom: 16px;
}

.deleted-title {
  color: #c0c4cc;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>

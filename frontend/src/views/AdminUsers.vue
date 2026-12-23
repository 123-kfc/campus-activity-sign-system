<template>
  <div class="admin-page">
    <div class="page-head">
      <p class="page-title">用户管理</p>
      <span class="page-tip">已注销的账号不会出现在列表里；不能修改或注销自己的账号</span>
    </div>

    <!-- 统计卡：全部来自分页接口的 total，真实数据 -->
    <div class="stats-row" v-loading="statsLoading">
      <div class="stat-card">
        <p class="stat-label">总用户</p>
        <p class="stat-value">{{ stats.total ?? 0 }}</p>
      </div>
      <div class="stat-card">
        <p class="stat-label">学生</p>
        <p class="stat-value is-signs">{{ stats.student ?? 0 }}</p>
      </div>
      <div class="stat-card">
        <p class="stat-label">发布者</p>
        <p class="stat-value is-ongoing">{{ stats.publisher ?? 0 }}</p>
      </div>
      <div class="stat-card">
        <p class="stat-label">禁用中</p>
        <p class="stat-value is-danger">{{ stats.disabled ?? 0 }}</p>
      </div>
    </div>

    <div class="filter-card">
      <el-input
        v-model="query.keyword"
        placeholder="搜索账号或昵称"
        clearable
        class="filter-input"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="query.role" placeholder="全部角色" clearable class="filter-select">
        <el-option label="学生" value="student" />
        <el-option label="发布者" value="publisher" />
        <el-option label="管理员" value="admin" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable class="filter-select filter-select-sm">
        <el-option label="正常" :value="1" />
        <el-option label="禁用" :value="0" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="list">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <span class="avatar-dot" :class="`avatar-${row.role}`">
              {{ avatarChar(row.nickname || row.username) }}
            </span>
            <span class="username">{{ row.username }}</span>
            <span class="user-nick"> / {{ row.nickname }}</span>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <span class="role-tag" :class="`role-${row.role}`">{{ row.roleDesc }}</span>
          </template>
        </el-table-column>
        <el-table-column label="账号状态" width="90">
          <template #default="{ row }">
            <!-- 自己的账号不允许在这里禁用，防止管理员把自己锁在门外 -->
            <el-tooltip :disabled="!isSelf(row)" content="不能在这里操作自己的账号" placement="top">
              <span>
                <el-switch
                  :model-value="row.status"
                  :loading="statusUpdatingId === row.id"
                  :disabled="isSelf(row)"
                  @change="(val) => handleToggleStatus(row, val)"
                />
              </span>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="160" />
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <template v-if="isSelf(row)">
              <el-tooltip content="不能在这里操作自己的账号，请到个人中心" placement="top">
                <span>
                  <el-button link type="primary" disabled>编辑</el-button>
                  <el-button link type="danger" disabled>注销</el-button>
                </span>
              </el-tooltip>
            </template>
            <template v-else>
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" :loading="deletingId === row.id" @click="handleDelete(row)">
                注销
              </el-button>
            </template>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="没有符合条件的用户" />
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

    <!-- 编辑用户 -->
    <el-dialog v-model="dialogVisible" title="编辑用户" width="520px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="账号">
          <el-input :model-value="form.username" disabled />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model.trim="form.nickname" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="form.role" style="width: 100%">
            <el-option label="学生" value="student" />
            <el-option label="发布者" value="publisher" />
            <el-option label="管理员" value="admin" />
          </el-select>
          <div class="form-tip">改成发布者后，对方重新登录才能发布活动</div>
        </el-form-item>
        <el-form-item label="账号状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
          <div class="form-tip">禁用后对方无法重新登录，但已登录的令牌会失效前仍然可用</div>
        </el-form-item>
        <el-form-item label="重置密码" prop="newPassword">
          <el-input
            v-model="form.newPassword"
            type="password"
            show-password
            placeholder="留空表示不修改"
            autocomplete="new-password"
          />
          <div class="form-tip">管理员重置密码不需要原密码，6~50 位</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminDeleteUser, adminUpdateUser, pageUser } from '@/api/user'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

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
  role: '',
  status: null
})

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()
const form = reactive({
  id: null,
  username: '',
  nickname: '',
  role: '',
  status: 1,
  newPassword: ''
})

const rules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { max: 50, message: '昵称长度不能超过 50 个字符', trigger: 'blur' }
  ],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
  status: [{ required: true, message: '请选择账号状态', trigger: 'change' }],
  newPassword: [
    {
      validator: (rule, value, callback) => {
        if (!value) {
          callback()
        } else if (value.length < 6 || value.length > 50) {
          callback(new Error('密码长度需在 6~50 个字符之间'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

function avatarChar(name) {
  return (name || '?').slice(0, 1).toUpperCase()
}

function isSelf(row) {
  return row.id === userStore.userInfo?.id
}

/**
 * 统计卡数据：4 张卡分别对应分页接口的 total，
 * 只取 1 条就能拿到 total，代价可控；全部真实数据，不编造。
 */
async function loadStats() {
  statsLoading.value = true
  try {
    const base = { pageNum: 1, pageSize: 1 }
    const [all, student, publisher, disabled] = await Promise.all([
      pageUser({ ...base }),
      pageUser({ ...base, role: 'student' }),
      pageUser({ ...base, role: 'publisher' }),
      pageUser({ ...base, status: 0 })
    ])
    stats.value = {
      total: all.data.total,
      student: student.data.total,
      publisher: publisher.data.total,
      disabled: disabled.data.total
    }
  } catch {
    // 统计拿不到保持 0，不影响列表
  } finally {
    statsLoading.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const { data } = await pageUser({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword || undefined,
      role: query.role || undefined,
      status: query.status ?? undefined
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
  query.role = ''
  query.status = null
  query.pageNum = 1
  load()
}

/**
 * 行内开关切换启用 / 禁用。
 * 带全量字段调 admin/update，避免后端把昵称、角色覆盖掉；
 * 禁用是危险动作，先弹确认；启用直接执行。
 */
async function handleToggleStatus(row, next) {
  const actionText = next === 1 ? '启用' : '禁用'
  if (next === 0) {
    try {
      await ElMessageBox.confirm(
        `确认禁用「${row.nickname}（${row.username}）」吗？禁用后该账号无法登录。`,
        '禁用确认',
        { confirmButtonText: '确认禁用', cancelButtonText: '取消', type: 'warning' }
      )
    } catch {
      return
    }
  }

  statusUpdatingId.value = row.id
  try {
    await adminUpdateUser({ id: row.id, nickname: row.nickname, role: row.role, status: next })
    ElMessage.success(`${actionText}成功`)
    load()
    loadStats()
  } catch {
    // 最后一个可用管理员之类的提示由拦截器处理
  } finally {
    statusUpdatingId.value = null
  }
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    username: row.username,
    nickname: row.nickname,
    role: row.role,
    status: row.status,
    newPassword: ''
  })
  formRef.value?.clearValidate()
  dialogVisible.value = true
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const payload = {
    id: form.id,
    nickname: form.nickname,
    role: form.role,
    status: form.status
  }
  // 只有填了才传，留空表示不重置密码
  if (form.newPassword) {
    payload.newPassword = form.newPassword
  }

  submitting.value = true
  try {
    await adminUpdateUser(payload)
    ElMessage.success('修改成功')
    dialogVisible.value = false
    load()
    loadStats()
  } catch {
    // 最后一个可用管理员之类的提示由拦截器处理
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确认注销「${row.nickname}（${row.username}）」吗？注销后该账号无法登录，` +
        '历史报名记录会保留。',
      '注销确认',
      { confirmButtonText: '确认注销', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }

  deletingId.value = row.id
  try {
    await adminDeleteUser(row.id)
    ElMessage.success('已注销')
    // 注销的是当前页最后一条时往后退一页
    if (list.value.length === 1 && query.pageNum > 1) {
      query.pageNum -= 1
    }
    load()
    loadStats()
  } catch {
    // 最后一个可用管理员等提示由拦截器处理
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
.admin-page {
  min-height: 300px;
}

.page-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--app-text-primary);
}

.page-tip {
  font-size: 12px;
  color: var(--app-text-tertiary);
}

.username {
  color: var(--app-text-primary);
}

.user-nick {
  font-size: 12px;
  color: var(--app-text-tertiary);
}

/* 角色彩色标签：学生蓝 / 发布者绿 / 管理员紫 */
.role-tag {
  padding: 2px 8px;
  font-size: 12px;
  border-radius: 4px;
}

.role-student {
  color: #3370ff;
  background-color: #eef4ff;
}

.role-publisher {
  color: #0f6e56;
  background-color: #e8f6f0;
}

.role-admin {
  color: #534ab7;
  background-color: #f1ecfe;
}

/* 头像底色随角色变化 */
.avatar-student {
  color: #3370ff;
  background-color: #eef4ff;
}

.avatar-publisher {
  color: #0f6e56;
  background-color: #e8f6f0;
}

.avatar-admin {
  color: #534ab7;
  background-color: #f1ecfe;
}

.filter-select-sm {
  width: 110px;
}

.form-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}

.pagination {
  margin-top: 14px;
  justify-content: flex-end;
}
</style>

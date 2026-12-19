<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>用户管理</span>
        <span class="tip">已注销的账号不会出现在列表里；不能修改或注销自己的账号</span>
      </div>
    </template>

    <el-form :inline="true" class="filter" @submit.prevent>
      <el-form-item label="关键字">
        <el-input
          v-model="query.keyword"
          placeholder="账号或昵称"
          clearable
          style="width: 200px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item label="角色">
        <el-select v-model="query.role" placeholder="全部" clearable style="width: 130px">
          <el-option label="学生" value="student" />
          <el-option label="发布者" value="publisher" />
          <el-option label="管理员" value="admin" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
          <el-option label="正常" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="list" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="username" label="账号" min-width="140" />
      <el-table-column prop="nickname" label="昵称" min-width="140" show-overflow-tooltip />
      <el-table-column label="角色" width="110">
        <template #default="{ row }">
          <el-tag size="small" :type="roleTagType(row.role)">{{ row.roleDesc }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'">
            {{ row.status === 1 ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="注册时间" width="170" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <template v-if="isSelf(row)">
            <el-tooltip content="不能在这里操作自己的账号，请到个人中心" placement="top">
              <span>
                <el-button size="small" disabled>编辑</el-button>
                <el-button size="small" type="danger" plain disabled>注销</el-button>
              </span>
            </el-tooltip>
          </template>
          <template v-else>
            <el-button size="small" @click="openEdit(row)">编辑</el-button>
            <el-button
              size="small"
              type="danger"
              plain
              :loading="deletingId === row.id"
              @click="handleDelete(row)"
            >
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
  </el-card>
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

function roleTagType(role) {
  return { student: 'info', publisher: 'warning', admin: 'danger' }[role] || 'info'
}

function isSelf(row) {
  return row.id === userStore.userInfo?.id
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
  } catch {
    // 最后一个可用管理员等提示由拦截器处理
  } finally {
    deletingId.value = null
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
  margin-bottom: 8px;
}

.form-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>

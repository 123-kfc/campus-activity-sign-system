<template>
  <div class="profile">
    <el-card shadow="never">
      <template #header>账号信息</template>
      <el-descriptions :column="3" border>
        <el-descriptions-item label="账号">{{ info.username }}</el-descriptions-item>
        <el-descriptions-item label="昵称">{{ info.nickname }}</el-descriptions-item>
        <el-descriptions-item label="角色">
          <el-tag size="small" :type="userStore.roleTagType">{{ info.roleDesc }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="用户 ID">{{ info.id }}</el-descriptions-item>
        <el-descriptions-item label="账号状态">
          <el-tag size="small" :type="info.status === 1 ? 'success' : 'danger'">
            {{ info.status === 1 ? '正常' : '禁用' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="注册时间">{{ info.createTime }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-row :gutter="16" class="row">
      <!-- 修改昵称 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>修改昵称</template>
          <el-form ref="nicknameFormRef" :model="nicknameForm" :rules="nicknameRules" label-width="60px">
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model.trim="nicknameForm.nickname" maxlength="50" show-word-limit />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="nicknameLoading" @click="submitNickname">
                保存
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <!-- 修改密码 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>修改密码</template>
          <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="80px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="passwordForm.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="passwordForm.newPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="passwordLoading" @click="submitPassword">
                修改密码
              </el-button>
              <el-button @click="resetPasswordForm">重置</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>

    <!-- 注销账号 -->
    <el-card shadow="never" class="row">
      <template #header>危险操作</template>
      <div class="danger-box">
        <div>
          <div class="danger-title">注销账号</div>
          <div class="danger-desc">
            注销后无法再登录，历史报名记录会保留；同名账号可以重新注册，但会是全新的账号。
          </div>
        </div>
        <el-button type="danger" plain @click="openCancelDialog">注销账号</el-button>
      </div>
    </el-card>

    <el-dialog v-model="cancelDialogVisible" title="注销账号" width="420px">
      <el-alert
        type="warning"
        :closable="false"
        title="此操作不可撤销"
        description="注销后该账号将无法登录，请确认后再操作。"
        class="dialog-alert"
      />
      <el-form ref="cancelFormRef" :model="cancelForm" :rules="cancelRules" label-width="60px">
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="cancelForm.password"
            type="password"
            show-password
            placeholder="请输入当前登录密码"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cancelDialogVisible = false">取消</el-button>
        <el-button type="danger" :loading="cancelLoading" @click="submitCancel">确认注销</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { cancelUser, getUserInfo, updateUser } from '@/api/user'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const info = reactive({
  id: null,
  username: '',
  nickname: '',
  role: '',
  roleDesc: '',
  status: 1,
  createTime: ''
})

const nicknameFormRef = ref()
const nicknameLoading = ref(false)
const nicknameForm = reactive({ nickname: '' })
const nicknameRules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { max: 50, message: '昵称长度不能超过 50 个字符', trigger: 'blur' }
  ]
}

const passwordFormRef = ref()
const passwordLoading = ref(false)
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

/** 新密码和原密码不能相同，前端先拦一次，省得白跑一趟接口 */
function validateNewPassword(rule, value, callback) {
  if (!value) {
    callback(new Error('请输入新密码'))
  } else if (value.length < 6 || value.length > 50) {
    callback(new Error('密码长度需在 6~50 个字符之间'))
  } else if (value === passwordForm.oldPassword) {
    callback(new Error('新密码不能与原密码相同'))
  } else {
    callback()
  }
}

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [{ validator: validateNewPassword, trigger: 'blur' }],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

const cancelDialogVisible = ref(false)
const cancelFormRef = ref()
const cancelLoading = ref(false)
const cancelForm = reactive({ password: '' })
const cancelRules = {
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

/** 拉一次最新信息并同步到本地，保证展示的不是过期数据 */
async function load() {
  try {
    const { data } = await getUserInfo()
    Object.assign(info, data)
    nicknameForm.nickname = data.nickname
    userStore.userInfo = data
    localStorage.setItem('userInfo', JSON.stringify(data))
  } catch {
    // token 失效时拦截器会跳登录页
  }
}

async function submitNickname() {
  const valid = await nicknameFormRef.value.validate().catch(() => false)
  if (!valid) return
  if (nicknameForm.nickname === info.nickname) {
    ElMessage.info('昵称没有变化')
    return
  }

  nicknameLoading.value = true
  try {
    await updateUser({ nickname: nicknameForm.nickname })
    ElMessage.success('昵称已修改')
    await load()
  } catch {
    // 失败提示由拦截器统一处理
  } finally {
    nicknameLoading.value = false
  }
}

async function submitPassword() {
  const valid = await passwordFormRef.value.validate().catch(() => false)
  if (!valid) return

  passwordLoading.value = true
  try {
    await updateUser({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码已修改，下次登录请使用新密码')
    resetPasswordForm()
  } catch {
    // 原密码错误等提示由拦截器处理
  } finally {
    passwordLoading.value = false
  }
}

function resetPasswordForm() {
  passwordFormRef.value?.resetFields()
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
}

function openCancelDialog() {
  cancelForm.password = ''
  cancelDialogVisible.value = true
}

async function submitCancel() {
  const valid = await cancelFormRef.value.validate().catch(() => false)
  if (!valid) return

  cancelLoading.value = true
  try {
    await cancelUser(cancelForm.password)
    cancelDialogVisible.value = false
    userStore.reset()
    ElMessage.success('账号已注销')
    router.replace('/login')
  } catch {
    // 密码错、最后一个管理员等提示由拦截器处理
  } finally {
    cancelLoading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.row {
  margin-top: 16px;
}

.danger-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

.danger-title {
  font-size: 14px;
  font-weight: 600;
  color: #f56c6c;
  margin-bottom: 6px;
}

.danger-desc {
  font-size: 12px;
  color: #909399;
  line-height: 1.6;
}

.dialog-alert {
  margin-bottom: 16px;
}
</style>

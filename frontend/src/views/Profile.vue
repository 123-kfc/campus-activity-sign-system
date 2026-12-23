<template>
  <div class="profile">
    <div class="profile-grid">
      <!-- 左侧信息卡：头像、角色与账号元信息 -->
      <aside class="profile-side">
        <div class="side-card">
          <div class="profile-avatar">{{ avatarChar }}</div>
          <p class="profile-nickname">{{ info.nickname }}</p>
          <p class="profile-username">@{{ info.username }}</p>
          <span class="role-tag" :class="`role-${info.role}`">{{ info.roleDesc }}</span>

          <div class="meta-block">
            <div class="meta-row">
              <span class="meta-label">用户 ID</span>
              <span class="meta-value">{{ info.id }}</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">账号状态</span>
              <span class="meta-value" :class="info.status === 1 ? 'is-ok' : 'is-bad'">
                {{ info.status === 1 ? '正常' : '禁用' }}
              </span>
            </div>
            <div class="meta-row">
              <span class="meta-label">注册时间</span>
              <span class="meta-value">{{ info.createTime }}</span>
            </div>
          </div>
        </div>
      </aside>

      <!-- 右侧操作卡 -->
      <div class="profile-main">
        <div class="panel">
          <p class="panel-title">修改昵称</p>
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
        </div>

        <div class="panel">
          <p class="panel-title">修改密码</p>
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
        </div>

        <div class="panel panel-danger">
          <div class="danger-box">
            <div>
              <div class="danger-title">注销账号</div>
              <div class="danger-desc">
                注销后无法再登录，历史报名记录会保留；同名账号可以重新注册，但会是全新的账号。
              </div>
            </div>
            <el-button type="danger" plain @click="openCancelDialog">注销账号</el-button>
          </div>
        </div>
      </div>
    </div>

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
import { computed, onMounted, reactive, ref } from 'vue'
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

/** 左侧大头像取昵称首字 */
const avatarChar = computed(() => (info.nickname || info.username || '?').slice(0, 1).toUpperCase())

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
.profile {
  min-height: 300px;
}

.profile-grid {
  display: flex;
  align-items: flex-start;
  gap: 16px;
}

.profile-side {
  flex: none;
  width: 240px;
}

.side-card {
  padding: 26px 22px;
  text-align: center;
  background-color: #fff;
  border: var(--app-border);
  border-radius: var(--app-radius-card);
}

.profile-avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 72px;
  height: 72px;
  margin: 0 auto 14px;
  font-size: 30px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #3370ff, #7aa5ff);
  border-radius: 50%;
}

.profile-nickname {
  margin: 0;
  font-size: 17px;
  font-weight: 600;
  color: var(--app-text-primary);
}

.profile-username {
  margin: 2px 0 12px;
  font-size: 12px;
  color: var(--app-text-tertiary);
}

.role-tag {
  display: inline-block;
  padding: 2px 10px;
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

.meta-block {
  padding-top: 16px;
  margin-top: 18px;
  text-align: left;
  border-top: 1px solid #f0f2f5;
}

.meta-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
  font-size: 13px;
}

.meta-label {
  color: var(--app-text-tertiary);
}

.meta-value {
  color: var(--app-text-primary);
}

.meta-value.is-ok {
  color: #0f6e56;
}

.meta-value.is-bad {
  color: #d4537e;
}

.profile-main {
  flex: 1;
  min-width: 0;
}

.panel {
  padding: 20px 24px;
  margin-bottom: 16px;
  background-color: #fff;
  border: var(--app-border);
  border-radius: var(--app-radius-card);
}

.panel-title {
  margin: 0 0 16px;
  font-size: 15px;
  font-weight: 600;
  color: var(--app-text-primary);
}

.panel-danger {
  padding: 18px 24px;
}

.danger-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

.danger-title {
  margin-bottom: 6px;
  font-size: 14px;
  font-weight: 600;
  color: #f56c6c;
}

.danger-desc {
  font-size: 12px;
  line-height: 1.6;
  color: var(--app-text-tertiary);
}

.dialog-alert {
  margin-bottom: 16px;
}

@media (max-width: 860px) {
  .profile-grid {
    flex-direction: column;
  }

  .profile-side {
    width: 100%;
  }
}
</style>

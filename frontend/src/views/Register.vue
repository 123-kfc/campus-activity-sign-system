<template>
  <AuthShell
    title="创建账号"
    subtitle="注册后默认为学生身份，可浏览并报名活动"
    brand-title="加入校园活动的第一站"
    brand-desc="注册一个账号，热门活动的报名名额先到先得。"
    :points="['学生账号即可报名所有上架活动', '报名记录随时查看与取消', '名额变化实时同步']"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="0" size="large">
      <el-form-item prop="username">
        <p class="field-label">账号</p>
        <el-input
          v-model.trim="form.username"
          placeholder="登录用，最长 50 字符"
          clearable
          :prefix-icon="User"
        />
      </el-form-item>
      <el-form-item prop="password">
        <p class="field-label">密码</p>
        <el-input
          v-model="form.password"
          type="password"
          placeholder="6~50 位"
          show-password
          :prefix-icon="Lock"
        />
      </el-form-item>
      <el-form-item prop="confirmPassword">
        <p class="field-label">确认密码</p>
        <el-input
          v-model="form.confirmPassword"
          type="password"
          placeholder="再次输入密码"
          show-password
          :prefix-icon="Lock"
          @keyup.enter="submit"
        />
      </el-form-item>
      <el-form-item prop="nickname">
        <p class="field-label">昵称</p>
        <el-input v-model.trim="form.nickname" placeholder="可选，不填就用账号" clearable :prefix-icon="UserFilled" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" class="submit-btn" :loading="loading" @click="submit">
          注 册
        </el-button>
      </el-form-item>
    </el-form>

    <template #footer>
      已有账号？
      <el-link type="primary" :underline="false" @click="goLogin">返回登录</el-link>
    </template>
  </AuthShell>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User, UserFilled } from '@element-plus/icons-vue'
import AuthShell from '@/components/AuthShell.vue'
import { register } from '@/api/user'

const route = useRoute()
const router = useRouter()

const formRef = ref()
const loading = ref(false)
const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  nickname: ''
})

/** UTF-8 字节数：BCrypt 只取前 72 字节，超了会被静默截断 */
function byteLength(str) {
  return new TextEncoder().encode(str).length
}

const rules = {
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { max: 50, message: '账号长度不能超过 50 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value.length < 6 || value.length > 50) {
          callback(new Error('密码长度需在 6~50 个字符之间'))
        } else if (byteLength(value) > 72) {
          callback(new Error('密码过长，请控制在 72 字节以内'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== form.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  nickname: [{ max: 50, message: '昵称长度不能超过 50 个字符', trigger: 'blur' }]
}

async function submit() {
  if (loading.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await register({
      username: form.username,
      password: form.password,
      confirmPassword: form.confirmPassword,
      // 昵称留空就不传，后端会用账号补齐
      nickname: form.nickname || undefined
    })
    ElMessage.success('注册成功，请登录')
    router.replace({ path: '/login', query: route.query.redirect ? { redirect: route.query.redirect } : {} })
  } catch {
    // 「账号已存在」等提示由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}

function goLogin() {
  router.replace({ path: '/login', query: route.query.redirect ? { redirect: route.query.redirect } : {} })
}
</script>

<style scoped>
.field-label {
  margin: 0 0 6px;
  font-size: 13px;
  line-height: 1;
  color: #4e5969;
}

.submit-btn {
  width: 100%;
  height: 48px;
  margin-top: 6px;
  font-size: 16px;
}

.el-form :deep(.el-input--large) {
  --el-input-height: 44px;
}
</style>

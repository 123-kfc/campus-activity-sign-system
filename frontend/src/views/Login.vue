<template>
  <AuthShell
    title="欢迎回来"
    subtitle="登录后即可浏览活动、查看报名记录"
    brand-desc="发布、报名、名单管理，一个系统完成。"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="0" size="large">
      <el-form-item prop="username">
        <p class="field-label">账号</p>
        <el-input
          v-model.trim="form.username"
          placeholder="请输入账号"
          clearable
          :prefix-icon="User"
          @keyup.enter="submit"
        />
      </el-form-item>
      <el-form-item prop="password">
        <p class="field-label">密码</p>
        <el-input
          v-model="form.password"
          type="password"
          placeholder="请输入密码"
          show-password
          :prefix-icon="Lock"
          @keyup.enter="submit"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" class="submit-btn" :loading="loading" @click="submit">
          登 录
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 演示账号一键填充：只预填表单，不自动提交，仍走正常校验与登录接口 -->
    <div class="demo-row">
      <span class="demo-label">演示账号一键填充</span>
      <div class="demo-chips">
        <button type="button" class="demo-chip" @click="fillDemo('demo_stu')">学生</button>
        <button type="button" class="demo-chip" @click="fillDemo('demo_pub')">发布者</button>
        <button type="button" class="demo-chip" @click="fillDemo('demo_admin')">管理员</button>
      </div>
    </div>

    <template #footer>
      还没有账号？
      <el-link type="primary" :underline="false" @click="goRegister">立即注册</el-link>
    </template>
  </AuthShell>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import AuthShell from '@/components/AuthShell.vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

/** 预填演示账号密码，方便演示和访客体验；不自动提交 */
function fillDemo(account) {
  form.username = account
  form.password = '123456'
  formRef.value?.clearValidate()
}

async function submit() {
  if (loading.value) return
  // 表单校验不过时 validate 会 reject，直接中断
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await userStore.login({ ...form })
    ElMessage.success('登录成功')
    // 守卫拦截时带了 redirect，登录后回到原来要去的页面
    router.replace(route.query.redirect || '/activity')
  } catch {
    // 失败提示已由请求拦截器统一弹出，这里不用重复处理
  } finally {
    loading.value = false
  }
}

function goRegister() {
  // 带上 redirect，注册完登录后还能回到原来要去的页面
  router.push({ path: '/register', query: route.query.redirect ? { redirect: route.query.redirect } : {} })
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

/* 输入框加高到 44px，大屏上不显小 */
.el-form :deep(.el-input--large) {
  --el-input-height: 44px;
}

.demo-row {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed #e5e8ed;
}

.demo-label {
  display: block;
  margin-bottom: 8px;
  font-size: 13px;
  color: #86909c;
}

.demo-chips {
  display: flex;
  gap: 8px;
}

.demo-chip {
  flex: 1;
  padding: 6px 0;
  font-size: 13px;
  text-align: center;
  color: #3370ff;
  cursor: pointer;
  background-color: #eef4ff;
  border: 1px solid #b5d4f4;
  border-radius: 999px;
  transition: background-color 0.2s, border-color 0.2s;
}

.demo-chip:hover {
  background-color: #e0ecff;
  border-color: #85b7eb;
}
</style>

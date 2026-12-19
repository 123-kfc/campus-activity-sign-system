<template>
  <AuthShell
    title="欢迎回来"
    subtitle="登录后即可浏览活动、查看报名记录"
    brand-desc="发布、报名、名单管理，一个系统完成。"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="0" size="large">
      <el-form-item prop="username">
        <el-input
          v-model.trim="form.username"
          placeholder="请输入账号"
          clearable
          @keyup.enter="submit"
        />
      </el-form-item>
      <el-form-item prop="password">
        <el-input
          v-model="form.password"
          type="password"
          placeholder="请输入密码"
          show-password
          @keyup.enter="submit"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" class="submit-btn" :loading="loading" @click="submit">
          登 录
        </el-button>
      </el-form-item>
    </el-form>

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
.submit-btn {
  width: 100%;
  margin-top: 4px;
}
</style>

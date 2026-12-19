<template>
  <el-container class="layout">
    <el-header class="header">
      <div class="header-inner">
        <div class="logo" @click="router.push('/activity')">
          <span class="logo-mark">活</span>
          <span class="logo-text">活动报名系统</span>
        </div>

        <el-menu
          :default-active="activeMenu"
          mode="horizontal"
          router
          :ellipsis="false"
          class="menu"
        >
          <el-menu-item index="/activity">活动列表</el-menu-item>
          <!-- 管理员不参与报名，所以没有"我的报名" -->
          <el-menu-item v-if="showMySign" index="/my-sign">我的报名</el-menu-item>
          <el-menu-item v-if="userStore.isPublisher" index="/publisher/activities">
            我的活动
          </el-menu-item>
          <el-menu-item v-if="userStore.isAdmin" index="/admin/users">用户管理</el-menu-item>
        </el-menu>

        <div class="user-area">
          <template v-if="userStore.isLogin">
            <el-tag size="small" :type="userStore.roleTagType">{{ userStore.roleText }}</el-tag>
            <el-dropdown trigger="click" @command="handleCommand">
              <span class="user-name">{{ userStore.userInfo?.nickname }}</span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <el-button v-else type="primary" @click="goLogin">登录</el-button>
        </div>
      </div>
    </el-header>

    <el-main class="main">
      <div class="content">
        <router-view />
      </div>
    </el-main>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

/** 当前高亮的菜单项，直接取路由路径 */
const activeMenu = computed(() => route.path)

/** 学生和发布者才有报名记录可看 */
const showMySign = computed(() => userStore.isLogin && !userStore.isAdmin)

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

async function handleCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  if (command === 'logout') {
    await userStore.logout()
    ElMessage.success('已退出登录')
    router.replace('/login')
  }
}
</script>

<style scoped>
.layout {
  min-height: 100%;
}

.header {
  position: sticky;
  top: 0;
  z-index: 10;
  padding: 0;
  background-color: rgba(255, 255, 255, 0.96);
  border-bottom: var(--app-border);
  backdrop-filter: blur(8px);
}

.header-inner {
  display: flex;
  align-items: center;
  gap: 24px;
  max-width: 1200px;
  height: 60px;
  margin: 0 auto;
  padding: 0 16px;
}

.logo {
  display: flex;
  flex: none;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  white-space: nowrap;
}

.logo-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  background-color: var(--el-color-primary);
  border-radius: 8px;
}

.logo-text {
  font-size: 16px;
  font-weight: 600;
  color: var(--app-text-primary);
}

.menu {
  flex: 1;
  border-bottom: none;
}

.user-area {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: none;
}

.user-name {
  font-size: 14px;
  color: var(--app-text-primary);
  cursor: pointer;
  outline: none;
}

.main {
  padding: 24px 16px 40px;
}

.content {
  max-width: 1200px;
  margin: 0 auto;
}
</style>

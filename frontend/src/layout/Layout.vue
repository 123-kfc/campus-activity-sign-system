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
            <el-dropdown trigger="click" @command="handleCommand">
              <span class="user-chip">
                <span class="user-avatar">{{ avatarChar }}</span>
                <span class="user-nick">{{ userStore.userInfo?.nickname }}</span>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item disabled>{{ userStore.roleText }}</el-dropdown-item>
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

/** 导航栏头像取昵称首字 */
const avatarChar = computed(() =>
  (userStore.userInfo?.nickname || userStore.userInfo?.username || '?').slice(0, 1).toUpperCase()
)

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
/* 方案 A 背景：顶部淡蓝光晕向下融入浅灰，配两个低透明度圆环装饰 */
.layout {
  position: relative;
  min-height: 100%;
  overflow-x: hidden;
  background:
    radial-gradient(1000px 340px at 50% -100px, rgba(51, 112, 255, 0.09), transparent 70%),
    linear-gradient(180deg, #eef2f8 0%, #f5f7fa 320px, #f2f4f8 100%);
}

/* 右上圆环：与登录页品牌区的装饰语言呼应 */
.layout::before {
  position: absolute;
  top: 36px;
  right: -140px;
  width: 340px;
  height: 340px;
  content: '';
  pointer-events: none;
  border: 44px solid rgba(51, 112, 255, 0.05);
  border-radius: 50%;
}

/* 左下淡色圆：给长页面底部一点重量 */
.layout::after {
  position: absolute;
  bottom: -180px;
  left: -170px;
  width: 400px;
  height: 400px;
  content: '';
  pointer-events: none;
  background-color: rgba(51, 112, 255, 0.04);
  border-radius: 50%;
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

/* 当前页菜单加粗，定位感更强 */
.menu :deep(.el-menu-item.is-active) {
  font-weight: 600;
}

.user-area {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: none;
}

/* 头像 + 昵称组合，替代原来的标签 + 纯文字 */
.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}

.user-avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  font-size: 13px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #3370ff, #7aa5ff);
  border-radius: 50%;
}

.user-nick {
  font-size: 14px;
  color: var(--app-text-primary);
}

.main {
  position: relative;
  z-index: 1;
  padding: 24px 16px 40px;
}

.content {
  max-width: 1200px;
  margin: 0 auto;
}
</style>

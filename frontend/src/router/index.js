import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layout/Layout.vue'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/Register.vue'),
    meta: { public: true, title: '注册' }
  },
  {
    // 登录后所有页面都套在 Layout 里，菜单按角色渲染
    path: '/',
    component: Layout,
    children: [
      { path: '', redirect: '/activity' },
      {
        path: 'activity',
        name: 'activity-list',
        component: () => import('@/views/ActivityList.vue'),
        // 活动列表是公开页面，未登录也能浏览
        meta: { public: true, title: '活动列表' }
      },
      {
        path: 'activity/:id',
        name: 'activity-detail',
        component: () => import('@/views/ActivityDetail.vue'),
        meta: { public: true, title: '活动详情' }
      },
      {
        path: 'my-sign',
        name: 'my-sign',
        component: () => import('@/views/MySign.vue'),
        meta: { title: '我的报名' }
      },
      {
        path: 'publisher/activities',
        name: 'publisher-activities',
        component: () => import('@/views/PublisherActivities.vue'),
        meta: { roles: ['publisher', 'admin'], title: '我的活动' }
      },
      {
        path: 'publisher/activities/:id/signs',
        name: 'activity-signs',
        component: () => import('@/views/ActivitySignList.vue'),
        meta: { roles: ['publisher', 'admin'], title: '报名名单' }
      },
      {
        path: 'admin/users',
        name: 'admin-users',
        component: () => import('@/views/AdminUsers.vue'),
        meta: { roles: ['admin'], title: '用户管理' }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人中心' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFound.vue'),
    meta: { public: true, title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

/**
 * 路由守卫：标题、登录校验、角色校验。
 *
 * meta.public 为 true 的页面不需要登录；meta.roles 限制能进的角色（后端接口还会再校验一次）。
 */
router.beforeEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} - 活动报名系统` : '活动报名系统'

  if (to.meta.public) {
    return true
  }

  const token = localStorage.getItem('token')
  if (!token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (to.meta.roles) {
    const role = JSON.parse(localStorage.getItem('userInfo') || '{}').role
    if (!to.meta.roles.includes(role)) {
      return { path: '/activity' }
    }
  }

  return true
})

export default router

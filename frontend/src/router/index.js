import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/auth'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/news/:id',
    name: 'PublicNewsDetail',
    component: () => import('@/views/PublicNewsDetail.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/policy',
    name: 'Policy',
    component: () => import('@/views/Policy.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/policy/:id',
    name: 'PublicPolicyDetail',
    component: () => import('@/views/PublicPolicyDetail.vue'),
    meta: { requiresAuth: true }
  },
  // 个人资料和设置页面 - 使用直接路由，无侧边栏
  {
    path: '/user/profile',
    name: 'UserProfile',
    component: () => import('@/views/UserProfile.vue'),
    meta: { requiresAuth: true, title: '个人资料' }
  },
  {
    path: '/user/settings',
    name: 'UserSettings',
    component: () => import('@/views/UserSettings.vue'),
    meta: { requiresAuth: true, title: '设置' }
  },
  {
    path: '/user/identity-library',
    name: 'IdentityLibrary',
    component: () => import('@/views/IdentityLibrary.vue'),
    meta: { requiresAuth: true, title: '身份库' }
  },
  {
    path: '/user/violations',
    name: 'UserViolations',
    component: () => import('@/views/UserViolations.vue'),
    meta: { requiresAuth: true, title: '违规记录' }
  },

  // 管理员三维大屏（独立全屏页面）
  {
    path: '/admin/monitor',
    name: 'AdminMonitor',
    component: () => import('@/views/AdminMonitor.vue'),
    meta: { requiresAuth: true, requiresAdmin: true, title: '态势监控' }
  },
  // 管理员路由
  {
    path: '/admin',
    component: () => import('@/layout/AdminLayout.vue'),
    redirect: '/admin/monitor',
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      {
        path: 'airspace',
        name: 'AdminAirspace',
        component: () => import('@/views/Airspace.vue'),
        meta: { title: '空域管理' }
      },
      {
        path: 'approvals',
        name: 'AdminApprovals',
        component: () => import('@/views/AdminApprovals.vue'),
        meta: { title: '申请审批' }
      },
      {
        path: 'risks',
        name: 'AdminRisks',
        component: () => import('@/views/AdminRisks.vue'),
        meta: { title: '风险预警' }
      },
      {
        path: 'notifications',
        name: 'AdminNotifications',
        component: () => import('@/views/AdminNotifications.vue'),
        meta: { title: '任务通知' }
      },
      {
        path: 'statistics',
        name: 'AdminStatistics',
        component: () => import('@/views/AdminStatistics.vue'),
        meta: { title: '数据统计' }
      },
      {
        path: 'news',
        name: 'AdminNews',
        component: () => import('@/views/AdminNews.vue'),
        meta: { title: '新闻管理' }
      },
      {
        path: 'policy',
        name: 'AdminPolicy',
        component: () => import('@/views/AdminPolicy.vue'),
        meta: { title: '政策管理' }
      },
      {
        path: 'auto-judge',
        name: 'AdminAutoJudgeSettings',
        component: () => import('@/views/AdminAutoJudgeSettings.vue'),
        meta: { title: '辅助判定策略' }
      },
      {
        path: 'logs',
        name: 'AdminLogs',
        component: () => import('@/views/AdminLogs.vue'),
        meta: { title: '操作日志' }
      },
      {
        path: 'profile',
        name: 'AdminProfile',
        component: () => import('@/views/AdminProfile.vue'),
        meta: { title: '个人中心' }
      },
      {
        path: 'landing-points',
        name: 'AdminLandingPoints',
        component: () => import('@/views/AdminLandingPoints.vue'),
        meta: { title: '起降地管理' }
      },
      {
        path: 'punishments',
        name: 'AdminPunishments',
        component: () => import('@/views/AdminRisks.vue'),
        meta: { title: '处罚管理' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  const authed = Boolean(userStore.token)
  const userType = userStore.userInfo?.userType
  const isAdmin = userType == 3

  // 未登录用户只能访问登录和注册页面
  if (!authed) {
    if (to.path !== '/login' && to.path !== '/register') {
      next('/login')
      return
    }
    next()
    return
  }

  // 已登录用户访问登录/注册页面时重定向
  if (to.path === '/login' || to.path === '/register') {
    next(isAdmin ? '/admin/monitor' : '/')
    return
  }

  // 管理员只能访问 /admin 路径
  if (isAdmin) {
    if (!to.path.startsWith('/admin')) {
      next('/admin/monitor')
      return
    }
    next()
    return
  }

  // 普通用户只能访问首页和 /user/ 下允许的个别页面
  const allowedUserPaths = ['/user/profile', '/user/settings', '/user/identity-library', '/user/violations']
  if (to.path.startsWith('/user/') && !allowedUserPaths.includes(to.path)) {
    next('/')
    return
  }

  // 普通用户无权访问管理员页面
  if (to.path.startsWith('/admin')) {
    ElMessage.error('无权访问管理页面')
    next('/')
    return
  }

  next()
})

export default router

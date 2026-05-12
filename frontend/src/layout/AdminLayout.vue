<template>
  <div class="admin-layout admin-mode">
    <!-- 侧边栏 -->
    <aside class="admin-sidebar" :class="{ collapsed: isCollapsed }">
      <div class="sidebar-logo">
        <div class="logo-icon">
          <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
            <path d="M12 2L2 7L12 12L22 7L12 2Z" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            <path d="M2 17L12 22L22 17" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            <path d="M2 12L12 17L22 12" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
          </svg>
        </div>
        <span class="logo-text" v-if="!isCollapsed">CityUAV 管理端</span>
      </div>

      <!-- 返回大屏按钮 -->
      <div class="back-to-monitor" @click="goToMonitor">
        <el-icon><Monitor /></el-icon>
        <span v-if="!isCollapsed">返回态势大屏</span>
      </div>

      <el-menu
        :default-active="activeMenu"
        class="sidebar-menu"
        :collapse="isCollapsed"
        background-color="#001529"
        text-color="rgba(255, 255, 255, 0.65)"
        active-text-color="#fff"
        router
      >


        <el-menu-item index="/admin/approvals">
          <el-icon><Checked /></el-icon>
          <template #title>审批中心</template>
        </el-menu-item>

        <el-menu-item index="/admin/airspace">
          <el-icon><Location /></el-icon>
          <template #title>空域管理</template>
        </el-menu-item>

        <el-menu-item index="/admin/landing-points">
          <el-icon><Place /></el-icon>
          <template #title>起降地管理</template>
        </el-menu-item>

        <el-menu-item index="/admin/risks">
          <el-icon><Warning /></el-icon>
          <template #title>风险预警</template>
        </el-menu-item>

        <el-menu-item index="/admin/news">
          <el-icon><Document /></el-icon>
          <template #title>新闻公告</template>
        </el-menu-item>

        <el-menu-item index="/admin/policy">
          <el-icon><Reading /></el-icon>
          <template #title>政策法规</template>
        </el-menu-item>

        <el-menu-item index="/admin/notifications">
          <el-icon><Bell /></el-icon>
          <template #title>通知管理</template>
        </el-menu-item>

        <el-sub-menu index="/admin/operation">
          <template #title>
            <el-icon><DataLine /></el-icon>
            <span>运营管理</span>
          </template>
          <el-menu-item index="/admin/statistics">数据统计</el-menu-item>
          <el-menu-item index="/admin/logs">操作日志</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="/admin/settings">
          <template #title>
            <el-icon><Setting /></el-icon>
            <span>系统设置</span>
          </template>
          <el-menu-item index="/admin/auto-judge">辅助判定策略</el-menu-item>
          <el-menu-item index="/admin/profile">个人中心</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </aside>

    <!-- 主体区域 -->
    <div class="admin-main-container">
      <!-- 顶部栏 -->
      <header class="admin-header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="toggleCollapse">
            <component :is="isCollapsed ? 'Expand' : 'Fold'" />
          </el-icon>
          <el-breadcrumb separator="/" class="breadcrumb">
            <el-breadcrumb-item :to="{ path: '/admin/monitor' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item>{{ currentRouteTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="header-right">
          <el-dropdown trigger="click" @command="handleCommand" class="user-dropdown">
            <div class="user-avatar-wrapper">
              <el-avatar :size="40" :src="userStore.userInfo?.avatar" class="user-avatar">
                {{ userStore.userInfo?.username?.[0]?.toUpperCase() }}
              </el-avatar>
              <span class="username" v-if="userStore.userInfo">{{ userStore.userInfo.username }}</span>
              <el-icon class="dropdown-icon"><CaretBottom /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <!-- 内容区 -->
      <main class="admin-content">
        <router-view v-slot="{ Component }">
          <transition name="fade-transform" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/auth'
import {
  DataAnalysis, Location, Checked, Warning, Setting, Document, DataLine, Reading,
  Fold, Expand, CaretBottom, Place, Bell, Monitor
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const isCollapsed = ref(false)

const activeMenu = computed(() => route.path)
const currentRouteTitle = computed(() => route.meta?.title || '当前页面')

const toggleCollapse = () => {
  isCollapsed.value = !isCollapsed.value
}

const goToMonitor = () => {
  router.push('/admin/monitor')
}

const handleCommand = (cmd) => {
  if (cmd === 'logout') {
    userStore.logout()
    router.push('/login')
  } else if (cmd === 'profile') {
    router.push('/admin/profile')
  }
}
</script>

<style scoped>
.admin-layout {
  display: flex;
  height: 100vh;
  width: 100vw;
  background-color: #f0f2f5;
}

.admin-sidebar {
  width: 256px;
  background-color: #001529;
  height: 100%;
  transition: width 0.3s;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  box-shadow: 2px 0 8px 0 rgba(29,35,41,.05);
  z-index: 10;
}

.admin-sidebar.collapsed {
  width: 64px;
}

.sidebar-logo {
  height: 64px;
  padding: 0 16px; /* 调整内边距，使其在折叠时也居中 */
  display: flex;
  align-items: center;
  gap: 12px;
  background-color: #002140;
  color: #fff;
  overflow: hidden;
  white-space: nowrap;
}

/* 保证图标在折叠时居中 */
.admin-sidebar.collapsed .sidebar-logo {
    justify-content: center;
    padding: 0; 
}
.admin-sidebar.collapsed .logo-text {
    display: none;
}

.logo-icon {
  width: 32px;
  height: 32px;
  color: var(--admin-primary);
  flex-shrink: 0;
}

.logo-text {
  font-size: 18px;
  font-weight: 600;
  color: #fff;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}

.back-to-monitor {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  margin: 8px;
  background: linear-gradient(135deg, rgba(24, 144, 255, 0.2), rgba(24, 144, 255, 0.1));
  border: 1px solid rgba(24, 144, 255, 0.4);
  border-radius: 6px;
  color: #69b1ff;
  cursor: pointer;
  transition: all 0.3s;
  font-size: 14px;
}

.back-to-monitor:hover {
  background: linear-gradient(135deg, rgba(24, 144, 255, 0.4), rgba(24, 144, 255, 0.2));
  border-color: #69b1ff;
  color: #91caff;
}

.admin-sidebar.collapsed .back-to-monitor {
  justify-content: center;
  padding: 12px 0;
}

.admin-sidebar.collapsed .back-to-monitor span {
  display: none;
}

.sidebar-menu {
  border-right: none;
  flex: 1;
  overflow-y: auto;
}

.admin-main-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.admin-header {
  height: 64px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  box-shadow: 0 1px 4px rgba(0,21,41,.08);
  z-index: 9;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 20px;
}

.collapse-btn {
  font-size: 20px;
  cursor: pointer;
  transition: color 0.3s;
}

.collapse-btn:hover {
  color: var(--admin-primary);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-avatar-wrapper {
  cursor: pointer;
  padding: 4px;
  border-radius: 50%;
  transition: all 0.3s;
}

.user-avatar-wrapper:hover {
  background: rgba(0, 0, 0, 0.05);
  transform: scale(1.05);
}

.user-avatar {
  background-color: var(--admin-primary);
  border: 2px solid #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.menu-btn {
  border: 1px solid #d9d9d9;
  background: #fff;
  color: rgba(0,0,0,0.85);
}

.menu-btn:hover {
  background: #f5f5f5;
}

.user-dropdown .user-avatar-wrapper {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 12px;
  border-radius: 20px;
  transition: all 0.3s;
}

.user-dropdown .user-avatar-wrapper:hover {
  background: rgba(0, 0, 0, 0.05);
}

.user-dropdown .username {
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

.user-dropdown .dropdown-icon {
  font-size: 12px;
  color: #999;
}

.admin-content {
  flex: 1;
  padding: 24px;
  overflow-y: auto;
  background-color: #f0f2f5;
}

/* 动画 */
.fade-transform-enter-active,
.fade-transform-leave-active {
  transition: all 0.3s;
}

.fade-transform-enter-from {
  opacity: 0;
  transform: translateX(-30px);
}

.fade-transform-leave-to {
  opacity: 0;
  transform: translateX(30px);
}


</style>

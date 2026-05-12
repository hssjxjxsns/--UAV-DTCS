<template>
  <div class="home-container">
    <!-- 第一行透明导航条 -->
    <div class="nav-bar-first" :class="{ 'nav-white': isNavWhite }">
      <div class="nav-left" @click="goToHome" style="cursor: pointer;">
        <div class="platform-logo">
          <svg viewBox="0 0 40 40" class="logo-svg">
            <defs>
              <linearGradient id="homeLogoGradient" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" style="stop-color:#00d4ff;stop-opacity:1" />
                <stop offset="100%" style="stop-color:#0088cc;stop-opacity:1" />
              </linearGradient>
            </defs>
            <polygon points="20,2 38,12 38,28 20,38 2,28 2,12" fill="url(#homeLogoGradient)" opacity="0.9"/>
            <circle cx="20" cy="20" r="6" fill="#fff"/>
          </svg>
        </div>
        <div class="platform-name">城市低空飞行器数字孪生协同调度平台</div>
      </div>
      <div class="nav-right">
        <!-- 搜索类型选择器 + 搜索框 -->
        <div class="search-wrapper">
          <div class="search-type-selector" @click="toggleSearchTypeDropdown">
            <span class="search-type-text">{{ currentSearchType }}</span>
            <svg class="dropdown-arrow" viewBox="0 0 12 12">
              <path d="M 2 4 L 6 8 L 10 4" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
            <div class="search-type-dropdown" v-if="showSearchTypeDropdown">
              <div class="dropdown-item" v-for="type in searchTypes" :key="type" @click.stop="selectSearchType(type)">
                {{ type }}
              </div>
            </div>
          </div>
          <div class="search-input-container">
            <input type="text" class="search-input" placeholder="搜索功能和服务..." v-model="searchKeyword" @keyup.enter="handleSearch" />
            <button v-if="searchKeyword" class="search-clear-btn" @click="clearSearch">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <line x1="18" y1="6" x2="6" y2="18"></line>
                <line x1="6" y1="6" x2="18" y2="18"></line>
              </svg>
            </button>
          </div>
        </div>
        <!-- 注册登录按钮 - 直角方形 -->
        <div v-if="!userInfo" class="auth-buttons">
          <button class="auth-btn register-btn" @click="goToPage('register')">注册</button>
          <button class="auth-btn login-btn" @click="goToPage('login')">登录</button>
        </div>
        <div v-else class="user-info-group">
          <!-- 消息通知按钮 -->
          <div class="msg-btn" @click="openPanel('notice')">
            <el-badge :is-dot="hasUnread" class="msg-badge-dot">
              <el-icon :size="20"><Message /></el-icon>
            </el-badge>
          </div>
          
          <!-- 用户头像下拉菜单 -->
          <el-dropdown trigger="click" @command="handleUserCommand">
            <div class="user-avatar-wrapper">
              <el-avatar :size="40" :src="userInfo.avatar" class="user-avatar">
                {{ userInfo.realName?.charAt(0) || 'U' }}
              </el-avatar>
            </div>
            <template #dropdown>
              <el-dropdown-menu class="custom-user-dropdown">
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon> 个人主页
                </el-dropdown-item>
                <el-dropdown-item command="identity">
                  <el-icon><Postcard /></el-icon> 身份库
                </el-dropdown-item>
                <el-dropdown-item command="violations">
                  <el-icon><Warning /></el-icon> 违规记录
                </el-dropdown-item>
                <el-dropdown-item divided command="logout" style="color: #f56c6c">
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </div>

    <!-- 第二行透明导航条 - 比第一行窄 -->
    <div class="nav-bar-second" :class="{ 'nav-white': isNavWhite }">
      <div class="nav-menu">
        <!-- 首页 -->
        <div class="menu-item" :class="{ active: activeMenu === 'home' }" @click="activeMenu = 'home'; closeAllPanels()">
          首页
        </div>
        <!-- 飞行计划 -->
        <div class="menu-item" :class="{ active: activeMenu === 'flight' }" @click="openPanel('tasks')">
          飞行计划
        </div>
        <!-- 飞行器管理 -->
        <div class="menu-item" :class="{ active: activeMenu === 'aircraft' }" @click="openPanel('aircraft')">
          飞行器管理
        </div>
        <!-- 飞行日志 -->
        <div class="menu-item" :class="{ active: activeMenu === 'logs' }" @click="openPanel('history')">
          飞行日志
        </div>
        <div class="menu-item-wrapper" @mouseenter="showDropdown('airspaceInfo')" @mouseleave="hideDropdown">
          <div class="menu-item" :class="{ active: activeMenu === 'airspaceInfo' }">
            资源管理
          </div>
          <div class="dropdown-menu" v-if="activeDropdown === 'airspaceInfo'">
            <div class="dropdown-item" @click="openPanel('airspaceInfo')">空域信息</div>
            <div class="dropdown-item" @click="openPanel('landingBase')">起降点</div>
          </div>
        </div>
        <!-- 通知与消息 -->
        <div class="menu-item" :class="{ active: activeMenu === 'notification' }" @click="openPanel('notice')">
          通知与消息
        </div>
        <!-- 资讯动态 -->
        <div class="menu-item-wrapper" @mouseenter="showDropdown('news')" @mouseleave="hideDropdown">
          <div class="menu-item" :class="{ active: activeMenu === 'news' }">
            资讯动态
          </div>
          <div class="dropdown-menu" v-if="activeDropdown === 'news'">
            <div class="dropdown-item" @click="openPanel('news')">行业新闻</div>
            <div class="dropdown-item" @click="openPanel('policy')">政策法规</div>
          </div>
        </div>
      </div>
      <div class="customer-service">
        <span>咨询热线：</span>
        <span class="customer-service-phone">400-888-8888</span>
      </div>
    </div>

    <!-- 内容区域 -->
    <div class="content-section">
      <!-- 首页状态 - 显示主内容 -->
      <div v-if="activeMenu === 'home' && !activePanel">
        <div class="home-content">
          <div class="bg-image" :style="{ backgroundImage: `url(${backgroundImage})` }"></div>
          
          <!-- 首页左下部分 - 快速导航 (无框透明风格) -->
          <div class="quick-entry-overlay transparent-mode">
             <div class="project-hero-title">
               <div class="hero-main">数字化协同调度</div>
               <div class="hero-sub">全流程智能化管理</div>
             </div>
             <div class="quick-entry-grid">
               <div class="quick-btn-glass" @click="handleAddTask">
                 <div class="glass-icon"><el-icon><Promotion /></el-icon></div>
                 <span>飞行申请</span>
               </div>
               <div class="quick-btn-glass" @click="openPanel('aircraft')">
                 <div class="glass-icon"><el-icon><Position /></el-icon></div>
                 <span>飞行器</span>
               </div>
               <div class="quick-btn-glass" @click="openPanel('airspaceInfo')">
                 <div class="glass-icon"><el-icon><MapLocation /></el-icon></div>
                 <span>资源管理</span>
               </div>
               <div class="quick-btn-glass" @click="openPanel('history')">
                 <div class="glass-icon"><el-icon><DataLine /></el-icon></div>
                 <span>飞行日志</span>
               </div>
               <div class="quick-btn-glass" @click="goToPage('violations')">
                 <div class="glass-icon"><el-icon><Warning /></el-icon></div>
                 <span>违规记录</span>
               </div>
             </div>
          </div>
        </div>

        <!-- 首页下方内容区域 - 4栏布局 -->
        <div class="gov-bottom-section mixed-layout">
          <!-- 第一栏：行业新闻 -->
          <div class="gov-panel">
            <div class="gov-panel-header">
              <span class="gov-panel-title">行业新闻</span>
              <el-link class="gov-more-link" :underline="false" @click="openPanel('news')">更多</el-link>
            </div>
            <div class="gov-list-container">
               <el-skeleton v-if="newsLoading" :rows="5" animated />
               <el-empty v-else-if="homeNewsList.length === 0" description="暂无新闻" image-size="60" />
               <ul v-else class="gov-list">
                 <li v-for="item in homeNewsList.slice(0, 6)" :key="item.id" 
                     class="gov-list-item" 
                     @click="handleHomeItemClick(item, 'news')">
                   <span class="gov-item-square"></span>
                   <span class="gov-item-title" :title="item.title">{{ item.title }}</span>
                   <span class="gov-item-date">{{ formatDate(item.publishedTime).substring(5) }}</span>
                 </li>
               </ul>
            </div>
          </div>

          <!-- 第二栏：政策法规 -->
          <div class="gov-panel">
            <div class="gov-panel-header">
              <span class="gov-panel-title">政策法规</span>
              <el-link class="gov-more-link" :underline="false" @click="openPanel('policy')">更多</el-link>
            </div>
            <div class="gov-list-container">
               <el-skeleton v-if="policyLoading" :rows="5" animated />
               <el-empty v-else-if="homePolicyList.length === 0" description="暂无政策" image-size="60" />
               <ul v-else class="gov-list">
                 <li v-for="item in homePolicyList.slice(0, 6)" :key="item.id" 
                     class="gov-list-item"
                     @click="handleHomeItemClick(item, 'policy')">
                   <span class="gov-item-square"></span>
                   <span class="gov-item-title" :title="item.title">{{ item.title }}</span>
                   <span class="gov-item-date">{{ formatDate(item.effectiveDate).substring(5) }}</span>
                 </li>
               </ul>
            </div>
          </div>

          <!-- 第三栏：通知公告 -->
          <div class="gov-panel">
            <div class="gov-panel-header">
              <span class="gov-panel-title">通知公告</span>
              <el-link class="gov-more-link" :underline="false" @click="openPanel('notice')">更多</el-link>
            </div>
            <div class="gov-list-container">
               <el-skeleton v-if="notificationsLoading" :rows="5" animated />
               <el-empty v-else-if="homeNoticeList.length === 0" description="暂无通知" image-size="60" />
               <ul v-else class="gov-list">
                 <li v-for="item in homeNoticeList.slice(0, 6)" :key="item.id" 
                     class="gov-list-item"
                     @click="handleHomeItemClick(item, 'notice')">
                   <span class="gov-item-arrow"><el-icon><CaretRight /></el-icon></span>
                   <span class="gov-item-title" :title="item.title">{{ item.title }}</span>
                   <span class="gov-item-date">{{ formatTime(item.createTime).substring(5, 10) }}</span>
                 </li>
               </ul>
            </div>
          </div>


        </div>
      </div>

      <!-- 功能面板内容区域 -->
      <div v-else-if="activePanel" class="panel-wrapper">
        <!-- 面包屑导航 -->
        <div v-if="activePanel" class="breadcrumb-bar">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item @click="goToHome" class="breadcrumb-home">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="activePanel === 'news' || activePanel === 'policy'">
              资讯动态
            </el-breadcrumb-item>
            <el-breadcrumb-item>{{ getBreadcrumbTitle(activePanel) }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <!-- 飞行计划面板 - 直接嵌入UserTasks组件 -->
        <div v-if="activePanel === 'tasks'" class="panel-container">
          <UserTasks />
        </div>

        <!-- 飞行器管理面板 - 直接嵌入UserAircraft组件 -->
        <div v-if="activePanel === 'aircraft'" class="panel-container">
          <UserAircraft />
        </div>

        <div v-if="activePanel === 'airspaceInfo'" class="panel-container">
          <ResourceManagement />
        </div>

        <div v-if="activePanel === 'landingBase'" class="panel-container">
          <UserLandingBase />
        </div>

        <!-- 个人主页面板 -->
        <div v-if="activePanel === 'profile'" class="panel-container">
          <div class="panel-header">
            <h2 class="panel-title">个人中心</h2>
            <el-button class="return-btn" @click="closePanel">返回</el-button>
          </div>
          <UserProfile />
        </div>

        <!-- 身份库面板 -->
        <div v-if="activePanel === 'identity'" class="panel-container">
          <div class="panel-header">
            <h2 class="panel-title">身份库管理</h2>
            <el-button class="return-btn" @click="closePanel">返回</el-button>
          </div>
          <IdentityLibrary />
        </div>

        <!-- 违规记录面板 -->
        <div v-if="activePanel === 'violations'" class="panel-container">
          <div class="panel-header">
            <h2 class="panel-title">违规记录与处罚</h2>
            <div class="panel-header-actions">
              <el-button type="primary" @click="refreshViolations" :icon="Refresh" size="small">刷新</el-button>
              <el-button class="return-btn" @click="closePanel">返回</el-button>
            </div>
          </div>
          <UserViolations ref="violationsRef" />
        </div>

        <!-- 空域申请面板 -->
        <div v-if="activePanel === 'airspace'" class="panel-container">
          <div class="panel-header">
            <h2 class="panel-title">空域申请</h2>
            <el-button class="return-btn" @click="closePanel">返回</el-button>
          </div>
          <div class="panel-content">
            <el-button type="primary" @click="goToPage('tasks')">新建申请</el-button>
            <el-table :data="airspaceRequests" v-loading="airspaceLoading" stripe border>
              <el-table-column type="index" label="#" width="50" />
              <el-table-column prop="requestType" label="申请类型" width="100">
                <template #default="{ row }">
                  <el-tag :type="row.requestType === 'airspace' ? 'primary' : 'success'" size="small">
                    {{ row.requestType === 'airspace' ? '空域使用' : '航路使用' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="飞行区域" width="180">
                <template #default="{ row }">{{ row.startLat }}, {{ row.startLng }}</template>
              </el-table-column>
              <el-table-column prop="altitude" label="高度层" width="90" />
              <el-table-column prop="status" label="审批状态" width="90">
                <template #default="{ row }">
                  <el-tag :type="getAirspaceStatusType(row.status)" size="small">{{ getAirspaceStatusText(row.status) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="createTime" label="申请时间" width="150" />
            </el-table>
            <el-empty v-if="!airspaceLoading && airspaceRequests.length === 0" description="暂无申请记录" />
          </div>
        </div>

        <!-- 历史数据面板 -->
        <div v-if="activePanel === 'history'" class="panel-container">
          <div class="panel-header">
            <h2 class="panel-title">飞行日志</h2>
          </div>
          <div class="flight-log-layout">
            <!-- 左侧统计与筛选 -->
            <div class="log-sidebar">
              <div class="log-stats-card">
                <div class="stats-title">累计飞行</div>
                <div class="stats-row">
                  <div class="stat-box">
                    <div class="stat-num">{{ (flightLogs.reduce((acc, cur) => acc + (cur.flightDuration || 0), 0) / 60).toFixed(1) }}</div>
                    <div class="stat-label">小时</div>
                  </div>
                  <div class="stat-divider"></div>
                  <div class="stat-box">
                    <div class="stat-num">{{ flightLogs.reduce((acc, cur) => acc + (cur.flightDistance || 0), 0).toFixed(1) }}</div>
                    <div class="stat-label">公里</div>
                  </div>
                </div>
              </div>

              <div class="log-filter-group">
                <div class="filter-header">时间筛选</div>
                <el-date-picker
                  v-model="logDateRange"
                  type="daterange"
                  range-separator="至"
                  start-placeholder="开始日期"
                  end-placeholder="结束日期"
                  style="width: 100%"
                  @change="filterLogs"
                />
              </div>

              <div class="log-filter-group">
                <div class="filter-header">搜索</div>
                <el-input
                  v-model="logSearchKeyword"
                  placeholder="输入任务编号/任务名称/飞行器名称搜索"
                  clearable
                  @clear="filterLogs"
                  @keyup.enter="filterLogs"
                >
                  <template #suffix>
                    <el-icon @click="filterLogs" style="cursor: pointer"><Search /></el-icon>
                  </template>
                </el-input>
              </div>

              <div class="log-export-area">
                <el-button class="export-btn" @click="openExportDialog">
                  <el-icon><Download /></el-icon> 导出数据报表
                </el-button>
              </div>
            </div>

            <!-- 右侧列表视图 -->
            <div class="log-list-view" v-loading="logsLoading">
              <el-empty v-if="!logsLoading && flightLogs.length === 0" description="暂无飞行记录" />

              <div v-else class="log-table-wrapper">
                <el-table :data="flightLogs" stripe border style="width: 100%">
                  <el-table-column type="index" label="#" width="60" />
                  <el-table-column prop="startTime" label="开始时间" width="160">
                    <template #default="{ row }">
                      {{ formatDate(row.startTime) }}
                    </template>
                  </el-table-column>
                  <el-table-column prop="taskName" label="任务名称" min-width="180" />
                  <el-table-column prop="aircraftName" label="飞行器" width="150" />
                  <el-table-column label="状态" width="100">
                    <template #default="{ row }">
                      <el-tag size="small" :type="getStatusType(row.status)" effect="light">
                        {{ getStatusText(row.status) }}
                      </el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column prop="flightDuration" label="时长(min)" width="100" />
                  <el-table-column prop="flightDistance" label="距离(km)" width="100" />
                  <el-table-column label="操作" width="90" fixed="right">
                    <template #default="{ row }">
                      <el-button link type="primary" size="small" @click="viewFlightLogDetail(row)">
                        详情
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>
          </div>
        </div>

        <!-- 通知公告面板 -->
        <div v-if="activePanel === 'notice'" class="panel-container">
          <div class="panel-header">
            <h2 class="panel-title">通知公告</h2>
          </div>
          <div class="panel-content">
            <!-- 顶部筛选栏 -->
            <div class="notice-toolbar">
              <div class="toolbar-left">
                <el-input
                  v-model="noticeSearch"
                  placeholder="搜索通知..."
                  prefix-icon="Search"
                  clearable
                  class="notice-search"
                />
                <el-select v-model="noticeTypeFilter" placeholder="通知类型" clearable class="notice-filter">
                  <el-option label="全部类型" value="" />
                  <el-option label="审批通知" value="APPROVAL" />
                  <el-option label="任务提醒" value="TASK" />
                  <el-option label="风险预警" value="RISK" />
                  <el-option label="日程安排" value="SCHEDULE" />
                </el-select>
              </div>
              <div class="toolbar-right">
                <el-radio-group v-model="noticeReadFilter" size="default">
                  <el-radio-button label="ALL">全部</el-radio-button>
                  <el-radio-button label="UNREAD">未读</el-radio-button>
                </el-radio-group>
                <el-button plain @click="markAllRead" v-if="hasUnread">全部已读</el-button>
              </div>
            </div>

            <!-- 通知表格 -->
            <div class="notice-list-container" v-loading="notificationsLoading">
              <el-empty v-if="notifications.length === 0" description="暂无通知消息" />
              <el-table v-else :data="notifications" stripe border style="width: 100%">
                <el-table-column type="index" label="#" width="60" />
                <el-table-column label="状态" width="80">
                  <template #default="{ row }">
                    <el-tag v-if="!row.isRead" type="danger" size="small" effect="plain">未读</el-tag>
                    <el-tag v-else type="info" size="small" effect="plain">已读</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="类型" width="120">
                  <template #default="{ row }">
                    <el-tag :type="getNoticeTypeTag(row.notificationType)" size="small" effect="plain">
                      {{ getNoticeTypeText(row.notificationType) }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="title" label="标题" min-width="250" />
                <el-table-column prop="createTime" label="时间" width="170">
                  <template #default="{ row }">
                    {{ formatTime(row.createTime) }}
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="90" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" size="small" @click="viewNoticeDetail(row)">
                      详情
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>

            <div class="panel-pagination" v-if="noticeTotal > 0">
              <el-pagination
                v-model:current-page="noticePage"
                v-model:page-size="noticePageSize"
                :page-sizes="noticePageSizes"
                layout="total, sizes, prev, pager, next, jumper"
                :total="noticeTotal"
                background
              />
            </div>
          </div>
        </div>

        <!-- 通知详情弹窗 -->
        <el-dialog
          v-model="showNoticeDetail"
          :title="selectedNotice?.title || '通知详情'"
          width="500px"
destroy-on-close
          class="notice-detail-dialog"
        >
          <div class="notice-detail-content" v-if="selectedNotice">
            <div class="detail-meta">
              <el-tag :type="getNoticeTypeTag(selectedNotice.notificationType)" size="small">
                {{ getNoticeTypeText(selectedNotice.notificationType) }}
              </el-tag>
              <span class="detail-time">{{ formatTime(selectedNotice.createTime) }}</span>
            </div>
            <div class="detail-body">
              {{ selectedNotice.content }}
            </div>
          </div>
          <template #footer>
            <span class="dialog-footer">
              <el-button @click="showNoticeDetail = false">关闭</el-button>
            </span>
          </template>
        </el-dialog>

        <!-- 风险预警面板 -->
        <div v-if="activePanel === 'risk'" class="panel-container">
          <div class="panel-header">
            <h2 class="panel-title">风险预警</h2>
            <el-button class="return-btn" @click="closePanel">返回</el-button>
          </div>
          <div class="panel-content">
            <div class="filter-bar">
              <el-input v-model="riskSearchKeyword" placeholder="搜索风险预警..." clearable style="width: 300px" />
              <el-select v-model="riskLevelFilter" placeholder="全部级别" clearable style="width: 150px">
                <el-option label="高风险" value="HIGH" />
                <el-option label="中风险" value="MEDIUM" />
                <el-option label="低风险" value="LOW" />
              </el-select>
            </div>
            <div class="risk-list-container" v-loading="riskLoading">
              <el-empty v-if="!riskLoading && (riskList || []).length === 0" description="暂无风险预警" />
              <div v-else class="risk-cards-list">
                <div
                  v-for="risk in (riskList || [])"
                  :key="risk.id"
                  class="risk-card-item"
                  :class="getRiskLevelClass(risk.warningLevel)"
                >
                  <div class="risk-card-header">
                    <div class="risk-level-badge" :class="getRiskLevelClass(risk.warningLevel)">
                      <el-icon><WarningFilled /></el-icon>
                      {{ getRiskLevelText(risk.warningLevel) }}
                    </div>
                    <span class="risk-time">{{ formatTime(risk.createTime) }}</span>
                  </div>
                  <h4 class="risk-title">{{ risk.warningContent }}</h4>
                  <div class="risk-meta">
                    <span class="risk-target">目标: {{ risk.targetId || '-' }}</span>
                    <span class="risk-type">{{ risk.warningType || '-' }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 行业新闻面板 -->
        <div v-if="activePanel === 'news'" class="panel-container">
          <div class="panel-header">
            <h2 class="panel-title">行业新闻</h2>
            <el-button class="return-btn" @click="closePanel">返回</el-button>
          </div>
          <div class="panel-content">
            <div class="filter-bar">
              <el-input v-model="newsSearchKeyword" placeholder="搜索新闻标题..." clearable style="width: 300px" @input="filterNews" />
              <el-select v-model="newsCategoryFilter" placeholder="全部分类" clearable style="width: 150px" @change="filterNews">
                <el-option label="行业动态" value="INDUSTRY" />
                <el-option label="技术动态" value="TECHNOLOGY" />
                <el-option label="市场趋势" value="MARKET" />
                <el-option label="行业活动" value="EVENT" />
              </el-select>
            </div>
            <div class="simple-news-list">
              <el-empty v-if="!newsLoading && filteredNewsList.length === 0" description="暂无新闻" />
              <el-skeleton v-else-if="newsLoading" :rows="5" animated />
              <div v-else class="news-card-list">
                <div class="news-card" :id="'news_' + item.id" v-for="item in pagedNewsList" :key="item.id" @click="goToNewsDetail(item)">
                  <div class="news-card-top">
                    <div class="news-card-title">{{ item.title }}</div>
                    <el-tag size="small" effect="plain" type="info">{{ getNewsCategoryText(item.category) }}</el-tag>
                  </div>
                  <div class="news-card-meta">
                    <span>{{ item.source || item.author || '—' }}</span>
                    <span class="dot-sep">·</span>
                    <span>{{ formatDate(item.publishedTime) }}</span>
                    <span v-if="item.viewCount != null" class="dot-sep">·</span>
                    <span v-if="item.viewCount != null">浏览 {{ item.viewCount }}</span>
                  </div>
                  <div class="news-card-summary">
                    {{ item.summary || getPlainPreview(item.content) }}
                  </div>
                </div>
              </div>
            </div>

            <div class="panel-pagination" v-if="newsPanelTotal > 0">
              <el-pagination
                v-model:current-page="newsPanelPage"
                v-model:page-size="newsPanelSize"
                :page-sizes="panelPageSizes10"
                layout="total, sizes, prev, pager, next, jumper"
                :total="newsPanelTotal"
                background
              />
            </div>
          </div>
        </div>

        <!-- 政策法规面板 -->
        <div v-if="activePanel === 'policy'" class="panel-container">
          <div class="panel-header">
            <h2 class="panel-title">政策法规</h2>
            <el-button class="return-btn" @click="closePanel">返回</el-button>
          </div>
          <div class="panel-content">
            <div class="filter-bar">
              <el-input v-model="policySearchKeyword" placeholder="搜索政策标题..." clearable style="width: 300px" @input="filterPolicy" />
              <el-select v-model="policyTypeFilter" placeholder="全部类型" clearable style="width: 150px" @change="filterPolicy">
                <el-option label="国家级" value="NATIONAL" />
                <el-option label="省级" value="PROVINCIAL" />
                <el-option label="市级" value="CITY" />
                <el-option label="行业" value="INDUSTRY" />
              </el-select>
            </div>
            <div class="simple-policy-list">
              <el-empty v-if="!policyLoading && filteredPolicyList.length === 0" description="暂无政策" />
              <el-skeleton v-else-if="policyLoading" :rows="4" animated />
              <div v-else class="policy-card-list">
                <div class="policy-card" :id="'policy_' + item.id" v-for="item in pagedPolicyList" :key="item.id" @click="goToPolicyDetail(item)">
                  <div class="policy-card-top">
                    <div class="policy-card-title">{{ item.title }}</div>
                    <el-tag size="small" effect="plain" type="info">{{ getPolicyTypeText(item.policyType) }}</el-tag>
                  </div>
                  <div class="policy-card-meta">
                    <span>{{ item.issuingAuthority || '—' }}</span>
                    <span class="dot-sep">·</span>
                    <span>生效 {{ formatDate(item.effectiveDate) }}</span>
                    <span v-if="item.publishDate" class="dot-sep">·</span>
                    <span v-if="item.publishDate">发布 {{ formatDate(item.publishDate) }}</span>
                  </div>
                  <div class="policy-card-summary">
                    {{ item.summary || getPlainPreview(item.content) }}
                  </div>
                </div>
              </div>
            </div>

            <div class="panel-pagination" v-if="policyPanelTotal > 0">
              <el-pagination
                v-model:current-page="policyPanelPage"
                v-model:page-size="policyPanelSize"
                :page-sizes="panelPageSizes10"
                layout="total, sizes, prev, pager, next, jumper"
                :total="policyPanelTotal"
                background
              />
            </div>
          </div>
        </div>

        <el-dialog
          v-model="docVisible"
          :title="docItem?.title || '详情'"
          width="920px"
          destroy-on-close
          class="doc-dialog"
        >
          <div v-if="docItem" class="doc-paper">
            <div class="doc-title">{{ docItem.title }}</div>

            <div class="doc-meta">
              <div class="doc-meta-row">
                <span class="meta-k">来源：</span><span class="meta-v">{{ docItem.source || docItem.author || '—' }}</span>
                <span class="meta-k">日期：</span><span class="meta-v">{{ formatDate(docItem.publishedTime) }}</span>
              </div>
            </div>

            <div class="doc-body" v-html="renderDocHtml(docItem.content)"></div>

            <div v-if="docAttachments.length > 0" class="doc-attachments">
              <div class="att-title">附件：</div>
              <div class="att-item" v-for="att in docAttachments" :key="att.url">
                <a class="att-link" :href="att.url" target="_blank" rel="noopener noreferrer">{{ att.name }}</a>
              </div>
            </div>

            <div class="doc-signature">
              <div class="sign-row">{{ getDocSignatureOrg(docItem, docType) }}</div>
              <div class="sign-row">{{ getDocSignatureDate(docItem, docType) }}</div>
            </div>
          </div>
          <template #footer>
            <el-button @click="docVisible = false">关闭</el-button>
          </template>
        </el-dialog>
      </div>
    </div>

    <!-- 飞行日志详情对话框 -->
    <el-dialog
      v-model="showLogDetailDialog"
      title="飞行日志详情"
      width="800px"
      :close-on-click-modal="false"
    >
      <div v-if="selectedLog" class="log-detail-content">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="任务编号">{{ selectedLog.taskNo }}</el-descriptions-item>
          <el-descriptions-item label="任务名称">{{ selectedLog.taskName }}</el-descriptions-item>
          <el-descriptions-item label="飞行器">{{ selectedLog.aircraftName }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="getStatusType(selectedLog.status)">{{ getStatusText(selectedLog.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="起飞时间">{{ formatTime(selectedLog.startTime) }}</el-descriptions-item>
          <el-descriptions-item label="飞行时长">{{ selectedLog.flightDuration }} 分钟</el-descriptions-item>
          <el-descriptions-item label="飞行距离">{{ selectedLog.flightDistance }} km</el-descriptions-item>
          <el-descriptions-item label="最高高度">{{ selectedLog.maxAltitude }} m</el-descriptions-item>
          <el-descriptions-item label="起点" :span="2">{{ selectedLog.startLocation || '-' }}</el-descriptions-item>
          <el-descriptions-item label="终点" :span="2">{{ selectedLog.endLocation || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <template #footer>
        <el-button @click="showLogDetailDialog = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 飞行日志导出对话框 -->
    <el-dialog
      v-model="showExportDialog"
      title="导出飞行日志"
      width="800px"
      :close-on-click-modal="false"
    >
      <el-form :model="exportForm" label-width="100px">
        <el-form-item label="导出方式">
          <el-radio-group v-model="exportForm.exportMode" @change="handleExportModeChange">
            <el-radio value="selected">导出选中的记录</el-radio>
            <el-radio value="timeRange">导出时间范围内的所有记录</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 导出选中的记录 -->
        <template v-if="exportForm.exportMode === 'selected'">
          <el-alert
            title="提示"
            type="info"
            :closable="false"
            style="margin-bottom: 15px"
          >
            已选择 <b>{{ exportForm.selectedIds.length }}</b> 条记录，请在下方列表中勾选需要导出的记录
          </el-alert>
          <div class="export-table-wrapper" style="max-height: 400px; overflow-y: auto;">
            <el-table
              :data="flightLogs"
              @selection-change="handleExportSelectionChange"
              stripe
              border
            >
              <el-table-column type="selection" width="55" />
              <el-table-column prop="taskNo" label="任务编号" width="120" />
              <el-table-column prop="taskName" label="任务名称" width="150" />
              <el-table-column prop="aircraftName" label="飞行器" width="120" />
              <el-table-column prop="startTime" label="开始时间" width="160">
                <template #default="{ row }">
                  {{ formatDate(row.startTime) }}
                </template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="80">
                <template #default="{ row }">
                  <el-tag :type="getStatusType(row.status)" size="small">
                    {{ getStatusText(row.status) }}
                  </el-tag>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </template>

        <!-- 导出时间范围内的所有记录 -->
        <template v-else>
          <el-form-item label="开始日期">
            <el-date-picker
              v-model="exportForm.startDate"
              type="date"
              placeholder="选择开始日期"
              style="width: 100%"
              :clearable="false"
            />
          </el-form-item>
          <el-form-item label="结束日期">
            <el-date-picker
              v-model="exportForm.endDate"
              type="date"
              placeholder="选择结束日期"
              style="width: 100%"
              :clearable="false"
            />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="showExportDialog = false">取消</el-button>
        <el-button
          type="primary"
          @click="confirmExport"
          :loading="exporting"
          :disabled="exportForm.exportMode === 'selected' && exportForm.selectedIds.length === 0"
        >
          导出
        </el-button>
      </template>
    </el-dialog>

    <!-- 页脚 -->
    <div class="footer">
      <div class="footer-content">
        <!-- 友情链接 -->
        <div class="friend-links">
          <div class="friend-links-title">友情链接</div>
          <div class="friend-links-content">
            <a href="https://www.youuav.com/shop/4268/index/" target="_blank" class="friend-link">无人机网</a>
            <span class="link-separator">|</span>
            <a href="https://www.caac.gov.cn/index.html" target="_blank" class="friend-link">中国民用航天局</a>
            <span class="link-separator">|</span>
            <a href="https://www.caacic.cn/" target="_blank" class="friend-link">中国民用局航空信息中心</a>
            <span class="link-separator">|</span>
            <a href="https://data.carnoc.com/corp/org/atmb-.html" target="_blank" class="friend-link">民航资源网</a>
          </div>
        </div>

        <!-- 统计信息 -->
        <div class="footer-stats">
          <div class="stat-item">今日访问：<span class="stat-value">{{ dailyVisits }}</span> 次</div>
          <div class="stat-item">总访问量：<span class="stat-value">{{ totalVisits }}</span> 次</div>
        </div>
        <div class="footer-divider"></div>
        <div class="footer-copyright">
          建筑模型数据来源于立方数据学社整理的Google Earth影像数据。<br>
          地图底图由高德地图提供。<br>
          符合国家地理信息相关的法律规定。
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, defineAsyncComponent, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Search, Refresh, Download, ArrowDown, ArrowLeft, Document, Tickets, Coin, Setting, ChatDotRound, Star, DataLine, Bell, Promotion, Right, List, Stamp, Calendar, Message, Warning, Position, MapLocation, User, SwitchButton, Postcard } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import { useUserStore } from '@/stores/auth'
import { notificationApi, publicApi, viewCountApi } from '@/api'
import { normalizeAttachments, renderDocHtml } from './_shared/docDetail'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'

// 动态导入组件
const UserTasks = defineAsyncComponent(() => import('./UserTasks.vue'))
const UserAircraft = defineAsyncComponent(() => import('./UserAircraft.vue'))
const ResourceManagement = defineAsyncComponent(() => import('./ResourceManagement.vue'))
const UserLandingBase = defineAsyncComponent(() => import('./UserLandingBase.vue'))
const UserProfile = defineAsyncComponent(() => import('./UserProfile.vue'))
const IdentityLibrary = defineAsyncComponent(() => import('./IdentityLibrary.vue'))
const UserViolations = defineAsyncComponent(() => import('./UserViolations.vue'))

const router = useRouter()
const route = useRoute()

// 使用 auth store
const userStore = useUserStore()

// 用户信息从 store 获取
const userInfo = computed(() => userStore.userInfo)

// 首页 Tab 切换
const homeTab = ref('news')
// 已点击高亮
const clickedItems = ref([])

const handleHomeItemClick = (item, type) => {
  if (!item) return
  
  // 打开对应面板
  openPanel(type)
  
  // 设置高亮ID并滚动
  const highlightKey = `${type}_${item.id}`
  clickedItems.value = [highlightKey] // 只保留当前点击的高亮
  
  // 延迟滚动，等待面板渲染
  setTimeout(() => {
    const el = document.getElementById(highlightKey)
    if (el) {
      el.scrollIntoView({ behavior: 'smooth', block: 'center' })
      // 添加闪烁动画类
      el.classList.add('flash-highlight')
      setTimeout(() => el.classList.remove('flash-highlight'), 2000)
    }
  }, 300)

  if (type === 'notice') {
    viewNoticeDetail(item)
  } else if (type === 'news') {
    openDoc(item, 'news')
  } else if (type === 'policy') {
    openDoc(item, 'policy')
  } else if (type === 'tech') {
    openDoc(item, 'tech')
  }
}

// 滚动检测 - 导航栏是否显示白色背景
const isNavWhite = ref(false)

const handleScroll = () => {
  const scrollY = window.scrollY
  // 如果有面板打开，导航栏始终显示白色
  if (activePanel.value) {
    isNavWhite.value = true
    return
  }
  // 背景图片高度为 56.25vh，超过这个范围显示白色背景
  const bgHeight = window.innerHeight * 0.5625
  isNavWhite.value = scrollY > bgHeight
}

// 背景图片
const backgroundImage = ref('/1-2501061542515V.png')

// 全局 Leaflet 初始化
const initGlobalLeaflet = () => {
  // 创建一个隐藏的 div 用于初始化 Leaflet
  const hiddenMapDiv = document.createElement('div')
  hiddenMapDiv.id = 'global-leaflet-map'
  hiddenMapDiv.style.position = 'fixed'
  hiddenMapDiv.style.top = '-9999px'
  hiddenMapDiv.style.left = '-9999px'
  hiddenMapDiv.style.width = '1px'
  hiddenMapDiv.style.height = '1px'
  document.body.appendChild(hiddenMapDiv)

  // 延迟初始化，确保 DOM 已准备好
  setTimeout(() => {
    try {
      const map = L.map('global-leaflet-map', {
        center: [22.5431, 114.0579],
        zoom: 10,
        zoomControl: false,
        attributionControl: false
      })
      L.tileLayer('https://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}').addTo(map)

      console.log('全局 Leaflet 实例初始化成功')
    } catch (e) {
      console.error('全局 Leaflet 初始化失败:', e)
    }
  }, 500)
}

onMounted(() => {
  window.addEventListener('scroll', handleScroll)
  loadHomeData()

  // 初始化全局 Leaflet 实例，确保后续页面能正常使用地图
  initGlobalLeaflet()

  // 从 URL query 恢复面板状态
  const panel = route.query.panel
  if (panel && typeof panel === 'string') {
    openPanel(panel)
  }

  // 从 localStorage 恢复搜索状态
  const savedSearchKeyword = localStorage.getItem('homeSearchKeyword')
  if (savedSearchKeyword) {
    searchKeyword.value = savedSearchKeyword
  }
  const savedSearchType = localStorage.getItem('homeSearchType')
  if (savedSearchType) {
    currentSearchType.value = savedSearchType
  }
})

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
})

// 搜索相关
const showSearchTypeDropdown = ref(false)
const activeDropdown = ref('')
const currentSearchType = ref('全部')
const searchTypes = ['全部', '飞行计划', '飞行器', '空域信息', '航线', '新闻']
const searchKeyword = ref('')

// 搜索配置
const searchMenuItems = [
  { id: 'tasks', title: '飞行计划', desc: '申请、查看和管理飞行任务', keywords: ['飞行', '计划', '申请', '任务', '飞行任务'] },
  { id: 'aircraft', title: '飞行器管理', desc: '管理您的无人机设备', keywords: ['无人机', '飞行器', '设备', '无人机设备'] },
  { id: 'airspaceInfo', title: '空域信息', desc: '查看可用的飞行空域', keywords: ['空域', '起降', '资源', '起降点', '飞行空域'] },
  { id: 'history', title: '飞行日志', desc: '查看历史飞行记录', keywords: ['记录', '历史', '日志', '飞行记录', '飞行日志'] },
  { id: 'notice', title: '通知公告', desc: '查看最新通知消息', keywords: ['通知', '公告', '消息', '通知公告'] },
  { id: 'news', title: '行业新闻', desc: '无人机行业最新资讯', keywords: ['新闻', '资讯', '动态', '行业新闻'] },
  { id: 'policy', title: '政策法规', desc: '相关政策法规文件', keywords: ['政策', '法规', '政策法规'] },
  { id: 'violations', title: '违规记录', desc: '查看违规和处罚记录', keywords: ['违规', '处罚', '违规记录'] },
  { id: 'profile', title: '个人中心', desc: '管理个人信息', keywords: ['个人', '中心', '个人信息', '个人中心'] },
  { id: 'identity', title: '身份库', desc: '管理身份认证信息', keywords: ['身份', '库', '身份认证', '身份库'] }
]

// 导航菜单
const activeMenu = ref('home')

// 功能面板
const activePanel = ref('')
const panelTitle = ref('')
const violationsRef = ref(null)

// 飞行计划相关
const tasks = ref([])
const tasksLoading = ref(false)
const taskSearchNo = ref('')
const taskSearchName = ref('')
const taskFilterType = ref('')

// 空域申请相关
const airspaceRequests = ref([])
const airspaceLoading = ref(false)

// 飞行日志数据
const flightLogs = ref([])
const logsLoading = ref(false)
const logDateRange = ref(null)
const logSearchKeyword = ref('')
const selectedLog = ref(null)
const showLogDetailDialog = ref(false)

// 导出相关
const showExportDialog = ref(false)
const exporting = ref(false)
const exportForm = ref({
  exportMode: 'selected', // 'selected' | 'timeRange'
  selectedIds: [],
  startDate: null,
  endDate: null
})

const formatTimeOnly = (time) => {
  if (!time) return '-'
  return dayjs(time).format('HH:mm')
}

const filterLogs = () => {
  // 实际项目中应调用API按月份筛选
  // 这里暂时只做前端模拟或重载
  loadFlightLogs()
}

// 查看飞行日志详情
const viewFlightLogDetail = (log) => {
  selectedLog.value = log
  showLogDetailDialog.value = true
}

// 通知数据
const notifications = ref([])
const notificationsLoading = ref(false)
const noticeSearch = ref('')
const noticeTypeFilter = ref('')
const noticeReadFilter = ref('ALL')
const selectedNotice = ref(null)
const showNoticeDetail = ref(false)
const noticePage = ref(1)
const noticePageSize = ref(10)
const noticePageSizes = [10, 20, 30, 40]
const noticeTotal = ref(0)
const unreadCount = ref(0)

const hasUnread = computed(() => unreadCount.value > 0)

// 查看通知详情
const viewNoticeDetail = async (item) => {
  selectedNotice.value = item
  showNoticeDetail.value = true
  
  // 标记为已读
  if (!item.isRead) {
    try {
      await notificationApi.markAsRead(item.id)
      item.isRead = 1
      await loadUnreadCount()
    } catch (error) {
      console.error('标记已读失败', error)
    }
  }
}

// 全部标记已读
const markAllRead = async () => {
  try {
    await notificationApi.markAllAsRead()
    notifications.value.forEach(item => item.isRead = 1)
    await loadUnreadCount()
    ElMessage.success('全部已标记为已读')
  } catch (error) {
    console.error('全部标记已读失败', error)
  }
}

const getNoticeIcon = (type) => {
  const map = {
    'TASK': 'List',
    'APPROVAL': 'Stamp',
    'RISK': 'Warning',
    'SCHEDULE': 'Calendar',
    'SYSTEM': 'Bell'
  }
  return map[type] || 'Message'
}

const getNoticeTypeClass = (type) => {
  const map = {
    'TASK': 'type-task',
    'APPROVAL': 'type-approval',
    'RISK': 'type-risk',
    'SCHEDULE': 'type-schedule',
    'SYSTEM': 'type-system'
  }
  return map[type] || 'type-default'
}

const getNoticeTypeTag = (type) => {
  const map = {
    'TASK': 'primary',
    'APPROVAL': 'success',
    'RISK': 'danger',
    'SCHEDULE': 'info',
    'SYSTEM': 'warning'
  }
  return map[type] || 'info'
}

const getNoticeTypeText = (type) => {
  const map = {
    'TASK': '任务提醒',
    'APPROVAL': '审批通知',
    'RISK': '风险预警',
    'SCHEDULE': '日程安排',
    'SYSTEM': '系统公告'
  }
  return map[type] || '消息通知'
}

// 首页新闻和政策数据
const homeNewsList = ref([])
const homePolicyList = ref([])
const homeNoticeList = ref([])
const newsLoading = ref(false)
const policyLoading = ref(false)

// 新闻筛选
const newsSearchKeyword = ref('')
const newsCategoryFilter = ref('')
const filteredNewsList = ref([])
const panelPageSizes10 = [10, 20, 30, 40]
const newsPanelPage = ref(1)
const newsPanelSize = ref(10)
const newsPanelTotal = ref(0)
const pagedNewsList = computed(() => filteredNewsList.value)

watch([newsPanelSize], () => {
  newsPanelPage.value = 1
  loadNewsPanel()
})

watch([newsPanelPage], () => {
  loadNewsPanel()
})

// 政策筛选
const policySearchKeyword = ref('')
const policyTypeFilter = ref('')
const filteredPolicyList = ref([])
const policyPanelPage = ref(1)
const policyPanelSize = ref(10)
const policyPanelTotal = ref(0)
const pagedPolicyList = computed(() => filteredPolicyList.value)

watch([policyPanelSize], () => {
  policyPanelPage.value = 1
  loadPolicyPanel()
})

watch([policyPanelPage], () => {
  loadPolicyPanel()
})

// 风险预警相关
const riskList = ref([])
const riskLoading = ref(false)
const riskSearchKeyword = ref('')
const riskLevelFilter = ref('')

const getRiskLevelText = (level) => {
  const map = { HIGH: '高风险', MEDIUM: '中风险', LOW: '低风险' }
  return map[level] || '未知'
}

const getRiskLevelClass = (level) => {
  const map = { HIGH: 'high', MEDIUM: 'medium', LOW: 'low' }
  return map[level] || 'low'
}

const docVisible = ref(false)
const docItem = ref(null)
const docType = ref('news')

const getPlainPreview = (content, limit = 90) => {
  const text = String(content || '')
    .replace(/<[^>]*>/g, '')
    .replace(/\s+/g, ' ')
    .trim()
  if (!text) return ''
  return text.length > limit ? `${text.slice(0, limit)}...` : text
}

const getNewsCategoryText = (category) => {
  const map = { INDUSTRY: '行业动态', TECHNOLOGY: '技术动态', MARKET: '市场趋势', EVENT: '行业活动', POLICY: '政策解读' }
  return map[category] || (category || '—')
}

const getPolicyTypeText = (type) => {
  const map = { NATIONAL: '国家级', PROVINCIAL: '省级', PROVINCE: '省级', CITY: '市级', DISTRICT: '区县级', INDUSTRY: '行业' }
  return map[type] || (type || '—')
}

const hasAnyAttachment = (item) => normalizeAttachments(item).length > 0

const docAttachments = computed(() => {
  return normalizeAttachments(docItem.value)
})

const openDoc = (item, type) => {
  docItem.value = item
  docType.value = type
  docVisible.value = true
}

const goToNewsDetail = (item) => {
  if (!item?.id) return
  router.push(`/news/${item.id}`)
}

const goToPolicyDetail = (item) => {
  if (!item?.id) return
  router.push(`/policy/${item.id}`)
}

const getDocSignatureOrg = (item, type) => {
  if (!item) return ''
  if (type === 'policy') return item.issuingAuthority || '—'
  return item.source || item.author || '—'
}

const getDocSignatureDate = (item, type) => {
  if (!item) return ''
  if (type === 'policy') return formatDate(item.publishDate || item.publishedTime || item.effectiveDate)
  return formatDate(item.publishedTime)
}

// 页脚统计数据
const totalVisits = ref(0)
const dailyVisits = ref(0)

// 获取浏览量
const fetchViewCount = async () => {
  try {
    const res = await viewCountApi.getViewCount()
    if (res.data) {
      totalVisits.value = res.data.totalViews || 0
      dailyVisits.value = res.data.dailyViews || 0
    }
  } catch (error) {
    console.error('获取浏览量失败:', error)
  }
}

// 增加浏览量
const incrementViewCount = async () => {
  try {
    await viewCountApi.increment()
  } catch (error) {
    console.error('增加浏览量失败:', error)
  }
}

// 页面加载时获取浏览量并增加
onMounted(() => {
  fetchViewCount()
  incrementViewCount()
})

// 首页新闻和政策翻页
const newsCurrentPage = ref(1)
const newsPageSize = ref(4)
const policyCurrentPage = ref(1)
const policyPageSize = ref(5)

const newsTotalPages = computed(() => {
  return Math.ceil(homeNewsList.value.length / newsPageSize.value) || 1
})

const policyTotalPages = computed(() => {
  return Math.ceil(homePolicyList.value.length / policyPageSize.value) || 1
})

const currentNewsPage = computed(() => {
  const start = (newsCurrentPage.value - 1) * newsPageSize.value
  const end = start + newsPageSize.value
  return homeNewsList.value.slice(start, end)
})

const currentPolicyPage = computed(() => {
  const start = (policyCurrentPage.value - 1) * policyPageSize.value
  const end = start + policyPageSize.value
  return homePolicyList.value.slice(start, end)
})

const prevNewsPage = () => {
  if (newsCurrentPage.value > 1) {
    newsCurrentPage.value--
  }
}

const nextNewsPage = () => {
  if (newsCurrentPage.value < newsTotalPages.value) {
    newsCurrentPage.value++
  }
}

const prevPolicyPage = () => {
  if (policyCurrentPage.value > 1) {
    policyCurrentPage.value--
  }
}

const nextPolicyPage = () => {
  if (policyCurrentPage.value < policyTotalPages.value) {
    policyCurrentPage.value++
  }
}

// 计算属性 - 过滤飞行计划
const filteredTasks = computed(() => {
  return tasks.value.filter(task => {
    const matchNo = !taskSearchNo.value || task.taskNo?.toLowerCase().includes(taskSearchNo.value.toLowerCase())
    const matchName = !taskSearchName.value || task.taskName?.toLowerCase().includes(taskSearchName.value.toLowerCase())
    const matchType = !taskFilterType.value || task.taskType === taskFilterType.value
    return matchNo && matchName && matchType
  })
})

// 页面跳转
const goToPage = (page) => {
  if (page === 'home') {
    router.push('/')
  } else if (page === 'login') {
    router.push('/login')
  } else if (page === 'register') {
    router.push('/register')
  } else if (page === 'map') {
    router.push('/map')
  } else if (page === 'tasks') {
    openPanel('tasks')
  } else if (page === 'aircraft') {
    openPanel('aircraft')
  } else if (page === 'profile') {
    openPanel('profile')
  } else if (page === 'settings') {
    router.push('/user/settings')
  } else if (page === 'violations') {
    openPanel('violations')
  }
}

const handleMapClick = () => {
  activeMenu.value = 'map'
  activePanel.value = ''
  router.push('/map')
}

const goToHome = () => {
  activeMenu.value = 'home'
  closeAllPanels()
  router.push('/')
}

// 退出登录
const handleLogout = () => {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}

// 用户菜单命令处理
const handleUserCommand = (command) => {
  switch (command) {
    case 'profile':
      openPanel('profile')
      break
    case 'identity':
      openPanel('identity')
      break
    case 'violations':
      openPanel('violations')
      break
    case 'logout':
      handleLogout()
      break
  }
}

// 跳转到个人资料
const goToProfile = () => {
  goToPage('profile')
}



const toggleSearchTypeDropdown = () => {
  showSearchTypeDropdown.value = !showSearchTypeDropdown.value
}

const selectSearchType = (type) => {
  currentSearchType.value = type
  showSearchTypeDropdown.value = false
}

// 搜索功能 - 模糊匹配直接跳转
const handleSearch = () => {
  const keyword = searchKeyword.value.trim().toLowerCase()

  if (!keyword) {
    return
  }

  // 保存搜索关键词到 localStorage
  localStorage.setItem('homeSearchKeyword', searchKeyword.value)
  localStorage.setItem('homeSearchType', currentSearchType.value)

  // 模糊匹配搜索菜单项
  const matched = searchMenuItems.find(item => {
    const matchKeywords = item.keywords.some(k => keyword.includes(k))
    const matchTitle = item.title.toLowerCase().includes(keyword)
    const matchDesc = item.desc.toLowerCase().includes(keyword)
    return matchKeywords || matchTitle || matchDesc
  })

  if (matched) {
    searchKeyword.value = ''
    // 跳转到对应面板
    openPanel(matched.id)
  }
}

// 清除搜索
const clearSearch = () => {
  searchKeyword.value = ''
  localStorage.removeItem('homeSearchKeyword')
}

// 下拉菜单
const showDropdown = (name) => {
  activeDropdown.value = name
}

const hideDropdown = () => {
  activeDropdown.value = ''
}

// 面板操作
const openPanel = (panel) => {
  activePanel.value = panel
  activeDropdown.value = ''
  // 打开面板时，导航栏强制显示白色背景
  isNavWhite.value = true

  // 设置当前菜单项
  const menuMap = {
    tasks: 'flight',
    aircraft: 'aircraft',
    history: 'logs',
    notice: 'notification',
    risk: 'notification',
    news: 'news',
    policy: 'news',
    tech: 'news',
    airspaceInfo: 'airspaceInfo',
    landingBase: 'airspaceInfo'
  }
  activeMenu.value = menuMap[panel] || panel

  // 同步到 URL query，刷新后可恢复
  router.replace({ query: { panel } })

  const titles = {
    tasks: '飞行计划',
    airspace: '空域申请',
    airspaceInfo: '空域信息查询',
    landingBase: '起降点',
    aircraft: '飞行器管理',
    history: '飞行日志',
    notice: '通知公告',
    risk: '风险预警',
    news: '行业新闻',
    policy: '政策法规',
    tech: '技术动态',
    community: '社区交流',
    profile: '个人主页',
    identity: '身份库'
  }
  panelTitle.value = titles[panel] || panel

  // 根据面板类型加载对应数据
  if (panel === 'tasks' || panel === 'airspace') {
    loadTasks()
  } else if (panel === 'history') {
    loadFlightLogs()
  } else if (panel === 'notice') {
    noticePage.value = 1
    loadNotifications()
    loadUnreadCount()
  } else if (panel === 'news' || panel === 'policy') {
    if (panel === 'news') {
      newsPanelPage.value = 1
      loadNewsPanel()
    } else {
      policyPanelPage.value = 1
      loadPolicyPanel()
    }
  } else if (panel === 'tech') {
    loadTechPanel() // 加载技术动态数据
  } else if (panel === 'community') {
    // 加载社区数据 (暂时模拟)
  } else if (panel === 'airspaceInfo') {
    loadAirspaceInfo() // 加载空域信息
  } else if (panel === 'landingBase') {
    loadLandingBaseData() // 加载起降基地数据
  }
}

const closePanel = () => {
  activePanel.value = ''
  panelTitle.value = ''
  activeMenu.value = 'home'
}

const refreshViolations = () => {
  if (violationsRef.value?.fetchData) {
    violationsRef.value.fetchData()
  }
}

const closeAllPanels = () => {
  activePanel.value = ''
  activeDropdown.value = ''
  isNavWhite.value = true
  router.replace({ query: {} })
  // 关闭面板后，根据滚动位置恢复导航栏状态
  const scrollY = window.scrollY
  const bgHeight = window.innerHeight * 0.5625
  isNavWhite.value = scrollY > bgHeight
}

// 飞行计划相关方法
const handleAddTask = () => {
  if (!userInfo.value) {
    ElMessage.warning('请先登录')
    return
  }
  goToPage('tasks')
}

const handleTaskSearch = () => {
  // 筛选逻辑在 computed 中自动处理
}

const handleTaskReset = () => {
  taskSearchNo.value = ''
  taskSearchName.value = ''
  taskFilterType.value = ''
}

const loadTasks = async () => {
  tasksLoading.value = true
  try {
    const token = localStorage.getItem('token')
    const response = await fetch('/api/tasks/my', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const data = await response.json()
    if (data.code === 200) {
      tasks.value = data.data || []
    } else {
      tasks.value = []
    }
  } catch (error) {
    console.error('加载飞行计划失败:', error)
    tasks.value = []
  } finally {
    tasksLoading.value = false
  }
}

const getTaskTypeText = (type) => {
  const map = {
    'PERSONAL': '个人飞行',
    'MANNED': '载人飞行',
    'AGRICULTURE': '农林作业',
    'TRANSPORT': '货物运输',
    'PATROL': '巡逻监控',
    'EMERGENCY': '应急救援',
    'PHOTOGRAPHY': '航拍摄影'
  }
  return map[type] || type
}

const getApprovalStatusText = (status) => {
  const map = { 'PENDING': '待审批', 'APPROVED': '已批准', 'REJECTED': '已拒绝' }
  return map[status] || status
}

const getApprovalStatusType = (status) => {
  const map = { 'PENDING': 'warning', 'APPROVED': 'success', 'REJECTED': 'danger' }
  return map[status] || 'info'
}

const getStatusText = (status) => {
  const map = { 'PENDING': '待飞行', 'IN_PROGRESS': '飞行中', 'COMPLETED': '已完成', 'CANCELLED': '已取消' }
  return map[status] || status
}

const getStatusType = (status) => {
  const map = { 'PENDING': 'info', 'IN_PROGRESS': 'primary', 'COMPLETED': 'success', 'CANCELLED': 'info' }
  return map[status] || 'info'
}

const getAirspaceStatusText = (status) => {
  const map = { 0: '待审批', 1: '已通过', 2: '已拒绝' }
  return map[status] || status
}

const getAirspaceStatusType = (status) => {
  const map = { 0: 'warning', 1: 'success', 2: 'danger' }
  return map[status] || 'info'
}

const formatTime = (time) => {
  if (!time) return '-'
  return dayjs(time).format('YYYY-MM-DD HH:mm')
}

// 加载飞行日志
const loadFlightLogs = async () => {
  logsLoading.value = true
  try {
    const token = localStorage.getItem('token')
    
    // 构建查询参数
    let url = '/api/flight-logs/list?'
    if (logDateRange.value && logDateRange.value.length === 2) {
      const startDate = dayjs(logDateRange.value[0]).format('YYYY-MM-DD')
      const endDate = dayjs(logDateRange.value[1]).format('YYYY-MM-DD')
      url += `startDate=${startDate}&endDate=${endDate}&`
    }
    if (logSearchKeyword.value) {
      url += `keyword=${encodeURIComponent(logSearchKeyword.value)}&`
    }
    
    const response = await fetch(url, {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const data = await response.json()
    if (data.code === 200) {
      flightLogs.value = data.data?.list || data.data || []
    } else {
      flightLogs.value = []
    }
  } catch (error) {
    console.error('加载飞行日志失败:', error)
    flightLogs.value = []
  } finally {
    logsLoading.value = false
  }
}

// 导出功能
const openExportDialog = () => {
  // 重置导出表单
  exportForm.value.exportMode = 'selected'
  exportForm.value.selectedIds = []
  
  // 默认使用当前筛选的日期范围
  if (logDateRange.value && logDateRange.value.length === 2) {
    exportForm.value.startDate = new Date(logDateRange.value[0])
    exportForm.value.endDate = new Date(logDateRange.value[1])
  } else {
    // 默认导出最近30天
    const end = new Date()
    const start = new Date()
    start.setDate(start.getDate() - 30)
    exportForm.value.startDate = start
    exportForm.value.endDate = end
  }
  showExportDialog.value = true
}

const handleExportModeChange = (mode) => {
  if (mode === 'selected') {
    exportForm.value.selectedIds = []
  }
}

const handleExportSelectionChange = (selection) => {
  exportForm.value.selectedIds = selection.map(item => item.id)
}

const confirmExport = async () => {
  exporting.value = true
  try {
    const token = localStorage.getItem('token')
    let url = '/api/flight-logs/export?'
    let filename = ''

    if (exportForm.value.exportMode === 'selected') {
      // 导出选中的记录
      if (exportForm.value.selectedIds.length === 0) {
        ElMessage.warning('请至少选择一条记录')
        return
      }
      const ids = exportForm.value.selectedIds.join(',')
      url += `ids=${ids}`
      // 文件名格式: 飞行日志+首条任务名称+等+今天日期
      const today = dayjs().format('YYYYMMDD')
      const firstTask = flightLogs.value.find(log => exportForm.value.selectedIds.includes(log.id))
      const firstTaskName = firstTask?.taskName || ''
      // 清理文件名中的特殊字符
      const cleanTaskName = firstTaskName.replace(/[\\/:*?"<>|]/g, '_')
      filename = `飞行日志_${cleanTaskName}等_${today}.xlsx`
    } else {
      // 导出时间范围内的所有记录
      if (!exportForm.value.startDate || !exportForm.value.endDate) {
        ElMessage.warning('请选择开始和结束日期')
        return
      }

      if (exportForm.value.startDate > exportForm.value.endDate) {
        ElMessage.warning('开始日期不能晚于结束日期')
        return
      }

      const startDate = dayjs(exportForm.value.startDate).format('YYYY-MM-DD')
      const endDate = dayjs(exportForm.value.endDate).format('YYYY-MM-DD')
      url += `startDate=${startDate}&endDate=${endDate}`
      // 文件名格式: 飞行日志+首条任务名称+等+今天日期（由后端生成，这里只是备用）
      const today = dayjs().format('YYYYMMDD')
      filename = `飞行日志_${today}.xlsx`
    }

    // 调用后端导出接口
    const response = await fetch(url, {
      method: 'GET',
      headers: {
        'Authorization': `Bearer ${token}`
      }
    })

    if (!response.ok) {
      // 尝试读取错误信息
      let errorMsg = '导出失败'
      try {
        const errorText = await response.text()
        if (errorText) {
          errorMsg = errorText
        }
      } catch (e) {
        // 忽略解析错误
      }
      throw new Error(errorMsg)
    }

    // 获取文件名
    const contentDisposition = response.headers.get('content-disposition')
    if (contentDisposition) {
      const filenameMatch = contentDisposition.match(/filename\*=UTF-8''(.+)|filename=(.+)/)
      if (filenameMatch) {
        filename = decodeURIComponent(filenameMatch[1] || filenameMatch[2]).replace(/['"]/g, '')
      }
    }

    // 下载文件
    const blob = await response.blob()
    const downloadUrl = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = downloadUrl
    a.download = filename
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(downloadUrl)

    ElMessage.success('导出成功')
    showExportDialog.value = false
  } catch (error) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败: ' + (error.message || '未知错误'))
  } finally {
    exporting.value = false
  }
}

// 加载通知
const loadNotifications = async () => {
  notificationsLoading.value = true
  try {
    const res = await notificationApi.getMyPage({
      page: noticePage.value,
      size: noticePageSize.value,
      keyword: noticeSearch.value || undefined,
      type: noticeTypeFilter.value || undefined,
      readStatus: noticeReadFilter.value || 'ALL'
    })
    const pageData = res.data || {}
    notifications.value = (pageData.list || []).map(item => ({
      ...item,
      createTime: item.createTime ? dayjs(item.createTime).format('YYYY-MM-DD HH:mm:ss') : null
    }))
    noticeTotal.value = pageData.total || 0
  } catch (error) {
    console.error('加载通知失败:', error)
    notifications.value = []
    noticeTotal.value = 0
  } finally {
    notificationsLoading.value = false
  }
}

const loadUnreadCount = async () => {
  try {
    const res = await notificationApi.getUnreadCount()
    unreadCount.value = Number(res.data || 0)
  } catch (e) {
    unreadCount.value = 0
  }
}

watch([noticeSearch, noticeTypeFilter, noticeReadFilter], async () => {
  noticePage.value = 1
  await loadNotifications()
})

watch([noticePage, noticePageSize], async () => {
  await loadNotifications()
})

const loadNewsPanel = async () => {
  newsLoading.value = true
  try {
    const res = await publicApi.getPublishedNewsPage({
      page: newsPanelPage.value,
      size: newsPanelSize.value,
      category: newsCategoryFilter.value || undefined,
      keyword: newsSearchKeyword.value || undefined
    })
    const pageData = res.data || {}
    filteredNewsList.value = pageData.list || []
    newsPanelTotal.value = pageData.total || 0
  } catch (e) {
    filteredNewsList.value = []
    newsPanelTotal.value = 0
  } finally {
    newsLoading.value = false
  }
}

const loadPolicyPanel = async () => {
  policyLoading.value = true
  try {
    const res = await publicApi.getPublishedPolicyPage({
      page: policyPanelPage.value,
      size: policyPanelSize.value,
      policyType: policyTypeFilter.value || undefined,
      keyword: policySearchKeyword.value || undefined
    })
    const pageData = res.data || {}
    filteredPolicyList.value = pageData.list || []
    policyPanelTotal.value = pageData.total || 0
  } catch (e) {
    filteredPolicyList.value = []
    policyPanelTotal.value = 0
  } finally {
    policyLoading.value = false
  }
}

// 加载首页数据（新闻、政策和通知）
const loadHomeData = async () => {
  // 加载新闻
  newsLoading.value = true
  try {
    const res = await publicApi.getPublishedNewsPage({ page: 1, size: 20 })
    const pageData = res.data || {}
    homeNewsList.value = pageData.list || []
    await loadNewsPanel()
  } catch (error) {
    console.error('加载新闻失败:', error)
    homeNewsList.value = []
  } finally {
    newsLoading.value = false
  }

  // 加载政策
  policyLoading.value = true
  try {
    const res = await publicApi.getPublishedPolicyPage({ page: 1, size: 20 })
    const pageData = res.data || {}
    homePolicyList.value = pageData.list || []
    await loadPolicyPanel()
  } catch (error) {
    console.error('加载政策失败:', error)
    homePolicyList.value = []
  } finally {
    policyLoading.value = false
  }

  // 加载通知消息
  try {
    const res = await notificationApi.getMyPage({ page: 1, size: 10 })
    const pageData = res.data || {}
    homeNoticeList.value = (pageData.list || []).map(item => ({
      ...item,
      createTime: item.createTime ? dayjs(item.createTime).format('YYYY-MM-DD HH:mm:ss') : null
    }))
  } catch (error) {
    console.error('加载通知失败:', error)
    homeNoticeList.value = []
  }
  await loadUnreadCount()
}

// 筛选新闻
const filterNews = () => {
  newsPanelPage.value = 1
  loadNewsPanel()
}

// 筛选政策
const filterPolicy = () => {
  policyPanelPage.value = 1
  loadPolicyPanel()
}

// 获取面包屑标题
const getBreadcrumbTitle = (panel) => {
  const titles = {
    tasks: '飞行计划',
    airspace: '空域申请',
    airspaceInfo: '空域信息',
    aircraft: '飞行器管理',
    history: '飞行日志',
    notice: '通知公告',
    risk: '风险预警',
    news: '行业新闻',
    policy: '政策法规',
    profile: '个人主页',
    identity: '身份库'
  }
  return titles[panel] || panel
}

// 加载空域信息
const loadAirspaceInfo = () => {
  // 空域信息数据由 ResourceManagement 组件自行加载
}

// 加载起降基地数据
const loadLandingBaseData = () => {
  // 起降基地数据由 UserLandingBase 组件自行加载
}

// 日期格式化函数
const formatDate = (date) => {
  if (!date) return '-'
  return dayjs(date).format('YYYY-MM-DD')
}

</script>

<style scoped>
.home-container {
  position: relative;
  width: 100%;
  min-height: 100vh;
  overflow-x: hidden;
}

/* 背景图片 - 固定在home-content内部，随滚动移动 */
.bg-image {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 56.25vh;
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  z-index: 0;
}

/* 第一行透明导航条 - 默认透明背景 */
.nav-bar-first {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 75px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 30px;
  background: rgba(10, 14, 39, 0.2);
  z-index: 100;
  border-bottom: 2px solid rgba(255, 255, 255, 0.2);
  transition: all 0.3s;
}

/* 导航栏在白色背景时显示白色 */
.nav-bar-first.nav-white,
.nav-bar-second.nav-white {
  background: rgba(255, 255, 255, 0.95);
  border-bottom: 2px solid rgba(0, 0, 0, 0.15);
}

/* 导航栏在白色状态下的样式调整 */
.nav-bar-second.nav-white {
  border-top: 2px solid rgba(0, 0, 0, 0.15);
  border-bottom: 2px solid rgba(0, 0, 0, 0.15);
}

.nav-left {
  display: flex;
  align-items: center;
  gap: 15px;
}

.platform-logo {
  width: 40px;
  height: 40px;
}

.logo-svg {
  width: 100%;
  height: 100%;
  animation: logoRotate 20s linear infinite;
}

@keyframes logoRotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.platform-name {
  font-size: 24px;
  font-weight: bold;
  color: #000000;
  letter-spacing: 0.5px;
}

/* 确保所有导航栏文字都是黑色 */
.nav-bar-first .platform-name,
.nav-bar-first .search-type-text,
.nav-bar-first .search-input,
.nav-bar-first .dropdown-arrow,
.nav-bar-first .user-name,
.nav-bar-second .menu-item,
.nav-bar-second .customer-service,
.nav-bar-second .customer-service-phone {
  color: #000000 !important;
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

/* 搜索框区域 - 方形 */
.search-wrapper {
  display: flex;
  align-items: center;
  background: rgba(0, 200, 255, 0.05);
  border: 1px solid rgba(0, 200, 255, 0.4);
  border-radius: 0;
  position: relative;
}

.search-type-selector {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  padding: 0 12px;
  border-right: 1px solid rgba(0, 200, 255, 0.3);
  height: 32px;
  position: relative;
}

.search-type-text {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.85);
}

.dropdown-arrow {
  width: 10px;
  height: 10px;
  color: rgba(0, 200, 255, 0.8);
}

.search-type-dropdown {
  position: absolute;
  top: calc(100% + 8px);
  left: 0;
  min-width: 100px;
  background: rgba(10, 14, 39, 0.95);
  border: 1px solid rgba(0, 200, 255, 0.3);
  border-radius: 4px;
  padding: 6px 0;
  z-index: 2000;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.4);
}

.dropdown-item {
  padding: 8px 14px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.85);
  cursor: pointer;
  transition: all 0.2s;
}

.dropdown-item:hover {
  background: rgba(0, 200, 255, 0.15);
  color: #00d4ff;
}

.search-input-container {
  margin-left: 12px;
  margin-right: 6px;  
  position: relative;
  display: flex;
  align-items: center;
}

.search-input {
  width: 200px;
  padding: 6px 8px;
  padding-right: 28px;
  background: transparent;
  border: none;
  outline: none;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.9);
}

.search-input::placeholder {
  color: rgba(255, 255, 255, 0.4);
}

.search-clear-btn {
  position: absolute;
  right: 6px;
  width: 16px;
  height: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.2);
  border: none;
  border-radius: 50%;
  cursor: pointer;
  color: rgba(255, 255, 255, 0.7);
  transition: all 0.2s;
}

.search-clear-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  color: rgba(255, 255, 255, 0.9);
}

.search-clear-btn svg {
  width: 10px;
  height: 10px;
}

/* 注册登录按钮 - 直角方形 */
.auth-buttons {
  display: flex;
  gap: 10px;
}

.auth-btn {
  padding: 8px 20px;
  font-size: 14px;
  font-weight: 500;
  border-radius: 0;
  cursor: pointer;
  transition: all 0.3s;
}

.register-btn {
  background: transparent;
  border: 1px solid rgba(0, 200, 255, 0.5);
  color: #00d4ff;
}

.register-btn:hover {
  background: rgba(0, 200, 255, 0.1);
}

.login-btn {
  background: linear-gradient(135deg, #00d4ff 0%, #0088cc 100%);
  border: 1px solid #00d4ff;
  color: #fff;
}

.login-btn:hover {
  background: linear-gradient(135deg, #0088cc 0%, #00d4ff 100%);
}

/* 用户信息组 */
.user-info-group {
  display: flex;
  align-items: center;
  gap: 20px;
}

.msg-btn {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  color: #333;
  cursor: pointer;
  transition: all 0.3s;
}

.msg-btn:hover {
  background: rgba(0, 0, 0, 0.05);
  color: #409eff;
}

.user-avatar-wrapper {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 4px 10px;
  border-radius: 20px;
  transition: all 0.3s;
}

.user-avatar-wrapper:hover {
  background: rgba(255, 255, 255, 0.1);
}

.user-name-text {
  color: #333;
  font-size: 14px;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dropdown-icon {
  color: #333;
  font-size: 12px;
}

.user-avatar {
  border: 2px solid rgba(255, 255, 255, 0.3);
  background: #409eff;
  color: #fff;
}

/* 第二行透明导航条 - 默认透明背景 */
.nav-bar-second {
  position: fixed;
  top: 75px;
  left: 0;
  width: 100%;
  height: 45px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: rgba(10, 14, 39, 0.2);
  z-index: 99;
  border-bottom: 2px solid rgba(255, 255, 255, 0.2);
  border-top: 2px solid rgba(255, 255, 255, 0.2);
  transition: all 0.3s;
}

.nav-menu {
  display: flex;
  align-items: center;
  padding: 0 30px;
  gap: 5px;
}

.customer-service {
  display: flex;
  align-items: center;
  padding: 0 30px;
  font-size: 16.5px;
  color: #000000;
}

.customer-service-phone {
  color: #000000;
  font-weight: 600;
  margin-left: 8px;
}

.menu-item-wrapper {
  position: relative;
  display: inline-block;
}

.menu-item {
  position: relative;
  padding: 0 18px;
  height: 45px;
  display: flex;
  align-items: center;
  font-size: 16.5px;
  color: #000000;
  cursor: pointer;
  transition: all 0.3s;
}

.menu-item:hover {
  color: #000000;
}

.menu-item.active {
  color: #000000;
}

.menu-item.active::after {
  content: '';
  position: absolute;
  bottom: 6px;
  left: 50%;
  transform: translateX(-50%);
  width: 16px;
  height: 2px;
  background-color: #ff8c00;
}

/* 下拉菜单 */
.dropdown-menu {
  position: absolute;
  top: 100%;
  left: 0;
  width: 100%;
  background: rgba(10, 14, 39, 0.7);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(0, 200, 255, 0.3);
  border-radius: 4px;
  padding: 6px 0;
  z-index: 1000;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.4);
  animation: dropdownFadeIn 0.5s ease-out;
  transform-origin: top;
  text-align: center;
}

@keyframes dropdownFadeIn {
  from {
    opacity: 0;
    transform: scaleY(0);
  }
  to {
    opacity: 1;
    transform: scaleY(1);
  }
}

/* 内容区域 */
.content-section {
  position: relative;
  z-index: 1;
  padding-top: 120px;
  min-height: calc(100vh - 120px);
  background: #fff;
}

.home-content {
  /* 首页内容区域 - 固定高度，带背景图 */
  position: relative;
  height: 56.25vh;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  padding-bottom: 60px;
  margin-top: -120px;
  padding-top: 120px;
}

/* 核心功能入口区 */
.core-functions {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 24px;
  width: 100%;
  max-width: 1200px;
  margin-top: 48px;
}

.core-btn-wrapper {
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.core-btn-wrapper:hover {
  transform: translateY(-5px);
}

.core-btn {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  padding: 24px;
  display: flex;
  align-items: center;
  gap: 16px;
  height: 100px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(10px);
  position: relative;
  overflow: hidden;
}

.core-btn::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 4px;
  height: 100%;
  transition: all 0.3s ease;
}

.tasks-btn::before { background: #409eff; }
.aircraft-btn::before { background: #67c23a; }
.logs-btn::before { background: #e6a23c; }
.notice-btn::before { background: #f56c6c; }

.btn-icon-box {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s ease;
}

.tasks-btn .btn-icon-box { background: rgba(64, 158, 255, 0.1); color: #409eff; }
.aircraft-btn .btn-icon-box { background: rgba(103, 194, 58, 0.1); color: #67c23a; }
.logs-btn .btn-icon-box { background: rgba(230, 162, 60, 0.1); color: #e6a23c; }
.notice-btn .btn-icon-box { background: rgba(245, 108, 108, 0.1); color: #f56c6c; }

.core-icon {
  font-size: 28px;
}

.btn-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.btn-title {
  font-size: 18px;
  font-weight: 600;
  color: #1a1a1a;
  letter-spacing: 0.5px;
}

.btn-desc {
  font-size: 13px;
  color: #666;
  font-weight: 400;
}

.btn-arrow {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: #f5f7fa;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  transition: all 0.3s ease;
}

.core-btn-wrapper:hover .btn-arrow {
  background: #303133;
  color: #fff;
  transform: translateX(5px);
}

.core-btn-wrapper:hover .tasks-btn .btn-icon-box { background: #409eff; color: #fff; }
.core-btn-wrapper:hover .aircraft-btn .btn-icon-box { background: #67c23a; color: #fff; }
.core-btn-wrapper:hover .logs-btn .btn-icon-box { background: #e6a23c; color: #fff; }
.core-btn-wrapper:hover .notice-btn .btn-icon-box { background: #f56c6c; color: #fff; }

/* 响应式调整 */
@media (max-width: 1200px) {
  .core-functions {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .core-functions {
    grid-template-columns: 1fr;
  }
  .system-intro .intro-text {
    font-size: 32px;
  }
  .system-intro .intro-subtext {
    font-size: 18px;
  }
}

.home-bottom-section {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 30px;
  padding: 40px 60px;
  max-width: 1400px;
  margin: 0 auto;
}

.section-bottom {
  grid-column: 1 / -1;
  position: relative;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 8px;
  padding: 24px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  min-height: 324px;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.notice-item-simple {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: #f8f9fa;
  border-radius: 8px;
  transition: all 0.3s;
  cursor: pointer;
  position: relative;
}

.notice-item-simple:hover {
  background: #e3f2fd;
  transform: translateX(4px);
}

.notice-icon-wrapper-simple {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 18px;
}

.notice-content-simple {
  flex: 1;
  min-width: 0;
}

.notice-title-simple {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-time-simple {
  font-size: 12px;
  color: #909399;
}

.notice-status-dot-simple {
  width: 8px;
  height: 8px;
  background: #f5222d;
  border-radius: 50%;
  flex-shrink: 0;
}

.section-left,
.section-right {
  position: relative;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 8px;
  padding: 24px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  min-height: 324px;
}

.section-left {
  padding-top: 16px;
}

.section-right {
  padding-top: 14px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 2px solid rgba(0, 200, 255, 0.2);
}

.section-title {
  font-size: 20px;
  font-weight: 600;
  color: #000000;
  margin: 0;
}

.news-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.policy-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.news-item {
  display: flex;
  gap: 12px;
  padding: 10px 12px;
  background: #f8f9fa;
  border-radius: 4px;
  transition: all 0.3s;
  cursor: pointer;
}

.news-item:hover {
  background: #e3f2fd;
  transform: translateX(4px);
}

.news-date {
  flex-shrink: 0;
  font-size: 12px;
  color: #000000;
  padding-top: 2px;
  min-width: 75px;
}

.news-content {
  flex: 1;
}

.news-title {
  font-size: 14px;
  font-weight: 600;
  color: #000000 !important;
  margin: 0 0 4px 0;
  line-height: 1.3;
}

.news-desc {
  font-size: 12px;
  color: #000000;
  margin: 0;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.policy-item {
  display: flex;
  gap: 10px;
  padding: 8px 12px;
  background: #f8f9fa;
  border-radius: 4px;
  transition: all 0.3s;
  cursor: pointer;
}

.policy-item:hover {
  background: #e8f5e9;
  transform: translateX(4px);
}

.policy-content {
  flex: 1;
}

.policy-title {
  font-size: 13px;
  font-weight: 600;
  color: #000000;
  margin: 0 0 2px 0;
  line-height: 1.3;
}

.policy-date {
  font-size: 11px;
  color: #000000;
  margin: 0;
}

/* 面包屑导航 */
.breadcrumb-bar {
  padding: 20px 0;
  margin-bottom: 20px;
  border-bottom: 2px solid #e4e7ed;
}

.breadcrumb-bar .el-breadcrumb {
  font-size: 14px;
}

.breadcrumb-home {
  cursor: pointer;
}

.breadcrumb-home:hover {
  color: #409eff;
}

.panel-wrapper {
  width: 100%;
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

/* 面板容器 */
.panel-container {
  background: transparent;
  border: none;
  border-radius: 0;
  box-shadow: none;
  margin-bottom: 0;
  padding: 0;
}

/* 确保面板背景为白色 */
.panel-wrapper {
  background: #fff;
  width: 100%;
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

/* 面板内嵌组件样式适配 */
.panel-container {
  background: #fff;
  width: 100%;
}

.panel-container :deep(.el-card) {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  border-radius: 8px;
}

.panel-container :deep(.el-card__header) {
  background: #f5f7fa;
  border-bottom: 1px solid #e4e7ed;
  padding: 18px 20px;
}

.panel-container :deep(.card-title) {
  color: #000000 !important;
}

.panel-container :deep(.el-card__body) {
  padding: 20px;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
}

.panel-title {
  margin: 0;
  font-size: 18px;
  color: #303133;
  font-weight: 600;
}

.panel-header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.return-btn {
  padding: 8px 20px;
  font-size: 14px;
}

.close-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 100, 100, 0.1);
  border: 1px solid rgba(255, 100, 100, 0.3);
  border-radius: 4px;
  color: #ff6464;
  cursor: pointer;
  font-size: 20px;
  transition: all 0.2s;
}

.close-btn:hover {
  background: rgba(255, 100, 100, 0.2);
  transform: scale(1.05);
}

.back-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(59, 130, 246, 0.1);
  border: 1px solid rgba(59, 130, 246, 0.3);
  border-radius: 4px;
  color: #3b82f6;
  cursor: pointer;
  transition: all 0.2s;
}

.back-btn:hover {
  background: rgba(59, 130, 246, 0.2);
  transform: translateX(-2px);
}

.back-btn .el-icon {
  font-size: 18px;
}

.panel-content {
  padding: 25px;
}

/* 筛选栏 */
.filter-bar {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

/* 飞行器网格 */
.aircraft-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
}

.aircraft-card {
  background: rgba(30, 40, 70, 0.6);
  border: 1px solid rgba(0, 200, 255, 0.15);
  border-radius: 8px;
  padding: 20px;
  transition: all 0.3s;
}

.aircraft-card:hover {
  border-color: rgba(0, 200, 255, 0.4);
  box-shadow: 0 4px 16px rgba(0, 200, 255, 0.2);
}

.aircraft-image {
  height: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 0, 0, 0.2);
  border-radius: 6px;
  margin-bottom: 15px;
}

.aircraft-name {
  font-size: 16px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.9);
  margin-bottom: 6px;
}

.aircraft-type {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.6);
  margin-bottom: 12px;
}

.aircraft-actions {
  display: flex;
  gap: 10px;
}

/* 新闻列表 */
.news-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.news-item {
  padding: 16px;
  background: rgba(30, 40, 70, 0.5);
  border: 1px solid rgba(0, 200, 255, 0.1);
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s;
}

.news-item:hover {
  border-color: rgba(0, 200, 255, 0.3);
  background: rgba(30, 40, 70, 0.7);
}

/* 简洁新闻列表 - 面板专用 */
.simple-news-list,
.simple-policy-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.news-row,
.policy-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f0f0f0;
  transition: all 0.2s;
}

.news-row:hover,
.policy-row:hover {
  background: #f5f7fa;
  padding-left: 8px;
  padding-right: 8px;
  border-radius: 4px;
}

.news-title-simple,
.policy-title-simple {
  flex: 1;
  font-size: 14px;
  color: #303133;
  line-height: 1.5;
  cursor: pointer;
}

.news-title-simple:hover,
.policy-title-simple:hover {
  color: #409eff;
  text-decoration: underline;
}

.news-date-simple,
.policy-date-simple {
  flex-shrink: 0;
  font-size: 13px;
  color: #909399;
  margin-left: 20px;
  white-space: nowrap;
}

.news-title {
  font-size: 15px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.9);
  margin-bottom: 8px;
}

.news-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
  margin-bottom: 8px;
}

.news-summary {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.7);
  line-height: 1.6;
}

/* 政策列表 */
.policy-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.policy-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  background: rgba(30, 40, 70, 0.5);
  border-radius: 6px;
}

.policy-date {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.5);
}

/* 面板内Element Plus默认样式 - 白色背景 */
.panel-container :deep(.el-table) {
  background: #fff;
}

.panel-container :deep(.el-table__header th) {
  background: #f5f7fa;
  color: #303133;
  border-bottom: 1px solid #e4e7ed;
}

.panel-container :deep(.el-table__body td) {
  background: #fff;
  color: #606266;
  border-bottom: 1px solid #ebeef5;
}

.panel-container :deep(.el-table__body tr:hover > td) {
  background: #f5f7fa;
}

.panel-container :deep(.el-input__wrapper) {
  background: #fff;
  border: 1px solid #dcdfe6;
  box-shadow: none;
}

.panel-container :deep(.el-input__wrapper:hover) {
  border-color: #c0c4cc;
}

.panel-container :deep(.el-input__inner) {
  color: #303133;
}

.panel-container :deep(.el-input__inner::placeholder) {
  color: #a8abb2;
}

.panel-container :deep(.el-select .el-input__wrapper) {
  background: #fff;
  border: 1px solid #dcdfe6;
}

.panel-container :deep(.el-button--primary) {
  background: #409eff;
  border-color: #409eff;
}

.panel-container :deep(.el-button--success) {
  background: #67c23a;
  border-color: #67c23a;
}

.panel-container :deep(.el-tag):not(.approval-status-tag) {
  background: #ecf5ff;
  border: 1px solid #d9ecff;
  color: #409eff;
}

.panel-container :deep(.el-alert) {
  background: #fdf6ec;
  border: 1px solid #faecd8;
}

.panel-container :deep(.el-alert__title) {
  color: #e6a23c;
}

.panel-container :deep(.el-timeline-item__timestamp) {
  color: #909399;
}

.panel-container :deep(.el-timeline-item__wrapper .el-card) {
  background: #fff;
  border: 1px solid #ebeef5;
}

.panel-container :deep(.el-timeline-item__wrapper .el-card h4) {
  color: #303133;
}

.panel-container :deep(.el-timeline-item__wrapper .el-card p) {
  color: #606266;
}

/* 下拉菜单保持深色样式 */
.search-type-dropdown,
.dropdown-menu {
  background: rgba(10, 14, 39, 0.95);
  border: 1px solid rgba(0, 200, 255, 0.3);
  border-radius: 4px;
  padding: 6px 0;
  z-index: 2000;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.4);
}

.dropdown-item {
  padding: 8px 14px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.85);
  cursor: pointer;
  transition: all 0.2s;
}

.dropdown-item:hover {
  background: rgba(0, 200, 255, 0.15);
  color: #00d4ff;
}

/* 社区列表样式 */
.community-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.community-item {
  padding: 16px;
  background: #f8f9fa;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s;
}

.community-item:hover {
  border-color: #409eff;
  background: #e3f2fd;
  transform: translateX(4px);
}

.community-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 14px;
  font-weight: 600;
}

.user-details {
  display: flex;
  flex-direction: column;
}

.user-name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.post-time {
  font-size: 12px;
  color: #909399;
}

.community-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
  line-height: 1.4;
}

.community-content {
  font-size: 14px;
  color: #606266;
  line-height: 1.6;
  margin-bottom: 12px;
}

.community-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #909399;
}

.community-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}

/* 页脚 */
.footer {
  background: linear-gradient(to bottom, #37474f, #263238);
  color: #d4d4d4;
  padding: 30px 0;
  margin-top: 40px;
}

.footer-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 60px;
  display: flex;
  flex-direction: column;
  gap: 15px;
  align-items: center;
  text-align: center;
}

.footer-title {
  font-size: 16px;
  font-weight: 600;
  color: #ff8c00;
  margin-bottom: 10px;
}

.footer-links {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
  justify-content: center;
}

.footer-links a {
  color: #d4d4d4;
  text-decoration: none;
  font-size: 14px;
  transition: all 0.3s;
}

.footer-links a:hover {
  color: #ff8c00;
  text-decoration: underline;
}

.footer-divider {
  height: 1px;
  background: rgba(255, 255, 255, 0.1);
  width: 100%;
}

.footer-stats {
  display: flex;
  gap: 30px;
  justify-content: center;
}

.stat-item {
  font-size: 14px;
  color: #d4d4d4;
}

.stat-value {
  color: #ff8c00;
  font-weight: 600;
  font-size: 16px;
}

.footer-copyright {
  font-size: 13px;
  color: #999;
}

/* 飞行日志详情对话框 */
.log-detail-content {
  padding: 10px 0;
}

.log-detail-content :deep(.el-descriptions__label) {
  font-weight: 600;
  color: #303133;
}
/* 通知面板样式 */
.notice-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  gap: 16px;
  flex-wrap: wrap;
}

.toolbar-left {
  display: flex;
  gap: 12px;
  flex: 1;
  min-width: 300px;
}

.notice-search {
  width: 240px;
}

.notice-filter {
  width: 140px;
}

.toolbar-right {
  display: flex;
  gap: 12px;
  align-items: center;
}

.notice-list-container {
  min-height: 400px;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.notice-item {
  display: flex;
  align-items: flex-start;
  padding: 16px;
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  position: relative;
}

.notice-item:hover {
  background: #f8f9fa;
  border-color: #dcdfe6;
  transform: translateY(-1px);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.notice-item.unread {
  background: #f0f9ff;
  border-color: #b3d8ff;
}

.notice-icon-wrapper {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
  flex-shrink: 0;
  font-size: 20px;
}

.type-task { background: #e6f7ff; color: #1890ff; }
.type-approval { background: #f6ffed; color: #52c41a; }
.type-risk { background: #fff1f0; color: #f5222d; }
.type-schedule { background: #f0f5ff; color: #2f54eb; }
.type-system { background: #fff7e6; color: #fa8c16; }
.type-default { background: #f5f5f5; color: #8c8c8c; }

.notice-main {
  flex: 1;
  min-width: 0;
}

.notice-header-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.notice-title {
  font-size: 15px;
  font-weight: 500;
  color: #303133;
}

.unread .notice-title {
  font-weight: 600;
  color: #000;
}

.notice-time {
  font-size: 12px;
  color: #909399;
  flex-shrink: 0;
  margin-left: 10px;
}

.notice-preview {
  font-size: 13px;
  color: #606266;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  line-height: 1.5;
}

.notice-status-dot {
  position: absolute;
  top: 16px;
  right: 16px;
  width: 8px;
  height: 8px;
  background: #f5222d;
  border-radius: 50%;
}

/* 详情弹窗 */
.notice-detail-content {
  padding: 10px 0;
}

.detail-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #ebeef5;
}

.detail-time {
  font-size: 13px;
  color: #909399;
}

.detail-body {
  font-size: 15px;
  line-height: 1.6;
  color: #303133;
  white-space: pre-wrap;
  min-height: 100px;
}

/* 飞行日志新布局 */
.flight-log-layout {
  display: flex;
  gap: 24px;
  min-height: 500px;
}

.log-sidebar {
  width: 280px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.log-stats-card {
  background: #f8fafc;
  border-radius: 12px;
  padding: 20px;
  border: 1px solid #e2e8f0;
}

.stats-title {
  font-size: 14px;
  color: #64748b;
  margin-bottom: 16px;
  font-weight: 500;
}

.stats-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.stat-box {
  text-align: center;
  flex: 1;
}

.stat-num {
  font-size: 24px;
  font-weight: 700;
  color: #0f172a;
  line-height: 1.2;
  font-family: 'DIN Alternate', sans-serif;
}

.stat-label {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 4px;
}

.stat-divider {
  width: 1px;
  height: 32px;
  background: #cbd5e1;
  margin: 0 16px;
}

.log-filter-group {
  background: #fff;
}

.filter-header {
  font-size: 14px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 12px;
}

.export-btn {
  width: 100%;
  border-radius: 8px;
  height: 40px;
}

.log-timeline-area {
  flex: 1;
  padding-right: 20px;
  max-height: 600px;
  overflow-y: auto;
}

/* 隐藏滚动条但保留功能 */
.log-timeline-area::-webkit-scrollbar {
  width: 6px;
}
.log-timeline-area::-webkit-scrollbar-thumb {
  background: #e2e8f0;
  border-radius: 3px;
}

.log-card {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 16px;
  transition: all 0.2s ease;
  cursor: pointer;
  box-shadow: 0 1px 3px rgba(0,0,0,0.05);
}

.log-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1);
  border-color: #cbd5e1;
}

.log-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px dashed #f1f5f9;
}

.log-time {
  font-size: 16px;
  font-weight: 700;
  color: #334155;
  font-family: monospace;
}

.log-main-info {
  margin-bottom: 16px;
}

.log-task-name {
  margin: 0 0 6px 0;
  font-size: 16px;
  font-weight: 600;
  color: #1e293b;
}

.log-aircraft-info {
  font-size: 13px;
  color: #64748b;
  display: flex;
  align-items: center;
  gap: 6px;
}

.log-metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  background: #f8fafc;
  padding: 12px;
  border-radius: 8px;
}

.metric-item {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.metric-item .label {
  font-size: 11px;
  color: #94a3b8;
  margin-bottom: 2px;
}

.metric-item .value {
  font-size: 14px;
  font-weight: 600;
  color: #475569;
}

.metric-item small {
  font-size: 10px;
  font-weight: 400;
  margin-left: 2px;
  color: #94a3b8;
}

.log-card-footer {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #f1f5f9;
}

.location-route {
  display: flex;
  align-items: center;
  font-size: 12px;
  color: #64748b;
  gap: 8px;
}

.location-route .arrow {
  color: #cbd5e1;
}

.panel-pagination {
  display: flex;
  justify-content: center;
  margin-top: 18px;
}

.news-card-list,
.policy-card-list,
.tech-card-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.news-card,
.policy-card,
.tech-card {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 10px;
  padding: 14px 16px;
  cursor: pointer;
  transition: all 0.2s;
}

.news-card:hover,
.policy-card:hover,
.tech-card:hover {
  border-color: #c0c4cc;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.06);
  transform: translateY(-1px);
}

.news-card-top,
.policy-card-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.news-card-title,
.policy-card-title,
.tech-card-title {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  line-height: 1.4;
}

.news-card-meta,
.policy-card-meta,
.tech-card-meta {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 10px;
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  align-items: center;
}

.dot-sep {
  color: #cbd5e1;
}

.news-card-summary,
.policy-card-summary,
.tech-card-summary {
  font-size: 13px;
  color: #475569;
  line-height: 1.6;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.doc-paper {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 10px;
  padding: 26px 34px;
}

.doc-title {
  text-align: center;
  font-size: 22px;
  font-weight: 800;
  color: #0f172a;
  letter-spacing: 1px;
  margin-bottom: 14px;
}

.doc-meta {
  border-top: 1px solid #f1f5f9;
  border-bottom: 1px solid #f1f5f9;
  padding: 10px 0;
  margin-bottom: 16px;
  color: #475569;
  font-size: 13px;
}

.doc-meta-row {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  line-height: 1.8;
}

.meta-k {
  color: #64748b;
}

.meta-v {
  color: #0f172a;
  margin-right: 16px;
}

.doc-body {
  color: #0f172a;
  font-size: 15px;
  line-height: 1.9;
}

.doc-body :deep(p) {
  margin: 0 0 10px 0;
  text-indent: 2em;
}

.doc-attachments {
  margin-top: 18px;
  padding-top: 12px;
  border-top: 1px dashed #e2e8f0;
}

.att-title {
  font-size: 14px;
  font-weight: 700;
  color: #334155;
  margin-bottom: 8px;
}

.att-item {
  margin: 6px 0;
  font-size: 14px;
}

.att-link {
  color: #409eff;
  text-decoration: none;
}

.att-link:hover {
  text-decoration: underline;
}

.doc-signature {
  margin-top: 22px;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
  color: #0f172a;
  font-size: 14px;
}

/* ================== 新增：快捷导航与政务风格样式 ================== */

/* 1. 快捷入口覆盖层 */
.quick-entry-overlay {
  position: absolute;
  bottom: 40px;
  left: 60px; /* 左下角定位 */
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  padding: 20px 24px;
  border-radius: 8px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.6);
  z-index: 10;
  min-width: 380px;
}

.quick-entry-title {
  font-size: 16px;
  font-weight: 700;
  color: #1e293b;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
}

.quick-entry-title::before {
  content: '';
  display: block;
  width: 4px;
  height: 16px;
  background: #0066cc; /* 政务蓝 */
  margin-right: 8px;
  border-radius: 2px;
}

.quick-entry-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 12px;
}

.quick-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  transition: all 0.2s;
  padding: 8px 0;
  border-radius: 6px;
}

.quick-btn:hover {
  background: #f1f5f9;
  transform: translateY(-2px);
}

.quick-btn .el-icon {
  font-size: 24px;
  color: #0066cc;
  background: #e6f0ff;
  padding: 10px;
  border-radius: 12px;
  box-sizing: content-box;
}

.quick-btn span {
  font-size: 13px;
  color: #334155;
  font-weight: 500;
}

/* 2. 政务风格底部区域 */
.gov-bottom-section {
  max-width: 1400px;
  margin: 0 auto;
  padding: 40px 60px;
  display: grid;
  grid-template-columns: 1.4fr 1fr; /* 左宽右窄 */
  gap: 40px;
}

.gov-left-panel,
.gov-right-panel {
  background: #fff;
}

.gov-panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 2px solid #e2e8f0;
  padding-bottom: 12px;
  margin-bottom: 16px;
}

.gov-panel-title {
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
  position: relative;
  padding-left: 12px;
}

.gov-panel-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 4px;
  bottom: 4px;
  width: 4px;
  background: #d93025; /* 红色强调，政务常用 */
  border-radius: 2px;
}

.gov-tabs {
  display: flex;
  align-items: center;
  gap: 16px;
}

.gov-tab {
  font-size: 18px;
  font-weight: 600;
  color: #64748b;
  cursor: pointer;
  transition: color 0.2s;
  padding-bottom: 14px;
  margin-bottom: -14px;
  border-bottom: 2px solid transparent;
}

.gov-tab.active {
  color: #0066cc;
  border-bottom-color: #0066cc;
}

.gov-tab-divider {
  color: #cbd5e1;
  font-weight: 300;
}

.gov-more-link {
  font-size: 13px;
  color: #64748b;
}

.gov-more-link:hover {
  color: #0066cc;
}

/* 列表样式 */
.gov-list-container {
  min-height: 280px;
}

.gov-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.gov-list-item {
  display: flex;
  align-items: center;
  padding: 12px 8px;
  border-bottom: 1px dashed #e2e8f0;
  cursor: pointer;
  transition: all 0.2s;
}

.gov-list-item:hover {
  background: #f8fafc;
  padding-left: 12px;
}

/* 点击高亮 */
.gov-list-item.item-active {
  background: #f0f9ff;
}

.gov-list-item.item-active .gov-item-title {
  color: #0066cc;
  font-weight: 600;
}

.gov-item-dot {
  width: 4px;
  height: 4px;
  background: #cbd5e1;
  border-radius: 50%;
  margin-right: 12px;
  flex-shrink: 0;
}

.gov-item-icon {
  margin-right: 10px;
  display: flex;
  align-items: center;
}

.gov-item-title {
  flex: 1;
  font-size: 15px;
  color: #334155;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-right: 16px;
}

.gov-item-date {
  font-size: 13px;
  color: #94a3b8;
  font-family: monospace;
  flex-shrink: 0;
}

.gov-item-new {
  font-size: 10px;
  color: #f56c6c;
  background: #fef0f0;
  padding: 1px 4px;
  border-radius: 2px;
  margin-right: 8px;
  font-weight: 600;
}

/* 响应式 */
@media (max-width: 1024px) {
  .gov-bottom-section {
    grid-template-columns: 1fr;
    gap: 30px;
  }
  
  .quick-entry-overlay {
    left: 50%;
    transform: translateX(-50%);
    bottom: 20px;
    width: 90%;
    min-width: auto;
  }
}

/* ================== 新增：透明快捷导航与三栏布局样式 ================== */

/* 透明模式快捷导航 */
.quick-entry-overlay.transparent-mode {
  background: transparent;
  border: none;
  box-shadow: none;
  backdrop-filter: none;
  padding: 0;
  min-width: auto;
  bottom: 120px; /* 上移 */
  left: 120px;   /* 右移 */
}

.project-hero-title {
  margin-bottom: 24px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.5);
}

.hero-main {
  font-size: 32px;
  font-weight: 800;
  color: #fff;
  letter-spacing: 2px;
  margin-bottom: 4px;
}

.hero-sub {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.9);
  text-transform: uppercase;
  letter-spacing: 1px;
}

.quick-btn-glass {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  transition: all 0.3s;
}

.quick-btn-glass:hover .glass-icon {
  background: rgba(255, 255, 255, 0.3);
  transform: translateY(-4px);
}

.glass-icon {
  width: 56px;
  height: 56px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(8px);
  border: 1px solid rgba(255, 255, 255, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: #fff;
  transition: all 0.3s;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
}

.quick-btn-glass span {
  font-size: 14px;
  color: #fff;
  font-weight: 500;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.5);
}

/* 混合布局: 上2下1 (新闻/政策第一排，通知第二排) */
.gov-bottom-section.mixed-layout {
  grid-template-columns: 1fr 1fr;
  column-gap: 40px;
  row-gap: 80px; /* 增加行间距，使通知公告下移 */
  padding: 40px 60px;
}

.gov-bottom-section.mixed-layout .gov-panel:nth-child(3) {
  grid-column: 1 / -1;
  border-top: 1px solid #f0f0f0; /* 添加顶部分隔线增强区分 */
  padding-top: 40px;
}

.gov-panel {
  background: #fff;
  border-radius: 8px;
  /* padding: 20px; 移除padding让列表贴边，或者保留视情况而定 */
  height: 100%;
}

.gov-panel-header {
  border-bottom: 2px solid #f0f0f0;
  padding-bottom: 12px;
  margin-bottom: 16px;
}

.gov-panel-title {
  font-size: 18px;
  font-weight: 700;
  color: #1a1a1a;
  position: relative;
  padding-left: 14px;
}

.gov-panel-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 4px;
  bottom: 4px;
  width: 4px;
  background: #0066cc;
  border-radius: 2px;
}

.gov-list-item {
  padding: 14px 0;
  border-bottom: 1px dashed #e8e8e8;
  display: flex;
  align-items: center;
}

.gov-item-square {
  width: 6px;
  height: 6px;
  background: #d9d9d9;
  margin-right: 12px;
  flex-shrink: 0;
  transform: rotate(45deg);
}

.gov-list-item:hover .gov-item-square {
  background: #0066cc;
}

.gov-item-arrow {
  margin-right: 8px;
  color: #bfbfbf;
  font-size: 12px;
  display: flex;
  align-items: center;
}

.gov-list-item:hover .gov-item-arrow {
  color: #0066cc;
}

.gov-item-title {
  flex: 1;
  font-size: 15px;
  color: #333;
  margin-right: 12px;
}

.gov-list-item:hover .gov-item-title {
  color: #0066cc;
}

.gov-item-date {
  font-size: 13px;
  color: #999;
  font-family: Arial, sans-serif;
}

/* 高亮闪烁动画 */
@keyframes flashHighlight {
  0% { background-color: rgba(255, 235, 59, 0); }
  25% { background-color: rgba(255, 235, 59, 0.4); }
  50% { background-color: rgba(255, 235, 59, 0.1); }
  75% { background-color: rgba(255, 235, 59, 0.4); }
  100% { background-color: rgba(255, 235, 59, 0); }
}

.flash-highlight {
  animation: flashHighlight 2s ease-out;
  border-left: 4px solid #f5222d !important;
  padding-left: 12px !important;
}

/* ================= New UI Redesign ================= */

/* Flight Log Grid */
.log-grid-view {
  padding: 10px;
}
.log-list-view {
  padding: 10px;
  flex: 1;
}
.log-cards-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
}
.log-table-wrapper {
  width: 100%;
}
.log-grid-item {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.05);
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
  overflow: hidden;
  display: flex;
}
.log-grid-item:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 16px rgba(0,0,0,0.1);
}
.log-item-status-bar {
  width: 6px;
  height: 100%;
}
.log-item-status-bar.success { background: #67c23a; }
.log-item-status-bar.warning { background: #e6a23c; }
.log-item-status-bar.danger { background: #f56c6c; }
.log-item-status-bar.info { background: #909399; }

.log-item-content {
  flex: 1;
  padding: 15px;
}
.log-item-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.log-date {
  font-size: 12px;
  color: #909399;
}
.log-item-title {
  margin: 0 0 8px;
  font-size: 16px;
  color: #303133;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.log-item-device {
  display: flex;
  align-items: center;
  gap: 5px;
  color: #606266;
  font-size: 13px;
  margin-bottom: 12px;
}
.log-item-metrics {
  display: flex;
  justify-content: space-between;
  border-top: 1px solid #ebeef5;
  padding-top: 8px;
}
.l-metric {
  display: flex;
  flex-direction: column;
  align-items: center;
}
.l-val {
  font-size: 16px;
  font-weight: bold;
  color: #409eff;
}
.l-unit {
  font-size: 10px;
  color: #909399;
}

/* Notification Grid */
.notice-list-container {
  padding: 10px;
  flex: 1;
}
.notice-cards-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
  padding: 10px;
}
.notice-card-item {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.05);
  padding: 16px;
  display: flex;
  gap: 15px;
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
  border: 1px solid #ebeef5;
}
.notice-card-item:hover {
  box-shadow: 0 6px 16px rgba(0,0,0,0.1);
  border-color: #c6e2ff;
}
.notice-card-item.unread {
  background: #fdf6ec;
}
.notice-card-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
align-items: center;
  justify-content: center;
  font-size: 24px;
  flex-shrink: 0;
}
.notice-card-icon.approval { background: #e1f3d8; color: #67c23a; }
.notice-card-icon.task { background: #ecf5ff; color: #409eff; }
.notice-card-icon.risk { background: #fef0f0; color: #f56c6c; }
.notice-card-icon.schedule { background: #f4f4f5; color: #909399; }

.notice-card-content {
  flex: 1;
  overflow: hidden;
}
.notice-card-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
}
.notice-type-tag {
  font-size: 12px;
  color: #606266;
  background: rgba(0,0,0,0.05);
  padding: 2px 6px;
  border-radius: 4px;
}
.notice-time {
  font-size: 12px;
  color: #999;
}
.notice-card-title {
  margin: 0 0 6px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.notice-card-preview {
  margin: 0;
  font-size: 13px;
  color: #606266;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.notice-unread-dot {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 8px;
  height: 8px;
  background: #f56c6c;
  border-radius: 50%;
}

/* Tech Magazine Grid */
.tech-list-container {
  padding: 10px;
  flex: 1;
}
.tech-magazine-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(350px, 1fr));
  gap: 25px;
  padding: 10px;
}
.tech-mag-item {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0,0,0,0.08);
  cursor: pointer;
  transition: transform 0.3s;
  display: flex;
  flex-direction: column;
}
.tech-mag-item:hover {
  transform: translateY(-5px);
}
.tech-mag-cover {
  height: 140px;
  background: linear-gradient(135deg, #a0cfff 0%, #409eff 100%);
  display: flex;
  align-items: center;
  justify-content: center;
}
.mag-icon {
  font-size: 48px;
  color: rgba(255,255,255,0.8);
}
.tech-mag-content {
  padding: 20px;
  flex: 1;
  display: flex;
  flex-direction: column;
}
.tech-mag-title {
  margin: 0 0 10px;
  font-size: 18px;
  font-weight: bold;
  color: #303133;
  line-height: 1.4;
}
.tech-mag-meta {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #909399;
  margin-bottom: 12px;
}
.tech-mag-desc {
  font-size: 14px;
  color: #606266;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin: 0;
}

/* Community Grid */
.community-grid-container {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
  padding: 10px;
  margin-top: 20px;
}
.community-card {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 20px;
  transition: all 0.3s;
}
.community-card:hover {
  box-shadow: 0 4px 16px rgba(0,0,0,0.1);
  border-color: #409eff;
}
.comm-card-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 15px;
}
.comm-user-info {
  display: flex;
  flex-direction: column;
}
.comm-username {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.comm-time {
  font-size: 12px;
  color: #909399;
}
.comm-title {
  margin: 0 0 10px;
  font-size: 16px;
  font-weight: bold;
  color: #303133;
}
.comm-desc {
  font-size: 14px;
  color: #606266;
  line-height: 1.6;
  margin: 0 0 15px;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.comm-footer {
  display: flex;
  gap: 20px;
  color: #909399;
  font-size: 13px;
  border-top: 1px solid #f2f6fc;
  padding-top: 12px;
}
.comm-stat {
  display: flex;
  align-items: center;
  gap: 4px;
  cursor: pointer;
}
.comm-stat:hover {
  color: #409eff;
}

/* Risk Cards List */
.risk-list-container {
  padding: 10px;
  flex: 1;
}
.risk-cards-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
  padding: 10px;
}
.risk-card-item {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  border: 1px solid #ebeef5;
  box-shadow: 0 2px 8px rgba(0,0,0,0.05);
  transition: all 0.3s;
  cursor: pointer;
}
.risk-card-item:hover {
  box-shadow: 0 6px 16px rgba(0,0,0,0.1);
  transform: translateY(-2px);
}
.risk-card-item.high {
  border-left: 4px solid #f56c6c;
}
.risk-card-item.medium {
  border-left: 4px solid #e6a23c;
}
.risk-card-item.low {
  border-left: 4px solid #409eff;
}
.risk-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.risk-level-badge {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 13px;
  font-weight: 600;
}
.risk-level-badge.high {
  background: #fef0f0;
  color: #f56c6c;
}
.risk-level-badge.medium {
  background: #fdf6ec;
  color: #e6a23c;
}
.risk-level-badge.low {
  background: #ecf5ff;
  color: #409eff;
}
.risk-time {
  font-size: 12px;
  color: #909399;
}
.risk-title {
  margin: 0 0 10px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  line-height: 1.5;
}
.risk-meta {
  display: flex;
  gap: 16px;
  font-size: 13px;
  color: #606266;
}
.risk-target, .risk-type {
  display: flex;
  align-items: center;
  gap: 4px;
}

/* 底部区域（友情链接 + 页脚） */
.footer-section {
  background: #f5f7fa;
  border-top: 1px solid #ebeef5;
}

/* Friend Links */
.friend-links {
  padding: 10px 0 20px 0;
  margin-top: -10px;
}
.friend-links-title {
  text-align: center;
  font-size: 16px;
  font-weight: 600;
  color: #ffffff;
  margin-bottom: 8px;
}
.friend-links-divider {
  width: 60px;
  height: 2px;
  background: #ffffff;
  margin: 0 auto 12px auto;
  opacity: 0.7;
}
.friend-links-content {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 30px;
  flex-wrap: wrap;
}
.friend-link {
  color: #ffffff;
  text-decoration: none;
  font-size: 14px;
  transition: color 0.3s;
}
.friend-link:hover {
  color: #ff8c00;
}
.link-separator {
  color: #ffffff;
  font-size: 14px;
  opacity: 0.7;
}

/* Footer Stats */
.footer-stats {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 40px;
  font-size: 14px;
  color: #ffffff;
  margin-bottom: 15px;
}
.stat-value {
  color: #ff8c00;
  font-weight: bold;
}
.footer-divider {
  max-width: 1400px;
  margin: 15px auto 10px;
  height: 1px;
  background: rgba(255, 255, 255, 0.3);
}
.footer-copyright {
  text-align: center;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.7);
}

</style>
<template>
  <div class="monitor-container">
    <div id="mapContainer" class="map-container"></div>
    <!-- 地图左下角版权信息 -->
    <div class="map-copyright">
      建筑模型数据来源于立方数据学社整理的Google Earth影像数据。<br>
      地图底图由高德地图提供。符合国家地理信息相关的法律规定。<br>
      审图号：{{ amapAuditNumber }}
    </div>
    <!-- 全局氛围扫描线 -->
    <div class="hud-atmosphere-scan"></div>
    <!-- 加载遮罩 -->
    <div v-if="loading" class="loading-overlay">
      <div class="loading-spinner"></div>
      <div class="loading-text">{{ loadingText }}</div>
      <div class="loading-copyright">
        建筑模型数据来源于立方数据学社整理的Google Earth影像数据。<br>
        地图底图由高德地图提供。符合国家地理信息相关的法律规定。<br>
        审图号：{{ amapAuditNumber }}
      </div>
    </div>

    <!-- ==================== 顶部标题栏 ==================== -->
    <div class="hud-topbar">
      <!-- 左侧切角装饰 -->
      <div class="topbar-corner-left"></div>
      <!-- 右侧切角装饰 -->
      <div class="topbar-corner-right"></div>
      <!-- 第一行：时间天气 | 大标题(带装饰) | 账户信息 -->
      <div class="topbar-row-1">
        <div class="topbar-left">
          <div class="topbar-weather">
            <div class="topbar-time-block">
              <div class="topbar-time-hms">{{ currentTimeHM }}</div>
              <div class="topbar-time-date">{{ currentDateStr }}</div>
            </div>
            <span class="topbar-weather-divider"></span>
            <div class="topbar-weather-block">
              <el-icon class="topbar-weather-sunny"><Sunny /></el-icon>
              <div class="topbar-weather-info">
                <div class="topbar-weather-temp">{{ weatherData.temperature !== '--' ? weatherData.temperature + '°C' : '--°C' }}</div>
                <div class="topbar-weather-detail">{{ getWeatherConditionText(weatherData.weatherCondition) }} {{ getWindDirectionText(weatherData.windDirection) }} {{ getWindLevelText(weatherData.windSpeed) }}</div>
              </div>
            </div>
          </div>
        </div>
        <div class="topbar-center">
          <div class="topbar-title-wrapper">
            <!-- 左侧机翼装饰 -->
            <svg class="topbar-wing left" viewBox="0 0 200 60" preserveAspectRatio="xMidYMid meet">
              <defs>
                <linearGradient id="wingGradL" x1="100%" y1="50%" x2="0%" y2="50%">
                  <stop offset="0%" stop-color="#00CFFF" stop-opacity="0.9"/>
                  <stop offset="60%" stop-color="#0088FF" stop-opacity="0.4"/>
                  <stop offset="100%" stop-color="#004488" stop-opacity="0"/>
                </linearGradient>
                <filter id="wingGlowL" x="-20%" y="-30%" width="140%" height="160%">
                  <feGaussianBlur stdDeviation="3" result="blur"/>
                  <feGaussianBlur stdDeviation="8" result="blur2"/>
                  <feMerge><feMergeNode in="blur2"/><feMergeNode in="blur"/><feMergeNode in="SourceGraphic"/></feMerge>
                </filter>
              </defs>
              <!-- 第一层（最长） -->
              <path d="M195 10 L130 18 L130 22 L190 15 Z" fill="url(#wingGradL)" filter="url(#wingGlowL)" opacity="0.9"/>
              <!-- 第二层 -->
              <path d="M180 24 L115 28 L115 34 L175 29 Z" fill="url(#wingGradL)" filter="url(#wingGlowL)" opacity="0.85"/>
              <!-- 第三层 -->
              <path d="M165 38 L105 40 L105 46 L158 42 Z" fill="url(#wingGradL)" filter="url(#wingGlowL)" opacity="0.75"/>
              <!-- 第四层（最短） -->
              <path d="M145 50 L98 51 L98 56 L138 54 Z" fill="url(#wingGradL)" filter="url(#wingGlowL)" opacity="0.55"/>
              <!-- 高亮边缘线 -->
              <path d="M195 10 L130 18" stroke="#00E5FF" stroke-width="1" fill="none" opacity="0.6"/>
              <path d="M180 24 L115 28" stroke="#00D0FF" stroke-width="1" fill="none" opacity="0.5"/>
              <path d="M165 38 L105 40" stroke="#00BBFF" stroke-width="0.8" fill="none" opacity="0.35"/>
            </svg>
            <div class="topbar-title-group">
              <div class="topbar-title">低空飞行器数字孪生协调调度大屏</div>
              <div class="topbar-title-line"></div>
            </div>
            <!-- 右侧机翼装饰 -->
            <svg class="topbar-wing right" viewBox="0 0 200 60" preserveAspectRatio="xMidYMid meet">
              <defs>
                <linearGradient id="wingGradR" x1="0%" y1="50%" x2="100%" y2="50%">
                  <stop offset="0%" stop-color="#00CFFF" stop-opacity="0.9"/>
                  <stop offset="60%" stop-color="#0088FF" stop-opacity="0.4"/>
                  <stop offset="100%" stop-color="#004488" stop-opacity="0"/>
                </linearGradient>
                <filter id="wingGlowR" x="-20%" y="-30%" width="140%" height="160%">
                  <feGaussianBlur stdDeviation="3" result="blur"/>
                  <feGaussianBlur stdDeviation="8" result="blur2"/>
                  <feMerge><feMergeNode in="blur2"/><feMergeNode in="blur"/><feMergeNode in="SourceGraphic"/></feMerge>
                </filter>
              </defs>
              <!-- 第一层（最长） -->
              <path d="M5 10 L70 18 L70 22 L10 15 Z" fill="url(#wingGradR)" filter="url(#wingGlowR)" opacity="0.9"/>
              <!-- 第二层 -->
              <path d="M20 24 L85 28 L85 34 L25 29 Z" fill="url(#wingGradR)" filter="url(#wingGlowR)" opacity="0.85"/>
              <!-- 第三层 -->
              <path d="M35 38 L95 40 L95 46 L42 42 Z" fill="url(#wingGradR)" filter="url(#wingGlowR)" opacity="0.75"/>
              <!-- 第四层（最短） -->
              <path d="M55 50 L102 51 L102 56 L62 54 Z" fill="url(#wingGradR)" filter="url(#wingGlowR)" opacity="0.55"/>
              <!-- 高亮边缘线 -->
              <path d="M5 10 L70 18" stroke="#00E5FF" stroke-width="1" fill="none" opacity="0.6"/>
              <path d="M20 24 L85 28" stroke="#00D0FF" stroke-width="1" fill="none" opacity="0.5"/>
              <path d="M35 38 L95 40" stroke="#00BBFF" stroke-width="0.8" fill="none" opacity="0.35"/>
            </svg>
          </div>
        </div>
        <div class="topbar-right">
          <!-- 搜索框 -->
          <div class="topbar-search">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索定位..."
              class="search-input"
              @keyup.enter="handleSearch"
              clearable>
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
          </div>
          <button class="topbar-text-btn" @click="goToBackend('/admin')">控制台</button>
          <button class="topbar-icon-btn" title="通知"><el-icon><BellFilled /></el-icon></button>
          <el-dropdown trigger="click" class="admin-dropdown">
            <span class="admin-label">
              管理员<el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="goToBackend('/admin/profile')">个人中心</el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
      <!-- 第二行：导航（从第一行底部延伸的轮廓线 + 平行四边形按钮） -->
      <div class="topbar-row-2">
        <!-- 左侧：指北针 + 经纬度 -->
        <div class="topbar-left-info">
          <div class="topbar-compass" :style="{ transform: `rotate(${mapBearing}deg)` }">
            <svg viewBox="0 0 60 60" width="36" height="36">
              <circle cx="30" cy="30" r="28" fill="rgba(6,18,38,0.8)" stroke="rgba(0,207,255,0.3)" stroke-width="1"/>
              <polygon points="30,6 33,28 30,24 27,28" fill="#FF4D4F" opacity="0.9"/>
              <polygon points="30,54 33,32 30,36 27,32" fill="rgba(230,247,255,0.3)"/>
              <text x="30" y="5" text-anchor="middle" fill="#FF4D4F" font-size="7" font-weight="bold">N</text>
            </svg>
          </div>
          <div class="topbar-coord">
            <span class="coord-label">LNG</span> {{ viewCenterText.split(',')[1] || '--' }}
            <span class="coord-sep"></span>
            <span class="coord-label">LAT</span> {{ viewCenterText.split(',')[0] || '--' }}
          </div>
          <div v-if="altitudeInfoVisible" class="topbar-altitude-info">
            <span class="coord-label">ALT</span> {{ currentCameraAlt }}m
          </div>
        </div>
        <div class="topbar-nav">
          <div :class="['nav-item', 'nav-first', { active: true }]"><el-icon><DataLine /></el-icon><span>态势总览</span></div>
          <div :class="['nav-item', 'nav-second']" @click="goToBackend('/admin/airspace')"><el-icon><Grid /></el-icon><span>空域管理</span></div>
          <div :class="['nav-item', 'nav-third']" @click="goToBackend('/admin/approvals')"><el-icon><Location /></el-icon><span>飞行管理</span></div>
          <div :class="['nav-item', 'nav-fourth']" @click="goToBackend('/admin/approvals')"><el-icon><SwitchButton /></el-icon><span>设备管理</span></div>
          <div :class="['nav-item', 'nav-fifth']" @click="goToBackend('/admin/risks')"><el-icon><WarnTriangleFilled /></el-icon><span>监视预警</span></div>
          <div :class="['nav-item', 'nav-sixth']" @click="goToBackend('/admin/landing-points')"><el-icon><Cloudy /></el-icon><span>起降地点</span></div>
          <div :class="['nav-item', 'nav-seventh']" @click="goToBackend('/admin/notifications')"><el-icon><Setting /></el-icon><span>调度管理</span></div>
          <div :class="['nav-item', 'nav-last']" @click="goToBackend('/admin/profile')"><el-icon><User /></el-icon><span>系统管理</span></div>
        </div>
      </div>
    </div>
    <!-- 自定义装饰线 -->
    <svg class="custom-decoration-line" viewBox="0 0 2489 1403" preserveAspectRatio="none" xmlns="http://www.w3.org/2000/svg">
      <polyline points="0,637 493,637 538,1389 1950,1389 1996,637 2489,637"
                fill="none"
                stroke="rgb(1, 139, 193)"
                stroke-width="8"
                vector-effect="non-scaling-stroke"/>
    </svg>

    <!-- ==================== 左侧统计面板 ==================== -->
    <div class="hud-left-panel">
      <!-- 1. 运行态势总览 -->
      <div class="hud-card-wrap">
        <div class="hud-card">
          <div class="hud-card-corner top-left"></div>
          <div class="hud-card-corner top-right"></div>
          <div class="hud-card-corner bottom-left"></div>
          <div class="hud-card-corner bottom-right"></div>
        <div class="hud-card-header">
          <div class="hud-card-icon"></div>
          <span class="hud-card-title">运行态势总览</span>
        </div>
        <div class="hud-cyber-overview">
          <div class="cyber-item" style="--c: #00cfff; --bg: rgba(0,207,255,0.05); --border: rgba(0,207,255,0.2)">
            <div class="cyber-bar"></div>
            <el-icon class="cyber-icon"><Location /></el-icon>
            <div class="cyber-info">
              <span class="cyber-label">在册飞行器</span>
              <b class="cyber-val">{{ totalAircraftCount }}</b>
            </div>
          </div>
          <div class="cyber-item" style="--c: #0088ff; --bg: rgba(0,136,255,0.05); --border: rgba(0,136,255,0.2)">
            <div class="cyber-bar"></div>
            <el-icon class="cyber-icon"><Position /></el-icon>
            <div class="cyber-info">
              <span class="cyber-label">今日飞行中</span>
              <b class="cyber-val">{{ flyingAircraftCount }}</b>
            </div>
          </div>
          <div class="cyber-item" style="--c: #00ff88; --bg: rgba(0,255,136,0.05); --border: rgba(0,255,136,0.2)">
            <div class="cyber-bar"></div>
            <el-icon class="cyber-icon"><CircleCheckFilled /></el-icon>
            <div class="cyber-info">
              <span class="cyber-label">今日完成任务</span>
              <b class="cyber-val">{{ completedTaskCount }}</b>
            </div>
          </div>
          <div class="cyber-item" style="--c: #ffd500; --bg: rgba(255,213,0,0.05); --border: rgba(255,213,0,0.2)">
            <div class="cyber-bar"></div>
            <el-icon class="cyber-icon"><DataLine /></el-icon>
            <div class="cyber-info">
              <span class="cyber-label">待执行计划</span>
              <b class="cyber-val">{{ expectedAircraftCount }}</b>
            </div>
          </div>
          <div class="cyber-item" style="--c: #00cfff; --bg: rgba(0,207,255,0.05); --border: rgba(0,207,255,0.2)">
            <div class="cyber-bar"></div>
            <el-icon class="cyber-icon"><Document /></el-icon>
            <div class="cyber-info">
              <span class="cyber-label">待处理任务</span>
              <b class="cyber-val">{{ pendingTaskCount }}</b>
            </div>
          </div>
          <div class="cyber-item cyber-alert" style="--c: #ff0055; --bg: rgba(255,0,85,0.05); --border: rgba(255,0,85,0.2)">
            <div class="cyber-bar"></div>
            <el-icon class="cyber-icon"><WarnTriangleFilled /></el-icon>
            <div class="cyber-info">
              <span class="cyber-label">违规飞行</span>
              <b class="cyber-val">{{ abnormalAircraftCount }}</b>
            </div>
          </div>
        </div>
        </div>
      </div>

      <!-- 2. 空域使用情况 -->
      <div class="hud-card-wrap">
        <div class="hud-card">
          <div class="hud-card-corner top-left"></div>
          <div class="hud-card-corner top-right"></div>
          <div class="hud-card-corner bottom-left"></div>
          <div class="hud-card-corner bottom-right"></div>
        <div class="hud-card-header">
          <div class="hud-card-icon air"></div>
          <span class="hud-card-title">空域使用情况</span>
        </div>
        <div class="hud-airspace-grid">
          <div v-for="item in airspaceStats" :key="item.type" class="hud-airspace-cell">
            <div class="airspace-cell-header">
              <span class="airspace-type-dot" :class="item.type"></span>
              <span class="airspace-name">{{ item.typeName }}</span>
              <span class="airspace-pct" :class="item.type">{{ item.utilization }}%</span>
            </div>
            <div class="airspace-bar-bg">
              <div class="airspace-bar-fill" :class="item.type" :style="{ width: item.utilization + '%' }"></div>
            </div>
            <div class="airspace-cell-footer">
              <span>飞行器 <b>{{ item.aircraftCount }}</b></span>
              <span>空域数 <b>{{ item.total }}</b></span>
            </div>
          </div>
          <div v-if="airspaceStats.length === 0" class="hud-empty-tip">暂无空域数据</div>
        </div>
        </div>
      </div>

      <!-- 3. 飞行任务统计 -->
      <div class="hud-card-wrap">
        <div class="hud-card">
          <div class="hud-card-corner top-left"></div>
          <div class="hud-card-corner top-right"></div>
          <div class="hud-card-corner bottom-left"></div>
          <div class="hud-card-corner bottom-right"></div>
        <div class="hud-card-header">
          <div class="hud-card-icon task"></div>
          <span class="hud-card-title">飞行任务统计</span>
          <div class="hud-card-tabs" style="margin-left:auto">
            <span :class="['hud-tab', { active: taskPeriod === 'day' }]" @click="changeTaskPeriod('day')">日</span>
            <span :class="['hud-tab', { active: taskPeriod === 'month' }]" @click="changeTaskPeriod('month')">月</span>
            <span :class="['hud-tab', { active: taskPeriod === 'year' }]" @click="changeTaskPeriod('year')">年</span>
          </div>
        </div>
        <div class="hud-task-stats">
          <div class="task-stat-item"><span class="task-stat-label">计划总数</span><b class="task-stat-val">{{ taskStats.totalTasks }}</b></div>
          <div class="task-stat-item"><span class="task-stat-label">已完成</span><b class="task-stat-val green">{{ taskStats.completedTasks }}</b></div>
          <div class="task-stat-item"><span class="task-stat-label">进行中</span><b class="task-stat-val blue">{{ taskStats.executingTasks }}</b></div>
          <div class="task-stat-item"><span class="task-stat-label">已取消</span><b class="task-stat-val grey">{{ taskStats.cancelledTasks }}</b></div>
        </div>
        <div id="taskTrendChart" class="hud-trend-chart"></div>
        </div>
      </div>

      <!-- 4. 气象环境监测 -->
      <div class="hud-card-wrap">
        <div class="hud-card mini">
          <div class="hud-card-corner top-left"></div>
          <div class="hud-card-corner top-right"></div>
          <div class="hud-card-corner bottom-left"></div>
          <div class="hud-card-corner bottom-right"></div>
        <div class="hud-card-header">
          <div class="hud-card-icon weather"></div>
          <span class="hud-card-title">气象环境监测</span>
        </div>
        <div class="hud-weather-compact">
          <div class="hud-weather-item"><span class="weather-icon">🌡</span><span class="weather-val">{{ weatherData.temperature }}°C</span></div>
          <div class="hud-weather-item"><span class="weather-icon">💧</span><span class="weather-val">{{ weatherData.humidity }}%</span></div>
          <div class="hud-weather-item"><span class="weather-icon">🌬</span><span class="weather-val">{{ getWindDirectionText(weatherData.windDirection) }}{{ getWindLevelText(weatherData.windSpeed) }}</span></div>
          <div class="hud-weather-item"><span class="weather-icon">☀</span><span class="weather-val">{{ getWeatherConditionText(weatherData.weatherCondition) }}</span></div>
          <div class="hud-weather-item"><span class="weather-icon">🌧</span><span class="weather-val">{{ weatherData.precipitation }}mm</span></div>
        </div>
        <div id="weatherTrendChart" class="hud-weather-trend-chart"></div>
        </div>
      </div>
      <!-- 梯形装饰线 -->
      <div class="topbar-decorative-line">
        <svg viewBox="0 0 1920 30" preserveAspectRatio="none" xmlns="http://www.w3.org/2000/svg">
          <path d="M0,0 L1920,0 L1920,10 L1350,10 L1320,30 L600,30 L570,10 L0,10 Z" 
                fill="none" 
                stroke="rgba(0, 242, 255, 0.4)" 
                stroke-width="1"/>
        </svg>
      </div>
    </div>


    <!-- ==================== 右侧面板 ==================== -->
    <div class="hud-right-panel" v-show="!showLayerPanel && !weatherInfoVisible">
      <!-- 告警预警中心 -->
      <div class="hud-card-wrap flex-3" v-if="!selectedAircraft && !selectedAirspace">
        <div class="hud-card">
          <div class="hud-card-corner top-left"></div>
          <div class="hud-card-corner top-right"></div>
          <div class="hud-card-corner bottom-left"></div>
          <div class="hud-card-corner bottom-right"></div>
        <div class="hud-card-header">
          <div class="hud-card-icon alert"></div>
          <span class="hud-card-title">告警预警中心</span>
          <span class="hud-badge danger" v-if="activeWarningCount > 0">{{ activeWarningCount }}</span>
          <div class="hud-card-tabs" style="margin-left:auto">
            <span :class="['hud-tab', { active: rightPanelTab === 'warning' }]" @click="rightPanelTab = 'warning'">预警</span>
            <span :class="['hud-tab', { active: rightPanelTab === 'todo' }]" @click="rightPanelTab = 'todo'">待办</span>
          </div>
        </div>

        <!-- 告警统计块 -->
        <div class="hud-alert-stats">
          <div class="hud-alert-stat-block critical">
            <div class="alert-stat-num">{{ warningList.filter(w => w.level === 'critical').length }}</div>
            <div class="alert-stat-label">严重告警</div>
          </div>
          <div class="hud-alert-stat-block warning">
            <div class="alert-stat-num">{{ warningList.filter(w => w.level === 'high').length }}</div>
            <div class="alert-stat-label">警告</div>
          </div>
          <div class="hud-alert-stat-block info">
            <div class="alert-stat-num">{{ warningList.filter(w => w.level === 'medium' || w.level === 'low').length }}</div>
            <div class="alert-stat-label">提示</div>
          </div>
        </div>

        <!-- 风险预警列表 -->
        <div v-show="rightPanelTab === 'warning'" class="hud-warning-list">
          <el-select v-model="warningCategory" placeholder="预警类型" class="hud-select" size="small" popper-class="hud-select-popper">
            <el-option label="全部" value="all" />
            <el-option label="天气预警" value="WEATHER" />
            <el-option label="禁飞区预警" value="NO_FLY" />
            <el-option label="未知飞行器" value="UNREGISTERED" />
            <el-option label="违法起飞" value="UNAUTHORIZED" />
            <el-option label="距离过近" value="PROXIMITY" />
            <el-option label="高速预警" value="HIGH_SPEED" />
            <el-option label="高度异常" value="ALTITUDE_ABNORMAL" />
            <el-option label="地理围栏偏航" value="GEOFENCE_BREACH" />
          </el-select>
          <div class="hud-warning-scroll">
            <div v-for="warning in filteredWarningList" :key="warning.id"
                 class="hud-warning-item" :class="warning.level" @click="focusWarning(warning)">
              <div class="hud-warning-level" :class="warning.level">
                <el-icon v-if="warning.level === 'critical'"><WarningFilled /></el-icon>
                <el-icon v-else-if="warning.level === 'high'"><WarnTriangleFilled /></el-icon>
                <el-icon v-else><BellFilled /></el-icon>
              </div>
              <div class="hud-warning-content">
                <div class="hud-warning-title">{{ warning.title }}</div>
                <div class="hud-warning-desc">{{ warning.detail }}</div>
                <div class="hud-warning-time">{{ warning.time }}</div>
              </div>
            </div>
            <div v-if="filteredWarningList.length === 0" class="hud-empty">
              <el-icon><CircleCheckFilled /></el-icon><span>暂无预警</span>
            </div>
          </div>

          <!-- 违规飞行器 -->
          <div class="hud-violation-section">
            <div class="hud-violation-header">
              <span>违规飞行器</span>
              <span class="hud-violation-count">{{ processedViolationCount }}/{{ totalViolationCount }}</span>
            </div>
            <div class="hud-violation-scroll">
              <div v-for="aircraft in filteredAbnormalList" :key="aircraft.id"
                   class="hud-violation-item" :class="{ processed: aircraft.isProcessed === 1 }"
                   @click="focusAbnormalAircraft(aircraft)">
                <div class="hud-violation-dot" :class="{ 'black-fly': aircraft.isBlackFly === 1 }"></div>
                <div class="hud-violation-info">
                  <div class="hud-violation-name">
                    {{ aircraft.aircraftName || aircraft.aircraft_name }}
                    <span v-if="aircraft.isBlackFly === 1" class="black-fly-tag">黑飞</span>
                  </div>
                  <div class="hud-violation-reason">{{ getViolationTypeText(aircraft.anomalyType || aircraft.violationType) }}</div>
                </div>
                <div class="hud-violation-status" :class="{ done: aircraft.isProcessed === 1 }">
                  {{ aircraft.isProcessed === 1 ? '已处理' : '告警' }}
                </div>
              </div>
              <div v-if="filteredAbnormalList.length === 0" class="hud-empty mini">暂无违规</div>
            </div>
          </div>
        </div>

        <!-- 待办事项 -->
        <div v-show="rightPanelTab === 'todo'" class="hud-todo-list">
          <div class="hud-todo-section">
            <div class="hud-todo-header">
              <span>待审核任务</span><span class="hud-todo-count">{{ pendingTaskCount }}</span>
            </div>
            <div v-for="task in pendingTasks" :key="task.id" class="hud-todo-item" @click="goToTaskApproval(task)">
              <div class="hud-todo-dot task"></div>
              <div class="hud-todo-info">
                <div class="hud-todo-name">{{ task.taskName }}</div>
                <div class="hud-todo-meta">{{ getTaskTypeName(task.taskType) }} · {{ formatTime(task.createTime) }}</div>
              </div>
              <el-icon class="hud-todo-arrow"><ArrowRight /></el-icon>
            </div>
            <div v-if="pendingTasks.length === 0" class="hud-empty mini">暂无</div>
          </div>
          <div class="hud-todo-section">
            <div class="hud-todo-header">
              <span>待审核飞行器</span><span class="hud-todo-count">{{ pendingAircraftCount }}</span>
            </div>
            <div v-for="aircraft in pendingAircrafts" :key="aircraft.id" class="hud-todo-item" @click="goToAircraftApproval(aircraft)">
              <div class="hud-todo-dot aircraft"></div>
              <div class="hud-todo-info">
                <div class="hud-todo-name">{{ aircraft.aircraftName }}</div>
                <div class="hud-todo-meta">{{ aircraft.aircraftNo }}</div>
              </div>
              <el-icon class="hud-todo-arrow"><ArrowRight /></el-icon>
            </div>
            <div v-if="pendingAircrafts.length === 0" class="hud-empty mini">暂无</div>
          </div>
          <div class="hud-todo-section">
            <div class="hud-todo-header">
              <span>待审核起降地</span><span class="hud-todo-count">{{ pendingLandingPointCount }}</span>
            </div>
            <div v-for="point in pendingLandingPoints" :key="point.id" class="hud-todo-item" @click="goToLandingPointApproval(point)">
              <div class="hud-todo-dot landing"></div>
              <div class="hud-todo-info">
                <div class="hud-todo-name">{{ point.pointName }}</div>
                <div class="hud-todo-meta">{{ point.address || point.province }}</div>
              </div>
              <el-icon class="hud-todo-arrow"><ArrowRight /></el-icon>
            </div>
            <div v-if="pendingLandingPoints.length === 0" class="hud-empty mini">暂无</div>
          </div>
        </div>
      </div>
      </div>

      <!-- 选中空域详情 -->
      <div class="hud-card-wrap" v-if="selectedAirspace">
        <div class="hud-card">
          <div class="hud-card-corner top-left"></div>
          <div class="hud-card-corner top-right"></div>
          <div class="hud-card-corner bottom-left"></div>
          <div class="hud-card-corner bottom-right"></div>
        <div class="hud-card-header">
          <div class="hud-card-icon air"></div>
          <span class="hud-card-title">{{ selectedAirspace.airspace_name || selectedAirspace.airspaceName || '空域详情' }}</span>
          <button class="hud-close-btn" @click="closeAirspaceDetail"><el-icon><Close /></el-icon></button>
        </div>
        <div class="hud-detail-type">
          <span class="hud-type-tag" :class="getAirspaceTypeClass(selectedAirspace.airspace_type || selectedAirspace.airspaceType)">
            {{ getAirspaceTypeText(selectedAirspace.airspace_type || selectedAirspace.airspaceType) }}
          </span>
        </div>
        <div class="hud-detail-grid">
          <div class="hud-detail-item"><span class="label">空域ID</span><span class="value">{{ selectedAirspace.id }}</span></div>
          <div class="hud-detail-item"><span class="label">形状</span><span class="value">{{ getAirspaceShapeText(selectedAirspace.shape_type || selectedAirspace.shapeType) }}</span></div>
          <div class="hud-detail-item"><span class="label">最低高度</span><span class="value">{{ selectedAirspace.min_altitude || selectedAirspace.minAltitude || 0 }} m</span></div>
          <div class="hud-detail-item"><span class="label">最高高度</span><span class="value">{{ selectedAirspace.max_altitude || selectedAirspace.maxAltitude || 0 }} m</span></div>
          <div class="hud-detail-item"><span class="label">状态</span><span class="value" :class="{ 'cyan': selectedAirspace.status === 1 }">{{ selectedAirspace.status === 1 ? '启用' : '禁用' }}</span></div>
        </div>
        </div>
      </div>

      <!-- 选中飞行器详情 -->
      <div class="hud-card-wrap" v-if="selectedAircraft">
        <div class="hud-card">
          <div class="hud-card-corner top-left"></div>
          <div class="hud-card-corner top-right"></div>
          <div class="hud-card-corner bottom-left"></div>
          <div class="hud-card-corner bottom-right"></div>
        <div class="hud-card-header">
          <div class="hud-card-icon"></div>
          <span class="hud-card-title">{{ selectedAircraft.aircraft_no || selectedAircraft.aircraftNo }}</span>
          <button class="hud-close-btn" @click="closeAircraftDetail"><el-icon><Close /></el-icon></button>
        </div>
        <div v-if="selectedAircraft.isAbnormal || abnormalViolationInfo" class="hud-alert-box">
          <div class="hud-alert-header"><el-icon><WarningFilled /></el-icon> 违规飞行器 <span v-if="selectedAircraft.isBlackFly === 1" class="black-fly-tag">黑飞</span></div>
          <div class="hud-alert-row"><span>类型：</span><b>{{ getViolationTypeText(abnormalViolationInfo?.violationType || selectedAircraft.anomalyType) }}</b></div>
          <div class="hud-alert-row"><span>描述：</span>{{ abnormalViolationInfo?.description || selectedAircraft.anomalyDescription || '检测到异常飞行行为' }}</div>
          <div class="hud-alert-row" v-if="abnormalViolationInfo?.latestPenalty">
            <span>处罚：</span>
            <b>{{ abnormalViolationInfo?.latestPenalty?.penaltyTitle || getPenaltyTypeText(abnormalViolationInfo?.latestPenalty?.penaltyType) }}</b>
          </div>
          <div class="hud-alert-actions-grid">
            <button class="hud-action-btn green" :class="{ done: selectedAircraft.isProcessed === 1 }" @click="markAsProcessed(selectedAircraft)">
              <el-icon><Select /></el-icon>{{ selectedAircraft.isProcessed === 1 ? '已处理' : '标记已处理' }}
            </button>
            <button class="hud-action-btn yellow" :class="{ active: selectedAircraft.isBlackFly === 1 }" @click="toggleBlackFly(selectedAircraft)">
              <el-icon><WarnTriangleFilled /></el-icon>{{ selectedAircraft.isBlackFly === 1 ? '取消黑飞' : '标记黑飞' }}
            </button>
          </div>

        </div>
        <div class="hud-detail-grid">
          <div class="hud-detail-item"><span class="label">名称</span><span class="value">{{ selectedAircraft.aircraft_name || selectedAircraft.aircraftName }}</span></div>
          <div class="hud-detail-item"><span class="label">状态</span><span class="value" :class="selectedAircraft.isAbnormal ? 'red' : 'cyan'">{{ selectedAircraft.isAbnormal ? '异常' : getFlightStatusText(selectedAircraft.flight_status) }}</span></div>
          <div class="hud-detail-item"><span class="label">经度</span><span class="value mono">{{ ((selectedAircraft.location_lng || selectedAircraft.locationLng) || 0).toFixed(6) }}</span></div>
          <div class="hud-detail-item"><span class="label">纬度</span><span class="value mono">{{ ((selectedAircraft.location_lat || selectedAircraft.locationLat) || 0).toFixed(6) }}</span></div>
          <div class="hud-detail-item"><span class="label">高度</span><span class="value">{{ selectedAircraft.location_altitude || selectedAircraft.locationAltitude || 0 }} m</span></div>
          <div class="hud-detail-item" v-if="!selectedAircraft.isAbnormal"><span class="label">速度</span><span class="value">{{ ((selectedAircraft.current_speed || selectedAircraft.currentSpeed) || 0).toFixed(1) }} m/s</span></div>
          <div class="hud-detail-item"><span class="label">信号</span><span class="value">{{ selectedAircraft.signal_strength || '良好' }}</span></div>
        </div>
        <div class="hud-detail-actions">
          <button class="hud-action-btn cyan" @click="toggleTrack" :class="{ active: isTracking }"><el-icon><Link /></el-icon>{{ isTracking ? '隐藏轨迹' : '显示轨迹' }}</button>
          <button class="hud-action-btn red" @click="openPenaltyDialog(selectedAircraft)">
            <el-icon><WarningFilled /></el-icon>处罚
          </button>
          <button class="hud-action-btn yellow" @click="openNotifyDialog"><el-icon><BellFilled /></el-icon>通知</button>
        </div>

        <!-- 违规轨迹回放控制 -->
        <div v-if="selectedAircraft.isAbnormal && selectedAircraft.trajectory && selectedAircraft.trajectory.length > 1" class="hud-playback-panel">
          <div class="playback-header">
            <span class="playback-title">轨迹回放</span>
            <div class="playback-controls">
              <button class="playback-btn" @click="stopPlayback" title="停止"><el-icon><RefreshLeft /></el-icon></button>
              <button class="playback-btn play-pause" @click="togglePlayback" :title="isPlaying ? '暂停' : '播放'">
                <el-icon v-if="isPlaying"><VideoPause /></el-icon>
                <el-icon v-else><VideoPlay /></el-icon>
              </button>
            </div>
          </div>
          <div class="playback-speed">
            <span class="speed-label">速度:</span>
            <button :class="['speed-btn', { active: playbackSpeed === 0.5 }]" @click="changePlaybackSpeed(0.5)">0.5x</button>
            <button :class="['speed-btn', { active: playbackSpeed === 1 }]" @click="changePlaybackSpeed(1)">1x</button>
            <button :class="['speed-btn', { active: playbackSpeed === 2 }]" @click="changePlaybackSpeed(2)">2x</button>
            <button :class="['speed-btn', { active: playbackSpeed === 4 }]" @click="changePlaybackSpeed(4)">4x</button>
          </div>
          <div class="playback-progress">
            <div class="progress-bar" @click="handleProgressBarClick">
              <div class="progress-fill" :style="{ width: progressPercentage + '%' }"></div>
              <!-- 违规位置标记 -->
              <div v-if="violationPointIndex >= 0" class="violation-marker" :style="{ left: violationMarkerPosition + '%' }" title="违规位置"></div>
            </div>
            <div class="progress-info">
              <span class="progress-time">{{ currentIndex + 1 }} / {{ playbackTrajectory.length }}</span>
              <span v-if="violationPointIndex >= 0" class="violation-tag">违规点</span>
            </div>
          </div>
        </div>
        </div>
      </div>

      <!-- 飞行器状态监控 -->
      <div class="hud-card-wrap flex-2" v-if="!selectedAircraft && !selectedAirspace">
        <div class="hud-card mini">
          <div class="hud-card-corner top-left"></div>
          <div class="hud-card-corner top-right"></div>
          <div class="hud-card-corner bottom-left"></div>
          <div class="hud-card-corner bottom-right"></div>
        <div class="hud-card-header">
          <div class="hud-card-icon plane"></div>
          <span class="hud-card-title">飞行器状态监控</span>
        </div>
        <!-- 中间部分：饼图 + 状态列表 -->
        <div class="hud-status-top">
          <div class="hud-status-pie">
            <div id="aircraftStatusPie" style="width:100%;height:100%"></div>
            <div class="hud-pie-center">
              <span class="pie-center-num">{{ flyingAircraftCount }}</span>
              <span class="pie-center-label">飞行中</span>
            </div>
          </div>
          <div class="hud-status-types">
            <div class="hud-type-item" v-for="item in aircraftTypeStats" :key="item.name">
              <span class="hud-type-dot" :style="{ background: item.color }"></span>
              <span class="hud-type-name">{{ item.name }}</span>
              <span class="hud-type-count">{{ item.count }}</span>
              <span class="hud-type-pct">({{ item.pct }}%)</span>
            </div>
          </div>
        </div>
        <!-- 下半部分：飞行器列表 -->
        <div class="hud-status-bottom">
          <div class="hud-list-title" style="font-size: 13px; color: rgba(230,247,255,0.8); margin-bottom: 6px; padding-left: 4px; border-left: 3px solid #00cfff;">飞行器列表</div>
          <div class="hud-device-list">
            <div v-for="ac in flyingAircraftList.slice(0, 5)" :key="ac.id" class="hud-device-row" @click="focusAircraft(ac)">
              <div class="hud-device-row-dot" :class="{ abnormal: ac.isAbnormal }"></div>
              <div class="hud-device-row-info">
                <span class="hud-device-row-name">{{ ac.aircraft_name || ac.aircraftName || '--' }}</span>
                <span class="hud-device-row-no">{{ ac.aircraft_no || ac.aircraftNo }}</span>
              </div>
              <span class="hud-device-row-alt">{{ ac.location_altitude || ac.locationAltitude || 0 }}m</span>
              <span class="hud-device-row-status" :class="{ red: ac.isAbnormal, cyan: !ac.isAbnormal }">{{ ac.isAbnormal ? '异常' : getFlightStatusText(ac.flight_status) }}</span>
            </div>
            <div v-if="flyingAircraftList.length === 0" class="hud-empty-tip">暂无飞行中飞行器</div>
          </div>
        </div>
        </div>
      </div>
      <!-- 梯形装饰线 -->
      <div class="topbar-decorative-line">
        <svg viewBox="0 0 1920 30" preserveAspectRatio="none" xmlns="http://www.w3.org/2000/svg">
          <path d="M0,0 L1920,0 L1920,10 L1350,10 L1320,30 L600,30 L570,10 L0,10 Z" 
                fill="none" 
                stroke="rgba(0, 242, 255, 0.4)" 
                stroke-width="1"/>
        </svg>
      </div>
    </div>

    <!-- ==================== 图层控制 ==================== -->
    <div v-if="showLayerPanel && !weatherInfoVisible" class="hud-layer-panel">
      <div class="hud-layer-title">图层控制</div>
      <div class="hud-layer-item" v-for="layer in layerList" :key="layer.id">
        <el-checkbox v-model="layer.visible" @change="toggleLayer(layer)">
          <span class="hud-layer-dot" :style="{ background: layer.color }"></span>
          {{ layer.name }}
        </el-checkbox>
        <span class="hud-layer-count">{{ layer.count }}</span>
      </div>
      <!-- 梯形装饰线 -->
      <div class="topbar-decorative-line">
        <svg viewBox="0 0 1920 30" preserveAspectRatio="none" xmlns="http://www.w3.org/2000/svg">
          <path d="M0,0 L1920,0 L1920,10 L1350,10 L1320,30 L600,30 L570,10 L0,10 Z" 
                fill="none" 
                stroke="rgba(0, 242, 255, 0.4)" 
                stroke-width="1"/>
        </svg>
      </div>
    </div>

    <!-- ==================== 工具按钮栏 ==================== -->
    <div class="hud-tool-bar">
      <div class="hud-tool-cell" @click="resetView" title="全景">
        <span class="tool-icon"><el-icon><FullScreen /></el-icon></span>
        <span class="tool-label">全景</span>
      </div>
      <div class="hud-tool-divider"></div>
      <div class="hud-tool-cell" @click="zoomIn" title="放大">
        <span class="tool-icon"><el-icon><ZoomIn /></el-icon></span>
        <span class="tool-label">放大</span>
      </div>
      <div class="hud-tool-divider"></div>
      <div class="hud-tool-cell" @click="zoomOut" title="缩小">
        <span class="tool-icon"><el-icon><ZoomOut /></el-icon></span>
        <span class="tool-label">缩小</span>
      </div>
      <div class="hud-tool-divider"></div>
      <div class="hud-tool-cell" :class="{ active: isMeasuring }" @click="toggleMeasure" title="测距">
        <span class="tool-icon"><el-icon><Aim /></el-icon></span>
        <span class="tool-label">测距</span>
      </div>
      <div class="hud-tool-divider"></div>
      <div class="hud-tool-cell" :class="{ active: showLayerPanel }" @click="showLayerPanel = !showLayerPanel; weatherInfoVisible = false" title="图层">
        <span class="tool-icon"><el-icon><Grid /></el-icon></span>
        <span class="tool-label">图层</span>
      </div>
      <div class="hud-tool-divider"></div>
      <div class="hud-tool-cell" :class="{ active: altitudeInfoVisible }" @click="showAltitudeInfo" title="高度">
        <span class="tool-icon"><el-icon><Top /></el-icon></span>
        <span class="tool-label">高度</span>
      </div>
      <div class="hud-tool-divider"></div>
      <div class="hud-tool-cell" :class="{ active: weatherInfoVisible }" @click="showWeatherInfo" title="天气">
        <span class="tool-icon"><el-icon><Cloudy /></el-icon></span>
        <span class="tool-label">天气</span>
      </div>
      <!-- 梯形装饰线 -->
      <div class="topbar-decorative-line">
        <svg viewBox="0 0 1920 30" preserveAspectRatio="none" xmlns="http://www.w3.org/2000/svg">
          <path d="M0,0 L1920,0 L1920,10 L1350,10 L1320,30 L600,30 L570,10 L0,10 Z" 
                fill="none" 
                stroke="rgba(0, 242, 255, 0.4)" 
                stroke-width="1"/>
        </svg>
      </div>
    </div>
    <!-- 天气浮层 -->
    <div v-if="weatherInfoVisible" class="hud-weather-popup">
      <div class="weather-popup-title">气象信息 · {{ weatherStation }}</div>
      <div class="weather-popup-grid">
        <div class="weather-popup-item"><span class="wp-label">天气</span><span class="wp-val">{{ getWeatherConditionText(weatherData.weatherCondition) }}</span></div>
        <div class="weather-popup-item"><span class="wp-label">温度</span><span class="wp-val">{{ weatherData.temperature }}°C</span></div>
        <div class="weather-popup-item"><span class="wp-label">湿度</span><span class="wp-val">{{ weatherData.humidity }}%</span></div>
        <div class="weather-popup-item"><span class="wp-label">风速</span><span class="wp-val">{{ weatherData.windSpeed }}m/s {{ getWindLevelText(weatherData.windSpeed) }}</span></div>
        <div class="weather-popup-item"><span class="wp-label">风向</span><span class="wp-val">{{ getWindDirectionText(weatherData.windDirection) }}</span></div>
        <div class="weather-popup-item"><span class="wp-label">降水</span><span class="wp-val">{{ weatherData.precipitation }}mm</span></div>
        <div class="weather-popup-item"><span class="wp-label">可见度</span><span class="wp-val">{{ weatherData.visibility }}km</span></div>
        <div class="weather-popup-item"><span class="wp-label">气压</span><span class="wp-val">{{ weatherData.pressure }}hPa</span></div>
        <div class="weather-popup-item"><span class="wp-label">AQI</span><span class="wp-val">{{ weatherData.aqi }}</span></div>
      </div>
      <!-- 梯形装饰线 -->
      <div class="topbar-decorative-line">
        <svg viewBox="0 0 1920 30" preserveAspectRatio="none" xmlns="http://www.w3.org/2000/svg">
          <path d="M0,0 L1920,0 L1920,10 L1350,10 L1320,30 L600,30 L570,10 L0,10 Z" 
                fill="none" 
                stroke="rgba(0, 242, 255, 0.4)" 
                stroke-width="1"/>
        </svg>
      </div>
    </div>

    <!-- ==================== 底部功能栏 (科技主题优化) ==================== -->
    <div class="hud-bottom-bar">
      <!-- 科技感背景和装饰 -->
      <div class="bottombar-bg">
        <svg viewBox="0 0 1200 100" preserveAspectRatio="none" class="bottombar-svg">
          <defs>
            <linearGradient id="bottomBgGrad" x1="0%" y1="100%" x2="0%" y2="0%">
              <stop offset="0%" stop-color="rgba(0, 15, 36, 0.95)" />
              <stop offset="100%" stop-color="rgba(0, 15, 36, 0.95)" />
            </linearGradient>
            <filter id="glow" x="-20%" y="-20%" width="140%" height="140%">
              <feGaussianBlur stdDeviation="4" result="blur" />
              <feMerge>
                <feMergeNode in="blur" />
                <feMergeNode in="SourceGraphic" />
              </feMerge>
            </filter>
          </defs>
          <!-- 底板多边形 -->
          <polygon points="0,100 50,20 250,20 280,0 920,0 950,20 1150,20 1200,100" fill="url(#bottomBgGrad)" stroke="rgba(0, 207, 255, 0.4)" stroke-width="1.5" />
          <!-- 内层装饰线 -->
          <polygon points="15,100 60,30 245,30 275,10 925,10 955,30 1140,30 1185,100" fill="none" stroke="rgba(0, 207, 255, 0.15)" stroke-width="1" />
          <!-- 顶部高亮边 -->
          <polyline points="280,0 920,0" stroke="#00CFFF" stroke-width="3" filter="url(#glow)" />
          <polyline points="50,20 250,20" stroke="#00CFFF" stroke-width="1.5" opacity="0.7" />
          <polyline points="950,20 1150,20" stroke="#00CFFF" stroke-width="1.5" opacity="0.7" />
          <!-- 两侧光标点 -->
          <circle cx="280" cy="0" r="3" fill="#fff" filter="url(#glow)" />
          <circle cx="920" cy="0" r="3" fill="#fff" filter="url(#glow)" />
        </svg>
      </div>

      <div class="hud-bottom-inner">
        <div class="hud-tech-btn" @click="resetView">
          <div class="btn-corner top-left"></div><div class="btn-corner bottom-right"></div>
          <span class="tech-icon"><el-icon><Position /></el-icon></span>
          <span class="tech-label">三维地图</span>
        </div>
        <div class="hud-tech-btn" :class="{ 'active': showTrailMode }" @click="toggleTrailVisibility">
          <div class="btn-corner top-left"></div><div class="btn-corner bottom-right"></div>
          <span class="tech-icon"><el-icon><Delete /></el-icon></span>
          <span class="tech-label">{{ showTrailMode ? '关闭路径' : '显示路径' }}</span>
        </div>
        <div class="hud-tech-btn" @click="goToBackend('/admin/airspace')">
          <div class="btn-corner top-left"></div><div class="btn-corner bottom-right"></div>
          <span class="tech-icon"><el-icon><Compass /></el-icon></span>
          <span class="tech-label">空域规划</span>
        </div>
        <div class="hud-tech-btn" @click="goToBackend('/admin/landing-points')">
          <div class="btn-corner top-left"></div><div class="btn-corner bottom-right"></div>
          <span class="tech-icon"><el-icon><Ship /></el-icon></span>
          <span class="tech-label">起降管理</span>
        </div>
        <div class="hud-tech-btn" @click="goToBackend('/admin/risks')">
          <div class="btn-corner top-left"></div><div class="btn-corner bottom-right"></div>
          <span class="tech-icon"><el-icon><WarningFilled /></el-icon></span>
          <span class="tech-label">应急管理</span>
        </div>
        <div class="hud-tech-btn" @click="goToBackend('/admin/punishments')">
          <div class="btn-corner top-left"></div><div class="btn-corner bottom-right"></div>
          <span class="tech-icon"><el-icon><Warning /></el-icon></span>
          <span class="tech-label">处罚管理</span>
        </div>
        <div class="hud-tech-btn" @click="goToBackend('/admin/statistics')">
          <div class="btn-corner top-left"></div><div class="btn-corner bottom-right"></div>
          <span class="tech-icon"><el-icon><TrendCharts /></el-icon></span>
          <span class="tech-label">数据分析</span>
        </div>
        <div class="hud-tech-btn" @click="goToBackend('/admin/statistics')">
          <div class="btn-corner top-left"></div><div class="btn-corner bottom-right"></div>
          <span class="tech-icon"><el-icon><DataLine /></el-icon></span>
          <span class="tech-label">报表中心</span>
        </div>
      </div>
    </div>

    <!-- ==================== 中间区域悬浮信息元素 ==================== -->
    <div class="hud-mid-overlay">
      <!-- 高度分层虚线 -->
      <div class="hud-altitude-layers">
        <div class="hud-altitude-line" style="bottom: 20%">
          <span class="altitude-dash"></span>
          <span class="altitude-label">0-120m</span>
        </div>
        <div class="hud-altitude-line" style="bottom: 45%">
          <span class="altitude-dash"></span>
          <span class="altitude-label">120-300m</span>
        </div>
        <div class="hud-altitude-line" style="bottom: 70%">
          <span class="altitude-dash"></span>
          <span class="altitude-label">300-600m</span>
        </div>
      </div>

    </div>

    <!-- ==================== 比例尺（左下角） ==================== -->
    <div class="hud-scale-bar" v-show="false">
      <div class="scale-bar-line"></div>
      <div class="scale-bar-label">{{ scaleBarText }}</div>
    </div>

    <!-- 发送通知弹窗 -->
    <el-dialog 
      v-model="showNotifyDialog" 
      title="发送通知" 
      width="450px" 
      :close-on-click-modal="false"
      modal-class="notify-dialog-wrapper hud-theme"
      class="hud-dialog"
    >
      <!-- HUD 装饰角标 -->
      <div class="hud-corner top-left"></div>
      <div class="hud-corner top-right"></div>
      <div class="hud-corner bottom-left"></div>
      <div class="hud-corner bottom-right"></div>
      
      <div class="notify-form hud-form">
        <div class="hud-info-grid">
          <div class="hud-info-item">
            <span class="label">目标飞行器</span>
            <span class="value">{{ selectedAircraft?.aircraft_name || selectedAircraft?.aircraftName || '未知' }}</span>
          </div>
          <div class="hud-info-item">
            <span class="label">飞行器编号</span>
            <span class="value code">{{ selectedAircraft?.aircraft_no || selectedAircraft?.aircraftNo || '未知' }}</span>
          </div>
        </div>
        
        <!-- 注册信息 -->
        <div class="notify-register-info hud-panel">
          <div class="register-title">
            <el-icon><User /></el-icon> 接收人信息
          </div>
          <!-- 未注册飞行器提示 -->
          <div v-if="!hasRegisterInfo" class="unregistered-warning">
            <el-icon><WarningFilled /></el-icon>
            <span>当前飞行器无注册信息，请标记黑飞处理！</span>
          </div>
          <div v-else class="hud-info-row">
            <div class="register-item">
              <span class="label">飞手姓名：</span>
              <span class="value">{{ selectedAircraft?.pilot_name || selectedAircraft?.pilotName || '未知' }}</span>
            </div>
            <div class="register-item">
              <span class="label">联系电话：</span>
              <span class="value">{{ selectedAircraft?.pilot_phone || selectedAircraft?.pilotPhone || '未知' }}</span>
            </div>
          </div>
        </div>

        <el-form :model="notifyForm" label-position="top" class="hud-el-form">
          <el-form-item label="通知标题">
            <el-select
              v-model="notifyForm.title"
              placeholder="请选择通知标题"
              style="width: 100%"
              @change="onTitleChange"
              teleported
              popper-class="hud-select-popper"
              :disabled="!hasRegisterInfo"
            >
              <el-option label="航线偏离提醒" value="航线偏离提醒" />
              <el-option label="闯入禁飞区" value="闯入禁飞区" />
              <el-option label="高度违规提醒" value="高度违规提醒" />
              <el-option label="超速飞行提醒" value="超速飞行提醒" />
              <el-option label="返航指令" value="返航指令" />
              <el-option label="降落指令" value="降落指令" />
              <el-option label="暂停任务" value="暂停任务" />
              <el-option label="恢复任务" value="恢复任务" />
              <el-option label="设备异常提醒" value="设备异常提醒" />
              <el-option label="自定义通知" value="custom" />
            </el-select>
            <el-input
              v-if="notifyForm.title === 'custom'"
              v-model="notifyForm.customTitle"
              placeholder="请输入自定义标题"
              style="margin-top: 8px"
              class="hud-input"
              :disabled="!hasRegisterInfo"
            />
          </el-form-item>
          <el-form-item label="通知内容">
            <el-input
              v-model="notifyForm.content"
              type="textarea"
              :rows="4"
              placeholder="请输入通知内容"
              class="hud-textarea"
              :disabled="!hasRegisterInfo"
            />
          </el-form-item>
          <el-form-item label="紧急程度">
            <el-select 
              v-model="notifyForm.priority" 
              style="width: 100%" 
              teleported
              popper-class="hud-select-popper"
            >
              <el-option label="普通" value="normal" />
              <el-option label="重要" value="important" />
              <el-option label="紧急" value="urgent" />
            </el-select>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <div class="hud-footer">
          <button class="hud-btn cancel" @click="showNotifyDialog = false">取消</button>
          <button
            class="hud-btn confirm"
            @click="handleSendNotifyClick"
            :disabled="!hasRegisterInfo"
          >
            <el-icon><Position /></el-icon> 发送指令
          </button>
        </div>
      </template>
    </el-dialog>

    <!-- 下发处罚弹窗 -->
    <el-dialog
      v-model="showPenaltyDialog"
      title="下发违规处罚"
      width="450px"
      :close-on-click-modal="false"
      modal-class="notify-dialog-wrapper hud-theme"
    >
      <!-- HUD 装饰角标 -->
      <div class="hud-corner top-left"></div>
      <div class="hud-corner top-right"></div>
      <div class="hud-corner bottom-left"></div>
      <div class="hud-corner bottom-right"></div>

      <div class="hud-form-container">
        <div class="hud-info-grid">
          <div class="hud-info-item">
            <span class="label">目标飞行器</span>
            <span class="value">{{ selectedAircraft?.aircraft_name || selectedAircraft?.aircraftName || '未知' }}</span>
          </div>
          <div class="hud-info-item">
            <span class="label">飞行器编号</span>
            <span class="value code">{{ selectedAircraft?.aircraft_no || selectedAircraft?.aircraftNo || '未知' }}</span>
          </div>
        </div>

        <!-- 注册信息 -->
        <div class="notify-register-info hud-panel">
          <div class="register-title">
            <el-icon><User /></el-icon> 接收人信息
          </div>
          <!-- 未注册飞行器提示 -->
          <div v-if="!hasRegisterInfo" class="unregistered-warning">
            <el-icon><WarningFilled /></el-icon>
            <span>当前飞行器无注册信息，请标记黑飞处理！</span>
          </div>
          <div v-else class="hud-info-row">
            <div class="register-item">
              <span class="label">飞手姓名：</span>
              <span class="value">{{ selectedAircraft?.pilot_name || selectedAircraft?.pilotName || '未知' }}</span>
            </div>
            <div class="register-item">
              <span class="label">联系电话：</span>
              <span class="value">{{ selectedAircraft?.pilot_phone || selectedAircraft?.pilotPhone || '未知' }}</span>
            </div>
          </div>
        </div>

        <el-form :model="penaltyForm" label-position="top" class="hud-el-form">
          <el-form-item label="处罚类型">
            <el-select
              v-model="penaltyForm.type"
              placeholder="请选择处罚类型"
              style="width: 100%"
              @change="onPenaltyTypeChange"
              teleported
              popper-class="hud-select-popper"
              :disabled="!hasRegisterInfo"
            >
              <el-option v-for="item in penaltyOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="处罚内容">
            <el-input
              type="textarea"
              v-model="penaltyForm.content"
              :rows="4"
              placeholder="请输入处罚详细内容"
              class="hud-textarea"
              :disabled="!hasRegisterInfo"
            />
          </el-form-item>
          <el-form-item label="紧急程度">
            <el-select
              v-model="penaltyForm.priority"
              placeholder="请选择紧急程度"
              style="width: 100%"
              teleported
              popper-class="hud-select-popper"
              :disabled="!hasRegisterInfo"
            >
              <el-option label="普通" value="normal" />
              <el-option label="重要" value="important" />
              <el-option label="紧急" value="urgent" />
            </el-select>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <div class="hud-footer">
          <button class="hud-btn cancel" @click="showPenaltyDialog = false">取消</button>
          <button class="hud-btn confirm" @click="submitPenalty" :disabled="!hasRegisterInfo">
            <el-icon><WarningFilled /></el-icon> 确认下发
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'AdminMonitor'
}
</script>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Loading, Close, Setting, SwitchButton, Grid,
  DataLine, Position, Timer, Finished, Top,
  WarningFilled, TrendCharts, PieChart, BellFilled,
  Location, Aim, CircleCheckFilled, Link, ArrowDown, ArrowUp, ArrowRight, Cloudy, Sunny,
  Select, WarnTriangleFilled, User, Search,
  FullScreen, ZoomIn, ZoomOut, Promotion, Compass, Ship,
  VideoPlay, VideoPause, RefreshLeft, Delete, Document
} from '@element-plus/icons-vue'
import * as THREE from 'three'
import { ThreeLayer } from '@amap/three-layer'
import AMapLoader from '@amap/amap-jsapi-loader'
import RBush from 'rbush'
import bbox from '@turf/bbox'
import { useUserStore } from '@/stores/auth'
import * as echarts from 'echarts'

// 将 THREE 挂载到 window
if (typeof window !== 'undefined') {
  window.THREE = THREE
}

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

// ==================== 状态变量 ====================
const loading = ref(true)
const loadingText = ref('正在加载3D地图...')
const amapAuditNumber = ref('加载中...')
const currentTimeHM = ref('')   // 时:分:秒
const currentDateStr = ref('')  // 年-月-日 星期X

// 统计数据
const monitorPeriod = ref('day')  // 基础运行数据时间筛选
const totalAircraftCount = ref(0)
const expectedAircraftCount = ref(0)
const actualAircraftCount = ref(0)
const completedTaskCount = ref(0)
const abnormalAircraftCount = ref(0)
const flyingAircraftCount = ref(0)  // 飞行中的航天器数量
const processedViolationCount = ref(0)  // 今天已处理的违规数量
const totalViolationCount = ref(0)      // 今天总的违规数量
const abnormalAircraftList = ref([])
const processedViolationList = ref([])  // 已处理的违规飞行器列表
const showAbnormalList = ref(true)  // 默认展开

// 建筑缓存系统
const buildingCache = ref(new Map())  // 建筑缓存: key为建筑ID, value为建筑数据
const cachedBounds = ref(null)  // 当前缓存的边界范围
const CACHE_RADIUS_M = 5000  // 缓存半径: 5km
const PRELOAD_MARGIN_M = 1000  // 预加载边距: 1km
let isPreloadingBuildings = false  // 是否正在预加载建筑
const showAllAbnormalOnMap = ref(false)
const abnormalFilterType = ref('all')  // 告警类型筛选

// 空域数据缓存
let allAirspacesData = []  // 缓存所有空域数据
let airspaceRenderTimer = null  // 空域渲染防抖定时器

// 飞行器状态监控
let aircraftStatusPieChart = null
const aircraftTypeStats = ref([])
const aircraftStatusStats = ref({})  // 飞行器状态统计数据
const selectedMonitorAircraft = ref(null)
const flyingAircraftList = ref([])

// 飞行器类型颜色配置
const aircraftTypeConfig = {
  '多旋翼': { color: '#00CFFF' },
  '固定翼': { color: '#00FF88' },
  '直升机': { color: '#FFD700' },
  '穿越机': { color: '#FF6B6B' },
  '其他': { color: '#8c8c8c' }
}

// 飞行器状态颜色配置
const aircraftStatusConfig = {
  '在册飞行器': { color: '#00CFFF' },
  '今日飞行中': { color: '#00FF88' },
  '今日已完成': { color: '#FFD700' },
  '待执行计划': { color: '#FF6B6B' },
  '正常待命': { color: '#00C7BE' },
  '维护中': { color: '#FF8800' },
  '故障': { color: '#FF0000' }
}

// 更新飞行器状态饼图（显示所有种类，即使值为0也显示）
const updateAircraftStatusPie = () => {
  if (!aircraftStatusPieChart) return
  
  // 计算飞行中各种类的统计
  const typeMap = {}
  flyingAircraftList.value.forEach(a => {
    const type = a.aircraftType || a.aircraft_type || '其他'
    typeMap[type] = (typeMap[type] || 0) + 1
  })
  
  const total = flyingAircraftList.value.length
  const pieDenominator = Math.max(total, 1)

  // 保证所有预定义类型都显示
  const data = Object.keys(aircraftTypeConfig).map(t => ({
    name: t,
    value: typeMap[t] || 0,
    itemStyle: { color: aircraftTypeConfig[t].color }
  }))
  
  // 对于不在预定义列表中的其他类型
  Object.keys(typeMap).filter(t => !aircraftTypeConfig[t]).forEach(t => {
    data.push({
      name: t,
      value: typeMap[t],
      itemStyle: { color: '#8c8c8c' }
    })
  })

  // 检查是否有数据，无数据时默认显示占位灰色环
  const hasData = total > 0
  const chartData = hasData ? data : [{ name: '暂无飞行器', value: 1, itemStyle: { color: 'rgba(140,140,140,0.2)' } }]

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: hasData ? '{b}: {c} ({d}%)' : '{b}'
    },
    series: [
      {
        type: 'pie',
        radius: ['45%', '70%'],
        avoidLabelOverlap: true,
        itemStyle: {
          borderRadius: 4,
          borderColor: '#0b1e33',
          borderWidth: 2
        },
        label: {
          show: false
        },
        emphasis: {
          label: {
            show: hasData,
            fontSize: 12,
            fontWeight: 'bold',
            color: '#fff'
          }
        },
        labelLine: {
          show: false
        },
        data: chartData
      }
    ]
  }
  
  aircraftStatusPieChart.setOption(option)
  
  // 更新飞行器状态统计列表（基于饼图分母计算百分比）
  aircraftTypeStats.value = data.map(item => ({
    name: item.name,
    count: item.value,
    pct: Math.round(item.value / pieDenominator * 100),
    color: item.itemStyle.color
  }))
}

// 计算飞行器种类统计
const computeAircraftTypeStats = async () => {
  // 这个函数现在被updateAircraftStatusPie替代，保留兼容性
  updateAircraftStatusPie()
}

// 初始化飞行器状态饼图
const initAircraftStatusPie = () => {
  nextTick(() => {
    const dom = document.getElementById('aircraftStatusPie')
    if (!dom) return
    aircraftStatusPieChart = echarts.init(dom)
    updateAircraftStatusPie()
  })
}





let taskTypePieChart = null
// 折线图实例
let taskTrendChart = null
let weatherTrendChart = null

// 空域统计数据
const airspaceStats = ref([])
// 飞行任务状态统计
const taskPeriod = ref('day')
const taskStats = ref({ totalTasks: 0, completedTasks: 0, executingTasks: 0, pendingTasks: 0, cancelledTasks: 0 })
const taskTrendDates = ref([])
const taskTrendCounts = ref([])

// 气象环境监测
const weatherData = ref({
  temperature: '--', humidity: '--', windSpeed: '--', windDirection: null,
  precipitation: '--', visibility: '--', pressure: '--',
  weatherCondition: '', aqi: '--'
})
const weatherTrendData = ref([])
const weatherStation = ref('深圳气象站')

// 天气状况中文映射（兼容英文代码和中文值）
const getWeatherConditionText = (condition) => {
  if (!condition) return '晴'
  const map = {
    'SUNNY': '晴', 'CLOUDY': '多云', 'OVERCAST': '阴',
    'LIGHT_RAIN': '小雨', 'RAIN': '中雨', 'HEAVY_RAIN': '大雨',
    'THUNDERSTORM': '雷暴', 'SNOW': '雪', 'FOG': '雾'
  }
  if (map[condition]) return map[condition]
  // 如果已经是中文，直接返回
  return condition
}

// 风向中文映射（度数→方位）
const getWindDirectionText = (degrees) => {
  if (degrees == null || isNaN(degrees)) return ''
  const d = Number(degrees)
  const directions = ['北风', '东北风', '东风', '东南风', '南风', '西南风', '西风', '西北风']
  const index = Math.round(d / 45) % 8
  return directions[index]
}

// 风速转风力等级
const getWindLevelText = (speed) => {
  if (speed == null || isNaN(speed)) return ''
  const s = Number(speed)
  if (s < 0.3) return '0级'
  if (s < 1.6) return '1级'
  if (s < 3.4) return '2级'
  if (s < 5.5) return '3级'
  if (s < 8.0) return '4级'
  if (s < 10.8) return '5级'
  if (s < 13.9) return '6级'
  if (s < 17.2) return '7级'
  return '8级+'
}

// 加载气象数据
const loadWeatherData = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')
    const stationName = weatherStation.value
    const url = `/api/weather/station/${encodeURIComponent(stationName)}`
    console.log('[Weather] 请求气象数据:', url, 'token:', token ? '有' : '无')
    const response = await fetch(url, {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    console.log('[Weather] 响应状态:', response.status)
    if (!response.ok) {
      console.warn('[Weather] 接口返回非200:', response.status)
      return
    }
    const result = await response.json()
    console.log('[Weather] 返回数据:', result)
    if (result.code === 200 && result.data) {
      const d = result.data
      weatherData.value = {
        temperature: d.temperature ?? '--',
        humidity: d.humidity ?? '--',
        windSpeed: d.windSpeed ?? '--',
        windDirection: d.windDirection ?? null,
        precipitation: d.precipitation ?? '--',
        visibility: d.visibility ?? '--',
        pressure: d.pressure ?? '--',
        weatherCondition: d.weatherCondition || 'SUNNY',
        aqi: d.aqi ?? '--'
      }
    } else {
      console.warn('[Weather] 返回异常: code=', result.code, 'msg=', result.msg || result.message || '')
    }
  } catch (e) {
    console.error('[Weather] 加载气象数据失败', e)
  }
}

// 加载气象趋势数据
const loadWeatherTrend = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch(`/api/weather/trend?stationName=${encodeURIComponent(weatherStation.value)}&period=day`, {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()
    if (result.code === 200 && result.data && result.data.length > 0) {
      weatherTrendData.value = result.data
      updateWeatherTrendChart()
    } else {
      generateFallbackWeatherTrend()
    }
  } catch (e) {
    console.error('加载气象趋势失败', e)
    generateFallbackWeatherTrend()
  }
}

// 无真实数据时生成模拟趋势
const generateFallbackWeatherTrend = () => {
  const now = new Date()
  const data = []
  const pad = (n) => String(n).padStart(2, '0')
  for (let i = 11; i >= 0; i--) {
    const t = new Date(now.getTime() - i * 60 * 60 * 1000)
    const hour = t.getHours()
    const baseTemp = 22 + Math.round(Math.sin((hour - 6) / 24 * Math.PI * 2) * 4)
    // 使用本地时间字符串，避免 toISOString() 转为 UTC 导致时区偏移
    const localTimeStr = `${t.getFullYear()}-${pad(t.getMonth() + 1)}-${pad(t.getDate())} ${pad(t.getHours())}:${pad(t.getMinutes())}:${pad(t.getSeconds())}`
    data.push({
      recordTime: localTimeStr,
      temperature: baseTemp + Math.round((Math.random() - 0.5) * 2)
    })
  }
  weatherTrendData.value = data
  updateWeatherTrendChart()
}




// 切换基础运行数据时间
const changeMonitorPeriod = (period) => {
  monitorPeriod.value = period
  loadMonitorStats()
  loadTaskTypeStats()
}

// 切换飞行任务统计时间
const changeTaskPeriod = (period) => {
  taskPeriod.value = period
  loadTaskStatusStats()
}

// 加载空域统计数据
const loadAirspaceStats = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch('/api/statistics/airspace', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()
    if (result.code === 200) {
      airspaceStats.value = result.data || []
    }
  } catch (e) { console.error('加载空域统计失败', e) }
}

// 加载飞行任务状态统计
const loadTaskStatusStats = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch(`/api/statistics/task-status?period=${taskPeriod.value}`, {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()
    if (result.code === 200 && result.data) {
      taskStats.value = {
        totalTasks: result.data.totalTasks || 0,
        completedTasks: result.data.completedTasks || 0,
        executingTasks: result.data.executingTasks || 0,
        pendingTasks: result.data.pendingTasks || 0,
        cancelledTasks: result.data.cancelledTasks || 0
      }
      taskTrendDates.value = result.data.trendDates || []
      taskTrendCounts.value = result.data.trendCounts || []
      updateTaskTrendChart()
    }
  } catch (e) { console.error('加载任务统计失败', e) }
}

// 初始化折线图
const initTaskTrendChart = () => {
  nextTick(() => {
    const dom = document.getElementById('taskTrendChart')
    if (!dom) return
    taskTrendChart = echarts.init(dom)
    updateTaskTrendChart()
  })
}

const updateTaskTrendChart = () => {
  if (!taskTrendChart) return
  console.log('updateTaskTrendChart - taskPeriod:', taskPeriod.value, 'dates:', taskTrendDates.value, 'counts:', taskTrendCounts.value)
  
  // 根据taskPeriod生成x轴数据（以当前时间为终点倒推）
  let dates = []
  const now = new Date()
  
  if (taskPeriod.value === 'day') {
    // 日: 从现在往前推12个点（每2小时一个点，共24小时）
    for (let i = 11; i >= 0; i--) {
      const hour = (now.getHours() - i * 2 + 24) % 24
      dates.push(`${String(hour).padStart(2, '0')}:00`)
    }
  } else if (taskPeriod.value === 'month') {
    // 月: 从现在往前推7个点
    const currentDay = now.getDate()
    const daysInMonth = new Date(now.getFullYear(), now.getMonth() + 1, 0).getDate()
    const step = Math.ceil(currentDay / 7) // 分成7个点
    for (let i = 6; i >= 0; i--) {
      const day = Math.max(currentDay - i * step, 1)
      dates.push(`${String(now.getMonth() + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`)
    }
  } else {
    // 年: 从现在往前推到1月
    const currentMonth = now.getMonth()
    const months = ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月']
    dates = months.slice(0, currentMonth + 1)
  }
  
  const counts = taskTrendCounts.value.length > 0 ? taskTrendCounts.value : [0,0,0,0,0,0,0]
  
  // 根据不同时间周期调整右边距
  let rightPadding = 0
  if (taskPeriod.value === 'year') {
    rightPadding = 15
  } else if (taskPeriod.value === 'month') {
    rightPadding = 5
  }
  
  taskTrendChart.setOption({
    grid: { top: 10, right: rightPadding, bottom: 20, left: 30 },
    xAxis: { type: 'category', data: dates, axisLine: { lineStyle: { color: 'rgba(0,207,255,0.2)' } }, axisLabel: { color: 'rgba(200,230,255,0.5)', fontSize: 9 }, axisTick: { show: false }, boundaryGap: false },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: 'rgba(0,207,255,0.06)' } }, axisLabel: { color: 'rgba(200,230,255,0.4)', fontSize: 9 }, axisLine: { show: false } },
    series: [{
      type: 'line', data: counts, smooth: true, symbol: 'circle', symbolSize: 4,
      lineStyle: { color: '#00CFFF', width: 2 },
      itemStyle: { color: '#00CFFF' },
      areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(0,207,255,0.25)' }, { offset: 1, color: 'rgba(0,207,255,0)' }] } }
    }],
    tooltip: { trigger: 'axis', backgroundColor: 'rgba(0,0,0,0.8)', borderColor: 'rgba(0,207,255,0.3)', textStyle: { color: '#fff', fontSize: 11 } }
  }, true) // true表示不合并配置,强制更新
}

// 初始化气象趋势图
const initWeatherTrendChart = () => {
  nextTick(() => {
    const dom = document.getElementById('weatherTrendChart')
    if (!dom) return
    weatherTrendChart = echarts.init(dom)
    weatherTrendChart.setOption({
      grid: { top: 10, right: 10, bottom: 20, left: 30 },
      xAxis: { type: 'category', data: [], axisLine: { lineStyle: { color: 'rgba(0,207,255,0.2)' } }, axisLabel: { color: 'rgba(200,230,255,0.5)', fontSize: 8, interval: 2 }, axisTick: { show: false } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: 'rgba(0,207,255,0.06)' } }, axisLabel: { color: 'rgba(200,230,255,0.4)', fontSize: 9, formatter: '{value}°C' }, axisLine: { show: false } },
      series: [{
        type: 'line', data: [], smooth: true, symbol: 'none',
        lineStyle: { color: '#FFD700', width: 2 },
        areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(255,215,0,0.2)' }, { offset: 1, color: 'rgba(255,215,0,0)' }] } }
      }],
      tooltip: { trigger: 'axis', backgroundColor: 'rgba(0,0,0,0.8)', borderColor: 'rgba(255,215,0,0.3)', textStyle: { color: '#fff', fontSize: 11 }, formatter: '{b}<br/>温度: {c}°C' }
    })
    loadWeatherTrend()
  })
}

// 更新气象趋势图数据
const updateWeatherTrendChart = () => {
  if (!weatherTrendChart) return
  const now = new Date()
  const twelveHoursAgo = new Date(now.getTime() - 12 * 60 * 60 * 1000)
  // 过滤当前时间之前12小时的数据
  const filtered = weatherTrendData.value.filter(d => {
    const t = d.recordTime || d.record_time
    if (!t) return false
    const recordDate = new Date(t)
    return recordDate >= twelveHoursAgo && recordDate <= now
  })
  // 如果后端返回的数据经过过滤后为空或太少，使用模拟数据
  if (filtered.length < 3) {
    generateFallbackWeatherTrend()
    return
  }
  const hours = filtered.map(d => {
    const t = d.recordTime || d.record_time
    return t ? String(t).substring(11, 16) : ''
  })
  const temps = filtered.map(d => d.temperature)
  weatherTrendChart.setOption({
    xAxis: { data: hours },
    series: [{ data: temps }]
  })
}

// 告警类型选项
const abnormalTypeOptions = [
  { value: 'all', label: '全部类型' },
  { value: 'NO_FLY_ZONE', label: '禁飞区入侵' },
  { value: 'UNREGISTERED', label: '未注册飞行器' },
  { value: 'UNAUTHORIZED', label: '非法起飞' },
  { value: 'PROXIMITY', label: '飞行器过近' },
  { value: 'ALTITUDE_EXCEEDED', label: '高度超限' },
  { value: 'SPEED_EXCEEDED', label: '速度超限' }
]

// 筛选后的告警飞行器列表
const filteredAbnormalList = computed(() => {
  return abnormalAircraftList.value
})
let allAbnormalMeshes = [] // 存储所有异常飞行器的mesh
const maxAltitude = ref(0)
const maxSpeed = ref(0)
const activeWarningCount = ref(0)

// 预警分类
const warningCategory = ref('all')
const viewCenterText = ref('--')
const cameraHeightText = ref('--')
const pitchText = ref('--')
const mapBearing = ref(0)
const buildingCountText = ref('0')
const filteredWarningList = computed(() => {
  if (warningCategory.value === 'all') return warningList.value
  // NO_FLY 分类包含 NO_FLY 和 NO_FLY_ZONE 类型
  if (warningCategory.value === 'NO_FLY') {
    return warningList.value.filter(w => w.type === 'NO_FLY' || w.type === 'NO_FLY_ZONE')
  }
  return warningList.value.filter(w => w.type === warningCategory.value)
})

// 地图搜索
const searchKeyword = ref('')

// 任务类型统计
const taskTypeStats = ref([])

const taskTypeConfig = {
  'PERSONAL_ENTERTAINMENT': { name: '个人娱乐', color: '#1890ff' },
  'PHOTOGRAPHY': { name: '航拍', color: '#52c41a' },
  'SURVEY': { name: '测绘', color: '#722ed1' },
  'COMMERCIAL': { name: '商业运营', color: '#faad14' },
  'PUBLIC_SERVICE': { name: '公共服务', color: '#13c2c2' },
  'OTHER': { name: '其他', color: '#8c8c8c' }
}

const getTaskTypeName = (type) => taskTypeConfig[type]?.name || type
const getTaskTypeColor = (type) => taskTypeConfig[type]?.color || '#8c8c8c'

// 合并所有任务类型，确保每个类型都显示（没有数据显示0）
const allTaskTypeStats = computed(() => {
  const statsMap = {}
  taskTypeStats.value.forEach(item => {
    statsMap[item.taskType] = item.count
  })
  // 返回所有类型，没有数据的显示0
  return Object.keys(taskTypeConfig).map(type => ({
    taskType: type,
    count: statsMap[type] || 0
  }))
})

// 初始化任务类型饼状图
const initTaskTypePieChart = () => {
  nextTick(() => {
    const chartDom = document.getElementById('taskTypePieChart')
    if (!chartDom) return

    taskTypePieChart = echarts.init(chartDom)
    updateTaskTypePieChart()
  })
}

// 更新任务类型饼状图
const updateTaskTypePieChart = () => {
  if (!taskTypePieChart) return

  // 只显示数量大于0的类型
  const data = allTaskTypeStats.value
    .filter(item => item.count > 0)
    .map(item => ({
      value: item.count,
      name: getTaskTypeName(item.taskType),
      itemStyle: { color: getTaskTypeColor(item.taskType) }
    }))

  taskTypePieChart.setOption({
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(0, 0, 0, 0.8)',
      borderColor: 'rgba(255, 255, 255, 0.1)',
      textStyle: { color: '#fff' },
      formatter: '{b}: {c} ({d}%)'
    },
    series: [{
      type: 'pie',
      radius: ['40%', '65%'],
      center: ['50%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: {
        borderRadius: 3,
        borderColor: 'rgba(0, 0, 0, 0.3)',
        borderWidth: 1
      },
      label: {
        show: true,
        position: 'outside',
        formatter: '{b}\n{d}%',
        color: 'rgba(255, 255, 255, 0.85)',
        fontSize: 10,
        lineHeight: 14,
        align: 'center'
      },
      labelLine: {
        show: true,
        length: 8,
        length2: 8,
        lineStyle: { color: 'rgba(255, 255, 255, 0.3)' }
      },
      emphasis: {
        label: { fontSize: 11, fontWeight: 'bold' }
      },
      data: data
    }]
  })
}

const loadTaskTypeStats = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')

    // 根据当前选择的时间段获取数据
    const response = await fetch(`/api/statistics/task-type?period=${monitorPeriod.value}`, {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()
    if (result.code === 200) {
      taskTypeStats.value = result.data || []
      // 更新饼状图
      updateTaskTypePieChart()
    }
  } catch (err) {
    console.error('加载任务类型统计失败:', err)
  }
}

// 加载监控统计数据
const loadMonitorStats = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch(`/api/statistics/monitor?period=${monitorPeriod.value}`, {
      headers: {
        'Authorization': `Bearer ${token}`
      }
    })
    const result = await response.json()
    if (result.code === 200 && result.data) {
      // 左边图框：飞行器比例数据
      totalAircraftCount.value = result.data.totalRegistered || 0
      expectedAircraftCount.value = result.data.pendingTasks || 0
      // flyingAircraftCount 已由 loadAircrafts() 从实时位置更新，不再这里覆盖
      completedTaskCount.value = result.data.completedToday || 0
      
      // 保存飞行器状态比例数据（用于饼图）
      aircraftStatusStats.value = {
        totalRegistered: result.data.totalRegistered || 0,
        pendingTasks: result.data.pendingTasks || 0,
        flyingToday: result.data.flyingToday || 0,
        completedToday: result.data.completedToday || 0,
        maintenanceCount: result.data.maintenanceCount || 0,
        faultCount: result.data.faultCount || 0,
        standbyCount: result.data.standbyCount || 0
      }
      
      // 保存今日运行态势数据
      pendingTaskCount.value = result.data.pendingTaskCount || 0
      
      // 保留旧字段兼容性（flyingToday 已由 loadAircrafts() 从实时位置更新）
      // actualAircraftCount.value = result.data.flyingToday || 0
      abnormalAircraftCount.value = result.data.abnormalAircraftCount || 0

      // 计算今天已处理和总的违规数量
      totalViolationCount.value = result.data.totalViolationCount || result.data.abnormalAircraftCount || 0
      processedViolationCount.value = result.data.processedViolationCount || 0
      
      // 如果没有后端提供的已处理数量，从列表中统计
      if (!result.data.processedViolationCount) {
        const rawList = result.data.abnormalAircraftList || []
        processedViolationCount.value = rawList.filter(item => item.isProcessed === 1).length
      }

      // 处理异常飞行器列表数据，统一字段名
      const rawList = result.data.abnormalAircraftList || []
      const todayStart = new Date()
      todayStart.setHours(0, 0, 0, 0)
      
      abnormalAircraftList.value = rawList.map(item => {
        const violationTime = item.violationTime ? new Date(item.violationTime) : null
        const isHistorical = item.isProcessed !== 1 && violationTime && violationTime < todayStart
        
        return {
          ...item,
          id: item.aircraftId || item.id,
          aircraftName: item.aircraftName,
          aircraft_name: item.aircraftName,
          aircraftNo: item.aircraftNo,
          aircraft_no: item.aircraftNo,
          locationLat: item.locationLat,
          location_lat: item.locationLat,
          locationLng: item.locationLng,
          location_lng: item.locationLng,
          anomalyType: item.violationType,
          anomalyDescription: item.description,
          violationTime: item.violationTime,
          violationRecordId: item.id,
          severity: item.severity,
          isProcessed: item.isProcessed || 0,
          isBlackFly: item.isBlackFly || 0,
          processedTime: item.handleTime || item.updateTime,
          isHistorical: isHistorical
        }
      })
      
      // 统计已处理的数量
      processedViolationList.value = abnormalAircraftList.value.filter(item => item.isProcessed === 1)
      
      // 同时刷新风险预警列表
      loadWarnings()
    }
  } catch (err) {
    console.error('加载监控统计失败:', err)
  }
}

// 切换异常飞行器列表
const toggleAbnormalList = () => {
  showAbnormalList.value = !showAbnormalList.value
}

// 标记违规记录为已处理
const markAsProcessed = async (aircraft, event) => {
  if (event) event.stopPropagation()
  
  // 多级fallback：violationRecordId → abnormalViolationInfo.id → aircraft.id
  const recordId = aircraft.violationRecordId 
    || abnormalViolationInfo.value?.id 
    || aircraft.id
  if (!recordId) {
    ElMessage.warning('无法获取违规记录ID')
    return
  }
  
  console.log('[markAsProcessed] recordId:', recordId, 'violationRecordId:', aircraft.violationRecordId, 'abnormalInfoId:', abnormalViolationInfo.value?.id, 'aircraftId:', aircraft.id)
  
  const isProcessed = aircraft.isProcessed === 1
  
  try {
    // 直接执行，不需要确认
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch(`/api/aircraft/violation/${recordId}/process`, {
      method: 'PUT',
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()
    
    if (result.code === 200) {
      // 切换状态
      const newStatus = isProcessed ? 0 : 1
      ElMessage.success(newStatus === 1 ? '已标记为已处理' : '已取消处理状态')
      
      // 更新本地数据
      const index = abnormalAircraftList.value.findIndex(a => 
        (a.violationRecordId || a.id) === recordId
      )
      
      if (index !== -1) {
        // 如果是标记为已处理
        if (newStatus === 1) {
          // 从未处理列表中移除
          const aircraftData = abnormalAircraftList.value[index]
          abnormalAircraftList.value.splice(index, 1)
          abnormalAircraftCount.value = abnormalAircraftList.value.length
          processedViolationCount.value += 1
          
          // 设置处理时间并添加到已处理列表
          aircraftData.isProcessed = 1
          aircraftData.processedTime = new Date().toISOString()
          
          // 插入到已处理列表的顶部（最近的在上面）
          processedViolationList.value.unshift(aircraftData)
        } else {
          // 取消处理状态
          abnormalAircraftList.value[index].isProcessed = newStatus
        }
      } else if (newStatus === 0) {
        // 如果是取消处理，从已处理列表中移除并添加到未处理列表
        const processedIndex = processedViolationList.value.findIndex(a => 
          (a.violationRecordId || a.id) === recordId
        )
        
        if (processedIndex !== -1) {
          const aircraftData = processedViolationList.value[processedIndex]
          processedViolationList.value.splice(processedIndex, 1)
          aircraftData.isProcessed = 0
          abnormalAircraftList.value.push(aircraftData)
          processedViolationCount.value = Math.max(0, processedViolationCount.value - 1)
          abnormalAircraftCount.value = abnormalAircraftList.value.length
        }
      }

      // 如果当前选中的是这个飞行器，更新详情状态，且不关闭详情框
      if (selectedAircraft.value && (selectedAircraft.value.violationRecordId || selectedAircraft.value.id) === recordId) {
        selectedAircraft.value.isProcessed = newStatus
      }
    } else {
      ElMessage.error(result.msg || '操作失败')
    }
  } catch (err) {
    console.error('标记已处理失败:', err)
    ElMessage.error('操作失败')
  }
}

// 切换黑飞标记
const toggleBlackFly = async (aircraft, event) => {
  if (event) event.stopPropagation()
  
  // 多级fallback：violationRecordId → abnormalViolationInfo.id → aircraft.id
  const recordId = aircraft.violationRecordId 
    || abnormalViolationInfo.value?.id 
    || aircraft.id
  if (!recordId) {
    ElMessage.warning('无法获取违规记录ID')
    return
  }
  
  const isBlackFly = aircraft.isBlackFly === 1
  // const action = isBlackFly ? '取消黑飞标记' : '标记为黑飞'
  
  try {
    // 直接执行，不需要确认
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch(`/api/aircraft/violation/${recordId}/blackfly`, {
      method: 'PUT',
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()
    
    if (result.code === 200) {
      ElMessage.success(isBlackFly ? '已取消黑飞标记' : '已标记为黑飞')
      // 更新本地数据
      const index = abnormalAircraftList.value.findIndex(a => 
        (a.violationRecordId || a.id) === recordId
      )
      if (index !== -1) {
        abnormalAircraftList.value[index].isBlackFly = isBlackFly ? 0 : 1
      }
      // 如果当前选中的是这个飞行器，更新详情
      if (selectedAircraft.value && (selectedAircraft.value.violationRecordId || selectedAircraft.value.id) === recordId) {
        selectedAircraft.value.isBlackFly = isBlackFly ? 0 : 1
      }
    } else {
      ElMessage.error(result.msg || '操作失败')
    }
  } catch (err) {
    console.error('切换黑飞标记失败:', err)
    ElMessage.error('操作失败')
  }
}

const openPenaltyDialog = (aircraft) => {
  if (!aircraft) return
  
  const typeText = getPenaltyTypeText('WARNING')
  const violationText = getViolationTypeText(abnormalViolationInfo.value?.violationType || aircraft.anomalyType)
  const aircraftNo = aircraft.aircraftNo || aircraft.aircraft_no || '未知编号'
  
  penaltyForm.value.type = 'WARNING'
  penaltyForm.value.priority = 'normal'
  penaltyForm.value.content = `【${aircraftNo}】因${violationText}，执行处罚：${typeText}。请相关人员立即配合。`
  
  showPenaltyDialog.value = true
}

const onPenaltyTypeChange = (val) => {
  const typeText = getPenaltyTypeText(val)
  const aircraft = selectedAircraft.value
  const violationText = getViolationTypeText(abnormalViolationInfo.value?.violationType || aircraft?.anomalyType)
  const aircraftNo = aircraft?.aircraftNo || aircraft?.aircraft_no || '未知编号'
  penaltyForm.value.content = `【${aircraftNo}】因${violationText}，执行处罚：${typeText}。请相关人员立即配合。`
}

const submitPenalty = async () => {
  const aircraft = selectedAircraft.value
  if (!aircraft) return

  // 多级fallback：violationRecordId → abnormalViolationInfo.id → aircraft.id
  const recordId = aircraft.violationRecordId 
    || abnormalViolationInfo.value?.id 
    || aircraft.id
  if (!recordId) {
    ElMessage.warning('无法获取违规记录ID')
    return
  }

  try {
    const token = userStore.token || localStorage.getItem('token')
    const penaltyTitle = getPenaltyTypeText(penaltyForm.value.type)
    
    const payload = {
      penaltyType: penaltyForm.value.type,
      penaltyTitle,
      penaltyContent: penaltyForm.value.content
    }
    
    if (penaltyForm.value.type === 'TEMP_NO_FLY') {
      payload.durationHours = 24
    }

    const response = await fetch(`/api/aircraft/violation/${recordId}/penalty/publish`, {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify(payload)
    })
    const result = await response.json()

    if (result.code === 200) {
      ElMessage.success('处罚下发成功')
      showPenaltyDialog.value = false
      const latestPenalty = {
        penaltyType: result.data?.penaltyType || penaltyForm.value.type,
        penaltyTitle: result.data?.penaltyTitle || penaltyTitle,
        publishTime: result.data?.publishTime,
        notificationId: result.data?.notificationId
      }
      if (!abnormalViolationInfo.value) abnormalViolationInfo.value = {}
      abnormalViolationInfo.value.latestPenalty = latestPenalty
    } else {
      ElMessage.error(result.msg || result.message || '发布处罚失败')
    }
  } catch (err) {
    console.error('发布处罚失败:', err)
    ElMessage.error('发布处罚失败')
  }
}

// 显示/隐藏所有异常飞行器

const toggleShowAllAbnormal = (show) => {
  if (show) {
    renderAllAbnormalAircrafts()
  } else {
    clearAllAbnormalMeshes()
  }
}

// 渲染所有异常飞行器
const renderAllAbnormalAircrafts = async () => {
  if (!threeLayer || !aircraftGroup) return
  
  clearAllAbnormalMeshes()
  
  for (const aircraft of abnormalAircraftList.value) {
    try {
      const token = userStore.token || localStorage.getItem('token')
      const params = new URLSearchParams()
      // 直接传递违规记录ID，而不是飞行器信息
      if (aircraft.violationRecordId || aircraft.id) {
        params.append('violationRecordId', aircraft.violationRecordId || aircraft.id)
      }
      
      const response = await fetch(`/api/aircraft/abnormal/detail?${params.toString()}`, {
        headers: { 'Authorization': `Bearer ${token}` }
      })
      const result = await response.json()
      
      // 必须有轨迹数据才渲染
      if (result.code === 200 && result.data?.trajectory?.length > 0) {
        const trajectory = result.data.trajectory
        const startPoint = trajectory[0]
        
        // 创建橙色飞行器模型 - 使用共享几何体和缓存材质
        const material = getAircraftMaterial(0xff8800, 0.5)
        const { bodyGeometry, armGeometry, ringGeometry } = getSharedGeometries()
        
        const droneGroup = new THREE.Group()
        
        const body = new THREE.Mesh(bodyGeometry, material)
        droneGroup.add(body)
        
        const armAngles = [Math.PI / 4, -Math.PI / 4, Math.PI * 3 / 4, -Math.PI * 3 / 4]
        armAngles.forEach(angle => {
          const arm = new THREE.Mesh(armGeometry, material)
          arm.rotation.y = angle
          droneGroup.add(arm)
        })
        
        const rotorPositions = [[6, 6], [-6, 6], [-6, -6], [6, -6]]
        rotorPositions.forEach(pos => {
          const ring = new THREE.Mesh(ringGeometry, material)
          ring.rotation.x = Math.PI / 2
          ring.position.set(pos[0], 1, pos[1])
          droneGroup.add(ring)
        })
        
        droneGroup.rotation.x = Math.PI / 2
        
        // 使用轨迹第一个点的高度
        const height = startPoint.alt || 100
        let position
        if (threeLayer.coordinateToVector3) {
          position = threeLayer.coordinateToVector3([startPoint.lng, startPoint.lat], height)
        } else if (threeLayer.customCoords?.lngLatToCoord) {
          const coord = threeLayer.customCoords.lngLatToCoord([startPoint.lng, startPoint.lat])
          position = new THREE.Vector3(coord[0], coord[1], height)
        }
        
        if (position) {
          droneGroup.position.copy(position)
          droneGroup.scale.set(1.2, 1.2, 1.2)
          droneGroup.userData.isAbnormalAircraft = true
          droneGroup.userData.aircraftId = aircraft.id
          droneGroup.userData.aircraftName = aircraft.aircraftName || aircraft.aircraft_name
          
          aircraftGroup.add(droneGroup)
          allAbnormalMeshes.push(droneGroup)
        }
      }
    } catch (e) {
      console.error('渲染异常飞行器失败:', e)
    }
  }
}

// 清除所有异常飞行器mesh
const clearAllAbnormalMeshes = () => {
  allAbnormalMeshes.forEach(mesh => {
    if (aircraftGroup) {
      aircraftGroup.remove(mesh)
    }
    // 共享几何体和缓存材质无需dispose
  })
  allAbnormalMeshes = []
}

// 异常飞行器详情
const abnormalViolationInfo = ref(null)

// 回放相关变量
const isPlaying = ref(false)
const playbackInterval = ref(null)
const playbackSpeed = ref(1)
const currentIndex = ref(0)
const interpolationProgress = ref(0) // 插值进度 (0-1)
const playbackTrajectory = ref([])
const violationPointIndex = ref(-1) // 违规位置在轨迹中的索引
const currentPlaybackTime = ref(0) // 当前回放时间（秒）
const totalTrajectoryTime = ref(0) // 轨迹总时间（秒）
const lastUpdateTime = ref(0) // 上次更新时间戳

// 创建异常飞行器3D模型 - 使用共享几何体和缓存材质
const createAbnormalAircraftMesh = (lng, lat, alt, aircraftName) => {
  // 先清除旧模型
  clearAbnormalAircraftMesh()
  
  if (!threeLayer || !aircraftGroup) return
  
  const material = getAircraftMaterial(0xff8800, 0.5)
  const { bodyGeometry, armGeometry, ringGeometry } = getSharedGeometries()
  
  const droneGroup = new THREE.Group()
  
  // 中央机身 - 共享几何体
  const body = new THREE.Mesh(bodyGeometry, material)
  droneGroup.add(body)
  
  // 4个旋翼臂 - 共享几何体
  const armAngles = [Math.PI / 4, -Math.PI / 4, Math.PI * 3 / 4, -Math.PI * 3 / 4]
  armAngles.forEach(angle => {
    const arm = new THREE.Mesh(armGeometry, material)
    arm.rotation.y = angle
    droneGroup.add(arm)
  })
  
  // 4个旋翼 - 共享几何体
  const rotorPositions = [[6, 6], [-6, 6], [-6, -6], [6, -6]]
  rotorPositions.forEach(pos => {
    const ring = new THREE.Mesh(ringGeometry, material)
    ring.rotation.x = Math.PI / 2
    ring.position.set(pos[0], 1, pos[1])
    droneGroup.add(ring)
  })
  
  droneGroup.rotation.x = Math.PI / 2
  
  // 计算位置
  const height = alt || 100
  let position
  try {
    if (threeLayer.coordinateToVector3) {
      position = threeLayer.coordinateToVector3([lng, lat], height)
    } else if (threeLayer.customCoords?.lngLatToCoord) {
      const coord = threeLayer.customCoords.lngLatToCoord([lng, lat])
      position = new THREE.Vector3(coord[0], coord[1], height)
    }
  } catch (err) {
    console.error('计算异常飞行器位置失败:', err)
    return
  }
  
  if (position) {
    droneGroup.position.copy(position)
    droneGroup.scale.set(1.2, 1.2, 1.2) // 稍大一点
    droneGroup.userData.isAbnormalAircraft = true
    droneGroup.userData.aircraftName = aircraftName || '告警飞行器'
    droneGroup.userData.altitude = alt
    
    aircraftGroup.add(droneGroup)
    abnormalAircraftMesh = droneGroup
    
    if (threeLayer) {
      threeLayer.needsUpdate = true
    }
  }
}

// 清除异常飞行器3D模型
const clearAbnormalAircraftMesh = () => {
  if (abnormalAircraftMesh && aircraftGroup) {
    aircraftGroup.remove(abnormalAircraftMesh)
    // 共享几何体和缓存材质无需dispose
    abnormalAircraftMesh = null
  }
}

// 创建轨迹标记文字Sprite
const createTextSprite = (text, isStart) => {
  const canvas = document.createElement('canvas')
  const ctx = canvas.getContext('2d')
  const fontSize = 16
  const paddingX = 6
  const paddingY = 4
  
  ctx.font = `bold ${fontSize}px "Microsoft YaHei", "PingFang SC", sans-serif`
  const labelWidth = ctx.measureText(text).width
  const totalWidth = labelWidth + paddingX * 2
  const totalHeight = fontSize + paddingY * 2
  
  const dpr = 2
  canvas.width = totalWidth * dpr
  canvas.height = totalHeight * dpr
  ctx.scale(dpr, dpr)
  
  // 背景
  const color = isStart ? 'rgba(82, 196, 26, 0.8)' : 'rgba(255, 77, 79, 0.8)'
  ctx.fillStyle = color
  const radius = 3
  ctx.beginPath()
  ctx.moveTo(radius, 0)
  ctx.lineTo(totalWidth - radius, 0)
  ctx.quadraticCurveTo(totalWidth, 0, totalWidth, radius)
  ctx.lineTo(totalWidth, totalHeight - radius)
  ctx.quadraticCurveTo(totalWidth, totalHeight, totalWidth - radius, totalHeight)
  ctx.lineTo(radius, totalHeight)
  ctx.quadraticCurveTo(0, totalHeight, 0, totalHeight - radius)
  ctx.lineTo(0, radius)
  ctx.quadraticCurveTo(0, 0, radius, 0)
  ctx.closePath()
  ctx.fill()
  
  // 文字居中
  ctx.fillStyle = '#fff'
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.fillText(text, totalWidth / 2, totalHeight / 2)
  
  const texture = new THREE.CanvasTexture(canvas)
  texture.minFilter = THREE.LinearFilter
  texture.magFilter = THREE.LinearFilter
  
  const spriteMaterial = new THREE.SpriteMaterial({
    map: texture,
    transparent: true,
    depthTest: false,
    depthWrite: false
  })
  
  const sprite = new THREE.Sprite(spriteMaterial)
  const scale = 0.5
  sprite.scale.set(totalWidth * scale, totalHeight * scale, 1)
  return sprite
}

// 创建起点终点3D标识
const createTrajectoryMarker3D = (text, isStart) => {
  const group = new THREE.Group()

  // 1. 创建一个发光的圆球作为核心点
  const sphereGeo = new THREE.SphereGeometry(6, 16, 16)
  const color = isStart ? 0x52c41a : 0xff4d4f
  const sphereMat = new THREE.MeshLambertMaterial({
    color: color,
    emissive: color,
    emissiveIntensity: 0.8,
    transparent: true,
    opacity: 0.9
  })
  const sphere = new THREE.Mesh(sphereGeo, sphereMat)
  group.add(sphere)

  // 2. 创建一个外围光环
  const ringGeo = new THREE.RingGeometry(8, 12, 32)
  const ringMat = new THREE.MeshBasicMaterial({
    color: color,
    transparent: true,
    opacity: 0.5,
    side: THREE.DoubleSide
  })
  const ring = new THREE.Mesh(ringGeo, ringMat)
  // AMap 3D 中，XY 面就是水平面（Z轴朝上），所以 Ring 默认就是水平的，不需要旋转
  group.add(ring)

  // 3. 简单的垂直光柱指向下方
  const cylinderGeo = new THREE.CylinderGeometry(1, 1, 50, 8)
  const cylinderMat = new THREE.MeshBasicMaterial({
    color: color,
    transparent: true,
    opacity: 0.3
  })
  const cylinder = new THREE.Mesh(cylinderGeo, cylinderMat)
  // Cylinder 默认沿着 Y 轴，我们需要让它沿着 Z 轴，所以绕 X 轴旋转 90 度
  cylinder.rotation.x = Math.PI / 2
  // 向下偏移一半的高度
  cylinder.position.set(0, 0, -25)
  group.add(cylinder)

  // 4. 添加文字 Sprite
  const textSprite = createTextSprite(text, isStart)
  // 将文字悬浮在球体上方
  textSprite.position.set(0, 0, 18)
  group.add(textSprite)

  // 为了保证始终渲染在最前面，不被遮挡
  group.renderOrder = 999
  
  group.userData.isTrajectoryMarker = true
  return group
}

// 创建起点终点标记
const createTrajectoryMarkers = (startPoint, endPoint) => {
  // 先清除旧标记
  clearTrajectoryMarkers()

  if (!threeLayer || !aircraftGroup) return

  const startAlt = startPoint.alt !== undefined ? Number(startPoint.alt) : 0
  const endAlt = endPoint.alt !== undefined ? Number(endPoint.alt) : 0

  // 渲染起点3D标记
  const startText = `起点 ${startAlt > 0 ? startAlt + 'm' : ''}`
  startPointMarker = createTrajectoryMarker3D(startText, true)
  
  let startPos
  if (threeLayer.coordinateToVector3) {
    startPos = threeLayer.coordinateToVector3([startPoint.lng, startPoint.lat], startAlt)
  } else if (threeLayer.customCoords?.lngLatToCoord) {
    const coord = threeLayer.customCoords.lngLatToCoord([startPoint.lng, startPoint.lat])
    startPos = new THREE.Vector3(coord[0], coord[1], startAlt)
  }
  
  if (startPos) {
    startPointMarker.position.copy(startPos)
    aircraftGroup.add(startPointMarker)
  }

  // 渲染终点3D标记
  const endText = `终点 ${endAlt > 0 ? endAlt + 'm' : ''}`
  endPointMarker = createTrajectoryMarker3D(endText, false)
  
  let endPos
  if (threeLayer.coordinateToVector3) {
    endPos = threeLayer.coordinateToVector3([endPoint.lng, endPoint.lat], endAlt)
  } else if (threeLayer.customCoords?.lngLatToCoord) {
    const coord = threeLayer.customCoords.lngLatToCoord([endPoint.lng, endPoint.lat])
    endPos = new THREE.Vector3(coord[0], coord[1], endAlt)
  }
  
  if (endPos) {
    endPointMarker.position.copy(endPos)
    aircraftGroup.add(endPointMarker)
  }

  if (threeLayer) {
    threeLayer.needsUpdate = true
  }
}

// 清除起点终点标记
const clearTrajectoryMarkers = () => {
  if (startPointMarker && aircraftGroup) {
    aircraftGroup.remove(startPointMarker)
    startPointMarker = null
  } else if (startPointMarker && map) {
    try { map.remove(startPointMarker) } catch(e){}
    startPointMarker = null
  }

  if (endPointMarker && aircraftGroup) {
    aircraftGroup.remove(endPointMarker)
    endPointMarker = null
  } else if (endPointMarker && map) {
    try { map.remove(endPointMarker) } catch(e){}
    endPointMarker = null
  }

  if (threeLayer) {
    threeLayer.needsUpdate = true
  }
}

// 聚焦异常飞行器
const focusAbnormalAircraft = async (aircraft) => {
  if (!map || !aircraft) return

  // 清除所有旧的异常飞行器模型，避免混淆
  clearAllAbnormalMeshes()
  clearAbnormalAircraftMesh()

  // 获取异常飞行器详情（包含违规记录和轨迹）
  try {
    const token = userStore.token || localStorage.getItem('token')
    const params = new URLSearchParams()
    // 直接传递违规记录ID，而不是飞行器信息
    if (aircraft.violationRecordId || aircraft.id) {
      params.append('violationRecordId', aircraft.violationRecordId || aircraft.id)
    }
    const response = await fetch(`/api/aircraft/abnormal/detail?${params.toString()}`, {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()

    if (result.code === 200 && result.data) {
      // 保存违规信息，包含违规位置
      abnormalViolationInfo.value = {
        ...result.data.violationInfo,
        // 如果违规信息中有位置信息，保存下来
        violationLng: result.data.violationInfo?.violationLng || result.data.violationInfo?.longitude || result.data.trajectory?.[0]?.lng,
        violationLat: result.data.violationInfo?.violationLat || result.data.violationInfo?.latitude || result.data.trajectory?.[0]?.lat
      } || null

      // 从 real_route_points 获取轨迹数据，使用第一个点作为飞行器位置
      const trajectory = result.data.trajectory || []

      if (trajectory.length > 0) {
        // 根据违规记录的 createTime 和 violationTime 计算轨迹点的时间戳
        // 假设轨迹总时长为5分钟(300秒),从 violationTime 往前推
        const violationTime = result.data.violationInfo?.violationTime || result.data.violationInfo?.createTime
        const createTime = result.data.violationInfo?.createTime
        let startTime = createTime
        let endTime = violationTime

        // 如果没有明确的时间信息,使用默认策略:假设轨迹从5分钟前开始
        if (!startTime || !endTime) {
          endTime = Date.now()
          startTime = endTime - 300000 // 5分钟前(300秒 * 1000毫秒)
        } else {
          // 转换为时间戳(毫秒)
          startTime = new Date(startTime).getTime()
          endTime = new Date(endTime).getTime()
        }

        // 为每个轨迹点添加时间戳,平均分布在 startTime 到 endTime 之间
        const trajectoryWithTime = trajectory.map((point, index) => {
          const totalPoints = trajectory.length
          const timeOffset = (index / (totalPoints - 1 || 1)) * (endTime - startTime)
          return {
            ...point,
            timestamp: Math.floor(startTime + timeOffset)
          }
        })

        // 使用轨迹第一个点作为飞行器位置
        const markerLng = trajectoryWithTime[0].lng
        const markerLat = trajectoryWithTime[0].lat
        const markerAlt = trajectoryWithTime[0].alt

        // 合并信息到飞行器对象，用轨迹第一个点的位置覆盖原始位置字段
        const enrichedAircraft = {
          ...aircraft,
          ...result.data.aircraftInfo,
          isAbnormal: true,
          anomalyType: result.data.violationInfo?.violationType,
          anomalyDescription: result.data.violationInfo?.description,
          // 关键：使用轨迹第一个点的位置，而不是原始的locationLat/locationLng
          locationLat: markerLat,
          location_lat: markerLat,
          locationLng: markerLng,
          location_lng: markerLng,
          locationAltitude: markerAlt,
          location_altitude: markerAlt,
          trajectory: trajectoryWithTime
        }

        // 在地图上渲染异常飞行器3D模型（使用轨迹起点位置）
        createAbnormalAircraftMesh(markerLng, markerLat, markerAlt, aircraft.aircraftName || aircraft.aircraft_name)

        // 聚焦到飞行器位置
        map.setCenter([markerLng, markerLat])
        map.setZoom(17)

        // 选中该飞行器显示详情
        selectAircraft(enrichedAircraft)

        // 轨迹数据已保存在 enrichedAircraft.trajectory 中，点击按钮后显示
      } else {
        // 没有轨迹数据时提示用户
        ElMessage.warning('该告警飞行器暂无轨迹数据')
        selectAircraft({
          ...aircraft,
          ...result.data.aircraftInfo,
          violationRecordId: result.data.violationInfo?.id || aircraft.violationRecordId || aircraft.id,
          isAbnormal: true
        })
      }
    } else {
      abnormalViolationInfo.value = null
      ElMessage.error('获取异常飞行器详情失败')
      selectAircraft({
        ...aircraft,
        isAbnormal: true
      })
    }
  } catch (err) {
    console.error('获取异常飞行器详情失败:', err)
    abnormalViolationInfo.value = null
    ElMessage.error('获取异常飞行器详情失败')
    selectAircraft({
      ...aircraft,
      isAbnormal: true
    })
  }
}

// 显示异常飞行器轨迹（红色轨迹）
const showAbnormalTrajectory = (trajectoryPoints, aircraft) => {
  if (!threeLayer || !aircraftGroup || !map) return

  clearTrajectory()

  if (!trajectoryPoints || trajectoryPoints.length < 2) {
    ElMessage.warning('轨迹数据点不足')
    return
  }

  const points = []
  const currentHeight = aircraft.locationAltitude || aircraft.location_altitude || 100

  trajectoryPoints.forEach((point, index) => {
    const lng = point.lng
    const lat = point.lat
    const alt = point.alt || currentHeight

    let position
    if (threeLayer.coordinateToVector3) {
      position = threeLayer.coordinateToVector3([lng, lat], alt)
    } else if (threeLayer.customCoords?.lngLatToCoord) {
      const coord = threeLayer.customCoords.lngLatToCoord([lng, lat])
      position = new THREE.Vector3(coord[0], coord[1], alt)
    }

    if (position) points.push(position)
  })

  if (points.length < 2) {
    ElMessage.warning('轨迹数据点不足')
    return
  }

  const mesh = createTrajectoryTubeMesh(points, {
    color: 0xff0000,
    opacity: TRAJECTORY_TUBE_OPACITY_ABNORMAL,
    radius: 7,
    depthTest: false,
    depthWrite: false
  })
  if (!mesh) {
    ElMessage.warning('轨迹渲染失败')
    return
  }

  trajectoryLine = mesh
  trajectoryLine.userData.isAbnormal = true
  trajectoryLine.renderOrder = 999
  scene.add(trajectoryLine)

  // 添加起点终点标记
  if (trajectoryPoints.length >= 2) {
    createTrajectoryMarkers(trajectoryPoints[0], trajectoryPoints[trajectoryPoints.length - 1])
  }

  if (threeLayer) {
    threeLayer.needsUpdate = true
  }
}

// 预警列表
const warningList = ref([])

// 右侧面板Tab
const rightPanelTab = ref('warning')

// 待办任务
const pendingTasks = ref([])
const pendingTaskCount = ref(0)
const pendingAircrafts = ref([])
const pendingAircraftCount = ref(0)
const totalPendingCount = ref(0)
// 起降地待审核
const pendingLandingPoints = ref([])
const pendingLandingPointCount = ref(0)

// 飞行器
const selectedAircraft = ref(null)
const isTracking = ref(false)

// 空域
const selectedAirspace = ref(null)

// 发送通知
const showNotifyDialog = ref(false)
const notifyForm = ref({
  title: '',
  customTitle: '',
  content: '',
  priority: 'normal'
})

// 下发处罚
const showPenaltyDialog = ref(false)
const penaltyForm = ref({
  type: 'WARNING',
  content: '',
  priority: 'normal'
})

const selectedPenaltyType = ref('WARNING')
const penaltyOptions = [
  { value: 'WARNING', label: '警告提醒' },
  { value: 'RECTIFY', label: '责令整改' },
  { value: 'SUSPEND_TASK', label: '暂停当前任务' },
  { value: 'FORCE_RETURN', label: '强制返航' },
  { value: 'FORCE_LAND', label: '强制降落' },
  { value: 'TEMP_NO_FLY', label: '临时禁飞' },
  { value: 'BLACKLIST', label: '黑名单标记' },
  { value: 'LAW_ENFORCEMENT', label: '移交执法/行政处罚' }
]


// 判断飞行器是否有注册信息
const hasRegisterInfo = computed(() => {
  if (!selectedAircraft.value) return false
  const pilotName = selectedAircraft.value.pilot_name || selectedAircraft.value.pilotName
  const pilotPhone = selectedAircraft.value.pilot_phone || selectedAircraft.value.pilotPhone
  const ownerId = selectedAircraft.value.owner_id || selectedAircraft.value.ownerId
  return !!(pilotName || pilotPhone || ownerId)
})

// 回放进度百分比
const progressPercentage = computed(() => {
  if (totalTrajectoryTime.value === 0) return 0
  // 基于实际回放时间计算进度
  return (currentPlaybackTime.value / totalTrajectoryTime.value) * 100
})

// 违规位置标记百分比
const violationMarkerPosition = computed(() => {
  if (playbackTrajectory.value.length === 0 || violationPointIndex.value < 0) return 0

  const trajectory = playbackTrajectory.value

  // 如果轨迹有时间戳，使用时间戳计算违规位置百分比
  if (trajectory[0].timestamp) {
    const startTime = trajectory[0].timestamp
    const endTime = trajectory[trajectory.length - 1].timestamp
    const violationTimestamp = trajectory[violationPointIndex.value].timestamp
    // 计算违规点在总时间中的百分比
    const totalDuration = endTime - startTime
    if (totalDuration === 0) return 0
    return ((violationTimestamp - startTime) / totalDuration) * 100
  } else {
    // 如果没有时间戳，使用索引计算
    return (violationPointIndex.value / (trajectory.length - 1)) * 100
  }
})

// 处理进度条点击
const handleProgressBarClick = (event) => {
  const rect = event.currentTarget.getBoundingClientRect()
  const clickX = event.clientX - rect.left
  const percentage = clickX / rect.width

  // 根据百分比计算目标时间
  const targetTime = percentage * totalTrajectoryTime.value
  currentPlaybackTime.value = targetTime

  // 更新位置
  updateAircraftPositionToTime(targetTime)
}

// 通知标题变更时自动生成内容
const onTitleChange = (title) => {
  const aircraftName = selectedAircraft.value?.aircraft_name || selectedAircraft.value?.aircraftName || '该飞行器'
  const aircraftNo = selectedAircraft.value?.aircraft_no || selectedAircraft.value?.aircraftNo || ''
  const location = `${(selectedAircraft.value?.location_lng || selectedAircraft.value?.locationLng || 0).toFixed(4)}, ${(selectedAircraft.value?.location_lat || selectedAircraft.value?.locationLat || 0).toFixed(4)}`
  const isAbnormal = selectedAircraft.value?.isAbnormal
  const violationType = selectedAircraft.value?.anomalyType || abnormalViolationInfo.value?.violationType || ''
  
  const contentMap = {
    '航线偏离提醒': `【${aircraftName}】(${aircraftNo}) 检测到航线偏离，当前位置：${location}，请立即核实并调整飞行路线。`,
    '空域入侵警告': `【${aircraftName}】(${aircraftNo}) 已进入禁飞区域，当前位置：${location}，请立即撤离该空域或申请飞行许可。`,
    '返航指令': `【${aircraftName}】(${aircraftNo}) 请立即返航至起飞点。当前任务已取消，返航途中请保持安全高度。`,
    '降落指令': `【${aircraftName}】(${aircraftNo}) 请在当前位置安全降落。请确认降落区域无障碍物，做好降落准备。`,
    '暂停任务': `【${aircraftName}】(${aircraftNo}) 当前任务已暂停，请保持悬停状态等待进一步指令。当前位置：${location}。`,
    '恢复任务': `【${aircraftName}】(${aircraftNo}) 任务已恢复，请继续执行原定飞行计划。`,
    '设备异常提醒': `【${aircraftName}】(${aircraftNo}) ${isAbnormal ? `检测到异常：${getViolationTypeText(violationType)}` : '设备状态异常'}，请检查设备状态并及时处理。`,
    'custom': ''
  }
  
  notifyForm.value.content = contentMap[title] || ''
  
  // 根据通知类型自动设置紧急程度
  if (['空域入侵警告', '返航指令', '降落指令'].includes(title)) {
    notifyForm.value.priority = 'urgent'
  } else if (['航线偏离提醒', '设备异常提醒', '暂停任务'].includes(title)) {
    notifyForm.value.priority = 'important'
  } else {
    notifyForm.value.priority = 'normal'
  }
}

// 图层控制
const showLayerPanel = ref(false)
const showTrailMode = ref(true)
const altitudeInfoVisible = ref(false)
const weatherInfoVisible = ref(false)
const currentCameraAlt = ref(0)
const currentAltLayer = ref('--')
const isMeasuring = ref(false)
const scaleBarText = ref('1 km')

// 更新比例尺
const updateScaleBar = () => {
  if (!map) return
  try {
    const zoom = map.getZoom()
    // 根据zoom级别估算每像素对应的地面距离
    const metersPerPixel = 156543.03392 * Math.cos(22.5 * Math.PI / 180) / Math.pow(2, zoom)
    // 比例尺线段长80像素
    const scaleMeters = metersPerPixel * 80
    // 选择合适的单位
    if (scaleMeters >= 1000) {
      scaleBarText.value = `${(scaleMeters / 1000).toFixed(1)} km`
    } else {
      scaleBarText.value = `${Math.round(scaleMeters)} m`
    }
  } catch {}
}
const layerList = ref([
  { id: 'aircraft', name: '飞行器', visible: true, color: '#ff8800', count: 0 },
  { id: 'noFlyZone', name: '禁飞区', visible: true, color: '#ff4d4f', count: 0 },
  { id: 'restricted', name: '限制区', visible: true, color: '#faad14', count: 0 },
  { id: 'taskArea', name: '任务区域', visible: true, color: '#52c41a', count: 0 },
  { id: 'warningZone', name: '预警区', visible: true, color: '#ff7875', count: 0 },
  { id: 'landingPoint', name: '起降点', visible: true, color: '#00D4FF', count: 0 }
])

// 图例 - 区域和飞行器
const areaLegendItems = ref([
  { name: '禁飞区', color: 'rgba(255,77,79,0.3)', border: '2px solid #ff4d4f' },
  { name: '限制区', color: 'rgba(250,173,20,0.3)', border: '2px solid #faad14' },
  { name: '任务区域', color: 'rgba(82,196,26,0.3)', border: '2px solid #52c41a' },
  { name: '预警区', color: 'rgba(255,120,117,0.3)', border: '2px solid #ff7875' },
  { name: '飞行器', color: '#ff8800', border: 'none' }
])

// 图例 - 违规飞行器
const violationLegendItems = ref([
  { name: '违规-未处理', color: '#ff4d4f', border: 'none' },
  { name: '违规-历史遗留', color: '#b37feb', border: 'none' },
  { name: '违规-已处理', color: '#8c8c8c', border: 'none' }
])

// ==================== Three.js 相关变量 ====================
let map = null
let isUserInteracting = false // 是否正在手动操作地图
let threeLayer = null
let scene = null
let renderer = null
let camera = null
let spatialIndex = null
let geojsonData = null
let lastBounds = null
let lastZoom = null
let lastCenter = null
let lastViewInfoUpdate = 0
let buildingGroup = null

// 建筑缓存系统的辅助函数
const degreesToMeters = (lat, lngDelta) => {
  const earthRadius = 6378137  // 地球半径（米）
  const latRad = lat * Math.PI / 180
  const lngDeltaRad = lngDelta * Math.PI / 180
  return earthRadius * Math.cos(latRad) * lngDeltaRad
}

const metersToDegrees = (lat, meters) => {
  const earthRadius = 6378137  // 地球半径（米）
  return meters / (earthRadius * Math.cos(lat * Math.PI / 180)) * 180 / Math.PI
}

const calculateBoundsAroundPoint = (center, radiusMeters) => {
  const latDelta = metersToDegrees(center[1], radiusMeters)
  const lngDelta = metersToDegrees(center[1], radiusMeters)
  return {
    minLat: center[1] - latDelta,
    maxLat: center[1] + latDelta,
    minLng: center[0] - lngDelta,
    maxLng: center[0] + lngDelta
  }
}

const isPointInBounds = (point, bounds) => {
  return point[1] >= bounds.minLat && point[1] <= bounds.maxLat &&
         point[0] >= bounds.minLng && point[0] <= bounds.maxLng
}

const getBuildingCenter = (building) => {
  if (!building.geometry || !building.geometry.coordinates) return null

  const coords = building.geometry.coordinates
  if (building.geometry.type === 'Polygon') {
    // 计算多边形中心
    const ring = coords[0]
    let sumLat = 0, sumLng = 0
    ring.forEach(pt => {
      sumLat += pt[1]
      sumLng += pt[0]
    })
    return [sumLng / ring.length, sumLat / ring.length]
  } else if (building.geometry.type === 'MultiPolygon') {
    // 计算第一个多边形的中心
    const ring = coords[0][0]
    let sumLat = 0, sumLng = 0
    ring.forEach(pt => {
      sumLat += pt[1]
      sumLng += pt[0]
    })
    return [sumLng / ring.length, sumLat / ring.length]
  }
  return null
}

const preloadBuildingsInBounds = async (bounds) => {
  if (USE_FRONTEND_BUILDING_LOADER && geojsonData) {
    // 前端模式：从已加载的 geojson 中筛选
    const buildingsToCache = []
    geojsonData.features.forEach(feature => {
      const center = getBuildingCenter(feature)
      if (center && isPointInBounds(center, bounds)) {
        const id = feature.properties?.id || feature.properties?.OBJECTID || Math.random().toString(36).substr(2, 9)
        if (!buildingCache.value.has(id)) {
          buildingsToCache.push(feature)
          buildingCache.value.set(id, feature)
        }
      }
    })
    console.log(`预加载了 ${buildingsToCache.length} 栋建筑到缓存`)
  }
}
let aircraftGroup = null
let airspaceGroup = null
let realtimeTrajectoryGroup = null
let landingPointGroup = null
let aircraftMeshes = new Map()
let raycaster = null
let mouse = new THREE.Vector2()
let trajectoryLine = null
let trajectoryPoints = []
let airspaceMesh = null // 空域范围mesh
let abnormalAircraftMesh = null // 异常飞行器3D模型
let startPointMarker = null // 轨迹起点标记
let endPointMarker = null // 轨迹终点标记

const TRAJECTORY_TUBE_RADIUS = 6
const TRAJECTORY_TUBE_RADIAL_SEGMENTS = 8
const TRAJECTORY_TUBE_MAX_POINTS = 120
const TRAJECTORY_TUBE_MIN_SEGMENTS = 64
const TRAJECTORY_TUBE_MAX_SEGMENTS = 420
const TRAJECTORY_TUBE_OPACITY_NORMAL = 0.3
const TRAJECTORY_TUBE_OPACITY_REALTIME = 0.3
const TRAJECTORY_TUBE_OPACITY_ABNORMAL = 0.3

const sampleVector3Points = (points, maxPoints = TRAJECTORY_TUBE_MAX_POINTS) => {
  if (!Array.isArray(points)) return []
  const safeMax = Number.isFinite(maxPoints) && maxPoints >= 2 ? Math.floor(maxPoints) : 2
  if (points.length <= safeMax) return points
  const sampled = []
  const lastIndex = points.length - 1
  const step = lastIndex / (safeMax - 1)
  let previousIndex = -1
  for (let i = 0; i < safeMax; i++) {
    const idx = i === safeMax - 1 ? lastIndex : Math.floor(i * step)
    const nextIndex = Math.min(lastIndex, Math.max(0, idx))
    if (nextIndex === previousIndex) continue
    sampled.push(points[nextIndex])
    previousIndex = nextIndex
  }
  return sampled.length >= 2 ? sampled : [points[0], points[lastIndex]]
}

const createTrajectoryTubeMesh = (inputPoints, options = {}) => {
  const {
    color = 0x00ff88,
    opacity = TRAJECTORY_TUBE_OPACITY_NORMAL,
    radius = TRAJECTORY_TUBE_RADIUS,
    depthTest = true,
    depthWrite = false
  } = options || {}

  if (!Array.isArray(inputPoints) || inputPoints.length < 2) return null

  const cleaned = []
  let lastPoint = null
  for (const p of inputPoints) {
    if (!p || !Number.isFinite(p.x) || !Number.isFinite(p.y) || !Number.isFinite(p.z)) continue
    if (lastPoint && p.distanceToSquared(lastPoint) < 0.01) continue
    cleaned.push(p)
    lastPoint = p
  }
  if (cleaned.length < 2) return null

  const points = sampleVector3Points(cleaned)
  if (points.length < 2) return null

  const curve = new THREE.CatmullRomCurve3(points, false, 'centripetal', 0.3)
  const segments = Math.min(
    TRAJECTORY_TUBE_MAX_SEGMENTS,
    Math.max(TRAJECTORY_TUBE_MIN_SEGMENTS, points.length * 6)
  )

  const safeRadius = Number.isFinite(radius) && radius > 0 ? radius : TRAJECTORY_TUBE_RADIUS
  const radialSegments = Number.isFinite(TRAJECTORY_TUBE_RADIAL_SEGMENTS) && TRAJECTORY_TUBE_RADIAL_SEGMENTS >= 3
    ? Math.floor(TRAJECTORY_TUBE_RADIAL_SEGMENTS)
    : 8

  const geometry = new THREE.TubeGeometry(curve, segments, safeRadius, radialSegments, false)
  // 缓存轨迹材质，避免每次新建
  const matKey = `${color}_${opacity}_${depthTest}_${depthWrite}`
  let material = _trajectoryMaterialCache.get(matKey)
  if (!material) {
    material = new THREE.MeshBasicMaterial({
      color,
      transparent: true,
      opacity,
      side: THREE.DoubleSide,
      depthTest,
      depthWrite
    })
    _trajectoryMaterialCache.set(matKey, material)
  }
  const mesh = new THREE.Mesh(geometry, material)
  mesh.frustumCulled = false
  return mesh
}

// 建筑加载开关：false = 从后端API加载，true = 从前端加载GeoJSON文件
const USE_FRONTEND_BUILDING_LOADER = true
const backendBuildingsCache = new Map()
let buildingFetchController = null
let buildingRenderTimer = null
let needRerenderAfterCurrentFrame = false
let latestBuildingRenderTaskId = 0
const BUILDING_RENDER_DEBOUNCE_MS = 120
const BACKEND_BUILDING_CACHE_TTL = 15000
const MAX_BACKEND_BUILDING_CACHE_SIZE = 12

// ==================== 初始化函数 ====================
const getViewportFocusPoint = () => {
  if (!map) return null

  const mapContainer = document.getElementById('mapContainer')
  const width = mapContainer?.clientWidth || window.innerWidth || 0
  const height = mapContainer?.clientHeight || window.innerHeight || 0
  const pixel = typeof AMap !== 'undefined' && AMap.Pixel
    ? new AMap.Pixel(width / 2, height / 2)
    : { x: width / 2, y: height / 2 }

  let focusPoint = null
  try {
    if (typeof map.containerToLngLat === 'function') {
      focusPoint = map.containerToLngLat(pixel)
    }
  } catch {}

  if (!focusPoint) {
    try {
      if (typeof map.pixelToLngLat === 'function') {
        focusPoint = map.pixelToLngLat(pixel)
      }
    } catch {}
  }

  if (!focusPoint && typeof map.getCenter === 'function') {
    focusPoint = map.getCenter()
  }

  if (!focusPoint) return null
  return { lng: Number(focusPoint.lng), lat: Number(focusPoint.lat) }
}

const updateViewInfo = () => {
  if (!map) return

  const focusPoint = getViewportFocusPoint()
  if (focusPoint) {
    viewCenterText.value = `${focusPoint.lat.toFixed(4)},${focusPoint.lng.toFixed(4)}`
  }

  const rawPitch = typeof map.getPitch === 'function' ? map.getPitch() : null
  if (typeof rawPitch === 'number' && Number.isFinite(rawPitch)) {
    const displayPitch = Math.abs(rawPitch)
    pitchText.value = `${displayPitch.toFixed(1)}°`
  }

  // 指北针联动：获取地图方位角并取反旋转指北针
  const rawBearing = typeof map.getBearing === 'function' ? map.getBearing() : null
  if (typeof rawBearing === 'number' && Number.isFinite(rawBearing)) {
    mapBearing.value = -rawBearing
  }

  const cameraPosition = typeof map.getCameraPosition === 'function' ? map.getCameraPosition() : null
  const height = cameraPosition?.height
    ?? cameraPosition?.altitude
    ?? cameraPosition?.position?.z
    ?? cameraPosition?.position?.alt
    ?? camera?.position?.z

  if (typeof height === 'number' && Number.isFinite(height)) {
    cameraHeightText.value = `${Math.round(height)} m`
  }

  // 更新比例尺
  updateScaleBar()
}

const initMap = async () => {
  const container = document.getElementById('mapContainer')
  if (!container) {
    console.error('[Map] #mapContainer not found in DOM')
    return
  }
  console.log('[Map] container ready, offsetWidth:', container.offsetWidth, 'offsetHeight:', container.offsetHeight)

  try {
    console.log('[Map] loading AMap via AMapLoader...')
    const AMapInstance = await AMapLoader.load({
      key: import.meta.env.VITE_AMAP_KEY,
      version: '2.0',
      plugins: [
        'AMap.Buildings', 'AMap.Geocoder',
        'AMap.Scale', 'AMap.ToolBar'
      ]
    })
    window.AMap = AMapInstance
    console.log('[Map] AMap loaded, creating map on container:', container.id, 'nodeType:', container.nodeType)

    map = new AMapInstance.Map(container, {
      viewMode: '3D',
      pitch: 45,
      rotation: 45,
      zoom: 16,
      center: [114.057868, 22.543099],
      mapStyle: 'amap://styles/darkblue',
      showBuildingBlock: false,
      showIndoorMap: false,
      features: ['bg', 'road', 'point'],
      zooms: [3, 20],
      preloadMode: true,
      expandZoomRange: true
    })

  map.on('complete', () => {
    // 获取高德地图审图号
    try {
      const styleInfo = map.getMapStyleInfo()
      if (styleInfo && styleInfo.auditNumber) {
        amapAuditNumber.value = styleInfo.auditNumber
      } else if (styleInfo && styleInfo.approvalNumber) {
        amapAuditNumber.value = styleInfo.approvalNumber
      } else {
        amapAuditNumber.value = 'GS(2024)0650号'
      }
    } catch (e) {
      console.warn('[Map] 获取审图号失败，使用默认值', e)
      amapAuditNumber.value = 'GS(2024)0650号'
    }
    initThreeLayer()
  })

  map.on('error', (e) => {
    console.error('地图加载错误:', e)
    loading.value = false
    ElMessage.error('地图加载失败，请刷新重试')
  })

  map.on('dragstart', () => { isUserInteracting = true })
  map.on('dragend', () => { isUserInteracting = false })
  map.on('rotatestart', () => { isUserInteracting = true })
  map.on('rotateend', () => { isUserInteracting = false })
  map.on('pitchstart', () => { isUserInteracting = true })
  map.on('pitchend', () => { isUserInteracting = false })
  map.on('mousedown', () => { isUserInteracting = true })
  map.on('mouseup', () => { isUserInteracting = false })

  map.on('zoomend', () => {
    scheduleRenderBuildings()
    updateViewInfo()
    // 缩放结束后，检查是否需要更新缓存
    scheduleCacheUpdate()
    // 重新渲染空域(基于当前视口3km范围)
    scheduleRenderAirspaces()
  })
  map.on('moveend', () => {
    scheduleRenderBuildings()
    updateViewInfo()
    // 移动结束后，检查是否需要更新缓存
    scheduleCacheUpdate()
    // 重新渲染空域(基于当前视口3km范围)
    scheduleRenderAirspaces()
  })
  map.on('mapmove', updateViewInfo)

  updateViewInfo()
  } catch (err) {
    console.error('[Map] initMap error:', err)
    loading.value = false
  }
}

const initThreeLayer = () => {
  threeLayer = new ThreeLayer(map, {
    zooms: [3, 20],
    onInit: (rendererArg, sceneArg, cameraArg) => {
      scene = sceneArg
      renderer = rendererArg
      camera = cameraArg
      
      raycaster = new THREE.Raycaster()
      raycaster.params.Line.threshold = 10
      raycaster.params.Points.threshold = 5
      
      if (camera) {
        camera.near = 1
        camera.far = 5000000
        camera.updateProjectionMatrix()
      }
      
      buildingGroup = new THREE.Group()
      buildingGroup.name = 'buildings'
      scene.add(buildingGroup)
      
      aircraftGroup = new THREE.Group()
      aircraftGroup.name = 'aircrafts'
      scene.add(aircraftGroup)
      
      airspaceGroup = new THREE.Group()
      airspaceGroup.name = 'airspaces'
      scene.add(airspaceGroup)

      realtimeTrajectoryGroup = new THREE.Group()
      realtimeTrajectoryGroup.name = 'realtime-trajectories'
      scene.add(realtimeTrajectoryGroup)

      landingPointGroup = new THREE.Group()
      landingPointGroup.name = 'landing-points'
      scene.add(landingPointGroup)

      // 添加灯光
      const ambientLight = new THREE.AmbientLight(0x3a5790, 1.0)
      scene.add(ambientLight)
      const dirLight = new THREE.DirectionalLight(0xffffff, 1.5)
      dirLight.position.set(100, 200, 100)
      scene.add(dirLight)
      const fillLight = new THREE.DirectionalLight(0x567fb0, 0.8)
      fillLight.position.set(-100, 100, -100)
      scene.add(fillLight)
      
      // 不设置场景背景，让高德地图底图显示
      // scene.background = null 表示透明
      scene.background = null
      
      // 添加鼠标点击事件
      const mapContainer = document.getElementById('mapContainer')
      if (mapContainer) {
        mapContainer.addEventListener('click', onMapClick)
      }
      
      // 包装 lngLatToVector3 以增强健壮性
      if (threeLayer.lngLatToVector3) {
      const originalLngLatToVector3 = threeLayer.lngLatToVector3.bind(threeLayer);
      threeLayer.lngLatToVector3 = (lngLatArr) => {
        if (!Array.isArray(lngLatArr)) {
          console.warn('[Map] lngLatToVector3 received non-array input:', lngLatArr);
          return []; // 返回空数组以避免后续错误
        }

        const validVectors = lngLatArr.map(lngLat => {
          const lng = lngLat.lng ?? lngLat[0];
          const lat = lngLat.lat ?? lngLat[1];

          if (typeof lng !== 'number' || typeof lat !== 'number' || !isFinite(lng) || !isFinite(lat)) {
            console.warn(`[Map] Invalid coordinate detected and skipped: [${lng}, ${lat}]`);
            return null; // 标记为无效
          }
          // 调用原始转换函数
          return originalLngLatToVector3([lng, lat]);
        }).filter(v => v !== null);
        
        return validVectors;
      };
      }

      setTimeout(() => {
        loadBuildings()
        loadAircrafts()
        loadAirspaces()
        loadLandingPoints()
        loadWarnings()
        loadPendingTodos()
        updateStatistics()
        loadTaskTypeStats()
        loadMonitorStats()
      }, 200)
    },
    onRender: () => {
      const zoom = map.getZoom()
      const now = Date.now()
      if (now - lastViewInfoUpdate > 300) {
        updateViewInfo()
        if (altitudeInfoVisible.value) updateCameraAltitude()
        lastViewInfoUpdate = now
      }
      
      // 动态调整飞行器大小
      if (aircraftGroup && aircraftGroup.children.length > 0) {
        const baseZoom = 16
        const baseScale = 5
        let dynamicScale
        
        if (zoom >= baseZoom) {
          dynamicScale = baseScale
        } else {
          const zoomDiff = baseZoom - zoom
          dynamicScale = baseScale * Math.pow(0.6, zoomDiff)
        }
        
        aircraftGroup.children.forEach(mesh => {
          mesh.scale.set(dynamicScale, dynamicScale, dynamicScale)
        })
      }
      
      updateAirspacePulseEffects()
      updateBuildingPulseEffects()

      if (renderer && scene && camera) {
        renderer.render(scene, camera)
      }
    }
  })
}

// ==================== 数据加载函数 ====================
// 计算两点之间的距离（Haversine公式，单位：米）
const calculateDistance = (lat1, lng1, lat2, lng2) => {
  const R = 6371000 // 地球半径（米）
  const φ1 = lat1 * Math.PI / 180
  const φ2 = lat2 * Math.PI / 180
  const Δφ = (lat2 - lat1) * Math.PI / 180
  const Δλ = (lng2 - lng1) * Math.PI / 180

  const a = Math.sin(Δφ / 2) * Math.sin(Δφ / 2) +
            Math.cos(φ1) * Math.cos(φ2) *
            Math.sin(Δλ / 2) * Math.sin(Δλ / 2)
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))

  return R * c
}

const updateAirspacePulseEffects = () => {
  if (!airspaceGroup) return
  const now = performance.now() / 1000
  const pulse = Math.sin(now * AIRSPACE_BREATH_SPEED) * 0.5 + 0.5
  const opacityFactor = AIRSPACE_BREATH_MIN_OPACITY + (AIRSPACE_BREATH_MAX_OPACITY - AIRSPACE_BREATH_MIN_OPACITY) * pulse

  airspaceGroup.traverse(obj => {
    if (!obj || (!obj.isMesh && !obj.isLine)) return
    if (!obj.userData?.isAirspaceGlow) return
    const mat = obj.material
    if (!mat || !('opacity' in mat)) return
    const baseOpacity = obj.userData.baseOpacity ?? (Number.isFinite(mat.opacity) ? mat.opacity : 0.45)
    obj.userData.baseOpacity = baseOpacity
    mat.opacity = Math.min(0.98, Math.max(0.12, baseOpacity * opacityFactor))

    const amp = obj.userData.glowScaleAmplitude ?? 0
    if (amp > 0) {
      const scalePulse = 1 + amp * pulse
      const sx = obj.userData.baseScaleX ?? obj.scale.x
      const sy = obj.userData.baseScaleY ?? obj.scale.y
      const sz = obj.userData.baseScaleZ ?? obj.scale.z
      obj.scale.set(sx * scalePulse, sy * scalePulse, sz)
    }
  })
}

const updateBuildingPulseEffects = () => {
  if (!buildingGroup) return
  const now = performance.now() / 1000
  const pulse = Math.sin(now * 2) * 0.5 + 0.5
  
  buildingGroup.traverse(obj => {
    if (!obj || !obj.isMesh) return
    if (!obj.userData?.isTopGlow) return
    
    const mat = obj.material
    if (!mat || !('opacity' in mat)) return
    
    mat.opacity = 0.3 + 0.4 * pulse
  })
}

const loadBuildings = async () => {
  if (USE_FRONTEND_BUILDING_LOADER) {
    // 前端加载模式
    if (geojsonData) {
      renderBuildings()
      return
    }

    loading.value = true
    loadingText.value = '正在加载建筑数据...'

    try {
      const response = await fetch('/11.geojson')
      const data = await response.json()
      geojsonData = data
      spatialIndex = buildSpatialIndex(data)
      loading.value = false

      // 预加载 5km 范围内的建筑到缓存
      if (map) {
        const center = map.getCenter()
        const initialBounds = calculateBoundsAroundPoint([center.lng, center.lat], CACHE_RADIUS_M)
        cachedBounds.value = initialBounds
        console.log('首次加载，预加载 5km 范围内的建筑...')
        await preloadBuildingsInBounds(initialBounds)
      }

      renderBuildings()
    } catch (err) {
      console.error('加载建筑数据失败:', err)
      loading.value = false
    }
  } else {
    // 后端API加载模式：直接调用 renderBuildings，它会从后端获取数据
    renderBuildings()
  }
}

const loadAircrafts = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')
    // 调用 /api/aircraft/realtime 接口获取实时位置数据
    const response = await fetch('/api/aircraft/realtime', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()

    if (result.code === 200 && result.data) {
      // 接口返回 { positions, normalAircraft, abnormalAircraft, totalCount, abnormalCount }
      const allPositions = result.data.positions || []
      const normalAircraft = result.data.normalAircraft || []
      const abnormalAircraft = result.data.abnormalAircraft || []

      // 仅展示 flightStatus=FLYING 的飞行器
      const flyingPositions = allPositions.filter(a => {
        const status = a.flightStatus || a.flight_status
        return status === 'FLYING'
      })

      // 更新飞行器状态监控列表
      flyingAircraftList.value = flyingPositions

      // 更新飞行中数量（从实时位置数据获取）
      flyingAircraftCount.value = flyingPositions.length

      renderAircrafts(flyingPositions, abnormalAircraft)
      // 只在路径显示模式下渲染实时轨迹
      if (showTrailMode.value) {
        renderRealtimeTrajectories([...normalAircraft, ...abnormalAircraft])
      }
      
      // 同时刷新监控统计数据（包含所有异常飞行器列表）
      // 注意：abnormalAircraftList 和 abnormalAircraftCount 由 loadMonitorStats 更新
      // 更新飞行器种类统计
      const typeMap = {}
      flyingPositions.forEach(a => {
        const type = a.aircraftType || a.aircraft_type || '其他'
        typeMap[type] = (typeMap[type] || 0) + 1
      })
      const total = flyingPositions.length || 1
      aircraftTypeStats.value = Object.keys(aircraftTypeConfig).filter(t => typeMap[t]).map(t => ({
        name: t,
        count: typeMap[t] || 0,
        pct: Math.round((typeMap[t] || 0) / total * 100),
        color: aircraftTypeConfig[t]?.color || '#8c8c8c'
      }))
      Object.keys(typeMap).filter(t => !aircraftTypeConfig[t]).forEach(t => {
        aircraftTypeStats.value.push({ name: t, count: typeMap[t], pct: Math.round(typeMap[t] / total * 100), color: '#8c8c8c' })
      })
      updateAircraftStatusPie()
    }
  } catch (err) {
    console.error('加载飞行器数据失败:', err)
  }
}

const loadAirspaces = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch('/api/airspace/list', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()

    if (result.code === 200 && result.data) {
      // 缓存所有空域数据
      allAirspacesData = result.data
      // 渲染当前视口范围内的空域
      renderAirspaces(result.data)
    } else {
      console.error('加载空域数据失败: 接口返回异常', result)
    }
  } catch (err) {
    console.error('加载空域数据失败:', err)
  }
}

const loadWarnings = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch('/api/auto-warnings/active', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()

    if (result.code === 200 && result.data) {
      // 自动预警类型映射
      const typeMap = {
        'NO_FLY_ZONE': 'NO_FLY',
        'UNREGISTERED': 'UNREGISTERED',
        'UNAUTHORIZED': 'UNAUTHORIZED',
        'WEATHER': 'WEATHER',
        'TRAFFIC_DENSITY': 'TRAFFIC',
        'PROXIMITY': 'PROXIMITY',
        'HIGH_SPEED': 'HIGH_SPEED',
        'ALTITUDE_ABNORMAL': 'ALTITUDE_ABNORMAL',
        'GEOFENCE_BREACH': 'GEOFENCE_BREACH',
        'ALTITUDE_VIOLATION': 'ALTITUDE_VIOLATION'
      }

      warningList.value = result.data.map(w => ({
        id: w.id,
        type: typeMap[w.warningType] || w.warningType,
        level: (w.warningLevel || 'MEDIUM')?.toLowerCase(),
        levelText: getWarningLevelText(w.warningLevel),
        title: w.warningTitle || getWarningTitle(w.warningType),
        detail: w.warningContent,
        time: formatTime(w.createTime),
        lat: w.locationLat,
        lng: w.locationLng,
        aircraftId: w.aircraftId,
        aircraftNo: w.aircraftNo,
        aircraftName: w.aircraftName
      }))
      activeWarningCount.value = warningList.value.filter(w => w.level === 'high' || w.level === 'critical').length
    } else {
      warningList.value = []
      activeWarningCount.value = 0
    }
  } catch (err) {
    console.error('加载预警数据失败:', err)
    warningList.value = []
    activeWarningCount.value = 0
  }
}

// 加载待办任务
const loadPendingTodos = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch('/api/aircraft/pending-todos', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()

    if (result.code === 200 && result.data) {
      pendingTasks.value = result.data.pendingTasks || []
      pendingTaskCount.value = result.data.pendingTaskCount || 0
      pendingAircrafts.value = result.data.pendingAircrafts || []
      pendingAircraftCount.value = result.data.pendingAircraftCount || 0
      pendingLandingPoints.value = result.data.pendingLandingPoints || []
      pendingLandingPointCount.value = result.data.pendingLandingPointCount || 0
      totalPendingCount.value = result.data.totalPendingCount || 0
    } else {
      // 模拟数据
      pendingTasks.value = [
        { id: 1, taskName: '深圳湾航拍任务', taskNo: 'TASK-2024-001', taskType: 'PHOTOGRAPHY', createTime: new Date(), type: 'TASK' },
        { id: 2, taskName: '福田区测绘作业', taskNo: 'TASK-2024-002', taskType: 'SURVEY', createTime: new Date(Date.now() - 3600000), type: 'TASK' }
      ]
      pendingTaskCount.value = 2
      pendingAircrafts.value = [
        { id: 1, aircraftName: '大疆御3Pro', aircraftNo: 'UAV-001', aircraftType: '多旋翼', createTime: new Date(), type: 'AIRCRAFT' }
      ]
      pendingAircraftCount.value = 1
      pendingLandingPoints.value = [
        { id: 1, pointName: '南山科技园起降点', pointType: 'TAKEOFF', address: '深圳市南山区', createTime: new Date(), type: 'LANDING_POINT' }
      ]
      pendingLandingPointCount.value = 1
      totalPendingCount.value = 4
    }
  } catch (err) {
    console.error('加载待办任务失败:', err)
    pendingTasks.value = []
    pendingAircrafts.value = []
    pendingLandingPoints.value = []
    totalPendingCount.value = 0
  }
}

// 跳转到任务审批
const goToTaskApproval = (task) => {
  router.push(`/admin/approvals?tab=plan&status=pending`)
}

// 跳转到飞行器审批
const goToAircraftApproval = (aircraft) => {
  router.push(`/admin/approvals?tab=aircraft&status=pending`)
}

// 跳转到起降地审批
const goToLandingPointApproval = (point) => {
  router.push(`/admin/landing-points?approvalStatus=PENDING`)
}

// 计算柱状图高度百分比
const getBarHeight = (value) => {
  const maxVal = Math.max(totalAircraftCount.value, expectedAircraftCount.value, actualAircraftCount.value, abnormalAircraftCount.value, 1)
  const percent = (value / maxVal) * 100
  return `${Math.max(percent, 5)}%`  // 最小5%高度
}

const updateStatistics = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch('/api/statistics/today', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()
    
    if (result.code === 200 && result.data) {
      todayFlightTime.value = Math.round((result.data.totalFlightTime || 0) / 60)
      todayFlightCount.value = result.data.flightCount || 0
    }
  } catch (err) {
    // 使用模拟数据
    todayFlightTime.value = 156
    todayFlightCount.value = 48
  }
}

// ==================== 渲染函数 ====================

const clearRealtimeTrajectories = () => {
  if (!realtimeTrajectoryGroup) return

  while (realtimeTrajectoryGroup.children.length > 0) {
    const line = realtimeTrajectoryGroup.children[0]
    realtimeTrajectoryGroup.remove(line)
    line.geometry?.dispose()
    // 缓存轨迹材质无需dispose（由_trajectoryMaterialCache统一管理）
  }
}

const parseRealtimeRoutePoints = (routePoints, fallbackAlt = 100) => {
  if (!routePoints) return []

  const points = []
  const regex = /\[\s*(-?\d+(?:\.\d+)?)\s*,\s*(-?\d+(?:\.\d+)?)(?:\s*,\s*(-?\d+(?:\.\d+)?))?\s*\]/g
  let match

  while ((match = regex.exec(routePoints)) !== null) {
    points.push({
      lng: Number(match[1]),
      lat: Number(match[2]),
      alt: match[3] !== undefined ? Number(match[3]) : fallbackAlt
    })
  }

  return points
}

const renderRealtimeTrajectories = (aircrafts = []) => {
  if (!threeLayer || !realtimeTrajectoryGroup) return

  clearRealtimeTrajectories()

  const abnormalIds = new Set(abnormalAircraftList.value.map(a => a.id))

  aircrafts.forEach(aircraft => {
    const routePointsText = aircraft.realRoutePoints || aircraft.real_route_points
    if (!routePointsText) return

    const fallbackAlt = aircraft.locationAltitude || aircraft.location_altitude || 100
    const points = parseRealtimeRoutePoints(routePointsText, fallbackAlt)
    if (points.length === 0) return

    const currentLng = aircraft.locationLng || aircraft.location_lng
    const currentLat = aircraft.locationLat || aircraft.location_lat
    const currentAlt = aircraft.locationAltitude || aircraft.location_altitude || fallbackAlt

    if (currentLng && currentLat) {
      const lastPoint = points[points.length - 1]
      const sameAsLast = lastPoint
        && Math.abs(lastPoint.lng - Number(currentLng)) < 1e-7
        && Math.abs(lastPoint.lat - Number(currentLat)) < 1e-7
        && Math.abs((lastPoint.alt || currentAlt) - Number(currentAlt)) < 1
      if (!sameAsLast) {
        points.push({ lng: Number(currentLng), lat: Number(currentLat), alt: Number(currentAlt) })
      }
    }

    if (points.length < 2) return

    const positions = []
    points.forEach(point => {
      let position
      if (threeLayer.coordinateToVector3) {
        position = threeLayer.coordinateToVector3([point.lng, point.lat], point.alt)
      } else if (threeLayer.customCoords?.lngLatToCoord) {
        const coord = threeLayer.customCoords.lngLatToCoord([point.lng, point.lat])
        position = new THREE.Vector3(coord[0], coord[1], point.alt)
      }
      if (position) {
        positions.push(position)
      }
    })

    if (positions.length < 2) return

    const aircraftId = aircraft.aircraftId || aircraft.id
    const isAbnormal = abnormalIds.has(aircraftId)

    const mesh = createTrajectoryTubeMesh(positions, {
      color: isAbnormal ? 0xff4d4f : 0x40a9ff,
      opacity: TRAJECTORY_TUBE_OPACITY_REALTIME,
      radius: isAbnormal ? 5 : 4,
      depthTest: true,
      depthWrite: false
    })
    if (!mesh) return
    mesh.userData.isRealtimeTrajectory = true
    mesh.userData.aircraftId = aircraftId
    realtimeTrajectoryGroup.add(mesh)
  })

  if (threeLayer) {
    threeLayer.needsUpdate = true
  }
}

const renderAircrafts = (aircrafts, abnormalAircraftList = []) => {
  if (!threeLayer || !aircraftGroup || !map) return

  // 构建异常飞行器ID集合
  const abnormalIds = new Set(abnormalAircraftList.map(a => a.id))
  const abnormalMap = new Map(abnormalAircraftList.map(a => [a.id, a]))

  // 收集当前有效的飞行器ID
  const activeAircraftIds = new Set()
  let maxAlt = 0
  let maxSpd = 0
  let onlineCount = 0

  // 第一步：遍历数据，复用已有mesh或创建新mesh
  aircrafts.forEach(aircraft => {
    const flightStatus = aircraft.flightStatus || aircraft.flight_status
    if (flightStatus !== 'FLYING') return

    let lng, lat, height
    lng = aircraft.locationLng || aircraft.location_lng
    lat = aircraft.locationLat || aircraft.location_lat
    height = aircraft.locationAltitude || aircraft.location_altitude || 100

    if (!lng || !lat) return

    const speed = aircraft.currentSpeed || aircraft.current_speed || 0
    if (height > maxAlt) maxAlt = height
    if (speed > maxSpd) maxSpd = speed
    onlineCount++

    let position
    try {
      if (threeLayer.coordinateToVector3) {
        position = threeLayer.coordinateToVector3([lng, lat], height)
      } else if (threeLayer.customCoords?.lngLatToCoord) {
        const coord = threeLayer.customCoords.lngLatToCoord([lng, lat])
        position = new THREE.Vector3(coord[0], coord[1], height)
      }
    } catch (err) {
      return
    }
    if (!position) return

    const aircraftId = aircraft.aircraftId || aircraft.id
    const isAbnormal = abnormalIds.has(aircraftId)
    const abnormalInfo = abnormalMap.get(aircraftId)
    activeAircraftIds.add(aircraftId)

    const hasWarning = warningList.value.some(w => w.aircraftId === aircraftId && (w.level === 'high' || w.level === 'critical'))

    const existing = aircraftMeshes.get(aircraftId)

    if (existing) {
      // ✅ 复用已有mesh：只更新位置和外观，不销毁不重建
      const mesh = existing.mesh
      mesh.position.copy(position)
      updateAircraftMeshAppearance(mesh, isAbnormal, hasWarning)
      mesh.userData.isAbnormal = isAbnormal
      mesh.userData.hasWarning = hasWarning
      if (isAbnormal && abnormalInfo) {
        mesh.userData.anomalyType = abnormalInfo.anomalyType
        mesh.userData.anomalyDescription = abnormalInfo.anomalyDescription
      }
      existing.data = aircraft
    } else {
      // ✅ 新飞行器：创建mesh
      const mesh = createAircraftMesh(aircraft, height, isAbnormal)
      mesh.position.copy(position)
      mesh.scale.set(1, 1, 1)
      mesh.userData.aircraftId = aircraftId
      mesh.userData.isAbnormal = isAbnormal
      if (isAbnormal && abnormalInfo) {
        mesh.userData.anomalyType = abnormalInfo.anomalyType
        mesh.userData.anomalyDescription = abnormalInfo.anomalyDescription
      }
      if (hasWarning) {
        mesh.userData.hasWarning = true
      }

      aircraftGroup.add(mesh)
      aircraftMeshes.set(aircraftId, { mesh, data: aircraft })
    }
  })

  // 第二步：差量移除已不存在的飞行器（只删不再飞行的）
  const toRemove = []
  aircraftMeshes.forEach((entry, id) => {
    if (!activeAircraftIds.has(id)) {
      toRemove.push(id)
    }
  })
  toRemove.forEach(id => {
    const entry = aircraftMeshes.get(id)
    if (entry) {
      aircraftGroup.remove(entry.mesh)
      // 共享几何体和缓存材质无需dispose
      aircraftMeshes.delete(id)
    }
  })

  actualAircraftCount.value = onlineCount
  maxAltitude.value = maxAlt
  maxSpeed.value = maxSpd.toFixed(1)
  layerList.value.find(l => l.id === 'aircraft').count = onlineCount
  
  if (threeLayer) {
    threeLayer.needsUpdate = true
  }
}

// 渲染飞行轨迹
const renderTrajectory = (routePoints, aircraftId) => {
  if (!threeLayer || !aircraftGroup || !map) return
  
  try {
    const points = routePoints.split('],[')
    const positions = []
    
    points.forEach((pointStr, index) => {
      const cleanPoint = pointStr.replace(/\[|\]/g, '').trim()
      const coords = cleanPoint.split(',')
      if (coords.length >= 2) {
        const lng = parseFloat(coords[0])
        const lat = parseFloat(coords[1])
        const alt = coords.length >= 3 ? parseInt(coords[2]) : 100
        
        let position
        if (threeLayer.coordinateToVector3) {
          position = threeLayer.coordinateToVector3([lng, lat], alt)
        } else if (threeLayer.customCoords?.lngLatToCoord) {
          const coord = threeLayer.customCoords.lngLatToCoord([lng, lat])
          position = new THREE.Vector3(coord[0], coord[1], alt)
        }
        
        if (position) positions.push(position)
      }
    })
    
    if (positions.length >= 2) {
      const mesh = createTrajectoryTubeMesh(positions, {
        color: 0x00ff00,
        opacity: TRAJECTORY_TUBE_OPACITY_NORMAL,
        radius: 4,
        depthTest: true,
        depthWrite: false
      })
      if (!mesh) return
      mesh.userData.isTrajectory = true
      mesh.userData.aircraftId = aircraftId
      aircraftGroup.add(mesh)
    }
  } catch (err) {
    console.error('渲染轨迹失败:', err)
  }
}

const renderAirspaces = (airspaces) => {
  if (!threeLayer || !airspaceGroup || !map) return

  while (airspaceGroup.children.length > 0) {
    const mesh = airspaceGroup.children[0]
    airspaceGroup.remove(mesh)
    mesh.geometry?.dispose()
    mesh.material?.dispose()
  }

  // 获取地图中心点
  const mapCenter = map.getCenter()
  if (!mapCenter) return

  console.log('[renderAirspaces] 地图中心点:', mapCenter, '空域总数:', airspaces.length)
  // 打印第一个空域的完整数据结构
  if (airspaces.length > 0) {
    console.log('[renderAirspaces] 第一个空域完整数据:', airspaces[0])
  }

  let noFlyCount = 0
  let restrictedCount = 0
  let taskCount = 0

  airspaces.forEach((airspace, index) => {
    // 获取空域中心点
    let airspaceCenter = null
    if (airspace.circleCenter || airspace.circle_center) {
      const centerText = airspace.circleCenter || airspace.circle_center
      const parts = centerText.split(',').map(v => Number(v.trim()))
      if (parts.length >= 2 && Number.isFinite(parts[0]) && Number.isFinite(parts[1])) {
        airspaceCenter = { lng: parts[0], lat: parts[1] }
      }
    }

    // 如果没有圆形中心点，尝试从多边形边界计算中心
    if (!airspaceCenter) {
      const polygonValue = airspace.boundaryPolygon ?? airspace.boundary_polygon ?? airspace.coordinates
      if (polygonValue) {
        let coordinates = []
        if (typeof polygonValue === 'string') {
          try {
            const polygon = JSON.parse(polygonValue)
            if (polygon?.type === 'Polygon' && Array.isArray(polygon.coordinates)) {
              coordinates = polygon.coordinates[0] || []
            } else if (polygon?.type === 'MultiPolygon' && Array.isArray(polygon.coordinates)) {
              coordinates = polygon.coordinates?.[0]?.[0] || []
            } else if (Array.isArray(polygon)) {
              coordinates = polygon
            }
          } catch (e) {
            console.error(`[renderAirspaces] 空域 ${index} 多边形解析失败:`, e)
          }
        } else if (Array.isArray(polygonValue)) {
          coordinates = polygonValue
        }
        if (coordinates.length > 0) {
          const sumLng = coordinates.reduce((sum, p) => {
            // 支持两种格式: [lng, lat] 和 {lng, lat}
            if (Array.isArray(p)) {
              return sum + Number(p[0])
            } else if (p && typeof p === 'object') {
              return sum + Number(p.lng)
            }
            return sum
          }, 0)
          const sumLat = coordinates.reduce((sum, p) => {
            // 支持两种格式: [lng, lat] 和 {lng, lat}
            if (Array.isArray(p)) {
              return sum + Number(p[1])
            } else if (p && typeof p === 'object') {
              return sum + Number(p.lat)
            }
            return sum
          }, 0)
          airspaceCenter = {
            lng: sumLng / coordinates.length,
            lat: sumLat / coordinates.length
          }
        }
      }
    }

    // 如果没有中心点，跳过此空域
    if (!airspaceCenter) return

    // 计算距离，只渲染5km以内的空域
    const distance = calculateDistance(mapCenter.lat, mapCenter.lng, airspaceCenter.lat, airspaceCenter.lng)

    // 检查距离是否有效(非NaN)
    if (!Number.isFinite(distance)) {
      return
    }

    if (distance > 5000) {
      return
    }

    const mesh = createAirspaceMesh(airspace)
      if (mesh) {
        airspaceGroup.add(mesh)
        const type = airspace.airspaceType || airspace.airspace_type
        if (type === 'PROHIBITED') noFlyCount++
        else if (type === 'RESTRICTED') restrictedCount++
        else if (type === 'OPEN') taskCount++
      } else {
        console.warn(`[renderAirspaces] 空域 ${index} (${airspace.airspaceName || airspace.airspace_name}) 渲染失败`)
    }
  })

  console.log('[renderAirspaces] 渲染完成 - 禁飞区:', noFlyCount, '限制区:', restrictedCount, '任务区:', taskCount)

  layerList.value.find(l => l.id === 'noFlyZone').count = noFlyCount
  layerList.value.find(l => l.id === 'restricted').count = restrictedCount
  layerList.value.find(l => l.id === 'taskArea').count = taskCount

  if (threeLayer) {
    threeLayer.needsUpdate = true
  }
}

// 根据地图当前视口重新渲染空域(带防抖)
const scheduleRenderAirspaces = () => {
  if (!allAirspacesData || allAirspacesData.length === 0) return

  // 清除之前的定时器
  if (airspaceRenderTimer) {
    clearTimeout(airspaceRenderTimer)
  }

  // 设置防抖定时器(500ms)
  airspaceRenderTimer = setTimeout(() => {
    renderAirspaces(allAirspacesData)
  }, 500)
}

const normalizeAirspaceCircleData = (airspace) => {
  const centerText = airspace.circleCenter || airspace.circle_center
  let center = null
  let radius = Number(airspace.circleRadius || airspace.circle_radius || airspace.radius)

  if (typeof centerText === 'string') {
    const parts = centerText.split(',').map(v => Number(v.trim()))
    if (parts.length >= 2 && Number.isFinite(parts[0]) && Number.isFinite(parts[1])) {
      center = { lng: parts[0], lat: parts[1] }
    }
  } else if (Array.isArray(centerText) && centerText.length >= 2) {
    const lng = Number(centerText[0])
    const lat = Number(centerText[1])
    if (Number.isFinite(lng) && Number.isFinite(lat)) {
      center = { lng, lat }
    }
  } else if (centerText && typeof centerText === 'object') {
    const lng = Number(centerText.lng ?? centerText.longitude)
    const lat = Number(centerText.lat ?? centerText.latitude)
    if (Number.isFinite(lng) && Number.isFinite(lat)) {
      center = { lng, lat }
    }
  }

  if (!center && airspace.centerPoint && typeof airspace.centerPoint === 'object') {
    const lng = Number(airspace.centerPoint.lng ?? airspace.centerPoint.longitude)
    const lat = Number(airspace.centerPoint.lat ?? airspace.centerPoint.latitude)
    if (Number.isFinite(lng) && Number.isFinite(lat)) {
      center = { lng, lat }
    }
  }

  if (!center || !Number.isFinite(radius) || radius <= 0) return null
  return { center, radius }
}

const normalizeAirspacePolygonData = (airspace) => {
  const polygonValue = airspace.boundaryPolygon ?? airspace.boundary_polygon ?? airspace.coordinates
  if (!polygonValue) return null

  let polygon = polygonValue
  if (typeof polygonValue === 'string') {
    try {
      polygon = JSON.parse(polygonValue)
    } catch {
      return null
    }
  }

  let coordinates = []
  if (polygon?.type === 'Polygon' && Array.isArray(polygon.coordinates)) {
    coordinates = polygon.coordinates[0] || []
  } else if (polygon?.type === 'MultiPolygon' && Array.isArray(polygon.coordinates)) {
    coordinates = polygon.coordinates?.[0]?.[0] || []
  } else if (Array.isArray(polygon)) {
    coordinates = polygon
  }

  const normalized = coordinates
    .map(point => {
      if (Array.isArray(point) && point.length >= 2) {
        const lng = Number(point[0])
        const lat = Number(point[1])
        return Number.isFinite(lng) && Number.isFinite(lat) ? [lng, lat] : null
      }
      if (point && typeof point === 'object') {
        const lng = Number(point.lng ?? point.longitude)
        const lat = Number(point.lat ?? point.latitude)
        return Number.isFinite(lng) && Number.isFinite(lat) ? [lng, lat] : null
      }
      return null
    })
    .filter(Boolean)

  return normalized.length >= 3 ? normalized : null
}

const resolveAirspaceGeometry = (airspace) => {
  const shapeType = String(airspace.shapeType || airspace.shape_type || '').toUpperCase()
  const circleData = normalizeAirspaceCircleData(airspace)
  const polygonData = normalizeAirspacePolygonData(airspace)

  if (shapeType === 'POLYGON' && polygonData) return { kind: 'POLYGON', polygon: polygonData }
  if (shapeType === 'CIRCLE' && circleData) return { kind: 'CIRCLE', ...circleData }
  if (polygonData) return { kind: 'POLYGON', polygon: polygonData }
  if (circleData) return { kind: 'CIRCLE', ...circleData }
  return null
}

// ==================== 空域3D文字标签Sprite ====================
const airspaceLabelSprites = new Map()
const AIRSPACE_LABEL_HEIGHT_OFFSET = 40

const getAirspaceTypeLabel = (type) => {
  const map = { PROHIBITED: '禁飞区', RESTRICTED: '限制区', CONTROLLED: '管制区', OPEN: '开放区' }
  return map[type] || '空域'
}

const getAirspaceTypeColorHex = (type) => {
  const map = { PROHIBITED: '#ff4d4f', RESTRICTED: '#faad14', CONTROLLED: '#1890ff', OPEN: '#52c41a' }
  return map[type] || '#9ca3af'
}

const createAirspaceLabelSprite = (text, type) => {
  const colorHex = getAirspaceTypeColorHex(type)
  const typeLabel = getAirspaceTypeLabel(type)

  const canvas = document.createElement('canvas')
  const ctx = canvas.getContext('2d')
  const fontSize = 26
  const typeFontSize = 16
  const paddingX = 16
  const paddingTop = 10
  const paddingBottom = 10
  const lineGap = 4
  const leftBarW = 4

  const cr = parseInt(colorHex.slice(1, 3), 16)
  const cg = parseInt(colorHex.slice(3, 5), 16)
  const cb = parseInt(colorHex.slice(5, 7), 16)

  // 测量文本
  ctx.font = `bold ${fontSize}px "Microsoft YaHei", "PingFang SC", sans-serif`
  const nameWidth = ctx.measureText(text).width
  ctx.font = `600 ${typeFontSize}px "Microsoft YaHei", "PingFang SC", sans-serif`
  const typeWidth = ctx.measureText(typeLabel).width

  const contentWidth = Math.max(nameWidth, typeWidth)
  const totalWidth = leftBarW + contentWidth + paddingX * 2
  const totalHeight = paddingTop + fontSize + lineGap + typeFontSize + paddingBottom

  const dpr = 3
  canvas.width = (totalWidth + 2) * dpr
  canvas.height = (totalHeight + 10) * dpr
  ctx.scale(dpr, dpr)

  const ox = 1
  const oy = 1

  // 外发光
  ctx.shadowColor = `rgba(${cr}, ${cg}, ${cb}, 0.35)`
  ctx.shadowBlur = 16

  // 深色毛玻璃背景
  const radius = 8
  ctx.fillStyle = 'rgba(8, 24, 48, 0.82)'
  roundRect(ctx, ox, oy, totalWidth, totalHeight, radius)
  ctx.fill()

  ctx.shadowColor = 'transparent'
  ctx.shadowBlur = 0

  // 顶部渐变亮线
  const grad = ctx.createLinearGradient(ox, oy, ox + totalWidth, oy)
  grad.addColorStop(0, `rgba(${cr}, ${cg}, ${cb}, 0.0)`)
  grad.addColorStop(0.3, `rgba(${cr}, ${cg}, ${cb}, 0.7)`)
  grad.addColorStop(0.7, `rgba(${cr}, ${cg}, ${cb}, 0.7)`)
  grad.addColorStop(1, `rgba(${cr}, ${cg}, ${cb}, 0.0)`)
  ctx.fillStyle = grad
  ctx.fillRect(ox + radius, oy, totalWidth - radius * 2, 1.5)

  // 左侧色条
  const barGrad = ctx.createLinearGradient(ox, oy, ox, oy + totalHeight)
  barGrad.addColorStop(0, `rgba(${cr}, ${cg}, ${cb}, 1.0)`)
  barGrad.addColorStop(1, `rgba(${cr}, ${cg}, ${cb}, 0.3)`)
  ctx.fillStyle = barGrad
  roundRectLeft(ctx, ox, oy, leftBarW, totalHeight, radius)
  ctx.fill()

  // 边框
  ctx.strokeStyle = `rgba(${cr}, ${cg}, ${cb}, 0.4)`
  ctx.lineWidth = 1
  roundRect(ctx, ox, oy, totalWidth, totalHeight, radius)
  ctx.stroke()

  // 名称文字（主标题）
  const textX = ox + leftBarW + paddingX
  ctx.font = `bold ${fontSize}px "Microsoft YaHei", "PingFang SC", sans-serif`
  ctx.fillStyle = 'rgba(255, 255, 255, 0.95)'
  ctx.textBaseline = 'top'
  ctx.fillText(text, textX, oy + paddingTop)

  // 类型标签（带背景小胶囊）
  const typeY = oy + paddingTop + fontSize + lineGap
  ctx.font = `600 ${typeFontSize}px "Microsoft YaHei", "PingFang SC", sans-serif`
  const tagPadX = 8
  const tagPadY = 3
  const tagW = typeWidth + tagPadX * 2
  const tagH = typeFontSize + tagPadY * 2
  const tagR = 3

  ctx.fillStyle = `rgba(${cr}, ${cg}, ${cb}, 0.2)`
  roundRect(ctx, textX, typeY - tagPadY, tagW, tagH, tagR)
  ctx.fill()
  ctx.strokeStyle = `rgba(${cr}, ${cg}, ${cb}, 0.5)`
  ctx.lineWidth = 0.8
  roundRect(ctx, textX, typeY - tagPadY, tagW, tagH, tagR)
  ctx.stroke()

  ctx.fillStyle = `rgba(${cr}, ${cg}, ${cb}, 0.95)`
  ctx.textBaseline = 'top'
  ctx.fillText(typeLabel, textX + tagPadX, typeY)

  // 底部指示箭头（细线 + 小三角）
  const arrowX = ox + totalWidth / 2
  const arrowBaseY = oy + totalHeight
  ctx.strokeStyle = `rgba(${cr}, ${cg}, ${cb}, 0.5)`
  ctx.lineWidth = 1.5
  ctx.beginPath()
  ctx.moveTo(arrowX, arrowBaseY)
  ctx.lineTo(arrowX, arrowBaseY + 6)
  ctx.stroke()

  ctx.fillStyle = `rgba(${cr}, ${cg}, ${cb}, 0.7)`
  ctx.beginPath()
  ctx.moveTo(arrowX - 4, arrowBaseY + 6)
  ctx.lineTo(arrowX + 4, arrowBaseY + 6)
  ctx.lineTo(arrowX, arrowBaseY + 10)
  ctx.closePath()
  ctx.fill()

  const texture = new THREE.CanvasTexture(canvas)
  texture.minFilter = THREE.LinearFilter
  texture.magFilter = THREE.LinearFilter

  const spriteMaterial = new THREE.SpriteMaterial({
    map: texture,
    transparent: true,
    depthTest: false,
    depthWrite: false
  })

  const sprite = new THREE.Sprite(spriteMaterial)
  const scale = 0.6
  sprite.scale.set((totalWidth + 2) * scale, (totalHeight + 10) * scale, 1)
  sprite.renderOrder = 999
  sprite.userData.isAirspaceLabel = true
  return sprite
}

// Canvas 圆角矩形辅助
const roundRect = (ctx, x, y, w, h, r) => {
  r = Math.min(r, w / 2, h / 2)
  ctx.beginPath()
  ctx.moveTo(x + r, y)
  ctx.lineTo(x + w - r, y)
  ctx.quadraticCurveTo(x + w, y, x + w, y + r)
  ctx.lineTo(x + w, y + h - r)
  ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h)
  ctx.lineTo(x + r, y + h)
  ctx.quadraticCurveTo(x, y + h, x, y + h - r)
  ctx.lineTo(x, y + r)
  ctx.quadraticCurveTo(x, y, x + r, y)
  ctx.closePath()
}

// Canvas 左侧圆角矩形（左侧有圆角，右侧直角）
const roundRectLeft = (ctx, x, y, w, h, r) => {
  r = Math.min(r, h / 2)
  ctx.beginPath()
  ctx.moveTo(x + r, y)
  ctx.lineTo(x + w, y)
  ctx.lineTo(x + w, y + h)
  ctx.lineTo(x + r, y + h)
  ctx.quadraticCurveTo(x, y + h, x, y + h - r)
  ctx.lineTo(x, y + r)
  ctx.quadraticCurveTo(x, y, x + r, y)
  ctx.closePath()
}

const createAirspaceMesh = (airspace) => {
  if (!threeLayer || !threeLayer.customCoords) return null

  const type = airspace.airspaceType || airspace.airspace_type
  const minAlt = airspace.minAltitude || airspace.min_altitude || 0
  const maxAlt = airspace.maxAltitude || airspace.max_altitude || 500

  // 确保最小厚度至少为50米，太薄的空域难以点击
  let height = maxAlt - minAlt
  if (height < 50) {
    height = 50
  }
  
  let color
  switch (type) {
    case 'PROHIBITED': color = 0xff4d4f; break
    case 'RESTRICTED': color = 0xfaad14; break
    case 'CONTROLLED': color = 0x1890ff; break
    default: color = 0x52c41a
  }
  
  const group = new THREE.Group()
  group.userData.type = type
  group.userData.isAirspace = true
  group.userData.airspaceData = airspace
  const geometryData = resolveAirspaceGeometry(airspace)
  if (!geometryData) {
    console.warn('[createAirspaceMesh] 无法识别空域几何数据:', airspace?.id, airspace?.airspaceName || airspace?.airspace_name)
    return null
  }

  // 材质 - 半透明（允许点击）
  const material = new THREE.MeshBasicMaterial({
    color: color,
    transparent: true,
    opacity: 0.34,
    side: THREE.DoubleSide,
    depthWrite: true
  })

  // 点击检测材质（透明度0，但可以点击）
  const hitMaterial = new THREE.MeshBasicMaterial({
    color: color,
    transparent: true,
    opacity: 0,
    side: THREE.DoubleSide,
    depthWrite: false
  })

  const markGlow = (obj, baseOpacity = 0.5, scaleAmp = 0) => {
    obj.userData.isAirspaceGlow = true
    obj.userData.baseOpacity = baseOpacity
    obj.userData.glowScaleAmplitude = scaleAmp
    obj.userData.baseScaleX = obj.scale.x
    obj.userData.baseScaleY = obj.scale.y
    obj.userData.baseScaleZ = obj.scale.z
  }
  
  // 处理圆形空域
  if (geometryData.kind === 'CIRCLE') {
    const lng = geometryData.center.lng
    const lat = geometryData.center.lat
    const radius = geometryData.radius

    let centerX, centerY
    const coord = threeLayer.customCoords.lngLatToCoord([lng, lat])
    centerX = coord[0]
    centerY = coord[1]

    // 使用ExtrudeGeometry创建圆盘，然后沿Z轴挤压
    const shape = new THREE.Shape()
    shape.absarc(0, 0, radius, 0, Math.PI * 2, false)

    const geometry = new THREE.ExtrudeGeometry(shape, {
      depth: height,
      bevelEnabled: false
    })
    const mesh = new THREE.Mesh(geometry, material)
    mesh.position.set(centerX, centerY, minAlt)
    group.add(mesh)

    // 添加一个更大的透明mesh用于点击检测
    const hitShape = new THREE.Shape()
    hitShape.absarc(0, 0, radius * 1.2, 0, Math.PI * 2, false)
    const hitGeometry = new THREE.ExtrudeGeometry(hitShape, {
      depth: height * 1.1,
      bevelEnabled: false
    })
    const hitMesh = new THREE.Mesh(hitGeometry, hitMaterial)
    hitMesh.userData.isAirspaceHit = true
    hitMesh.position.set(centerX, centerY, minAlt - (height * 0.05))
    hitMesh.visible = true  // 虽然完全透明，但需要visible=true才能响应点击
    group.add(hitMesh)

    const baseGlowRing = new THREE.Mesh(
      new THREE.RingGeometry(radius * 1.02, radius * 1.28, 128),
      new THREE.MeshBasicMaterial({
        color,
        transparent: true,
        opacity: 0.56,
        side: THREE.DoubleSide,
        depthWrite: false,
        blending: THREE.AdditiveBlending
      })
    )
    baseGlowRing.position.set(centerX, centerY, minAlt + 1.5)
    baseGlowRing.renderOrder = 997
    markGlow(baseGlowRing, 0.56, 0.08)
    group.add(baseGlowRing)

    const baseGlowSurface = new THREE.Mesh(
      new THREE.CircleGeometry(radius * 1.16, 128),
      new THREE.MeshBasicMaterial({
        color,
        transparent: true,
        opacity: 0.12,
        side: THREE.DoubleSide,
        depthWrite: false,
        blending: THREE.AdditiveBlending
      })
    )
    baseGlowSurface.position.set(centerX, centerY, minAlt + 1)
    baseGlowSurface.renderOrder = 996
    markGlow(baseGlowSurface, 0.12, 0.05)
    group.add(baseGlowSurface)

    // 空域名称标签
    const name = airspace.airspaceName || airspace.airspace_name || getAirspaceTypeLabel(type)
    const labelSprite = createAirspaceLabelSprite(name, type)
    labelSprite.position.set(centerX, centerY, minAlt + height + AIRSPACE_LABEL_HEIGHT_OFFSET)
    group.add(labelSprite)

    return group
  }
  
  // 处理多边形空域
  if (geometryData.kind === 'POLYGON') {
    try {
      // 直接使用 resolveAirspaceGeometry 已归一化的 [lng, lat] 坐标
      const coordinates = geometryData.polygon

      if (!coordinates || coordinates.length < 3) {
        console.warn('[createAirspaceMesh] 坐标点数量不足:', coordinates?.length)
        return null
      }

      // 转换坐标到平面坐标（已经是 [lng, lat] 格式）
      const coords = coordinates.map(p => {
        const coord = threeLayer.customCoords.lngLatToCoord([p[0], p[1]])
        return new THREE.Vector2(coord[0], coord[1])
      })

      // 计算多边形中心点，用于创建相对坐标
      let sumX = 0, sumY = 0
      coords.forEach(c => {
        sumX += c.x
        sumY += c.y
      })
      const centerX = sumX / coords.length
      const centerY = sumY / coords.length

      // 创建Shape，使用相对于中心的坐标
      const shape = new THREE.Shape()
      coords.forEach((c, i) => {
        const localX = c.x - centerX
        const localY = c.y - centerY
        if (i === 0) shape.moveTo(localX, localY)
        else shape.lineTo(localX, localY)
      })
      shape.closePath()

      // 使用ExtrudeGeometry创建3D几何体，depth沿Z轴（高度方向）
      const extrudeSettings = {
        depth: height,
        bevelEnabled: false,
        curveSegments: 1
      }
      const geometry = new THREE.ExtrudeGeometry(shape, extrudeSettings)

      // 将几何体移动到正确位置（不需要旋转）
      // ExtrudeGeometry默认在XY平面，沿Z轴挤压
      const mesh = new THREE.Mesh(geometry, material)
      mesh.position.set(centerX, centerY, minAlt)
      group.add(mesh)

      // 添加一个更大的透明mesh用于点击检测
      const hitShape = new THREE.Shape()
      coords.forEach((c, i) => {
        const localX = c.x - centerX
        const localY = c.y - centerY
        if (i === 0) hitShape.moveTo(localX, localY)
        else hitShape.lineTo(localX, localY)
      })
      hitShape.closePath()

      const hitExtrudeSettings = {
        depth: height * 1.1,
        bevelEnabled: false,
        curveSegments: 1
      }
      const hitGeometry = new THREE.ExtrudeGeometry(hitShape, hitExtrudeSettings)
      const hitMesh = new THREE.Mesh(hitGeometry, hitMaterial)
      hitMesh.userData.isAirspaceHit = true
      hitMesh.position.set(centerX, centerY, minAlt - (height * 0.05))
      hitMesh.visible = true
      group.add(hitMesh)

      const outlinePoints = shape
        .getPoints(Math.min(180, Math.max(48, coords.length * 5)))
        .map(p => new THREE.Vector3(p.x, p.y, 0))

      const baseGlowOutline = new THREE.LineLoop(
        new THREE.BufferGeometry().setFromPoints(outlinePoints),
        new THREE.LineBasicMaterial({
          color,
          transparent: true,
          opacity: 0.62,
          depthWrite: false,
          blending: THREE.AdditiveBlending
        })
      )
      baseGlowOutline.position.set(centerX, centerY, minAlt + 2)
      baseGlowOutline.renderOrder = 997
      markGlow(baseGlowOutline, 0.62, 0.07)
      group.add(baseGlowOutline)

      const glowOutline = new THREE.LineLoop(
        new THREE.BufferGeometry().setFromPoints(outlinePoints),
        new THREE.LineBasicMaterial({
          color,
          transparent: true,
          opacity: 0.46,
          depthWrite: false,
          blending: THREE.AdditiveBlending
        })
      )
      glowOutline.position.set(centerX, centerY, minAlt + 2)
      glowOutline.scale.set(1.035, 1.035, 1)
      glowOutline.renderOrder = 997
      markGlow(glowOutline, 0.46, 0.05)
      group.add(glowOutline)

      const baseGlowSurface = new THREE.Mesh(
        new THREE.ShapeGeometry(shape),
        new THREE.MeshBasicMaterial({
          color,
          transparent: true,
          opacity: 0.14,
          side: THREE.DoubleSide,
          depthWrite: false,
          blending: THREE.AdditiveBlending
        })
      )
      baseGlowSurface.position.set(centerX, centerY, minAlt + 1)
      baseGlowSurface.scale.set(1.08, 1.08, 1)
      baseGlowSurface.renderOrder = 996
      markGlow(baseGlowSurface, 0.14, 0.04)
      group.add(baseGlowSurface)

      // 空域名称标签
      const name = airspace.airspaceName || airspace.airspace_name || getAirspaceTypeLabel(type)
      const labelSprite = createAirspaceLabelSprite(name, type)
      labelSprite.position.set(centerX, centerY, minAlt + height + AIRSPACE_LABEL_HEIGHT_OFFSET)
      group.add(labelSprite)

      return group
    } catch (err) {
      console.error('[createAirspaceMesh] 解析空域多边形失败:', err)
      return null
    }
  }

  console.warn('[createAirspaceMesh] 既不是圆形也不是多边形，返回null')
  return null
}

// ==================== 起降点3D渲染 ====================

const loadLandingPoints = async () => {
  try {
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch('/api/landing-points/list', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()

    if (result.code === 200 && result.data) {
      renderLandingPoints(result.data)
    } else {
      console.error('加载起降点数据失败: 接口返回异常', result)
    }
  } catch (err) {
    console.error('加载起降点数据失败:', err)
  }
}

const renderLandingPoints = (points) => {
  if (!threeLayer || !landingPointGroup || !map) return

  // 清空已有起降点
  while (landingPointGroup.children.length > 0) {
    const mesh = landingPointGroup.children[0]
    landingPointGroup.remove(mesh)
    mesh.geometry?.dispose()
    mesh.material?.dispose()
  }

  // 获取地图中心点
  const mapCenter = map.getCenter()
  if (!mapCenter) return

  let visibleCount = 0

  points.forEach((point) => {
    const lng = Number(point.longitude ?? point.lng)
    const lat = Number(point.latitude ?? point.lat)
    if (!Number.isFinite(lng) || !Number.isFinite(lat)) return

    // 计算距离，只渲染5km以内的起降点
    const distance = calculateDistance(mapCenter.lat, mapCenter.lng, lat, lng)
    if (distance > 5000) return

    const marker = createLandingPointMarker(point, lng, lat)
    if (marker) {
      landingPointGroup.add(marker)
      visibleCount++
    }
  })

  layerList.value.find(l => l.id === 'landingPoint').count = visibleCount

  if (threeLayer) {
    threeLayer.needsUpdate = true
  }
}

const createLandingPointMarker = (point, lng, lat) => {
  if (!threeLayer || !threeLayer.customCoords) return null

  const coord = threeLayer.customCoords.lngLatToCoord([lng, lat])
  if (!coord || coord.length < 2) return null

  const group = new THREE.Group()
  group.position.set(coord[0], coord[1], 0)
  group.userData.isLandingPoint = true
  group.userData.landingPointData = point

  const type = point.pointType || point.point_type || 'GENERAL'

  // 根据类型选择颜色
  let markerColor = 0x00D4FF // 默认青色
  switch (type) {
    case 'BASE': markerColor = 0x00D4FF; break      // 基地-青色
    case 'GENERAL': markerColor = 0x52c41a; break    // 普通-绿色
    case 'TEMPORARY': markerColor = 0xfaad14; break  // 临时-黄色
    case 'AIRFIELD': markerColor = 0x1890ff; break   // 机场-蓝色
    default: markerColor = 0x00D4FF
  }

  // 底座圆盘（地面标记，RingGeometry默认在XY平面=平行地面，无需旋转）
  const baseRingGeo = new THREE.RingGeometry(15, 22, 32)
  const baseRingMat = new THREE.MeshBasicMaterial({
    color: markerColor,
    transparent: true,
    opacity: 0.6,
    side: THREE.DoubleSide,
    depthWrite: false,
    blending: THREE.AdditiveBlending
  })
  const baseRing = new THREE.Mesh(baseRingGeo, baseRingMat)
  baseRing.position.set(0, 0, 0.5)
  baseRing.userData.isAirspaceGlow = true
  baseRing.userData.baseOpacity = 0.6
  baseRing.userData.glowScaleAmplitude = 0.12
  baseRing.userData.baseScaleX = 1
  baseRing.userData.baseScaleY = 1
  baseRing.userData.baseScaleZ = 1
  group.add(baseRing)

  // 实心圆盘
  const baseCircleGeo = new THREE.CircleGeometry(15, 32)
  const baseCircleMat = new THREE.MeshBasicMaterial({
    color: markerColor,
    transparent: true,
    opacity: 0.25,
    side: THREE.DoubleSide,
    depthWrite: false
  })
  const baseCircle = new THREE.Mesh(baseCircleGeo, baseCircleMat)
  baseCircle.position.set(0, 0, 0.3)
  group.add(baseCircle)

  // 竖直标杆（CylinderGeometry默认沿Y轴，需旋转到Z轴即高度方向）
  const poleGeo = new THREE.CylinderGeometry(1.5, 1.5, 40, 8)
  const poleMat = new THREE.MeshBasicMaterial({
    color: markerColor,
    transparent: true,
    opacity: 0.8,
    depthWrite: true
  })
  const pole = new THREE.Mesh(poleGeo, poleMat)
  pole.rotation.x = Math.PI / 2
  pole.position.set(0, 0, 20)
  group.add(pole)

  // 顶部菱形标识（ShapeGeometry默认在XY平面=平行地面，在Z高度浮空即可）
  const diamondShape = new THREE.Shape()
  const ds = 8
  diamondShape.moveTo(0, ds)
  diamondShape.lineTo(ds * 0.7, 0)
  diamondShape.lineTo(0, -ds)
  diamondShape.lineTo(-ds * 0.7, 0)
  diamondShape.closePath()

  const diamondGeo = new THREE.ShapeGeometry(diamondShape)
  const diamondMat = new THREE.MeshBasicMaterial({
    color: markerColor,
    transparent: true,
    opacity: 0.95,
    side: THREE.DoubleSide,
    depthWrite: false
  })
  const diamond = new THREE.Mesh(diamondGeo, diamondMat)
  diamond.position.set(0, 0, 45)
  diamond.userData.isAirspaceGlow = true
  diamond.userData.baseOpacity = 0.95
  diamond.userData.glowScaleAmplitude = 0.15
  diamond.userData.baseScaleX = 1
  diamond.userData.baseScaleY = 1
  diamond.userData.baseScaleZ = 1
  group.add(diamond)

  // 菱形外圈
  const outerDiamondShape = new THREE.Shape()
  const ods = 12
  outerDiamondShape.moveTo(0, ods)
  outerDiamondShape.lineTo(ods * 0.7, 0)
  outerDiamondShape.lineTo(0, -ods)
  outerDiamondShape.lineTo(-ods * 0.7, 0)
  outerDiamondShape.closePath()

  const outerDiamondGeo = new THREE.ShapeGeometry(outerDiamondShape)
  const outerDiamondMat = new THREE.MeshBasicMaterial({
    color: markerColor,
    transparent: true,
    opacity: 0.3,
    side: THREE.DoubleSide,
    depthWrite: false,
    blending: THREE.AdditiveBlending
  })
  const outerDiamond = new THREE.Mesh(outerDiamondGeo, outerDiamondMat)
  outerDiamond.position.set(0, 0, 45)
  outerDiamond.userData.isAirspaceGlow = true
  outerDiamond.userData.baseOpacity = 0.3
  outerDiamond.userData.glowScaleAmplitude = 0.1
  outerDiamond.userData.baseScaleX = 1
  outerDiamond.userData.baseScaleY = 1
  outerDiamond.userData.baseScaleZ = 1
  group.add(outerDiamond)

  // H标志（PlaneGeometry默认在XY平面=平行地面，无需旋转）
  const hCanvas = document.createElement('canvas')
  const hCtx = hCanvas.getContext('2d')
  const hSize = 64
  const hDpr = 2
  hCanvas.width = hSize * hDpr
  hCanvas.height = hSize * hDpr
  hCtx.scale(hDpr, hDpr)

  const r = (markerColor >> 16) & 0xff
  const g = (markerColor >> 8) & 0xff
  const b = markerColor & 0xff

  hCtx.fillStyle = `rgba(${r}, ${g}, ${b}, 0.85)`
  hCtx.font = 'bold 44px "Microsoft YaHei", sans-serif'
  hCtx.textAlign = 'center'
  hCtx.textBaseline = 'middle'
  hCtx.fillText('H', hSize / 2, hSize / 2)

  const hTexture = new THREE.CanvasTexture(hCanvas)
  hTexture.minFilter = THREE.LinearFilter
  const hPlaneGeo = new THREE.PlaneGeometry(18, 18)
  const hPlaneMat = new THREE.MeshBasicMaterial({
    map: hTexture,
    transparent: true,
    depthWrite: false,
    side: THREE.DoubleSide
  })
  const hPlane = new THREE.Mesh(hPlaneGeo, hPlaneMat)
  hPlane.position.set(0, 0, 1.5)
  group.add(hPlane)

  // 名称标签
  const name = point.pointName || point.point_name || '起降点'
  const labelSprite = createLandingPointLabel(name, type, markerColor)
  labelSprite.position.set(0, 0, 60)
  group.add(labelSprite)

  return group
}

const createLandingPointLabel = (text, type, color) => {
  const colorHex = '#' + color.toString(16).padStart(6, '0')
  const typeLabelMap = { BASE: '基地', GENERAL: '普通', TEMPORARY: '临时', AIRFIELD: '机场' }
  const typeLabel = typeLabelMap[type] || '起降点'

  const canvas = document.createElement('canvas')
  const ctx = canvas.getContext('2d')
  const fontSize = 24
  const paddingX = 14
  const paddingY = 8

  ctx.font = `bold ${fontSize}px "Microsoft YaHei", "PingFang SC", sans-serif`
  const labelWidth = ctx.measureText(text).width
  const typeWidth = ctx.measureText(`[${typeLabel}]`).width
  const totalWidth = Math.max(labelWidth, typeWidth) + paddingX * 2
  const totalHeight = fontSize * 2 + paddingY * 2 + 4

  const dpr = 2
  canvas.width = totalWidth * dpr
  canvas.height = totalHeight * dpr
  ctx.scale(dpr, dpr)

  // 背景
  const rd = parseInt(colorHex.slice(1, 3), 16)
  const g = parseInt(colorHex.slice(3, 5), 16)
  const b = parseInt(colorHex.slice(5, 7), 16)

  ctx.fillStyle = `rgba(${rd}, ${g}, ${b}, 0.82)`
  const radius = 5
  ctx.beginPath()
  ctx.moveTo(radius, 0)
  ctx.lineTo(totalWidth - radius, 0)
  ctx.quadraticCurveTo(totalWidth, 0, totalWidth, radius)
  ctx.lineTo(totalWidth, totalHeight - radius)
  ctx.quadraticCurveTo(totalWidth, totalHeight, totalWidth - radius, totalHeight)
  ctx.lineTo(radius, totalHeight)
  ctx.quadraticCurveTo(0, totalHeight, 0, totalHeight - radius)
  ctx.lineTo(0, radius)
  ctx.quadraticCurveTo(0, 0, radius, 0)
  ctx.closePath()
  ctx.fill()

  ctx.strokeStyle = `rgba(${rd}, ${g}, ${b}, 0.9)`
  ctx.lineWidth = 1.2
  ctx.stroke()

  // 左侧色条
  ctx.fillStyle = `rgba(255, 255, 255, 0.9)`
  ctx.fillRect(0, 0, 3, totalHeight)

  // 类型标签
  ctx.font = `bold ${fontSize - 5}px "Microsoft YaHei", "PingFang SC", sans-serif`
  ctx.fillStyle = 'rgba(255, 255, 255, 0.8)'
  ctx.fillText(`[${typeLabel}]`, paddingX, paddingY + fontSize - 4)

  // 名称
  ctx.font = `bold ${fontSize}px "Microsoft YaHei", "PingFang SC", sans-serif`
  ctx.fillStyle = 'rgba(255, 255, 255, 0.95)'
  ctx.fillText(text, paddingX, paddingY + fontSize + fontSize - 2)

  // 底部三角箭头
  ctx.fillStyle = `rgba(${rd}, ${g}, ${b}, 0.82)`
  ctx.beginPath()
  const arrowX = totalWidth / 2
  ctx.moveTo(arrowX - 5, totalHeight)
  ctx.lineTo(arrowX + 5, totalHeight)
  ctx.lineTo(arrowX, totalHeight + 7)
  ctx.closePath()
  ctx.fill()

  const texture = new THREE.CanvasTexture(canvas)
  texture.minFilter = THREE.LinearFilter
  texture.magFilter = THREE.LinearFilter

  const spriteMaterial = new THREE.SpriteMaterial({
    map: texture,
    transparent: true,
    depthTest: false,
    depthWrite: false
  })

  const sprite = new THREE.Sprite(spriteMaterial)
  const scale = 0.6
  sprite.scale.set(totalWidth * scale, (totalHeight + 7) * scale, 1)
  sprite.renderOrder = 999
  sprite.userData.isLandingPointLabel = true
  return sprite
}

// ==================== 辅助函数 ====================
// ==================== 飞行器几何体缓存（避免每5秒重复创建450个对象） ====================
let _sharedBodyGeometry = null
let _sharedArmGeometry = null
let _sharedRingGeometry = null
const _materialCache = new Map() // color -> material
const _trajectoryMaterialCache = new Map() // 轨迹材质缓存：key = color_opacity_depthTest_depthWrite

const getSharedGeometries = () => {
  if (!_sharedBodyGeometry) {
    _sharedBodyGeometry = new THREE.BoxGeometry(4, 1.5, 4)
    _sharedArmGeometry = new THREE.BoxGeometry(12, 0.8, 0.8)
    _sharedRingGeometry = new THREE.TorusGeometry(3, 0.4, 8, 16)
  }
  return { bodyGeometry: _sharedBodyGeometry, armGeometry: _sharedArmGeometry, ringGeometry: _sharedRingGeometry }
}

const getAircraftMaterial = (color, emissiveIntensity) => {
  const key = `${color}_${emissiveIntensity}`
  let mat = _materialCache.get(key)
  if (!mat) {
    mat = new THREE.MeshPhongMaterial({
      color: color,
      emissive: color,
      emissiveIntensity: emissiveIntensity
    })
    _materialCache.set(key, mat)
  }
  return mat
}

const createAircraftMesh = (aircraft, height = 100, isAbnormal = false) => {
  const color = isAbnormal ? 0xff4444 : (aircraft.hasWarning ? 0xff4444 : 0x00ff00)
  const emissiveIntensity = isAbnormal ? 1.0 : (aircraft.hasWarning ? 0.8 : 0.3)
  const material = getAircraftMaterial(color, emissiveIntensity)
  const { bodyGeometry, armGeometry, ringGeometry } = getSharedGeometries()
  
  const droneGroup = new THREE.Group()
  
  // 中央机身 - 共享几何体
  const body = new THREE.Mesh(bodyGeometry, material)
  droneGroup.add(body)
  
  // 4个旋翼臂 - 共享几何体
  const armAngles = [Math.PI / 4, -Math.PI / 4, Math.PI * 3 / 4, -Math.PI * 3 / 4]
  armAngles.forEach(angle => {
    const arm = new THREE.Mesh(armGeometry, material)
    arm.rotation.y = angle
    droneGroup.add(arm)
  })
  
  // 4个旋翼 - 共享几何体
  const rotorPositions = [[6, 6], [-6, 6], [-6, -6], [6, -6]]
  rotorPositions.forEach(pos => {
    const ring = new THREE.Mesh(ringGeometry, material)
    ring.rotation.x = Math.PI / 2
    ring.position.set(pos[0], 1, pos[1])
    droneGroup.add(ring)
  })
  
  droneGroup.rotation.x = Math.PI / 2
  return droneGroup
}

// 更新已有飞行器mesh的外观（颜色/材质），不重建对象
const updateAircraftMeshAppearance = (mesh, isAbnormal, hasWarning) => {
  const color = isAbnormal ? 0xff4444 : (hasWarning ? 0xff4444 : 0x00ff00)
  const emissiveIntensity = isAbnormal ? 1.0 : (hasWarning ? 0.8 : 0.3)
  const material = getAircraftMaterial(color, emissiveIntensity)
  mesh.traverse(child => {
    if (child.isMesh) {
      child.material = material
    }
  })
}

const buildSpatialIndex = (data) => {
  const tree = new RBush()
  const items = []
  
  let isProjected = false
  const firstFeature = data.features?.[0]
  if (firstFeature?.geometry?.coordinates) {
    const coords = firstFeature.geometry.coordinates
    let firstCoord = null
    if (firstFeature.geometry.type === 'MultiPolygon') {
      firstCoord = coords?.[0]?.[0]?.[0]
    } else if (firstFeature.geometry.type === 'Polygon') {
      firstCoord = coords?.[0]?.[0]
    }
    isProjected = firstCoord && firstCoord[0] > 180
  }

  data.features.forEach((feature, index) => {
    try {
      const featureBbox = bbox(feature)
      
      if (isProjected) {
        const [minX, minY, maxX, maxY] = featureBbox
        const sw = mercatorToLngLat(minX, minY)
        const ne = mercatorToLngLat(maxX, maxY)
        // 空间索引也使用 GCJ-02，保持与地图查询边界一致
        const gcjSW = wgs84ToGcj02(sw[0], sw[1])
        const gcjNE = wgs84ToGcj02(ne[0], ne[1])
        items.push({
          minX: gcjSW[0], minY: gcjSW[1], maxX: gcjNE[0], maxY: gcjNE[1],
          index, feature, isProjected
        })
      } else {
        items.push({
          minX: featureBbox[0], minY: featureBbox[1], maxX: featureBbox[2], maxY: featureBbox[3],
          index, feature, isProjected
        })
      }
    } catch (err) {}
  })
  
  tree.load(items)
  return { tree, isProjected }
}

const mercatorToLngLat = (x, y) => {
  const lng = x / 20037508.34 * 180
  let lat = y / 20037508.34 * 180
  lat = 180 / Math.PI * (2 * Math.atan(Math.exp(lat * Math.PI / 180)) - Math.PI / 2)
  return [lng, lat]
}

const wgs84ToGcj02 = (lng, lat) => {
  const a = 6378245.0
  const ee = 0.00669342162296594323
  
  const transformLat = (x, y) => {
    let ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x))
    ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0
    ret += (20.0 * Math.sin(y * Math.PI) + 40.0 * Math.sin(y / 3.0 * Math.PI)) * 2.0 / 3.0
    ret += (160.0 * Math.sin(y / 12.0 * Math.PI) + 320 * Math.sin(y * Math.PI / 30.0)) * 2.0 / 3.0
    return ret
  }
  
  const transformLng = (x, y) => {
    let ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x))
    ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0
    ret += (20.0 * Math.sin(x * Math.PI) + 40.0 * Math.sin(x / 3.0 * Math.PI)) * 2.0 / 3.0
    ret += (150.0 * Math.sin(x / 12.0 * Math.PI) + 300.0 * Math.sin(x / 30.0 * Math.PI)) * 2.0 / 3.0
    return ret
  }
  
  let dLat = transformLat(lng - 105.0, lat - 35.0)
  let dLng = transformLng(lng - 105.0, lat - 35.0)
  const radLat = lat / 180.0 * Math.PI
  let magic = Math.sin(radLat)
  magic = 1 - ee * magic * magic
  const sqrtMagic = Math.sqrt(magic)
  dLat = (dLat * 180.0) / ((a * (1 - ee)) / (magic * sqrtMagic) * Math.PI)
  dLng = (dLng * 180.0) / (a / sqrtMagic * Math.cos(radLat) * Math.PI)
  return [lng + dLng, lat + dLat]
}

// ==================== 事件处理函数 ====================
const onMapClick = (event) => {
  if (!raycaster || !camera) return
  
  const rect = event.target.getBoundingClientRect()
  mouse.x = ((event.clientX - rect.left) / rect.width) * 2 - 1
  mouse.y = -((event.clientY - rect.top) / rect.height) * 2 + 1
  
  raycaster.setFromCamera(mouse, camera)
  
  // 先检测空域点击
  if (airspaceGroup && airspaceGroup.children.length > 0) {
    const airspaceMeshArray = []
    airspaceGroup.children.forEach(mesh => {
      if (mesh.userData.isAirspace) {
        airspaceMeshArray.push(mesh)
      }
    })

    const airspaceIntersects = raycaster.intersectObjects(airspaceMeshArray, true)

    if (airspaceIntersects.length > 0) {
      let clickedMesh = airspaceIntersects[0].object

      while (clickedMesh.parent && !clickedMesh.userData.isAirspace) {
        clickedMesh = clickedMesh.parent
      }

      if (clickedMesh.userData.isAirspace && clickedMesh.userData.airspaceData) {
        selectAirspace(clickedMesh.userData.airspaceData)
        return
      }
    }
  }

  // 再检测飞行器点击
  if (aircraftGroup) {
    const aircraftMeshArray = []
    aircraftGroup.children.forEach(mesh => {
      if (mesh.userData.aircraftId && !mesh.userData.isTrajectory && !mesh.userData.isRealtimeTrajectory) {
        aircraftMeshArray.push(mesh)
      }
    })
    
    const intersects = raycaster.intersectObjects(aircraftMeshArray, true)
    
    if (intersects.length > 0) {
      let clickedMesh = intersects[0].object
      while (clickedMesh.parent && !clickedMesh.userData.aircraftId) {
        clickedMesh = clickedMesh.parent
      }
      
      if (clickedMesh.userData.aircraftId) {
        const aircraftInfo = aircraftMeshes.get(clickedMesh.userData.aircraftId)
        if (aircraftInfo) {
          selectAircraft(aircraftInfo.data)
        }
      }
    }
  }
}

// ==================== 回放相关函数 ====================
// 初始化回放功能
const initPlayback = (trajectory) => {
  if (!trajectory || trajectory.length < 2) return

  playbackTrajectory.value = trajectory
  currentIndex.value = 0
  interpolationProgress.value = 0
  currentPlaybackTime.value = 0
  isPlaying.value = false

  // 计算轨迹总时间
  if (trajectory.length > 1 && trajectory[trajectory.length - 1].timestamp && trajectory[0].timestamp) {
    totalTrajectoryTime.value = (trajectory[trajectory.length - 1].timestamp - trajectory[0].timestamp) / 1000 // 转换为秒
  } else {
    // 如果没有时间戳，根据点数量估算（假设每秒1个点）
    totalTrajectoryTime.value = trajectory.length
  }

  // 查找违规位置（如果有违规记录）
  if (abnormalViolationInfo.value?.violationLng && abnormalViolationInfo.value?.violationLat) {
    // 找到最接近违规位置的轨迹点
    let minDistance = Infinity
    let closestIndex = 0
    trajectory.forEach((point, index) => {
      const distance = Math.sqrt(
        Math.pow(point.lng - abnormalViolationInfo.value.violationLng, 2) +
        Math.pow(point.lat - abnormalViolationInfo.value.violationLat, 2)
      )
      if (distance < minDistance) {
        minDistance = distance
        closestIndex = index
      }
    })
    violationPointIndex.value = closestIndex
  }
}

// 切换播放/暂停
const togglePlayback = () => {
  if (isPlaying.value) {
    pausePlayback()
  } else {
    startPlayback()
  }
}

// 开始回放
const startPlayback = () => {
  if (!selectedAircraft.value || !selectedAircraft.value.trajectory) return

  isPlaying.value = true
  lastUpdateTime.value = performance.now()

  // 初始设置一次视野（从飞行器路径后方往前面看）
  const trajectory = playbackTrajectory.value
  if (trajectory && trajectory.length >= 2 && map && typeof map.setRotation === 'function') {
    const p1 = trajectory[0]
    const p2 = trajectory[1]
    const dx = p2.lng - p1.lng
    const dy = p2.lat - p1.lat
    let heading = Math.atan2(dx, dy) * (180 / Math.PI)
    if (heading < 0) heading += 360
    map.setRotation(-heading)
  }

  const updatePosition = () => {
    if (!isPlaying.value) {
      pausePlayback()
      return
    }

    const now = performance.now()
    const deltaTime = (now - lastUpdateTime.value) / 1000 // 转换为秒
    lastUpdateTime.value = now

    // 更新回放时间（考虑播放速度）
    currentPlaybackTime.value += deltaTime * playbackSpeed.value

    // 检查是否到达终点
    if (currentPlaybackTime.value >= totalTrajectoryTime.value) {
      currentPlaybackTime.value = totalTrajectoryTime.value
      pausePlayback()
      // 确保显示最后一个点
      updateAircraftPositionToTime(currentPlaybackTime.value)
      return
    }

    // 根据当前时间更新飞行器位置
    updateAircraftPositionToTime(currentPlaybackTime.value)
    
    // 继续下一帧
    if (isPlaying.value) {
      playbackInterval.value = requestAnimationFrame(updatePosition)
    }
  }

  // 使用 requestAnimationFrame 保证流畅度
  playbackInterval.value = requestAnimationFrame(updatePosition)
}

// 根据时间更新飞行器位置
const updateAircraftPositionToTime = (timeInSeconds) => {
  const trajectory = playbackTrajectory.value
  if (!trajectory || trajectory.length < 2) return

  // 计算当前时间对应的绝对时间戳（毫秒）
  const startTime = trajectory[0].timestamp
  const currentTime = startTime + timeInSeconds * 1000 // 转换为毫秒

  // 如果轨迹有时间戳，使用时间戳查找
  if (trajectory[0].timestamp) {
    // 找到当前时间所在的轨迹段
    for (let i = 0; i < trajectory.length - 1; i++) {
      const currentPoint = trajectory[i]
      const nextPoint = trajectory[i + 1]

      if (currentTime >= currentPoint.timestamp && currentTime <= nextPoint.timestamp) {
        currentIndex.value = i

        // 计算插值比例
        const segmentDuration = nextPoint.timestamp - currentPoint.timestamp
        const timeInSegment = currentTime - currentPoint.timestamp
        interpolationProgress.value = segmentDuration > 0 ? timeInSegment / segmentDuration : 0

        // 线性插值计算位置
        const t = interpolationProgress.value
        const interpolatedLng = currentPoint.lng + (nextPoint.lng - currentPoint.lng) * t
        const interpolatedLat = currentPoint.lat + (nextPoint.lat - currentPoint.lat) * t
        const interpolatedAlt = currentPoint.alt + (nextPoint.alt - currentPoint.alt) * t

        // 计算航向角
        const dx = nextPoint.lng - currentPoint.lng
        const dy = nextPoint.lat - currentPoint.lat
        let heading = Math.atan2(dy, dx) * (180 / Math.PI)
        
        // 更新飞行器位置
        updateAircraftMeshPosition(interpolatedLng, interpolatedLat, interpolatedAlt, heading)
        return
      }
    }

    // 如果超出范围，显示最后一个点
    const lastPoint = trajectory[trajectory.length - 1]
    const prevPoint = trajectory.length > 1 ? trajectory[trajectory.length - 2] : lastPoint
    let heading = 0
    if (trajectory.length > 1) {
      const dx = lastPoint.lng - prevPoint.lng
      const dy = lastPoint.lat - prevPoint.lat
      heading = Math.atan2(dy, dx) * (180 / Math.PI)
    }
    
    currentIndex.value = trajectory.length - 1
    interpolationProgress.value = 0
    updateAircraftMeshPosition(lastPoint.lng, lastPoint.lat, lastPoint.alt, heading)
  } else {
    // 如果没有时间戳，使用均匀分布
    const totalPoints = trajectory.length
    const exactIndex = (currentTime / 1000) * (totalPoints - 1) / totalTrajectoryTime.value * (totalPoints - 1)
    const index = Math.floor(exactIndex)
    const progress = exactIndex - index

    if (index >= totalPoints - 1) {
      currentIndex.value = totalPoints - 1
      interpolationProgress.value = 0
      const lastPoint = trajectory[totalPoints - 1]
      const prevPoint = trajectory.length > 1 ? trajectory[totalPoints - 2] : lastPoint
      let heading = 0
      if (trajectory.length > 1) {
        const dx = lastPoint.lng - prevPoint.lng
        const dy = lastPoint.lat - prevPoint.lat
        heading = Math.atan2(dy, dx) * (180 / Math.PI)
      }
      updateAircraftMeshPosition(lastPoint.lng, lastPoint.lat, lastPoint.alt, heading)
    } else {
      currentIndex.value = index
      interpolationProgress.value = progress

      const currentPoint = trajectory[index]
      const nextPoint = trajectory[index + 1]

      const interpolatedLng = currentPoint.lng + (nextPoint.lng - currentPoint.lng) * progress
      const interpolatedLat = currentPoint.lat + (nextPoint.lat - currentPoint.lat) * progress
      const interpolatedAlt = currentPoint.alt + (nextPoint.alt - currentPoint.alt) * progress

      // 计算航向角
      const dx = nextPoint.lng - currentPoint.lng
      const dy = nextPoint.lat - currentPoint.lat
      let heading = Math.atan2(dy, dx) * (180 / Math.PI)

      updateAircraftMeshPosition(interpolatedLng, interpolatedLat, interpolatedAlt, heading)
    }
  }
}

// 更新飞行器网格位置
const updateAircraftMeshPosition = (lng, lat, alt, heading) => {
  if (!abnormalAircraftMesh) return

  let position
  if (threeLayer.coordinateToVector3) {
    position = threeLayer.coordinateToVector3([lng, lat], alt)
  } else if (threeLayer.customCoords?.lngLatToCoord) {
    const coord = threeLayer.customCoords.lngLatToCoord([lng, lat])
    position = new THREE.Vector3(coord[0], coord[1], alt)
  }

  if (position) {
    abnormalAircraftMesh.position.copy(position)
    
    // 如果有航向角，绕Z轴（在X=90的情况下是Y轴）旋转飞行器
    if (heading !== undefined) {
      // 因为 Math.PI/2 导致 local Y 变成了 world Z
      // 且 Math.atan2(dy, dx) = 角度从X轴正方向(东)向北(Y轴正)逆时针为正
      // 我们希望飞行器指向该方向。因此我们将 local Y (yaw) 设为该角度。
      // 因为 -heading 会顺时针转，所以设为 heading。由于在 Three.js 右手系，我们需要处理好旋转关系
      // 事实上我们可以直接赋予计算好的角度进行yaw旋转
      abnormalAircraftMesh.rotation.y = heading * (Math.PI / 180)
    }
  }
  
  // 视野跟随飞行器（如果用户没有在手动操作视角）
  if (map && typeof map.setCenter === 'function' && !isUserInteracting) {
    map.setCenter([lng, lat])
  }
}

// 暂停回放
const pausePlayback = () => {
  isPlaying.value = false
  if (playbackInterval.value) {
    cancelAnimationFrame(playbackInterval.value)
    playbackInterval.value = null
  }
}

// 停止回放
const stopPlayback = () => {
  pausePlayback()
  currentIndex.value = 0
  interpolationProgress.value = 0
  currentPlaybackTime.value = 0
  // 重置到起点位置
  if (abnormalAircraftMesh && playbackTrajectory.value.length > 0) {
    updateAircraftPositionToTime(0)
  }
}

// 改变播放速度
const changePlaybackSpeed = (speed) => {
  playbackSpeed.value = speed
  if (isPlaying.value) {
    // 如果正在播放，重启以应用新速度
    pausePlayback()
    startPlayback()
  }
}

// 跳转到特定位置
const jumpToIndex = (index) => {
  if (!playbackTrajectory.value || index < 0 || index >= playbackTrajectory.value.length) return

  currentIndex.value = index
  interpolationProgress.value = 0

  // 根据索引计算对应的时间
  const trajectory = playbackTrajectory.value

  // 如果轨迹有时间戳，使用时间戳
  if (trajectory[0].timestamp) {
    const startTime = trajectory[0].timestamp
    const targetTimestamp = trajectory[index].timestamp
    currentPlaybackTime.value = (targetTimestamp - startTime) / 1000 // 转换为秒
  } else {
    // 如果没有时间戳，按比例计算
    const ratio = index / (trajectory.length - 1)
    currentPlaybackTime.value = ratio * totalTrajectoryTime.value
  }

  // 更新位置
  updateAircraftPositionToTime(currentPlaybackTime.value)
}

// ==================== 选择器函数 ====================
const selectAircraft = (aircraft) => {
  selectedAircraft.value = aircraft
  selectedMonitorAircraft.value = aircraft
  // 异常飞行器默认显示轨迹，普通飞行器默认关闭轨迹
  if (aircraft.isAbnormal && aircraft.trajectory) {
    isTracking.value = true
    showAbnormalTrajectory(aircraft.trajectory, aircraft)
    // 初始化回放功能
    if (!isPlaying.value && !playbackInterval.value) {
      initPlayback(aircraft.trajectory)
    }
  } else {
    isTracking.value = false
    clearTrajectory()
  }
  // 如果不是异常飞行器，清空违规信息和标记
  if (!aircraft.isAbnormal) {
    abnormalViolationInfo.value = null
    clearAbnormalAircraftMesh()
  }
}

const closeAircraftDetail = () => {
  selectedAircraft.value = null
  selectedMonitorAircraft.value = null
  isTracking.value = false
  abnormalViolationInfo.value = null
  clearTrajectory()
  clearAbnormalAircraftMesh()
  // 清理回放状态
  stopPlayback()
  playbackTrajectory.value = []
  violationPointIndex.value = -1
  interpolationProgress.value = 0
  currentPlaybackTime.value = 0
  totalTrajectoryTime.value = 0
  lastUpdateTime.value = 0
}

const selectAirspace = (airspace) => {
  selectedAirspace.value = airspace
  selectedAircraft.value = null
  isTracking.value = false
  abnormalViolationInfo.value = null
  clearTrajectory()
  clearAbnormalAircraftMesh()
}

const closeAirspaceDetail = () => {
  selectedAirspace.value = null
}

const toggleTrack = () => {
  isTracking.value = !isTracking.value
  if (isTracking.value && selectedAircraft.value) {
    // 如果是异常飞行器且有轨迹数据
    if (selectedAircraft.value.isAbnormal && selectedAircraft.value.trajectory) {
      showAbnormalTrajectory(selectedAircraft.value.trajectory, selectedAircraft.value)
    } else {
      showTrajectory(selectedAircraft.value)
    }
  } else {
    clearTrajectory()
  }
}

const showTrajectory = async (aircraft) => {
  clearTrajectory()

  // 显示空域范围（定点范围飞行）
  if (aircraft.airspaceShape && aircraft.airspaceLng && aircraft.airspaceLat) {
    showAirspaceRange(aircraft)
  }

  // 从后端获取真实轨迹数据（优先使用实时轨迹）
  let routePoints = []
  try {
    const token = userStore.token || localStorage.getItem('token')
    // 先尝试获取实时轨迹
    const realtimeResponse = await fetch(`/api/aircraft/${aircraft.id}/real-trajectory?minutes=30`, {
      headers: {
        'Authorization': `Bearer ${token}`
      }
    })
    const realtimeResult = await realtimeResponse.json()

    if (realtimeResult.code === 200 && realtimeResult.data && realtimeResult.data.length > 0) {
      routePoints = realtimeResult.data.map(p => ({
        lng: p.lng,
        lat: p.lat,
        alt: p.alt || aircraft.locationAltitude || aircraft.location_altitude || 100
      }))
    } else {
      // 如果没有实时轨迹，尝试获取历史飞行日志
      const response = await fetch(`/api/flight-logs/aircraft/${aircraft.id}`, {
        headers: {
          'Authorization': `Bearer ${token}`
        }
      })
      const result = await response.json()

      if (result.code === 200 && result.data && result.data.length > 0) {
        const latestLog = result.data[0]
        if (latestLog.trajectory) {
          const trajectoryData = typeof latestLog.trajectory === 'string'
            ? JSON.parse(latestLog.trajectory)
            : latestLog.trajectory

          if (Array.isArray(trajectoryData) && trajectoryData.length > 0) {
            routePoints = trajectoryData.map(p => ({
              lng: p.lng || p.longitude || p[0],
              lat: p.lat || p.latitude || p[1],
              alt: p.alt || p.altitude || p[2] || aircraft.locationAltitude || aircraft.location_altitude || 100
            }))
          }
        }
      }
    }
  } catch (err) {
    console.error('获取轨迹数据失败:', err)
  }

  // 如果没有轨迹数据，但有定点范围，只显示范围
  if (routePoints.length < 2) {
    if (aircraft.airspaceShape) {
      ElMessage.info('定点范围飞行，显示飞行区域')
      // 聚焦到空域中心
      map.setCenter([aircraft.airspaceLng, aircraft.airspaceLat])
      map.setZoom(15)
    } else {
      ElMessage.warning('暂无飞行轨迹数据')
    }
    return
  }

  const positions = []
  const currentHeight = aircraft.locationAltitude || aircraft.location_altitude || 100

  routePoints.forEach(point => {
    const lng = point.lng || point[0]
    const lat = point.lat || point[1]
    const alt = point.alt || currentHeight

    let position
    if (threeLayer.coordinateToVector3) {
      position = threeLayer.coordinateToVector3([lng, lat], alt)
    } else if (threeLayer.customCoords?.lngLatToCoord) {
      const coord = threeLayer.customCoords.lngLatToCoord([lng, lat])
      position = new THREE.Vector3(coord[0], coord[1], alt)
    }

    if (position) positions.push(position)
  })

  if (positions.length < 2) {
    ElMessage.warning('轨迹数据点不足')
    return
  }

  const mesh = createTrajectoryTubeMesh(positions, {
    color: 0x00ff88,
    opacity: TRAJECTORY_TUBE_OPACITY_NORMAL,
    radius: 5,
    depthTest: true,
    depthWrite: false
  })
  if (!mesh) {
    ElMessage.warning('轨迹渲染失败')
    return
  }

  trajectoryLine = mesh
  scene.add(trajectoryLine)

  // 将地图视角移动到轨迹中心或空域中心
  if (aircraft.airspaceShape && aircraft.airspaceLng) {
    map.setCenter([aircraft.airspaceLng, aircraft.airspaceLat])
    map.setZoom(15)
  } else if (routePoints.length > 0) {
    const centerLng = routePoints.reduce((sum, p) => sum + (p.lng || 0), 0) / routePoints.length
    const centerLat = routePoints.reduce((sum, p) => sum + (p.lat || 0), 0) / routePoints.length
    map.setCenter([centerLng, centerLat])
    map.setZoom(15)
  }

  if (threeLayer) {
    threeLayer.needsUpdate = true
  }
}

// 显示空域范围（定点范围飞行）
const showAirspaceRange = (aircraft) => {
  if (!threeLayer || !threeLayer.customCoords) return

  const minAlt = 0
  const maxAlt = aircraft.altitude || 100

  // 圆形空域
  if (aircraft.airspaceShape === 'CIRCLE' && aircraft.airspaceLng && aircraft.airspaceLat) {
    const radius = aircraft.airspaceRadius || 500
    const height = maxAlt - minAlt

    const coord = threeLayer.customCoords.lngLatToCoord([aircraft.airspaceLng, aircraft.airspaceLat])
    const centerX = coord[0]
    const centerY = coord[1]

    // 创建圆柱体
    const geometry = new THREE.CylinderGeometry(radius, radius, height, 32)
    const material = new THREE.MeshBasicMaterial({
      color: 0x52c41a,
      transparent: true,
      opacity: 0.3,
      side: THREE.DoubleSide,
      depthWrite: false
    })

    airspaceMesh = new THREE.Mesh(geometry, material)
    airspaceMesh.rotation.x = Math.PI / 2
    airspaceMesh.position.set(centerX, centerY, minAlt + height / 2)
    scene.add(airspaceMesh)

    // 底面圆环
    const ringGeometry = new THREE.RingGeometry(radius - 1, radius, 64)
    const ringMaterial = new THREE.MeshBasicMaterial({
      color: 0x52c41a,
      transparent: true,
      opacity: 0.6,
      side: THREE.DoubleSide
    })
    const ringMesh = new THREE.Mesh(ringGeometry, ringMaterial)
    ringMesh.rotation.x = -Math.PI / 2
    ringMesh.position.set(centerX, centerY, minAlt)
    scene.add(ringMesh)
    airspaceMesh.userData.ring = ringMesh
  }

  // 多边形空域
  if ((aircraft.airspaceShape === 'POLYGON' || aircraft.airspaceShape === 'POLYLINE') && aircraft.polygonPoints) {
    try {
      const polygon = typeof aircraft.polygonPoints === 'string'
        ? JSON.parse(aircraft.polygonPoints)
        : aircraft.polygonPoints

      if (polygon && polygon.length >= 3) {
        const coords = polygon.map(p => {
          const coord = threeLayer.customCoords.lngLatToCoord([p[0], p[1]])
          return new THREE.Vector2(coord[0], coord[1])
        })

        const shape = new THREE.Shape()
        coords.forEach((coord, i) => {
          if (i === 0) shape.moveTo(coord.x, coord.y)
          else shape.lineTo(coord.x, coord.y)
        })
        shape.closePath()

        const extrudeGeometry = new THREE.ExtrudeGeometry(shape, {
          depth: maxAlt - minAlt,
          bevelEnabled: false
        })

        const material = new THREE.MeshBasicMaterial({
          color: 0x52c41a,
          transparent: true,
          opacity: 0.3,
          side: THREE.DoubleSide,
          depthWrite: false
        })

        airspaceMesh = new THREE.Mesh(extrudeGeometry, material)
        airspaceMesh.rotation.x = -Math.PI / 2
        airspaceMesh.position.set(0, 0, minAlt)
        scene.add(airspaceMesh)
      }
    } catch (e) {
      console.error('解析多边形空域失败:', e)
    }
  }

  if (threeLayer) {
    threeLayer.needsUpdate = true
  }
}

const clearTrajectory = () => {
  if (trajectoryLine) {
    scene.remove(trajectoryLine)
    trajectoryLine.geometry?.dispose()
    trajectoryLine.material?.dispose()
    trajectoryLine = null
  }

  // 清除空域范围
  if (airspaceMesh) {
    scene.remove(airspaceMesh)
    airspaceMesh.geometry?.dispose()
    airspaceMesh.material?.dispose()
    if (airspaceMesh.userData.ring) {
      scene.remove(airspaceMesh.userData.ring)
      airspaceMesh.userData.ring.geometry?.dispose()
      airspaceMesh.userData.ring.material?.dispose()
    }
    airspaceMesh = null
  }

  // 清除起点终点标记
  clearTrajectoryMarkers()

  // 清除轨迹点上的球体标记
  const objectsToRemove = []
  scene.traverse((object) => {
    if (object.userData?.isTrajectoryMarker) {
      objectsToRemove.push(object)
    }
  })
  objectsToRemove.forEach(obj => {
    scene.remove(obj)
    obj.geometry?.dispose()
    obj.material?.dispose()
  })

  trajectoryPoints.forEach(point => {
    scene.remove(point)
    point.geometry?.dispose()
    point.material?.dispose()
  })
  trajectoryPoints = []
  
  if (threeLayer) {
    threeLayer.needsUpdate = true
  }
}

const resetView = () => {
  if (!map) return
  map.setZoom(16)
  map.setPitch(45)
}

const focusAircraft = (aircraft) => {
  if (!map || !aircraft) return
  
  const lng = aircraft.location_lng || aircraft.locationLng
  const lat = aircraft.location_lat || aircraft.locationLat
  
  map.setCenter([lng, lat])
  map.setZoom(17)
}

// 打开发送通知弹窗
const openNotifyDialog = () => {
  console.log('点击发送通知按钮, selectedAircraft:', selectedAircraft.value)
  if (!selectedAircraft.value) {
    ElMessage.warning('请先选择飞行器')
    return
  }
  notifyForm.value = {
    title: '',
    customTitle: '',
    content: '',
    priority: 'normal'
  }
  showNotifyDialog.value = true
  console.log('弹窗状态:', showNotifyDialog.value)
}

// 点击发送指令按钮
const handleSendNotifyClick = () => {
  if (!hasRegisterInfo.value) {
    ElMessage.warning('当前飞行器无注册信息，请标记黑飞处理！')
    return
  }
  sendNotify()
}

// 发送通知
const sendNotify = async () => {
  const finalTitle = notifyForm.value.title === 'custom' ? notifyForm.value.customTitle : notifyForm.value.title
  
  if (!finalTitle.trim()) {
    ElMessage.warning('请选择或输入通知标题')
    return
  }
  if (!notifyForm.value.content.trim()) {
    ElMessage.warning('请输入通知内容')
    return
  }
  
  // 获取飞行器ID
  const aircraftId = selectedAircraft.value.id || selectedAircraft.value.aircraftId
  if (!aircraftId) {
    ElMessage.error('无法获取飞行器ID')
    return
  }
  
  // 构造通知对象
  const priorityMap = { 'normal': 1, 'important': 2, 'urgent': 3 }
  const notificationData = {
    title: finalTitle,
    content: notifyForm.value.content,
    notificationType: 'COMMAND',  // 指令类型通知
    targetType: 'AIRCRAFT',
    targetAircraftId: aircraftId,
    priority: priorityMap[notifyForm.value.priority] || 1,
    isPopup: notifyForm.value.priority === 'urgent' ? 1 : 0  // 紧急通知弹窗显示
  }
  
  try {
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch(`/api/admin/notifications/aircraft/${aircraftId}`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify(notificationData)
    })
    
    const result = await response.json()
    
    if (result.code === 200) {
      ElMessage.success('通知发送成功')
      showNotifyDialog.value = false
    } else {
      ElMessage.error(result.message || '通知发送失败')
    }
  } catch (err) {
    console.error('发送通知失败:', err)
    ElMessage.error('通知发送失败')
  }
}

const focusWarning = async (warning) => {
  // 首先查询违规飞行器详情，获取违规记录表中的准确位置信息
  try {
    let queryParams = '';
    if (warning.aircraftId) {
      queryParams = `?aircraftId=${warning.aircraftId}`;
    } else if (warning.aircraftNo) {
      queryParams = `?aircraftNo=${warning.aircraftNo}`;
    } else {
      // 如果没有飞行器信息，使用预警表中的位置
      if (!map || !warning.lng || !warning.lat) return;
      map.setCenter([warning.lng, warning.lat]);
      map.setZoom(17);
      return;
    }
    
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch(`/api/aircraft/abnormal/detail${queryParams}`, {
      headers: {
        'Authorization': `Bearer ${token}`
      }
    })
    
    const result = await response.json()
    if (result.code === 200 && result.data) {
      // 使用违规记录表中的经纬度坐标（result.data.locationLat, result.data.locationLng）
      const violationLat = result.data.locationLat;
      const violationLng = result.data.locationLng;
      
      // 如果有违规记录的位置信息，使用该位置聚焦地图
      if (violationLat && violationLng && map) {
        map.setCenter([violationLng, violationLat]);
        map.setZoom(17);
      }
      
      // 尝试从aircraftMeshes中获取飞行器信息
      const aircraftId = warning.aircraftId || result.data.aircraftInfo?.id;
      const aircraftInfo = aircraftMeshes.get(aircraftId);
      
      if (aircraftInfo) {
        const enriched = { ...aircraftInfo.data }
        enriched.violationRecordId = result.data.violationInfo?.id || aircraftInfo.data.violationRecordId
        enriched.isAbnormal = true
        selectAircraft(enriched)
        // 同时加载违规信息
        abnormalViolationInfo.value = result.data.violationInfo;
      } else {
        // 如果在aircraftMeshes中没有找到，构造飞行器数据
        const aircraftData = {
          id: aircraftId,
          aircraftNo: warning.aircraftNo || result.data.aircraftInfo?.aircraftNo,
          aircraftName: warning.aircraftName || result.data.aircraftInfo?.aircraftName,
          locationLat: violationLat,
          locationLng: violationLng,
          locationAltitude: result.data.altitude || 100,
          isAbnormal: true,
          violationType: result.data.violationInfo?.violationType,
          violationRecordId: result.data.violationInfo?.id || warning.violationRecordId,
          trajectory: result.data.trajectory
        }
        
        // 创建飞行器网格并添加到地图
        if (violationLat && violationLng && threeLayer && aircraftGroup) {
          let position;
          try {
            if (threeLayer.coordinateToVector3) {
              position = threeLayer.coordinateToVector3([violationLng, violationLat], result.data.altitude || 100);
            } else if (threeLayer.customCoords?.lngLatToCoord) {
              const coord = threeLayer.customCoords.lngLatToCoord([violationLng, violationLat]);
              position = new THREE.Vector3(coord[0], coord[1], result.data.altitude || 100);
            }
          } catch (err) {
            console.error('坐标转换失败:', err);
          }
          
          if (position) {
            const mesh = createAircraftMesh(aircraftData, result.data.altitude || 100, true);
            mesh.position.copy(position);
            mesh.scale.set(1, 1, 1);
            mesh.userData.aircraftId = aircraftId;
            mesh.userData.isAbnormal = true;
            mesh.userData.violationType = result.data.violationInfo?.violationType;
            mesh.userData.anomalyType = result.data.violationInfo?.violationType;
            mesh.userData.anomalyDescription = result.data.violationInfo?.description;
            
            aircraftGroup.add(mesh);
            aircraftMeshes.set(aircraftId, { mesh, data: aircraftData });
            threeLayer.needsUpdate = true;
          }
        }
        
        // 选中该飞行器
        selectAircraft(aircraftData);
        
        // 保存违规信息
        abnormalViolationInfo.value = result.data.violationInfo;
      }
    } else {
      // 如果查询失败，使用预警表中的位置作为后备方案
      if (!map || !warning.lng || !warning.lat) return;
      map.setCenter([warning.lng, warning.lat]);
      map.setZoom(17);
      ElMessage.warning('未能查询到违规飞行器详情');
    }
  } catch (err) {
    console.error('查询违规飞行器详情失败:', err);
    // 出错时使用预警表中的位置作为后备方案
    if (!map || !warning.lng || !warning.lat) return;
    map.setCenter([warning.lng, warning.lat]);
    map.setZoom(17);
    ElMessage.error('查询飞行器详情失败');
  }
}

const toggleLayerPanel = () => {
  showLayerPanel.value = !showLayerPanel.value
}

const toggleLayer = (layer) => {
  if (!scene) return
  
  if (layer.id === 'building' && buildingGroup) {
    buildingGroup.visible = layer.visible
  } else if (layer.id === 'aircraft' && aircraftGroup) {
    aircraftGroup.visible = layer.visible
  } else if (layer.id === 'noFlyZone' && airspaceGroup) {
    // 过滤禁飞区
    airspaceGroup.children.forEach(mesh => {
      if (mesh.userData?.type === 'PROHIBITED') {
        mesh.visible = layer.visible
      }
    })
  } else if (layer.id === 'restricted' && airspaceGroup) {
    airspaceGroup.children.forEach(mesh => {
      if (mesh.userData?.type === 'RESTRICTED') {
        mesh.visible = layer.visible
      }
    })
  } else if (layer.id === 'landingPoint' && landingPointGroup) {
    landingPointGroup.visible = layer.visible
  }
  
  if (threeLayer) {
    threeLayer.needsUpdate = true
  }
}

// ==================== 工具函数 ====================
const getBatteryClass = (battery) => {
  const value = battery || 0
  if (value < 15) return 'battery-critical'
  if (value < 30) return 'battery-low'
  return 'battery-ok'
}

const getFlightStatusClass = (status) => {
  switch (status) {
    case 'FLYING': return 'status-flying'
    case 'STANDBY': return 'status-standby'
    case 'ABNORMAL': return 'status-abnormal'
    default: return 'status-standby'
  }
}

const getFlightStatusText = (status) => {
  switch (status) {
    case 'FLYING': return '飞行中'
    case 'STANDBY': return '待机'
    case 'ABNORMAL': return '异常'
    default: return '未知'
  }
}

const getWarningLevelText = (level) => {
  switch (level?.toUpperCase()) {
    case 'CRITICAL': return '紧急'
    case 'HIGH': return '警告'
    case 'MEDIUM': return '注意'
    case 'LOW': return '提示'
    default: return '注意'
  }
}

const getWarningTitle = (type) => {
  switch (type) {
    case 'NO_FLY_ZONE': return '禁飞区预警'
    case 'NO_FLY': return '禁飞区预警'
    case 'UNREGISTERED': return '未知飞行器'
    case 'UNAUTHORIZED': return '违法起飞'
    case 'WEATHER': return '天气预警'
    case 'TRAFFIC_DENSITY': return '拥堵预警'
    case 'TRAFFIC': return '拥堵预警'
    case 'PROXIMITY': return '距离过近'
    case 'HIGH_SPEED': return '高速预警'
    case 'ALTITUDE_ABNORMAL': return '高度异常'
    case 'ALTITUDE_VIOLATION': return '高度违规'
    case 'GEOFENCE_BREACH': return '地理围栏偏航'
    default: return '系统预警'
  }
}

// 获取违规类型文本
const getViolationTypeText = (type) => {
  if (!type) return '未知'
  switch (type) {
    case 'UNREGISTERED': return '未注册飞行器'
    case 'INFO_INCOMPLETE': return '定位信息不全'
    case 'UNAUTHORIZED_TAKEOFF': return '非法起飞'
    case 'ROUTE_DEVIATION': return '航线偏离'
    case 'ALTITUDE_EXCEED': return '高度超限'
    case 'AIRSPACE_INTRUSION': return '空域入侵'
    case 'NO_APPROVAL': return '未审批飞行'
    case 'NO_FLY_ZONE_VIOLATION': return '闯入禁飞区'
    case 'HIGH_SPEED_VIOLATION': return '超速飞行'
    case 'ALTITUDE_VIOLATION': return '高度违规'
    case 'GEOFENCE_BREACH': return '地理围栏偏航'
    case 'OTHER': return '其他'
    default: return type
  }
}

const getPenaltyTypeText = (type) => {
  if (!type) return '未处罚'
  const map = {
    WARNING: '警告提醒',
    RECTIFY: '责令整改',
    SUSPEND_TASK: '暂停当前任务',
    FORCE_RETURN: '强制返航',
    FORCE_LAND: '强制降落',
    TEMP_NO_FLY: '临时禁飞',
    BLACKLIST: '黑名单标记',
    LAW_ENFORCEMENT: '移交执法/行政处罚'
  }
  return map[type] || type
}

// 获取严重程度文本

const getSeverityText = (severity) => {
  if (!severity) return '未知'
  switch (severity.toUpperCase()) {
    case 'MINOR': return '轻微'
    case 'MODERATE': return '中等'
    case 'MAJOR': return '严重'
    case 'CRITICAL': return '危急'
    default: return severity
  }
}

// 获取空域类型文本
const getAirspaceTypeText = (type) => {
  if (!type) return '未知'
  switch (type) {
    case 'PROHIBITED': return '禁飞区'
    case 'RESTRICTED': return '限制区'
    case 'OPEN': return '开放区'
    case 'CONTROLLED': return '管制区'
    default: return type
  }
}

// 获取空域类型样式类
const getAirspaceTypeClass = (type) => {
  if (!type) return 'type-unknown'
  switch (type) {
    case 'PROHIBITED': return 'type-prohibited'
    case 'RESTRICTED': return 'type-restricted'
    case 'OPEN': return 'type-open'
    case 'CONTROLLED': return 'type-controlled'
    default: return 'type-unknown'
  }
}

// 获取空域形状文本
const getAirspaceShapeText = (shape) => {
  if (!shape) return '未知'
  switch (shape) {
    case 'CIRCLE': return '圆形'
    case 'POLYGON': return '多边形'
    case 'POLYLINE': return '多边形'
    default: return shape
  }
}

const estimateFlightTime = (battery) => {
  const b = battery || 0
  return Math.round(b * 0.8) // 假设1%电量约0.8分钟
}

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hour = String(date.getHours()).padStart(2, '0')
  const minute = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}`
}

const updateTime = () => {
  const now = new Date()
  const h = String(now.getHours()).padStart(2, '0')
  const m = String(now.getMinutes()).padStart(2, '0')
  const s = String(now.getSeconds()).padStart(2, '0')
  currentTimeHM.value = `${h}:${m}:${s}`
  const y = now.getFullYear()
  const mo = String(now.getMonth() + 1).padStart(2, '0')
  const d = String(now.getDate()).padStart(2, '0')
  const weekDays = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
  const weekDay = weekDays[now.getDay()]
  currentDateStr.value = `${y}-${mo}-${d} ${weekDay}`
  currentTime.value = now.toLocaleString('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', second: '2-digit'
  })
}

const handleSearch = async () => {
  if (!searchKeyword.value.trim()) {
    ElMessage.warning('请输入搜索关键词')
    return
  }

  if (!map) {
    ElMessage.error('地图尚未加载完成')
    return
  }

  try {
    const token = localStorage.getItem('token') || userStore.token
    const response = await fetch('/api/location/search', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': token ? `Bearer ${token}` : ''
      },
      body: JSON.stringify({ keyword: searchKeyword.value.trim() })
    })
    const result = await response.json()

    if (result.code === 200 && result.data && result.data.success) {
      const locations = result.data.data
      if (locations && locations.length > 0) {
        const searchResult = locations[0]
        const locationStr = searchResult.location
        const [lng, lat] = locationStr.split(',').map(Number)
        const name = searchResult.name || searchResult.formatted_address || searchResult.address || '搜索结果'

        if (!isNaN(lng) && !isNaN(lat)) {
          map.setCenter([lng, lat])
          map.setZoom(16)

          const marker = new window.AMap.Marker({
            position: [lng, lat],
            title: name
          })

          if (window.searchMarker) {
            map.remove(window.searchMarker)
          }
          window.searchMarker = marker
          map.add(marker)

          ElMessage.success(`已定位到：${name}`)
        } else {
          ElMessage.error('位置坐标格式错误')
        }
      } else {
        ElMessage.error('未找到相关位置，请尝试其他关键词')
      }
    } else {
      ElMessage.error(result.message || '搜索失败，请尝试其他关键词')
    }
  } catch (error) {
    console.error('搜索位置失败:', error)
    ElMessage.error('搜索位置失败，请检查网络或稍后再试')
  }
}

const goToBackend = (path) => {
  console.log('跳转到:', path)
  // 如果当前在监控页面，跳转到审批中心
  if (path === '/admin' && route.path === '/admin/monitor') {
    router.push('/admin/approvals').catch(err => {
      console.error('路由跳转失败:', err)
    })
  } else {
    router.push(path).catch(err => {
      console.error('路由跳转失败:', err)
    })
  }
}

// 缩放
const zoomIn = () => {
  if (map) map.zoomIn()
}
const zoomOut = () => {
  if (map) map.zoomOut()
}

// 测距
let measureMarker1 = null
let measureMarker2 = null
let measurePolyline = null
let measureTextMarker = null

const toggleMeasure = () => {
  isMeasuring.value = !isMeasuring.value
  if (isMeasuring.value && map) {
    map.setDefaultCursor('crosshair')
    ElMessage.info('点击地图两点进行测距')
    clearMeasure()
    let measurePoints = []
    const handler = (e) => {
      const lng = e.lnglat.lng
      const lat = e.lnglat.lat
      const lnglat = [lng, lat]
      measurePoints.push(lnglat)
      if (measurePoints.length === 1) {
        const el = document.createElement('div')
        el.style.cssText = 'width:12px;height:12px;background:#00CFFF;border-radius:50%;border:2px solid #fff;box-shadow:0 0 8px #00CFFF;'
        measureMarker1 = new AMap.Marker({
          position: lnglat,
          content: el,
          offset: new AMap.Pixel(-6, -6),
          zIndex: 999
        })
        map.add(measureMarker1)
      }
      if (measurePoints.length === 2) {
        // 第二个点标记
        const el2 = document.createElement('div')
        el2.style.cssText = 'width:12px;height:12px;background:#FFD700;border-radius:50%;border:2px solid #fff;box-shadow:0 0 8px #FFD700;'
        measureMarker2 = new AMap.Marker({
          position: lnglat,
          content: el2,
          offset: new AMap.Pixel(-6, -6),
          zIndex: 999
        })
        map.add(measureMarker2)

        // 连线
        measurePolyline = new AMap.Polyline({
          path: measurePoints,
          strokeColor: '#00CFFF',
          strokeWeight: 2,
          strokeStyle: 'dashed',
          strokeDasharray: [6, 3],
          zIndex: 998
        })
        map.add(measurePolyline)

        // 距离计算
        const p1 = new AMap.LngLat(measurePoints[0][0], measurePoints[0][1])
        const p2 = new AMap.LngLat(measurePoints[1][0], measurePoints[1][1])
        const dist = p1.distance(p2)
        const distText = dist >= 1000 ? `${(dist / 1000).toFixed(2)} km` : `${dist.toFixed(1)} m`
        const mid = [(measurePoints[0][0] + measurePoints[1][0]) / 2, (measurePoints[0][1] + measurePoints[1][1]) / 2]

        // 距离标签用Marker
        const labelEl = document.createElement('div')
        labelEl.style.cssText = 'background:rgba(10,40,80,0.9);color:#00CFFF;font-size:12px;font-weight:bold;padding:4px 10px;border-radius:4px;border:1px solid rgba(0,207,255,0.4);white-space:nowrap;font-family:Rajdhani,sans-serif;box-shadow:0 0 8px rgba(0,207,255,0.3);'
        labelEl.textContent = distText
        measureTextMarker = new AMap.Marker({
          position: mid,
          content: labelEl,
          offset: new AMap.Pixel(-30, -12),
          zIndex: 999
        })
        map.add(measureTextMarker)

        ElMessage.success(`距离: ${distText}`)
        map.setDefaultCursor('')
        isMeasuring.value = false
        map.off('click', handler)
        setTimeout(() => clearMeasure(), 3000)
      }
    }
    map.on('click', handler)
  } else {
    clearMeasure()
  }
}

const clearMeasure = () => {
  if (measureMarker1) { map.remove(measureMarker1); measureMarker1 = null }
  if (measureMarker2) { map.remove(measureMarker2); measureMarker2 = null }
  if (measurePolyline) { map.remove(measurePolyline); measurePolyline = null }
  if (measureTextMarker) { map.remove(measureTextMarker); measureTextMarker = null }
  if (map) map.setDefaultCursor('')
}

// 高度层信息
const showAltitudeInfo = () => {
  altitudeInfoVisible.value = !altitudeInfoVisible.value
  weatherInfoVisible.value = false
  updateCameraAltitude()
}

const updateCameraAltitude = () => {
  if (!map || !threeLayer) return
  try {
    const pitch = map.getPitch?.() || 0
    const zoom = map.getZoom?.() || 15
    // 估算相机高度
    const baseAlt = Math.pow(2, 21 - zoom) * 10
    currentCameraAlt.value = Math.round(baseAlt)
    if (currentCameraAlt.value <= 120) currentAltLayer.value = '低空层 (0-120m)'
    else if (currentCameraAlt.value <= 300) currentAltLayer.value = '中低层 (120-300m)'
    else if (currentCameraAlt.value <= 600) currentAltLayer.value = '中高层 (300-600m)'
    else currentAltLayer.value = '高空层 (>600m)'
  } catch {}
}

// 天气浮层
const showWeatherInfo = () => {
  weatherInfoVisible.value = !weatherInfoVisible.value
  showLayerPanel.value = false
  altitudeInfoVisible.value = false
  loadWeatherData()
}

// ==================== 尾迹查看模式 ====================
let trailGroup = null
let corridorGroup = null

// 切换轨迹显示/隐藏
const toggleTrailVisibility = () => {
  showTrailMode.value = !showTrailMode.value
  if (showTrailMode.value) {
    // 显示轨迹 - 重新加载所有飞行器轨迹
    renderTrails()
  } else {
    // 隐藏轨迹 - 清除所有轨迹
    clearTrails()
    clearRealtimeTrajectories() // 清除实时轨迹
    clearCorridors()
    if (threeLayer) threeLayer.needsUpdate = true
  }
}

const clearAllTrails = () => {
  showTrailMode.value = false
  clearTrails()
  clearRealtimeTrajectories() // 清除实时轨迹
  clearCorridors()
  if (threeLayer) threeLayer.needsUpdate = true
}

const clearTrails = () => {
  if (trailGroup) {
    while (trailGroup.children.length) {
      const child = trailGroup.children[0]
      child.geometry?.dispose()
      child.material?.dispose()
      trailGroup.remove(child)
    }
  }
}

const clearCorridors = () => {
  if (corridorGroup) {
    while (corridorGroup.children.length) {
      const child = corridorGroup.children[0]
      child.geometry?.dispose()
      child.material?.dispose()
      corridorGroup.remove(child)
    }
  }
}

// 渲染飞行器尾迹（回推7个历史点路径）
const renderTrails = async () => {
  clearTrails()
  clearRealtimeTrajectories() // 清除实时轨迹，避免重复渲染
  if (!trailGroup || !threeLayer) return

  try {
    const token = userStore.token || localStorage.getItem('token')
    const response = await fetch('/api/aircraft/realtime', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()
    if (result.code !== 200 || !result.data) return

    const allPositions = result.data.positions || []
    const normalAircraft = result.data.normalAircraft || []
    const abnormalAircraft = result.data.abnormalAircraft || []
    const flyingPositions = allPositions.filter(a => {
      const status = a.flightStatus || a.flight_status
      return status === 'FLYING'
    })

    const abnormalIds = new Set(abnormalAircraft.map(a => a.id))

    flyingPositions.forEach(aircraft => {
      const routePointsText = aircraft.realRoutePoints || aircraft.real_route_points
      if (!routePointsText) return

      const fallbackAlt = aircraft.locationAltitude || aircraft.location_altitude || 100
      const allPoints = parseRealtimeRoutePoints(routePointsText, fallbackAlt)
      // 取最后7个点
      const points = allPoints.slice(-7)
      if (points.length < 2) return

      const positions = []
      points.forEach(point => {
        let position
        if (threeLayer.coordinateToVector3) {
          position = threeLayer.coordinateToVector3([point.lng, point.lat], point.alt)
        } else if (threeLayer.customCoords?.lngLatToCoord) {
          const coord = threeLayer.customCoords.lngLatToCoord([point.lng, point.lat])
          position = new THREE.Vector3(coord[0], coord[1], point.alt)
        }
        if (position) positions.push(position)
      })

      if (positions.length < 2) return

      const aircraftId = aircraft.aircraftId || aircraft.id
      const isAbnormal = abnormalIds.has(aircraftId)

      const mesh = createTrajectoryTubeMesh(positions, {
        color: isAbnormal ? 0xff4d4f : 0x00ffcc,
        opacity: 0.7,
        radius: isAbnormal ? 6 : 4,
        depthTest: true,
        depthWrite: false
      })
      if (!mesh) return
      mesh.userData.isTrail = true
      mesh.userData.aircraftId = aircraftId
      trailGroup.add(mesh)
    })

    // 同时渲染实时轨迹
    renderRealtimeTrajectories([...normalAircraft, ...abnormalAircraft])
  } catch (e) {
    console.error('渲染尾迹失败', e)
  }
}

// 渲染航线走廊（飞行计划的允许范围）
const renderCorridors = async () => {
  clearCorridors()
  if (!corridorGroup || !threeLayer) return

  try {
    const token = userStore.token || localStorage.getItem('token')
    // 获取正在执行的飞行任务
    const response = await fetch('/api/tasks/executing', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const result = await response.json()
    if (result.code !== 200 || !result.data) return

    const tasks = result.data || []
    tasks.forEach(task => {
      const routeMeta = task.routePlanMeta || task.route_plan_meta
      const waypoints = task.waypoints || task.waypoint_list
      if (!waypoints) return

      let wpList = []
      try {
        wpList = typeof waypoints === 'string' ? JSON.parse(waypoints) : waypoints
      } catch { return }
      if (!Array.isArray(wpList) || wpList.length < 2) return

      // 获取走廊半径（默认50米）
      let corridorRadius = 50
      if (routeMeta) {
        const meta = typeof routeMeta === 'string' ? JSON.parse(routeMeta) : routeMeta
        corridorRadius = meta.corridorRadius || meta.corridor_radius || 50
      }

      // 渲染航线走廊（绿色粒子效果）
      const positions3D = []
      wpList.forEach(wp => {
        const lng = wp.lng || wp.longitude
        const lat = wp.lat || wp.latitude
        const alt = wp.alt || wp.altitude || 100
        if (!lng || !lat) return

        let position
        if (threeLayer.coordinateToVector3) {
          position = threeLayer.coordinateToVector3([lng, lat], alt)
        } else if (threeLayer.customCoords?.lngLatToCoord) {
          const coord = threeLayer.customCoords.lngLatToCoord([lng, lat])
          position = new THREE.Vector3(coord[0], coord[1], alt)
        }
        if (position) positions3D.push({ pos: position, lng, lat, alt })
      })

      if (positions3D.length < 2) return

      // 沿航点创建圆柱体走廊
      positions3D.forEach((wp, i) => {
        // 在每个航点画一个半透明绿色圆柱
        const segGeo = new THREE.CylinderGeometry(corridorRadius, corridorRadius, 10, 16, 1, true)
        const segMat = new THREE.MeshBasicMaterial({
          color: 0x00ff88,
          transparent: true,
          opacity: 0.08,
          side: THREE.DoubleSide,
          depthWrite: false
        })
        const cylinder = new THREE.Mesh(segGeo, segMat)
        cylinder.position.copy(wp.pos)
        cylinder.userData.isCorridor = true
        cylinder.userData.taskId = task.id
        corridorGroup.add(cylinder)

        // 粒子边缘效果
        const particleCount = 60
        const pGeo = new THREE.BufferGeometry()
        const pPositions = new Float32Array(particleCount * 3)
        for (let p = 0; p < particleCount; p++) {
          const angle = (p / particleCount) * Math.PI * 2
          const r = corridorRadius * (0.9 + Math.random() * 0.2)
          pPositions[p * 3] = Math.cos(angle) * r
          pPositions[p * 3 + 1] = (Math.random() - 0.5) * 10
          pPositions[p * 3 + 2] = Math.sin(angle) * r
        }
        pGeo.setAttribute('position', new THREE.BufferAttribute(pPositions, 3))
        const pMat = new THREE.PointsMaterial({
          color: 0x00ff88,
          size: 3,
          transparent: true,
          opacity: 0.4,
          depthWrite: false,
          sizeAttenuation: true
        })
        const particles = new THREE.Points(pGeo, pMat)
        particles.position.copy(wp.pos)
        particles.userData.isCorridor = true
        particles.userData.taskId = task.id
        corridorGroup.add(particles)
      })

      // 航线之间的连接线（预计飞行轨迹）
      const linePoints = positions3D.map(p => p.pos)
      const lineGeo = new THREE.BufferGeometry().setFromPoints(linePoints)
      const lineMat = new THREE.LineBasicMaterial({
        color: 0x00ff88,
        transparent: true,
        opacity: 0.5,
        linewidth: 2
      })
      const line = new THREE.Line(lineGeo, lineMat)
      line.userData.isCorridor = true
      line.userData.taskId = task.id
      corridorGroup.add(line)
    })
  } catch (e) {
    console.error('渲染航线走廊失败', e)
  }
}

const handleLogout = async () => {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/login')
  } catch {}
}

// ==================== 建筑渲染 ====================
const shouldShowBuildings = (zoom) => zoom >= 15

const getMaxBuildingsByZoom = (zoom) => {
  if (zoom >= 18) return 1000
  if (zoom >= 17) return 2000
  if (zoom >= 16) return 4000
  if (zoom >= 15) return 6000
  return 0
}

const getBuildingRenderProfile = (zoom) => {
  const maxBuildings = getMaxBuildingsByZoom(zoom)

  if (zoom >= 18) {
    return { maxBuildings, bufferFactor: 1.25, batchSize: 120, detailLevel: 'high' }
  }
  if (zoom >= 17) {
    return { maxBuildings, bufferFactor: 1.15, batchSize: 160, detailLevel: 'medium' }
  }
  if (zoom >= 16) {
    return { maxBuildings, bufferFactor: 1.08, batchSize: 220, detailLevel: 'medium' }
  }

  return { maxBuildings, bufferFactor: 1.02, batchSize: 280, detailLevel: 'low' }
}

const getSimplifyToleranceByDetail = (detailLevel) => {
  if (detailLevel === 'high') return 0.000005
  if (detailLevel === 'medium') return 0.00002
  return 0.00005
}

const shouldUpdate = () => {
  const newZoom = map?.getZoom?.() ?? null
  const focusPoint = getViewportFocusPoint()
  if (!focusPoint) return true

  if (!lastCenter || lastZoom === null) {
    lastCenter = { lng: focusPoint.lng, lat: focusPoint.lat }
    lastZoom = newZoom
    return true
  }

  const diff = Math.abs(focusPoint.lng - lastCenter.lng) + Math.abs(focusPoint.lat - lastCenter.lat)
  const zoomChanged = newZoom !== null && Math.abs(newZoom - lastZoom) >= 0.15
  const should = diff > 0.00015 || zoomChanged
  if (should) {
    lastCenter = { lng: focusPoint.lng, lat: focusPoint.lat }
    lastZoom = newZoom
  }
  return should
}

const simplifyPolygon = (coords, tolerance = 0.00001) => {
  if (coords.length <= 4) return coords
  
  // 使用 Douglas-Peucker 算法进行智能简化
  const perpendicularDistance = (point, lineStart, lineEnd) => {
    const dx = lineEnd[0] - lineStart[0]
    const dy = lineEnd[1] - lineStart[1]
    const mag = Math.sqrt(dx * dx + dy * dy)
    if (mag === 0) return Math.sqrt(Math.pow(point[0] - lineStart[0], 2) + Math.pow(point[1] - lineStart[1], 2))
    const u = ((point[0] - lineStart[0]) * dx + (point[1] - lineStart[1]) * dy) / (mag * mag)
    const closestX = lineStart[0] + u * dx
    const closestY = lineStart[1] + u * dy
    return Math.sqrt(Math.pow(point[0] - closestX, 2) + Math.pow(point[1] - closestY, 2))
  }
  
  const douglasPeucker = (points, tol) => {
    if (points.length <= 2) return points
    
    let maxDist = 0
    let maxIndex = 0
    const first = points[0]
    const last = points[points.length - 1]
    
    for (let i = 1; i < points.length - 1; i++) {
      const dist = perpendicularDistance(points[i], first, last)
      if (dist > maxDist) {
        maxDist = dist
        maxIndex = i
      }
    }
    
    if (maxDist > tol) {
      const left = douglasPeucker(points.slice(0, maxIndex + 1), tol)
      const right = douglasPeucker(points.slice(maxIndex), tol)
      return left.slice(0, -1).concat(right)
    }
    
    return [first, last]
  }
  
  const simplified = douglasPeucker(coords, tolerance)
  // 确保首尾相连
  if (simplified.length > 0 && (
      simplified[0][0] !== simplified[simplified.length - 1][0] || 
      simplified[0][1] !== simplified[simplified.length - 1][1])) {
    simplified.push([...simplified[0]])
  }
  
  return simplified.length >= 3 ? simplified : coords
}

let mergedMesh = null
let renderedBuildingIds = new Set()
let buildingMaterial = null // 缓存材质
let isRenderingBuildings = false // 防止重复渲染
const geometryCache = new Map()
const MAX_CACHE_SIZE = 2500

const BUILDING_GRADIENT_COLOR_TOP = '#85e8ff'
const BUILDING_GRADIENT_COLOR_BOTTOM = '#111f47'
const BUILDING_GRADIENT_Z_MIN = 0
const BUILDING_GRADIENT_Z_MAX = 150
const BUILDING_GRADIENT_LAYER_COUNT = 20
const BUILDING_GRADIENT_EASE_EXPONENT = 1
const BUILDING_EDGE_HIGHLIGHT_COLOR = '#66e3ff'
const BUILDING_EDGE_HIGHLIGHT_OPACITY = 0.46
const BUILDING_BREATH_SPEED = 1.15
const BUILDING_BREATH_MIN_OPACITY = 0.92
const BUILDING_BREATH_MAX_OPACITY = 2.05
const AIRSPACE_BREATH_SPEED = 1.25
const AIRSPACE_BREATH_MIN_OPACITY = 0.78
const AIRSPACE_BREATH_MAX_OPACITY = 1.45

const getBuildingHeightRatioByGlobalZ = (z) => {
  const min = BUILDING_GRADIENT_Z_MIN
  const max = BUILDING_GRADIENT_Z_MAX
  if (!Number.isFinite(z)) return 0
  if (!Number.isFinite(min) || !Number.isFinite(max) || max <= min) return 0
  const t = Math.min(1, Math.max(0, (z - min) / (max - min)))
  const exponent = Number.isFinite(BUILDING_GRADIENT_EASE_EXPONENT) && BUILDING_GRADIENT_EASE_EXPONENT > 0
    ? BUILDING_GRADIENT_EASE_EXPONENT
    : 1
  let ratio = Math.pow(t, exponent)

  const layers = BUILDING_GRADIENT_LAYER_COUNT
  if (Number.isFinite(layers) && layers > 1) {
    const stepped = Math.floor(ratio * layers) / layers
    ratio = ratio >= 1 ? 1 : stepped
  }

  return Math.min(1, Math.max(0, ratio))
}

// 创建或获取缓存的建筑材质
const getBuildingMaterial = () => {
  if (!buildingMaterial) {
    buildingMaterial = new THREE.ShaderMaterial({
      uniforms: {
        uColorBottom: { value: new THREE.Color(BUILDING_GRADIENT_COLOR_BOTTOM) },
        uColorTop: { value: new THREE.Color(BUILDING_GRADIENT_COLOR_TOP) }
      },
      vertexShader: `
        attribute float aBuildingHeight;
        varying float vHeight;
        void main() {
          vHeight = aBuildingHeight;
          gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0);
        }
      `,
      fragmentShader: `
        uniform vec3 uColorBottom;
        uniform vec3 uColorTop;
        varying float vHeight;
        void main() {
          float h = clamp(vHeight, 0.0, 1.0);
          vec3 baseColor = mix(uColorBottom, uColorTop, h);
          gl_FragColor = vec4(baseColor, 1.0);
        }
      `,
      side: THREE.DoubleSide
    })
  }
  return buildingMaterial
}

const getGeometrySignature = (feature) => {
  const geometry = feature?.geometry
  const ring = geometry?.type === 'MultiPolygon'
    ? geometry?.coordinates?.[0]?.[0]
    : geometry?.coordinates?.[0]

  if (!ring?.length) return 'unknown-geometry'

  const first = ring[0] || []
  const middle = ring[Math.floor(ring.length / 2)] || []
  const last = ring[ring.length - 1] || []
  return `${geometry.type}_${ring.length}_${first[0] ?? ''}_${first[1] ?? ''}_${middle[0] ?? ''}_${middle[1] ?? ''}_${last[0] ?? ''}_${last[1] ?? ''}`
}

const getCacheKey = (feature, isProjected, detailLevel) => {
  const props = feature.properties || {}
  const stableId = props.merged_id || props.id || props.osm_id || props.objectid || props.OBJECTID || props.building_id || getGeometrySignature(feature)
  return `${isProjected ? 'projected' : 'plain'}_${detailLevel}_${stableId}_${props.Height || '0'}`
}

const getGeometryCacheEntry = (cacheKey) => {
  const cached = geometryCache.get(cacheKey)
  if (!cached) return null
  geometryCache.delete(cacheKey)
  geometryCache.set(cacheKey, cached)
  return cached
}

const setGeometryCacheEntry = (cacheKey, geometry) => {
  if (!geometry) return
  if (geometryCache.has(cacheKey)) {
    geometryCache.get(cacheKey)?.dispose?.()
    geometryCache.delete(cacheKey)
  }
  geometryCache.set(cacheKey, geometry)

  while (geometryCache.size > MAX_CACHE_SIZE) {
    const oldestKey = geometryCache.keys().next().value
    if (!oldestKey) break
    geometryCache.get(oldestKey)?.dispose?.()
    geometryCache.delete(oldestKey)
  }
}

const quantizeByStep = (value, step) => {
  if (!Number.isFinite(value) || !Number.isFinite(step) || step <= 0) return value
  return Math.round(value / step) * step
}

const getBackendBuildingsCacheKey = ({ centerLng, centerLat, squareSize, zoom, maxBuildings }) => {
  const quantizeStep = Math.max(squareSize / 3, 0.0012)
  const sizeStep = Math.max(squareSize / 4, 0.0012)
  const zoomBucket = Math.round(zoom * 2) / 2

  return [
    zoomBucket.toFixed(1),
    maxBuildings,
    quantizeByStep(centerLng, quantizeStep).toFixed(5),
    quantizeByStep(centerLat, quantizeStep).toFixed(5),
    quantizeByStep(squareSize, sizeStep).toFixed(5)
  ].join(':')
}

const getCachedBackendBuildings = (cacheKey) => {
  const cached = backendBuildingsCache.get(cacheKey)
  if (!cached) return null

  if (Date.now() - cached.timestamp > BACKEND_BUILDING_CACHE_TTL) {
    backendBuildingsCache.delete(cacheKey)
    return null
  }

  backendBuildingsCache.delete(cacheKey)
  backendBuildingsCache.set(cacheKey, cached)
  return cached
}

const setCachedBackendBuildings = (cacheKey, payload) => {
  backendBuildingsCache.set(cacheKey, {
    ...payload,
    timestamp: Date.now()
  })

  while (backendBuildingsCache.size > MAX_BACKEND_BUILDING_CACHE_SIZE) {
    const oldestKey = backendBuildingsCache.keys().next().value
    if (!oldestKey) break
    backendBuildingsCache.delete(oldestKey)
  }
}

const isRenderTaskStale = (renderTaskId) => renderTaskId !== latestBuildingRenderTaskId

const cancelBuildingRender = (geometries = [], scheduleNext = needRerenderAfterCurrentFrame) => {
  geometries.forEach(geometry => geometry?.dispose?.())
  isRenderingBuildings = false

  // 取消渲染时也要隐藏loading
  if (loading.value) {
    loading.value = false
  }

  if (scheduleNext) {
    needRerenderAfterCurrentFrame = false
    requestAnimationFrame(() => renderBuildings())
  }
}

const scheduleRenderBuildings = () => {
  if (buildingRenderTimer) {
    clearTimeout(buildingRenderTimer)
  }
  buildingRenderTimer = setTimeout(() => {
    buildingRenderTimer = null
    renderBuildings()
  }, BUILDING_RENDER_DEBOUNCE_MS)
}

// 建筑缓存更新调度
let cacheUpdateTimer = null
const CACHE_UPDATE_DEBOUNCE_MS = 500  // 缓存更新防抖时间

const scheduleCacheUpdate = () => {
  if (cacheUpdateTimer) {
    clearTimeout(cacheUpdateTimer)
  }
  cacheUpdateTimer = setTimeout(() => {
    cacheUpdateTimer = null
    updateBuildingCache()
  }, CACHE_UPDATE_DEBOUNCE_MS)
}

const updateBuildingCache = async () => {
  if (!map || !cachedBounds.value) return

  const center = map.getCenter()
  const currentCenter = [center.lng, center.lat]

  // 计算当前中心到缓存边界的最小距离
  const centerToBoundsMinLat = cachedBounds.value.minLat
  const centerToBoundsMaxLat = cachedBounds.value.maxLat
  const centerToBoundsMinLng = cachedBounds.value.minLng
  const centerToBoundsMaxLng = cachedBounds.value.maxLng

  const latDistToMin = Math.abs(currentCenter[1] - centerToBoundsMinLat)
  const latDistToMax = Math.abs(currentCenter[1] - centerToBoundsMaxLat)
  const lngDistToMin = Math.abs(currentCenter[0] - centerToBoundsMinLng)
  const lngDistToMax = Math.abs(currentCenter[0] - centerToBoundsMaxLng)

  const minDistMeters = Math.min(
    degreesToMeters(currentCenter[1], latDistToMin),
    degreesToMeters(currentCenter[1], latDistToMax),
    degreesToMeters(currentCenter[1], lngDistToMin),
    degreesToMeters(currentCenter[1], lngDistToMax)
  )

  // 如果距离缓存边界小于预加载边距，则需要更新缓存
  if (minDistMeters < PRELOAD_MARGIN_M) {
    console.log(`距离缓存边界 ${minDistMeters.toFixed(0)}m，正在更新缓存...`)

    // 计算新的缓存边界（以当前中心为圆心，5km 半径）
    const newBounds = calculateBoundsAroundPoint(currentCenter, CACHE_RADIUS_M)

    // 计算需要预加载的新区域（新缓存范围减去旧缓存范围）
    const newBuildingsToCache = []
    if (USE_FRONTEND_BUILDING_LOADER && geojsonData) {
      geojsonData.features.forEach(feature => {
        const center = getBuildingCenter(feature)
        if (center && isPointInBounds(center, newBounds)) {
          const id = feature.properties?.id || feature.properties?.OBJECTID || Math.random().toString(36).substr(2, 9)
          if (!buildingCache.value.has(id)) {
            newBuildingsToCache.push(feature)
            buildingCache.value.set(id, feature)
          }
        }
      })

      console.log(`缓存更新完成，新增 ${newBuildingsToCache.length} 栋建筑`)
    }

    // 更新缓存边界
    cachedBounds.value = newBounds

    // 可选：清理太远的缓存建筑（保留 2 倍缓存半径范围内的建筑）
    // cleanDistantBuildings(currentCenter, CACHE_RADIUS_M * 2)
  }
}

// 清理距离过远的缓存建筑（可选功能）
const cleanDistantBuildings = (center, maxDistanceMeters) => {
  if (!USE_FRONTEND_BUILDING_LOADER) return

  let cleanedCount = 0
  const maxDistanceLat = metersToDegrees(center[1], maxDistanceMeters)
  const maxDistanceLng = metersToDegrees(center[1], maxDistanceMeters)

  const idsToRemove = []
  buildingCache.value.forEach((building, id) => {
    const buildingCenter = getBuildingCenter(building)
    if (buildingCenter) {
      const latDist = Math.abs(buildingCenter[1] - center[1])
      const lngDist = Math.abs(buildingCenter[0] - center[0])

      if (latDist > maxDistanceLat || lngDist > maxDistanceLng) {
        idsToRemove.push(id)
      }
    }
  })

  idsToRemove.forEach(id => {
    buildingCache.value.delete(id)
    cleanedCount++
  })

  if (cleanedCount > 0) {
    console.log(`清理了 ${cleanedCount} 栋超出范围的缓存建筑`)
  }
}

const renderBuildings = async () => {
  if (!map || !threeLayer || !scene || !buildingGroup) return

  const renderTaskId = ++latestBuildingRenderTaskId
  if (isRenderingBuildings) {
    needRerenderAfterCurrentFrame = true
    if (buildingFetchController) {
      buildingFetchController.abort()
      buildingFetchController = null
    }
    return
  }

  const zoom = map.getZoom()
  if (!shouldShowBuildings(zoom)) {
    if (mergedMesh) {
      buildingGroup.remove(mergedMesh)
      mergedMesh.geometry?.dispose()
      mergedMesh = null
    }
    buildingGroup.children.forEach(child => {
      if (child.geometry) child.geometry.dispose()
    })
    buildingGroup.children.length = 0
    buildingCountText.value = '0'
    // 缩放级别不够显示建筑时，也要隐藏loading
    if (loading.value) {
      loading.value = false
    }
    return
  }

  const bounds = map.getBounds()
  if (!bounds) return

  if (USE_FRONTEND_BUILDING_LOADER) {
    if (!spatialIndex || !shouldUpdate()) return
  } else if (!shouldUpdate()) {
    return
  }

  isRenderingBuildings = true

  lastBounds = bounds
  const focusPoint = getViewportFocusPoint() || bounds.getCenter()
  lastCenter = { lng: focusPoint.lng, lat: focusPoint.lat }
  updateViewInfo()

  const { maxBuildings, bufferFactor, batchSize, detailLevel } = getBuildingRenderProfile(zoom)
  const simplifyTolerance = getSimplifyToleranceByDetail(detailLevel)

  const sw = bounds.getSouthWest()
  const ne = bounds.getNorthEast()
  const lngRange = ne.lng - sw.lng
  const latRange = ne.lat - sw.lat
  const maxRange = Math.max(lngRange, latRange)
  const squareSize = maxRange * bufferFactor / 2
  const centerLng = focusPoint.lng
  const centerLat = focusPoint.lat

  let featuresToRender = []
  let isProjected = false

  if (USE_FRONTEND_BUILDING_LOADER) {
    const visible = spatialIndex.tree.search({
      minX: centerLng - squareSize,
      minY: centerLat - squareSize,
      maxX: centerLng + squareSize,
      maxY: centerLat + squareSize
    })

    const focusLngLat = getViewportFocusPoint() || map.getCenter()
    const sortedVisible = visible.map(item => {
      const cLng = (item.minX + item.maxX) / 2
      const cLat = (item.minY + item.maxY) / 2
      return { ...item, distance: Math.sqrt(Math.pow(cLng - focusLngLat.lng, 2) + Math.pow(cLat - focusLngLat.lat, 2)) }
    }).sort((a, b) => a.distance - b.distance)

    featuresToRender = sortedVisible.slice(0, maxBuildings)
    isProjected = spatialIndex.isProjected
  } else {
    const backendCacheKey = getBackendBuildingsCacheKey({ centerLng, centerLat, squareSize, zoom, maxBuildings })
    const cachedResult = getCachedBackendBuildings(backendCacheKey)

    if (cachedResult) {
      featuresToRender = cachedResult.featuresToRender
      isProjected = cachedResult.isProjected
    } else {
      try {
        const minLng = centerLng - squareSize
        const minLat = centerLat - squareSize
        const maxLng = centerLng + squareSize
        const maxLat = centerLat + squareSize

        if (buildingFetchController) {
          buildingFetchController.abort()
        }
        buildingFetchController = new AbortController()

        const requestUrl = `/api/buildings/in-bounds?minLng=${minLng}&minLat=${minLat}&maxLng=${maxLng}&maxLat=${maxLat}&maxCount=${maxBuildings}`
        const response = await fetch(requestUrl, { signal: buildingFetchController.signal })
        const result = await response.json()
        buildingFetchController = null

        if (isRenderTaskStale(renderTaskId)) {
          cancelBuildingRender([])
          return
        }

        if (result.code === 200 && result.data && result.data.buildings) {
          featuresToRender = result.data.buildings.map(b => ({
            feature: b.feature,
            isProjected: b.isProjected
          }))
          isProjected = featuresToRender.length > 0 ? !!featuresToRender[0].isProjected : false

          setCachedBackendBuildings(backendCacheKey, {
            featuresToRender,
            isProjected
          })
        }
      } catch (err) {
        buildingFetchController = null
        if (err?.name !== 'AbortError') {
          console.error('从后端获取建筑数据失败:', err)
        }
        cancelBuildingRender([], err?.name === 'AbortError' || isRenderTaskStale(renderTaskId))
        return
      }
    }
  }

  if (isRenderTaskStale(renderTaskId)) {
    cancelBuildingRender([])
    return
  }

  const geometries = []
  const totalBuildings = featuresToRender.length

  if (totalBuildings === 0) {
    finalizeBuildingMesh([])
    return
  }

  const processBatch = (startIndex) => {
    if (isRenderTaskStale(renderTaskId)) {
      cancelBuildingRender(geometries)
      return
    }

    const endIndex = Math.min(startIndex + batchSize, totalBuildings)

    for (let i = startIndex; i < endIndex; i++) {
      if (isRenderTaskStale(renderTaskId)) {
        cancelBuildingRender(geometries)
        return
      }

      const item = featuresToRender[i]
      const feature = item.feature
      let polygonCoords = []

      if (feature.geometry.type === 'MultiPolygon') {
        polygonCoords = feature.geometry.coordinates[0][0]
      } else if (feature.geometry.type === 'Polygon') {
        polygonCoords = feature.geometry.coordinates[0]
      }

      if (polygonCoords.length === 0) continue

      const featureIsProjected = Boolean(isProjected || item.isProjected)
      const cacheKey = getCacheKey(feature, featureIsProjected, detailLevel)
      const cachedGeometry = getGeometryCacheEntry(cacheKey)
      if (cachedGeometry) {
        geometries.push(cachedGeometry.clone())
        continue
      }

      let processedCoords = polygonCoords
      if (featureIsProjected) {
        processedCoords = polygonCoords.map(c => {
          const wgs84 = mercatorToLngLat(c[0], c[1])
          return wgs84ToGcj02(wgs84[0], wgs84[1])
        })
      }

      const result = createBuildingGeometry(feature, processedCoords, simplifyTolerance)
      if (!result?.geometry) continue

      const { geometry, centerX, centerY } = result
      const positions = geometry.attributes.position.array

      for (let j = 0; j < positions.length; j += 3) {
        positions[j] += centerX
        positions[j + 1] += centerY
      }

      geometry.attributes.position.needsUpdate = true
      const boundsInfo = setGeometryBoundsSafely(geometry)
      if (!boundsInfo) {
        geometry.dispose()
        continue
      }

      const { bbox, sphere } = boundsInfo
      if (!bbox || !sphere || !Number.isFinite(sphere.radius)) {
        geometry.dispose()
        continue
      }

      const posAttr = geometry.attributes.position
      const ratios = new Float32Array(posAttr.count)
      const positionArray = posAttr.array
      for (let j = 0, idx = 0; j < positionArray.length; j += 3, idx++) {
        ratios[idx] = getBuildingHeightRatioByGlobalZ(positionArray[j + 2])
      }
      geometry.setAttribute('aBuildingHeight', new THREE.BufferAttribute(ratios, 1))

      setGeometryCacheEntry(cacheKey, geometry.clone())
      geometries.push(geometry)
    }

    if (endIndex < totalBuildings) {
      requestAnimationFrame(() => processBatch(endIndex))
    } else if (isRenderTaskStale(renderTaskId)) {
      cancelBuildingRender(geometries)
    } else {
      finalizeBuildingMesh(geometries)
    }
  }

  processBatch(0)
}

// 完成建筑网格创建
const finalizeBuildingMesh = (geometries) => {
  if (geometries.length === 0) {
    if (mergedMesh) {
      buildingGroup.remove(mergedMesh)
      mergedMesh.geometry?.dispose()
      mergedMesh = null
    }
    buildingCountText.value = '0'
    isRenderingBuildings = false
    if (threeLayer) threeLayer.needsUpdate = true
    // 建筑加载完成，隐藏loading
    if (loading.value) {
      loading.value = false
    }
    return
  }

  // 使用缓存的材质
  const material = getBuildingMaterial()

  // 合并几何体
  const mergedGeometry = mergeGeometriesManual(geometries)
  const mergedBounds = mergedGeometry ? setGeometryBoundsSafely(mergedGeometry) : null

  if (mergedGeometry && mergedBounds) {
    const oldMesh = mergedMesh
    mergedMesh = new THREE.Mesh(mergedGeometry, material)
    buildingGroup.add(mergedMesh)
    if (oldMesh) {
      buildingGroup.remove(oldMesh)
      oldMesh.geometry?.dispose()
    }
    
    const buildingLayer = layerList.value.find(l => l.id === 'building')
    if (buildingLayer) {
      buildingLayer.count = geometries.length
    }
    buildingCountText.value = `${geometries.length}`
  }
  
  // 清理临时几何体
  geometries.forEach(g => g.dispose())
  
  isRenderingBuildings = false
  
  if (threeLayer) {
    threeLayer.needsUpdate = true
  }

  // 建筑加载完成，隐藏loading
  if (loading.value) {
    loading.value = false
  }

  // 如果渲染期间又触发了新请求，立即补一次渲染
  if (needRerenderAfterCurrentFrame) {
    needRerenderAfterCurrentFrame = false
    requestAnimationFrame(() => renderBuildings())
  }
}

const isFiniteGeometry = (geometry) => {
  const positions = geometry?.attributes?.position?.array
  if (!positions || positions.length === 0) return false
  for (let i = 0; i < positions.length; i++) {
    if (!Number.isFinite(positions[i])) return false
  }
  return true
}

const setGeometryBoundsSafely = (geometry) => {
  if (!isFiniteGeometry(geometry)) return null

  geometry.computeBoundingBox()
  const bbox = geometry.boundingBox
  if (!bbox) return null

  const bboxValues = [bbox.min.x, bbox.min.y, bbox.min.z, bbox.max.x, bbox.max.y, bbox.max.z]
  if (bboxValues.some(value => !Number.isFinite(value))) return null

  const center = new THREE.Vector3()
  bbox.getCenter(center)
  if (![center.x, center.y, center.z].every(Number.isFinite)) return null

  const positions = geometry.attributes.position.array
  let maxDistanceSq = 0
  for (let i = 0; i < positions.length; i += 3) {
    const dx = positions[i] - center.x
    const dy = positions[i + 1] - center.y
    const dz = positions[i + 2] - center.z
    if (!Number.isFinite(dx) || !Number.isFinite(dy) || !Number.isFinite(dz)) return null
    maxDistanceSq = Math.max(maxDistanceSq, dx * dx + dy * dy + dz * dz)
  }

  const radius = Math.sqrt(maxDistanceSq)
  if (!Number.isFinite(radius)) return null

  geometry.boundingSphere = new THREE.Sphere(center, radius)
  return { bbox, sphere: geometry.boundingSphere }
}

const normalizePolygonPoints = (points, epsilon = 0.01) => {
  const normalized = []
  let previousPoint = null

  points.forEach(([x, y]) => {
    if (!Number.isFinite(x) || !Number.isFinite(y)) return
    if (previousPoint && Math.hypot(x - previousPoint[0], y - previousPoint[1]) < epsilon) return
    normalized.push([x, y])
    previousPoint = [x, y]
  })

  if (normalized.length >= 2) {
    const firstPoint = normalized[0]
    const lastPoint = normalized[normalized.length - 1]
    if (Math.hypot(firstPoint[0] - lastPoint[0], firstPoint[1] - lastPoint[1]) < epsilon) {
      normalized.pop()
    }
  }

  return normalized
}

const getPolygonArea2D = (points) => {
  if (!points || points.length < 3) return 0
  let area = 0
  for (let i = 0; i < points.length; i++) {
    const [x1, y1] = points[i]
    const [x2, y2] = points[(i + 1) % points.length]
    area += (x1 * y2) - (x2 * y1)
  }
  return Math.abs(area) / 2
}

const createBuildingGeometry = (feature, polygonCoords, simplifyTolerance = 0.00003) => {
  if (!polygonCoords || polygonCoords.length < 3) return null
  if (!threeLayer || (!threeLayer.coordinateToVector3 && !threeLayer.customCoords?.lngLatToCoord)) return null

  const rawHeight = Number(feature.properties?.Height)
  const safeHeight = Number.isFinite(rawHeight) && rawHeight > 0 ? rawHeight : 25
  const BUILDING_HEIGHT_SCALE = 2
  const actualHeight = Math.max(safeHeight * BUILDING_HEIGHT_SCALE, 20)
  if (!Number.isFinite(actualHeight)) return null
  
  let coordsToUse = polygonCoords
  if (polygonCoords.length > 60) {
    coordsToUse = simplifyPolygon(polygonCoords, simplifyTolerance)
  }
  
  if (coordsToUse.length < 3) return null

  const convertedCoords = []
  let lastValidPoint = null
  
  for (let i = 0; i < coordsToUse.length; i++) {
    const p = coordsToUse[i]
    if (!p || !Array.isArray(p) || p.length < 2) continue

    const lng = Number(p[0])
    const lat = Number(p[1])
    if (!Number.isFinite(lng) || !Number.isFinite(lat)) continue
    
    try {
      let x
      let y
      if (threeLayer.coordinateToVector3) {
        const v = threeLayer.coordinateToVector3([lng, lat], 0)
        x = v?.x
        y = v?.y
      } else {
        const coord = threeLayer.customCoords.lngLatToCoord([lng, lat])
        x = coord?.[0]
        y = coord?.[1]
      }

      if (!Number.isFinite(x) || !Number.isFinite(y)) continue

      const isDuplicate = lastValidPoint
        && Math.abs(lastValidPoint[0] - x) < 0.000001
        && Math.abs(lastValidPoint[1] - y) < 0.000001
      if (isDuplicate) continue

      convertedCoords.push([x, y])
      lastValidPoint = [x, y]
    } catch {
      // 忽略转换失败的点
    }
  }

  if (convertedCoords.length >= 2) {
    const firstPoint = convertedCoords[0]
    const lastPoint = convertedCoords[convertedCoords.length - 1]
    const isClosedDuplicate = Math.abs(firstPoint[0] - lastPoint[0]) < 0.000001
      && Math.abs(firstPoint[1] - lastPoint[1]) < 0.000001
    if (isClosedDuplicate) {
      convertedCoords.pop()
    }
  }
  
  if (convertedCoords.length < 3) return null
  if (getPolygonArea2D(convertedCoords) < 0.01) return null

  let sumX = 0
  let sumY = 0
  convertedCoords.forEach(([x, y]) => {
    sumX += x
    sumY += y
  })

  const centerX = sumX / convertedCoords.length
  const centerY = sumY / convertedCoords.length
  if (!Number.isFinite(centerX) || !Number.isFinite(centerY)) return null

  const localCoords = convertedCoords
    .map(([x, y]) => [x - centerX, y - centerY])
    .filter(([x, y]) => Number.isFinite(x) && Number.isFinite(y))

  const normalizedLocalCoords = normalizePolygonPoints(localCoords)
  if (normalizedLocalCoords.length < 3) return null
  if (getPolygonArea2D(normalizedLocalCoords) < 0.01) return null

  const shape = new THREE.Shape()
  try {
    normalizedLocalCoords.forEach(([x, y], index) => {
      if (index === 0) shape.moveTo(x, y)
      else shape.lineTo(x, y)
    })
    shape.closePath()
  } catch {
    return null
  }

  const points = shape.extractPoints(1).shape
  if (!points || points.length < 3) return null

  try {
    const geometry = new THREE.ExtrudeGeometry(shape, {
      depth: actualHeight,
      bevelEnabled: false,
      curveSegments: 1
    })

    const boundsInfo = setGeometryBoundsSafely(geometry)
    if (!boundsInfo || !Number.isFinite(boundsInfo.sphere.radius)) {
      geometry.dispose()
      return null
    }
    
    return { geometry, centerX, centerY, actualHeight }
  } catch {
    return null
  }
}

const mergeGeometriesManual = (geometries) => {
  if (geometries.length === 0) return null
  if (geometries.length === 1) return geometries[0].clone()
  
  // 快速计算总数
  let totalPositions = 0
  let totalIndices = 0
  
  for (const geom of geometries) {
    if (!geom.attributes.position) continue
    totalPositions += geom.attributes.position.count
    totalIndices += geom.index ? geom.index.count : geom.attributes.position.count
  }
  
  const positions = new Float32Array(totalPositions * 3)
  const normals = new Float32Array(totalPositions * 3)
  const heights = new Float32Array(totalPositions)
  const indices = new Uint32Array(totalIndices)
  
  let positionOffset = 0
  let indexOffset = 0
  let vertexOffset = 0
  
  for (const geom of geometries) {
    if (!geom.attributes.position) continue
    
    const posAttr = geom.attributes.position
    const normAttr = geom.attributes.normal
    const heightAttr = geom.attributes.aBuildingHeight
    
    // 使用 TypedArray.set 批量复制，更高效
    if (posAttr.array) {
      positions.set(posAttr.array, positionOffset * 3)
    }
    
    if (normAttr?.array) {
      normals.set(normAttr.array, positionOffset * 3)
    }
    
    if (heightAttr?.array) {
      heights.set(heightAttr.array, positionOffset)
    }
    
    // 处理索引
    if (geom.index) {
      const indexArray = geom.index.array
      for (let i = 0; i < indexArray.length; i++) {
        indices[indexOffset + i] = indexArray[i] + vertexOffset
      }
      indexOffset += indexArray.length
    } else {
      for (let i = 0; i < posAttr.count; i++) {
        indices[indexOffset + i] = vertexOffset + i
      }
      indexOffset += posAttr.count
    }
    
    vertexOffset += posAttr.count
    positionOffset += posAttr.count
  }
  
  const mergedGeometry = new THREE.BufferGeometry()
  mergedGeometry.setAttribute('position', new THREE.BufferAttribute(positions, 3))
  mergedGeometry.setAttribute('normal', new THREE.BufferAttribute(normals, 3))
  mergedGeometry.setAttribute('aBuildingHeight', new THREE.BufferAttribute(heights, 1))
  mergedGeometry.setIndex(new THREE.BufferAttribute(indices, 1))
  
  return mergedGeometry
}

// ==================== 生命周期 ====================
let timeInterval = null
let aircraftRefreshInterval = null
let monitorRefreshInterval = null
let weatherRefreshInterval = null
let lastWeatherHour = -1

onMounted(() => {
  nextTick(() => {
    initMap()
  })
  updateTime()
  timeInterval = setInterval(updateTime, 1000)
  // 每5秒刷新飞行器数据
  aircraftRefreshInterval = setInterval(loadAircrafts, 5000)
  // 每5秒刷新监控统计数据（包括异常飞行器列表）
  monitorRefreshInterval = setInterval(loadMonitorStats, 5000)
  // 初始化任务类型饼状图
  initTaskTypePieChart()
  // 初始化飞行器状态饼图
  setTimeout(() => {
    initAircraftStatusPie()
    computeAircraftTypeStats()
  }, 600)
  // 加载空域统计
  loadAirspaceStats()
  // 加载飞行任务状态统计
  loadTaskStatusStats()
  // 加载气象数据
  loadWeatherData()
  // 每分钟检查是否跨小时，跨小时时自动刷新气象数据
  lastWeatherHour = new Date().getHours()
  weatherRefreshInterval = setInterval(() => {
    const currentHour = new Date().getHours()
    if (currentHour !== lastWeatherHour) {
      lastWeatherHour = currentHour
      loadWeatherData()
      loadWeatherTrend()
    }
  }, 60000)
  // 初始化折线图（延迟确保DOM渲染）
  setTimeout(() => {
    initTaskTrendChart()
    initWeatherTrendChart()
  }, 500)
})

onBeforeUnmount(() => {
  if (timeInterval) {
    clearInterval(timeInterval)
  }
  if (aircraftRefreshInterval) {
    clearInterval(aircraftRefreshInterval)
  }
  if (monitorRefreshInterval) {
    clearInterval(monitorRefreshInterval)
  }
  if (weatherRefreshInterval) {
    clearInterval(weatherRefreshInterval)
  }
  if (buildingRenderTimer) {
    clearTimeout(buildingRenderTimer)
    buildingRenderTimer = null
  }
  if (airspaceRenderTimer) {
    clearTimeout(airspaceRenderTimer)
    airspaceRenderTimer = null
  }
  if (buildingFetchController) {
    buildingFetchController.abort()
    buildingFetchController = null
  }
  // 销毁饼状图
  if (taskTypePieChart) {
    taskTypePieChart.dispose()
    taskTypePieChart = null
  }
  if (aircraftStatusPieChart) {
    aircraftStatusPieChart.dispose()
    aircraftStatusPieChart = null
  }

  const mapContainer = document.getElementById('mapContainer')
  if (mapContainer) {
    mapContainer.removeEventListener('click', onMapClick)
  }
  
  clearTrajectory()
  clearRealtimeTrajectories()
  
  if (mergedMesh) {
    mergedMesh.geometry?.dispose()
    mergedMesh = null
  }

  if (buildingGroup) {
    while (buildingGroup.children.length > 0) {
      const mesh = buildingGroup.children[0]
      buildingGroup.remove(mesh)
      mesh.geometry?.dispose()
    }
  }
  
  if (aircraftGroup) {
    while (aircraftGroup.children.length > 0) {
      const mesh = aircraftGroup.children[0]
      aircraftGroup.remove(mesh)
      // 共享几何体和缓存材质无需单独dispose，统一在下方清理
    }
  }
  
  if (airspaceGroup) {
  while (airspaceGroup.children.length > 0) {
    const mesh = airspaceGroup.children[0]
    airspaceGroup.remove(mesh)
    mesh.geometry?.dispose()
  }
  }

  if (landingPointGroup) {
    while (landingPointGroup.children.length > 0) {
      const mesh = landingPointGroup.children[0]
      landingPointGroup.remove(mesh)
      mesh.geometry?.dispose()
      mesh.material?.dispose()
    }
  }
  
  aircraftMeshes.clear()
  renderedBuildingIds.clear()
  geometryCache.forEach(geometry => geometry?.dispose?.())
  geometryCache.clear()
  backendBuildingsCache.clear()
  // 清理共享几何体
  if (_sharedBodyGeometry) { _sharedBodyGeometry.dispose(); _sharedBodyGeometry = null }
  if (_sharedArmGeometry) { _sharedArmGeometry.dispose(); _sharedArmGeometry = null }
  if (_sharedRingGeometry) { _sharedRingGeometry.dispose(); _sharedRingGeometry = null }
  // 清理缓存材质
  _materialCache.forEach(mat => mat?.dispose?.())
  _materialCache.clear()
  _trajectoryMaterialCache.forEach(mat => mat?.dispose?.())
  _trajectoryMaterialCache.clear()

  if (threeLayer) {
    threeLayer.destroy()
    threeLayer = null
  }

  if (map) {
    map.destroy()
    map = null
  }
})
</script>

<style scoped>
/* ==================== 底部功能栏 (科技主题优化) ==================== */
.hud-bottom-bar {
  position: absolute;
  bottom: 0px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 100;
  width: 1200px;
  height: 100px;
  display: flex;
  justify-content: center;
  align-items: flex-end;
  pointer-events: none;
}

.bottombar-bg {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
}

.bottombar-svg {
  width: 100%;
  height: 100%;
  display: block;
}

.hud-bottom-inner {
  position: relative;
  z-index: 2;
  display: flex;
  justify-content: space-evenly;
  align-items: center;
  width: 75%;
  height: 80px;
  padding: 0 20px;
  pointer-events: auto;
}

.hud-tech-btn {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 85px;
  height: 60px;
  background: rgba(0, 30, 60, 0.9);
  border: 1px solid rgba(0, 207, 255, 0.2);
  color: rgba(180, 230, 255, 0.8);
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  backdrop-filter: blur(4px);
  clip-path: polygon(10px 0, 100% 0, 100% calc(100% - 10px), calc(100% - 10px) 100%, 0 100%, 0 10px);
}

.hud-tech-btn::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(135deg, rgba(0, 207, 255, 0.2) 0%, transparent 50%, rgba(0, 207, 255, 0.1) 100%);
  opacity: 0;
  transition: opacity 0.3s;
}

.hud-tech-btn .tech-icon {
  font-size: 22px;
  margin-bottom: 4px;
  color: #00CFFF;
  transition: transform 0.3s, text-shadow 0.3s;
}

.hud-tech-btn .tech-label {
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 1px;
  transition: color 0.3s;
}

/* 按钮悬浮光效和动画 */
.hud-tech-btn:hover {
  background: rgba(0, 50, 90, 0.6);
  border-color: rgba(0, 207, 255, 0.8);
  color: #fff;
  transform: translateY(-5px);
  box-shadow: 0 5px 15px rgba(0, 207, 255, 0.3);
}

.hud-tech-btn:hover::before {
  opacity: 1;
}

.hud-tech-btn:hover .tech-icon {
  transform: scale(1.1);
  text-shadow: 0 0 10px #00CFFF;
}

/* 按钮点击反馈 */
.hud-tech-btn:active {
  transform: translateY(-2px);
  box-shadow: 0 2px 8px rgba(0, 207, 255, 0.4);
}

/* 按钮激活状态 */
.hud-tech-btn.active {
  background: rgba(0, 207, 255, 0.2);
  border-color: #00CFFF;
  color: #00CFFF;
  box-shadow: 0 0 20px rgba(0, 207, 255, 0.4), inset 0 0 15px rgba(0, 207, 255, 0.1);
}

.hud-tech-btn.active .tech-icon {
  color: #00CFFF;
  text-shadow: 0 0 12px #00CFFF;
}

.hud-tech-btn.active .tech-label {
  color: #00CFFF;
  text-shadow: 0 0 6px rgba(0, 207, 255, 0.5);
}

/* 角落装饰 */
.btn-corner {
  position: absolute;
  width: 6px;
  height: 6px;
  border: 1.5px solid #00CFFF;
  transition: all 0.3s;
}
.btn-corner.top-left {
  top: -1px;
  left: -1px;
  border-right: none;
  border-bottom: none;
}
.btn-corner.bottom-right {
  bottom: -1px;
  right: -1px;
  border-left: none;
  border-top: none;
}

.hud-tech-btn:hover .btn-corner {
  width: 10px;
  height: 10px;
}

.hud-bottom-btn {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  width: 68px;
  height: 48px;
  border: none;
  background: rgba(5, 15, 35, 0.6);
  border: 1px solid rgba(0, 207, 255, 0.3);
  border-radius: 4px;
  color: rgba(230, 247, 255, 0.95);
  cursor: pointer;
  transition: all 0.25s;
  padding: 0;
  font-family: inherit;
  clip-path: polygon(10% 0%, 90% 0%, 100% 25%, 100% 75%, 90% 100%, 10% 100%, 0% 75%, 0% 25%);
  text-shadow: 0 0 8px rgba(0, 207, 255, 0.6);
}

.hud-bottom-btn .btn-icon {
  font-size: 17px;
  z-index: 1;
  transition: all 0.25s;
  filter: drop-shadow(0 0 4px rgba(0, 207, 255, 0.5));
}

.hud-bottom-btn .btn-label {
  font-size: 10px;
  letter-spacing: 0.5px;
  z-index: 1;
  white-space: nowrap;
  font-weight: 600;
  transition: all 0.25s;
}

.hud-bottom-btn:hover {
  color: #00CFFF;
  border-color: #00CFFF;
  background: rgba(0, 207, 255, 0.08);
  text-shadow: 0 0 6px rgba(0, 207, 255, 0.4);
}

.hud-bottom-btn.active {
  color: #00CFFF;
  border-color: #00CFFF;
  background: rgba(0, 207, 255, 0.1);
  box-shadow: 0 0 16px rgba(0, 207, 255, 0.3), inset 0 0 12px rgba(0, 207, 255, 0.06);
  text-shadow: 0 0 8px rgba(0, 207, 255, 0.5);
}


/* ==================== CSS Variables ==================== */
.monitor-container {
  --hud-bg: rgba(6, 18, 38, 0.88);
  --hud-bg-solid: rgba(3, 8, 20, 0.97);
  --hud-border: #00B4E6;
  --hud-border-glow: rgba(0, 180, 230, 0.4);
  --hud-text: rgba(200, 235, 255, 0.9);
  --hud-text-dim: rgba(140, 190, 230, 0.55);
  --hud-cyan: #00D4FF;
  --hud-blue: #1890ff;
  --hud-green: #52c41a;
  --hud-orange: #fa8c16;
  --hud-red: #FF4D4F;
  --hud-yellow: #FFD700;
  --hud-purple: #722ed1;
  --hud-radius: 2px;
  --hud-glass: blur(16px) saturate(1.3);
  --hud-corner-size: 10px;
  --hud-glow-spread: 0 0 12px rgba(0, 212, 255, 0.3);
}

/* ==================== 主容器 ==================== */
.monitor-container {
  width: 100vw;
  height: 100vh;
  background: linear-gradient(160deg, #020A18 0%, #051530 40%, #082048 70%, #061838 100%);
  position: fixed;
  top: 0; left: 0;
  overflow: hidden;
  font-family: 'Rajdhani', 'Noto Sans SC', 'Microsoft YaHei', sans-serif;
  color: var(--hud-text);
}

/* 地图容器 - 作为底层铺满 */
.map-container {
  position: absolute;
  inset: 0;
  z-index: 0;
}

/* 暗角 */
.monitor-container::before {
  content: '';
  position: absolute; inset: 0;
  background: radial-gradient(ellipse at 50% 50%, transparent 45%, rgba(0, 4, 16, 0.6) 100%);
  pointer-events: none; z-index: 51;
}

/* 网格 */
.monitor-container::after {
  content: '';
  position: absolute; inset: 0;
  background-image:
    linear-gradient(rgba(0,207,255,0.018) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0,207,255,0.018) 1px, transparent 1px);
  background-size: 60px 60px;
  pointer-events: none; z-index: 50;
}

/* ==================== Loading ==================== */
.loading-overlay {
  position: absolute; inset: 0;
  background: radial-gradient(ellipse at 50% 40%, rgba(5, 20, 50, 0.98) 0%, rgba(5, 11, 26, 0.99) 70%);
  display: flex; flex-direction: column;
  align-items: center; justify-content: center;
  z-index: 1000;
}

.loading-spinner {
  width: 52px; height: 52px;
  border: 3px solid rgba(0, 207, 255, 0.12);
  border-top-color: var(--hud-cyan);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  box-shadow: 0 0 20px rgba(0, 207, 255, 0.3);
}

.loading-text {
  margin-top: 18px; color: var(--hud-cyan);
  font-size: 14px; letter-spacing: 3px;
  text-shadow: 0 0 16px rgba(0, 207, 255, 0.5), 0 0 40px rgba(0, 207, 255, 0.15);
}

.loading-copyright {
  position: absolute;
  bottom: 20px;
  left: 20px;
  color: rgba(0, 207, 255, 0.7);
  font-size: 12px;
  line-height: 1.6;
  text-align: left;
  text-shadow: 0 0 8px rgba(0, 207, 255, 0.3);
}

@keyframes spin { to { transform: rotate(360deg); } }

/* ==================== 地图版权信息 ==================== */
.map-copyright {
  position: absolute;
  bottom: 20px;
  left: 30px;
  z-index: 50;
  color: rgba(255, 255, 255, 0.6);
  font-size: 9px;
  line-height: 1.5;
  text-align: left;
  text-shadow: 0 0 6px rgba(0, 0, 0, 0.8);
  pointer-events: none;
}

/* ==================== 顶部标题栏 ==================== */
.hud-topbar {
  position: absolute; top: 0; left: 0; right: 0;
  z-index: 100;
}

/* 第一行：时间 | 标题 | 账户 （带背景） */
.topbar-row-1 {
  display: flex; align-items: center; justify-content: space-between;
  height: 56px;
  padding: 0 24px;
  position: relative; z-index: 3;
  background: rgba(0, 7, 20, 0.9);
}

/* 第二行：导航从中间延伸（高度与第一行一致） */
.topbar-row-2 {
  display: flex; justify-content: center;
  align-items: center;
  height: 56px;
  position: relative;
  background: transparent;
}

/* 自定义装饰线 */
.custom-decoration-line {
  position: absolute;
  top: 10px;
  left: 0;
  width: 100%;
  height: calc(143 / 1403 * 100%);
  pointer-events: none;
  z-index: 50;
}

.custom-decoration-line polyline {
  stroke-linecap: round;
  stroke-linejoin: round;
}

.topbar-left-info {
  position: absolute;
  left: 0;
  top: 0;
  height: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 20px;
  z-index: 20;
}
.hud-topbar {
  background: transparent;
}

/* 轮廓线SVG：宽度占行宽的8/12≈67%，居中 */
.nav-outline-svg {
  position: absolute;
  top: 0; left: 50%; transform: translateX(-50%);
  width: 75%;
  height: 56px;
  z-index: 1;
  pointer-events: none;
}

.nav-outline-path {
  filter: drop-shadow(0 0 5px rgba(0, 207, 255, 0.4));
}
.nav-outline-glow {
  filter: blur(3px);
}

/* 切角装饰（仅第一行） */
.topbar-corner-left {
  position: absolute; top: 0; left: 0;
  width: 80px; height: 56px;
  background: linear-gradient(135deg, rgba(0,207,255,0.15) 0%, rgba(0,207,255,0.03) 40%, transparent 60%);
  clip-path: polygon(0 0, 100% 0, 60% 100%, 0 100%);
}
.topbar-corner-right {
  position: absolute; top: 0; right: 0;
  width: 80px; height: 56px;
  background: linear-gradient(-135deg, rgba(0,207,255,0.15) 0%, rgba(0,207,255,0.03) 40%, transparent 60%);
  clip-path: polygon(0 0, 100% 0, 100% 100%, 40% 100%);
}

.topbar-line {
  position: absolute;
  top: 112px; left: 50%; transform: translateX(-50%);
  width: 75%; max-width: 1000px; min-width: 600px;
  height: 2px;
  z-index: 120;
  background: #032e5d;
}

.topbar-line::before {
  content: '';
  position: absolute;
  top: -3px; left: 10%; right: 10%;
  height: 6px;
  background: linear-gradient(180deg, rgba(3, 46, 93, 0.15), transparent);
}

/* 左侧时间天气 */
.topbar-left { display: flex; align-items: center; gap: 8px; z-index: 1; }

.topbar-weather {
  display: flex; align-items: center; gap: 10px;
  font-size: 12px; color: var(--hud-text);
}

.topbar-time-block {
  display: flex; flex-direction: column; align-items: flex-start; line-height: 1.25;
}

.topbar-time-hms {
  color: var(--hud-cyan); font-size: 18px; font-weight: bold;
  font-family: 'Rajdhani', monospace;
  letter-spacing: 2px;
  text-shadow: 0 0 10px rgba(0, 207, 255, 0.5), 0 0 30px rgba(0, 207, 255, 0.15);
}

.topbar-time-date {
  color: rgba(200, 230, 255, 0.7); font-size: 11px;
  font-family: 'Rajdhani', sans-serif;
  letter-spacing: 0.5px;
}

.topbar-weather-divider {
  width: 1px; height: 28px;
  background: linear-gradient(180deg, transparent, rgba(0, 207, 255, 0.4), transparent);
  margin: 0 2px;
}

.topbar-weather-block {
  display: flex; align-items: center; gap: 6px;
}

.topbar-weather-sunny {
  color: #FFD700; font-size: 22px;
  filter: drop-shadow(0 0 4px rgba(255, 215, 0, 0.5));
}

.topbar-weather-info {
  display: flex; flex-direction: column; line-height: 1.25;
}

.topbar-weather-temp {
  color: var(--hud-cyan); font-size: 13px; font-weight: bold;
  font-family: 'Rajdhani', monospace;
  text-shadow: 0 0 6px rgba(0, 207, 255, 0.3);
}

.topbar-weather-detail {
  color: rgba(200, 230, 255, 0.65); font-size: 11px;
}

/* 中间标题（第一行内） */
.topbar-center {
  display: flex; align-items: center; gap: 0;
  position: absolute; left: 50%; transform: translateX(-50%);
  z-index: 2;
  height: 60px;
}

.topbar-title-wrapper {
  display: flex; align-items: center; gap: 0;
  width: 1100px;
}

.topbar-wing {
  width: 200px; height: 56px;
  flex-shrink: 0;
}
.topbar-wing.left { margin-right: -4px; }
.topbar-wing.right { margin-left: -4px; }

.topbar-title-group {
  text-align: center;
  padding: 18px 8px 12px 8px;
  position: relative;
  z-index: 100;
  flex: 1;
}

.topbar-title-line {
  height: 2px;
  width: 100%;
  margin-top: 8px;
  position: relative;
  z-index: 100;
  background: linear-gradient(90deg, transparent 0%, #4e96df calc(50% - 100px), #4e96df calc(50% + 100px), transparent 100%);
}

.topbar-title {
  font-size: 28px; font-weight: 700;
  color: #ffffff;
  letter-spacing: 6px;
  text-shadow: 0 0 32px rgba(78, 150, 223, 1), 0 0 80px rgba(78, 150, 223, 0.6), 0 0 120px rgba(78, 150, 223, 0.4);
}

.topbar-subtitle {
  font-size: 10px; color: rgba(0, 207, 255, 0.55);
  letter-spacing: 2px; margin-top: 2px;
  text-shadow: 0 0 8px rgba(0, 207, 255, 0.2);
  font-family: 'Rajdhani', sans-serif;
}

.topbar-nav {
  display: flex; gap: 0px;
  z-index: 15;
  height: 56px;
  align-items: center;
  position: relative;
  background: #000714;
  padding: 0 23px;
  /* 左边沿着第一个按钮平行四边形斜边(0→3%)，右边沿着最后一个按钮斜边(100%→97%) */
  clip-path: polygon(0 0, 100% 0, 97% 100%, 3% 100%);
  filter: drop-shadow(0 0 2px #032e5d);
}

/* 平行四边形按钮基础 */
.nav-item {
  display: flex; align-items: center; justify-content: center;
  gap: 6px;
  height: 46px;
  font-size: 14px; color: rgba(255, 255, 255, 0.85);
  cursor: pointer; transition: all 0.25s;
  letter-spacing: 2px;
  background: radial-gradient(ellipse at 50% 100%, #012449 0%, #010f20 50%);
  border-bottom: none;
  position: relative;
  margin-right: 1px;
  border-radius: 2px;
}

.nav-item::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 2px;
  background: linear-gradient(90deg, rgba(0, 207, 255, 0.08) 0%, rgba(0, 207, 255, 0.25) 50%, rgba(0, 207, 255, 0.08) 100%);
}

.nav-item:last-child {
  margin-right: 0;
}

/* 最左边两个和最右边两个按钮重叠更多 */
.nav-first,
.nav-second {
  margin-right: -5px;
}

.nav-seventh,
.nav-last {
  margin-right: -5px;
}

.nav-last {
  margin-right: 0;
}

/* 中间四个按钮稍微放宽 */
.nav-third,
.nav-fourth,
.nav-fifth,
.nav-sixth {
  margin-right: 4px;
}

.nav-item .el-icon {
  font-size: 16px;
  color: #00CFFF;
}

/* ===== 平行四边形：左上角(0,0)最靠左突出 ===== */
/* 第一个：最大倾斜 */
.nav-first {
  width: 140px;
  clip-path: polygon(0 0, 80% 0, 100% 100%, 20% 100%);
}
.nav-second {
  width: 136px;
  clip-path: polygon(0 0, 86% 0, 100% 100%, 14% 100%);
}
.nav-third {
  width: 132px;
  clip-path: polygon(0 0, 91% 0, 100% 100%, 9% 100%);
}
.nav-fourth {
  width: 130px;
  clip-path: polygon(0 0, 95% 0, 100% 100%, 5% 100%);
}
/* 中间 */
.nav-fifth {
  width: 130px;
  clip-path: polygon(5% 0, 100% 0, 95% 100%, 0 100%);
}
/* ===== 右半对称：右上角(100%,0)最靠右突出 ===== */
.nav-sixth {
  width: 132px;
  clip-path: polygon(9% 0, 100% 0, 91% 100%, 0 100%);
}
.nav-seventh {
  width: 136px;
  clip-path: polygon(14% 0, 100% 0, 86% 100%, 0 100%);
}
/* 最后一个：与第一个对称 */
.nav-last {
  width: 140px;
  clip-path: polygon(20% 0, 100% 0, 80% 100%, 0 100%);
}

.nav-item:hover { color: var(--hud-cyan); background: rgba(0, 207, 255, 0.18); }

.nav-item:hover .el-icon {
  color: var(--hud-cyan);
}
.nav-item.active {
  color: #fff;
  background: linear-gradient(to top, #095bb6, #011734);
  filter: drop-shadow(0 0 1px rgba(0, 207, 255, 0.35));
  text-shadow: 0 0 8px rgba(9, 91, 182, 0.8);
  border: 1px solid rgba(0, 207, 255, 0.6);
  box-shadow: 0 0 10px rgba(0, 207, 255, 0.3), inset 0 0 5px rgba(0, 207, 255, 0.1);
  position: relative;
}

.nav-item.active::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: linear-gradient(90deg, rgba(0, 207, 255, 0.4) 0%, rgba(0, 207, 255, 0.9) 50%, rgba(0, 207, 255, 0.4) 100%);
}

.nav-item.active .el-icon {
  color: #fff;
  text-shadow: 0 0 8px rgba(9, 91, 182, 0.8);
}

.topbar-right {
  display: flex; align-items: center; gap: 10px;
  z-index: 100;
  position: relative;
  background: #000714;
  padding: 0 16px;
  margin: 0 -16px;
  height: 100%;
}

.topbar-search { width: 130px; }

.search-input :deep(.el-input__wrapper) {
  background: rgba(5, 11, 26, 0.7);
  box-shadow: 0 0 0 1px rgba(0, 207, 255, 0.3);
  border-radius: 2px; padding: 4px 12px;
}

.search-input :deep(.el-input__inner) {
  color: #fff; font-size: 12px;
}

.search-input :deep(.el-input__inner::placeholder) {
  color: var(--hud-text-dim);
}

.search-input :deep(.el-input__prefix) { color: var(--hud-text-dim); }

.topbar-icon-btn {
  width: 32px; height: 32px;
  display: flex; align-items: center; justify-content: center;
  background: transparent; border: 1px solid transparent;
  color: var(--hud-text-dim); border-radius: 2px;
  cursor: pointer; transition: all 0.2s; font-size: 16px;
  position: relative;
  z-index: 10;
  pointer-events: auto;
}

.topbar-icon-btn:hover {
  color: var(--hud-cyan);
  border-color: var(--hud-border);
  background: rgba(0, 207, 255, 0.08);
  box-shadow: 0 0 8px rgba(0, 207, 255, 0.2);
}

.topbar-icon-btn.danger:hover {
  color: var(--hud-red);
  border-color: rgba(255, 77, 79, 0.4);
  background: rgba(255, 77, 79, 0.1);
}

.admin-label {
  font-size: 12px; color: rgba(200, 230, 255, 0.85);
  padding-left: 8px;
  border-left: 1px solid rgba(0,207,255,0.2);
  cursor: pointer;
  transition: all 0.2s;
}

.admin-label:hover {
  color: var(--hud-cyan);
}

.admin-dropdown {
  padding-left: 8px;
  border-left: 1px solid rgba(0,207,255,0.2);
}

.topbar-text-btn {
  font-size: 14px;
  color: rgba(200, 230, 255, 0.9);
  background: transparent;
  border: 1px solid transparent;
  padding: 4px 12px;
  cursor: pointer;
  transition: all 0.2s;
  border-radius: 2px;
  position: relative;
  z-index: 10;
  pointer-events: auto;
}

.topbar-text-btn:hover {
  color: var(--hud-cyan);
  border-color: var(--hud-border);
  background: rgba(0, 207, 255, 0.08);
  box-shadow: 0 0 8px rgba(0, 207, 255, 0.2);
}

/* ==================== HUD Card (通用面板卡片) ==================== */
.hud-card-wrap {
  position: relative;
  display: inline-block;
  width: 100%;
}

.hud-card {
  background: rgba(6, 17, 38, 0.85);
  border: 1px solid rgba(0, 242, 255, 0.15);
  border-radius: 0;
  padding: 12px 12px 10px 12px;
  backdrop-filter: blur(4px);
  box-shadow: inset 0 0 20px rgba(0, 242, 255, 0.05);
  position: relative;
}

/* 四角装饰 - 科技感折线边框 */
.hud-card-corner {
  position: absolute;
  width: 12px;
  height: 12px;
  pointer-events: none;
  z-index: 100 !important;
}
.hud-card-corner.top-left {
  top: -1px;
  left: -1px;
  border-top: 2px solid #114e81;
  border-left: 2px solid #114e81;
}
.hud-card-corner.top-right {
  top: -1px;
  right: -1px;
  border-top: 2px solid #114e81;
  border-right: 2px solid #114e81;
}
.hud-card-corner.bottom-left {
  bottom: -1px;
  left: -1px;
  border-bottom: 2px solid #114e81;
  border-left: 2px solid #114e81;
}
.hud-card-corner.bottom-right {
  bottom: -1px;
  right: -1px;
  border-bottom: 2px solid #114e81;
  border-right: 2px solid #114e81;
}

/* HUD卡片内容层级 */
.hud-card > .hud-card-header { position: relative; z-index: 1; }
.hud-card > .hud-ring-section,
.hud-card > .hud-airspace-list,
.hud-card > .hud-airspace-bars,
.hud-card > .hud-stat-grid,
.hud-card > .hud-airspace-stats,
.hud-card > .hud-pie-chart,
.hud-card > .hud-pie-legend,
.hud-card > .hud-weather-compact,
.hud-card > .hud-weather-trend-chart,
.hud-card > .hud-weather-trend,
.hud-card > .hud-warning-list,
.hud-card > .hud-alert-stats,
.hud-card > .hud-violation-section,
.hud-card > .hud-todo-list,
.hud-card > .hud-detail-type,
.hud-card > .hud-detail-grid,
.hud-card > .hud-alert-box,
.hud-card > .hud-detail-actions,
.hud-card > .hud-task-stats,
.hud-card > .hud-trend-chart,
.hud-card > .hud-comm-grid,
.hud-card > .hud-signal-chart { position: relative; z-index: 1; }

/* 四角装饰在最上层 */
.hud-card > .hud-card-corner { position: absolute; z-index: 100 !important; }

/* 内容滚动容器 - 用于内容过多的面板 */
.hud-card-content-scroll {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  position: relative;
  z-index: 1;
}
.hud-card-content-scroll::-webkit-scrollbar { width: 2px; }
.hud-card-content-scroll::-webkit-scrollbar-thumb { background: rgba(0, 207, 255, 0.25); border-radius: 1px; }

.hud-card.mini { padding: 8px 12px 6px 12px; }

.hud-card-header {
  display: flex; align-items: center; gap: 8px;
  margin-bottom: 8px;
  padding: 4px 8px;
  background: linear-gradient(90deg, rgba(0, 162, 255, 0.3) 0%, transparent 100%);
  border-left: 3px solid #00f2ff;
  position: relative;
  z-index: 1;
}

.hud-card-icon {
  width: 8px; height: 8px;
  background: var(--hud-cyan);
  border-radius: 50%;
  box-shadow: 0 0 8px var(--hud-cyan), 0 0 16px rgba(0, 207, 255, 0.25);
}

.hud-card-icon.air { background: var(--hud-blue); box-shadow: 0 0 8px var(--hud-blue), 0 0 16px rgba(24, 144, 255, 0.25); }
.hud-card-icon.task { background: var(--hud-purple); box-shadow: 0 0 8px var(--hud-purple), 0 0 16px rgba(114, 46, 209, 0.25); }
.hud-card-icon.weather { background: var(--hud-green); box-shadow: 0 0 8px var(--hud-green), 0 0 16px rgba(82, 196, 26, 0.25); }
.hud-card-icon.alert { background: var(--hud-red); box-shadow: 0 0 8px var(--hud-red), 0 0 16px rgba(255, 77, 79, 0.25); }
.hud-card-icon.plane { background: var(--hud-orange); box-shadow: 0 0 8px var(--hud-orange), 0 0 16px rgba(250, 140, 22, 0.25); }

.hud-card-title {
  font-size: 13px; font-weight: bold;
  color: #fff; letter-spacing: 1px;
  text-shadow: 0 0 5px rgba(0, 242, 255, 0.5);
}

.hud-card-tabs {
  display: flex; gap: 2px;
  background: rgba(0, 0, 0, 0.3);
  border-radius: 2px; padding: 1px;
}

.hud-tab {
  padding: 3px 10px; font-size: 11px;
  color: var(--hud-text-dim);
  cursor: pointer; border-radius: 2px;
  transition: all 0.2s;
}

.hud-tab:hover { color: #fff; text-shadow: 0 0 4px rgba(0, 207, 255, 0.2); }
.hud-tab.active {
  background: rgba(0, 207, 255, 0.15);
  color: var(--hud-cyan);
  text-shadow: 0 0 6px rgba(0, 207, 255, 0.3);
}

.hud-close-btn {
  margin-left: auto; width: 24px; height: 24px;
  display: flex; align-items: center; justify-content: center;
  background: transparent; border: 1px solid transparent;
  color: var(--hud-text-dim); border-radius: 2px;
  cursor: pointer; font-size: 14px; transition: all 0.2s;
}

.hud-close-btn:hover {
  color: var(--hud-red);
  border-color: rgba(255, 77, 79, 0.4);
}

.hud-badge {
  font-size: 10px; padding: 2px 6px;
  border-radius: 8px; font-weight: 600;
}

.hud-badge.danger {
  background: rgba(255, 77, 79, 0.2);
  color: var(--hud-red);
  box-shadow: 0 0 6px rgba(255, 77, 79, 0.3);
}

/* ==================== 左侧面板 ==================== */
.hud-left-panel {
  position: absolute;
  top: 114px; left: 16px;
  width: 300px;
  display: flex; flex-direction: column;
  gap: 12px !important; z-index: 100;
  height: calc(100vh - 130px);
  overflow: hidden;
}

.hud-left-panel::-webkit-scrollbar { width: 2px; }
.hud-left-panel::-webkit-scrollbar-thumb { background: rgba(0, 207, 255, 0.25); border-radius: 1px; }

/* 每个卡片作为独立窗口，均分高度并独立滚动 */
.hud-left-panel > .hud-card-wrap {
  flex: 1; min-height: 0;
  display: flex; flex-direction: column;
  margin-bottom: 0 !important;
}
.hud-left-panel > .hud-card-wrap > .hud-card {
  flex: 1; display: flex; flex-direction: column;
  max-height: none;
  overflow: hidden;
}
.hud-left-panel > .hud-card-wrap > .hud-card::-webkit-scrollbar { width: 2px; }
.hud-left-panel > .hud-card-wrap > .hud-card::-webkit-scrollbar-thumb { background: rgba(0, 207, 255, 0.25); border-radius: 1px; }

/* 气象环境监测卡片padding修改 */
.hud-card.mini {
  padding: 10px 12px 8px 12px !important;
}

/* 运行态势环形图区域 */
.hud-ring-section {
  display: flex; align-items: center; gap: 12px;
}

.hud-ring-chart {
  width: 110px; height: 110px; flex-shrink: 0;
}

.hud-ring-detail {
  flex: 1; display: flex; flex-direction: column; gap: 5px;
}

.hud-ring-row {
  display: flex; align-items: center; gap: 6px;
  font-size: 11px; color: var(--hud-text);
}

.hud-ring-row b { margin-left: auto; color: #fff; font-size: 13px; font-family: 'Rajdhani', sans-serif; }
.hud-ring-row.highlight { color: var(--hud-red); }

.dot {
  width: 6px; height: 6px; border-radius: 50%; flex-shrink: 0;
}

.dot.cyan { background: var(--hud-cyan); box-shadow: 0 0 4px var(--hud-cyan); }
.dot.blue { background: var(--hud-blue); box-shadow: 0 0 4px var(--hud-blue); }
.dot.orange { background: var(--hud-orange); box-shadow: 0 0 4px var(--hud-orange); }
.dot.green { background: var(--hud-green); box-shadow: 0 0 4px var(--hud-green); }
.dot.yellow { background: var(--hud-yellow); box-shadow: 0 0 4px var(--hud-yellow); }
.dot.red { background: var(--hud-red); box-shadow: 0 0 4px var(--hud-red); }

/* 空域使用情况 - 紧凑网格布局 */
.hud-airspace-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.hud-airspace-cell {
  background: rgba(0, 12, 30, 0.5);
  border: 1px solid rgba(0, 207, 255, 0.1);
  border-radius: 4px;
  padding: 8px 10px;
  display: flex; flex-direction: column; gap: 4px;
}

.airspace-cell-header {
  display: flex; align-items: center; gap: 5px;
}

.airspace-type-dot {
  width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; margin-top: 5px;
}
.airspace-type-dot.OPEN { background: #00CFFF; box-shadow: 0 0 6px rgba(0,207,255,0.5); }
.airspace-type-dot.RESTRICTED { background: #FAAD14; box-shadow: 0 0 6px rgba(250,173,20,0.5); }
.airspace-type-dot.CONTROLLED { background: #1890FF; box-shadow: 0 0 6px rgba(24,144,255,0.5); }
.airspace-type-dot.PROHIBITED { background: #FF4D4F; box-shadow: 0 0 6px rgba(255,77,79,0.5); }

.airspace-name {
  font-size: 11px; color: #E6F7FF; font-weight: 500; flex: 1;
}

.airspace-pct {
  font-size: 13px; font-weight: bold; font-family: 'Rajdhani', sans-serif;
}
.airspace-pct.OPEN { color: #00CFFF; }
.airspace-pct.RESTRICTED { color: #FAAD14; }
.airspace-pct.CONTROLLED { color: #1890FF; }
.airspace-pct.PROHIBITED { color: #FF4D4F; }

.airspace-bar-bg {
  width: 100%; height: 4px; border-radius: 2px;
  background: rgba(255,255,255,0.06);
  overflow: hidden;
}

.airspace-bar-fill {
  height: 100%; border-radius: 2px;
  transition: width 0.6s ease;
}
.airspace-bar-fill.OPEN { background: linear-gradient(90deg, #00CFFF, #0088FF); }
.airspace-bar-fill.RESTRICTED { background: linear-gradient(90deg, #FAAD14, #FA8C16); }
.airspace-bar-fill.CONTROLLED { background: linear-gradient(90deg, #1890FF, #096DD9); }
.airspace-bar-fill.PROHIBITED { background: linear-gradient(90deg, #FF4D4F, #CF1322); }

.airspace-cell-footer {
  display: flex; justify-content: space-between;
  font-size: 10px; color: rgba(230,247,255,0.4);
}
.airspace-cell-footer b {
  color: #E6F7FF; font-family: 'Rajdhani', sans-serif; font-size: 11px;
}

.hud-empty-tip {
  text-align: center; color: var(--hud-text-dim); font-size: 11px;
  padding: 12px 0;
}

/* 飞行任务统计 */
.hud-task-stats {
  display: grid; grid-template-columns: repeat(4, 1fr);
  gap: 6px; margin-bottom: 12px;
}

.task-stat-item {
  text-align: center; padding: 6px 2px;
  background: rgba(0, 0, 0, 0.25);
  border-radius: 3px;
  border: 1px solid rgba(0, 207, 255, 0.06);
}

.task-stat-label {
  display: block; font-size: 10px; color: var(--hud-text-dim);
}

.task-stat-val {
  display: block; font-size: 16px; color: #fff;
  font-family: 'Rajdhani', sans-serif; font-weight: bold;
  margin-top: 2px;
}

.task-stat-val.green { color: var(--hud-green); }
.task-stat-val.blue { color: var(--hud-cyan); }
.task-stat-val.grey { color: rgba(255,255,255,0.4); }

.hud-trend-chart {
  width: 100%; height: 80px !important; flex-shrink: 0;
  margin-bottom: -5px;
}

/* 气象环境监测 */
.hud-weather-compact {
  display: grid; grid-template-columns: repeat(5, 1fr); gap: 2px 0;
  margin-top: 8px;
}

.hud-weather-item {
  text-align: center; font-size: 7px;
  color: var(--hud-text-dim);
  display: flex; flex-direction: column; gap: 0px;
  align-items: center; line-height: 1.1;
}

.hud-weather-item .weather-val {
  color: var(--hud-cyan); font-weight: 600; font-size: 10px;
  font-family: 'Rajdhani', sans-serif;
}

.hud-weather-item .weather-icon { font-size: 11px; }

.hud-weather-trend-chart {
  width: 100%; height: 110px; margin-top: 10px; flex-shrink: 0;
}

/* ==================== 右侧面板 ==================== */
.hud-right-panel {
  position: absolute;
  top: 110px; right: 16px;
  width: 320px;
  display: flex; flex-direction: column;
  gap: 10px; z-index: 100;
  height: calc(100vh - 126px);
  overflow: hidden;
}

.hud-right-panel::-webkit-scrollbar { width: 2px; }
.hud-right-panel::-webkit-scrollbar-thumb { background: rgba(0, 207, 255, 0.25); border-radius: 1px; }

/* 右侧面板每个卡片作为独立窗口 */
.hud-right-panel > .hud-card-wrap {
  flex: 1; min-height: 0;
  display: flex; flex-direction: column;
  overflow: hidden;
}
/* 右侧面板卡片flex比例 */
.hud-right-panel > .hud-card-wrap.flex-3 { flex: 3; }
.hud-right-panel > .hud-card-wrap.flex-2 { flex: 2; }
.hud-right-panel > .hud-card-wrap.flex-auto { flex: 0 0 auto; max-height: 200px; }
/* 选中飞行器/空域详情时高度限制，不撑满 */
.hud-right-panel > .hud-card-wrap:not(.flex-3):not(.flex-2):not(.flex-auto) {
  flex: 0 0 auto;
  max-height: 80%;
}
.hud-right-panel > .hud-card-wrap > .hud-card {
  flex: 1; display: flex; flex-direction: column;
}
.hud-right-panel > .hud-card-wrap > .hud-card::-webkit-scrollbar { width: 2px; }
.hud-right-panel > .hud-card-wrap > .hud-card::-webkit-scrollbar-thumb { background: rgba(0, 207, 255, 0.25); border-radius: 1px; }

/* 告警统计块 */
.hud-alert-stats {
  display: grid; grid-template-columns: repeat(3, 1fr);
  gap: 6px; margin-bottom: 6px;
}

.hud-alert-stat-block {
  text-align: center; padding: 5px 4px;
  background: #0d1a31;
  border-radius: 3px;
  border: 1px solid rgba(255, 255, 255, 0.04);
}

.hud-alert-stat-block.critical {
  border-color: rgba(255, 77, 79, 0.2);
}

.hud-alert-stat-block.warning {
  border-color: rgba(255, 215, 0, 0.2);
}

.hud-alert-stat-block.info {
  border-color: rgba(0, 207, 255, 0.2);
}

.alert-stat-num {
  font-size: 18px; font-weight: 700;
  font-family: 'Rajdhani', sans-serif;
  line-height: 1.1;
}

.hud-alert-stat-block.critical .alert-stat-num { color: #FF4D4F; text-shadow: 0 0 10px rgba(255,77,79,0.5); }
.hud-alert-stat-block.warning .alert-stat-num { color: #FFD700; text-shadow: 0 0 10px rgba(255,215,0,0.5); }
.hud-alert-stat-block.info .alert-stat-num { color: var(--hud-cyan); text-shadow: 0 0 10px rgba(0,207,255,0.5); }

.alert-stat-label {
  font-size: 10px; color: var(--hud-text-dim);
  margin-top: 2px; letter-spacing: 0.5px;
}

/* 预警列表 */
.hud-warning-list {
  display: flex; flex-direction: column; gap: 8px;
}

.hud-select { width: 100%; }
.hud-select :deep(.el-input__wrapper),
.hud-select :deep(.el-select__wrapper) {
  background: rgba(5, 11, 26, 0.7) !important;
  box-shadow: 0 0 0 1px rgba(0, 207, 255, 0.3) !important;
}

.hud-select :deep(.el-input__inner),
.hud-select :deep(.el-select__placeholder),
.hud-select :deep(.el-select__selected-item span) {
  color: var(--hud-text) !important;
  font-size: 12px;
}

.hud-warning-scroll {
  max-height: 180px; overflow-y: auto;
}

.hud-warning-scroll::-webkit-scrollbar { width: 2px; }
.hud-warning-scroll::-webkit-scrollbar-thumb { background: rgba(0, 207, 255, 0.25); }

.hud-warning-item {
  display: flex; gap: 10px;
  padding: 10px; border-radius: 3px;
  background: rgba(0, 0, 0, 0.25);
  border-left: 3px solid transparent;
  cursor: pointer; transition: all 0.2s;
}

.hud-warning-item:hover { background: rgba(0, 0, 0, 0.4); }
.hud-warning-item.critical { border-left-color: var(--hud-red); animation: hudFlash 2s infinite; }
.hud-warning-item.high { border-left-color: var(--hud-orange); }
.hud-warning-item.medium { border-left-color: var(--hud-yellow); }
.hud-warning-item.low { border-left-color: var(--hud-green); }

@keyframes hudFlash {
  0%, 100% { background: rgba(255, 77, 79, 0.05); border-left-color: rgba(255, 77, 79, 0.6); }
  50% { background: rgba(255, 77, 79, 0.14); border-left-color: var(--hud-red); box-shadow: 0 0 12px rgba(255, 77, 79, 0.15); }
}

.hud-warning-level {
  width: 28px; height: 28px;
  display: flex; align-items: center; justify-content: center;
  border-radius: 50%; flex-shrink: 0; font-size: 14px;
}

.hud-warning-level.critical { background: rgba(255, 77, 79, 0.2); color: var(--hud-red); }
.hud-warning-level.high { background: rgba(250, 140, 22, 0.2); color: var(--hud-orange); }
.hud-warning-level.medium, .hud-warning-level.low { background: rgba(0, 207, 255, 0.15); color: var(--hud-cyan); }

.hud-warning-content { flex: 1; min-width: 0; }
.hud-warning-title { font-size: 12px; font-weight: 600; color: #fff; }
.hud-warning-desc { font-size: 11px; color: var(--hud-text-dim); margin-top: 2px; }
.hud-warning-time { font-size: 10px; color: rgba(255,255,255,0.35); margin-top: 2px; }

.hud-empty {
  display: flex; align-items: center; justify-content: center;
  gap: 8px; padding: 20px; color: var(--hud-text-dim); font-size: 12px;
}

.hud-empty.mini { padding: 12px; }
.hud-empty .el-icon { font-size: 24px; color: var(--hud-green); }

/* 违规飞行器 */
.hud-violation-section {
  background: rgba(255, 77, 79, 0.05);
  border: 1px solid rgba(255, 77, 79, 0.15);
  border-radius: 3px; overflow: hidden;
  margin-top: 4px;
}

.hud-violation-header {
  display: flex; justify-content: space-between; align-items: center;
  padding: 8px 12px; font-size: 12px;
  color: var(--hud-red); font-weight: 600;
  background: rgba(255, 77, 79, 0.08);
}

.hud-violation-count { font-size: 11px; color: var(--hud-text-dim); font-weight: 400; }

.hud-violation-scroll {
  max-height: 150px; overflow-y: auto;
}

.hud-violation-scroll::-webkit-scrollbar { width: 2px; }
.hud-violation-scroll::-webkit-scrollbar-thumb { background: rgba(255, 77, 79, 0.2); }

.hud-violation-item {
  display: flex; align-items: center; gap: 8px;
  padding: 8px 12px; cursor: pointer;
  transition: all 0.2s;
  border-bottom: 1px solid rgba(255,255,255,0.03);
}

.hud-violation-item:hover { background: rgba(255, 77, 79, 0.08); }
.hud-violation-item.processed { opacity: 0.5; }

.hud-violation-dot {
  width: 6px; height: 6px; border-radius: 50%;
  background: var(--hud-red); box-shadow: 0 0 4px var(--hud-red);
  flex-shrink: 0;
}

.hud-violation-dot.black-fly { background: var(--hud-yellow); box-shadow: 0 0 4px var(--hud-yellow); }

.hud-violation-info { flex: 1; min-width: 0; }
.hud-violation-name { font-size: 12px; color: #fff; }

.hud-violation-reason { font-size: 10px; color: var(--hud-red); margin-top: 1px; }

.hud-violation-status {
  font-size: 10px; padding: 2px 6px; border-radius: 2px;
  background: rgba(255, 77, 79, 0.15); color: var(--hud-red);
}

.hud-violation-status.done { background: rgba(82, 196, 26, 0.15); color: var(--hud-green); }

.black-fly-tag {
  font-size: 10px; padding: 1px 4px; border-radius: 2px;
  background: rgba(255, 215, 0, 0.3); color: var(--hud-yellow);
  margin-left: 4px; vertical-align: middle;
}

/* 待办事项 */
.hud-todo-list {
  display: flex; flex-direction: column; gap: 12px;
}

.hud-todo-section { }

.hud-todo-header {
  display: flex; justify-content: space-between; align-items: center;
  padding-bottom: 6px; border-bottom: 1px solid rgba(0, 207, 255, 0.12);
  font-size: 12px; color: var(--hud-text-dim);
}

.hud-todo-count {
  font-size: 11px; padding: 1px 6px;
  border-radius: 8px;
  background: rgba(0, 207, 255, 0.1); color: var(--hud-cyan);
}

.hud-todo-item {
  display: flex; align-items: center; gap: 10px;
  padding: 8px 10px; margin-top: 6px;
  background: rgba(0, 0, 0, 0.2);
  border-radius: 3px; cursor: pointer;
  transition: all 0.2s;
}

.hud-todo-item:hover { background: rgba(0, 207, 255, 0.06); }

.hud-todo-dot {
  width: 6px; height: 6px; border-radius: 50%; flex-shrink: 0;
}

.hud-todo-dot.task { background: var(--hud-blue); box-shadow: 0 0 4px var(--hud-blue); }
.hud-todo-dot.aircraft { background: var(--hud-orange); box-shadow: 0 0 4px var(--hud-orange); }
.hud-todo-dot.landing { background: var(--hud-green); box-shadow: 0 0 4px var(--hud-green); }

.hud-todo-info { flex: 1; min-width: 0; }
.hud-todo-name { font-size: 12px; color: #fff; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.hud-todo-meta { font-size: 10px; color: var(--hud-text-dim); margin-top: 2px; }
.hud-todo-arrow { color: var(--hud-text-dim); font-size: 12px; }

/* 详情面板 */
.hud-detail-type { margin-bottom: 12px; }

.hud-type-tag {
  font-size: 11px; padding: 3px 10px; border-radius: 2px;
}

.hud-type-tag.type-prohibited { background: rgba(255, 77, 79, 0.15); color: var(--hud-red); }
.hud-type-tag.type-restricted { background: rgba(255, 215, 0, 0.15); color: var(--hud-yellow); }
.hud-type-tag.type-open { background: rgba(82, 196, 26, 0.15); color: var(--hud-green); }
.hud-type-tag.type-controlled { background: rgba(24, 144, 255, 0.15); color: var(--hud-blue); }
.hud-type-tag.type-unknown { background: rgba(128, 128, 128, 0.15); color: #888; }

.hud-detail-grid {
  display: grid; grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.hud-detail-item {
  display: flex; flex-direction: column; gap: 2px;
}

.hud-detail-item .label {
  font-size: 10px; color: var(--hud-text-dim);
  text-transform: uppercase; letter-spacing: 0.5px;
}

.hud-detail-item .value {
  font-size: 13px; color: #fff; font-weight: 500;
}

.hud-detail-item .value.cyan { color: var(--hud-cyan); }
.hud-detail-item .value.red { color: var(--hud-red); }
.hud-detail-item .value.mono { font-family: 'Courier New', monospace; font-size: 12px; }

/* 违规告警框 */
.hud-alert-box {
  background: rgba(255, 77, 79, 0.06);
  border: 1px solid rgba(255, 77, 79, 0.25);
  border-radius: 3px; padding: 12px;
  margin-bottom: 12px;
}

.hud-alert-header {
  display: flex; align-items: center; gap: 6px;
  font-size: 13px; color: var(--hud-red); font-weight: 600;
  padding-bottom: 8px;
  border-bottom: 1px solid rgba(255, 77, 79, 0.2);
  margin-bottom: 8px;
}

.hud-alert-row {
  font-size: 12px; color: var(--hud-text); margin-bottom: 4px;
}

.hud-alert-row b { color: #fff; }

.hud-alert-actions {
  display: flex; gap: 8px; margin-top: 10px;
}
.hud-alert-actions-grid {
  display: grid; grid-template-columns: repeat(2, 1fr); gap: 8px; margin-top: 10px;
}

/* 操作按钮 */
.hud-action-btn {
  flex: 1; display: flex; align-items: center; justify-content: center;
  gap: 4px; padding: 7px 8px;
  border: 1px solid rgba(0, 207, 255, 0.3);
  background: rgba(0, 207, 255, 0.08);
  color: var(--hud-cyan); border-radius: 2px;
  cursor: pointer; transition: all 0.25s;
  font-size: 12px; font-family: inherit;
  text-shadow: 0 0 4px rgba(0, 207, 255, 0.2);
}

.hud-action-btn:hover {
  background: rgba(0, 207, 255, 0.15);
  border-color: var(--hud-cyan);
  box-shadow: 0 0 10px rgba(0, 207, 255, 0.25);
  text-shadow: 0 0 8px rgba(0, 207, 255, 0.4);
}
.hud-action-btn.active {
  background: rgba(0, 207, 255, 0.2);
  border-color: var(--hud-cyan);
  box-shadow: 0 0 12px rgba(0, 207, 255, 0.3);
}

.hud-action-btn.green {
  border-color: rgba(82, 196, 26, 0.3);
  background: rgba(82, 196, 26, 0.08);
  color: var(--hud-green);
}

.hud-action-btn.green.done { background: rgba(82, 196, 26, 0.2); }
.hud-action-btn.green:hover { border-color: var(--hud-green); }

.hud-action-btn.yellow {
  border-color: rgba(255, 215, 0, 0.3);
  background: rgba(255, 215, 0, 0.08);
  color: var(--hud-yellow);
}

.hud-action-btn.yellow:hover { border-color: var(--hud-yellow); }
.hud-action-btn.yellow.active { background: rgba(255, 215, 0, 0.25); }

.hud-action-btn.red {
  border-color: rgba(255, 77, 79, 0.35);
  background: rgba(255, 77, 79, 0.12);
  color: #ff9a9c;
}
.hud-action-btn.red:hover { border-color: #ff4d4f; }

.hud-penalty-select {
  flex: 1;
  background: rgba(10, 20, 35, 0.9);
  color: #fff;
  border: 1px solid rgba(0, 207, 255, 0.35);
  border-radius: 2px;
  padding: 0 8px;
  font-size: 12px;
}

.hud-action-btn:disabled { opacity: 0.4; cursor: not-allowed; }


.hud-detail-actions {
  display: flex; gap: 8px; margin-top: 12px;
  padding-top: 12px; border-top: 1px solid rgba(0, 207, 255, 0.12);
}

/* 回放控制面板 */
.hud-playback-panel {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 77, 79, 0.2);
}

.playback-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.playback-title {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.8);
  font-weight: 600;
}

.playback-controls {
  display: flex;
  gap: 6px;
}

.playback-btn {
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 207, 255, 0.1);
  border: 1px solid rgba(0, 207, 255, 0.3);
  border-radius: 3px;
  color: #00CFFF;
  cursor: pointer;
  transition: all 0.2s;
}

.playback-btn:hover {
  background: rgba(0, 207, 255, 0.2);
  border-color: rgba(0, 207, 255, 0.5);
}

.playback-btn.play-pause {
  width: 32px;
  background: rgba(0, 207, 255, 0.2);
  border-color: rgba(0, 207, 255, 0.5);
}

.playback-speed {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
}

.speed-label {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.6);
}

.speed-btn {
  flex: 1;
  height: 22px;
  font-size: 11px;
  background: rgba(0, 0, 0, 0.3);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 2px;
  color: rgba(255, 255, 255, 0.6);
  cursor: pointer;
  transition: all 0.2s;
}

.speed-btn:hover {
  background: rgba(0, 207, 255, 0.15);
  border-color: rgba(0, 207, 255, 0.3);
  color: #00CFFF;
}

.speed-btn.active {
  background: rgba(0, 207, 255, 0.25);
  border-color: #00CFFF;
  color: #fff;
}

.playback-progress {
  margin-top: 8px;
}

.progress-bar {
  position: relative;
  height: 6px;
  background: rgba(0, 0, 0, 0.5);
  border-radius: 3px;
  cursor: pointer;
  overflow: visible;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #00CFFF, #0088FF);
  border-radius: 3px;
  transition: width 0.1s linear;
}

.violation-marker {
  position: absolute;
  top: -4px;
  width: 14px;
  height: 14px;
  background: #FF4D4F;
  border: 2px solid #fff;
  border-radius: 50%;
  transform: translateX(-50%);
  box-shadow: 0 0 8px rgba(255, 77, 79, 0.6);
  z-index: 10;
}

.progress-info {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 4px;
  font-size: 10px;
  color: rgba(255, 255, 255, 0.6);
}

.violation-tag {
  padding: 2px 6px;
  background: rgba(255, 77, 79, 0.2);
  border: 1px solid rgba(255, 77, 79, 0.4);
  border-radius: 3px;
  color: #FF4D4F;
  font-size: 9px;
}

/* 通信链路 */
.hud-comm-grid {
  display: grid; grid-template-columns: repeat(2, 1fr); gap: 8px;
}

.hud-comm-item {
  display: flex; align-items: center; gap: 6px;
  font-size: 12px; color: var(--hud-text-dim);
}

.hud-comm-item b { color: #fff; margin-left: auto; font-size: 11px; }

.hud-comm-dot {
  width: 6px; height: 6px; border-radius: 50%; flex-shrink: 0;
}

.hud-comm-dot.online { background: var(--hud-green); box-shadow: 0 0 4px var(--hud-green); }
.hud-comm-dot.warn { background: var(--hud-orange); box-shadow: 0 0 4px var(--hud-orange); }

/* 信号强度折线 */
.hud-signal-chart { margin-top: 8px; }
.signal-trend-svg { width: 100%; height: 36px; }

/* ==================== 工具按钮栏 ==================== */
.hud-tool-bar {
  position: absolute;
  bottom: 123px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 110;
  display: flex;
  align-items: center;
  width: 560px;
  height: 50px;
  background: linear-gradient(to top, #011a3c, #001b3a 50%, #01254f);
  border: 2px solid rgba(0, 207, 255, 0.5);
  box-shadow: 0 0 16px rgba(0, 207, 255, 0.15), inset 0 0 20px rgba(0, 207, 255, 0.1);
}

.hud-tool-cell {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  cursor: pointer;
  transition: all 0.25s;
  height: 100%;
}

.hud-tool-cell:hover {
  background: rgba(0, 207, 255, 0.1);
}

.hud-tool-cell:hover .tool-icon {
  color: #00CFFF;
  text-shadow: 0 0 6px rgba(0, 207, 255, 0.5);
}

.hud-tool-cell:hover .tool-label {
  color: rgba(230, 247, 255, 0.9);
}

.hud-tool-cell.active .tool-icon {
  color: #00CFFF;
  text-shadow: 0 0 8px rgba(0, 207, 255, 0.6);
}

.hud-tool-cell.active .tool-label {
  color: #00CFFF;
}

.tool-icon {
  font-size: 16px;
  color: rgba(230, 247, 255, 0.65);
  transition: all 0.25s;
}

.tool-label {
  font-size: 10px;
  color: rgba(230, 247, 255, 0.55);
  transition: all 0.25s;
  white-space: nowrap;
}

.hud-tool-divider {
  width: 1px;
  height: 25px;
  background: rgba(0, 207, 255, 0.25);
  flex-shrink: 0;
}

/* 高度层信息（内嵌在顶部导航栏） */
.topbar-altitude-info {
  display: flex;
  align-items: center;
  gap: 4px;
  font-family: 'Rajdhani', monospace;
  font-size: 12px;
  color: rgba(230, 247, 255, 0.7);
}

.altitude-layer-tag {
  font-size: 10px;
  color: #00CFFF;
  background: rgba(0, 207, 255, 0.1);
  border: 1px solid rgba(0, 207, 255, 0.25);
  border-radius: 3px;
  padding: 1px 6px;
}

/* 天气浮层 */
.hud-weather-popup {
  position: absolute;
  top: 120px; right: 16px;
  width: 320px;
  z-index: 100;
  background: rgba(10, 40, 80, 0.6);
  border: 1px solid var(--hud-border);
  border-radius: var(--hud-radius);
  padding: 14px;
  backdrop-filter: var(--hud-glass);
  box-shadow: 0 0 16px rgba(0, 207, 255, 0.25);
}
.weather-popup-title { font-size: 12px; color: #00CFFF; font-weight: 600; margin-bottom: 8px; letter-spacing: 1px; }
.weather-popup-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 6px; }
.weather-popup-item { display: flex; justify-content: space-between; }
.wp-label { font-size: 11px; color: rgba(230,247,255,0.5); }
.wp-val { font-size: 12px; color: #E6F7FF; font-family: 'Rajdhani', sans-serif; font-weight: bold; }

/* ==================== 中间区域悬浮信息元素 ==================== */
.hud-mid-overlay {
  position: absolute;
  top: 80px; bottom: 80px;
  left: 330px; right: 350px;
  pointer-events: none;
  z-index: 90;
}

/* 高度分层虚线 */
.hud-altitude-layers {
  position: absolute;
  right: 20px; top: 0; bottom: 0;
  width: 100px;
}

.hud-altitude-line {
  position: absolute;
  right: 0; left: 0;
  display: flex; align-items: center; gap: 8px;
}

.altitude-dash {
  flex: 1; height: 0;
  border-top: 1px dashed rgba(0, 207, 255, 0.2);
  box-shadow: 0 0 6px rgba(0, 207, 255, 0.08);
}

.altitude-label {
  font-size: 10px; color: rgba(0, 207, 255, 0.4);
  white-space: nowrap; letter-spacing: 0.5px;
  font-family: 'Rajdhani', sans-serif;
}

/* ==================== 3D空域标签样式 ==================== */
.airspace-label-overlay {
  position: absolute;
  pointer-events: none;
  z-index: 50;
  transform: translate(-50%, -100%);
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 3px 10px;
  border-radius: 3px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.5px;
  white-space: nowrap;
  backdrop-filter: blur(4px);
  transition: opacity 0.3s;
}
.airspace-label-overlay::after {
  content: '';
  position: absolute;
  bottom: -5px;
  left: 50%;
  transform: translateX(-50%);
  width: 0; height: 0;
  border-left: 5px solid transparent;
  border-right: 5px solid transparent;
}

/* ==================== 鹰眼地图 ==================== */
.hud-overview {
  position: absolute;
  bottom: 80px; left: 16px;
  width: 200px;
  background: rgba(10, 40, 80, 0.6);
  border: 1px solid var(--hud-border);
  border-radius: var(--hud-radius);
  overflow: hidden; z-index: 100;
  backdrop-filter: var(--hud-glass);
  box-shadow: 0 0 16px rgba(0, 207, 255, 0.25);
}

.hud-overview-title {
  padding: 6px 12px;
  font-size: 11px; font-weight: 600;
  color: var(--hud-cyan); letter-spacing: 1px;
  border-bottom: 1px solid rgba(0, 207, 255, 0.15);
  background: rgba(0, 207, 255, 0.06);
  text-shadow: 0 0 6px rgba(0, 207, 255, 0.3);
}

.hud-overview-map { width: 100%; height: 160px; }

.hud-overview-stats {
  display: flex; border-top: 1px solid rgba(0, 207, 255, 0.12);
}

.hud-overview-stat {
  flex: 1; text-align: center;
  padding: 6px; font-size: 10px; color: var(--hud-text-dim);
}

.hud-overview-stat span:first-child {
  display: block; font-size: 16px; font-weight: 700;
  font-family: 'Rajdhani', sans-serif;
}

.hud-overview-stat .cyan { color: var(--hud-cyan); text-shadow: 0 0 6px rgba(0, 207, 255, 0.3); }
.hud-overview-stat .red { color: var(--hud-red); text-shadow: 0 0 6px rgba(255, 77, 79, 0.3); }

/* ==================== 图层面板 ==================== */
.hud-layer-panel {
  position: absolute;
  top: 120px; right: 16px;
  width: 320px;
  background: rgba(10, 40, 80, 0.6);
  border: 1px solid var(--hud-border);
  border-radius: var(--hud-radius);
  padding: 14px; min-width: 180px;
  z-index: 100;
  backdrop-filter: var(--hud-glass);
  box-shadow: 0 0 16px rgba(0, 207, 255, 0.25);
}

.hud-layer-title {
  font-size: 12px; font-weight: 600;
  color: var(--hud-cyan); letter-spacing: 1px;
  margin-bottom: 10px; padding-bottom: 6px;
  border-bottom: 1px solid rgba(0, 207, 255, 0.15);
  text-shadow: 0 0 6px rgba(0, 207, 255, 0.3);
}

.hud-layer-item {
  display: flex; align-items: center; justify-content: space-between;
  padding: 6px 0; font-size: 12px;
}

.hud-layer-item :deep(.el-checkbox__label) {
  display: flex; align-items: center; gap: 6px;
  color: var(--hud-text);
}

.hud-layer-dot {
  width: 8px; height: 8px; border-radius: 2px;
}

.hud-layer-count {
  font-size: 11px; color: var(--hud-text-dim);
}

/* ==================== 比例尺（左下角） ==================== */
.hud-scale-bar {
  position: absolute;
  bottom: 24px; left: 16px;
  z-index: 100;
  display: flex; flex-direction: column; align-items: flex-start; gap: 2px;
}

.scale-bar-line {
  width: 80px; height: 3px;
  background: rgba(0, 207, 255, 0.7);
  border-left: 2px solid rgba(0, 207, 255, 0.9);
  border-right: 2px solid rgba(0, 207, 255, 0.9);
  border-radius: 1px;
}

.scale-bar-label {
  font-size: 10px; color: rgba(230, 247, 255, 0.6);
  font-family: 'Rajdhani', sans-serif;
  letter-spacing: 0.5px;
}

/* ==================== 顶部导航第二行 - 指北针 + 经纬度 ==================== */
.topbar-compass {
  display: flex;
  align-items: center;
  filter: drop-shadow(0 0 4px rgba(0, 207, 255, 0.3));
}

.topbar-coord {
  display: flex;
  align-items: center;
  gap: 4px;
  font-family: 'Rajdhani', monospace;
  font-size: 12px;
  color: rgba(230, 247, 255, 0.7);
  letter-spacing: 0.3px;
}

.coord-label {
  color: #00CFFF;
  font-size: 10px;
  font-weight: 700;
  margin-right: 1px;
}

.coord-sep {
  display: inline-block;
  width: 1px;
  height: 14px;
  background: rgba(0, 207, 255, 0.25);
  margin: 0 6px;
}

.hud-legend-group {
  display: flex; align-items: center; gap: 5px;
  font-size: 11px; color: var(--hud-text-dim);
}

.hud-legend-color {
  width: 10px; height: 10px; border-radius: 2px; flex-shrink: 0;
}

.hud-legend-sep {
  width: 1px; height: 16px;
  background: rgba(0, 207, 255, 0.3);
}

.hud-legend-hint {
  font-size: 10px; color: rgba(255, 255, 255, 0.3);
  letter-spacing: 0.5px;
}

/* ==================== 全局辅助 ==================== */
.hud-select :deep(.el-input__inner::placeholder) { color: var(--hud-text-dim); }

/* Scrollbar global for HUD panels */
.hud-right-panel ::-webkit-scrollbar,
.hud-left-panel ::-webkit-scrollbar { width: 2px; }
.hud-right-panel ::-webkit-scrollbar-thumb,
.hud-left-panel ::-webkit-scrollbar-thumb { background: rgba(0, 207, 255, 0.25); border-radius: 1px; }

/* 鹰眼地图飞行器标记 */
.overview-aircraft-marker {
  width: 6px; height: 6px;
  background: var(--hud-cyan); border-radius: 50%;
  border: 1px solid #fff;
  box-shadow: 0 0 3px var(--hud-cyan);
}

/* ==================== 全局氛围扫描线 ==================== */
.hud-atmosphere-scan {
  position: absolute; inset: 0;
  pointer-events: none;
  z-index: 52;
  overflow: hidden;
}

.hud-atmosphere-scan::before {
  content: '';
  position: absolute;
  top: -2px; left: 0; right: 0;
  height: 2px;
  background: linear-gradient(90deg, transparent 10%, rgba(0, 207, 255, 0.1) 30%, rgba(0, 207, 255, 0.15) 50%, rgba(0, 207, 255, 0.1) 70%, transparent 90%);
  box-shadow: 0 0 20px 4px rgba(0, 207, 255, 0.06);
  animation: atmosphereScan 8s linear infinite;
}

.hud-atmosphere-scan::after {
  content: '';
  position: absolute;
  bottom: -2px; left: 0; right: 0;
  height: 1px;
  background: linear-gradient(90deg, transparent 20%, rgba(0, 207, 255, 0.05) 40%, rgba(0, 207, 255, 0.08) 50%, rgba(0, 207, 255, 0.05) 60%, transparent 80%);
  animation: atmosphereScan 12s linear infinite reverse;
}

@keyframes atmosphereScan {
  0% { transform: translateY(0); }
  100% { transform: translateY(100vh); }
}
/* 飞行器状态监控 */
.hud-status-top {
  display: flex; gap: 10px; align-items: stretch;
  margin-bottom: 10px;
}
.hud-status-pie {
  width: 120px; min-width: 120px; height: 120px;
  position: relative; flex-shrink: 0;
}
.hud-pie-center {
  position: absolute; top: 50%; left: 50%;
  transform: translate(-50%, -50%);
  text-align: center; pointer-events: none;
}
.pie-center-num {
  display: block; font-size: 22px; font-weight: bold;
  color: var(--hud-cyan); font-family: 'Rajdhani', monospace;
  text-shadow: 0 0 8px rgba(0,207,255,0.4);
}
.pie-center-label {
  display: block; font-size: 10px; color: rgba(200,230,255,0.5);
}
.hud-status-types {
  flex: 1; display: flex; flex-direction: column; gap: 4px;
  justify-content: center; overflow: hidden;
}
.hud-type-item {
  display: flex; align-items: center; gap: 6px;
  font-size: 12px; color: var(--hud-text);
  white-space: nowrap;
}
.hud-type-dot {
  width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0;
}
.hud-type-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; }
.hud-type-count { font-weight: bold; color: #fff; font-family: 'Rajdhani', monospace; }
.hud-type-pct { color: rgba(200,230,255,0.5); font-size: 11px; }

.hud-status-bottom {
  background: rgba(0,10,25,0.5);
  border: 1px solid rgba(0,207,255,0.08);
  border-radius: 3px; padding: 6px;
  overflow-y: auto;
  max-height: 160px;
}
.hud-status-bottom::-webkit-scrollbar { width: 2px; }
.hud-status-bottom::-webkit-scrollbar-thumb { background: rgba(0,207,255,0.25); border-radius: 1px; }

.hud-device-list {
  display: flex; flex-direction: column; gap: 2px;
}

.hud-device-row {
  display: flex; align-items: center; gap: 8px;
  padding: 4px 6px; border-radius: 3px;
  cursor: pointer; transition: background 0.2s;
}
.hud-device-row:hover { background: rgba(0,207,255,0.08); }
.hud-device-row:active { background: rgba(0,207,255,0.18); }

.hud-device-row-dot {
  width: 6px; height: 6px; border-radius: 50%;
  background: var(--hud-cyan); flex-shrink: 0;
  box-shadow: 0 0 4px var(--hud-cyan);
}
.hud-device-row-dot.abnormal { background: #FF4D4F; box-shadow: 0 0 4px #FF4D4F; }

.hud-device-row-info {
  flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 1px;
}
.hud-device-row-name { font-size: 11px; color: #E6F7FF; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.hud-device-row-no { font-size: 9px; color: rgba(230,247,255,0.4); }

.hud-device-row-alt {
  font-size: 11px; color: var(--hud-cyan); font-family: 'Rajdhani', sans-serif;
  font-weight: bold;
}
.hud-device-row-status { font-size: 10px; }
.hud-device-row-status.cyan { color: var(--hud-cyan); }
.hud-device-row-status.red { color: #FF4D4F; }
.hud-device-img {
  width: 52px; height: 42px;
  display: flex; align-items: center; justify-content: center;
  border-radius: 2px; overflow: hidden;
  background: rgba(0,10,25,0.4);
}
.hud-device-img img {
  width: 100%; height: 100%; object-fit: cover;
}
.hud-device-id {
  font-size: 10px; color: var(--hud-cyan);
  font-family: 'Rajdhani', monospace;
  text-align: center; word-break: break-all;
}
.hud-device-info {
  flex: 1; display: flex; flex-direction: column; gap: 3px;
  justify-content: center;
}
.hud-device-info .hud-info-row {
  display: flex; justify-content: space-between;
  font-size: 11px; line-height: 1.4;
}
.hud-device-info .hud-info-row .label {
  color: var(--hud-text-dim);
}
.hud-device-info .hud-info-row .value {
  color: var(--hud-text); font-weight: 500;
}
.hud-device-info .hud-info-row .value.cyan { color: var(--hud-cyan); }
.hud-device-info .hud-info-row .value.red { color: #ff4d4f; }

/* 图例与说明 */
.legend-help-wrap { margin-top: 6px; }
.hud-legend-grid {
  display: grid; grid-template-columns: 1fr 1fr;
  gap: 4px 10px; padding: 4px 0;
}
.hud-legend-item {
  display: flex; align-items: center; gap: 6px;
  font-size: 11px; color: var(--hud-text);
}
.hud-legend-item .hud-legend-color {
  width: 10px; height: 10px; border-radius: 2px; flex-shrink: 0;
}
.hud-help-tips {
  margin-top: 6px; padding-top: 6px;
  border-top: 1px solid rgba(0,207,255,0.08);
  display: grid; grid-template-columns: 1fr 1fr;
  gap: 3px 10px;
}
.hud-help-tip {
  font-size: 10px; color: rgba(200,230,255,0.4);
}

/* 自定义运行态势总览赛博朋克风样式 */
.hud-cyber-overview {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 6px 6px;
  padding: 2px;
}
.cyber-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 5px 8px;
  background: var(--bg);
  border: 1px solid var(--border);
  border-radius: 4px;
  overflow: hidden;
  transition: all 0.3s ease;
  cursor: default;
  box-sizing: border-box;
}
.cyber-item:hover {
  transform: translateY(-2px);
  background: var(--border);
  box-shadow: 0 4px 12px var(--border);
}
.cyber-bar {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: var(--c);
  box-shadow: 0 0 10px var(--c);
}
.cyber-icon {
  font-size: 18px;
  color: var(--c);
  filter: drop-shadow(0 0 4px var(--c));
}
.cyber-info {
  display: flex;
  flex-direction: column;
}
.cyber-label {
  font-size: 10px;
  color: rgba(230, 247, 255, 0.7);
  margin-bottom: 2px;
  white-space: nowrap;
}
.cyber-val {
  font-size: 16px;
  color: #fff;
  font-family: 'Rajdhani', sans-serif;
  line-height: 1.1;
  text-shadow: 0 0 8px var(--c);
}
.cyber-unit {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.5);
  margin-left: 2px;
}
.cyber-alert {
  animation: cyber-pulse 2s infinite;
}
@keyframes cyber-pulse {
  0% { box-shadow: 0 0 0 0 rgba(255, 0, 85, 0.4) inset; }
  50% { box-shadow: 0 0 20px 0 rgba(255, 0, 85, 0.4) inset; }
  100% { box-shadow: 0 0 0 0 rgba(255, 0, 85, 0.4) inset; }
}
</style>

<style>
/* HUD Dialog Theme - Global Styles */
.notify-dialog-wrapper.hud-theme .el-dialog {
  opacity: 1;
}

/* 时间筛选 - 基础运行数据用标签页样式 */
.period-filter {
  display: flex;
  gap: 0;
  margin-bottom: 20px;
  background: rgba(0, 0, 0, 0.3);
  border-radius: 6px;
  overflow: hidden;
  position: relative;
  z-index: 10;
}

.period-filter .period-btn {
  flex: 1;
  padding: 8px 12px;
  background: transparent;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.6);
  border-right: 1px solid rgba(255, 255, 255, 0.1);
}

.period-filter .period-btn:last-child {
  border-right: none;
}

.period-filter .period-btn:hover {
  background: rgba(255, 255, 255, 0.05);
  color: rgba(255, 255, 255, 0.9);
}

.period-filter .period-btn.active {
  background: rgba(82, 196, 26, 0.3);
  color: #73d13d;
  font-weight: 500;
}

/* 统计数据卡片 */
.stat-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-bottom: 12px;
}

.stat-card {
  background: rgba(0, 0, 0, 0.25);
  border-radius: 8px;
  padding: 12px 8px;
  text-align: center;
  border: 1px solid rgba(255, 255, 255, 0.08);
  transition: all 0.2s;
}

.stat-card:hover {
  background: rgba(0, 0, 0, 0.35);
  border-color: rgba(255, 255, 255, 0.15);
  transform: translateY(-2px);
}

.stat-card.warning {
  background: rgba(255, 77, 79, 0.15);
  border-color: rgba(255, 77, 79, 0.3);
}

.stat-card.warning:hover {
  background: rgba(255, 77, 79, 0.25);
  border-color: rgba(255, 77, 79, 0.5);
}

.stat-card .stat-value.primary {
  color: #88ccff;
}

.stat-card .stat-value.orange {
  color: #ffa940;
}

.stat-card .stat-value.blue {
  color: #1890ff;
}

.stat-card .stat-value.info {
  color: #36cfc9;
}

.stat-card .stat-value.danger {
  color: #ff7875;
}

.stat-value {
  font-size: 26px;
  font-weight: bold;
  color: #88ccff;
  line-height: 1.2;
}

.stat-value.expected {
  color: #faad14;
}

.stat-value.actual {
  color: #52c41a;
}

.stat-card.warning .stat-value {
  color: #ff7875;
}

.stat-label {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.6);
  margin-top: 6px;
}

/* 饼状图容器 */
.pie-chart-container {
  background: rgba(0, 0, 0, 0.2);
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 12px;
}

.pie-title {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.7);
  margin-bottom: 10px;
  text-align: center;
}

.pie-chart {
  width: 100%;
  height: 140px;
}

.pie-legend {
  display: flex;
  justify-content: center;
  gap: 16px;
  margin-top: 8px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.legend-dot.online {
  background: #88ccff;
}

.legend-dot.executing {
  background: #52c41a;
}

.legend-dot.warning {
  background: #ff7875;
}

.legend-label {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.6);
}

.legend-value {
  font-size: 12px;
  font-weight: 600;
  color: #fff;
}

.pie-total {
  text-align: center;
  margin-top: 10px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.6);
}

.pie-total .total-value {
  color: #88ccff;
  font-weight: bold;
  font-size: 14px;
}

/* 异常飞行器区域 */
.abnormal-section {
  background: rgba(255, 77, 79, 0.1);
  border-radius: 8px;
  overflow: hidden;
  flex-shrink: 0;
  max-height: 340px;
  display: flex;
  flex-direction: column;
  margin-top: 350px;
}

.abnormal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
}

.abnormal-title {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #ff7875;
  font-size: 13px;
}

.abnormal-count {
  display: flex;
  align-items: center;
  gap: 4px;
}

.abnormal-count .count-value {
  font-size: 18px;
  font-weight: bold;
  color: #ff4d4f;
}

.expand-icon {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
}

/* 异常飞行器列表 */
.abnormal-list {
  flex: 1;
  overflow-y: auto;
  border-top: 1px solid rgba(255, 77, 79, 0.3);
  padding-top: 8px;
}

.abnormal-list-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: rgba(255, 136, 0, 0.1);
  border-radius: 4px;
  margin-bottom: 8px;
  gap: 8px;
}

.abnormal-list-header .el-checkbox {
  color: #ff8800;
  flex-shrink: 0;
}

.abnormal-list::-webkit-scrollbar {
  width: 4px;
}

.abnormal-list::-webkit-scrollbar-thumb {
  background: rgba(255, 77, 79, 0.3);
  border-radius: 2px;
}

.abnormal-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  background: rgba(255, 77, 79, 0.1);
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
  margin-bottom: 6px;
  border-left: 3px solid #ff4d4f;
}

.abnormal-item:hover {
  background: rgba(255, 77, 79, 0.2);
}

.abnormal-icon {
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: rgba(255, 77, 79, 0.2);
  color: #ff7875;
}

.abnormal-info {
  flex: 1;
}

.abnormal-name {
  font-size: 13px;
  color: #fff;
  font-weight: 500;
}

.abnormal-no {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.5);
}

.abnormal-reason {
  font-size: 10px;
  color: #ff7875;
  margin-top: 2px;
}

.abnormal-status {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
  background: rgba(255, 77, 79, 0.3);
  color: #ff7875;
}

/* 已处理违规飞行器样式 */
.abnormal-item.processed {
  background: rgba(128, 128, 128, 0.1);
  border-left: 3px solid #8c8c8c;
  opacity: 0.7;
}

.abnormal-item.processed:hover {
  background: rgba(128, 128, 128, 0.2);
}

.abnormal-item.processed .abnormal-icon {
  background: rgba(128, 128, 128, 0.2);
  color: #8c8c8c;
}

.abnormal-item.processed .abnormal-name {
  color: rgba(255, 255, 255, 0.6);
}

.abnormal-item.processed .abnormal-no {
  color: rgba(255, 255, 255, 0.4);
}

.abnormal-item.processed .abnormal-reason {
  color: #8c8c8c;
}

.abnormal-status.processed {
  background: rgba(128, 128, 128, 0.3);
  color: #8c8c8c;
}

.abnormal-processed-time {
  font-size: 10px;
  color: rgba(255, 255, 255, 0.4);
  margin-top: 2px;
}

.processed-section {
  margin-top: 10px;
}

.processed-section .abnormal-header {
  background: rgba(128, 128, 128, 0.15);
}

.processed-section .count-value.processed {
  color: #8c8c8c;
}

.abnormal-actions {
  display: flex;
  gap: 4px;
  margin-left: auto;
}

.action-mini-btn {
  width: 26px;
  height: 26px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
  font-size: 12px;
}

.action-mini-btn.process {
  background: rgba(82, 196, 26, 0.2);
  color: #73d13d;
}

.action-mini-btn.process:hover {
  background: rgba(82, 196, 26, 0.4);
}

.action-mini-btn.blackfly {
  background: rgba(250, 173, 20, 0.2);
  color: #ffc53d;
}

.action-mini-btn.blackfly:hover {
  background: rgba(250, 173, 20, 0.4);
}

.action-mini-btn.blackfly.active {
  background: rgba(250, 173, 20, 0.5);
  color: #fff;
  box-shadow: 0 0 8px rgba(250, 173, 20, 0.5);
}

.abnormal-icon.black-fly {
  background: rgba(250, 173, 20, 0.3);
  color: #ffc53d;
}

/* 历史遗留样式 */
.abnormal-item.historical {
  border-left: 3px solid #722ed1;
  background: linear-gradient(135deg, rgba(114, 46, 209, 0.1), transparent);
}

.abnormal-item.historical .abnormal-icon {
  background: rgba(114, 46, 209, 0.3);
  color: #b37feb;
}

.historical-tag {
  display: inline-block;
  font-size: 10px;
  padding: 1px 4px;
  border-radius: 2px;
  background: rgba(114, 46, 209, 0.3);
  color: #b37feb;
  margin-left: 6px;
  font-weight: 500;
}

/* 左上角历史遗留标签 */
.historical-tag-top {
  position: absolute;
  top: 0;
  left: 0;
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 0 0 4px 0;
  background: rgba(114, 46, 209, 0.9);
  color: #fff;
  font-weight: 500;
  z-index: 1;
}

.black-fly-tag {
  display: inline-block;
  font-size: 10px;
  padding: 1px  4px;
  border-radius: 2px;
  background: rgba(250, 173, 20, 0.3);
  color: #ffc53d;
  margin-left: 4px;
  vertical-align: middle;
}

.black-fly-badge {
  display: inline-block;
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  background: rgba(250, 173, 20, 0.4);
  color: #ffc53d;
  margin-left: 8px;
}

.violation-actions {
  display: flex;
  gap: 8px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 77, 79, 0.2);
}

.violation-actions .action-btn {
  flex: 1;
  padding: 8px 12px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  transition: all 0.2s;
}

.violation-actions .action-btn.process {
  background: rgba(255, 255, 255, 0.1);
  color: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.violation-actions .action-btn.process:hover {
  background: rgba(255, 255, 255, 0.2);
  border-color: rgba(255, 255, 255, 0.4);
}

.violation-actions .action-btn.process.is-processed {
  background: rgba(82, 196, 26, 0.2);
  color: #73d13d;
  border: 1px solid rgba(82, 196, 26, 0.3);
}

.violation-actions .action-btn.process.is-processed:hover {
  background: rgba(82, 196, 26, 0.3);
  border-color: rgba(82, 196, 26, 0.5);
}

.violation-actions .action-btn.blackfly {
  background: rgba(250, 173, 20, 0.15);
  color: #ffc53d;
  border: 1px solid rgba(250, 173, 20, 0.3);
}

.violation-actions .action-btn.blackfly:hover {
  background: rgba(250, 173, 20, 0.25);
  border-color: rgba(250, 173, 20, 0.5);
}

.violation-actions .action-btn.blackfly.active {
  background: rgba(250, 173, 20, 0.35);
  border-color: rgba(250, 173, 20, 0.6);
}

.no-abnormal {
  text-align: center;
  padding: 16px;
  color: rgba(255, 255, 255, 0.5);
  font-size: 12px;
}

/* 时间切换按钮组 - 任务类型统计用卡片样式 */
.period-switcher {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
}

.period-switcher .period-btn {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 12px 8px;
  background: rgba(114, 46, 209, 0.15);
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.3s;
  border: 1px solid rgba(114, 46, 209, 0.3);
}

.period-switcher .period-btn:hover {
  background: rgba(114, 46, 209, 0.25);
  border-color: rgba(114, 46, 209, 0.5);
  transform: translateY(-2px);
}

.period-switcher .period-btn.active {
  background: linear-gradient(135deg, rgba(114, 46, 209, 0.5) 0%, rgba(114, 46, 209, 0.3) 100%);
  border-color: rgba(180, 100, 255, 0.6);
  box-shadow: 0 4px 12px rgba(114, 46, 209, 0.4);
}

.period-switcher .period-btn .period-label {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.6);
  margin-bottom: 6px;
}

.period-switcher .period-btn.active .period-label {
  color: #d3adf7;
}

.period-switcher .period-btn .period-count {
  font-size: 22px;
  font-weight: 700;
  color: #fff;
}

.period-switcher .period-btn.active .period-count {
  color: #d3adf7;
}

/* 任务类型统计 - 新样式 */
/* 任务类型饼状图 */
.task-type-pie-container {
  background: rgba(0, 0, 0, 0.2);
  border-radius: 8px;
  padding: 12px;
}

.task-type-pie {
  width: 100%;
  height: 160px;
}

.task-type-legend {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 6px;
  margin-top: 10px;
}

.legend-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
}

.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.legend-name {
  color: rgba(255, 255, 255, 0.7);
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.legend-count {
  color: #fff;
  font-weight: 500;
}

.no-data {
  text-align: center;
  padding: 20px;
  color: rgba(255, 255, 255, 0.5);
  font-size: 13px;
}

.status-name {
  flex: 1;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.8);
}

/* 右侧面板 */
.right-panel {
  position: absolute;
  top: 80px;
  right: 20px;
  width: 320px;
  max-height: calc(100vh - 260px);
  z-index: 100;
}

/* 鹰眼地图 */
.overview-map-container {
  position: absolute;
  bottom: 20px;
  left: 20px;
  width: 280px;
  height: 280px;
  background: rgba(0, 0, 0, 0.75);
  border-radius: 8px;
  border: 1px solid rgba(136, 204, 255, 0.3);
  overflow: hidden;
  z-index: 100;
  display: flex;
  flex-direction: column;
}

.overview-title {
  padding: 8px 12px;
  font-size: 12px;
  color: #88ccff;
  border-bottom: 1px solid rgba(136, 204, 255, 0.2);
  background: rgba(68, 136, 204, 0.15);
}

.overview-map {
  width: 100%;
  flex: 1;
}

.overview-stats {
  display: flex;
  border-top: 1px solid rgba(136, 204, 255, 0.2);
}

.overview-stat-item {
  flex: 1;
  padding: 10px 8px;
  text-align: center;
  border-right: 1px solid rgba(136, 204, 255, 0.2);
}

.overview-stat-item:last-child {
  border-right: none;
}

.overview-stat-item .stat-num {
  display: block;
  font-size: 20px;
  font-weight: bold;
  color: #88ccff;
  line-height: 1.2;
}

.overview-stat-item .stat-num.warning {
  color: #ff7875;
}

.overview-stat-item .stat-text {
  display: block;
  font-size: 10px;
  color: rgba(255, 255, 255, 0.6);
  margin-top: 4px;
}

/* 鹰眼地图中心标记 */
.center-marker {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.center-marker .marker-dot {
  width: 12px;
  height: 12px;
  background: #ff7875;
  border-radius: 50%;
  border: 2px solid #fff;
  box-shadow: 0 0 6px rgba(255, 120, 117, 0.6);
}

.center-marker .marker-label {
  margin-top: 4px;
  padding: 2px 6px;
  background: rgba(0, 0, 0, 0.7);
  color: #fff;
  font-size: 10px;
  border-radius: 3px;
  white-space: nowrap;
}

/* 鹰眼地图飞行器标记 */
.overview-aircraft-marker {
  width: 8px;
  height: 8px;
  background: #1890ff;
  border-radius: 50%;
  border: 1px solid #fff;
  box-shadow: 0 0 4px rgba(24, 144, 255, 0.8);
}

/* 预警列表 */
.warning-title {
  color: #ff7875 !important;
}

.warning-badge {
  margin-left: auto;
  background: #ff4d4f;
  color: #fff;
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
}

/* Tab切换 */
.panel-tabs {
  display: flex;
  border-bottom: 1px solid rgba(68, 136, 204, 0.3);
  margin-bottom: 12px;
}

.tab-item {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 10px;
  cursor: pointer;
  color: rgba(255, 255, 255, 0.6);
  font-size: 13px;
  transition: all 0.2s;
  border-bottom: 2px solid transparent;
}

.tab-item:hover {
  color: rgba(255, 255, 255, 0.9);
}

.tab-item.active {
  color: #88ccff;
  border-bottom-color: #88ccff;
}

.tab-badge {
  background: rgba(68, 136, 204, 0.5);
  color: #fff;
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 10px;
}

.tab-badge.warning {
  background: rgba(255, 77, 79, 0.5);
}

/* 待办事项列表 */
.todo-list {
  flex: 1;
  overflow-y: auto;
}

.todo-list::-webkit-scrollbar {
  width: 4px;
}

.todo-list::-webkit-scrollbar-thumb {
  background: rgba(68, 136, 204, 0.3);
  border-radius: 2px;
}

.todo-section {
  margin-bottom: 16px;
}

.todo-section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px solid rgba(68, 136, 204, 0.2);
}

.todo-section-title {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.7);
}

.todo-section-count {
  background: rgba(68, 136, 204, 0.3);
  color: #88ccff;
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
}

.todo-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  background: rgba(0, 0, 0, 0.2);
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
  margin-top: 8px;
}

.todo-item:hover {
  background: rgba(68, 136, 204, 0.2);
}

.todo-icon {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  font-size: 14px;
}

.todo-icon.task {
  background: rgba(24, 144, 255, 0.2);
  color: #1890ff;
}

.todo-icon.aircraft {
  background: rgba(250, 173, 20, 0.2);
  color: #faad14;
}

.todo-icon.landing {
  background: rgba(82, 196, 26, 0.2);
  color: #52c41a;
}

.todo-icon.airspace {
  background: rgba(114, 46, 209, 0.2);
  color: #722ed1;
}

.todo-content {
  flex: 1;
  min-width: 0;
}

.todo-title {
  font-size: 13px;
  color: #fff;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.todo-info {
  display: flex;
  gap: 12px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.5);
  margin-top: 4px;
}

.todo-arrow {
  color: rgba(255, 255, 255, 0.3);
}

.no-todo {
  text-align: center;
  padding: 20px;
  color: rgba(255, 255, 255, 0.5);
  font-size: 12px;
}

/* 预警分类按钮组 */
.warning-filter-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
  padding: 0 4px;
}

.warning-filter-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 3px 6px;
  background: rgba(68, 136, 204, 0.2);
  border: 1px solid rgba(68, 136, 204, 0.5);
  border-radius: 4px;
  color: #88ccff;
  font-size: 11px;
  cursor: pointer;
  transition: all 0.2s;
}

.warning-filter-btn:hover {
  background: rgba(68, 136, 204, 0.3);
  border-color: #88ccff;
}

.warning-filter-btn.active {
  background: rgba(68, 136, 204, 0.5);
  border-color: #88ccff;
  box-shadow: 0 0 0 1px rgba(136, 204, 255, 0.3);
}

.btn-label {
  font-weight: 500;
}

.btn-count {
  background: rgba(255, 255, 255, 0.15);
  padding: 1px 4px;
  border-radius: 8px;
  font-size: 10px;
}

.warning-option {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.option-label {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.85);
}

.option-count {
  font-size: 11px;
  color: #88ccff;
  background: rgba(68, 136, 204, 0.3);
  padding: 2px 8px;
  border-radius: 10px;
  min-width: 20px;
  text-align: center;
}

.warning-list {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
  overflow: hidden;
}

/* 风险预警内容区 - 固定高度滚动 */
.warning-content-wrapper {
  flex: 0 0 auto;
  max-height: 120px;
  overflow-y: auto;
  min-height: 0;
}

.warning-content-wrapper::-webkit-scrollbar {
  width: 4px;
}

.warning-content-wrapper::-webkit-scrollbar-thumb {
  background: rgba(68, 136, 204, 0.3);
  border-radius: 2px;
}

.warning-list::-webkit-scrollbar {
  width: 4px;
}

.warning-list::-webkit-scrollbar-thumb {
  background: rgba(68, 136, 204, 0.3);
  border-radius: 2px;
}

.warning-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px;
  background: rgba(0, 0, 0, 0.3);
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
  border-left: 3px solid;
}

.warning-item:hover {
  background: rgba(0, 0, 0, 0.5);
}

.warning-item.critical {
  border-color: #ff4d4f;
  animation: warningFlash 2s infinite;
}

.warning-item.high {
  border-color: #fa8c16;
}

.warning-item.medium {
  border-color: #faad14;
}

.warning-item.low {
  border-color: #52c41a;
}

@keyframes warningFlash {
  0%, 100% { background: rgba(255, 77, 79, 0.1); }
  50% { background: rgba(255, 77, 79, 0.2); }
}

.warning-icon {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: rgba(255, 77, 79, 0.2);
  color: #ff7875;
  flex-shrink: 0;
}

.warning-content {
  flex: 1;
  min-width: 0;
}

.warning-item-title {
  font-size: 13px;
  font-weight: 600;
  color: #fff;
  margin-bottom: 4px;
}

.warning-detail {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.7);
  margin-bottom: 4px;
}

.warning-time {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.5);
}

.warning-level-tag {
  font-size: 11px;
  padding: 2px 6px;
  border-radius: 4px;
  flex-shrink: 0;
}

.warning-level-tag.critical {
  background: rgba(255, 77, 79, 0.3);
  color: #ff7875;
}

.warning-level-tag.high {
  background: rgba(250, 140, 22, 0.3);
  color: #fa8c16;
}

.warning-level-tag.medium {
  background: rgba(250, 173, 20, 0.3);
  color: #faad14;
}

.warning-level-tag.low {
  background: rgba(82, 196, 26, 0.3);
  color: #52c41a;
}

.no-warning {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px;
  color: rgba(255, 255, 255, 0.5);
  gap: 12px;
}

.no-warning .el-icon {
  font-size: 48px;
  color: #52c41a;
}

/* 飞行器详情 */
.aircraft-detail {
  padding-top: 8px;
}

/* 空域详情 */
.airspace-detail {
  padding-top: 8px;
}

.airspace-name {
  font-size: 16px;
  font-weight: 600;
  color: #fff;
}

.airspace-type {
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 12px;
}

.airspace-type.type-prohibited {
  background: rgba(255, 77, 79, 0.2);
  color: #ff4d4f;
}

.airspace-type.type-restricted {
  background: rgba(250, 173, 20, 0.2);
  color: #faad14;
}

.airspace-type.type-open {
  background: rgba(82, 196, 26, 0.2);
  color: #52c41a;
}

.airspace-type.type-controlled {
  background: rgba(24, 144, 255, 0.2);
  color: #1890ff;
}

.airspace-type.type-unknown {
  background: rgba(128, 128, 128, 0.2);
  color: #888;
}

.detail-value.status-active {
  color: #52c41a;
}

.detail-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.aircraft-name {
  font-size: 16px;
  font-weight: 600;
  color: #fff;
}

.aircraft-status {
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 12px;
}

.aircraft-status.status-flying {
  background: rgba(82, 196, 26, 0.2);
  color: #52c41a;
}

.aircraft-status.status-standby {
  background: rgba(24, 144, 255, 0.2);
  color: #1890ff;
}

.aircraft-status.status-abnormal {
  background: rgba(255, 77, 79, 0.2);
  color: #ff4d4f;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin-bottom: 16px;
}

.detail-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.detail-label {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
}

.detail-value {
  font-size: 14px;
  color: #fff;
  font-weight: 500;
}

.detail-value.coords {
  font-size: 12px;
  font-family: monospace;
}

.detail-value.battery-critical {
  color: #ff4d4f;
  animation: pulse 1s infinite;
}

.detail-value.battery-low {
  color: #faad14;
}

/* 异常警告面板 */
.abnormal-warning {
  background: rgba(255, 77, 79, 0.1);
  border: 1px solid rgba(255, 77, 79, 0.4);
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 12px;
}

.abnormal-warning .warning-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid rgba(255, 77, 79, 0.3);
}

.abnormal-warning .warning-icon {
  color: #ff4d4f;
  font-size: 20px;
  animation: pulse 1.5s infinite;
}

.abnormal-warning .warning-title {
  color: #ff4d4f;
  font-size: 14px;
  font-weight: 600;
}

.abnormal-warning .warning-details {
  font-size: 12px;
}

.abnormal-warning .warning-details > div {
  margin-bottom: 6px;
  display: flex;
  flex-wrap: wrap;
}

.abnormal-warning .warning-details .label {
  color: rgba(255, 255, 255, 0.6);
  min-width: 70px;
}

.abnormal-warning .warning-details .value {
  color: #fff;
  flex: 1;
}

.abnormal-warning .severity-minor {
  color: #52c41a;
}

.abnormal-warning .severity-moderate {
  color: #faad14;
}

.abnormal-warning .severity-major {
  color: #ff7875;
}

.abnormal-warning .severity-critical {
  color: #ff4d4f;
  font-weight: 600;
  animation: pulse 1s infinite;
}

/* 异常飞行器标记样式 */
.abnormal-aircraft-marker {
  display: flex;
  flex-direction: column;
  align-items: center;
  animation: bounce 1s ease infinite;
}

.abnormal-aircraft-marker .marker-icon {
  filter: drop-shadow(0 0 8px rgba(255, 68, 68, 0.8));
}

.abnormal-aircraft-marker .marker-label {
  background: rgba(255, 68, 68, 0.9);
  color: #fff;
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 4px;
  margin-top: 4px;
  white-space: nowrap;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
}

.abnormal-aircraft-marker .marker-alt {
  background: rgba(0, 0, 0, 0.8);
  color: #fff;
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 3px;
  margin-top: 2px;
  white-space: nowrap;
}

@keyframes bounce {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}

/* 轨迹起点终点标记样式 */
.trajectory-marker {
  display: flex;
  flex-direction: column;
  align-items: center;
  font-size: 12px;
  color: #fff;
}

.trajectory-marker .marker-dot {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  border: 3px solid #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.4);
}

.trajectory-marker .marker-dot.start {
  background: #52c41a;
}

.trajectory-marker .marker-dot.end {
  background: #ff4d4f;
}

.trajectory-marker span {
  margin-top: 4px;
  padding: 2px 6px;
  background: rgba(0, 0, 0, 0.7);
  border-radius: 3px;
}

.detail-actions {
  display: flex;
  flex-wrap: nowrap;
  gap: 8px;
}

.action-btn {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 10px 8px;
  border: 1px solid rgba(68, 136, 204, 0.5);
  background: rgba(68, 136, 204, 0.2);
  color: #88ccff;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 13px;
}

.action-btn:hover {
  background: rgba(68, 136, 204, 0.4);
}

.action-btn.track.active {
  background: rgba(82, 196, 26, 0.3);
  border-color: rgba(82, 196, 26, 0.5);
  color: #52c41a;
}

.action-btn.notify {
  background: rgba(250, 173, 20, 0.2);
  border-color: rgba(250, 173, 20, 0.5);
  color: #faad14;
}

.action-btn.notify:hover {
  background: rgba(250, 173, 20, 0.4);
}

.action-btn.notify:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  background: rgba(150, 150, 150, 0.2);
  border-color: rgba(150, 150, 150, 0.3);
  color: #999;
}

.notify-form {
  padding: 10px 0;
}

.notify-target {
  margin-bottom: 12px;
  font-size: 14px;
}

.notify-target .label {
  color: #666;
}

.notify-target .value {
  color: #333;
  font-weight: 500;
}

/* 注册信息样式 */
.notify-register-info {
  margin: 12px 0;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 6px;
  border-left: 3px solid #67c23a;
}

.notify-register-info .register-title {
  font-weight: 500;
  color: #67c23a;
  margin-bottom: 8px;
  font-size: 13px;
}

.notify-register-info .register-item {
  display: flex;
  font-size: 13px;
  margin-bottom: 4px;
}

.notify-register-info .register-item .label {
  color: #666;
  width: 70px;
}

.notify-register-info .register-item .value {
  color: #333;
}

/* 未注册警告样式 */
.unregistered-warning {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 12px 0;
  padding: 12px;
  background: #fef0f0;
  border-radius: 6px;
  border-left: 3px solid #f56c6c;
  color: #f56c6c;
  font-size: 13px;
}

/* 通知弹窗层级 */
.notify-dialog-wrapper {
  z-index: 3000 !important;
}

/* 图层面板 */
.layer-panel {
  position: absolute;
  top: 80px;
  right: 360px;
  background: rgba(10, 20, 40, 0.95);
  border: 1px solid rgba(68, 136, 204, 0.3);
  border-radius: 8px;
  padding: 16px;
  min-width: 200px;
  z-index: 100;
  backdrop-filter: blur(10px);
}

.layer-title {
  font-size: 14px;
  font-weight: 600;
  color: #88ccff;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid rgba(68, 136, 204, 0.2);
}

.layer-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 0;
}

.layer-item :deep(.el-checkbox__label) {
  display: flex;
  align-items: center;
  gap: 8px;
  color: rgba(255, 255, 255, 0.8);
}

.layer-color {
  width: 12px;
  height: 12px;
  border-radius: 3px;
}

.layer-count {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
}

/* 右下角信息面板 */
.bottom-info-panel {
  position: absolute;
  bottom: 20px;
  right: 20px;
  width: 320px;
  min-height: 170px;
  background: rgba(10, 20, 40, 0.9);
  border: 1px solid rgba(68, 136, 204, 0.4);
  border-radius: 8px;
  padding: 12px 16px;
  backdrop-filter: blur(10px);
  z-index: 220;
  display: flex;
  gap: 20px;
  align-items: flex-start;
  box-sizing: border-box;
}

.info-section {
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex: 1;
}

.info-title {
  font-size: 12px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.7);
  margin-bottom: 4px;
}

.info-items {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.legend-three-columns {
  display: flex;
  width: 100%;
}

.legend-section {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1 1 0;
  min-width: 0;
  padding: 0 8px;
  position: relative;
  border-right: 1px solid rgba(255, 255, 255, 0.2);
}

.legend-section:last-child {
  border-right: none;
}

.legend-title {
  font-size: 12px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.85);
  margin-bottom: 2px;
  padding-bottom: 2px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.15);
}

.info-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.8);
}

.info-color {
  width: 14px;
  height: 14px;
  border-radius: 3px;
  flex-shrink: 0;
}

.info-divider {
  width: 1px;
  background: rgba(68, 136, 204, 0.4);
  align-self: stretch;
  margin: 0 4px;
}
/* 飞行器状态监控 */
.hud-status-top {
  display: flex; gap: 10px; align-items: stretch;
  margin-bottom: 10px;
}
.hud-status-pie {
  width: 120px; min-width: 120px; height: 120px;
  position: relative; flex-shrink: 0;
}
.hud-pie-center {
  position: absolute; top: 50%; left: 50%;
  transform: translate(-50%, -50%);
  text-align: center; pointer-events: none;
}
.pie-center-num {
  display: block; font-size: 22px; font-weight: bold;
  color: var(--hud-cyan); font-family: 'Rajdhani', monospace;
  text-shadow: 0 0 8px rgba(0,207,255,0.4);
}
.pie-center-label {
  display: block; font-size: 10px; color: rgba(200,230,255,0.5);
}
.hud-status-types {
  flex: 1; display: flex; flex-direction: column; gap: 4px;
  justify-content: center; overflow: hidden;
}
.hud-type-item {
  display: flex; align-items: center; gap: 6px;
  font-size: 12px; color: var(--hud-text);
  white-space: nowrap;
}
.hud-type-dot {
  width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0;
}
.hud-type-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; }
.hud-type-count { font-weight: bold; color: #fff; font-family: 'Rajdhani', monospace; }
.hud-type-pct { color: rgba(200,230,255,0.5); font-size: 11px; }

.hud-status-bottom {
  background: rgba(0,10,25,0.5);
  border: 1px solid rgba(0,207,255,0.08);
  border-radius: 3px; padding: 6px;
  overflow-y: auto;
  max-height: 160px;
}
.hud-status-bottom::-webkit-scrollbar { width: 2px; }
.hud-status-bottom::-webkit-scrollbar-thumb { background: rgba(0,207,255,0.25); border-radius: 1px; }

.hud-device-list {
  display: flex; flex-direction: column; gap: 2px;
}

.hud-device-row {
  display: flex; align-items: center; gap: 8px;
  padding: 4px 6px; border-radius: 3px;
  cursor: pointer; transition: background 0.2s;
}
.hud-device-row:hover { background: rgba(0,207,255,0.08); }
.hud-device-row:active { background: rgba(0,207,255,0.18); }

.hud-device-row-dot {
  width: 6px; height: 6px; border-radius: 50%;
  background: var(--hud-cyan); flex-shrink: 0;
  box-shadow: 0 0 4px var(--hud-cyan);
}
.hud-device-row-dot.abnormal { background: #FF4D4F; box-shadow: 0 0 4px #FF4D4F; }

.hud-device-row-info {
  flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 1px;
}
.hud-device-row-name { font-size: 11px; color: #E6F7FF; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.hud-device-row-no { font-size: 9px; color: rgba(230,247,255,0.4); }

.hud-device-row-alt {
  font-size: 11px; color: var(--hud-cyan); font-family: 'Rajdhani', sans-serif;
  font-weight: bold;
}
.hud-device-row-status { font-size: 10px; }
.hud-device-row-status.cyan { color: var(--hud-cyan); }
.hud-device-row-status.red { color: #FF4D4F; }
.hud-device-img {
  width: 52px; height: 42px;
  display: flex; align-items: center; justify-content: center;
  border-radius: 2px; overflow: hidden;
  background: rgba(0,10,25,0.4);
}
.hud-device-img img {
  width: 100%; height: 100%; object-fit: cover;
}
.hud-device-id {
  font-size: 10px; color: var(--hud-cyan);
  font-family: 'Rajdhani', monospace;
  text-align: center; word-break: break-all;
}
.hud-device-info {
  flex: 1; display: flex; flex-direction: column; gap: 3px;
  justify-content: center;
}
.hud-device-info .hud-info-row {
  display: flex; justify-content: space-between;
  font-size: 11px; line-height: 1.4;
}
.hud-device-info .hud-info-row .label {
  color: var(--hud-text-dim);
}
.hud-device-info .hud-info-row .value {
  color: var(--hud-text); font-weight: 500;
}
.hud-device-info .hud-info-row .value.cyan { color: var(--hud-cyan); }
.hud-device-info .hud-info-row .value.red { color: #ff4d4f; }

/* 图例与说明 */
.legend-help-wrap { margin-top: 6px; }
.hud-legend-grid {
  display: grid; grid-template-columns: 1fr 1fr;
  gap: 4px 10px; padding: 4px 0;
}
.hud-legend-item {
  display: flex; align-items: center; gap: 6px;
  font-size: 11px; color: var(--hud-text);
}
.hud-legend-item .hud-legend-color {
  width: 10px; height: 10px; border-radius: 2px; flex-shrink: 0;
}
.hud-help-tips {
  margin-top: 6px; padding-top: 6px;
  border-top: 1px solid rgba(0,207,255,0.08);
  display: grid; grid-template-columns: 1fr 1fr;
  gap: 3px 10px;
}
.hud-help-tip {
  font-size: 10px; color: rgba(200,230,255,0.4);
}

/* 自定义运行态势总览赛博朋克风样式 */
.hud-cyber-overview {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 6px 6px;
  padding: 2px;
}
.cyber-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 5px 8px;
  background: var(--bg);
  border: 1px solid var(--border);
  border-radius: 4px;
  overflow: hidden;
  transition: all 0.3s ease;
  cursor: default;
  box-sizing: border-box;
}
.cyber-item:hover {
  transform: translateY(-2px);
  background: var(--border);
  box-shadow: 0 4px 12px var(--border);
}
.cyber-bar {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: var(--c);
  box-shadow: 0 0 10px var(--c);
}
.cyber-icon {
  font-size: 18px;
  color: var(--c);
  filter: drop-shadow(0 0 4px var(--c));
}
.cyber-info {
  display: flex;
  flex-direction: column;
}
.cyber-label {
  font-size: 10px;
  color: rgba(230, 247, 255, 0.7);
  margin-bottom: 2px;
  white-space: nowrap;
}
.cyber-val {
  font-size: 16px;
  color: #fff;
  font-family: 'Rajdhani', sans-serif;
  line-height: 1.1;
  text-shadow: 0 0 8px var(--c);
}
.cyber-unit {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.5);
  margin-left: 2px;
}
.cyber-alert {
  animation: cyber-pulse 2s infinite;
}
@keyframes cyber-pulse {
  0% { box-shadow: 0 0 0 0 rgba(255, 0, 85, 0.4) inset; }
  50% { box-shadow: 0 0 20px 0 rgba(255, 0, 85, 0.4) inset; }
  100% { box-shadow: 0 0 0 0 rgba(255, 0, 85, 0.4) inset; }
}
</style>

<style>
/* HUD Dialog Theme - Global Styles */
.notify-dialog-wrapper.hud-theme .el-dialog {
  background: rgba(10, 20, 30, 0.95) !important;
  border: 1px solid rgba(0, 255, 255, 0.3) !important;
  box-shadow: 0 0 20px rgba(0, 255, 255, 0.2), inset 0 0 50px rgba(0, 255, 255, 0.1) !important;
  border-radius: 4px !important;
  --el-dialog-bg-color: rgba(10, 20, 30, 0.95);
  --el-text-color-primary: #cceeff;
}

.notify-dialog-wrapper.hud-theme .el-dialog__header {
  background: linear-gradient(90deg, rgba(0, 255, 255, 0.1), transparent);
  border-bottom: 1px solid rgba(0, 255, 255, 0.3);
  padding: 15px 20px;
  margin-right: 0;
}

.notify-dialog-wrapper.hud-theme .el-dialog__title {
  color: #0ff !important;
  text-transform: uppercase;
  letter-spacing: 2px;
  text-shadow: 0 0 10px rgba(0, 255, 255, 0.5);
  font-weight: bold;
}

.notify-dialog-wrapper.hud-theme .el-dialog__headerbtn .el-dialog__close {
  color: #0ff !important;
}

.notify-dialog-wrapper.hud-theme .el-dialog__body {
  padding: 20px !important;
  color: #cceeff;
  position: relative;
}

.notify-dialog-wrapper.hud-theme .el-dialog__footer {
  border-top: 1px solid rgba(0, 255, 255, 0.2);
  padding: 15px 20px;
  background: rgba(0, 20, 30, 0.5);
}

/* HUD Form Elements */
.hud-form :deep(.el-form-item__label) {
  color: #0ff !important;
  text-shadow: 0 0 5px rgba(0, 255, 255, 0.3);
}

.hud-input .el-input__wrapper,
.hud-textarea .el-textarea__inner {
  background-color: rgba(5, 15, 25, 0.8) !important;
  box-shadow: 0 0 0 1px rgba(0, 255, 255, 0.3) inset !important;
  border: none !important;
  color: #fff !important;
}

.hud-input .el-input__inner {
  color: #fff !important;
}

/* HUD Select 样式 */
.hud-form :deep(.el-select .el-input__wrapper),
.hud-el-form :deep(.el-select .el-input__wrapper) {
  background-color: rgba(5, 15, 25, 0.8) !important;
  box-shadow: 0 0 0 1px rgba(0, 255, 255, 0.3) inset !important;
  border: none !important;
}

.hud-form :deep(.el-select .el-input__inner),
.hud-el-form :deep(.el-select .el-input__inner) {
  color: #fff !important;
}

.hud-form :deep(.el-select .el-select__caret),
.hud-el-form :deep(.el-select .el-select__caret) {
  color: rgba(0, 255, 255, 0.6) !important;
}

.hud-select-popper.el-popper {
  background: rgba(10, 20, 30, 0.95) !important;
  border: 1px solid rgba(0, 255, 255, 0.3) !important;
}

.hud-select-popper .el-select-dropdown {
  background: rgba(10, 20, 30, 0.95) !important;
  border: none !important;
}

.hud-select-popper .el-select-dropdown__item {
  color: #cceeff !important;
  background: transparent !important;
}

.hud-select-popper .el-select-dropdown__item.is-hovering,
.hud-select-popper .el-select-dropdown__item.hover,
.hud-select-popper .el-select-dropdown__item:hover {
  background-color: rgba(0, 255, 255, 0.2) !important;
  color: #fff !important;
}

.hud-select-popper .el-select-dropdown__item.is-selected {
  background-color: rgba(0, 207, 255, 0.15) !important;
  color: #00CFFF !important;
  font-weight: 600;
}

/* HUD Corners */
.hud-corner {
  position: absolute;
  width: 16px;
  height: 16px;
  border: 2px solid rgba(0, 255, 255, 0.7);
  pointer-events: none;
  z-index: 10;
  box-shadow: 0 0 4px rgba(0, 255, 255, 0.3);
}

.hud-corner.top-left { top: -2px; left: -2px; border-right: none; border-bottom: none; }
.hud-corner.top-right { top: -2px; right: -2px; border-left: none; border-bottom: none; }
.hud-corner.bottom-left { bottom: -2px; left: -2px; border-right: none; border-top: none; }
.hud-corner.bottom-right { bottom: -2px; right: -2px; border-left: none; border-top: none; }

/* HUD Info Grid */
.hud-info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 15px;
  margin-bottom: 20px;
}

.hud-info-item {
  background: rgba(0, 255, 255, 0.04);
  border: 1px solid rgba(0, 255, 255, 0.15);
  padding: 10px;
  display: flex;
  flex-direction: column;
  transition: all 0.2s;
}

.hud-info-item:hover {
  background: rgba(0, 255, 255, 0.08);
  border-color: rgba(0, 255, 255, 0.3);
}

.hud-info-item .label {
  font-size: 12px;
  color: #fff;
  margin-bottom: 4px;
  letter-spacing: 0.5px;
}

.hud-info-item .value {
  font-size: 16px;
  color: #fff;
  font-weight: bold;
  text-shadow: 0 0 8px rgba(0, 255, 255, 0.4), 0 0 20px rgba(0, 255, 255, 0.1);
}

/* ==================== HUD Scan Line Effect ==================== */
.hud-scan-line {
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 2px;
  background: linear-gradient(90deg, transparent, var(--hud-cyan), transparent);
  opacity: 0;
  animation: hudScanLine 4s ease-in-out infinite;
  pointer-events: none;
  z-index: 3;
}

@keyframes hudScanLine {
  0% { top: 0; opacity: 0; }
  5% { opacity: 0.6; }
  50% { opacity: 0.3; }
  95% { opacity: 0.6; }
  100% { top: 100%; opacity: 0; }
}

/* ==================== HUD Global Atmosphere ==================== */
/* 暗角效果 - 电影级 vignette */
.monitor-container::before {
  content: '';
  position: absolute; inset: 0;
  background: radial-gradient(ellipse at 50% 50%, transparent 55%, rgba(0, 4, 16, 0.6) 100%);
  pointer-events: none;
  z-index: 50;
}

/* 全局网格线暗纹 - 科技感 */
.monitor-container::after {
  content: '';
  position: absolute; inset: 0;
  background-image:
    linear-gradient(rgba(0, 229, 255, 0.015) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0, 229, 255, 0.015) 1px, transparent 1px);
  background-size: 60px 60px;
  pointer-events: none;
  z-index: 51;
  opacity: 0.5;
}

/* HUD Footer Buttons */
.hud-footer {
  display: flex; gap: 10px; justify-content: flex-end;
}

.hud-btn {
  padding: 8px 20px; border-radius: 2px;
  font-size: 13px; font-family: inherit;
  cursor: pointer; transition: all 0.25s;
  letter-spacing: 1px;
}

.hud-btn.cancel {
  background: transparent;
  border: 1px solid rgba(0, 200, 255, 0.3);
  color: var(--hud-text-dim);
}

.hud-btn.cancel:hover {
  border-color: var(--hud-cyan);
  color: var(--hud-cyan);
  background: rgba(0, 229, 255, 0.06);
}

.hud-btn.confirm {
  background: rgba(0, 229, 255, 0.15);
  border: 1px solid var(--hud-cyan);
  color: var(--hud-cyan);
  display: flex; align-items: center; gap: 6px;
  text-shadow: 0 0 6px rgba(0, 229, 255, 0.3);
}

.hud-btn.confirm:hover {
  background: rgba(0, 229, 255, 0.25);
  box-shadow: 0 0 16px rgba(0, 229, 255, 0.25);
}

/* HUD Form Styles */
.hud-form { position: relative; }

.hud-panel {
  background: rgba(0, 255, 255, 0.03);
  border: 1px solid rgba(0, 255, 255, 0.1);
  border-radius: 2px;
  padding: 12px;
  margin-bottom: 12px;
}

.hud-el-form :deep(.el-form-item__label) {
  color: var(--hud-text-dim) !important;
  font-size: 12px;
}

.hud-el-form :deep(.el-input__wrapper),
.hud-el-form :deep(.el-textarea__inner),
.hud-el-form :deep(.el-select .el-input__wrapper) {
  background: rgba(0, 10, 25, 0.6) !important;
  box-shadow: 0 0 0 1px var(--hud-border) !important;
  border-radius: 2px;
  border: none !important;
}

.hud-el-form :deep(.el-input__inner),
.hud-el-form :deep(.el-textarea__inner) {
  color: #fff !important;
  font-size: 13px;
}

.hud-el-form :deep(.el-select .el-input__inner) {
  color: #fff !important;
}

.hud-el-form :deep(.el-select .el-select__caret) {
  color: rgba(0, 255, 255, 0.6) !important;
}

.hud-el-form :deep(.el-input__inner::placeholder),
.hud-el-form :deep(.el-textarea__inner::placeholder) {
  color: var(--hud-text-dim);
}

.register-title {
  font-size: 12px;
  color: var(--hud-cyan);
  margin-bottom: 8px;
  display: flex; align-items: center; gap: 6px;
}

.hud-info-row {
  display: flex; gap: 12px;
}

.register-item {
  flex: 1; font-size: 12px;
}

.register-item .label {
  color: #fff !important;
}

.register-item .value {
  color: #fff !important;
}

/* Notify Dialog Theme */
.hud-dialog :deep(.el-dialog) {
  background: var(--hud-bg-solid) !important;
  border: 1px solid var(--hud-border) !important;
  border-radius: 4px !important;
  box-shadow: 0 0 30px var(--hud-border-glow) !important;
}

.hud-dialog :deep(.el-dialog__header) {
  border-bottom: 1px solid rgba(0, 200, 255, 0.15);
  padding: 14px 20px;
}

.hud-dialog :deep(.el-dialog__title) {
  color: var(--hud-cyan) !important;
  font-size: 15px;
  letter-spacing: 2px;
  text-shadow: 0 0 8px rgba(0, 229, 255, 0.3);
}

.hud-dialog :deep(.el-dialog__body) {
  padding: 16px 20px;
  color: var(--hud-text);
}

.hud-dialog :deep(.el-dialog__footer) {
  border-top: 1px solid rgba(0, 200, 255, 0.1);
  padding: 12px 20px;
}
/* 飞行器状态监控 */
.hud-status-top {
  display: flex; gap: 10px; align-items: stretch;
  margin-bottom: 10px;
}
.hud-status-pie {
  width: 120px; min-width: 120px; height: 120px;
  position: relative; flex-shrink: 0;
}
.hud-pie-center {
  position: absolute; top: 50%; left: 50%;
  transform: translate(-50%, -50%);
  text-align: center; pointer-events: none;
}
.pie-center-num {
  display: block; font-size: 22px; font-weight: bold;
  color: var(--hud-cyan); font-family: 'Rajdhani', monospace;
  text-shadow: 0 0 8px rgba(0,207,255,0.4);
}
.pie-center-label {
  display: block; font-size: 10px; color: rgba(200,230,255,0.5);
}
.hud-status-types {
  flex: 1; display: flex; flex-direction: column; gap: 4px;
  justify-content: center; overflow: hidden;
}
.hud-type-item {
  display: flex; align-items: center; gap: 6px;
  font-size: 12px; color: var(--hud-text);
  white-space: nowrap;
}
.hud-type-dot {
  width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0;
}
.hud-type-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; }
.hud-type-count { font-weight: bold; color: #fff; font-family: 'Rajdhani', monospace; }
.hud-type-pct { color: rgba(200,230,255,0.5); font-size: 11px; }

.hud-status-bottom {
  background: rgba(0,10,25,0.5);
  border: 1px solid rgba(0,207,255,0.08);
  border-radius: 3px; padding: 6px;
  overflow-y: auto;
  max-height: 160px;
}
.hud-status-bottom::-webkit-scrollbar { width: 2px; }
.hud-status-bottom::-webkit-scrollbar-thumb { background: rgba(0,207,255,0.25); border-radius: 1px; }

.hud-device-list {
  display: flex; flex-direction: column; gap: 2px;
}

.hud-device-row {
  display: flex; align-items: center; gap: 8px;
  padding: 4px 6px; border-radius: 3px;
  cursor: pointer; transition: background 0.2s;
}
.hud-device-row:hover { background: rgba(0,207,255,0.08); }
.hud-device-row:active { background: rgba(0,207,255,0.18); }

.hud-device-row-dot {
  width: 6px; height: 6px; border-radius: 50%;
  background: var(--hud-cyan); flex-shrink: 0;
  box-shadow: 0 0 4px var(--hud-cyan);
}
.hud-device-row-dot.abnormal { background: #FF4D4F; box-shadow: 0 0 4px #FF4D4F; }

.hud-device-row-info {
  flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 1px;
}
.hud-device-row-name { font-size: 11px; color: #E6F7FF; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.hud-device-row-no { font-size: 9px; color: rgba(230,247,255,0.4); }

.hud-device-row-alt {
  font-size: 11px; color: var(--hud-cyan); font-family: 'Rajdhani', sans-serif;
  font-weight: bold;
}
.hud-device-row-status { font-size: 10px; }
.hud-device-row-status.cyan { color: var(--hud-cyan); }
.hud-device-row-status.red { color: #FF4D4F; }
.hud-device-img {
  width: 52px; height: 42px;
  display: flex; align-items: center; justify-content: center;
  border-radius: 2px; overflow: hidden;
  background: rgba(0,10,25,0.4);
}
.hud-device-img img {
  width: 100%; height: 100%; object-fit: cover;
}
.hud-device-id {
  font-size: 10px; color: var(--hud-cyan);
  font-family: 'Rajdhani', monospace;
  text-align: center; word-break: break-all;
}
.hud-device-info {
  flex: 1; display: flex; flex-direction: column; gap: 3px;
  justify-content: center;
}
.hud-device-info .hud-info-row {
  display: flex; justify-content: space-between;
  font-size: 11px; line-height: 1.4;
}
.hud-device-info .hud-info-row .label {
  color: var(--hud-text-dim);
}
.hud-device-info .hud-info-row .value {
  color: var(--hud-text); font-weight: 500;
}
.hud-device-info .hud-info-row .value.cyan { color: var(--hud-cyan); }
.hud-device-info .hud-info-row .value.red { color: #ff4d4f; }

/* 图例与说明 */
.legend-help-wrap { margin-top: 6px; }
.hud-legend-grid {
  display: grid; grid-template-columns: 1fr 1fr;
  gap: 4px 10px; padding: 4px 0;
}
.hud-legend-item {
  display: flex; align-items: center; gap: 6px;
  font-size: 11px; color: var(--hud-text);
}
.hud-legend-item .hud-legend-color {
  width: 10px; height: 10px; border-radius: 2px; flex-shrink: 0;
}
.hud-help-tips {
  margin-top: 6px; padding-top: 6px;
  border-top: 1px solid rgba(0,207,255,0.08);
  display: grid; grid-template-columns: 1fr 1fr;
  gap: 3px 10px;
}
.hud-help-tip {
  font-size: 10px; color: rgba(200,230,255,0.4);
}

/* 自定义运行态势总览赛博朋克风样式 */
.hud-cyber-overview {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 6px 6px;
  padding: 2px;
}
.cyber-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 5px 8px;
  background: var(--bg);
  border: 1px solid var(--border);
  border-radius: 4px;
  overflow: hidden;
  transition: all 0.3s ease;
  cursor: default;
  box-sizing: border-box;
}
.cyber-item:hover {
  transform: translateY(-2px);
  background: var(--border);
  box-shadow: 0 4px 12px var(--border);
}
.cyber-bar {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: var(--c);
  box-shadow: 0 0 10px var(--c);
}
.cyber-icon {
  font-size: 18px;
  color: var(--c);
  filter: drop-shadow(0 0 4px var(--c));
}
.cyber-info {
  display: flex;
  flex-direction: column;
}
.cyber-label {
  font-size: 10px;
  color: rgba(230, 247, 255, 0.7);
  margin-bottom: 2px;
  white-space: nowrap;
}
.cyber-val {
  font-size: 16px;
  color: #fff;
  font-family: 'Rajdhani', sans-serif;
  line-height: 1.1;
  text-shadow: 0 0 8px var(--c);
}
.cyber-unit {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.5);
  margin-left: 2px;
}
.cyber-alert {
  animation: cyber-pulse 2s infinite;
}
@keyframes cyber-pulse {
  0% { box-shadow: 0 0 0 0 rgba(255, 0, 85, 0.4) inset; }
  50% { box-shadow: 0 0 20px 0 rgba(255, 0, 85, 0.4) inset; }
  100% { box-shadow: 0 0 0 0 rgba(255, 0, 85, 0.4) inset; }
}
</style>

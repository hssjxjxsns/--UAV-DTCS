<template>
  <div class="admin-approvals-container">
    <!-- Header Section -->
    <div class="header-section">
      <div class="header-content">
        <h1 class="page-title">审批中心</h1>
        <p class="page-subtitle">高效管理和审核飞行计划与飞行器注册申请</p>
      </div>
      <div class="header-actions">
        <el-button type="" class="action-btn" @click="goAutoJudgeSettings">
          <el-icon><Setting /></el-icon>
          <span>辅助判定策略</span>
        </el-button>
      </div>
    </div>

    <!-- Stats Overview (Mock Data for Visuals - in real app connect to backend) -->
    <div class="stats-grid">
      <div class="stat-card pending">
        <div class="stat-icon-wrapper">
          <el-icon><Timer /></el-icon>
        </div>
        <div class="stat-info">
          <span class="stat-value">{{ currentDataList.filter(i => isPending(i)).length || '-' }}</span>
          <span class="stat-label">当前待办</span>
        </div>
      </div>
      <div class="stat-card approved">
        <div class="stat-icon-wrapper">
          <el-icon><CircleCheck /></el-icon>
        </div>
        <div class="stat-info">
          <span class="stat-value">{{ todayApprovedCount || '-' }}</span>
          <span class="stat-label">今日通过</span>
        </div>
      </div>
      <div class="stat-card rejected">
        <div class="stat-icon-wrapper">
          <el-icon><CircleClose /></el-icon>
        </div>
        <div class="stat-info">
          <span class="stat-value">{{ todayRejectedCount || '-' }}</span>
          <span class="stat-label">今日拒绝</span>
        </div>
      </div>
    </div>

    <!-- Main Content Area -->
    <div class="main-content">
      <!-- Toolbar -->
      <div class="toolbar-section">
        <div class="custom-tabs">
          <div 
            v-for="tab in tabs" 
            :key="tab.name" 
            class="tab-item" 
            :class="{ active: activeTab === tab.name }"
            @click="activeTab = tab.name"
          >
            {{ tab.label }}
            <span v-if="tab.count > 0" class="tab-badge">{{ tab.count }}</span>
          </div>
        </div>

        <div class="filter-controls">
          <div class="filter-group">
            <el-radio-group v-model="currentStatusFilter" class="custom-radio-group">
              <el-radio-button v-for="opt in statusOptions" :key="opt.value" :label="opt.value">{{ opt.label }}</el-radio-button>
            </el-radio-group>
          </div>

          <div class="filter-group" v-if="activeTab === 'plan'">
            <el-select v-model="planTaskTypeFilter" placeholder="任务类型" clearable class="custom-select">
              <el-option label="全部类型" value="" />
              <el-option label="个人飞行" value="PERSONAL" />
              <el-option label="个人娱乐" value="PERSONAL_ENTERTAINMENT" />
              <el-option label="个人飞行" value="PERSONAL_FLIGHT" />
              <el-option label="货物运输" value="TRANSPORT" />
              <el-option label="物流运输" value="LOGISTICS" />
              <el-option label="农林作业" value="AGRICULTURE" />
              <el-option label="农林作业" value="AGRICULTURAL" />
              <el-option label="应急救援" value="EMERGENCY" />
              <el-option label="航拍" value="PHOTOGRAPHY" />
              <el-option label="航拍摄影" value="AERIAL_PHOTOGRAPHY" />
              <el-option label="测绘" value="SURVEY" />
              <el-option label="测绘勘察" value="SURVEY_MAPPING" />
              <el-option label="商业运营" value="COMMERCIAL" />
              <el-option label="公共服务" value="PUBLIC_SERVICE" />
              <el-option label="电力巡检" value="POWER_INSPECTION" />
              <el-option label="巡检" value="INSPECTION" />
              <el-option label="其他" value="OTHER" />
              <el-option label="未知" value="UNKNOWN" />
            </el-select>
          </div>

          <div class="filter-group" v-if="activeTab === 'aircraft'">
            <el-select v-model="aircraftTypeFilter" placeholder="飞行器类型" clearable class="custom-select">
              <el-option label="全部类型" value="" />
              <el-option label="多旋翼" value="多旋翼" />
              <el-option label="固定翼" value="固定翼" />
              <el-option label="直升机" value="直升机" />
              <el-option label="载人飞行器" value="载人飞行器" />
            </el-select>
          </div>
        </div>
      </div>

      <!-- Enhanced Table -->
      <div class="data-table-wrapper" v-loading="loading">
        <el-table :data="currentDataList" style="width: 100%" :row-class-name="tableRowClassName">
          
          <!-- ID & Basic Info -->
          <el-table-column label="申请信息" min-width="200">
            <template #default="{ row }">
              <div class="info-cell">
                <div class="info-main">{{ row.name }}</div>
                <div class="info-sub">
                  <span class="mono-id">{{ row.no }}</span>
                  <el-tag v-if="isResubmitted(row)" type="warning" size="small" effect="plain" class="mini-tag">修改重交</el-tag>
                </div>
              </div>
            </template>
          </el-table-column>

          <!-- Type -->
          <el-table-column label="类型" width="140">
            <template #default="{ row }">
              <div class="type-cell">
                <el-tag :type="getTypeTag(row)" effect="light" round class="type-tag">{{ row.typeText }}</el-tag>
              </div>
            </template>
          </el-table-column>

          <!-- Applicant -->
          <el-table-column label="申请人" width="160">
            <template #default="{ row }">
              <div class="applicant-cell">
                <div class="applicant-avatar">{{ row.userType === 1 ? '个' : (row.userType === 2 ? '企' : 'U') }}</div>
                <div class="applicant-info">
                  <div class="app-name">{{ row.applicant }}</div>
                </div>
              </div>
            </template>
          </el-table-column>

          <!-- Time Info -->
          <el-table-column label="提交时间" width="180">
            <template #default="{ row }">
              <div class="time-cell">
                <el-icon class="time-icon"><Clock /></el-icon>
                <span>{{ formatTime(row.createTime) }}</span>
              </div>
            </template>
          </el-table-column>

          <!-- Status -->
          <el-table-column label="状态" width="140">
            <template #default="{ row }">
              <div class="status-cell">
                <div class="status-indicator" :class="getStatusClass(row.approvalStatus)"></div>
                <span class="status-text">{{ getStatusText(row.approvalStatus) }}</span>
              </div>
            </template>
          </el-table-column>

          <!-- Actions -->
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="{ row }">
              <el-button type="primary" link @click="handleViewDetail(row)" class="action-link">
                {{ isPending(row) ? '审核' : '查看' }} <el-icon class="el-icon--right"><Right /></el-icon>
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-footer">
          <el-pagination
            v-model:current-page="pagination.page"
            v-model:page-size="pagination.size"
            :total="pagination.total"
            :page-sizes="[10, 20, 50]"
            layout="prev, pager, next"
            background
            @size-change="handleSizeChange"
            @current-change="handlePageChange"
          />
        </div>
      </div>
    </div>

    <!-- 飞行计划详情弹窗 (保持逻辑，优化样式) -->
    <el-dialog v-model="planDetailVisible" title="飞行计划审批详情" width="1200px" destroy-on-close class="custom-dialog">
      <div class="approval-layout">
        <!-- 左侧：基础信息 -->
        <div class="layout-left">
          <h3 class="panel-title">基础信息</h3>
          <div class="detail-card">
            <div class="detail-row">
              <span class="detail-label">任务编号</span>
              <span class="detail-value mono">{{ currentPlan?.taskNo }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">任务名称</span>
              <span class="detail-value" v-html="renderDiffValue('taskName', currentPlan?.taskName)"></span>
            </div>
            <div class="detail-row">
              <span class="detail-label">任务类型</span>
              <span class="detail-value"><el-tag size="small">{{ getPlanTypeText(currentPlan?.taskType) }}</el-tag></span>
            </div>
            <div class="detail-row">
              <span class="detail-label">飞手姓名</span>
              <span class="detail-value">{{ currentPlan?.pilotName || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">联系电话</span>
              <span class="detail-value" v-html="renderDiffValue('pilotPhone', maskPhone(currentPlan?.pilotPhone))"></span>
            </div>
            <div class="detail-row">
              <span class="detail-label">操控模式</span>
              <span class="detail-value">{{ getControlModeText(currentPlan?.controlMode) }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">飞行模式</span>
              <span class="detail-value">{{ getFlightModeText(currentPlan?.flightMode) }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">飞行活动类型</span>
              <span class="detail-value">{{ getActivityTypeText(currentPlan?.activityType) }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">起降点</span>
              <span class="detail-value">{{ currentPlan?.startPoint }} <el-icon><Right /></el-icon> {{ currentPlan?.endPoint }}</span>
            </div>
            <div class="detail-row" v-if="currentPlan?.aerodromeInfo">
              <span class="detail-label">起降/备降场地</span>
              <span class="detail-value">{{ currentPlan?.aerodromeInfo }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">空域飞行类型</span>
              <span class="detail-value">{{ getAirspaceFlightTypeText(currentPlan?.airspaceFlightType) }}</span>
            </div>
            <div class="detail-row" v-if="currentPlan?.airspaceLat && currentPlan?.airspaceLng">
              <span class="detail-label">空域中心坐标</span>
              <span class="detail-value mono">{{ currentPlan?.airspaceLat?.toFixed(6) }}, {{ currentPlan?.airspaceLng?.toFixed(6) }}</span>
            </div>
            <div class="detail-row" v-if="currentPlan?.airspaceRadius">
              <span class="detail-label">空域半径</span>
              <span class="detail-value highlight">{{ currentPlan?.airspaceRadius }} 米</span>
            </div>
            <div class="detail-row" v-if="currentPlan?.airspaceShape">
              <span class="detail-label">空域形状</span>
              <span class="detail-value">{{ getAirspaceShapeText(currentPlan?.airspaceShape) }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">最高飞行高度</span>
              <span class="detail-value highlight" v-html="renderDiffValue('altitude', formatAltitudes(currentPlan?.altitude))"></span>
            </div>
            <div class="detail-row">
              <span class="detail-label">时间范围</span>
              <div class="detail-value">
                <span class="time-range">
                  <span class="time-item" v-html="renderDiffValue('startTime', formatTime(currentPlan?.startTime))"></span>
                  <span class="separator">至</span>
                  <span class="time-item" v-html="renderDiffValue('endTime', formatTime(currentPlan?.endTime))"></span>
                </span>
              </div>
            </div>
          </div>

          <div class="description-box" v-if="currentPlan?.description">
            <div class="box-label">任务描述</div>
            <div class="box-content">{{ currentPlan.description }}</div>
          </div>
        </div>

        <!-- 中间：地图可视化 -->
        <div class="layout-center">
          <h3 class="panel-title">空域范围可视化</h3>
          <div class="map-wrapper">
            <div id="airspaceDetailMap" class="detail-map"></div>
            <div class="map-overlay-info" v-if="airspaceData">
              <div class="info-item"><span class="label">名称</span> {{ airspaceData.airspaceName }}</div>
              <div class="info-item"><span class="label">类型</span> {{ airspaceData.airspaceType }}</div>
              <div class="info-item"><span class="label">高度</span> {{ airspaceData.minAltitude }}m - {{ airspaceData.maxAltitude }}m</div>
            </div>
          </div>
        </div>

        <!-- 右侧：自动化判定 -->
        <div class="layout-right">
          <!-- 自动化建议卡片 -->
          <div 
            class="auto-judge-card" 
            :class="{ 'reject-suggestion': autoJudgeResult?.suggestedApprove === false }"
            v-loading="autoJudgeLoading"
          >
            <div class="card-header">
              <span class="title">智能辅助研判</span>
              <el-tag :type="autoJudgeResult?.suggestedApprove ? 'success' : 'danger'" effect="dark" round>
                {{ autoJudgeResult?.suggestedApprove ? '建议通过' : '建议拒绝' }}
              </el-tag>
            </div>

            <div class="compliance-circle" :class="getComplianceClass()">
              <el-progress
                type="dashboard"
                :percentage="getCalculatedCompliancePercent()"
                :color="getScoreColor"
                :width="120"
                :stroke-width="8"
              >
                <template #default="{ percentage }">
                  <div class="percentage-value" :class="getScoreValueClass()">{{ percentage }}%</div>
                  <div class="percentage-label">合规度</div>
                </template>
              </el-progress>
            </div>

            <div class="rule-check-list custom-scrollbar">
              <div v-for="(rule, idx) in getAllRules()" :key="idx" class="check-item" :class="getRuleItemClass(rule)">
                <div class="check-icon-wrapper" :class="getRuleIconClass(rule)">
                  <component :is="getRuleIcon(rule)" />
                </div>
                <div class="rule-content">
                  <span class="rule-text">{{ rule.message }}</span>
                  <div v-if="rule.notExecutedReason" class="not-executed-reason">
                    未执行：{{ rule.notExecutedReason }}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <template #footer>
        <div class="dialog-footer-content">
          <div class="footer-left">
            <!-- Optional: Add notes or other secondary actions -->
          </div>
          <div class="footer-right">
            <el-button @click="planDetailVisible = false" plain>取消</el-button>
            <template v-if="isPending(currentPlan)">
              <el-button type="danger" @click="handleRejectPlan(currentPlan)" plain>拒绝</el-button>
              <el-button type="primary" @click="handleApprovePlan(currentPlan)">批准申请</el-button>
            </template>
          </div>
        </div>
      </template>
    </el-dialog>

    <!-- 飞行器详情弹窗 -->
    <el-dialog v-model="aircraftDetailVisible" title="飞行器审批详情" width="1000px" destroy-on-close class="custom-dialog">
      <div class="approval-layout two-col">
        <!-- 左侧：详细信息 -->
        <div class="layout-main">
          <h3 class="panel-title">飞行器信息</h3>
          <div class="detail-grid">
             <div class="detail-item">
                <span class="label">编号</span>
                <span class="value">{{ currentAircraft?.aircraftNo }}</span>
             </div>
             <div class="detail-item">
                <span class="label">名称</span>
                <span class="value" v-html="renderDiffValue('aircraftName', currentAircraft?.aircraftName)"></span>
             </div>
             <div class="detail-item">
                <span class="label">类型</span>
                <span class="value">{{ currentAircraft?.aircraftType }}</span>
             </div>
             <div class="detail-item">
                <span class="label">制造商</span>
                <span class="value">{{ currentAircraft?.manufacturer }}</span>
             </div>
             <div class="detail-item">
                <span class="label">最大高度</span>
                <span class="value" v-html="renderDiffValue('maxAltitude', currentAircraft?.maxAltitude + 'm')"></span>
             </div>
             <div class="detail-item">
                <span class="label">最大载重</span>
                <span class="value" v-html="renderDiffValue('maxLoad', currentAircraft?.maxLoad + 'kg')"></span>
             </div>
              <div class="detail-item">
                <span class="label">所有人</span>
                <span class="value">{{ currentAircraft?.ownerName }}</span>
             </div>
              <div class="detail-item">
                <span class="label">联系电话</span>
                <span class="value">{{ maskPhone(currentAircraft?.ownerPhone) }}</span>
             </div>
          </div>

          <div class="image-section">
            <h4 class="sub-title">实物照片</h4>
            <el-image v-if="currentAircraft?.imageUrl" :src="currentAircraft.imageUrl" fit="contain" class="aircraft-img" :preview-src-list="[currentAircraft.imageUrl]" />
            <div v-else class="no-image">无</div>
          </div>
        </div>

        <!-- 右侧：自动化判定 -->
        <div class="layout-right">
          <div
            class="auto-judge-card"
            :class="{ 'reject-suggestion': autoJudgeResult?.suggestedApprove === false }"
            v-loading="autoJudgeLoading"
          >
             <div class="card-header">
              <span class="title">智能辅助研判</span>
              <el-tag :type="autoJudgeResult?.suggestedApprove ? 'success' : 'danger'" effect="dark" round>
                {{ autoJudgeResult?.suggestedApprove ? '建议通过' : '建议拒绝' }}
              </el-tag>
            </div>

            <div class="compliance-circle" :class="getComplianceClass()">
              <el-progress
                type="dashboard"
                :percentage="getCalculatedCompliancePercent()"
                :color="getScoreColor"
                :width="120"
                :stroke-width="8"
              >
                 <template #default="{ percentage }">
                  <div class="percentage-value" :class="getScoreValueClass()">{{ percentage }}%</div>
                  <div class="percentage-label">合规度</div>
                </template>
              </el-progress>
            </div>

            <div class="rule-check-list custom-scrollbar">
              <div v-for="(rule, idx) in getAllRules()" :key="idx" class="check-item" :class="getRuleItemClass(rule)">
                <div class="check-icon-wrapper" :class="getRuleIconClass(rule)">
                   <component :is="getRuleIcon(rule)" />
                </div>
                <div class="rule-content">
                  <span class="rule-text">{{ rule.message }}</span>
                  <div v-if="rule.notExecutedReason" class="not-executed-reason">
                    未执行：{{ rule.notExecutedReason }}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="aircraftDetailVisible = false" plain>取消</el-button>
          <template v-if="isPending(currentAircraft)">
            <el-button type="danger" @click="handleRejectAircraft(currentAircraft)" plain>拒绝</el-button>
            <el-button type="primary" @click="handleApproveAircraft(currentAircraft)">批准</el-button>
          </template>
        </span>
      </template>
    </el-dialog>

    <!-- 拒绝弹窗 -->
    <el-dialog v-model="rejectVisible" title="拒绝申请" width="400px" class="reject-dialog">
      <div class="reject-content">
        <p class="reject-tip">请填写拒绝该申请的具体理由，理由将发送给申请人。</p>
        <el-input
          v-model="rejectReason"
          type="textarea"
          :rows="4"
          placeholder="请输入拒绝理由..."
          class="reject-input"
        />
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="rejectVisible = false">取消</el-button>
          <el-button type="danger" @click="confirmReject">确认拒绝</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, reactive, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Setting, ArrowRight, CircleCheck, CircleClose, Check, Close, Right, CircleCheckFilled, CircleCloseFilled, WarningFilled, Timer, Odometer, Clock } from '@element-plus/icons-vue'
import request from '@/utils/request'
import dayjs from 'dayjs'
import 'leaflet/dist/leaflet.css'
import L from 'leaflet'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const activeTab = ref('plan')

// 分页状态
const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 数据状态
const currentDataList = ref([])
const airspaceData = ref(null)
const todayApprovedCount = ref(0)
const todayRejectedCount = ref(0)
const planPendingCount = ref(0)
const aircraftPendingCount = ref(0)
let detailMap = null
let detailMapTileLayer = null
let detailMapLayers = [] // 追踪所有业务图层，便于清理复用

// 筛选状态
const currentStatusFilter = ref('pending')
const planTaskTypeFilter = ref('')
const aircraftTypeFilter = ref('')

// 详情弹窗控制
const planDetailVisible = ref(false)
const aircraftDetailVisible = ref(false)
const rejectVisible = ref(false)
const rejectReason = ref('')
const rejectType = ref('')
const currentPlan = ref(null)
const currentAircraft = ref(null)

// 自动判定结果
const autoJudgeLoading = ref(false)
const autoJudgeResult = ref(null)

// 静态选项
const tabs = computed(() => [
  { name: 'plan', label: '飞行计划', count: planPendingCount.value },
  { name: 'aircraft', label: '飞行器注册', count: aircraftPendingCount.value }
])

const statusOptions = [
  { label: '待审批', value: 'pending' },
  { label: '已通过', value: 'approved' },
  { label: '已拒绝', value: 'rejected' },
  { label: '全部', value: 'all' }
]

// 监听 Tab 切换
watch(activeTab, () => {
  pagination.page = 1
  loadData()
})

// 监听筛选条件变化
watch([currentStatusFilter, planTaskTypeFilter, aircraftTypeFilter], () => {
  pagination.page = 1
  loadData()
})

const loadData = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size
    }

    // 状态映射
    if (currentStatusFilter.value === 'pending') params.approvalStatus = 'PENDING'
    else if (currentStatusFilter.value === 'approved') params.approvalStatus = 'APPROVED'
    else if (currentStatusFilter.value === 'rejected') params.approvalStatus = 'REJECTED'

    let res
    if (activeTab.value === 'plan') {
      if (planTaskTypeFilter.value) params.taskType = planTaskTypeFilter.value
      res = await request.get('/tasks/list/page', { params })
      if (res.data && res.data.list) {
        currentDataList.value = res.data.list.map(i => {
          const typeText = getPlanTypeText(i.taskType)
          // 统一显示姓**，优先使用pilotName，其次userName，再次realName
          const applicantName = (i.pilotName || i.userName || i.realName) ? `${(i.pilotName || i.userName || i.realName).charAt(0)}**` : '未知'
          return {
            ...i, no: i.taskNo, name: i.taskName, typeText: typeText, applicant: applicantName, userType: i.userType
          }
        })
        pagination.total = res.data.total
      }
      // 加载今日统计数据
      await loadTodayStats()
      // 更新飞行计划待审批数量
      await updatePendingCounts()
    } else {
      if (aircraftTypeFilter.value) params.aircraftType = aircraftTypeFilter.value
      res = await request.get('/aircraft/list/page', { params })
      if (res.data && res.data.list) {
        currentDataList.value = res.data.list.map(i => {
          // 统一显示姓**，使用pilotName
          const applicantName = i.pilotName ? `${i.pilotName.charAt(0)}**` : '未知'
          return {
            ...i, no: i.aircraftNo, name: i.aircraftName, typeText: i.aircraftType, applicant: applicantName
          }
        })
        pagination.total = res.data.total
      }
      // 清空今日统计（aircraft tab不显示这些数据）
      todayApprovedCount.value = 0
      todayRejectedCount.value = 0
      // 更新飞行器注册待审批数量
      await updatePendingCounts()
    }
  } catch (e) {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

// 加载今日统计数据
const loadTodayStats = async () => {
  try {
    // 获取今日的开始时间（00:00:00）
    const today = new Date()
    today.setHours(0, 0, 0, 0)
    const todayStart = today.toISOString()

    // 获取今日已批准的数量
    const approvedRes = await request.get('/tasks/list/page', {
      params: {
        page: 1,
        size: 1000,
        approvalStatus: 'APPROVED',
        startTime: todayStart
      }
    })
    if (approvedRes.data && approvedRes.data.list) {
      todayApprovedCount.value = approvedRes.data.list.length
    }

    // 获取今日已拒绝的数量
    const rejectedRes = await request.get('/tasks/list/page', {
      params: {
        page: 1,
        size: 1000,
        approvalStatus: 'REJECTED',
        startTime: todayStart
      }
    })
    if (rejectedRes.data && rejectedRes.data.list) {
      todayRejectedCount.value = rejectedRes.data.list.length
    }
  } catch (e) {
    console.error('加载今日统计数据失败:', e)
  }
}

// 更新待审批数量
const updatePendingCounts = async () => {
  try {
    // 获取飞行计划待审批数量
    const planRes = await request.get('/tasks/list/page', {
      params: {
        page: 1,
        size: 1,
        approvalStatus: 'PENDING'
      }
    })
    if (planRes.data && planRes.data.total !== undefined) {
      planPendingCount.value = planRes.data.total
    }

    // 获取飞行器注册待审批数量
    const aircraftRes = await request.get('/aircraft/list/page', {
      params: {
        page: 1,
        size: 1,
        approvalStatus: 'PENDING'
      }
    })
    if (aircraftRes.data && aircraftRes.data.total !== undefined) {
      aircraftPendingCount.value = aircraftRes.data.total
    }
  } catch (e) {
    console.error('更新待审批数量失败:', e)
  }
}

const handleSizeChange = (val) => {
  pagination.size = val
  loadData()
}

const handlePageChange = (val) => {
  pagination.page = val
  loadData()
}

// Table row class
const tableRowClassName = ({ row }) => {
  if (isPending(row)) {
    return 'pending-row'
  }
  return ''
}

// 工具函数
const isPending = (row) => row?.approvalStatus === 'PENDING' || row?.approvalStatus === 0
const isResubmitted = (row) => {
  if (!row.createTime || !row.updateTime) return false
  return dayjs(row.updateTime).diff(dayjs(row.createTime), 'minute') > 5 
}
const formatTime = (t) => t ? dayjs(t).format('YYYY-MM-DD HH:mm') : '-'

const getStatusClass = (status) => {
  if (status === 'PENDING' || status === 0) return 'status-warning'
  if (status === 'APPROVED' || status === 1) return 'status-success'
  if (status === 'REJECTED' || status === 2) return 'status-danger'
  return 'status-info'
}

const getStatusText = (status) => {
  if (status === 'PENDING' || status === 0) return '待审批'
  if (status === 'APPROVED' || status === 1) return '已批准'
  if (status === 'REJECTED' || status === 2) return '已拒绝'
  return status
}
const getTypeTag = (row) => {
  if (activeTab.value === 'plan') return getPlanTypeColor(row.taskType)
  return 'info' 
}
const getPlanTypeText = (type) => {
  const map = {
    'PERSONAL_ENTERTAINMENT': '个人娱乐',
    'PERSONAL': '个人飞行',
    'PERSONAL_FLIGHT': '个人飞行',
    'TRANSPORT': '货物运输',
    'LOGISTICS': '物流运输',
    'PHOTOGRAPHY': '航拍',
    'AERIAL_PHOTOGRAPHY': '航拍摄影',
    'SURVEY': '测绘',
    'SURVEY_MAPPING': '测绘勘察',
    'COMMERCIAL': '商业运营',
    'PUBLIC_SERVICE': '公共服务',
    'EMERGENCY': '应急救援',
    'AGRICULTURE': '农林作业',
    'AGRICULTURAL': '农林作业',
    'POWER_INSPECTION': '电力巡检',
    'INSPECTION': '巡检',
    'OTHER': '其他',
    'UNKNOWN': '未知'
  }
  const result = map[type] || type
  if (!map[type] && type) {
    console.warn('未知的任务类型:', type)
  }
  return result
}

// 操控模式
const getControlModeText = (mode) => {
  const map = {
    'REMOTE_CONTROL': '遥控',
    'AUTONOMOUS': '自主',
    'MIXED': '混合',
    'OTHER': '其他'
  }
  return map[mode] || mode || '-'
}

// 飞行模式
const getFlightModeText = (mode) => {
  const map = {
    'VLOS': '视距内',
    'BVLOS': '超视距',
    'OTHER': '其他'
  }
  return map[mode] || mode || '-'
}

// 飞行活动类型
const getActivityTypeText = (type) => {
  const map = {
    'GENERAL': '一般飞行',
    'SPECIAL': '特种飞行',
    'TRAINING': '训练飞行',
    'OTHER': '其他'
  }
  return map[type] || type || '-'
}

// 空域飞行类型
const getAirspaceFlightTypeText = (type) => {
  const map = {
    'RANGE': '定点范围',
    'POINT_TO_POINT': '点到点'
  }
  return map[type] || type || '-'
}

// 空域形状
const getAirspaceShapeText = (shape) => {
  const map = {
    'CIRCLE': '圆形',
    'POLYGON': '多边形',
    'ROUTE': '航线'
  }
  return map[shape] || shape || '-'
}

const getPlanTypeColor = (type) => {
  if (type === 'TRANSPORT') return 'success'
  if (type === 'EMERGENCY') return 'danger'
  return 'primary'
}

const formatAltitudes = (altitude) => {
  if (!altitude) return '-'
  const altStr = String(altitude)
  if (altStr.includes('-')) {
    const parts = altStr.split('-').map(n => n.trim())
    if (parts.length === 2 && !isNaN(parts[0]) && !isNaN(parts[1])) {
      return `${parts[0]}m → ${parts[1]}m`
    }
  }
  if (altStr.includes(',')) {
    const parts = altStr.split(',').map(n => n.trim())
    if (parts.every(p => !isNaN(p))) {
      return parts.map(p => `${p}m`).join(' → ')
    }
  }
  return `${altStr}m`
}

const maskPhone = (phone) => {
  if (!phone) return '-'
  const phoneStr = String(phone)
  if (phoneStr.length === 11) {
    return phoneStr.substring(0, 3) + '****' + phoneStr.substring(7)
  }
  return phoneStr
}

const getScoreColor = (percentage) => {
  if (percentage < 60) return '#f5222d'
  if (percentage < 80) return '#faad14'
  return '#52c41a'
}

// 获取规则项的class
const getRuleItemClass = (rule) => {
  if (!rule) return ''
  if (rule.notExecuted) {
    // 未启用的规则显示灰色
    return 'disabled'
  }
  if (!rule.passed) {
    // 违反规定显示红色
    return 'danger'
  }
  // 通过显示绿色（默认样式）
  return 'success'
}

// 判定规则图标逻辑
const getRuleIcon = (rule) => {
  if (rule.notExecuted) return 'WarningFilled' // 未启用显示警告图标
  if (rule.passed) return 'CircleCheckFilled'  // 通过显示绿色勾
  return 'CircleCloseFilled'  // 违反显示红色叉
}
const getRuleIconClass = (rule) => {
  if (rule.notExecuted) return 'disabled-icon' // 未启用灰色图标
  if (rule.passed) return 'success-icon'       // 通过绿色图标
  return 'danger-icon'  // 违反红色图标
}

// 定义所有可能的规则
const getAllRules = () => {
  if (!autoJudgeResult.value) return []

  const isPlan = activeTab.value === 'plan'

  // 飞行计划的规则 - 与后端AdminAutoJudgeServiceImpl中实现的规则对应
  const planRuleTypes = [
    { key: 'maxFlightAltitude', name: '飞行高度检查', description: '飞行高度符合限制', keywords: ['高度', 'altitude'] },
    { key: 'spatialConcurrency', name: '并发任务检查', description: '区域内并发任务符合限制', keywords: ['并发', 'concurrent', '任务'] },
    { key: 'airspaceRules', name: '空域规则检查', description: '空域类型符合规则', keywords: ['空域', 'airspace', '禁飞', '限制', '管制'] },
    { key: 'maxFlightDuration', name: '飞行时长检查', description: '飞行时长符合限制', keywords: ['时长', 'duration', '分钟'] },
    { key: 'minAdvanceBookingTime', name: '提前申报检查', description: '提前申报时间符合要求', keywords: ['提前', '申报', 'advance'] },
    { key: 'nightFlight', name: '夜间飞行检查', description: '夜间飞行时段检查', keywords: ['夜间', 'night', '时段'] },
    { key: 'minLandingPointDistance', name: '起降点距离检查', description: '起降点安全距离符合要求', keywords: ['起降', 'landing', '距离'] },
    { key: 'pilotLicense', name: '飞行员资质检查', description: '飞行员执照信息已提供', keywords: ['飞行员', 'pilot', '执照', '资质'] }
  ]

  // 飞行器审批的规则 - 与后端AdminAutoJudgeServiceImpl中实现的规则对应
  const aircraftRuleTypes = [
    { key: 'requireImageUpload', name: '实物照片检查', description: '实物照片已上传', keywords: ['照片', 'image', '图片'] },
    { key: 'maxFlightAltitude', name: '最大高度检查', description: '最大高度符合规定', keywords: ['高度', 'altitude', 'maxAltitude'] },
    { key: 'minMaxPayload', name: '最大载重检查', description: '最大载重符合规定', keywords: ['载重', 'load', 'maxLoad'] },
    { key: 'batteryLife', name: '电池续航检查', description: '电池续航符合要求', keywords: ['电池', 'battery', '续航'] },
    { key: 'deviceAge', name: '设备年限检查', description: '设备年限符合要求', keywords: ['年限', 'age', '设备'] },
    { key: 'insurance', name: '保险信息检查', description: '保险在有效期内', keywords: ['保险', 'insurance'] },
    { key: 'maintenanceRecord', name: '维护记录检查', description: '维护记录正常', keywords: ['维护', 'maintenance', '保养'] }
  ]

  const allRuleTypes = isPlan ? planRuleTypes : aircraftRuleTypes
  const executedRules = autoJudgeResult.value.rules || []

  console.log('getAllRules - 执行的规则:', executedRules)
  console.log('getAllRules - 规则类型:', allRuleTypes)

  const allRules = []

  // 只显示后端实际执行的规则，不再添加未执行的虚假规则
  executedRules.forEach(executedRule => {
    // 查找匹配的规则类型
    const matchedRuleType = allRuleTypes.find(ruleType => {
      // 方式1: 精确匹配 key
      if (executedRule.key === ruleType.key) return true
      // 方式2: 消息包含关键词
      if (executedRule.message) {
        const messageStr = String(executedRule.message).toLowerCase()
        return ruleType.keywords.some(keyword =>
          messageStr.includes(keyword.toLowerCase())
        )
      }
      return false
    })

    if (matchedRuleType) {
      allRules.push({
        ...executedRule,
        name: matchedRuleType.name,
        notExecuted: false
      })
    } else {
      // 没有匹配的规则类型，直接使用后端返回的数据
      allRules.push({
        ...executedRule,
        name: executedRule.key || '未知规则',
        notExecuted: false
      })
    }
  })

  console.log('getAllRules - 最终结果:', allRules)
  return allRules
}

// 计算实际的合规度（直接使用后端返回的合规度）
const getCalculatedCompliancePercent = () => {
  if (!autoJudgeResult.value) return 0

  // 直接使用后端计算的合规度
  const percent = autoJudgeResult.value.compliancePercent || 0

  console.log('合规度:', percent)

  return percent
}

// 获取合规度圆形的class
const getComplianceClass = () => {
  const percent = getCalculatedCompliancePercent()
  if (percent < 60) return 'danger'
  if (percent < 80) return 'warning'
  return ''
}

// 获取分数值的class
const getScoreValueClass = () => {
  const percent = getCalculatedCompliancePercent()
  if (percent < 60) return 'danger'
  if (percent < 80) return 'warning'
  return ''
}

// 获取规则未执行的原因
const getNotExecutedReason = (ruleType) => {
  // 判断是飞行计划还是飞行器审批
  const isPlan = activeTab.value === 'plan'

  if (isPlan) {
    if (!currentPlan.value) return '数据不足'

    const reasons = {
      altitude: currentPlan.value.altitude ? null : '缺少飞行高度数据',
      airspace: currentPlan.value.airspacePoints || currentPlan.value.airspaceId ? null : '未定义空域范围',
      time: currentPlan.value.startTime && currentPlan.value.endTime ? null : '缺少时间信息',
      weather: null, // 天气数据通常需要API调用
      pilot: currentPlan.value.pilotPhone ? null : '缺少飞行员信息',
      aircraft: null, // 飞行器数据在其他接口
      route: currentPlan.value.routeInfo || currentPlan.value.airspacePoints ? null : '缺少航线信息',
      emergency: null // 应急计划通常不在基础数据中
    }

    return reasons[ruleType] || '规则未配置或数据不完整'
  } else {
    // 飞行器审批的规则
    if (!currentAircraft.value) return '数据不足'

    const reasons = {
      registration: currentAircraft.value.aircraftNo ? null : '缺少注册编号',
      certification: null, // 证书数据需要额外查询
      insurance: null, // 保险数据需要额外查询
      maintenance: null, // 维护记录需要额外查询
      maxAltitude: currentAircraft.value.maxAltitude ? null : '缺少最大高度数据',
      maxLoad: currentAircraft.value.maxLoad ? null : '缺少最大载重数据',
      manufacturer: currentAircraft.value.manufacturer ? null : '缺少制造商信息',
      owner: currentAircraft.value.ownerName ? null : '缺少所有者信息'
    }

    return reasons[ruleType] || '规则未配置或数据不完整'
  }
}

const runAutoJudge = async (id, type) => {
  autoJudgeLoading.value = true
  autoJudgeResult.value = null
  try {
    const res = await request.post(`/admin/auto-judge/judge/${type}/${id}`)
    autoJudgeResult.value = res.data
  } catch (e) {
    console.error(e)
  } finally {
    autoJudgeLoading.value = false
  }
}

// 渲染差异值 HTML
const renderDiffValue = (fieldName, currentValue) => {
  // 如果没有 diff 数据，直接返回当前值
  if (!autoJudgeResult.value?.diffs || autoJudgeResult.value.diffs.length === 0) {
    return currentValue
  }
  
  // 查找是否有变更
  const diff = autoJudgeResult.value.diffs.find(d => d.fieldName === fieldName || d.fieldName === getFieldLabel(fieldName))
  if (diff) {
    const oldVal = diff.oldValue || '(空)'
    // 使用 style 标记颜色
    return `<span style="text-decoration: line-through; color: #999; margin-right: 8px;">${oldVal}</span>` + 
           `<span style="color: #f5222d; font-weight: bold;">${currentValue}</span>`
  }
  return currentValue
}

// 简单的字段名映射，实际项目中后端 diffs 最好直接返回字段 key
const getFieldLabel = (key) => {
  const map = {
    'taskName': '任务名称',
    'altitude': '飞行高度',
    'startTime': '开始时间',
    'endTime': '结束时间',
    'pilotPhone': '联系电话',
    'aircraftName': '名称',
    'maxAltitude': '最大高度',
    'maxLoad': '最大载重'
  }
  return map[key] || key
}

// 加载空域限制区域
const loadRestrictedAirspaces = async () => {
  try {
    const res = await request.get('/airspace/enabled')
    const airspaces = res.data || []
    
    airspaces.forEach(airspace => {
      if (!airspace.boundaryPolygon) return
      
      try {
        const coordinates = parseCoordinates(airspace.boundaryPolygon)
        if (coordinates.length < 3) return
        
        // 根据空域类型设置不同的样式
        const styleConfig = getAirspaceStyle(airspace.airspaceType)
        
        const polygon = L.polygon(coordinates, styleConfig).addTo(detailMap)
        detailMapLayers.push(polygon)
        
        // 添加标签
        const label = L.marker(polygon.getBounds().getCenter(), {
          icon: L.divIcon({
            className: 'airspace-label',
            html: `
              <div style="
                background: ${styleConfig.color}20;
                color: ${styleConfig.color};
                padding: 4px 8px;
                border-radius: 4px;
                font-size: 11px;
                font-weight: 600;
                border: 1px solid ${styleConfig.color};
                white-space: nowrap;
                box-shadow: 0 2px 4px rgba(0,0,0,0.1);
              ">${airspace.airspaceName}</div>
            `,
            iconSize: [100, 20],
            iconAnchor: [50, 10]
          })
        }).addTo(detailMap)
        detailMapLayers.push(label)
        
        // 添加高度信息提示
        if (airspace.minAltitude !== null || airspace.maxAltitude !== null) {
          const altitudeLabel = L.marker(polygon.getBounds().getCenter(), {
            icon: L.divIcon({
              className: 'altitude-label',
              html: `
                <div style="
                  background: rgba(0, 0, 0, 0.7);
                  color: white;
                  padding: 2px 6px;
                  border-radius: 3px;
                  font-size: 10px;
                  white-space: nowrap;
                  margin-top: 20px;
                ">${airspace.minAltitude || 0}-${airspace.maxAltitude || '∞'}m</div>
              `,
              iconSize: [60, 20],
              iconAnchor: [30, 20]
            })
          }).addTo(detailMap)
          detailMapLayers.push(altitudeLabel)
        }
      } catch (e) {
        console.error('解析空域边界失败:', e)
      }
    })
  } catch (e) {
    console.error('加载空域限制区域失败:', e)
  }
}

// 获取空域类型对应的样式
const getAirspaceStyle = (airspaceType) => {
  const styles = {
    'PROHIBITED': { // 禁飞区
      color: '#ff4d4f',
      fillColor: '#ff4d4f',
      fillOpacity: 0.3,
      weight: 2,
      dashArray: '5, 5'
    },
    'RESTRICTED': { // 限制区
      color: '#faad14',
      fillColor: '#faad14',
      fillOpacity: 0.2,
      weight: 2,
      dashArray: '10, 5'
    },
    'CONTROLLED': { // 管制区
      color: '#1890ff',
      fillColor: '#1890ff',
      fillOpacity: 0.15,
      weight: 2
    },
    'OPEN': { // 开放区
      color: '#52c41a',
      fillColor: '#52c41a',
      fillOpacity: 0.1,
      weight: 1
    }
  }
  
  return styles[airspaceType] || styles['OPEN']
}

// 加载附近已通过的飞行任务
const loadNearbyApprovedTasks = async () => {
  try {
    if (!currentPlan.value || !currentPlan.value.airspaceLat || !currentPlan.value.airspaceLng) {
      return
    }
    
    const params = {
      approvalStatus: 'APPROVED',
      page: 1,
      size: 20 // 只显示最近20个
    }
    
    const res = await request.get('/tasks/list/page', { params })
    const tasks = res.data?.list || []
    
    tasks.forEach(task => {
      if (task.id === currentPlan.value.id) return // 跳过当前任务
      if (!task.routeInfo && !task.airspaceLat) return
      
      try {
        const coordinates = parseRouteInfoCoordinates(task.routeInfo) || []
        
        if (coordinates.length > 0) {
          // 绘制已批准任务的航线（灰色细线）
          const polyline = L.polyline(coordinates, {
            color: '#94a3b8',
            weight: 2,
            opacity: 0.5,
            dashArray: '5, 10'
          }).addTo(detailMap)
          detailMapLayers.push(polyline)
          
          // 添加任务标记
          if (coordinates.length >= 2) {
            const center = coordinates[Math.floor(coordinates.length / 2)]
            const taskIcon = L.divIcon({
              className: 'approved-task-marker',
              html: `
                <div style="
                  background: rgba(148, 163, 184, 0.8);
                  color: white;
                  padding: 2px 6px;
                  border-radius: 3px;
                  font-size: 10px;
                  white-space: nowrap;
                ">${task.taskName || '已批准任务'}</div>
              `,
              iconSize: [80, 20],
              iconAnchor: [40, 10]
            })
            const taskMarker = L.marker(center, { icon: taskIcon }).addTo(detailMap)
            detailMapLayers.push(taskMarker)
          }
        }
      } catch (e) {
        console.error('绘制已批准任务路线失败:', e)
      }
    })
  } catch (e) {
    console.error('加载附近已通过任务失败:', e)
  }
}

const initDetailMap = async () => {
  // 清除旧的业务图层（保留底图tileLayer）
  if (detailMap) {
    detailMapLayers.forEach(layer => {
      detailMap.removeLayer(layer)
    })
    detailMapLayers = []
  }

  await nextTick()
  const container = document.getElementById('airspaceDetailMap')
  if (!container) return

  // 复用地图实例，只创建一次
  if (!detailMap) {
    detailMap = L.map('airspaceDetailMap', { zoomControl: false, attributionControl: false }).setView([28.1, 113.0], 13)
    detailMapTileLayer = L.tileLayer('https://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
      maxZoom: 19
    }).addTo(detailMap)
  }

  // invalidateSize 以防容器尺寸变化
  detailMap.invalidateSize()

  // 先加载空域限制区域
  await loadRestrictedAirspaces()

  // 加载附近已通过的飞行任务
  await loadNearbyApprovedTasks()

  if (airspaceData.value && airspaceData.value.coordinates && airspaceData.value.coordinates.length > 0) {
    const latlngs = airspaceData.value.coordinates
    const shape = airspaceData.value.shape || 'POLYGON'

    if (shape === 'CIRCLE') {
      if (airspaceData.value.circleCenter && airspaceData.value.circleRadius) {
        const circle = L.circle([airspaceData.value.circleCenter.lat, airspaceData.value.circleCenter.lng], {
          radius: airspaceData.value.circleRadius,
          color: '#1890ff',
          fillColor: '#1890ff',
          fillOpacity: 0.2,
          weight: 3
        }).addTo(detailMap)
        detailMapLayers.push(circle)
        detailMap.fitBounds(circle.getBounds().pad(0.1))
      }
    } else if (shape === 'ROUTE') {
      const polyline = L.polyline(latlngs, {
        color: '#1890ff',
        weight: 4,
        opacity: 0.9,
        dashArray: '10, 5'
      }).addTo(detailMap)
      detailMapLayers.push(polyline)
      
      if (latlngs.length >= 2) {
        const startIcon = L.divIcon({
          className: 'route-marker-start',
          html: `
            <div style="
              background: #52c41a;
              width: 24px;
              height: 24px;
              border-radius: 50%;
              border: 3px solid white;
              box-shadow: 0 2px 8px rgba(0,0,0,0.3);
              display: flex;
              align-items: center;
              justify-content: center;
              color: white;
              font-weight: bold;
              font-size: 12px;
            ">起</div>
          `,
          iconSize: [24, 24],
          iconAnchor: [12, 12]
        })
        
        const endIcon = L.divIcon({
          className: 'route-marker-end',
          html: `
            <div style="
              background: #ff4d4f;
              width: 24px;
              height: 24px;
              border-radius: 50%;
              border: 3px solid white;
              box-shadow: 0 2px 8px rgba(0,0,0,0.3);
              display: flex;
              align-items: center;
              justify-content: center;
              color: white;
              font-weight: bold;
              font-size: 12px;
            ">降</div>
          `,
          iconSize: [24, 24],
          iconAnchor: [12, 12]
        })
        
        const startMarker = L.marker(latlngs[0], { icon: startIcon }).addTo(detailMap)
        const endMarker = L.marker(latlngs[latlngs.length - 1], { icon: endIcon }).addTo(detailMap)
        detailMapLayers.push(startMarker, endMarker)
        
        const startPointLabel = L.marker(latlngs[0], {
          icon: L.divIcon({
            className: 'point-label',
            html: `
              <div style="
                background: rgba(255, 255, 255, 0.95);
                padding: 4px 8px;
                border-radius: 4px;
                font-size: 12px;
                font-weight: 500;
                color: #52c41a;
                border: 1px solid #52c41a;
                white-space: nowrap;
                box-shadow: 0 2px 4px rgba(0,0,0,0.1);
              ">${currentPlan.value?.startPoint || '起点'}</div>
            `,
            iconSize: [80, 20],
            iconAnchor: [40, -30]
          })
        }).addTo(detailMap)
        detailMapLayers.push(startPointLabel)
        
        const endPointLabel = L.marker(latlngs[latlngs.length - 1], {
          icon: L.divIcon({
            className: 'point-label',
            html: `
              <div style="
                background: rgba(255, 255, 255, 0.95);
                padding: 4px 8px;
                border-radius: 4px;
                font-size: 12px;
                font-weight: 500;
                color: #ff4d4f;
                border: 1px solid #ff4d4f;
                white-space: nowrap;
                box-shadow: 0 2px 4px rgba(0,0,0,0.1);
              ">${currentPlan.value?.endPoint || '终点'}</div>
            `,
            iconSize: [80, 20],
            iconAnchor: [40, -30]
          })
        }).addTo(detailMap)
        detailMapLayers.push(endPointLabel)
      }
      
      latlngs.forEach((point, index) => {
        if (index === 0 || index === latlngs.length - 1) return
        
        const waypointIcon = L.divIcon({
          className: 'waypoint-marker',
          html: `
            <div style="
              background: #1890ff;
              width: 16px;
              height: 16px;
              border-radius: 50%;
              border: 2px solid white;
              box-shadow: 0 2px 4px rgba(0,0,0,0.2);
              display: flex;
              align-items: center;
              justify-content: center;
              color: white;
              font-weight: bold;
              font-size: 10px;
            ">${index + 1}</div>
          `,
          iconSize: [16, 16],
          iconAnchor: [8, 8]
        })
        
        const waypoint = L.marker(point, { icon: waypointIcon }).addTo(detailMap)
        detailMapLayers.push(waypoint)
      })
      
      const legend = L.control({ position: 'bottomright' })
      legend.onAdd = function (map) {
        const div = L.DomUtil.create('div', 'map-legend')
        div.innerHTML = `
          <div style="
            background: rgba(255, 255, 255, 0.95);
            padding: 12px;
            border-radius: 8px;
            box-shadow: 0 2px 8px rgba(0,0,0,0.15);
            font-size: 12px;
          ">
            <div style="font-weight: 600; margin-bottom: 8px; color: #1e293b;">图例</div>
            <div style="display: flex; align-items: center; gap: 8px; margin-bottom: 4px;">
              <span style="
                display: inline-block;
                width: 16px;
                height: 16px;
                background: #52c41a;
                border-radius: 50%;
                border: 2px solid white;
              "></span>
              <span style="color: #475569;">起点（起飞点）</span>
            </div>
            <div style="display: flex; align-items: center; gap: 8px; margin-bottom: 4px;">
              <span style="
                display: inline-block;
                width: 16px;
                height: 16px;
                background: #ff4d4f;
                border-radius: 50%;
                border: 2px solid white;
              "></span>
              <span style="color: #475569;">终点（降落点）</span>
            </div>
            <div style="display: flex; align-items: center; gap: 8px; margin-bottom: 4px;">
              <span style="
                display: inline-block;
                width: 16px;
                height: 16px;
                background: #1890ff;
                border-radius: 50%;
                border: 2px solid white;
              "></span>
              <span style="color: #475569;">航点</span>
            </div>
            <div style="display: flex; align-items: center; gap: 8px; margin-bottom: 4px;">
              <span style="
                display: inline-block;
                width: 16px;
                height: 16px;
                background: #ff4d4f;
                border: 2px dashed #ff4d4f;
              "></span>
              <span style="color: #475569;">禁飞区</span>
            </div>
            <div style="display: flex; align-items: center; gap: 8px; margin-bottom: 4px;">
              <span style="
                display: inline-block;
                width: 16px;
                height: 16px;
                background: #faad14;
                border: 2px dashed #faad14;
              "></span>
              <span style="color: #475569;">限制区</span>
            </div>
            <div style="display: flex; align-items: center; gap: 8px; margin-bottom: 4px;">
              <span style="
                display: inline-block;
                width: 16px;
                height: 16px;
                background: #1890ff;
                border: 2px solid #1890ff;
              "></span>
              <span style="color: #475569;">管制区</span>
            </div>
            <div style="display: flex; align-items: center; gap: 8px;">
              <span style="
                display: inline-block;
                width: 16px;
                height: 2px;
                background: #94a3b8;
                border: 1px dashed #94a3b8;
              "></span>
              <span style="color: #475569;">已批准任务</span>
            </div>
          </div>
        `
        return div
      }
      legend.addTo(detailMap)
      detailMapLayers.push(legend)

      detailMap.fitBounds(polyline.getBounds().pad(0.1))
    } else if (shape === 'POLYGON') {
      const polygon = L.polygon(latlngs, {
        color: '#1890ff',
        fillColor: '#1890ff',
        fillOpacity: 0.2,
        weight: 3
      }).addTo(detailMap)
      detailMapLayers.push(polygon)

      detailMap.fitBounds(polygon.getBounds().pad(0.1))
    }
  }
}

const handleViewDetail = async (row) => {
  if (activeTab.value === 'plan') {
    currentPlan.value = row
    planDetailVisible.value = true
    runAutoJudge(row.id, 'TASK')
    console.log('查看详情，row:', row)
    await loadAirspaceData(row)
    // 使用nextTick确保DOM已更新后再初始化地图
    await nextTick()
    initDetailMap()
  } else if (activeTab.value === 'aircraft') {
    currentAircraft.value = row
    aircraftDetailVisible.value = true
    runAutoJudge(row.id, 'AIRCRAFT')
    // 等待DOM更新
    await nextTick()
    // 飞行器详情可能也需要初始化地图，如果有的话
    // initDetailMap()
  }
}

const handleApprovePlan = async (row) => {
  try {
    await ElMessageBox.confirm('确认批准该飞行计划？', '提示', { type: 'warning' })
    await request.put(`/tasks/${row.id}/approve`, null, { params: { status: 'APPROVED' } })
    ElMessage.success('已批准')
    planDetailVisible.value = false
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('批准飞行计划失败:', error)
      ElMessage.error('批准失败，请稍后重试')
    }
  }
}

const handleRejectPlan = (row) => {
  rejectType.value = 'plan'
  if (autoJudgeResult.value?.suggestedApprove) {
    rejectReason.value = '无'
  } else {
    rejectReason.value = autoJudgeResult.value?.suggestionReason || ''
  }
  rejectVisible.value = true
}

const handleApproveAircraft = async (row) => {
  try {
    await ElMessageBox.confirm('确认批准该飞行器？', '提示', { type: 'warning' })
    await request.put(`/aircraft/${row.id}/approve`, null, { params: { status: 'APPROVED' } })
    ElMessage.success('已批准')
    aircraftDetailVisible.value = false
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('批准飞行器失败:', error)
      ElMessage.error('批准失败，请稍后重试')
    }
  }
}

const handleRejectAircraft = (row) => {
  rejectType.value = 'aircraft'
  if (autoJudgeResult.value?.suggestedApprove) {
    rejectReason.value = '无'
  } else {
    rejectReason.value = autoJudgeResult.value?.suggestionReason || ''
  }
  rejectVisible.value = true
}

const confirmReject = async () => {
  try {
    if (!rejectReason.value) return ElMessage.warning('请输入理由')
    const endpoint = rejectType.value === 'plan' ? `/tasks/${currentPlan.value.id}/approve` : `/aircraft/${currentAircraft.value.id}/approve`
    await request.put(endpoint, null, { params: { status: 'REJECTED', remark: rejectReason.value } })
    ElMessage.success('已拒绝')
    rejectVisible.value = false
    if (rejectType.value === 'plan') planDetailVisible.value = false
    else aircraftDetailVisible.value = false
    loadData()
  } catch (error) {
    console.error('拒绝申请失败:', error)
    ElMessage.error('拒绝失败，请稍后重试')
  }
}

const goAutoJudgeSettings = () => router.push('/admin/auto-judge')

const loadAirspaceData = async (plan) => {
  airspaceData.value = null
  console.log('loadAirspaceData，plan数据:', plan)
  console.log('plan.routeInfo:', plan.routeInfo)
  console.log('plan.airspaceId:', plan.airspaceId)
  console.log('plan.airspaceLat:', plan.airspaceLat)
  console.log('plan.airspaceLng:', plan.airspaceLng)
  console.log('plan.airspaceRadius:', plan.airspaceRadius)
  console.log('plan.airspaceShape:', plan.airspaceShape)
  console.log('plan.airspacePoints:', plan.airspacePoints)
  try {
    let coordinates = []
    let airspaceType = '自定义'
    let airspaceName = '自定义空域'
    let minAltitude = 0
    let maxAltitude = plan.altitude || 100
    let shape = 'POLYGON' // 默认形状：POLYGON, CIRCLE, ROUTE
    let circleCenter = null
    let circleRadius = null
    let waypoints = null

    // 优先级1: 解析 airspacePoints（任务自定义的空域数据）
    if (plan.airspacePoints) {
      try {
        const ap = typeof plan.airspacePoints === 'string' ? JSON.parse(plan.airspacePoints) : plan.airspacePoints
        console.log('解析airspacePoints:', ap)

        // 检查是否为圆形
        if (ap.type === 'CIRCLE' && ap.center && ap.radius) {
          console.log('airspacePoints为圆形，中心:', ap.center, '半径:', ap.radius)
          airspaceType = '圆形空域'
          airspaceName = ap.name || '圆形空域'
          shape = 'CIRCLE'
          circleCenter = { lat: ap.center.lat, lng: ap.center.lng }
          circleRadius = ap.radius
          coordinates = generateCircleCoordinates(ap.center.lat, ap.center.lng, ap.radius)
          maxAltitude = ap.altitude || plan.altitude || 100
          minAltitude = 0
          console.log('生成圆形坐标点数量:', coordinates.length)
        }
        // 检查是否为航线
        else if (ap.type === 'ROUTE' && Array.isArray(ap.waypoints) && ap.waypoints.length > 0) {
          console.log('airspacePoints为航线，航点数:', ap.waypoints.length)
          airspaceType = '航线空域'
          airspaceName = ap.name || '航线空域'
          shape = 'ROUTE'
          waypoints = ap.waypoints
          coordinates = ap.waypoints.map(p => ({ lat: p.lat, lng: p.lng }))
          console.log('解析航线坐标点数量:', coordinates.length)
        }
        // 检查是否直接就是坐标数组
        else if (Array.isArray(ap) && ap.length > 0 && ap[0].lat !== undefined) {
          console.log('airspacePoints为坐标数组，点数:', ap.length)
          if (ap.length === 1) {
            airspaceType = '单点空域'
            shape = 'POINT'
          } else if (plan.airspaceShape === 'CIRCLE' || (ap.length > 3)) {
            // 如果是圆形或多边形
            if (plan.airspaceShape === 'CIRCLE' || plan.airspaceShape === 'POLYGON') {
              airspaceType = plan.airspaceShape === 'CIRCLE' ? '圆形空域' : '多边形空域'
              shape = plan.airspaceShape === 'CIRCLE' ? 'CIRCLE' : 'POLYGON'
            } else {
              airspaceType = '多边形空域'
              shape = 'POLYGON'
            }
          } else {
            airspaceType = '航线空域'
            shape = 'ROUTE'
            waypoints = ap
          }
          coordinates = ap.map(p => ({ lat: p.lat, lng: p.lng }))
          console.log('解析坐标数组数量:', coordinates.length)
        }
        // 检查 ap.waypoints
        else if (Array.isArray(ap.waypoints) && ap.waypoints.length > 0) {
          console.log('airspacePoints.waypoints为航线，航点数:', ap.waypoints.length)
          airspaceType = '航线空域'
          shape = 'ROUTE'
          waypoints = ap.waypoints
          coordinates = ap.waypoints.map(p => ({ lat: p.lat, lng: p.lng }))
          console.log('解析航线坐标点数量:', coordinates.length)
        }
      } catch (e) {
        console.error('解析airspacePoints失败:', e)
      }
    }

    // 优先级2: 如果airspacePoints没有有效数据，解析routeInfo
    if (coordinates.length === 0 && plan.routeInfo) {
      console.log('从routeInfo解析航线:', plan.routeInfo)
      try {
        const routeData = typeof plan.routeInfo === 'string' ? JSON.parse(plan.routeInfo) : plan.routeInfo
        if (Array.isArray(routeData.waypoints) && routeData.waypoints.length > 0) {
          coordinates = routeData.waypoints.map(p => ({ lat: p.lat, lng: p.lng }))
          airspaceType = '航线空域'
          shape = 'ROUTE'
          waypoints = routeData.waypoints
          console.log('解析到的坐标点数量:', coordinates.length)
        }
      } catch (e) {
        console.error('解析routeInfo失败:', e)
      }
    }

    // 优先级3: 如果还是没有数据，判断是否为圆形空域（通过airspaceLat/Lng/Radius）
    if (coordinates.length === 0 && plan.airspaceShape === 'CIRCLE' &&
        plan.airspaceLat && plan.airspaceLng && plan.airspaceRadius) {
      console.log('解析为圆形空域（通过lat/lng/radius），中心:', plan.airspaceLat, plan.airspaceLng, '半径:', plan.airspaceRadius)
      airspaceType = '圆形空域'
      shape = 'CIRCLE'
      circleCenter = { lat: plan.airspaceLat, lng: plan.airspaceLng }
      circleRadius = plan.airspaceRadius
      coordinates = generateCircleCoordinates(plan.airspaceLat, plan.airspaceLng, plan.airspaceRadius)
      console.log('生成的圆形坐标点数量:', coordinates.length)
    }

    // 优先级4: 如果还是没有数据，尝试使用预定义空域
    if (coordinates.length === 0 && plan.airspaceId) {
      console.log('使用预定义空域，ID:', plan.airspaceId)
      try {
        const res = await request.get(`/airspace/${plan.airspaceId}`)
        const airspace = res.data
        if (airspace) {
          airspaceName = airspace.airspaceName
          airspaceType = airspace.airspaceType
          minAltitude = airspace.minAltitude
          maxAltitude = airspace.maxAltitude
          coordinates = parseCoordinates(airspace.boundaryPolygon)
          // 预定义空域可能是圆形或多边形
          if (airspace.airspaceType === '圆形空域' || airspace.airspaceType === '点状空域') {
            shape = 'CIRCLE'
          } else {
            shape = 'POLYGON'
          }
          console.log('预定义空域数据:', airspaceName, airspaceType, '坐标点数:', coordinates.length)
        }
      } catch (e) {
        console.error('获取预定义空域失败:', e)
      }
    }

    // 最后，如果还是没有坐标数据，但有中心点，创建一个小圆
    if (coordinates.length === 0 && plan.airspaceLat && plan.airspaceLng) {
      console.log('只有中心点，创建小圆:', plan.airspaceLat, plan.airspaceLng)
      airspaceType = '点状空域'
      shape = 'CIRCLE'
      const radius = plan.airspaceRadius || 100
      circleCenter = { lat: plan.airspaceLat, lng: plan.airspaceLng }
      circleRadius = radius
      coordinates = generateCircleCoordinates(plan.airspaceLat, plan.airspaceLng, radius)
      console.log('生成的点状空域坐标点数量:', coordinates.length)
    }

    console.log('最终结果:', airspaceName, airspaceType, '形状:', shape, '坐标点数:', coordinates.length)

    if (coordinates.length > 0) {
      airspaceData.value = {
        airspaceName,
        airspaceType,
        minAltitude,
        maxAltitude,
        coordinates,
        shape,
        circleCenter,
        circleRadius,
        waypoints
      }
      console.log('最终airspaceData:', airspaceData.value)
    } else {
      console.warn('无法解析空域数据')
    }
  } catch (e) {
    console.error('加载空域数据失败:', e)
    console.error('错误堆栈:', e.stack)
  }
}

const parseCoordinates = (coordsStr) => {
  if (!coordsStr) return []
  try {
    const parsed = JSON.parse(coordsStr)

    // 支持 GeoJSON Polygon 格式：{"type":"Polygon","coordinates":[[[lng,lat],...]]}
    if (parsed.type === 'Polygon' && Array.isArray(parsed.coordinates)) {
      const coords = parsed.coordinates[0] // 取外环
      if (Array.isArray(coords)) {
        return coords.map(p => ({
          lat: Array.isArray(p) ? (p[1] || 0) : 0,
          lng: Array.isArray(p) ? (p[0] || 0) : 0
        })).filter(c => c.lat !== 0 && c.lng !== 0)
      }
    }

    // 支持旧格式： [{"lat":22.540, "lng":114.055}, ...]
    if (Array.isArray(parsed)) {
      return parsed.map(p => ({
        lat: p.lat || (Array.isArray(p) ? p[1] : 0) || 0,
        lng: p.lng || (Array.isArray(p) ? p[0] : 0) || 0
      })).filter(c => c.lat !== 0 && c.lng !== 0)
    }

    return []
  } catch (e) {
    const parts = coordsStr.split(';')
    return parts.map(p => {
      const [lng, lat] = p.split(',').map(Number)
      return { lat: lat || 0, lng: lng || 0 }
    }).filter(c => c.lat !== 0 && c.lng !== 0)
  }
}

// 生成圆形空域的坐标点
const generateCircleCoordinates = (centerLat, centerLng, radius, points = 32) => {
  if (!centerLat || !centerLng || !radius) return []
  
  const coordinates = []
  const earthRadius = 6371000 // 地球半径（米）
  const latRad = (centerLat * Math.PI) / 180
  const lngRad = (centerLng * Math.PI) / 180
  
  for (let i = 0; i < points; i++) {
    const angle = (i / points) * 2 * Math.PI
    const latOffset = (radius / earthRadius) * (180 / Math.PI) * Math.cos(angle)
    const lngOffset = (radius / earthRadius) * (180 / Math.PI) * Math.sin(angle) / Math.cos(latRad)
    
    coordinates.push({
      lat: centerLat + latOffset,
      lng: centerLng + lngOffset
    })
  }
  
  return coordinates
}

// 从 routeInfo 中解析航点坐标
const parseRouteInfoCoordinates = (routeInfo) => {
  if (!routeInfo) {
    console.warn('routeInfo为空')
    return []
  }

  try {
    const routeData = typeof routeInfo === 'string' ? JSON.parse(routeInfo) : routeInfo
    console.log('解析routeInfo数据:', routeData)

    // 尝试从waypoints字段获取
    if (Array.isArray(routeData?.waypoints) && routeData.waypoints.length > 0) {
      const coords = routeData.waypoints.map(p => ({
        lat: p.lat || p.latitude || p[1] || 0,
        lng: p.lng || p.longitude || p[0] || 0
      })).filter(c => c.lat !== 0 && c.lng !== 0)
      console.log('从waypoints解析到', coords.length, '个坐标点')
      return coords
    }

    // 尝试从points字段获取
    if (Array.isArray(routeData?.points) && routeData.points.length > 0) {
      const coords = routeData.points.map(p => ({
        lat: p.lat || p.latitude || p[1] || 0,
        lng: p.lng || p.longitude || p[0] || 0
      })).filter(c => c.lat !== 0 && c.lng !== 0)
      console.log('从points解析到', coords.length, '个坐标点')
      return coords
    }

    // 尝试从route字段获取
    if (Array.isArray(routeData?.route) && routeData.route.length > 0) {
      const coords = routeData.route.map(p => ({
        lat: p.lat || p.latitude || p[1] || 0,
        lng: p.lng || p.longitude || p[0] || 0
      })).filter(c => c.lat !== 0 && c.lng !== 0)
      console.log('从route解析到', coords.length, '个坐标点')
      return coords
    }

    // 如果 waypoints/points/route 不存在，尝试直接解析为数组
    if (Array.isArray(routeData) && routeData.length > 0) {
      const coords = routeData.map(p => ({
        lat: p.lat || p.latitude || p[1] || 0,
        lng: p.lng || p.longitude || p[0] || 0
      })).filter(c => c.lat !== 0 && c.lng !== 0)
      console.log('直接解析数组到', coords.length, '个坐标点')
      return coords
    }

    console.warn('未能从routeInfo解析出有效的坐标点')
    return []
  } catch (e) {
    console.error('解析航线坐标失败:', e, 'routeInfo:', routeInfo)
    return []
  }
}

onMounted(() => {
  // 从URL参数读取初始tab和status
  const tabParam = route.query.tab
  const statusParam = route.query.status
  if (tabParam && ['plan', 'aircraft'].includes(tabParam)) {
    activeTab.value = tabParam
  }
  if (statusParam && ['pending', 'approved', 'rejected', 'all'].includes(statusParam)) {
    currentStatusFilter.value = statusParam
  }
  loadData()
  updatePendingCounts()
})
</script>

<style scoped>
.admin-approvals-container {
  padding: 24px 32px;
  background-color: #f8fafc;
  min-height: 100vh;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
}

/* Header */
.header-section {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 32px;
}
.page-title {
  font-size: 28px;
  font-weight: 700;
  color: #1e293b;
  margin: 0 0 8px 0;
  letter-spacing: -0.5px;
}
.page-subtitle {
  font-size: 14px;
  color: #64748b;
  margin: 0;
}
.action-btn {
  height: 40px;
  border-radius: 8px;
  font-weight: 500;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
  background-color: #722ed1;
  border-color: #722ed1;
  color: #ffffff;
}

.action-btn:hover {
  background-color: #531dab;
  border-color: #531dab;
}

/* Stats Grid */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 24px;
  margin-bottom: 32px;
}
.stat-card {
  background: white;
  border-radius: 12px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05), 0 2px 4px -1px rgba(0, 0, 0, 0.03);
  transition: transform 0.2s;
  border: 1px solid #e2e8f0;
}
.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.08);
}
.stat-icon-wrapper {
  width: 48px;
  height: 48px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
}
.pending .stat-icon-wrapper { background: #fff7ed; color: #ea580c; }
.approved .stat-icon-wrapper { background: #f0fdf4; color: #16a34a; }
.rejected .stat-icon-wrapper { background: #fef2f2; color: #dc2626; }
.efficiency .stat-icon-wrapper { background: #eff6ff; color: #2563eb; }

.stat-info {
  display: flex;
  flex-direction: column;
}
.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: #0f172a;
  line-height: 1.2;
}
.stat-label {
  font-size: 13px;
  color: #64748b;
  font-weight: 500;
}

/* Main Content */
.main-content {
  background: white;
  border-radius: 16px;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05);
  border: 1px solid #e2e8f0;
  overflow: hidden;
}

/* Toolbar */
.toolbar-section {
  padding: 20px 24px;
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.custom-tabs {
  display: flex;
  gap: 8px;
  background: #f1f5f9;
  padding: 4px;
  border-radius: 8px;
}
.tab-item {
  padding: 8px 32px;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  color: #64748b;
  cursor: pointer;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}
.tab-item.active {
  background: white;
  color: #0f172a;
  box-shadow: 0 1px 2px rgba(0,0,0,0.05);
}
.tab-badge {
  background: #ef4444;
  color: white;
  font-size: 11px;
  padding: 0 6px;
  border-radius: 10px;
  height: 16px;
  line-height: 16px;
}
.filter-controls {
  display: flex;
  gap: 12px;
  align-items: center;
}
.custom-select {
  width: 140px;
}

/* Table */
.data-table-wrapper {
  padding: 0;
}
.info-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.info-main {
  font-weight: 600;
  color: #1e293b;
  font-size: 14px;
}
.info-sub {
  display: flex;
  align-items: center;
  gap: 8px;
}
.mono-id {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 12px;
  color: #94a3b8;
}
.mini-tag {
  height: 18px;
  padding: 0 4px;
  font-size: 10px;
}

.applicant-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}
.applicant-avatar {
  width: 32px;
  height: 32px;
  background: #e2e8f0;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  color: #64748b;
  font-size: 14px;
}
.applicant-info {
  display: flex;
  flex-direction: column;
}
.app-name {
  font-size: 14px;
  color: #334155;
  font-weight: 500;
}
.app-type {
  font-size: 12px;
  color: #94a3b8;
}

.time-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #64748b;
  font-size: 13px;
  font-family: 'JetBrains Mono', Consolas, monospace;
}

.status-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}
.status-indicator {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.status-warning { background: #f59e0b; box-shadow: 0 0 0 2px #fef3c7; }
.status-success { background: #10b981; box-shadow: 0 0 0 2px #d1fae5; }
.status-danger { background: #ef4444; box-shadow: 0 0 0 2px #fee2e2; }
.status-info { background: #94a3b8; box-shadow: 0 0 0 2px #e2e8f0; }
.status-text {
  font-size: 13px;
  font-weight: 500;
  color: #334155;
}

.action-link {
  font-weight: 500;
}
.pagination-footer {
  padding: 16px 24px;
  display: flex;
  justify-content: flex-end;
  border-top: 1px solid #e2e8f0;
}

/* Dialog Styles */
.custom-dialog :deep(.el-dialog__body) {
  padding: 0;
}
.custom-dialog :deep(.el-dialog__header) {
  margin-right: 0;
  padding: 20px 24px;
  border-bottom: 1px solid #e2e8f0;
}
.custom-dialog :deep(.el-dialog__footer) {
  padding: 16px 24px;
  border-top: 1px solid #e2e8f0;
}

.approval-layout {
  display: flex;
  gap: 0;
  height: 600px;
  background: #f8fafc;
}
.layout-left, .layout-center, .layout-right {
  padding: 24px;
  overflow-y: auto;
}
.layout-left {
  flex: 1.1;
  background: white;
  border-right: 1px solid #e2e8f0;
}
.layout-center {
  flex: 1.3;
  display: flex;
  flex-direction: column;
}
.layout-right {
  flex: 1;
  background: white;
  border-left: 1px solid #e2e8f0;
}

.panel-title {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  margin: 0 0 20px 0;
  display: flex;
  align-items: center;
}

.detail-card {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.detail-row {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  border-bottom: 1px dashed #e2e8f0;
  padding-bottom: 12px;
}
.detail-row:last-child {
  border-bottom: none;
}
.detail-label {
  color: #64748b;
  font-size: 13px;
  min-width: 80px;
}
.detail-value {
  color: #1e293b;
  font-size: 14px;
  font-weight: 500;
  text-align: right;
  flex: 1;
}
.detail-value.mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
  color: #475569;
}
.detail-value.highlight {
  color: #2563eb;
  font-weight: 600;
}
.time-range {
  display: flex;
  align-items: center;
  gap: 6px;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 13px;
  white-space: nowrap;
}
.time-item {
  color: #334155;
}
.separator {
  color: #94a3b8;
  font-size: 12px;
}

.description-box {
  background: #f1f5f9;
  padding: 16px;
  border-radius: 8px;
  margin-top: 24px;
}
.box-label {
  font-size: 12px;
  font-weight: 600;
  color: #64748b;
  margin-bottom: 8px;
  text-transform: uppercase;
}
.box-content {
  font-size: 14px;
  color: #334155;
  line-height: 1.6;
}

/* Map */
.map-wrapper {
  flex: 1;
  background: #e2e8f0;
  border-radius: 12px;
  overflow: hidden;
  position: relative;
  box-shadow: inset 0 2px 4px rgba(0,0,0,0.05);
}
.detail-map {
  width: 100%;
  height: 100%;
}
.map-overlay-info {
  position: absolute;
  top: 16px;
  left: 16px;
  background: rgba(255, 255, 255, 0.95);
  padding: 12px;
  border-radius: 8px;
  box-shadow: 0 4px 6px rgba(0,0,0,0.05);
  z-index: 999;
  backdrop-filter: blur(4px);
  min-width: 180px;
}
.info-item {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
  font-size: 12px;
  color: #334155;
}
.info-item .label {
  color: #94a3b8;
  margin-right: 12px;
}

/* 自定义地图标记样式 */
:deep(.route-marker-start),
:deep(.route-marker-end),
:deep(.waypoint-marker),
:deep(.center-marker),
:deep(.airspace-label),
:deep(.altitude-label),
:deep(.approved-task-marker) {
  pointer-events: none;
}

:deep(.point-label) {
  pointer-events: none;
}

:deep(.map-legend) {
  pointer-events: none;
}

:deep(.map-legend > div) {
  pointer-events: auto;
}

/* Auto Judge */
.auto-judge-card {
  display: flex;
  flex-direction: column;
  background: white;
  border-radius: 8px;
  border: 2px solid #e2e8f0;
  transition: all 0.3s;
  height: 100%;
  overflow: hidden;
}

.auto-judge-card.reject-suggestion {
  background: linear-gradient(135deg, #fff5f5 0%, #ffffff 100%);
  border-color: #ffccc7;
  box-shadow: 0 4px 12px rgba(255, 77, 79, 0.15);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #e2e8f0;
  transition: all 0.3s;
}

.auto-judge-card.reject-suggestion .card-header {
  border-bottom-color: #ffccc7;
  background: linear-gradient(90deg, rgba(255, 77, 79, 0.05) 0%, transparent 100%);
  margin: -12px -12px 24px -12px;
  padding: 12px;
  border-radius: 8px 8px 0 0;
}

.auto-judge-card.reject-suggestion .card-header .title {
  color: #dc2626;
}

.compliance-circle {
  display: flex;
  justify-content: center;
  margin-bottom: 24px;
  transition: all 0.3s;
  flex-shrink: 0;
}

.compliance-circle.warning {
  transform: scale(1.1);
}

.compliance-circle.danger {
  transform: scale(1.15);
  filter: drop-shadow(0 4px 8px rgba(255, 77, 79, 0.3));
}

.percentage-value {
  font-size: 24px;
  font-weight: 700;
  color: #0f172a;
  transition: color 0.3s;
}

.percentage-value.warning {
  color: #faad14;
  animation: pulse 2s infinite;
}

.percentage-value.danger {
  color: #ff4d4f;
  text-shadow: 0 2px 4px rgba(255, 77, 79, 0.2);
  animation: pulse 1.5s infinite;
}

@keyframes pulse {
  0%, 100% {
    opacity: 1;
    transform: scale(1);
  }
  50% {
    opacity: 0.8;
    transform: scale(1.05);
  }
}

.percentage-label {
  font-size: 12px;
  color: #64748b;
  transition: color 0.3s;
}

.compliance-circle.warning .percentage-label,
.compliance-circle.danger .percentage-label {
  color: #dc2626;
  font-weight: 600;
}

.rule-check-list {
  flex: 1;
  overflow-y: auto;
  padding-right: 8px;
  max-height: 280px;
}

.check-item {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  padding: 12px;
  background: #f8fafc;
  border-radius: 8px;
  transition: all 0.2s;
  border: 1px solid transparent;
}

.check-item:hover {
  background: #f1f5f9;
}

.check-item.danger {
  background: #fff2f0;
  border-color: #ffccc7;
}

.check-item.danger:hover {
  background: #ffece8;
  box-shadow: 0 2px 8px rgba(255, 77, 79, 0.2);
}

.check-item.warning {
  background: #fffbe6;
  border-color: #ffe58f;
}

.check-item.warning:hover {
  background: #fff7cc;
}

.check-item.success {
  background: #f0fdf4;
  border-color: #bbf7d0;
}

.check-item.success:hover {
  background: #dcfce7;
}

.check-item.disabled {
  background: #f8fafc;
  border-color: #e2e8f0;
  opacity: 0.7;
}

.check-item.disabled:hover {
  background: #f1f5f9;
}

.check-icon-wrapper {
  font-size: 18px;
  display: flex;
  align-items: flex-start;
  padding-top: 2px;
}
.success-icon { color: #10b981; }
.danger-icon { color: #ef4444; }
.disabled-icon { color: #94a3b8; }
.rule-text {
  font-size: 13px;
  color: #475569;
  line-height: 1.5;
}

.not-executed-reason {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 4px;
  font-weight: 500;
}

/* Footer */
.dialog-footer-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

/* Scrollbar */
.custom-scrollbar::-webkit-scrollbar {
  width: 6px;
}
.custom-scrollbar::-webkit-scrollbar-track {
  background: transparent;
}
.custom-scrollbar::-webkit-scrollbar-thumb {
  background-color: #cbd5e1;
  border-radius: 3px;
}

/* Aircraft Detail */
.two-col .layout-main {
  flex: 2;
  background: white;
  border-right: 1px solid #e2e8f0;
  padding: 24px;
  overflow-y: auto;
}
.two-col .layout-right {
  flex: 1;
  background: white;
  padding: 24px;
  overflow-y: auto;
  border-left: 1px solid #e2e8f0;
}
.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
}
.detail-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.detail-item .label {
  font-size: 12px;
  color: #94a3b8;
}
.detail-item .value {
  font-size: 14px;
  font-weight: 500;
  color: #1e293b;
}
.sub-title {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
  margin: 24px 0 16px 0;
}
.aircraft-img {
  width: 100%;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  background: #f8fafc;
}

.no-image {
  width: 100%;
  height: 300px;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  background: #f8fafc;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  font-size: 14px;
}

</style>

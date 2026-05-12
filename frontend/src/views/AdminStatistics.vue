<template>
  <div class="admin-statistics">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2 class="page-title">数据统计中心</h2>
      <div class="header-buttons">
        <el-button :icon="RefreshIcon" @click="fetchData" :loading="loading" class="refresh-btn">刷新数据</el-button>
        <el-button type="primary" @click="openExportDialog">
          <el-icon><Download /></el-icon> 导出数据
        </el-button>
      </div>
    </div>

    <!-- ===== 概览卡片 ===== -->
    <el-row :gutter="16">
      <el-col :xs="12" :sm="6" v-for="card in overviewCards" :key="card.key">
        <el-card shadow="hover" class="stat-card" :style="{ borderTop: `3px solid ${card.color}` }">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-value" :style="{ color: card.color }">{{ card.value }}</div>
          <div class="stat-sub">{{ card.sub }}</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- ===== 任务分析 ===== -->
    <div class="section-title">任务分析</div>
    <el-row :gutter="16">
      <el-col :xs="24" :sm="8">
        <el-card shadow="hover"><template #header><span class="card-title">任务状态分布</span></template>
          <div ref="taskStatusChart" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card shadow="hover"><template #header><span class="card-title">任务类型分布</span></template>
          <div ref="taskTypeChart" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card shadow="hover"><template #header><span class="card-title">飞行器类型分布</span></template>
          <div ref="aircraftTypeChart" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- ===== 飞行数据趋势 ===== -->
    <div class="section-title">飞行数据趋势（近7天）</div>
    <el-card shadow="hover">
      <div ref="flightTrendChart" style="height: 350px;"></div>
    </el-card>

    <!-- ===== 安全与用户 ===== -->
    <div class="section-title">安全监管与用户空域</div>
    <el-row :gutter="16">
      <el-col :xs="24" :sm="12">
        <el-card shadow="hover"><template #header><span class="card-title">违规类型分布</span></template>
          <div ref="violationTypeChart" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12">
        <el-card shadow="hover"><template #header><span class="card-title">用户与空域分布</span></template>
          <div ref="userAirspaceChart" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- ===== 综合趋势 ===== -->
    <div class="section-title">综合趋势（近7天）</div>
    <el-card shadow="hover">
      <div ref="comprehensiveTrendChart" style="height: 350px;"></div>
    </el-card>

    <!-- 导出数据配置弹窗 -->
    <el-dialog
      v-model="exportDialogVisible"
      title="导出数据配置"
      width="600px"
      class="export-dialog"
    >
      <el-form :model="exportForm" label-width="100px">
        <el-form-item label="时间范围">
          <el-radio-group v-model="exportForm.timeRange">
            <el-radio label="all">全部</el-radio>
            <el-radio label="today">今天</el-radio>
            <el-radio label="week">最近7天</el-radio>
            <el-radio label="month">最近30天</el-radio>
            <el-radio label="custom">自定义</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="exportForm.timeRange === 'custom'" label="自定义时间">
          <el-date-picker
            v-model="exportForm.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="数据类型">
          <el-checkbox-group v-model="exportForm.dataTypes">
            <el-checkbox label="tasks">任务数据</el-checkbox>
            <el-checkbox label="aircraft">飞行器数据</el-checkbox>
            <el-checkbox label="flights">飞行数据</el-checkbox>
            <el-checkbox label="violations">违规记录</el-checkbox>
            <el-checkbox label="warnings">预警记录</el-checkbox>
            <el-checkbox label="airspace">空域数据</el-checkbox>
            <el-checkbox label="users">用户数据</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="文件格式">
          <el-radio-group v-model="exportForm.format">
            <el-radio label="excel">Excel</el-radio>
            <el-radio label="csv">CSV</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="exportDialogVisible = false">取消</el-button>
          <el-button type="default" @click="handlePreview" :loading="previewing">
            <el-icon><View /></el-icon> 预览数据
          </el-button>
          <el-button type="primary" @click="handleExport" :loading="exporting">
            <el-icon><Download /></el-icon> 开始导出
          </el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 数据预览弹窗 -->
    <el-dialog
      v-model="previewDialogVisible"
      title="数据预览 - 选择要导出的记录"
      width="90%"
      top="5vh"
      class="preview-dialog"
    >
      <div class="preview-content">
        <!-- 数据类型标签页 -->
        <el-tabs v-model="activePreviewTab" type="border-card" class="preview-tabs">
          <el-tab-pane v-if="previewData.tasks" label="任务数据" name="tasks">
            <div class="table-operations">
              <el-button size="small" @click="selectAllInTab('tasks')">全选</el-button>
              <el-button size="small" @click="unselectAllInTab('tasks')">取消全选</el-button>
              <span class="selected-count">已选择: {{ selectedIds.tasks.size }} / {{ previewData.tasks.length }} 条</span>
            </div>
            <el-table
              ref="tasksTableRef"
              :data="previewData.tasks"
              :row-key="row => row.id"
              max-height="400"
              @selection-change="handleSelectionChange($event, 'tasks')"
              style="width: 100%"
            >
              <el-table-column type="selection" width="55" :reserve-selection="true" />
              <el-table-column prop="id" label="ID" width="80" />
              <el-table-column prop="taskNo" label="任务编号" width="150" />
              <el-table-column prop="taskName" label="任务名称" width="150" />
              <el-table-column prop="taskType" label="任务类型" width="120" />
              <el-table-column prop="status" label="状态" width="100" />
              <el-table-column prop="createTime" label="创建时间" width="180" />
            </el-table>
          </el-tab-pane>

          <el-tab-pane v-if="previewData.aircraft" label="飞行器数据" name="aircraft">
            <div class="table-operations">
              <el-button size="small" @click="selectAllInTab('aircraft')">全选</el-button>
              <el-button size="small" @click="unselectAllInTab('aircraft')">取消全选</el-button>
              <span class="selected-count">已选择: {{ selectedIds.aircraft.size }} / {{ previewData.aircraft.length }} 条</span>
            </div>
            <el-table
              ref="aircraftTableRef"
              :data="previewData.aircraft"
              :row-key="row => row.id"
              max-height="400"
              @selection-change="handleSelectionChange($event, 'aircraft')"
              style="width: 100%"
            >
              <el-table-column type="selection" width="55" :reserve-selection="true" />
              <el-table-column prop="id" label="ID" width="80" />
              <el-table-column prop="aircraftName" label="名称" width="150" />
              <el-table-column prop="aircraftNo" label="型号" width="150" />
              <el-table-column prop="aircraftType" label="类型" width="120" />
              <el-table-column prop="status" label="状态" width="80" />
              <el-table-column prop="createTime" label="注册时间" width="180" />
            </el-table>
          </el-tab-pane>

          <el-tab-pane v-if="previewData.flights" label="飞行数据" name="flights">
            <div class="table-operations">
              <el-button size="small" @click="selectAllInTab('flights')">全选</el-button>
              <el-button size="small" @click="unselectAllInTab('flights')">取消全选</el-button>
              <span class="selected-count">已选择: {{ selectedIds.flights.size }} / {{ previewData.flights.length }} 条</span>
            </div>
            <el-table
              ref="flightsTableRef"
              :data="previewData.flights"
              :row-key="row => row.id"
              max-height="400"
              @selection-change="handleSelectionChange($event, 'flights')"
              style="width: 100%"
            >
              <el-table-column type="selection" width="55" :reserve-selection="true" />
              <el-table-column prop="id" label="ID" width="80" />
              <el-table-column prop="taskId" label="任务ID" width="100" />
              <el-table-column prop="startTime" label="起飞时间" width="180" />
              <el-table-column prop="endTime" label="降落时间" width="180" />
              <el-table-column prop="flightDuration" label="时长(秒)" width="100" />
              <el-table-column prop="status" label="状态" width="100" />
            </el-table>
          </el-tab-pane>

          <el-tab-pane v-if="previewData.violations" label="违规记录" name="violations">
            <div class="table-operations">
              <el-button size="small" @click="selectAllInTab('violations')">全选</el-button>
              <el-button size="small" @click="unselectAllInTab('violations')">取消全选</el-button>
              <span class="selected-count">已选择: {{ selectedIds.violations.size }} / {{ previewData.violations.length }} 条</span>
            </div>
            <el-table
              ref="violationsTableRef"
              :data="previewData.violations"
              :row-key="row => row.id"
              max-height="400"
              @selection-change="handleSelectionChange($event, 'violations')"
              style="width: 100%"
            >
              <el-table-column type="selection" width="55" :reserve-selection="true" />
              <el-table-column prop="id" label="ID" width="80" />
              <el-table-column prop="violationType" label="违规类型" width="150" />
              <el-table-column prop="severity" label="严重程度" width="100" />
              <el-table-column prop="violationTime" label="违规时间" width="180" />
              <el-table-column prop="status" label="状态" width="100" />
            </el-table>
          </el-tab-pane>

          <el-tab-pane v-if="previewData.warnings" label="预警记录" name="warnings">
            <div class="table-operations">
              <el-button size="small" @click="selectAllInTab('warnings')">全选</el-button>
              <el-button size="small" @click="unselectAllInTab('warnings')">取消全选</el-button>
              <span class="selected-count">已选择: {{ selectedIds.warnings.size }} / {{ previewData.warnings.length }} 条</span>
            </div>
            <el-table
              ref="warningsTableRef"
              :data="previewData.warnings"
              :row-key="row => row.id"
              max-height="400"
              @selection-change="handleSelectionChange($event, 'warnings')"
              style="width: 100%"
            >
              <el-table-column type="selection" width="55" :reserve-selection="true" />
              <el-table-column prop="id" label="ID" width="80" />
              <el-table-column prop="warningType" label="预警类型" width="150" />
              <el-table-column prop="warningLevel" label="预警级别" width="100" />
              <el-table-column prop="createTime" label="预警时间" width="180" />
              <el-table-column prop="status" label="状态" width="100" />
            </el-table>
          </el-tab-pane>

          <el-tab-pane v-if="previewData.airspace" label="空域数据" name="airspace">
            <div class="table-operations">
              <el-button size="small" @click="selectAllInTab('airspace')">全选</el-button>
              <el-button size="small" @click="unselectAllInTab('airspace')">取消全选</el-button>
              <span class="selected-count">已选择: {{ selectedIds.airspace.size }} / {{ previewData.airspace.length }} 条</span>
            </div>
            <el-table
              ref="airspaceTableRef"
              :data="previewData.airspace"
              :row-key="row => row.id"
              max-height="400"
              @selection-change="handleSelectionChange($event, 'airspace')"
              style="width: 100%"
            >
              <el-table-column type="selection" width="55" :reserve-selection="true" />
              <el-table-column prop="id" label="ID" width="80" />
              <el-table-column prop="airspaceName" label="空域名称" width="150" />
              <el-table-column prop="airspaceType" label="空域类型" width="120" />
              <el-table-column prop="shapeType" label="形状类型" width="100" />
              <el-table-column prop="status" label="状态" width="80" />
            </el-table>
          </el-tab-pane>

          <el-tab-pane v-if="previewData.users" label="用户数据" name="users">
            <div class="table-operations">
              <el-button size="small" @click="selectAllInTab('users')">全选</el-button>
              <el-button size="small" @click="unselectAllInTab('users')">取消全选</el-button>
              <span class="selected-count">已选择: {{ selectedIds.users.size }} / {{ previewData.users.length }} 条</span>
            </div>
            <el-table
              ref="usersTableRef"
              :data="previewData.users"
              :row-key="row => row.id"
              max-height="400"
              @selection-change="handleSelectionChange($event, 'users')"
              style="width: 100%"
            >
              <el-table-column type="selection" width="55" :reserve-selection="true" />
              <el-table-column prop="id" label="ID" width="80" />
              <el-table-column prop="username" label="用户名" width="150" />
              <el-table-column prop="realName" label="真实姓名" width="150" />
              <el-table-column prop="userType" label="用户类型" width="100" />
              <el-table-column prop="email" label="邮箱" width="200" />
              <el-table-column prop="status" label="状态" width="80" />
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="previewDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleExportSelected" :loading="exporting">
            <el-icon><Download /></el-icon> 导出选中数据
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick, shallowRef, markRaw } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { statisticsApi } from '@/api'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'
import { Refresh as RefreshIcon, Download, View } from '@element-plus/icons-vue'

const router = useRouter()
const loading = ref(false)
const exporting = ref(false)
const previewing = ref(false)
const exportDialogVisible = ref(false)
const previewDialogVisible = ref(false)
const activePreviewTab = ref('')

// 表格引用
const tasksTableRef = ref(null)
const aircraftTableRef = ref(null)
const flightsTableRef = ref(null)
const violationsTableRef = ref(null)
const warningsTableRef = ref(null)
const airspaceTableRef = ref(null)
const usersTableRef = ref(null)

// 预览数据
const previewData = reactive({
  tasks: null, aircraft: null, flights: null,
  violations: null, warnings: null, airspace: null, users: null
})

// 选中的ID集合
const selectedIds = reactive({
  tasks: new Set(),
  aircraft: new Set(),
  flights: new Set(),
  violations: new Set(),
  warnings: new Set(),
  airspace: new Set(),
  users: new Set()
})

// 表格选中数据
const tableSelections = reactive({
  tasks: [],
  aircraft: [],
  flights: [],
  violations: [],
  warnings: [],
  airspace: [],
  users: []
})

const data = reactive({
  tasks: {}, aircraft: {}, flights: {}, users: {},
  airspace: {}, violations: {}, warnings: {}, risks: {},
  recentLogs: []
})

const chartInstances = []

const COLORS = ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#9B59B6', '#00BCD4', '#1ABC9C', '#606266', '#FF6B6B', '#4ECDC4']

// 标签映射
const taskTypeMap = { PERSONAL: '个人飞行', MANNED: '载人飞行', AGRICULTURE: '农林植保', TRANSPORT: '物流运输' }
const taskStatusMap = { PENDING: '待执行', EXECUTING: '执行中', COMPLETED: '已完成', CANCELLED: '已取消' }
const approvalStatusMap = { PENDING: '待审批', APPROVED: '已批准', REJECTED: '已拒绝' }
const aircraftStatusMap = { 0: '故障', 1: '正常', 2: '飞行中', 3: '维修中' }
const violationTypeMap = { ROUTE_DEVIATION: '航线偏离', ALTITUDE_EXCEED: '高度超限', UNREGISTERED: '未注册飞行器', AIRSPACE_INTRUSION: '空域入侵', NO_APPROVAL: '未审批飞行', BLACK_FLY: '黑飞', INFO_INCOMPLETE: '定位信息不全', UNAUTHORIZED_TAKEOFF: '非法起飞', NO_FLY_ZONE_VIOLATION: '闯入禁飞区', HIGH_SPEED_VIOLATION: '超速飞行', ALTITUDE_VIOLATION: '高度违规', GEOFENCE_BREACH: '地理围栏偏航', OTHER: '其他' }
const violationSeverityMap = { MINOR: '轻微', MODERATE: '中等', MAJOR: '严重', CRITICAL: '危急' }
const warningTypeMap = { NO_FLY_ZONE: '进入禁飞区', NO_FLY_ZONE_VIOLATION: '闯入禁飞区', UNREGISTERED: '未知飞行器', UNAUTHORIZED: '违法起飞', WEATHER: '恶劣天气', TRAFFIC_DENSITY: '飞行器过多', PROXIMITY: '距离过近', HIGH_SPEED: '超速飞行', ALTITUDE_VIOLATION: '高度违规', GEOFENCE_BREACH: '地理围栏偏航' }
const warningLevelMap = { LOW: '低', MEDIUM: '中', HIGH: '高', CRITICAL: '危急' }
const warningStatusMap = { ACTIVE: '活跃', HANDLING: '处理中', RESOLVED: '已解决', IGNORED: '已忽略' }
const airspaceTypeMap = { OPEN: '开放区', RESTRICTED: '限制区', CONTROLLED: '管制区', PROHIBITED: '禁飞区' }
const riskTypeMap = { NO_FLY: '禁飞', CONFLICT: '冲突', WEATHER: '天气', TRAFFIC: '拥堵' }
const riskLevelMap = { LOW: '低', MEDIUM: '中', HIGH: '高', CRITICAL: '紧急' }

function mapLabels(obj, labelMap) {
  const result = []
  for (const [k, v] of Object.entries(obj)) {
    result.push({ name: labelMap[k] || k, value: v })
  }
  return result
}

function mapKeys(obj, labelMap) {
  const result = {}
  for (const [k, v] of Object.entries(obj)) {
    result[labelMap[k] || k] = v
  }
  return result
}

// 概览卡片
const overviewCards = computed(() => [
  { key: 'tasks', label: '总任务数', color: '#409EFF', value: data.tasks.total || 0, sub: `今日 +${data.tasks.today || 0} | 完成率 ${data.tasks.completionRate || 0}%` },
  { key: 'users', label: '总用户数', color: '#67C23A', value: data.users.total || 0, sub: `个人 ${data.users.individual || 0} | 企业 ${data.users.enterprise || 0}` },
  { key: 'aircraft', label: '注册飞行器', color: '#E6A23C', value: data.aircraft.total || 0, sub: `已审批 ${data.aircraft.approved || 0} | 正常 ${data.aircraft.normal || 0}` },
  { key: 'flights', label: '飞行总时长', color: '#00BCD4', value: formatDuration(data.flights.totalDuration), sub: `总里程 ${(data.flights.totalDistance || 0).toFixed(1)} km` },
  { key: 'violations', label: '违规记录', color: '#F56C6C', value: data.violations.total || 0, sub: `待处理 ${data.violations.pending || 0} | 黑飞 ${data.violations.blackFly || 0}` },
  { key: 'warnings', label: '自动预警', color: '#9B59B6', value: data.warnings.total || 0, sub: `活跃 ${data.warnings.active || 0} | 处理中 ${data.warnings.handling || 0}` },
  { key: 'airspace', label: '空域总数', color: '#1ABC9C', value: data.airspace.total || 0, sub: getAirspaceSub() },
  { key: 'risks', label: '风险预警', color: '#606266', value: data.risks.total || 0, sub: `待确认 ${data.risks.pending || 0} | 已确认 ${data.risks.confirmed || 0}` },
])

function getAirspaceSub() {
  const byType = data.airspace.byType || {}
  const parts = []
  for (const [k, v] of Object.entries(byType)) {
    if (airspaceTypeMap[k]) parts.push(`${airspaceTypeMap[k]} ${v}`)
  }
  return parts.length > 0 ? parts.join(' | ') : '暂无数据'
}

// 图表模板 refs
const taskStatusChart = ref(null)
const taskTypeChart = ref(null)
const aircraftTypeChart = ref(null)
const flightTrendChart = ref(null)
const violationTypeChart = ref(null)
const userAirspaceChart = ref(null)
const comprehensiveTrendChart = ref(null)

function initChart(domRef) {
  if (!domRef) return null
  const chart = echarts.init(domRef)
  chartInstances.push(chart)
  return chart
}

onMounted(async () => {
  await fetchData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  chartInstances.forEach(c => c.dispose())
  chartInstances.length = 0
  window.removeEventListener('resize', handleResize)
})

const handleResize = () => {
  chartInstances.forEach(c => c.resize())
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await statisticsApi.getOverview()
    const d = res.data || {}
    Object.assign(data, d)
    await nextTick()
    initAllCharts()
  } catch (error) {
    console.error('获取统计数据失败', error)
    ElMessage.error('获取统计数据失败')
  } finally {
    loading.value = false
  }
}

const exportForm = reactive({
  timeRange: 'all',
  dateRange: [],
  dataTypes: ['tasks', 'flights', 'violations'],
  format: 'excel'
})

const openExportDialog = () => {
  exportForm.timeRange = 'all'
  exportForm.dateRange = []
  exportForm.dataTypes = ['tasks', 'flights', 'violations']
  exportForm.format = 'excel'
  exportDialogVisible.value = true
}

const handlePreview = async () => {
  if (exportForm.dataTypes.length === 0) {
    return ElMessage.warning('请至少选择一种数据类型')
  }

  previewing.value = true
  try {
    let startDate = ''
    let endDate = ''

    if (exportForm.timeRange === 'today') {
      const today = new Date().toISOString().split('T')[0]
      startDate = today
      endDate = today
    } else if (exportForm.timeRange === 'week') {
      const end = new Date()
      const start = new Date()
      start.setDate(start.getDate() - 7)
      startDate = start.toISOString().split('T')[0]
      endDate = end.toISOString().split('T')[0]
    } else if (exportForm.timeRange === 'month') {
      const end = new Date()
      const start = new Date()
      start.setDate(start.getDate() - 30)
      startDate = start.toISOString().split('T')[0]
      endDate = end.toISOString().split('T')[0]
    } else if (exportForm.timeRange === 'custom') {
      if (!exportForm.dateRange || exportForm.dateRange.length !== 2) {
        return ElMessage.warning('请选择自定义时间范围')
      }
      startDate = exportForm.dateRange[0]
      endDate = exportForm.dateRange[1]
    }

    const result = await statisticsApi.getExportPreview(
      exportForm.dataTypes.join(','),
      startDate,
      endDate
    )

    if (result.code === 200) {
      // 重置预览数据
      previewData.tasks = null
      previewData.aircraft = null
      previewData.flights = null
      previewData.violations = null
      previewData.warnings = null
      previewData.airspace = null
      previewData.users = null

      // 重置选中ID集合
      selectedIds.tasks.clear()
      selectedIds.aircraft.clear()
      selectedIds.flights.clear()
      selectedIds.violations.clear()
      selectedIds.warnings.clear()
      selectedIds.airspace.clear()
      selectedIds.users.clear()

      // 填充预览数据
      if (result.data.tasks) {
        previewData.tasks = result.data.tasks
        activePreviewTab.value = 'tasks'
      }
      if (result.data.aircraft) {
        previewData.aircraft = result.data.aircraft
        if (!activePreviewTab.value) activePreviewTab.value = 'aircraft'
      }
      if (result.data.flights) {
        previewData.flights = result.data.flights
        if (!activePreviewTab.value) activePreviewTab.value = 'flights'
      }
      if (result.data.violations) {
        previewData.violations = result.data.violations
        if (!activePreviewTab.value) activePreviewTab.value = 'violations'
      }
      if (result.data.warnings) {
        previewData.warnings = result.data.warnings
        if (!activePreviewTab.value) activePreviewTab.value = 'warnings'
      }
      if (result.data.airspace) {
        previewData.airspace = result.data.airspace
        if (!activePreviewTab.value) activePreviewTab.value = 'airspace'
      }
      if (result.data.users) {
        previewData.users = result.data.users
        if (!activePreviewTab.value) activePreviewTab.value = 'users'
      }

      previewDialogVisible.value = true
      exportDialogVisible.value = false
    } else {
      ElMessage.error(result.message || '获取预览数据失败')
    }
  } catch (error) {
    console.error('获取预览数据失败:', error)
    ElMessage.error('获取预览数据失败: ' + (error.message || '未知错误'))
  } finally {
    previewing.value = false
  }
}

const handleSelectionChange = (selection, type) => {
  tableSelections[type] = selection
  selectedIds[type].clear()
  selection.forEach(item => {
    if (item && item.id) {
      selectedIds[type].add(item.id)
    }
  })
  console.log(`${type} 选中:`, selectedIds[type].size, '条')
}

const selectAllInTab = (type) => {
  const tableRef = getTableRef(type)
  if (tableRef && previewData[type]) {
    // 清除表格的选择
    tableRef.value?.clearSelection()
    // 将所有数据的ID添加到选中集合
    selectedIds[type].clear()
    previewData[type].forEach(item => {
      selectedIds[type].add(item.id)
    })
    // 选中表格中显示的所有行
    const displayData = previewData[type]
    displayData.forEach(row => {
      tableRef.value?.toggleRowSelection(row, true)
    })
    ElMessage.success(`已全选 ${selectedIds[type].size} 条数据`)
  }
}

const unselectAllInTab = (type) => {
  const tableRef = getTableRef(type)
  if (tableRef) {
    tableRef.value?.clearSelection()
    selectedIds[type].clear()
    ElMessage.info('已取消全选')
  }
}

const getTableRef = (type) => {
  switch (type) {
    case 'tasks': return tasksTableRef
    case 'aircraft': return aircraftTableRef
    case 'flights': return flightsTableRef
    case 'violations': return violationsTableRef
    case 'warnings': return warningsTableRef
    case 'airspace': return airspaceTableRef
    case 'users': return usersTableRef
    default: return null
  }
}

const handleExportSelected = async () => {
  // 检查是否有选中的数据
  let totalCount = 0
  const selectedDataMap = {}
  
  if (previewData.tasks && selectedIds.tasks.size > 0) {
    selectedDataMap.tasks = Array.from(selectedIds.tasks).join(',')
    totalCount += selectedIds.tasks.size
  }
  if (previewData.aircraft && selectedIds.aircraft.size > 0) {
    selectedDataMap.aircraft = Array.from(selectedIds.aircraft).join(',')
    totalCount += selectedIds.aircraft.size
  }
  if (previewData.flights && selectedIds.flights.size > 0) {
    selectedDataMap.flights = Array.from(selectedIds.flights).join(',')
    totalCount += selectedIds.flights.size
  }
  if (previewData.violations && selectedIds.violations.size > 0) {
    selectedDataMap.violations = Array.from(selectedIds.violations).join(',')
    totalCount += selectedIds.violations.size
  }
  if (previewData.warnings && selectedIds.warnings.size > 0) {
    selectedDataMap.warnings = Array.from(selectedIds.warnings).join(',')
    totalCount += selectedIds.warnings.size
  }
  if (previewData.airspace && selectedIds.airspace.size > 0) {
    selectedDataMap.airspace = Array.from(selectedIds.airspace).join(',')
    totalCount += selectedIds.airspace.size
  }
  if (previewData.users && selectedIds.users.size > 0) {
    selectedDataMap.users = Array.from(selectedIds.users).join(',')
    totalCount += selectedIds.users.size
  }

  if (totalCount === 0) {
    return ElMessage.warning('请至少选择一条数据')
  }

  exporting.value = true
  try {
    const token = localStorage.getItem('token')
    let url = '/api/statistics/export/selected?'
    const params = {
      format: exportForm.format,
      dataTypes: exportForm.dataTypes.join(','),
      selectedIds: Object.entries(selectedDataMap)
        .map(([type, ids]) => `${type}:${ids}`)
        .join(';')
    }

    const queryString = Object.entries(params)
      .map(([key, value]) => `${key}=${encodeURIComponent(value)}`)
      .join('&')
    url += queryString

    const response = await fetch(url, {
      method: 'GET',
      headers: {
        'Authorization': `Bearer ${token}`
      }
    })

    if (!response.ok) {
      throw new Error('导出失败')
    }

    let filename = `选中数据_${new Date().getTime()}.${exportForm.format === 'excel' ? 'xlsx' : 'csv'}`
    const contentDisposition = response.headers.get('content-disposition')
    if (contentDisposition) {
      const filenameMatch = contentDisposition.match(/filename\*=UTF-8''(.+)|filename=(.+)/)
      if (filenameMatch) {
        filename = decodeURIComponent(filenameMatch[1] || filenameMatch[2]).replace(/['"]/g, '')
      }
    }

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
    previewDialogVisible.value = false
  } catch (error) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败: ' + (error.message || '未知错误'))
  } finally {
    exporting.value = false
  }
}

const handleExport = async () => {
  if (exportForm.dataTypes.length === 0) {
    return ElMessage.warning('请至少选择一种数据类型')
  }

  if (exportForm.timeRange === 'custom' && (!exportForm.dateRange || exportForm.dateRange.length !== 2)) {
    return ElMessage.warning('请选择自定义时间范围')
  }

  exporting.value = true
  try {
    const token = localStorage.getItem('token')
    let url = '/api/statistics/export?'
    const params = {
      format: exportForm.format,
      dataTypes: exportForm.dataTypes.join(',')
    }

    if (exportForm.timeRange === 'today') {
      const today = new Date().toISOString().split('T')[0]
      params.startDate = today
      params.endDate = today
    } else if (exportForm.timeRange === 'week') {
      const end = new Date()
      const start = new Date()
      start.setDate(start.getDate() - 7)
      params.startDate = start.toISOString().split('T')[0]
      params.endDate = end.toISOString().split('T')[0]
    } else if (exportForm.timeRange === 'month') {
      const end = new Date()
      const start = new Date()
      start.setDate(start.getDate() - 30)
      params.startDate = start.toISOString().split('T')[0]
      params.endDate = end.toISOString().split('T')[0]
    } else if (exportForm.timeRange === 'custom') {
      params.startDate = exportForm.dateRange[0]
      params.endDate = exportForm.dateRange[1]
    }

    // 构建查询参数
    const queryString = Object.entries(params)
      .map(([key, value]) => `${key}=${encodeURIComponent(value)}`)
      .join('&')
    url += queryString

    // 调用后端导出接口
    const response = await fetch(url, {
      method: 'GET',
      headers: {
        'Authorization': `Bearer ${token}`
      }
    })

    if (!response.ok) {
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
    let filename = `统计数据_${new Date().getTime()}.${exportForm.format === 'excel' ? 'xlsx' : 'csv'}`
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
    exportDialogVisible.value = false
  } catch (error) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败: ' + (error.message || '未知错误'))
  } finally {
    exporting.value = false
  }
}

const formatDuration = (seconds) => {
  if (!seconds) return '0h 0m'
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  return `${h}h ${m}m`
}

const formatTime = (time) => time ? dayjs(time).format('YYYY-MM-DD HH:mm:ss') : '-'

const getActionType = (action) => {
  if (action === 'CREATE') return 'success'
  if (action === 'UPDATE') return 'warning'
  if (action === 'DELETE') return 'danger'
  return 'info'
}

const initAllCharts = () => {
  chartInstances.forEach(c => c.dispose())
  chartInstances.length = 0

  const trendDates = (data.tasks.trendDates || []).map(d => d.substring(5))

  // 1. 任务状态饼图
  const c1 = initChart(taskStatusChart.value)
  if (c1) c1.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    color: ['#E6A23C', '#409EFF', '#67C23A', '#909399'],
    series: [{ type: 'pie', radius: ['40%', '70%'], itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { show: true, fontSize: 12 },
      data: mapLabels(data.tasks.byStatus || {}, taskStatusMap) }]
  })

  // 2. 任务类型柱状图
  const taskTypeData = mapKeys(data.tasks.byType || {}, taskTypeMap)
  const c2 = initChart(taskTypeChart.value)
  if (c2) c2.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: Object.keys(taskTypeData), axisLabel: { rotate: 15, fontSize: 11 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{ type: 'bar', data: Object.values(taskTypeData), barWidth: '40%',
      itemStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: '#409EFF' }, { offset: 1, color: '#79bbff' }]), borderRadius: [4, 4, 0, 0] },
      label: { show: true, position: 'top' } }]
  })

  // 3. 飞行器类型柱状图
  const aircraftTypeData = data.aircraft.byType || {}
  const c3 = initChart(aircraftTypeChart.value)
  if (c3) c3.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: Object.keys(aircraftTypeData), axisLabel: { rotate: 15, fontSize: 11 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{ type: 'bar', data: Object.values(aircraftTypeData), barWidth: '40%',
      itemStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: '#E6A23C' }, { offset: 1, color: '#eebe77' }]), borderRadius: [4, 4, 0, 0] },
      label: { show: true, position: 'top' } }]
  })

  // 4. 飞行数据趋势（双轴）
  const c4 = initChart(flightTrendChart.value)
  if (c4) c4.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['飞行架次', '飞行时长(h)'] },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: trendDates },
    yAxis: [{ type: 'value', name: '架次', minInterval: 1 }, { type: 'value', name: '时长(h)', position: 'right' }],
    series: [
      { name: '飞行架次', type: 'bar', data: data.flights.flightCountTrend || [], barWidth: '35%',
        itemStyle: { color: '#409EFF', borderRadius: [3, 3, 0, 0] } },
      { name: '飞行时长(h)', type: 'line', yAxisIndex: 1, data: data.flights.flightDurationTrend || [], smooth: true,
        itemStyle: { color: '#67C23A' },
        areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: 'rgba(103,194,58,0.25)' }, { offset: 1, color: 'rgba(103,194,58,0.05)' }]) } }
    ]
  })

  // 5. 违规类型柱状图
  const violationTypeData = mapKeys(data.violations.byType || {}, violationTypeMap)
  const c5 = initChart(violationTypeChart.value)
  if (c5) c5.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '8%', containLabel: true },
    xAxis: { type: 'category', data: Object.keys(violationTypeData), axisLabel: { rotate: 25, fontSize: 10 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{ type: 'bar', data: Object.values(violationTypeData), barWidth: '40%',
      itemStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: '#F56C6C' }, { offset: 1, color: '#fab6b6' }]), borderRadius: [4, 4, 0, 0] },
      label: { show: true, position: 'top' } }]
  })

  // 6. 用户与空域分布（双饼图）
  const userData = { '个人用户': data.users.individual || 0, '企业用户': data.users.enterprise || 0, '管理员': data.users.admin || 0 }
  const airspaceTypeData = mapKeys(data.airspace.byType || {}, airspaceTypeMap)
  const c6 = initChart(userAirspaceChart.value)
  if (c6) c6.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: [
      { data: Object.keys(userData), bottom: 5, left: '5%', textStyle: { fontSize: 11 } },
      { data: Object.keys(airspaceTypeData), bottom: 5, right: '5%', textStyle: { fontSize: 11 } }
    ],
    series: [
      { name: '用户类型', type: 'pie', radius: ['25%', '48%'], center: ['25%', '42%'],
        label: { show: true, fontSize: 10, formatter: '{b}\n{d}%' },
        data: Object.entries(userData).map(([k, v]) => ({ name: k, value: v })),
        itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 } },
      { name: '空域类型', type: 'pie', radius: ['25%', '48%'], center: ['75%', '42%'],
        label: { show: true, fontSize: 10, formatter: '{b}\n{d}%' },
        data: Object.entries(airspaceTypeData).map(([k, v]) => ({ name: k, value: v })),
        itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 } }
    ]
  })

  // 7. 综合趋势（任务+违规+用户增长）
  const c7 = initChart(comprehensiveTrendChart.value)
  if (c7) c7.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['新增任务', '违规记录', '新增用户'] },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: trendDates },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      { name: '新增任务', type: 'line', data: data.tasks.trendCounts || [], smooth: true,
        itemStyle: { color: '#409EFF' },
        areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: 'rgba(64,158,255,0.2)' }, { offset: 1, color: 'rgba(64,158,255,0.02)' }]) } },
      { name: '违规记录', type: 'line', data: data.violations.trendCounts || [], smooth: true,
        itemStyle: { color: '#F56C6C' },
        areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: 'rgba(245,108,108,0.2)' }, { offset: 1, color: 'rgba(245,108,108,0.02)' }]) } },
      { name: '新增用户', type: 'line', data: data.users.growthTrend || [], smooth: true,
        itemStyle: { color: '#67C23A' },
        areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: 'rgba(103,194,58,0.2)' }, { offset: 1, color: 'rgba(103,194,58,0.02)' }]) } }
    ]
  })
}
</script>

<style scoped>
.admin-statistics {
  padding: 0;
}
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}
.page-title {
  font-size: 22px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}
.header-buttons {
  display: flex;
  gap: 12px;
  align-items: center;
}
.refresh-btn {
  background: #fff !important;
  color: #409EFF !important;
  border: 1px solid #dcdfe6 !important;
}
.refresh-btn:hover {
  background: #ecf5ff !important;
  border-color: #409EFF !important;
}
.stat-card {
  margin-bottom: 16px;
  transition: transform 0.2s;
  background: #fff;
}
.stat-card:hover {
  transform: translateY(-2px);
}
.stat-card :deep(.el-card__body) {
  padding: 16px 20px;
}
.stat-label {
  font-size: 13px;
  color: #606266;
  margin-bottom: 8px;
  font-weight: 500;
}
.stat-value {
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 6px;
  line-height: 1.2;
}
.stat-sub {
  font-size: 12px;
  color: #909399;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 24px 0 12px;
  padding-left: 12px;
  border-left: 4px solid #409EFF;
}
.chart-container {
  height: 280px;
}
.card-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
:deep(.el-card__header) {
  padding: 12px 16px;
  border-bottom: 1px solid #ebeef5;
}
:deep(.el-card__body) {
  padding: 12px;
}

/* 导出弹窗样式 */
.export-dialog :deep(.el-form-item__label) {
  font-weight: 500;
  color: #374151;
}
.export-dialog :deep(.el-checkbox-group) {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.export-dialog :deep(.el-checkbox) {
  margin-right: 0;
}
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

/* 预览弹窗样式 */
.preview-dialog :deep(.el-dialog__body) {
  padding: 15px;
}
.preview-content {
  max-height: 70vh;
  overflow-y: auto;
}
.preview-tabs {
  width: 100%;
}
.table-operations {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 15px;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}
.selected-count {
  margin-left: auto;
  color: #409eff;
  font-weight: 500;
  font-size: 14px;
}
.table-hint {
  margin-top: 10px;
  padding: 8px 12px;
  background: #ecf5ff;
  border: 1px solid #d9ecff;
  border-radius: 4px;
  color: #409eff;
  font-size: 12px;
}
</style>

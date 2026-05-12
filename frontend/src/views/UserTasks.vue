<template>
  <div class="user-tasks">
    <!-- 顶部概览 Banner -->
    <div class="tasks-banner">
      <div class="banner-content">
        <h1 class="banner-title">飞行计划管理</h1>
        <p class="banner-subtitle">高效管理您的每一次低空飞行任务，确保合规与安全</p>
        <div class="banner-stats">
          <div class="stat-item">
            <span class="stat-num">{{ total || 0 }}</span>
            <span class="stat-label">总计划</span>
          </div>
          <div class="stat-item">
            <span class="stat-num">{{ tableData.filter(i => i.status === 'EXECUTING').length }}</span>
            <span class="stat-label">执行中</span>
          </div>
          <div class="stat-item">
            <span class="stat-num">{{ tableData.filter(i => i.approvalStatus === 'PENDING').length }}</span>
            <span class="stat-label">待审批</span>
          </div>
        </div>
      </div>
      <div class="banner-action">
        <el-button type="primary" size="large" class="create-btn" @click="handleAdd">
          <el-icon class="el-icon--left"><Plus /></el-icon>发起新计划
        </el-button>
      </div>
    </div>

    <div class="main-content">
      <!-- 筛选工具栏 -->
      <div class="filter-toolbar">
        <div class="filter-left">
          <div class="search-input-group">
            <el-input
                v-model="searchName"
                placeholder="任务名称"
                clearable
                class="custom-input"
                @keyup.enter="handleSearch"
            >
              <template #prefix><el-icon><Document /></el-icon></template>
            </el-input>
          </div>
          <el-select v-model="filterType" placeholder="任务性质" clearable class="custom-select" @change="handleSearch">
            <el-option label="个人飞行" value="PERSONAL" />
            <el-option label="载人飞行" value="MANNED" />
            <el-option label="农林作业" value="AGRICULTURE" />
            <el-option label="运输作业" value="TRANSPORT" />
          </el-select>
          <el-select v-model="filterApprovalStatus" placeholder="审批状态" clearable class="custom-select" @change="handleSearch">
            <el-option label="审核中" value="PENDING" />
            <el-option label="已批准" value="APPROVED" />
            <el-option label="已拒绝" value="REJECTED" />
          </el-select>
        </div>
        <div class="filter-right">
          <el-button @click="handleSearch" type="primary" plain>查询</el-button>
          <el-button @click="toggleSort" plain>{{ queryParams.orderAsc ? '时间正序' : '时间倒序' }}</el-button>
          <el-button @click="handleReset" plain>重置</el-button>
        </div>
      </div>

      <!-- 任务列表 - 卡片式布局 -->
      <div v-loading="loading" class="task-grid">
        <el-empty v-if="!loading && tableData.length === 0" description="暂无飞行计划" />

        <div
            v-for="task in tableData"
            :key="task.id"
            class="task-card"
            :class="{ 'is-highlight': highlightTaskId === task.id }"
            @click="handleView(task)"
        >
          <!-- 卡片头部 -->
          <div class="card-header">
            <div class="header-main">
              <div class="task-title-group">
                <span class="task-title" :title="task.taskName">{{ task.taskName }}</span>
                <span class="task-code">#{{ task.taskNo }}</span>
              </div>
              <el-tag :type="getTaskTypeColor(task.taskType)" size="small" effect="light" class="type-tag">
                {{ getTaskTypeText(task.taskType) }}
              </el-tag>
            </div>
            <div class="status-badge" :class="task.approvalStatus.toLowerCase()">
              {{ getApprovalStatusText(task.approvalStatus) }}
            </div>
          </div>

          <!-- 卡片内容 - 点击也会触发详情 -->
          <div class="card-body">
            <div class="plan-visual">
              <div class="plan-item">
                <div class="plan-label">空域类型</div>
                <div class="plan-value">{{ getAirspaceFlightTypeText(task.airspaceFlightType, task.airspaceShape) }}</div>
              </div>
              <div class="plan-item">
                <div class="plan-label">规划信息</div>
                <div class="plan-value">{{ getAirspaceSummary(task) }}</div>
              </div>
            </div>

            <div class="info-grid">
              <div class="info-item">
                <el-icon><Calendar /></el-icon>
                <span>{{ formatTimeSimple(task.startTime) }}</span>
              </div>
              <div class="info-item">
                <el-icon><Paperclip /></el-icon>
                <span>{{ task.taskName }}</span>
              </div>
            </div>
          </div>

          <!-- 卡片底部 -->
          <div class="card-footer" @click.stop>
            <div class="exec-status">
              <span class="status-indicator" :class="task.status.toLowerCase()"></span>
              {{ getStatusText(task.status) }}
            </div>
            <div class="actions">
              <el-button link type="primary" size="small" @click="handleView(task)">详情</el-button>
              <el-button link type="primary" size="small" @click="handleEdit(task)">编辑</el-button>
              <el-popconfirm title="确定撤销此计划？" @confirm="handleDelete(task)">
                <template #reference>
                  <el-button link type="danger" size="small">撤销</el-button>
                </template>
              </el-popconfirm>
            </div>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <div class="pagination-wrapper">
        <el-pagination
            v-model:current-page="queryParams.page"
            v-model:page-size="queryParams.size"
            :page-sizes="[6, 12, 18, 24, 30]"
            layout="total, sizes, prev, pager, next, jumper"
            :total="total"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
            background
        />
      </div>
    </div>

    <!-- 警告确认模态框 (重构版) -->
    <el-dialog
        v-model="warningDialogVisible"
        width="520px"
        :show-close="true"
        :close-on-click-modal="false"
        :close-on-press-escape="false"
        class="warning-dialog-custom"
        :append-to-body="true"
        @close="cancelWarning"
    >
      <div class="warning-header-custom">
        <div class="warning-icon-wrapper">
          <el-icon><WarningFilled /></el-icon>
        </div>
        <h2 class="warning-title-custom">重要安全提醒</h2>
      </div>

      <div class="warning-body-custom">
        <div class="legal-content-box">
          <p class="legal-intro"><strong>飞行前必读：</strong></p>
          <div class="rule-list">
            <div class="rule-item">1. 严禁在禁飞区、军事管理区及机场净空区飞行。</div>
            <div class="rule-item">2. 必须持有相应的飞行资质，并完成实名登记。</div>
            <div class="rule-item">3. 飞行高度限制为120米以下，且需保持视距内飞行。</div>
            <div class="rule-item">4. 必须购买第三方责任险，确保飞行安全。</div>
            <div class="rule-item">5. 违反规定将面临行政处罚或刑事责任。</div>
          </div>
          <p class="highlight-red-text">请严格遵守相关法规，安全飞行！</p>
        </div>
      </div>

      <div class="warning-footer-custom">
        <div class="footer-action-row">
          <el-checkbox v-model="legalAgreedInWarning" class="agree-checkbox-custom">
            我已阅读并同意《无人机飞行管理条例》及相关法律法规
          </el-checkbox>

          <button
              class="confirm-btn-custom"
              :class="{ 'is-disabled': countdown > 0 || !legalAgreedInWarning }"
              :disabled="countdown > 0 || !legalAgreedInWarning"
              @click="confirmWarning"
          >
            <span>我已知悉</span>
            <span v-if="countdown > 0" class="countdown-text">({{ countdown }}s)</span>
          </button>
        </div>
        <div v-if="!legalAgreedInWarning && countdown <= 0" class="tip-text">请勾选同意后继续</div>
      </div>
    </el-dialog>

    <el-dialog v-model="detailDialogVisible" title="任务详情" width="1100px" custom-class="solemn-dialog">
      <div v-loading="detailLoading">
        <el-descriptions v-if="currentTask" :column="2" border>
          <el-descriptions-item label="任务编号">{{ currentTask.taskNo }}</el-descriptions-item>
          <el-descriptions-item label="任务名称">{{ currentTask.taskName }}</el-descriptions-item>
          <el-descriptions-item label="任务性质">{{ getTaskTypeText(currentTask.taskType) }}</el-descriptions-item>
          <el-descriptions-item label="审批状态">{{ getApprovalStatusText(currentTask.approvalStatus) }}</el-descriptions-item>
          <el-descriptions-item label="执行状态">{{ getStatusText(currentTask.status) }}</el-descriptions-item>
          <el-descriptions-item v-if="currentTask.approvalStatus === 'REJECTED' && (currentTask.approveRemark || currentTask.approve_remark)" label="驳回原因" :span="2">
            <span style="color: #ff4d4f;">{{ currentTask.approveRemark || currentTask.approve_remark }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="操控模式">{{ getControlModeText(currentTask.controlMode) }}</el-descriptions-item>
          <el-descriptions-item label="飞行模式">{{ getFlightModeText(currentTask.flightMode) }}</el-descriptions-item>
          <el-descriptions-item label="飞行活动类型">{{ getActivityTypeText(currentTask.activityType) }}</el-descriptions-item>
          <el-descriptions-item label="起降/备降场地" :span="2">{{ currentTask.aerodromeInfo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="空域类型">{{ getAirspaceFlightTypeText(currentTask.airspaceFlightType, currentTask.airspaceShape) }}</el-descriptions-item>
          <el-descriptions-item label="规划信息">{{ getAirspaceSummary(currentTask) }}</el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ formatTime(currentTask.startTime) }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ formatTime(currentTask.endTime) }}</el-descriptions-item>
        </el-descriptions>
        <el-divider />
        <el-tabs type="card" v-model="activeDetailTab">
          <el-tab-pane label="空域地图" name="map">
            <TaskAirspacePlanner v-if="detailDialogVisible" :model-value="detailAirspacePlan" readonly />
          </el-tab-pane>
          <el-tab-pane label="空域点信息" name="waypoints">
            <el-table v-if="currentTask" :data="getDetailWaypoints()" height="400" border stripe>
              <el-table-column type="index" label="#" width="60" align="center" />
              <el-table-column label="类型" width="100" align="center">
                <template #default="{ row, $index }">
                  <el-tag v-if="currentTask.airspaceShape === 'ROUTE'" :type="$index === 0 ? 'success' : ($index === getDetailWaypoints().length - 1 ? 'danger' : 'primary')" size="small">
                    {{ $index === 0 ? '起点' : ($index === getDetailWaypoints().length - 1 ? '终点' : '航点') }}
                  </el-tag>
                  <el-tag v-else type="info" size="small">中心点</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="纬度" min-width="120">
                <template #default="{ row }">
                  <span class="coordinate-text">{{ row.lat ? row.lat.toFixed(6) : '-' }}</span>
                </template>
              </el-table-column>
              <el-table-column label="经度" min-width="120">
                <template #default="{ row }">
                  <span class="coordinate-text">{{ row.lng ? row.lng.toFixed(6) : '-' }}</span>
                </template>
              </el-table-column>
              <el-table-column label="高度(m)" width="100" align="center">
                <template #default="{ row }">
                  <span>{{ row.alt ? row.alt : '-' }}</span>
                </template>
              </el-table-column>
              <el-table-column v-if="currentTask.airspaceShape === 'CIRCLE'" label="半径(m)" width="100" align="center">
                <template #default="{ row }">
                  <span>{{ row.radius ? row.radius : '-' }}</span>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!currentTask || getDetailWaypoints().length === 0" description="暂无空域点信息" />
          </el-tab-pane>
        </el-tabs>
      </div>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 个人飞行计划表单 -->
    <el-dialog v-model="personalDialogVisible" :title="isEditing ? '编辑飞行计划' : '新增飞行计划'" width="900px" :close-on-click-modal="false" custom-class="solemn-dialog">
      <el-steps :active="personalStep" finish-status="success" align-center class="solemn-steps">
        <el-step title="基础信息" />
        <el-step title="空域资源规划" />
      </el-steps>

      <el-form :model="personalForm" :rules="personalRules" ref="personalFormRef" label-width="120px" v-show="personalStep === 1" class="solemn-form">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="任务名称" prop="taskName">
              <el-input v-model="personalForm.taskName" placeholder="请输入任务名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="任务性质" prop="taskType">
              <el-select v-model="personalForm.taskType" placeholder="请选择任务性质" style="width: 100%">
                <el-option label="个人飞行" value="PERSONAL" />
                <el-option label="载人飞行" value="MANNED" />
                <el-option label="农林作业" value="AGRICULTURE" />
                <el-option label="运输作业" value="TRANSPORT" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="飞行器" prop="aircraftId">
              <el-select v-model="personalForm.aircraftId" placeholder="请选择飞行器" style="width: 100%" filterable>
                <el-option v-for="aircraft in aircraftList" :key="aircraft.id" :label="aircraft.aircraftName" :value="aircraft.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系号码" prop="contactPhone">
              <el-input v-model="personalForm.contactPhone" placeholder="请输入联系号码" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="操控模式" prop="controlMode">
              <el-select v-model="personalForm.controlMode" placeholder="请选择操控模式" style="width: 100%">
                <el-option label="遥控飞行" value="REMOTE_CONTROL" />
                <el-option label="自主飞行" value="AUTONOMOUS" />
                <el-option label="混合控制" value="MIXED" />
                <el-option label="其他" value="OTHER" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="飞行模式" prop="flightMode">
              <el-select v-model="personalForm.flightMode" placeholder="请选择飞行模式" style="width: 100%">
                <el-option label="视距内飞行(VLOS)" value="VLOS" />
                <el-option label="超视距飞行(BVLOS)" value="BVLOS" />
                <el-option label="其他" value="OTHER" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="飞行活动类型" prop="activityType">
              <el-select v-model="personalForm.activityType" placeholder="请选择飞行活动类型" style="width: 100%">
                <el-option label="一般飞行活动" value="GENERAL" />
                <el-option label="特种作业" value="SPECIAL" />
                <el-option label="训练飞行" value="TRAINING" />
                <el-option label="其他" value="OTHER" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="起降/备降场地" prop="aerodromeInfo">
              <el-select
                v-model="personalForm.aerodromeInfo"
                placeholder="请选择或输入起降/备降场地"
                filterable
                allow-create
                style="width: 100%"
                clearable
              >
                <el-option
                  v-for="point in landingPointList"
                  :key="point.id"
                  :label="point.name || point.pointName || '未命名起降点'"
                  :value="point.name || point.pointName || ''"
                >
                  <span>{{ point.name || point.pointName || '未命名起降点' }}</span>
                  <span style="color: #8492a6; font-size: 12px; margin-left: 8px;">{{ point.address || point.location || '' }}</span>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="起飞地点" prop="startPoint">
              <el-select
                v-model="personalForm.startPoint"
                placeholder="请选择或输入起飞地点"
                filterable
                allow-create
                style="width: 100%"
                clearable
              >
                <el-option
                  v-for="point in landingPointList"
                  :key="point.id"
                  :label="point.name || point.pointName || '未命名起降点'"
                  :value="point.name || point.pointName || ''"
                >
                  <span>{{ point.name || point.pointName || '未命名起降点' }}</span>
                  <span style="color: #8492a6; font-size: 12px; margin-left: 8px;">{{ point.address || point.location || '' }}</span>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="降落地点" prop="endPoint">
              <el-select
                v-model="personalForm.endPoint"
                placeholder="请选择或输入降落地点"
                filterable
                allow-create
                style="width: 100%"
                clearable
              >
                <el-option
                  v-for="point in landingPointList"
                  :key="point.id"
                  :label="point.name || point.pointName || '未命名起降点'"
                  :value="point.name || point.pointName || ''"
                >
                  <span>{{ point.name || point.pointName || '未命名起降点' }}</span>
                  <span style="color: #8492a6; font-size: 12px; margin-left: 8px;">{{ point.address || point.location || '' }}</span>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="开始时间" prop="startTime">
              <el-date-picker
                  v-model="personalForm.startTime"
                  type="datetime"
                  placeholder="选择开始时间"
                  style="width: 100%"
                  :disabled="personalForm.isRecurring"
                  :disabled-date="disableDateWithin7Days"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" prop="endTime">
              <el-date-picker
                  v-model="personalForm.endTime"
                  type="datetime"
                  placeholder="选择结束时间"
                  style="width: 100%"
                  :disabled="personalForm.isRecurring"
                  :disabled-date="disableDateWithin7Days"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 企业用户专属: 每周定时计划 -->
        <el-form-item v-if="userStore.userType === 2" label="计划类型">
          <el-radio-group v-model="personalForm.isRecurring">
            <el-radio :label="false">一次性飞行</el-radio>
            <el-radio :label="true">每周定时计划</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 每周定时计划配置 -->
        <div v-if="userStore.userType === 2 && personalForm.isRecurring" class="recurring-config">
          <el-form-item label="重复星期" prop="recurringWeekDays">
            <el-checkbox-group v-model="personalForm.recurringWeekDays">
              <el-checkbox :label="1">周一</el-checkbox>
              <el-checkbox :label="2">周二</el-checkbox>
              <el-checkbox :label="3">周三</el-checkbox>
              <el-checkbox :label="4">周四</el-checkbox>
              <el-checkbox :label="5">周五</el-checkbox>
              <el-checkbox :label="6">周六</el-checkbox>
              <el-checkbox :label="0">周日</el-checkbox>
            </el-checkbox-group>
          </el-form-item>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="每日开始时间" prop="dailyStartTime">
                <el-time-picker
                  v-model="personalForm.dailyStartTime"
                  format="HH:mm"
                  value-format="HH:mm"
                  placeholder="选择每日开始时间"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="每日结束时间" prop="dailyEndTime">
                <el-time-picker
                  v-model="personalForm.dailyEndTime"
                  format="HH:mm"
                  value-format="HH:mm"
                  placeholder="选择每日结束时间"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="开始日期" prop="recurringStartDate">
                <el-date-picker
                  v-model="personalForm.recurringStartDate"
                  type="date"
                  placeholder="选择开始日期"
                  style="width: 100%"
                  :disabled-date="disableDateWithin7Days"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="结束日期" prop="recurringEndDate">
                <el-date-picker
                  v-model="personalForm.recurringEndDate"
                  type="date"
                  placeholder="选择结束日期"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <el-form-item label="任务描述" prop="description">
          <el-input v-model="personalForm.description" type="textarea" :rows="2" placeholder="任务详细描述（可选）" />
        </el-form-item>
      </el-form>

      <div v-if="personalStep === 2" class="step-content">
        <TaskAirspacePlanner v-model="airspacePlan" />
      </div>

      <template #footer>
        <el-button @click="personalDialogVisible = false">取消</el-button>
        <el-button v-if="personalStep > 1" @click="personalStep--">上一步</el-button>
        <el-button v-if="personalStep < 2" type="primary" @click="personalStep++" class="solemn-btn">下一步</el-button>
        <el-button v-if="personalStep === 2" type="primary" @click="handlePersonalSubmit" :loading="submitting" class="solemn-btn">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, nextTick, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { taskApi, aircraftApi, landingPointApi } from '@/api'
import { notificationApi } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Right, Document, Calendar, Paperclip, WarningFilled } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import L from 'leaflet'
import TaskAirspacePlanner from '@/components/TaskAirspacePlanner.vue'
import { useUserStore } from '@/stores/auth'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const tableRef = ref()
const highlightTaskId = ref(null)
let highlightTimer = null

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const queryParams = reactive({
  page: 1,
  size: 6,
  taskName: '',
  taskType: '',
  orderAsc: false
})

const searchName = ref('')
const filterType = ref('')
const filterApprovalStatus = ref('')
const filterDate = ref(null)

const warningDialogVisible = ref(false)
const countdown = ref(5)
const legalAgreedInWarning = ref(false)
let timer = null

const personalDialogVisible = ref(false)
const personalStep = ref(1)
const submitting = ref(false)
const aircraftList = ref([])
const landingPointList = ref([])
const personalFormRef = ref()
const isEditing = ref(false)
const editingTaskId = ref(null)
const detailDialogVisible = ref(false)
const currentTask = ref(null)
const taskNotifications = ref([])
const detailLoading = ref(false)
const activeDetailTab = ref('map')

// 详情中的空域计划数据(用于只读地图显示)
const detailAirspacePlan = computed(() => {
  if (!currentTask.value) {
    return {
      planType: 'RANGE',
      circle: { center: null, radius: null },
      rangeAltitude: 120,
      routePlanStrategy: 'STRAIGHT',
      routePlanMeta: null,
      waypoints: []
    }
  }

  const task = currentTask.value
  const isRoute = task.airspaceFlightType === 'POINT_TO_POINT' || task.airspaceShape === 'ROUTE'

  if (isRoute) {
    // 航线空域
    let waypoints = []
    try {
      const routeInfo = typeof task.routeInfo === 'string' ? JSON.parse(task.routeInfo) : task.routeInfo
      waypoints = Array.isArray(routeInfo?.waypoints) ? routeInfo.waypoints : []
    } catch (e) {
      try {
        const ap = typeof task.airspacePoints === 'string' ? JSON.parse(task.airspacePoints) : task.airspacePoints
        waypoints = Array.isArray(ap?.waypoints) ? ap.waypoints : []
      } catch (e2) {}
    }

    return {
      planType: 'POINT_TO_POINT',
      circle: { center: null, radius: null },
      rangeAltitude: 120,
      routePlanStrategy: task.routePlanStrategy || 'STRAIGHT',
      routePlanMeta: task.routePlanMeta,
      waypoints: waypoints.map(p => ({
        lat: Number(p.lat),
        lng: Number(p.lng),
        alt: Number.isFinite(p.alt) ? p.alt : 120
      })).filter(p => Number.isFinite(p.lat) && Number.isFinite(p.lng))
    }
  }

  // 圆形空域
  const center = (task.airspaceLat != null && task.airspaceLng != null)
    ? { lat: Number(task.airspaceLat), lng: Number(task.airspaceLng) }
    : null

  return {
    planType: 'RANGE',
    circle: {
      center,
      radius: Number.isFinite(task.airspaceRadius) ? Number(task.airspaceRadius) : null
    },
    rangeAltitude: Number.isFinite(task.altitude) ? Number(task.altitude) : 120,
    routePlanStrategy: 'STRAIGHT',
    routePlanMeta: null,
    waypoints: []
  }
})

const personalForm = reactive({
  id: null,
  taskName: '',
  taskType: 'PERSONAL',
  aircraftId: null,
  contactPhone: '',
  startTime: null,
  endTime: null,
  controlMode: 'REMOTE_CONTROL',
  flightMode: 'VLOS',
  activityType: 'GENERAL',
  aerodromeInfo: '',
  startPoint: '',
  endPoint: '',
  description: '',
  // 每周定时计划相关字段
  isRecurring: false,
  recurringWeekDays: [],
  dailyStartTime: null,
  dailyEndTime: null,
  recurringStartDate: null,
  recurringEndDate: null
})

const personalRules = {
  taskName: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  taskType: [{ required: true, message: '请选择任务类型', trigger: 'change' }],
  aircraftId: [{ required: true, message: '请选择飞行器', trigger: 'change' }],
  contactPhone: [{ required: true, message: '请输入联系号码', trigger: 'blur' }],
  controlMode: [{ required: true, message: '请选择操控模式', trigger: 'change' }],
  flightMode: [{ required: true, message: '请选择飞行模式', trigger: 'change' }],
  activityType: [{ required: true, message: '请选择飞行活动类型', trigger: 'change' }],
  aerodromeInfo: [{ required: true, message: '请输入起降/备降场地', trigger: 'blur' }],
  startPoint: [{ required: true, message: '请输入起飞地点', trigger: 'blur' }],
  endPoint: [{ required: true, message: '请输入降落地点', trigger: 'blur' }],
  startTime: [
    {
      required: (rule, value, callback) => {
        if (!personalForm.isRecurring && !value) {
          callback(new Error('请选择开始时间'))
        } else {
          callback()
        }
      },
      validator: validateStartTime,
      trigger: 'change'
    }
  ],
  endTime: [
    {
      required: (rule, value, callback) => {
        if (!personalForm.isRecurring && !value) {
          callback(new Error('请选择结束时间'))
        } else {
          callback()
        }
      },
      validator: validateEndTime,
      trigger: 'change'
    }
  ],
  recurringWeekDays: [
    {
      required: (rule, value, callback) => {
        if (personalForm.isRecurring && (!value || value.length === 0)) {
          callback(new Error('请至少选择一天'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  dailyStartTime: [
    {
      required: (rule, value, callback) => {
        if (personalForm.isRecurring && !value) {
          callback(new Error('请选择每日开始时间'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  dailyEndTime: [
    {
      required: (rule, value, callback) => {
        if (personalForm.isRecurring && !value) {
          callback(new Error('请选择每日结束时间'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  recurringStartDate: [
    {
      required: (rule, value, callback) => {
        if (personalForm.isRecurring && !value) {
          callback(new Error('请选择开始日期'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  recurringEndDate: [
    {
      required: (rule, value, callback) => {
        if (personalForm.isRecurring && !value) {
          callback(new Error('请选择结束日期'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
}

const airspacePlan = ref({
  planType: 'RANGE',
  circle: { center: null, radius: null },
  rangeAltitude: 120,
  routePlanStrategy: 'STRAIGHT',
  routePlanMeta: null,
  waypoints: []
})

onMounted(() => {
  fetchData()
  fetchAircraftList()
  fetchLandingPointList()
  // 监听AI一键填表事件
  window.addEventListener('ai-fill-task-form', handleAiFillForm)
})

onBeforeUnmount(() => {
  // 详情地图使用 TaskAirspacePlanner 组件，会自动清理
  window.removeEventListener('ai-fill-task-form', handleAiFillForm)
})

// AI一键填表处理
const handleAiFillForm = (event) => {
  const fillData = event.detail
  if (fillData) {
    // 直接打开创建对话框（跳过警告确认）
    personalDialogVisible.value = true
    personalStep.value = 1
    isEditing.value = false
    editingTaskId.value = null

    // 设置默认时间
    const defaultStartTime = dayjs().add(1, 'hour')
    const defaultEndTime = dayjs().add(2, 'hour')
    Object.assign(personalForm, {
      id: null,
      taskName: '',
      taskType: 'PERSONAL',
      aircraftId: null,
      contactPhone: '',
      startTime: defaultStartTime.toDate(),
      endTime: defaultEndTime.toDate(),
      controlMode: 'REMOTE_CONTROL',
      flightMode: 'VLOS',
      activityType: 'GENERAL',
      aerodromeInfo: '',
      startPoint: '',
      endPoint: '',
      description: '',
      isRecurring: false,
      recurringWeekDays: [],
      dailyStartTime: null,
      dailyEndTime: null,
      recurringStartDate: null,
      recurringEndDate: null
    })
    // 重置空域规划
    airspacePlan.value = {
      planType: 'RANGE',
      circle: { center: null, radius: null },
      rangeAltitude: 120,
      routePlanStrategy: 'STRAIGHT',
      routePlanMeta: null,
      route: { points: [] },
      polygon: { points: [] }
    }

    // 延迟填入AI推荐数据
    nextTick(async () => {
      await new Promise(r => setTimeout(r, 300))
      try {
        // 任务名称：优先用 taskName，其次用 purpose
        if (fillData.taskName) {
          personalForm.taskName = fillData.taskName
        } else if (fillData.purpose) {
          personalForm.taskName = fillData.purpose
        }

        // 高度
        if (fillData.altitude) {
          airspacePlan.value.rangeAltitude = Number(fillData.altitude)
        }

        // 时间解析：支持 suggestedTime（完整时间字符串）或 date+time 分别传入（支持中文如"明天"、"下午两点"）
        if (fillData.suggestedTime) {
          try {
            const t = dayjs(fillData.suggestedTime)
            if (t.isValid()) {
              personalForm.startTime = t.toDate()
              personalForm.endTime = t.add(1, 'hour').toDate()
            }
          } catch (e) { /* ignore */ }
        } else if (fillData.date || fillData.time) {
          let baseDate = dayjs()
          if (typeof fillData.date === 'string') {
            const d = fillData.date.trim()
            if (d === '明天') baseDate = dayjs().add(1, 'day')
            else if (d === '后天') baseDate = dayjs().add(2, 'day')
            else if (d === '大后天') baseDate = dayjs().add(3, 'day')
            else {
              const parsed = dayjs(d)
              if (parsed.isValid()) baseDate = parsed
            }
          }
          let hour = 14, minute = 0
          if (typeof fillData.time === 'string') {
            const t = fillData.time.trim()
            const hm = t.match(/(\d{1,2})[点时:：](\d{0,2})/)
            if (hm) {
              hour = parseInt(hm[1])
              minute = hm[2] ? parseInt(hm[2]) : 0
            }
            if (t.includes('上午') && hour === 12) hour = 0
            if (t.includes('下午') && hour < 12) hour += 12
            if (t.includes('晚上') && hour < 12) hour += 12
          }
          personalForm.startTime = baseDate.hour(hour).minute(minute).second(0).toDate()
          personalForm.endTime = dayjs(personalForm.startTime).add(1, 'hour').toDate()
        }

        // 飞行器选择
        if (fillData.aircraftId) {
          personalForm.aircraftId = Number(fillData.aircraftId)
        }

        // 任务类型
        if (fillData.taskType && ['PERSONAL', 'TRANSPORT', 'AGRICULTURE', 'INSPECTION', 'EMERGENCY', 'OTHER'].includes(fillData.taskType)) {
          personalForm.taskType = fillData.taskType
        }

        // 联系电话：优先用 fillData，其次从用户信息自动获取
        if (fillData.contactPhone) {
          personalForm.contactPhone = fillData.contactPhone
        } else if (userStore.userInfo?.phone) {
          personalForm.contactPhone = userStore.userInfo.phone
        }

        // 起降地点
        if (fillData.startPoint) personalForm.startPoint = fillData.startPoint
        if (fillData.endPoint) personalForm.endPoint = fillData.endPoint

        // 起降场地（如果起降点相同则作为场地信息）
        if (fillData.startPoint && !personalForm.aerodromeInfo) {
          personalForm.aerodromeInfo = fillData.startPoint
        }

        // 地点和描述信息
        const descParts = []
        if (fillData.location) descParts.push('飞行区域：' + fillData.location)
        if (fillData.weatherCondition) descParts.push('天气条件：' + fillData.weatherCondition)
        if (fillData.notes) descParts.push(fillData.notes)
        if (fillData.purpose && fillData.taskName) descParts.push('飞行目的：' + fillData.purpose)
        if (descParts.length > 0) {
          personalForm.description = descParts.join('\n')
        }

        // 如果飞行器未选且用户只有一台可用飞行器，自动选中
        if (!personalForm.aircraftId) {
          try {
            const res = await aircraftApi.getMyPage({ page: 1, size: 100 })
            const available = (res.data?.data?.list || []).filter(a => a.status === 1 && a.approvalStatus === 'APPROVED')
            if (available.length === 1) {
              personalForm.aircraftId = available[0].id
            }
          } catch (e) { /* ignore */ }
        }

        ElMessage.success('AI助手已填入推荐参数，请确认后提交')
      } catch (e) { /* ignore */ }
    })
  }
}

watch(
    () => route.query.highlightTaskId,
    async (val) => {
      if (!val) return
      await focusTaskFromNotification(val)
      const nextQuery = { ...route.query }
      delete nextQuery.highlightTaskId
      router.replace({ query: nextQuery })
    },
    { immediate: true }
)

const fetchData = async () => {
  loading.value = true
  try {
    console.log('获取飞行计划,参数:', queryParams)
    const res = await taskApi.getMyPage(queryParams)
    console.log('飞行计划API响应:', res)

    if (res.data && res.data.list) {
      tableData.value = res.data.list
      total.value = res.data.total
    } else if (res.data && Array.isArray(res.data)) {
      tableData.value = res.data
      total.value = res.data.length
    } else {
      tableData.value = []
      total.value = 0
    }

    // 兜底：如果第一页为空，尝试不带分页的接口
    if (queryParams.page === 1 && tableData.value.length === 0) {
      console.log('第一页为空，尝试getMy兜底')
      const fallback = await taskApi.getMy()
      console.log('getMy兜底响应:', fallback)
      if (fallback.data && Array.isArray(fallback.data) && fallback.data.length > 0) {
        tableData.value = fallback.data
        total.value = fallback.data.length
      }
    }
  } catch (error) {
    console.error('获取任务列表失败:', error)
    ElMessage.error('获取任务列表失败: ' + (error.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

const focusTaskFromNotification = async (taskId) => {
  const id = Number(taskId)
  if (!id) return

  const size = queryParams.size || 10
  const first = await taskApi.getMyPage({ page: 1, size })
  const totalCount = first.data?.total || 0
  const pages = Math.max(1, Math.ceil(totalCount / size))

  const findIn = (list) => (list || []).find(i => Number(i.id) === id)
  let found = findIn(first.data?.list)
  if (found) {
    queryParams.page = 1
    tableData.value = first.data?.list || []
    total.value = totalCount
  } else {
    for (let p = 2; p <= pages && p <= 30; p++) {
      const res = await taskApi.getMyPage({ page: p, size })
      const list = res.data?.list || []
      const hit = findIn(list)
      if (hit) {
        found = hit
        queryParams.page = p
        tableData.value = list
        total.value = totalCount
        break
      }
    }
  }

  if (!found) {
    ElMessage.info('未找到对应飞行计划')
    return
  }

  // highlightTaskId.value = id
  // await nextTick()
  // setTimeout(() => {
  //   scrollToHighlightedRow()
  // }, 100)
}

const scrollToHighlightedRow = () => {
  // 废弃
}

const fetchAircraftList = async () => {
  try {
    const res = await aircraftApi.getMy()
    aircraftList.value = res.data || []
  } catch (e) {}
}

const fetchLandingPointList = async () => {
  try {
    const res = await landingPointApi.getEnabled()
    landingPointList.value = res.data || []
  } catch (e) {}
}

const handleSearch = () => {
  queryParams.page = 1
  queryParams.taskName = (searchName.value || '').trim()
  queryParams.taskType = filterType.value || ''
  queryParams.approvalStatus = filterApprovalStatus.value || ''
  fetchData()
}

const handleReset = () => {
  searchName.value = ''
  filterType.value = ''
  filterApprovalStatus.value = ''
  filterDate.value = null
  queryParams.taskName = ''
  queryParams.taskType = ''
  queryParams.approvalStatus = ''
  queryParams.orderAsc = false
  handleSearch()
}

const toggleSort = () => {
  queryParams.orderAsc = !queryParams.orderAsc
  handleSearch()
}

const handleSizeChange = (val) => {
  queryParams.size = val
  fetchData()
}

const handleCurrentChange = (val) => {
  queryParams.page = val
  fetchData()
}

const handleAdd = () => {
  warningDialogVisible.value = true
  countdown.value = 5
  legalAgreedInWarning.value = false
  isEditing.value = false
  editingTaskId.value = null
  if (timer) clearInterval(timer)
  timer = setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) clearInterval(timer)
  }, 1000)
}

const cancelWarning = () => {
  if (timer) clearInterval(timer)
  warningDialogVisible.value = false
}

const confirmWarning = () => {
  warningDialogVisible.value = false
  personalDialogVisible.value = true
  personalStep.value = 1
  isEditing.value = false
  editingTaskId.value = null
  
  // 设置默认时间为当前时间+1小时
  const defaultStartTime = dayjs().add(1, 'hour')
  const defaultEndTime = dayjs().add(2, 'hour')
  
  // Reset form
  Object.assign(personalForm, {
    id: null,
    taskName: '',
    taskType: 'PERSONAL',
    aircraftId: null,
    contactPhone: '',
    startTime: defaultStartTime.toDate(),
    endTime: defaultEndTime.toDate(),
    controlMode: 'REMOTE_CONTROL',
    flightMode: 'VLOS',
    activityType: 'GENERAL',
    aerodromeInfo: '',
    startLocation: '',
    endLocation: '',
    description: '',
    // 重置每周定时计划字段
    isRecurring: false,
    recurringWeekDays: [],
    dailyStartTime: null,
    dailyEndTime: null,
    recurringStartDate: null,
    recurringEndDate: null
  })
  airspacePlan.value = {
    planType: 'RANGE',
    circle: { center: null, radius: null },
    rangeAltitude: 120,
    routePlanStrategy: 'STRAIGHT',
    routePlanMeta: null,
    waypoints: []
  }
}

const handlePersonalSubmit = async () => {
  if (!personalFormRef.value) return
  await personalFormRef.value.validate(async (valid, fields) => {
    if (valid) {
      submitting.value = true
      try {
        // 检查禁飞状态
        try {
          const noFlyRes = await request.get('/aircraft/violations/my/no-fly-status')
          if (noFlyRes.code === 200 && noFlyRes.data?.isBanned) {
            ElMessage.error('您当前处于禁飞状态，无法申请飞行计划')
            submitting.value = false
            return
          }
        } catch (noFlyError) {
          console.error('检查禁飞状态失败:', noFlyError)
        }

        const airspacePayload = buildAirspacePayload(airspacePlan.value)
        if (!airspacePayload.ok) {
          ElMessage.warning(airspacePayload.message)
          submitting.value = false
          return
        }
        const payload = {
          taskName: personalForm.taskName,
          taskType: personalForm.taskType,
          aircraftId: personalForm.aircraftId,
          pilotPhone: personalForm.contactPhone,
          startPoint: personalForm.startPoint,
          endPoint: personalForm.endPoint,
          description: personalForm.description,
          startTime: personalForm.startTime,
          endTime: personalForm.endTime,
          controlMode: personalForm.controlMode,
          flightMode: personalForm.flightMode,
          activityType: personalForm.activityType,
          aerodromeInfo: personalForm.aerodromeInfo,
          airspaceFlightType: airspacePayload.airspaceFlightType,
          routePlanStrategy: airspacePayload.routePlanStrategy,
          routePlanMeta: airspacePayload.routePlanMeta,
          airspaceLng: airspacePayload.airspaceLng,
          airspaceLat: airspacePayload.airspaceLat,
          airspaceRadius: airspacePayload.airspaceRadius,
          airspaceShape: airspacePayload.airspaceShape,
          airspacePoints: airspacePayload.airspacePoints,
          routeInfo: airspacePayload.routeInfo,
          altitude: airspacePayload.altitude,
          // 每周定时计划字段
          isRecurring: personalForm.isRecurring,
          recurringWeekDays: personalForm.isRecurring ? personalForm.recurringWeekDays.join(',') : null,
          dailyStartTime: personalForm.dailyStartTime,
          dailyEndTime: personalForm.dailyEndTime,
          recurringStartDate: personalForm.recurringStartDate,
          recurringEndDate: personalForm.recurringEndDate,
          // 设置为待审核状态
          approvalStatus: 'PENDING'
        }
        if (isEditing.value && editingTaskId.value) {
          await taskApi.update(editingTaskId.value, payload)
          ElMessage.success('修改已提交，等待审核')
        } else {
          await taskApi.create(payload)
          ElMessage.success('申请已提交，等待审核')
        }
        personalDialogVisible.value = false
        isEditing.value = false
        editingTaskId.value = null
        fetchData()
      } catch (error) {
        console.error(error)
        ElMessage.error('提交失败：' + (error.message || '未知错误'))
      } finally {
        submitting.value = false
      }
    } else {
      ElMessage.warning('请检查表单必填项是否完整')
      console.warn('Validation failed', fields)
    }
  })
}

const disableDateWithin7Days = (date) => {
  const now = dayjs()
  const d = dayjs(date)
  return d.isBefore(now.startOf('day')) || d.isAfter(now.add(7, 'day').endOf('day'))
}

function validateStartTime(rule, value, callback) {
  if (!value) return callback()
  const now = dayjs()
  const t = dayjs(value)
  if (t.isBefore(now)) return callback(new Error('开始时间需晚于当前时间'))
  if (t.isAfter(now.add(7, 'day'))) return callback(new Error('仅支持未来7天内的活动申请'))
  return callback()
}

function validateEndTime(rule, value, callback) {
  if (!value) return callback()
  const now = dayjs()
  const end = dayjs(value)
  if (end.isBefore(now)) return callback(new Error('结束时间需晚于当前时间'))
  if (end.isAfter(now.add(7, 'day'))) return callback(new Error('仅支持未来7天内的活动申请'))
  if (personalForm.startTime) {
    const start = dayjs(personalForm.startTime)
    if (end.isBefore(start)) return callback(new Error('结束时间需晚于开始时间'))
  }
  return callback()
}

const buildAirspacePayload = (plan) => {
  if (!plan || !plan.planType) {
    return { ok: false, message: '请先完成空域资源规划' }
  }
  if (plan.planType === 'RANGE') {
    const c = plan.circle?.center
    const r = plan.circle?.radius
    if (!c || !r || r <= 0) return { ok: false, message: '请在地图上划定圆形空域范围' }
    const alt = Number.isFinite(plan.rangeAltitude) ? Number(plan.rangeAltitude) : 120
    return {
      ok: true,
      airspaceFlightType: 'RANGE',
      airspaceLng: c.lng,
      airspaceLat: c.lat,
      airspaceRadius: Math.round(r),
      airspaceShape: 'CIRCLE',
      airspacePoints: JSON.stringify({ type: 'CIRCLE', center: c, radius: Math.round(r), altitude: alt }),
      routeInfo: null,
      altitude: alt,
      routePlanStrategy: null,
      routePlanMeta: null
    }
  }

  const pts = Array.isArray(plan.waypoints) ? plan.waypoints : []
  if (pts.length < 2) return { ok: false, message: '点到点飞行至少需要2个航点（起点与终点）' }
  const { center, radius } = computeBoundingCircle(pts)
  const strategy = plan.routePlanStrategy || 'STRAIGHT'
  const meta = plan.routePlanMeta && typeof plan.routePlanMeta === 'object' ? plan.routePlanMeta : { strategy }
  return {
    ok: true,
    airspaceFlightType: 'POINT_TO_POINT',
    airspaceLng: center.lng,
    airspaceLat: center.lat,
    airspaceRadius: Math.ceil(radius),
    airspaceShape: 'ROUTE',
    airspacePoints: JSON.stringify({ type: 'ROUTE', waypoints: pts, strategy, meta }),
    routeInfo: JSON.stringify({ waypoints: pts, strategy, meta }),
    altitude: null,
    routePlanStrategy: strategy,
    routePlanMeta: JSON.stringify(meta)
  }
}

const computeBoundingCircle = (points) => {
  const sum = points.reduce((acc, p) => ({ lat: acc.lat + p.lat, lng: acc.lng + p.lng }), { lat: 0, lng: 0 })
  const center = { lat: sum.lat / points.length, lng: sum.lng / points.length }
  const radius = points.reduce((max, p) => Math.max(max, haversineMeters(center.lat, center.lng, p.lat, p.lng)), 0)
  return { center, radius }
}

const haversineMeters = (lat1, lng1, lat2, lng2) => {
  const toRad = (v) => (v * Math.PI) / 180
  const R = 6371000
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a =
      Math.sin(dLat / 2) * Math.sin(dLat / 2) +
      Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2)
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
  return R * c
}

const handleEdit = (row) => {
  openEdit(row?.id)
}

const openEdit = async (id) => {
  if (!id) return
  try {
    const res = await taskApi.getById(id)
    const t = res.data
    if (!t) return
    isEditing.value = true
    editingTaskId.value = t.id
    personalStep.value = 1
    personalDialogVisible.value = true

    Object.assign(personalForm, {
      id: t.id,
      taskName: t.taskName || '',
      taskType: t.taskType || 'PERSONAL',
      aircraftId: t.aircraftId ?? null,
      contactPhone: t.pilotPhone || '',
      startTime: t.startTime || null,
      endTime: t.endTime || null,
      controlMode: t.controlMode || 'REMOTE_CONTROL',
      flightMode: t.flightMode || 'VLOS',
      activityType: t.activityType || 'GENERAL',
      aerodromeInfo: t.aerodromeInfo || '',
      startPoint: t.startPoint || '',
      endPoint: t.endPoint || '',
      description: t.description || ''
    })

    console.log('编辑任务原始数据:', t)

    // 优先解析航线数据（waypoints）
    let pts = []
    let hasRouteData = false

    // 1. 尝试从 routeInfo 解析
    if (t.routeInfo) {
      try {
        const o = typeof t.routeInfo === 'string' ? JSON.parse(t.routeInfo) : t.routeInfo
        if (Array.isArray(o?.waypoints) && o.waypoints.length > 0) {
          pts = o.waypoints
          hasRouteData = true
          console.log('从 routeInfo 解析到航点:', pts.length, '个')
        }
      } catch (e) {
        console.error('解析 routeInfo 失败:', e)
      }
    }

    // 2. 尝试从 airspacePoints 解析
    if (!hasRouteData && t.airspacePoints) {
      try {
        const ap = typeof t.airspacePoints === 'string' ? JSON.parse(t.airspacePoints) : t.airspacePoints
        if (ap) {
          // 检查 ap 本身是否就是 waypoints 数组
          if (Array.isArray(ap) && ap.length > 0 && ap[0].lat !== undefined) {
            pts = ap
            hasRouteData = true
            console.log('从 airspacePoints (数组) 解析到航点:', pts.length, '个')
          }
          // 检查 ap.waypoints
          else if (Array.isArray(ap?.waypoints) && ap.waypoints.length > 0) {
            pts = ap.waypoints
            hasRouteData = true
            console.log('从 airspacePoints.waypoints 解析到航点:', pts.length, '个')
          }
          // 检查 ap.points
          else if (Array.isArray(ap?.points) && ap.points.length > 0) {
            pts = ap.points
            hasRouteData = true
            console.log('从 airspacePoints.points 解析到航点:', pts.length, '个')
          }
        }
      } catch (e) {
        console.error('解析 airspacePoints 失败:', e)
      }
    }

    // 判断是否有航线数据
    if (hasRouteData) {
      const strategy = t.routePlanStrategy || (() => {
        try {
          const o = typeof t.routeInfo === 'string' ? JSON.parse(t.routeInfo) : t.routeInfo
          return o?.strategy || o?.meta?.strategy
        } catch (e) {
          return null
        }
      })() || 'STRAIGHT'

      const meta = (() => {
        try {
          const m = typeof t.routePlanMeta === 'string' ? JSON.parse(t.routePlanMeta) : t.routePlanMeta
          return m || null
        } catch (e) {
          return null
        }
      })()

      console.log('使用航线模式，航点数:', pts.length, '策略:', strategy, '元数据:', meta)

      airspacePlan.value = {
        planType: 'POINT_TO_POINT',
        circle: { center: null, radius: null },
        rangeAltitude: 120,
        routePlanStrategy: strategy,
        routePlanMeta: meta,
        waypoints: pts.map(p => ({
          lat: Number(p.lat),
          lng: Number(p.lng),
          alt: Number.isFinite(p.alt) ? p.alt : 120
        })).filter(p => Number.isFinite(p.lat) && Number.isFinite(p.lng))
      }
    } else {
      // 圆形范围模式
      const center = (t.airspaceLat != null && t.airspaceLng != null) ? { lat: Number(t.airspaceLat), lng: Number(t.airspaceLng) } : null
      const radius = Number.isFinite(t.airspaceRadius) ? Number(t.airspaceRadius) : null
      
      console.log('使用圆形范围模式，中心:', center, '半径:', radius)

      airspacePlan.value = {
        planType: 'RANGE',
        circle: {
          center,
          radius
        },
        rangeAltitude: Number.isFinite(t.altitude) ? Number(t.altitude) : 120,
        routePlanStrategy: 'STRAIGHT',
        routePlanMeta: null,
        waypoints: []
      }
    }

    console.log('最终设置的 airspacePlan:', airspacePlan.value)
  } catch (e) {
    console.error('加载飞行计划失败:', e)
    ElMessage.error('加载飞行计划失败')
  }
}

const handleView = async (row) => {
  console.log('点击详情:', row)
  if (!row || !row.id) {
    console.error('任务数据无效:', row)
    ElMessage.error('任务数据无效')
    return
  }
  currentTask.value = row
  activeDetailTab.value = 'map'
  detailDialogVisible.value = true
  detailLoading.value = true
  try {
    const res = await notificationApi.getMy()
    const list = res.data || []
    const relatedTypes = ['TASK', 'APPROVAL', 'SCHEDULE', 'RISK']
    taskNotifications.value = list
        .filter(n => relatedTypes.includes(n.notificationType) && Number(n.relatedId) === Number(row.id))
        .map(n => ({
          ...n,
          createTime: n.createTime
        }))
  } catch (e) {
    console.error('获取通知失败:', e)
    taskNotifications.value = []
  } finally {
    detailLoading.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要撤销该任务计划吗？', '警告', { type: 'warning' })
    await taskApi.delete(row.id)
    ElMessage.success('撤销成功')
    fetchData()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error('撤销失败')
  }
}

const getTaskTypeColor = (type) => {
  const map = {
    PERSONAL: '',
    MANNED: 'success',
    AGRICULTURE: 'success',
    TRANSPORT: 'warning',
    '个人飞行': '',
    '载人飞行': 'success',
    '农林作业': 'success',
    '运输作业': 'warning'
  }
  return map[type] || 'info'
}

const getTaskTypeText = (type) => {
  const map = {
    PERSONAL: '个人飞行',
    MANNED: '载人飞行',
    AGRICULTURE: '农林作业',
    TRANSPORT: '运输作业',
    PHOTOGRAPHY: '航拍摄影',
    PERSONAL_ENTERTAINMENT: '个人飞行',
    '个人飞行': '个人飞行',
    '载人飞行': '载人飞行',
    '农林作业': '农林作业',
    '运输作业': '运输作业'
  }
  return map[type] || type || '-'
}

const getControlModeText = (v) => {
  const map = { REMOTE_CONTROL: '遥控飞行', AUTONOMOUS: '自主飞行', MIXED: '混合控制', OTHER: '其他' }
  return map[v] || (v || '-')
}

const getFlightModeText = (v) => {
  const map = { VLOS: '视距内飞行(VLOS)', BVLOS: '超视距飞行(BVLOS)', OTHER: '其他' }
  return map[v] || (v || '-')
}

const getActivityTypeText = (v) => {
  const map = { GENERAL: '一般飞行活动', SPECIAL: '特种作业', TRAINING: '训练飞行', OTHER: '其他' }
  return map[v] || (v || '-')
}

const getApprovalStatusType = (status) => {
  const map = { PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger' }
  return map[status] || 'info'
}

const getApprovalStatusText = (status) => {
  const map = { PENDING: '待审批', APPROVED: '已批准', REJECTED: '已拒绝' }
  return map[status] || status
}

const getStatusType = (status) => {
  const map = { PENDING: 'info', EXECUTING: 'primary', COMPLETED: 'success', CANCELLED: 'info' }
  return map[status] || 'info'
}

const getStatusText = (status) => {
  const map = { PENDING: '未开始', EXECUTING: '执行中', COMPLETED: '已完成', CANCELLED: '已取消' }
  return map[status] || status
}

const formatTimeSimple = (time) => {
  if (!time) return '-'
  const d = dayjs(time)
  const now = dayjs()
  if (d.isSame(now, 'day')) return '今天 ' + d.format('HH:mm')
  if (d.isSame(now.add(1, 'day'), 'day')) return '明天 ' + d.format('HH:mm')
  return d.format('MM-DD HH:mm')
}

const tableRowClassName = ({ row }) => {
  // 废弃，保留空函数兼容性
  return ''
}

const getAirspaceFlightTypeText = (flightType, airspaceShape) => {
  if (flightType === 'RANGE') return '定点范围内飞行'
  if (flightType === 'POINT_TO_POINT') return '点到点空域飞行'
  if (airspaceShape === 'ROUTE') return '点到点空域飞行'
  if (airspaceShape === 'CIRCLE') return '定点范围内飞行'
  return '-'
}

// 获取详情中的空域点数据
const getDetailWaypoints = () => {
  if (!currentTask.value) return []
  const task = currentTask.value

  // 圆形空域
  if (task.airspaceShape === 'CIRCLE' && task.airspaceLat && task.airspaceLng) {
    return [{
      lat: task.airspaceLat,
      lng: task.airspaceLng,
      alt: task.altitude || 120,
      radius: task.airspaceRadius
    }]
  }

  // 航线空域
  if (task.airspaceShape === 'ROUTE' && task.routeInfo) {
    try {
      const routeInfo = typeof task.routeInfo === 'string' ? JSON.parse(task.routeInfo) : task.routeInfo
      const waypoints = routeInfo.waypoints || []
      return waypoints.map(p => ({
        lat: p.lat,
        lng: p.lng,
        alt: p.alt || 120
      }))
    } catch (e) {
      console.error('解析航线信息失败:', e)
      return []
    }
  }

  return []
}

const getAirspaceSummary = (task) => {
  if (!task) return '-'
  if (task.airspaceShape === 'CIRCLE' && task.airspaceRadius) {
    return `${task.airspaceRadius}m圆形范围`
  }
  if (task.airspaceShape === 'ROUTE' && task.routeInfo) {
    try {
      const o = typeof task.routeInfo === 'string' ? JSON.parse(task.routeInfo) : task.routeInfo
      const n = Array.isArray(o?.waypoints) ? o.waypoints.length : 0
      return n > 0 ? `航点${n}个` : '航线已规划'
    } catch (e) {
      return '航线已规划'
    }
  }
  if (task.airspaceLat != null && task.airspaceLng != null && task.airspaceRadius) {
    return `中心(${Number(task.airspaceLat).toFixed(4)}, ${Number(task.airspaceLng).toFixed(4)}) 半径${task.airspaceRadius}m`
  }
  return '-'
}

const formatTime = (time) => {
  if (!time) return '-'
  return dayjs(time).format('YYYY-MM-DD HH:mm:ss')
}
</script>

<style scoped>
.user-tasks {
  padding: 0;
  background-color: #f8f9fa; /* 整体浅灰背景 */
  min-height: 100%;
}

/* 顶部 Banner */
.tasks-banner {
  background: linear-gradient(135deg, #1e3c72 0%, #2a5298 100%);
  color: white;
  padding: 32px 40px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-radius: 0 0 24px 24px;
  box-shadow: 0 10px 30px rgba(30, 60, 114, 0.2);
  margin-bottom: 32px;
}

.banner-content {
  flex: 1;
}

.banner-title {
  font-size: 28px;
  font-weight: 700;
  margin: 0 0 8px 0;
  letter-spacing: 0.5px;
}

.banner-subtitle {
  font-size: 14px;
  opacity: 0.8;
  margin: 0 0 24px 0;
  font-weight: 300;
}

.banner-stats {
  display: flex;
  gap: 40px;
}

.stat-item {
  display: flex;
  flex-direction: column;
}

.stat-num {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.2;
}

.stat-label {
  font-size: 12px;
  opacity: 0.7;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.create-btn {
  background: white;
  color: #1e3c72;
  border: none;
  font-weight: 600;
  padding: 12px 24px;
  border-radius: 50px;
  transition: all 0.3s;
  box-shadow: 0 4px 15px rgba(0,0,0,0.1);
}

.create-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(0,0,0,0.2);
  background: #f0f7ff;
}

/* 主内容区 */
.main-content {
  padding: 0 40px 40px 40px;
  max-width: 1400px;
  margin: 0 auto;
}

/* 筛选工具栏 */
.filter-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  background: white;
  padding: 12px 20px;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.04);
}

.filter-left {
  display: flex;
  gap: 16px;
  align-items: center;
}

.search-input-group {
  display: flex;
  gap: 12px;
}

.custom-input {
  width: 180px;
}

.custom-input :deep(.el-input__wrapper) {
  box-shadow: none;
  background: #f5f7fa;
  border-radius: 8px;
  padding-left: 12px;
}

.custom-input :deep(.el-input__wrapper.is-focus) {
  background: white;
  box-shadow: 0 0 0 1px #409eff inset;
}

.custom-select {
  width: 140px;
}

.custom-select :deep(.el-input__wrapper) {
  box-shadow: none !important;
  background: transparent;
}

/* 筛选工具栏按钮样式 */
.filter-right :deep(.el-button) {
  background: white;
  color: #606266;
  border-color: #dcdfe6;
}

.filter-right :deep(.el-button:hover) {
  background: #ecf5ff;
  color: #409eff;
  border-color: #c6e2ff;
}

/* 卡片网格 */
.task-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 24px;
  min-height: 300px;
}

.task-card {
  background: white;
  border-radius: 16px;
  border: 1px solid #f0f0f0;
  overflow: visible; /* 允许子元素溢出，防止 tooltip 或按钮被截断 */
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  display: flex;
  flex-direction: column;
  position: relative;
  cursor: pointer;
}

.task-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 12px 30px rgba(0,0,0,0.08);
  border-color: transparent;
  z-index: 5; /* 悬停时提升层级，防止被相邻卡片遮挡 */
}

/* 移除可能导致遮挡的伪元素 */
/* .task-card::after { ... } */

.task-card.is-highlight {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2);
}

/* 卡片头部 */
.card-header {
  padding: 16px 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #f5f7fa;
}

.header-main {
  display: flex;
  align-items: center;
  gap: 10px;
}

.task-title-group {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.task-title {
  font-weight: 800;
  font-size: 15px;
  color: #0f172a;
  line-height: 1.2;
  max-width: 220px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.task-code {
  font-family: 'DIN Alternate', 'Roboto Mono', sans-serif;
  font-weight: 600;
  font-size: 12px;
  color: #64748b;
}

.status-badge {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 20px;
}

.status-badge.approved { background: #e1f3d8; color: #67c23a; }
.status-badge.pending { background: #faecd8; color: #e6a23c; }
.status-badge.rejected { background: #fde2e2; color: #f56c6c; }

/* 卡片主体 */
.card-body {
  padding: 20px;
  flex: 1;
}

.plan-visual {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-bottom: 18px;
  padding: 12px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #eef2f7;
}

.plan-item {
  min-width: 0;
}

.plan-label {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 6px;
}

.plan-value {
  font-size: 13px;
  color: #0f172a;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.route-visual {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
  position: relative;
}

.route-point {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 35%;
}

.point-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  margin-bottom: 8px;
}

.point-dot.start { background: #409eff; box-shadow: 0 0 0 4px rgba(64, 158, 255, 0.15); }
.point-dot.end { background: #f56c6c; box-shadow: 0 0 0 4px rgba(245, 108, 108, 0.15); }

.point-name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  text-align: center;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 100%;
}

.route-line {
  flex: 1;
  height: 1px;
  background: #e4e7ed;
  position: relative;
  display: flex;
  justify-content: center;
  align-items: center;
  color: #909399;
}

.altitude-tag {
  position: absolute;
  top: -10px;
  background: #f0f2f5;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 10px;
  color: #606266;
  font-family: 'Roboto Mono';
}

.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #606266;
}

.info-item .el-icon {
  color: #909399;
}

/* 卡片底部 */
.card-footer {
  padding: 12px 20px;
  background: #fcfcfc;
  border-top: 1px solid #f5f7fa;
  display: flex;
  justify-content: space-between;
  align-items: center;
  position: relative; /* 确保定位上下文 */
  z-index: 2; /* 提升层级，防止被卡片本身的阴影或溢出隐藏遮挡 */
}

.exec-status {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #606266;
  flex-shrink: 0; /* 防止状态文字被压缩 */
}

.actions {
  display: flex;
  gap: 4px; /* 减小间距 */
  align-items: center;
  flex-wrap: nowrap; /* 不换行 */
  z-index: 10; /* 确保按钮在最上层 */
}

.status-indicator {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #dcdfe6;
}

.status-indicator.executing { background: #409eff; box-shadow: 0 0 8px rgba(64, 158, 255, 0.6); animation: pulse 2s infinite; }
.status-indicator.completed { background: #67c23a; }
.status-indicator.cancelled { background: #909399; }

@keyframes pulse {
  0% { transform: scale(1); opacity: 1; }
  50% { transform: scale(1.5); opacity: 0.5; }
  100% { transform: scale(1); opacity: 1; }
}

.pagination-wrapper {
  margin-top: 32px;
  display: flex;
  justify-content: center;
}

/* 法律声明样式复用 */
.warning-content { padding: 10px; }
.legal-text p { margin: 8px 0; line-height: 1.6; font-size: 14px; }
.highlight-red { color: #f56c6c; font-weight: 600; margin-top: 15px !important; }
.highlight-blue { color: #409eff; font-weight: 500; }
.agree-checkbox { margin-top: 20px; display: block; }

:deep(.solemn-dialog) {
  border-radius: 12px;
  overflow: hidden;
  .el-dialog__header {
    background-color: #f8f9fa;
    margin-right: 0;
    padding: 20px 24px;
    border-bottom: 1px solid #f0f0f0;
  }
  .el-dialog__title { font-weight: 700; color: #1e3c72; }
  .el-dialog__body { padding: 24px; }
  .el-dialog__footer { padding: 16px 24px; background: #f8f9fa; border-top: 1px solid #f0f0f0; }
}

/* 自定义警告弹窗样式 */
:deep(.warning-dialog-custom) {
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 20px 50px rgba(0,0,0,0.3);
}
:deep(.warning-dialog-custom .el-dialog__header) { display: none; }
:deep(.warning-dialog-custom .el-dialog__body) { padding: 0; }

.warning-header-custom {
  padding: 32px 32px 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: white;
}
.warning-icon-wrapper {
  font-size: 48px;
  color: #ff9800; /* 警示橙色 */
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  animation: pulse-warning 2s infinite;
}
@keyframes pulse-warning {
  0% { transform: scale(1); opacity: 1; }
  50% { transform: scale(1.1); opacity: 0.8; }
  100% { transform: scale(1); opacity: 1; }
}

.warning-title-custom {
  font-size: 20px;
  font-weight: 800;
  color: #1e293b;
  margin: 0;
  letter-spacing: -0.5px;
}

.warning-body-custom {
  padding: 20px 32px;
  background: white;
}
.legal-content-box {
  background: #fff7ed;
  border: 1px solid #ffedd5;
  padding: 20px;
  border-radius: 12px;
  color: #431407;
}
.legal-intro {
  margin: 0 0 10px 0;
  font-size: 14px;
  color: #9a3412;
}
.rule-list {
  font-size: 13px;
  line-height: 1.6;
  color: #7c2d12;
}
.rule-item {
  margin-bottom: 6px;
  text-align: justify;
}
.highlight-red-text {
  color: #dc2626;
  font-weight: 700;
  margin-top: 12px;
  text-align: center;
  font-size: 14px;
}

.warning-footer-custom {
  padding: 0 32px 32px;
  background: white;
}

.footer-action-row {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
}

.agree-checkbox-custom {
  white-space: normal;
  height: auto;
  margin-right: 0;
  width: 100%;
}
.agree-checkbox-custom :deep(.el-checkbox__input) {
  margin-top: 2px;
}
.agree-checkbox-custom :deep(.el-checkbox__label) {
  line-height: 1.5;
  font-size: 14px;
  color: #475569;
  font-weight: 500;
}

.confirm-btn-custom {
  width: 100%;
  height: 44px;
  border-radius: 8px;
  background: linear-gradient(135deg, #ea580c 0%, #c2410c 100%);
  color: white;
  border: none;
  font-size: 16px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 4px 15px rgba(234, 88, 12, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}
.confirm-btn-custom:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 20px rgba(234, 88, 12, 0.4);
}
.confirm-btn-custom:active {
  transform: translateY(0);
}
.confirm-btn-custom.is-disabled {
  background: #f1f5f9;
  color: #94a3b8; /* 灰色文字 */
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
  border: 1px solid #e2e8f0;
}
.countdown-text {
  font-weight: 400;
  opacity: 0.8;
}

.tip-text {
  font-size: 12px;
  color: #ef4444;
  margin-top: 8px;
  text-align: center;
  animation: fadeIn 0.3s;
}
@keyframes fadeIn {
  from { opacity: 0; transform: translateY(-5px); }
  to { opacity: 1; transform: translateY(0); }
}

/* 空域点表格样式 */
.coordinate-text {
  font-family: 'DIN Alternate', 'Roboto Mono', monospace;
  color: #303133;
  font-size: 13px;
}
</style>

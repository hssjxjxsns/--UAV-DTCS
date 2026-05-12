<template>
  <div class="landing-points-manager">
    <!-- 统计指标 -->
    <div class="stats-row">
      <div class="stat-card">
        <div class="stat-icon bg-blue"><el-icon><MapLocation /></el-icon></div>
        <div class="stat-info">
          <span class="stat-val">{{ stats.total }}</span>
          <span class="stat-lbl">总起降点</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon bg-green"><el-icon><Check /></el-icon></div>
        <div class="stat-info">
          <span class="stat-val">{{ stats.approved }}</span>
          <span class="stat-lbl">已批准</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon bg-yellow"><el-icon><Warning /></el-icon></div>
        <div class="stat-info">
          <span class="stat-val">{{ stats.pending }}</span>
          <span class="stat-lbl">待审批</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon bg-purple"><el-icon><Box /></el-icon></div>
        <div class="stat-info">
          <span class="stat-val">{{ stats.capacity }}</span>
          <span class="stat-lbl">总停机容量</span>
        </div>
      </div>
    </div>

    <!-- 顶部操作栏 -->
    <div class="manager-header">
      <div class="tabs">
        <span 
          v-for="status in statusFilters" 
          :key="status.value" 
          class="tab-item"
          :class="{ active: filterForm.approvalStatus === status.value }"
          @click="setFilterStatus(status.value)"
        >
          {{ status.label }}
        </span>
      </div>
      <div class="header-actions">
        <el-select v-model="filterForm.sourceType" placeholder="来源" clearable style="width: 120px" @change="fetchData">
          <el-option label="用户申请" value="USER" />
          <el-option label="官方建设" value="ADMIN" />
        </el-select>
        <el-input
          v-model="filterForm.keyword"
          placeholder="搜索名称或地址"
          prefix-icon="Search"
          clearable
          class="search-input"
          @keyup.enter="fetchData"
          @clear="fetchData"
        />
        <el-button type="primary" @click="openOverviewMap">
          <el-icon><MapLocation /></el-icon> 查看地图
        </el-button>
        <el-button type="primary" class="publish-btn" @click="openAddDialog">
          新增起降点
        </el-button>
      </div>
    </div>

    <!-- 列表区 -->
    <div class="content-area" v-loading="loading">
      <div v-if="tableData.length > 0" class="points-grid">
        <div v-for="point in tableData" :key="point.id" class="point-card" @click="viewDetail(point)">
          <div class="card-status-line" :class="getStatusClass(point.approvalStatus)"></div>
          <div class="card-top">
            <div class="pt-icon" :class="getPointTypeClass(point.pointType)">
              <el-icon v-if="point.pointType === 'BASE'"><OfficeBuilding /></el-icon>
              <el-icon v-else-if="point.pointType === 'AIRFIELD'"><School /></el-icon>
              <el-icon v-else><Location /></el-icon>
            </div>
            <div class="pt-title-wrap">
              <div class="pt-name">{{ point.pointName || '未命名起降点' }}</div>
              <div class="pt-type">{{ getPointTypeText(point.pointType) }}</div>
            </div>
          </div>
          
          <div class="card-body">
            <div class="info-row">
              <el-icon><LocationInformation /></el-icon>
              <span>{{ point.address || '暂无详细地址' }}</span>
            </div>
            <div class="info-row">
              <el-icon><Coordinate /></el-icon>
              <span>{{ point.latitude?.toFixed(4) }}, {{ point.longitude?.toFixed(4) }}</span>
            </div>
            <div class="info-row">
              <el-icon><Box /></el-icon>
              <span>容量: {{ point.capacity }} 架</span>
            </div>
          </div>
          
          <div class="card-footer" @click.stop>
            <div class="tags">
              <span class="status-badge" :class="getStatusClass(point.approvalStatus)">
                {{ getStatusText(point.approvalStatus) }}
              </span>
              <span class="source-badge" v-if="point.sourceType === 'ADMIN'">官方</span>
            </div>
            <div class="actions">
              <el-button v-if="point.approvalStatus === 'PENDING'" type="success" link @click="handleQuickApprove(point)">审批</el-button>
              <el-button type="primary" link @click="openEditDialog(point)">编辑</el-button>
              <el-button type="danger" link @click="handleDelete(point.id)">删除</el-button>
            </div>
          </div>
        </div>
      </div>
      <div v-else class="empty-state">
         <el-empty description="未找到相关起降点" />
      </div>

      <div class="pagination-bar" v-if="pagination.total > 0">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          :page-sizes="[12, 24, 60]"
          layout="total, sizes, prev, pager, next"
          @current-change="fetchData"
          @size-change="fetchData"
        />
      </div>
    </div>

    <!-- 全屏地图编辑器 -->
    <div v-if="editorVisible" class="fullscreen-editor">
      <div ref="pickerMapEl" class="editor-map"></div>

      <div class="editor-header">
        <div class="eh-left">
          <el-button @click="closeEditor" class="back-btn">
            <el-icon><ArrowLeft /></el-icon> 返回
          </el-button>
          <h3>{{ editorTitle }}</h3>
        </div>
        <div class="eh-right">
          <el-button @click="closeEditor">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">
            保存起降点
          </el-button>
        </div>
      </div>

      <div class="editor-panel">
        <h4 class="panel-title">起降点属性</h4>
        <el-form :model="formData" :rules="formRules" ref="formRef" label-position="top">
          <el-form-item label="起降点名称" prop="pointName">
            <el-input v-model="formData.pointName" placeholder="例如：软件园一期起降场" />
          </el-form-item>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="类型" prop="pointType">
                <el-select v-model="formData.pointType" style="width: 100%">
                  <el-option label="通用起降点" value="GENERAL" />
                  <el-option label="固定基地" value="BASE" />
                  <el-option label="临时起降点" value="TEMPORARY" />
                  <el-option label="起降场" value="AIRFIELD" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="容量 (架)" prop="capacity">
                <el-input-number v-model="formData.capacity" :min="1" style="width: 100%" controls-position="right" />
              </el-form-item>
            </el-col>
          </el-row>

          <div class="coords-box">
            <div class="coords-lbl">坐标 (点击地图自动拾取)</div>
            <el-row :gutter="16">
              <el-col :span="12">
                <el-input-number v-model="formData.longitude" :precision="6" :controls="false" placeholder="经度" style="width: 100%" @change="onCoordinateChange" />
              </el-col>
              <el-col :span="12">
                <el-input-number v-model="formData.latitude" :precision="6" :controls="false" placeholder="纬度" style="width: 100%" @change="onCoordinateChange" />
              </el-col>
            </el-row>
          </div>

          <el-form-item label="海拔高度 (m)" prop="altitude">
            <el-input-number v-model="formData.altitude" :min="0" style="width: 100%" controls-position="right" />
          </el-form-item>

          <el-form-item label="详细地址" prop="address">
            <el-input v-model="formData.address" placeholder="自动解析或手动输入" @input="onAddressChange" />
          </el-form-item>
        </el-form>
      </div>
    </div>

    <!-- 审批抽屉 -->
    <el-drawer
      v-model="approveDialogVisible"
      title="审批起降点申请"
      size="500px"
      class="custom-drawer"
      @closed="onApproveDrawerClosed"
    >
      <div v-if="currentPoint" class="approve-content">
        <div class="map-view" v-if="currentPoint.latitude">
          <div ref="approveMapEl" class="static-map"></div>
        </div>
        <div class="point-summary-box">
          <div class="name">{{ currentPoint.pointName }}</div>
          <div class="addr">{{ currentPoint.address }}</div>
        </div>
        <div class="detail-grid" style="margin-bottom: 24px;">
          <div class="d-item">
            <span class="d-lbl">类型</span>
            <span class="d-val">{{ getPointTypeText(currentPoint.pointType) }}</span>
          </div>
          <div class="d-item">
            <span class="d-lbl">容量</span>
            <span class="d-val">{{ currentPoint.capacity }} 架</span>
          </div>
          <div class="d-item">
            <span class="d-lbl">坐标</span>
            <span class="d-val">{{ currentPoint.latitude?.toFixed(5) }}, {{ currentPoint.longitude?.toFixed(5) }}</span>
          </div>
          <div class="d-item">
            <span class="d-lbl">海拔</span>
            <span class="d-val">{{ currentPoint.altitude }} m</span>
          </div>
          <div class="d-item full">
            <span class="d-lbl">来源</span>
            <span class="d-val">{{ currentPoint.sourceType === 'ADMIN' ? '官方建设' : '用户申请' }}</span>
          </div>
        </div>
        <el-form :model="approveForm" label-position="top">
          <el-form-item label="审批决定" prop="status">
            <el-radio-group v-model="approveForm.status" class="w-full">
              <el-radio-button label="APPROVED" class="w-half">同意</el-radio-button>
              <el-radio-button label="REJECTED" class="w-half">驳回</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="审批意见" prop="remark">
            <el-input
              v-model="approveForm.remark"
              type="textarea"
              :rows="4"
              placeholder="如驳回，请填写理由..."
            />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <div class="drawer-footer">
          <el-button @click="approveDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleApprove" :loading="submitting">提交审批</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 详情抽屉 -->
    <el-drawer v-model="detailVisible" title="起降点详情" size="500px" class="custom-drawer view-drawer" @closed="onDetailDrawerClosed">
      <div v-if="currentPoint" class="detail-body">
        <div class="map-view" v-if="currentPoint.latitude">
          <div ref="detailMapEl" class="static-map"></div>
        </div>
        <div class="detail-grid">
           <div class="d-item">
             <span class="d-lbl">名称</span>
             <span class="d-val">{{ currentPoint.pointName }}</span>
           </div>
           <div class="d-item">
             <span class="d-lbl">类型</span>
             <span class="d-val">{{ getPointTypeText(currentPoint.pointType) }}</span>
           </div>
           <div class="d-item full">
             <span class="d-lbl">地址</span>
             <span class="d-val">{{ currentPoint.address }}</span>
           </div>
           <div class="d-item">
             <span class="d-lbl">坐标</span>
             <span class="d-val">{{ currentPoint.latitude?.toFixed(5) }}, {{ currentPoint.longitude?.toFixed(5) }}</span>
           </div>
           <div class="d-item">
             <span class="d-lbl">海拔</span>
             <span class="d-val">{{ currentPoint.altitude }} m</span>
           </div>
           <div class="d-item">
             <span class="d-lbl">容量</span>
             <span class="d-val">{{ currentPoint.capacity }} 架</span>
           </div>
           <div class="d-item">
             <span class="d-lbl">状态</span>
             <span class="d-val">
                <span class="status-badge" :class="getStatusClass(currentPoint.approvalStatus)">
                  {{ getStatusText(currentPoint.approvalStatus) }}
                </span>
             </span>
           </div>
        </div>
      </div>
    </el-drawer>

    <!-- 概览地图弹窗 -->
    <el-dialog
      v-model="overviewMapVisible"
      title="起降点地图概览"
      width="calc(95% - 510px)"
      top="2vh"
      class="overview-map-dialog"
      :close-on-click-modal="false"
    >
      <div class="overview-map-container">
        <div ref="overviewMapEl" class="overview-map"></div>
      </div>
    </el-dialog>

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
        <el-form-item label="审批状态">
          <el-checkbox-group v-model="exportForm.approvalStatus">
            <el-checkbox label="">全部</el-checkbox>
            <el-checkbox label="PENDING">待审批</el-checkbox>
            <el-checkbox label="APPROVED">已批准</el-checkbox>
            <el-checkbox label="REJECTED">已拒绝</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="起降点类型">
          <el-checkbox-group v-model="exportForm.pointType">
            <el-checkbox label="">全部</el-checkbox>
            <el-checkbox label="GENERAL">通用起降点</el-checkbox>
            <el-checkbox label="BASE">固定基地</el-checkbox>
            <el-checkbox label="TEMPORARY">临时起降点</el-checkbox>
            <el-checkbox label="AIRFIELD">起降场</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="来源类型">
          <el-checkbox-group v-model="exportForm.sourceType">
            <el-checkbox label="">全部</el-checkbox>
            <el-checkbox label="USER">用户申请</el-checkbox>
            <el-checkbox label="ADMIN">官方建设</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="导出字段">
          <el-checkbox-group v-model="exportForm.fields">
            <el-checkbox label="pointName">起降点名称</el-checkbox>
            <el-checkbox label="pointType">类型</el-checkbox>
            <el-checkbox label="address">详细地址</el-checkbox>
            <el-checkbox label="longitude">经度</el-checkbox>
            <el-checkbox label="latitude">纬度</el-checkbox>
            <el-checkbox label="altitude">海拔高度</el-checkbox>
            <el-checkbox label="capacity">容量</el-checkbox>
            <el-checkbox label="approvalStatus">审批状态</el-checkbox>
            <el-checkbox label="sourceType">来源</el-checkbox>
            <el-checkbox label="createTime">创建时间</el-checkbox>
            <el-checkbox label="updateTime">更新时间</el-checkbox>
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
          <el-button type="primary" @click="handleExport" :loading="exporting">
            <el-icon><Download /></el-icon> 开始导出
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Location, MapLocation, Coordinate, Box, View, Edit, Delete, Check, OfficeBuilding, School, ArrowLeft, Warning, LocationInformation, Download } from '@element-plus/icons-vue'
import request from '@/utils/request'
import 'leaflet/dist/leaflet.css'
import L from 'leaflet'

const route = useRoute()
const loading = ref(false)
const submitting = ref(false)
const exporting = ref(false)
const tableData = ref([])
const approveDialogVisible = ref(false)
const detailVisible = ref(false)
const overviewMapVisible = ref(false)
const exportDialogVisible = ref(false)
const isEditing = ref(false)
const currentPoint = ref(null)
const editorVisible = ref(false)
const editorTitle = ref('新增起降点')

const formRef = ref()

const pickerMapEl = ref(null)
const detailMapEl = ref(null)
const approveMapEl = ref(null)
const overviewMapEl = ref(null)
let pickerMap = null
let detailMap = null
let approveMap = null
let overviewMap = null
let overviewLayerGroup = null
let pickerMarker = null
let detailMapLayers = []
let approveMapLayers = []

const filterForm = reactive({
  sourceType: '',
  approvalStatus: '',
  keyword: ''
})

const pagination = reactive({
  page: 1,
  size: 12,
  total: 0
})

const stats = computed(() => {
  const total = tableData.value.length
  const approved = tableData.value.filter(p => p.approvalStatus === 'APPROVED').length
  const pending = tableData.value.filter(p => p.approvalStatus === 'PENDING').length
  const capacity = tableData.value.reduce((s, p) => s + (Number(p.capacity) || 0), 0)
  return { total, approved, pending, capacity }
})

const statusFilters = [
  { label: '全部', value: '' },
  { label: '待审批', value: 'PENDING' },
  { label: '已批准', value: 'APPROVED' },
  { label: '已拒绝', value: 'REJECTED' }
]

const formData = reactive({
  id: null,
  pointName: '',
  pointType: 'GENERAL',
  longitude: null,
  latitude: null,
  address: '',
  altitude: 0,
  capacity: 10
})

const approveForm = reactive({
  status: 'APPROVED',
  remark: ''
})

const exportForm = reactive({
  timeRange: 'all',
  dateRange: [],
  approvalStatus: [],
  pointType: [],
  sourceType: [],
  fields: ['pointName', 'pointType', 'address', 'longitude', 'latitude', 'capacity', 'approvalStatus', 'sourceType'],
  format: 'excel'
})

const formRules = {
  pointName: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  pointType: [{ required: true, message: '请选择类型', trigger: 'change' }],
  longitude: [{ required: true, message: '必填', trigger: 'blur' }],
  latitude: [{ required: true, message: '必填', trigger: 'blur' }],
  address: [{ required: true, message: '请输入地址', trigger: 'blur' }]
}

const getPointTypeText = (type) => ({ 'GENERAL': '通用起降点', 'BASE': '固定基地', 'TEMPORARY': '临时起降点', 'AIRFIELD': '起降场' }[type] || type)
const getStatusText = (status) => ({ 'PENDING': '待审批', 'APPROVED': '已批准', 'REJECTED': '已拒绝' }[status] || status)
const getStatusClass = (status) => ({ 'PENDING': 'status-pending', 'APPROVED': 'status-approved', 'REJECTED': 'status-rejected' }[status] || 'status-default')
const getPointTypeClass = (type) => ({ 'GENERAL': 'type-general', 'BASE': 'type-base', 'TEMPORARY': 'type-temp', 'AIRFIELD': 'type-airfield' }[type] || 'type-general')

const setFilterStatus = (status) => {
  filterForm.approvalStatus = status
  fetchData()
}

const fetchData = async () => {
  loading.value = true
  try {
    const hasKeyword = filterForm.keyword && filterForm.keyword.trim()
    const hasFilters = filterForm.sourceType || filterForm.approvalStatus
    
    if (hasKeyword || hasFilters) {
      const searchData = {
        pointName: hasKeyword ? filterForm.keyword : undefined,
        address: hasKeyword ? filterForm.keyword : undefined,
        sourceType: filterForm.sourceType || undefined,
        approvalStatus: filterForm.approvalStatus || undefined
      }
      const response = await request.post('/landing-points/search', searchData)
      tableData.value = response.data || []
      pagination.total = response.total || tableData.value.length
    } else {
      const response = await request.get('/landing-points/list')
      tableData.value = response.data || []
      pagination.total = response.total || tableData.value.length
    }
  } catch (error) {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

const initPickerMap = async () => {
  await nextTick()
  if (pickerMap) pickerMap.remove()

  pickerMap = L.map(pickerMapEl.value, { zoomControl: false }).setView([28.112, 112.983], 12)
  L.tileLayer('https://webrd02.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=7&x={x}&y={y}&z={z}', { maxZoom: 19 }).addTo(pickerMap)
  
  if (formData.latitude && formData.longitude) {
    pickerMap.setView([formData.latitude, formData.longitude], 15)
    pickerMarker = L.marker([formData.latitude, formData.longitude]).addTo(pickerMap)
  }

  pickerMap.on('click', (e) => {
    const { lat, lng } = e.latlng
    formData.latitude = lat
    formData.longitude = lng
    onCoordinateChange()
    reverseGeocode(lat, lng)
  })
}

const onCoordinateChange = () => {
  if (formData.latitude && formData.longitude && pickerMap) {
    pickerMap.setView([formData.latitude, formData.longitude], 15)
    if (pickerMarker) pickerMarker.setLatLng([formData.latitude, formData.longitude])
    else pickerMarker = L.marker([formData.latitude, formData.longitude]).addTo(pickerMap)
  }
}

const reverseGeocode = async (lat, lng) => {
  try {
    const res = await request.get('/location/reverse', { params: { lng, lat } })
    const payload = res?.data?.data || res?.data
    const formatted = payload?.formatted_address || payload?.formattedAddress || payload?.address
    if (formatted) {
      formData.address = formatted
    } else if (payload && typeof payload === 'string') {
      formData.address = payload
    }
  } catch {}
}

let addressTimer = null
const onAddressChange = () => {
  if (addressTimer) clearTimeout(addressTimer)
  addressTimer = setTimeout(async () => {
    const addr = formData.address?.trim()
    if (!addr || !pickerMap) return
    try {
      const res = await request.post('/location/search', { keyword: addr })
      if (res.data?.data?.length > 0) {
        const top = res.data.data[0]
        if (top.location) {
          const [lng, lat] = top.location.split(',').map(Number)
          if (Number.isFinite(lat) && Number.isFinite(lng)) {
            formData.latitude = lat
            formData.longitude = lng
            onCoordinateChange()
          }
        }
      }
    } catch {}
  }, 800)
}

const initDetailMap = async () => {
  await nextTick()
  if (detailMap) {
    detailMapLayers.forEach(layer => detailMap.removeLayer(layer))
    detailMapLayers = []
  }
  if (!currentPoint.value?.latitude) return
  if (!detailMap) {
    detailMap = L.map(detailMapEl.value, { zoomControl: false }).setView([currentPoint.value.latitude, currentPoint.value.longitude], 15)
    L.tileLayer('https://webrd02.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=7&x={x}&y={y}&z={z}', { maxZoom: 19 }).addTo(detailMap)
  } else {
    detailMap.setView([currentPoint.value.latitude, currentPoint.value.longitude], 15)
    detailMap.invalidateSize()
  }
  const marker = L.marker([currentPoint.value.latitude, currentPoint.value.longitude]).addTo(detailMap)
  detailMapLayers.push(marker)
}

const initApproveMap = async () => {
  await nextTick()
  if (approveMap) {
    approveMapLayers.forEach(layer => approveMap.removeLayer(layer))
    approveMapLayers = []
  }
  if (!currentPoint.value?.latitude) return
  if (!approveMap) {
    approveMap = L.map(approveMapEl.value, { zoomControl: false }).setView([currentPoint.value.latitude, currentPoint.value.longitude], 15)
    L.tileLayer('https://webrd02.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=7&x={x}&y={y}&z={z}', { maxZoom: 19 }).addTo(approveMap)
  } else {
    approveMap.setView([currentPoint.value.latitude, currentPoint.value.longitude], 15)
    approveMap.invalidateSize()
  }
  const marker = L.marker([currentPoint.value.latitude, currentPoint.value.longitude]).addTo(approveMap)
  approveMapLayers.push(marker)
}

const openAddDialog = async () => {
  isEditing.value = false
  editorTitle.value = '新增起降点'
  Object.assign(formData, { id: null, pointName: '', pointType: 'GENERAL', longitude: null, latitude: null, address: '', altitude: 0, capacity: 10 })
  if(formRef.value) formRef.value.clearValidate()
  editorVisible.value = true
  await nextTick()
  initPickerMap()
}

const openEditDialog = async (row) => {
  isEditing.value = true
  editorTitle.value = '编辑起降点'
  Object.assign(formData, {
    id: row.id, pointName: row.pointName, pointType: row.pointType,
    longitude: Number(row.longitude), latitude: Number(row.latitude),
    address: row.address, altitude: row.altitude, capacity: row.capacity
  })
  editorVisible.value = true
  await nextTick()
  initPickerMap()
}

const closeEditor = () => {
  editorVisible.value = false
  // 清理地图实例，防止事件监听器残留
  if (pickerMap) {
    pickerMap.remove()
    pickerMap = null
    pickerMarker = null
  }
}

const handleSubmit = async () => {
  await formRef.value.validate()
  submitting.value = true
  try {
    const payload = { ...formData, sourceType: 'ADMIN', approvalStatus: 'APPROVED' }
    if (isEditing.value) await request.put(`/landing-points/${formData.id}`, payload)
    else await request.post('/landing-points', payload)
    ElMessage.success('保存成功')
    closeEditor()
    fetchData()
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    submitting.value = false
  }
}

const handleQuickApprove = async (row) => {
  currentPoint.value = row
  approveForm.status = 'APPROVED'
  approveForm.remark = ''
  approveDialogVisible.value = true
  await nextTick()
  initApproveMap()
}

const handleApprove = async () => {
  if (approveForm.status === 'REJECTED' && !approveForm.remark) return ElMessage.warning('请填写驳回理由')
  submitting.value = true
  try {
    await request.put(`/landing-points/${currentPoint.value.id}/approve`, approveForm)
    ElMessage.success('审批完成')
    approveDialogVisible.value = false
    fetchData()
  } catch(e) {
    ElMessage.error('审批失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (id) => {
  await ElMessageBox.confirm('确认删除此起降点？', '删除确认', { type: 'warning', confirmButtonText: '删除', confirmButtonClass: 'el-button--danger' })
  await request.delete(`/landing-points/${id}`)
  ElMessage.success('已删除')
  fetchData()
}

const viewDetail = async (row) => {
  currentPoint.value = row
  detailVisible.value = true
  await nextTick()
  initDetailMap()
}

const onDetailDrawerClosed = () => {
  // 清理详情地图实例，防止事件监听器残留
  if (detailMap) {
    detailMapLayers.forEach(layer => detailMap.removeLayer(layer))
    detailMapLayers = []
    detailMap.remove()
    detailMap = null
  }
}

const onApproveDrawerClosed = () => {
  // 清理审批地图实例，防止事件监听器残留
  if (approveMap) {
    approveMapLayers.forEach(layer => approveMap.removeLayer(layer))
    approveMapLayers = []
    approveMap.remove()
    approveMap = null
  }
}

const openOverviewMap = async () => {
  overviewMapVisible.value = true
  await nextTick()
  initOverviewMap()
}

const initOverviewMap = () => {
  if (overviewMap) overviewMap.remove()

  overviewMap = L.map(overviewMapEl.value, { zoomControl: false }).setView([28.112, 112.983], 12)
  L.tileLayer('https://webrd02.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=7&x={x}&y={y}&z={z}', { maxZoom: 19 }).addTo(overviewMap)
  L.control.zoom({ position: 'topright' }).addTo(overviewMap)

  overviewLayerGroup = L.layerGroup().addTo(overviewMap)

  const bounds = L.latLngBounds([])
  let hasLayers = false

  tableData.value.forEach(point => {
    if (!point.latitude || !point.longitude) return

    const color = getPointColor(point.pointType, point.approvalStatus)

    // 创建标记图标 - 简洁的针形标记
    const markerIcon = L.divIcon({
      className: 'landing-point-marker',
      html: `
        <div style="
          position: relative;
        ">
          <div style="
            width: 28px;
            height: 28px;
            background: ${color};
            border-radius: 50% 50% 50% 0;
            transform: rotate(-45deg);
            border: 3px solid white;
            box-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
            position: relative;
            z-index: 2;
          "></div>
          <div style="
            position: absolute;
            top: 8px;
            left: 8px;
            width: 10px;
            height: 10px;
            background: white;
            border-radius: 50%;
            z-index: 3;
          "></div>
        </div>
      `,
      iconSize: [28, 28],
      iconAnchor: [14, 28]
    })

    const marker = L.marker([point.latitude, point.longitude], { icon: markerIcon, interactive: true })

    // 添加名称标签
    const labelIcon = L.divIcon({
      className: 'landing-point-label',
      html: `
        <div style="
          background: rgba(255, 255, 255, 0.95);
          padding: 4px 10px;
          border-radius: 4px;
          border: 1.5px solid ${color};
          color: ${color};
          font-size: 12px;
          font-weight: 600;
          white-space: nowrap;
          box-shadow: 0 2px 6px rgba(0, 0, 0, 0.15);
          max-width: 120px;
          overflow: hidden;
          text-overflow: ellipsis;
          pointer-events: none;
        ">
          ${point.pointName || '未命名'}
        </div>
      `,
      iconSize: [120, 30],
      iconAnchor: [60, -15]
    })
    const labelMarker = L.marker([point.latitude, point.longitude], { icon: labelIcon, interactive: false })

    // 绑定弹出信息
    const popupContent = `
      <div style="min-width: 200px; padding: 8px 0;">
        <div style="font-weight: 600; color: #111827; margin-bottom: 6px;">${point.pointName || '未命名'}</div>
        <div style="font-size: 13px; color: #6b7280; margin-bottom: 4px;">${point.address || '暂无地址'}</div>
        <div style="font-size: 12px; color: #9ca3af; margin-bottom: 2px;">类型: ${getPointTypeText(point.pointType)}</div>
        <div style="font-size: 12px; color: #9ca3af; margin-bottom: 2px;">容量: ${point.capacity} 架</div>
        <div style="font-size: 12px; color: #9ca3af;">状态: ${getStatusText(point.approvalStatus)}</div>
      </div>
    `
    marker.bindPopup(popupContent)

    marker.addTo(overviewLayerGroup)
    labelMarker.addTo(overviewLayerGroup)
    bounds.extend([point.latitude, point.longitude])
    hasLayers = true
  })

  if (hasLayers) {
    overviewMap.fitBounds(bounds, { padding: [50, 50], maxZoom: 15 })
  }
}

const getPointColor = (pointType, approvalStatus) => {
  if (approvalStatus === 'PENDING') return '#f59e0b'
  if (approvalStatus === 'REJECTED') return '#ef4444'

  const colors = {
    'GENERAL': '#3b82f6',
    'BASE': '#16a34a',
    'TEMPORARY': '#d97706',
    'AIRFIELD': '#8b5cf6'
  }
  return colors[pointType] || '#6b7280'
}

const openExportDialog = () => {
  // 重置导出表单
  exportForm.timeRange = 'all'
  exportForm.dateRange = []
  exportForm.approvalStatus = []
  exportForm.pointType = []
  exportForm.sourceType = []
  exportForm.fields = ['pointName', 'pointType', 'address', 'longitude', 'latitude', 'capacity', 'approvalStatus', 'sourceType']
  exportForm.format = 'excel'
  exportDialogVisible.value = true
}

const handleExport = async () => {
  // 验证
  if (exportForm.fields.length === 0) {
    return ElMessage.warning('请至少选择一个导出字段')
  }

  if (exportForm.timeRange === 'custom' && (!exportForm.dateRange || exportForm.dateRange.length !== 2)) {
    return ElMessage.warning('请选择自定义时间范围')
  }

  exporting.value = true
  try {
    // 构建查询参数
    const params = {
      format: exportForm.format,
      fields: exportForm.fields.join(','),
      approvalStatus: exportForm.approvalStatus.filter(s => s !== '').join(',') || undefined,
      pointType: exportForm.pointType.filter(t => t !== '').join(',') || undefined,
      sourceType: exportForm.sourceType.filter(s => s !== '').join(',') || undefined
    }

    // 处理时间范围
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

    // 调用导出API
    const response = await request.get('/landing-points/export', { params, responseType: 'blob' })

    // 创建下载链接
    const url = window.URL.createObjectURL(new Blob([response]))
    const link = document.createElement('a')
    link.href = url
    const filename = `起降点数据_${new Date().getTime()}.${exportForm.format === 'excel' ? 'xlsx' : 'csv'}`
    link.setAttribute('download', filename)
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)

    ElMessage.success('导出成功')
    exportDialogVisible.value = false
  } catch (error) {
    ElMessage.error('导出失败: ' + (error.message || '未知错误'))
  } finally {
    exporting.value = false
  }
}

onMounted(() => {
  const statusParam = route.query.approvalStatus
  if (statusParam) filterForm.approvalStatus = statusParam
  fetchData()
})

onUnmounted(() => {
  // 清理所有地图实例，防止事件监听器残留
  if (pickerMap) {
    pickerMap.remove()
    pickerMap = null
    pickerMarker = null
  }
  if (detailMap) {
    detailMapLayers.forEach(layer => detailMap.removeLayer(layer))
    detailMapLayers = []
    detailMap.remove()
    detailMap = null
  }
  if (approveMap) {
    approveMapLayers.forEach(layer => approveMap.removeLayer(layer))
    approveMapLayers = []
    approveMap.remove()
    approveMap = null
  }
  if (overviewMap) {
    overviewMap.remove()
    overviewMap = null
    overviewLayerGroup = null
  }
})
</script>

<style scoped>
.landing-points-manager {
  padding: 24px;
  background: #f8f9fa;
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

/* 统计卡片 */
.stats-row {
  display: flex;
  gap: 16px;
  margin-bottom: 24px;
}
.stat-card {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e5e7eb;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
}
.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: #fff;
}
.bg-blue { background: #0ea5e9; }
.bg-green { background: #10b981; }
.bg-yellow { background: #f59e0b; }
.bg-purple { background: #8b5cf6; }

.stat-info {
  display: flex;
  flex-direction: column;
}
.stat-val {
  font-size: 24px;
  font-weight: 700;
  color: #111827;
  line-height: 1.2;
}
.stat-lbl {
  font-size: 13px;
  color: #6b7280;
}

/* 工具栏 */
.manager-header {
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e5e7eb;
  padding: 16px 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}
.tabs {
  display: flex;
  gap: 12px;
}
.tab-item {
  font-size: 14px;
  color: #4b5563;
  cursor: pointer;
  padding: 4px 12px;
  border-bottom: 2px solid transparent;
  white-space: nowrap;
}
.tab-item:hover { color: #111827; }
.tab-item.active {
  color: #0ea5e9;
  font-weight: 500;
  border-bottom-color: #0ea5e9;
}
.header-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}
.search-input { width: 240px; }
.publish-btn { background-color: #111827; border-color: #111827; }
.publish-btn:hover { background-color: #374151; border-color: #374151; }

/* 列表区 */
.content-area {
  flex: 1;
  display: flex;
  flex-direction: column;
}
.points-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
}
.point-card {
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e5e7eb;
  position: relative;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.2s;
  display: flex;
  flex-direction: column;
}
.point-card:hover {
  border-color: #cbd5e1;
  box-shadow: 0 4px 12px rgba(0,0,0,0.05);
}
.card-status-line {
  position: absolute;
  top: 0; left: 0; bottom: 0;
  width: 4px;
}
.card-status-line.status-pending { background: #f59e0b; }
.card-status-line.status-approved { background: #10b981; }
.card-status-line.status-rejected { background: #ef4444; }

.card-top {
  padding: 16px 16px 12px 20px;
  display: flex;
  align-items: center;
  gap: 12px;
  border-bottom: 1px solid #f3f4f6;
}
.pt-icon {
  width: 40px; height: 40px;
  border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  font-size: 20px;
}
.type-general { background: #eff6ff; color: #3b82f6; }
.type-base { background: #f0fdf4; color: #16a34a; }
.type-temp { background: #fffbeb; color: #d97706; }
.type-airfield { background: #f5f3ff; color: #8b5cf6; }

.pt-title-wrap {
  flex: 1;
  min-width: 0;
}
.pt-name {
  font-size: 15px;
  font-weight: 600;
  color: #111827;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
  margin-bottom: 4px;
}
.pt-type { font-size: 12px; color: #6b7280; }

.card-body {
  padding: 16px 16px 16px 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  flex: 1;
}
.info-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-size: 13px;
  color: #4b5563;
}
.info-row .el-icon {
  margin-top: 2px;
  color: #9ca3af;
}

.card-footer {
  padding: 12px 16px 12px 20px;
  background: #f9fafb;
  border-top: 1px solid #f3f4f6;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.tags {
  display: flex;
  gap: 8px;
}
.status-badge {
  font-size: 12px; padding: 2px 8px; border-radius: 4px; font-weight: 500;
}
.status-pending { background: #fef3c7; color: #d97706; }
.status-approved { background: #dcfce7; color: #16a34a; }
.status-rejected { background: #fee2e2; color: #dc2626; }
.source-badge {
  font-size: 12px; padding: 2px 8px; border-radius: 4px;
  background: #f3f4f6; color: #4b5563;
}

.actions {
  display: flex;
  gap: 8px;
}

.pagination-bar {
  margin-top: 24px;
  display: flex;
  justify-content: center;
}

/* 全屏编辑器 */
.fullscreen-editor {
  position: fixed; inset: 0; z-index: 9999;
  background: #fff;
  display: flex;
}
.editor-map {
  flex: 1; height: 100%;
}
.editor-header {
  position: absolute; top: 20px; left: 20px; right: 440px;
  display: flex; justify-content: space-between; align-items: center;
  z-index: 10000;
  pointer-events: none;
}
.eh-left { display: flex; align-items: center; gap: 16px; pointer-events: auto; }
.back-btn { background: #fff; border: 1px solid #e5e7eb; box-shadow: 0 2px 4px rgba(0,0,0,0.05); }
.eh-left h3 { margin: 0; font-size: 18px; color: #111827; text-shadow: 0 1px 2px #fff; }
.eh-right { pointer-events: auto; display: flex; gap: 12px; }

.editor-panel {
  width: 400px;
  background: #fff;
  border-left: 1px solid #e5e7eb;
  padding: 24px;
  overflow-y: auto;
  box-shadow: -4px 0 16px rgba(0,0,0,0.05);
  z-index: 10000;
}
.panel-title { margin: 0 0 24px 0; font-size: 18px; color: #111827; }
.coords-box { margin-bottom: 18px; }
.coords-lbl { font-size: 14px; color: #374151; margin-bottom: 8px; font-weight: 500; }

/* 抽屉样式 */
.custom-drawer :deep(.el-drawer__header) {
  margin-bottom: 0; padding: 20px 24px; border-bottom: 1px solid #e5e7eb;
  color: #111827; font-weight: 600;
}
.drawer-footer {
  padding: 16px 24px; border-top: 1px solid #e5e7eb;
  display: flex; justify-content: flex-end; gap: 12px;
}
.approve-content { padding: 24px; padding-top: 0; }
.point-summary-box { background: #f9fafb; padding: 16px; border-radius: 6px; margin-bottom: 24px; border: 1px solid #e5e7eb; }
.point-summary-box .name { font-weight: 600; color: #111827; margin-bottom: 4px; }
.point-summary-box .addr { font-size: 13px; color: #6b7280; }
.w-full { width: 100%; display: flex; }
.w-half { flex: 1; text-align: center; }
.w-half :deep(.el-radio-button__inner) { width: 100%; }

/* 详情抽屉和审批抽屉共用样式 */
.detail-body { padding: 24px; }
.map-view { height: 200px; border-radius: 8px; overflow: hidden; margin-bottom: 24px; border: 1px solid #e5e7eb; }
.static-map { width: 100%; height: 100%; }
.detail-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
.d-item { display: flex; flex-direction: column; gap: 4px; }
.d-item.full { grid-column: span 2; }
.d-lbl { font-size: 13px; color: #6b7280; }
.d-val { font-size: 14px; color: #111827; font-weight: 500; }

/* 概览地图弹窗样式 */
.overview-map-dialog :deep(.el-dialog__body) {
  padding: 0;
}
.overview-map-container {
  width: 100%;
  height: 870px !important;
  position: relative;
}
.overview-map {
  width: 100%;
  height: 100%;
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
</style>
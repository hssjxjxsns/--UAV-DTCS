<template>
  <div class="airspace-manager">
    <!-- ========== 主页面：左侧列表 + 右侧地图 ========== -->
    <template v-if="!editorVisible">
      <!-- Sidebar List -->
      <div class="sidebar">
        <div class="sidebar-header">
          <div class="header-title">
            <h2>空域管理</h2>
            <span class="count-badge">{{ tableData.length }}</span>
          </div>
          <el-button type="primary" :icon="Plus" circle @click="handleAdd" class="add-btn" />
        </div>
        
        <div class="sidebar-search">
          <el-input 
            v-model="searchKeyword" 
            placeholder="搜索空域名称..." 
            :prefix-icon="Search" 
            clearable 
            class="search-input"
          />
        </div>

        <div class="filter-tabs">
          <span 
            v-for="type in filterTypes" 
            :key="type.value"
            class="filter-tab"
            :class="{ active: currentFilter === type.value }"
            @click="currentFilter = type.value"
          >
            {{ type.label }}
          </span>
        </div>

        <div class="zone-list custom-scrollbar" v-loading="loading">
          <div 
            v-for="zone in filteredList" 
            :key="zone.id" 
            class="zone-card"
            :class="{ active: selectedZoneId === zone.id }"
            @click="selectZone(zone)"
            @mouseenter="highlightZone(zone)"
            @mouseleave="unhighlightZone(zone)"
          >
            <div class="zone-card-header">
              <div class="zone-title-row">
                <span class="zone-name" :title="zone.airspaceName">{{ zone.airspaceName }}</span>
                <el-tag size="small" :type="getTypeColor(zone.airspaceType)" effect="light" round>
                  {{ getShortTypeText(zone.airspaceType) }}
                </el-tag>
              </div>
              <div class="zone-shape-icon" :title="zone.shapeType">
                <el-icon v-if="zone.shapeType === 'CIRCLE'"><Aim /></el-icon>
                <el-icon v-else><Connection /></el-icon>
              </div>
            </div>

            <div class="zone-card-body">
              <div class="info-grid">
                <div class="info-item">
                  <el-icon><Top /></el-icon>
                  <span>{{ zone.minAltitude }}m - {{ zone.maxAltitude }}m</span>
                </div>
                <div class="info-item">
                  <el-icon><Place /></el-icon>
                  <span>{{ zone.shapeType === 'CIRCLE' ? '圆形区域' : '多边形区域' }}</span>
                </div>
              </div>
              <div class="zone-desc" v-if="zone.description">{{ zone.description }}</div>
            </div>

            <div class="zone-card-footer">
              <div class="status-switch" @click.stop>
                <el-switch
                  v-model="zone.status"
                  :active-value="1"
                  :inactive-value="0"
                  size="small"
                  active-color="var(--admin-success, #52c41a)"
                  inactive-color="var(--admin-danger, #f5222d)"
                  @change="handleStatusChange(zone)"
                />
                <span class="status-label">{{ zone.status === 1 ? '启用' : '禁用' }}</span>
              </div>
              <div class="action-buttons">
                <el-button link type="primary" size="small" @click.stop="handleEdit(zone)">编辑</el-button>
                <el-button link type="danger" size="small" @click.stop="handleDelete(zone)">删除</el-button>
              </div>
            </div>
          </div>
          
          <div v-if="filteredList.length === 0 && !loading" class="empty-state">
            <el-empty description="未找到相关空域" :image-size="80" />
          </div>
        </div>
      </div>

      <!-- Main Map -->
      <div class="main-map-container">
        <div id="overviewMap" class="map-view"></div>
        <div class="map-legend">
          <div class="legend-item"><span class="dot success"></span> 开放区</div>
          <div class="legend-item"><span class="dot primary"></span> 管制区</div>
          <div class="legend-item"><span class="dot warning"></span> 限制区</div>
          <div class="legend-item"><span class="dot danger"></span> 禁飞区</div>
        </div>
      </div>
    </template>

    <!-- ========== 全屏编辑器：地图铺满，表单浮在上方 ========== -->
    <div v-else class="fullscreen-editor">
      <!-- 全屏地图 -->
      <div id="airspaceEditorMap" class="fs-editor-map"></div>

      <!-- 顶部工具栏 -->
      <div class="fs-top-bar">
        <div class="fs-top-left">
          <el-button @click="closeEditor" class="fs-back-btn">
            <el-icon><ArrowLeft /></el-icon>
            <span>返回</span>
          </el-button>
          <div class="fs-title-divider"></div>
          <h3 class="fs-page-title">{{ dialogTitle }}</h3>
        </div>
        <div class="fs-top-right">
          <el-button @click="closeEditor">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">
            <el-icon><Check /></el-icon>
            <span>保存空域</span>
          </el-button>
        </div>
      </div>

      <!-- 地图上的绘制工具栏 -->
      <div class="fs-draw-toolbar">
        <div class="fs-draw-tools">
          <LocationSearch @select="handleSearchResultSelect" />
          <div class="fs-tools-divider"></div>
          <el-tooltip content="开始绘制" placement="bottom">
            <el-button :type="isDrawing ? 'primary' : 'default'" :icon="EditPen" @click="startDraw" class="fs-tool-btn">
              {{ isDrawing ? '绘制中' : '绘制' }}
            </el-button>
          </el-tooltip>
          <el-tooltip content="撤销上一步" placement="bottom">
            <el-button :icon="Back" @click="undoDraw" :disabled="!canUndo" class="fs-tool-btn" />
          </el-tooltip>
          <el-tooltip content="清除所有" placement="bottom">
            <el-button :icon="Delete" @click="clearDraw" class="fs-tool-btn" />
          </el-tooltip>
          <el-button v-if="isDrawing" type="success" @click="finishDraw" class="fs-tool-btn">
            <el-icon><Check /></el-icon>
            完成绘制
          </el-button>
        </div>
      </div>

      <!-- 地图底部绘制提示 -->
      <div class="fs-draw-hint" v-if="isDrawing">
        <el-icon><InfoFilled /></el-icon>
        {{ form.shapeType === 'POLYGON' ? '点击地图添加多边形顶点，至少3个点' : '点击地图设置圆心位置' }}
      </div>

      <!-- 右侧浮动表单面板 -->
      <div class="fs-form-panel custom-scrollbar" :class="{ collapsed: formPanelCollapsed }">
        <div class="fs-panel-toggle" @click="formPanelCollapsed = !formPanelCollapsed">
          <el-icon><component :is="formPanelCollapsed ? 'DArrowLeft' : 'DArrowRight'" /></el-icon>
        </div>
        <div class="fs-panel-content" v-show="!formPanelCollapsed">
          <div class="fs-panel-header">
            <el-icon><EditPen /></el-icon>
            <span>空域信息</span>
          </div>

          <el-form :model="form" :rules="rules" ref="formRef" label-position="top" class="fs-form">
            <div class="form-section">
              <h5 class="section-header">基础信息</h5>
              <el-form-item label="空域名称" prop="airspaceName">
                <el-input v-model="form.airspaceName" placeholder="给空域起个名字" />
              </el-form-item>
              
              <div class="form-row">
                <el-form-item label="空域类型" prop="airspaceType" style="flex: 1">
                  <el-select v-model="form.airspaceType" placeholder="选择类型" style="width: 100%" :teleported="false">
                    <el-option label="开放区" value="OPEN" />
                    <el-option label="管制区" value="CONTROLLED" />
                    <el-option label="限制区" value="RESTRICTED" />
                    <el-option label="禁飞区" value="PROHIBITED" />
                  </el-select>
                </el-form-item>
                <el-form-item label="形状" prop="shapeType" style="flex: 1">
                  <el-radio-group v-model="form.shapeType" @change="handleShapeTypeChange" class="shape-radio-group">
                    <el-radio-button label="POLYGON">
                      <el-icon><Connection /></el-icon> 多边形
                    </el-radio-button>
                    <el-radio-button label="CIRCLE">
                      <el-icon><Aim /></el-icon> 圆形
                    </el-radio-button>
                  </el-radio-group>
                </el-form-item>
              </div>

              <div class="form-row">
                <el-form-item label="最低高度 (m)" prop="minAltitude" style="flex: 1">
                  <el-input-number v-model="form.minAltitude" :min="0" style="width: 100%" />
                </el-form-item>
                <el-form-item label="最高高度 (m)" prop="maxAltitude" style="flex: 1">
                  <el-input-number v-model="form.maxAltitude" :min="0" style="width: 100%" />
                </el-form-item>
              </div>

              <el-form-item label="描述说明" prop="description">
                <el-input v-model="form.description" type="textarea" :rows="2" placeholder="可选：添加描述..." />
              </el-form-item>
            </div>

            <div class="form-section" v-if="form.airspaceType === 'PROHIBITED'">
              <h5 class="section-header danger">
                <el-icon><WarningFilled /></el-icon>
                禁飞规则
              </h5>
              <el-form-item label="禁飞原因" prop="noFlyReason">
                <el-input v-model="form.noFlyReason" placeholder="为何禁飞？" />
              </el-form-item>
              <div class="form-row">
                <el-form-item label="开始时间" prop="noFlyStartTime" style="flex: 1">
                  <el-date-picker v-model="form.noFlyStartTime" type="datetime" style="width: 100%" value-format="YYYY-MM-DDTHH:mm:ss" />
                </el-form-item>
                <el-form-item label="结束时间" prop="noFlyEndTime" style="flex: 1">
                  <el-date-picker v-model="form.noFlyEndTime" type="datetime" style="width: 100%" value-format="YYYY-MM-DDTHH:mm:ss" />
                </el-form-item>
              </div>
            </div>

            <div class="form-section">
              <h5 class="section-header">
                <el-icon><Position /></el-icon>
                几何数据
              </h5>
              <div v-if="form.shapeType === 'POLYGON'" class="geo-data-box">
                <div class="geo-header">
                  <span>顶点坐标 ({{ validPointCount }})</span>
                  <el-button link type="primary" size="small" @click="addCoordinate">
                    <el-icon><Plus /></el-icon> 添加点
                  </el-button>
                </div>
                <div class="point-list custom-scrollbar">
                  <div v-for="(point, index) in coordinateList" :key="index" class="point-row">
                    <span class="point-index" :class="{ filled: point.lat !== undefined && point.lng !== undefined }">{{ index + 1 }}</span>
                    <el-input-number v-model="point.lng" :controls="false" :precision="6" placeholder="经度" size="small" style="width: 90px" @change="handleCoordinateChange" />
                    <el-input-number v-model="point.lat" :controls="false" :precision="6" placeholder="纬度" size="small" style="width: 90px" @change="handleCoordinateChange" />
                    <el-button v-if="point.lat !== undefined && point.lng !== undefined" link type="danger" :icon="Delete" @click="removeCoordinate(index)" />
                  </div>
                </div>
              </div>
              
              <div v-else class="geo-data-box">
                <el-form-item label="圆心坐标">
                   <div class="point-row">
                    <el-input-number v-model="circleCenter.lng" :controls="false" :precision="6" placeholder="经度" style="flex: 1" @change="handleCircleChange" />
                    <el-input-number v-model="circleCenter.lat" :controls="false" :precision="6" placeholder="纬度" style="flex: 1" @change="handleCircleChange" />
                   </div>
                </el-form-item>
                <el-form-item label="半径 (米)">
                   <el-input-number v-model="form.circleRadius" :min="1" style="width: 100%" @change="handleCircleChange" />
                </el-form-item>
              </div>
            </div>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { airspaceApi } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, EditPen, Delete, Check, Back, Top, Place, Aim, Connection, ArrowLeft, InfoFilled, WarningFilled, Position, DArrowLeft, DArrowRight } from '@element-plus/icons-vue'
import 'leaflet/dist/leaflet.css'
import L from 'leaflet'
import LocationSearch from '@/components/LocationSearch.vue'

// --- State ---
const loading = ref(false)
const submitting = ref(false)
const tableData = ref([])
const searchKeyword = ref('')
const currentFilter = ref('ALL')
const selectedZoneId = ref(null)

// --- Editor State ---
const editorVisible = ref(false)
const formPanelCollapsed = ref(false)
const dialogTitle = ref('新增空域')
const formRef = ref()
const form = reactive({
  id: null,
  airspaceName: '',
  airspaceType: 'OPEN',
  shapeType: 'POLYGON',
  minAltitude: 0,
  maxAltitude: 120,
  boundaryPolygon: '',
  circleCenter: '',
  circleRadius: 0,
  description: '',
  noFlyReason: '',
  noFlyStartTime: '',
  noFlyEndTime: '',
  status: 1
})
const coordinateList = ref([{ lng: undefined, lat: undefined }])
const circleCenter = reactive({ lng: undefined, lat: undefined })
const isDrawing = ref(false)

const rules = {
  airspaceName: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  airspaceType: [{ required: true, message: '请选择类型', trigger: 'change' }]
}

// --- Maps ---
let overviewMap = null
let editorMap = null
let editorDrawLayer = null
let overviewLayerGroup = null
let points = []

// --- Computed ---
const filterTypes = [
  { label: '全部', value: 'ALL' },
  { label: '开放区', value: 'OPEN' },
  { label: '管制区', value: 'CONTROLLED' },
  { label: '限制区', value: 'RESTRICTED' },
  { label: '禁飞区', value: 'PROHIBITED' }
]

const filteredList = computed(() => {
  let list = tableData.value
  if (currentFilter.value !== 'ALL') {
    list = list.filter(item => item.airspaceType === currentFilter.value)
  }
  if (searchKeyword.value) {
    const kw = searchKeyword.value.toLowerCase()
    list = list.filter(item => item.airspaceName.toLowerCase().includes(kw))
  }
  return list
})

const canUndo = computed(() => {
  if (form.shapeType === 'POLYGON') return points.length > 0
  if (form.shapeType === 'CIRCLE') return !!circleCenter.lat
  return false
})

const validPointCount = computed(() => coordinateList.value.filter(p => p.lat !== undefined && p.lng !== undefined).length)

// --- Methods ---

onMounted(() => {
  fetchData()
  nextTick(() => {
    initOverviewMap()
  })
})

onUnmounted(() => {
  // 清理 overviewMap，防止事件监听器残留
  if (overviewMap) {
    overviewMap.remove()
    overviewMap = null
    overviewLayerGroup = null
  }
  // 清理编辑器地图（如果有的话）
  cleanupEditorMap()
})

const fetchData = async () => {
  loading.value = true
  try {
    const res = await airspaceApi.listPage({ page: 1, size: 1000 })
    tableData.value = res.data.list || []
    refreshOverviewMap()
  } catch (error) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

// --- Overview Map ---
const initOverviewMap = () => {
  if (overviewMap) return
  const container = document.getElementById('overviewMap')
  if (!container) return

  overviewMap = L.map('overviewMap', { zoomControl: false, attributionControl: false }).setView([35.8617, 104.1954], 4)
  L.tileLayer('https://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', { maxZoom: 19 }).addTo(overviewMap)
  L.control.zoom({ position: 'bottomright' }).addTo(overviewMap)

  overviewLayerGroup = L.layerGroup().addTo(overviewMap)
}

const refreshOverviewMap = () => {
  if (!overviewMap || !overviewLayerGroup) return
  overviewLayerGroup.clearLayers()

  const bounds = L.latLngBounds([])
  let hasLayers = false

  tableData.value.forEach(zone => {
    const color = getZoneColor(zone.airspaceType)
    let layer = null

    if (zone.shapeType === 'POLYGON' && zone.boundaryPolygon) {
      try {
        const pts = parseCoordinates(zone.boundaryPolygon)
        if (pts.length > 2) {
          layer = L.polygon(pts, { color, fillOpacity: 0.2, weight: 2 })
          pts.forEach(p => bounds.extend(p))
          hasLayers = true
        }
      } catch(e) {}
    } else if (zone.shapeType === 'CIRCLE' && zone.circleCenter) {
       try {
         const [lng, lat] = zone.circleCenter.split(',').map(Number)
         if (lat && lng && zone.circleRadius) {
           layer = L.circle([lat, lng], { radius: zone.circleRadius, color, fillOpacity: 0.2, weight: 2 })
           bounds.extend([lat, lng])
           hasLayers = true
         }
       } catch(e) {}
    }

    if (layer) {
      layer.bindPopup(`<b>${zone.airspaceName}</b><br>${getTypeText(zone.airspaceType)}`)
      layer.addTo(overviewLayerGroup)
      layer.on('click', () => selectZone(zone))
      zone._layer = layer

      // 添加空域名称标签
      const labelCenter = zone.shapeType === 'CIRCLE' && zone.circleCenter
        ? (() => {
            try {
              const [lng, lat] = zone.circleCenter.split(',').map(Number)
              return [lat, lng]
            } catch(e) { return null }
          })()
        : (() => {
            try {
              const pts = parseCoordinates(zone.boundaryPolygon)
              if (pts.length > 0) {
                const bounds = L.latLngBounds(pts)
                return bounds.getCenter()
              }
            } catch(e) {}
            return null
          })()

      if (labelCenter) {
        const color = getZoneColor(zone.airspaceType)
        const labelIcon = L.divIcon({
          className: 'airspace-label-marker',
          html: `
            <div class="airspace-label-content" style="
              background: transparent;
              padding: 0;
              border: none;
              color: ${color};
              font-size: 10px;
              font-weight: 600;
              white-space: nowrap;
              text-shadow: 1px 1px 2px rgba(255, 255, 255, 0.9);
              pointer-events: none;
              max-width: 100px;
              overflow: hidden;
              text-overflow: ellipsis;
            ">
              ${zone.airspaceName}
            </div>
          `,
          iconSize: [100, 20],
          iconAnchor: [50, 10]
        })
        const labelMarker = L.marker(labelCenter, { icon: labelIcon, interactive: false })
        labelMarker.addTo(overviewLayerGroup)
        zone._labelMarker = labelMarker
      }
    }
  })

  if (hasLayers) {
    overviewMap.fitBounds(bounds, { padding: [50, 50] })
  }
}

const selectZone = (zone) => {
  selectedZoneId.value = zone.id
  if (zone._layer && overviewMap) {
    if (zone._layer.getBounds) {
      overviewMap.fitBounds(zone._layer.getBounds(), { padding: [100, 100], maxZoom: 15 })
    } else if (zone._layer.getLatLng) {
      overviewMap.setView(zone._layer.getLatLng(), 15)
    }
    zone._layer.openPopup()
  }
}

const highlightZone = (zone) => {
  if (zone._layer) zone._layer.setStyle({ fillOpacity: 0.5, weight: 3 })
}

const unhighlightZone = (zone) => {
  if (zone._layer) zone._layer.setStyle({ fillOpacity: 0.2, weight: 2 })
}

// --- Full-screen Editor ---
const handleAdd = async () => {
  dialogTitle.value = '新增空域'
  resetForm()
  editorVisible.value = true
  formPanelCollapsed.value = false
  await nextTick()
  initEditorMap()
}

const handleEdit = async (zone) => {
  dialogTitle.value = '编辑空域'
  
  form.id = zone.id
  form.airspaceName = zone.airspaceName
  form.airspaceType = zone.airspaceType
  form.airspaceLevel = zone.airspaceLevel
  form.minAltitude = zone.minAltitude
  form.maxAltitude = zone.maxAltitude
  form.shapeType = zone.shapeType || 'POLYGON'
  form.description = zone.description
  form.noFlyReason = zone.noFlyReason
  form.noFlyStartTime = zone.noFlyStartTime
  form.noFlyEndTime = zone.noFlyEndTime
  form.status = zone.status
  
  if (form.shapeType === 'POLYGON') {
    form.boundaryPolygon = zone.boundaryPolygon
    form.circleCenter = null
    form.circleRadius = null
    
    if (form.boundaryPolygon) {
       const parsed = parseCoordinatesObj(form.boundaryPolygon)
       if (parsed.length > 0) {
         coordinateList.value = parsed
         const last = coordinateList.value[coordinateList.value.length - 1]
         if (last && last.lat !== undefined && last.lng !== undefined) {
           coordinateList.value.push({ lng: undefined, lat: undefined })
         }
       } else {
         coordinateList.value = [{ lng: undefined, lat: undefined }]
       }
    } else {
       coordinateList.value = [{ lng: undefined, lat: undefined }]
    }
    circleCenter.lng = undefined
    circleCenter.lat = undefined
  } else {
    form.circleCenter = zone.circleCenter
    form.circleRadius = zone.circleRadius
    form.boundaryPolygon = null
    
    if (form.circleCenter) {
      const [lng, lat] = form.circleCenter.split(',').map(Number)
      circleCenter.lng = lng
      circleCenter.lat = lat
    }
    coordinateList.value = [{ lng: undefined, lat: undefined }]
  }
  
  editorVisible.value = true
  formPanelCollapsed.value = false
  await nextTick()
  initEditorMap()
  if (form.shapeType === 'POLYGON') handleCoordinateChange()
  else handleCircleChange()
  setTimeout(() => fitMapToAirspace(), 500)
}

const closeEditor = async () => {
  editorVisible.value = false
  cleanupEditorMap()
  resetForm()
  // v-if 切换后 DOM 重新创建，必须重新初始化 overviewMap
  overviewMap = null
  overviewLayerGroup = null
  await nextTick()
  initOverviewMap()
  refreshOverviewMap()
}

const initEditorMap = () => {
  cleanupEditorMap()
  
  const mapContainer = document.getElementById('airspaceEditorMap')
  if (!mapContainer) return
  
  editorMap = L.map('airspaceEditorMap', { zoomControl: false }).setView([35.8617, 104.1954], 4)
  L.tileLayer('https://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', { maxZoom: 19 }).addTo(editorMap)
  L.control.zoom({ position: 'bottomright' }).addTo(editorMap)
  editorDrawLayer = L.layerGroup().addTo(editorMap)

  editorMap.on('click', (e) => {
    if (!isDrawing.value) return
    const { lat, lng } = e.latlng
    if (form.shapeType === 'POLYGON') addPolygonPoint(lat, lng)
    else setCircleCenter(lat, lng)
  })
}

const startDraw = () => {
  isDrawing.value = true
  if (form.shapeType === 'POLYGON') {
    const hasEmptyPoint = coordinateList.value.some(p => p.lat === undefined || p.lng === undefined)
    if (!hasEmptyPoint) {
      coordinateList.value.push({ lat: undefined, lng: undefined })
    }
  }
  ElMessage.info(form.shapeType === 'POLYGON' ? '请在地图上点击添加多边形顶点' : '请点击地图设置圆心')
}

const finishDraw = () => {
  isDrawing.value = false
  ElMessage.success('绘制结束')
}

const addPolygonPoint = (lat, lng) => {
  const emptyIdx = coordinateList.value.findIndex(p => p.lat === undefined || p.lng === undefined)
  if (emptyIdx !== -1) {
    coordinateList.value[emptyIdx] = { lat: parseFloat(lat.toFixed(6)), lng: parseFloat(lng.toFixed(6)) }
  } else {
    coordinateList.value.push({ lat: parseFloat(lat.toFixed(6)), lng: parseFloat(lng.toFixed(6)) })
  }
  handleCoordinateChange()
}

const setCircleCenter = (lat, lng) => {
  circleCenter.lat = parseFloat(lat.toFixed(6))
  circleCenter.lng = parseFloat(lng.toFixed(6))
  if (!form.circleRadius) form.circleRadius = 500
  handleCircleChange()
}

const handleCoordinateChange = () => {
  if (form.shapeType !== 'POLYGON') return
  const last = coordinateList.value[coordinateList.value.length - 1]
  if (last && last.lat !== undefined) {
    coordinateList.value.push({ lat: undefined, lng: undefined })
  }
  const valid = coordinateList.value.filter(p => p.lat !== undefined && p.lng !== undefined)
  points = valid
  updateEditorLayer()
}

const addCoordinate = () => {
  const last = coordinateList.value[coordinateList.value.length - 1]
  if (last && last.lat === undefined && last.lng === undefined) {
    coordinateList.value.pop()
  }
  coordinateList.value.push({ lat: undefined, lng: undefined })
}

const removeCoordinate = (index) => {
  if (coordinateList.value.length <= 1) {
    ElMessage.warning('至少需要保留一个坐标点')
    return
  }
  coordinateList.value.splice(index, 1)
  const last = coordinateList.value[coordinateList.value.length - 1]
  if (last && last.lat !== undefined && last.lng !== undefined) {
    coordinateList.value.push({ lat: undefined, lng: undefined })
  }
  handleCoordinateChange()
}

const handleCircleChange = () => {
  if (form.shapeType !== 'CIRCLE') return
  updateEditorLayer()
}

const updateEditorLayer = () => {
  if (!editorDrawLayer) return
  editorDrawLayer.clearLayers()
  
  const typeColor = getZoneColor(form.airspaceType)

  if (form.shapeType === 'POLYGON') {
    points.forEach((p, index) => {
       const marker = L.circleMarker([p.lat, p.lng], { 
         radius: 6, 
         color: typeColor, 
         fillColor: typeColor,
         fillOpacity: 1,
         weight: 2
       })
       const icon = L.divIcon({
         className: 'point-label',
         html: `<div class="point-number">${index + 1}</div>`,
         iconSize: [22, 22],
         iconAnchor: [11, 11]
       })
       L.marker([p.lat, p.lng], { icon }).addTo(editorDrawLayer)
       marker.addTo(editorDrawLayer)
    })
    
    if (points.length > 1) {
      L.polyline(points.map(p => [p.lat, p.lng]), { color: typeColor, weight: 2, dashArray: '6,4' }).addTo(editorDrawLayer)
    }
    if (points.length > 2) {
      L.polygon(points.map(p => [p.lat, p.lng]), { color: typeColor, fillOpacity: 0.15, weight: 2 }).addTo(editorDrawLayer)
    }
  } else {
    if (circleCenter.lat && circleCenter.lng) {
      L.marker([circleCenter.lat, circleCenter.lng]).addTo(editorDrawLayer)
      if (form.circleRadius) {
        L.circle([circleCenter.lat, circleCenter.lng], { radius: form.circleRadius, color: typeColor, fillOpacity: 0.15, weight: 2, dashArray: '6,4' }).addTo(editorDrawLayer)
      }
    }
  }
}

const undoDraw = () => {
  if (form.shapeType === 'POLYGON' && points.length > 0) {
    let idx = -1
    for (let i = coordinateList.value.length - 1; i >= 0; i--) {
      if (coordinateList.value[i].lat !== undefined) {
        idx = i
        break
      }
    }
    if (idx !== -1) {
      coordinateList.value.splice(idx, 1)
      handleCoordinateChange()
    }
  } else {
    circleCenter.lat = undefined
    circleCenter.lng = undefined
    handleCircleChange()
  }
}

const clearDraw = () => {
  coordinateList.value = [{ lng: undefined, lat: undefined }]
  circleCenter.lat = undefined
  circleCenter.lng = undefined
  updateEditorLayer()
}

const handleSearchResultSelect = (res) => {
  if (editorMap && res.lat && res.lng) {
    editorMap.setView([res.lat, res.lng], 14)
  }
}

const fitMapToAirspace = () => {
  if (!editorMap) return
  
  if (form.shapeType === 'POLYGON' && form.boundaryPolygon) {
    try {
      const coords = parseCoordinates(form.boundaryPolygon)
      if (coords.length > 0) {
        const bounds = L.latLngBounds(coords.map(c => [c.lat, c.lng]))
        editorMap.fitBounds(bounds, { padding: [50, 50], maxZoom: 15 })
      }
    } catch(e) {}
  } else if (form.shapeType === 'CIRCLE' && form.circleCenter) {
    try {
      const [lng, lat] = form.circleCenter.split(',').map(Number)
      if (lat && lng) {
        const radius = form.circleRadius || 500
        const circle = L.circle([lat, lng], { radius })
        editorMap.fitBounds(circle.getBounds(), { padding: [50, 50], maxZoom: 15 })
      }
    } catch(e) {}
  }
}

const handleSubmit = async () => {
  await formRef.value.validate()
  
  const submitData = {
    id: form.id,
    airspaceName: form.airspaceName,
    airspaceType: form.airspaceType,
    airspaceLevel: form.airspaceLevel,
    minAltitude: form.minAltitude,
    maxAltitude: form.maxAltitude,
    shapeType: form.shapeType,
    description: form.description,
    noFlyReason: form.noFlyReason,
    noFlyStartTime: form.noFlyStartTime,
    noFlyEndTime: form.noFlyEndTime,
    status: form.status
  }
  
  if (form.shapeType === 'POLYGON') {
    const valid = coordinateList.value.filter(p => p.lat !== undefined && p.lng !== undefined)
    if (valid.length < 3) return ElMessage.warning('多边形至少需要3个点')
    submitData.boundaryPolygon = JSON.stringify(valid)
    submitData.circleCenter = null
    submitData.circleRadius = null
  } else {
    if (!circleCenter.lat) return ElMessage.warning('请设置圆心')
    submitData.circleCenter = `${circleCenter.lng},${circleCenter.lat}`
    submitData.circleRadius = form.circleRadius || 500
    submitData.boundaryPolygon = null
  }

  submitting.value = true
  try {
    if (submitData.id) await airspaceApi.update(submitData.id, submitData)
    else await airspaceApi.create(submitData)
    ElMessage.success('保存成功')
    await closeEditor()
    fetchData()
  } catch(e) {
    console.error('保存错误:', e)
    ElMessage.error('保存失败: ' + (e.response?.data?.message || e.message))
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (zone) => {
  try {
    await ElMessageBox.confirm('确认删除该空域？', '警告', { type: 'warning' })
    await airspaceApi.delete(zone.id)
    ElMessage.success('删除成功')
    fetchData()
  } catch {}
}

const handleStatusChange = async (zone) => {
  const oldStatus = zone.status
  try {
    await airspaceApi.updateStatus(zone.id, oldStatus)
    ElMessage.success(oldStatus === 1 ? '已启用' : '已禁用')
  } catch {
    zone.status = oldStatus === 1 ? 0 : 1
    ElMessage.error('状态切换失败')
  }
}

const cleanupEditorMap = () => {
  if (editorMap) {
    editorMap.remove()
    editorMap = null
    editorDrawLayer = null
    points = []
  }
}

const resetForm = () => {
  form.id = null
  form.airspaceName = ''
  form.airspaceType = 'OPEN'
  form.airspaceLevel = null
  form.minAltitude = 0
  form.maxAltitude = 120
  form.shapeType = 'POLYGON'
  form.boundaryPolygon = null
  form.circleCenter = null
  form.circleRadius = null
  form.description = ''
  form.noFlyReason = ''
  form.noFlyStartTime = null
  form.noFlyEndTime = null
  form.status = 1
  
  coordinateList.value = [{ lng: undefined, lat: undefined }]
  circleCenter.lat = undefined
  circleCenter.lng = undefined
  isDrawing.value = false
}

const handleShapeTypeChange = () => {
  clearDraw()
}

// --- Utils ---
const getZoneColor = (type) => ({ OPEN: '#52c41a', CONTROLLED: '#1890ff', RESTRICTED: '#faad14', PROHIBITED: '#f5222d' }[type] || '#d9d9d9')
const getTypeColor = (type) => ({ OPEN: 'success', CONTROLLED: 'primary', RESTRICTED: 'warning', PROHIBITED: 'danger' }[type] || 'info')
const getTypeText = (type) => ({ OPEN: '开放区', CONTROLLED: '管制区', RESTRICTED: '限制区', PROHIBITED: '禁飞区' }[type] || type)
const getShortTypeText = (type) => ({ OPEN: '开放', CONTROLLED: '管制', RESTRICTED: '限制', PROHIBITED: '禁飞' }[type] || type)

const parseCoordinates = (str) => {
  if (!str) return []
  try {
    if (str.startsWith('{')) {
      const parsed = JSON.parse(str)
      if (parsed.type === 'Polygon' && Array.isArray(parsed.coordinates) && parsed.coordinates.length > 0) {
        const coords = parsed.coordinates[0]
        if (Array.isArray(coords)) {
          return coords.map(p => ({
            lat: Array.isArray(p) ? (p[1] || 0) : 0,
            lng: Array.isArray(p) ? (p[0] || 0) : 0
          })).filter(c => c.lat !== 0 && c.lng !== 0)
        }
      }
    }
    if (str.startsWith('[')) return JSON.parse(str)
    return str.split(';').map(p => {
      const [lng, lat] = p.split(',').map(Number)
      return { lat, lng }
    })
  } catch { return [] }
}

const parseCoordinatesObj = (str) => {
  if (!str) return []
  try {
    if (str.startsWith('{')) {
      const parsed = JSON.parse(str)
      if (parsed.type === 'Polygon' && Array.isArray(parsed.coordinates) && parsed.coordinates.length > 0) {
        const coords = parsed.coordinates[0]
        if (Array.isArray(coords)) {
          return coords.map(p => ({
            lat: Array.isArray(p) ? (p[1] || 0) : 0,
            lng: Array.isArray(p) ? (p[0] || 0) : 0
          })).filter(c => c.lat !== 0 && c.lng !== 0)
        }
      }
    }
    if (str.startsWith('[')) return JSON.parse(str)
    return str.split(';').map(p => {
      const [lng, lat] = p.split(',').map(Number)
      return { lat, lng }
    })
  } catch { return [] }
}
</script>

<style scoped>
.airspace-manager {
  display: flex;
  height: calc(100vh - 84px);
  background: var(--admin-bg-body, #f0f2f5);
  overflow: hidden;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, 'Noto Sans', sans-serif;
}

/* ==================== 主页面布局（管理端浅色主题） ==================== */
.sidebar {
  width: 380px;
  display: flex;
  flex-direction: column;
  border-right: 1px solid var(--admin-border-light, #f0f0f0);
  background: #fff;
}
.sidebar-header {
  padding: 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid var(--admin-border-light, #f0f0f0);
}
.header-title {
  display: flex;
  align-items: center;
  gap: 8px;
}
.header-title h2 {
  font-size: 20px;
  font-weight: 600;
  color: var(--admin-text-main, #262626);
  margin: 0;
}
.count-badge {
  background: var(--admin-bg-body, #f0f2f5);
  color: var(--admin-text-secondary, #8c8c8c);
  padding: 2px 8px;
  border-radius: 2px;
  font-size: 12px;
  font-weight: 600;
}
.add-btn {
  width: 32px;
  height: 32px;
  min-height: unset;
}

.sidebar-search {
  padding: 12px 20px;
  background: #fff;
}
.search-input :deep(.el-input__wrapper) {
  background-color: var(--admin-bg-body, #f0f2f5);
  box-shadow: none;
}
.filter-tabs {
  display: flex;
  padding: 0 20px 12px;
  background: #fff;
  gap: 16px;
  overflow-x: auto;
  border-bottom: 1px solid var(--admin-border-light, #f0f0f0);
}
.filter-tab {
  font-size: 13px;
  color: var(--admin-text-secondary, #8c8c8c);
  cursor: pointer;
  white-space: nowrap;
  padding-bottom: 4px;
  border-bottom: 2px solid transparent;
  transition: all 0.2s;
}
.filter-tab.active {
  color: var(--admin-primary, #1890ff);
  border-bottom-color: var(--admin-primary, #1890ff);
  font-weight: 500;
}

/* Zone List */
.zone-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}
.zone-card {
  background: #fff;
  border-radius: 4px;
  padding: 16px;
  margin-bottom: 12px;
  border: 1px solid var(--admin-border-light, #f0f0f0);
  cursor: pointer;
  transition: all 0.2s;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.03);
}
.zone-card:hover {
  border-color: var(--admin-border, #d9d9d9);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}
.zone-card.active {
  border-color: var(--admin-primary, #1890ff);
  background: #e6f7ff;
}
.zone-card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}
.zone-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  overflow: hidden;
}
.zone-name {
  font-weight: 600;
  color: var(--admin-text-main, #262626);
  font-size: 15px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.zone-shape-icon {
  color: var(--admin-text-secondary, #8c8c8c);
  font-size: 16px;
}
.info-grid {
  display: flex;
  gap: 16px;
  margin-bottom: 8px;
}
.info-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--admin-text-regular, #595959);
}
.zone-desc {
  font-size: 12px;
  color: var(--admin-text-secondary, #8c8c8c);
  margin-bottom: 12px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.zone-card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-top: 1px solid var(--admin-border-light, #f0f0f0);
  padding-top: 12px;
}
.status-switch {
  display: flex;
  align-items: center;
  gap: 6px;
}
.status-switch :deep(.el-switch-on) {
  --el-switch-on-color: var(--admin-primary, #1890ff);
}
.status-label {
  font-size: 12px;
  color: var(--admin-text-secondary, #8c8c8c);
}
.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 200px;
}

/* Main Map */
.main-map-container {
  flex: 1;
  position: relative;
  background: var(--admin-bg-body, #f0f2f5);
}
.map-view {
  width: 100%;
  height: 100%;
}
.map-legend {
  position: absolute;
  bottom: 24px;
  left: 24px;
  background: #fff;
  padding: 14px 18px;
  border-radius: 4px;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  z-index: 1000;
  border: 1px solid var(--admin-border-light, #f0f0f0);
}
.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--admin-text-regular, #595959);
  margin-bottom: 4px;
}
.legend-item:last-child { margin-bottom: 0; }
.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.dot.success { background: var(--admin-success, #52c41a); }
.dot.primary { background: var(--admin-primary, #1890ff); }
.dot.warning { background: var(--admin-warning, #faad14); }
.dot.danger { background: var(--admin-danger, #f5222d); }


/* ==================== 全屏编辑器（管理端浅色主题） ==================== */
.fullscreen-editor {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 9999;
  background: var(--admin-bg-body, #f0f2f5);
}

.fs-editor-map {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 1;
}

/* 顶部栏 - 白色底 */
.fs-top-bar {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 56px;
  z-index: 100;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
  background: #fff;
  border-bottom: 1px solid var(--admin-border-light, #f0f0f0);
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
}
.fs-top-left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.fs-back-btn {
  background: #fff;
  border: 1px solid var(--admin-border, #d9d9d9);
  color: var(--admin-text-regular, #595959);
  border-radius: 4px;
  font-size: 13px;
}
.fs-back-btn:hover {
  border-color: var(--admin-primary, #1890ff);
  color: var(--admin-primary, #1890ff);
}
.fs-title-divider {
  width: 1px;
  height: 20px;
  background: var(--admin-border-light, #f0f0f0);
}
.fs-page-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--admin-text-main, #262626);
  letter-spacing: 0.5px;
}
.fs-top-right {
  display: flex;
  align-items: center;
  gap: 8px;
}
.fs-top-right .el-button:not(.el-button--primary) {
  border-radius: 4px;
}
.fs-top-right .el-button--primary {
  border-radius: 4px;
  font-weight: 500;
  box-shadow: 0 2px 0 rgba(0, 0, 0, 0.045);
}

/* 绘制工具栏 - 白色卡片 */
.fs-draw-toolbar {
  position: absolute;
  top: 72px;
  left: 16px;
  z-index: 100;
}
.fs-draw-tools {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  border: 1px solid var(--admin-border-light, #f0f0f0);
  padding: 8px 12px;
  border-radius: 4px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}
.fs-tools-divider {
  width: 1px;
  height: 24px;
  background: var(--admin-border-light, #f0f0f0);
  margin: 0 4px;
}
.fs-tool-btn {
  border-radius: 4px !important;
  font-size: 13px;
}

/* 底部绘制提示 - 白色胶囊 */
.fs-draw-hint {
  position: absolute;
  bottom: 28px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 100;
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  color: var(--admin-text-regular, #595959);
  padding: 10px 20px;
  border-radius: 20px;
  font-size: 13px;
  border: 1px solid var(--admin-primary, #1890ff);
  box-shadow: 0 2px 8px rgba(24, 144, 255, 0.15);
  animation: hintPulse 2s ease-in-out infinite;
}
@keyframes hintPulse {
  0%, 100% { box-shadow: 0 2px 8px rgba(24, 144, 255, 0.15); }
  50% { box-shadow: 0 2px 16px rgba(24, 144, 255, 0.3); }
}

/* 右侧浮动表单面板 - 白色卡片 */
.fs-form-panel {
  position: absolute;
  top: 72px;
  right: 16px;
  bottom: 16px;
  width: 380px;
  z-index: 100;
  background: #fff;
  border: 1px solid var(--admin-border-light, #f0f0f0);
  border-radius: 4px;
  display: flex;
  transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}
.fs-form-panel.collapsed {
  transform: translateX(calc(100% + 8px));
}
.fs-panel-toggle {
  position: absolute;
  left: -1px;
  top: 50%;
  transform: translateY(-50%);
  width: 20px;
  height: 48px;
  background: #fff;
  border: 1px solid var(--admin-border-light, #f0f0f0);
  border-right: none;
  border-radius: 4px 0 0 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: var(--admin-text-secondary, #8c8c8c);
  transition: color 0.2s;
}
.fs-panel-toggle:hover {
  color: var(--admin-primary, #1890ff);
}
.fs-panel-content {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}
.fs-panel-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: var(--admin-text-main, #262626);
  margin-bottom: 20px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--admin-border-light, #f0f0f0);
}

/* 表单样式 - 匹配管理端 Element Plus 默认风格（无需特殊覆盖，保持默认即可） */
.fs-form :deep(.el-form-item__label) {
  color: var(--admin-text-regular, #595959);
  font-size: 13px;
  font-weight: 500;
}

/* 分区标题 */
.form-section {
  margin-bottom: 24px;
}
.section-header {
  font-size: 12px;
  font-weight: 600;
  color: var(--admin-text-secondary, #8c8c8c);
  text-transform: uppercase;
  margin: 0 0 14px 0;
  letter-spacing: 1px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.section-header.danger {
  color: var(--admin-danger, #f5222d);
}

/* 几何数据框 */
.geo-data-box {
  background: var(--admin-bg-body, #f0f2f5);
  border: 1px solid var(--admin-border-light, #f0f0f0);
  border-radius: 4px;
  padding: 12px;
}
.geo-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  font-size: 12px;
  color: var(--admin-text-secondary, #8c8c8c);
}
.point-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  max-height: 200px;
  overflow-y: auto;
}
.point-row {
  display: flex;
  align-items: center;
  gap: 6px;
}
.point-index {
  width: 20px;
  height: 20px;
  font-size: 11px;
  color: var(--admin-text-secondary, #8c8c8c);
  text-align: center;
  line-height: 20px;
  border-radius: 50%;
  background: #e8e8e8;
  flex-shrink: 0;
}
.point-index.filled {
  background: var(--admin-primary, #1890ff);
  color: white;
}

.form-row {
  display: flex;
  gap: 12px;
}

/* Radio */
.shape-radio-group {
  display: flex;
  width: 100%;
}
.shape-radio-group :deep(.el-radio-button) {
  flex: 1;
}
.shape-radio-group :deep(.el-radio-button__inner) {
  width: 100%;
  padding: 8px 0;
}
.shape-radio-group :deep(.el-radio-button__original-radio:checked + .el-radio-button__inner) {
  background: var(--admin-primary, #1890ff);
  border-color: var(--admin-primary, #1890ff);
  color: white;
  box-shadow: -1px 0 0 0 var(--admin-primary, #1890ff);
}

/* InputNumber */
.fs-form :deep(.el-input-number) {
  width: 100%;
}

/* DatePicker */
.fs-form :deep(.el-date-editor) {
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
  background-color: var(--admin-border, #d9d9d9);
  border-radius: 3px;
}
.custom-scrollbar::-webkit-scrollbar-thumb:hover {
  background-color: var(--admin-text-secondary, #8c8c8c);
}

/* Point number labels */
:global(.point-label) {
  background: none;
  border: none;
}
:global(.point-number) {
  background-color: var(--admin-primary, #1890ff);
  color: white;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: bold;
  box-shadow: 0 2px 6px rgba(24, 144, 255, 0.3);
  border: 2px solid #fff;
}

/* Leaflet 缩放控件 - 匹配管理端风格 */
.fullscreen-editor :deep(.leaflet-control-zoom a) {
  background: #fff !important;
  color: var(--admin-text-regular, #595959) !important;
  border-color: var(--admin-border-light, #f0f0f0) !important;
}
.fullscreen-editor :deep(.leaflet-control-zoom a:hover) {
  background: #f5f5f5 !important;
  color: var(--admin-primary, #1890ff) !important;
}
.fullscreen-editor :deep(.leaflet-control-zoom) {
  border: 1px solid var(--admin-border-light, #f0f0f0) !important;
  border-radius: 4px !important;
  overflow: hidden;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08) !important;
}
</style>

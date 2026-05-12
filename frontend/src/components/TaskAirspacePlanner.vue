<template>
  <div class="task-airspace-planner">
    <div v-if="!readonly" class="planner-toolbar">
      <!-- 第一行: 飞行模式选择 -->
      <div class="toolbar-row toolbar-primary">
        <div class="mode-section">
          <span class="mode-label">飞行模式</span>
          <el-radio-group v-model="planType" size="small" class="plan-type-group">
            <el-radio-button label="RANGE">定点范围内飞行</el-radio-button>
            <el-radio-button label="POINT_TO_POINT">点到点空域飞行</el-radio-button>
          </el-radio-group>
        </div>
        <div class="search-section">
          <LocationSearch @select="handleSearchResultSelect" />
        </div>
      </div>

      <!-- 第二行: 具体操作 -->
      <div class="toolbar-row toolbar-secondary">
        <div class="actions-left">
          <template v-if="planType === 'RANGE'">
            <div class="control-item">
              <label class="control-label">飞行高度</label>
              <div class="control-input">
                <el-input-number v-model="rangeAltitude" :min="0" :max="3000" size="small" class="altitude-input" />
                <span class="altitude-unit">m</span>
              </div>
            </div>
            <el-divider direction="vertical" />
            <el-button size="small" type="primary" @click="startCircle">
              <el-icon><Location /></el-icon> 开始划定范围
            </el-button>
          </template>
          <template v-else>
            <el-button size="small" type="primary" @click="setRouteMode">
              <el-icon><Edit /></el-icon> 手动绘制航点
            </el-button>
          </template>
        </div>
        <div class="actions-right">
          <el-button v-if="planType === 'POINT_TO_POINT'" size="small" :disabled="waypoints.length === 0" @click="undoWaypoint">
            <el-icon><RefreshLeft /></el-icon> 撤销
          </el-button>
          <el-button size="small" @click="clearAll">
            <el-icon><Delete /></el-icon> 清除
          </el-button>
        </div>
      </div>
    </div>

    <div ref="mapEl" class="planner-map"></div>

    <div v-if="planType === 'POINT_TO_POINT'" class="waypoints-panel">
      <div class="waypoints-title">航点与高度 <span class="waypoint-count">({{ waypoints.length }}个航点)</span></div>
      <el-table :data="waypoints" size="small" style="width: 100%" border stripe>
        <el-table-column type="index" width="60" label="#" align="center" />
        <el-table-column label="纬度" min-width="140">
          <template #default="{ row }">
            <span class="coordinate-text">{{ row.lat.toFixed(6) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="经度" min-width="140">
          <template #default="{ row }">
            <span class="coordinate-text">{{ row.lng.toFixed(6) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="高度(m)" width="180">
          <template #default="{ row }">
            <el-input-number v-if="!readonly" v-model="row.alt" :min="0" :max="3000" size="small" controls-position="right" style="width: 100%" @change="redraw" />
            <span v-else class="coordinate-text">{{ row.alt }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="!readonly" label="操作" width="90" fixed="right" align="center">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="removeWaypoint($index)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="planner-summary">
      <template v-if="planType === 'RANGE'">
        <span v-if="circle.center">中心：{{ circle.center.lat.toFixed(6) }}, {{ circle.center.lng.toFixed(6) }}</span>
        <span v-else>未设置中心</span>
        <span class="divider">|</span>
        <span v-if="circle.radius">半径：{{ Math.round(circle.radius) }}m</span>
        <span v-else>未设置半径</span>
        <span class="divider">|</span>
        <span>高度：{{ rangeAltitude }}m</span>
      </template>
      <template v-else>
        <span>航点数：{{ waypoints.length }}</span>
        <span class="divider">|</span>
        <span v-if="coverage.center">覆盖中心：{{ coverage.center.lat.toFixed(6) }}, {{ coverage.center.lng.toFixed(6) }}</span>
        <span v-else>覆盖中心：-</span>
        <span class="divider">|</span>
        <span v-if="coverage.radius">覆盖半径：{{ Math.round(coverage.radius) }}m</span>
        <span v-else>覆盖半径：-</span>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import 'leaflet/dist/leaflet.css'
import L from 'leaflet'
import { ElMessage } from 'element-plus'
import { Location, Edit, RefreshLeft, Delete } from '@element-plus/icons-vue'
import LocationSearch from './LocationSearch.vue'

const props = defineProps({
  modelValue: {
    type: Object,
    default: () => ({
      planType: 'RANGE',
      circle: { center: null, radius: null },
      rangeAltitude: 120,
      routePlanStrategy: 'STRAIGHT',
      routePlanMeta: null,
      waypoints: []
    })
  },
  readonly: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue'])

const mapEl = ref()
let map = null
let tileLayer = null
let resizeObserver = null

let circleLayer = null
let polylineLayer = null
let markerLayers = []

const planType = ref(props.modelValue?.planType || 'RANGE')
const circle = ref({
  center: props.modelValue?.circle?.center || null,
  radius: props.modelValue?.circle?.radius || null
})
const rangeAltitude = ref(Number.isFinite(props.modelValue?.rangeAltitude) ? props.modelValue.rangeAltitude : 120)
const routePlanStrategy = ref(props.modelValue?.routePlanStrategy || 'STRAIGHT')
const routePlanMeta = ref(props.modelValue?.routePlanMeta || null)
const waypoints = ref(
    Array.isArray(props.modelValue?.waypoints)
        ? props.modelValue.waypoints.map(p => ({ lat: Number(p.lat), lng: Number(p.lng), alt: Number.isFinite(p.alt) ? p.alt : 120 }))
        : []
)

const drawState = ref({
  mode: 'NONE',
  circleDragging: false
})

const coverage = computed(() => {
  if (planType.value !== 'POINT_TO_POINT' || waypoints.value.length === 0) {
    return { center: null, radius: null }
  }
  const { center, radius } = computeBoundingCircle(waypoints.value)
  return { center, radius }
})

const pushModelValue = () => {
  emit('update:modelValue', {
    planType: planType.value,
    circle: { center: circle.value.center, radius: circle.value.radius },
    rangeAltitude: rangeAltitude.value,
    routePlanStrategy: routePlanStrategy.value,
    routePlanMeta: routePlanMeta.value,
    waypoints: waypoints.value
  })
}

watch(
    () => props.modelValue,
    (val) => {
      if (!val) return

      let needRedraw = false

      if (val.planType && val.planType !== planType.value) {
        planType.value = val.planType
        needRedraw = true
      }
      // Only update local state if significantly different to avoid loops
      if (val.circle) {
        const newC = val.circle.center
        const newR = val.circle.radius
        if (!isSamePoint(newC, circle.value.center) || newR !== circle.value.radius) {
          circle.value = {
            center: newC || null,
            radius: newR ?? null
          }
          needRedraw = true
        }
      }
      if (Number.isFinite(val.rangeAltitude) && val.rangeAltitude !== rangeAltitude.value) {
        rangeAltitude.value = val.rangeAltitude
        needRedraw = true
      }
      if (val.routePlanStrategy && val.routePlanStrategy !== routePlanStrategy.value) {
        routePlanStrategy.value = val.routePlanStrategy
        needRedraw = true
      }
      if (val.routePlanMeta !== undefined) {
        // 使用 JSON 字符串比较来检测 routePlanMeta 的变化
        const currentMetaStr = JSON.stringify(routePlanMeta.value)
        const newMetaStr = JSON.stringify(val.routePlanMeta)
        if (currentMetaStr !== newMetaStr) {
          routePlanMeta.value = val.routePlanMeta
          needRedraw = true
        }
      }
      if (Array.isArray(val.waypoints)) {
        // 使用更可靠的比较方式
        if (val.waypoints.length !== waypoints.value.length) {
          waypoints.value = val.waypoints.map(p => ({ lat: Number(p.lat), lng: Number(p.lng), alt: Number.isFinite(p.alt) ? p.alt : 120 }))
          needRedraw = true
        } else {
          // 检查每个航点是否相同
          let hasChanges = false
          for (let i = 0; i < val.waypoints.length; i++) {
            const newVal = val.waypoints[i]
            const oldVal = waypoints.value[i]
            if (!isSamePoint(newVal, oldVal) || newVal.alt !== oldVal.alt) {
              hasChanges = true
              break
            }
          }
          if (hasChanges) {
            waypoints.value = val.waypoints.map(p => ({ lat: Number(p.lat), lng: Number(p.lng), alt: Number.isFinite(p.alt) ? p.alt : 120 }))
            needRedraw = true
          }
        }
      }

      if (needRedraw) {
        nextTick(() => {
          redraw()
        })
      }
    },
    { deep: true }
)

const isSamePoint = (p1, p2) => {
  if (!p1 && !p2) return true
  if (!p1 || !p2) return false
  return Math.abs(p1.lat - p2.lat) < 0.000001 && Math.abs(p1.lng - p2.lng) < 0.000001
}

watch(planType, (newVal) => {
  drawState.value.mode = 'NONE'
  drawState.value.circleDragging = false
  // Optional: Clear other mode's data if user wants "close" behavior
  // But usually preserving data is better. We just ensure map reflects current mode.
  pushModelValue()
  nextTick(() => {
    redraw()
  })
})

watch([circle, waypoints, rangeAltitude, routePlanStrategy, routePlanMeta], () => {
  // Debounce could be added here if needed, but fixing the drag loop is more important
  pushModelValue()
}, { deep: true })

const initMap = () => {
  if (!mapEl.value) {
    return
  }

  try {
    map = L.map(mapEl.value, { zoomControl: true }).setView([22.5431, 114.0579], 12)
    
    tileLayer = L.tileLayer('https://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
      maxZoom: 19,
      minZoom: 3
    })
    tileLayer.addTo(map)

    // 只读模式下不绑定交互事件
    if (!props.readonly) {
      map.on('click', onMapClick)
      map.on('mousedown', onMapMouseDown)
      map.on('mousemove', onMapMouseMove)
      map.on('mouseup', onMapMouseUp)
    }

    if (typeof ResizeObserver !== 'undefined') {
      resizeObserver = new ResizeObserver((entries) => {
        if (!map) return
        const rect = entries?.[0]?.contentRect
        if (!rect) return
        if (rect.width > 0 && rect.height > 0) {
          map.invalidateSize({ pan: false })
        }
      })
      resizeObserver.observe(mapEl.value)
    }

    redraw()
  } catch (error) {
    ElMessage.error('地图初始化失败: ' + error.message)
  }
}

const cleanupMap = () => {
  if (!map) return
  map.off('click', onMapClick)
  map.off('mousedown', onMapMouseDown)
  map.off('mousemove', onMapMouseMove)
  map.off('mouseup', onMapMouseUp)
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
  map.remove()
  map = null
}

const clearLayers = () => {
  if (circleLayer) {
    circleLayer.remove()
    circleLayer = null
  }
  if (polylineLayer) {
    polylineLayer.remove()
    polylineLayer = null
  }
  markerLayers.forEach((m) => m.remove())
  markerLayers = []
}

const redraw = () => {
  if (!map) return
  
  // 确保地图尺寸正确更新
  map.invalidateSize({ pan: false })
  
  clearLayers()

  if (planType.value === 'RANGE') {
    if (circle.value.center && circle.value.radius) {
      circleLayer = L.circle([circle.value.center.lat, circle.value.center.lng], {
        radius: circle.value.radius,
        color: '#ea580c',
        weight: 2,
        fillColor: '#fdba74',
        fillOpacity: 0.25
      }).addTo(map)
      if (drawState.value.mode === 'NONE') {
        map.fitBounds(circleLayer.getBounds(), { padding: [20, 20] })
      }
    } else if (circle.value.center) {
      circleLayer = L.circle([circle.value.center.lat, circle.value.center.lng], {
        radius: 0,
        color: '#ea580c',
        weight: 2,
        fillColor: '#fdba74',
        fillOpacity: 0.15
      }).addTo(map)
    }
    return
  }

  if (waypoints.value.length > 0) {
    polylineLayer = L.polyline(waypoints.value.map(p => [p.lat, p.lng]), {
      color: '#2563eb',
      weight: 3,
      opacity: 0.9
    }).addTo(map)

    markerLayers = waypoints.value.map((p, idx) => {
      const labelBase = idx === 0 ? '起点' : (idx === waypoints.value.length - 1 ? '终点' : `航点${idx + 1}`)
      const label = Number.isFinite(p.alt) ? `${labelBase} ${p.alt}m` : labelBase
      const m = L.circleMarker([p.lat, p.lng], {
        radius: 6,
        color: '#1e293b',
        weight: 2,
        fillColor: idx === 0 ? '#22c55e' : (idx === waypoints.value.length - 1 ? '#ef4444' : '#60a5fa'),
        fillOpacity: 0.9
      }).addTo(map)
      m.bindTooltip(label, { permanent: true, direction: 'top', offset: [0, -10] })
      return m
    })

    map.fitBounds(polylineLayer.getBounds(), { padding: [20, 20] })
  }
}

const clearAll = () => {
  circle.value = { center: null, radius: null }
  waypoints.value = []
  drawState.value.mode = 'NONE'
  drawState.value.circleDragging = false
  redraw()
}

const startCircle = () => {
  planType.value = 'RANGE'
  drawState.value.mode = 'CIRCLE'
  drawState.value.circleDragging = false
  if (map) {
    map.dragging.disable()
    map.getContainer().style.cursor = 'crosshair'
  }
}

const setRouteMode = () => {
  planType.value = 'POINT_TO_POINT'
  drawState.value.mode = 'ROUTE'
  if (map) {
    map.getContainer().style.cursor = 'crosshair'
  }
}

const onMapClick = (e) => {
  if (!map) return
  if (drawState.value.circleDragging) return

  if (planType.value === 'RANGE') {
    // Range mode handles interaction via mousedown/move/up
    return
  }

  if (planType.value === 'POINT_TO_POINT') {
    if (drawState.value.mode !== 'ROUTE') return
    const lastAlt = waypoints.value.length > 0 && Number.isFinite(waypoints.value[waypoints.value.length - 1].alt)
        ? waypoints.value[waypoints.value.length - 1].alt
        : 120
    waypoints.value = [...waypoints.value, { lat: e.latlng.lat, lng: e.latlng.lng, alt: lastAlt }]
    redraw()
  }
}

const onMapMouseDown = (e) => {
  if (!map) return
  if (planType.value !== 'RANGE') return
  if (drawState.value.mode !== 'CIRCLE') return
  if (e?.originalEvent?.button != null && e.originalEvent.button !== 0) return

  // Start drawing circle
  circle.value.center = { lat: e.latlng.lat, lng: e.latlng.lng }
  circle.value.radius = 10
  drawState.value.circleDragging = true

  if (circleLayer) {
    circleLayer.setLatLng([circle.value.center.lat, circle.value.center.lng])
    circleLayer.setRadius(circle.value.radius)
  } else {
    redraw()
  }
}

const onMapMouseMove = (e) => {
  if (!map) return
  if (planType.value !== 'RANGE') return
  if (drawState.value.mode !== 'CIRCLE') return
  if (!drawState.value.circleDragging) return
  if (!circle.value.center) return

  const c = L.latLng(circle.value.center.lat, circle.value.center.lng)
  const d = c.distanceTo(e.latlng)
  const r = Math.max(10, d)

  // Optimize: Don't update reactive state 'circle' here to avoid heavy watcher loop
  // Just update the visual layer
  if (circleLayer) {
    circleLayer.setRadius(r)
  } else {
    // Should not happen if dragging started correctly, but fallback
    circle.value.radius = r
    redraw()
  }
}

const onMapMouseUp = () => {
  if (!map) return

  // Always re-enable dragging on mouse up if it was disabled
  map.dragging.enable()
  map.getContainer().style.cursor = ''

  if (planType.value !== 'RANGE') return
  if (drawState.value.mode !== 'CIRCLE') return
  if (!drawState.value.circleDragging) return

  // Commit the final radius to the reactive state
  if (circleLayer) {
    circle.value.radius = circleLayer.getRadius()
  }

  drawState.value.circleDragging = false
  drawState.value.mode = 'NONE'
}

const undoWaypoint = () => {
  if (waypoints.value.length === 0) return
  waypoints.value = waypoints.value.slice(0, -1)
  redraw()
}

const autoGenerateRoute = () => {
  if (waypoints.value.length < 2) return
  const start = waypoints.value[0]
  const end = waypoints.value[waypoints.value.length - 1]
  const steps = 10
  const list = []
  for (let i = 0; i < steps; i++) {
    const t = i / (steps - 1)
    list.push({
      lat: start.lat + (end.lat - start.lat) * t,
      lng: start.lng + (end.lng - start.lng) * t,
      alt: Number.isFinite(start.alt) ? start.alt : 120
    })
  }
  waypoints.value = list
  redraw()
  if (routePlanStrategy.value === 'TERRAIN') {
    enrichAltitudesByTerrain()
  } else if (routePlanStrategy.value === 'WEATHER') {
    attachWeatherMeta()
  } else {
    routePlanMeta.value = { strategy: 'STRAIGHT' }
  }
}

const enrichAltitudesByTerrain = async () => {
  const pts = waypoints.value
  if (!Array.isArray(pts) || pts.length === 0) return
  const clearance = 50
  try {
    const locations = pts.map(p => `${p.lat},${p.lng}`).join('|')
    const url = `https://api.open-elevation.com/api/v1/lookup?locations=${encodeURIComponent(locations)}`
    const res = await fetch(url, { headers: { Accept: 'application/json' } })
    const data = await res.json()
    const results = Array.isArray(data?.results) ? data.results : []
    if (results.length !== pts.length) return
    waypoints.value = pts.map((p, idx) => {
      const elev = Number(results[idx]?.elevation)
      const base = Number.isFinite(p.alt) ? p.alt : 120
      const alt = Number.isFinite(elev) ? Math.max(base, elev + clearance) : base
      return { ...p, alt: Math.round(alt) }
    })
    routePlanMeta.value = {
      strategy: 'TERRAIN',
      clearanceMeters: clearance,
      elevationProvider: 'open-elevation',
      sampledCount: pts.length
    }
    redraw()
  } catch (e) {}
}

const attachWeatherMeta = async () => {
  const pts = waypoints.value
  if (!Array.isArray(pts) || pts.length === 0) return
  const mid = pts[Math.floor(pts.length / 2)]
  try {
    const url = `https://api.open-meteo.com/v1/forecast?latitude=${encodeURIComponent(mid.lat)}&longitude=${encodeURIComponent(mid.lng)}&current=wind_speed_10m,wind_direction_10m`
    const res = await fetch(url, { headers: { Accept: 'application/json' } })
    const data = await res.json()
    const windSpeed = data?.current?.wind_speed_10m
    const windDir = data?.current?.wind_direction_10m
    routePlanMeta.value = {
      strategy: 'WEATHER',
      weatherProvider: 'open-meteo',
      sampledAt: data?.current?.time || null,
      windSpeed10m: windSpeed ?? null,
      windDirection10m: windDir ?? null,
      sampledPoint: { lat: mid.lat, lng: mid.lng }
    }
  } catch (e) {}
}

const removeWaypoint = (idx) => {
  waypoints.value = waypoints.value.filter((_, i) => i !== idx)
  redraw()
}

// 位置搜索结果处理
const handleSearchResultSelect = (result) => {
  if (!map) {
    ElMessage.error('地图未初始化,请刷新页面重试')
    return
  }
  
  if (!result || !Number.isFinite(result.lat) || !Number.isFinite(result.lng)) {
    ElMessage.error('位置坐标无效')
    return
  }
  
  // 确保地图拖动功能已启用
  if (!map.dragging.enabled()) {
    map.dragging.enable()
  }
  map.getContainer().style.cursor = ''

  // 根据当前模式将搜索结果关联到绘图功能
  if (planType.value === 'RANGE') {
    // 圆形范围模式：将搜索结果设置为圆心
    circle.value.center = { lat: result.lat, lng: result.lng }
    circle.value.radius = 500
    drawState.value.mode = 'NONE'
    drawState.value.circleDragging = false

    nextTick(() => {
      if (map) {
        map.setView([result.lat, result.lng], 14)
        redraw()
      }
    })

    ElMessage.success(`已定位到：${result.address}`)
  } else if (planType.value === 'POINT_TO_POINT') {
    // 点到点模式：将搜索结果添加为航点
    const lastAlt = waypoints.value.length > 0 && Number.isFinite(waypoints.value[waypoints.value.length - 1].alt)
        ? waypoints.value[waypoints.value.length - 1].alt
        : 120
    waypoints.value.push({ lat: result.lat, lng: result.lng, alt: lastAlt })

    nextTick(() => {
      redraw()
      if (map) {
        if (waypoints.value.length === 1) {
          map.setView([result.lat, result.lng], 14)
        } else {
          const latlngs = waypoints.value.map(p => [p.lat, p.lng])
          const bounds = L.latLngBounds(latlngs)
          map.fitBounds(bounds, { padding: [20, 20] })
        }
      }
    })

    ElMessage.success(`已添加航点：${result.address}`)
  } else {
    ElMessage.warning('请先选择飞行模式')
  }
}

const computeBoundingCircle = (points) => {
  const sum = points.reduce((acc, p) => ({ lat: acc.lat + p.lat, lng: acc.lng + p.lng }), { lat: 0, lng: 0 })
  const center = { lat: sum.lat / points.length, lng: sum.lng / points.length }
  const radius = points.reduce((max, p) => {
    const d = haversineMeters(center.lat, center.lng, p.lat, p.lng)
    return Math.max(max, d)
  }, 0)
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

onMounted(async () => {
  await nextTick()
  initMap()
})

onBeforeUnmount(() => {
  cleanupMap()
})
</script>

<style scoped>
.task-airspace-planner {
  width: 100%;
}

.planner-toolbar {
  margin-bottom: 12px;
}

.toolbar-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-radius: 8px;
  margin-bottom: 8px;
}

.toolbar-primary {
  background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
  border: 1px solid #e2e8f0;
}

.toolbar-secondary {
  background: #fff;
  border: 1px solid #e2e8f0;
}

.toolbar-secondary:last-child {
  margin-bottom: 0;
}

.mode-section {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
}

.mode-label {
  font-size: 13px;
  font-weight: 600;
  color: #475569;
  white-space: nowrap;
}

.plan-type-group :deep(.el-radio-button__inner) {
  min-width: 130px;
  font-weight: 500;
  padding: 7px 14px;
  transition: all 0.3s ease;
  font-size: 13px;
}

.plan-type-group :deep(.el-radio-button.is-active .el-radio-button__inner) {
  background-color: #2563eb;
  border-color: #2563eb;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.3);
  color: white;
  font-weight: 600;
}

.search-section {
  flex-shrink: 0;
  width: 300px;
}

.search-section :deep(.el-autocomplete) {
  width: 100%;
}

.actions-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.actions-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.control-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.control-label {
  font-size: 13px;
  font-weight: 500;
  color: #64748b;
  white-space: nowrap;
}

.control-input {
  display: flex;
  align-items: center;
  gap: 4px;
}

.altitude-input {
  width: 100px;
}

.altitude-unit {
  font-size: 12px;
  color: #64748b;
  font-weight: 500;
}

.planner-map {
  width: 100%;
  height: 420px;
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.waypoints-panel {
  margin-top: 12px;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
  background: white;
  padding: 12px;
}

.waypoints-panel :deep(.el-input-number) {
  width: 100%;
  display: flex;
}

.waypoints-panel :deep(.el-input-number .el-input__wrapper) {
  box-sizing: border-box;
}

.waypoints-title {
  font-size: 13px;
  font-weight: 700;
  color: #0f172a;
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.waypoints-title::before {
  content: '';
  display: inline-block;
  width: 4px;
  height: 16px;
  background: #2563eb;
  border-radius: 2px;
}

.waypoints-panel :deep(.el-table) {
  font-size: 12px;
}

.waypoints-panel :deep(.el-table th.el-table__cell) {
  background-color: #f8fafc;
  font-weight: 600;
  color: #475569;
}

.waypoints-panel :deep(.el-table .el-table__cell) {
  padding: 8px;
}

.waypoints-panel :deep(.el-input-number) {
  height: 28px;
}

.waypoints-panel :deep(.el-input-number .el-input__inner) {
  text-align: center;
  font-weight: 500;
}

.waypoints-panel :deep(.el-table--border .el-table__cell) {
  border-right: 1px solid #e2e8f0;
}

.waypoints-panel :deep(.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell) {
  background-color: #f8fafc;
}

.waypoint-count {
  font-weight: 400;
  color: #64748b;
  font-size: 12px;
  margin-left: 4px;
}

.coordinate-text {
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 12px;
  color: #475569;
  background-color: #f1f5f9;
  padding: 2px 6px;
  border-radius: 4px;
  display: inline-block;
}

.planner-summary {
  margin-top: 10px;
  font-size: 12px;
  color: #475569;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.divider {
  opacity: 0.6;
}
</style>

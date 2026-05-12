<template>
  <div class="airspace-info-page">
    <div class="left-pane">
      <div class="pane-title">空域信息</div>
      <div class="pane-subtitle">Airspace Information</div>

      <div class="block">
        <div class="block-label">位置搜索</div>
        <div class="row">
          <el-input
            v-model="districtKeyword"
            placeholder="搜索地址/位置（如：长沙市天心区）"
            clearable
            @keyup.enter="searchDistrict"
          />
          <el-button type="primary" class="row-btn" @click="searchDistrict">搜索</el-button>
        </div>
        <div class="hint">支持搜索任意地址、地标、POI（如：天安门广场、长沙南站、五一广场）</div>
      </div>

      <div class="block">
        <div class="block-label">空域搜索</div>
        <el-input v-model="airspaceKeyword" placeholder="按空域名称筛选" clearable />
      </div>

      <div class="block block-grow">
        <div class="block-label">空域列表</div>
        <el-scrollbar height="100%">
          <div v-if="loading" class="list-skeleton">
            <el-skeleton :rows="6" animated />
          </div>
          <el-empty v-else-if="filteredAirspaces.length === 0" description="暂无匹配空域" />
          <div v-else class="airspace-list">
            <div
              v-for="item in filteredAirspaces"
              :key="item.id"
              class="airspace-item"
              :class="{ active: item.id === highlightAirspaceId }"
              @click="focusAirspace(item)"
            >
              <div class="item-title-row">
                <div class="item-title">{{ item.airspaceName || '未命名空域' }}</div>
                <el-tag size="small" :type="getTypeTag(item.airspaceType)" effect="plain">
                  {{ getTypeText(item.airspaceType) }}
                </el-tag>
              </div>
              <div class="item-meta">
                <span>{{ item.minAltitude ?? '-' }}m</span>
                <span class="sep">-</span>
                <span>{{ item.maxAltitude ?? '-' }}m</span>
              </div>
            </div>
          </div>
        </el-scrollbar>
      </div>

      <div class="legend">
        <div class="legend-row">
          <span class="dot prohibited"></span>
          <span>禁飞区</span>
        </div>
        <div class="legend-row">
          <span class="dot restricted"></span>
          <span>限制区</span>
        </div>
        <div class="legend-row">
          <span class="dot controlled"></span>
          <span>管制区</span>
        </div>
        <div class="legend-row">
          <span class="dot open"></span>
          <span>开放区</span>
        </div>
      </div>
    </div>

    <div class="map-pane">
      <div ref="mapEl" class="map"></div>
    </div>

    <el-drawer v-model="drawerVisible" title="空域详情" size="420px" :modal="false" destroy-on-close>
      <div v-if="selectedAirspace" class="detail">
        <div class="detail-title">{{ selectedAirspace.airspaceName || '未命名空域' }}</div>
        <div class="detail-tags">
          <el-tag :type="getTypeTag(selectedAirspace.airspaceType)" effect="plain">
            {{ getTypeText(selectedAirspace.airspaceType) }}
          </el-tag>
          <el-tag type="info" effect="plain">
            {{ selectedAirspace.minAltitude ?? '-' }}m - {{ selectedAirspace.maxAltitude ?? '-' }}m
          </el-tag>
        </div>

        <div class="detail-grid">
          <div class="kv">
            <div class="k">空域级别</div>
            <div class="v">{{ selectedAirspace.airspaceLevel || '-' }}</div>
          </div>
          <div class="kv">
            <div class="k">状态</div>
            <div class="v">{{ selectedAirspace.status === 1 ? '启用' : '禁用' }}</div>
          </div>
          <div class="kv kv-full">
            <div class="k">禁飞原因</div>
            <div class="v">{{ getNoFlyReason(selectedAirspace) }}</div>
          </div>
          <div class="kv kv-full">
            <div class="k">禁飞时段</div>
            <div class="v" style="white-space: pre-line;">{{ getNoFlyTimeRange(selectedAirspace) }}</div>
          </div>
        </div>
      </div>
      <el-empty v-else description="请选择一个空域" />
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import 'leaflet/dist/leaflet.css'
import L from 'leaflet'
import { publicApi } from '@/api'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'

const mapEl = ref()
let map = null
let tileLayer = null
let airspacePolygonLayer = null
let airspaceLabelLayer = null
let districtLayer = null
let resizeObserver = null

const loading = ref(false)
const airspaces = ref([])

const districtKeyword = ref('')
const airspaceKeyword = ref('')

const highlightAirspaceId = ref(null)
const selectedAirspace = ref(null)
const drawerVisible = ref(false)

const polygonById = new Map()

const filteredAirspaces = computed(() => {
  const keyword = airspaceKeyword.value.trim().toLowerCase()
  if (!keyword) return airspaces.value
  return airspaces.value.filter(a => (a.airspaceName || '').toLowerCase().includes(keyword))
})

const getTypeText = (type) => {
  const map = { OPEN: '开放区', CONTROLLED: '管制区', RESTRICTED: '限制区', PROHIBITED: '禁飞区' }
  return map[type] || '未知'
}

const getTypeTag = (type) => {
  const map = { OPEN: 'success', CONTROLLED: 'primary', RESTRICTED: 'warning', PROHIBITED: 'danger' }
  return map[type] || 'info'
}

const getTypeColor = (type) => {
  const map = { OPEN: '#22c55e', CONTROLLED: '#3b82f6', RESTRICTED: '#f59e0b', PROHIBITED: '#ef4444' }
  return map[type] || '#64748b'
}

const getNoFlyReason = (airspace) => {
  if (airspace.noFlyReason) return airspace.noFlyReason
  return airspace.description || '-'
}

const formatDateTime = (val) => {
  if (!val) return ''
  const d = dayjs(val)
  if (!d.isValid()) return String(val)
  return d.format('YYYY-MM-DD HH:mm')
}

const getNoFlyTimeRange = (airspace) => {
  const start = airspace.noFlyStartTime ? formatDateTime(airspace.noFlyStartTime) : ''
  const end = airspace.noFlyEndTime ? formatDateTime(airspace.noFlyEndTime) : ''
  if (!start && !end) return '-'

  // 计算剩余禁飞时间
  let remainingText = ''
  const now = dayjs()
  const endTime = airspace.noFlyEndTime ? dayjs(airspace.noFlyEndTime) : null
  const startTime = airspace.noFlyStartTime ? dayjs(airspace.noFlyStartTime) : null

  if (endTime && endTime.isAfter(now)) {
    // 计算剩余时间
    const diffHours = endTime.diff(now, 'hour')
    const diffMinutes = endTime.diff(now, 'minute') % 60

    if (diffHours > 24) {
      const days = Math.floor(diffHours / 24)
      const hours = diffHours % 24
      remainingText = `\n📢 还需禁飞 ${days} 天 ${hours} 小时`
    } else if (diffHours > 0) {
      remainingText = `\n📢 还需禁飞 ${diffHours} 小时 ${diffMinutes} 分钟`
    } else {
      remainingText = `\n📢 还需禁飞 ${diffMinutes} 分钟`
    }
  } else if (endTime && endTime.isBefore(now)) {
    // 禁飞已结束
    remainingText = '\n✅ 禁飞已结束'
  }

  if (start && !end) return `${start} 起`
  if (!start && end) return `至 ${end}${remainingText}`
  return `${start} - ${end}${remainingText}`
}

let mapInitialized = false

const initMap = () => {
  if (!mapEl.value) {
    return
  }

  // 检查容器是否有实际尺寸，没有则延迟初始化
  const rect = mapEl.value.getBoundingClientRect()
  if (rect.width <= 0 || rect.height <= 0) {
    // 用 ResizeObserver 等待容器有尺寸后再初始化
    if (typeof ResizeObserver !== 'undefined') {
      resizeObserver = new ResizeObserver((entries) => {
        if (mapInitialized) return
        const r = entries?.[0]?.contentRect
        if (r && r.width > 0 && r.height > 0) {
          if (resizeObserver) {
            resizeObserver.disconnect()
            resizeObserver = null
          }
          initMap()
        }
      })
      resizeObserver.observe(mapEl.value)
    }
    return
  }

  try {
    map = L.map(mapEl.value, { zoomControl: true }).setView([22.5431, 114.0579], 12)

    tileLayer = L.tileLayer('https://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
      maxZoom: 19,
      minZoom: 3
    })
    tileLayer.addTo(map)

    airspacePolygonLayer = L.layerGroup().addTo(map)
    airspaceLabelLayer = L.layerGroup().addTo(map)
    districtLayer = L.layerGroup().addTo(map)

    map.on('zoomend', updateAirspaceVisibility)
    map.on('moveend', updateAirspaceVisibility)

    // 初始化完成后，再监听后续尺寸变化
    if (typeof ResizeObserver !== 'undefined') {
      if (!resizeObserver) {
        resizeObserver = new ResizeObserver((entries) => {
          if (!map) return
          const r = entries?.[0]?.contentRect
          if (!r) return
          if (r.width > 0 && r.height > 0) {
            map.invalidateSize({ pan: false })
          }
        })
      }
      resizeObserver.observe(mapEl.value)
    }

    mapInitialized = true
    renderAirspaces()
  } catch (error) {
    console.error('地图初始化失败:', error)
  }
}

const loadAirspaces = async () => {
  loading.value = true
  try {
    const res = await publicApi.getMapDataV2()
    const data = res.data || {}

    // 后端已自动转换为驼峰格式，直接使用即可
    airspaces.value = data.airspaces || []
    console.log(`加载了 ${airspaces.value.length} 个空域`)
    
    // 打印前3个空域的详细信息
    airspaces.value.slice(0, 3).forEach((a, i) => {
      console.log(`空域 ${i + 1} 详情:`, {
        id: a.id,
        name: a.airspaceName,
        type: a.airspaceType,
        shapeType: a.shapeType,
        circleCenter: a.circleCenter,
        circleRadius: a.circleRadius,
        boundaryPolygon: a.boundaryPolygon?.substring(0, 100),
        boundaryLatLngs: a.boundaryLatLngs ? `${a.boundaryLatLngs.length} points` : 'null'
      })
      if (a.boundaryLatLngs && a.boundaryLatLngs.length > 0) {
        console.log(`  boundaryLatLngs[0]:`, a.boundaryLatLngs[0])
      }
    })
    
    renderAirspaces()
  } catch (e) {
    console.error('加载空域数据失败:', e)
    ElMessage.error('加载空域数据失败: ' + (e.message || '未知错误'))
    airspaces.value = []
    renderAirspaces()
  } finally {
    loading.value = false
  }
}

// 解析圆形空域中心点和半径
const parseCircleInfo = (circleCenter, circleRadius) => {
  if (!circleCenter) return null
  
  // 处理空对象 "{}" 或 null
  if (circleCenter === '{}' || circleCenter === '' || circleCenter === null || circleCenter === undefined) {
    console.log('圆形中心点为空，跳过解析')
    return null
  }
  
  try {
    let lat, lng
    console.log('解析圆形中心点:', circleCenter, '半径:', circleRadius, '类型:', typeof circleCenter)
    
    // 支持数组格式 [lng, lat] 或 [lat, lng]
    if (Array.isArray(circleCenter) && circleCenter.length >= 2) {
      const num1 = parseFloat(circleCenter[0])
      const num2 = parseFloat(circleCenter[1])
      // 判断是 [lng, lat] 还是 [lat, lng]，一般经度范围在深圳是 113-115
      if (num1 >= 113 && num1 <= 115) {
        // [lng, lat]
        lng = num1
        lat = num2
      } else {
        // [lat, lng]
        lat = num1
        lng = num2
      }
    }
    // 支持字符串格式 "lng,lat" 或 "lat,lng"
    else if (typeof circleCenter === 'string' && circleCenter.trim() !== '{}') {
      const parts = circleCenter.split(',').map(s => s.trim())
      if (parts.length >= 2) {
        const num1 = parseFloat(parts[0])
        const num2 = parseFloat(parts[1])
        if (num1 >= 113 && num1 <= 115) {
          // "lng,lat"
          lng = num1
          lat = num2
        } else {
          // "lat,lng"
          lat = num1
          lng = num2
        }
      }
    }
    // 支持对象格式 {lat, lng} 或 {lng, lat}
    else if (typeof circleCenter === 'object' && circleCenter !== null && Object.keys(circleCenter).length > 0) {
      if (circleCenter.lat !== undefined && circleCenter.lng !== undefined) {
        lat = parseFloat(circleCenter.lat)
        lng = parseFloat(circleCenter.lng)
      } else if (circleCenter.lng !== undefined && circleCenter.lat !== undefined) {
        lng = parseFloat(circleCenter.lng)
        lat = parseFloat(circleCenter.lat)
      }
    }
    
    console.log('解析结果 lat:', lat, 'lng:', lng)
    
    if (Number.isFinite(lat) && Number.isFinite(lng)) {
      const radius = Number(circleRadius) || 500 // 默认半径500米
      console.log('圆形信息解析成功:', { center: [lat, lng], radius })
      return {
        center: [lat, lng],
        radius
      }
    }
  } catch (e) {
    console.error('解析圆形空域失败:', e)
  }
  return null
}

const parseBoundaryPolygon = (boundaryPolygon, boundaryLatLngs) => {
  // 优先使用后端解析好的 boundaryLatLngs
  if (boundaryLatLngs && Array.isArray(boundaryLatLngs)) {
    console.log(`使用 boundaryLatLngs，共 ${boundaryLatLngs.length} 个点`)
    const validPoints = boundaryLatLngs
      .map(p => Array.isArray(p) ? [Number(p[0]), Number(p[1])] : [Number(p.lat), Number(p.lng)])
      .filter(p => Number.isFinite(p[0]) && Number.isFinite(p[1]))

    console.log(`有效点数: ${validPoints.length}`)
    if (validPoints.length >= 3) {
      // 打印前3个点的详细信息，用于调试
      console.log('前3个点:', validPoints.slice(0, 3).map(p => `lat:${p[0].toFixed(4)}, lng:${p[1].toFixed(4)}`).join(' | '))
      return validPoints
    }
  }

  // 备用：解析 boundaryPolygon JSON
  console.log(`boundaryLatLngs 为空或无效，尝试解析 boundaryPolygon`)
  if (!boundaryPolygon) {
    console.log('boundaryPolygon 也为空')
    return null
  }
  
  if (Array.isArray(boundaryPolygon)) {
    console.log('boundaryPolygon 是数组')
    const validPoints = boundaryPolygon
      .map(p => Array.isArray(p) ? [Number(p[0]), Number(p[1])] : [Number(p.lat), Number(p.lng)])
      .filter(p => Number.isFinite(p[0]) && Number.isFinite(p[1]))

    if (validPoints.length >= 3) return validPoints
  }
  
  try {
    console.log('尝试 JSON.parse boundaryPolygon:', boundaryPolygon.substring(0, 50))
    const arr = JSON.parse(boundaryPolygon)

    // GeoJSON Polygon 格式：{"type":"Polygon","coordinates":[[[lng,lat],...]]}
    if (arr.type === 'Polygon' && Array.isArray(arr.coordinates) && arr.coordinates.length > 0) {
      console.log('识别为 GeoJSON Polygon 格式')
      const coords = arr.coordinates[0] // 取外环
      if (Array.isArray(coords)) {
        const validPoints = coords.map(p => [Number(p[1]), Number(p[0])]).filter(p => Number.isFinite(p[0]) && Number.isFinite(p[1]))
        if (validPoints.length >= 3) return validPoints
      }
    }

    // 普通数组格式：[{"lat":22.540, "lng":114.055}, ...] 或 [[lng,lat],...]
    if (Array.isArray(arr)) {
      console.log(`识别为数组格式，共 ${arr.length} 个点`)
      const validPoints = arr.map(p => {
        if (Array.isArray(p)) {
          // [[lng, lat], ...] 格式，转为 [lat, lng] for Leaflet
          return [Number(p[1]), Number(p[0])]
        }
        // [{"lat":22.540, "lng":114.055}, ...] 格式
        return [Number(p.lat), Number(p.lng)]
      }).filter(p => Number.isFinite(p[0]) && Number.isFinite(p[1]))
      console.log(`有效点数: ${validPoints.length}`)
      if (validPoints.length >= 3) return validPoints
    }
  } catch (e) {
    console.error('JSON.parse 失败:', e)
    return null
  }
  console.log('所有解析方法都失败')
  return null
}

const createLabelMarker = (latlng, text, color) => {
  const html = `<div style="padding:4px 8px;border-radius:999px;background:rgba(255,255,255,0.92);border:1px solid rgba(0,0,0,0.08);box-shadow:0 2px 10px rgba(0,0,0,0.08);font-size:12px;color:#0f172a;white-space:nowrap;">
    <span style="display:inline-block;width:8px;height:8px;border-radius:50%;background:${color};margin-right:6px;"></span>${escapeHtml(text)}
  </div>`
  return L.marker(latlng, {
    icon: L.divIcon({ html, className: 'airspace-label', iconSize: [1, 1], iconAnchor: [0, 0] })
  })
}

const escapeHtml = (str) => {
  return String(str)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#039;')
}

const renderAirspaces = () => {
  if (!map || !airspacePolygonLayer || !airspaceLabelLayer) return
  airspacePolygonLayer.clearLayers()
  airspaceLabelLayer.clearLayers()
  polygonById.clear()

  airspaces.value.forEach((a, index) => {
    const color = getTypeColor(a.airspaceType)
    let layer = null
    let center = null
    let bounds = null

    // 判断空域形状：圆形或多边形
    const isCircle = a.shapeType === 'CIRCLE' || a.airspaceName?.includes('圆形')
    
    if (isCircle) {
      // 处理圆形空域
      console.log(`处理圆形空域 ${a.id} (${a.airspaceName}):`, { 
        circleCenter: a.circleCenter, 
        circleRadius: a.circleRadius,
        boundaryPolygon: a.boundaryPolygon,
        boundaryLatLngs: a.boundaryLatLngs 
      })
      
      // 尝试从多个字段获取圆形数据
      const circleInfo = parseCircleInfo(a.circleCenter || a.boundaryPolygon, a.circleRadius)
      if (!circleInfo) {
        console.warn(`空域 ${a.id} (${a.airspaceName}) 圆形数据解析失败，跳过`, { 
          circleCenter: a.circleCenter, 
          circleRadius: a.circleRadius,
          boundaryPolygon: a.boundaryPolygon 
        })
        return
      }

      center = circleInfo.center
      layer = L.circle(center, {
        radius: circleInfo.radius,
        color,
        weight: a.airspaceType === 'PROHIBITED' ? 3 : 2,
        opacity: 0.9,
        fillColor: color,
        fillOpacity: a.airspaceType === 'OPEN' ? 0.08 : 0.18
      })

      console.log(`圆形空域 ${a.id} 创建:`, { center, radius: circleInfo.radius })
    } else {
      // 处理多边形空域
      const latlngs = parseBoundaryPolygon(a.boundaryPolygon, a.boundaryLatLngs)
      if (!latlngs) {
        console.warn(`空域 ${a.id} (${a.airspaceName}) 解析失败，跳过`, { boundaryPolygon: a.boundaryPolygon, boundaryLatLngs: a.boundaryLatLngs, shapeType: a.shapeType })
        return
      }

      console.log(`处理多边形空域 ${a.id} (${a.airspaceName}):`, {
        latlngsCount: latlngs.length,
        firstPoint: latlngs[0],
        secondPoint: latlngs[1],
        thirdPoint: latlngs[2],
        fourthPoint: latlngs[3],
        lastPoint: latlngs[latlngs.length - 1]
      })

      bounds = L.latLngBounds(latlngs)
      center = bounds.getCenter()

      console.log(`多边形空域 ${a.id} 边界:`, bounds, `中心:`, center)

      layer = L.polygon(latlngs, {
        color,
        weight: a.airspaceType === 'PROHIBITED' ? 3 : 2,
        opacity: 0.9,
        fillColor: color,
        fillOpacity: a.airspaceType === 'OPEN' ? 0.08 : 0.18
      })
    }

    layer.on('click', () => openDetail(a))
    layer.addTo(airspacePolygonLayer)

    console.log(`空域 ${a.id} (${a.airspaceName}) 图层已添加`, {
      layerType: isCircle ? 'circle' : 'polygon',
      layerBounds: layer.getBounds(),
      layerStyle: layer.options
    })

    // 添加到地图后再获取边界
    try {
      bounds = layer.getBounds()
    } catch (e) {
      console.error(`空域 ${a.id} (${a.airspaceName}) 获取边界失败:`, e)
      return
    }

    // 存储空域边界信息
    layer.airspaceBounds = bounds
    layer.airspaceId = a.id

    polygonById.set(a.id, layer)

    console.log(`空域 ${a.id} (${a.airspaceName}) 存储完成，当前 polygonById 大小:`, polygonById.size)

    // 确保 center 有效，center 可能是数组 [lat, lng] 或 LatLng 对象
    let lat, lng
    if (Array.isArray(center) && center.length === 2) {
      lat = center[0]
      lng = center[1]
    } else if (center && typeof center.lat === 'number' && typeof center.lng === 'number') {
      lat = center.lat
      lng = center.lng
    }
    
    if (Number.isFinite(lat) && Number.isFinite(lng)) {
      const label = createLabelMarker([lat, lng], a.airspaceName || '空域', color)
      label.airspaceId = a.id
      label.on('click', () => openDetail(a))
      label.addTo(airspaceLabelLayer)
    } else {
      console.warn(`空域 ${a.id} (${a.airspaceName}) 中心点无效，跳过标签创建:`, center)
    }
  })

  console.log(`渲染完成！总共加载了 ${polygonById.size} 个空域`)
  console.log(`airspacePolygonLayer 图层数:`, airspacePolygonLayer.getLayers().length)
  console.log(`airspaceLabelLayer 图层数:`, airspaceLabelLayer.getLayers().length)

  // 自动调整地图视角到所有空域
  if (polygonById.size > 0) {
    try {
      const allBounds = L.latLngBounds([])
      polygonById.forEach((layer) => {
        if (layer && layer.getBounds) {
          allBounds.extend(layer.getBounds())
        }
      })
      if (allBounds.isValid()) {
        console.log('自动调整地图视角到所有空域:', allBounds)
        map.fitBounds(allBounds, { padding: [50, 50], maxZoom: 12 })
      }
    } catch (e) {
      console.warn('自动调整地图视角失败:', e)
    }
  }

  // 初始更新可见性
  updateAirspaceVisibility()
}

// 根据地图视野和缩放级别更新空域可见性
const updateAirspaceVisibility = () => {
  if (!map) return

  const zoom = map.getZoom()
  const mapBounds = map.getBounds()

  // 缩放级别阈值
  const zoomThreshold = 8 // 缩放级别≥8时，只显示视野内的空域
  const padding = 0.5 // 视野外扩容（度数）

  if (zoom < zoomThreshold) {
    // 缩放级别低时，显示所有空域（全国视图）
    airspacePolygonLayer.eachLayer(polygon => {
      polygon.setStyle({ opacity: 0.9, fillOpacity: 0.18 })
      polygon.addTo(airspacePolygonLayer)
    })

    airspaceLabelLayer.eachLayer(marker => {
      marker.addTo(airspaceLabelLayer)
    })
  } else {
    // 缩放级别高时，只显示当前视野范围内的空域
    const extendedBounds = mapBounds.pad(padding)

    airspacePolygonLayer.eachLayer(polygon => {
      if (!polygon.airspaceBounds) return

      // 判断空域是否在视野范围内（或部分在视野内）
      const airspaceBounds = polygon.airspaceBounds

      if (extendedBounds.intersects(airspaceBounds)) {
        // 空域在视野内，显示
        polygon.setStyle({ opacity: 0.9, fillOpacity: 0.18 })
        polygon.addTo(airspacePolygonLayer)
      } else {
        // 空域在视野外，隐藏
        polygon.remove()
      }
    })

    airspaceLabelLayer.eachLayer(marker => {
      if (!marker.airspaceId) return

      const polygon = polygonById.get(marker.airspaceId)
      if (polygon && polygon.airspaceBounds) {
        const airspaceBounds = polygon.airspaceBounds

        if (extendedBounds.intersects(airspaceBounds)) {
          marker.addTo(airspaceLabelLayer)
        } else {
          marker.remove()
        }
      }
    })
  }
}

const focusAirspace = (airspace) => {
  const polygon = polygonById.get(airspace.id)
  highlightAirspaceId.value = airspace.id

  polygonById.forEach((p, id) => {
    const baseColor = getTypeColor(airspaces.value.find(a => a.id === id)?.airspaceType)
    p.setStyle({
      color: baseColor,
      weight: id === highlightAirspaceId.value ? 4 : (airspaces.value.find(a => a.id === id)?.airspaceType === 'PROHIBITED' ? 3 : 2),
      fillOpacity: id === highlightAirspaceId.value ? 0.28 : ((airspaces.value.find(a => a.id === id)?.airspaceType === 'OPEN') ? 0.08 : 0.18)
    })
  })

  if (polygon) {
    // 使用缓存的边界，避免图层被移除后 getBounds() 失败
    const bounds = polygon.airspaceBounds || polygon.getBounds()
    map.fitBounds(bounds, { padding: [30, 30] })
    openDetail(airspace)
  }
}

const openDetail = (airspace) => {
  selectedAirspace.value = airspace
  drawerVisible.value = true
  highlightAirspaceId.value = airspace.id
}

const jsonp = (url, callbackParam = 'callback', timeoutMs = 12000) => {
  return new Promise((resolve, reject) => {
    const cbName = `__amap_jsonp_${Date.now()}_${Math.floor(Math.random() * 1000)}`
    const script = document.createElement('script')
    const timer = setTimeout(() => {
      cleanup()
      reject(new Error('jsonp timeout'))
    }, timeoutMs)

    const cleanup = () => {
      clearTimeout(timer)
      delete window[cbName]
      if (script.parentNode) script.parentNode.removeChild(script)
    }

    window[cbName] = (data) => {
      cleanup()
      resolve(data)
    }

    const sep = url.includes('?') ? '&' : '?'
    script.src = `${url}${sep}${callbackParam}=${cbName}`
    script.onerror = () => {
      cleanup()
      reject(new Error('jsonp error'))
    }
    document.body.appendChild(script)
  })
}

const searchDistrict = async () => {
  const keyword = districtKeyword.value.trim()
  if (!keyword) {
    ElMessage.warning('请输入搜索关键词')
    return
  }

  try {
    console.log('开始搜索位置:', keyword)

    // 调用后端API进行位置搜索
    const response = await fetch('/api/location/search', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({ keyword })
    })

    const result = await response.json()

    console.log('后端API返回数据:', result)

    if (result.code !== 200 || !result.data || !result.data.data || result.data.data.length === 0) {
      ElMessage.warning(result.message || `未找到位置"${keyword}"，请尝试更详细的关键词`)
      return
    }

    // 清除之前的搜索结果
    districtLayer.clearLayers()

    // 将所有搜索结果添加到地图
    const markers = []
    const locations = result.data.data

    locations.forEach((geo, index) => {
      const location = geo.location
      const formattedAddress = geo.formatted_address || geo.address || ''
      const level = geo.level || ''
      const name = geo.name || keyword

      if (!location) return

      const [lng, lat] = location.split(',').map(Number)
      if (!Number.isFinite(lat) || !Number.isFinite(lng)) return

      console.log(`处理第${index + 1}个结果:`, name, location)

      // 创建标记
      const marker = L.marker([lat, lng], {
        icon: L.divIcon({
          html: `<div style="
            width: 32px;
            height: 32px;
            background: #8b5cf6;
            border: 3px solid #fff;
            border-radius: 50% 50% 0 50%;
            transform: rotate(45deg);
            box-shadow: 0 2px 8px rgba(139, 92, 246, 0.4);
          "></div>`,
          className: 'search-marker',
          iconSize: [32, 32],
          iconAnchor: [16, 32]
        })
      })

      // 设置弹窗内容
      const popupContent = `
        <div style="font-size:13px;min-width:200px;padding:4px 0;">
          <div style="font-weight:600;margin-bottom:6px;color:#0f172a;">${escapeHtml(name)}</div>
          <div style="color:#64748b;margin-bottom:4px;">${escapeHtml(formattedAddress)}</div>
          ${level ? `<div style="color:#94a3b8;font-size:12px;">级别: ${escapeHtml(level)}</div>` : ''}
        </div>
      `
      marker.bindPopup(popupContent)

      marker.addTo(districtLayer)
      markers.push([lat, lng])
    })

    if (markers.length > 0) {
      // 调整地图视野以显示所有搜索结果
      if (markers.length === 1) {
        // 只有一个结果，直接缩放到该位置
        map.setView(markers[0], 15)
        setTimeout(() => {
          districtLayer.eachLayer(layer => {
            if (layer.openPopup) {
              layer.openPopup()
            }
          })
        }, 300)
      } else {
        // 多个结果，缩放到所有点的边界
        const bounds = L.latLngBounds(markers)
        map.fitBounds(bounds, { padding: [50, 50], maxZoom: 15 })
      }

      ElMessage.success(`找到 ${locations.length} 个结果`)
    }
  } catch (e) {
    console.error('搜索位置失败:', e)
    ElMessage.error('位置搜索失败，请检查网络或稍后再试')
  }
}

onMounted(async () => {
  await nextTick()
  initMap()
  await loadAirspaces()
})

onBeforeUnmount(() => {
  mapInitialized = false
  if (map) {
    map.remove()
    map = null
  }
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }

  // 清理图层引用
  airspacePolygonLayer = null
  airspaceLabelLayer = null
  districtLayer = null
  tileLayer = null

  // 清理 Map
  polygonById.clear()
})
</script>

<style scoped>
.airspace-info-page {
  display: flex;
  height: calc(100vh - 220px);
  min-height: 680px;
  border: 1px solid #ebeef5;
  border-radius: 12px;
  overflow: hidden;
  background: #fff;
}

/* 弹窗样式调整，确保不超出第二条导航栏 */
:deep(.el-drawer) {
  top: 120px !important;
  height: calc(100vh - 120px) !important;
}

:deep(.el-drawer__header) {
  margin-bottom: 16px;
  padding: 16px 20px;
  border-bottom: 1px solid #ebeef5;
}

.left-pane {
  width: 360px;
  border-right: 1px solid #ebeef5;
  padding: 18px 16px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  background: #fcfcfd;
}

.pane-title {
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
}

.pane-subtitle {
  margin-top: -10px;
  font-size: 12px;
  color: #94a3b8;
  letter-spacing: 0.5px;
  text-transform: uppercase;
}

.block {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 10px;
  padding: 12px;
}

.block-grow {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.block-label {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 10px;
}

.row {
  display: flex;
  gap: 10px;
  align-items: center;
}

.row-btn {
  flex-shrink: 0;
}

.hint {
  margin-top: 8px;
  font-size: 12px;
  color: #94a3b8;
}

.airspace-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.airspace-item {
  padding: 10px 10px;
  border: 1px solid #f1f5f9;
  border-radius: 10px;
  background: #fff;
  cursor: pointer;
  transition: all 0.15s ease;
}

.airspace-item:hover {
  border-color: #dbeafe;
  box-shadow: 0 6px 16px rgba(15, 23, 42, 0.06);
  transform: translateY(-1px);
}

.airspace-item.active {
  border-color: #93c5fd;
  background: #eff6ff;
}

.item-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}

.item-title {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.item-meta {
  font-size: 12px;
  color: #64748b;
}

.sep {
  margin: 0 6px;
  color: #cbd5e1;
}

.legend {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  padding: 10px 12px;
  border: 1px solid #ebeef5;
  border-radius: 10px;
  background: #fff;
}

.legend-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #475569;
}

.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.dot.prohibited { background: #ef4444; }
.dot.restricted { background: #f59e0b; }
.dot.controlled { background: #3b82f6; }
.dot.open { background: #22c55e; }

.map-pane {
  flex: 1;
  position: relative;
  background: #fff;
  min-height: 400px; /* 确保最小高度 */
  min-width: 400px;  /* 确保最小宽度 */
}

.map {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  width: 100%;
  height: 100%;
}

.detail {
  padding: 8px 2px 4px;
}

.detail-title {
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
  margin-bottom: 10px;
}

.detail-tags {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.kv {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 12px;
}

.kv-full {
  grid-column: 1 / -1;
}

.k {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 6px;
}

.v {
  font-size: 14px;
  color: #0f172a;
  line-height: 1.5;
  white-space: pre-wrap;
}
</style>

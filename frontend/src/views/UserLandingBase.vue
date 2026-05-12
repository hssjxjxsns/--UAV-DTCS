<template>
  <div class="landing-base-page">
    <div class="left-pane">
      <div class="pane-title">起降点</div>
      <div class="pane-subtitle">Landing Point</div>

      <div class="block">
        <el-button type="primary" @click="openApplyDialog" style="width: 100%">
          <el-icon><Plus /></el-icon>
          申请起降点
        </el-button>
      </div>

      <div class="block block-grow">
        <div class="block-label">起降点</div>
        <el-scrollbar height="100%">
          <div v-if="loading" class="list-skeleton">
            <el-skeleton :rows="6" animated />
          </div>
          <el-empty v-else-if="landingPoints.length === 0" description="暂无起降点，点击上方按钮申请" />
          <div v-else class="landing-list">
            <div
              v-for="item in landingPoints"
              :key="item.id"
              class="landing-item"
              :class="{ active: selectedPoint?.id === item.id }"
              @click="selectPoint(item)"
            >
              <div class="item-status" :class="getStatusClass(item.approvalStatus)"></div>
              <div class="item-content">
                <div class="item-title">{{ item.pointName || '未命名起降点' }}</div>
                <div class="item-meta">
                  <span>{{ getPointTypeText(item.pointType) }}</span>
                  <span class="sep">|</span>
                  <span>容量: {{ item.capacity || '-' }}架</span>
                </div>
                <div class="item-address">{{ item.address || '-' }}</div>
                <div class="item-tags" v-if="item.sourceType === 'USER'">
                  <el-tag size="small" type="success" effect="plain">
                    我的申请
                  </el-tag>
                  <el-tag size="small" :type="getStatusTag(item.approvalStatus)" effect="plain">
                    {{ getStatusText(item.approvalStatus) }}
                  </el-tag>
                </div>
              </div>
            </div>
          </div>
        </el-scrollbar>
      </div>
    </div>

    <div class="map-pane">
      <div class="map-search-overlay">
        <LocationSearch @select="handleMainMapSearchResultSelect" />
      </div>
      <div ref="mapEl" class="map"></div>
    </div>

    <!-- 申请对话框 -->
    <el-dialog
      v-model="applyDialogVisible"
      :title="isEditing ? '编辑起降点' : '申请起降点'"
      width="700px"
      :close-on-click-modal="false"
    >
      <el-form :model="applyForm" :rules="applyRules" ref="applyFormRef" label-width="120px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="起降点名称" prop="pointName">
              <el-input v-model="applyForm.pointName" placeholder="请输入起降点名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="起降点类型" prop="pointType">
              <el-select v-model="applyForm.pointType" placeholder="请选择类型" style="width: 100%">
                <el-option label="通用起降点" value="GENERAL" />
                <el-option label="固定基地" value="BASE" />
                <el-option label="临时起降点" value="TEMPORARY" />
                <el-option label="起降场" value="AIRFIELD" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="经度" prop="longitude">
              <el-input-number
                v-model="applyForm.longitude"
                :precision="6"
                :min="-180"
                :max="180"
                placeholder="请输入经度"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="纬度" prop="latitude">
              <el-input-number
                v-model="applyForm.latitude"
                :precision="6"
                :min="-90"
                :max="90"
                placeholder="请输入纬度"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="详细地址" prop="address">
          <el-input
            v-model="applyForm.address"
            placeholder="请输入详细地址"
            type="textarea"
            :rows="2"
          />
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="海拔高度(m)" prop="altitude">
              <el-input-number
                v-model="applyForm.altitude"
                :precision="0"
                :min="0"
                placeholder="请输入海拔高度"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="容量(架)" prop="capacity">
              <el-input-number
                v-model="applyForm.capacity"
                :precision="0"
                :min="1"
                placeholder="请输入容量"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 图片上传功能暂时移除，待数据库支持 images 字段后再启用 -->
        <!-- <el-form-item label="图片上传" prop="images" required>
          <el-alert
            title="请上传至少一张起降地现场图片"
            type="info"
            :closable="false"
            show-icon
            style="margin-bottom: 10px;"
          />
          <el-upload
            v-model:file-list="imageFileList"
            action="#"
            :auto-upload="false"
            list-type="picture-card"
            :limit="5"
            :on-preview="handlePicturePreview"
            :on-remove="handleImageRemove"
            :before-upload="beforeUpload"
            :http-request="handleImageUpload"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
        </el-form-item> -->

        <!-- 备注说明功能暂时移除，待数据库支持 remarks 字段后再启用 -->
        <!-- <el-form-item label="备注说明">
          <el-input
            v-model="applyForm.remarks"
            type="textarea"
            :rows="3"
            placeholder="请输入备注说明（可选）"
          />
        </el-form-item> -->
      </el-form>

      <template #footer>
        <el-button @click="applyDialogVisible = false">取消</el-button>
        <el-button @click="openMapPicker">在地图上选点</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          {{ isEditing ? '保存修改' : '提交申请' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 地图选点对话框 -->
    <el-dialog
      v-model="mapPickerVisible"
      title="在地图上选择位置"
      width="900px"
      :close-on-click-modal="false"
    >
      <div class="map-picker-container">
        <div class="picker-search">
          <LocationSearch @select="handleSearchResultSelect" />
        </div>
        <div class="picker-info">
          <div class="info-item">
            <span class="info-label">经度:</span>
            <span class="info-value">{{ pickedCoordinates.lng?.toFixed(6) || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">纬度:</span>
            <span class="info-value">{{ pickedCoordinates.lat?.toFixed(6) || '-' }}</span>
          </div>
          <div class="info-hint">点击地图选择位置，或使用上方搜索</div>
        </div>
        <div ref="pickerMapEl" class="picker-map"></div>
      </div>

      <template #footer>
        <el-button @click="mapPickerVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmMapPick" :disabled="!pickedCoordinates.lng">
          确认选择
        </el-button>
      </template>
    </el-dialog>

    <!-- 图片预览功能暂时移除，待数据库支持 images 字段后再启用 -->
    <!-- <el-dialog v-model="previewVisible" title="图片预览" width="50%">
      <img :src="previewUrl" style="width: 100%" />
    </el-dialog> -->
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import 'leaflet/dist/leaflet.css'
import L from 'leaflet'
import LocationSearch from '@/components/LocationSearch.vue'
import axios from 'axios'

const mapEl = ref()
const pickerMapEl = ref()
let map = null
let pickerMap = null
let tileLayer = null
let markerLayer = null
let pickerMarker = null
let resizeObserver = null

const loading = ref(false)
const landingPoints = ref([])
const selectedPoint = ref(null)
const applyDialogVisible = ref(false)
const mapPickerVisible = ref(false)
// 图片预览功能暂时移除，待数据库支持 images 字段后再启用
// const previewVisible = ref(false)
// const previewUrl = ref('')
const isEditing = ref(false)
const submitting = ref(false)
const applyFormRef = ref()

const pickedCoordinates = reactive({ lng: null, lat: null })

const applyForm = reactive({
  id: null,
  pointName: '',
  pointType: 'GENERAL',
  longitude: null,
  latitude: null,
  address: '',
  altitude: null,
  capacity: 10
  // remarks: ''  // 暂时移除，待数据库支持 remarks 字段后再启用
})

// 图片上传功能暂时移除，待数据库支持 images 字段后再启用
// const imageFileList = ref([])

const applyRules = {
  pointName: [{ required: true, message: '请输入起降地名称', trigger: 'blur' }],
  pointType: [{ required: true, message: '请选择起降地类型', trigger: 'change' }],
  longitude: [{ required: true, message: '请输入经度', trigger: 'blur' }],
  latitude: [{ required: true, message: '请输入纬度', trigger: 'blur' }],
  address: [{ required: true, message: '请输入详细地址', trigger: 'blur' }],
  altitude: [{ required: true, message: '请输入海拔高度', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入容量', trigger: 'blur' }]
  // images: [{ required: true, message: '请上传至少一张图片', trigger: 'change' }]
}

const getStatusText = (status) => {
  const map = {
    'PENDING': '待审批',
    'APPROVED': '已批准',
    'REJECTED': '已拒绝',
    'ADMIN': '官方'
  }
  return map[status] || '未知'
}

const getPointTypeText = (type) => {
  const map = {
    'GENERAL': '通用起降点',
    'BASE': '固定基地',
    'TEMPORARY': '临时起降点',
    'AIRFIELD': '起降场'
  }
  return map[type] || type
}

const getStatusClass = (status) => {
  const map = {
    'PENDING': 'status-pending',
    'APPROVED': 'status-approved',
    'REJECTED': 'status-rejected',
    'ADMIN': 'status-admin'
  }
  return map[status] || 'status-default'
}

const getStatusTag = (status) => {
  const map = {
    'PENDING': 'warning',
    'APPROVED': 'success',
    'REJECTED': 'danger',
    'ADMIN': 'info'
  }
  return map[status] || 'info'
}

let mapInitialized = false

const initMap = () => {
  if (!mapEl.value) {
    return
  }

  // 检查容器是否有实际尺寸，没有则延迟初始化
  const rect = mapEl.value.getBoundingClientRect()
  if (rect.width <= 0 || rect.height <= 0) {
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

    tileLayer = L.tileLayer('https://webrd02.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=7&x={x}&y={y}&z={z}', {
      maxZoom: 19,
      minZoom: 3
    })
    tileLayer.addTo(map)

    markerLayer = L.layerGroup().addTo(map)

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
    renderMarkers()
  } catch (error) {
    console.error('地图初始化失败:', error)
  }
}

const initPickerMap = async () => {
  await nextTick()
  
  if (pickerMap) {
    pickerMap.remove()
  }
  
  pickerMap = L.map(pickerMapEl.value, { zoomControl: true })
  
  // 如果已有坐标,设置地图中心
  if (applyForm.latitude && applyForm.longitude) {
    pickerMap.setView([applyForm.latitude, applyForm.longitude], 15)
    
    // 添加已有标记
    if (pickerMarker) {
      pickerMarker.remove()
    }
    pickerMarker = L.marker([applyForm.latitude, applyForm.longitude])
      .bindPopup('当前选中的位置')
      .addTo(pickerMap)
  } else {
    pickerMap.setView([22.5431, 114.0579], 12)
  }

  L.tileLayer(
    'https://webrd02.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=7&x={x}&y={y}&z={z}',
    { maxZoom: 18, attribution: '© 高德地图' }
  ).addTo(pickerMap)

  // 点击地图事件
  pickerMap.on('click', (e) => {
    const { lat, lng } = e.latlng
    pickedCoordinates.lat = lat
    pickedCoordinates.lng = lng

    // 更新或创建标记
    if (pickerMarker) {
      pickerMarker.setLatLng([lat, lng])
    } else {
      pickerMarker = L.marker([lat, lng])
        .bindPopup(`经度: ${lng.toFixed(6)}, 纬度: ${lat.toFixed(6)}`)
        .addTo(pickerMap)
    }
  })
}

// 地图选点对话框中的位置搜索结果处理
const handleSearchResultSelect = (result) => {
  pickedCoordinates.lat = result.lat
  pickedCoordinates.lng = result.lng

  // 更新地图位置
  if (pickerMap) {
    pickerMap.setView([result.lat, result.lng], 15)

    // 更新或创建标记
    if (pickerMarker) {
      pickerMarker.setLatLng([result.lat, result.lng])
      pickerMarker.bindPopup(`经度: ${result.lng.toFixed(6)}, 纬度: ${result.lat.toFixed(6)}`)
    } else {
      pickerMarker = L.marker([result.lat, result.lng])
        .bindPopup(`经度: ${result.lng.toFixed(6)}, 纬度: ${result.lat.toFixed(6)}`)
        .addTo(pickerMap)
    }
  }
}

const loadLandingPoints = async () => {
  loading.value = true
  try {
    const token = localStorage.getItem('token')
    if (!token) {
      console.warn('未找到token，用户可能未登录')
      landingPoints.value = []
      return
    }

    console.log('开始加载起降点数据...')
    const response = await fetch('/api/landing-points/enabled', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const data = await response.json()
    console.log('起降点接口返回:', data)

    if (data.code === 200) {
      landingPoints.value = data.data || []
      console.log(`加载了 ${landingPoints.value.length} 个起降点`)
      renderMarkers()
    } else {
      console.error('加载起降点失败:', data.message)
      ElMessage.error(data.message || '加载起降点失败')
    }
  } catch (error) {
    console.error('加载起降地失败:', error)
    ElMessage.error('加载起降地失败: ' + (error.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

const renderMarkers = () => {
  if (!map || !markerLayer) return
  markerLayer.clearLayers()

  landingPoints.value.forEach(point => {
    if (!point.latitude || !point.longitude) return

    const color = point.approvalStatus === 'APPROVED' ? '#22c55e' :
                  point.approvalStatus === 'ADMIN' ? '#3b82f6' :
                  point.approvalStatus === 'REJECTED' ? '#ef4444' : '#f59e0b'

    const marker = L.marker([point.latitude, point.longitude], {
      icon: L.divIcon({
        html: `<div style="
          width: 32px;
          height: 32px;
          background: ${color};
          border: 3px solid #fff;
          border-radius: 50%;
          box-shadow: 0 2px 8px rgba(0,0,0,0.2);
        "></div>`,
        className: 'landing-marker',
        iconSize: [32, 32],
        iconAnchor: [16, 16]
      })
    })

    const popupContent = `
      <div style="padding:8px;min-width:200px;">
        <div style="font-weight:600;margin-bottom:6px;">${point.pointName || '未命名'}</div>
        <div style="font-size:12px;color:#64748b;">${point.address || ''}</div>
        <div style="margin-top:8px;">
          <span style="padding:2px 8px;border-radius:4px;font-size:12px;
            background:${point.approvalStatus === 'APPROVED' ? '#dcfce7' : '#fef3c7'};
            color:${point.approvalStatus === 'APPROVED' ? '#166534' : '#92400e'};
          ">
            ${getStatusText(point.approvalStatus)}
          </span>
        </div>
      </div>
    `
    marker.bindPopup(popupContent)
    marker.pointId = point.id
    marker.on('click', () => selectPoint(point))
    marker.addTo(markerLayer)

    // 添加名称标签
    const labelHtml = `<div style="padding:4px 8px;border-radius:999px;background:rgba(255,255,255,0.92);border:1px solid rgba(0,0,0,0.08);box-shadow:0 2px 10px rgba(0,0,0,0.08);font-size:12px;color:#0f172a;white-space:nowrap;">
      <span style="display:inline-block;width:8px;height:8px;border-radius:50%;background:${color};margin-right:6px;"></span>${point.pointName || '未命名起降点'}
    </div>`
    const labelMarker = L.marker([point.latitude, point.longitude], {
      icon: L.divIcon({ html: labelHtml, className: 'landing-label', iconSize: [1, 1], iconAnchor: [20, 40] })
    })
    labelMarker.addTo(markerLayer)
  })
}

const selectPoint = (point) => {
  selectedPoint.value = point
  highlightMarker(point.id)
}

// 主地图搜索结果处理
const handleMainMapSearchResultSelect = (result) => {
  if (map) {
    map.setView([result.lat, result.lng], 14)

    // 添加临时标记
    const tempMarker = L.marker([result.lat, result.lng])
      .bindPopup(result.address)
      .addTo(map)
    tempMarker.openPopup()

    // 3秒后移除临时标记
    setTimeout(() => {
      tempMarker.remove()
    }, 3000)
  }
}

const highlightMarker = (pointId) => {
  markerLayer.eachLayer(marker => {
    if (marker.pointId === pointId) {
      marker.openPopup()
      map.flyTo([pointId ? landingPoints.value.find(p => p.id === pointId)?.latitude : 22.5431,
                  pointId ? landingPoints.value.find(p => p.id === pointId)?.longitude : 114.0579], 14)
    }
  })
}

const openApplyDialog = () => {
  isEditing.value = false
  resetForm()
  applyDialogVisible.value = true
}

const openMapPicker = async () => {
  mapPickerVisible.value = true
  await nextTick()
  await initPickerMap()
}

const confirmMapPick = () => {
  if (pickedCoordinates.lat && pickedCoordinates.lng) {
    applyForm.latitude = pickedCoordinates.lat
    applyForm.longitude = pickedCoordinates.lng
    mapPickerVisible.value = false
  }
}

const resetForm = () => {
  Object.assign(applyForm, {
    id: null,
    pointName: '',
    pointType: 'GENERAL',
    longitude: null,
    latitude: null,
    address: '',
    altitude: null,
    capacity: 10
    // remarks: ''  // 暂时移除，待数据库支持 remarks 字段后再启用
  })
  // 图片上传功能暂时移除，待数据库支持 images 字段后再启用
  // imageFileList.value = []
  applyFormRef.value?.clearValidate()
}

const handleSubmit = async () => {
  // 图片上传功能暂时移除，待数据库支持 images 字段后再启用
  // // 检查是否上传了图片
  // if (imageFileList.value.length === 0) {
  //   ElMessage.warning('请上传至少一张起降地图片')
  //   return
  // }

  await applyFormRef.value.validate()
  submitting.value = true

  try {
    const token = localStorage.getItem('token')

    // 图片上传功能暂时移除，待数据库支持 images 字段后再启用
    // applyForm.images = imageFileList.value.map(f => f.response?.url || f.url).join(',')

    const payload = {
      ...applyForm,
      longitude: Number(applyForm.longitude),
      latitude: Number(applyForm.latitude),
      altitude: Number(applyForm.altitude),
      capacity: Number(applyForm.capacity),
      sourceType: 'USER', // 用户申请
      status: 0, // 默认状态：0-禁用，等待审批通过后设为1
      approvalStatus: 'PENDING' // 待审批
    }

    if (isEditing.value) {
      const response = await fetch(`/api/landing-points/${applyForm.id}`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify(payload)
      })
      const data = await response.json()
      if (data.code === 200) {
        ElMessage.success('修改成功')
        applyDialogVisible.value = false
        loadLandingPoints()
      } else {
        ElMessage.error(data.message || '修改失败')
      }
    } else {
      const response = await fetch('/api/landing-points', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify(payload)
      })
      const data = await response.json()
      if (data.code === 200) {
        ElMessage.success('申请已提交，等待审批')
        applyDialogVisible.value = false
        loadLandingPoints()
      } else {
        ElMessage.error(data.message || '申请失败')
      }
    }
  } catch (error) {
    console.error('提交失败', error)
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

// 图片上传功能暂时移除，待数据库支持 images 字段后再启用
// const beforeUpload = (file) => {
//   const isImage = file.type.startsWith('image/')
//   const isLt5M = file.size / 1024 / 1024 < 5
//   if (!isImage) {
//     ElMessage.error('只能上传图片文件！')
//     return false
//   }
//   if (!isLt5M) {
//     ElMessage.error('图片大小不能超过5MB！')
//     return false
//   }
//   return true
// }

// const handleImageUpload = async (options) => {
//   const { file, onSuccess, onError } = options
//   try {
//     const token = localStorage.getItem('token')
//     const formData = new FormData()
//     formData.append('file', file)

//     const response = await fetch('/api/identity/upload', {
//       method: 'POST',
//       headers: { 'Authorization': `Bearer ${token}` },
//       body: formData
//     })
//     const data = await response.json()
//     if (data.code === 200) {
//       onSuccess({ url: data.data.url }, file)
//       ElMessage.success('上传成功')
//     } else {
//       onError(new Error(data.message || '上传失败'))
//       ElMessage.error(data.message || '上传失败')
//     }
//   } catch (error) {
//     onError(error)
//     ElMessage.error('上传失败')
//   }
// }

// const handleImageRemove = (file) => {
//   const index = imageFileList.value.indexOf(file)
//   if (index > -1) {
//     imageFileList.value.splice(index, 1)
//   }
// }

// const handlePicturePreview = (file) => {
//   previewUrl.value = file.url || file.response?.url
//   previewVisible.value = true
// }

onMounted(async () => {
  await nextTick()
  initMap()
  loadLandingPoints()
})

onBeforeUnmount(() => {
  mapInitialized = false
  if (map) {
    map.remove()
    map = null
  }
  if (pickerMap) {
    pickerMap.remove()
    pickerMap = null
  }
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
})
</script>

<style scoped>
.landing-base-page {
  display: flex;
  height: calc(100vh - 220px);
  min-height: 680px;
  border: 1px solid #ebeef5;
  border-radius: 12px;
  overflow: hidden;
  background: #fff;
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

.landing-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.landing-item {
  display: flex;
  border: 1px solid #f1f5f9;
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
  transition: all 0.15s ease;
  overflow: hidden;
}

.landing-item:hover {
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);
  transform: translateY(-1px);
}

.landing-item.active {
  border-color: #93c5fd;
  background: #eff6ff;
}

.item-status {
  width: 4px;
  background: #e2e8f0;
}
.status-pending { background: #f59e0b; }
.status-approved { background: #10b981; }
.status-rejected { background: #ef4444; }
.status-admin { background: #3b82f6; }

.item-content {
  flex: 1;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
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

.item-address {
  font-size: 12px;
  color: #94a3b8;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-tags {
  display: flex;
  gap: 6px;
  margin-top: 4px;
}

.sep {
  margin: 0 6px;
  color: #cbd5e1;
}

.map-pane {
  flex: 1;
  position: relative;
  background: #fff;
}

.map-search-overlay {
  position: absolute;
  top: 16px;
  right: 16px;
  z-index: 1000;
  width: 340px;
  background: rgba(255, 255, 255, 0.95);
  padding: 12px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.map {
  position: absolute;
  inset: 0;
}

.map-picker-container {
  display: flex;
  flex-direction: column;
  gap: 12px;
  height: 500px;
}

.picker-search {
  padding: 0;
}

.picker-info {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  padding: 12px;
  background: #f8fafc;
  border-radius: 8px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.info-label {
  font-size: 13px;
  color: #64748b;
}

.info-value {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}

.info-hint {
  grid-column: 1 / -1;
  font-size: 12px;
  color: #94a3b8;
  text-align: center;
}

.picker-map {
  flex: 1;
  border-radius: 8px;
  overflow: hidden;
}
</style>

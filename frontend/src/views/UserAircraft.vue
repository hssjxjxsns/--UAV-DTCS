<template>
  <div class="user-aircraft-container">
    <!-- 左侧筛选侧边栏 -->
    <div class="aircraft-sidebar">
      <div class="sidebar-header">
        <h2 class="sidebar-title">机队管理</h2>
        <p class="sidebar-subtitle">Fleet Management</p>
      </div>
      
      <div class="filter-group">
        <div class="filter-label">状态筛选</div>
        <div class="filter-list">
          <div 
            class="filter-item" 
            :class="{ active: currentFilter === 'all' }"
            @click="currentFilter = 'all'; currentTypeFilter = ''"
          >
            <el-icon><Menu /></el-icon>
            <span>全部机型</span>
            <span class="count">{{ summary.total }}</span>
          </div>
          <div 
            class="filter-item" 
            :class="{ active: currentFilter === 'PENDING' }"
            @click="currentFilter = 'PENDING'; currentTypeFilter = ''"
          >
            <el-icon><Promotion /></el-icon>
            <span>审核中</span>
            <span class="count">{{ summary.pending }}</span>
          </div>
          <div 
            class="filter-item" 
            :class="{ active: currentFilter === 'APPROVED' }"
            @click="currentFilter = 'APPROVED'; currentTypeFilter = ''"
          >
            <el-icon><Tools /></el-icon>
            <span>已认证</span>
            <span class="count">{{ summary.approved }}</span>
          </div>
          <div 
            class="filter-item" 
            :class="{ active: currentFilter === 'REJECTED' }"
            @click="currentFilter = 'REJECTED'; currentTypeFilter = ''"
          >
            <el-icon><Tools /></el-icon>
            <span>已驳回</span>
            <span class="count">{{ summary.rejected }}</span>
          </div>
        </div>
      </div>

      <div class="filter-group">
        <div class="filter-label">类型分类</div>
        <div class="filter-list">
          <div
            v-for="type in aircraftTypes"
            :key="type"
            class="filter-item"
            :class="{ active: currentTypeFilter === type }"
            @click="toggleTypeFilter(type)"
          >
            <span class="dot"></span>
            <span>{{ type }}</span>
          </div>
        </div>
      </div>

      <div class="filter-group">
        <el-button type="primary" class="add-btn-block" @click="handleAdd">
          <el-icon><Plus /></el-icon> 注册新飞行器
        </el-button>
      </div>
    </div>

    <!-- 右侧主要内容区 -->
    <div class="aircraft-main">
      <!-- 顶部统计条 -->
      <div class="main-header">
        <div class="header-stats">
          <div class="stat-item">
            <span class="stat-value">{{ totalAircraft }}</span>
            <span class="stat-unit">架</span>
            <span class="stat-desc">飞行器总数</span>
          </div>
        </div>
        <div class="header-actions">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索机型或编号..."
            prefix-icon="Search"
            class="search-input"
            clearable
          />
        </div>
      </div>

      <!-- 飞行器卡片网格 -->
      <div class="content-scroll-area" v-loading="loading">
        <el-empty v-if="!loading && tableData.length === 0" description="没有找到匹配的飞行器" />
        
        <div v-else class="modern-grid">
          <div v-for="item in tableData" :key="item.id" class="modern-card" @click="handleView(item)">
            <div class="card-status-bar" :class="getStatusClass(item.status)"></div>
            
            <div class="card-header">
              <div class="header-top">
                <span class="aircraft-code">{{ item.aircraftNo || '未编号' }}</span>
                <el-tag size="small" :type="getApprovalStatusType(item.approvalStatus || item.approval_status)" effect="dark" round class="approval-status-tag">
                  {{ getApprovalStatusText(item.approvalStatus || item.approval_status) }}
                </el-tag>
              </div>
              <h3 class="aircraft-title">{{ item.aircraftName }}</h3>
              <div class="aircraft-model">{{ item.manufacturer }} · {{ item.aircraftType }}</div>
            </div>

            <div class="card-image-area">
              <el-image 
                :src="item.imageUrl" 
                fit="cover" 
                class="card-img"
                loading="lazy"
              >
                <template #error>
                  <div class="img-placeholder">
                    <el-icon><Picture /></el-icon>
                  </div>
                </template>
              </el-image>
            </div>

            <div class="card-specs">
              <div class="spec-col">
                <span class="label">最大载重</span>
                <span class="val">{{ item.maxLoad }}<small>kg</small></span>
              </div>
              <div class="spec-col">
                <span class="label">最大高度</span>
                <span class="val">{{ item.maxAltitude ?? '-' }}<small>m</small></span>
              </div>
            </div>

            <div class="card-actions" @click.stop>
              <el-button link type="primary" @click="handleEdit(item)">修改</el-button>
              <el-divider direction="vertical" />
              <el-button link type="primary" @click="handleView(item)">详情</el-button>
              <el-divider direction="vertical" />
              <el-popconfirm title="确定解绑？" @confirm="handleDelete(item)">
                <template #reference>
                  <el-button link type="danger">解绑</el-button>
                </template>
              </el-popconfirm>
            </div>
          </div>
        </div>

        <!-- 分页 -->
        <div class="pagination-wrapper" v-if="total > 0">
          <el-pagination
            v-model:current-page="aircraftPage"
            v-model:page-size="aircraftPageSize"
            :page-sizes="aircraftPageSizes"
            layout="total, sizes, prev, pager, next, jumper"
            :total="total"
            background
          />
        </div>
      </div>
    </div>

    <!-- 弹窗部分保持原样结构，仅微调样式类名 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px" class="clean-dialog">
      <!-- 表单内容保持不变，复用原有逻辑 -->
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" class="clean-form">
        <!-- 复用原有表单项... -->
        <el-form-item label="名称" prop="aircraftName">
          <el-input v-model="form.aircraftName" placeholder="飞行器名称" />
        </el-form-item>
        <el-form-item label="图片" prop="image">
          <el-upload
              v-model:file-list="fileList"
              :http-request="customUpload"
              list-type="picture-card"
              :limit="1"
              :on-preview="handlePicturePreview"
              :on-remove="handleRemove"
              :before-upload="beforeUpload"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <el-dialog v-model="previewVisible" title="预览" width="50%" append-to-body>
            <img :src="previewUrl" style="width: 100%" />
          </el-dialog>
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="类型" prop="aircraftType">
              <el-select v-model="form.aircraftType" style="width: 100%">
                <el-option v-for="t in aircraftTypes" :key="t" :label="t" :value="t" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
             <el-form-item label="制造商" prop="manufacturer">
              <el-select v-model="form.manufacturer" style="width: 100%" filterable allow-create>
                <el-option label="大疆创新" value="大疆创新" />
                <el-option label="极飞科技" value="极飞科技" />
                <el-option label="亿航智能" value="亿航智能" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <!-- 更多参数 -->
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="载重(kg)" prop="maxLoad">
              <el-input-number v-model="form.maxLoad" :min="0" style="width: 100%" :controls="false" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="航程(km)" prop="maxRange">
              <el-input-number v-model="form.maxRange" :min="0" style="width: 100%" :controls="false" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="高度(m)" prop="maxAltitude">
              <el-input-number v-model="form.maxAltitude" :min="0" style="width: 100%" :controls="false" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="常驻省份" prop="province">
              <el-select v-model="form.province" placeholder="请选择常驻省份" style="width: 100%" filterable allow-create>
                <el-option v-for="p in provinces" :key="p" :label="p" :value="p" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="速度(km/h)" prop="maxSpeed">
              <el-input-number v-model="form.maxSpeed" :min="0" style="width: 100%" :controls="false" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <!-- 空白占位，保持对称 -->
          </el-col>
        </el-row>

        <el-divider content-position="left">绑定飞手</el-divider>
        <el-form-item label="方式">
          <el-radio-group v-model="pilotSource">
            <el-radio value="identity">选择现有</el-radio>
            <el-radio value="manual">手动输入</el-radio>
          </el-radio-group>
        </el-form-item>
        
        <template v-if="pilotSource === 'identity'">
          <el-form-item label="选择飞手" prop="pilotId">
            <el-select v-model="form.pilotId" style="width: 100%" @change="handleIdentitySelect">
              <el-option v-for="item in identityList" :key="item.id" :label="item.realName" :value="item.id" />
            </el-select>
          </el-form-item>
        </template>
        <template v-else>
          <el-row :gutter="10">
            <el-col :span="8"><el-input v-model="form.pilotName" placeholder="姓名" /></el-col>
            <el-col :span="8"><el-input v-model="form.pilotPhone" placeholder="手机" /></el-col>
            <el-col :span="8"><el-input v-model="form.pilotIdCard" placeholder="身份证" /></el-col>
          </el-row>
        </template>
      </el-form>
      <div v-if="form.id && (form.approvalStatus === 'REJECTED') && form.approveRemark" class="reject-reason dialog-reject">
        <span class="reject-label">驳回原因：</span>
        <span class="reject-text">{{ form.approveRemark }}</span>
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">保存</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="设备详情" width="500px" class="clean-dialog">
      <div v-if="currentAircraft" class="detail-content">
        <div class="detail-header">
          <el-image :src="currentAircraft.imageUrl" fit="cover" class="detail-img">
            <template #error><div class="img-placeholder">无图</div></template>
          </el-image>
          <div class="detail-title-block">
            <h3>{{ currentAircraft.aircraftName }}</h3>
            <p>{{ currentAircraft.manufacturer }} · {{ currentAircraft.aircraftType }}</p>
            <el-tag :type="getStatusType(currentAircraft.status)">{{ getStatusText(currentAircraft.status) }}</el-tag>
          </div>
        </div>
        <div class="detail-grid">
          <div class="d-item">
            <span class="l">审批状态</span>
            <span class="v">
              <el-tag size="small" :type="getApprovalStatusType(currentAircraft.approvalStatus || currentAircraft.approval_status)" effect="dark" class="approval-status-tag">
                {{ getApprovalStatusText(currentAircraft.approvalStatus || currentAircraft.approval_status) }}
              </el-tag>
            </span>
          </div>
          <div class="d-item">
            <span class="l">最大载重</span>
            <span class="v">{{ currentAircraft.maxLoad }} kg</span>
          </div>
          <div class="d-item">
            <span class="l">最大航程</span>
            <span class="v">{{ currentAircraft.maxRange }} km</span>
          </div>
          <div class="d-item">
            <span class="l">省份</span>
            <span class="v">{{ currentAircraft.province || '-' }}</span>
          </div>
          <div class="d-item">
            <span class="l">最大高度</span>
            <span class="v">{{ currentAircraft.maxAltitude }} m</span>
          </div>
          <div class="d-item">
            <span class="l">飞手</span>
            <span class="v">{{ currentAircraft.pilotName || '-' }}</span>
          </div>
          <div class="d-item">
            <span class="l">联系电话</span>
            <span class="v">{{ currentAircraft.pilotPhone || '-' }}</span>
          </div>
        </div>
        <div v-if="(currentAircraft.approvalStatus || currentAircraft.approval_status) === 'REJECTED' && (currentAircraft.approveRemark || currentAircraft.approve_remark)" class="reject-reason">
          <span class="reject-label">驳回原因：</span>
          <span class="reject-text">{{ currentAircraft.approveRemark || currentAircraft.approve_remark }}</span>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch, reactive } from 'vue'
import { aircraftApi, authApi } from '@/api'
import { useUserStore } from '@/stores/auth'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Picture, Promotion, Menu, Tools, Search } from '@element-plus/icons-vue'
import request from '@/utils/request'

const loading = ref(false)
const tableData = ref([])
const searchKeyword = ref('')
const currentFilter = ref('all')
const currentTypeFilter = ref('')
const aircraftTypes = ['多旋翼无人机', '固定翼无人机', '垂直起降固定翼', '载人飞行器', '直升机', '其他']

const aircraftPage = ref(1)
const aircraftPageSize = ref(6)
const aircraftPageSizes = [6, 12, 18, 24, 30]

const dialogVisible = ref(false)
const dialogTitle = ref('新增飞行器')
const submitting = ref(false)
const formRef = ref()
const detailVisible = ref(false)
const currentAircraft = ref(null)

const form = reactive({
  id: null,
  aircraftName: '',
  aircraftType: '',
  manufacturer: '',
  maxLoad: 0,
  maxAltitude: 120,
  maxSpeed: 0,
  maxRange: 0,
  batteryLife: 0,
  imageUrl: '',
  province: '',
  pilotId: null,
  pilotName: '',
  pilotPhone: '',
  pilotIdCard: ''
})

const pilotSource = ref('identity')
const identityList = ref([])

// 省份列表
const provinces = ref([
  '北京市', '天津市', '上海市', '重庆市',
  '河北省', '山西省', '辽宁省', '吉林省', '黑龙江省',
  '江苏省', '浙江省', '安徽省', '福建省', '江西省', '山东省',
  '河南省', '湖北省', '湖南省', '广东省', '广西壮族自治区',
  '海南省', '四川省', '贵州省', '云南省', '西藏自治区',
  '陕西省', '甘肃省', '青海省', '宁夏回族自治区', '新疆维吾尔自治区',
  '台湾省', '香港特别行政区', '澳门特别行政区'
])

const rules = {
  aircraftName: [{ required: true, message: '必填', trigger: 'blur' }],
  aircraftType: [{ required: true, message: '必选', trigger: 'change' }],
  manufacturer: [{ required: true, message: '必选', trigger: 'change' }]
}

const fileList = ref([])
const previewVisible = ref(false)
const previewUrl = ref('')

const userStore = useUserStore()
const userInfo = computed(() => userStore.userInfo)

const summary = reactive({
  total: 0,
  pending: 0,
  rejected: 0,
  approved: 0,
  totalLoad: 0
})

const totalLoad = computed(() => {
  const v = summary.totalLoad
  if (v == null) return '0'
  if (typeof v === 'number') return String(Math.round(v))
  if (typeof v === 'string') return v
  if (typeof v === 'object' && v.toString) return String(v)
  return '0'
})

// 计算属性：飞行器总数
const totalAircraft = computed(() => total.value || 0)

const total = ref(0)

onMounted(() => {
  fetchData()
  fetchIdentityList()
  fetchSummary()
})

const toggleTypeFilter = (type) => {
  if (currentTypeFilter.value === type) {
    currentTypeFilter.value = ''
  } else {
    currentTypeFilter.value = type
    currentFilter.value = 'all'
  }
}

const fetchSummary = async () => {
  try {
    const isAdmin = userInfo.value?.userType == 3
    const res = isAdmin ? await aircraftApi.getListSummary() : await aircraftApi.getMySummary()
    const data = res.data || {}
    summary.total = Number(data.total || 0)
    summary.pending = Number(data.pending || 0)
    summary.rejected = Number(data.rejected || 0)
    summary.approved = Number(data.approved || 0)
    summary.totalLoad = data.totalLoad ?? 0
  } catch {
    summary.total = 0
    summary.pending = 0
    summary.rejected = 0
    summary.approved = 0
    summary.totalLoad = 0
  }
}

const fetchData = async () => {
  loading.value = true
  try {
    const isAdmin = userInfo.value?.userType == 3
    const params = {
      page: aircraftPage.value,
      size: aircraftPageSize.value,
      aircraftType: currentTypeFilter.value || undefined
    }
    if (searchKeyword.value) params.keyword = searchKeyword.value
    if (['PENDING', 'REJECTED', 'APPROVED'].includes(currentFilter.value)) params.approvalStatus = currentFilter.value
    const res = isAdmin
      ? await aircraftApi.listPage(params)
      : await aircraftApi.getMyPage(params)
    const data = res.data || {}
    tableData.value = data.list || []
    total.value = Number(data.total || 0)
  } catch (error) {
    console.error(error)
    tableData.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

watch([currentFilter, currentTypeFilter, searchKeyword], () => {
  aircraftPage.value = 1
  fetchData()
})

watch([aircraftPage, aircraftPageSize], () => {
  fetchData()
})

const fetchIdentityList = async () => {
  try {
    const res = await authApi.getUser()
    if (res.data) {
      // 将当前用户添加到身份列表中
      identityList.value = [{
        id: res.data.id,
        realName: res.data.realName || res.data.username || '当前用户',
        phone: res.data.phone,
        idCard: res.data.idCard
      }]
    }
  } catch (e) {
    console.error('获取身份列表失败:', e)
  }
}

const handleAdd = () => {
  dialogTitle.value = '新增飞行器'
  // 重置 form
  Object.keys(form).forEach(k => form[k] = (k === 'maxLoad' || k === 'maxAltitude' || k === 'maxSpeed' || k === 'maxRange' || k === 'batteryLife') ? 0 : '')
  form.maxAltitude = 120
  form.id = null
  fileList.value = []
  dialogVisible.value = true
}

const handleEdit = (row) => {
  dialogTitle.value = '编辑飞行器'
  Object.assign(form, row)
  fileList.value = row.imageUrl ? [{ name: 'img', url: row.imageUrl }] : []
  pilotSource.value = row.pilotId ? 'identity' : 'manual'
  dialogVisible.value = true
}

const handleView = (row) => {
  currentAircraft.value = row
  detailVisible.value = true
}

const handleDelete = async (row) => {
  try {
    await aircraftApi.delete(row.id)
    ElMessage.success('已删除')
    fetchData()
    fetchSummary()
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        if (form.id) {
          // 修改时设置待审核状态
          await aircraftApi.update(form.id, {
            ...form,
            approvalStatus: 'PENDING'
          })
          ElMessage.success('已提交，等待审核')
        } else {
          // 自动生成编号逻辑略
          if (!form.aircraftNo) form.aircraftNo = `UAV-${Date.now()}`
          await aircraftApi.create({
            ...form,
            approvalStatus: 'PENDING'
          })
          ElMessage.success('已提交，等待审核')
        }
        dialogVisible.value = false
        fetchData()
        fetchSummary()
      } catch (e) {} finally {
        submitting.value = false
      }
    }
  })
}

// 图片上传相关逻辑复用
const customUpload = async (options) => {
  const formData = new FormData()
  formData.append('file', options.file)
  try {
    const res = await request.post('/aircraft/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.code === 200) {
      form.imageUrl = res.data.url
      // 更新文件列表以显示上传成功的图片
      fileList.value = [{
        name: options.file.name,
        url: res.data.url,
        uid: options.file.uid
      }]
      options.onSuccess(res.data)
    } else {
      options.onError(new Error(res.message))
    }
  } catch (error) {
    options.onError(error)
  }
}
const handlePicturePreview = (file) => {
  previewUrl.value = file.url
  previewVisible.value = true
}
const handleRemove = () => {
  form.imageUrl = ''
}
const beforeUpload = (file) => {
  const isImg = file.type === 'image/jpeg' || file.type === 'image/png'
  if (!isImg) ElMessage.error('仅支持 JPG/PNG')
  return isImg
}
const handleIdentitySelect = (val) => {
  const p = identityList.value.find(i => i.id === val)
  if (p) {
    form.pilotName = p.realName
    form.pilotPhone = p.phone
    form.pilotIdCard = p.idCard
  }
}

const getStatusText = (s) => {
  const map = { 0: '故障', 1: '在线', 2: '飞行中', 3: '维护' }
  return map[s] || '离线'
}
const getStatusClass = (s) => {
  const map = { 1: 'status-online', 2: 'status-flying', 3: 'status-maintenance', 0: 'status-error' }
  return map[s] || 'status-offline'
}
const getStatusType = (s) => {
  const map = { 1: 'success', 2: 'primary', 3: 'warning', 0: 'danger' }
  return map[s] || 'info'
}
const getApprovalStatusText = (s) => {
  if (!s) return '未知'
  const map = { PENDING: '审核中', APPROVED: '已认证', REJECTED: '驳回', pending: '审核中', approved: '已认证', rejected: '驳回' }
  return map[s] || '未知'
}
const getApprovalStatusType = (s) => {
  if (!s) return 'info'
  const map = { PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger', pending: 'warning', approved: 'success', rejected: 'danger' }
  return map[s] || 'info'
}
</script>

<style scoped>
.user-aircraft-container {
  display: flex;
  height: 100%;
  min-height: 600px;
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #f0f0f0;
}

/* 侧边栏 */
.aircraft-sidebar {
  width: 260px;
  background: #fcfcfc;
  border-right: 1px solid #f0f0f0;
  padding: 24px;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.sidebar-header {
  margin-bottom: 30px;
}

.sidebar-title {
  font-size: 20px;
  font-weight: 700;
  color: #1a1a1a;
  margin: 0;
  letter-spacing: -0.5px;
}

.sidebar-subtitle {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
  text-transform: uppercase;
}

.filter-group {
  margin-bottom: 30px;
}

.filter-label {
  font-size: 12px;
  font-weight: 600;
  color: #909399;
  margin-bottom: 12px;
  text-transform: uppercase;
}

.filter-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.filter-item {
  display: flex;
  align-items: center;
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  color: #606266;
  font-size: 14px;
}

.filter-item:hover {
  background: #f0f2f5;
  color: #303133;
}

.filter-item.active {
  background: #e6f7ff;
  color: #1890ff;
  font-weight: 500;
}

.filter-item .el-icon {
  margin-right: 10px;
  font-size: 16px;
}

.filter-item .count {
  margin-left: auto;
  font-size: 12px;
  background: #f0f0f0;
  padding: 2px 8px;
  border-radius: 10px;
  color: #909399;
}

.filter-item.active .count {
  background: #bae7ff;
  color: #1890ff;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #d9d9d9;
  margin-right: 12px;
}

.filter-item.active .dot {
  background: #1890ff;
}

.add-btn-block {
  width: 100%;
  height: 40px;
  border-radius: 8px;
  font-weight: 500;
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #f0f0f0;
}

/* 主内容区 */
.aircraft-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
  min-width: 0;
}

.main-header {
  padding: 24px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-stats {
  display: flex;
  align-items: center;
  gap: 24px;
}

.stat-item {
  display: flex;
  align-items: baseline;
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: #1a1a1a;
  font-family: 'DIN Alternate', sans-serif;
}

.stat-unit {
  font-size: 12px;
  color: #909399;
  margin-left: 4px;
  margin-right: 8px;
}

.stat-desc {
  font-size: 12px;
  color: #909399;
}

.stat-divider {
  width: 1px;
  height: 20px;
  background: #f0f0f0;
}

.search-input {
  width: 240px;
}

.content-scroll-area {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
}

/* 现代化网格 */
.modern-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 24px;
}

.modern-card {
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 12px;
  overflow: hidden;
  transition: all 0.3s ease;
  cursor: pointer;
  position: relative;
  display: flex;
  flex-direction: column;
}

.modern-card:hover {
  border-color: #d9d9d9;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.08);
  transform: translateY(-4px);
}

.card-status-bar {
  height: 4px;
  width: 100%;
}

.status-online { background-color: #52c41a; color: #52c41a; }
.status-flying { background-color: #1890ff; color: #1890ff; }
.status-maintenance { background-color: #faad14; color: #faad14; }
.status-error { background-color: #ff4d4f; color: #ff4d4f; }
.status-offline { background-color: #d9d9d9; color: #d9d9d9; }

.card-header {
  padding: 16px;
}

.header-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.aircraft-code {
  font-size: 12px;
  color: #909399;
  font-family: monospace;
}

.aircraft-title {
  font-size: 16px;
  font-weight: 700;
  color: #1a1a1a;
  margin: 0 0 4px 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.aircraft-model {
  font-size: 12px;
  color: #909399;
}

.card-image-area {
  height: 140px;
  background: #f7f8fa;
  position: relative;
  overflow: hidden;
}

.card-img {
  width: 100%;
  height: 100%;
  transition: transform 0.5s ease;
}

.modern-card:hover .card-img {
  transform: scale(1.05);
}

.img-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #d9d9d9;
  font-size: 24px;
}

.card-specs {
  padding: 16px;
  display: flex;
  justify-content: space-between;
  border-bottom: 1px solid #f7f8fa;
}

.spec-col {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.spec-col .label {
  font-size: 11px;
  color: #999;
}

.spec-col .val {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.spec-col small {
  font-size: 10px;
  font-weight: 400;
  margin-left: 1px;
  color: #909399;
}

.status-text {
  font-size: 12px;
}

.card-actions {
  padding: 10px 16px;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #fafafa;
}

/* 详情样式 */
.detail-header {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.detail-img {
  width: 120px;
  height: 90px;
  border-radius: 8px;
  background: #f0f0f0;
}

.detail-title-block h3 {
  margin: 0 0 8px 0;
  font-size: 18px;
}

.detail-title-block p {
  color: #666;
  margin: 0 0 12px 0;
  font-size: 13px;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.d-item {
  display: flex;
  flex-direction: column;
}

.d-item .l {
  font-size: 12px;
  color: #909399;
}

.d-item .v {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
}

.reject-reason {
  margin-top: 12px;
  padding: 10px 12px;
  background: #fff2f0;
  border: 1px solid #ffccc7;
  border-radius: 6px;
  font-size: 13px;
  line-height: 1.5;
}

.reject-reason.dialog-reject {
  margin: 0;
  margin-top: 4px;
  margin-left: 100px;
  margin-right: 20px;
}

.reject-reason .reject-label {
  color: #ff4d4f;
  font-weight: 500;
}

.reject-reason .reject-text {
  color: #606266;
}
</style>

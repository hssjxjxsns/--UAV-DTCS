<template>
  <div class="identity-library">
    <el-card class="library-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">身份库管理</span>
          <span class="card-desc">管理您的常用身份信息，用于快速填写飞行计划申请</span>
        </div>
      </template>

      <div class="identity-grid" v-loading="loading">
        <!-- 添加按钮卡片 -->
        <div class="identity-card add-card" @click="handleAdd">
          <el-icon class="add-icon"><Plus /></el-icon>
          <span class="add-text">添加新身份</span>
        </div>

        <!-- 身份卡片列表 -->
        <div 
          v-for="item in tableData" 
          :key="item.id" 
          class="identity-card"
          :class="{ 'is-default': item.isDefault === 1 }"
        >
          <div class="card-top">
            <div class="user-avatar-placeholder">
              {{ item.realName?.charAt(0) }}
            </div>
            <div class="user-info">
              <div class="name-row">
                <span class="real-name">{{ item.realName }}</span>
                <el-tag v-if="item.isDefault === 1" type="success" size="small" effect="dark">默认</el-tag>
              </div>
              <div class="status-row">
                <el-tag :type="getVerifyStatusType(item.verifyStatus)" size="small" effect="dark">
                  {{ getVerifyStatusText(item.verifyStatus) }}
                </el-tag>
              </div>
            </div>
          </div>
          
          <div class="card-content">
            <div class="info-item">
              <span class="label">身份证号</span>
              <span class="value">{{ maskIdCard(item.idCard) }}</span>
            </div>
            <div class="info-item">
              <span class="label">手机号码</span>
              <span class="value">{{ maskPhone(item.phone) }}</span>
            </div>
          </div>

          <div class="card-actions">
            <el-button link type="primary" size="small" @click="handleEdit(item)">编辑</el-button>
            <el-divider direction="vertical" />
            <el-button
              link
              size="small"
              @click="handleSetDefault(item)"
              :disabled="item.isDefault === 1"
              class="set-default-btn"
            >
              设为默认
            </el-button>
            <el-divider direction="vertical" />
            <el-button link type="danger" size="small" @click="handleDelete(item)">删除</el-button>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 添加/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px" destroy-on-close>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="120px">
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model="form.idCard" placeholder="请输入18位身份证号" maxlength="18" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" maxlength="11" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>


  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const dialogVisible = ref(false)
const dialogTitle = ref('添加身份')
const submitting = ref(false)
const formRef = ref()

const tableData = ref([])

const form = reactive({
  id: null,
  realName: '',
  idCard: '',
  phone: ''
})

const rules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  idCard: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    { pattern: /^[1-9]\d{17}$/, message: '请输入正确的18位身份证号', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ]
}

onMounted(() => {
  fetchData()
})

const fetchData = async () => {
  loading.value = true
  try {
    const token = localStorage.getItem('token')
    const response = await fetch('/api/identity/list', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const data = await response.json()
    console.log('获取身份列表响应:', data)
    if (data.code === 200) {
      tableData.value = data.data || []
      console.log('身份列表数据:', tableData.value)
      // 打印每个身份的详细信息
      tableData.value.forEach((item, index) => {
        console.log(`身份${index + 1}:`, {
          id: item.id,
          realName: item.realName,
          idCardFront: item.idCardFront,
          idCardBack: item.idCardBack
        })
      })
    } else {
      ElMessage.error(data.message || '获取数据失败')
    }
  } catch (error) {
    ElMessage.error('获取数据失败')
  } finally {
    loading.value = false
  }
}

const handleAdd = () => {
  dialogTitle.value = '添加身份'
  Object.assign(form, {
    id: null,
    realName: '',
    idCard: '',
    phone: ''
  })
  dialogVisible.value = true
  setTimeout(() => {
    formRef.value?.clearValidate()
  }, 100)
}

const handleEdit = (row) => {
  dialogTitle.value = '编辑身份'
  Object.assign(form, row)
  dialogVisible.value = true
  setTimeout(() => {
    formRef.value?.clearValidate()
  }, 100)
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要删除该身份吗？`, '提示', { type: 'warning' })
    const token = localStorage.getItem('token')
    const response = await fetch(`/api/identity/${row.id}`, {
      method: 'DELETE',
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const data = await response.json()
    if (data.code === 200) {
      ElMessage.success('删除成功')
      fetchData()
    } else {
      ElMessage.error(data.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handleSetDefault = async (row) => {
  try {
    const token = localStorage.getItem('token')
    const response = await fetch(`/api/identity/${row.id}/default`, {
      method: 'PUT',
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const data = await response.json()
    if (data.code === 200) {
      ElMessage.success('设置成功')
      fetchData()
    } else {
      ElMessage.error(data.message || '设置失败')
    }
  } catch (error) {
    ElMessage.error('设置失败')
  }
}

const handleSubmit = async () => {
  await formRef.value.validate()
  submitting.value = true
  try {
    const token = localStorage.getItem('token')
    let url = '/api/identity'
    let method = 'POST'
    if (form.id) {
      url = `/api/identity/${form.id}`
      method = 'PUT'
    }

    const response = await fetch(url, {
      method,
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify(form)
    })
    const data = await response.json()
    if (data.code === 200) {
      ElMessage.success(form.id ? '修改成功' : '添加成功')
      dialogVisible.value = false
      fetchData()
    } else {
      ElMessage.error(data.message || '操作失败')
    }
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

const getVerifyStatusType = (status) => {
  const map = { PENDING: 'warning', VERIFIED: 'success', REJECTED: 'danger' }
  return map[status] || 'info'
}

const getVerifyStatusText = (status) => {
  const map = { PENDING: '待认证', VERIFIED: '已认证', REJECTED: '已拒绝' }
  return map[status] || '未知'
}

const maskIdCard = (id) => {
  if (!id) return ''
  return id.replace(/^(.{4})(?:\d+)(.{4})$/, '$1**********$2')
}

const maskPhone = (phone) => {
  if (!phone) return ''
  return phone.replace(/^(.{3})(?:\d+)(.{4})$/, '$1****$2')
}
</script>

<style scoped>
.identity-library {
  height: 100%;
}
.card-header {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.card-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}
.card-desc {
  font-size: 13px;
  color: #909399;
}

.identity-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
  padding: 10px 0;
}

.identity-card {
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 20px;
  background: #fff;
  transition: all 0.3s;
  display: flex;
  flex-direction: column;
  gap: 15px;
  position: relative;
  overflow: hidden;
}

.identity-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.identity-card.is-default {
  border-color: #67c23a;
  background: #f0f9eb;
}

.add-card {
  border: 2px dashed #dcdfe6;
  background: #fcfcfc;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  min-height: 200px;
  flex-direction: column;
  gap: 10px;
}

.add-card:hover {
  border-color: #409eff;
  color: #409eff;
}

.add-icon {
  font-size: 32px;
  color: #909399;
}

.add-card:hover .add-icon {
  color: #409eff;
}

.add-text {
  font-size: 14px;
  color: #606266;
}

.card-top {
  display: flex;
  gap: 15px;
  align-items: center;
}

.user-avatar-placeholder {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: #409eff;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: bold;
}

.user-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.name-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.real-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.card-content {
  background: rgba(0, 0, 0, 0.02);
  padding: 12px;
  border-radius: 4px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.info-item {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
}

.label {
  color: #909399;
}

.value {
  color: #606266;
  font-family: monospace;
}

.card-actions {
  display: flex;
  justify-content: center;
  align-items: center;
  padding-top: 5px;
}

.set-default-btn {
  background: transparent !important;
  color: #67c23a !important;
}

.set-default-btn :deep(.el-button__text) {
  color: #67c23a !important;
}

.set-default-btn:hover {
  background: transparent !important;
  color: #85ce61 !important;
}

.set-default-btn:hover :deep(.el-button__text) {
  color: #85ce61 !important;
}

.set-default-btn.is-disabled {
  background: transparent !important;
  color: #c0c4cc !important;
}

.set-default-btn.is-disabled :deep(.el-button__text) {
  color: #c0c4cc !important;
}
</style>

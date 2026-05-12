<template>
  <div class="admin-logs">
    <el-card class="filter-card">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="操作类型">
          <el-select v-model="queryParams.action" placeholder="全部" clearable style="width: 150px">
            <el-option label="创建" value="CREATE" />
            <el-option label="更新" value="UPDATE" />
            <el-option label="删除" value="DELETE" />
            <el-option label="提交" value="SUBMIT" />
            <el-option label="审批" value="APPROVE" />
            <el-option label="拒绝" value="REJECT" />
          </el-select>
        </el-form-item>
        <el-form-item label="模块">
          <el-select v-model="queryParams.module" placeholder="全部" clearable style="width: 150px">
            <el-option label="任务" value="TASK" />
            <el-option label="飞行器" value="AIRCRAFT" />
            <el-option label="空域" value="AIRSPACE" />
            <el-option label="用户" value="USER" />
            <el-option label="系统" value="SYSTEM" />
            <el-option label="新闻" value="NEWS" />
            <el-option label="政策" value="POLICY" />
            <el-option label="通知" value="NOTIFICATION" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input
            v-model="queryParams.keyword"
            placeholder="搜索描述"
            clearable
            style="width: 200px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="table-card">
      <el-table
        :data="logList"
        v-loading="loading"
        border
        stripe
        style="width: 100%"
      >
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="操作人" width="120" />
        <el-table-column prop="action" label="操作类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getActionType(row.action)">
              {{ getActionLabel(row.action) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="module" label="模块" width="100">
          <template #default="{ row }">
            <el-tag type="info">{{ getModuleLabel(row.module) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="操作描述" min-width="300" />
        <el-table-column prop="createTime" label="操作时间" width="180" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSearch"
          @current-change="handleSearch"
        />
      </div>
    </el-card>

    <el-dialog v-model="detailVisible" title="日志详情" width="600px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="日志ID">{{ currentLog?.id }}</el-descriptions-item>
        <el-descriptions-item label="操作人">{{ currentLog?.username }}</el-descriptions-item>
        <el-descriptions-item label="操作类型">
          <el-tag :type="getActionType(currentLog?.action)">
            {{ getActionLabel(currentLog?.action) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="操作模块">
          <el-tag type="info">{{ getModuleLabel(currentLog?.module) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="操作描述">{{ currentLog?.description }}</el-descriptions-item>
        <el-descriptions-item label="目标ID">{{ currentLog?.targetId }}</el-descriptions-item>
        <el-descriptions-item label="目标类型">{{ currentLog?.targetType }}</el-descriptions-item>
        <el-descriptions-item label="操作时间">{{ currentLog?.createTime }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const logList = ref([])
const total = ref(0)
const detailVisible = ref(false)
const currentLog = ref(null)

const queryParams = ref({
  pageNum: 1,
  pageSize: 20,
  action: '',
  module: '',
  keyword: ''
})

const getActionType = (action) => {
  const typeMap = {
    'CREATE': 'success',
    'UPDATE': 'warning',
    'DELETE': 'danger',
    'SUBMIT': 'primary',
    'APPROVE': 'success',
    'REJECT': 'danger'
  }
  return typeMap[action] || 'info'
}

const getActionLabel = (action) => {
  const labelMap = {
    'CREATE': '创建',
    'UPDATE': '更新',
    'DELETE': '删除',
    'SUBMIT': '提交',
    'APPROVE': '审批',
    'REJECT': '拒绝'
  }
  return labelMap[action] || action
}

const getModuleLabel = (module) => {
  const labelMap = {
    'TASK': '任务',
    'AIRCRAFT': '飞行器',
    'AIRSPACE': '空域',
    'USER': '用户',
    'SYSTEM': '系统',
    'NEWS': '新闻',
    'POLICY': '政策',
    'NOTIFICATION': '通知'
  }
  return labelMap[module] || module
}

const handleSearch = async () => {
  loading.value = true
  try {
    const response = await request.get('/admin/operation-logs', {
      params: queryParams.value
    })
    if (response.code === 200) {
      logList.value = response.data.list || []
      total.value = response.data.total || 0
    } else {
      ElMessage.error(response.message || '获取日志失败')
    }
  } catch (error) {
    console.error('获取日志失败:', error)
    ElMessage.error('获取日志失败')
  } finally {
    loading.value = false
  }
}

const handleReset = () => {
  queryParams.value = {
    pageNum: 1,
    pageSize: 20,
    action: '',
    module: '',
    keyword: ''
  }
  handleSearch()
}

const handleDetail = (row) => {
  currentLog.value = row
  detailVisible.value = true
}

onMounted(() => {
  handleSearch()
})
</script>

<style scoped>
.admin-logs {
  padding: 0;
}

.filter-card {
  margin-bottom: 16px;
}

.table-card {
  margin-bottom: 16px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

:deep(.el-card__body) {
  padding: 16px;
}
</style>

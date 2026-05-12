<template>
  <div class="policy-page">
    <div class="page-header">
      <div class="header-content">
        <h1 class="page-title">政策法规</h1>
        <p class="page-subtitle">无人机行业相关政策法规文件</p>
      </div>
    </div>

    <div class="page-content">
      <!-- 筛选区域 -->
      <div class="filter-section">
        <el-form :inline="true" :model="queryParams" @submit.prevent="handleSearch">
          <el-form-item label="级别">
            <el-select v-model="queryParams.policyType" placeholder="全部" clearable style="width: 120px" @change="handleSearch">
              <el-option label="国家级" value="NATIONAL" />
              <el-option label="省级" value="PROVINCIAL" />
              <el-option label="市级" value="CITY" />
              <el-option label="区县级" value="DISTRICT" />
            </el-select>
          </el-form-item>
          <el-form-item label="关键词">
            <el-input
              v-model="queryParams.keyword"
              placeholder="搜索政策标题或内容"
              clearable
              style="width: 250px"
              @clear="handleSearch"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 政策列表 -->
      <div class="policy-list">
        <el-skeleton v-if="loading" :rows="5" animated />
        <el-empty v-else-if="policyList.length === 0" description="暂无政策法规" />

        <div v-else class="policy-items">
          <div v-for="policy in policyList" :key="policy.id" class="policy-item" @click="goToDetail(policy.id)">
            <div class="item-header">
              <el-tag :type="getPolicyTypeColor(policy.policyType)" size="small" class="policy-type-tag">
                {{ getPolicyTypeText(policy.policyType) }}
              </el-tag>
              <span class="policy-number">{{ policy.policyNumber || '无文号' }}</span>
            </div>
            <h3 class="item-title">{{ policy.title }}</h3>
            <div class="item-meta">
              <span class="meta-item">
                <el-icon><OfficeBuilding /></el-icon>
                {{ policy.issuingAuthority }}
              </span>
              <span class="meta-item">
                <el-icon><Calendar /></el-icon>
                发布：{{ formatDate(policy.publishDate) }}
              </span>
              <span class="meta-item">
                <el-icon><View /></el-icon>
                {{ policy.viewCount || 0 }} 次浏览
              </span>
            </div>
            <div class="item-summary">{{ policy.summary || '暂无摘要' }}</div>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <div class="pagination-wrapper" v-if="total > 0">
        <el-pagination
          v-model:current-page="queryParams.page"
          v-model:page-size="queryParams.size"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          background
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, OfficeBuilding, Calendar, View } from '@element-plus/icons-vue'
import { publicApi } from '@/api'
import dayjs from 'dayjs'

const router = useRouter()

const loading = ref(false)
const policyList = ref([])
const total = ref(0)

const queryParams = reactive({
  page: 1,
  size: 10,
  policyType: '',
  keyword: ''
})

onMounted(() => {
  fetchData()
})

const fetchData = async () => {
  loading.value = true
  try {
    const res = await publicApi.getPublishedPolicyPage(queryParams)
    policyList.value = res.data?.list || res.data || []
    total.value = res.data?.total || res.data?.length || 0
  } catch (error) {
    ElMessage.error('获取政策列表失败')
    policyList.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const handleSizeChange = (size) => {
  queryParams.size = size
  queryParams.page = 1
  fetchData()
}

const handleCurrentChange = (page) => {
  queryParams.page = page
  fetchData()
}

const goToDetail = (id) => {
  router.push(`/policy/${id}`)
}

const getPolicyTypeColor = (type) => {
  const colors = {
    NATIONAL: 'danger',
    PROVINCIAL: 'warning',
    CITY: 'primary',
    DISTRICT: 'info'
  }
  return colors[type] || 'info'
}

const getPolicyTypeText = (type) => {
  const texts = {
    NATIONAL: '国家级',
    PROVINCIAL: '省级',
    CITY: '市级',
    DISTRICT: '区县级'
  }
  return texts[type] || type || '其他'
}

const formatDate = (date) => {
  if (!date) return '—'
  return dayjs(date).format('YYYY-MM-DD')
}
</script>

<style scoped>
.policy-page {
  min-height: 100vh;
  background: #f5f7fa;
}

.page-header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 60px 20px;
  color: #fff;
}

.header-content {
  max-width: 1100px;
  margin: 0 auto;
  text-align: center;
}

.page-title {
  font-size: 36px;
  font-weight: 700;
  margin: 0 0 12px 0;
  letter-spacing: 2px;
}

.page-subtitle {
  font-size: 16px;
  opacity: 0.9;
  margin: 0;
}

.page-content {
  max-width: 1100px;
  margin: 0 auto;
  padding: 30px 20px 60px;
}

.filter-section {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.policy-list {
  min-height: 400px;
}

.policy-items {
  display: grid;
  gap: 20px;
}

.policy-item {
  background: #fff;
  border-radius: 12px;
  padding: 24px;
  border: 1px solid #ebeef5;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.policy-item:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  border-color: #409eff;
}

.item-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.policy-type-tag {
  flex-shrink: 0;
}

.policy-number {
  color: #909399;
  font-size: 13px;
  font-weight: 500;
}

.item-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 12px 0;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.item-meta {
  display: flex;
  gap: 20px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  color: #909399;
  font-size: 13px;
}

.item-summary {
  color: #606266;
  font-size: 14px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  padding-top: 8px;
  border-top: 1px dashed #ebeef5;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 40px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}

:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>

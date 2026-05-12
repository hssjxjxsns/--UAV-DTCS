<template>
  <div class="admin-policy-page">
    <div class="page-header">
      <div class="header-content">
        <h2>政策法规管理</h2>
        <span class="subtitle">管理并发布国家、省市各级关于无人机及空域的政策法规</span>
      </div>
      <el-button type="primary" class="publish-btn" @click="handleCreate">
        发布政策
      </el-button>
    </div>

    <div class="main-content">
      <div class="toolbar">
        <div class="tabs">
          <span 
            class="tab-item" 
            :class="{ active: queryParams.policyType === '' }" 
            @click="setType('')">全部</span>
          <span 
            class="tab-item" 
            :class="{ active: queryParams.policyType === 'NATIONAL' }" 
            @click="setType('NATIONAL')">国家级</span>
          <span 
            class="tab-item" 
            :class="{ active: queryParams.policyType === 'PROVINCIAL' }" 
            @click="setType('PROVINCIAL')">省级</span>
          <span 
            class="tab-item" 
            :class="{ active: queryParams.policyType === 'CITY' }" 
            @click="setType('CITY')">市级</span>
          <span 
            class="tab-item" 
            :class="{ active: queryParams.policyType === 'DISTRICT' }" 
            @click="setType('DISTRICT')">区县级</span>
        </div>
        <div class="search">
          <el-input
            v-model="queryParams.keyword"
            placeholder="搜索政策标题或文号..."
            prefix-icon="Search"
            clearable
            @keyup.enter="fetchData"
            @clear="fetchData"
          />
        </div>
      </div>

      <el-table :data="tableData" v-loading="loading" class="custom-table" :header-cell-style="{background:'#f8f9fa', color:'#333', fontWeight: 600}">
        <el-table-column prop="title" label="政策标题" min-width="250" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="title-text">{{ row.title }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="policyType" label="级别" width="100">
          <template #default="{ row }">
            <span class="category-tag" :class="row.policyType?.toLowerCase()">{{ getPolicyTypeText(row.policyType) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="policyNumber" label="文号" width="160" show-overflow-tooltip />
        <el-table-column prop="issuingAuthority" label="发布单位" width="160" show-overflow-tooltip />
        <el-table-column prop="publishDate" label="发布日期" width="120">
          <template #default="{ row }">{{ formatDate(row.publishDate) }}</template>
        </el-table-column>
        <el-table-column prop="effectiveDate" label="生效日期" width="120">
          <template #default="{ row }">{{ formatDate(row.effectiveDate) }}</template>
        </el-table-column>
        
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <div class="action-links">
              <a @click.stop="handleView(row)">查看</a>
              <el-divider direction="vertical" />
              <a @click.stop="handleEdit(row)">编辑</a>
              <el-divider direction="vertical" />
              <a class="danger" @click.stop="handleDelete(row)">删除</a>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container" v-if="total > 0">
        <el-pagination
          v-model:current-page="queryParams.page"
          v-model:page-size="queryParams.size"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>

    <!-- 发布/编辑使用右侧抽屉 -->
    <el-drawer
      v-model="dialogVisible"
      :title="isEdit ? '编辑政策' : '发布政策'"
      size="60%"
      class="custom-drawer"
      destroy-on-close
      @close="handleDialogClose"
    >
      <div class="drawer-content">
        <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
          <el-row :gutter="24">
            <el-col :span="24">
              <el-form-item label="政策标题" prop="title">
                <el-input v-model="form.title" placeholder="输入清晰明确的政策标题" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="政策级别" prop="policyType">
                <el-select v-model="form.policyType" placeholder="选择级别" style="width: 100%">
                  <el-option label="国家级" value="NATIONAL" />
                  <el-option label="省级" value="PROVINCIAL" />
                  <el-option label="市级" value="CITY" />
                  <el-option label="区县级" value="DISTRICT" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="政策文号" prop="policyNumber">
                <el-input v-model="form.policyNumber" placeholder="例如：国发〔2024〕1号" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="发布单位" prop="issuingAuthority">
                <el-input v-model="form.issuingAuthority" placeholder="例如：国务院" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="24">
            <el-col :span="8">
              <el-form-item label="发布日期" prop="publishDate">
                <el-date-picker v-model="form.publishDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="生效日期" prop="effectiveDate">
                <el-date-picker v-model="form.effectiveDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="失效日期" prop="expiryDate">
                <el-date-picker v-model="form.expiryDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="封面图 (选填)" prop="coverImage">
            <div class="cover-uploader">
              <el-upload :before-upload="beforeCoverUploadPolicy" :show-file-list="false" action="" class="upload-area">
                <div v-if="form.coverImage" class="preview-wrap">
                  <img :src="form.coverImage" class="cover-preview" />
                  <div class="upload-mask">更换图片</div>
                </div>
                <div v-else class="upload-placeholder">
                  <el-icon class="upload-icon"><Picture /></el-icon>
                  <div class="upload-text">点击上传封面</div>
                </div>
              </el-upload>
            </div>
          </el-form-item>

          <el-form-item label="政策内容" prop="content">
            <el-input
              v-model="form.content"
              type="textarea"
              :rows="12"
              placeholder="请输入正文内容..."
            />
          </el-form-item>

          <el-row :gutter="24">
            <el-col :span="24">
              <el-form-item label="摘要 (选填)" prop="summary">
                <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="简要概述政策内容" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="关键词 (选填)" prop="keywords">
                <el-input v-model="form.keywords" placeholder="用逗号分隔，如：无人机,监管,安全" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="附件链接 (选填)" prop="attachments">
                <el-input v-model="form.attachments" placeholder="输入相关文件的下载链接" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </div>
      <template #footer>
        <div class="drawer-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">确认发布</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 查看政策抽屉 -->
    <el-drawer v-model="viewVisible" title="预览" size="50%" class="custom-drawer view-drawer">
      <div v-if="currentPolicy" class="article-preview">
        <h1 class="article-title">{{ currentPolicy.title }}</h1>
        <div class="article-meta">
          <span class="meta-tag" :class="currentPolicy.policyType?.toLowerCase()">{{ getPolicyTypeText(currentPolicy.policyType) }}</span>
          <span class="meta-item">{{ currentPolicy.issuingAuthority }}</span>
          <span class="meta-item">发文日期: {{ formatDate(currentPolicy.publishDate) }}</span>
          <span class="meta-item">文号: {{ currentPolicy.policyNumber || '无' }}</span>
        </div>
        <div v-if="currentPolicy.coverImage" class="article-cover">
          <img :src="currentPolicy.coverImage" />
        </div>
        <div class="article-content" v-html="currentPolicy.content"></div>
        <div v-if="getFirstAttachmentUrl(currentPolicy)" class="article-attachment">
          <a :href="getFirstAttachmentUrl(currentPolicy)" target="_blank" class="download-link">
            <el-icon><Download /></el-icon> 获取政策原件
          </a>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Download, Picture, View } from '@element-plus/icons-vue'
import { policyApi } from '@/api'
import dayjs from 'dayjs'

const loading = ref(false)
const dialogVisible = ref(false)
const viewVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref()
const tableData = ref([])
const total = ref(0)
const queryParams = reactive({
  page: 1,
  size: 10,
  policyType: '',
  keyword: ''
})
const currentPolicy = ref(null)

const form = reactive({
  id: null,
  title: '',
  policyType: '',
  policyNumber: '',
  issuingAuthority: '',
  publishDate: '',
  effectiveDate: '',
  expiryDate: '',
  content: '',
  summary: '',
  keywords: '',
  attachments: '',
  coverImage: '',
  isPublished: 1,
  isTop: 0
})

const rules = {
  title: [{ required: true, message: '请输入政策标题', trigger: 'blur' }],
  policyType: [{ required: true, message: '请选择政策级别', trigger: 'change' }],
  issuingAuthority: [{ required: true, message: '请输入发布单位', trigger: 'blur' }],
  content: [{ required: true, message: '请输入政策内容', trigger: 'blur' }]
}

onMounted(() => {
  fetchData()
})

const setType = (type) => {
  queryParams.policyType = type
  queryParams.page = 1
  fetchData()
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await policyApi.list(queryParams)
    tableData.value = res.data?.list || res.data || []
    total.value = res.data?.total || res.data?.length || 0
  } catch (error) {
    ElMessage.error('获取政策列表失败')
  } finally {
    loading.value = false
  }
}

const handleCurrentChange = (page) => {
  queryParams.page = page
  fetchData()
}

const handleCreate = () => {
  isEdit.value = false
  Object.assign(form, {
    id: null,
    title: '',
    policyType: '',
    policyNumber: '',
    issuingAuthority: '',
    publishDate: '',
    effectiveDate: '',
    expiryDate: '',
    content: '',
    summary: '',
    keywords: '',
    attachments: '',
    coverImage: '',
    isPublished: 1,
    isTop: 0
  })
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  Object.assign(form, row)
  dialogVisible.value = true
}

const handleView = (row) => {
  currentPolicy.value = row
  viewVisible.value = true
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该政策吗？', '提示', { type: 'warning' })
    await policyApi.delete(row.id)
    ElMessage.success('删除成功')
    fetchData()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handleSubmit = async () => {
  await formRef.value.validate()
  submitting.value = true
  try {
    if (isEdit.value) {
      await policyApi.update(form.id, form)
      ElMessage.success('更新成功')
    } else {
      await policyApi.create(form)
      ElMessage.success('发布成功')
    }
    dialogVisible.value = false
    fetchData()
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

const beforeCoverUploadPolicy = (file) => {
  const reader = new FileReader()
  reader.onload = (e) => {
    form.coverImage = e.target.result
  }
  reader.readAsDataURL(file)
  return false
}

const handleDialogClose = () => {
  formRef.value?.resetFields()
}

const getFirstAttachmentUrl = (policy) => {
  if (!policy) return ''
  const raw = policy.attachments
  if (!raw) return ''
  if (typeof raw === 'string' && (raw.startsWith('http://') || raw.startsWith('https://'))) return raw
  try {
    const arr = typeof raw === 'string' ? JSON.parse(raw) : raw
    if (Array.isArray(arr) && arr.length > 0) {
      const first = arr[0]
      return first?.url || first?.href || ''
    }
  } catch (e) {}
  return ''
}

const getPolicyTypeText = (type) => {
  const texts = {
    NATIONAL: '国家级',
    PROVINCIAL: '省级',
    CITY: '市级',
    DISTRICT: '区县级'
  }
  return texts[type] || type
}

const formatDate = (date) => {
  return date ? dayjs(date).format('YYYY-MM-DD') : '-'
}
</script>

<style scoped>
.admin-policy-page {
  padding: 24px;
  background: #f8f9fa;
  min-height: 100%;
}
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}
.header-content h2 {
  margin: 0 0 4px 0;
  font-size: 20px;
  font-weight: 600;
  color: #111827;
}
.header-content .subtitle {
  font-size: 13px;
  color: #6b7280;
}
.publish-btn {
  background-color: #111827;
  border-color: #111827;
}
.publish-btn:hover {
  background-color: #374151;
  border-color: #374151;
}

.main-content {
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e5e7eb;
  padding: 20px;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  border-bottom: 1px solid #f3f4f6;
  padding-bottom: 16px;
}
.tabs {
  display: flex;
  gap: 12px;
}
.tab-item {
  font-size: 14px;
  color: #4b5563;
  cursor: pointer;
  position: relative;
  padding: 0 12px 8px;
  white-space: nowrap;
  border-bottom: 2px solid transparent;
}
.tab-item:hover {
  color: #111827;
}
.tab-item.active {
  color: #0ea5e9;
  font-weight: 500;
  border-bottom-color: #0ea5e9;
}
.search {
  width: 260px;
}
.custom-table {
  width: 100%;
}
.custom-table :deep(th.el-table__cell) {
  border-bottom: 1px solid #e5e7eb;
}
.custom-table :deep(td.el-table__cell) {
  border-bottom: 1px solid #f3f4f6;
}
.title-text {
  font-weight: 500;
  color: #1f2937;
}
.category-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}
.category-tag.national { background: #fee2e2; color: #dc2626; }
.category-tag.provincial { background: #fffbeb; color: #d97706; }
.category-tag.city { background: #eff6ff; color: #2563eb; }
.category-tag.district { background: #f3f4f6; color: #4b5563; }

.action-links {
  display: flex;
  align-items: center;
  gap: 8px;
}
.action-links a {
  font-size: 13px;
  color: #0ea5e9;
  cursor: pointer;
}
.action-links a:hover {
  text-decoration: underline;
}
.action-links a.danger {
  color: #ef4444;
}
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
/* Drawer */
.custom-drawer :deep(.el-drawer__header) {
  margin-bottom: 0;
  padding: 20px 24px;
  border-bottom: 1px solid #e5e7eb;
  color: #111827;
  font-weight: 600;
}
.drawer-content {
  padding: 24px;
}
.drawer-footer {
  padding: 16px 24px;
  border-top: 1px solid #e5e7eb;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
.cover-uploader {
  width: 100%;
}
.upload-area {
  border: 1px dashed #d1d5db;
  border-radius: 6px;
  cursor: pointer;
  overflow: hidden;
  position: relative;
  transition: border-color 0.2s;
  background: #f9fafb;
}
.upload-area:hover {
  border-color: #0ea5e9;
}
.upload-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 160px;
  color: #6b7280;
}
.upload-icon {
  font-size: 28px;
  margin-bottom: 8px;
  color: #9ca3af;
}
.preview-wrap {
  position: relative;
  width: 100%;
  height: 200px;
}
.cover-preview {
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: #f3f4f6;
}
.upload-mask {
  position: absolute;
  inset: 0;
  background: rgba(0,0,0,0.5);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.2s;
}
.preview-wrap:hover .upload-mask {
  opacity: 1;
}

/* Article Preview */
.article-preview {
  padding: 24px;
}
.article-title {
  font-size: 24px;
  font-weight: 700;
  color: #111827;
  margin: 0 0 16px 0;
  line-height: 1.4;
}
.article-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
  padding-bottom: 24px;
  border-bottom: 1px solid #e5e7eb;
}
.meta-tag {
  background: #f3f4f6;
  padding: 4px 10px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
  color: #4b5563;
}
.meta-tag.national { background: #fee2e2; color: #dc2626; }
.meta-tag.provincial { background: #fffbeb; color: #d97706; }
.meta-tag.city { background: #eff6ff; color: #2563eb; }

.meta-item {
  font-size: 13px;
  color: #6b7280;
  display: flex;
  align-items: center;
  gap: 4px;
}
.article-cover {
  margin-bottom: 24px;
  border-radius: 8px;
  overflow: hidden;
}
.article-cover img {
  width: 100%;
  height: auto;
  display: block;
}
.article-content {
  font-size: 15px;
  line-height: 1.8;
  color: #374151;
}
.article-attachment {
  margin-top: 40px;
  padding: 20px;
  background: #f8f9fa;
  border-radius: 6px;
}
.download-link {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #0ea5e9;
  text-decoration: none;
  font-weight: 500;
}
.download-link:hover {
  text-decoration: underline;
}
</style>
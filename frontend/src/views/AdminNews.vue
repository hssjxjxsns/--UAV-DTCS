<template>
  <div class="admin-news-page">
    <div class="page-header">
      <div class="header-content">
        <h2>行业新闻管理</h2>
        <span class="subtitle">发布与管理行业动态、技术进展及市场分析</span>
      </div>
      <el-button type="primary" class="publish-btn" @click="handleCreate">
        发布新闻
      </el-button>
    </div>

    <div class="main-content">
      <div class="toolbar">
        <div class="tabs">
          <span 
            class="tab-item" 
            :class="{ active: queryParams.category === '' }" 
            @click="setCategory('')">全部</span>
          <span 
            class="tab-item" 
            :class="{ active: queryParams.category === 'INDUSTRY' }" 
            @click="setCategory('INDUSTRY')">行业动态</span>
          <span 
            class="tab-item" 
            :class="{ active: queryParams.category === 'TECHNOLOGY' }" 
            @click="setCategory('TECHNOLOGY')">技术进展</span>
          <span 
            class="tab-item" 
            :class="{ active: queryParams.category === 'MARKET' }" 
            @click="setCategory('MARKET')">市场分析</span>
          <span 
            class="tab-item" 
            :class="{ active: queryParams.category === 'POLICY' }" 
            @click="setCategory('POLICY')">政策解读</span>
        </div>
        <div class="search">
          <el-input
            v-model="queryParams.keyword"
            placeholder="搜索新闻标题..."
            prefix-icon="Search"
            clearable
            @keyup.enter="fetchData"
            @clear="fetchData"
          />
        </div>
      </div>

      <el-table :data="tableData" v-loading="loading" class="custom-table" :header-cell-style="{background:'#f8f9fa', color:'#333', fontWeight: 600}">
        <el-table-column prop="title" label="标题" min-width="250" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="title-text">{{ row.title }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="category" label="分类" width="120">
          <template #default="{ row }">
            <span class="category-tag" :class="row.category?.toLowerCase()">{{ getCategoryText(row.category) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="author" label="作者" width="120" />
        <el-table-column prop="publishedTime" label="发布时间" width="160">
          <template #default="{ row }">{{ formatDate(row.publishedTime) }}</template>
        </el-table-column>
        <el-table-column prop="viewCount" label="阅读" width="80" align="center" />
        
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

    <!-- 发布/编辑抽屉 -->
    <el-drawer
      v-model="dialogVisible"
      :title="isEdit ? '编辑新闻' : '发布新闻'"
      size="60%"
      class="custom-drawer"
      destroy-on-close
      @close="handleDialogClose"
    >
      <div class="drawer-content">
        <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
          <el-row :gutter="24">
            <el-col :span="16">
              <el-form-item label="新闻标题" prop="title">
                <el-input v-model="form.title" placeholder="输入清晰明确的标题" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="分类" prop="category">
                <el-select v-model="form.category" placeholder="选择分类" style="width: 100%">
                  <el-option label="行业动态" value="INDUSTRY" />
                  <el-option label="技术进展" value="TECHNOLOGY" />
                  <el-option label="市场分析" value="MARKET" />
                  <el-option label="政策解读" value="POLICY" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="封面图" prop="coverImage">
            <div class="cover-uploader">
              <el-upload :before-upload="beforeCoverUpload" :show-file-list="false" action="" class="upload-area">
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

          <el-form-item label="正文内容" prop="content">
            <el-input
              v-model="form.content"
              type="textarea"
              :rows="12"
              placeholder="请输入正文内容..."
            />
          </el-form-item>

          <el-row :gutter="24">
            <el-col :span="24">
              <el-form-item label="内容摘要 (选填)" prop="summary">
                <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="简要概述新闻内容" />
              </el-form-item>
            </el-col>
          </el-row>
          
          <el-form-item label="附件链接 (选填)" prop="attachment">
            <el-input v-model="form.attachment" placeholder="输入相关文件的下载链接" />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <div class="drawer-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">确认发布</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 查看新闻抽屉 -->
    <el-drawer v-model="viewVisible" title="预览" size="50%" class="custom-drawer view-drawer">
      <div v-if="currentNews" class="article-preview">
        <h1 class="article-title">{{ currentNews.title }}</h1>
        <div class="article-meta">
          <span class="meta-tag">{{ getCategoryText(currentNews.category) }}</span>
          <span class="meta-item">{{ currentNews.author }}</span>
          <span class="meta-item">{{ formatDate(currentNews.publishedTime) }}</span>
          <span class="meta-item"><el-icon><View /></el-icon> {{ currentNews.viewCount || 0 }}</span>
        </div>
        <div v-if="currentNews.coverImage" class="article-cover">
          <img :src="currentNews.coverImage" />
        </div>
        <div class="article-content" v-html="currentNews.content"></div>
        <div v-if="getFirstAttachmentUrl(currentNews)" class="article-attachment">
          <a :href="getFirstAttachmentUrl(currentNews)" target="_blank" class="download-link">
            <el-icon><Download /></el-icon> 获取附件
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
import { newsApi } from '@/api'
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
  category: '',
  keyword: ''
})
const currentNews = ref(null)

const form = reactive({
  id: null,
  title: '',
  category: '',
  content: '',
  coverImage: '',
  author: '管理员',
  summary: '',
  attachment: '',
  isPublished: 1,
  isTop: 0
})

const rules = {
  title: [{ required: true, message: '请输入新闻标题', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  content: [{ required: true, message: '请输入新闻内容', trigger: 'blur' }]
}

onMounted(() => {
  fetchData()
})

const setCategory = (cat) => {
  queryParams.category = cat
  queryParams.page = 1
  fetchData()
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await newsApi.list(queryParams)
    tableData.value = res.data?.list || res.data || []
    total.value = res.data?.total || res.data?.length || 0
  } catch (error) {
    ElMessage.error('获取新闻列表失败')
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
    category: '',
    content: '',
    coverImage: '',
    author: '管理员',
    summary: '',
    attachment: '',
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
  currentNews.value = row
  viewVisible.value = true
  if (row.id) {
    increaseViewCount(row.id)
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该新闻吗？', '提示', { type: 'warning' })
    await newsApi.delete(row.id)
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
    const payload = { ...form }
    if (payload.attachment && !payload.attachments) {
      payload.attachments = payload.attachment
    }
    delete payload.attachment
    if (isEdit.value) {
      await newsApi.update(form.id, payload)
      ElMessage.success('更新成功')
    } else {
      await newsApi.create(payload)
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

const beforeCoverUpload = (file) => {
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

const increaseViewCount = async (id) => {
  try {
    await newsApi.increaseViewCount(id)
  } catch (error) {}
}

const getFirstAttachmentUrl = (news) => {
  if (!news) return ''
  const raw = news.attachments || news.attachment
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

const getCategoryText = (category) => {
  const texts = {
    INDUSTRY: '行业动态',
    TECHNOLOGY: '技术进展',
    MARKET: '市场分析',
    POLICY: '政策解读'
  }
  return texts[category] || category
}

const formatDate = (date) => {
  return dayjs(date).format('YYYY-MM-DD HH:mm')
}
</script>

<style scoped>
.admin-news-page {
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
.category-tag.industry { background: #eff6ff; color: #2563eb; }
.category-tag.technology { background: #f0fdf4; color: #16a34a; }
.category-tag.market { background: #fffbeb; color: #d97706; }
.category-tag.policy { background: #f3f4f6; color: #4b5563; }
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

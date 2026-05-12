<template>
  <div class="admin-notifications">
    <div class="page-header">
      <div class="header-content">
        <h2>系统通知管理</h2>
        <span class="subtitle">管理并发布给用户的系统消息、处罚、风险提示</span>
      </div>
      <el-button type="primary" class="publish-btn" @click="handlePublish">
        发布通知
      </el-button>
    </div>

    <div class="main-layout">
      <!-- 侧边导航 -->
      <div class="side-nav">
        <h3 class="nav-title">消息类型</h3>
        <div class="nav-list">
          <div 
            class="nav-item" 
            :class="{ active: queryParams.type === '' }"
            @click="setCategory('')"
          >
            <el-icon><Menu /></el-icon>
            <span>全部类型</span>
          </div>
          <div 
            v-for="item in notificationTypes" 
            :key="item.value"
            class="nav-item"
            :class="{ active: queryParams.type === item.value }"
            @click="setCategory(item.value)"
          >
            <el-icon>
              <component :is="item.icon" />
            </el-icon>
            <span>{{ item.label }}</span>
          </div>
        </div>
      </div>

      <!-- 右侧内容 -->
      <div class="content-box">
        <div class="toolbar">
          <el-input
            v-model="queryParams.keyword"
            placeholder="搜索通知标题..."
            prefix-icon="Search"
            clearable
            class="search-input"
            @keyup.enter="fetchNotifications"
            @clear="fetchNotifications"
          />
        </div>

        <div class="list-container" v-loading="loading">
          <el-empty v-if="!loading && notifications.length === 0" description="没有找到通知记录" />
          
          <div v-for="item in notifications" :key="item.id" class="notification-card" @click="handleView(item)">
            <div class="icon-wrap" :class="getTypeClass(item.type)">
              <el-icon><BellFilled /></el-icon>
            </div>
            <div class="card-content">
              <div class="card-head">
                <h4 class="card-title">{{ item.title }}</h4>
                <span class="priority-badge" :class="`priority-${item.priority}`">{{ getPriorityText(item.priority) }}</span>
              </div>
              <p class="card-desc">{{ item.content }}</p>
              <div class="card-meta">
                <span class="meta-info">{{ formatDate(item.createTime) }}</span>
                <span class="meta-dot">·</span>
                <span class="meta-info">发送对象: {{ getTargetText(item.target, item.targetUserId, item.targetUserName) }}</span>
                <span class="meta-dot">·</span>
                <span class="meta-info">发布人: {{ item.sender || '系统' }}</span>
              </div>
            </div>
            <div class="card-actions">
              <el-button link type="danger" @click.stop="handleDelete(item)">撤回</el-button>
            </div>
          </div>
        </div>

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
    </div>

    <!-- 发布通知抽屉 -->
    <el-drawer
      v-model="publishVisible"
      title="发布通知"
      size="40%"
      class="custom-drawer"
      destroy-on-close
      @close="handleDialogClose"
    >
      <div class="drawer-content">
        <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
          <el-form-item label="通知标题" prop="title">
            <el-input v-model="form.title" placeholder="输入一目了然的通知标题" />
          </el-form-item>

          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="通知类型" prop="type">
                <el-select v-model="form.type" placeholder="选择类型" style="width: 100%">
                  <el-option label="系统通知" value="SYSTEM" />
                  <el-option label="处罚通知" value="PENALTY" />
                  <el-option label="风险通知" value="RISK" />
                  <el-option label="其他通知" value="OTHER" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="优先级" prop="priority">
                <el-select v-model="form.priority" placeholder="选择优先级" style="width: 100%">
                  <el-option label="普通" :value="1" />
                  <el-option label="重要" :value="2" />
                  <el-option label="紧急" :value="3" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="发送对象" prop="target">
            <el-radio-group v-model="form.target" @change="handleTargetChange">
              <el-radio-button label="ALL">全部用户</el-radio-button>
              <el-radio-button label="PERSONAL">个人用户</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item v-if="form.target === 'PERSONAL'" label="选择用户" prop="targetUserId">
            <el-select
              v-model="form.targetUserId"
              placeholder="输入用户名、手机号或飞行器编号搜索"
              filterable
              remote
              :remote-method="searchUsers"
              :loading="personalUsersLoading"
              style="width: 100%"
              clearable
              @focus="onUserSelectFocus"
            >
              <el-option
                v-for="user in personalUsers"
                :key="user.id"
                :label="user.label"
                :value="user.id"
              >
                <div style="display: flex; justify-content: space-between; align-items: center;">
                  <span>{{ user.label }}</span>
                  <span style="color: #9ca3af; font-size: 12px;">{{ user.userType === 1 ? '个人' : '企业' }}</span>
                </div>
              </el-option>
            </el-select>
          </el-form-item>

          <el-form-item label="通知正文" prop="content">
            <el-input v-model="form.content" type="textarea" :rows="8" placeholder="填写详细的通知内容" />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <div class="drawer-footer">
          <el-button @click="publishVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">立即发布</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 查看详情抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="通知详情"
      size="40%"
      class="custom-drawer view-drawer"
    >
      <div v-if="currentNotification" class="notice-detail">
        <div class="nd-header">
          <h2 class="nd-title">{{ currentNotification.title }}</h2>
          <div class="nd-meta">
            <span class="nd-tag" :class="getTypeClass(currentNotification.type)">{{ getTypeText(currentNotification.type) }}</span>
            <span class="nd-time">{{ formatDate(currentNotification.publishTime) }}</span>
          </div>
        </div>
        <div class="nd-body">
          {{ currentNotification.content }}
        </div>
        <div class="nd-footer">
          <p><strong>发布方：</strong> {{ currentNotification.sender || '空管局' }}</p>
          <p><strong>接收方：</strong> {{ getTargetText(currentNotification.target, currentNotification.targetUserId, currentNotification.targetUserName) }}</p>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { systemNotificationApi } from '@/api'
import dayjs from 'dayjs'
import { BellFilled, Document, Warning, WarningFilled, Menu, Search } from '@element-plus/icons-vue'

const formRef = ref()
const loading = ref(false)
const submitting = ref(false)
const drawerVisible = ref(false)
const publishVisible = ref(false)
const currentNotification = ref(null)

const form = reactive({
  title: '',
  type: '',
  target: 'ALL',
  targetUserId: null,
  content: '',
  priority: 1
})

const rules = {
  title: [{ required: true, message: '请输入通知标题', trigger: 'blur' }],
  type: [{ required: true, message: '请选择通知类型', trigger: 'change' }],
  target: [{ required: true, message: '请选择发送对象', trigger: 'change' }],
  targetUserId: [{ required: true, message: '请选择用户', trigger: 'change' }],
  content: [{ required: true, message: '请输入通知内容', trigger: 'blur' }]
}

const notifications = ref([])
const total = ref(0)
const queryParams = reactive({
  page: 1,
  size: 10,
  type: '',
  keyword: ''
})

const notificationTypes = [
  { label: '系统通知', value: 'SYSTEM', icon: 'BellFilled' },
  { label: '处罚通知', value: 'PENALTY', icon: 'WarningFilled' },
  { label: '风险通知', value: 'RISK', icon: 'Warning' },
  { label: '其他通知', value: 'OTHER', icon: 'Document' }
]

const personalUsers = ref([])
const personalUsersLoading = ref(false)
let searchTimer = null

onMounted(() => {
  fetchNotifications()
})

const setCategory = (type) => {
  queryParams.type = type
  queryParams.page = 1
  fetchNotifications()
}

const searchUsers = async (query) => {
  if (searchTimer) clearTimeout(searchTimer)
  if (!query) {
    personalUsers.value = []
    return
  }
  searchTimer = setTimeout(async () => {
    personalUsersLoading.value = true
    try {
      const res = await systemNotificationApi.searchTargets(query)
      personalUsers.value = res.data || []
    } catch (error) {
      personalUsers.value = []
    } finally {
      personalUsersLoading.value = false
    }
  }, 300)
}

const onUserSelectFocus = () => {
  if (!personalUsers.value.length) {
    personalUsersLoading.value = true
    systemNotificationApi.searchTargets('').then(res => {
      personalUsers.value = res.data || []
    }).catch(() => {
      personalUsers.value = []
    }).finally(() => {
      personalUsersLoading.value = false
    })
  }
}

const handleTargetChange = (target) => {
  if (target !== 'PERSONAL') {
    form.targetUserId = null
    formRef.value?.clearValidate(['targetUserId'])
  } else {
    // 切换到个人用户时清空已选和列表
    form.targetUserId = null
    personalUsers.value = []
  }
}

const fetchNotifications = async () => {
  loading.value = true
  try {
    const res = await systemNotificationApi.list({
      page: queryParams.page,
      size: queryParams.size,
      notificationType: queryParams.type,
      keyword: queryParams.keyword
    })
    const data = res.data?.list || res.data || []
    notifications.value = data.map(item => ({
      id: item.id,
      title: item.title,
      type: item.notificationType,
      target: item.targetType,
      targetUserId: item.targetUserId,
      targetUserName: item.targetUserName,
      content: item.content,
      priority: item.priority,
      publishTime: item.publishedTime,
      createTime: item.createdTime || item.publishedTime,
      sender: item.publisher || '空管局'
    }))
    total.value = res.data?.total || res.data?.length || 0
  } catch (error) {
    ElMessage.error('获取通知列表失败')
  } finally {
    loading.value = false
  }
}

const handleCurrentChange = (page) => {
  queryParams.page = page
  fetchNotifications()
}

const handlePublish = () => {
  if (formRef.value) formRef.value.resetFields()
  Object.assign(form, {
    title: '', type: '', target: 'ALL', targetUserId: null, content: '', priority: 1
  })
  publishVisible.value = true
}

const handleSubmit = async () => {
  await formRef.value.validate()
  submitting.value = true
  try {
    await systemNotificationApi.create({
      title: form.title,
      notificationType: form.type,
      content: form.content,
      priority: form.priority,
      targetType: form.target,
      targetUserId: form.target === 'PERSONAL' ? form.targetUserId : null,
      startTime: dayjs().format('YYYY-MM-DD HH:mm:ss'),
      status: 1
    })
    ElMessage.success('通知发布成功')
    publishVisible.value = false
    fetchNotifications()
  } catch (error) {
    ElMessage.error('发布失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('撤回后用户将无法查看此通知，确定撤回吗？', '提示', { type: 'warning' })
    await systemNotificationApi.delete(row.id)
    ElMessage.success('已撤回')
    fetchNotifications()
  } catch (error) {}
}

const handleView = (item) => {
  currentNotification.value = item
  drawerVisible.value = true
}

const handleDialogClose = () => {
  formRef.value?.resetFields()
  form.targetUserId = null
}

const getTypeText = (type) => {
  const texts = {
    SYSTEM: '系统通知',
    PENALTY: '处罚通知',
    RISK: '风险通知',
    OTHER: '其他通知'
  }
  return texts[type] || type
}

const getTargetText = (target, targetUserId, targetUserName) => {
  if (target === 'PERSONAL') {
    return targetUserName ? `个人用户 - ${targetUserName}` : '个人用户'
  }
  const texts = {
    ALL: '全部用户',
    PERSONAL: '个人用户'
  }
  return texts[target] || target
}

const getPriorityText = (priority) => {
  const texts = { 1: '普通', 2: '重要', 3: '紧急' }
  return texts[priority] || '普通'
}

const formatDate = (date) => {
  return dayjs(date).format('YYYY-MM-DD HH:mm')
}

const getTypeClass = (type) => {
  const classMap = {
    'SYSTEM': 'type-system',
    'PENALTY': 'type-penalty',
    'RISK': 'type-risk',
    'OTHER': 'type-other'
  }
  return classMap[type] || 'type-system'
}
</script>

<style scoped>
.admin-notifications {
  padding: 24px;
  background: #f8f9fa;
  min-height: 100%;
  display: flex;
  flex-direction: column;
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

.main-layout {
  display: flex;
  gap: 24px;
  flex: 1;
}

/* 侧边栏 */
.side-nav {
  width: 240px;
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e5e7eb;
  padding: 20px 16px;
  flex-shrink: 0;
}
.nav-title {
  margin: 0 0 16px 8px;
  font-size: 13px;
  text-transform: uppercase;
  color: #9ca3af;
  letter-spacing: 0.5px;
}
.nav-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 6px;
  color: #4b5563;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}
.nav-item:hover {
  background: #f3f4f6;
  color: #111827;
}
.nav-item.active {
  background: #f0f9ff;
  color: #0ea5e9;
  font-weight: 500;
}

/* 主内容 */
.content-box {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e5e7eb;
  padding: 20px;
  display: flex;
  flex-direction: column;
}
.toolbar {
  margin-bottom: 20px;
}
.search-input {
  width: 320px;
}

.list-container {
  display: flex;
  flex-direction: column;
  gap: 16px;
  flex: 1;
}

.notification-card {
  display: flex;
  gap: 16px;
  padding: 20px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s;
}
.notification-card:hover {
  border-color: #cbd5e1;
  box-shadow: 0 4px 6px -1px rgba(0,0,0,0.05);
}

.icon-wrap {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}
.type-system { background: #eff6ff; color: #3b82f6; }
.type-penalty { background: #fef2f2; color: #ef4444; }
.type-risk { background: #fffbeb; color: #f59e0b; }
.type-other { background: #f3f4f6; color: #6b7280; }

.card-content {
  flex: 1;
  min-width: 0;
}
.card-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 6px;
}
.card-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #111827;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.priority-badge {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 12px;
  font-weight: 500;
}
.priority-1 { background: #f3f4f6; color: #4b5563; }
.priority-2 { background: #fffbeb; color: #d97706; }
.priority-3 { background: #fef2f2; color: #dc2626; }

.card-desc {
  margin: 0 0 12px 0;
  font-size: 14px;
  color: #4b5563;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.card-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #9ca3af;
}
.meta-dot {
  color: #d1d5db;
}

.card-actions {
  display: flex;
  align-items: flex-start;
  opacity: 0;
  transition: opacity 0.2s;
}
.notification-card:hover .card-actions {
  opacity: 1;
}

.pagination-container {
  margin-top: 24px;
  display: flex;
  justify-content: flex-end;
}

/* 抽屉公共样式 */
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

/* 详情抽屉 */
.notice-detail {
  padding: 20px;
}
.nd-header {
  margin-bottom: 24px;
  padding-bottom: 24px;
  border-bottom: 1px solid #e5e7eb;
}
.nd-title {
  margin: 0 0 16px 0;
  font-size: 22px;
  color: #111827;
  line-height: 1.4;
}
.nd-meta {
  display: flex;
  align-items: center;
  gap: 12px;
}
.nd-tag {
  padding: 4px 10px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}
.nd-time {
  font-size: 14px;
  color: #6b7280;
}
.nd-body {
  font-size: 15px;
  line-height: 1.8;
  color: #374151;
  white-space: pre-wrap;
  margin-bottom: 40px;
}
.nd-footer {
  background: #f9fafb;
  padding: 16px;
  border-radius: 6px;
  font-size: 14px;
  color: #4b5563;
}
.nd-footer p {
  margin: 0 0 8px 0;
}
.nd-footer p:last-child {
  margin: 0;
}
</style>
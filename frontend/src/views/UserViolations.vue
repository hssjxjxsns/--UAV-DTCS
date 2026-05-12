<template>
  <div class="violations-container">
    <!-- 总禁飞状态卡片 -->
    <div v-if="noFlyStatus" class="no-fly-status-card" :class="{ 'banned': noFlyStatus.isBanned }">
      <div class="status-header">
        <div class="status-icon">
          <el-icon :size="32" :color="noFlyStatus.isBanned ? '#f56c6c' : '#67c23a'">
            <component :is="noFlyStatus.isBanned ? 'WarningFilled' : 'CircleCheckFilled'" />
          </el-icon>
        </div>
        <div class="status-content">
          <div class="status-title">{{ noFlyStatus.isBanned ? '当前处于禁飞状态' : '当前无禁飞限制' }}</div>
          <div class="status-time">{{ noFlyStatus.remainingText }}</div>
        </div>
      </div>
      <div v-if="noFlyStatus.bannedAircrafts && noFlyStatus.bannedAircrafts.length > 0" class="banned-aircrafts-list">
        <div class="banned-subtitle">禁飞飞行器（{{ noFlyStatus.bannedAircraftCount }}架）</div>
        <div v-for="aircraft in noFlyStatus.bannedAircrafts" :key="aircraft.id" class="banned-aircraft-item">
          <span class="aircraft-name">{{ aircraft.aircraftName || aircraft.aircraftNo }}</span>
          <span class="aircraft-time">{{ aircraft.remainingText }}</span>
        </div>
      </div>
    </div>

    <div v-if="!loading && violations.length === 0" class="empty-state">
      <el-icon :size="80" color="#c0c4cc"><Warning /></el-icon>
      <p class="empty-text">暂无违规记录</p>
      <p class="empty-subtext">您的飞行记录良好，请继续保持</p>
    </div>

    <div v-else class="violations-list" v-loading="loading">
        <!-- 违规记录时间轴列表 -->
        <div 
          v-for="(item, index) in violations" 
          :key="item.id" 
          class="violation-item"
          :class="{ 'can-appeal': item.latestPenalty && (item.latestPenalty.penaltyStatus === 'PUBLISHED' || item.latestPenalty.penaltyStatus === 'APPEAL_REJECTED') }"
        >
          <div class="violation-timeline">
            <div class="timeline-dot" :style="{ background: getViolationIconColor(item.violationType) }">
              <el-icon :size="18" color="#fff"><Warning /></el-icon>
            </div>
            <div v-if="index !== violations.length - 1" class="timeline-line"></div>
          </div>

          <div class="violation-content">
            <div class="violation-header">
              <div class="header-left">
                <el-tag :type="getViolationTypeColor(item.violationType)" size="large">
                  {{ getViolationTypeText(item.violationType) }}
                </el-tag>
                <span class="violation-time">{{ formatTime(item.violationTime || item.createTime) }}</span>
              </div>
              <div class="header-right">
                <el-tag 
                  v-if="item.latestPenalty" 
                  :type="getPenaltyStatusTagType(item.latestPenalty.penaltyStatus)" 
                  effect="plain"
                >
                  {{ getPenaltyStatusText(item.latestPenalty.penaltyStatus) }}
                </el-tag>
              </div>
            </div>

            <div class="violation-body">
              <div class="description-text">
                {{ item.description }}
              </div>
              <div class="penalty-info" v-if="item.latestPenalty">
                <span class="penalty-label">处罚：</span>
                <span class="penalty-value">{{ item.latestPenalty.penaltyTypeText }}</span>
                <span class="penalty-divider">|</span>
                <span class="penalty-label">申诉次数：</span>
                <span class="penalty-value">{{ item.latestPenalty.appealCount || 0 }}次</span>
              </div>
            </div>

            <div class="violation-footer">
              <el-button type="primary" size="small" @click="viewDetail(item)">
                <el-icon><View /></el-icon> 查看详情
              </el-button>
              <el-button
                v-if="item.latestPenalty && (item.latestPenalty.penaltyStatus === 'PUBLISHED' || item.latestPenalty.penaltyStatus === 'APPEAL_REJECTED')"
                type="warning"
                size="small"
                @click="openAppealDialog(item)"
              >
                <el-icon><ChatLineSquare /></el-icon> 提交申诉
              </el-button>
            </div>
          </div>
        </div>
      </div>

    <!-- 详情对话框 -->
    <el-dialog v-model="detailDialogVisible" title="违规详情" width="700px" destroy-on-close>
      <div v-if="currentViolation" class="detail-content">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="违规编号">{{ currentViolation.id }}</el-descriptions-item>
          <el-descriptions-item label="违规类型">
            <el-tag :type="getViolationTypeColor(currentViolation.violationType)">
              {{ getViolationTypeText(currentViolation.violationType) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="违规描述" :span="2">{{ currentViolation.description }}</el-descriptions-item>
          <el-descriptions-item label="违规时间">{{ formatTime(currentViolation.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="处理时间">{{ currentViolation.handleTime ? formatTime(currentViolation.handleTime) : '—' }}</el-descriptions-item>
        </el-descriptions>

        <div v-if="currentViolation.latestPenalty" class="penalty-section">
          <h4 class="section-title">处罚信息</h4>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="处罚编号">{{ currentViolation.latestPenalty.id }}</el-descriptions-item>
            <el-descriptions-item label="处罚类型">{{ currentViolation.latestPenalty.penaltyTypeText }}</el-descriptions-item>
            <el-descriptions-item label="处罚状态">
              <el-tag :type="getPenaltyStatusTagType(currentViolation.latestPenalty.penaltyStatus)" size="small">
                {{ getPenaltyStatusText(currentViolation.latestPenalty.penaltyStatus) }}
              </el-tag>
            </el-descriptions-item>
          <el-descriptions-item label="持续时长">
            {{ currentViolation.latestPenalty.durationHours ? currentViolation.latestPenalty.durationHours + '小时' : '—' }}
          </el-descriptions-item>
          <el-descriptions-item label="禁飞结束时间">
            {{ formatRemainingTime(currentViolation.latestPenalty) }}
          </el-descriptions-item>
            <el-descriptions-item label="处罚标题" :span="2">{{ currentViolation.latestPenalty.penaltyTitle }}</el-descriptions-item>
            <el-descriptions-item label="处罚内容" :span="2">{{ currentViolation.latestPenalty.penaltyContent }}</el-descriptions-item>
            <el-descriptions-item label="发布时间">{{ formatTime(currentViolation.latestPenalty.publishTime) }}</el-descriptions-item>
            <el-descriptions-item label="申诉次数">{{ currentViolation.latestPenalty.appealCount || 0 }}</el-descriptions-item>
            <el-descriptions-item v-if="currentViolation.latestPenalty.appealReason" label="申诉理由" :span="2">
              {{ currentViolation.latestPenalty.appealReason }}
            </el-descriptions-item>
            <el-descriptions-item v-if="currentViolation.latestPenalty.appealTime" label="申诉时间" :span="2">
              {{ formatTime(currentViolation.latestPenalty.appealTime) }}
            </el-descriptions-item>
          </el-descriptions>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
        <el-button
          v-if="currentViolation?.latestPenalty && (currentViolation.latestPenalty.penaltyStatus === 'PUBLISHED' || currentViolation.latestPenalty.penaltyStatus === 'APPEAL_REJECTED')"
          type="warning"
          @click="openAppealDialog(currentViolation); detailDialogVisible = false"
        >
          提交申诉
        </el-button>
      </template>
    </el-dialog>

    <!-- 申诉对话框 -->
    <el-dialog v-model="appealDialogVisible" title="提交申诉" width="500px" :close-on-click-modal="false" destroy-on-close>
      <el-form :model="appealForm" label-width="80px">
        <el-form-item label="申诉理由">
          <el-input
            v-model="appealForm.reason"
            type="textarea"
            :rows="5"
            placeholder="请详细说明申诉理由..."
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appealDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAppeal" :loading="appealSubmitting">提交申诉</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Warning, Refresh, View, ChatLineSquare, WarningFilled, CircleCheckFilled } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
const loading = ref(false)
const violations = ref([])
const detailDialogVisible = ref(false)
const appealDialogVisible = ref(false)
const appealSubmitting = ref(false)
const currentViolation = ref(null)
const noFlyStatus = ref(null)

const appealForm = ref({
  reason: ''
})

const getViolationTypeText = (type) => {
  const map = {
    'UNREGISTERED': '未注册飞行器',
    'BLACK_FLY': '黑飞',
    'INFO_INCOMPLETE': '定位信息不全',
    'UNAUTHORIZED_TAKEOFF': '非法起飞',
    'ROUTE_DEVIATION': '航线偏离',
    'ALTITUDE_EXCEED': '高度超限',
    'AIRSPACE_INTRUSION': '空域入侵',
    'NO_APPROVAL': '未审批飞行',
    'NO_FLY_ZONE_VIOLATION': '闯入禁飞区',
    'HIGH_SPEED_VIOLATION': '超速飞行',
    'ALTITUDE_VIOLATION': '高度违规',
    'GEOFENCE_BREACH': '地理围栏偏航',
    'OTHER': '其他'
  }
  return map[type] || type
}

const getViolationTypeColor = (type) => {
  const map = {
    'UNREGISTERED': 'danger',
    'BLACK_FLY': 'danger',
    'INFO_INCOMPLETE': 'warning',
    'UNAUTHORIZED_TAKEOFF': 'danger',
    'ROUTE_DEVIATION': 'warning',
    'ALTITUDE_EXCEED': 'warning',
    'AIRSPACE_INTRUSION': 'danger',
    'NO_APPROVAL': 'danger',
    'NO_FLY_ZONE_VIOLATION': 'danger',
    'HIGH_SPEED_VIOLATION': 'warning',
    'ALTITUDE_VIOLATION': 'warning',
    'GEOFENCE_BREACH': 'warning',
    'OTHER': 'info'
  }
  return map[type] || 'info'
}

const getViolationIconColor = (type) => {
  const map = {
    'UNREGISTERED': '#f56c6c',
    'BLACK_FLY': '#f56c6c',
    'INFO_INCOMPLETE': '#e6a23c',
    'UNAUTHORIZED_TAKEOFF': '#f56c6c',
    'ROUTE_DEVIATION': '#e6a23c',
    'ALTITUDE_EXCEED': '#e6a23c',
    'AIRSPACE_INTRUSION': '#f56c6c',
    'NO_APPROVAL': '#f56c6c',
    'NO_FLY_ZONE_VIOLATION': '#f56c6c',
    'HIGH_SPEED_VIOLATION': '#e6a23c',
    'ALTITUDE_VIOLATION': '#e6a23c',
    'GEOFENCE_BREACH': '#e6a23c',
    'OTHER': '#909399'
  }
  return map[type] || '#909399'
}

const getPenaltyStatusText = (status) => {
  const map = {
    'PUBLISHED': '已生效',
    'REVOKED': '已撤销',
    'APPEALING': '申诉中',
    'APPEAL_APPROVED': '申诉通过',
    'APPEAL_REJECTED': '申诉驳回'
  }
  return map[status] || status || '未知'
}

const getPenaltyStatusTagType = (status) => {
  const map = {
    'PUBLISHED': 'danger',
    'REVOKED': 'info',
    'APPEALING': 'warning',
    'APPEAL_APPROVED': 'success',
    'APPEAL_REJECTED': 'danger'
  }
  return map[status] || 'info'
}

const formatTime = (time) => {
  if (!time) return '—'
  const d = new Date(time)
  if (isNaN(d.getTime())) return time
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

const formatRemainingTime = (penalty) => {
  if (!penalty || !penalty.publishTime || !penalty.durationHours) {
    return '—'
  }

  // 计算禁飞结束时间
  const publishTime = new Date(penalty.publishTime)
  const endTime = new Date(publishTime.getTime() + penalty.durationHours * 60 * 60 * 1000)
  const now = new Date()

  // 如果禁飞已结束
  if (endTime <= now) {
    return '✅ 已解除'
  }

  // 计算剩余时间
  const diffMs = endTime.getTime() - now.getTime()
  const diffHours = Math.floor(diffMs / (1000 * 60 * 60))
  const diffMinutes = Math.floor((diffMs % (1000 * 60 * 60)) / (1000 * 60))

  let remainingText = ''
  if (diffHours > 24) {
    const days = Math.floor(diffHours / 24)
    const hours = diffHours % 24
    remainingText = `📢 还需禁飞 ${days} 天 ${hours} 小时`
  } else if (diffHours > 0) {
    remainingText = `📢 还需禁飞 ${diffHours} 小时 ${diffMinutes} 分钟`
  } else {
    remainingText = `📢 还需禁飞 ${diffMinutes} 分钟`
  }

  return `${remainingText} (${formatTime(endTime)} 结束)`
}

const fetchData = async () => {
  loading.value = true
  try {
    // 并行获取违规记录和禁飞状态
    const [violationsRes, noFlyRes] = await Promise.all([
      request.get('/aircraft/violations/my'),
      request.get('/aircraft/violations/my/no-fly-status')
    ])

    if (violationsRes.code === 200) {
      violations.value = violationsRes.data || []
    } else {
      ElMessage.error(violationsRes.message || '获取违规记录失败')
    }

    if (noFlyRes.code === 200) {
      noFlyStatus.value = noFlyRes.data
    }
  } catch (error) {
    console.error('获取违规记录失败:', error)
    ElMessage.error('获取违规记录失败')
  } finally {
    loading.value = false
  }
}

const refreshData = () => {
  fetchData()
}

const viewDetail = (row) => {
  currentViolation.value = row
  detailDialogVisible.value = true
}

const openAppealDialog = (row) => {
  currentViolation.value = row
  appealForm.value.reason = ''
  appealDialogVisible.value = true
}

const submitAppeal = async () => {
  if (!appealForm.value.reason?.trim()) {
    ElMessage.warning('请输入申诉理由')
    return
  }

  try {
    await ElMessageBox.confirm('确定提交申诉？提交后管理员将进行审核。', '确认申诉', { type: 'warning' })
  } catch {
    return
  }

  appealSubmitting.value = true
  try {
    const penaltyId = currentViolation.value?.latestPenalty?.id
    if (!penaltyId) {
      ElMessage.error('处罚记录不存在')
      return
    }

    const res = await request.put(`/aircraft/penalty/${penaltyId}/appeal`, {
      action: 'SUBMIT',
      reason: appealForm.value.reason
    })

    if (res.code === 200) {
      ElMessage.success('申诉已提交，等待管理员审核')
      appealDialogVisible.value = false
      fetchData()
    } else {
      ElMessage.error(res.message || '提交申诉失败')
    }
  } catch (error) {
    console.error('提交申诉失败:', error)
    ElMessage.error('提交申诉失败')
  } finally {
    appealSubmitting.value = false
  }
}

onMounted(() => {
  fetchData()
})

// 暴露方法给父组件
defineExpose({
  fetchData
})
</script>

<style scoped>
.violations-container {
  height: 100%;
  padding: 20px;
  background: #fafafa;
}

/* 总禁飞状态卡片 */
.no-fly-status-card {
  background: linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%);
  border-left: 4px solid #67c23a;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.no-fly-status-card.banned {
  background: linear-gradient(135deg, #fef2f2 0%, #fee2e2 100%);
  border-left-color: #f56c6c;
}

.status-header {
  display: flex;
  align-items: center;
  gap: 15px;
}

.status-icon {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.8);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.status-content {
  flex: 1;
}

.status-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 6px;
}

.status-time {
  font-size: 15px;
  font-weight: 500;
  color: #606266;
}

.banned-aircrafts-list {
  margin-top: 15px;
  padding-top: 15px;
  border-top: 1px dashed rgba(0, 0, 0, 0.1);
}

.banned-subtitle {
  font-size: 13px;
  font-weight: 500;
  color: #909399;
  margin-bottom: 10px;
}

.banned-aircraft-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.6);
  border-radius: 6px;
  margin-bottom: 8px;
  font-size: 13px;
}

.banned-aircraft-item:last-child {
  margin-bottom: 0;
}

.aircraft-name {
  color: #303133;
  font-weight: 500;
}

.aircraft-time {
  color: #f56c6c;
  font-weight: 500;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 400px;
  gap: 15px;
}

.empty-text {
  font-size: 16px;
  color: #606266;
  margin: 0;
}

.empty-subtext {
  font-size: 13px;
  color: #909399;
  margin: 0;
}

.violations-list {
  display: flex;
  flex-direction: column;
  gap: 0;
  padding: 10px 0;
}

.violation-item {
  display: flex;
  gap: 20px;
  padding: 20px;
  background: #fff;
  margin-bottom: 16px;
  border-radius: 12px;
  transition: all 0.3s;
  position: relative;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  border-left: 4px solid #f56c6c;
}

.violation-item:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.violation-item.can-appeal {
  border-left-color: #e6a23c;
  background: linear-gradient(135deg, #fffbf0 0%, #ffffff 100%);
}

.violation-timeline {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding-top: 5px;
}

.timeline-dot {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  z-index: 1;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.timeline-line {
  width: 2px;
  flex: 1;
  margin-top: 8px;
  background: linear-gradient(to bottom, #e5e7eb 0%, transparent 100%);
  min-height: 40px;
}

.violation-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 15px;
  min-width: 0;
}

.violation-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 12px;
  border-bottom: 1px solid #f5f7fa;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.violation-time {
  font-size: 13px;
  color: #909399;
}

.header-right {
  display: flex;
  align-items: center;
}

.violation-body {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.description-text {
  font-size: 14px;
  color: #606266;
  line-height: 1.6;
}

.penalty-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  background: #f5f7fa;
  padding: 8px 12px;
  border-radius: 6px;
}

.penalty-label {
  color: #909399;
  font-weight: 500;
}

.penalty-value {
  color: #303133;
  font-weight: 500;
}

.penalty-divider {
  color: #dcdfe6;
}

.violation-footer {
  display: flex;
  gap: 10px;
  padding-top: 5px;
}

.detail-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.penalty-section {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #e5e7eb;
}

.section-title {
  margin: 0 0 16px 0;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
</style>

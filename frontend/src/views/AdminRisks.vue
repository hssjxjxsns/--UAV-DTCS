<template>
  <div class="admin-risks">
    <!-- 顶部统计 -->
    <div class="stat-row">
      <!-- 风险预警统计 -->
      <template v-if="mainTab === 'warnings'">
        <div class="stat-card" :class="{ active: queryParams.view === 'pending' }" @click="switchView('pending')">
          <div class="stat-icon pending"><el-icon><Warning /></el-icon></div>
          <div class="stat-body">
            <div class="stat-value">{{ pendingCount }}</div>
            <div class="stat-label">待处理</div>
          </div>
        </div>
        <div class="stat-card" :class="{ active: queryParams.view === 'unhandled' }" @click="switchView('unhandled')">
          <div class="stat-icon unhandled"><el-icon><WarningFilled /></el-icon></div>
          <div class="stat-body">
            <div class="stat-value">{{ unhandledCount }}</div>
            <div class="stat-label">未处理</div>
          </div>
        </div>
        <div class="stat-card" :class="{ active: queryParams.view === 'all' }" @click="switchView('all')">
          <div class="stat-icon total"><el-icon><DataLine /></el-icon></div>
          <div class="stat-body">
            <div class="stat-value">{{ totalCount }}</div>
            <div class="stat-label">全部预警</div>
          </div>
        </div>
      </template>

      <!-- 处罚管理统计 -->
      <template v-else>
        <div class="stat-card" :class="{ active: penaltyFilter.status === 'PUBLISHED' }" @click="penaltyFilter.status = 'PUBLISHED'; fetchPenalties()">
          <div class="stat-icon published"><el-icon><Document /></el-icon></div>
          <div class="stat-body">
            <div class="stat-value">{{ publishedCount }}</div>
            <div class="stat-label">已生效</div>
          </div>
        </div>
        <div class="stat-card" :class="{ active: penaltyFilter.status === 'APPEALING' }" @click="penaltyFilter.status = 'APPEALING'; fetchPenalties()">
          <div class="stat-icon appealing"><el-icon><Warning /></el-icon></div>
          <div class="stat-body">
            <div class="stat-value">{{ appealingCount }}</div>
            <div class="stat-label">申诉处理</div>
          </div>
        </div>
        <div class="stat-card" :class="{ active: penaltyFilter.status === '' }" @click="penaltyFilter.status = ''; fetchPenalties()">
          <div class="stat-icon total"><el-icon><DataLine /></el-icon></div>
          <div class="stat-body">
            <div class="stat-value">{{ penaltyTotalCount }}</div>
            <div class="stat-label">全部处罚</div>
          </div>
        </div>
      </template>
    </div>

    <!-- 主区域：风险预警 / 处罚管理 -->
    <div class="main-tabs-bar">
      <div class="tab-item" :class="{ active: mainTab === 'warnings' }" @click="mainTab = 'warnings'">
        <el-icon><Warning /></el-icon> 风险预警
      </div>
      <div class="tab-item" :class="{ active: mainTab === 'penalties' }" @click="mainTab = 'penalties'">
        <el-icon><Document /></el-icon> 处罚管理
      </div>
    </div>

    <!-- ========== 风险预警面板 ========== -->
    <div v-if="mainTab === 'warnings'" class="panel">
      <!-- 快速筛选 -->
      <div class="quick-filter-bar">
        <div class="quick-filter-tabs">
          <span class="quick-tab" :class="{ active: queryParams.status === '' }" @click="quickFilter('')">全部</span>
          <span class="quick-tab" :class="{ active: queryParams.status === 'ACTIVE' }" @click="quickFilter('ACTIVE')">未处理</span>
          <span class="quick-tab" :class="{ active: queryParams.status === 'RESOLVED' }" @click="quickFilter('RESOLVED')">已处理</span>
        </div>
      </div>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <div class="filter-group">
          <el-select v-model="queryParams.warningType" placeholder="风险类型" clearable class="filter-select" @change="fetchData">
            <el-option label="禁飞区预警" value="NO_FLY_ZONE" />
            <el-option label="禁飞区违规" value="NO_FLY_ZONE_VIOLATION" />
            <el-option label="未知飞行器" value="UNREGISTERED" />
            <el-option label="违法起飞" value="UNAUTHORIZED" />
            <el-option label="天气预警" value="WEATHER" />
            <el-option label="拥堵预警" value="TRAFFIC_DENSITY" />
            <el-option label="距离过近" value="PROXIMITY" />
            <el-option label="高速违规" value="HIGH_SPEED" />
            <el-option label="高度异常" value="ALTITUDE_ABNORMAL" />
            <el-option label="高度违规" value="ALTITUDE_VIOLATION" />
            <el-option label="地理围栏偏航" value="GEOFENCE_BREACH" />
          </el-select>
          <el-select v-model="queryParams.warningLevel" placeholder="风险等级" clearable class="filter-select" @change="fetchData">
            <el-option label="低风险" value="LOW" />
            <el-option label="中风险" value="MEDIUM" />
            <el-option label="高风险" value="HIGH" />
            <el-option label="紧急" value="CRITICAL" />
          </el-select>
          <el-input
            v-model="queryParams.keyword"
            placeholder="搜索标题/内容/飞行器编号..."
            prefix-icon="Search"
            clearable
            class="filter-input"
            @keyup.enter="fetchData"
            @clear="fetchData"
          />
        </div>
      </div>

      <!-- 预警卡片列表 -->
      <div class="risk-list" v-loading="loading">
        <el-empty v-if="!loading && risks.length === 0" description="暂无风险预警数据" />

        <div
          v-for="item in risks"
          :key="item.id"
          class="risk-card"
          @click="handleView(item)"
        >
          <div class="risk-left">
            <div class="level-indicator" :class="getLevelClass(item.warningLevel)">
              {{ getWarningLevelText(item.warningLevel) }}
            </div>
          </div>
          <div class="risk-body">
            <div class="risk-head">
              <span class="risk-type-tag" :class="getTypeClass(item.warningType)">
                {{ getWarningTypeText(item.warningType) }}
              </span>
              <h4 class="risk-title">{{ item.warningTitle || '—' }}</h4>
              <el-tag v-if="queryParams.view === 'all' && item.status === 'RESOLVED'" type="success" size="small" class="status-tag">已处理</el-tag>
              <el-tag v-if="item.isBlackFly === 1" type="danger" size="small" class="status-tag">黑飞</el-tag>
            </div>
            <p class="risk-desc">{{ item.warningContent || '—' }}</p>
            <div class="risk-meta">
              <span v-if="item.aircraftNo"><el-icon><Box /></el-icon> {{ item.aircraftNo }}</span>
              <span><el-icon><Clock /></el-icon> {{ formatTime(item.createTime) }}</span>
            </div>
          </div>
          <div class="risk-actions" @click.stop>
            <el-button type="primary" size="small" link @click.stop="handleView(item)">详情</el-button>
            <el-button type="warning" size="small" link @click.stop="openProcessDialog(item, 'resolve')" :disabled="item.status === 'RESOLVED'">处理</el-button>
            <el-button type="danger" size="small" link @click.stop="openPenaltyDialog(item)" :disabled="!item.aircraftId || item.aircraftNo?.startsWith('UNKNOWN-')">处罚</el-button>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <div class="pagination-wrapper" v-if="total > 0">
        <el-pagination
          v-model:current-page="queryParams.page"
          v-model:page-size="queryParams.size"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          :total="total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          background
        />
      </div>
    </div>

    <!-- ========== 处罚管理面板 ========== -->
    <div v-if="mainTab === 'penalties'" class="panel">
      <!-- 快速筛选 -->
      <div class="quick-filter-bar">
        <div class="quick-filter-tabs">
          <span class="quick-tab" :class="{ active: penaltyFilter.status === '' }" @click="penaltyQuickFilter('')">全部</span>
          <span class="quick-tab" :class="{ active: penaltyFilter.status === 'PUBLISHED' }" @click="penaltyQuickFilter('PUBLISHED')">已生效</span>
          <span class="quick-tab" :class="{ active: penaltyFilter.status === 'APPEALING' }" @click="penaltyQuickFilter('APPEALING')">申诉处理</span>
          <span class="quick-tab" :class="{ active: penaltyFilter.status === 'REVOKED' }" @click="penaltyQuickFilter('REVOKED')">已撤销</span>
        </div>
      </div>

      <div class="filter-bar">
        <div class="filter-group">
          <el-select v-model="penaltyFilter.types" multiple collapse-tags placeholder="处罚类型" class="filter-select" @change="fetchPenalties">
            <el-option v-for="t in penaltyTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
          <el-date-picker
            v-model="penaltyFilter.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 260px"
            @change="fetchPenalties"
          />
          <el-input
            v-model="penaltyFilter.keyword"
            placeholder="搜索处罚标题/飞行器编号"
            prefix-icon="Search"
            clearable
            class="filter-input"
            @keyup.enter="fetchPenalties"
            @clear="fetchPenalties"
          />
        </div>
        <el-button type="primary" @click="openPenaltyExportDialog" :disabled="filteredPenalties.length === 0">
          <el-icon><Download /></el-icon> 导出
        </el-button>
      </div>

      <el-table :data="filteredPenalties" v-loading="penaltyLoading" stripe @selection-change="handlePenaltySelectionChange">
        <el-table-column type="selection" width="55" />
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="aircraftNo" label="飞行器编号" width="180" />
        <el-table-column prop="penaltyTypeText" label="处罚类型" width="120" />
        <el-table-column prop="penaltyTitle" label="处罚标题" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="penaltyStatusTagType(row.penaltyStatus)" size="small">{{ penaltyStatusText(row.penaltyStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="publishTime" label="发布时间" width="160">
          <template #default="{ row }">{{ formatTime(row.publishTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" link @click="viewPenaltyDetail(row)">详情</el-button>
            <el-button
              type="danger" size="small" link
              :disabled="row.penaltyStatus !== 'PUBLISHED'"
              @click="handleRevokePenalty(row)"
            >撤销</el-button>
            <el-button
              type="warning" size="small" link
              :disabled="row.penaltyStatus !== 'APPEALING'"
              @click="handlePenaltyAppeal(row, 'APPROVE')"
            >通过申诉</el-button>
            <el-button
              type="danger" size="small" link
              :disabled="row.penaltyStatus !== 'APPEALING'"
              @click="handlePenaltyAppeal(row, 'REJECT')"
            >驳回申诉</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 处罚详情对话框 -->
      <el-dialog v-model="penaltyDetailVisible" title="处罚详情" width="560px" destroy-on-close>
        <div v-if="currentPenalty" class="penalty-detail">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="处罚ID">{{ currentPenalty.id }}</el-descriptions-item>
            <el-descriptions-item label="违规记录ID">{{ currentPenalty.violationRecordId }}</el-descriptions-item>
            <el-descriptions-item label="飞行器编号">{{ currentPenalty.aircraftNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="处罚类型">{{ currentPenalty.penaltyTypeText || '—' }}</el-descriptions-item>
            <el-descriptions-item label="处罚状态">
              <el-tag :type="penaltyStatusTagType(currentPenalty.penaltyStatus)" size="small">{{ penaltyStatusText(currentPenalty.penaltyStatus) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="持续时长">{{ currentPenalty.durationHours ? currentPenalty.durationHours + '小时' : '—' }}</el-descriptions-item>
            <el-descriptions-item label="处罚标题" :span="2">{{ currentPenalty.penaltyTitle || '—' }}</el-descriptions-item>
            <el-descriptions-item label="处罚内容" :span="2">{{ currentPenalty.penaltyContent || '—' }}</el-descriptions-item>
            <el-descriptions-item label="发布时间">{{ formatTime(currentPenalty.publishTime) }}</el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ formatTime(currentPenalty.createTime) }}</el-descriptions-item>
          </el-descriptions>
        </div>
        <template #footer>
          <el-button @click="penaltyDetailVisible = false">关闭</el-button>
          <el-button :disabled="currentPenalty?.penaltyStatus !== 'PUBLISHED'" type="danger" @click="handleRevokePenalty(currentPenalty); penaltyDetailVisible = false">撤销处罚</el-button>
          <el-button :disabled="currentPenalty?.penaltyStatus !== 'APPEALING'" type="warning" @click="handlePenaltyAppeal(currentPenalty, 'APPROVE'); penaltyDetailVisible = false">通过申诉</el-button>
          <el-button :disabled="currentPenalty?.penaltyStatus !== 'APPEALING'" type="danger" @click="handlePenaltyAppeal(currentPenalty, 'REJECT'); penaltyDetailVisible = false">驳回申诉</el-button>
        </template>
      </el-dialog>
    </div>

    <!-- ========== 详情对话框 ========== -->
    <el-dialog
      v-model="detailDialogVisible"
      title="预警详情"
      width="70%"
      class="custom-dialog"
      destroy-on-close
      @opened="onDialogOpened"
      @closed="handleDialogClosed"
    >
      <div v-if="currentRisk" class="dialog-body">
        <div class="detail-layout">
          <!-- 左侧：预警信息 -->
          <div class="detail-left">
            <div class="detail-header">
              <span class="level-badge" :class="getLevelClass(currentRisk.warningLevel)">
                {{ getWarningLevelText(currentRisk.warningLevel) }}
              </span>
              <span class="type-badge" :class="getTypeClass(currentRisk.warningType)">
                {{ getWarningTypeText(currentRisk.warningType) }}
              </span>
              <el-tag v-if="currentRisk.status === 'RESOLVED'" type="success" size="small">已处理</el-tag>
              <el-tag v-else type="danger" size="small">未处理</el-tag>
            </div>

            <h3 class="detail-title">{{ currentRisk.warningTitle || '—' }}</h3>

            <div class="detail-info-grid">
              <div class="info-cell">
                <span class="cell-label">预警内容</span>
                <span class="cell-value full">{{ currentRisk.warningContent || '—' }}</span>
              </div>
              <div class="info-cell">
                <span class="cell-label">飞行器编号</span>
                <span class="cell-value">{{ currentRisk.aircraftNo || '—' }}</span>
              </div>
              <div class="info-cell">
                <span class="cell-label">飞行器名称</span>
                <span class="cell-value">{{ currentRisk.aircraftName || '—' }}</span>
              </div>
              <div class="info-cell">
                <span class="cell-label">预警时间</span>
                <span class="cell-value">{{ formatTime(currentRisk.createTime) }}</span>
              </div>
              <div class="info-cell" v-if="currentRisk.handleTime">
                <span class="cell-label">处理时间</span>
                <span class="cell-value">{{ formatTime(currentRisk.handleTime) }}</span>
              </div>
              <div class="info-cell" v-if="currentRisk.handleRemark">
                <span class="cell-label">处理备注</span>
                <span class="cell-value full">{{ currentRisk.handleRemark }}</span>
              </div>
              <div class="info-cell" v-if="currentRisk.isBlackFly === 1">
                <span class="cell-label">黑飞标记</span>
                <span class="cell-value"><el-tag type="danger" size="small">已标记黑飞</el-tag></span>
              </div>
              <div class="info-cell" v-if="currentRisk.locationLat && currentRisk.locationLng">
                <span class="cell-label">位置坐标</span>
                <span class="cell-value">{{ currentRisk.locationLat.toFixed(6) }}, {{ currentRisk.locationLng.toFixed(6) }}<template v-if="currentRisk.altitude"> | 高度 {{ currentRisk.altitude }}m</template></span>
              </div>
            </div>

            <!-- 禁飞区信息 -->
            <div class="detail-section" v-if="currentRisk.warningType === 'NO_FLY_ZONE' && noFlyZoneInfo">
              <h4 class="section-heading">禁飞区信息</h4>
              <div class="detail-info-grid">
                <div class="info-cell">
                  <span class="cell-label">名称</span>
                  <span class="cell-value">{{ noFlyZoneInfo.airspaceName || '未知' }}</span>
                </div>
                <div class="info-cell">
                  <span class="cell-label">类型</span>
                  <span class="cell-value">{{ noFlyZoneInfo.airspaceType || '未知' }}</span>
                </div>
                <div class="info-cell" v-if="noFlyZoneInfo.description">
                  <span class="cell-label">描述</span>
                  <span class="cell-value full">{{ noFlyZoneInfo.description }}</span>
                </div>
              </div>
            </div>
          </div>

          <!-- 右侧：地图 -->
          <div class="detail-right" v-if="currentRisk.locationLat && currentRisk.locationLng">
            <h4 class="section-heading">预警位置</h4>
            <div class="map-container">
              <div id="warningDetailMap" class="detail-map"></div>
            </div>
          </div>
        </div>
      </div>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="detailDialogVisible = false">关闭</el-button>
          <el-button type="warning" @click="openProcessDialog(currentRisk, 'resolve')" :disabled="currentRisk?.status === 'RESOLVED'">处理预警</el-button>
          <el-button type="danger" @click="openPenaltyDialog(currentRisk)" :disabled="!currentRisk?.aircraftId || currentRisk?.aircraftNo?.startsWith('UNKNOWN-')">发布处罚</el-button>
          <el-button
            type="primary"
            @click="handleSendNotification"
            :disabled="!currentRisk?.aircraftId || currentRisk?.aircraftNo?.startsWith('UNKNOWN-')"
          >发送通知</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- ========== 处理对话框 ========== -->
    <el-dialog v-model="processDialogVisible" title="处理预警" width="520px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="处理方式">
          <el-radio-group v-model="processForm.action">
            <el-radio label="resolve">标记已处理</el-radio>
            <el-radio label="markBlackFly">标记/取消黑飞</el-radio>
            <el-radio label="publishPenalty" :disabled="!currentRisk?.aircraftId || currentRisk?.aircraftNo?.startsWith('UNKNOWN-')">发布处罚公告</el-radio>
          </el-radio-group>
          <div v-if="!currentRisk?.aircraftId || currentRisk?.aircraftNo?.startsWith('UNKNOWN-')" class="form-tip">
            <el-icon><Warning /></el-icon> 未注册飞行器，无法发布处罚公告
          </div>
        </el-form-item>

        <el-form-item v-if="processForm.action === 'resolve'" label="处理备注">
          <el-input type="textarea" v-model="processForm.remark" rows="3" placeholder="请输入处理备注" />
        </el-form-item>

        <template v-if="processForm.action === 'publishPenalty'">
          <el-form-item label="处罚类型">
            <el-select v-model="processForm.penaltyType" placeholder="选择处罚类型" style="width:100%">
              <el-option v-for="opt in penaltyTypeOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="处罚标题">
            <el-input v-model="processForm.penaltyTitle" placeholder="输入处罚标题" />
          </el-form-item>
          <el-form-item label="处罚内容">
            <el-input type="textarea" v-model="processForm.penaltyContent" rows="3" placeholder="输入处罚内容" />
          </el-form-item>
          <el-form-item label="持续时长（小时）">
            <el-input-number v-model="processForm.durationHours" :min="0" style="width:100%" />
          </el-form-item>
        </template>
      </el-form>

      <template #footer>
        <el-button @click="processDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmProcess">确认</el-button>
      </template>
    </el-dialog>

    <!-- ========== 发送通知对话框 ========== -->
    <el-dialog v-model="showNotifyDialog" title="发送通知" width="520px" :close-on-click-modal="false" destroy-on-close>
      <div class="notify-receiver-info">
        <div class="receiver-title"><el-icon><User /></el-icon> 接收人信息</div>
        <div class="receiver-grid">
          <div class="receiver-item">
            <span class="label">飞行器：</span>
            <span class="value">{{ currentRisk?.aircraftName || currentRisk?.aircraftNo || '未知飞行器' }}</span>
          </div>
          <div class="receiver-item" v-if="currentRisk?.aircraftNo">
            <span class="label">编号：</span>
            <span class="value">{{ currentRisk.aircraftNo }}</span>
          </div>
          <div class="receiver-item" v-if="pilotInfo.pilotName">
            <span class="label">飞手：</span>
            <span class="value">{{ pilotInfo.pilotName }}</span>
          </div>
          <div class="receiver-item" v-if="pilotInfo.pilotPhone">
            <span class="label">电话：</span>
            <span class="value">{{ pilotInfo.pilotPhone }}</span>
          </div>
          <div class="receiver-item" v-if="!pilotInfo.pilotName && !pilotInfo.pilotPhone">
            <span class="value warning">飞手信息不完整，无法发送通知</span>
          </div>
        </div>
      </div>

      <el-form :model="notifyForm" label-position="top">
        <el-form-item label="通知标题">
          <el-select v-model="notifyForm.title" placeholder="请选择通知标题" style="width:100%" @change="onNotifyTitleChange" :disabled="!pilotInfo.pilotName && !pilotInfo.pilotPhone">
            <el-option label="风险预警通知" value="风险预警通知" />
            <el-option label="禁飞区入侵警告" value="禁飞区入侵警告" />
            <el-option label="违规飞行警告" value="违规飞行警告" />
            <el-option label="返航指令" value="返航指令" />
            <el-option label="降落指令" value="降落指令" />
            <el-option label="暂停任务" value="暂停任务" />
            <el-option label="自定义通知" value="custom" />
          </el-select>
          <el-input v-if="notifyForm.title === 'custom'" v-model="notifyForm.customTitle" placeholder="请输入自定义标题" style="margin-top:8px" :disabled="!pilotInfo.pilotName && !pilotInfo.pilotPhone" />
        </el-form-item>
        <el-form-item label="通知内容">
          <el-input v-model="notifyForm.content" type="textarea" :rows="4" placeholder="请输入通知内容" :disabled="!pilotInfo.pilotName && !pilotInfo.pilotPhone" />
        </el-form-item>
        <el-form-item label="紧急程度">
          <el-select v-model="notifyForm.priority" style="width:100%" :disabled="!pilotInfo.pilotName && !pilotInfo.pilotPhone">
            <el-option label="普通" value="normal" />
            <el-option label="重要" value="important" />
            <el-option label="紧急" value="urgent" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showNotifyDialog = false">取消</el-button>
        <el-button type="primary" @click="sendNotify" :disabled="!pilotInfo.pilotName && !pilotInfo.pilotPhone">发送通知</el-button>
      </template>
    </el-dialog>

    <!-- ========== 处罚导出对话框 ========== -->
    <el-dialog
      v-model="showPenaltyExportDialog"
      title="导出处罚记录"
      width="800px"
      :close-on-click-modal="false"
    >
      <el-form :model="penaltyExportForm" label-width="100px">
        <el-form-item label="导出方式">
          <el-radio-group v-model="penaltyExportForm.exportMode" @change="handlePenaltyExportModeChange">
            <el-radio value="selected">导出选中的记录</el-radio>
            <el-radio value="dateRange">导出日期范围内的所有记录</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 导出选中的记录 -->
        <template v-if="penaltyExportForm.exportMode === 'selected'">
          <el-alert
            title="提示"
            type="info"
            :closable="false"
            style="margin-bottom: 15px"
          >
            已选择 <b>{{ penaltyExportForm.selectedIds.length }}</b> 条记录，请在下方列表中勾选需要导出的记录
          </el-alert>
          <div class="export-table-wrapper" style="max-height: 400px; overflow-y: auto;">
            <el-table
              :data="filteredPenalties"
              @selection-change="handlePenaltyExportSelectionChange"
              stripe
              border
            >
              <el-table-column type="selection" width="55" />
              <el-table-column prop="id" label="ID" width="70" />
              <el-table-column prop="aircraftNo" label="飞行器编号" width="180" />
              <el-table-column prop="penaltyTypeText" label="处罚类型" width="120" />
              <el-table-column prop="penaltyTitle" label="处罚标题" min-width="180" show-overflow-tooltip />
              <el-table-column prop="publishTime" label="发布时间" width="160">
                <template #default="{ row }">{{ formatTime(row.publishTime) }}</template>
              </el-table-column>
            </el-table>
          </div>
        </template>

        <!-- 导出日期范围内的所有记录 -->
        <template v-else>
          <el-form-item label="开始日期">
            <el-date-picker
              v-model="penaltyExportForm.startDate"
              type="date"
              placeholder="选择开始日期"
              style="width: 100%"
              :clearable="false"
            />
          </el-form-item>
          <el-form-item label="结束日期">
            <el-date-picker
              v-model="penaltyExportForm.endDate"
              type="date"
              placeholder="选择结束日期"
              style="width: 100%"
              :clearable="false"
            />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="showPenaltyExportDialog = false">取消</el-button>
        <el-button
          type="primary"
          @click="confirmPenaltyExport"
          :loading="penaltyExporting"
          :disabled="penaltyExportForm.exportMode === 'selected' && penaltyExportForm.selectedIds.length === 0"
        >
          导出
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick, watch, computed } from 'vue'
import { useRoute } from 'vue-router'
import request from '@/utils/request'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download, User, Warning, WarningFilled, DataLine, Document, Box, Clock } from '@element-plus/icons-vue'
import AMapLoader from '@amap/amap-jsapi-loader'
import dayjs from 'dayjs'

const loading = ref(false)
const formRef = ref()

// 主分区
const route = useRoute()
const mainTab = ref(route.name === 'AdminPunishments' ? 'penalties' : 'warnings')

// 统计
const pendingCount = ref(0)
const unhandledCount = ref(0)
const totalCount = ref(0)

// 处罚统计
const publishedCount = ref(0)
const appealingCount = ref(0)
const penaltyTotalCount = ref(0)
const allPenalties = ref([])

// 分页
const queryParams = reactive({
  page: 1,
  size: 10,
  warningType: '',
  warningLevel: '',
  status: 'ACTIVE',
  view: 'pending',
  keyword: ''
})
const total = ref(0)
const risks = ref([])

// 详情对话框
const detailDialogVisible = ref(false)
const currentRisk = ref(null)
const noFlyZoneInfo = ref(null)
let detailMap = null

// 处理对话框
const processDialogVisible = ref(false)
const processForm = reactive({
  action: 'resolve',
  remark: '',
  penaltyType: '',
  penaltyTitle: '',
  penaltyContent: '',
  durationHours: null
})

// 发送通知
const showNotifyDialog = ref(false)
const notifyForm = ref({ title: '', customTitle: '', content: '', priority: 'normal' })
const pilotInfo = ref({ pilotName: '', pilotPhone: '' })

// 处罚管理
const penaltyTypeOptions = [
  { value: 'WARNING', label: '警告' },
  { value: 'RECTIFY', label: '整改' },
  { value: 'SUSPEND_TASK', label: '暂停任务' },
  { value: 'FORCE_RETURN', label: '强制返航' },
  { value: 'FORCE_LAND', label: '强制降落' },
  { value: 'TEMP_NO_FLY', label: '临时禁飞' },
  { value: 'BLACKLIST', label: '列入黑名单' },
  { value: 'LAW_ENFORCEMENT', label: '移交执法' }
]
const penaltyFilter = reactive({ types: [], status: '', dateRange: null, keyword: '' })
const penalties = ref([])
const penaltyLoading = ref(false)

// 处罚导出相关
const showPenaltyExportDialog = ref(false)
const penaltyExporting = ref(false)
const penaltyExportForm = ref({
  exportMode: 'selected', // 'selected' | 'dateRange'
  selectedIds: [],
  startDate: null,
  endDate: null
})

watch(mainTab, (val) => {
  if (val === 'penalties') fetchPenalties()
})

onMounted(() => {
  fetchData()
  fetchStatistics()
})

// ============ 统计 ============
const fetchStatistics = async () => {
  try {
    const res = await request.get('/auto-warnings/statistics')
    if (res.code === 200 && res.data) {
      // 待处理：活跃的预警
      pendingCount.value = res.data.active || 0
      // 未处理：处理中的预警
      unhandledCount.value = res.data.handling || 0
      // 全部预警：总数
      totalCount.value = res.data.total || 0
    }
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

const switchView = (view) => {
  queryParams.view = view
  queryParams.page = 1
  queryParams.warningType = ''
  queryParams.warningLevel = ''
  fetchData()
}

const quickFilter = (status) => {
  queryParams.status = status
  queryParams.page = 1
  fetchData()
}

// ============ 风险预警列表 ============
const fetchData = async () => {
  loading.value = true
  try {
    const params = {
      page: queryParams.page,
      size: queryParams.size,
      warningType: queryParams.warningType,
      warningLevel: queryParams.warningLevel,
      keyword: queryParams.keyword
    }
    // 快速筛选优先；否则根据 view 兜底
    if (queryParams.status) {
      params.status = queryParams.status
    } else if (queryParams.view === 'pending' || queryParams.view === 'unhandled') {
      params.status = 'ACTIVE'
    }
    const res = await request.get('/auto-warnings/list', { params })
    risks.value = res.data?.records || res.data?.list || []
    total.value = res.data?.total || 0
  } catch (error) {
    ElMessage.error('获取风险预警列表失败')
  } finally {
    loading.value = false
  }
}

const handleSizeChange = (size) => { queryParams.size = size; queryParams.page = 1; fetchData() }
const handleCurrentChange = (page) => { queryParams.page = page; fetchData() }

// ============ 详情 ============
const handleView = async (row) => {
  currentRisk.value = row
  noFlyZoneInfo.value = null
  detailDialogVisible.value = true

  if (row.warningType === 'NO_FLY_ZONE' && row.relatedId) {
    try {
      const res = await request.get(`/airspace/${row.relatedId}`)
      if (res.code === 200 && res.data) noFlyZoneInfo.value = res.data
    } catch (error) {
      console.error('获取禁飞区信息失败:', error)
    }
  }
}

const onDialogOpened = () => {
  setTimeout(() => {
    if (currentRisk.value && currentRisk.value.locationLat && currentRisk.value.locationLng) {
      initDetailMap(currentRisk.value)
    }
  }, 200)
}

let AMapInstance = null

const initDetailMap = async (warning) => {
  try {
    const container = document.getElementById('warningDetailMap')
    if (!container) return
    if (detailMap) { detailMap.destroy(); detailMap = null }

    // 确保 AMap 已加载
    if (!AMapInstance) {
      AMapInstance = await AMapLoader.load({
        key: import.meta.env.VITE_AMAP_KEY,
        version: '2.0',
        plugins: ['AMap.Scale', 'AMap.ToolBar']
      })
    }

    detailMap = new AMapInstance.Map('warningDetailMap', {
      zoom: 15,
      center: [warning.locationLng, warning.locationLat],
      viewMode: '2D'
    })
    const marker = new AMapInstance.Marker({
      position: [warning.locationLng, warning.locationLat],
      title: warning.warningTitle,
      content: `<div class="warning-marker"><div class="marker-icon" style="background:${getLevelColor(warning.warningLevel)};"><span>!</span></div><div class="marker-label">${getWarningTypeText(warning.warningType)}</div></div>`
    })
    detailMap.add(marker)
    if (noFlyZoneInfo.value && noFlyZoneInfo.value.coordinates) drawNoFlyZone(noFlyZoneInfo.value)
  } catch (error) {
    console.error('初始化地图失败:', error)
  }
}

const drawNoFlyZone = (airspace) => {
  if (!detailMap || !AMapInstance || !airspace.coordinates) return
  try {
    const coords = JSON.parse(airspace.coordinates)
    if (Array.isArray(coords) && coords.length > 0) {
      const path = coords.map(coord => [coord.lng, coord.lat])
      detailMap.add(new AMapInstance.Polygon({
        path, fillColor: '#ff0000', fillOpacity: 0.2,
        strokeColor: '#ff0000', strokeWeight: 2, strokeOpacity: 0.8
      }))
    }
  } catch (error) {
    console.error('绘制禁飞区失败:', error)
  }
}

const handleDialogClosed = () => {
  if (detailMap) { detailMap.destroy(); detailMap = null }
  currentRisk.value = null
  noFlyZoneInfo.value = null
  AMapInstance = null
}

// ============ 处理 ============
const openProcessDialog = (row, action = 'resolve') => {
  currentRisk.value = row
  processForm.action = action
  processForm.remark = row.handleRemark || ''
  processForm.penaltyType = ''
  processForm.penaltyTitle = ''
  processForm.penaltyContent = ''
  processForm.durationHours = null
  processDialogVisible.value = true
}

const openPenaltyDialog = (row) => openProcessDialog(row, 'publishPenalty')

const confirmProcess = async () => {
  if (!currentRisk.value) return
  const id = currentRisk.value.id || currentRisk.value.violationRecordId || currentRisk.value.violationId
  try {
    if (processForm.action === 'resolve') {
      if (!processForm.remark?.trim()) { ElMessage.warning('请输入处理备注'); return }
      await request.post(`/auto-warnings/${id}/handle`, null, { params: { status: 'RESOLVED', remark: processForm.remark } })
      ElMessage.success('已标记为已处理')
    } else if (processForm.action === 'markBlackFly') {
      await request.put(`/aircraft/violation/${id}/blackfly`)
      ElMessage.success('黑飞标记已切换')
    } else if (processForm.action === 'publishPenalty') {
      if (!processForm.penaltyType) { ElMessage.warning('请选择处罚类型'); return }
      const payload = {
        penaltyType: processForm.penaltyType,
        penaltyTitle: processForm.penaltyTitle || undefined,
        penaltyContent: processForm.penaltyContent || undefined,
        durationHours: processForm.durationHours || undefined
      }
      await request.put(`/aircraft/violation/${id}/penalty/publish`, payload)
      ElMessage.success('处罚公告已发布')
    }
    processDialogVisible.value = false
    detailDialogVisible.value = false
    fetchData()
    fetchStatistics()
  } catch (err) {
    console.error('处理失败', err)
    ElMessage.error('处理失败')
  }
}

// ============ 发送通知 ============
const handleSendNotification = async () => {
  if (!currentRisk.value) return
  notifyForm.value = { title: '', customTitle: '', content: '', priority: 'normal' }
  pilotInfo.value = { pilotName: '', pilotPhone: '' }
  if (currentRisk.value.aircraftId) {
    try {
      const res = await request.get(`/aircraft/${currentRisk.value.aircraftId}`)
      if (res.code === 200 && res.data) {
        pilotInfo.value.pilotName = res.data.pilotName || res.data.pilot_name || ''
        pilotInfo.value.pilotPhone = res.data.pilotPhone || res.data.pilot_phone || ''
      }
    } catch (error) {
      console.error('获取飞行器信息失败:', error)
    }
  }
  showNotifyDialog.value = true
}

const onNotifyTitleChange = (title) => {
  const aircraftName = currentRisk.value?.aircraftName || currentRisk.value?.aircraftNo || '该飞行器'
  const location = currentRisk.value?.locationLat && currentRisk.value?.locationLng
    ? `${currentRisk.value.locationLat.toFixed(4)}, ${currentRisk.value.locationLng.toFixed(4)}`
    : '未知位置'
  const contentMap = {
    '风险预警通知': `【${aircraftName}】检测到风险预警：${currentRisk.value?.warningTitle || ''}。${currentRisk.value?.warningContent || '请立即核实情况并采取相应措施。'}`,
    '禁飞区入侵警告': `【${aircraftName}】已进入禁飞区域，当前位置：${location}，请立即撤离该空域或申请飞行许可。`,
    '违规飞行警告': `【${aircraftName}】存在违规飞行行为，请立即停止违规操作并遵守相关飞行规定。`,
    '返航指令': `【${aircraftName}】请立即返航至起飞点。当前任务已取消，返航途中请保持安全高度。`,
    '降落指令': `【${aircraftName}】请立即在安全区域降落。当前飞行活动已被中止，请配合后续处理。`,
    '暂停任务': `【${aircraftName}】请立即暂停当前飞行任务，原地悬停或安全降落，等待进一步指示。`
  }
  if (contentMap[title]) notifyForm.value.content = contentMap[title]
}

const sendNotify = async () => {
  const finalTitle = notifyForm.value.title === 'custom' ? notifyForm.value.customTitle : notifyForm.value.title
  if (!finalTitle?.trim()) { ElMessage.warning('请选择或输入通知标题'); return }
  if (!notifyForm.value.content?.trim()) { ElMessage.warning('请输入通知内容'); return }
  if (!currentRisk.value.aircraftId) { ElMessage.error('无法获取飞行器ID'); return }

  const priorityMap = { normal: 1, important: 2, urgent: 3 }
  const notificationData = {
    title: finalTitle,
    content: notifyForm.value.content,
    notificationType: 'WARNING',
    targetType: 'AIRCRAFT',
    targetAircraftId: currentRisk.value.aircraftId,
    priority: priorityMap[notifyForm.value.priority] || 1,
    isPopup: notifyForm.value.priority === 'urgent' ? 1 : 0,
    warningId: currentRisk.value.id
  }

  try {
    const res = await request.post(`/admin/notifications/aircraft/${currentRisk.value.aircraftId}`, notificationData)
    if (res.code === 200) {
      ElMessage.success('通知发送成功')
      showNotifyDialog.value = false
    } else {
      ElMessage.error(res.message || '通知发送失败')
    }
  } catch (error) {
    console.error('发送通知失败:', error)
    ElMessage.error('通知发送失败')
  }
}

// ============ 处罚管理 ============
const penaltyDetailVisible = ref(false)
const currentPenalty = ref(null)

const fetchPenalties = async () => {
  penaltyLoading.value = true
  try {
    const params = {}
    if (penaltyFilter.status) params.penaltyStatus = penaltyFilter.status
    if (penaltyFilter.types?.length) params.penaltyTypes = penaltyFilter.types.join(',')
    if (penaltyFilter.dateRange && penaltyFilter.dateRange.length === 2) {
      params.startDate = new Date(penaltyFilter.dateRange[0]).toISOString().split('T')[0]
      params.endDate = new Date(penaltyFilter.dateRange[1]).toISOString().split('T')[0]
    }
    if (penaltyFilter.keyword) params.keyword = penaltyFilter.keyword
    const res = await request.get('/aircraft/penalties', { params })
    penalties.value = res.data || []

    // 更新处罚统计（如果状态为空，说明是第一次加载，保存所有数据用于统计）
    if (!penaltyFilter.status) {
      allPenalties.value = res.data || []
      updatePenaltyStatistics()
    }
  } catch (e) {
    penalties.value = []
  } finally {
    penaltyLoading.value = false
  }
}

const updatePenaltyStatistics = () => {
  const all = allPenalties.value
  publishedCount.value = all.filter(p => p.penaltyStatus === 'PUBLISHED').length
  appealingCount.value = all.filter(p => p.penaltyStatus === 'APPEALING').length
  penaltyTotalCount.value = all.length
}

const filteredPenalties = computed(() => {
  let list = penalties.value || []
  if (penaltyFilter.types?.length) {
    const set = new Set(penaltyFilter.types)
    list = list.filter(p => set.has(p.penaltyType))
  }
  return list
})

const penaltyStatusText = (status) => {
  const map = {
    PUBLISHED: '已生效',
    REVOKED: '已撤销',
    APPEALING: '申诉中',
    APPEAL_APPROVED: '申诉通过',
    APPEAL_REJECTED: '申诉驳回'
  }
  return map[status] || status || '未知'
}

const penaltyStatusTagType = (status) => {
  const map = {
    PUBLISHED: 'danger',
    REVOKED: 'info',
    APPEALING: 'warning',
    APPEAL_APPROVED: 'success',
    APPEAL_REJECTED: 'danger'
  }
  return map[status] || 'info'
}

const penaltyQuickFilter = (status) => {
  penaltyFilter.status = status
  fetchPenalties()
}

const viewPenaltyDetail = (row) => {
  currentPenalty.value = row
  penaltyDetailVisible.value = true
}

const handleRevokePenalty = async (row) => {
  try {
    await ElMessageBox.confirm('确定撤销该处罚？撤销后不可恢复。', '撤销处罚', { type: 'warning' })
    const res = await request.put(`/aircraft/penalty/${row.id}/revoke`)
    if (res.code === 200) {
      ElMessage.success('处罚已撤销')
      fetchPenalties()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const handlePenaltyAppeal = async (row, action) => {
  const actionText = action === 'APPROVE' ? '通过申诉（将撤销处罚）' : '驳回申诉（处罚继续生效）'
  try {
    await ElMessageBox.confirm(`确定${actionText}？`, '处理申诉', { type: 'warning' })
    const res = await request.put(`/aircraft/penalty/${row.id}/appeal/admin`, { action })
    if (res.code === 200) {
      ElMessage.success(action === 'APPROVE' ? '申诉已通过，处罚已撤销' : '申诉已驳回')
      fetchPenalties()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const exportVisiblePenalties = () => {
  // 此方法已废弃，使用 openPenaltyExportDialog
  openPenaltyExportDialog()
}

const openPenaltyExportDialog = () => {
  // 重置导出表单
  penaltyExportForm.value.exportMode = 'selected'
  penaltyExportForm.value.selectedIds = []

  // 默认使用当前筛选的日期范围
  if (penaltyFilter.dateRange && penaltyFilter.dateRange.length === 2) {
    penaltyExportForm.value.startDate = new Date(penaltyFilter.dateRange[0])
    penaltyExportForm.value.endDate = new Date(penaltyFilter.dateRange[1])
  } else {
    // 默认导出最近30天
    const end = new Date()
    const start = new Date()
    start.setDate(start.getDate() - 30)
    penaltyExportForm.value.startDate = start
    penaltyExportForm.value.endDate = end
  }
  showPenaltyExportDialog.value = true
}

const handlePenaltyExportModeChange = (mode) => {
  if (mode === 'selected') {
    penaltyExportForm.value.selectedIds = []
  }
}

const handlePenaltySelectionChange = (selection) => {
  penaltyExportForm.value.selectedIds = selection.map(item => item.id)
}

const handlePenaltyExportSelectionChange = (selection) => {
  penaltyExportForm.value.selectedIds = selection.map(item => item.id)
}

const confirmPenaltyExport = async () => {
  penaltyExporting.value = true
  try {
    const token = localStorage.getItem('token')
    let url = '/api/violation/penalties/export?'
    let filename = ''

    if (penaltyExportForm.value.exportMode === 'selected') {
      // 导出选中的记录
      if (penaltyExportForm.value.selectedIds.length === 0) {
        ElMessage.warning('请至少选择一条记录')
        return
      }
      const ids = penaltyExportForm.value.selectedIds.join(',')
      url += `ids=${ids}`
      // 文件名格式: 处罚记录+首条标题+等+今天日期
      const today = dayjs().format('YYYYMMDD')
      const firstPenalty = filteredPenalties.value.find(p => penaltyExportForm.value.selectedIds.includes(p.id))
      const firstTitle = firstPenalty?.penaltyTitle || ''
      // 清理文件名中的特殊字符
      const cleanTitle = firstTitle.replace(/[\\/:*?"<>|]/g, '_')
      filename = `处罚记录_${cleanTitle}等_${today}.xlsx`
    } else {
      // 导出日期范围内的所有记录
      if (!penaltyExportForm.value.startDate || !penaltyExportForm.value.endDate) {
        ElMessage.warning('请选择开始和结束日期')
        return
      }

      if (penaltyExportForm.value.startDate > penaltyExportForm.value.endDate) {
        ElMessage.warning('开始日期不能晚于结束日期')
        return
      }

      const startDate = dayjs(penaltyExportForm.value.startDate).format('YYYY-MM-DD')
      const endDate = dayjs(penaltyExportForm.value.endDate).format('YYYY-MM-DD')
      url += `startDate=${startDate}&endDate=${endDate}`
      // 文件名格式: 处罚记录+首条标题+等+今天日期（由后端生成，这里只是备用）
      const today = dayjs().format('YYYYMMDD')
      filename = `处罚记录_${today}.xlsx`
    }

    // 调用后端导出接口
    const response = await fetch(url, {
      method: 'GET',
      headers: {
        'Authorization': `Bearer ${token}`
      }
    })

    if (!response.ok) {
      // 尝试读取错误信息
      let errorMsg = '导出失败'
      try {
        const errorText = await response.text()
        if (errorText) {
          errorMsg = errorText
        }
      } catch (e) {
        // 忽略解析错误
      }
      throw new Error(errorMsg)
    }

    // 获取文件名
    const contentDisposition = response.headers.get('content-disposition')
    if (contentDisposition) {
      const filenameMatch = contentDisposition.match(/filename\*=UTF-8''(.+)|filename=(.+)/)
      if (filenameMatch) {
        filename = decodeURIComponent(filenameMatch[1] || filenameMatch[2]).replace(/['"]/g, '')
      }
    }

    // 下载文件
    const blob = await response.blob()
    const downloadUrl = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = downloadUrl
    a.download = filename
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(downloadUrl)

    ElMessage.success('导出成功')
    showPenaltyExportDialog.value = false
  } catch (error) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败: ' + (error.message || '未知错误'))
  } finally {
    penaltyExporting.value = false
  }
}

// ============ 工具函数 ============
const getLevelColor = (level) => ({ LOW: '#409eff', MEDIUM: '#e6a23c', HIGH: '#f56c6c', CRITICAL: '#f56c6c' }[level] || '#409eff')
const getLevelClass = (level) => ({ LOW: 'level-low', MEDIUM: 'level-medium', HIGH: 'level-high', CRITICAL: 'level-critical' }[level] || 'level-low')
const getTypeClass = (type) => ({ NO_FLY_ZONE: 'type-nofly', UNREGISTERED: 'type-unreg', UNAUTHORIZED: 'type-unauth', WEATHER: 'type-weather', TRAFFIC_DENSITY: 'type-traffic', PROXIMITY: 'type-prox' }[type] || 'type-nofly')

const getWarningTypeText = (type) => ({ NO_FLY_ZONE: '禁飞区', UNREGISTERED: '未知飞行器', UNAUTHORIZED: '违法起飞', WEATHER: '天气', TRAFFIC_DENSITY: '拥堵', PROXIMITY: '距离过近' }[type] || type || '未知')
const getWarningLevelText = (level) => ({ LOW: '低', MEDIUM: '中', HIGH: '高', CRITICAL: '紧急' }[level] || level || '未知')
const getStatusText = (status) => ({ ACTIVE: '未处理', HANDLING: '处理中', RESOLVED: '已处理' }[status] || status || '未知')

const formatTime = (time) => {
  if (!time) return '—'
  const d = new Date(time)
  if (isNaN(d.getTime())) return time
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
</script>

<style scoped>
.admin-risks {
  padding: 24px;
  background: #f5f7fa;
  min-height: 100%;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 统计卡片 */
.stat-row {
  display: flex;
  gap: 16px;
}
.stat-card {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 16px;
  background: #fff;
  border-radius: 10px;
  padding: 20px 24px;
  cursor: pointer;
  border: 2px solid transparent;
  transition: all 0.25s;
  box-shadow: 0 1px 3px rgba(0,0,0,0.04);
}
.stat-card:hover { border-color: #e2e8f0; }
.stat-card.active { border-color: #3b82f6; box-shadow: 0 0 0 1px #3b82f6; }
.stat-icon {
  width: 48px; height: 48px; border-radius: 12px;
  display: flex; align-items: center; justify-content: center;
  font-size: 22px; flex-shrink: 0;
}
.stat-icon.pending { background: #fef2f2; color: #ef4444; }
.stat-icon.unhandled { background: #fff7ed; color: #f97316; }
.stat-icon.total { background: #eff6ff; color: #3b82f6; }
.stat-icon.published { background: #fef2f2; color: #dc2626; }
.stat-icon.appealing { background: #fff7ed; color: #f97316; }
.stat-value { font-size: 28px; font-weight: 700; color: #111827; line-height: 1.2; }
.stat-label { font-size: 13px; color: #6b7280; margin-top: 2px; }

/* Tab 栏 */
.main-tabs-bar {
  display: flex;
  background: #fff;
  border-radius: 10px;
  padding: 4px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.04);
}
.tab-item {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px 0;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  color: #6b7280;
  cursor: pointer;
  transition: all 0.2s;
}
.tab-item:hover { background: #f9fafb; color: #374151; }
.tab-item.active { background: #111827; color: #fff; }

/* 面板 */
.panel {
  background: #fff;
  border-radius: 10px;
  padding: 20px 24px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.04);
  flex: 1;
  display: flex;
  flex-direction: column;
}

/* 快速筛选 */
.quick-filter-bar {
  margin-bottom: 16px;
}
.quick-filter-tabs {
  display: flex;
  gap: 0;
  border-bottom: 2px solid #e5e7eb;
}
.quick-tab {
  padding: 8px 24px;
  font-size: 14px;
  font-weight: 500;
  color: #6b7280;
  cursor: pointer;
  border-bottom: 2px solid transparent;
  margin-bottom: -2px;
  transition: all 0.2s;
}
.quick-tab:hover { color: #374151; }
.quick-tab.active {
  color: #3b82f6;
  border-bottom-color: #3b82f6;
}

/* 筛选栏 */
.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  gap: 12px;
  flex-wrap: wrap;
}
.filter-group {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}
.filter-select { width: 160px; }
.filter-input { width: 260px; }
.filter-date { width: 260px; }

/* 预警卡片 */
.risk-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  flex: 1;
}
.risk-card {
  display: flex;
  gap: 16px;
  padding: 16px 20px;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
}
.risk-card:hover {
  border-color: #94a3b8;
  box-shadow: 0 4px 12px rgba(0,0,0,0.06);
}
.risk-left {
  display: flex;
  align-items: flex-start;
  padding-top: 2px;
}
.level-indicator {
  width: 40px; height: 40px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center;
  font-size: 14px; font-weight: 700; color: #fff; flex-shrink: 0;
}
.level-low { background: #3b82f6; }
.level-medium { background: #f59e0b; }
.level-high { background: #ef4444; }
.level-critical { background: #dc2626; }

.risk-body { flex: 1; min-width: 0; }
.risk-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 6px;
  flex-wrap: wrap;
}
.risk-type-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
  flex-shrink: 0;
}
.type-nofly { background: #fef2f2; color: #ef4444; }
.type-unreg { background: #fff7ed; color: #f97316; }
.type-unauth { background: #fef2f2; color: #dc2626; }
.type-weather { background: #fffbeb; color: #d97706; }
.type-traffic { background: #eff6ff; color: #3b82f6; }
.type-prox { background: #fef2f2; color: #ef4444; }

.status-tag { flex-shrink: 0; }

.risk-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #111827;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.risk-desc {
  margin: 0 0 8px 0;
  font-size: 13px;
  color: #6b7280;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.risk-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #9ca3af;
}
.risk-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.risk-actions {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
}

/* 分页 */
.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
}

/* 详情对话框 */
.dialog-body { padding: 0; }
.detail-layout {
  display: flex;
  gap: 24px;
  min-height: 400px;
}
.detail-left {
  flex: 1;
  min-width: 0;
}
.detail-right {
  width: 45%;
  flex-shrink: 0;
}
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 详情 */
.detail-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}
.level-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #fff;
}
.type-badge {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}
.detail-title {
  margin: 0 0 20px 0;
  font-size: 20px;
  font-weight: 700;
  color: #111827;
  line-height: 1.4;
}
.detail-info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}
.info-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.info-cell.full { grid-column: 1 / -1; }
.cell-label {
  font-size: 12px;
  color: #9ca3af;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.cell-value {
  font-size: 14px;
  color: #1f2937;
  line-height: 1.5;
  word-break: break-all;
}
.cell-value.full { grid-column: 1 / -1; }

.detail-section {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid #f0f0f0;
}
.section-heading {
  margin: 0 0 16px 0;
  font-size: 15px;
  font-weight: 600;
  color: #374151;
}
.map-container {
  width: 100%;
  height: 450px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #e5e7eb;
}
.detail-map { width: 100%; height: 100%; }

/* 预警标记样式 */
.warning-marker {
  display: flex;
  flex-direction: column;
  align-items: center;
}
.marker-icon {
  width: 32px; height: 32px; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  color: white; font-weight: bold; font-size: 20px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.3);
}
.marker-label {
  margin-top: 5px; padding: 2px 8px; background: white;
  border-radius: 4px; font-size: 12px; color: #303133;
  box-shadow: 0 1px 4px rgba(0,0,0,0.2); white-space: nowrap;
}

/* 发送通知 */
.notify-receiver-info {
  background: #f9fafb;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 20px;
}
.receiver-title {
  font-size: 14px;
  font-weight: 600;
  color: #374151;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.receiver-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}
.receiver-item { display: flex; align-items: center; }
.receiver-item .label { color: #9ca3af; font-size: 13px; min-width: 50px; }
.receiver-item .value { color: #1f2937; font-size: 13px; }
.receiver-item .value.warning { color: #f59e0b; }

/* 禁用的 link 按钮显示灰色 */
:deep(.el-button--small.el-button--link.is-disabled) {
  color: #c0c4cc !important;
  cursor: not-allowed !important;
}
:deep(.el-button--small.el-button--link.is-disabled:hover) {
  color: #c0c4cc !important;
}

/* 表单提示信息 */
.form-tip {
  margin-top: 8px;
  padding: 8px 12px;
  background: #fef3c7;
  border-radius: 6px;
  font-size: 12px;
  color: #d97706;
  display: flex;
  align-items: center;
  gap: 6px;
}
.form-tip .el-icon {
  font-size: 14px;
}
</style>

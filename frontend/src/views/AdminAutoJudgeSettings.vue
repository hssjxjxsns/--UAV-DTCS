<template>
  <div class="admin-auto-judge-settings admin-mode admin-container">
    <div class="page-header">
      <h2 class="page-title">辅助判定策略</h2>
    </div>

    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="飞行计划策略" name="task">
          <div class="config-form">
            <h3 class="section-title">基础阈值配置</h3>
            <el-form :model="taskConfig" label-width="180px">
              <el-form-item label="建议通过阈值 (符合率)">
                <el-slider v-model="taskConfig.passThreshold" :min="0" :max="100" show-input style="width: 400px" />
              </el-form-item>
              
              <el-form-item label="全局飞行高度上限">
                <el-input-number v-model="taskConfig.maxFlightAltitude" :min="10" :max="1000" />
                <span class="unit-text">米</span>
              </el-form-item>

              <el-divider />
              
              <h3 class="section-title">地理空间并发检测</h3>
              <el-form-item label="并发检测半径">
                <el-input-number v-model="taskConfig.concurrencyCheckRadius" :min="0.1" :max="50" :step="0.1" />
                <span class="unit-text">km (在该半径范围内检测同时段任务)</span>
              </el-form-item>
              <el-form-item label="最大并发任务数">
                <el-input-number v-model="taskConfig.maxConcurrentAirspaceTasks" :min="1" :max="100" />
                <span class="unit-text">架次 (超过此数量建议拒绝)</span>
              </el-form-item>
              <el-form-item label="最小安全间隔距离">
                <el-input-number v-model="taskConfig.minSeparationDistance" :min="10" :max="1000" :step="10" />
                <span class="unit-text">米 (与其他任务/航路中心点的最小距离)</span>
              </el-form-item>

              <el-divider />

              <h3 class="section-title">分类型高度限制</h3>
              <el-form-item label="任务类型限制">
                <div class="type-limit-desc">留空则使用全局飞行高度上限（{{ taskConfig.maxFlightAltitude }}m）</div>
                <div class="type-limit-list">
                  <div v-for="type in taskTypes" :key="type.value" class="limit-item">
                    <span class="limit-label">{{ type.label }}</span>
                    <el-input-number
                      v-model="taskConfig.typeAltitudeLimits[type.value]"
                      :min="10"
                      :max="1000"
                      placeholder="默认"
                      size="small"
                      :controls-position="'right'"
                      clearable
                    />
                    <span class="unit-text">m</span>
                  </div>
                </div>
              </el-form-item>

              <el-divider />

              <h3 class="section-title">空域规则检查</h3>
              <el-form-item label="检查空域规则">
                <el-switch v-model="taskConfig.checkAirspaceRules" />
                <span class="tip-text">开启后，会根据所选区域的空域类型（禁飞区/管制区/限制区等）进行判定</span>
              </el-form-item>
              <template v-if="taskConfig.checkAirspaceRules">
                <el-form-item label="允许进入管制区">
                  <el-switch v-model="taskConfig.allowControlledZone" />
                  <span class="tip-text">开启后，允许在管制区飞行</span>
                </el-form-item>
                <el-form-item label="允许进入限制区">
                  <el-switch v-model="taskConfig.allowRestrictedZone" />
                  <span class="tip-text">开启后，允许在限制区飞行</span>
                </el-form-item>
                <el-form-item label="允许进入禁飞区">
                  <el-switch v-model="taskConfig.allowProhibitedZone" />
                  <span class="tip-text">⚠️ 禁飞区通常不允许飞行，请谨慎开启</span>
                </el-form-item>
              </template>

              <el-divider />

              <h3 class="section-title">合规性检查</h3>
              <el-form-item label="要求飞行员执照">
                <el-switch v-model="taskConfig.requirePilotLicense" />
                <span class="tip-text">开启后，申请必须提供飞行员执照信息</span>
              </el-form-item>

              <el-divider />

              <h3 class="section-title">时间限制</h3>
              <el-form-item label="最大飞行时长">
                <el-input-number v-model="taskConfig.maxFlightDuration" :min="5" :max="480" :step="5" />
                <span class="unit-text">分钟 (超过此时长建议拒绝)</span>
              </el-form-item>
              <el-form-item label="最小提前申报时间">
                <el-input-number v-model="taskConfig.minAdvanceBookingTime" :min="1" :max="168" />
                <span class="unit-text">小时 (至少提前多少小时申报)</span>
              </el-form-item>
              <el-form-item label="限制夜间飞行">
                <el-switch v-model="taskConfig.restrictNightFlight" />
                <span class="tip-text">开启后，限制在夜间时段飞行</span>
              </el-form-item>
              <template v-if="taskConfig.restrictNightFlight">
                <el-form-item label="夜间时段开始">
                  <el-time-select
                    v-model="nightFlightStart"
                    start="00:00"
                    step="01:00"
                    end="23:00"
                    placeholder="选择时间"
                  />
                </el-form-item>
                <el-form-item label="夜间时段结束">
                  <el-time-select
                    v-model="nightFlightEnd"
                    start="00:00"
                    step="01:00"
                    end="23:00"
                    placeholder="选择时间"
                  />
                </el-form-item>
              </template>

              <el-divider />

              <h3 class="section-title">安全限制</h3>
              <el-form-item label="起降点最小距离">
                <el-input-number v-model="taskConfig.minLandingPointDistance" :min="0.1" :max="50" :step="0.5" />
                <span class="unit-text">km (起降点之间的最小安全距离)</span>
              </el-form-item>

              <el-form-item>
                <el-button type="primary" @click="saveTaskConfig">保存配置</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>

        <el-tab-pane label="飞行器策略" name="aircraft">
          <div class="config-form">
            <h3 class="section-title">准入标准配置</h3>
            <el-form :model="aircraftConfig" label-width="180px">
              <el-form-item label="建议通过阈值 (符合率)">
                <el-slider v-model="aircraftConfig.passThreshold" :min="0" :max="100" show-input style="width: 400px" />
              </el-form-item>

              <el-form-item label="必须上传实物照片">
                <el-switch v-model="aircraftConfig.requireImageUpload" />
              </el-form-item>

              <el-divider />

              <h3 class="section-title">性能限制</h3>
              <el-form-item label="最大飞行高度能力限制">
                <el-input-number v-model="aircraftConfig.maxFlightAltitude" :min="10" :max="1000" />
                <span class="unit-text">米</span>
              </el-form-item>

              <el-form-item label="最小有效载重标准">
                <el-input-number v-model="aircraftConfig.minMaxPayload" :min="0" :max="100" :step="0.1" />
                <span class="unit-text">kg (全局基准)</span>
              </el-form-item>

              <el-form-item label="分机型载重限制">
                <div class="type-limit-desc">留空则使用全局最小载重标准（{{ aircraftConfig.minMaxPayload }}kg）</div>
                <div class="type-limit-list">
                  <div v-for="type in aircraftTypes" :key="type" class="limit-item">
                    <span class="limit-label">{{ type }}</span>
                    <el-input-number
                      v-model="aircraftConfig.typeMaxLoadLimits[type]"
                      :min="0"
                      :max="500"
                      :step="0.5"
                      placeholder="默认"
                      size="small"
                      :controls-position="'right'"
                      clearable
                    />
                    <span class="unit-text">kg</span>
                  </div>
                </div>
              </el-form-item>

              <el-divider />

              <h3 class="section-title">设备要求</h3>
              <el-form-item label="检查电池续航">
                <el-switch v-model="aircraftConfig.checkBatteryLife" />
              </el-form-item>
              <el-form-item label="最小续航时间" v-if="aircraftConfig.checkBatteryLife">
                <el-input-number v-model="aircraftConfig.minBatteryLife" :min="5" :max="180" :step="5" />
                <span class="unit-text">分钟</span>
              </el-form-item>
              <el-form-item label="设备年限限制">
                <el-input-number v-model="aircraftConfig.maxDeviceAge" :min="0" :max="120" />
                <span class="unit-text">月 (0表示不限制)</span>
              </el-form-item>
              <el-form-item label="要求设备保险">
                <el-switch v-model="aircraftConfig.requireInsurance" />
                <span class="tip-text">开启后，必须提供有效的保险证明</span>
              </el-form-item>
              <el-form-item label="要求维护记录">
                <el-switch v-model="aircraftConfig.requireMaintenanceRecord" />
                <span class="tip-text">开启后，必须提供设备维护记录</span>
              </el-form-item>

              <el-form-item>
                <el-button type="primary" @click="saveAircraftConfig">保存配置</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>

        <el-tab-pane label="风险预警策略" name="warning">
          <div class="config-form">
            <h3 class="section-title">禁飞区预警配置</h3>
            <el-form :model="warningConfig" label-width="180px">
              <el-form-item label="禁飞区预警边界距离">
                <el-input-number v-model="warningConfig.noFlyZoneMargin" :min="10" :max="500" :step="10" />
                <span class="unit-text">米 (飞行器距离禁飞区边界小于此值时触发预警)</span>
              </el-form-item>
              
              <el-divider />
              
              <h3 class="section-title">飞行器间距预警配置</h3>
              <el-form-item label="飞行器安全距离阈值">
                <el-input-number v-model="warningConfig.proximityThreshold" :min="20" :max="500" :step="10" />
                <span class="unit-text">米 (两架飞行器水平距离小于此值时触发预警)</span>
              </el-form-item>
              <el-form-item label="飞行器安全高度差">
                <el-input-number v-model="warningConfig.proximityAltitudeDiff" :min="10" :max="200" :step="5" />
                <span class="unit-text">米 (两架飞行器高度差小于此值时才考虑距离预警)</span>
              </el-form-item>
              <el-form-item label="紧急碰撞距离阈值">
                <el-input-number v-model="warningConfig.criticalProximityThreshold" :min="5" :max="50" :step="5" />
                <span class="unit-text">米 (两架飞行器水平距离小于此值时触发紧急预警)</span>
              </el-form-item>

              <el-divider />

              <h3 class="section-title">区域拥堵预警配置</h3>
              <el-form-item label="区域拥堵飞行器数量阈值">
                <el-input-number v-model="warningConfig.trafficDensityThreshold" :min="3" :max="50" :step="1" />
                <span class="unit-text">架 (单个区域内飞行器数量超过此值时触发拥堵预警)</span>
              </el-form-item>
              <el-form-item label="区域检测网格大小">
                <el-input-number v-model="warningConfig.trafficGridSize" :min="0.0005" :max="0.01" :step="0.0005" />
                <span class="unit-text">度 (用于检测区域拥堵的网格大小，值越小检测越精确)</span>
              </el-form-item>
              
              <el-divider />
              
              <h3 class="section-title">预警间隔控制</h3>
              <el-form-item label="同一预警最小间隔时间">
                <el-input-number v-model="warningConfig.warningIntervalMinutes" :min="1" :max="60" :step="1" />
                <span class="unit-text">分钟 (同一类型的预警至少间隔此时间才重复提醒)</span>
              </el-form-item>

              <el-divider />
              
              <h3 class="section-title">预警检测开关</h3>
              <el-form-item label="启用禁飞区预警">
                <el-switch v-model="warningConfig.enableNoFlyZoneWarning" />
                <span class="tip-text">开启后，系统会自动检测飞行器是否接近或进入禁飞区</span>
              </el-form-item>
              <el-form-item label="启用飞行器间距预警">
                <el-switch v-model="warningConfig.enableProximityWarning" />
                <span class="tip-text">开启后，系统会自动检测飞行器之间距离是否过近</span>
              </el-form-item>
              <el-form-item label="启用区域拥堵预警">
                <el-switch v-model="warningConfig.enableTrafficDensityWarning" />
                <span class="tip-text">开启后，系统会自动检测区域内的飞行器密度</span>
              </el-form-item>

              <el-form-item>
                <el-button type="primary" @click="saveWarningConfig">保存配置</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminAutoJudgeApi } from '@/api/index'
import { useUserStore } from '@/stores/auth'

const activeTab = ref('task')
const userStore = useUserStore()

const taskTypes = [
  { label: '个人飞行', value: 'PERSONAL' },
  { label: '货物运输', value: 'TRANSPORT' },
  { label: '农林作业', value: 'AGRICULTURE' },
  { label: '应急救援', value: 'EMERGENCY' },
  { label: '航拍摄影', value: 'PHOTOGRAPHY' },
  { label: '测绘勘察', value: 'SURVEY' },
  { label: '电力巡检', value: 'POWER_INSPECTION' }
]

const aircraftTypes = ['多旋翼', '固定翼', '直升机', '垂直起降固定翼']

const taskConfig = reactive({
  passThreshold: 70,
  maxConcurrentAirspaceTasks: 5,
  concurrencyCheckRadius: 5.0,
  minSeparationDistance: 50.0,
  forceAirspaceIdSelection: false,
  maxFlightAltitude: 120,
  typeAltitudeLimits: {},
  maxFlightDuration: 120,
  minAdvanceBookingTime: 24,
  restrictNightFlight: false,
  checkAirspaceRules: false,
  allowControlledZone: true,
  allowRestrictedZone: false,
  allowProhibitedZone: false,
  checkNoFlyZones: true,
  nightFlightStartHour: 22,
  nightFlightEndHour: 6,
  minLandingPointDistance: 0.5,
  requirePilotLicense: false
})

const aircraftConfig = reactive({
  passThreshold: 70,
  requireImageUpload: false,
  maxFlightAltitude: 120,
  minMaxPayload: 0.5,
  typeMaxLoadLimits: {},
  checkBatteryLife: false,
  minBatteryLife: 30,
  maxDeviceAge: 36,
  requireInsurance: false,
  requireMaintenanceRecord: false
})

// 夜间飞行时间
const nightFlightStart = ref(null)
const nightFlightEnd = ref(null)

// 风险预警配置
const warningConfig = reactive({
  // 禁飞区预警配置
  noFlyZoneMargin: 50,
  enableNoFlyZoneWarning: true,
  
  // 飞行器间距预警配置
  proximityThreshold: 100,
  proximityAltitudeDiff: 50,
  criticalProximityThreshold: 30,
  enableProximityWarning: true,
  
  // 区域拥堵预警配置
  trafficDensityThreshold: 10,
  trafficGridSize: 0.001,
  enableTrafficDensityWarning: true,
  
  // 预警间隔控制
  warningIntervalMinutes: 5
})

const loadConfigs = async () => {
  try {
    const [taskRes, aircraftRes] = await Promise.all([
      adminAutoJudgeApi.getTaskConfig(),
      adminAutoJudgeApi.getAircraftConfig()
    ])

    Object.assign(taskConfig, taskRes.data)
    // 确保Map初始化
    if (!taskConfig.typeAltitudeLimits) taskConfig.typeAltitudeLimits = {}

    // 设置夜间时段时间选择器的值（格式为 "HH:mm"）
    if (taskConfig.nightFlightStartHour !== undefined && taskConfig.nightFlightStartHour !== null) {
      nightFlightStart.value = String(taskConfig.nightFlightStartHour).padStart(2, '0') + ':00'
    }
    if (taskConfig.nightFlightEndHour !== undefined && taskConfig.nightFlightEndHour !== null) {
      nightFlightEnd.value = String(taskConfig.nightFlightEndHour).padStart(2, '0') + ':00'
    }

    Object.assign(aircraftConfig, aircraftRes.data)
    if (!aircraftConfig.typeMaxLoadLimits) aircraftConfig.typeMaxLoadLimits = {}

    // 加载风险预警配置
    try {
      const warningRes = await adminAutoJudgeApi.getWarningConfig()
      if (warningRes.data) {
        Object.assign(warningConfig, warningRes.data)
      }
    } catch (error) {
      console.error('加载风险预警配置失败', error)
      // 如果没有配置，使用默认值
    }

  } catch (error) {
    ElMessage.error('加载配置失败')
  }
}

const saveTaskConfig = async () => {
  try {
    // 解析夜间时段时间（格式为 "HH:mm" 如 "21:00"）
    let startHour = taskConfig.nightFlightStartHour
    let endHour = taskConfig.nightFlightEndHour
    if (nightFlightStart.value) {
      startHour = parseInt(nightFlightStart.value.split(':')[0])
    }
    if (nightFlightEnd.value) {
      endHour = parseInt(nightFlightEnd.value.split(':')[0])
    }

    await adminAutoJudgeApi.saveTaskConfig({
      passThreshold: taskConfig.passThreshold,
      maxConcurrentAirspaceTasks: taskConfig.maxConcurrentAirspaceTasks,
      concurrencyCheckRadius: taskConfig.concurrencyCheckRadius,
      minSeparationDistance: taskConfig.minSeparationDistance,
      forceAirspaceIdSelection: taskConfig.forceAirspaceIdSelection,
      maxFlightAltitude: taskConfig.maxFlightAltitude,
      typeAltitudeLimits: taskConfig.typeAltitudeLimits,
      maxFlightDuration: taskConfig.maxFlightDuration,
      minAdvanceBookingTime: taskConfig.minAdvanceBookingTime,
      restrictNightFlight: taskConfig.restrictNightFlight,
      nightFlightStartHour: startHour,
      nightFlightEndHour: endHour,
      minLandingPointDistance: taskConfig.minLandingPointDistance,
      requirePilotLicense: taskConfig.requirePilotLicense,
      // 空域规则检查配置
      checkAirspaceRules: taskConfig.checkAirspaceRules,
      allowControlledZone: taskConfig.allowControlledZone,
      allowRestrictedZone: taskConfig.allowRestrictedZone,
      allowProhibitedZone: taskConfig.allowProhibitedZone,
      // 禁飞区检查
      checkNoFlyZones: taskConfig.checkNoFlyZones
    }, userStore.userInfo?.id)
    ElMessage.success('保存成功')
  } catch (error) {
    ElMessage.error('保存失败')
  }
}

const saveAircraftConfig = async () => {
  try {
    await adminAutoJudgeApi.saveAircraftConfig({
      passThreshold: aircraftConfig.passThreshold,
      requireImageUpload: aircraftConfig.requireImageUpload,
      maxFlightAltitude: aircraftConfig.maxFlightAltitude,
      minMaxPayload: aircraftConfig.minMaxPayload,
      typeMaxLoadLimits: aircraftConfig.typeMaxLoadLimits,
      checkBatteryLife: aircraftConfig.checkBatteryLife,
      minBatteryLife: aircraftConfig.minBatteryLife,
      maxDeviceAge: aircraftConfig.maxDeviceAge,
      requireInsurance: aircraftConfig.requireInsurance,
      requireMaintenanceRecord: aircraftConfig.requireMaintenanceRecord
    }, userStore.userInfo?.id)
    ElMessage.success('保存成功')
  } catch (error) {
    ElMessage.error('保存失败')
  }
}

const saveWarningConfig = async () => {
  try {
    await adminAutoJudgeApi.saveWarningConfig(warningConfig, userStore.userInfo?.id)
    ElMessage.success('保存成功')
  } catch (error) {
    ElMessage.error('保存失败')
  }
}

onMounted(loadConfigs)
</script>

<style scoped>
.page-header {
  margin-bottom: 24px;
}
.page-title {
  font-size: 20px;
  font-weight: 500;
  margin: 0;
  color: var(--admin-text-main);
}
.config-form {
  padding: 0 20px;
}
.section-title {
  font-size: 16px;
  font-weight: 500;
  color: var(--admin-text-main);
  margin-bottom: 24px;
  margin-top: 8px;
}
.unit-text {
  margin-left: 12px;
  color: var(--admin-text-regular);
}
.tip-text {
  margin-left: 12px;
  font-size: 12px;
  color: var(--admin-text-secondary);
}
.type-limit-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
  width: 100%;
}
.limit-item {
  display: flex;
  align-items: center;
  gap: 12px;
}
.limit-label {
  width: 100px;
  text-align: right;
  font-size: 14px;
  color: var(--admin-text-regular);
}
.type-limit-desc {
  margin-bottom: 12px;
  padding: 8px 12px;
  background-color: #f0f9ff;
  border: 1px solid #91d5ff;
  border-radius: 4px;
  font-size: 12px;
  color: #0958d9;
}
</style>

<template>
  <div class="ai-assistant" :class="{ 'admin-mode': mode === 'admin' }" 
       :style="{ left: position.x + 'px', top: position.y + 'px' }"
       @mousedown="startDrag">
    <!-- 浮动按钮 -->
    <div class="ai-fab" @click="handleFabClick" :class="{ active: isOpen, dragging: isDragging }">
      <div class="fab-pulse" v-if="!isOpen && !isDragging"></div>
      <svg v-if="!isOpen" class="fab-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M12 2a8 8 0 0 1 8 8v1a6 6 0 0 1-6 6h-1.5a1.5 1.5 0 0 0-1.5 1.5v.5a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-1a1 1 0 0 0-1-1H5a2 2 0 0 1-2-2V10a8 8 0 0 1 8-8h1Z"/>
        <circle cx="8" cy="10" r="1" fill="currentColor"/>
        <circle cx="12" cy="10" r="1" fill="currentColor"/>
        <circle cx="16" cy="10" r="1" fill="currentColor"/>
      </svg>
      <svg v-else class="fab-icon close" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M18 6L6 18M6 6l12 12"/>
      </svg>
    </div>

    <!-- 聊天窗口 -->
    <transition name="chat-slide">
      <div class="ai-chat-window" v-if="isOpen" :class="{ 'admin-mode': mode === 'admin' }">
        <!-- 头部 -->
        <div class="chat-header">
          <div class="header-left">
            <div class="ai-avatar">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                <path d="M12 2a8 8 0 0 1 8 8v1a6 6 0 0 1-6 6h-1.5a1.5 1.5 0 0 0-1.5 1.5v.5a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-1a1 1 0 0 0-1-1H5a2 2 0 0 1-2-2V10a8 8 0 0 1 8-8h1Z"/>
                <circle cx="8" cy="10" r="1" fill="currentColor"/>
                <circle cx="12" cy="10" r="1" fill="currentColor"/>
                <circle cx="16" cy="10" r="1" fill="currentColor"/>
              </svg>
            </div>
            <div class="header-info">
              <span class="header-title">{{ mode === 'admin' ? 'AI 管理助手' : 'AI 飞行助手' }}</span>
              <span class="header-status" :class="{ loading: isLoading }">
                {{ isLoading ? '思考中...' : '在线' }}
              </span>
            </div>
          </div>
          <button class="header-clear" @click.stop="clearMessages" title="清空对话">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M3 6h18M8 6V4a2 2 0 012-2h4a2 2 0 012 2v2m3 0v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6h14M10 11v6M14 11v6"/>
            </svg>
          </button>
        </div>

        <!-- 消息列表 -->
        <div class="chat-messages" ref="messagesContainer">
          <!-- 欢迎消息 -->
          <div class="message ai-message" v-if="messages.length === 0">
            <div class="message-avatar ai">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                <path d="M12 2a8 8 0 0 1 8 8v1a6 6 0 0 1-6 6h-1.5a1.5 1.5 0 0 0-1.5 1.5v.5a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-1a1 1 0 0 0-1-1H5a2 2 0 0 1-2-2V10a8 8 0 0 1 8-8h1Z"/>
              </svg>
            </div>
            <div class="message-content">
              <div class="message-text">
                <template v-if="mode === 'user'">
                  <p>你好！我是你的 AI 飞行助手 🛸</p>
                  <p>我可以帮助你：</p>
                  <ul>
                    <li>🌤️ <strong>实时天气数据</strong> - 判断飞行条件</li>
                    <li>📋 <strong>飞行计划咨询</strong> - 推荐最佳飞行参数</li>
                    <li>🗺️ <strong>空域/禁飞区查询</strong> - 安全提醒</li>
                    <li>📝 <strong>一键填写飞行计划</strong> - 快速创建任务</li>
                    <li>📜 <strong>政策法规解读</strong> - 合规指导</li>
                  </ul>
                  <p>试试下方快捷功能，或直接问我任何问题！</p>
                </template>
                <template v-else>
                  <p>你好！我是 AI 管理助手 🎛️</p>
                  <p>我可以帮助你：</p>
                  <ul>
                    <li>📋 <strong>智能审批评估</strong> - ML风险评估+策略分析</li>
                    <li>🛩️ <strong>飞行器准入审核</strong> - 资质核验+异常检测+相似度比对</li>
                    <li>⚡ <strong>冲突预测与解脱</strong> - 未来5-15分钟冲突预测+最优调整建议</li>
                    <li>📊 <strong>并发容量动态调整</strong> - 数据驱动优化+动态参数建议</li>
                    <li>🚨 <strong>实时预警分析</strong> - 多维风险评估+趋势分析</li>
                  </ul>
                  <p>请描述你的需求，或选择上方快捷功能。</p>
                </template>
              </div>
            </div>
          </div>

          <!-- 消息列表 -->
          <div v-for="(msg, index) in messages" :key="index"
               class="message" :class="msg.role === 'user' ? 'user-message' : 'ai-message'">
            <div class="message-avatar" :class="msg.role">
              <svg v-if="msg.role === 'ai'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                <path d="M12 2a8 8 0 0 1 8 8v1a6 6 0 0 1-6 6h-1.5a1.5 1.5 0 0 0-1.5 1.5v.5a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-1a1 1 0 0 0-1-1H5a2 2 0 0 1-2-2V10a8 8 0 0 1 8-8h1Z"/>
              </svg>
              <span v-else>我</span>
            </div>
            <div class="message-content">
              <div class="message-text" v-html="formatMessage(msg.content)"></div>
              <!-- 操作按钮 -->
              <div class="message-actions" v-if="msg.actions && msg.actions.length">
                <button v-for="(action, ai) in msg.actions" :key="ai"
                        class="action-btn" @click="executeAction(action)">
                  {{ action.label }}
                </button>
              </div>
              <div class="message-time">{{ msg.time }}</div>
            </div>
          </div>

          <!-- 加载动画 -->
          <div class="message ai-message" v-if="isLoading">
            <div class="message-avatar ai">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                <path d="M12 2a8 8 0 0 1 8 8v1a6 6 0 0 1-6 6h-1.5a1.5 1.5 0 0 0-1.5 1.5v.5a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-1a1 1 0 0 0-1-1H5a2 2 0 0 1-2-2V10a8 8 0 0 1 8-8h1Z"/>
              </svg>
            </div>
            <div class="message-content">
              <div class="typing-indicator">
                <span></span><span></span><span></span>
              </div>
              <div class="typing-hint">正在思考中...</div>
            </div>
          </div>
        </div>

        <!-- 快捷操作 (管理员) -->
        <div class="quick-actions" v-if="mode === 'admin'">
          <button class="quick-btn" @click="quickAction('analyze_task')">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2m-6 9l2 2 4-4"/></svg>
            审批评估
          </button>
          <button class="quick-btn" @click="quickAction('analyze_aircraft')">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5"/></svg>
            准入审核
          </button>
          <button class="quick-btn" @click="quickAction('conflict')">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-2.5L13.732 4c-.77-.833-1.964-.833-2.732 0L4.082 16.5c-.77.833.192 2.5 1.732 2.5z"/></svg>
            冲突预测
          </button>
          <button class="quick-btn" @click="quickAction('capacity')">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 6h16M4 10h16M4 14h16M4 18h16"/></svg>
            容量建议
          </button>
          <button class="quick-btn" @click="quickAction('warning_analysis')">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6.002 6.002 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9"/></svg>
            预警分析
          </button>
        </div>

        <!-- 快捷操作 (用户端) -->
        <div class="quick-actions" v-else>
          <button class="quick-btn" @click="quickAction('flight_evaluate')">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
            飞行条件评估
          </button>
          <button class="quick-btn" @click="quickAction('flight_plan')">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 20l-5.447-2.724A1 1 0 013 16.382V5.618a1 1 0 011.447-.894L9 7m0 13l6-3m-6 3V7m6 10l5.447 2.724A1 1 0 0021 18.382V7.618a1 1 0 00-.553-.894L15 4m0 13V4m0 0L9 7"/></svg>
            飞行计划咨询
          </button>
          <button class="quick-btn" @click="quickAction('weather')">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 15a4 4 0 004 4h9a5 5 0 10-.1-9.999 5.002 5.002 0 10-9.78 2.096A4.001 4.001 0 003 15z"/></svg>
            天气查询
          </button>
          <button class="quick-btn" @click="quickAction('policy')">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253"/></svg>
            政策法规
          </button>
          <button class="quick-btn" @click="quickAction('quick_plan')">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 4v16m8-8H4"/></svg>
            一键创建计划
          </button>
        </div>

        <!-- 输入区域 -->
        <div class="chat-input-area">
          <div class="input-wrapper">
            <textarea
              ref="inputRef"
              v-model="inputText"
              placeholder="输入你的问题..."
              @keydown.enter.exact.prevent="sendMessage"
              @input="autoResize"
              rows="1"
            ></textarea>
            <button class="send-btn" @click="sendMessage" :disabled="!inputText.trim() || isLoading">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M22 2L11 13M22 2l-7 20-4-9-9-4 20-7z"/>
              </svg>
            </button>
          </div>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, nextTick, inject } from 'vue'
import axios from 'axios'
import dayjs from 'dayjs'
import { useRouter } from 'vue-router'
import { aiApi } from '@/api'

const router = useRouter()

const props = defineProps({
  mode: {
    type: String,
    default: 'user', // 'user' 或 'admin'
  }
})

const isOpen = ref(false)
const isLoading = ref(false)
const inputText = ref('')
const messages = ref([])
const messagesContainer = ref(null)
const inputRef = ref(null)

// 暴露fillFlightPlan方法供外部调用
const emit = defineEmits(['fillFlightPlan'])

const toggleChat = () => {
  isOpen.value = !isOpen.value
  if (isOpen.value) {
    nextTick(() => {
      if (inputRef.value) inputRef.value.focus()
    })
  }
}

const autoResize = () => {
  const el = inputRef.value
  if (el) {
    el.style.height = 'auto'
    el.style.height = Math.min(el.scrollHeight, 120) + 'px'
  }
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

// 从文本中提取JSON动作指令（支持多行、嵌套fillData）
const extractActionJson = (content) => {
  const results = []
  if (!content) return results
  // 匹配含 action 字段的JSON对象，支持多行和嵌套
  // 策略：先找到 {"action" 开头，再匹配到对应的闭合 }
  const lines = content.split('\n')
  let buffer = ''
  let braceDepth = 0
  let inJson = false
  for (const line of lines) {
    const trimmed = line.trim()
    if (trimmed.includes('"action"') || trimmed.includes("'action'")) {
      inJson = true
      buffer = ''
      braceDepth = 0
    }
    if (inJson) {
      buffer += (buffer ? '\n' : '') + line
      for (const ch of line) {
        if (ch === '{') braceDepth++
        else if (ch === '}') braceDepth--
      }
      if (braceDepth <= 0 && buffer.includes('"action"')) {
        try {
          const parsed = JSON.parse(buffer.trim())
          if (parsed.action) {
            results.push({ json: parsed, raw: buffer.trim() })
          }
        } catch (e) { /* ignore parse error */ }
        inJson = false
        buffer = ''
      }
    }
  }
  // 也尝试匹配单行JSON（兼容旧格式）
  const inlineRegex = /\{["']action["']\s*:\s*["'](\w+)["'][^}]*\}/g
  let m
  while ((m = inlineRegex.exec(content)) !== null) {
    try {
      const parsed = JSON.parse(m[0])
      if (parsed.action && !results.some(r => r.json.action === parsed.action && r.json.path === parsed.path)) {
        results.push({ json: parsed, raw: m[0] })
      }
    } catch (e) { /* ignore */ }
  }
  return results
}

const formatMessage = (content) => {
  if (!content) return ''
  // 提取所有JSON动作指令，替换为占位标记
  const actionObjects = extractActionJson(content)
  let html = content
  actionObjects.forEach(({ raw }, idx) => {
    html = html.replace(raw, `__ACTION_CARD_${idx}__`)
  })
  html = html
    // 标题
    .replace(/^### (.*$)/gm, '<h4>$1</h4>')
    .replace(/^## (.*$)/gm, '<h3>$1</h3>')
    .replace(/^# (.*$)/gm, '<h2>$1</h2>')
    // 加粗
    .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
    // 列表
    .replace(/^\d+\.\s+(.*$)/gm, '<li class="numbered">$1</li>')
    .replace(/^[-*]\s+(.*$)/gm, '<li>$1</li>')
    // 换行
    .replace(/\n/g, '<br>')
  // 还原占位为空（JSON已由下方message-actions按钮处理，不在正文中显示卡片）
  actionObjects.forEach(({ json }, idx) => {
    html = html.replace(`__ACTION_CARD_${idx}__`, '')
  })
  return html
}

/**
 * 从AI回复中提取操作指令
 */
const extractActions = (content) => {
  const actions = []
  if (!content) return actions

  // 使用通用的JSON提取方法
  const actionObjects = extractActionJson(content)
  for (const { json } of actionObjects) {
    const action = json.action
    if (action === 'navigate') {
      const path = json.path || '/'
      const fillData = json.fillData || {}
      let label = '🔗 前往页面'
      if (path === '/') label = '📝 一键创建飞行计划'
      else if (path.includes('aircraft')) label = '🛩️ 前往飞行器管理'
      else if (path.includes('violations')) label = '⚠️ 查看违规记录'
      else if (path.includes('approvals')) label = '📋 前往审批管理'
      else if (path.includes('risks')) label = '🚨 查看风险预警'
      else if (path.includes('monitor')) label = '📊 态势监控'
      else if (path.includes('auto-judge')) label = '⚙️ 策略设置'
      else if (path.includes('airspace')) label = '🗺️ 空域管理'
      else if (path.includes('statistics')) label = '📈 数据统计'
      else if (path.includes('notifications')) label = '🔔 任务通知'
      actions.push({ action, path, fillData, label })
    } else if (action === 'approve_task') {
      const params = json.params || {}
      actions.push({ action, params, label: '✅ 批准任务' })
    } else if (action === 'reject_task') {
      const params = json.params || {}
      actions.push({ action, params, label: '❌ 拒绝任务' })
    } else if (action === 'approve_aircraft') {
      const params = json.params || {}
      actions.push({ action, params, label: '✅ 批准飞行器' })
    } else if (action === 'reject_aircraft') {
      const params = json.params || {}
      actions.push({ action, params, label: '❌ 拒绝飞行器' })
    } else if (action === 'dismiss_warning') {
      const params = json.params || {}
      actions.push({ action, params, label: '🔇 忽略预警' })
    } else if (action === 'resolve_warning') {
      const params = json.params || {}
      actions.push({ action, params, label: '✅ 处理预警' })
    } else if (action === 'adjust_capacity') {
      const params = json.params || {}
      actions.push({ action, params, label: '🔧 调整容量' })
    }
  }

  return actions
}

/**
 * 执行操作指令
 */
const executeAction = (actionObj) => {
  if (actionObj.action === 'navigate') {
    // 一键跳转并填表
    router.push(actionObj.path)
    // 如果有fillData，触发事件
    if (actionObj.fillData && Object.keys(actionObj.fillData).length > 0) {
      // 延迟触发，确保目标页面已加载
      setTimeout(() => {
        emit('fillFlightPlan', actionObj.fillData)
        // 也通过全局事件派发
        window.dispatchEvent(new CustomEvent('ai-fill-flight-plan', {
          detail: actionObj.fillData
        }))
      }, 500)
    }
  } else if (actionObj.action === 'approve_task' || actionObj.action === 'reject_task') {
    // 任务审批 - 导航到审批页面并携带操作参数
    router.push({ path: '/admin/approvals', query: actionObj.params })
  } else if (actionObj.action === 'approve_aircraft' || actionObj.action === 'reject_aircraft') {
    // 飞行器审批 - 导航到审批页面并携带操作参数
    router.push({ path: '/admin/approvals', query: { ...actionObj.params, tab: 'aircraft' } })
  } else if (actionObj.action === 'dismiss_warning' || actionObj.action === 'resolve_warning') {
    // 预警处理 - 导航到风险预警页面并携带操作参数
    router.push({ path: '/admin/risks', query: actionObj.params })
  } else if (actionObj.action === 'adjust_capacity') {
    // 容量调整 - 导航到策略设置
    router.push('/admin/auto-judge')
  }
}

const getTime = () => dayjs().format('HH:mm')

const sendMessage = async () => {
  const text = inputText.value.trim()
  if (!text || isLoading.value) return

  messages.value.push({ role: 'user', content: text, time: getTime() })
  inputText.value = ''
  if (inputRef.value) inputRef.value.style.height = 'auto'
  scrollToBottom()

  isLoading.value = true
  try {
    const endpoint = props.mode === 'admin' ? '/api/ai/admin/chat' : '/api/ai/user/chat'
    // 携带最近10条历史消息作为上下文
    const recentMessages = messages.value.slice(-11, -1).map(m => ({
      role: m.role === 'ai' ? 'assistant' : 'user',
      content: m.content
    }))
    const res = await axios.post(endpoint, { message: text, history: recentMessages })
    if (res.data.success) {
      const responseText = res.data.response
      const actions = extractActions(responseText)
      messages.value.push({
        role: 'ai',
        content: responseText,
        time: getTime(),
        actions
      })
    } else {
      messages.value.push({ role: 'ai', content: res.data.message || '请求失败', time: getTime(), actions: [] })
    }
  } catch (err) {
    messages.value.push({
      role: 'ai',
      content: '网络异常，请稍后重试',
      time: getTime(),
      actions: []
    })
  } finally {
    isLoading.value = false
    scrollToBottom()
  }
}

/**
 * 发送专用接口请求（不走通用chat）
 */
const sendSpecialRequest = async (endpoint, data = {}) => {
  isLoading.value = true
  try {
    const res = await axios.post(endpoint, data)
    if (res.data.success) {
      const responseText = res.data.response
      const actions = extractActions(responseText)
      messages.value.push({
        role: 'ai',
        content: responseText,
        time: getTime(),
        actions
      })
    } else {
      messages.value.push({ role: 'ai', content: res.data.message || '请求失败', time: getTime(), actions: [] })
    }
  } catch (err) {
    messages.value.push({
      role: 'ai',
      content: '网络异常，请稍后重试',
      time: getTime(),
      actions: []
    })
  } finally {
    isLoading.value = false
    scrollToBottom()
  }
}

const quickAction = (action) => {
  const actionMap = {
    // 用户端
    flight_evaluate: null, // 特殊处理，调用专用接口
    flight_plan: null, // 特殊处理
    weather: '请帮我查询当前天气情况，判断是否适合无人机飞行？',
    policy: '请帮我介绍一下无人机飞行管理的相关政策法规，特别是关于适飞空域和申报流程的规定。',
    quick_plan: null, // 特殊处理
    // 管理员端
    analyze_task: '请帮我分析当前待审批的飞行任务，获取待审批数据，给出基于策略和ML风险评估的审批建议。',
    analyze_aircraft: '请帮我审核当前待审批的飞行器申请，自动核验资质，对异常情况做相似度比对分析。',
    conflict: '请获取实时飞行位置和天气数据，分析当前空域冲突风险，预测未来5-15分钟的潜在冲突，并给出具体数值的最优解脱建议。',
    capacity: '请基于实时网格密度和历史数据，分析并发容量的合理性，给出动态调整max_concurrent_tasks和并发半径的具体参数建议。',
    warning_analysis: '请获取当前活跃预警数据，分析预警趋势和风险模式，给出管理建议。'
  }

  if (action === 'flight_evaluate') {
    // 用户端飞行条件评估 - 调用专用接口
    messages.value.push({
      role: 'user',
      content: '请帮我综合评估当前是否适合飞行',
      time: getTime()
    })
    scrollToBottom()
    nextTick(() => {
      sendSpecialRequest('/api/ai/user/evaluate-flight')
    })
    return
  }

  if (action === 'flight_plan') {
    messages.value.push({
      role: 'user',
      content: '我想咨询飞行计划安排，请推荐合适的飞行参数',
      time: getTime()
    })
    scrollToBottom()
    nextTick(() => {
      sendSpecialRequest('/api/ai/user/consult-plan', { requirement: '通用飞行计划咨询' })
    })
    return
  }

  if (action === 'quick_plan') {
    // 一键创建飞行计划 - 直接请求AI推荐并跳转
    messages.value.push({
      role: 'user',
      content: '请帮我一键创建飞行计划，推荐最佳参数',
      time: getTime()
    })
    scrollToBottom()
    nextTick(() => {
      sendSpecialRequest('/api/ai/user/consult-plan', { requirement: '请为我推荐一个飞行计划，并给出可以一键创建的跳转链接，包含推荐的飞行高度、时间和任务名称' })
    })
    return
  }

  inputText.value = actionMap[action] || ''
  if (isOpen.value && inputRef.value) {
    inputRef.value.focus()
    nextTick(() => {
      sendMessage()
    })
  } else {
    toggleChat()
    nextTick(() => {
      sendMessage()
    })
  }
}

const clearMessages = () => {
  messages.value = []
}

// 拖拽功能
const position = ref({ x: window.innerWidth - 80, y: window.innerHeight - 80 })
const isDragging = ref(false)
const dragOffset = ref({ x: 0, y: 0 })
const dragStartPosition = ref({ x: 0, y: 0 })
const hasMoved = ref(false)

const startDrag = (e) => {
  // 记录初始位置
  dragStartPosition.value = { x: e.clientX, y: e.clientY }
  hasMoved.value = false
  
  // 开始拖拽整个AI助手组件
  isDragging.value = true
  dragOffset.value = {
    x: e.clientX - position.value.x,
    y: e.clientY - position.value.y
  }
  document.addEventListener('mousemove', onDrag)
  document.addEventListener('mouseup', stopDrag)
}

const onDrag = (e) => {
  if (!isDragging.value) return
  
  // 检查是否移动超过5像素,才认为是拖拽
  const deltaX = Math.abs(e.clientX - dragStartPosition.value.x)
  const deltaY = Math.abs(e.clientY - dragStartPosition.value.y)
  
  if (deltaX > 5 || deltaY > 5) {
    hasMoved.value = true
  }
  
  // 只有移动了才更新位置
  if (hasMoved.value) {
    position.value = {
      x: e.clientX - dragOffset.value.x,
      y: e.clientY - dragOffset.value.y
    }
  }
}

const stopDrag = () => {
  isDragging.value = false
  // 不要立即重置 hasMoved，让点击事件有机会检查它
  document.removeEventListener('mousemove', onDrag)
  document.removeEventListener('mouseup', stopDrag)
}

// 处理FAB按钮点击,如果拖拽了就不触发
const handleFabClick = () => {
  // 如果拖拽过,就不执行点击事件
  if (hasMoved.value) {
    hasMoved.value = false
    return
  }
  toggleChat()
}
</script>

<style scoped>
.ai-assistant {
  position: fixed;
  z-index: 99999;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}

.ai-assistant.admin-mode {
  /* 管理员模式不需要特殊样式 */
}

/* FAB 按钮 */
.ai-fab {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: linear-gradient(135deg, #00d4ff, #0088cc);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: grab;
  box-shadow: 0 4px 20px rgba(0, 136, 204, 0.4);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  pointer-events: auto; /* 确保FAB按钮可以点击 */
}

.ai-fab.dragging {
  cursor: grabbing;
  transform: scale(1.05);
  box-shadow: 0 8px 32px rgba(0, 136, 204, 0.6);
}

.ai-fab:hover {
  transform: scale(1.1);
  box-shadow: 0 6px 28px rgba(0, 136, 204, 0.5);
}

.ai-fab.active {
  background: linear-gradient(135deg, #ff6b6b, #ee5a24);
  box-shadow: 0 4px 20px rgba(238, 90, 36, 0.4);
}

.fab-icon {
  width: 28px;
  height: 28px;
  transition: transform 0.3s;
}

.fab-icon.close {
  width: 24px;
  height: 24px;
}

.fab-pulse {
  position: absolute;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  background: linear-gradient(135deg, #00d4ff, #0088cc);
  animation: fabPulse 2s ease-out infinite;
  z-index: -1;
}

@keyframes fabPulse {
  0% { transform: scale(1); opacity: 0.6; }
  100% { transform: scale(2); opacity: 0; }
}

/* 聊天窗口 */
.ai-chat-window {
  position: absolute;
  bottom: 72px;
  right: 0;
  width: 420px;
  height: 600px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 12px 48px rgba(0, 0, 0, 0.15), 0 0 0 1px rgba(0, 0, 0, 0.05);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.admin-mode .ai-chat-window {
  background: #001529;
  box-shadow: 0 12px 48px rgba(0, 21, 41, 0.3), 0 0 0 1px rgba(0, 200, 255, 0.2);
}

/* 头部 */
.chat-header {
  padding: 16px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(135deg, #00d4ff, #0088cc);
  color: #fff;
}

.admin-mode .chat-header {
  background: linear-gradient(135deg, rgba(0, 200, 255, 0.15), rgba(0, 100, 200, 0.1));
  border-bottom: 1px solid rgba(0, 200, 255, 0.2);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.ai-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
}

.ai-avatar svg {
  width: 22px;
  height: 22px;
}

.header-info {
  display: flex;
  flex-direction: column;
}

.header-title {
  font-size: 15px;
  font-weight: 600;
}

.header-status {
  font-size: 12px;
  opacity: 0.8;
}

.header-status.loading {
  opacity: 0.6;
}

.header-clear {
  background: none;
  border: none;
  color: rgba(255, 255, 255, 0.7);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: all 0.2s;
  pointer-events: auto;
}

.header-clear:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.15);
}

.header-clear svg {
  width: 18px;
  height: 18px;
}

/* 消息区域 */
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.admin-mode .chat-messages {
  background: rgba(0, 10, 25, 0.6);
}

.chat-messages::-webkit-scrollbar {
  width: 4px;
}

.chat-messages::-webkit-scrollbar-thumb {
  background: rgba(0, 0, 0, 0.15);
  border-radius: 2px;
}

.admin-mode .chat-messages::-webkit-scrollbar-thumb {
  background: rgba(0, 200, 255, 0.3);
}

/* 消息 */
.message {
  display: flex;
  gap: 10px;
  max-width: 90%;
  min-width: 0;
  animation: msgIn 0.3s ease-out;
}

.user-message {
  flex-direction: row-reverse;
  align-self: flex-end;
}

@keyframes msgIn {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}

.message-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  flex-shrink: 0;
}

.message-avatar.ai {
  background: linear-gradient(135deg, #00d4ff, #0088cc);
  color: #fff;
}

.message-avatar.ai svg {
  width: 18px;
  height: 18px;
}

.message-avatar.user {
  background: #f0f0f0;
  color: #666;
}

.admin-mode .message-avatar.user {
  background: rgba(0, 200, 255, 0.15);
  color: #69b1ff;
}

.message-content {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
  overflow: hidden;
}

.message-text {
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 13.5px;
  line-height: 1.6;
  word-break: break-word;
  overflow-wrap: break-word;
  overflow: hidden;
}

.message-text :deep(h2), .message-text :deep(h3), .message-text :deep(h4) {
  margin: 8px 0 4px;
  font-size: 14px;
}

.message-text :deep(li) {
  margin: 2px 0;
}

.ai-message .message-text {
  background: #f5f7fa;
  color: #333;
  border-top-left-radius: 4px;
}

.admin-mode .ai-message .message-text {
  background: rgba(0, 200, 255, 0.08);
  color: #cceeff;
  border: 1px solid rgba(0, 200, 255, 0.15);
}

.user-message .message-text {
  background: linear-gradient(135deg, #00d4ff, #0088cc);
  color: #fff;
  border-top-right-radius: 4px;
}

/* AI操作卡片 */
.message-text :deep(.ai-action-card) {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  margin: 8px 0;
  background: linear-gradient(135deg, rgba(0, 212, 255, 0.1), rgba(0, 136, 204, 0.1));
  border: 1px solid rgba(0, 136, 204, 0.3);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.admin-mode .message-text :deep(.ai-action-card) {
  background: rgba(0, 200, 255, 0.15);
  border-color: rgba(0, 200, 255, 0.3);
}

.message-text :deep(.ai-action-card):hover {
  background: linear-gradient(135deg, rgba(0, 212, 255, 0.2), rgba(0, 136, 204, 0.2));
  transform: translateY(-1px);
}

.message-text :deep(.action-card-icon) {
  font-size: 18px;
}

.message-text :deep(.action-card-text) {
  font-size: 13px;
  color: #0088cc;
  font-weight: 500;
}

.admin-mode .message-text :deep(.action-card-text) {
  color: #00cfff;
}

/* 操作按钮 */
.message-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 4px;
}

.action-btn {
  padding: 6px 14px;
  border-radius: 8px;
  border: 1px solid rgba(0, 136, 204, 0.4);
  background: linear-gradient(135deg, rgba(0, 212, 255, 0.1), rgba(0, 136, 204, 0.05));
  color: #0088cc;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.action-btn:hover {
  background: linear-gradient(135deg, rgba(0, 212, 255, 0.2), rgba(0, 136, 204, 0.15));
  border-color: #0088cc;
  transform: translateY(-1px);
}

.admin-mode .action-btn {
  border-color: rgba(0, 200, 255, 0.4);
  background: rgba(0, 200, 255, 0.1);
  color: #00cfff;
}

.admin-mode .action-btn:hover {
  background: rgba(0, 200, 255, 0.2);
  border-color: #00cfff;
}

.message-time {
  font-size: 11px;
  color: #999;
  padding: 0 4px;
}

.admin-mode .message-time {
  color: rgba(255, 255, 255, 0.3);
}

.user-message .message-time {
  text-align: right;
}

/* 打字动画 */
.typing-indicator {
  display: flex;
  gap: 4px;
  padding: 12px 16px;
  background: #f5f7fa;
  border-radius: 12px;
  border-top-left-radius: 4px;
}

.admin-mode .typing-indicator {
  background: rgba(0, 200, 255, 0.08);
  border: 1px solid rgba(0, 200, 255, 0.15);
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #0088cc;
  animation: typing 1.4s infinite;
}

.typing-indicator span:nth-child(2) { animation-delay: 0.2s; }
.typing-indicator span:nth-child(3) { animation-delay: 0.4s; }

@keyframes typing {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.4; }
  30% { transform: translateY(-6px); opacity: 1; }
}

.typing-hint {
  font-size: 11px;
  color: #999;
  margin-top: 4px;
  padding: 0 4px;
}

.admin-mode .typing-hint {
  color: rgba(0, 200, 255, 0.4);
}

/* 快捷操作 */
.quick-actions {
  padding: 8px 12px;
  display: flex;
  gap: 6px;
  overflow-x: auto;
  border-top: 1px solid #f0f0f0;
}

.admin-mode .quick-actions {
  border-top-color: rgba(0, 200, 255, 0.1);
}

.quick-btn {
  flex-shrink: 0;
  padding: 6px 12px;
  border-radius: 16px;
  border: 1px solid #e0e0e0;
  background: #fff;
  color: #666;
  font-size: 12px;
  cursor: pointer;
  white-space: nowrap;
  display: flex;
  align-items: center;
  gap: 4px;
  transition: all 0.2s;
}

.quick-btn svg {
  width: 14px;
  height: 14px;
}

.quick-btn:hover {
  border-color: #0088cc;
  color: #0088cc;
  background: rgba(0, 136, 204, 0.05);
}

.admin-mode .quick-btn {
  border-color: rgba(0, 200, 255, 0.2);
  background: rgba(0, 200, 255, 0.05);
  color: #69b1ff;
}

.admin-mode .quick-btn:hover {
  border-color: #00cfff;
  color: #00cfff;
  background: rgba(0, 200, 255, 0.15);
}

/* 输入区域 */
.chat-input-area {
  padding: 12px 16px;
  border-top: 1px solid #f0f0f0;
  background: #fff;
}

.admin-mode .chat-input-area {
  border-top-color: rgba(0, 200, 255, 0.1);
  background: rgba(0, 10, 25, 0.3);
}

.input-wrapper {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #f5f7fa;
  border-radius: 12px;
  padding: 4px 4px 4px 14px;
  border: 1px solid #e8e8e8;
  transition: border-color 0.2s;
}

.input-wrapper:focus-within {
  border-color: #0088cc;
}

.admin-mode .input-wrapper {
  background: rgba(0, 10, 25, 0.6);
  border-color: rgba(0, 200, 255, 0.2);
}

.admin-mode .input-wrapper:focus-within {
  border-color: #00cfff;
}

.input-wrapper textarea {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14px;
  line-height: 1.5;
  resize: none;
  max-height: 120px;
  color: #333;
}

.admin-mode .input-wrapper textarea {
  color: #fff;
}

.input-wrapper textarea::placeholder {
  color: #bbb;
}

.admin-mode .input-wrapper textarea::placeholder {
  color: rgba(255, 255, 255, 0.3);
}

.send-btn {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  border: none;
  background: linear-gradient(135deg, #00d4ff, #0088cc);
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: all 0.2s;
}

.send-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.send-btn:not(:disabled):hover {
  transform: scale(1.05);
  box-shadow: 0 2px 8px rgba(0, 136, 204, 0.4);
}

.send-btn svg {
  width: 18px;
  height: 18px;
}

/* 动画 */
.chat-slide-enter-active,
.chat-slide-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.chat-slide-enter-from,
.chat-slide-leave-to {
  opacity: 0;
  transform: translateY(16px) scale(0.95);
}

/* 响应式 */
@media (max-width: 480px) {
  .ai-chat-window {
    width: calc(100vw - 32px);
    height: calc(100vh - 160px);
    right: -4px;
  }
}
</style>

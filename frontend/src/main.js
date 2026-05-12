import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus, { ElMessage } from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'
import { useUserStore } from '@/stores/auth'
import '@/assets/styles/admin-theme.css' // 引入管理员科技感主题


const app = createApp(App)
const pinia = createPinia()
const userStore = useUserStore(pinia)
let isHandlingUnauthorized = false

userStore.restoreAuth()

const originalFetch = window.fetch.bind(window)
window.fetch = async (input, init = {}) => {
  const requestUrl = typeof input === 'string' ? input : input?.url || ''
  const isApiRequest = requestUrl.startsWith('/api') || requestUrl.includes('/api/')
  let nextInput = input
  let nextInit = init

  if (isApiRequest) {
    const token = userStore.token || localStorage.getItem('token') || sessionStorage.getItem('token')
    if (token) {
      if (typeof Request !== 'undefined' && input instanceof Request) {
        const headers = new Headers(input.headers || {})
        if (!headers.has('Authorization')) {
          headers.set('Authorization', `Bearer ${token}`)
        }
        nextInput = new Request(input, { headers })
      } else {
        const headers = new Headers(init?.headers || {})
        if (!headers.has('Authorization')) {
          headers.set('Authorization', `Bearer ${token}`)
        }
        nextInit = { ...init, headers }
      }
    }
  }

  const response = await originalFetch(nextInput, nextInit)

  if (isApiRequest && response.status === 401 && !isHandlingUnauthorized) {
    isHandlingUnauthorized = true
    userStore.logout()
    if (router.currentRoute.value.path !== '/login') {
      ElMessage.warning('登录已过期，请重新登录')
      router.replace('/login')
    }
    window.setTimeout(() => {
      isHandlingUnauthorized = false
    }, 800)
  }

  return response
}

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
    app.component(key, component)
}

app.use(pinia)
app.use(router)
app.use(ElementPlus, { locale: zhCn })
app.mount('#app')


// 全局按钮样式修复 - 解决蓝色背景遮挡问题
const style = document.createElement('style')
style.textContent = `
  /* 修复所有按钮的蓝色背景问题 */
  .el-button--primary:not(.is-plain):not(.is-text):not(.is-link) {
    background-color: #409eff !important;
    border-color: #409eff !important;
    color: #ffffff !important;
  }

  .el-button--primary:not(.is-plain):not(.is-text):not(.is-link):hover {
    background-color: #66b1ff !important;
    border-color: #66b1ff !important;
    color: #ffffff !important;
  }

  /* 修复 link 类型按钮 */
  .el-button--primary.is-link,
  .el-button--primary.is-link:hover {
    background-color: transparent !important;
    border-color: transparent !important;
    color: #409eff !important;
  }

  .el-button--primary.is-link:hover {
    background-color: rgba(64, 158, 255, 0.1) !important;
  }

  .el-button--danger.is-link,
  .el-button--danger.is-link:hover {
    background-color: transparent !important;
    border-color: transparent !important;
    color: #f56c6c !important;
  }

  .el-button--danger.is-link:hover {
    background-color: rgba(245, 108, 108, 0.1) !important;
  }

  /* 修复 el-descriptions label 样式问题 */
  .el-descriptions__label {
    background-color: transparent !important;
    color: #606266 !important;
    font-weight: 500 !important;
    position: relative !important;
    z-index: 1 !important;
    display: block !important;
  }

  .el-descriptions__content {
    color: #303133 !important;
    position: relative !important;
    z-index: 2 !important;
    display: block !important;
  }

  .el-descriptions__body .el-descriptions__table .el-descriptions__cell {
    padding: 12px 16px !important;
  }

  .el-descriptions--border .el-descriptions__cell {
    border: 1px solid #ebeef5 !important;
  }

  .el-descriptions__label.is-bordered-label {
    background-color: #fafafa !important;
    color: #606266 !important;
  }

  /* 确保内容不被标签覆盖 */
  .el-descriptions-item {
    position: relative !important;
  }

  .el-descriptions-item__label {
    position: relative !important;
    z-index: 1 !important;
  }

  .el-descriptions-item__content {
    position: relative !important;
    z-index: 2 !important;
  }
`
document.head.appendChild(style)

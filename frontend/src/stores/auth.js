import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import axios from 'axios'

export const useUserStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || sessionStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || sessionStorage.getItem('userInfo') || 'null'))


  const login = async (credentials, rememberMe = false) => {
    const res = await axios.post('/api/auth/login', credentials)
    if (res.data.code === 200) {
      token.value = res.data.data.token
      userInfo.value = res.data.data.userInfo

      // 记住我：持久化到localStorage
      localStorage.setItem('token', token.value)
      localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
      localStorage.setItem('rememberMe', rememberMe.toString())

      // 确保axios默认请求头被正确设置
      if (!axios.defaults.headers.common) {
        axios.defaults.headers.common = {}
      }
      axios.defaults.headers.common['Authorization'] = `Bearer ${token.value}`

      // 如果不记住我，使用sessionStorage
      if (!rememberMe) {
        sessionStorage.setItem('token', token.value)
        sessionStorage.setItem('userInfo', JSON.stringify(userInfo.value))
      }

      return true
    }
    throw new Error(res.data.message)
  }

  const logout = () => {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    localStorage.removeItem('rememberMe')
    sessionStorage.removeItem('token')
    sessionStorage.removeItem('userInfo')
    // 移除 axios 默认请求头中的 Authorization
    delete axios.defaults.headers.common['Authorization']
  }

  const userType = computed(() => userInfo.value?.userType || 1)

  // 恢复登录状态
  const restoreAuth = () => {
    const rememberMe = localStorage.getItem('rememberMe') === 'true'

    if (rememberMe) {
      // 记住我：从localStorage恢复
      token.value = localStorage.getItem('token') || ''
      userInfo.value = JSON.parse(localStorage.getItem('userInfo') || 'null')
    } else {
      // 不记住：从sessionStorage恢复
      token.value = sessionStorage.getItem('token') || ''
      userInfo.value = JSON.parse(sessionStorage.getItem('userInfo') || 'null')
    }

    // 设置axios请求头
    if (token.value) {
      if (!axios.defaults.headers.common) {
        axios.defaults.headers.common = {}
      }
      axios.defaults.headers.common['Authorization'] = `Bearer ${token.value}`
    }
  }

  return { token, userInfo, userType, login, logout, restoreAuth }
})

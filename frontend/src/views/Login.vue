<template>
  <div class="login-wrapper">
    <!-- 左侧品牌区域 -->
    <div class="brand-section">
      <div class="brand-content">
        <div class="logo-container">
          <div class="logo-icon">
            <el-icon :size="28" color="#fff"><Promotion /></el-icon>
          </div>
          <span class="brand-name">CityUAV</span>
        </div>
        <div class="brand-text">
          <h1>数字化协同调度</h1>
          <h2>全流程智能化管理</h2>
          <p>低空飞行器数字孪生协同调度平台</p>
        </div>
      </div>
      <div class="brand-bg-pattern"></div>
    </div>

    <!-- 右侧表单区域 -->
    <div class="form-section">
      <div class="form-container">
        <!-- 登录类型切换 -->
        <div class="login-type-tabs">
          <div
            class="tab-item"
            :class="{ active: loginType === 'user' }"
            @click="loginType = 'user'"
          >
            <el-icon><User /></el-icon>
            普通用户
          </div>
          <div
            class="tab-item"
            :class="{ active: loginType === 'admin' }"
            @click="loginType = 'admin'"
          >
            <el-icon><Lock /></el-icon>
            管理员
          </div>
        </div>

        <div class="form-header">
          <h3>{{ loginType === 'admin' ? '管理员登录' : '欢迎登录' }}</h3>
          <p>{{ loginType === 'admin' ? '请输入管理员账号信息以访问后台管理' : '请输入您的账号信息以继续' }}</p>
        </div>

        <el-form 
          :model="form" 
          :rules="rules" 
          ref="formRef" 
          @submit.prevent="handleLogin" 
          class="login-form"
          size="large"
        >
          <el-form-item prop="username">
            <el-input 
              v-model="form.username" 
              placeholder="用户名" 
              :prefix-icon="User"
              class="minimal-input"
            />
          </el-form-item>
          
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="密码"
              :prefix-icon="Lock"
              show-password
              class="minimal-input"
              @keyup.enter="handleLogin"
            />
          </el-form-item>

          <div class="form-options">
            <el-checkbox v-model="rememberMe" class="minimal-checkbox">记住我</el-checkbox>
            <a href="#" class="forgot-link">忘记密码?</a>
          </div>

          <el-button 
            type="primary" 
            class="submit-btn" 
            :loading="loading" 
            @click="handleLogin"
          >
            登 录
          </el-button>
        </el-form>

        <div class="form-footer">
          <span>还没有账号?</span>
          <router-link :to="`/register?type=${loginType}`" class="register-link">立即注册</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/auth'
import { ElMessage } from 'element-plus'
import { User, Lock, Promotion } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()

// 页面加载时恢复登录状态
onMounted(() => {
  userStore.restoreAuth()
})

const formRef = ref()
const loading = ref(false)
const rememberMe = ref(false)
const loginType = ref('user') // 'user' 或 'admin'
const form = ref({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const handleLogin = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  loading.value = true
  try {
    await userStore.login(form.value, rememberMe.value)

    // 验证用户类型与登录入口是否匹配
    const userType = userStore.userInfo?.userType
    const isAdmin = userType === 3

    if (loginType.value === 'user' && isAdmin) {
      // 普通用户登录入口，但账号是管理员
      await userStore.logout()
      ElMessage.error('检测到管理员账号，请使用"管理员"登录入口登录')
      return
    }

    if (loginType.value === 'admin' && !isAdmin) {
      // 管理员登录入口，但账号不是管理员
      await userStore.logout()
      ElMessage.error('检测到普通用户账号，请使用"普通用户"登录入口登录')
      return
    }

    ElMessage.success('登录成功')

    // 登录后跳转到对应首页
    if (isAdmin) {
      router.push('/admin/monitor')
    } else {
      router.push('/')
    }
  } catch (error) {
    console.error('登录失败:', error)
    ElMessage.error('用户名或密码错误')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrapper {
  display: flex;
  width: 100%;
  height: 100vh;
  background-color: #fff;
  overflow: hidden;
}

/* 左侧品牌区 */
.brand-section {
  flex: 0.45;
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 60px;
  color: #fff;
  overflow: hidden;
}

.brand-bg-pattern {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-image: radial-gradient(circle at 20% 150%, rgba(59, 130, 246, 0.15) 0%, transparent 50%),
                    radial-gradient(circle at 80% -50%, rgba(59, 130, 246, 0.15) 0%, transparent 50%);
  z-index: 0;
}

.brand-content {
  position: relative;
  z-index: 1;
}

.logo-container {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 48px;
}

.logo-icon {
  width: 48px;
  height: 48px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  backdrop-filter: blur(4px);
}

.brand-name {
  font-size: 24px;
  font-weight: 700;
  letter-spacing: 1px;
}

.brand-text h1 {
  font-size: 42px;
  font-weight: 700;
  margin: 0 0 12px 0;
  line-height: 1.2;
}

.brand-text h2 {
  font-size: 32px;
  font-weight: 400;
  margin: 0 0 24px 0;
  opacity: 0.9;
}

.brand-text p {
  font-size: 16px;
  opacity: 0.6;
  max-width: 400px;
  line-height: 1.6;
}

/* 右侧表单区 */
.form-section {
  flex: 0.55;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #ffffff;
}

.form-container {
  width: 100%;
  max-width: 420px;
  padding: 40px;
}

/* 登录类型切换标签 */
.login-type-tabs {
  display: flex;
  background-color: #f1f5f9;
  border-radius: 12px;
  padding: 6px;
  margin-bottom: 32px;
}

.tab-item {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px 24px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  color: #64748b;
  transition: all 0.3s;
}

.tab-item:hover {
  color: #0f172a;
}

.tab-item.active {
  background-color: #fff;
  color: #0f172a;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.tab-item .el-icon {
  font-size: 18px;
}

.form-header {
  margin-bottom: 40px;
}

.form-header h3 {
  font-size: 28px;
  font-weight: 600;
  color: #0f172a;
  margin: 0 0 8px 0;
}

.form-header p {
  color: #64748b;
  font-size: 14px;
}

/* 极简表单样式覆盖 */
.login-form :deep(.el-input__wrapper) {
  box-shadow: none !important;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px 16px;
  transition: all 0.3s;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  border-color: #3b82f6;
  background-color: #fff;
}

.login-form :deep(.el-input__inner) {
  height: 24px;
  color: #0f172a;
}

.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 32px;
}

.forgot-link {
  color: #3b82f6;
  font-size: 14px;
  text-decoration: none;
}

.submit-btn {
  width: 100%;
  height: 50px;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 500;
  background-color: #0f172a;
  border-color: #0f172a;
  transition: all 0.3s;
}

.submit-btn:hover {
  background-color: #1e293b;
  border-color: #1e293b;
  transform: translateY(-1px);
}

.form-footer {
  margin-top: 24px;
  text-align: center;
  font-size: 14px;
  color: #64748b;
}

.register-link {
  color: #3b82f6;
  text-decoration: none;
  font-weight: 600;
  margin-left: 8px;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .login-wrapper {
    flex-direction: column;
  }

  .brand-section {
    flex: 0 0 160px;
    padding: 30px;
    align-items: center;
    text-align: center;
  }

  .logo-container {
    margin-bottom: 16px;
  }

  .brand-text h1 {
    font-size: 24px;
    margin-bottom: 4px;
  }
  
  .brand-text h2 {
    font-size: 18px;
    margin-bottom: 8px;
  }

  .brand-text p {
    display: none;
  }

  .form-section {
    flex: 1;
    align-items: flex-start;
    padding-top: 40px;
  }
}
</style>

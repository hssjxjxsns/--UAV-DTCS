<template>
  <div class="register-wrapper">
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
        <div class="form-header">
          <h3>{{ registerType === 'admin' ? '管理员注册' : '创建账号' }}</h3>
          <p>{{ registerType === 'admin' ? '请填写管理员注册信息' : '请填写注册信息以开始使用' }}</p>
        </div>

        <el-form 
          :model="form" 
          :rules="rules" 
          ref="formRef" 
          @submit.prevent="handleRegister" 
          class="register-form"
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
            />
          </el-form-item>

          <el-form-item prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              placeholder="确认密码"
              :prefix-icon="Lock"
              show-password
              class="minimal-input"
            />
          </el-form-item>

          <el-form-item prop="realName">
            <el-input 
              v-model="form.realName" 
              placeholder="真实姓名" 
              :prefix-icon="User"
              class="minimal-input"
            />
          </el-form-item>

          <el-form-item prop="email">
            <el-input
              v-model="form.email"
              placeholder="邮箱"
              :prefix-icon="Message"
              class="minimal-input"
            />
          </el-form-item>

          <el-form-item prop="phone">
            <el-input
              v-model="form.phone"
              placeholder="手机号"
              :prefix-icon="Phone"
              class="minimal-input"
            />
          </el-form-item>

          <!-- 管理员注册码 -->
          <el-form-item prop="adminCode" v-if="registerType === 'admin'">
            <el-input
              v-model="form.adminCode"
              type="password"
              placeholder="管理员注册码"
              :prefix-icon="Lock"
              show-password
              class="minimal-input"
            />
          </el-form-item>

          <el-button 
            type="primary" 
            class="submit-btn" 
            :loading="loading" 
            @click="handleRegister"
          >
            注 册
          </el-button>
        </el-form>

        <div class="form-footer">
          <span>已有账号?</span>
          <router-link to="/login" class="login-link">立即登录</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { authApi } from '@/api'
import { ElMessage } from 'element-plus'
import { User, Lock, Promotion, Message, Phone } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()

const formRef = ref()
const loading = ref(false)
const registerType = ref('user') // 'user' 或 'admin'

onMounted(() => {
  // 从路由参数获取注册类型
  const type = route.query.type
  if (type === 'admin') {
    registerType.value = 'admin'
  } else {
    registerType.value = 'user'
  }
})

const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  email: '',
  phone: '',
  adminCode: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  adminCode: [
    { required: true, message: '请输入管理员注册码', trigger: 'blur' }
  ]
}

const handleRegister = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  loading.value = true
  try {
    const registerData = {
      username: form.username,
      password: form.password,
      realName: form.realName,
      email: form.email,
      phone: form.phone,
      userType: registerType.value === 'admin' ? 3 : 1
    }

    if (registerType.value === 'admin') {
      registerData.adminCode = form.adminCode
    }

    await authApi.register(registerData)
    ElMessage.success('注册成功')
    router.push('/login')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-wrapper {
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
.register-form :deep(.el-input__wrapper) {
  box-shadow: none !important;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px 16px;
  transition: all 0.3s;
}

.register-form :deep(.el-input__wrapper.is-focus) {
  border-color: #3b82f6;
  background-color: #fff;
}

.register-form :deep(.el-input__inner) {
  height: 24px;
  color: #0f172a;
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

.login-link {
  color: #3b82f6;
  text-decoration: none;
  font-weight: 600;
  margin-left: 8px;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .register-wrapper {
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

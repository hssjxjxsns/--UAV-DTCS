<template>
  <div class="admin-profile-container admin-mode">
    <div class="page-header">
      <div class="left">
        <h2 class="page-title">个人中心</h2>
        <p class="page-subtitle">管理您的个人资料及账户安全</p>
      </div>
      <div class="right">
        <el-tag type="success" effect="dark" round>工作人员</el-tag>
      </div>
    </div>

    <el-row :gutter="24">
      <el-col :span="8">
        <el-card class="profile-card" :body-style="{ padding: '26px 20px', textAlign: 'center' }">
          <el-upload
            class="avatar-uploader"
            action="#"
            :show-file-list="false"
            :before-upload="beforeAvatarUpload"
            :http-request="handleAvatarUpload"
          >
            <el-avatar :size="96" :src="form.avatar" class="avatar">
              {{ (form.username || 'A').slice(0, 1).toUpperCase() }}
            </el-avatar>
          </el-upload>
          <div class="name">{{ form.realName || '-' }}</div>
          <div class="username">@{{ form.username || '-' }}</div>

          <div class="meta">
            <div class="meta-row">
              <span class="label">省份</span>
              <span class="value">{{ form.province || '未设置' }}</span>
            </div>
            <div class="meta-row">
              <span class="label">邮箱</span>
              <span class="value">{{ form.email || '未设置' }}</span>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="16">
        <el-card class="form-card">
          <el-tabs v-model="activeTab">
            <el-tab-pane label="基本资料" name="info">
              <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="profile-form" style="margin-top: 20px">
                <el-row :gutter="20">
                  <el-col :span="12">
                    <el-form-item label="用户名" prop="username">
                      <el-input v-model="form.username" placeholder="请输入用户名" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="真实姓名">
                      <el-input v-model="form.realName" disabled />
                    </el-form-item>
                  </el-col>
                </el-row>

                <el-row :gutter="20">
                  <el-col :span="12">
                    <el-form-item label="手机号" prop="phone">
                      <el-input v-model="form.phone" placeholder="请输入手机号" maxlength="11" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="邮箱" prop="email">
                      <el-input v-model="form.email" placeholder="请输入邮箱" />
                    </el-form-item>
                  </el-col>
                </el-row>

                <el-form-item label="管辖省份" prop="province">
                  <el-select v-model="form.province" filterable placeholder="选择省份" style="width: 100%">
                    <el-option v-for="p in provinces" :key="p" :label="p" :value="p" />
                  </el-select>
                </el-form-item>

                <div class="actions">
                  <el-button type="primary" :loading="saving" @click="handleSave">保存修改</el-button>
                  <el-button :disabled="saving" @click="reload">重置</el-button>
                </div>
              </el-form>
            </el-tab-pane>

            <el-tab-pane label="账号安全" name="security">
              <el-form :model="passwordForm" label-width="100px" :rules="passwordRules" ref="passwordFormRef" class="profile-form" style="margin-top: 20px">
                <el-alert title="为了您的账号安全，请使用强密码（包含字母、数字和符号）" type="info" show-icon :closable="false" style="margin-bottom: 20px" />
                
                <el-form-item label="当前密码" prop="oldPassword">
                  <el-input v-model="passwordForm.oldPassword" type="password" placeholder="请输入当前密码" show-password />
                </el-form-item>

                <el-form-item label="新密码" prop="newPassword">
                  <el-input v-model="passwordForm.newPassword" type="password" placeholder="请输入新密码" show-password />
                </el-form-item>

                <el-form-item label="确认密码" prop="confirmPassword">
                  <el-input v-model="passwordForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
                </el-form-item>

                <div class="actions">
                  <el-button type="primary" @click="handleChangePassword" :loading="changingPassword">确认修改</el-button>
                </div>
              </el-form>
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/auth'

const userStore = useUserStore()
const saving = ref(false)
const changingPassword = ref(false)
const formRef = ref(null)
const passwordFormRef = ref(null)
const activeTab = ref('info')

const provinces = [
  '北京市', '天津市', '上海市', '重庆市',
  '河北省', '山西省', '辽宁省', '吉林省', '黑龙江省',
  '江苏省', '浙江省', '安徽省', '福建省', '江西省', '山东省',
  '河南省', '湖北省', '湖南省', '广东省', '海南省',
  '四川省', '贵州省', '云南省', '陕西省', '甘肃省', '青海省',
  '内蒙古自治区', '广西壮族自治区', '西藏自治区', '宁夏回族自治区', '新疆维吾尔自治区',
  '香港特别行政区', '澳门特别行政区', '台湾省'
]

const form = reactive({
  username: '',
  realName: '',
  phone: '',
  email: '',
  province: '',
  avatar: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  province: [{ required: true, message: '请选择管辖省份', trigger: 'change' }],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱', trigger: 'blur' }
  ]
}

const passwordRules = {
  oldPassword: [
    { required: true, message: '请输入当前密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

const reload = async () => {
  try {
    const token = localStorage.getItem('token')
    const res = await fetch('/api/user/info', { headers: { Authorization: `Bearer ${token}` } })
    const data = await res.json()
    if (data.code === 200) {
      const u = data.data || {}
      form.username = u.username || ''
      form.realName = u.realName || ''
      form.phone = u.phone || ''
      form.email = u.email || ''
      form.province = u.province || ''
      form.avatar = u.avatar || ''
      userStore.userInfo = u
      localStorage.setItem('userInfo', JSON.stringify(u))
    }
  } catch (e) {}
}

onMounted(reload)

const handleSave = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  saving.value = true
  try {
    const token = localStorage.getItem('token')
    const res = await fetch('/api/user/profile', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
      body: JSON.stringify({
        username: form.username,
        phone: form.phone,
        email: form.email,
        province: form.province,
        avatar: form.avatar
      })
    })
    const data = await res.json()
    if (data.code === 200) {
      ElMessage.success('保存成功')
      await reload()
    } else {
      ElMessage.error(data.message || '保存失败')
    }
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

const handleChangePassword = async () => {
  if (!passwordFormRef.value) return
  await passwordFormRef.value.validate(async (valid) => {
    if (valid) {
      changingPassword.value = true
      try {
        const token = localStorage.getItem('token')
        const res = await fetch('/api/auth/password', {
          method: 'PUT',
          headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
          body: JSON.stringify({
            oldPassword: passwordForm.oldPassword,
            newPassword: passwordForm.newPassword
          })
        })
        const data = await res.json()
        if (data.code === 200) {
          ElMessage.success('密码修改成功')
          passwordForm.oldPassword = ''
          passwordForm.newPassword = ''
          passwordForm.confirmPassword = ''
          passwordFormRef.value.resetFields()
        } else {
          ElMessage.error(data.message || '修改密码失败')
        }
      } catch (error) {
        ElMessage.error('修改密码失败')
      } finally {
        changingPassword.value = false
      }
    }
  })
}

const beforeAvatarUpload = (file) => {
  const isImage = file.type?.startsWith('image/')
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isImage) {
    ElMessage.error('上传头像图片只能是图片格式!')
  }
  if (!isLt2M) {
    ElMessage.error('上传头像图片大小不能超过 2MB!')
  }
  return isImage && isLt2M
}

const handleAvatarUpload = async (options) => {
  const formData = new FormData()
  formData.append('file', options.file)
  
  try {
    const token = localStorage.getItem('token')
    const res = await fetch('/api/upload', {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}` },
      body: formData
    })
    const data = await res.json()
    if (data.code === 200) {
      form.avatar = data.data
      ElMessage.success('头像上传成功')
    } else {
      ElMessage.error(data.message || '头像上传失败')
    }
  } catch (e) {
    ElMessage.error('上传失败')
  }
}
</script>

<style scoped>
.admin-profile-container {
  padding: 24px;
  min-height: 100%;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-title {
  font-size: 24px;
  font-weight: 600;
  color: #1f2937;
  margin: 0 0 4px 0;
}

.page-subtitle {
  color: #6b7280;
  font-size: 14px;
  margin: 0;
}

.profile-card {
  height: 100%;
  border-radius: 8px;
  border: 1px solid #e5e7eb;
}

.avatar-uploader {
  cursor: pointer;
  display: inline-block;
  position: relative;
  transition: all 0.3s;
}

.avatar-uploader:hover .avatar {
  opacity: 0.8;
}

.avatar-uploader:hover::after {
  content: '更换头像';
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  color: #fff;
  font-size: 14px;
  pointer-events: none;
}

.avatar {
  border: 4px solid #f3f4f6;
  background-color: #e5e7eb;
  color: #9ca3af;
  font-size: 32px;
}

.name {
  margin-top: 16px;
  font-size: 18px;
  font-weight: 600;
  color: #111827;
}

.username {
  color: #6b7280;
  margin-top: 4px;
  font-size: 14px;
}

.meta {
  margin-top: 24px;
  padding-top: 24px;
  border-top: 1px solid #e5e7eb;
}

.meta-row {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
  font-size: 14px;
}

.meta-row:last-child {
  margin-bottom: 0;
}

.label {
  color: #6b7280;
}

.value {
  color: #111827;
  font-weight: 500;
}

.form-card {
  height: 100%;
  border-radius: 8px;
  border: 1px solid #e5e7eb;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #111827;
}

.profile-form {
  max-width: 600px;
}

.actions {
  margin-top: 32px;
  display: flex;
  gap: 12px;
}

/* 适配暗色主题 */
:deep(.el-card__header) {
  border-bottom: 1px solid #f3f4f6;
  padding: 16px 20px;
}

:deep(.el-card__body) {
  padding: 20px;
}
</style>
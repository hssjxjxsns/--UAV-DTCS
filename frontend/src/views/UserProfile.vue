<template>
  <div class="user-profile-container">
    <div class="profile-sidebar">
      <div v-if="editing" class="user-avatar-large" style="cursor: pointer; position: relative;">
        <input type="file" ref="avatarInput" @change="handleDirectAvatarUpload" accept="image/*" style="display: none;" />
        <img v-if="basicForm.avatar" :src="basicForm.avatar" class="avatar-large-img" @click="$refs.avatarInput.click()" />
        <div v-else class="avatar-large-placeholder" @click="$refs.avatarInput.click()">
          {{ basicForm.realName?.charAt(0) || basicForm.username?.charAt(0) || 'U' }}
        </div>
        <div class="avatar-edit-hint" @click="$refs.avatarInput.click()">
          <el-icon><Edit /></el-icon>
        </div>
      </div>
      <div v-else class="user-avatar-large">
        <img v-if="basicForm.avatar" :src="basicForm.avatar" class="avatar-large-img" />
        <div v-else class="avatar-large-placeholder">
          {{ basicForm.realName?.charAt(0) || basicForm.username?.charAt(0) || 'U' }}
        </div>
      </div>
      <div class="user-name-large">
        {{ basicForm.realName || basicForm.username }}
      </div>
      <div class="user-username">
        @{{ basicForm.username }}
      </div>
      <div class="sidebar-divider"></div>
      <div class="sidebar-menu">
        <div class="menu-item" :class="{ active: activeTab === 'account' }" @click="activeTab = 'account'">
          <el-icon><User /></el-icon>
          <span>账户信息</span>
        </div>
        <div class="menu-item" :class="{ active: activeTab === 'verify' }" @click="activeTab = 'verify'">
          <el-icon><Postcard /></el-icon>
          <span>实名认证</span>
        </div>
      </div>
    </div>
    <div class="profile-content">
      <!-- 账户信息 -->
      <div class="content-section" v-show="activeTab === 'account'">
        <h3 class="section-title">
          基本信息
          <div class="section-actions">
            <el-button v-if="!editing" type="primary" size="small" @click="startEdit">编辑</el-button>
            <template v-else>
              <el-button type="primary" size="small" @click="saveBasic" :loading="submitting">保存</el-button>
              <el-button size="small" @click="cancelEdit">取消</el-button>
            </template>
          </div>
        </h3>
        <div class="info-grid">
          <div class="info-block">
            <span class="info-label">用户名</span>
            <el-input v-if="editing" v-model="basicForm.username" placeholder="请输入用户名" />
            <span v-else class="info-value">{{ basicForm.username }}</span>
          </div>
          <div class="info-block">
            <span class="info-label">邮箱</span>
            <el-input v-if="editing" v-model="basicForm.email" placeholder="请输入邮箱" />
            <span v-else class="info-value">{{ basicForm.email }}</span>
          </div>
          <div class="info-block">
            <span class="info-label">手机号</span>
            <el-input v-if="editing" v-model="basicForm.phone" placeholder="请输入手机号" maxlength="11" />
            <span v-else class="info-value">{{ maskPhone(basicForm.phone) }}</span>
          </div>
        </div>
      </div>

      <!-- 实名认证 -->
      <div class="content-section" v-show="activeTab === 'verify'">
        <h3 class="section-title">
          实名认证
        </h3>

        <!-- 未认证状态 - 显示认证表单 -->
        <div v-if="idCardVerified === 0 || verifyEditing" class="verify-form">
          <el-form :model="verifyForm" :rules="verifyRules" ref="verifyFormRef" label-width="100px">
            <el-form-item label="真实姓名" prop="realName">
              <el-input v-model="verifyForm.realName" placeholder="请输入真实姓名" />
            </el-form-item>
            <el-form-item label="身份证号" prop="idCard">
              <el-input v-model="verifyForm.idCard" placeholder="请输入18位身份证号" maxlength="18" />
            </el-form-item>

            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="身份证正面" prop="idCardFrontImg">
                  <el-upload
                    class="id-card-uploader-inline"
                    action="#"
                    :show-file-list="false"
                    :before-upload="beforeUpload"
                    :http-request="handleFrontUpload"
                  >
                    <img v-if="verifyForm.idCardFrontImg" :src="verifyForm.idCardFrontImg" class="id-card-img-inline" />
                    <div v-else class="upload-placeholder-inline">
                      <el-icon class="upload-icon"><Plus /></el-icon>
                      <span>上传人像面</span>
                    </div>
                  </el-upload>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="身份证背面" prop="idCardBackImg">
                  <el-upload
                    class="id-card-uploader-inline"
                    action="#"
                    :show-file-list="false"
                    :before-upload="beforeUpload"
                    :http-request="handleBackUpload"
                  >
                    <img v-if="verifyForm.idCardBackImg" :src="verifyForm.idCardBackImg" class="id-card-img-inline" />
                    <div v-else class="upload-placeholder-inline">
                      <el-icon class="upload-icon"><Plus /></el-icon>
                      <span>上传国徽面</span>
                    </div>
                  </el-upload>
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item>
              <el-button type="primary" @click="handleVerify" :loading="submitting">提交认证</el-button>
              <el-button v-if="verifyEditing" @click="verifyEditing = false">取消</el-button>
            </el-form-item>
          </el-form>
        </div>

        <!-- 已认证状态 - 显示认证信息 -->
        <div v-else class="verify-status-card verified">
          <div class="verify-icon">
            <el-icon :size="48" color="#67c23a">
              <Postcard />
            </el-icon>
          </div>
          <div class="verify-info">
            <div class="verify-status">已认证</div>
            <div class="verify-detail">{{ verifyForm.realName }}</div>
            <div class="verify-detail">{{ maskIdCard(verifyForm.idCard) }}</div>
          </div>
          <div class="verify-action">
            <el-button type="success" disabled>已认证</el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 基本资料编辑弹窗 -->
    <el-dialog v-model="basicDialogVisible" title="编辑基本资料" width="500px" destroy-on-close>
      <el-form :model="basicForm" :rules="basicRules" ref="basicFormRef" label-width="100px">
        <el-form-item label="头像">
          <el-upload
            class="avatar-uploader"
            :show-file-list="false"
            :before-upload="beforeAvatarUpload"
            :http-request="handleAvatarUpload"
            action="#"
          >
            <img v-if="basicForm.avatar" :src="basicForm.avatar" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="basicForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="basicForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="basicForm.phone" placeholder="请输入手机号" maxlength="11" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="basicDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleUpdateBasic" :loading="submitting">保存</el-button>
      </template>
    </el-dialog>

    <!-- 实名认证弹窗 -->
    <el-dialog v-model="verifyDialogVisible" title="实名认证" width="600px" destroy-on-close>
      <el-alert title="温馨提示：请上传清晰的身份证正反面照片，系统将自动识别信息" type="info" show-icon :closable="false" class="mb-20" />
      
      <el-form :model="verifyForm" :rules="verifyRules" ref="verifyFormRef" label-width="120px">
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="verifyForm.realName" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model="verifyForm.idCard" placeholder="请输入18位身份证号" maxlength="18" />
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="身份证正面" prop="idCardFrontImg">
              <el-upload
                class="id-card-uploader"
                action="#"
                :show-file-list="false"
                :before-upload="beforeUpload"
                :http-request="handleFrontUpload"
              >
                <img v-if="verifyForm.idCardFrontImg" :src="verifyForm.idCardFrontImg" class="id-card-img" />
                <div v-else class="upload-placeholder">
                  <el-icon class="upload-icon"><Plus /></el-icon>
                  <span>上传人像面</span>
                </div>
              </el-upload>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="身份证背面" prop="idCardBackImg">
              <el-upload
                class="id-card-uploader"
                action="#"
                :show-file-list="false"
                :before-upload="beforeUpload"
                :http-request="handleBackUpload"
              >
                <img v-if="verifyForm.idCardBackImg" :src="verifyForm.idCardBackImg" class="id-card-img" />
                <div v-else class="upload-placeholder">
                  <el-icon class="upload-icon"><Plus /></el-icon>
                  <span>上传国徽面</span>
                </div>
              </el-upload>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="verifyDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleVerify" :loading="submitting">提交认证</el-button>
      </template>
    </el-dialog>

    <!-- 图片预览弹窗 -->
    <el-dialog v-model="previewVisible" title="图片预览" width="600px" align-center>
      <img :src="previewUrl" style="width: 100%; border-radius: 4px;" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Postcard, User, Edit } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/auth'
const basicDialogVisible = ref(false)
const verifyDialogVisible = ref(false)
const submitting = ref(false)
const previewVisible = ref(false)
const previewUrl = ref('')
const basicFormRef = ref()
const verifyFormRef = ref()
const avatarInput = ref()

const userStore = useUserStore()

const activeTab = ref('account')
const editing = ref(false)
const verifyEditing = ref(false)
const originalBasicForm = ref({})

const idCardVerified = ref(0)

const basicForm = reactive({
  username: '',
  realName: '',
  phone: '',
  email: '',
  avatar: ''
})

const verifyForm = reactive({
  realName: '',
  idCard: '',
  idCardFrontImg: '',
  idCardBackImg: ''
})

const basicRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱', trigger: 'blur' }
  ]
}

const verifyRules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  idCard: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    { pattern: /^[1-9]\d{17}$/, message: '请输入正确的18位身份证号', trigger: 'blur' }
  ],
  idCardFrontImg: [{ required: true, message: '请上传身份证正面照片', trigger: 'change' }],
  idCardBackImg: [{ required: true, message: '请上传身份证背面照片', trigger: 'change' }]
}

const goBack = () => {
  router.back()
}

const startEdit = () => {
  originalBasicForm.value = { ...basicForm }
  editing.value = true
}

const cancelEdit = () => {
  Object.assign(basicForm, originalBasicForm.value)
  editing.value = false
}

const saveBasic = async () => {
  // 验证邮箱和手机号格式
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailRegex.test(basicForm.email)) {
    ElMessage.error('请输入正确的邮箱格式')
    return
  }

  const phoneRegex = /^1[3-9]\d{9}$/
  if (!phoneRegex.test(basicForm.phone)) {
    ElMessage.error('请输入正确的手机号格式')
    return
  }

  submitting.value = true
  try {
    const token = localStorage.getItem('token')
    const response = await fetch('/api/user/profile', {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify(basicForm)
    })
    const data = await response.json()
    if (data.code === 200) {
      ElMessage.success('保存成功')
      editing.value = false
      fetchUserInfo()

      // 更新 store 中的 userInfo
      if (userStore.userInfo) {
        Object.assign(userStore.userInfo, {
          username: basicForm.username,
          email: basicForm.email,
          phone: basicForm.phone,
          avatar: basicForm.avatar
        })
        // 同步到 localStorage 和 sessionStorage
        const rememberMe = localStorage.getItem('rememberMe') === 'true'
        const userInfoStr = JSON.stringify(userStore.userInfo)
        localStorage.setItem('userInfo', userInfoStr)
        if (!rememberMe) {
          sessionStorage.setItem('userInfo', userInfoStr)
        }
      }
    } else {
      ElMessage.error(data.message || '保存失败')
    }
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    submitting.value = false
  }
}

const editBasic = () => {
  basicDialogVisible.value = true
  setTimeout(() => {
    basicFormRef.value?.clearValidate()
  }, 100)
}

const editVerify = () => {
  verifyEditing.value = true
  setTimeout(() => {
    verifyFormRef.value?.clearValidate()
  }, 100)
}

const beforeAvatarUpload = (file) => {
  const isJpgOrPng = file.type === 'image/jpeg' || file.type === 'image/png'
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isJpgOrPng) {
    ElMessage.error('头像只能是 JPG/PNG 格式!')
    return false
  }
  if (!isLt2M) {
    ElMessage.error('头像大小不能超过 2MB!')
    return false
  }
  return true
}

const handleAvatarUpload = async (options) => {
  const { file, onSuccess, onError } = options
  try {
    const token = localStorage.getItem('token')
    const formData = new FormData()
    formData.append('file', file)
    const response = await fetch('/api/user/avatar/upload', {
      method: 'POST',
      headers: { 'Authorization': `Bearer ${token}` },
      body: formData
    })
    const data = await response.json()
    if (data.code === 200) {
      basicForm.avatar = data.data.url
      onSuccess({ url: data.data.url }, file)
      ElMessage.success('头像上传成功')
    } else {
      onError(new Error(data.message || '上传失败'))
      ElMessage.error(data.message || '上传失败')
    }
  } catch (e) {
    onError(e)
    ElMessage.error('上传失败')
  }
}

const handleDirectAvatarUpload = async (event) => {
  const file = event.target.files[0]
  if (!file) return

  // 验证文件
  const isJpgOrPng = file.type === 'image/jpeg' || file.type === 'image/png'
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isJpgOrPng) {
    ElMessage.error('头像只能是 JPG/PNG 格式!')
    return
  }
  if (!isLt2M) {
    ElMessage.error('头像大小不能超过 2MB!')
    return
  }

  submitting.value = true
  try {
    const token = localStorage.getItem('token')
    const formData = new FormData()
    formData.append('file', file)
    const response = await fetch('/api/user/avatar/upload', {
      method: 'POST',
      headers: { 'Authorization': `Bearer ${token}` },
      body: formData
    })
    const data = await response.json()
    if (data.code === 200) {
      basicForm.avatar = data.data.url
      ElMessage.success('头像上传成功')

      // 自动保存到数据库
      try {
        const saveResponse = await fetch('/api/user/profile', {
          method: 'PUT',
          headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${token}`
          },
          body: JSON.stringify({ avatar: data.data.url })
        })
        const saveData = await saveResponse.json()
        if (saveData.code === 200) {
          ElMessage.success('头像已保存')
          fetchUserInfo()

          // 更新 store 中的 userInfo
          if (userStore.userInfo) {
            userStore.userInfo.avatar = data.data.url
            // 同步到 localStorage 和 sessionStorage
            const rememberMe = localStorage.getItem('rememberMe') === 'true'
            const storageKey = rememberMe ? 'localStorage' : 'sessionStorage'
            const userInfoStr = JSON.stringify(userStore.userInfo)
            localStorage.setItem('userInfo', userInfoStr)
            if (!rememberMe) {
              sessionStorage.setItem('userInfo', userInfoStr)
            }
          }
        } else {
          ElMessage.error('保存失败: ' + (saveData.message || '未知错误'))
        }
      } catch (saveError) {
        console.error('保存头像失败:', saveError)
        ElMessage.error('保存失败，请重试')
      }
    } else {
      ElMessage.error(data.message || '上传失败')
    }
  } catch (e) {
    ElMessage.error('上传失败')
  } finally {
    submitting.value = false
    // 清空 input，允许重复上传同一文件
    event.target.value = ''
  }
}

const fetchUserInfo = async () => {
  try {
    const token = localStorage.getItem('token')
    const response = await fetch('/api/user/info', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const data = await response.json()
    if (data.code === 200) {
      idCardVerified.value = data.data.idCardVerified || 0
      basicForm.username = data.data.username || ''
      basicForm.realName = data.data.realName || ''
      basicForm.phone = data.data.phone || ''
      basicForm.email = data.data.email || ''
      basicForm.avatar = data.data.avatar || ''
      verifyForm.realName = data.data.realName || ''
      verifyForm.idCard = data.data.idCard || ''
      verifyForm.idCardFrontImg = data.data.idCardFrontImg || ''
      verifyForm.idCardBackImg = data.data.idCardBackImg || ''
    }
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
}

const handleUpdateBasic = async () => {
  if (!basicFormRef.value) return
  await basicFormRef.value.validate()
  submitting.value = true
  try {
    const token = localStorage.getItem('token')
    const response = await fetch('/api/user/profile', {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify(basicForm)
    })
    const data = await response.json()
    if (data.code === 200) {
      ElMessage.success('保存成功')
      basicDialogVisible.value = false
      fetchUserInfo()

      // 更新 store 中的 userInfo
      if (userStore.userInfo) {
        Object.assign(userStore.userInfo, {
          username: basicForm.username,
          email: basicForm.email,
          phone: basicForm.phone,
          avatar: basicForm.avatar
        })
        // 同步到 localStorage 和 sessionStorage
        const rememberMe = localStorage.getItem('rememberMe') === 'true'
        const userInfoStr = JSON.stringify(userStore.userInfo)
        localStorage.setItem('userInfo', userInfoStr)
        if (!rememberMe) {
          sessionStorage.setItem('userInfo', userInfoStr)
        }
      }
    } else {
      ElMessage.error(data.message || '保存失败')
    }
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    submitting.value = false
  }
}

const handleVerify = async () => {
  if (!verifyFormRef.value) return
  await verifyFormRef.value.validate()
  submitting.value = true
  try {
    const token = localStorage.getItem('token')
    const response = await fetch('/api/user/verify', {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify(verifyForm)
    })
    const data = await response.json()
    if (data.code === 200) {
      ElMessage.success('提交成功，已通过实名认证')
      verifyDialogVisible.value = false
      verifyEditing.value = false
      fetchUserInfo()
    } else {
      ElMessage.error(data.message || '提交失败')
    }
  } catch (error) {
    ElMessage.error('提交失败')
  } finally {
    submitting.value = false
  }
}

const beforeUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isImage) {
    ElMessage.error('只能上传图片文件！')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过5MB！')
    return false
  }
  return true
}

const handleFrontUpload = async (options) => {
  const { file, onSuccess, onError } = options
  try {
    const token = localStorage.getItem('token')
    const formData = new FormData()
    formData.append('file', file)
    const response = await fetch('/api/identity/upload', {
      method: 'POST',
      headers: { 'Authorization': `Bearer ${token}` },
      body: formData
    })
    const data = await response.json()
    if (data.code === 200) {
      verifyForm.idCardFrontImg = data.data.url
      onSuccess({ url: data.data.url }, file)
      ElMessage.success('上传成功')
      if (verifyFormRef.value) verifyFormRef.value.validateField('idCardFrontImg')
    } else {
      onError(new Error(data.message || '上传失败'))
      ElMessage.error(data.message || '上传失败')
    }
  } catch (error) {
    onError(error)
    ElMessage.error('上传失败')
  }
}

const handleBackUpload = async (options) => {
  const { file, onSuccess, onError } = options
  try {
    const token = localStorage.getItem('token')
    const formData = new FormData()
    formData.append('file', file)
    const response = await fetch('/api/identity/upload', {
      method: 'POST',
      headers: { 'Authorization': `Bearer ${token}` },
      body: formData
    })
    const data = await response.json()
    if (data.code === 200) {
      verifyForm.idCardBackImg = data.data.url
      onSuccess({ url: data.data.url }, file)
      ElMessage.success('上传成功')
      if (verifyFormRef.value) verifyFormRef.value.validateField('idCardBackImg')
    } else {
      onError(new Error(data.message || '上传失败'))
      ElMessage.error(data.message || '上传失败')
    }
  } catch (error) {
    onError(error)
    ElMessage.error('上传失败')
  }
}

const maskPhone = (phone) => {
  if (!phone) return ''
  return phone.replace(/^(.{3})(?:\d+)(.{4})$/, '$1****$2')
}

const maskIdCard = (id) => {
  if (!id) return ''
  return id.replace(/^(\d{4})\d+(\d{4})$/, '$1**********$2')
}

onMounted(() => {
  fetchUserInfo()
})
</script>

<style scoped>
.user-profile-container {
  height: 100%;
  display: flex;
  gap: 0;
  background: #f5f7fa;
}

.profile-sidebar {
  width: 280px;
  background: #e8e9eb;
  padding: 30px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  box-shadow: 2px 0 10px rgba(0, 0, 0, 0.08);
}

.user-avatar-large {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  border: 4px solid rgba(255, 255, 255, 0.3);
  overflow: hidden;
  margin-bottom: 15px;
  background: rgba(255, 255, 255, 0.2);
  position: relative;
}

.avatar-edit-hint {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s;
  color: #fff;
  font-size: 24px;
}

.user-avatar-large:hover .avatar-edit-hint {
  opacity: 1;
}

.avatar-large-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-large-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 42px;
  font-weight: bold;
  color: #fff;
}

.user-name-large {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 5px;
  text-align: center;
}

.user-username {
  font-size: 13px;
  color: #909399;
  margin-bottom: 25px;
}

.sidebar-divider {
  width: 100%;
  height: 1px;
  background: #dcdfe6;
  margin-bottom: 20px;
}

.sidebar-menu {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 15px;
  border-radius: 8px;
  color: #606266;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
}

.menu-item.active {
  background: #409eff;
  color: #fff;
  font-weight: 500;
}

.menu-item:hover:not(.active) {
  background: #f5f7fa;
}

.profile-content {
  flex: 1;
  padding: 30px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 25px;
}

.content-section {
  background: #fff;
  border-radius: 12px;
  padding: 25px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 20px 0;
  padding-bottom: 12px;
  border-bottom: 2px solid #409eff;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  margin-bottom: 25px;
}

.info-block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.info-label {
  font-size: 13px;
  color: #909399;
  font-weight: 500;
}

.info-value {
  font-size: 15px;
  color: #303133;
  font-weight: 500;
  font-family: 'Arial', sans-serif;
}

.section-actions {
  display: flex;
  justify-content: flex-end;
}

.verify-status-card {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;
  border-left: 4px solid #909399;
  transition: all 0.3s;
}

.verify-status-card.verified {
  background: #f0f9ff;
  border-left-color: #67c23a;
}

.verify-icon {
  flex-shrink: 0;
}

.verify-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.verify-status {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.verify-detail {
  font-size: 13px;
  color: #606266;
}

.verify-action {
  flex-shrink: 0;
}

.verify-form {
  padding: 10px 0;
}

.id-card-uploader-inline {
  width: 100%;
}

.id-card-uploader-inline :deep(.el-upload) {
  width: 100%;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: all 0.3s;
  background: #f8fafc;
  height: 160px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.id-card-uploader-inline :deep(.el-upload:hover) {
  border-color: #409eff;
  background: #f0f9ff;
}

.id-card-img-inline {
  width: 100%;
  height: 100%;
  object-fit: contain;
  display: block;
}

.upload-placeholder-inline {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  gap: 8px;
}

.mb-20 {
  margin-bottom: 24px;
}

/* 头像上传样式 */
.avatar-uploader {
  display: flex;
  justify-content: center;
  align-items: center;
}

.avatar-uploader :deep(.el-upload) {
  border: 2px dashed #d9d9d9;
  border-radius: 50%;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: border-color 0.3s;
  width: 120px;
  height: 120px;
}

.avatar-uploader :deep(.el-upload:hover) {
  border-color: #409eff;
}

.avatar {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  object-fit: cover;
  display: block;
}

.avatar-uploader-icon {
  font-size: 32px;
  color: #8c939d;
}

/* 身份证上传样式 */
.id-card-uploader {
  width: 100%;
}

.id-card-uploader :deep(.el-upload) {
  width: 100%;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: all 0.3s;
  background: #f8fafc;
}

.id-card-uploader :deep(.el-upload:hover) {
  border-color: #409eff;
  background: #f0f9ff;
}

.upload-placeholder {
  width: 100%;
  height: 160px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  color: #94a3b8;
}

.upload-icon {
  font-size: 28px;
  margin-bottom: 8px;
}

.id-card-img {
  width: 100%;
  height: 160px;
  object-fit: contain;
  display: block;
}
</style>

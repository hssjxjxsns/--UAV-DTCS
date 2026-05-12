<template>
  <div class="user-settings">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="card-title">个人设置</span>
        </div>
      </template>
      <div class="setting-content">
        <el-alert title="设置" type="info" :closable="false" style="margin-bottom: 20px">
          <p>如需修改个人资料、进行实名认证或管理身份库，请点击下方按钮。</p>
        </el-alert>
        <div class="setting-actions">
          <el-button type="primary" @click="goToProfile" size="large">
            <el-icon><User /></el-icon>
            个人资料 & 实名认证
          </el-button>
          <el-button type="success" @click="goToIdentityLibrary" size="large">
            <el-icon><Collection /></el-icon>
            身份库管理
          </el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { User, Collection } from '@element-plus/icons-vue'

const router = useRouter()

const goToProfile = () => {
  router.push('/user/profile')
}

const goToIdentityLibrary = () => {
  router.push('/user/identity-library')
}
</script>

<style scoped>
.user-settings {
  height: 100%;
}
.card-header {
  display: flex;
  justify-content: space-between;
}
.card-title {
  font-size: 16px;
  font-weight: 600;
}
.setting-content {
  padding: 20px 0;
}
.setting-actions {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 400px;
}
.setting-actions .el-button {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 20px;
  font-size: 16px;
}
</style>

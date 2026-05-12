<template>
  <div class="location-search">
    <div class="search-input-row">
      <el-input
        v-model="keyword"
        placeholder="搜索地址/位置（如：长沙天心区）"
        clearable
        @keyup.enter="handleSearch"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-button type="primary" @click="handleSearch" :loading="searching" class="search-btn">
        搜索
      </el-button>
    </div>
    <div v-if="searchResults.length > 0" class="search-results">
      <div
        v-for="(result, index) in searchResults"
        :key="index"
        class="result-item"
        @click="selectResult(result)"
      >
        <div class="result-name">{{ result.name }}</div>
        <div class="result-address">{{ result.formatted_address || result.address }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'

const emit = defineEmits(['select', 'error'])

const keyword = ref('')
const searching = ref(false)
const searchResults = ref([])

const handleSearch = async () => {
  const kw = keyword.value.trim()
  if (!kw) {
    ElMessage.warning('请输入搜索关键词')
    return
  }

  searching.value = true
  searchResults.value = []
  try {
    const response = await fetch('/api/location/search', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ keyword: kw })
    })
    const result = await response.json()

    if (result.code !== 200 || !result.data || !result.data.data || result.data.data.length === 0) {
      ElMessage.warning(result.message || `未找到位置"${kw}"，请尝试更详细的关键词`)
      return
    }

    searchResults.value = result.data.data
    ElMessage.success(`找到 ${searchResults.value.length} 个结果`)
  } catch (error) {
    console.error('位置搜索失败:', error)
    ElMessage.error('位置搜索失败，请检查网络或稍后再试')
    emit('error', error)
  } finally {
    searching.value = false
  }
}

const selectResult = (result) => {
  console.log('LocationSearch: selectResult 被调用', result)
  if (!result.location) {
    ElMessage.warning('位置信息不完整')
    return
  }

  const [lng, lat] = result.location.split(',').map(Number)
  console.log('LocationSearch: 解析坐标', { lat, lng, location: result.location })
  if (!Number.isFinite(lat) || !Number.isFinite(lng)) {
    ElMessage.warning('位置坐标格式错误')
    return
  }

  const emitData = {
    lat,
    lng,
    address: result.formatted_address || result.address || '',
    name: result.name
  }
  console.log('LocationSearch: 准备emit select事件', emitData)
  emit('select', emitData)

  searchResults.value = []
  keyword.value = ''
}

// 暴露方法供父组件调用
defineExpose({
  focus: () => {
    keyword.value = ''
    searchResults.value = []
  }
})
</script>

<style scoped>
.location-search {
  width: 100%;
}

.search-input-row {
  display: flex;
  gap: 8px;
  align-items: center;
}

.search-input-row .el-input {
  flex: 1;
}

.search-btn {
  flex-shrink: 0;
}

.search-results {
  margin-top: 8px;
  max-height: 300px;
  overflow-y: auto;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
}

.result-item {
  padding: 10px 12px;
  border-bottom: 1px solid #f1f5f9;
  cursor: pointer;
  transition: background-color 0.15s;
}

.result-item:hover {
  background: #f8fafc;
}

.result-item:last-child {
  border-bottom: none;
}

.result-name {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
  margin-bottom: 4px;
}

.result-address {
  font-size: 12px;
  color: #64748b;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>

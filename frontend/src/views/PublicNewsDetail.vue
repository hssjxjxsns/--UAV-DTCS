<template>
  <div class="doc-page">
    <div class="topbar">
      <div class="topbar-inner">
        <el-button class="back-btn" @click="goBack">
          <el-icon><ArrowLeft /></el-icon>
          返回
        </el-button>
        <div class="topbar-title">行业新闻</div>
        <div class="topbar-right"></div>
      </div>
    </div>

    <div class="content">
      <el-skeleton v-if="loading" :rows="10" animated />
      <el-empty v-else-if="!news" description="未找到该新闻" />

      <div v-else class="paper">
        <div class="paper-title">{{ news.title }}</div>

        <div class="paper-meta">
          <div class="meta-row">
            <span class="meta-k">来源：</span><span class="meta-v">{{ news.source || news.author || '—' }}</span>
            <span class="meta-k">日期：</span><span class="meta-v">{{ formatDate(news.publishedTime) }}</span>
            <span class="meta-k">分类：</span><span class="meta-v">{{ getCategoryText(news.category) }}</span>
          </div>
        </div>

        <div class="paper-body" v-html="renderDocHtml(news.content)"></div>

        <div v-if="attachments.length > 0" class="paper-attachments">
          <div class="att-title">附件：</div>
          <div class="att-item" v-for="att in attachments" :key="att.url">
            <a class="att-link" :href="att.url" target="_blank" rel="noopener noreferrer">{{ att.name }}</a>
          </div>
        </div>

        <div class="paper-signature">
          <div class="sign-row">{{ news.source || news.author || '—' }}</div>
          <div class="sign-row">{{ formatDate(news.publishedTime) }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import { publicApi } from '@/api'
import { formatDate, normalizeAttachments, renderDocHtml } from './_shared/docDetail'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const news = ref(null)

const attachments = computed(() => normalizeAttachments(news.value))

const getCategoryText = (category) => {
  const map = { INDUSTRY: '行业动态', TECHNOLOGY: '技术动态', MARKET: '市场趋势', EVENT: '行业活动', POLICY: '政策解读' }
  return map[category] || (category || '—')
}

const fetchDetail = async () => {
  const id = route.params.id
  if (!id) return
  loading.value = true
  try {
    const res = await publicApi.getPublishedNewsById(id)
    news.value = res.data || null
  } catch (e) {
    news.value = null
    ElMessage.error('加载新闻详情失败')
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  if (window.history.length > 1) {
    router.back()
    return
  }
  router.push('/')
}

onMounted(fetchDetail)
watch(() => route.params.id, fetchDetail)
</script>

<style scoped>
.doc-page {
  min-height: 100vh;
  background: #f5f7fa;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 10;
  background: rgba(255, 255, 255, 0.96);
  border-bottom: 1px solid #ebeef5;
  backdrop-filter: blur(10px);
}

.topbar-inner {
  max-width: 1100px;
  margin: 0 auto;
  padding: 14px 20px;
  display: grid;
  grid-template-columns: 120px 1fr 120px;
  align-items: center;
}

.topbar-title {
  text-align: center;
  font-weight: 700;
  color: #0f172a;
}

.topbar-right {
  height: 1px;
}

.back-btn {
  border-radius: 8px;
}

.content {
  max-width: 1100px;
  margin: 0 auto;
  padding: 24px 20px 60px;
}

.paper {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 12px;
  padding: 28px 36px;
}

.paper-title {
  text-align: center;
  font-size: 22px;
  font-weight: 800;
  color: #0f172a;
  letter-spacing: 1px;
  margin-bottom: 14px;
}

.paper-meta {
  border-top: 1px solid #f1f5f9;
  border-bottom: 1px solid #f1f5f9;
  padding: 10px 0;
  margin-bottom: 16px;
  color: #475569;
  font-size: 13px;
}

.meta-row {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  line-height: 1.8;
}

.meta-k {
  color: #64748b;
}

.meta-v {
  color: #0f172a;
  margin-right: 12px;
}

.paper-body {
  color: #0f172a;
  font-size: 15px;
  line-height: 1.9;
}

.paper-body :deep(p) {
  margin: 0 0 10px 0;
  text-indent: 2em;
}

.paper-attachments {
  margin-top: 18px;
  padding-top: 12px;
  border-top: 1px dashed #e2e8f0;
}

.att-title {
  font-size: 14px;
  font-weight: 700;
  color: #334155;
  margin-bottom: 8px;
}

.att-item {
  margin: 6px 0;
  font-size: 14px;
}

.att-link {
  color: #409eff;
  text-decoration: none;
}

.att-link:hover {
  text-decoration: underline;
}

.paper-signature {
  margin-top: 22px;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
  color: #0f172a;
  font-size: 14px;
}
</style>


<template>
  <div class="page-container" style="max-width: 800px; margin: 0 auto;">
    <div class="page-header">
      <el-button text :icon="ArrowLeft" @click="$router.back()">返回</el-button>
      <h2>会议纪要详情</h2>
      <p>查看会议记录和AI智能摘要</p>
    </div>

    <el-card v-loading="loading">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <span style="font-weight: 600; font-size: 16px;">📄 会议纪要</span>
          <el-button
            size="small"
            type="primary"
            :icon="Edit"
            @click="$router.push(`/minutes/edit/${meetingId}`)"
          >
            编辑
          </el-button>
        </div>
      </template>

      <el-empty v-if="!loading && !minutes" description="暂无会议纪要" :image-size="100" />

      <div v-if="minutes">
        <!-- 原始纪要 -->
        <div v-if="minutes.content" style="margin-bottom: 32px;">
          <h3 style="font-size: 15px; color: var(--text-primary); margin-bottom: 12px; display: flex; align-items: center; gap: 8px;">
            <el-icon color="var(--primary)"><Document /></el-icon> 原始记录
          </h3>
          <div class="content-box">
            <p style="white-space: pre-wrap; line-height: 1.8; font-size: 14px; color: var(--text-primary);">
              {{ minutes.content }}
            </p>
          </div>
        </div>

        <!-- AI摘要 -->
        <div v-if="minutes.aiSummary">
          <el-divider>
            <el-tag type="warning" effect="dark" size="small">AI 智能生成</el-tag>
          </el-divider>
          <h3 style="font-size: 15px; color: var(--text-primary); margin-bottom: 12px; display: flex; align-items: center; gap: 8px;">
            <el-icon color="var(--warning)"><MagicStick /></el-icon> AI 摘要
          </h3>
          <div class="ai-content">
            <div v-for="(section, index) in parsedSummary" :key="index" class="ai-section">
              <h4>{{ section.title }}</h4>
              <ul>
                <li v-for="(item, i) in section.items" :key="i">{{ item }}</li>
              </ul>
            </div>
          </div>
        </div>

        <!-- 时间信息 -->
        <div v-if="minutes.createTime" style="margin-top: 24px; text-align: right; color: var(--text-muted); font-size: 12px;">
          创建时间：{{ minutes.createTime }}
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getMinutesDetail } from '@/api/minutes'
import { ArrowLeft, Edit, Document, MagicStick } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const meetingId = computed(() => route.params.id)

const loading = ref(true)
const minutes = ref(null)

const parsedSummary = computed(() => {
  if (!minutes.value?.aiSummary) return []
  const sections = []
  const lines = minutes.value.aiSummary.split('\n').filter(l => l.trim())
  let currentSection = null

  lines.forEach(line => {
    if (line.match(/^\d\.|^核心|^TODO|^责任|^时间|^决议|^摘要|^#/)) {
      if (currentSection) sections.push(currentSection)
      currentSection = { title: line.replace(/^#\s*|^\d\.\s*/, '').trim(), items: [] }
    } else if (currentSection && line.trim().startsWith('-')) {
      currentSection.items.push(line.replace(/^-\s*/, '').trim())
    } else if (currentSection && line.trim()) {
      currentSection.items.push(line.trim())
    }
  })
  if (currentSection) sections.push(currentSection)
  return sections.length > 0 ? sections : [{ title: 'AI摘要', items: [minutes.value.aiSummary] }]
})

async function fetchMinutes() {
  loading.value = true
  try {
    const res = await getMinutesDetail(meetingId.value)
    minutes.value = res.data
  } finally {
    loading.value = false
  }
}

onMounted(fetchMinutes)
</script>

<style scoped>
.content-box {
  background: #f8f9fa;
  border-radius: 8px;
  padding: 16px;
  border: 1px solid var(--border);
}
.ai-content {
  background: linear-gradient(135deg, #fffbeb, #fff8e1);
  border-radius: 8px;
  padding: 20px;
  border: 1px solid #ffe58f;
}
.ai-section {
  margin-bottom: 16px;
}
.ai-section:last-child {
  margin-bottom: 0;
}
.ai-section h4 {
  color: #d48806;
  font-size: 14px;
  margin-bottom: 4px;
  padding-bottom: 4px;
  border-bottom: 1px solid #ffe58f;
}
.ai-section ul {
  padding-left: 16px;
  font-size: 13px;
  color: #613400;
}
.ai-section li {
  margin: 4px 0;
}
</style>

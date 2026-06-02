<template>
  <div class="page-container">
    <div class="page-header">
      <el-button text :icon="ArrowLeft" @click="$router.back()">返回</el-button>
      <h2>会议纪要编辑</h2>
      <p>录入会议内容，AI自动生成摘要</p>
    </div>

    <el-row :gutter="24">
      <el-col :span="14">
        <el-card>
          <template #header>
            <span style="font-weight: 600;">📝 会议内容</span>
          </template>
          <el-input
            v-model="content"
            type="textarea"
            :rows="18"
            placeholder="请输入会议记录内容...&#10;包括讨论要点、决策事项、任务分配等"
            maxlength="10000"
            show-word-limit
          />
          <div style="display: flex; gap: 12px; margin-top: 16px;">
            <el-button type="primary" size="large" :icon="Document" style="flex: 1;" @click="handleSave">
              保存纪要
            </el-button>
            <el-button
              type="warning"
              size="large"
              :icon="MagicStick"
              :loading="aiLoading"
              style="flex: 1;"
              @click="handleAiGenerate"
            >
              AI生成摘要
            </el-button>
          </div>
        </el-card>
      </el-col>

      <el-col :span="10">
        <el-card>
          <template #header>
            <span style="font-weight: 600;">🤖 AI 智能摘要</span>
          </template>
          <div v-if="aiSummary" class="ai-summary">
            <div v-for="(section, index) in parsedSummary" :key="index" class="summary-section">
              <h4>{{ section.title }}</h4>
              <ul>
                <li v-for="(item, i) in section.items" :key="i">{{ item }}</li>
              </ul>
            </div>
          </div>
          <el-empty v-else description="点击「AI生成摘要」自动生成" :image-size="80" />
        </el-card>

        <el-card style="margin-top: 16px;">
          <template #header>
            <span style="font-weight: 600;">💡 提示</span>
          </template>
          <ul style="font-size: 13px; color: var(--text-secondary); line-height: 2;">
            <li>详细记录会议讨论过程</li>
            <li>标注关键决策和结论</li>
            <li>明确责任人和时间节点</li>
            <li>AI摘要基于全部内容生成</li>
          </ul>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createMinutes, generateAiSummary, getMinutesDetail } from '@/api/minutes'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Document, MagicStick } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const meetingId = computed(() => route.params.id)

const content = ref('')
const aiSummary = ref('')
const saving = ref(false)
const aiLoading = ref(false)

const parsedSummary = computed(() => {
  if (!aiSummary.value) return []
  const sections = []
  const lines = aiSummary.value.split('\n').filter(l => l.trim())
  let currentSection = null

  lines.forEach(line => {
    if (line.match(/^\d\.|^核心|^TODO|^责任|^时间|^决议|^摘要/)) {
      if (currentSection) sections.push(currentSection)
      currentSection = { title: line.replace(/^\d\.\s*/, '').trim(), items: [] }
    } else if (currentSection && line.trim().startsWith('-')) {
      currentSection.items.push(line.replace(/^-\s*/, '').trim())
    } else if (currentSection && line.trim()) {
      currentSection.items.push(line.trim())
    }
  })
  if (currentSection) sections.push(currentSection)
  return sections.length > 0 ? sections : [{ title: 'AI摘要', items: [aiSummary.value] }]
})

async function fetchMinutes() {
  try {
    const res = await getMinutesDetail(meetingId.value)
    if (res.data?.content) {
      content.value = res.data.content
    }
    if (res.data?.aiSummary) {
      aiSummary.value = res.data.aiSummary
    }
  } catch {}
}

async function handleSave() {
  if (!content.value.trim()) {
    ElMessage.warning('请输入会议内容')
    return
  }
  saving.value = true
  try {
    await createMinutes({
      meetingId: meetingId.value,
      content: content.value,
    })
    ElMessage.success('保存成功')
  } finally {
    saving.value = false
  }
}

async function handleAiGenerate() {
  if (!content.value.trim()) {
    ElMessage.warning('请先填写会议内容')
    return
  }
  await handleSave()

  aiLoading.value = true
  try {
    const res = await generateAiSummary(meetingId.value)
    aiSummary.value = res.data?.aiSummary || ''
    ElMessage.success('AI摘要已生成')
  } catch {
    ElMessage.error('AI摘要生成失败')
  } finally {
    aiLoading.value = false
  }
}

onMounted(fetchMinutes)
</script>

<style scoped>
.ai-summary {
  line-height: 1.8;
}
.summary-section {
  margin-bottom: 16px;
}
.summary-section h4 {
  color: var(--primary);
  font-size: 14px;
  margin-bottom: 4px;
  padding-bottom: 4px;
  border-bottom: 1px solid var(--border);
}
.summary-section ul {
  padding-left: 16px;
  font-size: 13px;
  color: var(--text-secondary);
}
.summary-section li {
  margin: 4px 0;
}
</style>

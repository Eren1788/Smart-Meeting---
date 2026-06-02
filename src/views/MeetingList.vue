<template>
  <div class="page-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <div>
          <h2>我的会议</h2>
          <p>查看和管理您的所有会议预约</p>
        </div>
        <el-button type="primary" size="large" :icon="Plus" @click="showCreateDialog = true">
          预约会议
        </el-button>
      </div>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="16" style="margin-bottom: 24px;">
      <el-col :span="6" v-for="stat in stats" :key="stat.label">
        <div class="stat-card">
          <div style="display: flex; justify-content: space-between; align-items: flex-start;">
            <div>
              <div class="label">{{ stat.label }}</div>
              <div class="value">{{ stat.value }}</div>
            </div>
            <div class="icon" :style="{ background: stat.bg + '20', color: stat.bg }">
              <el-icon :size="24"><component :is="stat.icon" /></el-icon>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 筛选标签 -->
    <div style="margin-bottom: 16px; display: flex; gap: 8px;">
      <el-tag
        v-for="tab in tabs"
        :key="tab.key"
        :type="activeTab === tab.key ? 'primary' : 'info'"
        :effect="activeTab === tab.key ? 'dark' : 'plain'"
        style="cursor: pointer;"
        @click="activeTab = tab.key"
      >
        {{ tab.label }}
      </el-tag>
    </div>

    <!-- 会议列表 -->
    <el-card v-loading="loading">
      <el-table :data="filteredMeetings" style="width: 100%" @row-click="goToDetail">
        <el-table-column label="会议主题" min-width="180">
          <template #default="{ row }">
            <div style="display: flex; align-items: center; gap: 8px;">
              <el-icon :size="18" color="var(--primary)"><Document /></el-icon>
              <span style="font-weight: 500;">{{ row.title }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="startTime" label="开始时间" width="170">
          <template #default="{ row }">
            <div style="font-size: 13px;">{{ formatTime(row.startTime) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.organizerId === userStore.userId" type="primary" size="small" effect="dark">创建者</el-tag>
            <el-tag v-else type="success" size="small" effect="plain">参与人</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="endTime" label="结束时间" width="170">
          <template #default="{ row }">
            <div style="font-size: 13px;">{{ formatTime(row.endTime) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusMap[row.status]?.type" effect="dark" size="small">
              {{ statusMap[row.status]?.label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="签到" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.checkInStatus === 1" type="success" size="small" effect="plain">已签到</el-tag>
            <el-tag v-else type="warning" size="small" effect="plain">未签到</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click.stop="goToDetail(row)">详情</el-button>
            <el-button
              v-if="row.status === 0 && row.checkInStatus === 0"
              text
              type="warning"
              size="small"
              @click.stop="goToSign(row)"
            >
              签到
            </el-button>
            <el-button
              v-if="row.status === 0"
              text
              type="warning"
              size="small"
              @click.stop="handleCancel(row)"
            >
              取消
            </el-button>
            <el-button
              text
              type="danger"
              size="small"
              @click.stop="handleDelete(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 排队中列表 -->
      <div v-if="activeTab === 'queued'" style="padding: 8px 0;">
        <div v-for="q in queues" :key="q.id" class="queue-item">
          <div style="display: flex; align-items: center; gap: 12px;">
            <el-icon :size="24" color="#e67e22"><Clock /></el-icon>
            <div style="flex: 1;">
              <div style="font-weight: 500;">{{ q.title || '未命名' }}</div>
              <div style="font-size: 12px; color: var(--text-muted);">
                排队中 · {{ formatTime(q.startTime) }} ~ {{ formatTime(q.endTime) }}
              </div>
            </div>
            <el-tag type="warning" effect="dark" size="small">等待中</el-tag>
          </div>
        </div>
        <el-empty v-if="queues.length === 0" description="暂无排队" :image-size="80" />
      </div>

      <el-empty v-if="!loading && activeTab !== 'queued' && filteredMeetings.length === 0" description="暂无会议" />
    </el-card>

    <!-- 创建会议对话框 -->
    <el-dialog
      v-model="showCreateDialog"
      title="预约会议"
      width="580px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <CreateMeetingForm @success="onMeetingCreated" @cancel="showCreateDialog = false" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { Plus, Document, Clock } from '@element-plus/icons-vue'
import { getMyMeetings, cancelMeeting, deleteMeeting, getMyQueues } from '@/api/booking'
import CreateMeetingForm from '@/components/CreateMeetingForm.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const meetings = ref([])
const queues = ref([])
const activeTab = ref('my_all')
const showCreateDialog = ref(false)

const tabs = [
  { key: 'my_all', label: '全部' },
  { key: 'my_created', label: '我创建的' },
  { key: 'my_joined', label: '我参加的' },
  { key: 'queued', label: '排队中' },
  { key: 'pending', label: '待开始' },
  { key: 'in_progress', label: '进行中' },
  { key: 'ended', label: '已结束' },
]

const statusMap = {
  0: { label: '待开始', type: 'primary' },
  1: { label: '进行中', type: 'success' },
  2: { label: '已结束', type: 'info' },
  3: { label: '已结束', type: 'info' },
}

const stats = computed(() => [
  { label: '全部', value: meetings.value.length, icon: 'Document', bg: '#4361ee' },
  { label: '我创建的', value: meetings.value.filter(m => m.organizerId === userStore.userId).length, icon: 'Edit', bg: '#4895ef' },
  { label: '我参加的', value: meetings.value.filter(m => m.organizerId !== userStore.userId).length, icon: 'User', bg: '#06d6a0' },
  { label: '排队中', value: queues.value.length, icon: 'Clock', bg: '#e67e22' },
])

const filteredMeetings = computed(() => {
  let list = meetings.value
  // 按角色过滤
  if (activeTab.value === 'my_created') list = list.filter(m => m.organizerId === userStore.userId)
  if (activeTab.value === 'my_joined') list = list.filter(m => m.organizerId !== userStore.userId)
  // 按状态过滤
  if (activeTab.value === 'queued') return [] // 排队中由 queues 展示
  if (activeTab.value === 'pending') list = list.filter(m => m.status === 0)
  if (activeTab.value === 'in_progress') list = list.filter(m => m.status === 1)
  if (activeTab.value === 'ended') list = list.filter(m => m.status >= 2)
  return list
})

function formatTime(time) {
  return dayjs(time).format('YYYY/MM/DD HH:mm')
}

async function fetchMeetings() {
  loading.value = true
  try {
    const [meetingRes, queueRes] = await Promise.all([
      getMyMeetings(),
      getMyQueues(),
    ])
    meetings.value = meetingRes.data || []
    queues.value = queueRes.data || []
  } finally {
    loading.value = false
  }
}

function goToDetail(row) {
  router.push(`/meeting/detail/${row.id}`)
}

function goToSign(row) {
  router.push(`/meeting/sign/${row.id}`)
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm(`确定取消「${row.title}」吗？`, '取消会议', {
      confirmButtonText: '确定取消',
      cancelButtonText: '再想想',
      type: 'warning',
    })
    await cancelMeeting(row.id)
    ElMessage.success('会议已取消')
    fetchMeetings()
  } catch {}
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定永久删除「${row.title}」吗？此操作不可恢复！`, '删除会议', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'error',
    })
    await deleteMeeting(row.id)
    ElMessage.success('会议已删除')
    fetchMeetings()
  } catch {}
}

function onMeetingCreated() {
  showCreateDialog.value = false
  fetchMeetings()
}

onMounted(fetchMeetings)
</script>

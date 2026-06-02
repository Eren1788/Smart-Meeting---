<template>
  <div class="page-container">
    <div class="page-header">
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <div>
          <h2>通知中心</h2>
          <p>查看系统消息、会议邀请和通知</p>
        </div>
        <div style="display: flex; gap: 8px;">
          <el-badge :value="unreadCount" :hidden="unreadCount === 0">
            <el-tag type="danger" effect="dark">{{ unreadCount }} 条未读</el-tag>
          </el-badge>
          <el-button :icon="ChatDotSquare" @click="handleReadAll" :disabled="unreadCount === 0">
            全部已读
          </el-button>
        </div>
      </div>
    </div>

    <el-card v-loading="loading">
      <el-empty v-if="!loading && notices.length === 0" description="暂无通知" :image-size="100" />

      <div v-for="notice in notices" :key="notice.id" class="notice-item" :class="{ unread: notice.isRead === 0 }">
        <div class="notice-icon">
          {{ noticeIcons[notice.noticeType] || '📢' }}
        </div>
        <div class="notice-content">
          <div class="notice-header">
            <span class="notice-title">{{ notice.title }}</span>
            <div style="display: flex; gap: 8px; align-items: center;">
              <el-tag
                v-if="notice.isRead === 0"
                type="danger"
                size="small"
                effect="dark"
              >
                未读
              </el-tag>
              <span class="notice-time">{{ notice.createTime }}</span>
            </div>
          </div>
          <div class="notice-body">{{ notice.content }}</div>
          <div class="notice-footer">
            <el-tag size="small" effect="plain" type="info">
              {{ noticeTypeLabels[notice.noticeType] || notice.noticeType }}
            </el-tag>
            <div style="display: flex; gap: 8px;">
              <el-button
                v-if="notice.isRead === 0"
                text
                type="primary"
                size="small"
                @click="handleRead(notice)"
              >
                标为已读
              </el-button>
              <el-button
                text
                type="danger"
                size="small"
                @click="handleDelete(notice)"
              >
                删除
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getNoticeList, markAsRead, markAllAsRead, deleteNotice } from '@/api/notice'
import { useNoticeStore } from '@/store/notice'
import { ElMessage } from 'element-plus'
import { ChatDotSquare } from '@element-plus/icons-vue'

const loading = ref(true)
const notices = ref([])
const noticeStore = useNoticeStore()

const unreadCount = ref(0)

const noticeIcons = {
  MEETING_INVITE: '📅',
  MEETING_CANCEL: '❌',
  MEETING_UPDATE: '🕐',
  MEETING_RELEASE: '🔓',
  SYSTEM_NOTICE: '📢',
}

const noticeTypeLabels = {
  MEETING_INVITE: '会议邀请',
  MEETING_CANCEL: '会议取消',
  MEETING_UPDATE: '时间调整',
  MEETING_RELEASE: '会议释放',
  SYSTEM_NOTICE: '系统公告',
}

async function fetchNotices() {
  loading.value = true
  try {
    const res = await getNoticeList()
    notices.value = res.data || []
    noticeStore.setNotices(notices.value)
    unreadCount.value = notices.value.filter(n => n.isRead === 0).length
  } finally {
    loading.value = false
  }
}

async function handleRead(notice) {
  try {
    await markAsRead(notice.id)
    notice.isRead = 1
    noticeStore.markRead(notice.id)
    unreadCount.value = notices.value.filter(n => n.isRead === 0).length
  } catch {}
}

async function handleReadAll() {
  try {
    await markAllAsRead()
    notices.value.forEach(n => { n.isRead = 1 })
    noticeStore.markAllRead()
    unreadCount.value = 0
    ElMessage.success('已全部标记为已读')
  } catch {}
}

async function handleDelete(notice) {
  try {
    await deleteNotice(notice.id)
    notices.value = notices.value.filter(n => n.id !== notice.id)
    if (notice.isRead === 0) {
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    }
    ElMessage.success('已删除')
  } catch {}
}

onMounted(fetchNotices)
</script>

<style scoped>
.notice-item {
  display: flex;
  gap: 16px;
  padding: 16px;
  border-bottom: 1px solid var(--border);
  transition: background 0.2s;
}
.notice-item:last-child {
  border-bottom: none;
}
.notice-item:hover {
  background: #f8f9fa;
}
.notice-item.unread {
  background: #f0f4ff;
}
.notice-item.unread:hover {
  background: #e8eeff;
}
.notice-icon {
  font-size: 28px;
  flex-shrink: 0;
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.notice-content {
  flex: 1;
  min-width: 0;
}
.notice-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}
.notice-title {
  font-weight: 600;
  font-size: 14px;
}
.notice-time {
  font-size: 12px;
  color: var(--text-muted);
  white-space: nowrap;
}
.notice-body {
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.5;
  margin-bottom: 8px;
}
.notice-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>

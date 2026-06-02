<template>
  <div class="page-container">
    <div class="page-header">
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <div>
          <h2>时间轴排程</h2>
          <p>飞书式会议室全天排程视图，今日总会议 {{ totalMeetingCount }} 场</p>
        </div>
        <el-date-picker
          v-model="selectedDate"
          type="date"
          placeholder="选择日期"
          value-format="YYYY-MM-DD"
          :clearable="false"
          @change="fetchTimeline"
        />
      </div>
    </div>

    <el-card v-loading="loading" style="overflow: hidden;">
      <div v-if="timelineGroups.length > 0" class="timeline-container">
        <!-- 左侧会议室名 -->
        <div class="room-labels">
          <div class="room-label header-row">会议室</div>
          <div v-for="room in timelineGroups" :key="room.id" class="room-label">
            <div class="room-name-text">{{ room.name }}</div>
            <div class="room-meta">{{ room.capacity }}人 | {{ room.bookings.length }}场</div>
            <div class="room-utilization">利用率 {{ room.utilization }}%</div>
          </div>
        </div>

        <!-- 右侧时间轴 -->
        <div class="timeline-grid">
          <!-- 时间刻度 -->
          <div class="time-scale">
            <div v-for="hour in 24" :key="hour" class="time-slot">
              {{ String(hour - 1).padStart(2, '0') + ':00' }}
            </div>
          </div>

          <!-- 会议条形图 -->
          <div class="timeline-rows">
            <div v-for="room in timelineGroups" :key="room.id" class="timeline-row">
              <!-- 当前时间指示线 -->
              <div v-if="isToday" class="now-line" :style="{ left: nowLineLeft }"></div>

              <div
                v-for="booking in room.bookings"
                :key="booking.id"
                class="booking-block"
                :style="calcBlockStyle(booking)"
                :class="{ 'booking-past': booking.isPast }"
                @click="showBookingDetail(booking)"
              >
                <div class="booking-title">{{ booking.meeting_title || '未命名会议' }}</div>
                <div class="booking-time">{{ formatHour(booking.start_time) }} - {{ formatHour(booking.end_time) }}</div>
                <div class="booking-org" v-if="booking.organizer_name">{{ booking.organizer_name }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <el-empty v-if="!loading && timelineGroups.length === 0" description="该日无会议安排" :image-size="100" />
    </el-card>

    <!-- 会议详情抽屉 -->
    <el-drawer v-model="showDrawer" title="会议详情" size="400px">
      <div v-if="selectedBooking" class="drawer-content">
        <div class="detail-section">
          <div class="detail-item">
            <span class="label">📋 会议主题</span>
            <span class="value">{{ selectedBooking.meeting_title || '未命名' }}</span>
          </div>
          <div class="detail-item">
            <span class="label">🏢 会议室</span>
            <span class="value">{{ selectedBooking.room_name || '未知' }}</span>
          </div>
          <div class="detail-item">
            <span class="label">👤 组织者</span>
            <span class="value">{{ selectedBooking.organizer_name || '未知' }}</span>
          </div>
          <div class="detail-item">
            <span class="label">⏰ 时间</span>
            <span class="value">{{ formatHour(selectedBooking.start_time) }} ~ {{ formatHour(selectedBooking.end_time) }}</span>
          </div>
          <div class="detail-item">
            <span class="label">📅 时长</span>
            <span class="value">{{ calcDuration(selectedBooking) }} 分钟</span>
          </div>
        </div>
        <el-button type="primary" style="width: 100%; margin-top: 24px;" @click="goToDetail">
          查看完整详情
        </el-button>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getTimeline } from '@/api/report'
import dayjs from 'dayjs'

const router = useRouter()
const loading = ref(false)
const selectedDate = ref(dayjs().format('YYYY-MM-DD'))
const timelineGroups = ref([])
const showDrawer = ref(false)
const selectedBooking = ref(null)

const isToday = computed(() => selectedDate.value === dayjs().format('YYYY-MM-DD'))

const nowLineLeft = computed(() => {
  const now = dayjs()
  const dayStart = dayjs(selectedDate.value).startOf('day')
  const minutes = now.diff(dayStart, 'minute')
  return `${(minutes / 1440) * 100}%`
})

const totalMeetingCount = computed(() => {
  return timelineGroups.value.reduce((sum, g) => sum + g.bookings.length, 0)
})

function formatHour(time) {
  if (!time) return ''
  return dayjs(time).format('HH:mm')
}

function calcDuration(booking) {
  if (!booking.start_time || !booking.end_time) return 0
  return dayjs(booking.end_time).diff(dayjs(booking.start_time), 'minute')
}

function calcBlockStyle(booking) {
  const start = dayjs(booking.start_time)
  const end = dayjs(booking.end_time)
  const dayStart = dayjs(selectedDate.value).startOf('day')

  const startMinutes = Math.max(0, start.diff(dayStart, 'minute'))
  const duration = end.diff(start, 'minute')

  return {
    left: `${(startMinutes / 1440) * 100}%`,
    width: `${Math.max((duration / 1440) * 100, 1.5)}%`,
  }
}

async function fetchTimeline() {
  loading.value = true
  try {
    const res = await getTimeline(selectedDate.value)
    const data = res.data || []

    const now = dayjs()

    const groupMap = {}
    data.forEach(item => {
      const roomId = item.resource_id
      if (!groupMap[roomId]) {
        groupMap[roomId] = {
          id: roomId,
          name: item.room_name,
          capacity: item.capacity || '',
          bookings: [],
        }
      }
      item.isPast = dayjs(item.end_time).isBefore(now)
      groupMap[roomId].bookings.push(item)
    })

    Object.values(groupMap).forEach(group => {
      const totalMinutes = group.bookings.reduce((sum, b) => {
        return sum + dayjs(b.end_time).diff(dayjs(b.start_time), 'minute')
      }, 0)
      group.utilization = Math.min(100, Math.round((totalMinutes / 1440) * 100))
    })

    timelineGroups.value = Object.values(groupMap)
  } finally {
    loading.value = false
  }
}

function showBookingDetail(booking) {
  selectedBooking.value = booking
  showDrawer.value = true
}

function goToDetail() {
  showDrawer.value = false
  if (selectedBooking.value?.biz_id) {
    router.push(`/meeting/detail/${selectedBooking.value.biz_id}`)
  }
}

onMounted(fetchTimeline)
</script>

<style scoped>
.timeline-container {
  display: flex;
  min-height: 300px;
  position: relative;
}

.room-labels {
  width: 130px;
  flex-shrink: 0;
  border-right: 1px solid var(--border);
}

.room-label {
  height: 60px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 0 12px;
  border-bottom: 1px solid var(--border);
  background: white;
}
.room-label.header-row {
  background: #f8f9fa;
  font-weight: 600;
  height: 40px;
  justify-content: center;
  font-size: 13px;
  color: var(--text-secondary);
}
.room-name-text {
  font-weight: 600;
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.room-meta {
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 1px;
}
.room-utilization {
  font-size: 11px;
  color: var(--text-muted);
}

.timeline-grid {
  flex: 1;
  overflow-x: auto;
  min-width: 800px;
}

.time-scale {
  display: flex;
  height: 40px;
  background: #f8f9fa;
  border-bottom: 1px solid var(--border);
  position: sticky;
  top: 0;
  z-index: 5;
}

.time-slot {
  min-width: 60px;
  flex: 1;
  font-size: 11px;
  color: var(--text-muted);
  display: flex;
  align-items: center;
  justify-content: flex-start;
  padding-left: 4px;
  border-left: 1px solid var(--border);
}

.timeline-rows {
  position: relative;
}

.timeline-row {
  height: 60px;
  position: relative;
  border-bottom: 1px solid var(--border);
  background: repeating-linear-gradient(
    90deg,
    transparent,
    transparent calc(100% / 24 - 1px),
    var(--border) calc(100% / 24 - 1px),
    var(--border) calc(100% / 24)
  );
}

.now-line {
  position: absolute;
  top: 0;
  bottom: 0;
  width: 2px;
  background: #ef476f;
  z-index: 5;
  pointer-events: none;
}
.now-line::before {
  content: '';
  position: absolute;
  top: -4px;
  left: -4px;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #ef476f;
}

.booking-block {
  position: absolute;
  top: 4px;
  bottom: 4px;
  background: linear-gradient(135deg, #4361ee, #4895ef);
  border-radius: 6px;
  padding: 4px 8px;
  cursor: pointer;
  min-width: 24px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  overflow: hidden;
  transition: opacity 0.2s, transform 0.2s;
  z-index: 2;
  border: 1px solid rgba(255,255,255,0.2);
}
.booking-block:hover {
  opacity: 0.9;
  transform: scaleY(1.08);
  z-index: 10;
  box-shadow: 0 4px 16px rgba(67,97,238,0.3);
}
.booking-block.booking-past {
  background: linear-gradient(135deg, #a0a0a0, #c0c0c0);
  opacity: 0.6;
}
.booking-title {
  font-size: 12px;
  font-weight: 600;
  color: white;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  line-height: 1.3;
}
.booking-time {
  font-size: 10px;
  color: rgba(255,255,255,0.85);
  white-space: nowrap;
}
.booking-org {
  font-size: 10px;
  color: rgba(255,255,255,0.7);
  white-space: nowrap;
}

.drawer-content {
  padding: 8px 0;
}
.detail-section {
  display: flex;
  flex-direction: column;
  gap: 0;
}
.detail-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 0;
  border-bottom: 1px solid var(--border);
}
.detail-item:last-child {
  border-bottom: none;
}
.detail-item .label {
  font-size: 12px;
  color: var(--text-muted);
}
.detail-item .value {
  font-size: 15px;
  color: var(--text-primary);
  font-weight: 500;
}
</style>

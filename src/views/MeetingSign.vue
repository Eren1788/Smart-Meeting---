<template>
  <div class="page-container" style="display: flex; justify-content: center;">
    <div style="width: 100%; max-width: 480px;">
      <div class="page-header" style="text-align: center;">
        <el-button text :icon="ArrowLeft" @click="$router.back()" style="position: absolute; left: 24px;">返回</el-button>
        <h2>会议签到</h2>
        <p>完成签到以开始会议</p>
      </div>

      <el-card v-loading="loading">
        <!-- 会议信息 -->
        <div style="text-align: center; padding: 20px 0;">
          <div style="font-size: 48px; margin-bottom: 12px;">
            {{ signStatus?.checkInStatus === 1 ? '✅' : '⏳' }}
          </div>
          <h3 style="margin-bottom: 8px;">{{ meeting.title }}</h3>
          <p style="color: var(--text-secondary); font-size: 13px;">
            {{ meeting.startTime }} ~ {{ meeting.endTime }}
          </p>
        </div>

        <el-divider />

        <!-- 签到状态 -->
        <div style="margin-bottom: 24px;">
          <div class="sign-row">
            <span>组织者签到</span>
            <el-tag :type="signStatus?.checkInStatus === 1 ? 'success' : 'warning'" effect="dark">
              {{ signStatus?.checkInStatus === 1 ? '已签到' : '未签到' }}
            </el-tag>
          </div>
          <div class="sign-row">
            <span>会议状态</span>
            <el-tag :type="statusType">{{ statusLabel }}</el-tag>
          </div>
        </div>

        <!-- 签到按钮 -->
        <div style="display: flex; flex-direction: column; gap: 12px;">
          <el-button
            type="primary"
            size="large"
            :icon="Select"
            :disabled="signStatus?.checkInStatus === 1"
            :loading="signingOrg"
            style="height: 48px; font-size: 16px;"
            @click="handleOrganizerSign"
          >
            {{ signStatus?.checkInStatus === 1 ? '已签到' : '组织者签到' }}
          </el-button>

          <el-button
            type="success"
            plain
            size="large"
            :icon="User"
            :loading="signingAttendee"
            style="height: 48px; font-size: 16px;"
            @click="handleAttendeeSign"
          >
            参会人签到
          </el-button>
        </div>

        <!-- 参会人列表 -->
        <el-divider>参会人员</el-divider>
        <div v-for="user in attendees" :key="user.id" class="attendee-item">
          <el-avatar :size="28">{{ (user.nickname || '?')[0] }}</el-avatar>
          <span style="flex: 1; font-size: 13px;">{{ user.nickname || '未知' }}</span>
          <el-tag v-if="user.signStatus === 1" type="success" size="small">已签到</el-tag>
          <el-tag v-else type="warning" size="small">未签到</el-tag>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getMeetingDetail, getSignStatus, checkIn, attendeeSign } from '@/api/booking'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Select, User } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const meetingId = computed(() => route.params.id)

const loading = ref(true)
const signingOrg = ref(false)
const signingAttendee = ref(false)
const meeting = ref({})
const signStatus = ref(null)
const attendees = ref([])

const statusMap = {
  0: { label: '待开始', type: 'primary' },
  1: { label: '进行中', type: 'success' },
  2: { label: '已结束', type: 'info' },
  3: { label: '已释放', type: 'danger' },
}
const statusType = computed(() => statusMap[meeting.value.status]?.type || 'info')
const statusLabel = computed(() => statusMap[meeting.value.status]?.label || '未知')

async function fetchData() {
  loading.value = true
  try {
    const [detailRes, signRes] = await Promise.all([
      getMeetingDetail(meetingId.value),
      getSignStatus(meetingId.value),
    ])
    meeting.value = detailRes.data || {}
    signStatus.value = signRes.data || {}

    // 尝试从详情中找参会人
    if (meeting.value.attendees) {
      attendees.value = meeting.value.attendees
    }
  } finally {
    loading.value = false
  }
}

async function handleOrganizerSign() {
  signingOrg.value = true
  try {
    await checkIn(meetingId.value)
    ElMessage.success('签到成功，会议开始！')
    fetchData()
  } finally {
    signingOrg.value = false
  }
}

async function handleAttendeeSign() {
  signingAttendee.value = true
  try {
    await attendeeSign(meetingId.value)
    ElMessage.success('签到成功')
    fetchData()
  } finally {
    signingAttendee.value = false
  }
}

onMounted(fetchData)
</script>

<style scoped>
.sign-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  font-size: 14px;
}
.attendee-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 0;
}
</style>

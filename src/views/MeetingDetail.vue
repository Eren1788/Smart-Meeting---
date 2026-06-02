<template>
  <div class="page-container">
    <div class="page-header">
      <div style="display: flex; align-items: center; gap: 12px;">
        <el-button text :icon="ArrowLeft" @click="$router.back()">返回</el-button>
        <h2 style="margin: 0;">会议详情</h2>
      </div>
    </div>

    <el-row :gutter="24" v-loading="loading">
      <!-- 左侧：基本信息 -->
      <el-col :span="16">
        <el-card style="margin-bottom: 24px;">
          <template #header>
            <div style="display: flex; justify-content: space-between; align-items: center;">
              <span style="font-weight: 600; font-size: 16px;">📋 {{ meeting.title }}</span>
              <el-tag :type="statusType" effect="dark">{{ statusLabel }}</el-tag>
            </div>
          </template>

          <el-descriptions :column="2" border>
            <el-descriptions-item label="组织者" :span="2">
              <el-tag type="primary" effect="plain">{{ meeting.organizerName || '我' }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="开始时间">{{ meeting.startTime }}</el-descriptions-item>
            <el-descriptions-item label="结束时间">{{ meeting.endTime }}</el-descriptions-item>
            <el-descriptions-item label="会议室">{{ meeting.roomName || '未知' }}</el-descriptions-item>
            <el-descriptions-item label="位置">{{ meeting.roomLocation || '未指定' }}</el-descriptions-item>
            <el-descriptions-item label="容量">{{ meeting.roomCapacity || '-' }}人</el-descriptions-item>
            <el-descriptions-item label="签到状态">
              <el-tag :type="meeting.checkInStatus === 1 ? 'success' : 'warning'" size="small">
                {{ meeting.checkInStatus === 1 ? '已签到' : '未签到' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="创建时间" :span="2">{{ meeting.createTime || '未记录' }}</el-descriptions-item>
          </el-descriptions>

          <div v-if="meeting.content" style="margin-top: 16px;">
            <h4 style="margin-bottom: 8px; color: var(--text-secondary);">📝 会议内容</h4>
            <p style="color: var(--text-primary); line-height: 1.6;">{{ meeting.content }}</p>
          </div>
        </el-card>

        <!-- 会议纪要 -->
        <el-card>
          <template #header>
            <div style="display: flex; justify-content: space-between; align-items: center;">
              <span style="font-weight: 600; font-size: 16px;">📄 会议纪要</span>
              <div style="display: flex; gap: 8px;">
                <el-button size="small" :icon="Edit" @click="$router.push(`/minutes/edit/${meetingId}`)">
                  编辑纪要
                </el-button>
                <el-button size="small" type="primary" :icon="Reading" @click="$router.push(`/minutes/detail/${meetingId}`)">
                  查看详情
                </el-button>
              </div>
            </div>
          </template>
          <el-empty v-if="!minutes" description="暂无会议纪要" :image-size="80" />
          <div v-else>
            <p style="color: var(--text-secondary); line-height: 1.6;">
              {{ minutes.content?.substring(0, 200) }}{{ minutes.content?.length > 200 ? '...' : '' }}
            </p>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：操作和参会人 -->
      <el-col :span="8">
        <!-- 操作面板 -->
        <el-card style="margin-bottom: 24px;">
          <template #header>
            <span style="font-weight: 600;">⚡ 快捷操作</span>
          </template>
          <div style="display: flex; flex-direction: column; gap: 12px;">
            <!-- 组织者：开始签到 -->
            <el-button
              v-if="isOrganizer && meeting.status === 0 && meeting.checkInStatus === 0"
              type="success"
              size="large"
              :icon="Select"
              style="width: 100%;"
              @click="handleOrganizerSign"
              :loading="signing"
            >
              开始签到
            </el-button>
            <!-- 参会人：参会签到（仅会议进行中） -->
            <el-button
              v-if="isAttendee && meeting.status === 1 && myAttendeeStatus === 0"
              type="warning"
              size="large"
              :icon="Select"
              style="width: 100%;"
              @click="handleAttendeeSign"
              :loading="signing"
            >
              参会签到
            </el-button>
            <!-- 组织者：取消会议（待开始或进行中均可取消） -->
            <el-button
              v-if="isOrganizer && (meeting.status === 0 || meeting.status === 1)"
              type="danger"
              plain
              :icon="Close"
              style="width: 100%;"
              @click="handleCancel"
            >
              取消会议
            </el-button>
            <!-- 组织者：编辑时间 -->
            <el-button
              v-if="isOrganizer && (meeting.status === 0 || meeting.status === 1)"
              type="warning"
              plain
              :icon="Edit"
              style="width: 100%;"
              @click="showEditDialog = true"
            >
              调整时间
            </el-button>
            <!-- 组织者：结束会议（仅进行中） -->
            <el-button
              v-if="isOrganizer && meeting.status === 1"
              type="danger"
              plain
              :icon="CircleCheck"
              style="width: 100%;"
              @click="handleEndMeeting"
            >
              结束会议
            </el-button>
            <el-button
              type="primary"
              plain
              :icon="MagicStick"
              style="width: 100%;"
              @click="handleAiSummary"
              :loading="aiLoading"
            >
              AI生成摘要
            </el-button>
          </div>
        </el-card>

        <!-- 参会人员 -->
        <el-card>
          <template #header>
            <span style="font-weight: 600;">👥 参会人员</span>
          </template>
          <div v-if="attendees.length === 0" style="text-align: center; color: var(--text-muted); padding: 20px;">
            暂无参会人员
          </div>
          <div v-for="user in attendees" :key="user.id" class="attendee-item">
            <el-avatar :size="32" style="background: var(--primary);">
              {{ (user.nickname || '?')[0] }}
            </el-avatar>
            <div style="flex: 1;">
              <div style="font-weight: 500; font-size: 13px;">{{ user.nickname || '未知用户' }}</div>
              <div style="font-size: 12px; color: var(--text-muted);">{{ user.department || '' }}</div>
            </div>
            <el-tag v-if="user.signStatus === 1" type="success" size="small" effect="plain">已签到</el-tag>
            <el-tag v-else type="warning" size="small" effect="plain">未签到</el-tag>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 调整时间对话框 -->
    <el-dialog v-model="showEditDialog" title="调整会议时间" width="450px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="开始时间">
          <el-date-picker
            v-model="editStartTime"
            type="datetime"
            placeholder="选择新的开始时间"
            style="width: 100%;"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker
            v-model="editEndTime"
            type="datetime"
            placeholder="选择新的结束时间"
            style="width: 100%;"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEditDialog = false">取消</el-button>
        <el-button type="primary" :loading="updatingTime" @click="handleUpdateTime">保存修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { getMeetingDetail, cancelMeeting, checkIn, attendeeSign, updateMeetingTime, endMeeting } from '@/api/booking'
import { getMinutesDetail, generateAiSummary } from '@/api/minutes'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Edit, Reading, Select, Close, MagicStick, CircleCheck } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const meetingId = computed(() => route.params.id)

const loading = ref(true)
const aiLoading = ref(false)
const signing = ref(false)
const meeting = ref({})
const showEditDialog = ref(false)
const editStartTime = ref('')
const editEndTime = ref('')
const updatingTime = ref(false)
const minutes = ref(null)
const attendees = ref([])

const statusMap = {
  0: { label: '待开始', type: 'primary' },
  1: { label: '进行中', type: 'success' },
  2: { label: '已结束', type: 'info' },
  3: { label: '已释放', type: 'danger' },
}

const statusType = computed(() => statusMap[meeting.value.status]?.type || 'info')
const statusLabel = computed(() => statusMap[meeting.value.status]?.label || '未知')

const isOrganizer = computed(() => userStore.userId === meeting.value.organizerId)
const isAttendee = computed(() => attendees.value.some(a => a.userId === userStore.userId))
const myAttendeeStatus = computed(() => {
  const me = attendees.value.find(a => a.userId === userStore.userId)
  return me ? me.signStatus : null
})

async function fetchDetail() {
  loading.value = true
  try {
    const res = await getMeetingDetail(meetingId.value)
    meeting.value = res.data || {}

    // 获取参会人
    if (meeting.value.attendees) {
      attendees.value = meeting.value.attendees
    }
  } catch {
    // 请求失败由拦截器处理
  } finally {
    loading.value = false
  }
}

async function fetchMinutes() {
  try {
    const res = await getMinutesDetail(meetingId.value)
    minutes.value = res.data
  } catch {}
}

async function handleCancel() {
  try {
    await ElMessageBox.confirm('确定取消该会议吗？', '取消会议', {
      type: 'warning',
      confirmButtonText: '确定取消',
      cancelButtonText: '再想想',
    })
    await cancelMeeting(meetingId.value)
    ElMessage.success('会议已取消')
    fetchDetail()
  } catch {}
}

async function handleUpdateTime() {
  if (!editStartTime.value || !editEndTime.value) {
    ElMessage.warning('请选择新的开始和结束时间')
    return
  }
  updatingTime.value = true
  try {
    await updateMeetingTime(meetingId.value, {
      startTime: editStartTime.value,
      endTime: editEndTime.value,
    })
    ElMessage.success('会议时间已调整')
    showEditDialog.value = false
    fetchDetail()
  } finally {
    updatingTime.value = false
  }
}

async function handleOrganizerSign() {
  signing.value = true
  try {
    await checkIn(meetingId.value)
    ElMessage.success('签到成功，会议已开始')
    fetchDetail()
  } finally {
    signing.value = false
  }
}

async function handleAttendeeSign() {
  signing.value = true
  try {
    await attendeeSign(meetingId.value)
    ElMessage.success('签到成功')
    fetchDetail()
  } finally {
    signing.value = false
  }
}

async function handleEndMeeting() {
  try {
    await ElMessageBox.confirm('确定结束该会议吗？会议结束后将释放会议室资源。', '结束会议', {
      type: 'warning',
      confirmButtonText: '确定结束',
      cancelButtonText: '取消',
    })
    await endMeeting(meetingId.value)
    ElMessage.success('会议已结束')
    fetchDetail()
  } catch {}
}

async function handleAiSummary() {
  aiLoading.value = true
  try {
    const res = await generateAiSummary(meetingId.value)
    minutes.value = res.data
    ElMessage.success('AI摘要已生成')
  } catch {
    ElMessage.warning('AI摘要生成失败，请先录入会议内容')
  } finally {
    aiLoading.value = false
  }
}

onMounted(() => {
  fetchDetail()
  fetchMinutes()
})
</script>

<style scoped>
.attendee-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px solid var(--border);
}
.attendee-item:last-child {
  border-bottom: none;
}
</style>

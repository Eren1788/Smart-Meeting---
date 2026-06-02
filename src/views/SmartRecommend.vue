<template>
  <div class="page-container">
    <div class="page-header">
      <h2>智能推荐</h2>
      <p>根据人数、时间和设备需求，智能匹配最适合的会议室</p>
    </div>

    <el-row :gutter="24">
      <!-- 左侧：筛选条件 -->
      <el-col :span="8">
        <el-card>
          <template #header>
            <span style="font-weight: 600;">🔍 筛选条件</span>
          </template>

          <el-form :model="filters" label-position="top">
            <el-form-item label="参会人数">
              <el-input-number
                v-model="filters.requiredCapacity"
                :min="1"
                :max="500"
                style="width: 100%;"
                placeholder="输入人数"
              />
            </el-form-item>

            <el-form-item label="开始时间">
              <el-date-picker
                v-model="filters.startTime"
                type="datetime"
                placeholder="选择开始时间"
                style="width: 100%;"
                value-format="YYYY-MM-DD HH:mm:ss"
              />
            </el-form-item>

            <el-form-item label="结束时间">
              <el-date-picker
                v-model="filters.endTime"
                type="datetime"
                placeholder="选择结束时间"
                style="width: 100%;"
                value-format="YYYY-MM-DD HH:mm:ss"
              />
            </el-form-item>

            <el-form-item label="所需设备">
              <el-select
                v-model="filters.requiredDeviceIds"
                multiple
                placeholder="选择设备（可多选）"
                style="width: 100%;"
              >
                <el-option
                  v-for="device in devices"
                  :key="device.id"
                  :label="device.name"
                  :value="device.id"
                />
              </el-select>
            </el-form-item>

            <el-form-item>
              <el-button
                type="primary"
                size="large"
                :icon="Search"
                style="width: 100%;"
                :loading="searching"
                @click="handleSearch"
              >
                智能匹配
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <!-- 右侧：推荐结果 -->
      <el-col :span="16">
        <el-card v-loading="searching">
          <template #header>
            <div style="display: flex; justify-content: space-between; align-items: center;">
              <span style="font-weight: 600;">💡 推荐结果</span>
              <el-tag v-if="results.length > 0" type="success">
                共 {{ results.length }} 间可用
              </el-tag>
            </div>
          </template>

          <el-empty v-if="!searched" description="请填写条件并点击「智能匹配」" :image-size="100" />
          <el-empty v-else-if="results.length === 0" description="未找到符合条件会议室" :image-size="100" />

          <div v-for="room in results" :key="room.id" class="room-card" :class="{ 'room-occupied': !room.available }">
            <div class="room-info">
              <div class="room-name">
                <el-icon :color="room.available ? 'var(--primary)' : 'var(--danger)'"><OfficeBuilding /></el-icon>
                {{ room.name }}
              </div>
              <div class="room-meta">
                <el-tag size="small">{{ room.capacity }}人</el-tag>
                <span>📍 {{ room.location || '未指定位置' }}</span>
                <el-tag v-if="!room.available" type="danger" size="small" effect="dark">使用中</el-tag>
                <el-tag v-else type="success" size="small" effect="dark">空闲</el-tag>
              </div>
            </div>
            <div class="room-actions">
              <el-button v-if="room.available" type="primary" :icon="Plus" @click="quickBook(room)">
                一键预约
              </el-button>
              <el-button v-else type="warning" :icon="Plus" @click="handleQueueBook(room)">
                排队预约
              </el-button>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 排队预约对话框 -->
    <el-dialog v-model="showQueueDialog" title="排队预约" width="500px" destroy-on-close>
      <el-form :model="bookForm" label-position="top">
        <el-form-item label="会议主题">
          <el-input v-model="bookForm.title" placeholder="请输入会议主题" />
        </el-form-item>
        <el-form-item label="会议室">
          <el-input :model-value="selectedRoom?.name" disabled />
        </el-form-item>
        <el-form-item label="会议内容">
          <el-input v-model="bookForm.content" type="textarea" :rows="3" placeholder="请输入会议内容（可选）" />
        </el-form-item>
        <el-form-item label="参会人">
          <el-select
            v-model="bookForm.attendeeUserIds"
            multiple
            placeholder="请选择参会人员"
            style="width: 100%;"
            filterable
          >
            <el-option
              v-for="user in users"
              :key="user.id"
              :label="`${user.nickname}（${user.department || '无部门'}）`"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showQueueDialog = false">取消</el-button>
        <el-button type="warning" :loading="booking" @click="confirmQueue">确认排队</el-button>
      </template>
    </el-dialog>

    <!-- 快速预约对话框 -->
    <el-dialog v-model="showBookDialog" title="快速预约" width="500px" destroy-on-close>
      <el-form :model="bookForm" label-position="top">
        <el-form-item label="会议主题">
          <el-input v-model="bookForm.title" placeholder="请输入会议主题" />
        </el-form-item>
        <el-form-item label="会议室">
          <el-input :model-value="selectedRoom?.name" disabled />
        </el-form-item>
        <el-form-item label="参会人">
          <el-select
            v-model="bookForm.attendeeUserIds"
            multiple
            placeholder="请选择参会人员"
            style="width: 100%;"
            filterable
          >
            <el-option
              v-for="user in users"
              :key="user.id"
              :label="`${user.nickname}（${user.department || '无部门'}）`"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBookDialog = false">取消</el-button>
        <el-button type="primary" :loading="booking" @click="confirmBook">确认预约</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { smartRecommend } from '@/api/resource'
import { createMeeting, queueBooking } from '@/api/booking'
import { getDeviceList } from '@/api/resource'
import { getUserList } from '@/api/auth'
import { Search, Plus, OfficeBuilding } from '@element-plus/icons-vue'
import dayjs from 'dayjs'

const router = useRouter()
const searching = ref(false)
const searched = ref(false)
const results = ref([])
const devices = ref([])
const showBookDialog = ref(false)
const showQueueDialog = ref(false)
const selectedRoom = ref(null)
const booking = ref(false)

const filters = reactive({
  requiredCapacity: 10,
  startTime: '',
  endTime: '',
  requiredDeviceIds: [],
})

const bookForm = reactive({
  title: '',
  content: '',
  attendeeUserIds: [],
})

const users = ref([])

async function fetchDevices() {
  try {
    const res = await getDeviceList()
    devices.value = res.data || []
  } catch {}
}

async function fetchUsers() {
  try {
    const res = await getUserList()
    users.value = res.data || []
  } catch {}
}

async function handleSearch() {
  if (!filters.startTime || !filters.endTime) {
    ElMessage.warning('请选择时间段')
    return
  }
  searching.value = true
  searched.value = true
  try {
    const res = await smartRecommend({
      requiredCapacity: filters.requiredCapacity,
      startTime: dayjs(filters.startTime).format('YYYY-MM-DD HH:mm:ss'),
      endTime: dayjs(filters.endTime).format('YYYY-MM-DD HH:mm:ss'),
      requiredDeviceIds: filters.requiredDeviceIds,
    })
    results.value = res.data || []
    if (results.value.length === 0) {
      ElMessage.info('未找到完全符合条件的会议室')
    }
  } finally {
    searching.value = false
  }
}

function quickBook(room) {
  selectedRoom.value = room
  bookForm.title = ''
  bookForm.attendeeUserIds = []
  showBookDialog.value = true
}

async function handleQueueBook(room) {
  selectedRoom.value = room
  bookForm.title = ''
  bookForm.content = ''
  bookForm.attendeeUserIds = []
  showQueueDialog.value = true
}

async function confirmQueue() {
  if (!bookForm.title) {
    ElMessage.warning('请输入会议主题')
    return
  }
  booking.value = true
  try {
    const payload = {
      title: bookForm.title,
      content: bookForm.content || '',
      roomId: selectedRoom.value.id,
      startTime: dayjs(filters.startTime).format('YYYY-MM-DD HH:mm:ss'),
      endTime: dayjs(filters.endTime).format('YYYY-MM-DD HH:mm:ss'),
      attendeeUserIds: bookForm.attendeeUserIds,
    }
    await queueBooking(payload)
    showQueueDialog.value = false
    ElMessage.success('排队预约成功！会议室空闲后将自动为您预约，请留意通知消息。')
  } catch (err) {
    const msg = err?.response?.data?.message || err?.message || ''
    if (msg) ElMessage.warning(msg)
  } finally {
    booking.value = false
  }
}

async function confirmBook() {
  if (!bookForm.title) {
    ElMessage.warning('请输入会议主题')
    return
  }
  booking.value = true
  const payload = {
    title: bookForm.title,
    content: '',
    roomId: selectedRoom.value.id,
    startTime: dayjs(filters.startTime).format('YYYY-MM-DD HH:mm:ss'),
    endTime: dayjs(filters.endTime).format('YYYY-MM-DD HH:mm:ss'),
    attendeeUserIds: bookForm.attendeeUserIds,
  }
  try {
    await createMeeting(payload)
    ElMessage.success('预约成功')
    showBookDialog.value = false
    router.push('/meeting')
  } catch (err) {
    // 预约失败（冲突），询问是否排队
    const msg = err?.response?.data?.message || err?.message || ''
    if (msg.includes('占用') || msg.includes('冲突')) {
      try {
        const { ElMessageBox } = await import('element-plus')
        await ElMessageBox.confirm(
          '该时段会议室已被占用，是否加入排队？系统将在会议室空闲时自动为您预约。',
          '会议室忙碌',
          { confirmButtonText: '加入排队', cancelButtonText: '取消', type: 'warning' }
        )
        await queueBooking({ ...payload, attendeeUserIds: bookForm.attendeeUserIds })
        ElMessage.success('已加入排队，会议室空闲后将自动预约')
        showBookDialog.value = false
      } catch {}
    }
  } finally {
    booking.value = false
  }
}

onMounted(() => {
  fetchDevices()
  fetchUsers()
})
</script>

<style scoped>
.room-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  margin-bottom: 12px;
  transition: var(--transition);
}
.room-card:hover {
  border-color: var(--primary);
  box-shadow: 0 2px 8px rgba(67,97,238,0.1);
}
.room-name {
  font-weight: 600;
  font-size: 15px;
  margin-bottom: 6px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.room-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 13px;
  color: var(--text-secondary);
  flex-wrap: wrap;
}
.room-occupied {
  border-color: var(--danger) !important;
  background: #fff5f5;
}
</style>

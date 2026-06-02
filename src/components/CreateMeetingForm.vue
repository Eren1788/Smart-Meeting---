<template>
  <el-form
    ref="formRef"
    :model="form"
    :rules="rules"
    label-width="80px"
    style="padding: 8px 0;"
  >
    <el-form-item label="会议主题" prop="title">
      <el-input v-model="form.title" placeholder="请输入会议主题" maxlength="100" show-word-limit />
    </el-form-item>

    <el-form-item label="会议内容" prop="content">
      <el-input
        v-model="form.content"
        type="textarea"
        :rows="3"
        placeholder="请输入会议内容描述（可选）"
      />
    </el-form-item>

    <el-form-item label="会议室" prop="roomId">
      <el-select v-model="form.roomId" placeholder="请选择会议室" style="width: 100%;" @focus="fetchRooms">
        <el-option
          v-for="room in rooms"
          :key="room.id"
          :label="`${room.name}（容量:${room.capacity}人）`"
          :value="room.id"
        />
      </el-select>
    </el-form-item>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker
            v-model="form.startTime"
            type="datetime"
            placeholder="选择开始时间"
            style="width: 100%;"
            :disabled-date="disablePast"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="结束时间" prop="endTime">
          <el-date-picker
            v-model="form.endTime"
            type="datetime"
            placeholder="选择结束时间"
            style="width: 100%;"
            :disabled-date="disablePast"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
      </el-col>
    </el-row>

    <el-form-item label="参会人" prop="attendeeUserIds">
      <el-select
        v-model="form.attendeeUserIds"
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

    <el-form-item label=" " style="margin-bottom: 0;">
      <div style="display: flex; gap: 12px; width: 100%;">
        <el-button @click="$emit('cancel')" style="flex: 1;">取消</el-button>
        <el-button type="primary" :loading="submitting" :disabled="submitting" @click="handleSubmit" style="flex: 2;">
          {{ submitting ? '正在创建...' : '创建会议' }}
        </el-button>
      </div>
    </el-form-item>
  </el-form>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { createMeeting } from '@/api/booking'
import { getRoomList } from '@/api/resource'
import { getUserList } from '@/api/auth'
import dayjs from 'dayjs'

const emit = defineEmits(['success', 'cancel'])

const formRef = ref(null)
const submitting = ref(false)
const rooms = ref([])
const users = ref([])

const form = reactive({
  title: '',
  content: '',
  roomId: null,
  startTime: '',
  endTime: '',
  attendeeUserIds: [],
})

const rules = {
  title: [{ required: true, message: '请输入会议主题', trigger: 'blur' }],
  roomId: [{ required: true, message: '请选择会议室', trigger: 'change' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }],
}

function disablePast(time) {
  return time.getTime() < Date.now() - 86400000
}

async function fetchRooms() {
  try {
    const res = await getRoomList()
    rooms.value = res.data || []
  } catch {}
}

async function fetchUsers() {
  try {
    const res = await getUserList()
    users.value = res.data || []
  } catch {}
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  if (dayjs(form.endTime).isBefore(dayjs(form.startTime))) {
    ElMessage.warning('结束时间不能早于开始时间')
    return
  }

  submitting.value = true
  try {
    const payload = {
      ...form,
      startTime: dayjs(form.startTime).format('YYYY-MM-DD HH:mm:ss'),
      endTime: dayjs(form.endTime).format('YYYY-MM-DD HH:mm:ss'),
    }
    await createMeeting(payload)
    ElMessage.success('会议创建成功')
    emit('success')
  } catch {
    // 错误已在拦截器中处理
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  fetchRooms()
  fetchUsers()
})
</script>

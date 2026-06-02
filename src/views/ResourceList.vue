<template>
  <div class="page-container">
    <div class="page-header">
      <h2>资源中心</h2>
      <p>查看所有会议室、设备资源及其状态</p>
    </div>

    <!-- 资源入口卡片 -->
    <el-row :gutter="16" style="margin-bottom: 24px;">
      <el-col :span="6" v-for="item in resourceTypes" :key="item.type">
        <el-card :body-style="{ padding: '0' }" style="cursor: pointer;" @click="activeType = item.type">
          <div style="padding: 24px; text-align: center;" :style="activeType === item.type ? { background: item.bg + '10', borderLeft: `3px solid ${item.bg}` } : {}">
            <div style="font-size: 36px; margin-bottom: 8px;">{{ item.icon }}</div>
            <div style="font-weight: 600; margin-bottom: 4px;">{{ item.label }}</div>
            <div style="font-size: 12px; color: var(--text-muted);">{{ item.desc }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 会议室列表 -->
    <el-card v-loading="loading">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <span style="font-weight: 600;">{{ currentTypeIcon }} {{ currentTypeLabel }}</span>
          <div style="display: flex; gap: 8px; align-items: center;">
            <el-tag type="primary" effect="plain">
              共 {{ rooms.length }} 间
            </el-tag>
            <el-button v-if="userStore.isAdmin" type="primary" size="small" :icon="Plus" @click="handleAdd">新增</el-button>
          </div>
        </div>
      </template>

      <el-row :gutter="16">
        <el-col
          v-for="room in rooms"
          :key="room.id"
          :xs="24" :sm="12" :md="8" :lg="6"
          style="margin-bottom: 16px;"
        >
          <el-card :body-style="{ padding: '0' }" shadow="hover" class="resource-card">
            <div :style="cardHeaderStyle(room.type)">
              <span style="font-size: 48px;">{{ getTypeIcon(room.type) }}</span>
            </div>
            <div style="padding: 16px;">
              <h4 style="margin-bottom: 8px;">{{ room.name }}</h4>
              <div style="display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 8px;">
                <el-tag size="small" effect="plain">{{ room.capacity }}人</el-tag>
                <el-tag
                  size="small"
                  :type="room.status === 1 ? 'success' : 'danger'"
                  effect="plain"
                >
                  {{ room.status === 1 ? '可用' : '维护中' }}
                </el-tag>
              </div>
              <div style="font-size: 12px; color: var(--text-secondary);">
                📍 {{ room.location || '未指定位置' }}
              </div>
              <div v-if="userStore.isAdmin" style="margin-top: 10px; display: flex; gap: 6px;">
                <el-button text type="primary" size="small" @click.stop="handleEdit(room)">编辑</el-button>
                <el-button text type="danger" size="small" @click.stop="handleDelete(room)">删除</el-button>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-empty v-if="!loading && rooms.length === 0" description="暂无资源" />
    </el-card>

    <!-- 设备列表 -->
    <el-card style="margin-top: 24px;">
      <template #header>
        <span style="font-weight: 600;">🔧 设备清单</span>
      </template>
      <el-table :data="devices" v-loading="deviceLoading">
        <el-table-column label="设备名称" prop="name" />
        <el-table-column label="设备编码" prop="code" />
      </el-table>
      <el-empty v-if="!deviceLoading && devices.length === 0" description="暂无设备" />
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="showDialog" :title="dialogTitle" width="450px" destroy-on-close>
      <el-form :model="roomForm" label-position="top">
        <el-form-item label="资源名称">
          <el-input v-model="roomForm.name" placeholder="请输入名称" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="roomForm.type" style="width: 100%;">
            <el-option label="会议室" value="ROOM" />
            <el-option label="公务车" value="CAR" />
            <el-option label="培训室" value="TRAINING" />
            <el-option label="共享工位" value="DESK" />
          </el-select>
        </el-form-item>
        <el-form-item label="容纳人数">
          <el-input-number v-model="roomForm.capacity" :min="1" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="位置">
          <el-input v-model="roomForm.location" placeholder="请输入位置" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="roomForm.status" :active-value="1" :inactive-value="0" active-text="可用" inactive-text="维护中" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">{{ editingRoom ? '保存' : '新增' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import { getDeviceList, addResource, updateResource, deleteResource, getResourceList } from '@/api/resource'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'

const userStore = useUserStore()
const loading = ref(false)
const deviceLoading = ref(false)
const rooms = ref([])
const devices = ref([])
const activeType = ref('ROOM')
const showDialog = ref(false)
const editingRoom = ref(null)
const saving = ref(false)
const dialogTitle = ref('')
const roomForm = ref({ name: '', type: 'ROOM', capacity: 10, location: '', status: 1 })

const resourceTypes = [
  { type: 'ROOM', label: '会议室', icon: '🏢', desc: '日常会议专用', bg: '#4361ee' },
  { type: 'CAR', label: '公务车', icon: '🚗', desc: '出行用车申请', bg: '#06d6a0' },
  { type: 'TRAINING', label: '培训室', icon: '📚', desc: '培训教育活动', bg: '#ffd166' },
  { type: 'DESK', label: '共享工位', icon: '💺', desc: '灵活办公空间', bg: '#ef476f' },
]

const currentTypeObj = computed(() => resourceTypes.find(t => t.type === activeType.value))
const currentTypeLabel = computed(() => currentTypeObj.value?.label || '')
const currentTypeIcon = computed(() => currentTypeObj.value?.icon || '🏢')

const typeColorMap = { ROOM: '#667eea', CAR: '#06d6a0', TRAINING: '#ffd166', DESK: '#ef476f' }
function getTypeIcon(type) { return { ROOM: '🏢', CAR: '🚗', TRAINING: '📚', DESK: '💺' }[type] || '🏢' }
function getTypeColor(type) { return typeColorMap[type] || '#667eea' }
function cardHeaderStyle(type) {
  const color = getTypeColor(type)
  return `height: 120px; background: linear-gradient(135deg, ${color}, #764ba2); border-radius: 12px 12px 0 0; display: flex; align-items: center; justify-content: center;`
}

async function fetchByType(type) {
  loading.value = true
  try {
    const res = await getResourceList(type)
    rooms.value = res.data || []
  } finally {
    loading.value = false
  }
}

async function fetchDevices() {
  deviceLoading.value = true
  try {
    const res = await getDeviceList()
    devices.value = res.data || []
  } finally {
    deviceLoading.value = false
  }
}

watch(activeType, () => {
  fetchByType(activeType.value)
})

function handleAdd() {
  editingRoom.value = null
  dialogTitle.value = '新增资源'
  roomForm.value = { name: '', type: activeType.value, capacity: 10, location: '', status: 1 }
  showDialog.value = true
}

function handleEdit(room) {
  editingRoom.value = room
  dialogTitle.value = '编辑资源'
  roomForm.value = { ...room }
  showDialog.value = true
}

async function handleDelete(room) {
  try {
    await ElMessageBox.confirm(`确定删除「${room.name}」吗？`, '确认删除', { type: 'warning' })
    await deleteResource(room.id)
    ElMessage.success('删除成功')
    fetchByType(activeType.value)
  } catch {}
}

async function handleSave() {
  saving.value = true
  try {
    if (editingRoom.value) {
      await updateResource(roomForm.value)
      ElMessage.success('更新成功')
    } else {
      await addResource(roomForm.value)
      ElMessage.success('新增成功')
    }
    showDialog.value = false
    fetchByType(activeType.value)
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  fetchByType('ROOM')
  fetchDevices()
})
</script>

<style scoped>
.resource-card {
  border-radius: 12px;
  overflow: hidden;
  transition: transform 0.2s;
}
.resource-card:hover {
  transform: translateY(-4px);
}
</style>

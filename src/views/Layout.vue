<template>
  <div class="layout-container">
    <!-- 侧边栏 -->
    <aside class="sidebar">
      <div class="sidebar-logo">
        <div class="logo-icon">📋</div>
        <span>Smart Meeting</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        text-color="rgba(255,255,255,0.65)"
        active-text-color="#ffffff"
      >
        <el-menu-item index="/meeting">
          <el-icon><Calendar /></el-icon>
          <span>我的会议</span>
        </el-menu-item>
        <el-menu-item index="/recommend">
          <el-icon><MagicStick /></el-icon>
          <span>智能推荐</span>
        </el-menu-item>
        <el-menu-item index="/resource">
          <el-icon><OfficeBuilding /></el-icon>
          <span>资源中心</span>
        </el-menu-item>
        <el-menu-item index="/timeline">
          <el-icon><Timer /></el-icon>
          <span>时间轴</span>
        </el-menu-item>
        <el-menu-item index="/notice">
          <el-icon><Bell /></el-icon>
          <span style="display: inline-flex; align-items: center; gap: 8px;">
            通知中心
            <el-badge :value="noticeStore.unreadCount" :hidden="noticeStore.unreadCount === 0" class="notice-badge" />
          </span>
        </el-menu-item>
        <el-menu-item index="/report">
          <el-icon><DataAnalysis /></el-icon>
          <span>数据看板</span>
        </el-menu-item>
      </el-menu>

      <!-- 底部用户信息 -->
      <div class="sidebar-footer">
        <el-dropdown trigger="click" @command="handleCommand">
          <div class="user-info">
            <el-avatar :size="32" style="background: var(--primary);">
              {{ userStore.nickname?.[0] || 'U' }}
            </el-avatar>
            <div class="user-text">
              <div class="user-name">{{ userStore.nickname || '用户' }}</div>
              <div class="user-tenant">{{ userStore.tenantName || '' }}</div>
            </div>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">
                <el-icon><User /></el-icon>个人信息
              </el-dropdown-item>
              <el-dropdown-item command="logout" divided style="color: var(--danger);">
                <el-icon><SwitchButton /></el-icon>退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </aside>

    <!-- 主区域 -->
    <div class="main-area">
      <!-- 顶部栏 -->
      <header class="top-bar">
        <div class="top-bar-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="currentTitle">{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="top-bar-right">
          <el-tooltip content="通知中心" placement="bottom">
            <div style="position: relative; display: inline-flex;" @click="$router.push('/notice')" class="notice-btn-wrapper">
              <el-badge :value="noticeStore.unreadCount" :hidden="noticeStore.unreadCount === 0" class="notice-badge-top">
                <div class="notice-btn">
                  <el-icon :size="20" color="#606266"><Bell /></el-icon>
                </div>
              </el-badge>
              <span v-if="noticeStore.unreadCount > 0" class="notice-dot"></span>
            </div>
          </el-tooltip>
          <div style="display: flex; align-items: center; gap: 8px;">
            <el-tag type="primary" effect="plain" size="small" style="border-radius: 20px; padding: 0 8px;">
              {{ userStore.tenantName || '默认企业' }}
            </el-tag>
            <el-tag v-if="userStore.role === 'ADMIN'" type="danger" effect="dark" size="small" style="border-radius: 20px;">
              管理员
            </el-tag>
            <el-tag v-else type="success" effect="plain" size="small" style="border-radius: 20px;">
              {{ userStore.nickname || '用户' }}
            </el-tag>
          </div>
        </div>
      </header>

      <!-- 内容区 -->
      <main class="content-area">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>

    <!-- 个人信息对话框 -->
    <el-dialog v-model="showProfileDialog" title="个人信息" width="420px">
      <el-descriptions :column="1" border style="margin: 8px 0;">
        <el-descriptions-item label="用户名">{{ userStore.nickname || '未设置' }}</el-descriptions-item>
        <el-descriptions-item label="登录账号">{{ userInfo?.username || '未设置' }}</el-descriptions-item>
        <el-descriptions-item label="角色">{{ userStore.role === 'ADMIN' ? '管理员' : '普通用户' }}</el-descriptions-item>
        <el-descriptions-item label="所属部门">{{ userInfo?.department || '未设置' }}</el-descriptions-item>
        <el-descriptions-item label="所属企业">
          <div style="display: flex; align-items: center; gap: 8px;">
            <span>{{ userStore.tenantName || '默认企业' }}</span>
            <el-button v-if="userStore.role === 'ADMIN'" text type="primary" size="small" @click="editTenantName">修改</el-button>
          </div>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 修改企业名称对话框 -->
    <el-dialog v-model="showTenantDialog" title="修改企业名称" width="380px">
      <el-input v-model="tenantNameInput" placeholder="输入新的企业名称" />
      <template #footer>
        <el-button @click="showTenantDialog = false">取消</el-button>
        <el-button type="primary" :loading="savingTenant" @click="handleSaveTenant">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { useNoticeStore } from '@/store/notice'
import { onWsMessage } from '@/utils/websocket'
import { getCurrentUser, updateTenantName } from '@/api/auth'
import { getUnreadCount } from '@/api/notice'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const noticeStore = useNoticeStore()

const activeMenu = computed(() => {
  const path = route.path
  if (path.startsWith('/meeting')) return '/meeting'
  if (path.startsWith('/recommend')) return '/recommend'
  if (path.startsWith('/resource')) return '/resource'
  if (path.startsWith('/timeline')) return '/timeline'
  if (path.startsWith('/notice')) return '/notice'
  if (path.startsWith('/report')) return '/report'
  return '/meeting'
})

const currentTitle = computed(() => route.meta?.title || '')

onMounted(async () => {
  // 获取未读通知数
  try {
    const res = await getUnreadCount()
    noticeStore.setUnreadCount(res.data || 0)
  } catch {}

  // 监听WebSocket新通知
  onWsMessage('*', (data) => {
    if (data.type && data.title) {
      noticeStore.addNotice(data)
    }
  })
})

const showProfileDialog = ref(false)
const showTenantDialog = ref(false)
const tenantNameInput = ref('')
const savingTenant = ref(false)
const userInfo = ref(null)

async function fetchUserInfo() {
  try {
    const res = await getCurrentUser()
    userInfo.value = res.data
  } catch {}
}

function editTenantName() {
  tenantNameInput.value = userStore.tenantName || ''
  showTenantDialog.value = true
}

async function handleSaveTenant() {
  if (!tenantNameInput.value.trim()) return
  savingTenant.value = true
  try {
    await updateTenantName(tenantNameInput.value)
    userStore.tenantName = tenantNameInput.value
    ElMessage.success('企业名称已更新')
    showTenantDialog.value = false
  } catch {
    ElMessage.warning('更新失败')
  } finally {
    savingTenant.value = false
  }
}

function handleCommand(command) {
  if (command === 'profile') {
    showProfileDialog.value = true
    fetchUserInfo()
  } else if (command === 'logout') {
    userStore.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.notice-badge {
  margin-top: -2px;
}
.notice-badge-top {
  display: inline-flex;
}
.notice-btn-wrapper {
  cursor: pointer;
}
.notice-btn {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: #f0f2f5;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
  border: 1px solid transparent;
}
.notice-btn:hover {
  background: #e6f0ff;
  border-color: var(--primary);
  transform: scale(1.05);
}
.notice-btn:active {
  transform: scale(0.95);
}
.notice-dot {
  position: absolute;
  top: 2px;
  right: 2px;
  width: 8px;
  height: 8px;
  background: #ef476f;
  border-radius: 50%;
  border: 2px solid white;
}
.sidebar-footer {
  border-top: 1px solid rgba(255,255,255,0.08);
  padding: 12px 16px;
}
.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 4px;
  border-radius: 8px;
  transition: background 0.2s;
}
.user-info:hover {
  background: rgba(255,255,255,0.08);
}
.user-text {
  flex: 1;
  min-width: 0;
}
.user-name {
  font-size: 13px;
  font-weight: 600;
  color: white;
  line-height: 1.3;
}
.user-tenant {
  font-size: 11px;
  color: rgba(255,255,255,0.45);
  line-height: 1.3;
}
</style>

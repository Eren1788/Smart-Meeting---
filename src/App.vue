<template>
  <router-view />
</template>

<script setup>
import { onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import { initWebSocket } from '@/utils/websocket'

const userStore = useUserStore()

onMounted(async () => {
  // 尝试恢复登录状态
  const token = localStorage.getItem('token')
  if (token) {
    try {
      await userStore.fetchCurrentUser()
      // 登录成功后初始化WebSocket
      if (userStore.userId) {
        initWebSocket(userStore.userId)
      }
    } catch {
      localStorage.removeItem('token')
    }
  }
})
</script>

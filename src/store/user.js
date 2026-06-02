import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as apiLogin, register as apiRegister, getCurrentUser } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userId = ref(null)
  const tenantId = ref(null)
  const role = ref('')
  const nickname = ref('')
  const tenantName = ref('')

  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => role.value === 'ADMIN')

  async function login(credentials) {
    const res = await apiLogin(credentials)
    const data = res.data
    token.value = data.token
    userId.value = data.userId
    tenantId.value = data.tenantId
    role.value = data.role
    nickname.value = data.nickname
    tenantName.value = data.tenantName
    localStorage.setItem('token', data.token)
    return data
  }

  async function register(data) {
    const res = await apiRegister(data)
    const result = res.data
    token.value = result.token
    userId.value = result.userId
    tenantId.value = result.tenantId
    role.value = result.role
    nickname.value = result.nickname
    localStorage.setItem('token', result.token)
    return result
  }

  async function fetchCurrentUser() {
    if (!token.value) return
    const res = await getCurrentUser()
    const user = res.data
    userId.value = user.id
    tenantId.value = user.tenantId
    role.value = user.role
    nickname.value = user.nickname
  }

  function logout() {
    token.value = ''
    userId.value = null
    tenantId.value = null
    role.value = ''
    nickname.value = ''
    tenantName.value = ''
    localStorage.removeItem('token')
  }

  return {
    token, userId, tenantId, role, nickname, tenantName,
    isLoggedIn, isAdmin,
    login, register, fetchCurrentUser, logout,
  }
})

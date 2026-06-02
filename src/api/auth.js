import request from '@/utils/request'

export function login(data) {
  return request.post('/api/auth/login', data)
}

export function register(data) {
  return request.post('/api/auth/register', data)
}

export function getCurrentUser() {
  return request.get('/api/auth/current-user')
}

export function getUserList() {
  return request.get('/api/auth/users')
}

export function updateTenantName(name) {
  return request.put('/api/auth/tenant-name', { name })
}

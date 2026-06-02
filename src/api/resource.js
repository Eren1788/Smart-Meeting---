import request from '@/utils/request'

export function getRoomList() {
  return request.get('/api/resource/room/list')
}

export function getRoomDetail(id) {
  return request.get(`/api/resource/room/${id}`)
}

export function getResourceList(type = 'ROOM') {
  return request.get('/api/resource/list', { params: { type } })
}

export function getDeviceList() {
  return request.get('/api/resource/device/list')
}

export function smartRecommend(data) {
  return request.post('/api/resource/smart-recommend', data)
}

export function addResource(data) {
  return request.post('/api/resource/add', data)
}

export function updateResource(data) {
  return request.put('/api/resource/update', data)
}

export function deleteResource(id) {
  return request.delete(`/api/resource/delete/${id}`)
}

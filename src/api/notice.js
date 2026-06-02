import request from '@/utils/request'

export function getNoticeList() {
  return request.get('/api/notice/list')
}

export function getUnreadNotices() {
  return request.get('/api/notice/unread')
}

export function getUnreadCount() {
  return request.get('/api/notice/unread/count')
}

export function markAsRead(id) {
  return request.put(`/api/notice/read/${id}`)
}

export function markAllAsRead() {
  return request.put('/api/notice/read-all')
}

export function deleteNotice(id) {
  return request.delete(`/api/notice/${id}`)
}

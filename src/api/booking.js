import request from '@/utils/request'

export function createMeeting(data) {
  return request.post('/api/booking/create', data)
}

export function getMyMeetings() {
  return request.get('/api/booking/my')
}

export function getMeetingDetail(id) {
  return request.get(`/api/booking/detail/${id}`)
}

export function cancelMeeting(id) {
  return request.post(`/api/booking/cancel/${id}`)
}

export function checkIn(id) {
  return request.post(`/api/booking/check-in/${id}`)
}

export function attendeeSign(id) {
  return request.post(`/api/booking/attendee-sign/${id}`)
}

export function getSignStatus(id) {
  return request.get(`/api/booking/sign-status/${id}`)
}

export function updateMeetingTime(id, data) {
  return request.put(`/api/booking/update-time/${id}`, data)
}

export function queueBooking(data) {
  return request.post('/api/booking/queue', data)
}

export function getMyQueues() {
  return request.get('/api/booking/my-queues')
}

export function deleteMeeting(id) {
  return request.delete(`/api/booking/delete/${id}`)
}

export function endMeeting(id) {
  return request.post(`/api/booking/end/${id}`)
}

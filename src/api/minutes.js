import request from '@/utils/request'

export function createMinutes(data) {
  return request.post('/api/minutes/create', data)
}

export function getMinutesDetail(meetingId) {
  return request.get(`/api/minutes/detail/${meetingId}`)
}

export function generateAiSummary(meetingId) {
  return request.post(`/api/minutes/ai-summary/${meetingId}`)
}

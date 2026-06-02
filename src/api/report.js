import request from '@/utils/request'

export function getRoomUtilization(startDate, endDate) {
  return request.get('/api/report/room-utilization', { params: { startDate, endDate } })
}

export function getDepartmentStatistics(startDate, endDate) {
  return request.get('/api/report/department-statistics', { params: { startDate, endDate } })
}

export function getMonthlyTrend(months = 12) {
  return request.get('/api/report/monthly-trend', { params: { months } })
}

export function getTimeline(date) {
  return request.get('/api/report/feishu-style/timeline', { params: { date } })
}

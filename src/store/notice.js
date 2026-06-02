import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useNoticeStore = defineStore('notice', () => {
  const unreadCount = ref(0)
  const notices = ref([])

  function setUnreadCount(count) {
    unreadCount.value = count
  }

  function addNotice(notice) {
    notices.value.unshift(notice)
    unreadCount.value++
  }

  function markRead(noticeId) {
    const notice = notices.value.find(n => n.id === noticeId)
    if (notice) {
      notice.isRead = 1
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    }
  }

  function markAllRead() {
    notices.value.forEach(n => { n.isRead = 1 })
    unreadCount.value = 0
  }

  function setNotices(list) {
    notices.value = list
    unreadCount.value = list.filter(n => n.isRead === 0).length
  }

  return {
    unreadCount, notices,
    setUnreadCount, addNotice, markRead, markAllRead, setNotices,
  }
})

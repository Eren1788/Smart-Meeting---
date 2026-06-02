import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useMeetingStore = defineStore('meeting', () => {
  const meetings = ref([])
  const currentMeeting = ref(null)

  function setMeetings(list) {
    meetings.value = list
  }

  function setCurrentMeeting(meeting) {
    currentMeeting.value = meeting
  }

  return {
    meetings, currentMeeting,
    setMeetings, setCurrentMeeting,
  }
})

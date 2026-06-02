import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false },
  },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    meta: { requiresAuth: true },
    redirect: '/meeting',
    children: [
      {
        path: 'meeting',
        name: 'MeetingList',
        component: () => import('@/views/MeetingList.vue'),
        meta: { title: '我的会议', icon: 'Calendar' },
      },
      {
        path: 'meeting/detail/:id',
        name: 'MeetingDetail',
        component: () => import('@/views/MeetingDetail.vue'),
        meta: { title: '会议详情', hidden: true },
      },
      {
        path: 'meeting/sign/:id',
        name: 'MeetingSign',
        component: () => import('@/views/MeetingSign.vue'),
        meta: { title: '会议签到', hidden: true },
      },
      {
        path: 'recommend',
        name: 'SmartRecommend',
        component: () => import('@/views/SmartRecommend.vue'),
        meta: { title: '智能推荐', icon: 'MagicStick' },
      },
      {
        path: 'resource',
        name: 'ResourceList',
        component: () => import('@/views/ResourceList.vue'),
        meta: { title: '资源中心', icon: 'OfficeBuilding' },
      },
      {
        path: 'notice',
        name: 'NoticeCenter',
        component: () => import('@/views/NoticeCenter.vue'),
        meta: { title: '通知中心', icon: 'Bell' },
      },
      {
        path: 'timeline',
        name: 'TimelineBoard',
        component: () => import('@/views/TimelineBoard.vue'),
        meta: { title: '时间轴', icon: 'Timer' },
      },
      {
        path: 'report',
        name: 'ReportDashboard',
        component: () => import('@/views/ReportDashboard.vue'),
        meta: { title: '数据看板', icon: 'DataAnalysis' },
      },
      {
        path: 'minutes/edit/:id',
        name: 'MinutesEditor',
        component: () => import('@/views/MinutesEditor.vue'),
        meta: { title: '会议纪要', hidden: true },
      },
      {
        path: 'minutes/detail/:id',
        name: 'MinutesDetail',
        component: () => import('@/views/MinutesDetail.vue'),
        meta: { title: '纪要详情', hidden: true },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  if (to.meta.requiresAuth !== false && !userStore.token) {
    next('/login')
  } else {
    next()
  }
})

export default router

<template>
  <div class="page-container">
    <div class="page-header">
      <h2>数据看板</h2>
      <p>会议室利用率、部门统计和月度趋势分析</p>
    </div>

    <!-- 统计概览 -->
    <el-row :gutter="16" style="margin-bottom: 24px;">
      <el-col :span="8" v-for="card in overviewCards" :key="card.label">
        <div class="stat-card">
          <div style="display: flex; justify-content: space-between; align-items: flex-start;">
            <div>
              <div class="label">{{ card.label }}</div>
              <div class="value">{{ card.value }}</div>
            </div>
            <div class="icon" :style="{ background: card.bg + '20', color: card.bg }">
              {{ card.icon }}
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="24">
      <!-- 会议室利用率 -->
      <el-col :span="12">
        <el-card>
          <template #header>
            <span style="font-weight: 600;">📊 会议室利用率</span>
          </template>
          <div ref="utilChartRef" style="height: 320px;"></div>
        </el-card>
      </el-col>

      <!-- 部门统计 -->
      <el-col :span="12">
        <el-card>
          <template #header>
            <span style="font-weight: 600;">🏢 部门会议统计</span>
          </template>
          <div ref="deptChartRef" style="height: 320px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 月度趋势 -->
    <el-card style="margin-top: 24px;">
      <template #header>
        <span style="font-weight: 600;">📈 月度会议趋势</span>
      </template>
      <div ref="trendChartRef" style="height: 350px;"></div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getRoomUtilization, getDepartmentStatistics, getMonthlyTrend } from '@/api/report'
import dayjs from 'dayjs'

const utilChartRef = ref(null)
const deptChartRef = ref(null)
const trendChartRef = ref(null)

const overviewCards = ref([
  { label: '总会议数', value: 0, icon: '📋', bg: '#4361ee' },
  { label: '平均利用率', value: '0%', icon: '📈', bg: '#06d6a0' },
  { label: '本月会议', value: 0, icon: '📅', bg: '#ffd166' },
])

async function fetchData() {
  const now = dayjs()
  const startMonth = now.startOf('month').format('YYYY-MM-DD')
  const endMonth = now.endOf('month').format('YYYY-MM-DD')
  const startYear = now.startOf('year').format('YYYY-MM-DD')

  try {
    const [utilRes, deptRes, trendRes] = await Promise.all([
      getRoomUtilization(startYear, endMonth),
      getDepartmentStatistics(startMonth, endMonth),
      getMonthlyTrend(12),
    ])

    const utilData = utilRes.data || []
    const deptData = deptRes.data || []
    const trendData = trendRes.data || []

    // 统计概览
    const totalMeetings = trendData.reduce((s, item) => s + (item.count || 0), 0)
    const thisMonthMeetings = deptData.reduce((s, item) => s + (item.meeting_count || 0), 0)
    const avgUtil = utilData.length > 0
      ? Math.round(utilData.reduce((s, item) => s + (item.total_minutes || 0), 0) / utilData.length / 1440 * 100)
      : 0

    overviewCards.value = [
      { label: '总会议数', value: totalMeetings, icon: '📋', bg: '#4361ee' },
      { label: '平均利用率', value: avgUtil + '%', icon: '📈', bg: '#06d6a0' },
      { label: '本月会议', value: thisMonthMeetings, icon: '📅', bg: '#ffd166' },
    ]

    await nextTick()
    initUtilChart(utilData)
    initDeptChart(deptData)
    initTrendChart(trendData)
  } catch {}
}

function initUtilChart(data) {
  if (!utilChartRef.value) return
  const chart = echarts.init(utilChartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: data.map(r => r.name || '未知'),
      axisLabel: { fontSize: 11, rotate: data.length > 6 ? 30 : 0 },
    },
    yAxis: { type: 'value', name: '使用时长(分钟)', nameTextStyle: { fontSize: 11 } },
    series: [{
      type: 'bar',
      data: data.map(r => r.total_minutes || 0),
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#4361ee' }, { offset: 1, color: '#4895ef' }
        ])
      },
    }],
    grid: { left: 60, right: 20, top: 20, bottom: 40 },
  })
}

function initDeptChart(data) {
  if (!deptChartRef.value) return
  const chart = echarts.init(deptChartRef.value)
  const colors = ['#4361ee', '#06d6a0', '#ffd166', '#ef476f', '#118ab2', '#7209b7', '#fb5607']
  chart.setOption({
    tooltip: { trigger: 'item' },
    legend: { orient: 'vertical', right: 10, top: 'center', textStyle: { fontSize: 12 } },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['40%', '50%'],
      data: data.map((item, i) => ({
        value: item.meeting_count || 0,
        name: item.department || '未知',
        itemStyle: { color: colors[i % colors.length] },
      })),
      label: { show: false },
      emphasis: { itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0,0,0,0.2)' } },
    }],
  })
}

function initTrendChart(data) {
  if (!trendChartRef.value) return
  const chart = echarts.init(trendChartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: data.map(r => r.month || ''),
      axisLabel: { fontSize: 11 },
    },
    yAxis: { type: 'value', name: '会议数', nameTextStyle: { fontSize: 11 } },
    series: [{
      type: 'line',
      smooth: true,
      data: data.map(r => r.count || 0),
      lineStyle: { color: '#4361ee', width: 3 },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(67,97,238,0.3)' },
          { offset: 1, color: 'rgba(67,97,238,0.02)' },
        ])
      },
      itemStyle: { color: '#4361ee' },
    }],
    grid: { left: 50, right: 20, top: 20, bottom: 30 },
  })
}

onMounted(fetchData)
</script>

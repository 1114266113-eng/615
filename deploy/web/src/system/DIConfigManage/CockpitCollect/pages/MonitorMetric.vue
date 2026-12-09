<script setup lang="ts">
  import { onBeforeUnmount, onMounted, ref } from 'vue'
  import * as echarts from 'echarts'
  import { ElMessage } from 'element-plus'
  import {
    CircleCheck,
    DataLine,
    Odometer,
    Refresh,
    SetUp,
    Warning
  } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { METRIC_DIALOG } from '../components/schemas'

  interface MetricItem {
    name: string
    channel: string
    unit: string
    min: number
    max: number
    current: number
    status: string
  }

  const metrics = ref<MetricItem[]>([
    { name: '俯仰角', channel: '飞控-CH01', unit: '°', min: -30, max: 30, current: 2.31, status: '正常' },
    { name: '滚转角', channel: '飞控-CH02', unit: '°', min: -60, max: 60, current: -0.84, status: '正常' },
    { name: '气压高度', channel: '飞控-CH03', unit: 'm', min: 0, max: 15000, current: 8120, status: '正常' },
    { name: '发动机转速', channel: '飞控-CH08', unit: '%', min: 60, max: 100, current: 97.2, status: '正常' },
    { name: '脑电幅值', channel: '生理-CH01', unit: 'μV', min: -100, max: 100, current: 118.6, status: '超限' },
    { name: '心率', channel: '生理-CH05', unit: 'bpm', min: 50, max: 120, current: 132, status: '超限' },
    { name: '杆量 X', channel: '行为-CH01', unit: '-', min: -1, max: 1, current: 0.42, status: '正常' },
    { name: '油门', channel: '行为-CH02', unit: '%', min: 0, max: 100, current: 68, status: '正常' }
  ])

  const alerts = [
    { time: '10:21:08', text: '心率 132 bpm 超过上限 120 bpm', level: '严重' },
    { time: '10:19:44', text: '脑电幅值 118.6 μV 超过上限 100 μV', level: '警告' },
    { time: '10:12:30', text: '发动机转速 97.2% 接近上限 100%', level: '提示' }
  ]

  const chartRef = ref<HTMLElement>()
  let chart: echarts.ECharts | null = null
  let resizeObserver: ResizeObserver | null = null
  let timer: number | undefined

  const labels: string[] = []
  const pitchData: number[] = []
  const rollData: number[] = []

  const initSeries = () => {
    for (let i = 59; i >= 0; i -= 1) {
      const d = new Date(Date.now() - i * 1000)
      labels.push(
        `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:${String(
          d.getSeconds()
        ).padStart(2, '0')}`
      )
      pitchData.push(Number((2.3 + Math.sin(i / 6) * 1.4 + Math.random() * 0.3).toFixed(2)))
      rollData.push(Number((-0.8 + Math.cos(i / 8) * 2.1 + Math.random() * 0.3).toFixed(2)))
    }
  }

  const buildOption = () => ({
    grid: { left: 46, right: 18, top: 32, bottom: 26 },
    tooltip: { trigger: 'axis' },
    legend: {
      data: ['俯仰角', '滚转角'],
      top: 0,
      itemWidth: 12,
      itemHeight: 8,
      textStyle: { fontSize: 11, color: '#6b7280' }
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: labels,
      axisTick: { show: false },
      axisLabel: { fontSize: 10, color: '#9ca3af', interval: 9 },
      axisLine: { lineStyle: { color: '#e5e7eb' } }
    },
    yAxis: {
      type: 'value',
      axisTick: { show: false },
      axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}°' },
      splitLine: { lineStyle: { color: '#f0f2f5', type: 'dashed' } }
    },
    series: [
      {
        name: '俯仰角',
        type: 'line',
        smooth: true,
        symbol: 'none',
        data: pitchData,
        lineStyle: { width: 1.6, color: '#4a7dff' },
        itemStyle: { color: '#4a7dff' }
      },
      {
        name: '滚转角',
        type: 'line',
        smooth: true,
        symbol: 'none',
        data: rollData,
        lineStyle: { width: 1.6, color: '#10b981' },
        itemStyle: { color: '#10b981' }
      }
    ]
  })

  const pushPoint = () => {
    const now = new Date()
    labels.push(
      `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(
        now.getSeconds()
      ).padStart(2, '0')}`
    )
    labels.shift()
    pitchData.push(Number((2.3 + (Math.random() - 0.5) * 3).toFixed(2)))
    pitchData.shift()
    rollData.push(Number((-0.8 + (Math.random() - 0.5) * 4).toFixed(2)))
    rollData.shift()
    chart?.setOption(buildOption())
  }

  onMounted(() => {
    initSeries()
    if (chartRef.value) {
      chart = echarts.init(chartRef.value)
      chart.setOption(buildOption())
      resizeObserver = new ResizeObserver(() => chart?.resize())
      resizeObserver.observe(chartRef.value)
    }
    timer = window.setInterval(pushPoint, 1000)
  })

  onBeforeUnmount(() => {
    if (timer) window.clearInterval(timer)
    resizeObserver?.disconnect()
    resizeObserver = null
    chart?.dispose()
    chart = null
  })

  const statusType = (status: string) => (status === '正常' ? 'success' : 'danger')

  const levelType = (level: string) =>
    level === '严重' ? 'danger' : level === '警告' ? 'warning' : 'info'

  const metricVisible = ref(false)

  const onMetricSubmit = () => {
    metricVisible.value = false
    ElMessage.success('监控指标已保存（演示数据，未接后端）')
  }

  const notImplemented = () =>
    ElMessage.info('演示页面：该操作为界面占位，后端接口待接入')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>监控指标与参数曲线</h3>
        <p>
          为采集通道设置监控指标与上下阈值，采集过程中实时刷新当前值；支持按通道实时预览参数曲线，
          超阈值时立即标记。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="SetUp" @click="metricVisible = true">
          新增指标
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="notImplemented">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">
          <ss:HIcon><Odometer /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">24</div>
          <div class="cc-stat-label">监控指标</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">
          <ss:HIcon><CircleCheck /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">18</div>
          <div class="cc-stat-label">已启用</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">
          <ss:HIcon><Warning /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">3</div>
          <div class="cc-stat-label">今日超阈值</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">
          <ss:HIcon><DataLine /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">86 ms</div>
          <div class="cc-stat-label">平均处理延迟</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>指标配置与当前值</h4>
          <span class="cc-card-sub">每秒刷新</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="metrics" border height="100%">
            <ss:HGridColumn prop="name" label="指标名称" min-width="120" show-overflow-tooltip />
            <ss:HGridColumn prop="channel" label="关联通道" width="110" />
            <ss:HGridColumn prop="unit" label="单位" width="70" align="center" />
            <ss:HGridColumn prop="min" label="下限" width="80" align="right" />
            <ss:HGridColumn prop="max" label="上限" width="80" align="right" />
            <ss:HGridColumn prop="current" label="当前值" width="90" align="right">
              <template #default="{ row }">
                <span :class="row.status === '正常' ? '' : 'cc-danger'">{{ row.current }}</span>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn prop="status" label="状态" width="80" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>实时参数曲线</h4>
          <span class="cc-card-sub">最近 60 秒</span>
        </div>
        <div ref="chartRef" style="width: 100%; height: 248px"></div>

        <div class="cc-card-head" style="margin-top: 10px">
          <h4>最近超阈值记录</h4>
          <span class="cc-card-sub">共 {{ alerts.length }} 条</span>
        </div>
        <div class="cc-list">
          <div v-for="item in alerts" :key="item.time" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ item.time }}</div>
              <div class="cc-list-desc">{{ item.text }}</div>
            </div>
            <ss:HTag size="small" :type="levelType(item.level)">{{ item.level }}</ss:HTag>
          </div>
        </div>
      </div>
    </div>

    <div class="cc-tip">
      <b>说明：</b>
      指标当前值与曲线为实时刷新（演示用随机数据）；实际接入后由采集网关按秒汇总后推送。
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <FormDialog
      v-model="metricVisible"
      title="新增监控指标"
      :sections="METRIC_DIALOG"
      submit-text="保存指标"
      @submit="onMetricSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>

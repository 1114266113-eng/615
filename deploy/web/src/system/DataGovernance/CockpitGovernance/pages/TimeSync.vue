<script setup lang="ts">
  import { onBeforeUnmount, onMounted, ref } from 'vue'
  import * as echarts from 'echarts'
  import { ElMessage } from 'element-plus'
  import { Clock, Refresh, SetUp, Warning } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { RESAMPLE_RULE_DIALOG, TIME_SYNC_DIALOG } from '../components/schemas'

  interface SyncRow {
    channel: string
    clock: string
    offset: string
    drift: string
    error: string
    status: string
  }

  const rows = ref<SyncRow[]>([
    { channel: '飞控数据流', clock: '设备本地', offset: '+0.32 ms', drift: '0.002 ms/min', error: '0.18 ms', status: '已对齐' },
    { channel: '传感器数据流', clock: '设备本地', offset: '+0.41 ms', drift: '0.003 ms/min', error: '0.22 ms', status: '已对齐' },
    { channel: '飞行员行为数据', clock: '系统时间', offset: '-0.28 ms', drift: '0.001 ms/min', error: '0.31 ms', status: '已对齐' },
    { channel: '生理数据', clock: '设备本地', offset: '+1.62 ms', drift: '0.011 ms/min', error: '1.62 ms', status: '告警' },
    { channel: '前视视频', clock: '系统时间', offset: '+0.12 ms', drift: '0.000 ms/min', error: '0.40 帧', status: '已对齐' },
    { channel: '座舱语音', clock: '设备本地', offset: '+0.36 ms', drift: '0.002 ms/min', error: '0.25 ms', status: '已对齐' }
  ])

  const syncRule = {
    master: 'PTP（IEEE 1588）',
    grid: '10 ms 时标网格',
    error: '往返时延扣减，残差记入误差项'
  }

  const resampleRule = {
    target: '统一 50 Hz',
    up: '线性 / PCHIP / 多项式拟合',
    down: '低通滤波后窗口均值或峰值保持'
  }

  const syncVisible = ref(false)
  const resampleVisible = ref(false)

  const onSyncSubmit = () => {
    syncVisible.value = false
    ElMessage.success('时间对齐参数已保存（演示数据，未接后端）')
  }

  const onResampleSubmit = () => {
    resampleVisible.value = false
    ElMessage.success('重采样规则已保存（演示数据，未接后端）')
  }

  const recompute = (row: SyncRow) =>
    ElMessage.success(`已重算「${row.channel}」时钟偏差（演示数据，未接后端）`)

  const statusType = (status: string) => (status === '已对齐' ? 'success' : 'danger')

  const chartRef = ref<HTMLElement>()
  let chart: echarts.ECharts | null = null
  let observer: ResizeObserver | null = null

  const buildOption = () => {
    const labels = Array.from({ length: 60 }, (_, i) => {
      const m = 10 + Math.floor(i / 6)
      const s = (i % 6) * 10
      return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
    })
    const flight = labels.map((_, i) => Number((0.3 + Math.sin(i / 7) * 0.12).toFixed(2)))
    const physio = labels.map((_, i) => Number((1.5 + Math.sin(i / 5) * 0.6).toFixed(2)))
    return {
      grid: { left: 44, right: 16, top: 28, bottom: 24 },
      tooltip: { trigger: 'axis' },
      legend: {
        data: ['飞控偏移', '生理偏移'],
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
        axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value} ms' },
        splitLine: { lineStyle: { color: '#f0f2f5', type: 'dashed' } }
      },
      series: [
        {
          name: '飞控偏移',
          type: 'line',
          smooth: true,
          symbol: 'none',
          data: flight,
          lineStyle: { width: 1.6, color: '#4a7dff' },
          itemStyle: { color: '#4a7dff' }
        },
        {
          name: '生理偏移',
          type: 'line',
          smooth: true,
          symbol: 'none',
          data: physio,
          lineStyle: { width: 1.6, color: '#f59e0b' },
          itemStyle: { color: '#f59e0b' }
        }
      ]
    }
  }

  onMounted(() => {
    if (!chartRef.value) return
    chart = echarts.init(chartRef.value)
    chart.setOption(buildOption())
    observer = new ResizeObserver(() => chart?.resize())
    observer.observe(chartRef.value)
  })

  onBeforeUnmount(() => {
    observer?.disconnect()
    observer = null
    chart?.dispose()
    chart = null
  })
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>时间戳同步与重采样</h3>
        <p>
          以 PTP 或 GPS/北斗授时为母钟，测量各采集端偏移量与漂移率并折算到统一 UTC 时间轴；
          按分析任务把不同采样率的数据规整到同一等间隔时间轴。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="SetUp" @click="syncVisible = true">
          配置对齐参数
        </ss:HButton>
        <ss:HButton size="small" :icon="SetUp" @click="resampleVisible = true">配置重采样规则</ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="syncVisible = true">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><Clock /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">PTP</div>
          <div class="cc-stat-label">母钟状态正常</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><Connection /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">8</div>
          <div class="cc-stat-label">同步通道</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><DataLine /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">0.42 ms</div>
          <div class="cc-stat-label">平均偏移</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red"><ss:HIcon><Warning /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">1</div>
          <div class="cc-stat-label">对齐告警</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>各端时钟偏差</h4>
          <span class="cc-card-sub">按固定周期复测</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="rows" border height="100%">
            <ss:HGridColumn prop="channel" label="通道" min-width="140" show-overflow-tooltip />
            <ss:HGridColumn prop="clock" label="本地时标" width="100" align="center" />
            <ss:HGridColumn prop="offset" label="偏移量" width="100" align="right" />
            <ss:HGridColumn prop="drift" label="漂移率" width="120" align="right" />
            <ss:HGridColumn prop="error" label="对齐误差" width="100" align="right" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="80" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton size="small" @click="recompute(row)">重算</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>偏移曲线</h4>
          <span class="cc-card-sub">最近 10 分钟</span>
        </div>
        <div ref="chartRef" style="width: 100%; height: 220px"></div>

        <div class="cc-card-head" style="margin-top: 12px">
          <h4>对齐参数</h4>
          <ss:HButton size="small" type="primary" @click="syncVisible = true">配置</ss:HButton>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">母钟</span>
          <span class="cc-kv-value">{{ syncRule.master }}</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">时标网格</span>
          <span class="cc-kv-value">{{ syncRule.grid }}</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">误差处理</span>
          <span class="cc-kv-value">{{ syncRule.error }}</span>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>重采样规则</h4>
          <ss:HButton size="small" type="primary" @click="resampleVisible = true">配置</ss:HButton>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">目标频率</span>
          <span class="cc-kv-value">{{ resampleRule.target }}</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">升采样</span>
          <span class="cc-kv-value">{{ resampleRule.up }}</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">降采样</span>
          <span class="cc-kv-value">{{ resampleRule.down }}</span>
        </div>
      </div>
    </div>

    <FormDialog
      v-model="syncVisible"
      title="时间对齐参数"
      :sections="TIME_SYNC_DIALOG"
      submit-text="保存参数"
      @submit="onSyncSubmit"
    />
    <FormDialog
      v-model="resampleVisible"
      title="重采样规则"
      :sections="RESAMPLE_RULE_DIALOG"
      submit-text="保存规则"
      @submit="onResampleSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>

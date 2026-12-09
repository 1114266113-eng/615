<template>
  <section class="h-panel">
    <div class="h-panel-header">
      <div class="fca-left">
        <h3 class="h-panel-title">飞控试飞异常结果与故障分布</h3>
      </div>
      <div class="fca-right">
        <el-radio-group v-model="leftDim" size="small">
          <el-radio-button value="project">按型号</el-radio-button>
          <el-radio-button value="mode">按飞行模式</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <div class="h-panel-body">
      <div class="fca-split">
        <div class="fca-box">
          <div class="fca-sub-title">{{ leftDim === 'project' ? '各型号飞控故障、告警与 GPS 失锁分布' : '各飞行模式故障、告警与 GPS 失锁分布' }}</div>
          <EChartBox :option="faultDistOption" height="232px" />
        </div>
        <div class="fca-box">
          <div class="fca-sub-title">遥测异常检测算法命中分布（按级别）</div>
          <EChartBox :option="anomalyOption" height="232px" />
        </div>
      </div>

      <div class="fca-summary">
        <span class="fcas-badge">异常摘要</span>
        <span>
          检出遥测异常 <strong>{{ anomCount }}</strong> 架次（P1 严重 <strong>{{ p1Count }}</strong>、P2 警告 <strong>{{ p2Count }}</strong>、P3 提示 <strong>{{ p3Count }}</strong>）；
          <strong>{{ topFaultProj.name }}</strong> 飞控故障最多（<strong>{{ topFaultProj.val }}</strong> 次），
          <strong>{{ topWarnProj.name }}</strong> 告警最多（<strong>{{ topWarnProj.val }}</strong> 次），
          <strong>{{ topGpsProj.name }}</strong> GPS 失锁最多（<strong>{{ topGpsProj.val }}</strong> 次）。
        </span>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref, computed } from 'vue'
import EChartBox from '#bdac-demo/components/EChartBox.vue'

const props = defineProps({
  records: { type: Array, default: () => [] },
  /** ADS_FQ_ANOMALY_FAULT_DIST 分布行（页面编排流程产出，优先于 records 计算） */
  dists: { type: Array, default: () => [] },
})

const leftDim = ref('project')

const PROJECTS = ['HUD-60', 'DAU-50', 'IMA-800', 'TMS-70']
const MODES = [0, 1, 2, 3, 4, 5]

/** 静态遥测异常检测命中分布（按级别）：P1 严重 3、P2 警告 7、P3 提示 11，合计 21 架次 */
const STATIC_ANOMALY = [
  { key: 'threshold', label: '电池欠压阈值 (P1)', level: 'P1', color: '#f56c6c', value: 1 },
  { key: '3sigma', label: '过载3σ突变 (P2)', level: 'P2', color: '#e6a23c', value: 7 },
  { key: 'boxplot', label: '气压箱线离群 (P1)', level: 'P1', color: '#f56c6c', value: 1 },
  { key: 'logic', label: '未解锁高PWM (P1)', level: 'P1', color: '#f56c6c', value: 1 },
  { key: 'garbled', label: '报文格式异常 (P3)', level: 'P3', color: '#909399', value: 11 },
]

const hasAds = computed(() => (props.dists || []).length > 0)
const adsRows = (type) => (props.dists || [])
  .filter(d => String(d.distType ?? d.DIST_TYPE ?? '').toUpperCase() === type)
  .sort((a, b) => Number(a.sortNo ?? a.SORT_NO ?? 0) - Number(b.sortNo ?? b.SORT_NO ?? 0))
const numVal = (value, defaultValue = 0) => (value == null || value === '' ? defaultValue : Number(value))

const anomCount = computed(() => STATIC_ANOMALY.reduce((sum, item) => sum + item.value, 0))
const levelCount = (level) =>
  STATIC_ANOMALY.filter(item => item.level === level).reduce((sum, item) => sum + item.value, 0)
const p1Count = computed(() => levelCount('P1'))
const p2Count = computed(() => levelCount('P2'))
const p3Count = computed(() => levelCount('P3'))

const projectTotals = computed(() => {
  if (hasAds.value) {
    return adsRows('PROJECT').map(d => ({
      name: d.itemName ?? d.ITEM_NAME ?? '其他',
      fault: numVal(d.faultCntReg ?? d.FAULT_CNT_REG),
      warn: numVal(d.warnCnt ?? d.WARN_CNT),
      gps0: numVal(d.gpsLostCnt ?? d.GPS_LOST_CNT),
    }))
  }
  return PROJECTS.map(p => {
    const sub = props.records.filter(r => r.projectCode === p)
    return {
      name: p,
      fault: sub.filter(r => Number(r.faultCodeMax || 0) > 0).length,
      warn: sub.filter(r => Number(r.warnCodeMax || 0) > 0).length,
      gps0: sub.filter(r => Number(r.gpsFixMin) === 0).length,
    }
  })
})

const modeTotals = computed(() => {
  if (hasAds.value) {
    return adsRows('MODE').map(d => ({
      name: d.itemName ?? d.ITEM_NAME ?? '',
      fault: numVal(d.faultCntReg ?? d.FAULT_CNT_REG),
      warn: numVal(d.warnCnt ?? d.WARN_CNT),
      gps0: numVal(d.gpsLostCnt ?? d.GPS_LOST_CNT),
    }))
  }
  return MODES.map(m => {
    const sub = props.records.filter(r => Number(r.flightMode) === m)
    return {
      name: `模式${m}`,
      fault: sub.filter(r => Number(r.faultCodeMax || 0) > 0).length,
      warn: sub.filter(r => Number(r.warnCodeMax || 0) > 0).length,
      gps0: sub.filter(r => Number(r.gpsFixMin) === 0).length,
    }
  })
})

const topFaultProj = computed(() => {
  const best = [...projectTotals.value].sort((a, b) => b.fault - a.fault)[0]
  return { name: best?.name || '-', val: best?.fault || 0 }
})
const topWarnProj = computed(() => {
  const best = [...projectTotals.value].sort((a, b) => b.warn - a.warn)[0]
  return { name: best?.name || '-', val: best?.warn || 0 }
})
const topGpsProj = computed(() => {
  const best = [...projectTotals.value].sort((a, b) => b.gps0 - a.gps0)[0]
  return { name: best?.name || '-', val: best?.gps0 || 0 }
})

const faultDistOption = computed(() => {
  const isProj = leftDim.value === 'project'
  const items = isProj ? projectTotals.value : modeTotals.value

  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { top: 0, textStyle: { fontSize: 11, color: '#606266' } },
    grid: { left: 34, right: 12, top: 30, bottom: 26 },
    xAxis: {
      type: 'category',
      data: items.map(i => i.name),
      axisLabel: { fontSize: 10.5, color: '#475569', interval: 0 },
      axisLine: { lineStyle: { color: '#dcdfe6' } },
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#f0f2f5' } },
      axisLabel: { fontSize: 10.5, color: '#606266' },
    },
    series: [
      { name: '飞控故障', type: 'bar', barMaxWidth: 16, itemStyle: { color: '#f56c6c', borderRadius: [3, 3, 0, 0] }, data: items.map(i => i.fault) },
      { name: '飞控告警', type: 'bar', barMaxWidth: 16, itemStyle: { color: '#e6a23c', borderRadius: [3, 3, 0, 0] }, data: items.map(i => i.warn) },
      { name: 'GPS失锁', type: 'bar', barMaxWidth: 16, itemStyle: { color: '#36B4BD', borderRadius: [3, 3, 0, 0] }, data: items.map(i => i.gps0) },
    ],
  }
})

/** 遥测异常检测分布（静态模拟数据） */
const anomalyItems = computed(() => STATIC_ANOMALY.map(item => ({ ...item })))

const anomalyOption = computed(() => {
  const items = anomalyItems.value
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 108, right: 26, top: 12, bottom: 22 },
    xAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#f0f2f5' } },
      axisLabel: { fontSize: 10.5, color: '#606266' },
    },
    yAxis: {
      type: 'category',
      inverse: true,
      data: items.map(i => i.label),
      axisLabel: { fontSize: 10.5, color: '#475569' },
      axisLine: { lineStyle: { color: '#dcdfe6' } },
    },
    series: [
      {
        name: '检出架次',
        type: 'bar',
        barMaxWidth: 16,
        label: { show: true, position: 'right', fontSize: 11, color: '#384452' },
        data: items.map(i => ({ value: i.value, itemStyle: { color: i.color, borderRadius: [0, 3, 3, 0] } })),
      },
    ],
  }
})
</script>

<style scoped>
.fca-left,
.fca-right {
  display: flex;
  align-items: center;
  gap: 8px;
}
.fca-split {
  display: grid;
  grid-template-columns: 1.05fr 1.05fr;
  gap: 10px;
}
.fca-box {
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 6px;
  padding: 8px 10px 4px;
  background: #fff;
}
.fca-sub-title {
  font-size: 12px;
  font-weight: 600;
  color: #384452;
  margin-bottom: 4px;
}
.fca-summary {
  margin-top: 8px;
  padding: 7px 10px;
  border-radius: 6px;
  background: #f7fafb;
  border: 1px solid rgba(54, 180, 189, 0.22);
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #384452;
}
.fcas-badge {
  flex-shrink: 0;
  padding: 1px 6px;
  border-radius: 4px;
  background: #eaf7f8;
  color: #2b9097;
  font-weight: 600;
  font-size: 11px;
}
</style>

<template>
  <section class="h-panel">
    <div class="h-panel-header">
      <div class="fpu-left">
        <h3 class="h-panel-title">型号与承研单位试飞进度及风险对比</h3>
      </div>
      <el-radio-group v-model="dimension" size="small">
        <el-radio-button value="project">按型号</el-radio-button>
        <el-radio-button value="unit">按承研单位</el-radio-button>
        <el-radio-button value="node">按计划节点</el-radio-button>
      </el-radio-group>
    </div>

    <div class="h-panel-body">
      <EChartBox :option="chartOption" height="255px" />

      <div class="fpu-summary">
        <span class="fpus-badge">对比结论</span>
        <span class="fpus-text">{{ summaryText }}</span>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref, computed } from 'vue'
import EChartBox from '#bdac-demo/components/EChartBox.vue'

const props = defineProps({
  records: { type: Array, default: () => [] },
  /** ADS_FQ_PROJECT_UNIT_COMPARE 对比行（页面编排流程产出，优先于 records 计算） */
  dims: { type: Array, default: () => [] },
})

const dimension = ref('project')

const DIM_TYPE_MAP = { project: 'PROJECT', unit: 'UNIT', node: 'PLAN_NODE' }

const ORDER_MAP = {
  project: ['HUD-60', 'DAU-50', 'IMA-800', 'TMS-70'],
  unit: ['航电研发中心', '机电事业部', '系统总体部', '座舱显示研究所'],
  node: ['验证', '鉴定'],
}

const FIELD_MAP = {
  project: 'projectCode',
  unit: 'respUnit',
  node: 'planNode',
}

const grouped = computed(() => {
  // 优先使用页面编排流程写入的 ADS 对比结果
  if ((props.dims || []).length) {
    const type = DIM_TYPE_MAP[dimension.value]
    return props.dims
      .filter(d => String(d.dimType ?? d.DIM_TYPE ?? '').toUpperCase() === type)
      .sort((a, b) => Number(a.sortNo ?? a.SORT_NO ?? 0) - Number(b.sortNo ?? b.SORT_NO ?? 0))
      .map(d => ({
        name: d.dimName ?? d.DIM_NAME ?? '其他',
        flights: Number(d.flightCnt ?? d.FLIGHT_CNT ?? 0),
        high: Number(d.highRiskCnt ?? d.HIGH_RISK_CNT ?? 0),
        faultAnom: Number(d.faultAnomCnt ?? d.FAULT_ANOM_CNT ?? 0),
        onTimeRate: Number(d.onTimeRate ?? d.ON_TIME_RATE ?? 0),
        avgRisk: Number(d.avgRiskScore ?? d.AVG_RISK_SCORE ?? 0),
      }))
  }
  const field = FIELD_MAP[dimension.value]
  const order = ORDER_MAP[dimension.value]
  const bucket = new Map()
  order.forEach(k => bucket.set(k, []))
  props.records.forEach(r => {
    const k = r[field] || '其他'
    if (!bucket.has(k)) bucket.set(k, [])
    bucket.get(k).push(r)
  })
  return [...bucket.entries()]
    .filter(([, arr]) => arr.length > 0)
    .map(([name, arr]) => {
      const n = arr.length
      const high = arr.filter(r => r.riskLevel === '高风险').length
      const faultAnom = arr.filter(r => r.faultCodeMax > 0 || !!r.anomalyTypeDetect).length
      const onTime = arr.filter(r => Number(r.overdueDays || 0) === 0).length
      const avgRisk = Number((arr.reduce((s, r) => s + Number(r.riskScore || 0), 0) / n).toFixed(1))
      return {
        name,
        flights: n,
        high,
        faultAnom,
        onTimeRate: Number(((onTime / n) * 100).toFixed(1)),
        avgRisk,
      }
    })
})

const chartOption = computed(() => {
  const list = grouped.value
  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
    },
    legend: {
      top: 0,
      textStyle: { fontSize: 11, color: '#606266' },
      data: ['试飞架次', '高风险架次', '故障/异常架次', '按期率(%)'],
    },
    grid: { left: 42, right: 44, top: 34, bottom: 26 },
    xAxis: {
      type: 'category',
      data: list.map(i => i.name),
      axisLabel: { fontSize: 11, color: '#475569', interval: 0 },
      axisLine: { lineStyle: { color: '#dcdfe6' } },
    },
    yAxis: [
      {
        type: 'value',
        name: '架次',
        nameTextStyle: { fontSize: 11, color: '#909399' },
        splitLine: { lineStyle: { color: '#f0f2f5' } },
        axisLabel: { fontSize: 11, color: '#606266' },
      },
      {
        type: 'value',
        name: '按期率%',
        min: 0,
        max: 100,
        nameTextStyle: { fontSize: 11, color: '#909399' },
        splitLine: { show: false },
        axisLabel: { fontSize: 11, color: '#606266', formatter: '{value}%' },
      },
    ],
    series: [
      {
        name: '试飞架次',
        type: 'bar',
        barMaxWidth: 22,
        itemStyle: { color: '#36B4BD', borderRadius: [3, 3, 0, 0] },
        data: list.map(i => i.flights),
      },
      {
        name: '高风险架次',
        type: 'bar',
        barMaxWidth: 22,
        itemStyle: { color: '#f56c6c', borderRadius: [3, 3, 0, 0] },
        data: list.map(i => i.high),
      },
      {
        name: '故障/异常架次',
        type: 'bar',
        barMaxWidth: 22,
        itemStyle: { color: '#e6a23c', borderRadius: [3, 3, 0, 0] },
        data: list.map(i => i.faultAnom),
      },
      {
        name: '按期率(%)',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        symbolSize: 6,
        itemStyle: { color: '#2b5f8f' },
        lineStyle: { color: '#2b5f8f', width: 2 },
        data: list.map(i => i.onTimeRate),
      },
    ],
  }
})

const summaryText = computed(() => {
  const list = grouped.value
  if (!list.length) return '暂无对比数据。'
  const worstOnTime = [...list].sort((a, b) => a.onTimeRate - b.onTimeRate)[0]
  const mostHigh = [...list].sort((a, b) => b.high - a.high)[0]
  return `${worstOnTime.name} 按期率最低（${worstOnTime.onTimeRate}%）；${mostHigh.name} 高风险架次最多（${mostHigh.high} 架次，平均风险分 ${mostHigh.avgRisk}）。`
})
</script>

<style scoped>
.fpu-left {
  display: flex;
  align-items: center;
  gap: 8px;
}
.fpu-summary {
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
.fpus-badge {
  flex-shrink: 0;
  padding: 1px 6px;
  border-radius: 4px;
  background: #eaf7f8;
  color: #2b9097;
  font-weight: 600;
  font-size: 11px;
}
.fpus-text {
  line-height: 1.4;
}
</style>

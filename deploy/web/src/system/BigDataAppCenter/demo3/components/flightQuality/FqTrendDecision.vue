<template>
  <section class="h-panel">
    <div class="h-panel-header">
      <div class="ftd-left">
        <h3 class="h-panel-title">月度试飞质量趋势预测与研制优化建议</h3>
        <span class="ftd-hint">历史 12 个月（2025-12 至 2026-11）+ 未来 3 个月趋势预测（2026-12 至 2027-02）</span>
      </div>
      <el-button size="small" type="primary" @click="dispatchAll">全部建议下发决策台账</el-button>
    </div>

    <div class="h-panel-body">
      <div class="ftd-grid">
        <div class="ftd-chart-card">
          <div class="ftd-sub">月度试飞架次、实测按期率与未来 3 个月趋势预测（考核目标 80%）</div>
          <EChartBox :option="trendOption" height="252px" />
        </div>

        <div class="ftd-rec-card">
          <div class="ftd-sub-row">
            <span class="ftd-sub">基于飞控研制质量主题的研制优化建议</span>
            <el-tag size="small" effect="plain" type="warning">{{ recommendations.length }} 条实时生成</el-tag>
          </div>
          <div class="ftd-rec-list">
            <div v-for="rec in recommendations" :key="rec.id" class="ftd-rec-item">
              <div class="fri-top">
                <el-tag size="small" :type="rec.priority === '高' ? 'danger' : 'warning'">{{ rec.priority }}优先</el-tag>
                <strong class="fri-title">{{ rec.action }}</strong>
              </div>
              <div class="fri-signal">数据依据：{{ rec.signal }}</div>
              <div class="fri-foot">
                <span class="fri-unit">责任单位：{{ rec.targetUnit }}</span>
                <el-button size="small" link type="primary" @click="$emit('dispatch-decision', [rec])">下发单条</el-button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import EChartBox from '#bdac-demo/components/EChartBox.vue'

const props = defineProps({
  records: { type: Array, default: () => [] },
  /** ADS_FQ_MONTHLY_TREND_ADVICE 行（MONTH / FORECAST / ADVICE，优先于 records 计算） */
  trend: { type: Array, default: () => [] },
})

const emit = defineEmits(['dispatch-decision'])

const hasAds = computed(() => (props.trend || []).length > 0)
const trendRows = (type) => (props.trend || [])
  .filter(d => String(d.periodType ?? d.PERIOD_TYPE ?? '').toUpperCase() === type)
  .sort((a, b) => Number(a.sortNo ?? a.SORT_NO ?? 0) - Number(b.sortNo ?? b.SORT_NO ?? 0))
const numVal = (value, defaultValue = 0) => (value == null || value === '' ? defaultValue : Number(value))

/** 静态月度试飞数据（历史 12 个月，试飞架次合计 898 与总览一致） */
const STATIC_MONTHLY = [
  { month: '2025-12', flights: 62, onTimeRate: 58.1, faultAnom: 9 },
  { month: '2026-01', flights: 71, onTimeRate: 62.9, faultAnom: 12 },
  { month: '2026-02', flights: 58, onTimeRate: 55.6, faultAnom: 8 },
  { month: '2026-03', flights: 79, onTimeRate: 68.4, faultAnom: 14 },
  { month: '2026-04', flights: 83, onTimeRate: 70.2, faultAnom: 11 },
  { month: '2026-05', flights: 76, onTimeRate: 72.1, faultAnom: 13 },
  { month: '2026-06', flights: 81, onTimeRate: 66.7, faultAnom: 10 },
  { month: '2026-07', flights: 68, onTimeRate: 60.8, faultAnom: 9 },
  { month: '2026-08', flights: 74, onTimeRate: 63.5, faultAnom: 12 },
  { month: '2026-09', flights: 86, onTimeRate: 69.8, faultAnom: 15 },
  { month: '2026-10', flights: 79, onTimeRate: 71.6, faultAnom: 10 },
  { month: '2026-11', flights: 81, onTimeRate: 65.5, faultAnom: 17 },
]

/** 未来 3 个月趋势预测按期率（考核目标 80%） */
const STATIC_FORECAST = [
  { month: '2026-12', rate: 66.8 },
  { month: '2027-01', rate: 68.2 },
  { month: '2027-02', rate: 69.5 },
]

const monthlyStats = computed(() =>
  STATIC_MONTHLY.map(item => ({ ...item, label: item.month.slice(2) }))
)

/** 未来预测月份标签（静态模拟数据） */
const forecastMonths = computed(() =>
  STATIC_FORECAST.map(item => `${item.month.slice(2)}(预)`)
)

// 基于历史记录按期率进行最小二乘线性外推（仅用于研制优化建议，图表使用上方静态模拟数据）
const forecastRates = computed(() => {
  if (hasAds.value) {
    return trendRows('FORECAST').map(d => Number(numVal(d.forecastRate ?? d.FORECAST_RATE).toFixed(1)))
  }
  const monthMap = new Map()
  props.records.forEach(r => {
    const m = String(r.planFinishDate || '').slice(0, 7)
    if (!m) return
    if (!monthMap.has(m)) monthMap.set(m, [])
    monthMap.get(m).push(r)
  })
  const ys = [...monthMap.entries()]
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([, arr]) => Number(((arr.filter(x => Number(x.overdueDays || 0) === 0).length / arr.length) * 100).toFixed(1)))
  const n = ys.length
  if (n < 2) return []
  const meanX = (n - 1) / 2
  const meanY = ys.reduce((a, b) => a + b, 0) / n
  let num = 0
  let den = 0
  for (let i = 0; i < n; i++) {
    num += (i - meanX) * (ys[i] - meanY)
    den += (i - meanX) * (i - meanX)
  }
  const slope = den ? num / den : 0
  const intercept = meanY - slope * meanX
  return [0, 1, 2].map(step => {
    const val = intercept + slope * (n + step)
    return Number(Math.max(0, Math.min(100, val)).toFixed(1))
  })
})

const trendOption = computed(() => {
  const list = monthlyStats.value
  const futureLabels = forecastMonths.value
  const allLabels = [...list.map(i => i.label), ...futureLabels]
  const lastActual = list.length ? list[list.length - 1].onTimeRate : null

  const flightsSeries = [...list.map(i => i.flights), null, null, null]
  const faultSeries = [...list.map(i => i.faultAnom), null, null, null]
  const actualRateSeries = [...list.map(i => i.onTimeRate), null, null, null]
  const forecastSeries = [
    ...Array(Math.max(0, list.length - 1)).fill(null),
    lastActual,
    ...STATIC_FORECAST.map(item => item.rate),
  ]

  return {
    tooltip: { trigger: 'axis' },
    legend: {
      top: 0,
      textStyle: { fontSize: 11, color: '#606266' },
      data: ['试飞架次', '故障与异常数', '实测按期率(%)', '趋势预测(%)', '80% 考核目标'],
    },
    grid: { left: 40, right: 44, top: 34, bottom: 26 },
    xAxis: {
      type: 'category',
      data: allLabels,
      axisLabel: { fontSize: 10.5, color: '#475569', interval: 0, rotate: 18 },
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
        barMaxWidth: 18,
        itemStyle: { color: '#bfe7ea', borderRadius: [3, 3, 0, 0] },
        data: flightsSeries,
      },
      {
        name: '故障与异常数',
        type: 'bar',
        barMaxWidth: 12,
        itemStyle: { color: '#f56c6c', borderRadius: [3, 3, 0, 0] },
        data: faultSeries,
      },
      {
        name: '实测按期率(%)',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        symbolSize: 6,
        itemStyle: { color: '#36B4BD' },
        lineStyle: { color: '#36B4BD', width: 2.2 },
        data: actualRateSeries,
      },
      {
        name: '趋势预测(%)',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        symbolSize: 6,
        itemStyle: { color: '#e6a23c' },
        lineStyle: { color: '#e6a23c', width: 2.2, type: 'dashed' },
        data: forecastSeries,
      },
      {
        name: '80% 考核目标',
        type: 'line',
        yAxisIndex: 1,
        symbol: 'none',
        lineStyle: { color: '#909399', type: 'dotted', width: 1.5 },
        data: allLabels.map(() => 80),
      },
    ],
  }
})

const recommendations = computed(() => {
  // 优先使用页面编排流程生成的优化建议（ADS ADVICE 行）
  if (hasAds.value) {
    const adviceRows = trendRows('ADVICE')
    if (adviceRows.length) {
      return adviceRows.map(d => ({
        id: d.adviceId ?? d.ADVICE_ID,
        priority: d.priority ?? d.PRIORITY,
        targetUnit: d.targetUnit ?? d.TARGET_UNIT,
        action: d.action ?? d.ACTION,
        signal: d.dataSignal ?? d.DATA_SIGNAL,
        impact: d.expectedEffect ?? d.EXPECTED_EFFECT,
      }))
    }
  }
  const rows = props.records
  const highRows = rows.filter(r => r.riskLevel === '高风险')
  const lowBat = rows.filter(r => r.anomalyTypeDetect === 'threshold')
  const p1Rows = rows.filter(r => r.anomalyLevel === 'P1')
  const gpsLost = rows.filter(r => Number(r.gpsFixMin) === 0)

  const unitMap = new Map()
  rows.forEach(r => {
    if (!unitMap.has(r.respUnit)) unitMap.set(r.respUnit, [])
    unitMap.get(r.respUnit).push(r)
  })
  const worstUnit = [...unitMap.entries()]
    .map(([u, arr]) => ({
      unit: u,
      onTimeRate: ((arr.filter(x => x.overdueDays === 0).length / arr.length) * 100).toFixed(1),
      high: arr.filter(x => x.riskLevel === '高风险').length,
    }))
    .sort((a, b) => Number(a.onTimeRate) - Number(b.onTimeRate))[0]

  const projFaults = ['HUD-60', 'DAU-50', 'IMA-800', 'TMS-70']
    .map(p => ({
      proj: p,
      fault: rows.filter(r => r.projectCode === p && Number(r.faultCodeMax || 0) > 0).length,
    }))
    .sort((a, b) => b.fault - a.fault)

  const nextPred = forecastRates.value.length ? forecastRates.value[forecastRates.value.length - 1] : 58.4

  return [
    {
      id: 'REC-FQ-01',
      priority: '高',
      targetUnit: worstUnit?.unit || '航电研发中心',
      action: `针对${worstUnit?.unit || '航电研发中心'}验证阶段试飞任务开展排期专项复核`,
      signal: `高风险共 ${highRows.length} 架次，${worstUnit ? `${worstUnit.unit}按期率仅 ${worstUnit.onTimeRate}%（含高风险 ${worstUnit.high} 架次）` : '验证阶段延期集中'}；若不干预预计 3 个月后按期率降至 ${nextPred}%`,
      impact: '预计缩短验证阶段平均超期天数 4~6 天，拉回按期率走势',
    },
    {
      id: 'REC-FQ-02',
      priority: '高',
      targetUnit: '航电研发中心 / 座舱显示研究所',
      action: '开展电池欠压（bat_volt < 9.5V）与 P1 级遥测异常专项排查',
      signal: `异常检测算法检出 P1 严重异常 ${p1Rows.length} 架次，其中电池欠压阈值异常 ${lowBat.length} 架次`,
      impact: '提前消除飞控供电及未解锁高 PWM 逻辑安全隐患',
    },
    {
      id: 'REC-FQ-03',
      priority: '中',
      targetUnit: '系统总体部 / 机电事业部',
      action: `开展高故障型号（${projFaults[0]?.proj} / ${projFaults[1]?.proj}）与 GPS 失锁专项核查`,
      signal: `${projFaults[0]?.proj} 飞控故障 ${projFaults[0]?.fault} 次、${projFaults[1]?.proj} 故障 ${projFaults[1]?.fault} 次，全主题共记录 GPS 失锁 ${gpsLost.length} 架次`,
      impact: '降低试飞故障复现率并提升定位链路稳定性',
    },
  ]
})

const dispatchAll = () => {
  emit('dispatch-decision', recommendations.value)
}
</script>

<style scoped>
.ftd-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.ftd-hint {
  font-size: 11.5px;
  color: #909399;
}
.ftd-grid {
  display: grid;
  grid-template-columns: 1.42fr 1fr;
  gap: 12px;
}
.ftd-chart-card,
.ftd-rec-card {
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 6px;
  padding: 10px 12px;
  background: #fff;
}
.ftd-sub-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.ftd-sub {
  font-size: 12.5px;
  font-weight: 600;
  color: #384452;
  margin-bottom: 6px;
}
.ftd-sub-row .ftd-sub {
  margin-bottom: 0;
}
.ftd-rec-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.ftd-rec-item {
  padding: 8px 10px;
  border: 1px solid rgba(0, 0, 0, 0.07);
  border-radius: 6px;
  background: #fafbfc;
}
.fri-top {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 4px;
}
.fri-title {
  font-size: 12.5px;
  color: #29343D;
  line-height: 1.35;
}
.fri-signal {
  font-size: 11.5px;
  color: #606266;
  margin-bottom: 4px;
  line-height: 1.4;
}
.fri-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.fri-unit {
  font-size: 11px;
  color: #7987a1;
}
@media (max-width: 1200px) {
  .ftd-grid {
    grid-template-columns: 1fr;
  }
}
</style>

<script setup lang="ts">
  import { computed, ref } from 'vue'
  import { useEChart } from './useEChart'
  import { overviewKpis, PATTERN_TYPES, patternRecords, turningPoints, DAYS_30 } from './mock'

  // 模式类型分布
  const pieOption = computed<echarts.EChartsOption>(() => {
    const data = PATTERN_TYPES.map((t) => ({
      name: t.name,
      value: patternRecords.filter((p) => p.type === t.key).length,
      itemStyle: { color: t.color }
    }))
    return {
      tooltip: { trigger: 'item', formatter: '{b}: {c} 条 ({d}%)' },
      legend: { bottom: 0, left: 'center', icon: 'roundRect', itemWidth: 12, itemHeight: 12, textStyle: { fontSize: 12 } },
      series: [
        {
          type: 'pie',
          radius: ['42%', '68%'],
          center: ['50%', '44%'],
          avoidLabelOverlap: true,
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          label: { show: false },
          labelLine: { show: false },
          data
        }
      ]
    }
  })
  const pieRef = ref<HTMLElement>()
  const pie = useEChart(pieRef, pieOption)

  // 近 30 天采集量趋势
  const collectValues = DAYS_30.map((_, i) =>
    Math.round((380 + 120 * Math.sin((i / 30) * Math.PI * 2) + i * 8 + (Math.random() - 0.5) * 60) * 10) / 10
  )
  const trendOption = computed<echarts.EChartsOption>(() => ({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 10, right: 20, top: 20, bottom: 30, containLabel: true },
    xAxis: { type: 'category', data: DAYS_30, boundaryGap: false, axisLine: { lineStyle: { color: '#e5e7eb' } }, axisLabel: { color: '#9ca3af', fontSize: 10 } },
    yAxis: { type: 'value', name: '万条/日', nameTextStyle: { color: '#9ca3af', fontSize: 10 }, axisLine: { show: false }, axisTick: { show: false }, splitLine: { lineStyle: { color: '#f0f2f5', type: 'dashed' } }, axisLabel: { color: '#9ca3af', fontSize: 10 } },
    series: [
      {
        type: 'line',
        data: collectValues,
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        itemStyle: { color: '#5B8FF9' },
        lineStyle: { width: 2, color: '#5B8FF9' },
        areaStyle: {
          color: {
            type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(91,143,249,0.35)' },
              { offset: 1, color: 'rgba(91,143,249,0.02)' }
            ]
          }
        }
      }
    ]
  }))
  const trendRef = ref<HTMLElement>()
  const trend = useEChart(trendRef, trendOption)

  const recentEvents = computed(() => [
    ...patternRecords.slice(0, 3).map((p) => ({
      time: p.discoveredAt, type: '模式发现', title: p.name, tag: p.type, level: 'info' as const
    })),
    ...turningPoints.slice(0, 3).map((t) => ({
      time: `2026-${t.time} 00:00:00`, type: '趋势预警', title: `${t.metric}出现${t.type}`, tag: t.type, level: 'warning' as const
    }))
  ].sort((a, b) => (a.time < b.time ? 1 : -1)))

  const tagType = (level: string) => (level === 'warning' ? 'warning' : 'info')
</script>

<template>
  <div class="bdac-page">
    <div class="page-head">
      <div>
        <h3>应用总览</h3>
        <p>从海量已采集数据中提取有价值信息、发现模式与趋势，支撑数据驱动的决策与业务优化。</p>
      </div>
    </div>

    <!-- KPI -->
    <el-row :gutter="12" class="kpi-row">
      <el-col v-for="k in overviewKpis" :key="k.label" :span="24 / overviewKpis.length">
        <el-card shadow="never" class="kpi-card">
          <div class="kpi-label">{{ k.label }}</div>
          <div class="kpi-value">
            <span class="num" :style="{ color: k.color }">{{ k.value }}</span>
            <span class="unit">{{ k.unit }}</span>
            <span class="trend">{{ k.trend }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 闭环说明 -->
    <el-card shadow="never" class="flow-card">
      <div class="flow">
        <div class="flow-item" v-for="(s, i) in ['海量数据采集', '模式发现', '趋势分析', '决策建议', '业务优化']" :key="s">
          <span class="flow-idx">{{ i + 1 }}</span>
          <span class="flow-text">{{ s }}</span>
          <el-icon v-if="i < 4" class="flow-arrow"><ArrowRight /></el-icon>
        </div>
      </div>
    </el-card>

    <el-row :gutter="12">
      <el-col :span="10">
        <el-card shadow="never" class="chart-card">
          <template #header><span class="card-title">模式类型分布</span></template>
          <div ref="pieRef" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :span="14">
        <el-card shadow="never" class="chart-card">
          <template #header><span class="card-title">近 30 天数据采集量趋势</span></template>
          <div ref="trendRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="table-card">
      <template #header><span class="card-title">最新发现与预警</span></template>
      <el-table :data="recentEvents" border stripe size="small" style="width: 100%">
        <el-table-column prop="time" label="时间" width="170" />
        <el-table-column prop="type" label="类别" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="tagType(row.level)">{{ row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="内容" min-width="280" show-overflow-tooltip />
        <el-table-column prop="tag" label="标签" width="130" />
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
  .bdac-page { height: calc(100vh - 119px); padding: 15px; box-sizing: border-box; overflow: auto; background-color: #f5f7fa; }
  .page-head { margin-bottom: 12px; }
  .page-head h3 { margin: 0 0 6px; font-size: 18px; font-weight: 600; color: #303133; }
  .page-head p { margin: 0; font-size: 13px; color: #909399; }

  .kpi-row { margin-bottom: 12px; }
  .kpi-card { border: 1px solid #e4e7ed; border-radius: 6px; }
  .kpi-card :deep(.el-card__body) { padding: 14px 16px; }
  .kpi-label { font-size: 13px; color: #909399; }
  .kpi-value { margin-top: 8px; display: flex; align-items: baseline; gap: 6px; }
  .kpi-value .num { font-size: 28px; font-weight: 700; }
  .kpi-value .unit { font-size: 13px; color: #606266; }
  .kpi-value .trend { margin-left: auto; font-size: 12px; color: #67c23a; }

  .flow-card { margin-bottom: 12px; border: 1px solid #e4e7ed; border-radius: 6px; }
  .flow-card :deep(.el-card__body) { padding: 12px 16px; }
  .flow { display: flex; align-items: center; justify-content: space-between; }
  .flow-item { display: flex; align-items: center; gap: 8px; }
  .flow-idx { width: 22px; height: 22px; border-radius: 50%; background: #5B8FF9; color: #fff; font-size: 12px; display: flex; align-items: center; justify-content: center; }
  .flow-text { font-size: 13px; color: #303133; font-weight: 500; }
  .flow-arrow { color: #c0c4cc; }

  .chart-card, .table-card { margin-bottom: 12px; border: 1px solid #e4e7ed; border-radius: 6px; }
  .card-title { font-size: 14px; font-weight: 600; color: #303133; }
  .chart { width: 100%; height: 300px; }
</style>

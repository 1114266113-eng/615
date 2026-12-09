<script setup lang="ts">
  import { computed, ref } from 'vue'
  import { useEChart } from './useEChart'
  import { trendMetrics, turningPoints, DAYS_30, type TrendMetric } from './mock'

  const range = ref('近30天')
  const selectedKeys = ref<string[]>(trendMetrics.map((m) => m.key))
  const selectedMetrics = computed<TrendMetric[]>(() =>
    trendMetrics.filter((m) => selectedKeys.value.includes(m.key))
  )

  // 7 日移动平均作为趋势项
  const movingAvg = (arr: number[], win = 7) =>
    arr.map((_, i) => {
      const s = Math.max(0, i - Math.floor(win / 2))
      const e = Math.min(arr.length, i + Math.ceil(win / 2))
      const slice = arr.slice(s, e)
      return Math.round((slice.reduce((a, b) => a + b, 0) / slice.length) * 10) / 10
    })

  const primary = computed(() => selectedMetrics.value[0] || trendMetrics[0])

  const trendOption = computed<echarts.EChartsOption>(() => {
    // 拐点标注：匹配每条序列
    const markPointsByMetric = (m: TrendMetric) =>
      turningPoints
        .filter((t) => t.metric === m.name)
        .map((t) => {
          const dayKey = t.time.replace('2026-', '')
          const idx = DAYS_30.indexOf(dayKey)
          return idx >= 0 ? { name: t.type, coord: [dayKey, m.values[idx]], value: t.type } : null
        })
        .filter(Boolean) as any[]

    return {
      tooltip: { trigger: 'axis' },
      legend: { bottom: 0, icon: 'roundRect', itemWidth: 12, itemHeight: 12, textStyle: { fontSize: 12 } },
      grid: { left: 10, right: 20, top: 20, bottom: 40, containLabel: true },
      xAxis: { type: 'category', data: DAYS_30, boundaryGap: false, axisLine: { lineStyle: { color: '#e5e7eb' } }, axisLabel: { color: '#9ca3af', fontSize: 10 } },
      yAxis: { type: 'value', axisLine: { show: false }, axisTick: { show: false }, splitLine: { lineStyle: { color: '#f0f2f5', type: 'dashed' } }, axisLabel: { color: '#9ca3af', fontSize: 10 } },
      series: selectedMetrics.value.map((m) => ({
        name: m.name,
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 5,
        data: m.values,
        itemStyle: { color: m.color },
        lineStyle: { width: 2, color: m.color },
        markPoint: {
          symbol: 'pin',
          symbolSize: 44,
          itemStyle: { color: '#E8684A' },
          label: { fontSize: 9, color: '#fff' },
          data: markPointsByMetric(m)
        }
      }))
    }
  })
  const trendChartRef = ref<HTMLElement>()
  const trend = useEChart(trendChartRef, trendOption)

  // 周期分解：趋势 / 周期 / 残差
  const decompOption = computed<echarts.EChartsOption>(() => {
    const m = primary.value
    const trendLine = movingAvg(m.values)
    const seasonal = m.values.map((v, i) => Math.round((v - trendLine[i]) * 10) / 10)
    const residual = seasonal.map((v) => Math.round(v * 0.4 * 10) / 10) // 示意残差
    return {
      tooltip: { trigger: 'axis' },
      legend: { bottom: 0, icon: 'roundRect', itemWidth: 12, itemHeight: 12, textStyle: { fontSize: 11 } },
      grid: { left: 10, right: 15, top: 20, bottom: 40, containLabel: true },
      xAxis: { type: 'category', data: DAYS_30, axisLabel: { color: '#9ca3af', fontSize: 9, interval: 3 } },
      yAxis: { type: 'value', axisLabel: { color: '#9ca3af', fontSize: 10 }, splitLine: { lineStyle: { color: '#f0f2f5', type: 'dashed' } } },
      series: [
        { name: '趋势项', type: 'line', smooth: true, data: trendLine, itemStyle: { color: '#5B8FF9' }, lineStyle: { width: 2 } },
        { name: '周期项', type: 'bar', data: seasonal, itemStyle: { color: '#61DDAA', borderRadius: [3, 3, 0, 0] }, barWidth: '50%' },
        { name: '残差项', type: 'line', data: residual, smooth: true, itemStyle: { color: '#9270CA' }, lineStyle: { width: 1.5, type: 'dashed' } }
      ]
    }
  })
  const decompRef = ref<HTMLElement>()
  const decomp = useEChart(decompRef, decompOption)

  const tagType = (t: string) => (t === '突变点' ? 'danger' : t === '上升拐点' ? 'warning' : 'success')
</script>

<template>
  <div class="bdac-page">
    <div class="page-head">
      <div>
        <h3>趋势分析</h3>
        <p>侧重指标随时间的方向性变化（上升、下降、拐点），并做周期分解与突变检测。</p>
      </div>
    </div>

    <el-card shadow="never" class="query-card">
      <el-form :inline="true">
        <el-form-item label="分析指标">
          <el-select v-model="selectedKeys" multiple collapse-tags collapse-tags-tooltip placeholder="选择指标" style="width: 420px">
            <el-option v-for="m in trendMetrics" :key="m.key" :label="`${m.name}（${m.unit}）`" :value="m.key" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-radio-group v-model="range" size="default">
            <el-radio-button label="近7天" disabled>近7天</el-radio-button>
            <el-radio-button label="近30天">近30天</el-radio-button>
            <el-radio-button label="近90天" disabled>近90天</el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>
    </el-card>

    <el-row :gutter="12">
      <el-col :span="16">
        <el-card shadow="never" class="chart-card">
          <template #header><span class="card-title">关键指标趋势（标注拐点）</span></template>
          <div ref="trendChartRef" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never" class="chart-card">
          <template #header><span class="card-title">周期分解：{{ primary.name }}</span></template>
          <div ref="decompRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="table-card">
      <template #header><span class="card-title">趋势拐点检测</span><el-tag size="small" type="info" class="ml">共 {{ turningPoints.length }} 个</el-tag></template>
      <el-table :data="turningPoints" border stripe size="small" style="width: 100%">
        <el-table-column prop="time" label="时间" width="120" />
        <el-table-column prop="metric" label="指标" width="160" />
        <el-table-column prop="type" label="拐点类型" width="120">
          <template #default="{ row }"><el-tag size="small" :type="tagType(row.type)">{{ row.type }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="magnitude" label="变化幅度" width="120" />
        <el-table-column prop="note" label="说明" min-width="320" show-overflow-tooltip />
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
  .bdac-page { height: calc(100vh - 119px); padding: 15px; box-sizing: border-box; overflow: auto; background-color: #f5f7fa; }
  .page-head { margin-bottom: 12px; }
  .page-head h3 { margin: 0 0 6px; font-size: 18px; font-weight: 600; color: #303133; }
  .page-head p { margin: 0; font-size: 13px; color: #909399; }
  .query-card, .chart-card, .table-card { margin-bottom: 12px; border: 1px solid #e4e7ed; border-radius: 6px; }
  .query-card :deep(.el-card__body) { padding: 14px 16px 2px; }
  .card-title { font-size: 14px; font-weight: 600; color: #303133; }
  .ml { margin-left: 8px; }
  .chart { width: 100%; height: 320px; }
</style>

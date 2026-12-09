<template>
  <div class="slot-blocks">
    <div v-if="error" class="sb-fallback">接口异常：{{ error }}（已回退本地数据展示）</div>

    <div v-if="loading" class="sb-loading">
      <el-icon class="is-loading"><Loading /></el-icon>
      <span>正在请求区块数据接口…</span>
    </div>

    <template v-else>
      <template v-for="(b, i) in blocks" :key="i">
        <!-- 指标卡 -->
        <div v-if="b.type === 'kpi'" class="sb-kpis">
          <div v-for="k in b.items" :key="k.label" class="sb-kpi">
            <div class="sbk-label">{{ k.label }}</div>
            <div class="sbk-line">
              <span class="sbk-value">{{ k.value }}</span>
              <span v-if="k.unit" class="sbk-unit">{{ k.unit }}</span>
            </div>
            <div class="sbk-meta">
              <span :class="['sbk-delta', `is-${k.deltaType || 'flat'}`]">{{ k.delta || '' }}</span>
              <span v-if="k.sub" class="sbk-sub">{{ k.sub }}</span>
            </div>
          </div>
        </div>

        <!-- 折线 / 多序列趋势 -->
        <div v-else-if="b.type === 'line'" class="sb-chart">
          <div class="sbc-title">{{ b.title }}</div>
          <EChartBox :option="lineOption(b)" :height="`${b.height || 210}px`" />
        </div>

        <!-- 柱状 / 分布 -->
        <div v-else-if="b.type === 'bar'" class="sb-chart">
          <div class="sbc-title">{{ b.title }}</div>
          <EChartBox :option="barOption(b)" :height="`${b.height || 210}px`" />
        </div>

        <!-- 占比 -->
        <div v-else-if="b.type === 'pie'" class="sb-chart">
          <div class="sbc-title">{{ b.title }}</div>
          <EChartBox :option="pieOption(b)" :height="`${b.height || 210}px`" />
        </div>

        <!-- 交叉热力矩阵 -->
        <div v-else-if="b.type === 'matrix'" class="sb-chart">
          <div class="sbc-title">
            {{ b.title }}
            <el-tag v-if="b.hint" size="small" effect="plain" type="info">{{ b.hint }}</el-tag>
          </div>
          <EChartBox :option="matrixOption(b)" :height="`${b.height || 210}px`" />
        </div>

        <!-- 预警 / 排行清单 -->
        <div v-else-if="b.type === 'list'" class="sb-list">
          <div class="sbc-title">{{ b.title }}</div>
          <div v-for="(it, j) in b.items" :key="j" class="sb-list-item">
            <div class="sbli-main">
              <div class="sbli-title">
                {{ it.title }}
                <el-tag v-if="it.tag" size="small" :type="it.tagType || 'warning'" effect="plain">{{ it.tag }}</el-tag>
              </div>
              <div class="sbli-meta">
                <span v-for="(m, k) in it.meta || []" :key="k">{{ m }}</span>
              </div>
            </div>
            <div v-if="it.score !== undefined" class="sbli-score">
              {{ it.scoreLabel || '评分' }} <strong>{{ it.score }}</strong>
            </div>
          </div>
          <div v-if="!(b.items || []).length" class="sb-empty">暂无命中记录</div>
        </div>

        <!-- 明细表 -->
        <div v-else-if="b.type === 'table'" class="sb-table">
          <div class="sbc-title">{{ b.title }}</div>
          <el-table :data="b.rows || []" size="small" style="width: 100%" max-height="240">
            <el-table-column v-for="c in b.columns || []" :key="c.prop" :prop="c.prop" :label="c.label"
              :min-width="c.width || 110" show-overflow-tooltip />
          </el-table>
        </div>

        <!-- 结论 / 建议文本 -->
        <div v-else-if="b.type === 'text'" class="sb-text">
          <div class="sbc-title">{{ b.title }}</div>
          <p v-for="(line, j) in b.lines || []" :key="j" class="sb-text-line">{{ line }}</p>
        </div>
      </template>

      <div v-if="!blocks.length" class="sb-empty">该区块接口未返回数据块，请检查接口契约。</div>
    </template>
  </div>
</template>

<script setup>
import EChartBox from '#bdac-demo/components/EChartBox.vue'

defineProps({
  // [{ type: 'kpi'|'line'|'bar'|'pie'|'matrix'|'list'|'table'|'text', ... }]
  blocks: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
})

const PALETTE = ['#36B4BD', '#72cad0', '#e6a23c', '#f56c6c', '#949eb7', '#c9b8e8']

const lineOption = (b) => ({
  tooltip: { trigger: 'axis' },
  legend: b.series?.length > 1 ? { top: 0, textStyle: { color: '#606266', fontSize: 11 } } : undefined,
  grid: { left: 44, right: b.yAxisRight ? 46 : 20, top: b.series?.length > 1 ? 34 : 22, bottom: 28 },
  xAxis: { type: 'category', data: b.xLabels || [], axisLabel: { fontSize: 10.5 } },
  yAxis: [
    { type: 'value', name: b.yName || '', nameTextStyle: { fontSize: 11 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
    ...(b.yAxisRight ? [{ type: 'value', name: b.yAxisRight.name, min: b.yAxisRight.min, max: b.yAxisRight.max, nameTextStyle: { fontSize: 11 }, splitLine: { show: false } }] : []),
  ],
  series: (b.series || []).map((s, i) => ({
    name: s.name,
    type: s.dashed ? 'line' : 'line',
    yAxisIndex: s.rightAxis ? 1 : 0,
    smooth: true,
    symbolSize: s.dashed ? 0 : 6,
    lineStyle: { color: s.color || PALETTE[i % PALETTE.length], width: s.width || 2.2, type: s.dashed ? 'dashed' : 'solid' },
    itemStyle: { color: s.color || PALETTE[i % PALETTE.length] },
    areaStyle: s.area ? { opacity: 0.18 } : undefined,
    data: s.data || [],
  })),
})

const barOption = (b) => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  legend: (b.series || []).length > 1 ? { top: 0, textStyle: { color: '#606266', fontSize: 11 } } : undefined,
  grid: { left: b.horizontal ? 90 : 44, right: 20, top: (b.series || []).length > 1 ? 34 : 22, bottom: 28 },
  ...(b.horizontal
    ? { xAxis: { type: 'value', splitLine: { lineStyle: { color: '#ebeef5' } } }, yAxis: { type: 'category', data: b.xLabels || [], axisLabel: { fontSize: 10.5 } } }
    : { xAxis: { type: 'category', data: b.xLabels || [], axisLabel: { fontSize: 10.5, rotate: b.rotate || 0 } }, yAxis: { type: 'value', splitLine: { lineStyle: { color: '#ebeef5' } } } }),
  series: (b.series || [{ name: b.name || '数量', data: b.data || [] }]).map((s, i) => ({
    name: s.name,
    type: 'bar',
    barMaxWidth: 24,
    stack: b.stack ? 'total' : undefined,
    areaStyle: undefined,
    itemStyle: { color: s.color || PALETTE[i % PALETTE.length], borderRadius: b.horizontal ? [0, 3, 3, 0] : [3, 3, 0, 0] },
    data: s.data || [],
  })),
})

const pieOption = (b) => ({
  tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
  legend: { bottom: 0, textStyle: { color: '#606266', fontSize: 11 } },
  series: [{
    type: 'pie',
    radius: ['40%', '66%'],
    center: ['50%', '44%'],
    itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
    label: { show: false },
    data: (b.data || []).map((d, i) => ({ ...d, itemStyle: { color: d.color || PALETTE[i % PALETTE.length] } })),
  }],
})

const matrixOption = (b) => {
  const cells = []
  ;(b.values || []).forEach((row, y) => {
    row.forEach((v, x) => cells.push([x, y, v]))
  })
  return {
    tooltip: { formatter: p => `${b.xLabels?.[p.value[0]]} × ${b.yLabels?.[p.value[1]]}：${p.value[2]}` },
    grid: { left: 90, right: 20, top: 12, bottom: 52 },
    xAxis: { type: 'category', data: b.xLabels || [], axisLabel: { fontSize: 10, rotate: 24 }, splitArea: { show: true } },
    yAxis: { type: 'category', data: b.yLabels || [], axisLabel: { fontSize: 10.5 }, splitArea: { show: true } },
    visualMap: { min: b.min ?? 0, max: b.max ?? 20, calculable: false, orient: 'horizontal', left: 'center', bottom: 0, inRange: { color: ['#eef6f7', '#36B4BD', '#e6a23c'] }, textStyle: { fontSize: 10 } },
    series: [{ type: 'heatmap', label: { show: true, fontSize: 10 }, data: cells }],
  }
}
</script>

<style scoped>
.slot-blocks { display: flex; flex-direction: column; gap: 10px; }

.sb-loading { display: flex; align-items: center; gap: 8px; padding: 22px 0; justify-content: center; color: #909399; font-size: 12.5px; }
.sb-fallback { padding: 6px 10px; border: 1px solid #fde2e2; border-radius: 6px; background: #fef0f0; color: #c45656; font-size: 11.5px; }
.sb-empty { padding: 14px 0; text-align: center; color: #a8abb2; font-size: 12px; }

.sb-kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(130px, 1fr)); gap: 8px; }
.sb-kpi { padding: 9px 11px; border: 1px solid var(--el-border-color-lighter); border-radius: 6px; background: #fafbfc; }
.sbk-label { font-size: 11.5px; color: #7987a1; }
.sbk-line { margin-top: 3px; display: flex; align-items: baseline; gap: 3px; }
.sbk-value { font-size: 21px; font-weight: 700; color: #323251; }
.sbk-unit { font-size: 11px; color: #909399; }
.sbk-meta { margin-top: 2px; display: flex; gap: 8px; font-size: 10.5px; }
.sbk-delta.is-up { color: #36B4BD; }
.sbk-delta.is-down { color: #f56c6c; }
.sbk-delta.is-flat { color: #909399; }
.sbk-sub { color: #a8abb2; }

.sb-chart { border: 1px solid var(--el-border-color-lighter); border-radius: 6px; padding: 8px 10px; background: #fff; }
.sbc-title { display: flex; align-items: center; gap: 8px; font-size: 12px; font-weight: 600; color: #323251; margin-bottom: 4px; }

.sb-list { border: 1px solid var(--el-border-color-lighter); border-radius: 6px; padding: 8px 10px; background: #fff; }
.sb-list-item { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 7px 8px; border-radius: 5px; }
.sb-list-item + .sb-list-item { border-top: 1px dashed var(--el-border-color-lighter); }
.sbli-title { font-size: 12.5px; color: #303133; display: flex; align-items: center; gap: 6px; }
.sbli-meta { margin-top: 2px; display: flex; flex-wrap: wrap; gap: 10px; font-size: 10.5px; color: #909399; }
.sbli-score { flex-shrink: 0; font-size: 11px; color: #7987a1; }
.sbli-score strong { font-size: 16px; color: #e6a23c; }

.sb-table { border: 1px solid var(--el-border-color-lighter); border-radius: 6px; padding: 8px 10px; background: #fff; }

.sb-text { border: 1px dashed #c2e8eb; border-radius: 6px; padding: 8px 12px; background: #f7fbfb; }
.sb-text-line { margin: 4px 0; font-size: 12px; color: #475069; line-height: 1.65; }
</style>

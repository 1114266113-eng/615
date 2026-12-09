<script setup lang="ts">
  import { computed, ref, watch } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Search, RefreshLeft, MagicStick } from '@element-plus/icons-vue'
  import { useEChart } from './useEChart'
  import {
    PATTERN_TYPES, DOMAINS, RADAR_AXES, patternRecords,
    type PatternRecord, type PatternType
  } from './mock'

  const activeTab = ref<'all' | PatternType>('all')
  const keyword = ref('')
  const page = ref(1)
  const pageSize = ref(10)

  const typeName = (t: PatternType) => PATTERN_TYPES.find((x) => x.key === t)?.name || t
  const typeColor = (t: PatternType) => PATTERN_TYPES.find((x) => x.key === t)?.color || '#999'
  const pct = (n: number) => `${(n * 100).toFixed(1)}%`

  const filtered = computed(() =>
    patternRecords.filter((r) => {
      if (activeTab.value !== 'all' && r.type !== activeTab.value) return false
      if (keyword.value.trim()) {
        const k = keyword.value.trim().toLowerCase()
        const hay = `${r.name} ${r.rule} ${r.businessMeaning} ${r.domain}`.toLowerCase()
        if (!hay.includes(k)) return false
      }
      return true
    })
  )
  const paged = computed(() => {
    const s = (page.value - 1) * pageSize.value
    return filtered.value.slice(s, s + pageSize.value)
  })

  // 满足参考页阈值的记录数：支持度 ≥3% 且 提升度 ≥2.0
  const strongCount = computed(() =>
    patternRecords.filter((r) => r.support >= 0.03 && r.lift >= 2.0).length
  )

  const selected = ref<PatternRecord>(patternRecords[0])
  const selectRow = (row: PatternRecord) => (selected.value = row)
  watch(
    () => activeTab.value,
    () => {
      page.value = 1
      if (filtered.value.length) selected.value = filtered.value[0]
    }
  )

  // 模式强度分布（提升度）—— 当前筛选结果按提升度取前 8
  const topLift = computed(() =>
    [...filtered.value].sort((a, b) => b.lift - a.lift).slice(0, 8)
  )
  const barOption = computed<echarts.EChartsOption>(() => ({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (p: any) => `${p[0].name}<br/>提升度：${p[0].value}` },
    grid: { left: 10, right: 40, top: 10, bottom: 10, containLabel: true },
    xAxis: { type: 'value', axisLine: { show: false }, axisTick: { show: false }, splitLine: { lineStyle: { color: '#f0f2f5', type: 'dashed' } }, axisLabel: { color: '#9ca3af', fontSize: 10 } },
    yAxis: {
      type: 'category',
      inverse: true,
      data: topLift.value.map((r) => r.rule),
      axisLine: { lineStyle: { color: '#e5e7eb' } },
      axisTick: { show: false },
      axisLabel: { color: '#374151', fontSize: 10, width: 160, overflow: 'truncate' }
    },
    series: [
      {
        type: 'bar',
        barWidth: 16,
        itemStyle: { borderRadius: [0, 8, 8, 0] },
        label: { show: true, position: 'right', fontSize: 11, color: '#374151', formatter: (p: any) => p.value.toFixed(1) },
        data: topLift.value.map((r) => ({ value: r.lift, itemStyle: { color: typeColor(r.type) } }))
      }
    ]
  }))
  const barRef = ref<HTMLElement>()
  useEChart(barRef, barOption)

  // 多维参数关联雷达图：选中模式 vs 全体平均
  const avgRadar = computed(() =>
    RADAR_AXES.map((_, i) =>
      Math.round(patternRecords.reduce((s, r) => s + (r.radar[i] || 0), 0) / patternRecords.length)
    )
  )
  const radarOption = computed<echarts.EChartsOption>(() => ({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, icon: 'roundRect', itemWidth: 12, itemHeight: 12, textStyle: { fontSize: 11 } },
    radar: {
      indicator: RADAR_AXES.map((a) => ({ name: a, max: 100 })),
      center: ['50%', '48%'],
      radius: '62%',
      axisName: { color: '#606266', fontSize: 11 },
      splitLine: { lineStyle: { color: '#e5e7eb' } },
      splitArea: { areaStyle: { color: ['#fafbfc', '#fff'] } }
    },
    series: [
      {
        type: 'radar',
        data: [
          {
            value: selected.value.radar,
            name: selected.value.name,
            symbol: 'circle',
            symbolSize: 5,
            lineStyle: { color: '#5B8FF9', width: 2 },
            itemStyle: { color: '#5B8FF9' },
            areaStyle: { color: 'rgba(91,143,249,0.25)' }
          },
          {
            value: avgRadar.value,
            name: '全体平均',
            symbol: 'none',
            lineStyle: { color: '#909399', width: 1.5, type: 'dashed' },
            itemStyle: { color: '#909399' },
            areaStyle: { color: 'rgba(144,147,153,0.12)' }
          }
        ]
      }
    ]
  }))
  const radarRef = ref<HTMLElement>()
  useEChart(radarRef, radarOption)

  // 选中模式关系图
  const graphOption = computed<echarts.EChartsOption>(() => {
    const g = selected.value.graph
    const categories = PATTERN_TYPES.map((t) => ({ name: t.name }))
    return {
      tooltip: { trigger: 'item', formatter: (p: any) => (p.dataType === 'node' ? p.data.name : `${p.data.source} → ${p.data.target}`) },
      legend: [{ data: categories.map((c) => c.name), bottom: 0, textStyle: { fontSize: 10 } }],
      series: [
        {
          type: 'graph',
          layout: 'force',
          roam: true,
          draggable: true,
          force: { repulsion: 300, edgeLength: 85, gravity: 0.08 },
          label: { show: true, fontSize: 11, color: '#333' },
          lineStyle: { color: '#c0c4cc', width: 1.5, curveness: 0.15 },
          categories,
          data: g.nodes.map((n) => ({ ...n, symbolSize: 44, itemStyle: { color: PATTERN_TYPES[n.category % PATTERN_TYPES.length].color } })),
          links: g.links
        }
      ]
    }
  })
  const graphRef = ref<HTMLElement>()
  useEChart(graphRef, graphOption)

  const tagType = (s: string) => (s === '已确认' ? 'success' : s === '已生成决策' ? 'warning' : 'info')
  const runDiscovery = () => ElMessage.success('已启动新一轮模式发现任务')
  const resetAll = () => { activeTab.value = 'all'; keyword.value = ''; page.value = 1 }
</script>

<template>
  <div class="bdac-page">
    <div class="page-head">
      <div>
        <h3>模式发现</h3>
        <p>从海量数据中识别事先未显式设定、但反复出现且具有规律性的结构、关系或行为特征。</p>
      </div>
      <div class="head-actions">
        <el-input v-model="keyword" placeholder="搜索规则 / 业务含义 / 数据域..." clearable style="width: 280px" :prefix-icon="Search" />
        <el-button type="primary" :icon="MagicStick" @click="runDiscovery">发现新模式</el-button>
      </div>
    </div>

    <!-- 7 类模式 Tab -->
    <el-card shadow="never" class="tab-card">
      <el-tabs v-model="activeTab" class="pattern-tabs">
        <el-tab-pane label="全部" name="all" />
        <el-tab-pane v-for="t in PATTERN_TYPES" :key="t.key" :label="t.name" :name="t.key" />
      </el-tabs>
    </el-card>

    <el-row :gutter="12">
      <!-- 左：规则挖掘表 -->
      <el-col :span="15">
        <el-card shadow="never" class="table-card">
          <div class="card-head">
            <span class="card-title">飞行参数关联规则挖掘</span>
            <span class="head-note">支持度 ≥ 3% · 提升度 ≥ 2.0（命中 <b>{{ strongCount }}</b> 条）</span>
          </div>
          <el-table :data="paged" border stripe size="small" height="360" highlight-current-row @row-click="selectRow" style="width: 100%; cursor: pointer">
            <el-table-column label="规则(条件组合)" prop="rule" min-width="240" show-overflow-tooltip />
            <el-table-column label="类型" width="110">
              <template #default="{ row }">
                <el-tag size="small" :style="{ background: typeColor(row.type), borderColor: typeColor(row.type), color: '#fff' }">{{ typeName(row.type) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="domain" label="数据域" width="88" />
            <el-table-column label="支持度" width="84" align="center">
              <template #default="{ row }">{{ pct(row.support) }}</template>
            </el-table-column>
            <el-table-column label="置信度" width="84" align="center">
              <template #default="{ row }">{{ pct(row.confidence) }}</template>
            </el-table-column>
            <el-table-column label="提升度" width="78" align="center">
              <template #default="{ row }"><b :style="{ color: row.lift >= 2 ? '#E8684A' : '#303133' }">{{ row.lift.toFixed(1) }}</b></template>
            </el-table-column>
            <el-table-column prop="businessMeaning" label="业务含义" min-width="130" show-overflow-tooltip />
            <el-table-column label="状态" width="92" align="center">
              <template #default="{ row }"><el-tag size="small" :type="tagType(row.status)">{{ row.status }}</el-tag></template>
            </el-table-column>
          </el-table>
          <div class="pagination-wrap">
            <el-button link :icon="RefreshLeft" @click="resetAll" style="margin-right: auto">重置筛选</el-button>
            <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" :total="filtered.length" background small />
          </div>
        </el-card>
      </el-col>

      <!-- 右：模式强度分布条形图 -->
      <el-col :span="9">
        <el-card shadow="never" class="chart-card">
          <template #header><span class="card-title">模式强度分布（提升度）</span><span class="sub">Top {{ topLift.length }}</span></template>
          <div ref="barRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="12">
      <!-- 左：多维参数关联雷达图 -->
      <el-col :span="14">
        <el-card shadow="never" class="chart-card">
          <template #header><span class="card-title">多维参数关联雷达图</span><span class="sub">{{ selected.name }} vs 全体平均</span></template>
          <div ref="radarRef" class="chart"></div>
        </el-card>
      </el-col>

      <!-- 右：选中模式详情 + 关系图 -->
      <el-col :span="10">
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span class="card-title">模式详情</span>
            <el-tag size="small" class="ml" :style="{ background: typeColor(selected.type), borderColor: typeColor(selected.type), color: '#fff' }">{{ typeName(selected.type) }}</el-tag>
          </template>
          <div ref="graphRef" class="chart-sm"></div>
          <div class="meta">
            <div class="meta-row"><span class="meta-label">编号</span><span>{{ selected.id }}</span></div>
            <div class="meta-row"><span class="meta-label">发现时间</span><span>{{ selected.discoveredAt }}</span></div>
            <div class="meta-row"><span class="meta-label">支持度 / 置信度 / 提升度</span><span>{{ pct(selected.support) }} / {{ pct(selected.confidence) }} / {{ selected.lift }}</span></div>
            <div class="meta-row"><span class="meta-label">影响记录</span><span>{{ selected.affectedRecords.toLocaleString() }} 条</span></div>
            <div class="meta-row"><span class="meta-label">业务含义</span><span>{{ selected.businessMeaning }}</span></div>
          </div>
          <div class="desc-block">
            <div class="desc-title">模式说明</div>
            <p>{{ selected.description }}</p>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
  .bdac-page { height: calc(100vh - 119px); padding: 15px; box-sizing: border-box; overflow: auto; background-color: #f5f7fa; }
  .page-head { display: flex; align-items: flex-start; justify-content: space-between; margin-bottom: 12px; }
  .page-head h3 { margin: 0 0 6px; font-size: 18px; font-weight: 600; color: #303133; }
  .page-head p { margin: 0; font-size: 13px; color: #909399; }
  .head-actions { display: flex; gap: 8px; align-items: center; }

  .tab-card, .table-card, .chart-card, .detail-card { margin-bottom: 12px; border: 1px solid #e4e7ed; border-radius: 6px; }
  .tab-card :deep(.el-card__body) { padding: 0 16px; }
  .pattern-tabs :deep(.el-tabs__header) { margin: 0; }
  .pattern-tabs :deep(.el-tabs__item) { font-size: 13px; }
  .pattern-tabs :deep(.el-tabs__active-bar) { height: 3px; border-radius: 2px; }

  .card-title { font-size: 14px; font-weight: 600; color: #303133; }
  .sub { font-size: 12px; color: #909399; margin-left: 8px; font-weight: 400; }
  .card-head { display: flex; align-items: center; justify-content: space-between; padding: 4px 0 10px; }
  .head-note { font-size: 12px; color: #909399; }
  .head-note b { color: #E8684A; }
  .table-card :deep(.el-card__body) { padding: 12px 16px; }
  .chart-card :deep(.el-card__body), .detail-card :deep(.el-card__body) { padding: 10px 16px 12px; }
  .chart { width: 100%; height: 400px; }
  .chart-sm { width: 100%; height: 220px; }

  .ml { margin-left: 8px; }
  .meta { margin-top: 8px; }
  .meta-row { display: flex; justify-content: space-between; gap: 10px; font-size: 12px; color: #606266; padding: 4px 0; border-bottom: 1px dashed #ebeef5; }
  .meta-label { color: #909399; flex-shrink: 0; }
  .meta-row span:last-child { text-align: right; }
  .desc-block { margin-top: 10px; }
  .desc-title { font-size: 13px; font-weight: 600; color: #303133; margin-bottom: 4px; }
  .desc-block p { margin: 0; font-size: 12px; color: #606266; line-height: 1.7; }
  .pagination-wrap { display: flex; align-items: center; justify-content: flex-end; padding-top: 10px; gap: 8px; }
</style>

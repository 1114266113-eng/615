<template>
  <div class="portrait-app-page">
    <div class="kpi-strip">
      <div class="ks-card"><span>纳管研发单位</span><strong>23 家</strong></div>
      <div class="ks-card"><span>活跃研发工程师</span><strong>1,480 人</strong></div>
      <div class="ks-card"><span>周均工具调用总次</span><strong>13,049 次</strong></div>
      <div class="ks-card"><span>跨型号资产复用率</span><strong style="color:#2b9097;">68.4%</strong></div>
    </div>

    <div class="pa-mid-grid">
      <section class="h-panel">
        <div class="h-panel-header"><h3 class="h-panel-title">成员单位研发行为画像台账</h3></div>
        <div class="h-panel-body compact-body">
          <el-table :data="store.userPortraits" size="small" highlight-current-row @row-click="r => selectedUnit = r" style="width: 100%">
            <el-table-column prop="unit" label="接入单位" width="145" />
            <el-table-column prop="role" label="研发定位" width="150" />
            <el-table-column prop="activeUsers" label="活跃人数" width="85" align="center" />
            <el-table-column prop="weeklyCalls" label="周调用" width="80" align="center" />
            <el-table-column label="复用率" width="80" align="center">
              <template #default="{ row }"><strong style="color:#2b9097;">{{ row.reuseRate }}%</strong></template>
            </el-table-column>
            <el-table-column label="画像标签" min-width="180">
              <template #default="{ row }">{{ row.tags.join(' / ') }}</template>
            </el-table-column>
          </el-table>
        </div>
      </section>

      <section class="h-panel">
        <div class="h-panel-header"><h3 class="h-panel-title">单位能力雷达：{{ selectedUnit?.unit || '飞控系统研究所' }}</h3></div>
        <div class="h-panel-body compact-body">
          <EChartBox :option="radarOption" height="245px" />
        </div>
      </section>
    </div>

    <section class="h-panel pa-bottom">
      <div class="h-panel-header"><h3 class="h-panel-title">共性研发工具链调用分布与资源投放建议</h3></div>
      <div class="h-panel-body compact-body" style="min-height: 230px;">
        <EChartBox :option="toolsOption" height="230px" />
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import EChartBox from '#bdac-demo/components/EChartBox.vue'
import { analysisStore } from '#bdac-demo/stores/analysisStore'

const store = analysisStore
const selectedUnit = ref(null)

watch(() => store.userPortraits, list => {
  if (list.length && !selectedUnit.value) selectedUnit.value = list[0]
}, { immediate: true })

const radarOption = computed(() => {
  const u = selectedUnit.value || { activeUsers: 186, weeklyCalls: 4820, reuseRate: 78.4, unit: '飞控系统研究所' }
  return {
    tooltip: {},
    radar: {
      indicator: [
        { name: '工具调用活跃', max: 5000 },
        { name: '资产复用率%', max: 100 },
        { name: '活跃研发人数', max: 220 },
        { name: '规范治理度%', max: 100 },
        { name: '跨所协同度%', max: 100 }
      ],
      radius: '64%'
    },
    series: [{
      type: 'radar',
      areaStyle: { color: 'rgba(54, 180, 189, 0.25)' },
      lineStyle: { color: '#36B4BD', width: 2 },
      itemStyle: { color: '#36B4BD' },
      data: [{ value: [u.weeklyCalls, u.reuseRate, u.activeUsers, 94, 86], name: u.unit }]
    }]
  }
})

const toolsOption = computed(() => {
  const mods = store.portalOpsData?.moduleUsage || []
  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0 },
    grid: { left: 48, right: 48, top: 34, bottom: 28 },
    xAxis: { type: 'category', data: mods.map(m => m.module) },
    yAxis: [
      { type: 'value', name: '周调用', splitLine: { lineStyle: { color: '#ebeef5' } } },
      { type: 'value', name: '复用率%', max: 100, splitLine: { show: false } }
    ],
    series: [
      { name: '周调用频次', type: 'bar', barMaxWidth: 32, itemStyle: { color: '#36B4BD' }, data: mods.map(m => m.calls) },
      { name: '资源复用率%', type: 'line', yAxisIndex: 1, itemStyle: { color: '#e6a23c' }, data: mods.map(m => m.reuse) }
    ]
  }
})
</script>

<style scoped>
.portrait-app-page { display: flex; flex-direction: column; gap: 10px; min-height: var(--art-full-height); }
.kpi-strip { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; }
.ks-card { background: #fff; border: 1px solid var(--art-card-border); border-radius: 8px; padding: 10px 14px; display: flex; flex-direction: column; gap: 3px; font-size: 12px; color: #7987a1; }
.ks-card strong { font-size: 18px; color: #303133; }
.pa-mid-grid { display: grid; grid-template-columns: 1.3fr 0.9fr; gap: 10px; }
.pa-bottom { flex: 1; }
.compact-body { padding: 12px 14px; }
</style>


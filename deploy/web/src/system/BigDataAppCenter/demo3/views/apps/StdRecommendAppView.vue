<template>
  <div class="std-app-page">
    <section class="art-card filter-bar">
      <div class="fb-left">
        <el-input v-model="keyword" size="small" placeholder="输入标准编号、体系名称或关键词..." clearable prefix-icon="Search" style="width: 240px" />
        <el-select v-model="stageFilter" size="small" style="width: 130px">
          <el-option label="全部研制阶段" value="全部" />
          <el-option label="验证阶段" value="验证阶段" />
          <el-option label="开发阶段" value="开发阶段" />
          <el-option label="批产阶段" value="批产阶段" />
        </el-select>
        <el-select v-model="domainFilter" size="small" style="width: 130px">
          <el-option label="全部专业域" value="全部" />
          <el-option label="构型与基线" value="构型与基线" />
          <el-option label="软件适航" value="软件适航" />
          <el-option label="系统工程" value="系统工程" />
          <el-option label="硬件适航" value="硬件适航" />
          <el-option label="试验数据" value="试验数据" />
          <el-option label="制造质量" value="制造质量" />
        </el-select>
      </div>
      <div class="fb-right">
        <span class="rank-hint" v-if="lastMatch">
          重排于 {{ lastMatch.serverTime }} · 权重 阶段{{ Math.round(lastMatch.weights.stageMatch * 100) }}% /
          专业域{{ Math.round(lastMatch.weights.domainHit * 100) }}% /
          引用热度{{ Math.round(lastMatch.weights.citationHeat * 100) }}% /
          闭环率{{ Math.round(lastMatch.weights.closeLoopRate * 100) }}%
        </span>
        <el-button size="small" type="primary" icon="MagicStick" :loading="matching" @click="refreshRec">重新智能匹配</el-button>
      </div>
    </section>

    <div class="std-grid">
      <section class="h-panel std-left">
        <div class="h-panel-header"><h3 class="h-panel-title">推荐体系文件清单 ({{ filteredFiles.length }})</h3></div>
        <div class="h-panel-body compact-body">
          <el-table :data="rankedFiles" size="small" highlight-current-row @row-click="r => selectedFile = r" style="width: 100%">
            <el-table-column prop="code" label="标准编号" width="145" />
            <el-table-column prop="title" label="体系文件名称" min-width="220" show-overflow-tooltip />
            <el-table-column prop="domain" label="专业域" width="95" />
            <el-table-column prop="stage" label="适用阶段" width="85" />
            <el-table-column label="智能推荐度" width="125">
              <template #default="{ row }">
                <el-progress :percentage="row.relevance" :stroke-width="6" color="#36B4BD" />
              </template>
            </el-table-column>
            <el-table-column prop="citations" label="引用次数" width="80" align="right" />
          </el-table>
        </div>
      </section>

      <section class="h-panel std-right" v-if="selectedFile">
        <div class="h-panel-header">
          <h3 class="h-panel-title">标准详情：{{ selectedFile.code }}</h3>
          <el-tag size="small" type="success">{{ selectedFile.status }}</el-tag>
        </div>
        <div class="h-panel-body compact-body std-detail">
          <div class="sd-title">{{ selectedFile.title }}</div>
          <div class="sd-box">{{ selectedFile.summary }}</div>
          <div class="sd-chart-h">各专业域体系引用热度对比</div>
          <div class="sd-chart-wrap">
            <EChartBox :option="citationChartOption" height="100%" />
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import EChartBox from '#bdac-demo/components/EChartBox.vue'
import { analysisStore } from '#bdac-demo/stores/analysisStore'
import { mockApi } from '#bdac-demo/api/mockClient'

const store = analysisStore
const keyword = ref('')
const stageFilter = ref('全部')
const domainFilter = ref('全部')
const selectedFile = ref(null)

watch(() => store.stdFiles, list => {
  if (list.length && !selectedFile.value) selectedFile.value = list[0]
}, { immediate: true })

const filteredFiles = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return store.stdFiles.filter(f => {
    const mStage = stageFilter.value === '全部' || f.stage === stageFilter.value
    const mDom = domainFilter.value === '全部' || f.domain === domainFilter.value
    const mKw = !kw || f.title.toLowerCase().includes(kw) || f.code.toLowerCase().includes(kw) || f.summary.toLowerCase().includes(kw)
    return mStage && mDom && mKw
  })
})

const citationChartOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 72, right: 16, top: 14, bottom: 24 },
  xAxis: { type: 'value', splitLine: { lineStyle: { color: '#ebeef5' } } },
  yAxis: { type: 'category', data: store.stdFiles.map(f => f.domain), axisLabel: { fontSize: 11 } },
  series: [{ type: 'bar', barWidth: 16, itemStyle: { color: '#36B4BD' }, data: store.stdFiles.map(f => f.citations) }]
}))

/* 智能推荐：由模拟接口返回权重，真实重算推荐度并重排序 */
const matching = ref(false)
const lastMatch = ref(null)
const rankBump = ref(0)

const rankedFiles = computed(() => {
  const w = lastMatch.value?.weights || {
    stageMatch: 0.38,
    domainHit: 0.27,
    citationHeat: 0.2,
    closeLoopRate: 0.15,
  }
  const maxCite = Math.max(...store.stdFiles.map(f => f.citations || 1), 1)
  return filteredFiles.value
    .map(f => {
      const stageHit = stageFilter.value === '全部' ? 0.72 : (f.stage === stageFilter.value ? 1 : 0.25)
      const domainHit = domainFilter.value === '全部' ? 0.72 : (f.domain === domainFilter.value ? 1 : 0.3)
      const heat = (f.citations || 0) / maxCite
      const closeLoop = Math.min(1, (f.closeLoopRate || 0.8))
      const base = (f.relevance || 60) / 100
      const score =
        base * 0.45 +
        (stageHit * w.stageMatch + domainHit * w.domainHit + heat * w.citationHeat + closeLoop * w.closeLoopRate) * 0.55
      // 每次重排产生可复现的微扰，体现重新计算而非静态列表
      const jitter = rankBump.value
        ? ((((f.code || '').charCodeAt((f.code || 'X').length - 1) * rankBump.value) % 9) - 4) * 0.005
        : 0
      return { ...f, relevance: Math.max(35, Math.min(99, Math.round((score + jitter) * 100))) }
    })
    .sort((a, b) => b.relevance - a.relevance)
})

const refreshRec = async () => {
  matching.value = true
  try {
    const res = await mockApi.postAction('recommend', {
      stage: stageFilter.value,
      domain: domainFilter.value,
      keyword: keyword.value,
    })
    lastMatch.value = res
    rankBump.value += 1
    const top = rankedFiles.value[0]
    ElMessage.success(
      `已重排 ${rankedFiles.value.length} 份体系文件，Top1 为 ${top?.code || '-'}（推荐度 ${top?.relevance ?? 0}）`,
    )
  } catch (err) {
    ElMessage.error(`智能匹配失败：${err.message}`)
  } finally {
    matching.value = false
  }
}
</script>

<style scoped>
.std-app-page { display: flex; flex-direction: column; gap: 10px; min-height: var(--art-full-height); }
.filter-bar { padding: 10px 14px; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px; }
.fb-left { display: flex; gap: 8px; flex-wrap: wrap; }
.fb-right { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.rank-hint { font-size: 11.5px; color: #909399; }
.std-grid { flex: 1; display: grid; grid-template-columns: 1.35fr 1fr; gap: 10px; min-height: 0; }
.std-left, .std-right { height: 100%; }
.compact-body { padding: 12px 14px; }
.std-detail { display: flex; flex-direction: column; gap: 10px; height: 100%; }
.sd-title { font-size: 14.5px; font-weight: 600; color: #303133; }
.sd-box { padding: 10px 12px; border-radius: 6px; background: #fafbfc; border: 1px solid var(--el-border-color-lighter); font-size: 13px; line-height: 1.6; color: #606266; }
.sd-chart-h { font-size: 12.5px; font-weight: 600; color: #323251; }
.sd-chart-wrap { flex: 1; min-height: 220px; }
</style>


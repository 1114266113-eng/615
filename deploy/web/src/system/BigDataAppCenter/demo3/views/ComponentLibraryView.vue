<template>
  <div class="comp-lib-page">
    <!-- 页头 -->
    <div class="h-panel cl-header">
      <div class="clh-left">
        <h2>分析结果组件库</h2>
        <p>
          结果页与看板区块可选用的分析组件统一目录：支持按分类、数据域、图表形态检索，
          查看组件的数据契约（默认字段、图表类型）与当前装配位置。
        </p>
      </div>
      <div class="clh-stats">
        <div class="clh-stat"><strong>{{ componentList.length }}</strong><span>组件总数</span></div>
        <div class="clh-stat"><strong>{{ categories.length }}</strong><span>功能分类</span></div>
        <div class="clh-stat"><strong>{{ domains.length }}</strong><span>覆盖数据域</span></div>
        <div class="clh-stat"><strong>{{ totalUsages }}</strong><span>已装配次数</span></div>
      </div>
    </div>

    <!-- 检索条 -->
    <div class="h-panel cl-toolbar">
      <el-input v-model="keyword" placeholder="搜索组件名称 / 编码 / 说明…" clearable prefix-icon="Search"
        style="width: 280px;" />
      <el-select v-model="category" placeholder="功能分类" clearable style="width: 150px;">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-select v-model="domain" placeholder="数据域" clearable style="width: 160px;">
        <el-option v-for="d in domains" :key="d" :label="d" :value="d" />
      </el-select>
      <el-select v-model="chartKind" placeholder="图表形态" clearable style="width: 140px;">
        <el-option v-for="k in chartKinds" :key="k.value" :label="k.label" :value="k.value" />
      </el-select>
      <span class="clt-count">命中 {{ filtered.length }} / {{ componentList.length }} 个组件</span>
    </div>

    <!-- 组件卡片 -->
    <div class="cl-grid">
      <div v-for="comp in filtered" :key="comp.id" class="h-panel cl-card" @click="openDetail(comp)">
        <div class="clc-head">
          <span class="clc-name">{{ comp.name }}</span>
          <el-tag size="small" effect="plain" type="primary">{{ comp.category }}</el-tag>
        </div>
        <div class="clc-code">{{ comp.id }}</div>
        <div class="clc-desc">{{ comp.desc }}</div>
        <div class="clc-meta">
          <span class="clcm-item"><i>数据域</i>{{ comp.domain }}</span>
          <span class="clcm-item"><i>默认字段</i>{{ (comp.defaultMetadata || []).length }} 个</span>
          <span class="clcm-item"><i>装配</i>{{ usageOf(comp.id) }} 处</span>
        </div>
        <div class="clc-foot">
          <div class="clc-charts">
            <span v-for="k in comp.chartOptions" :key="k" class="clc-chart-chip">{{ chartLabel(k) }}</span>
          </div>
          <el-button size="small" class="btn-outline-primary" @click.stop="openDetail(comp)">查看</el-button>
        </div>
      </div>
      <div v-if="!filtered.length" class="cl-empty">没有符合检索条件的组件，请调整筛选条件。</div>
    </div>

    <!-- 组件详情弹窗：预览置顶，滚动条收在弹窗内部 -->
    <el-dialog v-model="detailVisible" :title="detailComp?.name || '组件详情'" width="760px" top="6vh" destroy-on-close
      class="cl-detail-dialog">
      <div v-if="detailComp" class="cld-body">
        <div class="cld-head">
          <el-tag size="small" effect="plain" type="primary">{{ detailComp.category }}</el-tag>
          <span class="cld-code">{{ detailComp.id }}</span>
          <span class="cld-domain">{{ detailComp.domain }}</span>
        </div>

        <!-- ① 预览效果：组件出厂默认口径，与配置台/结果页同一渲染器 -->
        <div class="cld-section">
          <div class="cld-title">预览效果 <span class="cld-sub">默认口径：{{ previewDatasetLabel }} · {{
            (detailComp.defaultMetadata || []).length }} 个字段 · 近 12 月</span></div>
          <div class="cld-preview">
            <AnalysisWidgetRenderer :key="previewKey" :slot-config="previewSlot" :preview-mode="true"
              time-range="12m" />
          </div>
        </div>

        <!-- ② 可配置项（默认值展示）：装配时可按这些项调整，此处仅展示出厂默认 -->
        <div class="cld-section">
          <div class="cld-title">可配置项（默认值）</div>
          <el-table :data="configRows" size="small" border style="width: 100%">
            <el-table-column label="配置项" width="130">
              <template #default="{ row }"><span class="cldk">{{ row.k }}</span></template>
            </el-table-column>
            <el-table-column label="默认值" min-width="300">
              <template #default="{ row }">{{ row.v }}</template>
            </el-table-column>
            <el-table-column label="说明" min-width="180">
              <template #default="{ row }"><span class="cldk">{{ row.note }}</span></template>
            </el-table-column>
          </el-table>
        </div>

        <!-- ③ 组件说明与数据契约 -->
        <div class="cld-section">
          <div class="cld-title">组件说明与数据契约</div>
          <div class="cld-text" style="margin-bottom: 8px;">{{ detailComp.desc }}</div>
          <el-table :data="contractRows" size="small" border style="width: 100%">
            <el-table-column label="项目" width="130">
              <template #default="{ row }"><span class="cldk">{{ row.k }}</span></template>
            </el-table-column>
            <el-table-column label="内容" min-width="300">
              <template #default="{ row }">{{ row.v }}</template>
            </el-table-column>
          </el-table>
        </div>
      </div>
      <template #footer>
        <el-button size="small" @click="detailVisible = false">关闭</el-button>
        <el-button v-if="detailComp" size="small" type="primary" @click="goConfigurator">去配置台装配</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
// 分析结果组件库：结果页/看板区块可选组件的统一查询与查看入口
// 数据来源：优先读取真实组件注册表（BDST_WIDGET_COMPONENT，4 个已实现组件），
// 接口不可用时回退 store.componentLibrary 演示数据，保证页面不空转。
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { analysisStore } from '#bdac-demo/stores/analysisStore'
import { appCenterApi } from '#bdac-demo/api/appCenterApi'
import AnalysisWidgetRenderer from '#bdac-demo/components/AnalysisWidgetRenderer.vue'

const router = useRouter()
const store = analysisStore

// 真实组件注册表：查询成功后接管列表与装配统计
const realComponents = ref([])
const realMode = ref(false)
const componentList = computed(() => (realMode.value ? realComponents.value : store.componentLibrary))

onMounted(async () => {
  try {
    const list = await appCenterApi.components({})
    if (Array.isArray(list) && list.length) {
      realComponents.value = list
      realMode.value = true
    }
  } catch (err) {
    console.warn('[组件库] 真实接口不可用，回退演示组件：', err?.message || err)
  }
})

const keyword = ref('')
const category = ref('')
const domain = ref('')
const chartKind = ref('')
const detailVisible = ref(false)
const detailComp = ref(null)

// 预览固定采用组件出厂默认口径（默认数据源 + 默认字段 + 近 12 月）
const previewDatasetLabel = computed(() => store.getDatasetById(detailComp.value?.defaultDatasetId)?.name || '—')
const previewKey = computed(() => detailComp.value?.id || '')
const previewSlot = computed(() => ({
  slotKey: 'cl-preview',
  slotLabel: detailComp.value?.name || '组件预览',
  componentId: detailComp.value?.id || '',
  datasetId: detailComp.value?.defaultDatasetId || '',
  metadataKeys: [...(detailComp.value?.defaultMetadata || [])],
  span: 24,
}))

// 可配置项默认值（仅展示，不做交互；装配时可在配置台按这些项调整）
const configRows = computed(() => {
  const c = detailComp.value
  if (!c) return []
  return [
    { k: '数据源', v: previewDatasetLabel.value, note: '装配时可绑定同数据域的其它数据集' },
    { k: '分析字段', v: (c.defaultMetadata || []).join('、') || '—', note: '默认纳入分析口径的字段，可增删' },
    { k: '时间范围', v: '近 12 月（支持近 3 月 / 近 6 月）', note: '分析统计的时间窗口' },
    { k: '图表形态', v: (c.chartOptions || []).map(chartLabel).join('、') || '—', note: '由组件内置，装配后按数据自动呈现' },
    { k: '默认形态', v: chartLabel(c.defaultChartType) || '—', note: '未手动选择时的初始形态' },
  ]
})

const CHART_LABELS = {
  kpi: '指标卡', bar: '柱状图', line: '折线图', pie: '饼图', table: '明细表', list: '排行列表',
  scatter: '散点图', heatmap: '热力图', funnel: '漏斗图', gauge: '仪表盘', treemap: '矩形树图',
  radar: '雷达图', sankey: '桑基图', graph: '关系图',
}
const chartLabel = (k) => CHART_LABELS[k] || k

const categories = computed(() => [...new Set(componentList.value.map(c => c.category))])
const domains = computed(() => [...new Set(componentList.value.map(c => c.domain))])
const chartKinds = computed(() => {
  const set = new Set()
  componentList.value.forEach(c => (c.chartOptions || []).forEach(k => set.add(k)))
  return [...set].map(k => ({ value: k, label: chartLabel(k) }))
})

// 装配位置：主题槽位 + 应用页面配置反查
const usages = computed(() => {
  const list = []
    ; (store.themes || []).forEach(t => {
      (t.slots || []).forEach(s => {
        if (s.componentId) list.push({ componentId: s.componentId, kind: '主题装配', owner: t.name, slotLabel: s.slotLabel || s.slotKey })
      })
    })
    ; (store.apps || []).forEach(a => {
      ((a.pageConfig?.result?.slots) || []).forEach(s => {
        if (s.componentId) list.push({ componentId: s.componentId, kind: '应用结果页', owner: a.name, slotLabel: s.slotLabel || s.slotKey })
      })
    })
  return list
})

const usageOf = (id) => {
  if (realMode.value) {
    return Number(realComponents.value.find(c => c.id === id)?.usage_count || 0)
  }
  return usages.value.filter(u => u.componentId === id).length
}
const totalUsages = computed(() =>
  realMode.value
    ? realComponents.value.reduce((sum, c) => sum + Number(c.usage_count || 0), 0)
    : usages.value.length,
)

const filtered = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return componentList.value.filter(c => {
    if (category.value && c.category !== category.value) return false
    if (domain.value && c.domain !== domain.value) return false
    if (chartKind.value && !(c.chartOptions || []).includes(chartKind.value)) return false
    if (kw) {
      const hay = `${c.name} ${c.id} ${c.desc || ''}`.toLowerCase()
      if (!hay.includes(kw)) return false
    }
    return true
  })
})

const contractRows = computed(() => {
  const c = detailComp.value
  if (!c) return []
  return [
    { k: '功能分类', v: c.category },
    { k: '所属数据域', v: c.domain },
    { k: '组件编码', v: c.id },
  ]
})

const openDetail = (comp) => {
  detailComp.value = comp
  detailVisible.value = true
}

const goConfigurator = () => {
  detailVisible.value = false
  router.push('/bdac_analysis/bdac_app_configurator')
}
</script>

<style scoped>
.comp-lib-page {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: var(--art-full-height);
}

.comp-lib-page>.h-panel {
  flex: 0 0 auto;
}

.cl-header {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20px;
  padding: 14px 18px;
}

.clh-left h2 {
  margin: 0 0 6px;
  font-size: 16px;
  color: #303133;
}

.clh-left p {
  margin: 0;
  font-size: 12.5px;
  color: #7987a1;
  line-height: 1.6;
  max-width: 640px;
}

.clh-stats {
  display: flex;
  gap: 22px;
  align-items: center;
}

.clh-stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.clh-stat strong {
  font-size: 20px;
  color: #323251;
}

.clh-stat span {
  font-size: 11.5px;
  color: #909399;
  white-space: nowrap;
}

.cl-toolbar {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
}

.clt-count {
  margin-left: auto;
  font-size: 12px;
  color: #909399;
}

.cl-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

@media (max-width: 1360px) {
  .cl-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

.cl-card {
  padding: 12px 14px;
  cursor: pointer;
  transition: box-shadow .2s, border-color .2s;
}

.cl-card:hover {
  border-color: #36B4BD;
  box-shadow: 0 4px 14px rgba(43, 144, 151, .12);
}

.clc-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.clc-name {
  font-size: 13.5px;
  font-weight: 600;
  color: #323251;
  line-height: 1.4;
}

.clc-code {
  margin-top: 2px;
  font-size: 11px;
  color: #a8abb2;
  font-family: monospace;
}

.clc-desc {
  margin-top: 8px;
  font-size: 12px;
  color: #606266;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.clc-meta {
  margin-top: 10px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px 14px;
}

.clcm-item {
  font-size: 11.5px;
  color: #475069;
}

.clcm-item i {
  font-style: normal;
  color: #a8abb2;
  margin-right: 4px;
}

.clc-foot {
  margin-top: 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.clc-charts {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.clc-chart-chip {
  padding: 1px 7px;
  border-radius: 9px;
  background: #eef7f8;
  color: #2b9097;
  font-size: 11px;
}

.cl-empty {
  grid-column: 1 / -1;
  padding: 32px 0;
  text-align: center;
  color: #a8abb2;
  font-size: 12.5px;
}

/* 详情弹窗：内容超长时滚动条收在弹窗内部，不撑开页面 */
.cl-detail-dialog :deep(.el-dialog__body) {
  padding-top: 10px;
}

.cld-body {
  max-height: calc(88vh - 160px);
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-right: 6px;
}

.cld-body::-webkit-scrollbar {
  width: 6px;
}

.cld-body::-webkit-scrollbar-thumb {
  background: #d5dbe3;
  border-radius: 3px;
}

.cld-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cld-code {
  font-size: 11.5px;
  color: #a8abb2;
  font-family: monospace;
}

.cld-domain {
  font-size: 12px;
  color: #7987a1;
}

.cld-section {
  border-top: 1px solid var(--el-border-color-lighter);
  padding-top: 10px;
}

.cld-title {
  font-size: 12px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 8px;
  padding-left: 7px;
  border-left: 3px solid #36B4BD;
}

.cld-text {
  font-size: 12.5px;
  color: #606266;
  line-height: 1.7;
}

.cldk {
  color: #a8abb2;
  font-size: 12px;
}

/* 预览区 */
.cld-preview {
  border: 1px dashed #c2e8eb;
  border-radius: 6px;
  background: #fafbfc;
  padding: 10px;
  overflow: auto;
}

.cld-sub {
  font-size: 11px;
  font-weight: 400;
  color: #a8abb2;
  margin-left: 8px;
}
</style>

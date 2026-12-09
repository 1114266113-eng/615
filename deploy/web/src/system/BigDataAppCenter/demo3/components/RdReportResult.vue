<script setup>
import { computed, onMounted, ref } from 'vue'
import AnalysisWidgetRenderer from './AnalysisWidgetRenderer.vue'
import { appCenterApi } from '#bdac-demo/api/appCenterApi'

/**
 * 研发过程运行趋势分析 · 分析报告
 * 数据只来自 4 张报告表（BDST_RD_*），按原始设计的结果页组件样式渲染。
 */
const loading = ref(false)
const kpis = ref([])
const risks = ref([])
const matrix = ref([])
const trend = ref([])
const diagnosis = ref(null)
const allRisksVisible = ref(false)

const load = async () => {
  loading.value = true
  try {
    const res = await appCenterApi.reportData()
    const data = res?.data || res || {}
    kpis.value = Array.isArray(data.kpis) ? data.kpis : []
    risks.value = Array.isArray(data.risks) ? data.risks : []
    matrix.value = Array.isArray(data.matrix) ? data.matrix : []
    trend.value = Array.isArray(data.trend) ? data.trend : []
    diagnosis.value = data.diagnosis || null
  } catch {
    kpis.value = []
    risks.value = []
    matrix.value = []
    trend.value = []
    diagnosis.value = null
  } finally {
    loading.value = false
  }
}

onMounted(load)
defineExpose({ reload: load })

const empty = computed(
  () => !kpis.value.length && !risks.value.length && !matrix.value.length && !trend.value.length && !diagnosis.value,
)

const parseJson = (value, fallback) => {
  if (!value) return fallback
  if (typeof value === 'object') return value
  try {
    return JSON.parse(value)
  } catch {
    return fallback
  }
}

const formatDate = (value) => {
  if (!value) return ''
  const text = String(value)
  return text.length >= 10 ? text.slice(0, 10) : text
}

/* ---------------- KPI 总览 ---------------- */
const KPI_ORDER = ['total', 'onTimeRate', 'avgOverdue', 'riskObjects']

const stripUnit = (value, unit) => {
  let text = String(value ?? '').trim()
  const suffix = String(unit ?? '').trim()
  if (suffix && text.endsWith(suffix)) text = text.slice(0, text.length - suffix.length)
  return text
}

const mapKpi = (row) => ({
  key: row.kpi_key,
  label: row.kpi_label,
  value: stripUnit(row.kpi_value, row.unit),
  raw: Number(row.kpi_raw ?? 0),
  unit: row.unit || '',
  delta: row.delta || '',
  deltaType: row.delta_type || 'plain',
  threshold: row.threshold || '',
  formula: row.formula || '',
})

const kpisOf = (datasetType) => kpis.value
  .filter((row) => String(row.dataset_type || '').toLowerCase() === datasetType)
  .sort((a, b) => KPI_ORDER.indexOf(a.kpi_key) - KPI_ORDER.indexOf(b.kpi_key))
  .map(mapKpi)

/* ---------------- 高风险任务对象 ---------------- */
const riskObjects = computed(() => risks.value.map((row) => ({
  id: row.warning_id,
  objectName: row.object_name || '',
  respUnit: row.resp_unit || '',
  category: row.category || '',
  riskScore: Number(row.risk_score ?? 0),
  riskLevel: row.risk_level || '高风险',
  ruleCount: Number(row.rule_count ?? 0),
  lastDate: formatDate(row.last_date),
  triggeredRules: parseJson(row.triggered_rules, []),
  summary: row.summary || '',
})))

const riskLevelType = (level) => (level === '高风险' ? 'danger' : 'warning')

/** 与结果页阈值（75 分）保持一致，查看全部时只展示命中对象 */
const visibleRiskObjects = computed(() => riskObjects.value
  .filter((row) => Number(row.riskScore) >= 75)
  .sort((a, b) => Number(b.riskScore) - Number(a.riskScore)))

/* ---------------- 任务类型占比：按矩阵任务量汇总 ---------------- */
const taskTypeDistribution = computed(() => {
  const acc = {}
  matrix.value.forEach((row) => {
    const key = row.task_type || '未分类'
    acc[key] = (acc[key] || 0) + Number(row.task_count ?? 0)
  })
  return Object.entries(acc).map(([name, value]) => ({ name, value }))
})

const kpiPayload = computed(() => ({
  _theme: 'rd',
  kpisByDataset: {
    ds_rd_proc_v1: kpisOf('governed'),
    ds_rd_proc_raw_v1: kpisOf('raw'),
    ds_rd_proc_anom_v1: [],
  },
  typeDistribution: taskTypeDistribution.value,
  riskObjects: riskObjects.value,
  anomalyRecords: [],
}))

const overduePayload = computed(() => ({
  _theme: 'rd',
  riskObjects: riskObjects.value,
  threshold: 75,
  anomalyRecords: [],
}))

/* ---------------- 维度交叉密度矩阵（契约区块） ---------------- */
const PLAN_NODES = ['方案', '初样', '详细设计', '试制', '验证', '鉴定']
const TASK_TYPES = ['设计', '仿真', '试验', '评审', '文档']

const heatmapPayload = computed(() => {
  const nodes = [...PLAN_NODES]
  const types = [...TASK_TYPES]
  matrix.value.forEach((row) => {
    if (row.plan_node && !nodes.includes(row.plan_node)) nodes.push(row.plan_node)
    if (row.task_type && !types.includes(row.task_type)) types.push(row.task_type)
  })
  const counts = types.map((type) => nodes.map((node) => {
    const found = matrix.value.find((row) => row.plan_node === node && row.task_type === type)
    return found ? Number(found.overdue_count ?? 0) : 0
  }))
  let max = 1
  let topCount = 0
  let topNode = nodes[0]
  let topType = types[0]
  counts.forEach((row, y) => row.forEach((value, x) => {
    if (value > max) max = value
    if (value > topCount) {
      topCount = value
      topNode = nodes[x]
      topType = types[y]
    }
  }))
  return {
    _theme: 'contract',
    blocks: [
      {
        type: 'matrix',
        title: '计划节点 × 任务类型 超期密度',
        hint: '颜色越深越聚集',
        xLabels: nodes,
        yLabels: types,
        min: 0,
        max,
        values: counts,
        height: 250,
      },
      {
        type: 'text',
        title: '热点解读',
        lines: [
          topCount
            ? `「${topNode}」×「${topType}」交叉单元超期密度最高（${topCount} 条），建议优先复核该交叉区域的排期与资源配置。`
            : '当前暂无可用的超期密度数据。',
        ],
      },
    ],
  }
})

/* ---------------- 按期率趋势与结构诊断 ---------------- */
const trendPayload = computed(() => {
  const months = trend.value.map((row) => row.month_label)
  const metricTrend = {
    months,
    onTimeRate: trend.value.map((row) => Number(row.on_time_rate ?? 0)),
    overdueCount: trend.value.map((row) => Number(row.overdue_count ?? 0)),
    baselineLow: trend.value.map((row) => Number(row.baseline_low ?? 80)),
    forecastNoAction: trend.value.map((row) => (row.forecast_no_action == null ? null : Number(row.forecast_no_action))),
  }

  const structures = trend.value.map((row) => parseJson(row.structure_json, {}) || {})
  const typeNames = []
  structures.forEach((item) => Object.keys(item || {}).forEach((key) => {
    if (!typeNames.includes(key)) typeNames.push(key)
  }))
  const structureArea = {
    months,
    series: typeNames.map((name) => ({
      name,
      data: structures.map((item) => Number(item?.[name] ?? 0)),
    })),
  }

  const conclusionList = parseJson(diagnosis.value?.conclusions_json, [])
  const conclusions = Array.isArray(conclusionList)
    ? conclusionList.map((item, index) => (typeof item === 'string'
      ? { id: `TRD-${index + 1}`, conclusion: item }
      : item))
    : []

  const recList = parseJson(diagnosis.value?.recommendations_json, [])
  const recommendations = Array.isArray(recList)
    ? recList.map((item, index) => (typeof item === 'string'
      ? {
        id: `REC-${index + 1}`,
        priority: index === 0 ? '高' : index < 3 ? '中' : '低',
        action: item,
        signal: '基于 4 张报告表的大模型诊断结论',
        impact: '建议纳入月度运行分析跟踪闭环',
      }
      : item))
    : []

  return {
    _theme: 'rd',
    metricTrend,
    structureArea,
    trendConclusions: conclusions,
    diagnosisText: {
      summary: diagnosis.value?.diagnosis_summary || '暂无诊断结论',
      recommendations,
    },
    whatIfStrategies: [],
  }
})

const payloadOf = (componentId) => {
  if (componentId === 'cmp_rd_kpi') return kpiPayload.value
  if (componentId === 'cmp_rd_overdue') return overduePayload.value
  if (componentId === 'cmp_cross_heatmap') return heatmapPayload.value
  return trendPayload.value
}

/* ---------------- 结果页槽位：以页面配置为准，保证生成页面与配置预览的顺序/列宽一致 ---------------- */
const props = defineProps({
  slots: { type: Array, default: () => [] },
})

const defaultSlots = [
  {
    slotKey: 'slot_2',
    slotLabel: '区块 B · 右上槽位 (12列)',
    span: 12,
    componentId: 'cmp_rd_overdue',
    customTitle: '高风险任务对象与阈值预警',
    datasetId: 'ds_rd_proc_v1',
    metadataKeys: ['综合风险分', '风险等级', '任务聚类标签'],
    config: { sortBy: 'riskScore', threshold: 75 },
    sourceTypes: ['rules'],
  },
  {
    slotKey: 'slot_1',
    slotLabel: '区块 A · 左上槽位 (12列)',
    span: 12,
    componentId: 'cmp_rd_kpi',
    customTitle: '研发任务运行基线 KPI 总览',
    datasetId: 'ds_rd_proc_v1',
    metadataKeys: ['计划节点', '任务类型', '超期天数'],
    config: {},
    sourceTypes: ['rules'],
  },
  {
    slotKey: 'slot_3',
    slotLabel: '区块 C · 中部全宽槽位 (24列)',
    span: 24,
    componentId: 'cmp_cross_heatmap',
    customTitle: '维度交叉密度矩阵',
    datasetId: 'ds_rd_proc_v1',
    metadataKeys: ['计划节点', '任务类型'],
    config: {},
    sourceTypes: ['rules'],
  },
  {
    slotKey: 'slot_4',
    slotLabel: '区块 D · 底部全宽槽位 (24列)',
    span: 24,
    componentId: 'cmp_rd_trend',
    customTitle: '按期率趋势与结构诊断决策卡',
    datasetId: 'ds_rd_proc_raw_v1',
    metadataKeys: ['计划完成日期', '任务类型'],
    config: { granularity: 'month', threshold: 80 },
    sourceTypes: ['rules'],
  },
]

/** 各组件渲染所需的元数据口径：使用固定口径避免生成页出现「不可计算」守卫 */
const GUARD_METADATA = {
  cmp_rd_overdue: ['综合风险分', '风险等级', '任务聚类标签'],
  cmp_rd_kpi: ['计划节点', '任务类型', '超期天数'],
  cmp_cross_heatmap: ['计划节点', '任务类型'],
  cmp_rd_trend: ['计划完成日期', '任务类型'],
}

/** 趋势组件需要「计划完成日期」字段，使用原始流水数据集通过字段守卫 */
const guardDatasetOf = (slot) => (slot.componentId === 'cmp_rd_trend' ? 'ds_rd_proc_raw_v1' : 'ds_rd_proc_v1')
const guardMetadataOf = (slot) => GUARD_METADATA[slot.componentId] || slot.metadataKeys || []

/** 优先按页面配置中的槽位顺序与列宽渲染，未配置时回退默认顺序 */
const renderSlots = computed(() => {
  const source = Array.isArray(props.slots) && props.slots.length ? props.slots : defaultSlots
  return source.map((slot, index) => ({
    ...slot,
    slotKey: slot.slotKey || `slot_${index + 1}`,
    span: Number(slot.span) === 24 ? 24 : 12,
    config: slot.config || {},
  }))
})
</script>

<template>
  <div class="rd-report" v-loading="loading">
    <div class="rr-head">
      <div>
        <h3>研发过程运行趋势分析 · 分析报告</h3>
        <p>数据来源：BDST_RD_RISK_WARNING、BDST_RD_KPI_OVERVIEW、BDST_RD_DENSITY_MATRIX、BDST_RD_TREND_DIAGNOSIS</p>
      </div>
      <el-button size="small" @click="load">刷新数据</el-button>
    </div>

    <el-empty v-if="empty" description="暂无分析数据，请先在应用运行态执行 4 条数据编排" />

    <div v-else class="rr-grid">
      <div v-for="slot in renderSlots" :key="slot.slotKey"
        :class="Number(slot.span) === 12 ? 'rr-slot-12' : 'rr-slot-24'">
        <AnalysisWidgetRenderer
          :slot-config="slot"
          :preview-mode="false"
          :active-dataset-id="guardDatasetOf(slot)"
          :selected-metadata="guardMetadataOf(slot)"
          time-range="12m"
          :runtime-result="payloadOf(slot.componentId)"
          @view-all-risks="allRisksVisible = true"
        />
      </div>
    </div>

    <el-dialog v-model="allRisksVisible" :title="`高风险任务对象（${visibleRiskObjects.length}）`" width="80%" top="8vh"
      destroy-on-close>
      <el-table :data="visibleRiskObjects" size="small" max-height="440" style="width: 100%">
        <el-table-column type="index" label="序号" width="66" />
        <el-table-column prop="objectName" label="风险对象" min-width="240" show-overflow-tooltip />
        <el-table-column prop="respUnit" label="责任单位" width="150" show-overflow-tooltip />
        <el-table-column prop="category" label="计划节点" width="100" />
        <el-table-column prop="riskScore" label="风险分" width="90" align="center" />
        <el-table-column prop="riskLevel" label="等级" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="riskLevelType(row.riskLevel)" effect="plain">{{ row.riskLevel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="ruleCount" label="命中规则" width="90" align="center" />
        <el-table-column prop="lastDate" label="最近日期" width="110" />
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped>
.rd-report {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.rr-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 16px;
  background: #fff;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
}
.rr-head h3 {
  margin: 0 0 6px;
  font-size: 15px;
  color: #303133;
}
.rr-head p {
  margin: 0;
  font-size: 12px;
  color: #909399;
}
.rr-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
.rr-slot-24 {
  grid-column: 1 / -1;
}
</style>

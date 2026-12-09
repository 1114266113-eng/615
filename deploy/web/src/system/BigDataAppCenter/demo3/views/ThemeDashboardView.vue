<template>
  <div class="theme-dashboard-page" v-if="activeTheme">
    <!-- 顶部控制卡片：数据源、元数据、型号与动作（精简标签，无 PPT 介绍文字） -->
    <section class="art-card toolbar-panel">
      <div class="toolbar-row-1">
        <div class="toolbar-left">
          <h2 class="topic-title">{{ activeTheme.name }}</h2>
          <span class="sync-time">{{ activeTemplate.name }} · 更新于 {{ activeTheme.updatedAt }}</span>
        </div>

        <div class="toolbar-right">
          <el-select v-model="modelFilter" size="small" style="width: 130px" v-if="activeTheme.id === 'theme_rd_process'">
            <el-option label="全部计划节点" value="全部型号" />
            <el-option label="验证阶段" value="验证" />
            <el-option label="详细设计" value="详细设计" />
            <el-option label="试制阶段" value="试制" />
          </el-select>
          <el-button size="small" class="btn-outline-primary" icon="Setting" @click="goToConfigurator">页面配置</el-button>
          <el-button size="small" class="btn-outline-primary" icon="Download" @click="exportThemeCsv">导出报表</el-button>
        </div>
      </div>

      <div class="toolbar-row-2">
        <div class="config-field">
          <span class="field-label">数据源</span>
          <el-select v-model="draftDatasetId" size="small" style="width: 268px" @change="onDatasetChange">
            <el-option v-for="ds in datasetOptions" :key="ds.id"
              :label="`${ds.name}（${ds.version || 'v1'} · ${typeLabelOf(ds)}）`" :value="ds.id" />
          </el-select>
        </div>

        <div class="config-field config-field-meta">
          <span class="field-label">元数据口径</span>
          <el-select v-model="draftMetadata" size="small" multiple collapse-tags collapse-tags-tooltip
            placeholder="选择分析维度与度量字段" style="width: 100%; min-width: 300px;">
            <el-option-group v-for="grp in metadataGroups" :key="grp.domain" :label="grp.domain">
              <el-option v-for="item in grp.items" :key="item.key" :label="item.key" :value="item.key" />
            </el-option-group>
          </el-select>
        </div>

        <div class="config-field">
          <span class="field-label">时间范围</span>
          <el-radio-group v-model="draftTimeRange" size="small">
            <el-radio-button value="3m">近3月</el-radio-button>
            <el-radio-button value="6m">近6月</el-radio-button>
            <el-radio-button value="12m">近12月</el-radio-button>
          </el-radio-group>
        </div>

        <el-button size="small" type="primary" :loading="recomputing" @click="applyThemeSource">应用并重算</el-button>
        <el-button size="small" class="btn-outline-primary" @click="persistThemeSource">保存为默认口径</el-button>
      </div>

      <!-- 重算结果：任务号/扫描规模/命中/耗时来自模拟接口返回 -->
      <div class="recompute-strip" v-if="lastRecompute">
        <span class="rs-label">最近一次重算</span>
        <span>任务 <strong>{{ lastRecompute.taskNo }}</strong></span>
        <span>扫描 <strong>{{ formatNum(lastRecompute.scannedRows) }}</strong> 行</span>
        <span>分区 <strong>{{ lastRecompute.partitions }}</strong></span>
        <span>命中 <strong>{{ lastRecompute.hitObjects }}</strong></span>
        <span>耗时 <strong>{{ lastRecompute.elapsed }}</strong></span>
        <span>算力消耗 <strong>{{ lastRecompute.engineCost }}</strong></span>
        <span class="rs-engine">{{ lastRecompute.engine }} · 接口往返 {{ lastRecompute.roundTripMs }}ms</span>
      </div>

      <!-- 数据源作用域与口径回显：让“选择数据集+元数据”具备可验证的业务反馈 -->
      <div class="scope-strip" v-if="currentDataset">
        <span class="ss-label">数据源作用域</span>
        <span class="ss-item">记录 <strong>{{ formatNum(currentDataset.recordCount) }}</strong></span>
        <span class="ss-item">有效 <strong>{{ formatNum(currentDataset.validCount) }}</strong></span>
        <span class="ss-item">异常 <strong class="is-warn">{{ formatNum(currentDataset.anomalyCount) }}</strong></span>
        <span class="ss-item">分区 <strong>{{ currentDataset.partitions }}</strong></span>
        <span class="ss-item">清洗率 <strong>{{ currentDataset.cleanRate }}%</strong></span>
        <span class="ss-item">更新 <strong>{{ currentDataset.updateTime }}</strong></span>
        <span class="ss-item">口径 <strong>{{ draftMetadata.length }}</strong>/{{ availableFields.length }} 字段</span>
        <el-tag v-if="missingRequired.length" size="small" type="warning" effect="plain">
          {{ missingRequired.length }} 项必需口径缺失
        </el-tag>
      </div>

    </section>

    <!-- 固定模板槽位网格 -->
    <div class="slots-grid">
      <div v-for="slot in activeTheme.slots" :key="slot.slotKey"
        :class="slot.span === 12 ? 'grid-col-12' : 'grid-col-24'">
        <AnalysisWidgetRenderer :slot-config="slot" :preview-mode="false" :enabled-insight-types="enabledInsightTypes"
          :active-dataset-id="scopeAppliesTo(slot) ? scopeDatasetId : ''"
          :selected-metadata="scopeAppliesTo(slot) ? scopeMetadata : []" :time-range="scopeTimeRange"
          :model-filter="modelFilter" @inspect-basis="openBasisModal" @view-all-risks="allRiskDialogVisible = true"
          @open-decision="decisionDialogVisible = true" @open-insight-config="insightConfigDialogVisible = true"
          @jump-to-risk="jumpToRiskObj" @solidify-rule="solidifyRule" />
      </div>
    </div>

    <!-- 弹窗 1：查看依据 -->
    <el-dialog v-model="basisDialogVisible" title="智能洞察依据与样本溯源" width="680px" destroy-on-close>
      <div v-if="currentInsight">
        <div class="basis-summary-box">
          <div class="basis-row"><span class="b-label">洞察结论：</span><strong>{{ currentInsight.conclusion }}</strong></div>
          <div class="basis-row" v-if="currentInsight.ruleExpr">
            <span class="b-label">规律表达式：</span><code>{{ currentInsight.ruleExpr }}</code>
          </div>
          <div class="basis-row" v-if="currentInsight.fields.length">
            <span class="b-label">支撑元数据：</span>
            <span>{{ currentInsight.fields.join(' · ') }}</span>
          </div>
          <div class="basis-row" v-if="currentInsight.evidence">
            <span class="b-label">趋势证据：</span><span>{{ currentInsight.evidence }}</span>
          </div>
          <div class="basis-row"><span class="b-label">统计方法：</span><span>{{ currentInsight.method }}（{{ currentInsight.strength }}）</span></div>
        </div>
        <el-table v-if="currentInsight.samples.length" :data="currentInsight.samples" size="small" style="width: 100%" max-height="240">
          <el-table-column v-for="col in insightSampleColumns" :key="col.key" :prop="col.key"
            :label="col.label" :min-width="col.width || 110" show-overflow-tooltip />
        </el-table>
      </div>
      <template #footer>
        <el-button size="small" class="btn-outline-primary" @click="copyConclusion">复制结论</el-button>
        <el-button size="small" type="primary" @click="basisDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 2：查看全部高风险对象 -->
    <el-dialog v-model="allRiskDialogVisible" title="高风险审查对象与规则溯源" width="920px" destroy-on-close>
      <div class="dialog-filter-bar">
        <el-select v-model="riskLevelFilter" size="small" style="width: 140px">
          <el-option label="全部等级" value="全部" />
          <el-option label="高风险" value="高风险" />
          <el-option label="中风险" value="中风险" />
        </el-select>
      </div>
      <el-table :data="filteredRiskObjects" size="small" highlight-current-row @row-click="row => selectedRiskObj = row" max-height="250">
        <el-table-column prop="id" label="对象编码" width="145" />
        <el-table-column prop="objectName" label="任务 / 对象名称" min-width="210" />
        <el-table-column prop="respUnit" label="责任单位" width="130" />
        <el-table-column prop="category" label="计划节点" width="110" />
        <el-table-column prop="riskScore" label="风险评分" width="90" sortable align="center" />
        <el-table-column prop="riskLevel" label="等级" width="85" align="center">
          <template #default="{ row }">
            <el-tag :type="row.riskLevel === '高风险' ? 'danger' : 'warning'" size="small">{{ row.riskLevel }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="selectedRiskObj" class="risk-detail-drawer">
        <div class="rd-title">{{ selectedRiskObj.objectName }}</div>
        <div class="rd-grid">
          <div>
            <div class="rd-sub">触发规则（{{ selectedRiskObj.triggeredRules.length }} 条）</div>
            <ul class="rd-list">
              <li v-for="(r, i) in selectedRiskObj.triggeredRules" :key="i">{{ r }}</li>
            </ul>
          </div>
          <div>
            <div class="rd-sub">关联异常记录摘要</div>
            <p class="rd-anom">{{ selectedRiskObj.summary }}</p>
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 弹窗 3：What-If 业务优化推演与决策建议 -->
    <el-dialog v-model="decisionDialogVisible" title="业务优化推演 (What-If) 与决策下发" width="850px" destroy-on-close>
      <div class="whatif-grid" v-if="airData?.whatIfStrategies?.length">
        <div class="wi-left">
          <div class="wi-sec-h">1. 干预措施配置</div>
          <el-checkbox-group v-model="selectedStrategies" class="wi-checks">
            <div v-for="st in airData.whatIfStrategies" :key="st.id" class="wi-check-item">
              <el-checkbox :value="st.id">{{ st.label }}</el-checkbox>
              <div class="wi-check-sub">平均超期 -{{ st.reduceDays }} 天 · 风险拦截 +{{ st.interceptLift }}%</div>
            </div>
          </el-checkbox-group>

          <div class="wi-metrics">
            <div class="wim-box">
              <span>推演平均超期天数</span>
              <strong>11.4天 → <em style="color:#2b9097;font-style:normal;">{{ simulatedAvgDays }}天</em></strong>
            </div>
            <div class="wim-box">
              <span>拦截率提升</span>
              <strong style="color:#2b9097;">+{{ simulatedIntercept }}%</strong>
            </div>
          </div>
        </div>

        <div class="wi-right">
          <div class="wi-sec-h">2. 未来 3 个月优化推演曲线对比</div>
          <EChartBox :option="whatIfChartOption" height="220px" />
        </div>
      </div>

      <div class="decision-list" v-if="airData?.diagnosisText">
        <div class="wi-sec-h">3. 决策建议单明细</div>
        <div v-for="rec in airData.diagnosisText.recommendations" :key="rec.id" class="decision-item">
          <div class="dec-head">
            <el-tag :type="rec.priority === '高' ? 'danger' : 'warning'" size="small">{{ rec.priority }}</el-tag>
            <strong>{{ rec.action }}</strong>
          </div>
          <div class="dec-meta">信号：{{ rec.signal }} ｜ 影响：{{ rec.impact }}</div>
        </div>
      </div>

      <template #footer>
        <el-button size="small" @click="decisionDialogVisible = false">取消</el-button>
        <el-button size="small" type="primary" @click="saveDecisions">下发至优化闭环台账</el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 4：配置洞察 -->
    <el-dialog v-model="insightConfigDialogVisible" title="配置智能洞察规则" width="420px">
      <el-checkbox-group v-model="enabledInsightTypes">
        <el-checkbox value="判别模式">判别模式</el-checkbox>
        <el-checkbox value="序列模式">序列模式</el-checkbox>
        <el-checkbox value="关联模式">关联模式</el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button size="small" type="primary" @click="insightConfigDialogVisible = false">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElNotification } from 'element-plus'
import AnalysisWidgetRenderer from '#bdac-demo/components/AnalysisWidgetRenderer.vue'
import EChartBox from '#bdac-demo/components/EChartBox.vue'
import { analysisStore } from '#bdac-demo/stores/analysisStore'
import { mockApi } from '#bdac-demo/api/mockClient'
import {
  DATASET_TYPE_LABEL,
  WIDGET_CONTRACTS,
  diffFields,
  getDatasetFields,
} from '#bdac-demo/data/widgetContracts'

const route = useRoute()
const router = useRouter()
const store = analysisStore
onMounted(() => store.ensureInitialized())

// 既可独立路由访问（/center/analysis/:themeId），也可作为某应用的「结果页」被应用页承载
const props = defineProps({
  themeId: { type: String, default: '' },
})

const activeTheme = computed(() => {
  const id = props.themeId || (route.params.themeId ? String(route.params.themeId) : 'theme_rd_process')
  return store.getThemeById(id)
})

const activeTemplate = computed(() => store.pageTemplates.find(t => t.id === activeTheme.value?.templateId) || store.pageTemplates[0] || { name: '模板' })

// 主题数据域：研发过程运行 / 工程评审与变更 / 门户访问效能
const themeDomainData = computed(() => {
  const id = activeTheme.value?.id
  if (id === 'theme_eng_review') return store.engReviewData
  if (id === 'theme_portal_ops') return store.portalOpsData
  return store.rdProcessData
})
const airData = computed(() => themeDomainData.value)

const modelFilter = ref('全部型号')

// 数据源与口径采用“草稿 → 应用”两段式：选择过程实时反馈，点“应用并重算”后才作为本次分析口径生效
const draftDatasetId = ref(activeTheme.value?.datasetId || 'ds_rd_proc_v1')
const draftMetadata = ref([...(activeTheme.value?.metadataKeys || [])])
const draftTimeRange = ref('12m')

const scopeDatasetId = ref(draftDatasetId.value)
const scopeMetadata = ref([...draftMetadata.value])
const scopeTimeRange = ref('12m')

const currentDataset = computed(() => store.getDatasetById(draftDatasetId.value))
const availableFields = computed(() => getDatasetFields(currentDataset.value))

// 元数据可选范围由数据源实际具备的字段决定
const metadataGroups = computed(() => {
  const avail = availableFields.value
  return store.metadataDomains
    .map((g) => ({ ...g, items: g.items.filter((i) => !avail.length || avail.includes(i.key)) }))
    .filter((g) => g.items.length)
})

// 分析主题只允许选择本业务域的数据源
const datasetOptions = computed(() => store.datasetsByDomain(currentDataset.value?.domain))

const typeLabelOf = (ds) => DATASET_TYPE_LABEL[ds?.datasetType] || '标准资料集'
const formatNum = (n) => (n === undefined || n === null ? '-' : Number(n).toLocaleString())

// 主题级数据源与分析口径只作用于本业务域的区块，跨域区块保留其自身绑定
const scopeAppliesTo = (slot) => {
  const slotDomain = store.componentLibrary.find((c) => c.id === slot.componentId)?.domain
  return !slotDomain || slotDomain === currentDataset.value?.domain
}

const missingRequired = computed(() => {
  // 异常结果集走独立异常视图，不参与审查类分析口径校验
  if (currentDataset.value?.datasetType === 'anomaly') return []
  const gap = new Set()
  ;(activeTheme.value?.slots || []).forEach((s) => {
    if (!scopeAppliesTo(s)) return
    const blocks = WIDGET_CONTRACTS[s.componentId]?.blocks || {}
    Object.values(blocks).forEach((b) =>
      diffFields(b.required, draftMetadata.value).forEach((f) => gap.add(f)),
    )
  })
  return [...gap]
})

const insightSampleColumns = computed(() => {
  const sample = currentInsight.value?.samples?.[0]
  if (!sample) return []
  const base = {
    task_id: '任务编号', project: '项目编号', node: '计划节点', type: '任务类型',
    level: '任务状态', score: '综合风险分',
    review_id: '评审单号', impact: '变更影响域', conclusion: '评审结论',
    session_id: '会话编号', unit_name: '用户单位', module: '访问模块', dwell_min: '驻留(分)', func_point: '功能点',
  }
  const anomaly = { anomId: '异常编号', type: '异常类型', field: '关联字段', reason: '异常原因', suggestion: '处理建议' }
  const labels = sample.anomId ? anomaly : base
  return Object.keys(sample).map((k) => ({ key: k, label: labels[k] || k }))
})

const commitScope = () => {
  scopeDatasetId.value = draftDatasetId.value
  scopeMetadata.value = [...draftMetadata.value]
  scopeTimeRange.value = draftTimeRange.value
}

// 由资产目录带参进入：只作为本次分析实例的口径，不覆盖主题默认配置
watch(
  () => [route.query.datasetId, route.query.metadata, route.query.timeRange],
  () => {
    const dsId = String(route.query.datasetId || '')
    if (dsId && store.datasets.some((d) => d.id === dsId)) {
      draftDatasetId.value = dsId
      const ds = store.getDatasetById(dsId)
      const meta = String(route.query.metadata || '')
      const avail = getDatasetFields(ds)
      const picked = meta ? meta.split(',').filter((f) => avail.includes(f)) : []
      draftMetadata.value = picked.length ? picked : [...(ds.defaultMetadata || [])]
      draftTimeRange.value = String(route.query.timeRange || '12m')
      commitScope()
    }
  },
  { immediate: true },
)

watch(activeTheme, t => {
  if (!t) return
  if (route.query.datasetId) return
  draftDatasetId.value = t.datasetId
  draftMetadata.value = [...t.metadataKeys]
  if (!route.query.timeRange) draftTimeRange.value = '12m'
  commitScope()
}, { immediate: true })

const basisDialogVisible = ref(false)
const currentInsight = ref(null)
const allRiskDialogVisible = ref(false)
const riskLevelFilter = ref('全部')
const selectedRiskObj = ref(null)
const decisionDialogVisible = ref(false)
const insightConfigDialogVisible = ref(false)
const enabledInsightTypes = ref(['判别模式', '序列模式', '关联模式'])
const selectedStrategies = ref(['str_pre_alert', 'str_parallel_review'])

watch(airData, d => {
  if (d?.riskObjects?.length && !selectedRiskObj.value) selectedRiskObj.value = d.riskObjects[0]
}, { immediate: true })

// 与区块渲染保持同一口径：阈值线以下的对象不进入高风险锁定范围
const riskThreshold = computed(() => {
  const slot = activeTheme.value?.slots?.find((s) => s.componentId === 'cmp_rd_overdue')
  return Number(slot?.config?.threshold ?? 75)
})

const filteredRiskObjects = computed(() => {
  const all = (airData.value?.riskObjects || []).filter(
    (o) => Number(o.riskScore ?? 0) >= riskThreshold.value,
  )
  return riskLevelFilter.value === '全部' ? all : all.filter(o => o.riskLevel === riskLevelFilter.value)
})

const simulatedAvgDays = computed(() => {
  const list = airData.value?.whatIfStrategies || []
  const drop = list.filter(s => selectedStrategies.value.includes(s.id)).reduce((acc, s) => acc + s.reduceDays, 0)
  return Math.max(5.6, Number((11.4 - drop).toFixed(1)))
})

const simulatedIntercept = computed(() => {
  const list = airData.value?.whatIfStrategies || []
  return list.filter(s => selectedStrategies.value.includes(s.id)).reduce((acc, s) => acc + s.interceptLift, 0)
})

const whatIfChartOption = computed(() => {
  const t = airData.value?.metricTrend
  if (!t) return {}
  const list = airData.value?.whatIfStrategies || []
  const chosen = list.filter(s => selectedStrategies.value.includes(s.id))
  const g1 = chosen.reduce((a, s) => a + s.reduceMonthly[0], 0)
  const g2 = chosen.reduce((a, s) => a + s.reduceMonthly[1], 0)
  const g3 = chosen.reduce((a, s) => a + s.reduceMonthly[2], 0)
  const actual = t.onTimeRate || []
  const last = Number(actual[actual.length - 1] ?? 74.1)
  const future = ['27-01', '27-02', '27-03']
  const months = [...t.months, ...future]
  const pad = (arr) => [...arr, ...Array(months.length - arr.length).fill(null)]
  const forecast = [...Array(t.months.length - 1).fill(null), last,
    Number((last - 0.7).toFixed(1)), Number((last - 1.4).toFixed(1)), Number((last - 2.1).toFixed(1))]
  const optimized = [...Array(t.months.length - 1).fill(null), last,
    Number(Math.min(95, last + g1).toFixed(1)),
    Number(Math.min(95, last + g2).toFixed(1)),
    Number(Math.min(95, last + g3).toFixed(1))]
  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0, data: ['实测按期率', '考核基线', '未干预预测', '优化策略推演'], textStyle: { fontSize: 11 } },
    grid: { left: 40, right: 20, top: 36, bottom: 26 },
    xAxis: { type: 'category', data: months, axisLabel: { fontSize: 10.5 } },
    yAxis: { type: 'value', min: 60, max: 90, name: '%', nameTextStyle: { fontSize: 11 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: [
      { name: '实测按期率', type: 'line', smooth: true, symbolSize: 5, lineStyle: { color: '#36B4BD', width: 2.2 }, itemStyle: { color: '#36B4BD' }, data: pad(actual) },
      { name: '考核基线', type: 'line', symbol: 'none', lineStyle: { color: '#909399', type: 'dotted' }, data: pad(t.baselineLow || []) },
      { name: '未干预预测', type: 'line', symbol: 'none', lineStyle: { color: '#f56c6c', type: 'dashed', width: 2 }, itemStyle: { color: '#f56c6c' }, data: forecast },
      { name: '优化策略推演', type: 'line', lineStyle: { color: '#e6a23c', width: 2.5 }, itemStyle: { color: '#e6a23c' }, data: optimized },
    ],
  }
})

const onDatasetChange = id => {
  const ds = store.datasets.find(d => d.id === id)
  if (!ds) return
  // 口径随数据源收敛：该数据源不具备的字段自动退出本次分析口径
  draftMetadata.value = [...(ds.defaultMetadata || [])]
  ElMessage.info(`已切换至「${ds.name}」，分析口径已收敛至该数据源可用字段`)
}

const rangeTextOf = (v) => ({ '3m': '近 3 个月', '6m': '近 6 个月' }[v] || '近 12 个月')

const lastRecompute = ref(null)
const recomputing = ref(false)

const applyThemeSource = async () => {
  if (!draftMetadata.value.length) { ElMessage.warning('请至少选择 1 项元数据'); return }
  recomputing.value = true
  try {
    // 真实走一次模拟接口：任务号、扫描行数、耗时均来自接口返回，而不是写死的提示
    const res = await mockApi.postAction('recompute', {
      datasetId: draftDatasetId.value,
      metadata: draftMetadata.value,
      timeRange: draftTimeRange.value,
      threshold: Number(activeTheme.value?.slots?.[0]?.config?.threshold ?? 75),
    })
    commitScope()
    lastRecompute.value = res
    store.pushActivity({
      type: 'recompute',
      title: `重算 ${currentDataset.value?.name}`,
      detail: `任务 ${res.taskNo} · 扫描 ${Number(res.scannedRows).toLocaleString()} 行 · 命中 ${res.hitObjects} · 耗时 ${res.elapsed}`,
    })
    ElMessage.success(`重算完成：扫描 ${Number(res.scannedRows).toLocaleString()} 行，命中 ${res.hitObjects} 个对象，耗时 ${res.elapsed}`)
  } catch (err) {
    ElMessage.error(`重算失败：${err.message}`)
  } finally {
    recomputing.value = false
  }
}

// 仅当用户显式要求时，才把本次口径固化为主题默认配置
const persistThemeSource = () => {
  if (!draftMetadata.value.length) { ElMessage.warning('请至少选择 1 项元数据'); return }
  commitScope()
  store.applyThemeDataSource(activeTheme.value.id, draftDatasetId.value, [...draftMetadata.value])
  store.pushActivity({
    type: 'persist',
    title: `固化默认口径 ${activeTheme.value.name}`,
    detail: `数据源 ${currentDataset.value?.name} · ${draftMetadata.value.length} 字段 · ${rangeTextOf(draftTimeRange.value)}`,
  })
  ElMessage.success(`已将当前数据源与口径保存为「${activeTheme.value.name}」默认配置`)
}

const goToConfigurator = () => {
  store.activeConfigThemeId = activeTheme.value.id
  router.push({ path: '/bdac_analysis/bdac_app_configurator', query: { themeId: activeTheme.value.id } })
}

const openBasisModal = ins => {
  if (!ins) return
  // 模式结论与趋势结论共用同一个溯源弹窗，统一为展示结构
  currentInsight.value = {
    id: ins.id,
    conclusion: ins.conclusion,
    ruleExpr: ins.ruleExpr || '',
    evidence: ins.evidence || '',
    fields: ins.fields || [],
    method: ins.method || '趋势基线对比与拐点检测',
    strength: ins.strength || ins.window || '',
    samples: ins.samples || [],
  }
  basisDialogVisible.value = true
}
const jumpToRiskObj = objId => {
  const found = (airData.value?.riskObjects || []).find(o => o.id === objId)
  if (found) selectedRiskObj.value = found
  allRiskDialogVisible.value = true
}

const solidifyRule = async ins => {
  const btnLoading = ElNotification({
    title: '正在执行规则回测',
    message: '提取规则表达式并回溯历史样本，计算准确率与覆盖率…',
    type: 'info',
    duration: 0,
  })
  try {
    const bt = await mockApi.postAction('solidifyRule', {
      insightId: ins.id,
      expr: ins.ruleExpr || '',
    })
    btnLoading.close()
    const res = store.solidifyInsightToRule(ins, {
      ruleNo: bt.ruleNo,
      backtest: bt.backtest,
      domain: activeTheme.value?.category || '研发过程管理域',
    })
    store.pushActivity({
      type: 'solidify',
      title: `固化模式 ${ins.id}`,
      detail: `${res.rule.id} · 准确率 ${res.rule.accuracy} · 覆盖率 ${res.rule.coverage} · 回测样本 ${bt.backtest.sampleSize}`,
    })
    ElNotification({
      title: res.created ? `已生成规则 ${res.rule.id}` : `规则 ${res.rule.id} 已存在`,
      message: `历史回测：准确率 ${res.rule.accuracy} · 覆盖率 ${res.rule.coverage} · 状态「${res.rule.status}」`,
      type: 'success',
      duration: 4000,
    })
  } catch (err) {
    btnLoading.close()
    ElMessage.error(`规则回测失败：${err.message}`)
  }
}

const copyConclusion = async () => {
  try { await navigator.clipboard?.writeText(currentInsight.value?.conclusion || '') } catch { }
  ElMessage.success('已复制结论')
}

const saveDecisions = () => {
  const threshold = activeTheme.value?.slots?.[0]?.config?.threshold ?? 75
  const recs = airData.value?.diagnosisText?.recommendations || []
  if (!recs.length) {
    ElMessage.warning('当前主题暂无可下发的决策建议，请先在研发过程主题中完成诊断')
    return
  }
  store.saveRecommendationsToRecords(
    recs,
    store.getDatasetById(scopeDatasetId.value)?.name,
    '飞控系统研究所 / 协同单位',
    {
      datasetId: scopeDatasetId.value,
      metadata: [...scopeMetadata.value],
      threshold,
      timeRange: scopeTimeRange.value,
      granularity: activeTheme.value?.slots?.[0]?.config?.granularity || 'month',
    },
  )
  decisionDialogVisible.value = false
  ElMessage.success('已携带数据源与口径上下文下发至优化闭环台账')
}

const exportThemeCsv = () => {
  const rows = filteredRiskObjects.value
  const header = '对象编码,任务/对象名称,责任单位,计划节点,综合风险分,风险等级\n'
  const body = rows.map(r => `${r.id},"${r.objectName}",${r.respUnit},${r.category},${r.riskScore},${r.riskLevel}`).join('\n')
  const blob = new Blob(['\ufeff' + header + body], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `${activeTheme.value.name}_分析报表.csv`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出 CSV 报表')
}
</script>

<style scoped>
.theme-dashboard-page { display: flex; flex-direction: column; gap: 10px; min-height: var(--art-full-height); }
.theme-dashboard-page > .toolbar-panel,
.theme-dashboard-page > .slots-grid { flex: 0 0 auto; }
.toolbar-panel { padding: 10px 14px; display: flex; flex-direction: column; gap: 8px; }
.toolbar-row-1 { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 10px; }
.toolbar-row-2 { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; padding-top: 8px; border-top: 1px solid var(--el-border-color-lighter); }
.toolbar-left { display: flex; align-items: center; gap: 10px; }
.topic-title { margin: 0; font-size: 15.5px; font-weight: 600; color: #323251; }
.sync-time { font-size: 12px; color: #909399; }
.toolbar-right, .config-field { display: flex; align-items: center; gap: 8px; }
.config-field-meta { flex: 1; min-width: 320px; }
.field-label { font-size: 12.5px; color: #606266; white-space: nowrap; }

.funnel-strip { display: flex; align-items: center; flex-wrap: wrap; gap: 10px; padding: 6px 10px; border-radius: 5px; background: #fafbfc; border: 1px solid var(--el-border-color-lighter); font-size: 12px; color: #606266; }

.scope-strip { display: flex; align-items: center; flex-wrap: wrap; gap: 12px; padding: 6px 10px; border-radius: 5px; background: #eaf7f8; border: 1px solid #c2e8eb; font-size: 12px; color: #2b9097; }
.recompute-strip { display: flex; align-items: center; flex-wrap: wrap; gap: 12px; padding: 6px 10px; border-radius: 5px; background: #f6f8fa; border: 1px dashed #d5dae2; font-size: 12px; color: #606266; }
.recompute-strip .rs-label { font-weight: 600; color: #36B4BD; }
.recompute-strip strong { color: #303133; }
.recompute-strip .rs-engine { margin-left: auto; color: #a8abb2; font-size: 11px; }

.ss-label { font-weight: 600; color: #206c71; }
.ss-item strong { color: #206c71; }
.ss-item strong.is-warn { color: #d48806; }
.fs-sep { color: #dcdfe6; }
.funnel-strip .is-danger strong { color: #f56c6c; }
.funnel-strip .is-primary strong { color: #2b9097; }

.slots-grid { display: grid; grid-template-columns: repeat(24, 1fr); gap: 10px; }
.grid-col-12 { grid-column: span 12; display: flex; flex-direction: column; }
.grid-col-24 { grid-column: span 24; display: flex; flex-direction: column; }
/* 同一行的区块面板拉伸到等高，消除矮卡片下方突然出现的空白 */
.grid-col-12 > :deep(.widget-panel),
.grid-col-24 > :deep(.widget-panel) { flex: 1 1 auto; }
@media (max-width: 1360px) { .grid-col-12 { grid-column: span 24; } }

.basis-summary-box { padding: 12px; background: #fafbfc; border: 1px solid var(--el-border-color-lighter); border-radius: 6px; margin-bottom: 10px; }
.basis-row { display: flex; gap: 8px; margin-bottom: 6px; font-size: 13px; }
.b-label { width: 88px; color: #7987a1; flex-shrink: 0; }
.dialog-filter-bar { display: flex; align-items: center; gap: 12px; margin-bottom: 10px; }
.risk-detail-drawer { margin-top: 12px; padding: 12px; border-radius: 6px; background: #eaf7f8; border: 1px solid #c2e8eb; }
.rd-title { font-size: 13.5px; font-weight: 600; color: #323251; margin-bottom: 8px; }
.rd-grid { display: grid; grid-template-columns: 1.2fr 1fr; gap: 14px; }
.rd-sub { font-size: 12px; font-weight: 500; color: #2b9097; margin-bottom: 4px; }
.rd-list { margin: 0; padding-left: 18px; font-size: 12.5px; line-height: 1.6; }
.rd-anom { margin: 0; font-size: 12.5px; line-height: 1.6; }

.whatif-grid { display: grid; grid-template-columns: 1fr 1.25fr; gap: 14px; margin-bottom: 12px; padding-bottom: 12px; border-bottom: 1px solid var(--el-border-color-lighter); }
.wi-sec-h { font-size: 13px; font-weight: 600; color: #323251; margin-bottom: 8px; }
.wi-checks { display: flex; flex-direction: column; gap: 8px; }
.wi-check-item { padding: 8px 10px; border: 1px solid var(--el-border-color-lighter); border-radius: 6px; background: #fafbfc; }
.wi-check-sub { font-size: 11.5px; color: #7987a1; margin-left: 24px; margin-top: 2px; }
.wi-metrics { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-top: 10px; }
.wim-box { padding: 8px 10px; border: 1px solid #c2e8eb; background: #eaf7f8; border-radius: 6px; display: flex; flex-direction: column; gap: 2px; font-size: 12px; }
.wim-box strong { font-size: 14.5px; }

.decision-list { display: flex; flex-direction: column; gap: 8px; }
.decision-item { padding: 8px 10px; border: 1px solid var(--el-border-color-lighter); border-radius: 6px; background: #fafbfc; }
.dec-head { display: flex; align-items: center; gap: 8px; margin-bottom: 4px; font-size: 13px; }
.dec-meta { font-size: 12px; color: #606266; }
</style>

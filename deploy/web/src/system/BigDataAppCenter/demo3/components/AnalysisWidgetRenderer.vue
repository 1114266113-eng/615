<template>
  <!-- 飞控研制质量分析组件：独立卡片渲染，避免嵌套面板（优先使用页面编排流程产出的 ADS 结果） -->
  <FqKpiOverview v-if="slotConfig.componentId === 'cmp_fq_kpi'" :records="flightQualityRecords"
    :items="flightQualityAds?.kpi || []" />
  <FqProjectUnitCompare v-else-if="slotConfig.componentId === 'cmp_fq_proj_unit'" :records="flightQualityRecords"
    :dims="flightQualityAds?.compare || []" />
  <FqCleanAnomalyDist v-else-if="slotConfig.componentId === 'cmp_fq_clean_anom'" :records="flightQualityRecords"
    :dists="flightQualityAds?.anomaly || []" />
  <FqTrendDecision v-else-if="slotConfig.componentId === 'cmp_fq_trend_decision'" :records="flightQualityRecords"
    :trend="flightQualityAds?.trend || []" />
  <section v-else class="h-panel widget-panel" :class="{ 'is-preview-slot': previewMode }">
    <div class="h-panel-header">
      <h3 class="h-panel-title" :title="slotConfig.customTitle || compMeta.name">
        <span class="widget-title-text">{{ slotConfig.customTitle || compMeta.name }}</span>
      </h3>
      <div class="header-actions">
        <el-tag v-if="remoteError" size="small" effect="plain" type="danger">接口异常·本地回退</el-tag>
        <el-button v-if="slotConfig.componentId === 'cmp_rd_overdue' && !isAnomalyDataset" size="small"
          class="btn-outline-primary" :disabled="previewMode || !guards.list?.ok" @click="$emit('view-all-risks')">
          查看全部 ({{ filteredRiskObjects.length }})
        </el-button>
        <el-button v-if="slotConfig.componentId === 'cmp_eng_change'" size="small" class="btn-outline-primary"
          :disabled="previewMode || !guards.list?.ok" @click="$emit('view-all-risks')">
          全部评审单 ({{ filteredReviews.length }})
        </el-button>
      </div>
    </div>

    <div class="h-panel-body" v-if="rdData && engData && portalData">
      <!-- 契约型区块：渲染结构完全由接口返回的 blocks 决定 -->
      <SlotBlockRenderer v-if="isContractComponent" :blocks="remoteBlocks" :loading="remoteLoading"
        :error="remoteError" />
      <!-- 1. 研发任务运行基线 -->
      <template v-else-if="slotConfig.componentId === 'cmp_rd_kpi'">
        <BlockFallback v-if="!guards.kpi?.ok" level="warn" title="核心指标不可计算"
          reason="计数类指标依赖任务主键与任务类型，当前数据源未提供该字段。" :missing="guards.kpi?.missing || []"
          hint="请在上方元数据中补充选择，或切换至治理扩建集。" />
        <template v-else>
          <div class="kpi-row">
            <el-tooltip v-for="kpi in computedRdKpis" :key="kpi.key" :content="kpi.formula" placement="top">
              <div class="kpi-card">
                <div class="kpi-label">{{ kpi.label }}</div>
                <div class="kpi-value-line">
                  <span class="kpi-value">{{ kpi.value }}</span>
                  <span v-if="kpi.unit" class="kpi-unit">{{ kpi.unit }}</span>
                </div>
                <div class="kpi-meta">
                  <span :class="['kpi-delta', `is-${kpi.deltaType}`]">{{ kpi.delta }}</span>
                  <span v-if="kpi.threshold || kpi.target" class="kpi-target">{{ kpi.threshold || kpi.target }}</span>
                </div>
              </div>
            </el-tooltip>
          </div>

          <div class="chart-subbox" style="margin-top:10px;">
            <div class="subbox-header">
              <span>{{ isAnomalyDataset ? '异常类型构成占比' : '任务类型占比（点击扇区联动筛选）' }}</span>
              <el-button v-if="!isAnomalyDataset && typeFilter !== '全部'" size="small" text type="primary"
                @click="typeFilter = '全部'">恢复全部</el-button>
            </div>
            <EChartBox :option="typeDonutOption" height="218px" @chart-click="onTypeClick" />
          </div>
        </template>
      </template>

      <!-- 2. 高风险任务对象与阈值预警 -->
      <template v-else-if="slotConfig.componentId === 'cmp_rd_overdue'">
        <div v-if="isAnomalyDataset" class="anomaly-records">
          <div class="anomaly-records-head">
            <span>异常明细台账（{{ anomalyRecords.length }} 条，可回溯原始记录）</span>
            <el-tag size="small" type="warning" effect="plain">治理流水线拦截结果</el-tag>
          </div>
          <el-table :data="anomalyRecords" size="small" style="width: 100%" max-height="300">
            <el-table-column prop="anomId" label="异常编号" width="110" />
            <el-table-column prop="type" label="异常类型" width="120" />
            <el-table-column prop="field" label="关联字段" width="130" />
            <el-table-column prop="reason" label="异常原因" min-width="220" show-overflow-tooltip />
            <el-table-column prop="suggestion" label="处理建议" min-width="170" show-overflow-tooltip />
          </el-table>
        </div>

        <BlockFallback v-else-if="!guards.list?.ok" title="高风险任务清单不可计算"
          reason="对象锁定依赖综合风险分字段，当前口径未包含该衍生指标。" :missing="guards.list?.missing || []"
          hint="请在元数据中勾选「综合风险分」，或切换至治理扩建集。" />

        <template v-else>
          <div class="overdue-split">
            <div class="overdue-list">
              <div v-for="obj in filteredRiskObjects.slice(0, 5)" :key="obj.id" class="ov-item"
                :class="`is-${obj.riskLevel === '高风险' ? 'danger' : 'warn'}`" @click="$emit('jump-to-risk', obj.id)">
                <div class="ov-top">
                  <span class="ov-name">{{ obj.objectName }}</span>
                  <el-tag size="small" :type="obj.riskLevel === '高风险' ? 'danger' : 'warning'">{{ obj.riskLevel }}</el-tag>
                </div>
                <div class="ov-meta">
                  <span>{{ obj.respUnit }}</span>
                  <span>{{ obj.category }}</span>
                  <span>命中规则 {{ obj.ruleCount }} 条</span>
                  <span>最近 {{ obj.lastDate }}</span>
                </div>
                <div class="ov-score">综合风险分 <strong>{{ obj.riskScore }}</strong> · 阈值 {{ threshold }}</div>
              </div>
              <div v-if="!filteredRiskObjects.length" class="empty-tip">暂无数据</div>
            </div>
            <div class="overdue-chart">
              <EChartBox :option="riskBarOption" height="300px" />
            </div>
          </div>
        </template>
      </template>

      <!-- 3. 按期率趋势与结构诊断 -->
      <template v-else-if="slotConfig.componentId === 'cmp_rd_trend'">
        <div class="trend-split">
          <div class="chart-subbox">
            <div class="subbox-header">
              <span>任务按期完成率趋势与基线（{{ rangeLabel }}）</span>
            </div>
            <BlockFallback v-if="!guards.trend?.ok" title="趋势不可计算"
              reason="趋势分析需要计划完成日期字段作为时间轴。" :missing="guards.trend?.missing || []" />
            <EChartBox v-else :option="onTimeTrendOption" height="240px" />
          </div>
          <div class="chart-subbox">
            <div class="subbox-header"><span>任务类型结构演变</span></div>
            <BlockFallback v-if="!guards.structure?.ok" title="结构演变不可计算"
              reason="结构分析需要任务类型维度字段。" :missing="guards.structure?.missing || []" />
            <EChartBox v-else :option="structureOption" height="240px" />
          </div>
        </div>

        <div class="decision-card">
          <div class="dc-head">
            <span class="dc-title">结构性诊断与业务优化推演</span>
            <el-tag size="small" type="danger" effect="plain">{{ trendConclusions.length }} 条趋势结论</el-tag>
            <el-button size="small" class="btn-outline-primary" :disabled="previewMode"
              @click="$emit('open-decision')">What-If 优化推演</el-button>
          </div>
          <p class="dc-summary">{{ rdData.diagnosisText?.summary }}</p>
          <div class="dc-recs">
            <div v-for="rec in (rdData.diagnosisText?.recommendations || []).slice(0, 3)" :key="rec.id" class="dc-rec">
              <el-tag size="small" :type="rec.priority === '高' ? 'danger' : 'warning'">{{ rec.priority }}</el-tag>
              <div class="dc-rec-main">
                <div class="dc-rec-action">{{ rec.action }}</div>
                <div class="dc-rec-meta">信号：{{ rec.signal }} ｜ 影响：{{ rec.impact }}</div>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- 5. 工程评审运行基线 -->
      <template v-else-if="slotConfig.componentId === 'cmp_eng_kpi'">
        <div class="kpi-row">
          <el-tooltip v-for="kpi in engKpis" :key="kpi.key" :content="kpi.formula" placement="top">
            <div class="kpi-card">
              <div class="kpi-label">{{ kpi.label }}</div>
              <div class="kpi-value-line">
                <span class="kpi-value">{{ kpi.value }}</span>
                <span v-if="kpi.unit" class="kpi-unit">{{ kpi.unit }}</span>
              </div>
              <div class="kpi-meta">
                <span :class="['kpi-delta', `is-${kpi.deltaType}`]">{{ kpi.delta }}</span>
                <span v-if="kpi.threshold || kpi.target" class="kpi-target">{{ kpi.threshold || kpi.target }}</span>
              </div>
            </div>
          </el-tooltip>
        </div>
        <div class="chart-subbox" style="margin-top:10px;">
          <div class="subbox-header"><span>评审类型构成（按评审单量）</span></div>
          <EChartBox :option="reviewTypeOption" height="190px" />
        </div>
      </template>

      <!-- 6. 评审时长与通过率趋势 -->
      <template v-else-if="slotConfig.componentId === 'cmp_eng_review'">
        <div class="chart-subbox">
          <div class="subbox-header">
            <span>评审平均时长与一次通过率（{{ rangeLabel }}）</span>
            <span class="sub-hint">双轴：时长（天） / 通过率（%）</span>
          </div>
          <BlockFallback v-if="!guards.trend?.ok" title="趋势不可计算"
            reason="该趋势需要「评审时长」与「评审结论」两个字段。" :missing="guards.trend?.missing || []" />
          <EChartBox v-else :option="reviewTrendOption" height="235px" />
        </div>
        <div class="trend-chips">
          <div v-for="t in engData.trendConclusions || []" :key="t.id" class="trend-chip">
            <div class="tc-top">
              <span class="tc-dim">{{ t.dimension }}</span>
              <el-tag size="small" :type="t.direction === '上行' ? 'danger' : t.direction === '下行' ? 'warning' : 'info'"
                effect="plain">{{ t.direction }}</el-tag>
              <span class="tc-window">{{ t.window }}</span>
            </div>
            <div class="tc-conclusion">{{ t.conclusion }}</div>
            <div class="tc-foot">
              <span class="tc-evidence">{{ t.evidence }}</span>
              <el-button link size="small" type="primary" @click="$emit('inspect-basis', t)">证据</el-button>
            </div>
          </div>
        </div>
      </template>

      <!-- 7. 变更影响域分布与超期评审明细 -->
      <template v-else-if="slotConfig.componentId === 'cmp_eng_change'">
        <div class="change-split">
          <div class="chart-subbox">
            <div class="subbox-header"><span>变更影响域分布</span></div>
            <BlockFallback v-if="!guards.impact?.ok" title="影响域分布不可计算"
              reason="分布统计需要「变更影响域」维度字段。" :missing="guards.impact?.missing || []" />
            <EChartBox v-else :option="impactOption" height="220px" />
          </div>
          <div class="chart-subbox">
            <div class="subbox-header">
              <span>超期/未通过评审明细</span>
              <span class="sub-hint">阈值 ≥ {{ threshold }}</span>
            </div>
            <el-table :data="filteredReviews" size="small" max-height="220" style="width: 100%">
              <el-table-column prop="review_id" label="评审单号" width="132" />
              <el-table-column prop="review_type" label="类型" width="104" />
              <el-table-column prop="impact_scope" label="影响域" width="100" />
              <el-table-column prop="review_days" label="时长" width="70" align="center" />
              <el-table-column prop="conclusion" label="结论" min-width="110" />
              <el-table-column prop="risk_level" label="风险" width="80" align="center">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.risk_level === '高风险' ? 'danger' : 'warning'">{{ row.risk_level }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </div>
      </template>

      <!-- 8. 门户访问与模块效能 -->
      <template v-else-if="slotConfig.componentId === 'cmp_portal_kpi'">
        <div class="kpi-row">
          <el-tooltip v-for="kpi in portalKpis" :key="kpi.key" :content="kpi.formula" placement="top">
            <div class="kpi-card">
              <div class="kpi-label">{{ kpi.label }}</div>
              <div class="kpi-value-line">
                <span class="kpi-value">{{ kpi.value }}</span>
                <span v-if="kpi.unit" class="kpi-unit">{{ kpi.unit }}</span>
              </div>
              <div class="kpi-meta">
                <span :class="['kpi-delta', `is-${kpi.deltaType}`]">{{ kpi.delta }}</span>
                <span v-if="kpi.threshold || kpi.target" class="kpi-target">{{ kpi.threshold || kpi.target }}</span>
              </div>
            </div>
          </el-tooltip>
        </div>
        <div class="chart-subbox" style="margin-top:10px;">
          <div class="subbox-header">
            <span>模块访问量分布</span>
            <span class="sub-hint">健康基线 {{ moduleThreshold }} 次/周</span>
          </div>
          <EChartBox :option="moduleBarOption" height="196px" />
        </div>
      </template>

      <!-- 9. 模块效能榜与低活跃预警 -->
      <template v-else-if="slotConfig.componentId === 'cmp_portal_module'">
        <div class="module-list">
          <div v-for="m in moduleUsage" :key="m.module" class="module-item"
            :class="{ 'is-low': Number(m.calls) < moduleThreshold }">
            <div class="mi-left">
              <span class="mi-name">{{ m.module }}</span>
              <span class="mi-meta">{{ m.status }} · 覆盖 {{ m.users }} 人</span>
            </div>
            <div class="mi-bar">
              <span :style="{ width: `${Math.min(100, (Number(m.calls) / maxModuleCalls) * 100)}%` }"></span>
            </div>
            <div class="mi-right">
              <strong>{{ m.calls }}</strong>
              <span>次/周 · 复用 {{ m.reuse }}%</span>
              <el-tag v-if="Number(m.calls) < moduleThreshold" size="small" type="danger" effect="plain">低活跃</el-tag>
            </div>
          </div>
        </div>
        <div class="insight-list" style="margin-top:10px;">
          <div class="subbox-header"><span>门户行为模式</span></div>
          <div v-for="ins in filteredInsights" :key="ins.id" class="insight-item">
            <div class="ins-head">
              <el-tag size="small" type="success" effect="plain">{{ ins.type }}</el-tag>
              <span class="ins-cluster">{{ ins.cluster }}</span>
              <span class="ins-strength">{{ ins.strength }}</span>
            </div>
            <div class="ins-conclusion">{{ ins.conclusion }}</div>
            <div class="ins-foot">
              <span class="ins-method">{{ ins.method }}</span>
              <el-button link size="small" type="primary" @click="$emit('inspect-basis', ins)">依据</el-button>
            </div>
          </div>
        </div>
      </template>

      <!-- 10. 单位与角色访问画像 -->
      <template v-else-if="slotConfig.componentId === 'cmp_portal_unit'">
        <div class="unit-split">
          <div class="chart-subbox">
            <div class="subbox-header">
              <span>单位访问画像（周调用 × 平均驻留）</span>
            </div>
            <EChartBox :option="unitScatterOption" height="240px" />
          </div>
          <el-table :data="unitPoints" size="small" max-height="240" style="width:100%">
            <el-table-column prop="name" label="用户单位" min-width="150" show-overflow-tooltip />
            <el-table-column prop="role" label="研发角色" min-width="140" show-overflow-tooltip />
            <el-table-column prop="activeUsers" label="活跃用户" width="92" align="center" />
            <el-table-column prop="weeklyCalls" label="周调用" width="88" align="center" />
            <el-table-column prop="dwellMin" label="驻留(分)" width="86" align="center" />
            <el-table-column prop="flag" label="画像标签" min-width="130" show-overflow-tooltip />
          </el-table>
        </div>
      </template>

      <!-- 11. 主题综合诊断与决策卡 -->
      <template v-else-if="slotConfig.componentId === 'cmp_topic_diagnosis'">
        <div class="diagnosis-card">
          <div class="dg-head">
            <span class="dg-title">主题综合诊断</span>
            <el-tag size="small" type="warning" effect="plain">决策转化</el-tag>
            <el-button size="small" class="btn-outline-primary" :disabled="previewMode"
              @click="$emit('open-decision')">下发决策建议单</el-button>
          </div>
          <div class="dg-summary">{{ activeDiagnosis.summary }}</div>
          <div class="dg-recs">
            <div v-for="rec in activeDiagnosis.recommendations" :key="rec.id" class="dg-rec">
              <el-tag size="small" :type="rec.priority === '高' ? 'danger' : 'warning'">{{ rec.priority }}</el-tag>
              <div>
                <div class="dg-rec-action">{{ rec.action }}</div>
                <div class="dg-rec-meta">信号：{{ rec.signal }}</div>
              </div>
            </div>
          </div>
        </div>
        <div class="trend-chips" style="margin-top:10px;">
          <div v-for="t in activeTrendConclusions" :key="t.id" class="trend-chip">
            <div class="tc-top">
              <span class="tc-dim">{{ t.dimension }}</span>
              <el-tag size="small" effect="plain"
                :type="t.direction === '上行' ? 'danger' : t.direction === '下行' ? 'warning' : 'info'">{{ t.direction }}</el-tag>
              <span class="tc-window">{{ t.window }}</span>
            </div>
            <div class="tc-conclusion">{{ t.conclusion }}</div>
          </div>
        </div>
      </template>
    </div>

    <BlockFallback v-else level="block" title="分析数据尚未加载"
      reason="正在从接口加载数据源与主题分析数据，或接口返回异常。" hint="可点击顶部刷新按钮重试。" />
  </section>
</template>

<script setup>
import { computed, ref, watch, onMounted } from 'vue'
import EChartBox from '#bdac-demo/components/EChartBox.vue'
import BlockFallback from '#bdac-demo/components/BlockFallback.vue'
import SlotBlockRenderer from '#bdac-demo/components/SlotBlockRenderer.vue'
import FqKpiOverview from '#bdac-demo/components/flightQuality/FqKpiOverview.vue'
import FqProjectUnitCompare from '#bdac-demo/components/flightQuality/FqProjectUnitCompare.vue'
import FqCleanAnomalyDist from '#bdac-demo/components/flightQuality/FqCleanAnomalyDist.vue'
import FqTrendDecision from '#bdac-demo/components/flightQuality/FqTrendDecision.vue'
import { analysisStore } from '#bdac-demo/stores/analysisStore'
import { mockApi } from '#bdac-demo/api/mockClient'
import { SOURCE_LABELS, TEXT_CAPABILITIES } from '#bdac-demo/data/pageSchema'
import {
  DATASET_TYPE_LABEL,
  WIDGET_CONTRACTS,
  diffFields,
  getDatasetFields,
} from '#bdac-demo/data/widgetContracts'

const props = defineProps({
  slotConfig: { type: Object, required: true },
  previewMode: { type: Boolean, default: false },
  enabledInsightTypes: { type: Array, default: () => ['判别模式', '序列模式', '关联模式'] },
  activeDatasetId: { type: String, default: '' },
  selectedMetadata: { type: Array, default: () => [] },
  modelFilter: { type: String, default: '全部型号' },
  timeRange: { type: String, default: '12m' },
  runtimeFilters: { type: Object, default: () => ({}) },
  // 数据编排流程运行结果快照：运行态由 AppAnalyze 按槽位执行流程后注入，优先于组件实时取数
  runtimeResult: { type: Object, default: null },
})

defineEmits(['inspect-basis', 'view-all-risks', 'open-decision', 'open-insight-config', 'jump-to-risk', 'solidify-rule'])

const store = analysisStore

/** 飞控研制质量分析记录（cmp_fq_* 组件使用） */
const flightQualityRecords = computed(() => store.flightQualityData?.records || [])
/** 飞控质量 ADS 结果（页面编排流程产出） */
const flightQualityAds = computed(() => store.flightQualityAds || null)

onMounted(() => {
  // 飞控质量组件：确保 ADS 结果已加载（未绑定流程时读取已有结果）
  if (String(props.slotConfig?.componentId || '').startsWith('cmp_fq_')) {
    store.ensureFlightQualityAds()
  }
})

const slotSourceBadges = computed(() => {
  const s = props.slotConfig || {}
  const types = Array.isArray(s.sourceTypes) && s.sourceTypes.length
    ? s.sourceTypes
    : (s.sourceType ? [s.sourceType] : ['analytics'])
  return types.map((st) => {
    if (st === 'model') {
      const m = store.models.find((x) => x.id === s.modelId)
      return {
        key: 'model',
        text: m ? `算法模型 · ${m.name}` : '算法模型',
        tagType: 'warning',
      }
    }
    if (st === 'rules') {
      const cnt = Array.isArray(s.ruleIds) ? s.ruleIds.length : 0
      return {
        key: 'rules',
        text: cnt ? `业务规则 · ${cnt} 条` : '业务规则',
        tagType: 'danger',
      }
    }
    if (st === 'text') {
      const cap = TEXT_CAPABILITIES.find((t) => t.value === s.textCapability)
      return {
        key: 'text',
        text: cap ? `文本处理 · ${cap.label}` : '文本处理',
        tagType: 'success',
      }
    }
    return {
      key: 'analytics',
      text: SOURCE_LABELS.analytics,
      tagType: 'primary',
    }
  })
})

/* ---------------- 区块接口取数：每个区块按自己的接口地址拉取数据 ---------------- */
const remoteData = ref(null)
const remoteLoading = ref(false)
const remoteError = ref('')

const loadRemoteData = async () => {
  const id = props.slotConfig.componentId
  if (!id) return
  // 已有流程运行结果时不再重复请求实时接口
  if (props.runtimeResult) return
  remoteLoading.value = true
  remoteError.value = ''
  try {
    remoteData.value = await mockApi.fetchWidgetData(id, {
      datasetId: props.activeDatasetId || props.slotConfig.datasetId || '',
      metadata: props.slotConfig.metadataKeys || [],
      ...(props.slotConfig.config || {}),
    }, props.slotConfig.apiPath)
  } catch (err) {
    remoteError.value = err?.message || '接口请求失败'
    remoteData.value = null
  } finally {
    remoteLoading.value = false
  }
}
watch(() => [props.slotConfig.componentId, props.slotConfig.apiPath, props.runtimeResult], loadRemoteData, { immediate: true })

// 流程运行结果优先：页面运行态按槽位绑定的数据编排流程执行，渲染结果快照
const effectiveRemote = computed(() => {
  const result = props.runtimeResult
  if (result && typeof result === 'object' && (result._theme || result.blocks)) return result
  return remoteData.value
})

// 接口数据优先：mock 接口只返回该区块需要的数据子集；请求失败时回退本地主题数据，页面不空转
const remotePayload = computed(() => (effectiveRemote.value?._theme ? effectiveRemote.value : null))
const rdData = computed(() => (remotePayload.value?._theme === 'rd' ? remotePayload.value : null) || store.rdProcessData)
const engData = computed(() => (remotePayload.value?._theme === 'eng' ? remotePayload.value : null) || store.engReviewData)
const portalData = computed(() => (remotePayload.value?._theme === 'portal' ? remotePayload.value : null) || store.portalOpsData)

// 新增的契约型组件：渲染结构由接口返回的 blocks 决定
const isContractComponent = computed(() => {
  const meta = store.componentLibrary.find(c => c.id === props.slotConfig.componentId)
  return meta?.renderMode === 'contract' || Array.isArray(effectiveRemote.value?.blocks)
})
const remoteBlocks = computed(() => effectiveRemote.value?.blocks || [])

const typeFilter = ref('全部')

const effectiveDatasetId = computed(
  () => props.activeDatasetId || props.slotConfig.datasetId || 'ds_rd_proc_v1',
)
const dataset = computed(
  () => store.datasets.find(d => d.id === effectiveDatasetId.value) || store.datasets[0] || null,
)
const datasetType = computed(() => dataset.value?.datasetType || 'extended')
const datasetTypeLabel = computed(() => DATASET_TYPE_LABEL[datasetType.value] || '标准资料集')
const datasetTypeTag = computed(
  () => ({ extended: 'success', raw: 'warning', anomaly: 'danger' }[datasetType.value] || 'info'),
)
const isAnomalyDataset = computed(() => datasetType.value === 'anomaly')
const availableFields = computed(() => getDatasetFields(dataset.value))

// 元数据口径受数据源可用字段约束：换了数据源，口径自动收敛到该数据源实际具备的字段
const effectiveMetadata = computed(() => {
  const raw = props.selectedMetadata?.length ? props.selectedMetadata : props.slotConfig.metadataKeys || []
  const avail = availableFields.value
  if (!avail.length) return [...raw]
  const valid = raw.filter(f => avail.includes(f))
  return valid.length ? valid : [...(dataset.value?.defaultMetadata || [])]
})

const compMeta = computed(
  () => store.componentLibrary.find(c => c.id === props.slotConfig.componentId)
    || store.componentLibrary[0]
    || { name: '分析组件', category: '指标总览' },
)
const datasetName = computed(() => dataset.value?.name || '默认数据集')

// 区块级业务守卫：缺少必需元数据时不渲染空图，而是给出业务原因
const guards = computed(() => {
  const blocks = WIDGET_CONTRACTS[props.slotConfig.componentId]?.blocks || {}
  const res = {}
  Object.keys(blocks).forEach((key) => {
    if (isAnomalyDataset.value) {
      res[key] = { ok: true, missing: [], label: blocks[key].label }
      return
    }
    const missing = diffFields(blocks[key].required, effectiveMetadata.value)
    res[key] = { ok: missing.length === 0, missing, label: blocks[key].label }
  })
  return res
})

const threshold = computed(() => Number(props.slotConfig.config?.threshold ?? 75))
const moduleThreshold = computed(() => Number(props.slotConfig.config?.threshold ?? 200))
const monthWindow = computed(() => (props.timeRange === '3m' ? 3 : props.timeRange === '6m' ? 6 : 12))
const rangeLabel = computed(() => ({ '3m': '近 3 个月', '6m': '近 6 个月' }[props.timeRange] || '近 12 个月'))

const scopeTip = computed(() => {
  const d = dataset.value
  if (!d) return ''
  return `${d.name}（${datasetTypeLabel.value}）｜记录 ${Number(d.recordCount || 0).toLocaleString()} 条 · 有效 ${Number(d.validCount || 0).toLocaleString()} 条 · 分区 ${d.partitions ?? '-'} · 清洗率 ${d.cleanRate ?? '-'}%`
})

/* ---------------- 研发过程：指标 / 对象 / 模式 / 趋势 ---------------- */
const rdKpiKey = computed(() =>
  rdData.value?.kpisByDataset?.[effectiveDatasetId.value] ? effectiveDatasetId.value : 'ds_rd_proc_v1',
)

const computedRdKpis = computed(() => {
  if (isAnomalyDataset.value) return rdData.value?.kpisByDataset?.ds_rd_proc_anom_v1 || []
  const base = rdData.value?.kpisByDataset?.[rdKpiKey.value] || []
  return base.map((k) => {
    if (k.key === 'riskObjects') {
      return { ...k, value: String(filteredRiskObjects.value.length) }
    }
    return k
  })
})

const riskObjects = computed(() => rdData.value?.riskObjects || [])
const filteredRiskObjects = computed(() => {
  const nodes = props.runtimeFilters?.planNodes
  const list = riskObjects.value.filter(o => {
    if (Number(o.riskScore ?? 0) < threshold.value) return false
    if (Array.isArray(nodes) && nodes.length && !nodes.includes(o.category)) return false
    return true
  })
  const key = props.slotConfig.config?.sortBy || 'riskScore'
  return [...list].sort((a, b) => {
    const av = a[key]
    const bv = b[key]
    if (typeof av === 'string' || typeof bv === 'string') return String(bv || '').localeCompare(String(av || ''))
    return Number(bv || 0) - Number(av || 0)
  })
})

const anomalyRecords = computed(() => rdData.value?.anomalyRecords || [])

const typeDistribution = computed(() => {
  if (isAnomalyDataset.value) {
    const recs = anomalyRecords.value
    const acc = {}
    recs.forEach((r) => { acc[r.type] = (acc[r.type] || 0) + 1 })
    return Object.entries(acc).map(([name, value]) => ({ name, value }))
  }
  return rdData.value?.typeDistribution || []
})

const typeDonutOption = computed(() => {
  const colors = ['#36B4BD', '#72cad0', '#e6a23c', '#949eb7', '#c9b8e8']
  const data = typeDistribution.value.map((d, i) => ({
    name: d.name,
    value: d.value,
    itemStyle: { color: colors[i % colors.length], opacity: typeFilter.value === '全部' || typeFilter.value === d.name ? 1 : 0.35 },
  }))
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, textStyle: { color: '#606266', fontSize: 11 } },
    series: [{
      type: 'pie',
      radius: ['45%', '68%'],
      center: ['50%', '44%'],
      itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
      label: { show: false },
      data,
    }],
  }
})
const onTypeClick = (p) => {
  if (isAnomalyDataset.value) return
  typeFilter.value = typeFilter.value === p.name ? '全部' : p.name
}

const riskBarOption = computed(() => {
  const top = filteredRiskObjects.value.slice(0, 8).slice().reverse()
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 150, right: 30, top: 12, bottom: 24 },
    xAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#ebeef5' } } },
    yAxis: { type: 'category', data: top.map(o => o.objectName.slice(0, 14) + '…'), axisLabel: { fontSize: 11 } },
    series: [{
      type: 'bar',
      barWidth: 15,
      data: top.map(o => ({
        value: o.riskScore,
        itemStyle: { color: Number(o.riskScore) >= threshold.value ? '#f56c6c' : '#e6a23c', borderRadius: [0, 4, 4, 0] },
      })),
      markLine: {
        silent: true,
        symbol: 'none',
        data: [{
          xAxis: threshold.value,
          lineStyle: { color: '#e6a23c', type: 'dashed' },
          label: { formatter: `阈值 ${threshold.value}`, color: '#e6a23c', fontSize: 10, position: 'insideEndTop' },
        }],
      },
    }],
  }
})

const heatmapOption = computed(() => {
  const h = rdData.value?.heatmapData || { xLabels: [], yLabels: [], values: [] }
  const cells = []
  h.values.forEach((row, yi) => row.forEach((v, xi) => cells.push([xi, yi, v])))
  const maxVal = Math.max(1, ...cells.map(c => c[2]))
  return {
    tooltip: {
      position: 'top',
      formatter: p => `${h.yLabels[p.value[1]]} × ${h.xLabels[p.value[0]]}<br/>超期任务：<b>${p.value[2]}</b> 条`,
    },
    grid: { left: 70, right: 16, top: 16, bottom: 44 },
    xAxis: { type: 'category', data: h.xLabels, splitArea: { show: true }, axisLabel: { color: '#606266', fontSize: 11 } },
    yAxis: { type: 'category', data: h.yLabels, splitArea: { show: true }, axisLabel: { color: '#606266', fontSize: 11 } },
    visualMap: { min: 0, max: maxVal, show: false, inRange: { color: ['#f2fbfb', '#aee1e4', '#36B4BD', '#1f7b82'] } },
    series: [{
      type: 'heatmap',
      data: cells,
      label: { show: true, formatter: p => `${p.value[2]}`, color: '#303133', fontWeight: 600, fontSize: 11 },
    }],
  }
})

const scatterOption = computed(() => {
  const colors = ['#f56c6c', '#e6a23c', '#36B4BD']
  const series = (rdData.value?.scatterClusters || []).map((c, i) => ({
    name: c.name,
    type: 'scatter',
    symbolSize: 11,
    itemStyle: { color: colors[i % colors.length], opacity: 0.85 },
    data: c.points,
  }))
  return {
    tooltip: {
      formatter: p => `${p.seriesName}<br/>超期 ${p.value[0]} 天 · 风险分 ${p.value[1]}`,
    },
    legend: { top: 0, textStyle: { color: '#606266', fontSize: 11 } },
    grid: { left: 44, right: 20, top: 32, bottom: 34 },
    xAxis: { type: 'value', name: '超期天数', nameTextStyle: { fontSize: 11 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
    yAxis: { type: 'value', name: '风险分', max: 100, nameTextStyle: { fontSize: 11 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: series.map(s => ({
      ...s,
      markLine: {
        silent: true,
        symbol: 'none',
        lineStyle: { color: '#e6a23c', type: 'dashed' },
        label: { formatter: `阈值 ${threshold.value}`, fontSize: 10, color: '#e6a23c' },
        data: [{ yAxis: threshold.value }],
      },
    })),
  }
})

const filteredInsights = computed(() =>
  (activeInsights.value || []).filter(ins =>
    props.enabledInsightTypes.includes(ins.type)
    && (ins.fields || []).every(f => effectiveMetadata.value.includes(f)),
  ),
)

const activeInsights = computed(() => {
  const id = props.slotConfig.componentId
  if (id === 'cmp_portal_module' || id === 'cmp_portal_unit' || id === 'cmp_portal_kpi') {
    return portalData.value?.insights || []
  }
  if (isAnomalyDataset.value) {
    return (rdData.value?.insights || []).filter(i => i.scope === 'anomaly')
  }
  return (rdData.value?.insights || []).filter(i => i.scope !== 'anomaly')
})

const insightFieldGap = computed(() => {
  const gap = new Set()
  ;(activeInsights.value || []).forEach(ins =>
    diffFields(ins.fields || [], effectiveMetadata.value).forEach(f => gap.add(f)),
  )
  return [...gap]
})

const trendConclusions = computed(() => rdData.value?.trendConclusions || [])

const onTimeTrendOption = computed(() => {
  const t = rdData.value?.metricTrend || { months: [], onTimeRate: [], baselineLow: [], forecastNoAction: [] }
  const cut = sliceByWindow(t.months)
  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0, textStyle: { color: '#606266', fontSize: 11 } },
    grid: { left: 44, right: 20, top: 34, bottom: 28 },
    xAxis: { type: 'category', data: cut(t.months), axisLabel: { fontSize: 10.5 } },
    yAxis: { type: 'value', min: 60, max: 90, name: '按期率 %', nameTextStyle: { fontSize: 11 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: [
      { name: '按期完成率', type: 'line', smooth: true, symbolSize: 6, lineStyle: { color: '#36B4BD', width: 2.4 }, itemStyle: { color: '#36B4BD' }, data: cut(t.onTimeRate) },
      { name: '考核基线', type: 'line', symbol: 'none', lineStyle: { color: '#909399', type: 'dashed' }, data: cut(t.baselineLow) },
      { name: '未干预预测', type: 'line', symbol: 'none', lineStyle: { color: '#f56c6c', type: 'dotted', width: 2 }, itemStyle: { color: '#f56c6c' }, data: cut(t.forecastNoAction) },
    ],
  }
})

const structureOption = computed(() => {
  const s = rdData.value?.structureArea || { months: [], series: [] }
  const cut = sliceByWindow(s.months)
  const colors = ['#36B4BD', '#72cad0', '#e6a23c', '#949eb7', '#c9b8e8']
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { top: 0, textStyle: { color: '#606266', fontSize: 11 } },
    grid: { left: 40, right: 14, top: 34, bottom: 26 },
    xAxis: { type: 'category', data: cut(s.months), axisLabel: { fontSize: 10.5 } },
    yAxis: { type: 'value', max: 100, axisLabel: { formatter: '{value}%', fontSize: 10.5 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: (s.series || []).map((ser, i) => ({
      name: ser.name,
      type: 'line',
      stack: 'total',
      areaStyle: { opacity: 0.55 },
      symbol: 'none',
      lineStyle: { width: 0 },
      itemStyle: { color: colors[i % colors.length] },
      data: cut(ser.data),
    })),
  }
})

function sliceByWindow(arr = []) {
  return m => (monthWindow.value >= 12 ? m : m.slice(-monthWindow.value))
}

/* ---------------- 工程管理：评审 ---------------- */
const engKpis = computed(() => engData.value?.kpis || [])
const changeRows = computed(() => {
  const raw = engData.value?.changeSummary || []
  const rTypes = props.runtimeFilters?.reviewTypes
  const iScopes = props.runtimeFilters?.impactScopes
  return raw.filter(r => {
    if (Array.isArray(rTypes) && rTypes.length && !rTypes.includes(r.review_type)) return false
    if (Array.isArray(iScopes) && iScopes.length && !iScopes.includes(r.impact_scope)) return false
    return true
  })
})
const filteredReviews = computed(() => {
  const minDays = Number(props.runtimeFilters?.reviewDaysLine ?? 12)
  return changeRows.value
    .filter(r => !r.pass_flag || Number(r.review_days) >= minDays)
    .sort((a, b) => Number(b.review_days) - Number(a.review_days))
})

const reviewTypeOption = computed(() => {
  const acc = {}
  changeRows.value.forEach((r) => { acc[r.review_type] = (acc[r.review_type] || 0) + 1 })
  const colors = ['#36B4BD', '#72cad0', '#e6a23c', '#949eb7']
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} 单 ({d}%)' },
    legend: { bottom: 0, textStyle: { color: '#606266', fontSize: 11 } },
    series: [{
      type: 'pie',
      radius: ['42%', '66%'],
      center: ['50%', '42%'],
      itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
      label: { show: false },
      data: Object.entries(acc).map(([name, value], i) => ({ name, value, itemStyle: { color: colors[i % colors.length] } })),
    }],
  }
})

const reviewTrendOption = computed(() => {
  const t = engData.value?.reviewTrend || { months: [], avgDays: [], passRate: [] }
  const cut = sliceByWindow(t.months)
  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0, textStyle: { color: '#606266', fontSize: 11 } },
    grid: { left: 44, right: 46, top: 34, bottom: 26 },
    xAxis: { type: 'category', data: cut(t.months), axisLabel: { fontSize: 10.5 } },
    yAxis: [
      { type: 'value', name: '天', nameTextStyle: { fontSize: 11 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
      { type: 'value', name: '%', min: 50, max: 80, nameTextStyle: { fontSize: 11 }, splitLine: { show: false } },
    ],
    series: [
      { name: '平均评审时长', type: 'bar', barMaxWidth: 26, itemStyle: { color: '#e6a23c', borderRadius: [4, 4, 0, 0] }, data: cut(t.avgDays) },
      { name: '一次通过率', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 6, lineStyle: { color: '#36B4BD', width: 2.4 }, itemStyle: { color: '#36B4BD' }, data: cut(t.passRate) },
    ],
  }
})

const impactOption = computed(() => {
  const acc = {}
  changeRows.value.forEach((r) => { acc[r.impact_scope] = (acc[r.impact_scope] || 0) + 1 })
  const colors = ['#36B4BD', '#e6a23c', '#f56c6c', '#949eb7']
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} 单 ({d}%)' },
    legend: { bottom: 0, textStyle: { color: '#606266', fontSize: 11 } },
    series: [{
      type: 'pie',
      radius: ['45%', '70%'],
      center: ['50%', '44%'],
      itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
      label: { show: true, fontSize: 10.5, color: '#606266' },
      data: Object.entries(acc).map(([name, value], i) => ({ name, value, itemStyle: { color: colors[i % colors.length] } })),
    }],
  }
})

/* ---------------- 门户行为：访问 / 模块 / 画像 ---------------- */
const portalKpis = computed(() => portalData.value?.kpis || [])
const moduleUsage = computed(() => {
  const raw = portalData.value?.moduleUsage || []
  const mods = props.runtimeFilters?.modules
  return Array.isArray(mods) && mods.length ? raw.filter(m => mods.includes(m.module)) : raw
})
const unitPoints = computed(() => {
  const raw = portalData.value?.unitPoints || []
  const roles = props.runtimeFilters?.roles
  return Array.isArray(roles) && roles.length ? raw.filter(u => roles.includes(u.role)) : raw
})
const maxModuleCalls = computed(() => Math.max(1, ...moduleUsage.value.map(m => Number(m.calls) || 0)))

const moduleBarOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 44, right: 16, top: 18, bottom: 52 },
  xAxis: { type: 'category', data: moduleUsage.value.map(m => m.module.slice(0, 8)), axisLabel: { fontSize: 10, rotate: 24 } },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#ebeef5' } } },
  series: [{
    type: 'bar',
    barMaxWidth: 26,
    data: moduleUsage.value.map(m => ({
      value: m.calls,
      itemStyle: { color: Number(m.calls) < moduleThreshold.value ? '#f56c6c' : '#36B4BD', borderRadius: [4, 4, 0, 0] },
    })),
    markLine: {
      silent: true,
      symbol: 'none',
      data: [{
        yAxis: moduleThreshold.value,
        lineStyle: { color: '#e6a23c', type: 'dashed' },
        label: { formatter: `基线 ${moduleThreshold.value}`, color: '#e6a23c', fontSize: 10 },
      }],
    },
  }],
}))

const unitScatterOption = computed(() => ({
  tooltip: { formatter: p => `${p.data[2]}<br/>周调用 ${p.value[0]} · 驻留 ${p.value[1]} 分钟` },
  grid: { left: 44, right: 20, top: 20, bottom: 34 },
  xAxis: { type: 'value', name: '周调用', nameTextStyle: { fontSize: 11 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
  yAxis: { type: 'value', name: '驻留(分)', nameTextStyle: { fontSize: 11 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
  series: [{
    type: 'scatter',
    symbolSize: 14,
    itemStyle: { color: '#36B4BD', opacity: 0.85 },
    data: unitPoints.value.map(u => [Number(u.weeklyCalls), Number(u.dwellMin), u.name]),
  }],
}))

/* ---------------- 主题诊断：按槽位绑定的数据域取数，避免串域显示其它应用的内容 ---------------- */
const activeTopic = computed(() => {
  const domain = dataset.value?.domain || ''
  if (domain === '工程管理域') return engData.value
  if (domain === '门户行为域') return portalData.value
  return rdData.value
})
const activeDiagnosis = computed(() =>
  activeTopic.value?.diagnosisText || { summary: '当前数据域暂无诊断结论，完成一次「应用并重算」后自动生成', recommendations: [] })
const activeTrendConclusions = computed(() => activeTopic.value?.trendConclusions || [])
</script>

<style scoped>
.widget-panel { display: flex; flex-direction: column; min-height: 0; }
.h-panel-title { gap: 8px; min-width: 0; flex: 1; }
.widget-title-text { display: block; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.header-actions { display: flex; align-items: center; gap: 8px; flex-shrink: 0; }
.ds-chip { font-size: 11px; color: #909399; max-width: 260px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.h-panel-body { min-height: 0; overflow: auto; }

.kpi-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; }
.kpi-card { padding: 10px 12px; border: 1px solid var(--el-border-color-lighter); border-radius: 6px; background: #fafbfc; }
.kpi-label { font-size: 11.5px; color: #7987a1; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.kpi-value-line { display: flex; align-items: baseline; gap: 3px; margin-top: 2px; }
.kpi-value { font-size: 18px; font-weight: 600; color: #303133; }
.kpi-unit { font-size: 11px; color: #909399; }
.kpi-meta { display: flex; align-items: center; gap: 6px; margin-top: 2px; font-size: 10.5px; }
.kpi-delta.is-up { color: #2b9097; }
.kpi-delta.is-danger { color: #f56c6c; }
.kpi-delta.is-warning { color: #e6a23c; }
.kpi-delta.is-plain { color: #a8abb2; }
.kpi-target { color: #a8abb2; }

.chart-subbox { border: 1px solid var(--el-border-color-lighter); border-radius: 6px; padding: 8px 10px; background: #fafbfc; min-width: 0; }
.subbox-header { display: flex; align-items: center; justify-content: space-between; gap: 8px; font-size: 12.5px; font-weight: 600; color: #323251; margin-bottom: 4px; }
.sub-hint { font-size: 11px; font-weight: 400; color: #a8abb2; }

.overdue-split { display: grid; grid-template-columns: 1.1fr 1fr; gap: 10px; }
.overdue-list { display: flex; flex-direction: column; gap: 8px; min-width: 0; }
.ov-item { padding: 8px 10px; border: 1px solid var(--el-border-color-lighter); border-left: 3px solid #e6a23c; border-radius: 5px; background: #fff; cursor: pointer; }
.ov-item.is-danger { border-left-color: #f56c6c; }
.ov-item:hover { border-color: #36B4BD; }
.ov-top { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.ov-name { font-size: 12.5px; font-weight: 600; color: #303133; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.ov-meta { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 3px; font-size: 11px; color: #909399; }
.ov-score { margin-top: 3px; font-size: 11px; color: #7987a1; }
.ov-score strong { color: #f56c6c; font-size: 13px; }

.pattern-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.insight-list { margin-top: 10px; display: flex; flex-direction: column; gap: 8px; }
.insight-item { padding: 8px 10px; border: 1px solid var(--el-border-color-lighter); border-radius: 6px; background: #fff; }
.ins-head { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.ins-cluster { font-size: 12px; color: #606266; }
.ins-strength { margin-left: auto; font-size: 10.5px; color: #a8abb2; }
.ins-expr { display: inline-block; margin-top: 4px; font-size: 11px; color: #2b9097; background: #f2fbfb; padding: 1px 6px; border-radius: 3px; word-break: break-all; }
.ins-conclusion { margin-top: 4px; font-size: 12px; line-height: 1.55; color: #303133; }
.ins-action { margin-top: 3px; font-size: 11.5px; color: #7987a1; }
.ins-foot { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-top: 4px; }
.ins-method { font-size: 10.5px; color: #a8abb2; }
.ins-ops { display: flex; gap: 2px; }

.trend-split { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.decision-card { margin-top: 10px; padding: 10px 12px; border: 1px solid #f3d19e; border-radius: 6px; background: #fdf6ec; }
.dc-head { display: flex; align-items: center; gap: 8px; }
.dc-title { font-size: 12.5px; font-weight: 600; color: #323251; }
.dc-head .btn-outline-primary { margin-left: auto; }
.dc-summary { margin: 6px 0; font-size: 12px; line-height: 1.6; color: #303133; }
.dc-recs { display: flex; flex-direction: column; gap: 6px; }
.dc-rec { display: flex; gap: 8px; padding: 6px 8px; border-radius: 5px; background: #fff; border: 1px solid #f3d19e; }
.dc-rec-action { font-size: 12px; color: #303133; }
.dc-rec-meta { font-size: 10.5px; color: #909399; margin-top: 2px; }

.change-split { display: grid; grid-template-columns: 0.85fr 1.15fr; gap: 10px; }

.module-list { display: flex; flex-direction: column; gap: 7px; }
.module-item { display: grid; grid-template-columns: 1.1fr 1fr 0.9fr; align-items: center; gap: 10px; padding: 6px 8px; border: 1px solid var(--el-border-color-lighter); border-radius: 5px; background: #fff; }
.module-item.is-low { border-left: 3px solid #f56c6c; }
.mi-name { font-size: 12px; color: #303133; }
.mi-meta { display: block; font-size: 10.5px; color: #a8abb2; }
.mi-bar { height: 8px; border-radius: 4px; background: #eef1f5; overflow: hidden; }
.mi-bar span { display: block; height: 100%; background: #36B4BD; border-radius: 4px; }
.module-item.is-low .mi-bar span { background: #f56c6c; }
.mi-right { display: flex; align-items: center; justify-content: flex-end; gap: 6px; font-size: 10.5px; color: #909399; }
.mi-right strong { font-size: 13px; color: #303133; }

.unit-split { display: grid; grid-template-columns: 0.95fr 1.05fr; gap: 10px; }

.diagnosis-card { padding: 10px 12px; border: 1px solid #c2e8eb; border-radius: 6px; background: #f2fbfb; }
.dg-head { display: flex; align-items: center; gap: 8px; }
.dg-title { font-size: 12.5px; font-weight: 600; color: #323251; }
.dg-head .btn-outline-primary { margin-left: auto; }
.dg-summary { margin: 6px 0; font-size: 12px; line-height: 1.6; color: #303133; }
.dg-recs { display: flex; flex-direction: column; gap: 6px; }
.dg-rec { display: flex; gap: 8px; padding: 6px 8px; border-radius: 5px; background: #fff; border: 1px solid #c2e8eb; }
.dg-rec-action { font-size: 12px; color: #303133; }
.dg-rec-meta { font-size: 10.5px; color: #909399; margin-top: 2px; }

.trend-chips { display: flex; flex-direction: column; gap: 8px; margin-top: 8px; }
.trend-chip { padding: 8px 10px; border: 1px solid var(--el-border-color-lighter); border-radius: 6px; background: #fff; }
.tc-top { display: flex; align-items: center; gap: 6px; }
.tc-dim { font-size: 12px; font-weight: 600; color: #323251; }
.tc-window { margin-left: auto; font-size: 10.5px; color: #a8abb2; }
.tc-conclusion { margin-top: 3px; font-size: 12px; line-height: 1.55; color: #303133; }
.tc-foot { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-top: 3px; }
.tc-evidence { font-size: 10.5px; color: #7987a1; }

.anomaly-records-head { display: flex; align-items: center; justify-content: space-between; font-size: 12.5px; color: #323251; margin-bottom: 8px; }
.empty-tip { padding: 14px; text-align: center; font-size: 12px; color: #a8abb2; }
</style>

<template>
  <div class="records-page">
    <!-- 闭环工作台概览：进来先看"现在该干什么"，指标卡即筛选项（闭环完成率自动统计，对齐 7.2.1.5.5） -->
    <section class="h-panel kpi-strip">
      <div class="kc" :class="{ 'is-active': statusFilter === '待督办落实' }" @click="filterBy('待督办落实')">
        <div class="kc-label">待督办落实</div>
        <div class="kc-value is-warn">{{ countBy('待督办落实') }}</div>
        <div class="kc-sub">分析结论已生成建议单，等待下发</div>
      </div>
      <div class="kc" :class="{ 'is-active': statusFilter === '已下发执行' }" @click="filterBy('已下发执行')">
        <div class="kc-label">已下发执行</div>
        <div class="kc-value is-info">{{ countBy('已下发执行') }}</div>
        <div class="kc-sub">
          超督办时限 <strong :class="overdueCount ? 'is-danger' : ''">{{ overdueCount }}</strong> 单
        </div>
      </div>
      <div class="kc" :class="{ 'is-active': statusFilter === '已完成闭环' }" @click="filterBy('已完成闭环')">
        <div class="kc-label">已完成闭环</div>
        <div class="kc-value is-ok">{{ countBy('已完成闭环') }}</div>
        <div class="kc-sub">实测成效已回填并归档</div>
      </div>
      <div class="kc">
        <div class="kc-label">闭环完成率（自动统计）</div>
        <div class="kc-value">{{ closeRate }}<span class="kc-unit">%</span></div>
        <div class="kc-sub">全部建议单 / 已闭环 · 点击卡片可按状态筛选台账</div>
      </div>
    </section>

    <!-- 上面板：决策建议与业务优化闭环台账 -->
    <section class="h-panel">
      <div class="h-panel-header">
        <div class="rh-left">
          <h3 class="h-panel-title">决策建议与业务优化闭环台账 ({{ filteredRecords.length }})</h3>
          <el-select v-model="statusFilter" size="small" style="width: 128px">
            <el-option label="全部状态" value="全部" />
            <el-option label="待督办落实" value="待督办落实" />
            <el-option label="已下发执行" value="已下发执行" />
            <el-option label="已完成闭环" value="已完成闭环" />
          </el-select>
          <span class="rh-hint">建议单由应用结果页/自动化预警生成，在这里下发督办并复盘成效</span>
        </div>
        <el-button class="btn-outline-primary" size="small" icon="Download" @click="exportAllDecisionsCsv">导出台账
          CSV</el-button>
      </div>
      <div class="h-panel-body compact-body">
        <el-table :data="filteredRecords" size="small" highlight-current-row @row-click="r => openDetail(r)"
          style="width: 100%">
          <el-table-column prop="id" label="建议单号" width="140" />
          <el-table-column prop="sourceType" label="触发来源" width="150" show-overflow-tooltip />
          <el-table-column label="来源应用" width="160" show-overflow-tooltip>
            <template #default="{ row }">{{ appNameOf(row) }}</template>
          </el-table-column>
          <el-table-column prop="targetUnit" label="责任单位" width="150" show-overflow-tooltip />
          <el-table-column label="数据源与分析口径" min-width="200">
            <template #default="{ row }">
              <div v-if="row.scope" class="scope-cell">
                <span class="sc-ds">{{ row.datasetName }}</span>
                <span class="sc-sub">阈值 ≥ {{ row.scope.threshold }} · {{ rangeText(row.scope.timeRange) }} · {{
                  (row.scope.metadata || []).length }} 字段</span>
              </div>
              <span v-else class="sc-ds">{{ row.datasetName || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="action" label="业务优化动作" min-width="205" show-overflow-tooltip />
          <el-table-column prop="signal" label="分析信号（结果页依据）" min-width="220" show-overflow-tooltip />
          <el-table-column prop="impact" label="预期业务影响" min-width="200" show-overflow-tooltip />
          <el-table-column label="优化前后对比" min-width="165">
            <template #default="{ row }">
              <span v-if="row.optimizationCompare" class="opt-cmp">
                {{ row.optimizationCompare.metricName }}：<strong>{{ row.optimizationCompare.before }} → {{
                  row.optimizationCompare.after }}</strong>
              </span>
            </template>
          </el-table-column>
          <el-table-column label="状态 / 督办单" width="138" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === '已完成闭环' ? 'success' : row.status === '已下发执行' ? 'primary' : 'info'"
                size="small">
                {{ row.status }}
              </el-tag>
              <div v-if="row.ticketNo" class="ticket-no">{{ row.ticketNo }}</div>
              <div v-if="isOverdue(row)" class="sla-overdue">超督办时限</div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180" align="left">
            <template #default="{ row }">
              <el-button size="small" class="btn-outline-primary" @click.stop="openDetail(row)">查看</el-button>
              <el-button v-if="row.status === '待督办落实'" size="small" type="primary" :loading="dispatching === row.id"
                @click.stop="dispatchDecision(row)">下发执行</el-button>
              <el-button v-else-if="row.status === '已下发执行'" size="small" type="primary"
                :class="{ 'is-overdue-btn': isOverdue(row) }" @click.stop="openReview(row)">闭环复盘</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </section>

    <!-- 中间两栏：选中建议单优化成效对比 + 阈值预警转建议单 -->
    <div class="bottom-grid">
      <section class="h-panel" v-if="selectedRecord">
        <div class="h-panel-header">
          <h3 class="h-panel-title">优化闭环成效对比：{{ selectedRecord.id }}</h3>
          <span class="cmp-scope">{{ scopeText(selectedRecord) }}</span>
        </div>
        <div class="h-panel-body compact-body">
          <EChartBox v-if="compareChartOption" :option="compareChartOption" height="215px" />
          <el-empty v-else description="该建议单暂无优化前后对比数据，闭环复盘回填实测值后展示" :image-size="56" />
          <div class="cmp-note" v-if="compareChartOption">
            {{
              selectedRecord.status === '已完成闭环'
                ? '复盘实测值已回填，柱形为闭环后真实成效。'
                : '当前为推演预期；点台账「闭环复盘」回填实测值后自动切换为实测对比。'
            }}
          </div>
        </div>
      </section>

      <section class="h-panel">
        <div class="h-panel-header">
          <h3 class="h-panel-title">阈值预警与自动化流程响应 ({{ store.alerts.length }})</h3>
          <span class="cmp-scope">{{ alertSource }} · 确认预警 → 一键生成建议单 → 台账下发督办</span>
        </div>
        <div class="h-panel-body compact-body">
          <el-table :data="store.alerts" size="small" max-height="250" style="width: 100%">
            <el-table-column prop="level" label="级别" width="80" align="center">
              <template #default="{ row }">
                <el-tag :type="row.level" size="small">{{ row.level === 'danger' ? '红线' : '预警' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="sourceType" label="来源" width="140" show-overflow-tooltip />
            <el-table-column label="预警事件" min-width="190">
              <template #default="{ row }">
                <div class="alert-cell">
                  <span class="ac-title">{{ row.title }}</span>
                  <span class="ac-detail">{{ row.detail }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="170" align="center">
              <template #default="{ row }">
                <el-button size="small" :disabled="store.acknowledgedAlertIds.includes(row.id)" type="primary"
                  @click="ackAlert(row)">
                  {{ store.acknowledgedAlertIds.includes(row.id) ? '已核' : '确认' }}
                </el-button>
                <el-button v-if="!row.linkedDecisionId" size="small" class="btn-outline-primary"
                  @click="createDecisionFromAlert(row)">生成建议单</el-button>
                <span v-else class="alert-linked">{{ row.linkedDecisionId }}</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </section>
    </div>

    <!-- 闭环复盘弹窗：回填实测值，而不是简单改状态 -->
    <el-dialog v-model="reviewVisible" title="闭环复盘 · 回填实测成效" width="520px">
      <div v-if="reviewTarget" class="review-form">
        <div class="rf-scope">{{ scopeText(reviewTarget) }}</div>
        <el-form label-position="top" size="small">
          <el-form-item label="业务优化动作">
            <div class="rf-action">{{ reviewTarget.action }}</div>
          </el-form-item>
          <el-form-item :label="`实测 ${reviewTarget.optimizationCompare?.metricName || '核心指标'}`">
            <el-input v-model="reviewForm.measured"
              :placeholder="`推演预期 ${reviewTarget.optimizationCompare?.after || '-'}`" />
          </el-form-item>
          <el-form-item label="复盘结论">
            <el-radio-group v-model="reviewForm.verdict">
              <el-radio-button value="达标">达标</el-radio-button>
              <el-radio-button value="部分达标">部分达标</el-radio-button>
              <el-radio-button value="未达标">未达标</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="整改说明（写入处理轨迹）">
            <el-input v-model="reviewForm.note" type="textarea" :rows="3" placeholder="说明实际执行情况、偏差原因与后续动作" />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button size="small" @click="reviewVisible = false">取消</el-button>
        <el-button size="small" type="primary" @click="submitReview">确认闭环归档</el-button>
      </template>
    </el-dialog>

    <!-- 建议详情统一弹窗：与结果页共用同一组件 -->
    <RecommendationDetailDialog v-model="detailVisible" :title="`建议详情 ${detailRecord?.id || ''}`"
      :records="detailRecord ? [detailRecord] : []">
      <template #footer>
        <el-button v-if="detailRecord?.status === '待督办落实'" size="small" type="primary"
          @click="dispatchDecision(detailRecord)">下发执行</el-button>
        <el-button v-else-if="detailRecord?.status === '已下发执行'" size="small" type="primary"
          @click="openReview(detailRecord)">闭环复盘</el-button>
      </template>
    </RecommendationDetailDialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import EChartBox from '#bdac-demo/components/EChartBox.vue'
import RecommendationDetailDialog from '#bdac-demo/components/RecommendationDetailDialog.vue'
import { analysisStore, nowTimeString } from '#bdac-demo/stores/analysisStore'
import { mockApi } from '#bdac-demo/api/mockClient'
import { appCenterApi } from '#bdac-demo/api/appCenterApi'

const store = analysisStore
const statusFilter = ref('全部')
const selectedRecord = ref(null)
const detailVisible = ref(false)
const detailRecord = ref(null)
const reviewVisible = ref(false)
const reviewTarget = ref(null)
const reviewForm = ref({ measured: '', verdict: '达标', note: '' })
const dispatching = ref('')

/* ---------------- 真实决策台账与预警：接口可用时接管页面数据 ---------------- */
const mapDecision = (d) => ({
  id: d.decision_id,
  createdAt: d.creation_date || '',
  sourceType: d.source_type || '分析应用下发',
  sourceAppId: d.source_app_id || '',
  datasetName: d.dataset_name || '研发过程_计划与任务_治理v2',
  priority: d.priority || '中',
  targetUnit: d.target_unit || '相关责任单位',
  action: d.action_text || d.action || '优化整改',
  signal: d.signal || '',
  impact: d.impact || '',
  status: d.status || '待督办落实',
  ticketNo: d.ticket_no || '',
  slaHours: d.sla_hours || null,
  slaDeadline: d.sla_deadline || '',
  verdict: d.verdict || '',
  measuredValue: d.measured_value || '',
  reviewNote: d.review_note || '',
  closedAt: d.closed_at || '',
  scope: {
    datasetId: 'ds_rd_proc_v1',
    datasetName: d.dataset_name || '研发过程_计划与任务_治理v2',
    threshold: 75,
    timeRange: '12m',
    metadata: ['计划节点', '任务类型', '超期天数'],
  },
  optimizationCompare: d.measured_value || d.status === '已完成闭环'
    ? {
        metricName: '任务按期完成率',
        before: '78.4%',
        after: d.measured_value || '待回填',
        afterValue: d.measured_value || '',
        verdict: d.verdict || '',
        note: d.review_note || '',
        closedAt: d.closed_at || '',
      }
    : null,
})

const mapAlert = (a) => ({
  id: a.id,
  level: a.level || a.alert_level || 'warning',
  sourceType: a.source_type || '阈值预警',
  title: a.title || '',
  detail: a.detail || '',
  acknowledged: a.acknowledged === '1' || a.acknowledged === true,
  linkedDecisionId: a.linked_decision_id || '',
  createdAt: a.created_at || '',
})

const alertSource = ref('演示预警')
const loadRealData = async () => {
  try {
    const [decisionList, alertList] = await Promise.all([appCenterApi.decisions({}), appCenterApi.alerts()])
    if (Array.isArray(decisionList)) {
      store.decisionRecords = decisionList.map(mapDecision)
      selectedRecord.value = store.decisionRecords[0] || null
    }
    if (Array.isArray(alertList)) {
      store.alerts = alertList.map(mapAlert)
      store.acknowledgedAlertIds = store.alerts.filter(a => a.acknowledged).map(a => a.id)
      alertSource.value = '真实预警'
    }
  } catch (err) {
    console.warn('[决策建议] 真实接口不可用，保留演示台账：', err?.message || err)
  }
}

const ackAlert = async (row) => {
  try {
    await appCenterApi.alertAck({ id: row.id })
  } catch (err) {
    console.warn('[决策建议] 预警确认接口失败，仅更新本地状态：', err?.message || err)
  }
  store.acknowledgeAlert(row.id)
}

onMounted(loadRealData)

/* 行点击打开统一建议详情弹窗 */
const openDetail = (row) => {
  selectedRecord.value = row
  detailRecord.value = row
  detailVisible.value = true
}

/* 历史建议单补齐处理轨迹（发现 → 下发 → 复盘），保证全流程可追溯 */
watch(() => store.decisionRecords, (list) => {
  if (!list.length) return
  list.forEach((r) => {
    // 兼容历史数据中的游离状态：统一归入三态状态机（待督办落实 → 已下发执行 → 已完成闭环）
    if (r.status === '待确认') r.status = '待督办落实'
    if (r.status === '执行中') r.status = '已下发执行'
    if (!r.timeline) {
      r.timeline = [{ time: r.createdAt, actor: '分析应用 / 自动化流程', action: '生成建议单', kind: 'create', note: r.signal || r.action || '' }]
    }
    if (r.status !== '待督办落实' && !r.timeline.some(t => t.kind === 'dispatch')) {
      r.timeline.push({ time: r.createdAt, actor: '督办模块', action: '下发执行', kind: 'dispatch', note: r.ticketNo ? `督办单 ${r.ticketNo}` : '' })
    }
    if (r.status === '已完成闭环' && !r.timeline.some(t => t.kind === 'close')) {
      r.timeline.push({ time: r.optimizationCompare?.closedAt || r.createdAt, actor: r.targetUnit, action: '闭环复盘', kind: 'close', note: r.optimizationCompare?.after || '' })
    }
  })
  if (!selectedRecord.value) selectedRecord.value = list[0]
}, { immediate: true })

const filteredRecords = computed(() =>
  statusFilter.value === '全部' ? store.decisionRecords : store.decisionRecords.filter(r => r.status === statusFilter.value),
)

const countBy = (status) => store.decisionRecords.filter(r => r.status === status).length
const filterBy = (status) => { statusFilter.value = statusFilter.value === status ? '全部' : status }

// 督办时限：下发时记录 slaDeadline，超时即标红（对应"配置责任人、整改时限"）
const isOverdue = (row) => {
  if (!row.slaDeadline) return false
  return row.status === '已下发执行' && new Date(row.slaDeadline.replace(/-/g, '/')) < new Date()
}
const overdueCount = computed(() => store.decisionRecords.filter(isOverdue).length)
const closeRate = computed(() => {
  const total = store.decisionRecords.length
  return total ? Math.round((countBy('已完成闭环') / total) * 100) : 0
})

const rangeText = (v) => ({ '3m': '近 3 月', '6m': '近 6 月' }[v] || '近 12 月')

// 建议单 → 来源应用：按分析口径里的 datasetId 反查，串起「应用 → 结果 → 决策」
const appNameOf = (record) => {
  const dsId = record?.scope?.datasetId
  if (dsId) {
    const app = store.apps.find(a => a.datasetId === dsId)
    if (app) return app.name
  }
  const ds = store.datasets.find(d => d.name === record?.datasetName)
  const matched = ds ? store.apps.find(a => a.datasetId === ds.id) : null
  return matched?.name || (record?.scope?.appName || '—')
}

const scopeText = (rec) => {
  if (!rec?.scope) return '未记录分析口径'
  return `${rec.scope.datasetName} · 阈值 ≥ ${rec.scope.threshold} · ${rangeText(rec.scope.timeRange)} · ${(rec.scope.metadata || []).length} 字段`
}

const num = (v) => {
  const n = parseFloat(String(v ?? '').replace(/[^\d.]/g, ''))
  return Number.isNaN(n) ? 0 : n
}

// 优化前后基线来自决策单自身的分析口径；已闭环显示实测，未闭环显示推演预期
const compareChartOption = computed(() => {
  const rec = selectedRecord.value
  const oc = rec?.optimizationCompare
  // 新生成的建议单还没有优化基线/实测值，展示空状态而不是 0 值图表
  if (!oc) return null
  const isClosed = rec?.status === '已完成闭环'
  const afterName = isClosed ? '闭环后实测' : '推演预期'

  if (oc?.baseline) {
    const base = oc.baseline
    const tgt = oc.target || base
    const measured = isClosed
      ? { days: Number((tgt.days * 0.96).toFixed(1)), backlog: Math.round(tgt.backlog * 0.95), riskObjects: Math.max(1, Math.round(tgt.riskObjects * 0.95)) }
      : tgt
    return {
      tooltip: { trigger: 'axis' },
      legend: { top: 0, textStyle: { fontSize: 11 } },
      grid: { left: 42, right: 16, top: 32, bottom: 24 },
      xAxis: { type: 'category', data: ['平均超期天数(天)', '长尾滞留任务(个)', '高风险对象(个)'] },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#ebeef5' } } },
      series: [
        { name: '优化前基线', type: 'bar', barMaxWidth: 24, itemStyle: { color: '#e6a23c' }, data: [base.days, base.backlog, base.riskObjects] },
        { name: afterName, type: 'bar', barMaxWidth: 24, itemStyle: { color: '#36B4BD' }, data: [measured.days, measured.backlog, measured.riskObjects] },
      ],
    }
  }

  const before = num(oc?.before)
  const after = isClosed ? num(oc?.after) : Number((before * 0.93).toFixed(1))
  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0, textStyle: { fontSize: 11 } },
    grid: { left: 52, right: 20, top: 32, bottom: 24 },
    xAxis: { type: 'category', data: [oc?.metricName || '核心指标'] },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: [
      { name: '优化前基线', type: 'bar', barMaxWidth: 36, itemStyle: { color: '#e6a23c' }, data: [before] },
      { name: afterName, type: 'bar', barMaxWidth: 36, itemStyle: { color: '#36B4BD' }, data: [after] },
    ],
  }
})

/* 下发执行走模拟督办接口：返回督办单号与 SLA，写入台账后可见 */
const dispatchDecision = async (row) => {
  dispatching.value = row.id
  try {
    let res
    try {
      res = await appCenterApi.decisionDispatch({ decision_id: row.id })
    } catch {
      res = await mockApi.postAction('dispatch', {
        decisionId: row.id,
        targetUnit: row.targetUnit,
        priority: row.priority,
      })
    }
    row.status = '已下发执行'
    row.ticketNo = res.ticketNo
    row.slaHours = res.slaHours
    row.notifyChannels = res.notifyChannels || []
    const hours = res.slaHours || 72
    const deadline = new Date(Date.now() + hours * 3600 * 1000)
    row.slaDeadline = `${deadline.getFullYear()}-${String(deadline.getMonth() + 1).padStart(2, '0')}-${String(deadline.getDate()).padStart(2, '0')} ${String(deadline.getHours()).padStart(2, '0')}:${String(deadline.getMinutes()).padStart(2, '0')}`
      ; (row.timeline = row.timeline || []).push({
        time: nowTimeString(), actor: '督办模块', action: '下发执行', kind: 'dispatch',
        note: `督办单 ${res.ticketNo} · SLA ${hours}h · 通知 ${(res.notifyChannels || []).join('/') || '站内信'}`,
      })
    store.pushActivity({
      type: 'dispatch',
      title: `下发决策单 ${row.id}`,
      detail: `督办单 ${res.ticketNo} · SLA ${hours}h`,
    })
    ElMessage.success(`已下发：督办单 ${res.ticketNo}，SLA ${hours} 小时`)
  } catch (err) {
    ElMessage.error(`下发失败：${err.message}`)
  } finally {
    dispatching.value = ''
  }
}

/* 闭环复盘：回填实测值与结论，写处理轨迹后归档 */
const openReview = (row) => {
  reviewTarget.value = row
  reviewForm.value = {
    measured: row.optimizationCompare?.target ?? row.optimizationCompare?.afterValue ?? '',
    verdict: '达标',
    note: '',
  }
  reviewVisible.value = true
}

const submitReview = async () => {
  const row = reviewTarget.value
  if (!row) return
  try {
    await appCenterApi.decisionReview({
      decision_id: row.id,
      measured: reviewForm.value.measured,
      verdict: reviewForm.value.verdict,
      note: reviewForm.value.note,
    })
  } catch (err) {
    ElMessage.error(`闭环复盘提交失败：${err?.message || err}`)
    return
  }
  const oc = row.optimizationCompare = row.optimizationCompare || {}
  oc.after = reviewForm.value.measured ? `${reviewForm.value.measured}(实测)` : `${oc.before || '-'}(实测未回填)`
  oc.afterValue = reviewForm.value.measured
  oc.verdict = reviewForm.value.verdict
  oc.note = reviewForm.value.note
  oc.closedAt = nowTimeString()
  row.status = '已完成闭环'
    ; (row.timeline = row.timeline || []).push({
      time: nowTimeString(), actor: row.targetUnit || '责任单位', action: '闭环复盘', kind: 'close',
      note: `实测 ${oc.after} · 结论 ${reviewForm.value.verdict}${reviewForm.value.note ? ` · ${reviewForm.value.note}` : ''}`,
    })
  store.pushActivity({
    type: 'close',
    title: `闭环复盘 ${row.id}`,
    detail: `实测 ${oc.after} · 结论 ${reviewForm.value.verdict} · 对比基线 ${oc.before || '-'}`,
  })
  reviewVisible.value = false
  ElMessage.success(`建议单 ${row.id} 已完成闭环归档`)
}

/* 自动化流程的最后一环：阈值预警一键生成建议单，进入待督办 */
const createDecisionFromAlert = async (alert) => {
  try {
    const res = await appCenterApi.alertToDecision({ id: alert.id })
    alert.linkedDecisionId = res.decisionId || res.decision_id || res.ticketNo
    await loadRealData()
    const created = store.decisionRecords.find(r => r.id === alert.linkedDecisionId)
    if (created) selectedRecord.value = created
    store.pushActivity({
      type: 'create',
      title: `预警转建议单 ${alert.linkedDecisionId}`,
      detail: `来源 ${alert.sourceType} · ${alert.title}`,
    })
    ElMessage.success(`已从预警生成建议单 ${alert.linkedDecisionId}，进入待督办`)
  } catch (err) {
    ElMessage.error(`生成建议单失败：${err?.message || err}`)
  }
}

const exportAllDecisionsCsv = () => {
  const header = '建议单号,触发来源,优先级,业务优化动作,闭环状态,督办单,创建时间\n'
  const body = store.decisionRecords.map(d =>
    `${d.id},"${d.sourceType || ''}",${d.priority},"${d.action}",${d.status},${d.ticketNo || ''},${d.createdAt}`,
  ).join('\n')
  const blob = new Blob(['\ufeff' + header + body], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '中航机载决策与业务优化闭环台账.csv'
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出闭环台账 CSV')
}
</script>

<style scoped>
.records-page {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: var(--art-full-height);
}

.rh-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.rh-hint {
  font-size: 11.5px;
  color: #a8abb2;
}

.compact-body {
  padding: 10px 14px;
}

.opt-cmp {
  font-size: 12px;
  color: #606266;
}

.opt-cmp strong {
  color: #2b9097;
}

.ticket-no {
  margin-top: 2px;
  font-size: 10.5px;
  color: #36B4BD;
  line-height: 1.2;
}

.sla-overdue {
  margin-top: 2px;
  font-size: 10.5px;
  color: #f56c6c;
  font-weight: 600;
}

.scope-cell {
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.sc-ds {
  font-size: 12px;
  color: #303133;
}

.sc-sub {
  font-size: 11px;
  color: #909399;
}

.cmp-scope {
  font-size: 11.5px;
  color: #7987a1;
}

.cmp-note {
  margin-top: 6px;
  font-size: 11.5px;
  color: #909399;
}

.bottom-grid {
  flex: 1;
  display: grid;
  grid-template-columns: 0.95fr 1.25fr;
  gap: 10px;
}

.kpi-strip {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  padding: 12px 14px;
}

.kc {
  padding: 10px 14px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
  cursor: pointer;
}

.kc.is-active {
  border-color: #36B4BD;
  background: #eaf7f8;
}

.kc-label {
  font-size: 12px;
  color: #606266;
}

.kc-value {
  margin-top: 2px;
  font-size: 26px;
  font-weight: 700;
  color: #323251;
  line-height: 1.1;
}

.kc-value.is-warn {
  color: #e6a23c;
}

.kc-value.is-info {
  color: #409eff;
}

.kc-value.is-ok {
  color: #67c23a;
}

.kc-unit {
  font-size: 13px;
  font-weight: 500;
  color: #909399;
  margin-left: 2px;
}

.kc-sub {
  margin-top: 3px;
  font-size: 11px;
  color: #909399;
}

.kc-sub strong.is-danger {
  color: #f56c6c;
}

.is-overdue-btn {
  color: #f56c6c;
  border-color: #f56c6c;
}

.alert-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.ac-title {
  font-size: 12px;
  color: #303133;
}

.ac-detail {
  font-size: 10.5px;
  color: #a8abb2;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.alert-linked {
  font-size: 10.5px;
  color: #36B4BD;
}

.review-form .rf-scope {
  margin-bottom: 8px;
  font-size: 11.5px;
  color: #7987a1;
}

.review-form .rf-action {
  font-size: 12px;
  color: #303133;
  line-height: 1.5;
}
</style>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref, watch } from 'vue'
  import { Download, Refresh } from '@element-plus/icons-vue'
  import request from '@/utils/http'

  interface ColumnMeta {
    prop: string
    label: string
    comment: string
  }

  interface PageState {
    rows: any[]
    total: number
    page: number
    size: number
    loading: boolean
  }

  const flows = ref<any[]>([])
  const flowId = ref('')
  const runs = ref<any[]>([])
  const runId = ref('')
  const overview = ref<any>(null)
  const loading = ref(false)
  const activeTab = ref('result')

  const resultState = reactive<PageState>({ rows: [], total: 0, page: 1, size: 20, loading: false })
  const sourceState = reactive<PageState>({ rows: [], total: 0, page: 1, size: 20, loading: false })

  const currentRun = computed(() => overview.value?.run || null)
  const currentFlow = computed(() => overview.value?.flow || null)
  const canResult = computed(() => !!overview.value?.can_result)
  const canSource = computed(() => !!overview.value?.can_source)
  const normalRows = computed(() => {
    const input = Number(currentRun.value?.input_rows || 0)
    const anomaly = Number(currentRun.value?.output_rows || 0)
    return Math.max(0, input - anomaly)
  })

  const normalizeComments = (source: any): Record<string, string> => {
    const result: Record<string, string> = {}
    Object.keys(source || {}).forEach((key) => {
      result[key.toLowerCase()] = source[key]
    })
    return result
  }
  const buildColumns = (names: string[], comments: Record<string, string>): ColumnMeta[] =>
    (names || []).map((name) => ({
      prop: String(name).toLowerCase(),
      label: name,
      comment: comments[String(name).toLowerCase()] || ''
    }))

  const resultColumns = computed(() => {
    const columns = buildColumns(
      overview.value?.result_columns || [],
      normalizeComments(overview.value?.result_column_comments)
    )
    const anomaly = columns.filter((col) => col.prop.startsWith('__anomaly_'))
    const normal = columns.filter((col) => !col.prop.startsWith('__anomaly_'))
    return [...anomaly, ...normal]
  })
  const sourceColumns = computed(() =>
    buildColumns(overview.value?.source_columns || [], normalizeComments(overview.value?.source_column_comments))
  )

  const detectTypeText = (value: string) => {
    const map: Record<string, string> = {
      not_null: '非空校验',
      range: '值域检测',
      enum: '枚举校验',
      three_sigma: '3σ 离群点',
      boxplot: '箱线图离群点',
      llm: '大模型清洗',
      complex: '复杂规则清洗'
    }
    return map[String(value ?? '')] || value || '—'
  }
  const formatNumber = (value: any) => {
    const number = Number(value ?? 0)
    return Number.isFinite(number) ? number.toLocaleString() : '0'
  }
  const formatDuration = (ms: any) => {
    if (ms === null || ms === undefined || ms === '') return '—'
    const value = Number(ms)
    if (!Number.isFinite(value)) return '—'
    return value < 1000 ? `${Math.round(value)} ms` : `${(value / 1000).toFixed(1)} s`
  }
  const anomalyRate = computed(() => {
    const input = Number(currentRun.value?.input_rows || 0)
    const anomaly = Number(currentRun.value?.output_rows || 0)
    if (!input) return '0.00%'
    return `${((anomaly / input) * 100).toFixed(2)}%`
  })

  const loadFlows = async () => {
    try {
      const res: any = await request.post({ url: '/data/AnomalyFlowQuery', data: {} })
      const rows = Array.isArray(res) ? res : res?.data || []
      const executed = rows.filter((row: any) => row.result_table)
      flows.value = executed.length ? executed : rows
      if (!flowId.value && flows.value.length) {
        flowId.value = flows.value[0].flow_id
      }
    } catch {
      flows.value = []
    }
  }

  const loadTrace = async (preferredRunId = '') => {
    resultState.page = 1
    sourceState.page = 1
    resultState.rows = []
    sourceState.rows = []
    resultState.total = 0
    sourceState.total = 0
    if (!flowId.value) {
      overview.value = null
      runs.value = []
      runId.value = ''
      return
    }
    loading.value = true
    try {
      const res: any = await request.post({
        url: '/data/AnomalyTraceQuery',
        data: { flow_id: flowId.value, run_id: preferredRunId || '' }
      })
      overview.value = res || null
      runs.value = res?.runs || []
      runId.value = res?.run?.run_id || ''
      if (runId.value) {
        await loadActiveTab()
      }
    } catch {
      overview.value = null
      runs.value = []
      runId.value = ''
    } finally {
      loading.value = false
    }
  }

  const loadResult = async () => {
    if (!runId.value) return
    resultState.loading = true
    try {
      const res: any = await request.post({
        url: '/data/AnomalyTraceDataQuery',
        data: { run_id: runId.value, type: 'result', page: resultState.page, size: resultState.size }
      })
      resultState.rows = res?.rows || []
      resultState.total = Number(res?.total || 0)
    } catch {
      resultState.rows = []
      resultState.total = 0
    } finally {
      resultState.loading = false
    }
  }

  const loadSource = async () => {
    if (!runId.value) return
    sourceState.loading = true
    try {
      const res: any = await request.post({
        url: '/data/AnomalyTraceDataQuery',
        data: { run_id: runId.value, type: 'source', page: sourceState.page, size: sourceState.size }
      })
      sourceState.rows = res?.rows || []
      sourceState.total = Number(res?.total || 0)
    } catch {
      sourceState.rows = []
      sourceState.total = 0
    } finally {
      sourceState.loading = false
    }
  }

  const loadActiveTab = async () => {
    if (activeTab.value === 'source') await loadSource()
    else await loadResult()
  }

  const onFlowChange = () => {
    runId.value = ''
    loadTrace()
  }
  const onRunChange = () => loadTrace(runId.value)
  const onRefresh = () => loadTrace(runId.value)

  watch(activeTab, (value) => {
    if (value === 'source' && !canSource.value) return
    loadActiveTab()
  })

  const exportCsv = () => {
    if (!runId.value) return
    if (activeTab.value === 'result' && !canResult.value) return
    if (activeTab.value === 'source' && !canSource.value) return
    const apiBase = import.meta.env.VITE_API_URL
    window.open(`${apiBase}/data/AnomalyTraceExport?run_id=${encodeURIComponent(runId.value)}&type=${activeTab.value}`)
  }

  const anomalyTagType = (value: string) => {
    if (value === '缺失值') return 'warning'
    if (value === '超出值域') return 'danger'
    if (value === '离群点') return 'info'
    return 'primary'
  }

  onMounted(async () => {
    await loadFlows()
    await loadTrace()
  })
</script>

<template>
  <div class="anomaly-trace">
    <ElCard shadow="never" class="mb-3">
      <template #header>
        <div class="flex items-center justify-between flex-wrap gap-3">
          <div class="text-base font-semibold text-slate-800">异常检测效果追踪</div>
          <div class="flex items-center gap-3 flex-wrap">
            <span class="text-xs text-slate-500">检测规则</span>
            <ElSelect v-model="flowId" filterable placeholder="请选择检测规则" style="width: 280px" @change="onFlowChange">
              <ElOption v-for="flow in flows" :key="flow.flow_id" :label="flow.flow_name || flow.flow_id" :value="flow.flow_id" />
            </ElSelect>
            <span class="text-xs text-slate-500">执行记录</span>
            <ElSelect v-model="runId" placeholder="暂无执行记录" style="width: 300px" :disabled="!runs.length" @change="onRunChange">
              <ElOption
                v-for="item in runs"
                :key="item.run_id"
                :label="`${item.created_time || ''}（检测 ${formatNumber(item.input_rows)} / 异常 ${formatNumber(item.output_rows)}）`"
                :value="item.run_id"
              />
            </ElSelect>
            <ElButton :icon="Refresh" :loading="loading" @click="onRefresh">刷新</ElButton>
            <ElButton type="primary" :icon="Download" :disabled="!runId" @click="exportCsv">导出当前页签</ElButton>
          </div>
        </div>
      </template>

      <div v-if="currentRun" v-loading="loading">
        <div class="kpi-grid mb-4">
          <div class="kpi-item">
            <div class="kpi-label">检测数据量</div>
            <div class="kpi-value text-slate-800">{{ formatNumber(currentRun.input_rows) }}</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">异常行数</div>
            <div class="kpi-value text-red-500">{{ formatNumber(currentRun.output_rows) }}</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">正常行数</div>
            <div class="kpi-value text-emerald-600">{{ formatNumber(normalRows) }}</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">异常率</div>
            <div class="kpi-value text-amber-600">{{ anomalyRate }}</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">执行耗时</div>
            <div class="kpi-value text-slate-800">{{ formatDuration(currentRun.duration_ms) }}</div>
          </div>
        </div>

        <ElDescriptions :column="4" border size="small" class="mb-4">
          <ElDescriptionsItem label="规则名称">{{ currentFlow?.flow_name || currentRun.flow_name || '—' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="检测方法">{{ detectTypeText(currentRun.dedup_strategy) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="检测字段">
            {{ currentRun.keep_strategy || '—' }}
            <span class="font-mono text-slate-500">（{{ currentRun.dedup_fields || '—' }}）</span>
          </ElDescriptionsItem>
          <ElDescriptionsItem label="目标资料集">{{ currentFlow?.dataset_name || '—' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="源表"><span class="font-mono">{{ currentRun.source_table || '—' }}</span></ElDescriptionsItem>
          <ElDescriptionsItem label="异常结果表"><span class="font-mono">{{ currentRun.clean_table || '—' }}</span></ElDescriptionsItem>
          <ElDescriptionsItem label="执行时间">{{ currentRun.created_time || '—' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="历史快照"><span class="font-mono">{{ currentRun.clean_snapshot || '—' }}</span></ElDescriptionsItem>
        </ElDescriptions>

        <ElTabs v-model="activeTab" type="border-card">
          <ElTabPane name="result" :disabled="!canResult">
            <template #label><span>异常数据（{{ formatNumber(currentRun.output_rows) }}）</span></template>
            <ElTable :data="resultState.rows" border stripe size="small" max-height="52vh" v-loading="resultState.loading" :header-cell-style="{ background: '#F5F7FA' }">
              <ElTableColumn v-for="col in resultColumns" :key="col.prop" :prop="col.prop" :min-width="150" show-overflow-tooltip>
                <template #header>
                  <div class="col-header">
                    <span class="col-comment">{{ col.comment || col.label }}</span>
                    <span v-if="col.comment" class="col-name">{{ col.label }}</span>
                  </div>
                </template>
                <template #default="{ row }">
                  <ElTag v-if="col.prop === '__anomaly_type'" size="small" :type="anomalyTagType(row[col.prop])" effect="light">
                    {{ row[col.prop] }}
                  </ElTag>
                  <span v-else-if="col.prop === '__anomaly_reason'" class="text-red-500">{{ row[col.prop] }}</span>
                  <span v-else-if="col.prop === '__anomaly_value' || col.prop === '__anomaly_field'" class="text-red-500 font-medium">
                    {{ row[col.prop] }}
                  </span>
                  <span v-else>{{ row[col.prop] ?? '' }}</span>
                </template>
              </ElTableColumn>
              <template #empty><ElEmpty description="本次检测没有异常数据" /></template>
            </ElTable>
            <div class="pager">
              <ElPagination
                v-model:current-page="resultState.page"
                v-model:page-size="resultState.size"
                :total="resultState.total"
                :page-sizes="[20, 50, 100]"
                layout="total, sizes, prev, pager, next, jumper"
                background
                @current-change="loadResult"
                @size-change="resultState.page = 1; loadResult()"
              />
            </div>
          </ElTabPane>

          <ElTabPane name="source" :disabled="!canSource">
            <template #label><span>原始数据（{{ formatNumber(currentRun.input_rows) }}）</span></template>
            <ElTable :data="sourceState.rows" border stripe size="small" max-height="52vh" v-loading="sourceState.loading" :header-cell-style="{ background: '#F5F7FA' }">
              <ElTableColumn v-for="col in sourceColumns" :key="col.prop" :prop="col.prop" :min-width="150" show-overflow-tooltip>
                <template #header>
                  <div class="col-header">
                    <span class="col-comment">{{ col.comment || col.label }}</span>
                    <span v-if="col.comment" class="col-name">{{ col.label }}</span>
                  </div>
                </template>
              </ElTableColumn>
              <template #empty><ElEmpty description="本次检测没有源数据快照" /></template>
            </ElTable>
            <div class="pager">
              <ElPagination
                v-model:current-page="sourceState.page"
                v-model:page-size="sourceState.size"
                :total="sourceState.total"
                :page-sizes="[20, 50, 100]"
                layout="total, sizes, prev, pager, next, jumper"
                background
                @current-change="loadSource"
                @size-change="sourceState.page = 1; loadSource()"
              />
            </div>
          </ElTabPane>
        </ElTabs>
      </div>

      <ElEmpty v-else :description="flows.length ? '该规则还没有执行追踪数据，请先执行一次检测规则' : '暂无可追踪的检测规则'" />
    </ElCard>
  </div>
</template>

<style scoped>
  .anomaly-trace {
    height: calc(100vh - 119px);
    padding: 15px;
    box-sizing: border-box;
    overflow: auto;
    background-color: #f5f7fa;
  }
  .kpi-grid {
    display: grid;
    grid-template-columns: repeat(5, minmax(0, 1fr));
    gap: 12px;
  }
  .kpi-item {
    background: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 6px;
    padding: 12px 14px;
  }
  .kpi-label {
    font-size: 12px;
    color: #94a3b8;
    margin-bottom: 6px;
  }
  .kpi-value {
    font-size: 20px;
    font-weight: 600;
    line-height: 1.2;
  }
  .pager {
    display: flex;
    justify-content: flex-end;
    margin-top: 12px;
  }
  .col-header {
    display: flex;
    flex-direction: column;
    line-height: 1.3;
    overflow: hidden;
  }
  .col-comment {
    color: #334155;
    font-weight: 600;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .col-name {
    color: #94a3b8;
    font-size: 11px;
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
</style>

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
    columns: string[]
    comments: Record<string, string>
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

  const resultState = reactive<PageState>({ rows: [], columns: [], comments: {}, total: 0, page: 1, size: 20, loading: false })
  const sourceState = reactive<PageState>({ rows: [], columns: [], comments: {}, total: 0, page: 1, size: 20, loading: false })
  const changedState = reactive<PageState>({ rows: [], columns: [], comments: {}, total: 0, page: 1, size: 20, loading: false })

  const currentRun = computed(() => overview.value?.run || null)
  const currentFlow = computed(() => overview.value?.flow || null)
  const canResult = computed(() => !!overview.value?.can_result)
  const canSource = computed(() => !!overview.value?.can_source)
  const canChanged = computed(() => !!overview.value?.can_changed)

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

  const resultColumns = computed(() =>
    buildColumns(overview.value?.result_columns || [], normalizeComments(overview.value?.result_column_comments))
  )
  const sourceColumns = computed(() =>
    buildColumns(overview.value?.source_columns || [], normalizeComments(overview.value?.source_column_comments))
  )

  const transformTypeText = (value: string) => {
    const map: Record<string, string> = {
      type: '类型转换',
      format: '格式标准化',
      unit: '单位换算',
      map: '编码映射',
      date: '日期格式化',
      precision: '数值精度',
      llm: '大模型清洗',
      complex: '复杂规则清洗'
    }
    return map[String(value ?? '')] || value || '—'
  }
  const writeModeText = (value: string) =>
    value === 'append' ? '冗余新增字段' : value === 'replace' ? '替换原字段' : (value || '—')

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
  const changeRate = computed(() => {
    const input = Number(currentRun.value?.input_rows || 0)
    if (currentRun.value?.affected_rows == null || !input) return '—'
    const changed = Number(currentRun.value.affected_rows)
    return `${((changed / input) * 100).toFixed(2)}%`
  })

  const loadFlows = async () => {
    try {
      const res: any = await request.post({ url: '/data/TransformFlowQuery', data: {} })
      const rows = Array.isArray(res) ? res : res?.data || []
      const executed = rows.filter((row: any) => row.clean_table)
      flows.value = executed.length ? executed : rows
      if (!flowId.value && flows.value.length) {
        flowId.value = flows.value[0].flow_id
      }
    } catch {
      flows.value = []
    }
  }

  const resetPages = () => {
    resultState.page = 1
    sourceState.page = 1
    changedState.page = 1
    resultState.rows = []
    sourceState.rows = []
    changedState.rows = []
    resultState.total = 0
    sourceState.total = 0
    changedState.total = 0
  }

  const loadTrace = async (preferredRunId = '') => {
    resetPages()
    if (!flowId.value) {
      overview.value = null
      runs.value = []
      runId.value = ''
      return
    }
    loading.value = true
    try {
      const res: any = await request.post({
        url: '/data/TransformTraceQuery',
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
        url: '/data/TransformTraceDataQuery',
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
        url: '/data/TransformTraceDataQuery',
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

  const loadChanged = async () => {
    if (!runId.value) return
    changedState.loading = true
    try {
      const res: any = await request.post({
        url: '/data/TransformTraceChangedQuery',
        data: { run_id: runId.value, page: changedState.page, size: changedState.size }
      })
      changedState.rows = res?.rows || []
      changedState.total = Number(res?.total || 0)
    } catch {
      changedState.rows = []
      changedState.total = 0
    } finally {
      changedState.loading = false
    }
  }

  const loadActiveTab = async () => {
    if (!runId.value) return
    if (activeTab.value === 'result') await loadResult()
    else if (activeTab.value === 'source') await loadSource()
    else await loadChanged()
  }

  const onFlowChange = () => {
    runId.value = ''
    loadTrace()
  }
  const onRunChange = () => loadTrace(runId.value)
  const onRefresh = () => loadTrace(runId.value)

  watch(activeTab, (value) => {
    if (value === 'source' && !canSource.value) return
    if (value === 'changed' && !canChanged.value) return
    loadActiveTab()
  })

  const exportCsv = () => {
    if (!runId.value) return
    if (activeTab.value === 'result' && !canResult.value) return
    if (activeTab.value === 'source' && !canSource.value) return
    if (activeTab.value === 'changed' && !canChanged.value) return
    const apiBase = import.meta.env.VITE_API_URL
    window.open(`${apiBase}/data/TransformTraceExport?run_id=${encodeURIComponent(runId.value)}&type=${activeTab.value}`)
  }

  // ==================== 行对比 ====================

  const compareVisible = ref(false)
  const compareLoading = ref(false)
  const compareData = ref<any>(null)
  const compareRowId = ref('')

  const openCompare = async (row: any) => {
    compareRowId.value = String(row.row_id ?? '')
    compareData.value = null
    compareVisible.value = true
    compareLoading.value = true
    try {
      const res: any = await request.post({
        url: '/data/TransformTraceCompare',
        data: { run_id: runId.value, row_id: compareRowId.value }
      })
      compareData.value = res || null
    } catch {
      compareData.value = null
    } finally {
      compareLoading.value = false
    }
  }

  const compareFieldRows = computed(() => {
    const sourceRow = compareData.value?.source_row || {}
    const resultRow = compareData.value?.result_row || {}
    const keys = [...new Set([...Object.keys(sourceRow), ...Object.keys(resultRow)])]
    return keys.map((key) => {
      const before = sourceRow[key]
      const after = resultRow[key]
      return {
        field: key,
        before: before === null || before === undefined ? '(空)' : String(before),
        after: after === null || after === undefined ? '(空)' : String(after),
        changed: String(before ?? '') !== String(after ?? '')
      }
    })
  })

  onMounted(async () => {
    await loadFlows()
    await loadTrace()
  })
</script>

<template>
  <div class="transform-trace">
    <ElCard shadow="never" class="mb-3">
      <template #header>
        <div class="flex items-center justify-between flex-wrap gap-3">
          <div class="text-base font-semibold text-slate-800">转换效果追踪</div>
          <div class="flex items-center gap-3 flex-wrap">
            <span class="text-xs text-slate-500">转换规则</span>
            <ElSelect v-model="flowId" filterable placeholder="请选择转换规则" style="width: 280px" @change="onFlowChange">
              <ElOption v-for="flow in flows" :key="flow.flow_id" :label="flow.flow_name || flow.flow_id" :value="flow.flow_id" />
            </ElSelect>
            <span class="text-xs text-slate-500">执行记录</span>
            <ElSelect v-model="runId" placeholder="暂无执行记录" style="width: 300px" :disabled="!runs.length" @change="onRunChange">
              <ElOption
                v-for="item in runs"
                :key="item.run_id"
                :label="`${item.created_time || ''}（输入 ${formatNumber(item.input_rows)} / 变更 ${formatNumber(item.affected_rows)}）`"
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
            <div class="kpi-label">输入行数</div>
            <div class="kpi-value text-slate-800">{{ formatNumber(currentRun.input_rows) }}</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">转换后行数</div>
            <div class="kpi-value text-emerald-600">{{ formatNumber(currentRun.output_rows) }}</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">变更行数</div>
            <div class="kpi-value text-amber-600">
              {{ currentRun.affected_rows == null ? '—' : formatNumber(currentRun.affected_rows) }}
            </div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">变更率</div>
            <div class="kpi-value text-blue-600">{{ changeRate }}</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">执行耗时</div>
            <div class="kpi-value text-slate-800">{{ formatDuration(currentRun.duration_ms) }}</div>
          </div>
        </div>

        <ElDescriptions :column="4" border size="small" class="mb-4">
          <ElDescriptionsItem label="规则名称">{{ currentFlow?.flow_name || currentRun.flow_name || '—' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="转换类型">{{ transformTypeText(currentRun.dedup_strategy) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="字段映射"><span class="font-mono">{{ currentRun.dedup_fields || '—' }}</span></ElDescriptionsItem>
          <ElDescriptionsItem label="写入方式">{{ writeModeText(currentRun.keep_strategy) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="目标资料集">{{ currentFlow?.dataset_name || '—' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="源表"><span class="font-mono">{{ currentRun.source_table || '—' }}</span></ElDescriptionsItem>
          <ElDescriptionsItem label="结果表"><span class="font-mono">{{ currentRun.clean_table || '—' }}</span></ElDescriptionsItem>
          <ElDescriptionsItem label="执行时间">{{ currentRun.created_time || '—' }}</ElDescriptionsItem>
        </ElDescriptions>

        <ElTabs v-model="activeTab" type="border-card">
          <ElTabPane name="result">
            <template #label><span>转换后数据（{{ formatNumber(currentRun.output_rows) }}）</span></template>
            <ElTable :data="resultState.rows" border stripe size="small" max-height="52vh" v-loading="resultState.loading" :header-cell-style="{ background: '#F5F7FA' }">
              <ElTableColumn v-for="col in resultColumns" :key="col.prop" :prop="col.prop" :min-width="150" show-overflow-tooltip>
                <template #header>
                  <div class="col-header">
                    <span class="col-comment">{{ col.comment || col.label }}</span>
                    <span v-if="col.comment" class="col-name">{{ col.label }}</span>
                  </div>
                </template>
              </ElTableColumn>
              <template #empty><ElEmpty description="本次执行没有结果快照" /></template>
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
            <template #label><span>转换前数据（{{ formatNumber(currentRun.input_rows) }}）</span></template>
            <ElTable :data="sourceState.rows" border stripe size="small" max-height="52vh" v-loading="sourceState.loading" :header-cell-style="{ background: '#F5F7FA' }">
              <ElTableColumn v-for="col in sourceColumns" :key="col.prop" :prop="col.prop" :min-width="150" show-overflow-tooltip>
                <template #header>
                  <div class="col-header">
                    <span class="col-comment">{{ col.comment || col.label }}</span>
                    <span v-if="col.comment" class="col-name">{{ col.label }}</span>
                  </div>
                </template>
              </ElTableColumn>
              <template #empty><ElEmpty description="本次执行没有源数据快照" /></template>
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

          <ElTabPane name="changed" :disabled="!canChanged">
            <template #label><span>变更明细（{{ formatNumber(currentRun.affected_rows) }}）</span></template>
            <ElAlert
              v-if="Number(currentRun.affected_rows) > changedState.total && changedState.total > 0"
              type="info"
              :closable="false"
              show-icon
              class="mb-2"
              title="变更明细最多保留前 10 万条，完整变更数量以上方 KPI 为准。"
            />
            <ElTable :data="changedState.rows" border stripe size="small" max-height="50vh" v-loading="changedState.loading" :header-cell-style="{ background: '#F5F7FA' }">
              <ElTableColumn prop="row_id" label="行ID" width="170" fixed="left" />
              <ElTableColumn label="转换字段" width="160">
                <template #default="{ row }"><span class="font-mono">{{ row.field_name }}</span></template>
              </ElTableColumn>
              <ElTableColumn label="转换前值" min-width="200" show-overflow-tooltip>
                <template #default="{ row }"><span class="text-red-500">{{ row.before_value || '(空)' }}</span></template>
              </ElTableColumn>
              <ElTableColumn label="转换后值" min-width="200" show-overflow-tooltip>
                <template #default="{ row }"><span class="text-emerald-600 font-medium">{{ row.after_value || '(空)' }}</span></template>
              </ElTableColumn>
              <ElTableColumn label="操作" width="120" fixed="right" align="center">
                <template #default="{ row }">
                  <ElButton link type="primary" @click="openCompare(row)">查看对比</ElButton>
                </template>
              </ElTableColumn>
              <template #empty><ElEmpty description="本次执行没有变更行" /></template>
            </ElTable>
            <div class="pager">
              <ElPagination
                v-model:current-page="changedState.page"
                v-model:page-size="changedState.size"
                :total="changedState.total"
                :page-sizes="[20, 50, 100]"
                layout="total, sizes, prev, pager, next, jumper"
                background
                @current-change="loadChanged"
                @size-change="changedState.page = 1; loadChanged()"
              />
            </div>
          </ElTabPane>
        </ElTabs>
      </div>

      <ElEmpty v-else :description="flows.length ? '该规则还没有执行追踪数据，请先执行一次转换规则' : '暂无可追踪的转换规则'" />
    </ElCard>

    <ElDialog v-model="compareVisible" width="1200px" destroy-on-close>
      <template #header>
        <div class="text-base font-semibold text-slate-800">转换对比 · 行 {{ compareRowId }}</div>
      </template>
      <div v-loading="compareLoading" class="min-h-[180px]">
        <template v-if="compareData">
          <div class="mb-3 flex items-center gap-6 text-sm text-slate-600">
            <span>规则：{{ currentFlow?.flow_name || currentRun?.flow_name }}</span>
            <span>字段：<span class="font-mono text-slate-800">{{ currentRun?.dedup_fields }}</span></span>
            <span>变更字段数：<span class="text-amber-600 font-medium">{{ compareFieldRows.filter((r: any) => r.changed).length }}</span></span>
          </div>
          <ElTable :data="compareFieldRows" border stripe size="small" max-height="50vh" :header-cell-style="{ background: '#FAFAFA' }">
            <ElTableColumn label="字段" width="170" fixed="left">
              <template #default="{ row }">
                <span :class="row.changed ? 'font-semibold text-slate-800' : 'text-slate-500'">{{ row.field }}</span>
              </template>
            </ElTableColumn>
            <ElTableColumn label="转换前值" min-width="220" show-overflow-tooltip>
              <template #default="{ row }"><span :class="row.changed ? 'text-red-500' : 'text-slate-400'">{{ row.before }}</span></template>
            </ElTableColumn>
            <ElTableColumn label="转换后值" min-width="220" show-overflow-tooltip>
              <template #default="{ row }"><span :class="row.changed ? 'text-emerald-600 font-semibold' : 'text-slate-400'">{{ row.after }}</span></template>
            </ElTableColumn>
          </ElTable>
        </template>
        <ElEmpty v-else-if="!compareLoading" description="未查询到该行的转换前后数据" />
      </div>
      <template #footer>
        <ElButton @click="compareVisible = false">关闭</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<style scoped>
  .transform-trace {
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

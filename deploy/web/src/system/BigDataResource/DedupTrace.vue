<script setup lang="ts">
  import { computed, onMounted, reactive, ref, watch } from 'vue'
  import { Download, Refresh } from '@element-plus/icons-vue'
  import { useRoute } from 'vue-router'
  import request from '@/utils/http'

  const route = useRoute()
  /** 融合清洗效果追踪复用本页面：按路由区分文案，并只展示融合清洗（复杂规则）流程 */
  const isFusion = computed(() => String(route.path || '').includes('fusion_trace'))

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
  const activeTab = ref('clean')

  const cleanState = reactive<PageState>({ rows: [], columns: [], comments: {}, total: 0, page: 1, size: 20, loading: false })
  const removedState = reactive<PageState>({ rows: [], columns: [], comments: {}, total: 0, page: 1, size: 20, loading: false })
  const groupState = reactive<PageState>({ rows: [], columns: [], comments: {}, total: 0, page: 1, size: 20, loading: false })
  /** 是否走了「无结果快照 → 直接查询清洗结果表」的兜底逻辑 */
  const liveClean = ref(false)
  /** 兜底查询时清洗结果表的动态列 */
  const liveColumns = ref<ColumnMeta[]>([])

  const currentRun = computed(() => overview.value?.run || null)
  const currentFlow = computed(() => overview.value?.flow || null)
  const canRemoved = computed(() => !!overview.value?.can_removed)
  const canGroup = computed(() => !!overview.value?.can_group)
  const canClean = computed(() => !!overview.value?.can_clean)
  /** 存在被移除行但未记录明细时，页签仍可点击查看统计说明 */
  const hasRemovedRows = computed(() => Number(currentRun.value?.removed_rows || 0) > 0)

  /** 字段注释映射统一转为小写键，便于与行数据字段匹配 */
  const normalizeComments = (source: any): Record<string, string> => {
    const result: Record<string, string> = {}
    Object.keys(source || {}).forEach((key) => {
      result[key.toLowerCase()] = source[key]
    })
    return result
  }

  /** 组装动态列：字段名 + 字段注释 */
  const buildColumns = (names: string[], comments: Record<string, string>): ColumnMeta[] =>
    (names || []).map((name) => ({
      prop: String(name).toLowerCase(),
      label: name,
      comment: comments[String(name).toLowerCase()] || ''
    }))

  const cleanComments = computed(() => normalizeComments(overview.value?.clean_column_comments))
  const removedComments = computed(() => normalizeComments(overview.value?.removed_column_comments))

  const cleanColumns = computed<ColumnMeta[]>(() => {
    // 无结果快照时展示实时查询清洗结果表的列
    if (liveClean.value) return liveColumns.value
    return buildColumns(overview.value?.clean_columns || [], cleanComments.value)
  })
  const removedColumns = computed<ColumnMeta[]>(() =>
    buildColumns(overview.value?.removed_columns || [], removedComments.value)
  )
  const groupColumns = computed<ColumnMeta[]>(() => buildColumns(groupState.columns, groupState.comments))

  const strategyText = (value: string) => {
    const map: Record<string, string> = {
      exact: '完全相同记录',
      fields: '按指定字段',
      complex: '复杂规则',
      llm: '大模型清洗'
    }
    return map[String(value ?? '')] || value || '—'
  }
  const keepText = (value: string) => {
    const map: Record<string, string> = { latest: '保留最新一条', earliest: '保留最早一条' }
    return map[String(value ?? '')] || value || '—'
  }
  const traceTypeText = (value: string) => {
    const map: Record<string, string> = { dedup: '按规则去重', rule: '复杂规则', llm: '大模型清洗' }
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
    if (value < 1000) return `${Math.round(value)} ms`
    return `${(value / 1000).toFixed(1)} s`
  }
  const dedupRate = computed(() => {
    const input = Number(currentRun.value?.input_rows || 0)
    const removed = Number(currentRun.value?.removed_rows || 0)
    if (!input) return '0.00%'
    return `${((removed / input) * 100).toFixed(2)}%`
  })

  // ==================== 加载数据 ====================

  const loadFlows = async () => {
    try {
      const res: any = await request.post({ url: '/data/DedupFlowQuery.json', data: {} })
      const rows = Array.isArray(res) ? res : res?.data || []
      // 融合清洗只展示复杂规则（融合）流程
      const scoped = isFusion.value
        ? rows.filter((row: any) => row.dedup_strategy === 'complex')
        : rows
      const executed = scoped.filter((row: any) => row.clean_table)
      flows.value = executed.length ? executed : scoped
      if (!flowId.value && flows.value.length) {
        flowId.value = flows.value[0].flow_id
      }
    } catch {
      flows.value = []
    }
  }

  const resetPages = () => {
    cleanState.page = 1
    removedState.page = 1
    groupState.page = 1
    cleanState.rows = []
    removedState.rows = []
    groupState.rows = []
    cleanState.total = 0
    removedState.total = 0
    groupState.total = 0
    liveClean.value = false
    liveColumns.value = []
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
        url: '/data/DedupTraceQuery',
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

  /** 行数据字段名统一转小写，与列 prop 保持一致 */
  const normalizeLiveRows = (rows: any[]) =>
    (rows || []).map((row) => {
      const result: Record<string, any> = {}
      Object.keys(row || {}).forEach((key) => {
        result[key.toLowerCase()] = row[key]
      })
      return result
    })

  /** 将接口返回的列信息转为表格动态列（字段名 + 注释） */
  const normalizeLiveColumns = (columns: any[]): ColumnMeta[] =>
    (columns || []).map((col: any) => {
      const name = String(col.columnName || col.fieldName || col.name || '')
      return { prop: name.toLowerCase(), label: name, comment: col.comment || col.remarks || '' }
    })

  /**
   * 无清洗结果快照时的兜底：直接分页查询清洗结果表的当前数据。
   * 快照在清洗结果表不属于快照数据源模式时会创建失败（例如结果表在 DW 库），
   * 此时展示结果表当前内容，保证「清洗后数据」页签可用。
   */
  const loadLiveClean = async () => {
    const table = String(currentRun.value?.clean_table || '').trim()
    liveClean.value = true
    liveColumns.value = []
    cleanState.rows = []
    cleanState.total = 0
    if (!table) return
    // 1) 清洗结果表一般在 DW 库，优先按物理表分页查询
    try {
      const res: any = await request.post({
        url: '/data/DwTableManage.json',
        data: { action: 'data', table_code: table, pageNum: cleanState.page, pageSize: cleanState.size }
      })
      if (res && ((res.columns || []).length || (res.data || []).length)) {
        liveColumns.value = normalizeLiveColumns(res.columns)
        cleanState.rows = normalizeLiveRows(res.data)
        cleanState.total = Number(res.totalCount || (res.data || []).length || 0)
        return
      }
    } catch {
      // DW 库没有该表时继续按资料集通用数据浏览
    }
    // 2) 回退：按资料集通用数据浏览（ODS 等）
    try {
      const ds: any = await request.get({
        url: '/data/QueryDataForList.json?dataId=Rescatalog.selectDatasetCatalog'
      })
      const list = Array.isArray(ds) ? ds : ds?.data || []
      const hit = (list || []).find(
        (row: any) =>
          String(row.TABLE_CODE || row.table_code || '').toUpperCase() === table.toUpperCase()
      )
      if (!hit) return
      const res: any = await request.get({
        url: '/data/GeneralDataBrowsing.json',
        params: {
          rescatalog_id: hit.RESCATALOG_RECORD_ID || hit.rescatalog_record_id,
          connectId: hit.TARGET_CONNECT_ID || hit.target_connect_id,
          pageNum: cleanState.page,
          pageSize: cleanState.size,
          start: cleanState.page
        }
      })
      // 通用数据浏览可能把结果包在 result 里，也可能直接平铺
      const payload = res?.columns || res?.data ? res : res?.result || {}
      liveColumns.value = normalizeLiveColumns(payload.columns)
      cleanState.rows = normalizeLiveRows(payload.data)
      cleanState.total = Number(payload.totalCount || (payload.data || []).length || 0)
    } catch {
      liveColumns.value = []
      cleanState.rows = []
      cleanState.total = 0
    }
  }

  const loadClean = async () => {
    if (!runId.value) return
    cleanState.loading = true
    try {
      // 没有结果快照时改为展示清洗结果表的当前数据，避免页签空白
      if (!canClean.value) {
        await loadLiveClean()
        return
      }
      liveClean.value = false
      const res: any = await request.post({
        url: '/data/DedupTraceDataQuery',
        data: { run_id: runId.value, type: 'clean', page: cleanState.page, size: cleanState.size }
      })
      cleanState.rows = res?.rows || []
      cleanState.total = Number(res?.total || 0)
    } catch {
      cleanState.rows = []
      cleanState.total = 0
    } finally {
      cleanState.loading = false
    }
  }

  const loadRemoved = async () => {
    if (!runId.value) return
    removedState.loading = true
    try {
      const res: any = await request.post({
        url: '/data/DedupTraceDataQuery',
        data: { run_id: runId.value, type: 'removed', page: removedState.page, size: removedState.size }
      })
      removedState.rows = res?.rows || []
      removedState.total = Number(res?.total || 0)
    } catch {
      removedState.rows = []
      removedState.total = 0
    } finally {
      removedState.loading = false
    }
  }

  const loadGroups = async () => {
    if (!runId.value) return
    groupState.loading = true
    try {
      const res: any = await request.post({
        url: '/data/DedupTraceGroupQuery',
        data: { run_id: runId.value, page: groupState.page, size: groupState.size }
      })
      groupState.rows = res?.rows || []
      groupState.total = Number(res?.total || 0)
      groupState.columns = res?.columns || []
      groupState.comments = normalizeComments(res?.column_comments)
    } catch {
      groupState.rows = []
      groupState.total = 0
    } finally {
      groupState.loading = false
    }
  }

  const loadActiveTab = async () => {
    if (!runId.value) return
    if (activeTab.value === 'clean') {
      await loadClean()
    } else if (activeTab.value === 'removed') {
      await loadRemoved()
    } else {
      await loadGroups()
    }
  }

  const onFlowChange = () => {
    runId.value = ''
    loadTrace()
  }

  const onRunChange = () => {
    loadTrace(runId.value)
  }

  const onRefresh = () => {
    loadTrace(runId.value)
  }

  watch(activeTab, (value) => {
    if (value === 'removed' && !canRemoved.value) return
    if (value === 'groups' && !canGroup.value) return
    loadActiveTab()
  })

  const exportCsv = () => {
    if (!runId.value) return
    if (activeTab.value === 'clean' && !canClean.value) return
    if (activeTab.value === 'removed' && !canRemoved.value) return
    if (activeTab.value === 'groups') return
    const apiBase = import.meta.env.VITE_API_URL
    const type = activeTab.value === 'removed' ? 'removed' : 'clean'
    window.open(`${apiBase}/data/DedupTraceExport?run_id=${encodeURIComponent(runId.value)}&type=${type}`)
  }

  // ==================== 重复组对比 ====================

  const groupVisible = ref(false)
  const groupLoading = ref(false)
  const groupDetail = ref<any>(null)
  const groupKeptId = ref('')

  const openGroup = async (row: any) => {
    groupKeptId.value = String(row.kept_id ?? '')
    groupDetail.value = null
    groupVisible.value = true
    groupLoading.value = true
    try {
      const res: any = await request.post({
        url: '/data/DedupTraceGroupDetail',
        data: { run_id: runId.value, kept_id: groupKeptId.value }
      })
      groupDetail.value = res || null
    } catch {
      groupDetail.value = null
    } finally {
      groupLoading.value = false
    }
  }

  const groupDetailColumns = computed<ColumnMeta[]>(() => {
    const set = new Set<string>()
    Object.keys(groupDetail.value?.kept_row || {}).forEach((key) => set.add(key))
    ;(groupDetail.value?.removed_rows || []).forEach((row: any) => Object.keys(row).forEach((key) => set.add(key)))
    const comments = normalizeComments(groupDetail.value?.column_comments)
    return [...set]
      .filter((key) => !key.startsWith('__') && key !== '_kept_id')
      .map((key) => ({
        prop: key.toLowerCase(),
        label: key,
        comment: comments[key.toLowerCase()] || ''
      }))
  })

  const groupDetailRows = computed(() => {
    if (!groupDetail.value) return []
    const keep = { ...(groupDetail.value.kept_row || {}), __status: 'keep' }
    const removed = (groupDetail.value.removed_rows || []).map((row: any) => ({ ...row, __status: 'removed' }))
    return [keep, ...removed]
  })

  onMounted(async () => {
    await loadFlows()
    await loadTrace()
  })
</script>

<template>
  <div class="dedup-trace">
    <!-- 规则 / 执行记录选择 -->
    <ElCard shadow="never" class="mb-3">
      <template #header>
        <div class="flex items-center justify-between flex-wrap gap-3">
          <div class="text-base font-semibold text-slate-800">{{ isFusion ? '数据清洗效果追踪' : '去重效果追踪' }}</div>
          <div class="flex items-center gap-3 flex-wrap">
            <span class="text-xs text-slate-500">{{ isFusion ? '数据清洗规则' : '去重规则' }}</span>
            <ElSelect
              v-model="flowId"
              filterable
              :placeholder="isFusion ? '请选择数据清洗规则' : '请选择去重规则'"
              style="width: 300px"
              @change="onFlowChange"
            >
              <ElOption
                v-for="flow in flows"
                :key="flow.flow_id"
                :label="`${flow.flow_name || flow.flow_id}`"
                :value="flow.flow_id"
              />
            </ElSelect>
            <span class="text-xs text-slate-500">执行记录</span>
            <ElSelect
              v-model="runId"
              placeholder="暂无执行记录"
              style="width: 300px"
              :disabled="!runs.length"
              @change="onRunChange"
            >
              <ElOption
                v-for="item in runs"
                :key="item.run_id"
                :label="`${item.created_time || ''}（输入 ${formatNumber(item.input_rows)} / 移除 ${formatNumber(item.removed_rows)}）`"
                :value="item.run_id"
              />
            </ElSelect>
            <ElButton :icon="Refresh" :loading="loading" @click="onRefresh">刷新</ElButton>
            <ElButton
              type="primary"
              :icon="Download"
              :disabled="activeTab === 'groups' || !runId || (activeTab === 'clean' ? !canClean : !canRemoved)"
              @click="exportCsv"
            >
              导出当前页签
            </ElButton>
          </div>
        </div>
      </template>

      <div v-if="currentRun" v-loading="loading">
        <!-- KPI -->
        <div class="kpi-grid mb-4">
          <div class="kpi-item">
            <div class="kpi-label">输入行数</div>
            <div class="kpi-value text-slate-800">{{ formatNumber(currentRun.input_rows) }}</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">清洗后行数</div>
            <div class="kpi-value text-emerald-600">{{ formatNumber(currentRun.output_rows) }}</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">被移除行数</div>
            <div class="kpi-value text-red-500">{{ formatNumber(currentRun.removed_rows) }}</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">重复组数</div>
            <div class="kpi-value text-amber-600">
              {{ currentRun.group_count === null || currentRun.group_count === undefined ? '—' : formatNumber(currentRun.group_count) }}
            </div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">去重率</div>
            <div class="kpi-value text-blue-600">{{ dedupRate }}</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">执行耗时</div>
            <div class="kpi-value text-slate-800">{{ formatDuration(currentRun.duration_ms) }}</div>
          </div>
        </div>

        <!-- 规则与执行信息 -->
        <ElDescriptions :column="4" border size="small" class="mb-4">
          <ElDescriptionsItem label="规则名称">{{ currentFlow?.flow_name || currentRun.flow_name || '—' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="追踪类型">
            <ElTag size="small" :type="currentRun.trace_type === 'dedup' ? 'primary' : 'info'" effect="light">
              {{ traceTypeText(currentRun.trace_type) }}
            </ElTag>
          </ElDescriptionsItem>
          <ElDescriptionsItem label="去重策略">{{ strategyText(currentRun.dedup_strategy) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="保留策略">{{ keepText(currentRun.keep_strategy) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="去重字段">
            <span class="font-mono">{{ currentRun.dedup_fields || '—' }}</span>
          </ElDescriptionsItem>
          <ElDescriptionsItem label="目标资料集">{{ currentFlow?.dataset_name || '—' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="源表">
            <span class="font-mono">{{ currentRun.source_table || '—' }}</span>
          </ElDescriptionsItem>
          <ElDescriptionsItem label="执行时间">{{ currentRun.created_time || '—' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="清洗结果表">
            <span class="font-mono">{{ currentRun.clean_table || '—' }}</span>
          </ElDescriptionsItem>
          <ElDescriptionsItem label="历史快照表">
            <span class="font-mono">{{ currentRun.clean_snapshot || '—' }}</span>
          </ElDescriptionsItem>
          <ElDescriptionsItem label="快照数据源">{{ currentRun.snapshot_ds || '—' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="行标识列">
            <span class="font-mono">{{ currentRun.id_column || '—' }}</span>
          </ElDescriptionsItem>
        </ElDescriptions>

        <ElAlert
          v-if="Number(currentRun.removed_rows) > 0 && !canRemoved"
          type="warning"
          :closable="false"
          show-icon
          class="mb-3"
          title="本次执行未记录被移除行明细（源表没有 id 列或明细写入失败），仅能查看行数统计。"
        />

        <ElAlert
          v-if="!canClean"
          type="info"
          :closable="false"
          show-icon
          class="mb-3"
          :title="`本次执行未生成结果快照，下方直接展示清洗结果表${currentRun.clean_table ? '（' + currentRun.clean_table + '）' : ''}的当前数据。`"
        />

        <!-- 数据页签 -->
        <ElTabs v-model="activeTab" type="border-card">
          <ElTabPane name="clean">
            <template #label>
              <span>清洗后数据（{{ formatNumber(currentRun.output_rows) }}）</span>
            </template>
            <ElTable
              :data="cleanState.rows"
              border
              stripe
              size="small"
              max-height="52vh"
              v-loading="cleanState.loading"
              :header-cell-style="{ background: '#F5F7FA' }"
            >
              <ElTableColumn
                v-for="col in cleanColumns"
                :key="col.prop"
                :prop="col.prop"
                :label="col.label"
                :min-width="150"
                show-overflow-tooltip
              >
                <template #header>
                  <div class="col-header">
                    <span class="col-comment">{{ col.comment || col.label }}</span>
                    <span v-if="col.comment" class="col-name">{{ col.label }}</span>
                  </div>
                </template>
              </ElTableColumn>
              <template #empty>
                <ElEmpty :description="liveClean ? '清洗结果表中暂无可展示的数据' : '本次执行没有可展示的清洗结果快照'" />
              </template>
            </ElTable>
            <div class="pager">
              <ElPagination
                v-model:current-page="cleanState.page"
                v-model:page-size="cleanState.size"
                :total="cleanState.total"
                :page-sizes="[20, 50, 100]"
                layout="total, sizes, prev, pager, next, jumper"
                background
                @current-change="loadClean"
                @size-change="cleanState.page = 1; loadClean()"
              />
            </div>
          </ElTabPane>

          <ElTabPane name="removed" :disabled="!canRemoved && !hasRemovedRows">
            <template #label>
              <span>被去重数据（{{ formatNumber(currentRun.removed_rows) }}）</span>
            </template>
            <ElTable
              :data="removedState.rows"
              border
              stripe
              size="small"
              max-height="52vh"
              v-loading="removedState.loading"
              :header-cell-style="{ background: '#F5F7FA' }"
            >
              <ElTableColumn label="所属重复组" width="170" fixed="left" align="center">
                <template #default="{ row }">
                  <ElTag size="small" type="warning" effect="plain">{{ row._kept_id }}</ElTag>
                </template>
              </ElTableColumn>
              <ElTableColumn
                v-for="col in removedColumns"
                :key="col.prop"
                :prop="col.prop"
                :label="col.label"
                :min-width="150"
                show-overflow-tooltip
              >
                <template #header>
                  <div class="col-header">
                    <span class="col-comment">{{ col.comment || col.label }}</span>
                    <span v-if="col.comment" class="col-name">{{ col.label }}</span>
                  </div>
                </template>
              </ElTableColumn>
              <template #empty>
                <ElEmpty
                  :description="canRemoved
                    ? '本次执行没有被移除的数据'
                    : '本次执行未记录被移除行明细（源表缺少行标识列），重新执行清洗后可查看明细'"
                />
              </template>
            </ElTable>
            <div class="pager">
              <ElPagination
                v-model:current-page="removedState.page"
                v-model:page-size="removedState.size"
                :total="removedState.total"
                :page-sizes="[20, 50, 100]"
                layout="total, sizes, prev, pager, next, jumper"
                background
                @current-change="loadRemoved"
                @size-change="removedState.page = 1; loadRemoved()"
              />
            </div>
          </ElTabPane>

          <ElTabPane name="groups" :disabled="!canGroup">
            <template #label>
              <span>重复组（{{ formatNumber(currentRun.group_count) }}）</span>
            </template>
            <ElTable
              :data="groupState.rows"
              border
              stripe
              size="small"
              max-height="52vh"
              v-loading="groupState.loading"
              :header-cell-style="{ background: '#F5F7FA' }"
            >
              <ElTableColumn label="保留行ID" width="170" fixed="left" align="center">
                <template #default="{ row }">
                  <ElTag size="small" type="success" effect="dark">{{ row.kept_id }}</ElTag>
                </template>
              </ElTableColumn>
              <ElTableColumn label="被移除条数" width="110" align="center" fixed="left">
                <template #default="{ row }">
                  <span class="text-red-500 font-medium">{{ row.removed_count }}</span>
                </template>
              </ElTableColumn>
              <ElTableColumn
                v-for="col in groupColumns"
                :key="col.prop"
                :prop="col.prop"
                :label="col.label"
                :min-width="150"
                show-overflow-tooltip
              >
                <template #header>
                  <div class="col-header">
                    <span class="col-comment">{{ col.comment || col.label }}</span>
                    <span v-if="col.comment" class="col-name">{{ col.label }}</span>
                  </div>
                </template>
              </ElTableColumn>
              <ElTableColumn label="操作" width="120" fixed="right" align="center">
                <template #default="{ row }">
                  <ElButton link type="primary" @click="openGroup(row)">查看对比</ElButton>
                </template>
              </ElTableColumn>
              <template #empty>
                <ElEmpty description="本次执行没有重复组" />
              </template>
            </ElTable>
            <div class="pager">
              <ElPagination
                v-model:current-page="groupState.page"
                v-model:page-size="groupState.size"
                :total="groupState.total"
                :page-sizes="[20, 50, 100]"
                layout="total, sizes, prev, pager, next, jumper"
                background
                @current-change="loadGroups"
                @size-change="groupState.page = 1; loadGroups()"
              />
            </div>
          </ElTabPane>
        </ElTabs>
      </div>

      <ElEmpty v-else :description="flows.length ? '该规则还没有执行追踪数据，请先执行一次流程' : (isFusion ? '暂无可追踪的数据清洗规则' : '暂无可追踪的去重规则')" />
    </ElCard>

    <!-- 重复组对比弹窗 -->
    <ElDialog v-model="groupVisible" width="1200px" destroy-on-close>
      <template #header>
        <div class="text-base font-semibold text-slate-800">
          重复组对比 · 保留行 {{ groupKeptId }}
        </div>
      </template>
      <div v-loading="groupLoading" class="min-h-[180px]">
        <template v-if="groupDetail">
          <div class="mb-3 flex items-center gap-6 text-sm text-slate-600">
            <span>
              保留 <span class="text-emerald-600 font-medium">1</span> 条 /
              被移除 <span class="text-red-500 font-medium">{{ formatNumber(groupDetail.removed_total) }}</span> 条
            </span>
            <span v-if="Number(groupDetail.removed_total) > (groupDetail.removed_rows || []).length" class="text-amber-600">
              仅展示前 {{ (groupDetail.removed_rows || []).length }} 条，可使用「导出当前页签」导出全部被移除数据
            </span>
          </div>
          <ElTable
            :data="groupDetailRows"
            border
            stripe
            size="small"
            max-height="58vh"
            :header-cell-style="{ background: '#FAFAFA' }"
          >
            <ElTableColumn label="状态" width="110" fixed="left" align="center">
              <template #default="{ row }">
                <ElTag v-if="row.__status === 'keep'" size="small" type="success" effect="dark">保留</ElTag>
                <ElTag v-else size="small" type="danger" effect="plain">被移除</ElTag>
              </template>
            </ElTableColumn>
            <ElTableColumn
              v-for="col in groupDetailColumns"
              :key="col.prop"
              :prop="col.prop"
              :label="col.label"
              :min-width="150"
              show-overflow-tooltip
            >
              <template #header>
                <div class="col-header">
                  <span class="col-comment">{{ col.comment || col.label }}</span>
                  <span v-if="col.comment" class="col-name">{{ col.label }}</span>
                </div>
              </template>
            </ElTableColumn>
          </ElTable>
        </template>
        <ElEmpty v-else-if="!groupLoading" description="未查询到该重复组的数据" />
      </div>
      <template #footer>
        <ElButton @click="groupVisible = false">关闭</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<style scoped>
  .dedup-trace {
    height: calc(100vh - 119px);
    padding: 15px;
    box-sizing: border-box;
    overflow: auto;
    background-color: #f5f7fa;
  }
  .kpi-grid {
    display: grid;
    grid-template-columns: repeat(6, minmax(0, 1fr));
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
  @media (max-width: 1400px) {
    .kpi-grid {
      grid-template-columns: repeat(3, minmax(0, 1fr));
    }
  }
</style>

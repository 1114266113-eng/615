<script setup lang="ts">
  import { computed, onBeforeUnmount, ref, watch } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import request from '@/utils/http'

  const props = defineProps<{
    modelValue: boolean
    runId: string
  }>()
  const emit = defineEmits<{
    (e: 'update:modelValue', value: boolean): void
    (e: 'finished', status: string): void
  }>()

  const dialogVisible = computed({
    get: () => props.modelValue,
    set: (value: boolean) => emit('update:modelValue', value)
  })

  /** 执行实例与节点进度 */
  const run = ref<any>(null)
  const nodes = ref<any[]>([])
  const selectedNodeId = ref('')
  const nowTick = ref(Date.now())

  let pollTimer: ReturnType<typeof setInterval> | null = null
  let clockTimer: ReturnType<typeof setInterval> | null = null
  let finishedEmitted = false

  // ==================== 图标 ====================
  const iconModules = import.meta.glob('./flow-icons/*.{png,svg}', {
    eager: true,
    query: '?url',
    import: 'default'
  }) as Record<string, string>
  const iconUrl = (name: string) =>
    iconModules[`./flow-icons/${name}.png`] || iconModules[`./flow-icons/${name}.svg`] || ''
  const iconOf = (type: string) =>
    ['start', 'end', 'das', 'clean', 'llm'].includes(type) ? type : 'custom'

  // ==================== 状态映射 ====================
  const TERMINAL = ['20', '30', '40']

  const isTerminal = (status?: string) => TERMINAL.includes(String(status ?? ''))

  const runStatusText = computed(() => {
    const map: Record<string, string> = {
      '00': '排队中',
      '10': '执行中',
      '20': '执行成功',
      '30': '执行失败',
      '40': '已取消'
    }
    return map[String(run.value?.status ?? '00')] || '排队中'
  })

  const runTagType = computed(() => {
    const status = String(run.value?.status ?? '')
    if (status === '20') return 'success'
    if (status === '30') return 'danger'
    if (status === '40') return 'info'
    return 'warning'
  })

  /** 仅排队中/执行中允许取消 */
  const canCancel = computed(() => ['00', '10'].includes(String(run.value?.status ?? '')))

  const statusText = (status: string) => {
    const map: Record<string, string> = {
      '00': '等待',
      '10': '执行中',
      '20': '成功',
      '30': '失败',
      '40': '跳过'
    }
    return map[String(status ?? '00')] || '等待'
  }

  const statusClass = (status: string) => {
    const map: Record<string, string> = {
      '00': 'pending',
      '10': 'running',
      '20': 'success',
      '30': 'failed',
      '40': 'skipped'
    }
    return map[String(status ?? '00')] || 'pending'
  }

  const nodeTagType = (status: string) => {
    if (status === '20') return 'success'
    if (status === '30') return 'danger'
    if (status === '40') return 'info'
    if (status === '10') return 'warning'
    return 'info'
  }

  const nodeTypeText = (type: string) => {
    const map: Record<string, string> = {
      start: '开始',
      end: '结束',
      clean: '选择清洗数据',
      das: '服务',
      llm: '大模型',
      rule: '复杂规则',
      transform: '格式转换',
      anomaly: '异常检测',
      sql_process: 'SQL加工'
    }
    return map[type] || type || '-'
  }

  const strategyText = (value?: string) => {
    if (value === 'llm') return '大模型清洗'
    if (value === 'complex') return '复杂规则清洗'
    if (value === 'fields') return '按指定字段去重'
    if (value === 'exact') return '完全相同记录去重'
    return value || '-'
  }

  // ==================== 计算指标 ====================
  const formatDuration = (ms?: number | null) => {
    if (ms == null) return '--'
    if (ms < 1000) return `${Math.max(0, Math.round(ms))}ms`
    return `${(ms / 1000).toFixed(1)}s`
  }

  const fmtNum = (value?: number | null) => (value == null ? '-' : String(value))

  const parseTime = (value?: string) => {
    if (!value) return 0
    const time = new Date(value.replace(' ', 'T')).getTime()
    return Number.isFinite(time) ? time : 0
  }

  const elapsedText = computed(() => {
    if (!run.value) return '--'
    if (isTerminal(run.value.status) && run.value.duration_ms != null) {
      return formatDuration(run.value.duration_ms)
    }
    const start = parseTime(run.value.start_time)
    return start ? formatDuration(nowTick.value - start) : '--'
  })

  const taskNodes = computed(() =>
    nodes.value.filter((node) => !['start', 'end'].includes(node.node_type))
  )

  const progressPercent = computed(() => {
    if (run.value?.status === '20') return 100
    if (!taskNodes.value.length) return 0
    const done = taskNodes.value.filter((node) => ['20', '30', '40'].includes(node.status)).length
    return Math.round((done / taskNodes.value.length) * 100)
  })

  const selectedNode = computed(() =>
    nodes.value.find((node) => node.node_id === selectedNodeId.value)
  )

  /** 节点配置摘要：来自流程定义的 config */
  const nodeConfigMap = computed<Record<string, any>>(() => {
    const map: Record<string, any> = {}
    try {
      const json = typeof run.value?.flow_json === 'string'
        ? JSON.parse(run.value.flow_json)
        : run.value?.flow_json
      const list = Array.isArray(json?.nodes) ? json.nodes : []
      list.forEach((item: any) => {
        if (item?.id) map[item.id] = item
      })
    } catch {
      // 流程定义解析失败时不影响进度展示
    }
    return map
  })

  const configSummary = (node: any) => {
    const raw = nodeConfigMap.value[node?.node_id]?.config || {}
    switch (node?.node_type) {
      case 'clean':
        return `资料集：${raw.datasetName || raw.dataset || '-'}；策略：${strategyText(raw.dedupStrategy)}`
          + (raw.metadata?.length ? `；字段：${raw.metadata.join(',')}` : '')
          + `；保留：${raw.keepStrategy === 'earliest' ? '保留最早一条' : '保留最新一条'}`
      case 'das':
        return `服务：${raw.method || 'GET'} ${raw.host || '-'}`
      case 'llm':
        return `模型：${raw.model || '-'}；地址：${raw.apiUrl || '-'}`
      case 'rule':
        return `规则：${raw.ruleName || node.node_name}`
          + (raw.version ? ` v${raw.version}` : '')
          + `；规则ID：${raw.ruleId || '-'}`
      default:
        return '-'
    }
  }

  const arrowClass = (index: number) => {
    const previous = nodes.value[index - 1]
    if (!previous) return ''
    if (previous.status === '20') return 'done'
    if (previous.status === '30') return 'fail'
    if (previous.status === '10') return 'running'
    return ''
  }

  // ==================== 轮询 ====================
  const stopPolling = () => {
    if (pollTimer) {
      clearInterval(pollTimer)
      pollTimer = null
    }
    if (clockTimer) {
      clearInterval(clockTimer)
      clockTimer = null
    }
  }

  const loadRun = async () => {
    if (!props.runId) return
    try {
      const res: any = await request.post({
        url: '/data/DedupFlowRunQuery.json',
        data: { run_id: props.runId }
      })
      if (!res) return
      run.value = res
      nodes.value = Array.isArray(res.nodes) ? res.nodes : []
      if (!selectedNodeId.value) {
        const running = nodes.value.find((node) => node.status === '10')
        const firstTask = nodes.value.find((node) => !['start', 'end'].includes(node.node_type))
        selectedNodeId.value = running?.node_id || firstTask?.node_id || ''
      }
      if (isTerminal(res.status) && !finishedEmitted) {
        finishedEmitted = true
        stopPolling()
        emit('finished', res.status)
        if (res.status === '20') {
          ElMessage.success(`执行成功，共 ${res.total_rows ?? 0} 行`)
        } else if (res.status === '30') {
          ElMessage.error(res.error_msg || '流程执行失败')
        } else if (res.status === '40') {
          ElMessage.info('执行已取消')
        }
      }
    } catch {
      // 请求层已提示错误
    }
  }

  /** 取消执行 */
  const canceling = ref(false)
  const cancelRun = async () => {
    if (!props.runId) return
    try {
      await ElMessageBox.confirm('确认取消本次执行吗？当前节点处理完成后将停止。', '取消执行', {
        confirmButtonText: '确认取消',
        cancelButtonText: '继续执行',
        type: 'warning'
      })
    } catch {
      return
    }
    canceling.value = true
    try {
      await request.post({
        url: '/data/DedupFlowRunCancel.json',
        data: { run_id: props.runId }
      })
      ElMessage.success('已取消执行')
      loadRun()
    } catch {
      // 请求层已统一提示错误
    } finally {
      canceling.value = false
    }
  }

  const startPolling = () => {
    stopPolling()
    finishedEmitted = false
    run.value = null
    nodes.value = []
    selectedNodeId.value = ''
    nowTick.value = Date.now()
    loadRun()
    pollTimer = setInterval(loadRun, 1500)
    clockTimer = setInterval(() => {
      nowTick.value = Date.now()
    }, 1000)
  }

  watch(
    () => [props.modelValue, props.runId] as const,
    ([visible, runId]) => {
      if (visible && runId) {
        startPolling()
      } else if (!visible) {
        stopPolling()
      }
    },
    { immediate: true }
  )

  onBeforeUnmount(stopPolling)
</script>

<template>
  <el-dialog
    v-model="dialogVisible"
    width="1080px"
    top="5vh"
    :close-on-click-modal="false"
    destroy-on-close
    class="flow-run-dialog"
  >
    <template #header>
      <div class="frp-header">
        <div>
          <div class="frp-title">执行进度 · {{ run?.flow_name || '流程执行' }}</div>
          <div class="frp-sub">流程 Key：{{ run?.flow_id || props.runId || '-' }}</div>
        </div>
        <div class="frp-header-right">
          <el-tag :type="runTagType" effect="dark">{{ runStatusText }}</el-tag>
          <span class="frp-elapsed">耗时 {{ elapsedText }}</span>
        </div>
      </div>
    </template>

    <div v-loading="!run" class="frp-body">
      <!-- 总进度 -->
      <div class="frp-progress-row">
        <el-progress
          :percentage="progressPercent"
          :status="run?.status === '30' ? 'exception' : (run?.status === '20' ? 'success' : '')"
          :stroke-width="10"
          style="flex: 1"
        />
        <span class="frp-progress-text">{{ progressPercent }}%</span>
      </div>

      <!-- 流程图 -->
      <div class="frp-flow-wrap">
        <div class="frp-flow">
          <template v-for="(node, index) in nodes" :key="node.node_id">
            <div v-if="index > 0" class="frp-arrow" :class="arrowClass(index)"></div>
            <div
              class="frp-node"
              :class="[statusClass(node.status), { active: selectedNodeId === node.node_id }]"
              @click="selectedNodeId = node.node_id"
            >
              <div class="frp-icon">
                <img :src="iconUrl(iconOf(node.node_type))" :alt="node.node_name" draggable="false" />
                <span v-if="node.output_rows != null" class="frp-badge">{{ node.output_rows }}</span>
              </div>
              <div class="frp-name">{{ node.node_name }}</div>
              <div class="frp-meta">
                {{ statusText(node.status) }}
                <template v-if="node.duration_ms != null"> · {{ formatDuration(node.duration_ms) }}</template>
              </div>
            </div>
          </template>
        </div>
      </div>

      <!-- 节点详情 + 日志 -->
      <div class="frp-detail">
        <div class="frp-card frp-detail-info">
          <div class="frp-card-head">
            <span>{{ selectedNode?.node_name || '节点详情' }}</span>
            <el-tag v-if="selectedNode" size="small" :type="nodeTagType(selectedNode.status)">
              {{ statusText(selectedNode.status) }}
            </el-tag>
          </div>
          <template v-if="selectedNode">
            <div class="frp-kv">
              <div><label>节点类型</label><span>{{ nodeTypeText(selectedNode.node_type) }}</span></div>
              <div><label>耗时</label><span>{{ formatDuration(selectedNode.duration_ms) }}</span></div>
              <div><label>输入行数</label><span>{{ fmtNum(selectedNode.input_rows) }}</span></div>
              <div><label>输出行数</label><span>{{ fmtNum(selectedNode.output_rows) }}</span></div>
              <div><label>过滤行数</label><span>{{ fmtNum(selectedNode.removed_rows) }}</span></div>
              <div><label>开始时间</label><span>{{ selectedNode.start_time || '-' }}</span></div>
              <div class="full"><label>配置摘要</label><span>{{ configSummary(selectedNode) }}</span></div>
              <div v-if="selectedNode.message" class="full"><label>执行信息</label><span>{{ selectedNode.message }}</span></div>
              <div v-if="selectedNode.error_msg" class="full error">
                <label>错误信息</label><span>{{ selectedNode.error_msg }}</span>
              </div>
            </div>
          </template>
          <div v-else class="frp-empty">点击上方节点查看详情</div>
        </div>

        <div class="frp-card frp-log-card">
          <div class="frp-card-head">
            <span>节点日志</span>
            <span class="frp-log-node">{{ selectedNode?.node_name || '-' }}</span>
          </div>
          <pre class="frp-log">{{ selectedNode?.node_log || '暂无日志' }}</pre>
        </div>
      </div>

      <!-- 汇总 -->
      <div class="frp-summary">
        <div><label>数据源</label><span>{{ run?.dataset_name || '-' }}</span></div>
        <div><label>清洗策略</label><span>{{ strategyText(run?.dedup_strategy) }}</span></div>
        <div><label>清洗表</label><span class="mono">{{ run?.clean_table || '-' }}</span></div>
        <div><label>总输出行数</label><span>{{ fmtNum(run?.total_rows) }}</span></div>
        <div v-if="run?.current_node" class="full"><label>当前节点</label><span>{{ run.current_node }}</span></div>
        <div v-if="run?.error_msg" class="full error"><label>失败原因</label><span>{{ run.error_msg }}</span></div>
      </div>
    </div>

    <template #footer>
      <div class="frp-footer">
        <span class="frp-footer-tip">关闭弹窗不会中断执行，流程仍在后台继续运行</span>
        <div>
          <el-button
            v-if="canCancel"
            type="danger"
            plain
            :loading="canceling"
            @click="cancelRun"
          >
            取消执行
          </el-button>
          <el-button @click="dialogVisible = false">关闭</el-button>
        </div>
      </div>
    </template>
  </el-dialog>
</template>

<style scoped>
  .frp-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-right: 24px;
  }

  .frp-title {
    font-size: 16px;
    font-weight: 600;
    color: #303133;
  }

  .frp-sub {
    margin-top: 4px;
    font-size: 12px;
    color: #909399;
  }

  .frp-header-right {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .frp-elapsed {
    font-size: 13px;
    color: #606266;
  }

  .frp-body {
    min-height: 260px;
    max-height: 72vh;
    overflow: auto;
    padding-right: 4px;
  }

  .frp-progress-row {
    display: flex;
    align-items: center;
    gap: 12px;
    margin: 4px 0 14px;
  }

  .frp-progress-text {
    width: 44px;
    text-align: right;
    font-size: 13px;
    color: #606266;
  }

  .frp-flow-wrap {
    padding: 14px 10px 10px;
    border: 1px solid #ebeef5;
    border-radius: 8px;
    background: #fafcff;
    overflow-x: auto;
  }

  .frp-flow {
    display: flex;
    align-items: flex-start;
    justify-content: center;
    flex-wrap: wrap;
    gap: 6px;
    min-width: 0;
  }

  .frp-node {
    width: 118px;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 8px 4px 6px;
    border-radius: 8px;
    cursor: pointer;
    transition: background 0.15s;
  }

  .frp-node:hover,
  .frp-node.active {
    background: rgba(22, 119, 255, 0.07);
  }

  .frp-icon {
    position: relative;
    width: 52px;
    height: 52px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 50%;
    border: 2px solid #cbd5e1;
    background: #fff;
    box-sizing: border-box;
  }

  .frp-icon img {
    width: 30px;
    height: 30px;
    object-fit: contain;
    pointer-events: none;
  }

  .frp-node.running .frp-icon {
    border-color: #1677ff;
    animation: frp-pulse 1.2s ease-in-out infinite;
  }

  .frp-node.success .frp-icon {
    border-color: #22c55e;
  }

  .frp-node.failed .frp-icon {
    border-color: #ef4444;
  }

  .frp-node.skipped .frp-icon {
    border-color: #cbd5e1;
    opacity: 0.65;
  }

  @keyframes frp-pulse {
    0%,
    100% {
      box-shadow: 0 0 0 0 rgba(22, 119, 255, 0.25);
    }
    50% {
      box-shadow: 0 0 0 7px rgba(22, 119, 255, 0);
    }
  }

  .frp-badge {
    position: absolute;
    top: -7px;
    right: -8px;
    min-width: 20px;
    height: 18px;
    padding: 0 5px;
    border-radius: 9px;
    background: #1677ff;
    color: #fff;
    font-size: 11px;
    line-height: 18px;
    text-align: center;
    box-sizing: border-box;
  }

  .frp-node.success .frp-badge {
    background: #22c55e;
  }

  .frp-node.failed .frp-badge {
    background: #ef4444;
  }

  .frp-node.skipped .frp-badge {
    background: #94a3b8;
  }

  .frp-name {
    margin-top: 6px;
    max-width: 110px;
    font-size: 12px;
    color: #303133;
    text-align: center;
    line-height: 1.3;
    word-break: break-all;
  }

  .frp-meta {
    margin-top: 2px;
    font-size: 11px;
    color: #909399;
    text-align: center;
  }

  .frp-node.running .frp-meta {
    color: #1677ff;
  }

  .frp-node.failed .frp-meta {
    color: #ef4444;
  }

  .frp-arrow {
    position: relative;
    width: 44px;
    height: 2px;
    margin-top: 34px;
    background: #cbd5e1;
    flex-shrink: 0;
  }

  .frp-arrow::after {
    content: '';
    position: absolute;
    right: -1px;
    top: -4px;
    border-left: 8px solid #cbd5e1;
    border-top: 5px solid transparent;
    border-bottom: 5px solid transparent;
  }

  .frp-arrow.running {
    background: #1677ff;
  }

  .frp-arrow.running::after {
    border-left-color: #1677ff;
  }

  .frp-arrow.done {
    background: #22c55e;
  }

  .frp-arrow.done::after {
    border-left-color: #22c55e;
  }

  .frp-arrow.fail {
    background: #ef4444;
  }

  .frp-arrow.fail::after {
    border-left-color: #ef4444;
  }

  .frp-detail {
    display: flex;
    gap: 12px;
    margin-top: 12px;
  }

  .frp-card {
    border: 1px solid #ebeef5;
    border-radius: 8px;
    background: #fff;
  }

  .frp-detail-info {
    flex: 1.1;
    min-width: 0;
  }

  .frp-log-card {
    flex: 0.9;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }

  .frp-card-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 10px 14px;
    border-bottom: 1px solid #ebeef5;
    font-size: 13px;
    font-weight: 600;
    color: #303133;
  }

  .frp-log-node {
    font-size: 12px;
    font-weight: normal;
    color: #909399;
  }

  .frp-kv {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px 14px;
    padding: 12px 14px;
    font-size: 12px;
  }

  .frp-kv > div {
    display: flex;
    flex-direction: column;
    gap: 3px;
    min-width: 0;
  }

  .frp-kv .full {
    grid-column: 1 / -1;
  }

  .frp-kv label,
  .frp-summary label {
    color: #909399;
    font-size: 11px;
  }

  .frp-kv span,
  .frp-summary span {
    color: #303133;
    word-break: break-all;
  }

  .frp-kv .error span,
  .frp-summary .error span {
    color: #ef4444;
  }

  .frp-log {
    flex: 1;
    margin: 0;
    padding: 10px 14px;
    max-height: 220px;
    min-height: 140px;
    overflow: auto;
    font-size: 12px;
    line-height: 1.6;
    color: #4b5563;
    background: #f8fafc;
    border-radius: 0 0 8px 8px;
    white-space: pre-wrap;
    word-break: break-all;
    font-family: 'Menlo', 'Consolas', monospace;
  }

  .frp-empty {
    padding: 24px;
    text-align: center;
    font-size: 12px;
    color: #909399;
  }

  .frp-summary {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 8px 14px;
    margin-top: 12px;
    padding: 12px 14px;
    border: 1px solid #ebeef5;
    border-radius: 8px;
    background: #fafcff;
    font-size: 12px;
  }

  .frp-summary > div {
    display: flex;
    flex-direction: column;
    gap: 3px;
    min-width: 0;
  }

  .frp-summary .full {
    grid-column: 1 / -1;
  }

  .mono {
    font-family: 'Menlo', 'Consolas', monospace;
  }

  .frp-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .frp-footer-tip {
    font-size: 12px;
    color: #909399;
  }
</style>

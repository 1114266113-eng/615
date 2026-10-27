<script lang="ts" setup>
  import { computed } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Close, DataLine, Download, ArrowUp } from '@element-plus/icons-vue'
  import * as XLSX from 'xlsx'

  /** 底部面板页签：执行日志 / 执行结果 */
  type BottomTab = 'log' | 'result'

  export interface NodeItem {
    id: string
    name: string
    type?: string
  }

  const props = withDefaults(
    defineProps<{
      /** 面板标题 */
      title?: string
      /** 当前时次所属流程名（面板标题展示） */
      flowName?: string
      /** 可运行的节点列表 */
      nodes?: NodeItem[]
      /** 逐节点运行结果映射表 (node_id -> bdst_dev_node_run 行) */
      nodeRunRows?: Record<string, any>
      /** 当前选中的节点 ID */
      activeNodeId?: string
      /** 当前页签 */
      tab?: BottomTab
      /** 是否折叠（折叠后仅保留标题栏） */
      collapsed?: boolean
    }>(),
    {
      title: '执行详情',
      flowName: '',
      nodes: () => [],
      nodeRunRows: () => ({}),
      activeNodeId: '',
      tab: 'log',
      collapsed: false
    }
  )

  const emit = defineEmits<{
    'select-node': [nodeId: string]
    'select-tab': [tab: BottomTab]
    'update:collapsed': [value: boolean]
  }>()

  /** 运行结果状态文案 / 标签色（与离线开发审核页保持一致） */
  const RUN_STATE_TEXT: Record<string, string> = {
    waiting: '等待中',
    running: '运行中',
    success: '运行成功',
    failed: '运行失败',
    skipped: '已跳过'
  }

  const RUN_STATE_TAG: Record<string, 'info' | 'warning' | 'success' | 'danger'> = {
    waiting: 'info',
    running: 'warning',
    success: 'success',
    failed: 'danger',
    skipped: 'info'
  }

  const nodeList = computed(() => props.nodes ?? [])

  /** 当前选中的节点 */
  const currentNode = computed(() => {
    if (!props.activeNodeId) return null
    return nodeList.value.find((n) => n.id === props.activeNodeId) ?? null
  })

  /** 当前选中的节点运行结果行 */
  const currentNodeRun = computed(() => {
    if (!props.activeNodeId || !props.nodeRunRows) return null
    return props.nodeRunRows[props.activeNodeId] ?? null
  })

  /** 耗时显示 */
  const durationText = computed(() => {
    const row = currentNodeRun.value
    if (!row) return '-'
    if (row.duration_sec !== null && row.duration_sec !== undefined) {
      return `${row.duration_sec}s`
    }
    return '-'
  })

  /** 处理行数显示 */
  const rowsCount = computed(() => {
    const row = currentNodeRun.value
    if (!row) return 0
    return Number(row.write_rows ?? row.read_rows ?? 0)
  })

  /** 状态汇总行 */
  const stateSummaryLine = computed(() => {
    const row = currentNodeRun.value
    if (!row) return ''
    const parts: string[] = [`执行状态: ${String(row.run_state ?? '').toUpperCase()}`]
    if (row.duration_sec !== null && row.duration_sec !== undefined) {
      parts.push(`耗时: ${row.duration_sec}s`)
    }
    parts.push(`读取: ${Number(row.read_rows ?? 0)} 行`, `写入: ${Number(row.write_rows ?? 0)} 行`)
    if (Number(row.fail_rows ?? 0) > 0) parts.push(`失败: ${row.fail_rows} 行`)
    if (Number(row.retry_count ?? 0) > 0) parts.push(`重试: ${row.retry_count} 次`)
    if (row.error_code) parts.push(`错误码: ${row.error_code}`)
    if (row.error_msg) parts.push(`错误信息: ${row.error_msg}`)
    return parts.join('    ')
  })

  /** 日志行列表：log_text 拆行 + 错误信息 + 状态汇总 */
  const logLines = computed(() => {
    const row = currentNodeRun.value
    if (!row) return []
    const lines: { text: string; isError?: boolean }[] = []
    const raw = String(row.log_text ?? '').trim()
    if (raw) {
      raw.split('\n').forEach((l) => {
        const trimmed = l.trimEnd()
        if (trimmed) {
          lines.push({
            text: trimmed,
            isError: /error|exception|failed/i.test(trimmed)
          })
        }
      })
    }
    if (row.error_msg) {
      lines.push({
        text: `[ERROR] ${row.error_msg}`,
        isError: true
      })
    }
    if (stateSummaryLine.value) {
      lines.push({ text: '--------------------------------------------------' })
      lines.push({
        text: stateSummaryLine.value,
        isError: row.run_state === 'failed' || row.run_state === 'skipped'
      })
    }
    return lines
  })

  /** 原始运行结果数据解析 */
  const parsedRawResult = computed(() => {
    const row = currentNodeRun.value
    if (!row) return null
    const raw = row.result_json
    if (raw === null || raw === undefined) return null
    if (typeof raw === 'object') return raw
    const str = String(raw).trim()
    if (!str) return null
    try {
      return JSON.parse(str)
    } catch {
      return str
    }
  })

  /** 提取实际表格数据数组（兼容新版 result_json.data 与旧版单数组形态） */
  const activeTableData = computed(() => {
    const raw = parsedRawResult.value
    if (raw && typeof raw === 'object' && !Array.isArray(raw) && Array.isArray((raw as any).data)) {
      return (raw as any).data
    }
    return raw
  })

  /** 判断当前节点结果是否为 List<Map> 表格数据 */
  const isTableData = computed(() => {
    const data = activeTableData.value
    return Array.isArray(data) && data.length > 0 && typeof data[0] === 'object' && data[0] !== null
  })

  /** 当前节点结果表格数据 */
  const tableData = computed<Record<string, any>[]>(() => {
    if (!isTableData.value) return []
    return activeTableData.value as Record<string, any>[]
  })

  /** 当前节点结果表格列 */
  const tableColumns = computed(() => {
    if (!tableData.value.length) return []
    const keySet = new Set<string>()
    tableData.value.forEach((row) => {
      if (row && typeof row === 'object') {
        Object.keys(row).forEach((k) => keySet.add(k))
      }
    })
    return Array.from(keySet).map((col) => ({
      prop: col,
      label: col
    }))
  })

  /** 格式化非表格运行结果 */
  const formattedRawResult = computed(() => {
    const val = parsedRawResult.value
    if (val === null || val === undefined) return ''
    if (typeof val === 'string') return val
    try {
      return JSON.stringify(val, null, 2)
    } catch {
      return String(val)
    }
  })

  /** 下载 Excel 结果文件 */
  const downloadExcel = () => {
    if (!isTableData.value || !tableData.value.length) {
      ElMessage.warning('当前没有可下载的结果数据')
      return
    }
    try {
      const ws = XLSX.utils.json_to_sheet(tableData.value)
      const wb = XLSX.utils.book_new()
      XLSX.utils.book_append_sheet(wb, ws, '运行结果')
      const name = currentNode.value?.name || '执行结果'
      XLSX.writeFile(wb, `${name}_执行结果.xlsx`)
      ElMessage.success('已导出 Excel 文件')
    } catch (err: any) {
      ElMessage.error('导出 Excel 失败：' + (err?.message || '未知错误'))
    }
  }
</script>

<template>
  <section class="pm-bottom-panel" :class="{ 'is-collapsed': collapsed }">
    <div class="odr-run-panel-header" @click="collapsed && emit('update:collapsed', false)">
      <span class="odr-run-title">
        <ss:HIcon color="#409eff" :size="15"><DataLine /></ss:HIcon>
        {{ title }}
      </span>
      <ss:HText v-if="flowName" class="odr-run-flow"> 流程：{{ flowName }} </ss:HText>
      <span
        class="odr-run-close"
        :title="collapsed ? '展开执行详情' : '收起执行详情'"
        @click.stop="emit('update:collapsed', !collapsed)"
      >
        <ss:HIcon :size="14">
          <Close v-if="!collapsed" />
          <ArrowUp v-else />
        </ss:HIcon>
      </span>
    </div>

    <div v-show="!collapsed" class="odr-run-layout">
      <!-- 左侧：节点列表 -->
      <div class="odr-run-list">
        <div
          v-for="node in nodeList"
          :key="node.id"
          class="odr-run-item"
          :class="{ 'is-active': node.id === activeNodeId }"
          @click="emit('select-node', node.id)"
        >
          <span class="odr-run-item-name" :title="node.name">{{ node.name }}</span>
          <ss:HTag
            v-if="nodeRunRows?.[node.id]"
            size="small"
            :type="RUN_STATE_TAG[nodeRunRows[node.id].run_state] || 'info'"
          >
            {{ RUN_STATE_TEXT[nodeRunRows[node.id].run_state] || nodeRunRows[node.id].run_state }}
          </ss:HTag>
          <ss:HTag v-else size="small" type="info">等待中</ss:HTag>
        </div>
        <div v-if="!nodeList.length" class="odr-run-none"> 该流程没有可运行的节点 </div>
      </div>

      <!-- 右侧：执行详情 -->
      <div class="odr-run-detail">
        <template v-if="currentNode">
          <!-- 节点状态概览 -->
          <div class="odr-run-summary">
            <div class="odr-run-cell">
              <span class="odr-run-cell-label">节点</span>
              <span class="odr-run-cell-value">{{ currentNode.name }}</span>
            </div>
            <div class="odr-run-cell">
              <span class="odr-run-cell-label">开始时间</span>
              <span class="odr-run-cell-value">{{ currentNodeRun?.start_time || '-' }}</span>
            </div>
            <div class="odr-run-cell">
              <span class="odr-run-cell-label">耗时</span>
              <span class="odr-run-cell-value">{{ durationText }}</span>
            </div>
            <div class="odr-run-cell">
              <span class="odr-run-cell-label">处理行数</span>
              <span class="odr-run-cell-value">
                {{ rowsCount.toLocaleString() }}
              </span>
            </div>
          </div>

          <!-- 结果与日志 Tab 栏 -->
          <div class="od-run-detail-tabs">
            <div class="od-run-detail-tabs-left">
              <div
                class="od-run-detail-tab"
                :class="{ 'is-active': tab === 'log' }"
                @click="emit('select-tab', 'log')"
              >
                执行日志
              </div>
              <div
                class="od-run-detail-tab"
                :class="{ 'is-active': tab === 'result' }"
                @click="emit('select-tab', 'result')"
              >
                执行结果
                <span v-if="isTableData" class="od-run-badge">
                  {{ tableData.length }}
                </span>
              </div>
            </div>
            <div class="od-run-detail-tabs-right">
              <ss:HButton
                v-if="tab === 'result' && isTableData"
                size="small"
                type="primary"
                link
                @click="downloadExcel"
              >
                <ss:HIcon :size="14"><Download /></ss:HIcon>
                下载结果
              </ss:HButton>
            </div>
          </div>

          <!-- Tab 内容区 -->
          <div class="od-run-detail-content">
            <!-- Tab 1: 执行日志（深色终端样式，和 OfflineDevelopmentReview 保持一致） -->
            <div v-show="tab === 'log'" class="odr-run-logs">
              <div
                v-for="(line, index) in logLines"
                :key="index"
                class="odr-run-log"
                :class="{ 'is-error': line.isError }"
              >
                {{ line.text }}
              </div>
              <div v-if="!logLines.length" class="od-run-result-empty"> 暂无执行日志 </div>
            </div>

            <!-- Tab 2: 执行结果 -->
            <div v-show="tab === 'result'" class="od-run-result-pane">
              <div v-if="isTableData" class="od-run-table-wrap">
                <el-table
                  :data="tableData"
                  border
                  stripe
                  size="small"
                  height="100%"
                  style="width: 100%"
                >
                  <el-table-column type="index" label="#" width="50" align="center" />
                  <el-table-column
                    v-for="col in tableColumns"
                    :key="col.prop"
                    :prop="col.prop"
                    :label="col.label"
                    min-width="120"
                    show-overflow-tooltip
                  />
                </el-table>
              </div>
              <div
                v-else-if="Array.isArray(activeTableData) && activeTableData.length === 0"
                class="od-run-result-empty"
              >
                查询成功，返回 0 条记录
              </div>
              <pre
                v-else-if="
                  parsedRawResult !== null &&
                  parsedRawResult !== undefined &&
                  parsedRawResult !== ''
                "
                class="od-run-result-raw"
                >{{ formattedRawResult }}</pre
              >
              <div v-else class="od-run-result-empty"> 暂无运行结果数据 </div>
            </div>
          </div>
        </template>
        <div v-else class="odr-run-empty">请从左侧选择一个节点查看执行详情</div>
      </div>
    </div>
  </section>
</template>

<style scoped>
  .pm-bottom-panel {
    display: flex;
    flex: 0 0 340px;
    flex-direction: column;
    height: 340px;
    overflow: hidden;
    background-color: #fff;
    border: 1px solid var(--default-border);
    border-radius: 4px;
    box-shadow: 0 4px 16px rgb(0 0 0 / 8%);
    transition:
      flex-basis 0.2s,
      height 0.2s;
  }

  .pm-bottom-panel.is-collapsed {
    flex-basis: 34px;
    height: 34px;
    cursor: pointer;
  }

  .odr-run-panel-header {
    display: flex;
    flex: 0 0 34px;
    align-items: center;
    gap: 10px;
    height: 34px;
    padding: 0 12px;
    box-sizing: border-box;
    background-color: #fafbfc;
    border-bottom: 1px solid var(--default-border);
  }

  .odr-run-title {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .odr-run-flow {
    font-size: 12px;
    font-weight: 400;
    color: #909399;
  }

  .odr-run-close {
    display: inline-flex;
    align-items: center;
    padding: 3px;
    margin-left: auto;
    color: #909399;
    cursor: pointer;
    border-radius: 4px;
  }

  .odr-run-close:hover {
    color: var(--el-color-primary);
    background-color: #f1f5f9;
  }

  .odr-run-layout {
    display: flex;
    flex: 1;
    gap: 12px;
    min-height: 0;
    padding: 10px 12px;
    box-sizing: border-box;
  }

  .odr-run-list {
    flex: 0 0 240px;
    padding: 6px;
    overflow-y: auto;
    background-color: #f8fafc;
    border: 1px solid var(--default-border);
    border-radius: 4px;
    box-sizing: border-box;
  }

  .odr-run-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding: 8px 10px;
    font-size: 13px;
    color: var(--art-gray-900);
    cursor: pointer;
    border-radius: 4px;
  }

  .odr-run-item:hover {
    background-color: #eef4ff;
  }

  .odr-run-item.is-active {
    background-color: #e6f0ff;
  }

  .odr-run-item-name {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .odr-run-none {
    padding: 18px 8px;
    font-size: 13px;
    color: #909399;
    text-align: center;
  }

  .odr-run-detail {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-width: 0;
    min-height: 0;
  }

  .odr-run-summary {
    display: flex;
    flex-wrap: wrap;
    gap: 24px;
    padding-bottom: 8px;
    margin-bottom: 6px;
    border-bottom: 1px solid var(--default-border);
  }

  .odr-run-cell {
    display: flex;
    flex-direction: column;
    gap: 2px;
  }

  .odr-run-cell-label {
    font-size: 11px;
    color: #909399;
  }

  .odr-run-cell-value {
    font-size: 13px;
    color: var(--art-gray-900);
  }

  /* 详情区 Tab 切换栏（运行日志 / 运行结果） */
  .od-run-detail-tabs {
    display: flex;
    flex: 0 0 30px;
    align-items: center;
    justify-content: space-between;
    height: 30px;
    margin-bottom: 6px;
    border-bottom: 1px solid var(--default-border);
  }

  .od-run-detail-tabs-left {
    display: flex;
    align-items: center;
    gap: 16px;
    height: 100%;
  }

  .od-run-detail-tab {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 100%;
    font-size: 13px;
    color: #606266;
    cursor: pointer;
    border-bottom: 2px solid transparent;
    transition: all 0.2s;
  }

  .od-run-detail-tab:hover {
    color: var(--el-color-primary);
  }

  .od-run-detail-tab.is-active {
    font-weight: 500;
    color: var(--el-color-primary);
    border-bottom-color: var(--el-color-primary);
  }

  .od-run-badge {
    display: inline-block;
    padding: 0 6px;
    font-size: 11px;
    line-height: 14px;
    color: var(--el-color-primary);
    background-color: var(--el-color-primary-light-9);
    border-radius: 10px;
  }

  .od-run-detail-tabs-right {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .od-run-detail-content {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-height: 0;
    overflow: hidden;
  }

  .odr-run-logs {
    flex: 1;
    min-height: 0;
    padding: 10px 12px;
    overflow: auto;
    font-family: Consolas, Monaco, 'Courier New', monospace;
    font-size: 12.5px;
    line-height: 1.7;
    background-color: #0f172a;
    border-radius: 4px;
  }

  .odr-run-log {
    color: #e2e8f0;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .odr-run-log.is-error {
    color: #f87171;
  }

  .od-run-result-pane {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-height: 0;
    overflow: hidden;
    background-color: #0f172a;
    border-radius: 4px;
  }

  .od-run-table-wrap {
    flex: 1;
    min-height: 0;
    overflow: auto;
    background-color: #0f172a;
  }

  /* 深色表格适配：与运行日志背景（#0f172a）保持一致 */
  .od-run-table-wrap :deep(.el-table) {
    --el-table-border-color: #334155;
    --el-table-header-bg-color: #1e293b;
    --el-table-header-text-color: #cbd5e1;
    --el-table-row-hover-bg-color: #1e293b;
    --el-table-tr-bg-color: #0f172a;
    --el-table-text-color: #e2e8f0;
    --el-table-bg-color: #0f172a;
    background-color: #0f172a;
    color: #e2e8f0;
  }

  .od-run-table-wrap :deep(.el-table th.el-table__cell) {
    background-color: #1e293b;
    color: #cbd5e1;
    border-bottom: 1px solid #334155;
    border-right: 1px solid #334155;
  }

  .od-run-table-wrap :deep(.el-table td.el-table__cell) {
    background-color: #0f172a;
    color: #e2e8f0;
    border-bottom: 1px solid #334155;
    border-right: 1px solid #334155;
  }

  .od-run-table-wrap
    :deep(.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell) {
    background-color: #1e293b;
  }

  .od-run-table-wrap :deep(.el-table__inner-wrapper::before) {
    background-color: #334155;
  }

  .od-run-table-wrap :deep(.el-table__border-left-patch) {
    background-color: #334155;
  }

  .od-run-table-wrap :deep(.el-table--border .el-table__inner-wrapper::after) {
    background-color: #334155;
  }

  .od-run-table-wrap :deep(.el-table__empty-block) {
    background-color: #0f172a;
  }

  .od-run-table-wrap :deep(.el-table__empty-text) {
    color: #94a3b8;
  }

  .od-run-result-raw {
    flex: 1;
    min-height: 0;
    padding: 10px 14px;
    margin: 0;
    overflow: auto;
    font-family: Consolas, Monaco, 'Courier New', monospace;
    font-size: 12px;
    line-height: 1.6;
    color: #e2e8f0;
    background-color: #0f172a;
    border-radius: 4px;
  }

  .od-run-result-empty {
    display: flex;
    flex: 1;
    align-items: center;
    justify-content: center;
    font-size: 13px;
    color: #94a3b8;
    background-color: #0f172a;
    border-radius: 4px;
  }

  .odr-run-empty {
    display: flex;
    flex: 1;
    align-items: center;
    justify-content: center;
    font-size: 13px;
    color: #909399;
    background-color: #f8fafc;
    border: 1px solid var(--default-border);
    border-radius: 4px;
  }
</style>

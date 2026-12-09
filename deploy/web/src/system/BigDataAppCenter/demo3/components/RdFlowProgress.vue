<script setup>
import { computed, ref, watch } from 'vue'
import { appCenterApi } from '../api/appCenterApi'

/** 数据编排执行进度展示（多分支动态 SVG）；页面编排流程为单条流程时同样复用 */
const props = defineProps({
  runs: { type: Array, default: () => [] },
  progress: { type: Number, default: 0 },
  logs: { type: Array, default: () => [] },
  title: { type: String, default: '数据编排执行流程' },
  subtitle: { type: String, default: '4 条编排并行推进：查询 FLIGHT_CONTROL_DATA → 大模型分析生成 → 写入对应报告表' },
  hint: { type: String, default: '关闭窗口不会中断执行，4 条编排完成后结果页将自动加载报告表数据。' },
})

const statusText = (status) => {
  const map = { '00': '排队中', '10': '执行中', '20': '执行成功', '30': '执行失败', '40': '已取消' }
  return map[String(status ?? '00')] || '排队中'
}
const statusType = (status) => {
  if (status === '20') return 'success'
  if (status === '30') return 'danger'
  if (status === '40') return 'info'
  return 'warning'
}
const nodeStatusText = (status) => {
  const map = { '00': '等待', '10': '执行中', '20': '成功', '30': '失败', '40': '跳过' }
  return map[String(status ?? '00')] || '等待'
}
const STATE_CLASS = { '00': 'is-pending', '10': 'is-running', '20': 'is-success', '30': 'is-failed', '40': 'is-skipped' }

const nodeIcon = (type) => {
  if (type === 'start') return '▶'
  if (type === 'end') return '■'
  if (type === 'llm') return 'AI'
  if (type === 'rule' || type === 'transform' || type === 'anomaly') return '⚙'
  return 'S'
}
const nodeWidth = (type) => (type === 'start' || type === 'end' ? 84 : 150)
const nodeFill = (type, st) => {
  if (type === 'start') return '#52c41a'
  if (type === 'end') return st === '00' ? '#d5dbe6' : '#e5484d'
  if (st === '20') return '#1677ff'
  if (st === '10') return '#e05252'
  if (st === '30') return '#c0392b'
  if (st === '40') return '#909399'
  return '#cfd6e4'
}
const splitLabel = (label) => {
  const text = String(label || '')
  if (!text) return ['']
  const max = 10
  const first = text.slice(0, max)
  const rest = text.slice(max)
  if (!rest) return [first]
  return [first, rest.length > max ? `${rest.slice(0, max - 1)}…` : rest]
}

/* -------- 画布结构：优先取数据编排流程的节点坐标与连线，失败时退回线性链路 -------- */
const flowGraphs = ref({})

const loadFlowGraph = async (flowId) => {
  if (!flowId || flowGraphs.value[flowId]) return
  try {
    const detail = await appCenterApi.flowGet({ flow_id: flowId })
    const raw = typeof detail?.flow_json === 'string' ? JSON.parse(detail.flow_json) : detail?.flow_json
    if (Array.isArray(raw?.nodes) && raw.nodes.length) {
      flowGraphs.value = {
        ...flowGraphs.value,
        [flowId]: {
          nodes: raw.nodes.map((node) => ({
            id: node.id,
            type: node.type,
            label: node.label,
            x: Number(node.x) || 0,
            y: Number(node.y) || 0,
          })),
          edges: Array.isArray(raw.edges)
            ? raw.edges.map((edge) => ({ source: edge.source, target: edge.target }))
            : [],
        },
      }
    }
  } catch {
    // 画布结构加载失败时使用线性链路兜底
  }
}

watch(() => props.runs, (runs) => {
  ;(runs || []).forEach((run) => loadFlowGraph(run.flow_id))
}, { immediate: true, deep: true })

const fallbackGraph = (run) => {
  const nodes = (run.nodes || []).map((node, index) => ({
    id: node.node_id,
    type: node.node_type,
    label: node.node_name,
    x: 80 + index * 190,
    y: 160,
  }))
  return {
    nodes,
    edges: nodes.slice(1).map((node, index) => ({ source: nodes[index].id, target: node.id })),
  }
}

const edgePath = (source, target) => {
  const x1 = source.x + source.w / 2 + 20
  const y1 = source.y + 22
  const x2 = target.x + target.w / 2 - 20
  const y2 = target.y + 22
  const dx = Math.max(30, Math.abs(x2 - x1) / 2)
  return `M ${x1} ${y1} C ${x1 + dx} ${y1}, ${x2 - dx} ${y2}, ${x2} ${y2}`
}
const graphViewBox = (nodes) => {
  if (!nodes.length) return '0 0 320 150'
  const pad = 36
  const minX = Math.min(...nodes.map((node) => node.x)) - pad
  const minY = Math.min(...nodes.map((node) => node.y)) - pad
  const maxX = Math.max(...nodes.map((node) => node.x + node.w)) + pad
  const maxY = Math.max(...nodes.map((node) => node.y + 104)) + pad
  return `${minX} ${minY} ${Math.max(maxX - minX, 320)} ${Math.max(maxY - minY, 150)}`
}

const renderRuns = computed(() => (props.runs || []).map((run) => {
  const graph = flowGraphs.value[run.flow_id] || fallbackGraph(run)
  const statusMap = {}
  ;(run.nodes || []).forEach((node) => { statusMap[node.node_id] = node })
  const nodes = graph.nodes.map((node) => {
    const raw = statusMap[node.id]
    const st = String(raw?.status ?? '00')
    const label = raw?.node_name || node.label || node.id
    return {
      ...node,
      w: nodeWidth(node.type),
      st,
      stateClass: STATE_CLASS[st] || 'is-pending',
      fill: nodeFill(node.type, st),
      glyph: nodeIcon(node.type),
      lines: splitLabel(label),
      statusLabel: nodeStatusText(st),
    }
  })
  const nodeById = {}
  nodes.forEach((node) => { nodeById[node.id] = node })
  const edges = graph.edges
    .map((edge) => {
      const source = nodeById[edge.source]
      const target = nodeById[edge.target]
      if (!source || !target) return null
      let state = 'is-pending'
      if (target.st === '30') state = 'is-failed'
      else if (source.st === '20' && target.st === '10') state = 'is-active'
      else if (source.st === '20') state = 'is-done'
      return { key: `${edge.source}-${edge.target}`, d: edgePath(source, target), state }
    })
    .filter(Boolean)
  return {
    ...run,
    flowName: run.flow_name,
    graph: { nodes, edges, viewBox: graphViewBox(nodes) },
  }
}))

const currentNode = (run) => {
  const nodes = run.nodes || []
  return nodes.find((node) => node.status === '10')
    || [...nodes].reverse().find((node) => node.status === '20')
    || nodes[0]
}
const completedFlows = computed(() => props.runs.filter((run) => ['20', '30', '40'].includes(String(run.status))).length)
</script>

<template>
  <div class="rd-flow-progress">
    <div class="rfp-head">
      <div>
        <div class="rfp-title">{{ title }}</div>
        <div class="rfp-sub">{{ subtitle }}</div>
      </div>
      <div class="rfp-count">{{ completedFlows }} / {{ runs.length }} 条已完成</div>
    </div>

    <el-progress :percentage="progress" :stroke-width="10" color="#36B4BD" />

    <div class="rfp-grid" :class="{ 'is-single': runs.length === 1 }">
      <div v-for="run in renderRuns" :key="run.flow_id" class="rfp-card">
        <div class="rfp-card-head">
          <span class="rfp-flow-name">{{ run.flowName }}</span>
          <el-tag size="small" :type="statusType(run.status)" effect="plain">{{ statusText(run.status) }}</el-tag>
        </div>
        <div v-if="run.target_table" class="rfp-target">写入 {{ run.target_table }}</div>
        <div class="rfp-canvas">
          <svg :viewBox="run.graph.viewBox" preserveAspectRatio="xMidYMid meet" role="img">
            <defs>
              <marker :id="`rfp-arrow-${run.flow_id}`" viewBox="0 0 8 8" refX="7" refY="4"
                markerWidth="7" markerHeight="7" orient="auto">
                <path d="M0 0 L8 4 L0 8 Z" fill="#b9c1cf" />
              </marker>
            </defs>
            <path v-for="edge in run.graph.edges" :key="edge.key" :d="edge.d"
              class="rfp-g-edge" :class="edge.state" :marker-end="`url(#rfp-arrow-${run.flow_id})`" />
            <g v-for="node in run.graph.nodes" :key="node.id" class="rfp-g-node" :class="node.stateClass"
              :transform="`translate(${node.x}, ${node.y})`">
              <title>{{ node.label }}</title>
              <circle v-if="node.st === '10'" class="rfp-g-pulse" :cx="node.w / 2" cy="22" r="21" />
              <circle :cx="node.w / 2" cy="22"
                :r="node.type === 'start' || node.type === 'end' ? 21 : 19"
                class="rfp-g-icon" :fill="node.fill" />
              <text :x="node.w / 2" y="22" class="rfp-g-glyph"
                dominant-baseline="central">{{ node.glyph }}</text>
              <text v-for="(line, li) in node.lines" :key="li" :x="node.w / 2"
                :y="60 + li * 17" class="rfp-g-label">{{ line }}</text>
              <text :x="node.w / 2" :y="60 + node.lines.length * 17 + 2"
                class="rfp-g-status">{{ node.statusLabel }}</text>
            </g>
          </svg>
        </div>
        <div class="rfp-current">
          <span class="rfp-current-label">当前节点：</span>
          <span>{{ currentNode(run)?.node_name || '—' }}</span>
          <span v-if="currentNode(run)?.message" class="rfp-current-msg">· {{ currentNode(run).message }}</span>
          <span v-if="currentNode(run)?.error_msg" class="rfp-error">· {{ currentNode(run).error_msg }}</span>
        </div>
      </div>
    </div>

    <div class="rfp-console">
      <div v-for="(line, index) in logs" :key="index">{{ line }}</div>
    </div>
    <div class="rfp-hint">{{ hint }}</div>
  </div>
</template>

<style scoped>
.rd-flow-progress {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.rfp-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}
.rfp-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.rfp-sub {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}
.rfp-count {
  font-size: 12px;
  color: #36b4bd;
  white-space: nowrap;
}
.rfp-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
.rfp-grid.is-single {
  grid-template-columns: 1fr;
}
.rfp-card {
  padding: 12px 14px;
  background: #fff;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
}
.rfp-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.rfp-flow-name {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}
.rfp-target {
  margin-top: 4px;
  font-size: 11.5px;
  color: #a0a8b8;
}
.rfp-canvas {
  margin-top: 6px;
}
.rfp-canvas svg {
  display: block;
  width: 100%;
  height: auto;
}
.rfp-g-edge {
  fill: none;
  stroke: #d5dbe6;
  stroke-width: 1.4;
}
.rfp-g-edge.is-done {
  stroke: #1677ff;
}
.rfp-g-edge.is-active {
  stroke: #e05252;
  stroke-dasharray: 7 5;
  animation: rfp-dash 0.7s linear infinite;
}
.rfp-g-edge.is-failed {
  stroke: #c0392b;
}
.rfp-g-icon {
  transition: fill 0.3s;
}
.rfp-g-glyph {
  fill: #fff;
  font-size: 14px;
  font-weight: 700;
  text-anchor: middle;
  user-select: none;
}
.rfp-g-label {
  fill: #9aa4b2;
  font-size: 15px;
  text-anchor: middle;
}
.rfp-g-status {
  fill: #9aa4b2;
  font-size: 11px;
  text-anchor: middle;
}
.rfp-g-node.is-success .rfp-g-label {
  fill: #2f5aa8;
}
.rfp-g-node.is-success .rfp-g-status {
  fill: #1677ff;
}
.rfp-g-node.is-running .rfp-g-label {
  fill: #d64545;
}
.rfp-g-node.is-running .rfp-g-status {
  fill: #e05252;
}
.rfp-g-node.is-failed .rfp-g-label,
.rfp-g-node.is-failed .rfp-g-status {
  fill: #c0392b;
}
.rfp-g-pulse {
  fill: none;
  stroke: #e05252;
  stroke-width: 2;
  transform-box: fill-box;
  transform-origin: center;
  animation: rfp-pulse 1.2s ease-out infinite;
}
@keyframes rfp-pulse {
  0% {
    transform: scale(1);
    opacity: 0.7;
  }
  100% {
    transform: scale(1.5);
    opacity: 0;
  }
}
@keyframes rfp-dash {
  to {
    stroke-dashoffset: -24;
  }
}
.rfp-current {
  margin-top: 8px;
  font-size: 11.5px;
  color: #7987a1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.rfp-current-label {
  color: #a0a8b8;
}
.rfp-current-msg {
  color: #67c23a;
}
.rfp-error {
  color: #f56c6c;
}
.rfp-console {
  max-height: 130px;
  overflow-y: auto;
  padding: 10px 12px;
  background: #1e293b;
  border-radius: 6px;
  font-family: Consolas, Monaco, monospace;
  font-size: 11.5px;
  line-height: 1.7;
  color: #cbd5e1;
}
.rfp-hint {
  font-size: 11.5px;
  color: #a0a8b8;
}
</style>

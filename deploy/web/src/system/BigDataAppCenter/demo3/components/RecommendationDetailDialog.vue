<template>
  <el-dialog :model-value="modelValue" :title="title" width="680px" destroy-on-close
    @update:model-value="v => emit('update:modelValue', v)">
    <div class="recd-dialog">
      <div v-for="rec in records" :key="rec.id" class="rd-card">
        <div class="rd-head">
          <el-tag size="small" :type="statusType(rec.status)" effect="plain">{{ rec.status }}</el-tag>
          <span class="rd-id">{{ rec.id }}</span>
          <span class="rd-time">生成于 {{ rec.createdAt || '—' }}</span>
        </div>

        <!-- ① 建议从哪里来：来源应用 / 触发来源 / 依据信号 / 分析口径 -->
        <div class="rd-section">
          <div class="rds-title">建议来源</div>
          <div class="rd-grid">
            <div class="rd-row"><span class="rdk">来源应用</span><span class="rdv">{{ rec.scope?.appName ||
                sourceAppName(rec) }}</span></div>
            <div class="rd-row"><span class="rdk">触发来源</span><span class="rdv">{{ rec.sourceType || '分析结果' }}</span>
            </div>
            <div class="rd-row"><span class="rdk">依据信号</span><span class="rdv">{{ rec.signal || '—' }}</span></div>
            <div class="rd-row"><span class="rdk">分析口径</span><span class="rdv">{{ scopeText(rec) }}</span></div>
          </div>
        </div>

        <!-- ② 处理轨迹：纵向表格，逐行呈现从生成到闭环的过程 -->
        <div class="rd-section" v-if="(rec.timeline || []).length">
          <div class="rds-title">处理轨迹 · 从发现到闭环的全过程</div>
          <el-table :data="rec.timeline" size="small" border style="width: 100%">
            <el-table-column label="时间" width="140">
              <template #default="{ row }">
                <span class="rdt-time">{{ row.time }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作方" width="150">
              <template #default="{ row }">
                <span class="rdt-dot-inline" :class="`is-${row.kind || 'step'}`"></span>
                <span class="rdt-actor">{{ row.actor }}</span>
              </template>
            </el-table-column>
            <el-table-column label="动作" width="110">
              <template #default="{ row }">{{ row.action }}</template>
            </el-table-column>
            <el-table-column label="说明" min-width="220">
              <template #default="{ row }">
                <span class="rdt-note">{{ row.note || '—' }}</span>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- ③ 生成的建议（置底）：用户要执行的具体动作与督办安排 -->
        <div class="rd-section">
          <div class="rds-title">生成的建议 · 需要落实的优化动作</div>
          <div class="rd-action">{{ rec.action }}</div>
          <el-table :data="buildRecRows(rec)" size="small" border class="rd-rec-table" style="width: 100%">
            <el-table-column label="项目" width="130">
              <template #default="{ row }"><span class="rdk-cell">{{ row.k }}</span></template>
            </el-table-column>
            <el-table-column label="内容" min-width="260">
              <template #default="{ row }">
                <span :class="row.cls" v-html="safe(row.v)"></span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <div v-if="!records.length" class="rd-empty">暂无建议单</div>
    </div>
    <template #footer>
      <slot name="footer" />
      <el-button size="small" @click="emit('update:modelValue', false)">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
// 建议详情统一弹窗：应用结果页与「决策建议与优化」共用同一套展示
// 三段式布局：建议来源（上）→ 处理轨迹表格（中）→ 生成的建议（下）
defineProps({
  modelValue: { type: Boolean, default: false },
  title: { type: String, default: '决策建议详情' },
  records: { type: Array, default: () => [] },
})
const emit = defineEmits(['update:modelValue'])

const statusType = (s) => (s === '已完成闭环' ? 'success' : s === '已下发执行' ? 'primary' : 'info')

const rangeText = (v) => ({ '3m': '近 3 月', '6m': '近 6 月' }[v] || '近 12 月')
const scopeText = (rec) => {
  if (!rec?.scope) return rec.datasetName || '未记录分析口径'
  return `${rec.scope.datasetName || rec.datasetName || '—'} · 阈值 ≥ ${rec.scope.threshold ?? '—'} · ${rangeText(rec.scope.timeRange)} · ${(rec.scope.metadata || []).length} 字段`
}
const sourceAppName = () => '—'

// 生成的建议：以表格逐项呈现（针对单项的对比也按行展示）
const buildRecRows = (rec) => {
  const rows = [
    { k: '建议动作', v: rec.action || '—' },
    { k: '优先级', v: rec.priority || '—' },
    { k: '责任单位', v: rec.targetUnit || '—' },
    { k: '预期收益', v: rec.impact || '—', cls: 'is-impact' },
  ]
  if (rec.optimizationCompare) {
    const oc = rec.optimizationCompare
    rows.push({
      k: oc.metricName ? `优化对比（${oc.metricName}）` : '优化对比',
      v: `${oc.before} → ${oc.after}${oc.verdict ? `（${oc.verdict}）` : ''}`,
      cls: 'is-cmp',
    })
  }
  if (rec.ticketNo) {
    rows.push({ k: '督办单', v: `${rec.ticketNo}${rec.slaHours ? ` · SLA ${rec.slaHours} 小时` : ''}` })
  }
  if (rec.slaDeadline) {
    rows.push({ k: '督办时限', v: rec.slaDeadline })
  }
  return rows
}

const safe = (s) => String(s ?? '—')
</script>

<style scoped>
.recd-dialog {
  max-height: 62vh;
  overflow: auto;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding-right: 4px;
}

.rd-card {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  padding: 10px 12px;
  background: #fafbfc;
}

.rd-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.rd-id {
  font-size: 11px;
  color: #909399;
  font-family: monospace;
}

.rd-time {
  font-size: 11px;
  color: #a8abb2;
}

.rd-section {
  margin-top: 10px;
}

.rds-title {
  font-size: 11.5px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 6px;
  padding-left: 7px;
  border-left: 3px solid #36B4BD;
}

.rd-grid {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.rd-row {
  display: flex;
  gap: 10px;
  font-size: 12px;
  line-height: 1.55;
}

.rdk {
  flex: 0 0 60px;
  color: #a8abb2;
}

.rdv {
  color: #475069;
}

.rd-action {
  font-size: 12.5px;
  font-weight: 600;
  color: #303133;
  line-height: 1.6;
  margin-bottom: 6px;
}

.rd-rec-table {
  --el-table-border-color: var(--el-border-color-lighter);
}

.rdk-cell {
  color: #a8abb2;
  font-size: 12px;
}

.is-impact {
  color: #2b9097;
}

.is-cmp {
  color: #2b9097;
  font-weight: 600;
}

:deep(.rd-rec-table .el-table__cell) {
  font-size: 12px;
}

:deep(.el-table) {
  --el-table-header-bg-color: #f5f7fa;
}

.rdt-time {
  color: #909399;
  font-family: monospace;
  font-size: 11.5px;
}

.rdt-dot-inline {
  display: inline-block;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #c0c4cc;
  margin-right: 6px;
  vertical-align: middle;
}

.rdt-dot-inline.is-create {
  background: #909399;
}

.rdt-dot-inline.is-dispatch {
  background: #409eff;
}

.rdt-dot-inline.is-close {
  background: #67c23a;
}

.rdt-actor {
  color: #2b9097;
  font-size: 12px;
}

.rdt-note {
  color: #7987a1;
  font-size: 12px;
}

.rd-empty {
  padding: 24px 0;
  text-align: center;
  color: #a8abb2;
  font-size: 12.5px;
}
</style>

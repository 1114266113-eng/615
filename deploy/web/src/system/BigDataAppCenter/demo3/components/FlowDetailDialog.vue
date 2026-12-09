<script setup lang="ts">
import { computed, watch } from 'vue'

const props = defineProps<{
  modelValue: boolean
  flow?: any
  /** 运行记录（调用方自己传） */
  runs?: any[]
  /** 最近一次试运行结果 */
  runResult?: any
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', v: boolean): void
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v),
})

const graphNodes = computed(() => {
  const raw = props.flow?.flow_json
  if (!raw) return []
  const g = typeof raw === 'string' ? safeParse(raw) : raw
  return Array.isArray(g?.nodes) ? g.nodes : []
})

function safeParse(text: any) {
  try { return JSON.parse(text) } catch { return null }
}

const prettyResult = computed(() => {
  const r = props.runResult?.result || props.runResult
  if (!r) return ''
  const t = JSON.stringify(r, null, 2)
  return t.length > 3600 ? `${t.slice(0, 3600)}\n...` : t
})
</script>

<template>
  <el-dialog v-model="visible" width="780px" destroy-on-close title="流程详情">
    <div v-if="flow" class="fd-body">
      <div class="fd-head">
        <h3>{{ flow.flow_name }}</h3>
        <el-tag size="small" :type="flow.status === '已发布' ? 'success' : 'info'" effect="plain">
          {{ flow.status || '草稿' }} · {{ flow.version || 'v1.0' }}
        </el-tag>
      </div>

      <div class="fd-info">
        <div class="fd-row"><span>流程编码</span><b>{{ flow.flow_id }}</b></div>
        <div class="fd-row"><span>输出组件</span><b>{{ flow.flow_type || '—' }}</b></div>
        <div class="fd-row"><span>业务数据源</span><b>{{ flow.dataset_id || '—' }}</b></div>
        <div class="fd-row"><span>所属数据域</span><b>{{ flow.domain || flow.biz_domain || '—' }}</b></div>
        <div class="fd-row fd-row-full"><span>流程说明</span><b>{{ flow.description || '—' }}</b></div>
      </div>

      <div class="fd-section">
        <div class="fd-sec-head">
          <span>画布节点</span>
          <span class="fd-sec-sub">{{ graphNodes.length }} 个节点</span>
        </div>
        <div class="fd-node-list">
          <span v-for="n in graphNodes" :key="n.id" class="fd-node-chip">{{ n.label || n.type }}</span>
          <span v-if="!graphNodes.length" class="fd-empty-inline">流程尚未编排节点</span>
        </div>
      </div>

      <div class="fd-section">
        <div class="fd-sec-head">
          <span>运行结果</span>
          <span class="fd-sec-sub" v-if="runResult">运行编号 {{ runResult.run_id }} · {{ runResult.row_count || '-' }} 行</span>
        </div>
        <pre v-if="runResult" class="fd-json">{{ prettyResult }}</pre>
        <div v-else class="fd-empty-inline">暂无试运行结果</div>
      </div>

      <div class="fd-section">
        <div class="fd-sec-head"><span>运行记录</span></div>
        <el-table :data="runs || []" size="small" border max-height="220" style="width:100%">
          <el-table-column prop="run_id" label="运行编号" min-width="170" show-overflow-tooltip />
          <el-table-column prop="status" label="状态" width="80" />
          <el-table-column prop="row_count" label="行数" width="70" />
          <el-table-column prop="started_at" label="开始时间" width="170" show-overflow-tooltip />
        </el-table>
        <div v-if="!runs?.length" class="fd-empty-inline">暂无运行记录</div>
      </div>
    </div>
  </el-dialog>
</template>

<style scoped>
.fd-body { font-size: 13px; color: #303133; }
.fd-head { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.fd-head h3 { margin: 0; font-size: 15px; color: #323251; }

.fd-info {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px 18px;
  padding: 10px 12px;
  background: #fafbfc;
  border-radius: 6px;
}
.fd-row { display: flex; gap: 10px; font-size: 12px; color: #606266; }
.fd-row span { color: #a8abb2; flex: 0 0 74px; }
.fd-row b { font-weight: 500; color: #323251; word-break: break-all; }
.fd-row-full { grid-column: 1 / -1; }

.fd-section { margin-top: 14px; }
.fd-sec-head {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 8px;
}
.fd-sec-sub { font-weight: 400; font-size: 11.5px; color: #a8abb2; }
.fd-node-list { display: flex; flex-wrap: wrap; gap: 6px; }
.fd-node-chip { padding: 3px 10px; border-radius: 12px; background: #eef7f8; color: #2b9097; font-size: 11.5px; }
.fd-json {
  margin: 0; padding: 8px; max-height: 240px; overflow: auto;
  background: #f7f8fa; border-radius: 4px;
  font-size: 11px; line-height: 1.5; color: #475069;
  white-space: pre-wrap; word-break: break-all;
}
.fd-empty-inline { padding: 10px 0; text-align: center; color: #a8abb2; font-size: 12px; }
</style>

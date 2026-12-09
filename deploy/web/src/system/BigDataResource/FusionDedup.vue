<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ResourcePage from './ResourcePage.vue'
import DedupRuleCanvas from './DedupRuleCanvas.vue'
import FlowRunProgressDialog from './FlowRunProgressDialog.vue'
import FlowRunHistoryDialog from './FlowRunHistoryDialog.vue'
import { fusionRuleListConfig } from './configs'
import request from '@/utils/http'

/** 融合去重画布 —— 画布布局复用 dedup 模式（开始→选择清洗数据→结束），title 由 config 覆盖 */
const canvasVisible = ref(false)
const canvasRef = ref<InstanceType<typeof DedupRuleCanvas>>()

/** 融合去重流程列表（来自后端 BDST_FUSION_FLOW / 暂复用 BDST_DEDUP_FLOW） */
const flowRows = ref<any[]>([])

const config = computed(() => ({
  ...fusionRuleListConfig,
  rows: flowRows.value,
  executing: executing.value
}))

const executing = ref(false)

const runDialogVisible = ref(false)
const currentRunId = ref('')

const historyVisible = ref(false)
const historyFlowId = ref('')
const historyFlowName = ref('')

const fusionStrategyLabel = (value: string) => {
  if (value === 'multi_source') return '多源融合'
  if (value === 'multi_version') return '多版本合并'
  if (value === 'master_data') return '主数据优先'
  return value || '多源融合'
}
const conflictPolicyLabel = (value: string) => {
  if (value === 'master') return '主数据优先'
  if (value === 'newest') return '时间优先（最新）'
  if (value === 'oldest') return '时间优先（最早）'
  if (value === 'manual') return '人工确认'
  return value || '时间优先（最新）'
}
const keepLabel = (value: string) => {
  if (!value) return '-'
  return value === 'earliest' ? '保留最早一条' : '保留最新一条'
}

/** 查询已保存的融合去重流程 —— 暂时复用 DedupFlowQuery，后续替换为 FusionFlowQuery */
const loadFlows = async () => {
  try {
    const res: any = await request.post({ url: '/data/DedupFlowQuery.json', data: {} })
    const rows = Array.isArray(res) ? res : res?.data || []
    flowRows.value = rows.map((row: any) => ({
      flowId: row.flow_id,
      ruleName: row.flow_name,
      sourceTables: row.dataset_name || row.dataset_id || '',
      fusionStrategy: fusionStrategyLabel(row.fusion_strategy),
      dedupStrategy: row.dedup_strategy === 'fields' ? '按指定字段去重' : '完全相同去重',
      conflictPolicy: conflictPolicyLabel(row.conflict_policy),
      keepPolicy: keepLabel(row.keep_strategy),
      rowCount: row.row_count == null ? '-' : row.row_count,
      fusionTable: row.clean_table || '-',
      status: row.status === '20' ? '已完成' : '草稿',
      updateTime: row.last_updated_date || ''
    }))
  } catch {
    flowRows.value = []
  }
}

const executeFlow = async (row: any) => {
  if (!row?.flowId) return
  if (executing.value) {
    ElMessage.warning('流程正在执行中，请稍候')
    return
  }
  executing.value = true
  try {
    const res: any = await request.post({
      url: '/data/DedupFlowExecute.json',
      data: { flow_id: row.flowId }
    })
    const runId = res?.run_id
    if (!runId) throw new Error('未返回执行实例ID')
    currentRunId.value = runId
    runDialogVisible.value = true
  } catch {
    // 请求层已统一提示错误
  } finally {
    executing.value = false
  }
}

const openHistory = (row: any) => {
  if (!row?.flowId) return
  historyFlowId.value = row.flowId
  historyFlowName.value = row.ruleName
  historyVisible.value = true
}

const openRunProgress = (runId: string) => {
  if (!runId) return
  historyVisible.value = false
  currentRunId.value = runId
  runDialogVisible.value = true
}

const openCanvas = () => {
  canvasRef.value?.resetFlow()
  canvasVisible.value = true
}

const editFlow = async (row: any) => {
  if (!row?.flowId) return
  try {
    const res: any = await request.post({
      url: '/data/DedupFlowGet.json',
      data: { flow_id: row.flowId }
    })
    const detail = res?.data || res
    canvasRef.value?.openFlow(detail)
    canvasVisible.value = true
  } catch {
    // 请求层已统一提示错误
  }
}

/** 删除融合清洗流程 */
const deleteFlow = async (row: any) => {
  if (!row?.flowId) return
  try {
    await ElMessageBox.confirm(`确认删除规则「${row.ruleName}」吗？`, '删除确认', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await request.post({ url: '/data/DedupFlowDelete', data: { flow_id: row.flowId } })
    ElMessage.success('已删除')
    loadFlows()
  } catch {
    // 请求层已统一提示
  }
}

onMounted(loadFlows)
</script>

<template>
  <div class="dedup-page">
    <ResourcePage
      :config="config"
      @create="openCanvas"
      @execute="executeFlow"
      @edit="editFlow"
      @history="openHistory"
      @delete="deleteFlow"
    />
    <!-- 画布 mode=dedup，minimal：新增时只预置开始/结束节点；show-all-scenes：构件库展示三个分类 -->
    <DedupRuleCanvas
      ref="canvasRef"
      v-model="canvasVisible"
      mode="dedup"
      minimal
      show-all-scenes
      @saved="loadFlows"
    />
    <FlowRunProgressDialog v-model="runDialogVisible" :run-id="currentRunId" @finished="loadFlows" />
    <FlowRunHistoryDialog
      v-model="historyVisible"
      :flow-id="historyFlowId"
      :flow-name="historyFlowName"
      @open-run="openRunProgress"
    />
  </div>
</template>

<style scoped>
  .dedup-page {
    position: relative;
    height: calc(100vh - 119px);
    overflow: hidden;
  }

  .dedup-page :deep(.resource-page) {
    height: 100%;
  }
</style>

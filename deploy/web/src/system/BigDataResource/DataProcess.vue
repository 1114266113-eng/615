<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ResourcePage from './ResourcePage.vue'
import DedupRuleCanvas from './DedupRuleCanvas.vue'
import FlowRunProgressDialog from './FlowRunProgressDialog.vue'
import FlowRunHistoryDialog from './FlowRunHistoryDialog.vue'
import { dataProcessListConfig } from './configs'
import request from '@/utils/http'

/** 画布显隐与实例 */
const canvasVisible = ref(false)
const canvasRef = ref<InstanceType<typeof DedupRuleCanvas>>()

/** 数据加工流程列表（来自后端 BDST_PROCESS_FLOW） */
const flowRows = ref<any[]>([])
const executing = ref(false)

const config = computed(() => ({
  ...dataProcessListConfig,
  rows: flowRows.value,
  executing: executing.value
}))

/** 执行进度弹窗 */
const runDialogVisible = ref(false)
const currentRunId = ref('')

/** 执行记录弹窗 */
const historyVisible = ref(false)
const historyFlowId = ref('')
const historyFlowName = ref('')

/** 查询已保存的数据加工流程 */
const loadFlows = async () => {
  try {
    const res: any = await request.post({ url: '/data/ProcessFlowQuery', data: {} })
    const rows = Array.isArray(res) ? res : res?.data || []
    flowRows.value = rows.map((row: any) => ({
      flowId: row.flow_id,
      ruleName: row.flow_name,
      sourceTable: row.dataset_name || row.dataset_id || '',
      processType: row.dedup_strategy === 'sql' ? 'SQL 查询加工' : '规则加工',
      processFields: row.dedup_fields || '-',
      rowCount: row.row_count == null ? '-' : row.row_count,
      cleanTable: row.clean_table || '-',
      status: row.status === '20' ? '已完成' : '草稿',
      updateTime: row.last_updated_date || ''
    }))
  } catch {
    flowRows.value = []
  }
}

/** 打开画布新增加工流程 */
const openCanvas = () => {
  canvasRef.value?.resetFlow()
  canvasVisible.value = true
}

/** 编辑流程：加载已保存的流程配置并在画布中回显 */
const editFlow = async (row: any) => {
  if (!row?.flowId) return
  try {
    const res: any = await request.post({
      url: '/data/ProcessFlowGet',
      data: { flow_id: row.flowId }
    })
    canvasRef.value?.openFlow(res?.data || res)
    canvasVisible.value = true
  } catch {
    // 请求层已统一提示错误
  }
}

/** 执行数据加工流程 */
const executeFlow = async (row: any) => {
  if (!row?.flowId) return
  if (executing.value) {
    ElMessage.warning('流程正在执行中，请稍候')
    return
  }
  executing.value = true
  try {
    const res: any = await request.post({
      url: '/data/ProcessFlowExecute',
      data: { flow_id: row.flowId }
    })
    const runId = res?.run_id
    if (!runId) {
      throw new Error('未返回执行实例ID')
    }
    currentRunId.value = runId
    runDialogVisible.value = true
  } catch {
    // 请求层已统一提示错误
  } finally {
    executing.value = false
  }
}

/** 打开执行记录 */
const openHistory = (row: any) => {
  if (!row?.flowId) return
  historyFlowId.value = row.flowId
  historyFlowName.value = row.ruleName
  historyVisible.value = true
}

/** 从执行记录查看某次执行的进度 */
const openRunProgress = (runId: string) => {
  if (!runId) return
  historyVisible.value = false
  currentRunId.value = runId
  runDialogVisible.value = true
}

/** 删除流程定义 */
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
    await request.post({ url: '/data/ProcessFlowDelete', data: { flow_id: row.flowId } })
    ElMessage.success('已删除')
    loadFlows()
  } catch {
    // 请求层已统一提示
  }
}

onMounted(loadFlows)
</script>

<template>
  <div class="data-process-page">
    <ResourcePage
      :config="config"
      @create="openCanvas"
      @execute="executeFlow"
      @edit="editFlow"
      @history="openHistory"
      @delete="deleteFlow"
    />
    <DedupRuleCanvas
      ref="canvasRef"
      v-model="canvasVisible"
      minimal
      show-all-scenes
      flow-api="process"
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
  .data-process-page {
    position: relative;
    height: calc(100vh - 119px);
    overflow: hidden;
  }

  .data-process-page :deep(.resource-page) {
    height: 100%;
  }
</style>

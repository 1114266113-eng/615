<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ResourcePage from './ResourcePage.vue'
import DedupRuleCanvas from './DedupRuleCanvas.vue'
import FlowRunProgressDialog from './FlowRunProgressDialog.vue'
import FlowRunHistoryDialog from './FlowRunHistoryDialog.vue'
import { dedupRuleListConfig } from './configs'
import request from '@/utils/http'

/** 流程画布显隐与实例 */
const canvasVisible = ref(false)
const canvasRef = ref<InstanceType<typeof DedupRuleCanvas>>()

/** 去重流程列表（来自后端 BDST_DEDUP_FLOW） */
const flowRows = ref<any[]>([])

const config = computed(() => ({
  ...dedupRuleListConfig,
  rows: flowRows.value,
  executing: executing.value
}))

/** 流程执行中（避免重复点击） */
const executing = ref(false)

/** 执行进度弹窗 */
const runDialogVisible = ref(false)
const currentRunId = ref('')

/** 执行记录弹窗 */
const historyVisible = ref(false)
const historyFlowId = ref('')
const historyFlowName = ref('')

const strategyLabel = (value: string) => {
  if (value === 'llm') return '大模型清洗'
  if (value === 'complex') return '复杂规则清洗'
  return value === 'fields' ? '按指定字段去重' : '完全相同记录去重'
}
const keepLabel = (value: string) => {
  if (!value) return '-'
  return value === 'earliest' ? '保留最早一条' : '保留最新一条'
}

/** 查询已保存的去重流程 */
const loadFlows = async () => {
  try {
    const res: any = await request.post({ url: '/data/DedupFlowQuery.json', data: {} })
    const rows = Array.isArray(res) ? res : res?.data || []
    flowRows.value = rows.map((row: any) => ({
      flowId: row.flow_id,
      ruleName: row.flow_name,
      sourceTable: row.dataset_name || row.dataset_id || '',
      dedupStrategy: strategyLabel(row.dedup_strategy),
      dedupKeys: row.dedup_fields || '-',
      keepPolicy: keepLabel(row.keep_strategy),
      rowCount: row.row_count == null ? '-' : row.row_count,
      cleanTable: row.clean_table || '-',
      status: row.status === '20' ? '已完成' : '草稿',
      updateTime: row.last_updated_date || ''
    }))
  } catch {
    flowRows.value = []
  }
}

/** 执行去重流程 */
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

const openCanvas = () => {
  canvasRef.value?.resetFlow()
  canvasVisible.value = true
}

/** 编辑流程：加载已保存的流程配置并在画布中回显 */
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
    <!-- 相对定位容器：画布只撑满当前页面内容区，不覆盖系统菜单与顶部导航 -->
    <ResourcePage
      :config="config"
      @create="openCanvas"
      @execute="executeFlow"
      @edit="editFlow"
      @history="openHistory"
      @delete="deleteFlow"
    />
    <DedupRuleCanvas ref="canvasRef" v-model="canvasVisible" @saved="loadFlows" />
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

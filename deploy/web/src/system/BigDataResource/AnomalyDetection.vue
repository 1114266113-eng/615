<script setup lang="ts">
  import { computed, onMounted, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import ResourcePage from './ResourcePage.vue'
  import DedupRuleCanvas from './DedupRuleCanvas.vue'
  import FlowRunProgressDialog from './FlowRunProgressDialog.vue'
  import FlowRunHistoryDialog from './FlowRunHistoryDialog.vue'
  import request from '@/utils/http'

  const detectTypeOptions = [
    { value: 'not_null', label: '非空校验' },
    { value: 'range', label: '值域检测' },
    { value: 'enum', label: '枚举校验' },
    { value: 'three_sigma', label: '3σ 离群点' },
    { value: 'boxplot', label: '箱线图离群点' },
    { value: 'llm', label: '大模型清洗' },
    { value: 'complex', label: '复杂规则清洗' }
  ]
  const detectTypeLabel = (value: string) =>
    detectTypeOptions.find((item) => item.value === value)?.label || value || '-'

  /** 流程列表（来自后端 BDST_ANOMALY_FLOW） */
  const flowRows = ref<any[]>([])
  const executing = ref(false)

  const config = computed(() => ({
    title: '异常检测',
    description:
      '以流程画布的方式配置异常检测规则：选择目标资料集与检测字段，配置检测方法，执行后异常记录写入结果表并生成检测效果追踪。',
    listTitle: '异常检测规则列表',
    actionLabel: '新增检测规则',
    customCreate: true,
    customExecute: true,
    customEdit: true,
    customDelete: true,
    nameKey: 'ruleName',
    statusKey: 'status',
    tip: '点击「新增检测规则」打开流程画布；保存后可在列表执行并查看异常检测效果追踪',
    columns: [
      { key: 'ruleName', label: '规则名称', minWidth: 180 },
      { key: 'sourceTable', label: '目标资料集', width: 160 },
      { key: 'fieldName', label: '检测字段', minWidth: 140 },
      { key: 'detectType', label: '检测方法', width: 140 },
      { key: 'rowCount', label: '检测行数', width: 100 },
      { key: 'anomalyCount', label: '异常行数', width: 100 },
      { key: 'status', label: '状态', width: 90, tag: true },
      { key: 'updateTime', label: '更新时间', width: 170 }
    ],
    queryFields: [
      { key: 'ruleName', label: '规则名称' },
      { key: 'detectType', label: '检测方法', type: 'select', options: detectTypeOptions.map((i) => i.label) },
      { key: 'status', label: '状态', type: 'select', options: ['草稿', '已完成'] }
    ],
    dialogFields: [],
    rowActions: ['编辑', '执行', '执行记录', '删除'],
    executing: executing.value,
    rows: flowRows.value
  }))

  const loadFlows = async () => {
    try {
      const res: any = await request.post({ url: '/data/AnomalyFlowQuery', data: {} })
      const rows = Array.isArray(res) ? res : res?.data || []
      flowRows.value = rows.map((row: any) => ({
        flowId: row.flow_id,
        ruleName: row.flow_name,
        sourceTable: row.dataset_name || row.dataset_id || '-',
        fieldName: row.field_name || row.field_code || '-',
        detectType: detectTypeLabel(row.detect_type),
        rowCount: row.row_count == null ? '-' : row.row_count,
        anomalyCount: row.anomaly_count == null ? '-' : row.anomaly_count,
        status: row.status === '20' ? '已完成' : '草稿',
        updateTime: row.last_updated_date || '',
        _raw: row
      }))
    } catch {
      flowRows.value = []
    }
  }

  // ==================== 画布 ====================

  const canvasVisible = ref(false)
  const canvasRef = ref<InstanceType<typeof DedupRuleCanvas>>()

  const openCreate = () => {
    canvasRef.value?.resetFlow()
    canvasVisible.value = true
  }

  const editFlow = async (row: any) => {
    const flowId = row?.flowId || row?._raw?.flow_id
    if (!flowId) return
    try {
      const res: any = await request.post({ url: '/data/AnomalyFlowGet', data: { flow_id: flowId } })
      const detail = res?.data || res
      canvasRef.value?.openFlow(detail)
      canvasVisible.value = true
    } catch {
      // 请求层已统一提示
    }
  }

  // ==================== 执行进度 / 历史 ====================

  const runDialogVisible = ref(false)
  const currentRunId = ref('')
  const historyVisible = ref(false)
  const historyFlowId = ref('')
  const historyFlowName = ref('')

  const executeFlow = async (row: any) => {
    const flowId = row?.flowId || row?._raw?.flow_id
    if (!flowId || executing.value) return
    executing.value = true
    try {
      const res: any = await request.post({ url: '/data/AnomalyExecute', data: { flow_id: flowId } })
      if (!res?.run_id) throw new Error('未返回执行实例ID')
      currentRunId.value = res.run_id
      runDialogVisible.value = true
    } catch {
      // 请求层已统一提示
    } finally {
      executing.value = false
    }
  }

  const openHistory = (row: any) => {
    historyFlowId.value = row?.flowId || row?._raw?.flow_id
    historyFlowName.value = row?.ruleName || ''
    historyVisible.value = true
  }

  const openRunProgress = (runId: string) => {
    historyVisible.value = false
    currentRunId.value = runId
    runDialogVisible.value = true
  }

  const deleteFlow = async (row: any) => {
    const flowId = row?.flowId || row?._raw?.flow_id
    if (!flowId) return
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
      await request.post({ url: '/data/AnomalyFlowDelete', data: { flow_id: flowId } })
      ElMessage.success('已删除')
      loadFlows()
    } catch {
      // 请求层已统一提示
    }
  }

  onMounted(loadFlows)
</script>

<template>
  <div class="anomaly-page">
    <ResourcePage
      :config="config"
      @create="openCreate"
      @edit="editFlow"
      @execute="executeFlow"
      @history="openHistory"
      @delete="deleteFlow"
    />
    <DedupRuleCanvas ref="canvasRef" v-model="canvasVisible" mode="anomaly" @saved="loadFlows" />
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
  .anomaly-page {
    position: relative;
    height: calc(100vh - 119px);
    overflow: hidden;
  }
  .anomaly-page :deep(.resource-page) {
    height: 100%;
  }
</style>

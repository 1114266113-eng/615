<script setup lang="ts">
  import { computed, onMounted, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import ResourcePage from './ResourcePage.vue'
  import DedupRuleCanvas from './DedupRuleCanvas.vue'
  import FlowRunProgressDialog from './FlowRunProgressDialog.vue'
  import FlowRunHistoryDialog from './FlowRunHistoryDialog.vue'
  import request from '@/utils/http'

  const transformTypeOptions = [
    { value: 'type', label: '类型转换' },
    { value: 'format', label: '格式标准化' },
    { value: 'unit', label: '单位换算' },
    { value: 'map', label: '编码映射' },
    { value: 'date', label: '日期格式化' },
    { value: 'precision', label: '数值精度' },
    { value: 'llm', label: '大模型清洗' },
    { value: 'complex', label: '复杂规则清洗' }
  ]
  const typeLabel = (value: string) =>
    transformTypeOptions.find((item) => item.value === value)?.label || value || '-'
  const writeModeLabel = (value: string) => (value === 'append' ? '冗余新增字段' : '替换原字段')

  /** 流程列表（来自后端 BDST_TRANSFORM_FLOW） */
  const flowRows = ref<any[]>([])
  const executing = ref(false)

  const config = computed(() => ({
    title: '格式转换',
    description:
      '以流程画布的方式配置格式转换规则：选择目标资料集与字段，配置转换方式，执行后结果写入清洗表并生成转换效果追踪。',
    listTitle: '转换规则列表',
    actionLabel: '新增转换规则',
    customCreate: true,
    customExecute: true,
    customEdit: true,
    customDelete: true,
    nameKey: 'ruleName',
    statusKey: 'status',
    tip: '点击「新增转换规则」打开流程画布；保存后可在列表执行并查看转换效果追踪',
    columns: [
      { key: 'ruleName', label: '规则名称', minWidth: 180 },
      { key: 'sourceTable', label: '目标资料集', width: 160 },
      { key: 'transformType', label: '转换类型', width: 120 },
      { key: 'sourceField', label: '源字段', minWidth: 130 },
      { key: 'targetField', label: '目标字段', minWidth: 130 },
      { key: 'writeMode', label: '写入方式', width: 120 },
      { key: 'changedRows', label: '变更行数', width: 100 },
      { key: 'status', label: '状态', width: 90, tag: true },
      { key: 'updateTime', label: '更新时间', width: 170 }
    ],
    queryFields: [
      { key: 'ruleName', label: '规则名称' },
      { key: 'transformType', label: '转换类型', type: 'select', options: transformTypeOptions.map((i) => i.label) },
      { key: 'status', label: '状态', type: 'select', options: ['草稿', '已完成'] }
    ],
    dialogFields: [],
    rowActions: ['编辑', '执行', '执行记录', '删除'],
    executing: executing.value,
    rows: flowRows.value
  }))

  const loadFlows = async () => {
    try {
      const res: any = await request.post({ url: '/data/TransformFlowQuery', data: {} })
      const rows = Array.isArray(res) ? res : res?.data || []
      flowRows.value = rows.map((row: any) => ({
        flowId: row.flow_id,
        ruleName: row.flow_name,
        sourceTable: row.dataset_name || row.dataset_id || '-',
        transformType: typeLabel(row.transform_type),
        sourceField: row.source_field || '-',
        targetField: row.target_field || '-',
        writeMode: writeModeLabel(row.write_mode),
        changedRows: row.changed_rows == null ? '-' : row.changed_rows,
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
      const res: any = await request.post({ url: '/data/TransformFlowGet', data: { flow_id: flowId } })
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
      const res: any = await request.post({ url: '/data/TransformExecute', data: { flow_id: flowId } })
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
      await request.post({ url: '/data/TransformFlowDelete', data: { flow_id: flowId } })
      ElMessage.success('已删除')
      loadFlows()
    } catch {
      // 请求层已统一提示
    }
  }

  onMounted(loadFlows)
</script>

<template>
  <div class="transform-page">
    <ResourcePage
      :config="config"
      @create="openCreate"
      @edit="editFlow"
      @execute="executeFlow"
      @history="openHistory"
      @delete="deleteFlow"
    />
    <DedupRuleCanvas ref="canvasRef" v-model="canvasVisible" mode="transform" @saved="loadFlows" />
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
  .transform-page {
    position: relative;
    height: calc(100vh - 119px);
    overflow: hidden;
  }
  .transform-page :deep(.resource-page) {
    height: 100%;
  }
</style>

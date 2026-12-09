<script setup lang="ts">
  import { computed, onMounted, ref } from 'vue'
  import ResourcePage from './ResourcePage.vue'
  import request from '@/utils/http'

  const rows = ref<any[]>([])
  const loading = ref(false)

  const dedupStrategyLabel = (value: string) => {
    if (value === 'llm') return '大模型清洗'
    if (value === 'complex') return '复杂规则清洗'
    return value === 'fields' ? '按指定字段去重' : '完全相同记录去重'
  }
  const keepLabel = (value: string) => (value === 'earliest' ? '保留最早' : value ? '保留最新' : '')
  const transformTypeLabel = (value: string) => {
    const map: Record<string, string> = {
      type: '类型转换',
      format: '格式标准化',
      unit: '单位换算',
      map: '编码映射',
      date: '日期格式化',
      precision: '数值精度',
      llm: '大模型清洗',
      complex: '复杂规则清洗'
    }
    return map[value] || value || '-'
  }
  const writeModeLabel = (value: string) => (value === 'append' ? '冗余新增' : '替换原字段')
  const detectTypeLabel = (value: string) => {
    const map: Record<string, string> = {
      not_null: '非空校验',
      range: '值域检测',
      enum: '枚举校验',
      three_sigma: '3σ 离群点',
      boxplot: '箱线图离群点',
      llm: '大模型清洗',
      complex: '复杂规则清洗'
    }
    return map[value] || value || '-'
  }

  const loadRows = async () => {
    loading.value = true
    const merged: any[] = []
    try {
      const res: any = await request.post({ url: '/data/DedupFlowQuery.json', data: {} })
      const flows = Array.isArray(res) ? res : res?.data || []
      flows.forEach((row: any) => {
        merged.push({
          componentName: row.flow_name || row.flow_id,
          componentType: '去重构件',
          sourceTable: row.dataset_name || row.dataset_id || '-',
          ruleSummary: row.dedup_strategy === 'complex'
            ? '复杂规则清洗'
            : row.dedup_strategy === 'llm'
              ? '服务 + 大模型清洗'
              : `${dedupStrategyLabel(row.dedup_strategy)} · ${row.dedup_fields || '全部字段'} · ${keepLabel(row.keep_strategy)}`,
          status: row.status === '20' ? '已完成' : '草稿',
          description: row.description || '',
          updateTime: row.last_updated_date || '',
          flowId: row.flow_id
        })
      })
    } catch {
      // 单个类型加载失败不影响其他类型展示
    }
    try {
      const res: any = await request.post({ url: '/data/TransformFlowQuery', data: {} })
      const flows = Array.isArray(res) ? res : res?.data || []
      flows.forEach((row: any) => {
        const type = row.transform_type
        merged.push({
          componentName: row.flow_name || row.flow_id,
          componentType: '转换构件',
          sourceTable: row.dataset_name || row.dataset_id || '-',
          ruleSummary: (type === 'llm' || type === 'complex')
            ? transformTypeLabel(type)
            : `${transformTypeLabel(type)} · ${row.source_field || '-'} → ${row.target_field || '-'} · ${writeModeLabel(row.write_mode)}`,
          status: row.status === '20' ? '已完成' : '草稿',
          description: row.description || '',
          updateTime: row.last_updated_date || '',
          flowId: row.flow_id
        })
      })
    } catch {
      // 单个类型加载失败不影响其他类型展示
    }
    try {
      const res: any = await request.post({ url: '/data/AnomalyFlowQuery', data: {} })
      const flows = Array.isArray(res) ? res : res?.data || []
      flows.forEach((row: any) => {
        const type = row.detect_type
        merged.push({
          componentName: row.flow_name || row.flow_id,
          componentType: '异常检测构件',
          sourceTable: row.dataset_name || row.dataset_id || '-',
          ruleSummary: (type === 'llm' || type === 'complex')
            ? detectTypeLabel(type)
            : `${detectTypeLabel(type)} · ${row.field_name || row.field_code || '-'}`,
          status: row.status === '20' ? '已完成' : '草稿',
          description: row.description || '',
          updateTime: row.last_updated_date || '',
          flowId: row.flow_id
        })
      })
    } catch {
      // 单个类型加载失败不影响其他类型展示
    }
    merged.sort((a, b) => String(b.updateTime).localeCompare(String(a.updateTime)))
    rows.value = merged
    loading.value = false
  }

  const config = computed(() => ({
    title: '构件管理',
    description: '统一展示数据去重、格式转换、异常检测三类清洗规则构件，规则在各自页面通过流程画布创建和执行。',
    listTitle: '清洗规则构件列表',
    actionLabel: '新增构件',
    hideCreate: true,
    nameKey: 'componentName',
    statusKey: 'status',
    tip: '规则在各自页面通过流程画布创建和执行，点击「查看详情」可查看规则说明',
    columns: [
      { key: 'componentName', label: '规则名称', minWidth: 200 },
      {
        key: 'componentType',
        label: '构件类型',
        width: 130,
        tag: true,
        tagMap: { 去重构件: 'success', 转换构件: 'primary', 异常检测构件: 'warning' }
      },
      { key: 'sourceTable', label: '目标资料集', width: 170 },
      { key: 'ruleSummary', label: '规则摘要', minWidth: 260 },
      { key: 'status', label: '状态', width: 90, tag: true },
      { key: 'updateTime', label: '更新时间', width: 170 }
    ],
    queryFields: [
      { key: 'componentName', label: '规则名称' },
      {
        key: 'componentType',
        label: '构件类型',
        type: 'select',
        options: ['去重构件', '转换构件', '异常检测构件']
      },
      { key: 'status', label: '状态', type: 'select', options: ['草稿', '已完成'] }
    ],
    dialogFields: [
      { key: 'componentName', label: '规则名称', span: 12 },
      { key: 'componentType', label: '构件类型', type: 'select', options: ['去重构件', '转换构件', '异常检测构件'], span: 12 },
      { key: 'sourceTable', label: '目标资料集', span: 12 },
      { key: 'status', label: '状态', span: 12 },
      { key: 'ruleSummary', label: '规则摘要', span: 24 },
      { key: 'description', label: '规则说明', type: 'textarea', span: 24 },
      { key: 'updateTime', label: '更新时间', span: 12 }
    ],
    rowActions: ['查看详情'],
    rows: rows.value
  }))

  onMounted(loadRows)
</script>

<template>
  <div v-loading="loading" class="component-manage">
    <ResourcePage :config="config" />
  </div>
</template>

<style scoped>
  .component-manage {
    height: 100%;
  }
  .component-manage :deep(.resource-page) {
    height: 100%;
  }
</style>

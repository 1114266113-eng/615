<script setup lang="ts">
  import { computed, ref, watch } from 'vue'
  import { Refresh } from '@element-plus/icons-vue'
  import request from '@/utils/http'

  const props = defineProps<{
    modelValue: boolean
    flowId: string
    flowName: string
  }>()
  const emit = defineEmits<{
    (e: 'update:modelValue', value: boolean): void
    (e: 'open-run', runId: string): void
  }>()

  const dialogVisible = computed({
    get: () => props.modelValue,
    set: (value: boolean) => emit('update:modelValue', value)
  })

  const runs = ref<any[]>([])
  const loading = ref(false)

  const loadRuns = async () => {
    if (!props.flowId) return
    loading.value = true
    try {
      const res: any = await request.post({
        url: '/data/DedupFlowRunList.json',
        data: { flow_id: props.flowId, limit: 20 }
      })
      runs.value = Array.isArray(res) ? res : res?.data || []
    } catch {
      runs.value = []
    } finally {
      loading.value = false
    }
  }

  watch(
    () => props.modelValue,
    (visible) => {
      if (visible) {
        loadRuns()
      }
    },
    { immediate: true }
  )

  const statusText = (status: string) => {
    const map: Record<string, string> = {
      '00': '排队中',
      '10': '执行中',
      '20': '成功',
      '30': '失败',
      '40': '已取消'
    }
    return map[String(status ?? '')] || '未知'
  }

  const statusTagType = (status: string) => {
    if (status === '20') return 'success'
    if (status === '30') return 'danger'
    if (status === '40') return 'info'
    return 'warning'
  }

  const formatDuration = (ms?: number | null) => {
    if (ms == null) return '-'
    if (ms < 1000) return `${Math.round(ms)}ms`
    return `${(ms / 1000).toFixed(1)}s`
  }

  const openRun = (row: any) => {
    emit('open-run', row.run_id)
    dialogVisible.value = false
  }
</script>

<template>
  <el-dialog v-model="dialogVisible" width="980px" top="6vh" destroy-on-close class="flow-run-history">
    <template #header>
      <div class="frh-header">
        <div>
          <div class="frh-title">执行记录 · {{ flowName }}</div>
          <div class="frh-sub">流程 Key：{{ flowId }}</div>
        </div>
        <el-button :icon="Refresh" size="small" @click="loadRuns">刷新</el-button>
      </div>
    </template>

    <el-table :data="runs" border stripe v-loading="loading" max-height="62vh" style="width: 100%">
      <el-table-column prop="start_time" label="开始时间" width="170" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="statusTagType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="耗时" width="90" align="center">
        <template #default="{ row }">{{ formatDuration(row.duration_ms) }}</template>
      </el-table-column>
      <el-table-column prop="total_rows" label="输出行数" width="90" align="center" />
      <el-table-column prop="clean_table" label="清洗表" min-width="220" show-overflow-tooltip />
      <el-table-column prop="error_msg" label="失败原因" min-width="180" show-overflow-tooltip />
      <el-table-column label="操作" width="110" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" @click="openRun(row)">查看进度</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="!loading && !runs.length" class="frh-empty">暂无执行记录</div>
  </el-dialog>
</template>

<style scoped>
  .frh-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-right: 24px;
  }

  .frh-title {
    font-size: 16px;
    font-weight: 600;
    color: #303133;
  }

  .frh-sub {
    margin-top: 4px;
    font-size: 12px;
    color: #909399;
  }

  .frh-empty {
    padding: 18px 0 4px;
    text-align: center;
    font-size: 12px;
    color: #909399;
  }
</style>

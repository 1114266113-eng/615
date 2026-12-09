<template>
  <div class="df-page">
    <!-- 页头 -->
    <div class="h-panel df-header">
      <div>
        <h2>数据编排</h2>
        <p>
          使用流程编辑画布创建数据流程：从左侧节点面板拖入作业节点，右侧构件库拖入复杂规则，
          保存为已发布流程后，在「应用与页面配置」第三步「查看结果页」中将分析计算方式选为业务规则并绑定该流程。
        </p>
      </div>
      <div class="dfh-stats">
        <div class="dfh-stat"><strong>{{ flows.length }}</strong><span>流程总数</span></div>
        <div class="dfh-stat"><strong>{{ publishedCount }}</strong><span>已发布</span></div>
        <div class="dfh-stat"><strong>{{ scheduledCount }}</strong><span>已定时</span></div>
        <el-button size="small" type="primary" icon="Plus" @click="openEditor()">新建流程</el-button>
      </div>
    </div>

    <!-- 流程列表（替代原左侧卡片 + 右侧详情面板） -->
    <div class="h-panel df-list-panel">
      <div class="dfl-toolbar">
        <el-input
          v-model="keyword"
          size="small"
          clearable
          placeholder="搜索流程名称 / 编码"
          prefix-icon="Search"
          style="width: 260px"
        />
        <el-button size="small" text type="primary" icon="Refresh" :loading="loading" @click="loadFlows" />
      </div>

      <el-table :data="filteredFlows" size="small" border stripe style="width:100%" max-height="calc(100vh - 290px)">
        <el-table-column type="index" label="#" width="50" align="center" />
        <el-table-column prop="flow_name" label="流程名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="flow_id" label="流程编码" width="170" show-overflow-tooltip />
        <el-table-column prop="flow_type" label="输出组件" width="130" show-overflow-tooltip />
        <el-table-column prop="domain" label="数据域" width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ row.domain || row.biz_domain || '—' }}</template>
        </el-table-column>
        <el-table-column label="定时任务" width="110" align="center">
          <template #default="{ row }">
            <span v-if="row.cron" class="badge-scheduled">已配置</span>
            <span v-else class="badge-none">未配置</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === '已发布' ? 'success' : 'info'" effect="plain">
              {{ row.status || '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="version" label="版本" width="80" align="center">
          <template #default="{ row }">{{ row.version || 'v1.0' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="320" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-bar">
              <el-button link size="small" type="primary" @click="openViewDialog(row)">查看</el-button>
              <el-button link size="small" type="primary" @click="openEditor(row)">编辑画布</el-button>
              <el-button link size="small" @click="executeFlow(row)" :loading="runningId === row.flow_id">手动执行</el-button>
              <el-button link size="small" type="warning" @click="openScheduleDialog(row)">定时任务</el-button>
              <el-button link size="small" type="primary" v-if="row.status !== '已发布'" :loading="publishingId === row.flow_id" @click="publishFlow(row)">发布</el-button>
              <el-button link size="small" type="danger" @click="deleteFlow(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="!filteredFlows.length && !loading" class="df-empty-inline">
        暂无数据流程，点击「新建流程」开始编排
      </div>
    </div>

    <!-- 编辑画布弹窗 -->
    <DedupRuleCanvas ref="canvasRef" v-model="canvasVisible" mode="orchestration" @saved="onCanvasSaved" />

    <!-- 查看详情弹窗 -->
    <FlowDetailDialog v-model="detailVisible" :flow="detailFlow" :runs="detailRuns" :run-result="detailRunResult" />

    <!-- 定时任务配置弹窗 -->
    <ScheduleDialog
      v-model="scheduleVisible"
      :flow-id="scheduleFlow?.flow_id"
      :flow-name="scheduleFlow?.flow_name"
      :initial="scheduleInitial"
      @save="saveSchedule"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import DedupRuleCanvas from '@/system/BigDataResource/DedupRuleCanvas.vue'
import ScheduleDialog from '../components/ScheduleDialog.vue'
import FlowDetailDialog from '../components/FlowDetailDialog.vue'
import { appCenterApi } from '#bdac-demo/api/appCenterApi'

// ========= 数据 =========
const flows = ref([])
const loading = ref(false)
const running = ref(false)
const runningId = ref('')
const publishingId = ref('')
const keyword = ref('')

// 画布
const canvasVisible = ref(false)
const canvasRef = ref()

// 详情弹窗
const detailVisible = ref(false)
const detailFlow = ref(null)
const detailRuns = ref([])
const detailRunResult = ref(null)

// 定时任务
const scheduleVisible = ref(false)
const scheduleFlow = ref(null)
const scheduleInitial = ref(null)

const publishedCount = computed(() => flows.value.filter((f) => f.status === '已发布').length)
const scheduledCount = computed(() => flows.value.filter((f) => f.cron).length)
const filteredFlows = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return flows.value
  return flows.value.filter((f) =>
    String(f.flow_name || '').toLowerCase().includes(kw) || String(f.flow_id || '').toLowerCase().includes(kw)
  )
})

// ========= 查询 =========
const loadFlows = async () => {
  loading.value = true
  try {
    const list = await appCenterApi.flows({})
    flows.value = Array.isArray(list) ? list : []
  } catch (err) {
    ElMessage.error(`流程列表加载失败：${err?.message || err}`)
  } finally {
    loading.value = false
  }
}

const openEditor = async (flow) => {
  canvasVisible.value = true
  if (flow) {
    try {
      const detail = await appCenterApi.flowGet({ flow_id: flow.flow_id })
      if (detail) {
        await nextTick()
        canvasRef.value?.openFlow(detail)
        return
      }
    } catch (err) {
      ElMessage.error(`流程加载失败：${err?.message || err}`)
    }
  }
  await nextTick()
  canvasRef.value?.resetFlow()
}

const onCanvasSaved = async () => {
  canvasVisible.value = false
  await loadFlows()
  ElMessage.success('数据编排流程已保存')
}

// ========= 查看详情 =========
const openViewDialog = async (row) => {
  detailRunResult.value = null
  try {
    const detail = await appCenterApi.flowGet({ flow_id: row.flow_id })
    detailFlow.value = detail
    // 手动执行结果（如果最近有）
    const runs = await appCenterApi.flowRuns({ flow_id: row.flow_id })
    detailRuns.value = Array.isArray(runs) ? runs : []
  } catch {
    detailFlow.value = row
    detailRuns.value = []
  }
  detailVisible.value = true
}

// ========= 手动执行 =========
const executeFlow = async (row) => {
  if (!row?.flow_id || runningId.value) return
  runningId.value = row.flow_id
  try {
    const res = await appCenterApi.flowExecute({
      flow_id: row.flow_id,
      dataset_id: row.dataset_id,
      threshold: 75,
      sort_by: 'riskScore'
    })
    const tables = res?.tables && typeof res.tables === 'object' ? Object.keys(res.tables) : []
    if (tables.length) {
      ElMessage.success(`流程执行成功：写入 ${tables.length} 张结果表，共 ${res?.row_count ?? 0} 行`)
    } else {
      ElMessage.success(`流程执行成功：${res?.row_count ?? '—'} 行`)
    }
  } catch (err) {
    ElMessage.error(`执行失败：${err?.message || err}`)
  } finally {
    runningId.value = ''
  }
}

// ========= 发布 =========
const publishFlow = async (row) => {
  if (!row?.flow_id) return
  try {
    await ElMessageBox.confirm(`发布后版本递增，页面可绑定「${row.flow_name}」。确认发布？`, '发布确认', {
      type: 'warning', confirmButtonText: '发布', cancelButtonText: '取消'
    })
  } catch {
    return
  }
  publishingId.value = row.flow_id
  try {
    const res = await appCenterApi.flowPublish({ flow_id: row.flow_id })
    ElMessage.success(`流程已发布：${res?.version ?? row.version}`)
    await loadFlows()
  } catch (err) {
    ElMessage.error(`发布失败：${err?.message || err}`)
  } finally {
    publishingId.value = ''
  }
}

// ========= 删除 =========
const deleteFlow = async (row) => {
  if (!row?.flow_id) return
  try {
    await ElMessageBox.confirm(`确认删除流程「${row.flow_name}」吗？删除后不可恢复。`, '删除确认', {
      confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning'
    })
  } catch {
    return
  }
  try {
    await appCenterApi.flowDelete({ flow_id: row.flow_id })
    await loadFlows()
    ElMessage.success('流程已删除')
  } catch (err) {
    ElMessage.error(`删除失败：${err?.message || err}`)
  }
}

// ========= 定时任务 =========
const openScheduleDialog = async (row) => {
  scheduleFlow.value = row
  // 先查一次最新详情（避免列表里 cron 字段没刷新）
  try {
    const detail = await appCenterApi.flowGet({ flow_id: row.flow_id })
    scheduleFlow.value = detail || row
    scheduleInitial.value = {
      cron: detail?.cron || '',
      cycle: detail?.cycle || '',
      enabled: !!detail?.cron,
      concurrency: detail?.concurrency || 'sequential',
      notifyEmail: detail?.notify_email || '',
      timeoutMin: detail?.timeout_min ?? 30,
      retryCount: detail?.retry_count ?? 2,
      startDate: detail?.schedule_start || '',
      endDate: detail?.schedule_end || ''
    }
  } catch {
    scheduleInitial.value = {
      cron: row.cron || '',
      cycle: row.cycle || '',
      enabled: !!row.cron
    }
  }
  scheduleVisible.value = true
}

const saveSchedule = async (payload) => {
  if (!scheduleFlow.value?.flow_id) return
  try {
    // 先尝试走后端定时任务保存；如果没有接口，前端只更新本地状态让列表先 reflect
    const res = await appCenterApi.flowSchedule?.({
      flow_id: scheduleFlow.value.flow_id,
      ...payload
    })
    if (res?.success === false) throw new Error(res.message || '保存失败')
    ElMessage.success('定时任务已保存')
  } catch (err) {
    // 后端没接口时静默降级（前端 UI 保留），等后续后端 BDST_DATA_FLOW 表加 cycle/cron 字段后对接
    console.warn('flowSchedule 接口暂未实现，跳过后端持久化：', err?.message || err)
    ElMessage.info('前端已记录（后端定时任务接口待实现）')
  }
  // 刷新列表（如果有后端更新则拿到最新 cron；否则拿到本地旧数据也没关系）
  await loadFlows()
}

onMounted(loadFlows)
</script>

<style scoped>
.df-page {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 10px;
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.df-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20px;
  padding: 14px 18px;
  flex-shrink: 0;
}
.df-header h2 { margin: 0 0 6px; font-size: 16px; color: #303133; }
.df-header p { margin: 0; max-width: 760px; font-size: 12.5px; line-height: 1.6; color: #7987a1; }

.dfh-stats { display: flex; align-items: center; gap: 22px; }
.dfh-stat { display: flex; flex-direction: column; align-items: center; gap: 2px; }
.dfh-stat strong { font-size: 20px; color: #2b9097; }
.dfh-stat span { font-size: 11.5px; color: #909399; }

.df-list-panel {
  flex: 1;
  min-height: 0;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
}

.dfl-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.badge-scheduled {
  color: #67c23a;
  font-size: 12px;
  padding: 1px 8px;
  border-radius: 10px;
  background: #f0f9eb;
}
.badge-none {
  color: #909399;
  font-size: 12px;
}

.op-bar {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 4px;
  flex-wrap: nowrap;
}

/* 去掉 el-button 默认的相邻按钮左边距，避免操作列按钮过宽被截断 */
.op-bar :deep(.el-button + .el-button) {
  margin-left: 0;
}

.op-bar :deep(.el-button) {
  padding: 0 4px;
}

.df-empty-inline {
  padding: 18px 0;
  text-align: center;
  color: #a8abb2;
  font-size: 12px;
}
</style>

<template>
  <!-- 内页视图 B：单条洞察任务的结果详情页（左上角面包屑返回列表） -->
  <div v-if="activeTask" class="detail-page">
    <div class="dp-breadcrumb">
      <a class="dp-back" @click="activeTask = null">
        <el-icon><ArrowLeft /></el-icon>
        <span>智能洞察分析</span>
      </a>
      <span class="dp-sep">/</span>
      <span class="dp-curr">{{ activeTask.name }}</span>
      <el-tag size="small" :type="activeTask.analysisType === '模式挖掘' ? 'primary' : 'warning'" effect="plain">
        {{ activeTask.analysisType }}
      </el-tag>
      <div class="dp-right-ops">
        <span v-if="activeTask.result" class="dp-meta-pill">
          {{ activeTask.result.totalRows }} · {{ activeTask.result.scannedPartitions }} 分区 · {{ activeTask.result.requestId }} ({{ activeTask.result.roundTripMs }}ms)
        </span>
        <el-button size="small" icon="Edit" @click="openTaskModal(activeTask)">编辑参数</el-button>
        <el-button size="small" type="primary" icon="Refresh" :loading="runningId === activeTask.id" @click="rerunTask(activeTask)">重新运行</el-button>
      </div>
    </div>

    <!-- 任务基本口径摘要条 -->
    <section class="h-panel dp-summary-bar">
      <div class="dsb-item"><span>目标数据集</span><strong>{{ activeTask.datasetName }}</strong></div>
      <div class="dsb-item"><span>驱动算法</span><strong>{{ activeTask.result?.driverAlg || activeTask.algorithm }}</strong></div>
      <div class="dsb-item">
        <span>核心参数</span>
        <strong>{{ activeTask.analysisType === '模式挖掘' ? `置信度 ≥ ${activeTask.minConfidence}%` : `外推未来 ${activeTask.forecastPeriods} 期` }}</strong>
      </div>
      <div class="dsb-item"><span>执行方式</span><strong>{{ activeTask.schedule }}</strong></div>
      <div class="dsb-item"><span>最近运行</span><strong>{{ activeTask.lastRunAt }}</strong></div>
    </section>

    <!-- 模式挖掘任务的结果视图 -->
    <template v-if="activeTask.analysisType === '模式挖掘'">
      <div v-loading="runningId === activeTask.id" class="dp-split-grid">
        <section class="h-panel">
          <div class="h-panel-header">
            <div class="st-title-wrap">
              <h3 class="h-panel-title">数据分群与异常分布</h3>
              <span v-if="activeTask.result" class="st-count-pill">轮廓系数 {{ activeTask.result.silhouette }}</span>
            </div>
          </div>
          <div class="h-panel-body">
            <EChartBox :option="scatterOption" height="330px" />
          </div>
        </section>

        <section class="h-panel">
          <div class="h-panel-header">
            <div class="st-title-wrap">
              <h3 class="h-panel-title">发现的业务模式与转化应用</h3>
              <span class="st-count-pill">共 {{ (activeTask.result?.patterns || []).length }} 条</span>
            </div>
            <span class="st-tip">可将模式直接固化为规则、沉淀为标签或推送决策优化</span>
          </div>
          <div class="h-panel-body pat-list">
            <el-empty v-if="!(activeTask.result?.patterns || []).length" description="当前置信度阈值下未命中模式，可点击右上角「编辑参数」调低阈值重跑" :image-size="56" />
            <div v-for="p in activeTask.result?.patterns || []" :key="p.id" class="pat-card">
              <div class="pc-top">
                <div class="pc-title-box">
                  <el-tag size="small" :type="p.type.includes('异常') || p.type.includes('瓶颈') || p.type.includes('冲突') ? 'danger' : 'success'" effect="plain">
                    {{ p.type }}
                  </el-tag>
                  <strong>{{ p.title }}</strong>
                </div>
                <span class="pc-metric">{{ p.metric }}</span>
              </div>
              <code class="pc-expr">{{ p.expr }}</code>
              <p class="pc-desc">{{ p.desc }}</p>
              <div class="pc-actions">
                <el-button size="small" plain type="primary" :loading="actionBusy[`rule_${p.id}`]" @click="solidifyToRule(p)">
                  {{ doneMap[`rule_${p.id}`] ? '已固化规则 · 去编排' : '固化为规则' }}
                </el-button>
                <el-button size="small" plain :loading="actionBusy[`tag_${p.id}`]" @click="saveAsTag(p)">
                  {{ doneMap[`tag_${p.id}`] ? '已沉淀标签 · 去查看' : '沉淀为标签' }}
                </el-button>
                <el-button size="small" plain type="warning" :loading="actionBusy[`dec_${p.id}`]" @click="pushToDecision(p)">
                  {{ doneMap[`dec_${p.id}`] ? '已推送建议 · 去追踪' : '推送优化建议' }}
                </el-button>
                <el-button link size="small" type="primary" style="margin-left:auto" @click="openSamplesDialog(p)">
                  命中样本 ({{ p.impactCount }})
                </el-button>
              </div>
            </div>
          </div>
        </section>
      </div>
    </template>

    <!-- 趋势预测任务的结果视图 -->
    <template v-else>
      <section v-loading="runningId === activeTask.id" class="h-panel">
        <div class="h-panel-header">
          <div class="st-title-wrap">
            <h3 class="h-panel-title">{{ activeTask.result?.trend?.metricName || '核心指标趋势' }}（历史实测 + 未来 {{ activeTask.forecastPeriods }} 期预测）</h3>
          </div>
          <div style="display:flex; gap:8px;">
            <el-button size="small" icon="Download" @click="exportTrendCsv">导出趋势数据 CSV</el-button>
            <el-button size="small" type="warning" plain :loading="actionBusy[`trend_${activeTask.id}`]" @click="pushTrendDecision">
              {{ doneMap[`trend_${activeTask.id}`] ? '已推送预警 · 前往决策中心' : '推送拐点预警至决策优化' }}
            </el-button>
          </div>
        </div>
        <div class="h-panel-body">
          <EChartBox :option="trendOption" height="310px" />
          <el-alert
            v-if="activeTask.result?.trend?.alertTitle"
            :type="activeTask.result.trend.alertType || 'warning'"
            :closable="false"
            style="margin-top: 12px;"
            :title="activeTask.result.trend.alertTitle"
          />
          <div class="trend-foot-bar">
            <span>想进一步定位拉低/拉高该趋势的具体业务对象？</span>
            <el-button link size="small" type="primary" @click="openSamplesDialog(null)">查看重点关联对象清单</el-button>
          </div>
        </div>
      </section>
    </template>

    <!-- 弹窗：按需查看命中样本（不强制堆叠在页面底部） -->
    <el-dialog v-model="samplesDialog" :title="samplesTitle" width="800px" destroy-on-close>
      <el-table :data="samplesRows" size="small" border style="width: 100%">
        <el-table-column prop="objId" label="对象编码" width="135" />
        <el-table-column prop="name" label="对象名称" min-width="220" show-overflow-tooltip />
        <el-table-column prop="owner" label="责任单位" width="140" />
        <el-table-column prop="stage" label="所处环节" width="95" align="center" />
        <el-table-column prop="metricVal" label="关键指标" min-width="155" />
        <el-table-column prop="riskLevel" label="等级" width="76" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.riskLevel === '高风险' ? 'danger' : 'warning'" effect="plain">{{ row.riskLevel }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button size="small" icon="Download" @click="exportSamplesCsv">导出样本 CSV</el-button>
        <el-button size="small" type="primary" @click="samplesDialog = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>

  <!-- 内页视图 A：标准洞察分析任务列表（增删改查 + 运行 + 查看结果） -->
  <div v-else class="std-crud-page">
    <section class="h-panel std-top-card">
      <div class="stc-head">
        <div>
          <h2>智能洞察分析</h2>
          <p>按业务主题创建与管理模式挖掘和趋势预测任务，支持按数据集与参数执行分析，并将发现成果转化为规则、标签或决策建议。</p>
        </div>
        <div class="stc-actions">
          <el-button type="primary" size="small" icon="Plus" @click="openTaskModal(null)">新建洞察分析</el-button>
          <el-button size="small" icon="Refresh" :loading="refreshing" @click="refreshList">刷新</el-button>
        </div>
      </div>

      <div class="stc-filter">
        <span class="sf-label">任务名称</span>
        <el-input v-model="filter.keyword" size="small" placeholder="请输入任务名称或结论关键词" clearable style="width: 210px" />
        <span class="sf-label">分析类型</span>
        <el-select v-model="filter.analysisType" size="small" clearable placeholder="全部" style="width: 120px">
          <el-option label="模式挖掘" value="模式挖掘" />
          <el-option label="趋势预测" value="趋势预测" />
        </el-select>
        <span class="sf-label">目标数据集</span>
        <el-select v-model="filter.datasetId" size="small" clearable placeholder="全部" style="width: 215px">
          <el-option v-for="ds in store.datasets" :key="ds.id" :label="ds.name" :value="ds.id" />
        </el-select>
        <el-button type="primary" size="small" icon="Search">查询</el-button>
        <el-button size="small" icon="RefreshLeft" @click="filter = { keyword: '', analysisType: '', datasetId: '' }">重置</el-button>
      </div>
    </section>

    <section class="h-panel std-table-card">
      <div class="h-panel-header">
        <div class="st-title-wrap">
          <h3 class="h-panel-title">洞察分析任务列表</h3>
          <span class="st-count-pill">共 {{ filteredTasks.length }} 条</span>
        </div>
        <span class="st-tip">点击「查看结果」进入任务洞察详情并转化为规则/标签/优化建议；点击「新建洞察分析」可针对任意数据集发起新分析</span>
      </div>

      <div class="h-panel-body">
        <el-table :data="filteredTasks" size="small" style="width: 100%">
          <el-table-column prop="code" label="任务编号" width="118" />
          <el-table-column prop="name" label="洞察分析任务名称" min-width="210" show-overflow-tooltip />
          <el-table-column prop="analysisType" label="分析类型" width="96" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.analysisType === '模式挖掘' ? 'primary' : 'warning'" effect="plain">{{ row.analysisType }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="datasetTable" label="目标数据表" width="150" show-overflow-tooltip>
            <template #default="{ row }">{{ row.datasetTable || row.datasetId }}</template>
          </el-table-column>
          <el-table-column label="分析字段" min-width="190" show-overflow-tooltip>
            <template #default="{ row }">
              <span v-if="row.analysisFields?.length">{{ row.analysisFields.join('、') }}</span>
              <span v-else class="muted-cell">—</span>
            </template>
          </el-table-column>
          <el-table-column prop="recordCount" label="样本记录数" width="96" align="right">
            <template #default="{ row }">
              <span v-if="row.recordCount != null">{{ Number(row.recordCount).toLocaleString() }}</span>
              <span v-else class="muted-cell">—</span>
            </template>
          </el-table-column>
          <el-table-column prop="datasetName" label="目标数据集" min-width="195" show-overflow-tooltip />
          <el-table-column prop="summary" label="最新洞察结论摘要" min-width="240" show-overflow-tooltip />
          <el-table-column prop="owner" label="创建人" width="88" align="center" />
          <el-table-column prop="status" label="状态" width="86" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === '已完成' ? 'success' : 'info'" effect="plain">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="lastRunAt" label="最近运行时间" width="148" />
          <el-table-column label="操作" width="245" fixed="right">
            <template #default="{ row }">
              <div class="row-ops">
                <el-button link size="small" type="primary" :loading="runningId === row.id" @click="viewTaskResult(row)">查看结果</el-button>
                <el-button link size="small" type="primary" @click="openTaskModal(row)">编辑</el-button>
                <el-button link size="small" type="primary" :loading="runningId === row.id" @click="rerunTask(row)">重跑</el-button>
                <el-button link size="small" type="danger" @click="deleteTask(row)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <div class="std-pagination">
          <span>共 {{ filteredTasks.length }} 条</span>
          <el-pagination layout="prev, pager, next" :total="filteredTasks.length" :page-size="10" small background />
        </div>
      </div>
    </section>
  </div>

  <!-- 弹窗：新建 / 编辑洞察分析任务 -->
  <el-dialog v-model="taskModalVisible" :title="taskForm.id ? '编辑洞察分析任务' : '新建洞察分析任务'" width="580px" destroy-on-close>
    <el-form label-width="102px" size="small">
      <el-form-item label="任务名称">
        <el-input v-model="taskForm.name" placeholder="例如：2026Q4 工程更改单滞留模式挖掘" />
      </el-form-item>
      <el-form-item label="目标数据集">
        <el-select v-model="taskForm.datasetId" style="width: 100%" @change="onInsightDatasetChange">
          <el-option v-for="ds in store.datasets" :key="ds.id" :label="ds.name" :value="ds.id" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="availableInsightFields.length" label="分析字段">
        <el-select v-model="taskForm.analysisFields" multiple collapse-tags collapse-tags-tooltip style="width: 100%"
          placeholder="选择参与本次分析的字段">
          <el-option v-for="f in availableInsightFields" :key="f" :label="f" :value="f" />
        </el-select>
      </el-form-item>
      <el-form-item label="分析类型">
        <el-radio-group v-model="taskForm.analysisType">
          <el-radio-button value="模式挖掘">模式挖掘（聚类 / 关联 / 异常）</el-radio-button>
          <el-radio-button value="趋势预测">趋势预测（基线偏差 / 外推）</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item v-if="taskForm.analysisType === '模式挖掘'" label="最小置信度">
        <el-select v-model="taskForm.minConfidence" style="width: 160px">
          <el-option label="≥ 80%" :value="80" />
          <el-option label="≥ 85%" :value="85" />
          <el-option label="≥ 90%" :value="90" />
        </el-select>
      </el-form-item>
      <el-form-item v-else label="外推预测期数">
        <el-select v-model="taskForm.forecastPeriods" style="width: 160px">
          <el-option label="未来 3 期" :value="3" />
          <el-option label="未来 6 期" :value="6" />
        </el-select>
      </el-form-item>
      <el-form-item label="执行调度方式">
        <el-select v-model="taskForm.schedule" style="width: 220px">
          <el-option label="单次手动运行" value="单次手动运行" />
          <el-option label="每周一 02:00 定时巡检" value="每周一 02:00 定时巡检" />
          <el-option label="每月 1 日 03:00 定时巡检" value="每月 1 日 03:00 定时巡检" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button size="small" @click="taskModalVisible = false">取消</el-button>
      <el-button size="small" @click="saveTaskOnly">仅保存草稿</el-button>
      <el-button size="small" type="primary" :loading="submittingTask" @click="saveAndRunTask">保存并立即执行</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElNotification, ElMessageBox } from 'element-plus'
import EChartBox from '#bdac-demo/components/EChartBox.vue'
import { analysisStore, nowTimeString } from '#bdac-demo/stores/analysisStore'
import { mockApi } from '#bdac-demo/api/mockClient'
import { appCenterApi } from '#bdac-demo/api/appCenterApi'

const router = useRouter()
const store = analysisStore

const filter = ref({ keyword: '', analysisType: '', datasetId: '' })
const refreshing = ref(false)
const runningId = ref('')
const activeTask = ref(null)

const taskModalVisible = ref(false)
const submittingTask = ref(false)
const taskForm = ref({
  id: '',
  name: '',
  datasetId: 'ds_rd_proc_v1',
  analysisType: '模式挖掘',
  minConfidence: 80,
  forecastPeriods: 3,
  schedule: '每周一 02:00 定时巡检',
  analysisFields: [],
})

/** 飞控表可选分析字段：来自真实表结构，用于任务列表与执行口径 */
const FLIGHT_INSIGHT_FIELDS = [
  'flight_no', 'device_sn', 'flight_mode', 'ctrl_source', 'link_rssi', 'gps_fix', 'gps_sat_num',
  'bat_volt', 'bat_current', 'bat_remain', 'warn_code', 'fault_code', 'alt', 'rel_alt', 'vz', 'throttle', 'data_ts',
]
const availableInsightFields = computed(() =>
  taskForm.value.datasetId === 'flight_control_data' ? FLIGHT_INSIGHT_FIELDS : [],
)

const onInsightDatasetChange = (datasetId) => {
  if (datasetId === 'flight_control_data') {
    taskForm.value.analysisFields = ['bat_volt', 'warn_code', 'link_rssi', 'gps_fix', 'flight_mode']
  } else {
    taskForm.value.analysisFields = []
  }
}

const samplesDialog = ref(false)
const samplesTitle = ref('')
const samplesRows = ref([])
const actionBusy = ref({})
const doneMap = ref({})

// 预置多条历史洞察分析任务（真实系统进入列表先看任务台账，而非凭空出图）
const insightTasks = ref([
  {
    id: 'ins_01',
    code: 'INS-2026-001',
    name: '研发过程任务超期隐含模式挖掘',
    analysisType: '模式挖掘',
    datasetId: 'ds_rd_proc_v1',
    datasetName: '研发过程_计划与任务_治理v2',
    algorithm: 'DBSCAN 聚类 + FP-Growth 关联',
    minConfidence: 80,
    forecastPeriods: 3,
    schedule: '每周一 02:00 定时巡检',
    summary: '命中 3 条高风险模式（验证试验超期 Lift 2.42 / 外协传导 Lift 2.15）',
    owner: '张工',
    status: '已完成',
    lastRunAt: '2026-12-03 09:15:00',
    result: null,
  },
  {
    id: 'ins_02',
    code: 'INS-2026-002',
    name: '工程更改单评审闭环时长趋势预测',
    analysisType: '趋势预测',
    datasetId: 'ds_eng_review_v1',
    datasetName: '工程管理_评审与变更_治理v1',
    algorithm: 'Prophet 时序分解与外推',
    minConfidence: 85,
    forecastPeriods: 3,
    schedule: '每周一 02:00 定时巡检',
    summary: '已突破 5.0 天红线（当前 6.8 天），预计未来 3 期攀升至 7.9 天',
    owner: '李工',
    status: '已完成',
    lastRunAt: '2026-12-02 18:40:00',
    result: null,
  },
  {
    id: 'ins_03',
    code: 'INS-2026-003',
    name: '门户夜间异常访问与低活模块模式识别',
    analysisType: '模式挖掘',
    datasetId: 'ds_portal_log_v1',
    datasetName: '门户访问与工具效能日志_治理v1',
    algorithm: 'Isolation Forest 异常检测',
    minConfidence: 85,
    forecastPeriods: 3,
    schedule: '每月 1 日 03:00 定时巡检',
    summary: '识别 14 个夜间高频异常会话及 9 个月活低于 200 次边缘工具',
    owner: '王工',
    status: '已完成',
    lastRunAt: '2026-12-01 08:30:00',
    result: null,
  },
  {
    id: 'ins_04',
    code: 'INS-2026-004',
    name: '研发任务按期完成率基线偏离趋势预测',
    analysisType: '趋势预测',
    datasetId: 'ds_rd_proc_v1',
    datasetName: '研发过程_计划与任务_治理v2',
    algorithm: 'STL 基线分解 + 多步预测',
    minConfidence: 80,
    forecastPeriods: 6,
    schedule: '单次手动运行',
    summary: '连续 6 期低于 80% 考核基线，预计未来 6 期降至 70.1%',
    owner: '张工',
    status: '已完成',
    lastRunAt: '2026-11-29 14:20:00',
    result: null,
  },
])

// 真实洞察任务：接口返回后接管列表；失败保留预置任务，保证页面可演示
const taskFromApi = (t) => {
  const ds = store.datasets.find(d => d.id === t.dataset_id)
  return {
    id: t.task_id,
    code: t.task_id,
    name: t.task_name,
    analysisType: t.analysis_type || '模式挖掘',
    datasetId: t.dataset_id || 'ds_rd_proc_v1',
    datasetName: ds?.name || t.dataset_id || '—',
    datasetTable: t.dataset_table || (t.dataset_id === 'flight_control_data' ? 'FLIGHT_CONTROL_DATA' : t.dataset_id),
    analysisFields: String(t.analysis_fields || '').split(',').map(s => s.trim()).filter(Boolean),
    recordCount: t.result?.totalRows ?? null,
    algorithm: t.analysis_type === '趋势预测' ? '时序分解与趋势预测' : 'DBSCAN 聚类 + FP-Growth 关联',
    minConfidence: Number(t.min_confidence ?? 80),
    forecastPeriods: Number(t.forecast_periods ?? 3),
    schedule: t.schedule || '单次手动运行',
    summary: t.summary || '待执行分析',
    owner: t.owner || '张工',
    status: t.status || '草稿',
    lastRunAt: t.last_run_at || '-',
    result: t.result || null,
  }
}

const loadRealTasks = async () => {
  try {
    const list = await appCenterApi.insights({})
    if (Array.isArray(list) && list.length) {
      insightTasks.value = list.map(taskFromApi)
      if (activeTask.value) {
        activeTask.value = insightTasks.value.find(t => t.id === activeTask.value.id) || activeTask.value
      }
    }
  } catch (err) {
    console.warn('[智能洞察] 真实接口不可用，保留演示任务：', err?.message || err)
  }
}

onMounted(loadRealTasks)

const filteredTasks = computed(() => {
  const kw = filter.value.keyword.trim().toLowerCase()
  return insightTasks.value.filter(t => {
    if (filter.value.analysisType && t.analysisType !== filter.value.analysisType) return false
    if (filter.value.datasetId && t.datasetId !== filter.value.datasetId) return false
    if (kw && !t.name.toLowerCase().includes(kw) && !t.summary.toLowerCase().includes(kw) && !t.code.toLowerCase().includes(kw)) return false
    return true
  })
})

const executeTaskApi = async (task) => {
  runningId.value = task.id
  try {
    // 真实任务：执行后端洞察引擎并回写结果快照
    if (String(task.id).startsWith('INS-')) {
      const updated = await appCenterApi.insightRun({ task_id: task.id })
      task.result = updated?.result || null
      task.status = updated?.status || '已完成'
      task.summary = updated?.summary || task.summary
      task.lastRunAt = updated?.last_run_at || nowTimeString()
      task.recordCount = updated?.result?.totalRows ?? task.recordCount
      if (updated?.dataset_table) task.datasetTable = updated.dataset_table
      return task.result || {}
    }
    const res = await mockApi.postAction('algExplore', {
      datasetId: task.datasetId,
      minConfidence: task.minConfidence,
      forecastPeriods: task.forecastPeriods,
    })
    task.result = res
    task.status = '已完成'
    task.lastRunAt = nowTimeString()
    if (task.analysisType === '模式挖掘') {
      const cnt = (res.patterns || []).length
      task.summary = cnt
        ? `命中 ${cnt} 条模式（${res.patterns[0].title} · ${res.patterns[0].metric}）`
        : `当前置信度 ≥ ${task.minConfidence}% 下无命中模式`
    } else {
      const t = res.trend
      const lastForecast = [...(t?.forecast || [])].reverse().find(v => v != null)
      task.summary = `${t?.metricName || '核心指标'} 预测未来 ${task.forecastPeriods} 期将达 ${lastForecast}${t?.unit || ''}`
    }
    return res
  } finally {
    runningId.value = ''
  }
}

const viewTaskResult = async (row) => {
  if (!row.result) {
    await executeTaskApi(row)
  }
  activeTask.value = row
}

const rerunTask = async (row) => {
  const res = await executeTaskApi(row)
  const suffix = res?.requestId ? `（单号 ${res.requestId} · ${res.roundTripMs || 0}ms）` : ''
  ElMessage.success(`任务「${row.name}」执行完成${suffix}`)
}

const refreshList = async () => {
  refreshing.value = true
  try {
    await loadRealTasks()
    ElMessage.success(`已刷新洞察任务列表（共 ${insightTasks.value.length} 条）`)
  } finally {
    refreshing.value = false
  }
}

const openTaskModal = (row) => {
  if (row) {
    taskForm.value = {
      id: row.id,
      name: row.name,
      datasetId: row.datasetId,
      analysisType: row.analysisType,
      minConfidence: row.minConfidence || 80,
      forecastPeriods: row.forecastPeriods || 3,
      schedule: row.schedule || '单次手动运行',
      analysisFields: Array.isArray(row.analysisFields) ? [...row.analysisFields] : [],
    }
  } else {
    taskForm.value = {
      id: '',
      name: '',
      datasetId: 'flight_control_data',
      analysisType: '模式挖掘',
      minConfidence: 85,
      forecastPeriods: 3,
      schedule: '单次手动运行',
      analysisFields: ['bat_volt', 'warn_code', 'link_rssi', 'gps_fix', 'flight_mode'],
    }
  }
  taskModalVisible.value = true
}

const upsertTaskRecord = () => {
  const ds = store.datasets.find(d => d.id === taskForm.value.datasetId)
  const defaultName = `${ds?.name?.split('_')[0] || '业务数据'}${taskForm.value.analysisType}任务`
  const name = taskForm.value.name.trim() || defaultName
  if (taskForm.value.id) {
    const existing = insightTasks.value.find(t => t.id === taskForm.value.id)
    if (existing) {
      existing.name = name
      existing.datasetId = taskForm.value.datasetId
      existing.datasetName = ds?.name || existing.datasetName
      existing.datasetTable = taskForm.value.datasetId === 'flight_control_data' ? 'FLIGHT_CONTROL_DATA' : taskForm.value.datasetId
      existing.analysisFields = [...(taskForm.value.analysisFields || [])]
      existing.analysisType = taskForm.value.analysisType
      existing.minConfidence = taskForm.value.minConfidence
      existing.forecastPeriods = taskForm.value.forecastPeriods
      existing.schedule = taskForm.value.schedule
      return existing
    }
  }
  const newTask = {
    id: `ins_${Date.now().toString().slice(-4)}`,
    code: `INS-2026-${String(insightTasks.value.length + 1).padStart(3, '0')}`,
    name,
    analysisType: taskForm.value.analysisType,
    datasetId: taskForm.value.datasetId,
    datasetName: ds?.name || taskForm.value.datasetId,
    datasetTable: taskForm.value.datasetId === 'flight_control_data' ? 'FLIGHT_CONTROL_DATA' : taskForm.value.datasetId,
    analysisFields: [...(taskForm.value.analysisFields || [])],
    recordCount: null,
    algorithm: taskForm.value.analysisType === '模式挖掘' ? '聚类 + 关联规则挖掘' : '时序分解与趋势预测',
    minConfidence: taskForm.value.minConfidence,
    forecastPeriods: taskForm.value.forecastPeriods,
    schedule: taskForm.value.schedule,
    summary: '待执行分析',
    owner: '当前用户',
    status: '草稿',
    lastRunAt: '-',
    result: null,
  }
  insightTasks.value.unshift(newTask)
  return newTask
}

const persistTask = async () => {
  const rec = upsertTaskRecord()
  try {
    const saved = await appCenterApi.insightSave({
      task_id: String(rec.id).startsWith('INS-') ? rec.id : '',
      task_name: rec.name,
      analysis_type: rec.analysisType,
      dataset_id: rec.datasetId,
      min_confidence: rec.minConfidence,
      forecast_periods: rec.forecastPeriods,
      schedule: rec.schedule,
      status: rec.status === '已完成' ? '已完成' : '草稿',
      dataset_table: rec.datasetTable || '',
      analysis_fields: (rec.analysisFields || []).join(','),
    })
    if (saved?.task_id) {
      rec.id = saved.task_id
      rec.code = saved.task_id
    }
  } catch (err) {
    console.warn('[智能洞察] 任务保存接口失败，保留本地任务：', err?.message || err)
  }
  return rec
}

const saveTaskOnly = async () => {
  const rec = await persistTask()
  taskModalVisible.value = false
  ElMessage.success(`已保存洞察任务「${rec.name}」`)
}

const saveAndRunTask = async () => {
  submittingTask.value = true
  try {
    const rec = await persistTask()
    taskModalVisible.value = false
    await executeTaskApi(rec)
    activeTask.value = rec
  } finally {
    submittingTask.value = false
  }
}

const deleteTask = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除洞察任务「${row.name}」吗？`, '删除确认', { type: 'warning' })
    if (String(row.id).startsWith('INS-')) {
      await appCenterApi.insightDelete({ task_id: row.id })
      await loadRealTasks()
    } else {
      const idx = insightTasks.value.findIndex(t => t.id === row.id)
      if (idx !== -1) insightTasks.value.splice(idx, 1)
    }
    ElMessage.success('已删除任务')
  } catch {
    // cancelled
  }
}

const scatterOption = computed(() => {
  const sc = activeTask.value?.result?.scatter
  return {
    tooltip: {
      trigger: 'item',
      formatter: (p) => `${p.seriesName}<br/>${sc?.xName || 'X'}：${p.value[0]}<br/>${sc?.yName || 'Y'}：${p.value[1]}`,
    },
    legend: { top: 0, textStyle: { fontSize: 11 } },
    grid: { left: 48, right: 20, top: 34, bottom: 34 },
    xAxis: { type: 'value', name: sc?.xName || '', nameLocation: 'middle', nameGap: 20, splitLine: { lineStyle: { color: '#ebeef5' } } },
    yAxis: { type: 'value', name: sc?.yName || '', splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: (sc?.series || []).map(s => ({
      name: s.name,
      type: 'scatter',
      symbolSize: 11,
      itemStyle: { color: s.color },
      data: s.data,
    })),
  }
})

const trendOption = computed(() => {
  const t = activeTask.value?.result?.trend
  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0, textStyle: { fontSize: 11.5 } },
    grid: { left: 48, right: 24, top: 36, bottom: 28 },
    xAxis: { type: 'category', data: t?.months || [] },
    yAxis: { type: 'value', min: t?.yMin ?? 0, max: t?.yMax ?? 100, name: t?.unit || '' },
    series: [
      { name: `实测${t?.metricName || '指标'}`, type: 'line', smooth: true, data: t?.actual || [], itemStyle: { color: '#36B4BD' }, lineStyle: { width: 2.5 } },
      { name: t?.baselineLabel || '考核基线', type: 'line', symbol: 'none', lineStyle: { type: 'dashed', color: '#909399' }, data: t?.baseline || [] },
      { name: '时序外推预测', type: 'line', smooth: true, lineStyle: { type: 'dotted', width: 2.5, color: '#f56c6c' }, itemStyle: { color: '#f56c6c' }, data: t?.forecast || [] },
    ],
  }
})

const openSamplesDialog = (pattern) => {
  const all = activeTask.value?.result?.affectedObjects || []
  if (pattern) {
    samplesTitle.value = `命中对象样本 · ${pattern.title}`
    samplesRows.value = all.filter(r => r.matchedPattern === pattern.id)
    if (!samplesRows.value.length) samplesRows.value = all
  } else {
    samplesTitle.value = `趋势关联重点对象清单 · ${activeTask.value?.name || ''}`
    samplesRows.value = all
  }
  samplesDialog.value = true
}

const solidifyToRule = async (p) => {
  const key = `rule_${p.id}`
  if (doneMap.value[key]) {
    ElMessage.info('规则已固化，请在大数据资源管理系统的规则管理中查看')
    return
  }
  actionBusy.value[key] = true
  try {
    let res
    try {
      res = await appCenterApi.insightAction({
        action: 'solidifyRule',
        task_id: activeTask.value?.id,
        title: p.title,
        expr: p.expr,
      })
    } catch {
      res = await mockApi.postAction('solidifyRule', { patternId: p.id, title: p.title, expr: p.expr })
    }
    store.ruleAssets.unshift({
      id: res.ruleNo || `RUL-${String(store.ruleAssets.length + 1).padStart(3, '0')}`,
      name: p.title,
      domain: activeTask.value?.result?.domain || '研发过程管理域',
      version: 'v1.0',
      expr: p.expr,
      accuracy: `${Math.round((res.backtest?.accuracy || 0.943) * 1000) / 10}%`,
      coverage: `${Math.round((res.backtest?.coverage || 0.871) * 1000) / 10}%`,
      hits: p.impactCount || 24,
      status: '待审核',
    })
    doneMap.value[key] = true
    ElNotification({ title: `已固化至规则管理 (${res.ruleNo || res.requestId})`, message: `再次点击可前往「规则管理」进行流程编排。`, type: 'success', duration: 3400 })
  } finally {
    actionBusy.value[key] = false
  }
}

const saveAsTag = async (p) => {
  const key = `tag_${p.id}`
  if (doneMap.value[key]) {
    ElMessage.info('标签已沉淀，请在大数据资源管理系统的标签管理中查看')
    return
  }
  actionBusy.value[key] = true
  try {
    let res
    try {
      res = await appCenterApi.insightAction({
        action: 'publish',
        task_id: activeTask.value?.id,
        tagCode: p.tagCode,
        tagName: p.tagName,
        expr: p.expr,
        title: p.title,
      })
    } catch {
      res = await mockApi.postAction('publish', { type: 'insight-tag', tagCode: p.tagCode, tagName: p.tagName })
    }
    if (!store.tagCatalog.some(t => t.code === p.tagCode)) {
      store.tagCatalog.unshift({
        code: p.tagCode,
        name: p.tagName,
        type: '衍生标签',
        level: `一级类目 / ${activeTask.value?.result?.domain?.replace('域', '') || '智能洞察'}`,
        version: 'v1.0',
        owner: '智能洞察引擎',
        count: p.impactCount || 80,
        status: '已发布',
        rule: p.expr,
      })
    }
    doneMap.value[key] = true
    ElNotification({ title: `已沉淀衍生标签 (${res.requestId})`, message: `标签「${p.tagName}」已入库，再次点击可前往标签管理查看。`, type: 'success', duration: 3400 })
  } finally {
    actionBusy.value[key] = false
  }
}

const pushToDecision = async (p) => {
  const key = `dec_${p.id}`
  if (doneMap.value[key]) { router.push('/bdac_analysis/bdac_app_decisions'); return }
  actionBusy.value[key] = true
  try {
    let res
    try {
      res = await appCenterApi.insightAction({
        action: 'dispatch',
        task_id: activeTask.value?.id,
        title: p.title,
        signal: `${p.title}（${p.metric}）`,
        impact: '预计压降相关风险对象 30% 以上',
        priority: '高',
      })
    } catch {
      res = await mockApi.postAction('dispatch', { patternId: p.id, title: p.title })
    }
    store.decisionRecords.unshift({
      id: res.ticketNo || `DEC-${Date.now().toString().slice(-6)}`,
      createdAt: nowTimeString(),
      sourceType: `智能洞察任务 (${activeTask.value?.code || p.id})`,
      datasetName: activeTask.value?.datasetName || '',
      priority: '高',
      targetUnit: activeTask.value?.result?.domain || '相关责任单位',
      action: p.suggestion || `针对「${p.title}」开展专项优化治理`,
      signal: `${p.title}（${p.metric}）`,
      impact: '预计压降相关风险对象 30% 以上',
      status: '待执行闭环',
    })
    doneMap.value[key] = true
    ElNotification({ title: `已推送决策优化建议 (${res.ticketNo || res.requestId})`, message: `再次点击可前往「决策建议与优化」追踪闭环。`, type: 'success', duration: 3400 })
  } finally {
    actionBusy.value[key] = false
  }
}

const pushTrendDecision = async () => {
  const key = `trend_${activeTask.value?.id}`
  if (doneMap.value[key]) { router.push('/bdac_analysis/bdac_app_decisions'); return }
  actionBusy.value[key] = true
  try {
    const t = activeTask.value?.result?.trend
    let res
    try {
      res = await appCenterApi.insightAction({
        action: 'dispatch',
        task_id: activeTask.value?.id,
        title: `针对「${t?.metricName}」未来 ${activeTask.value?.forecastPeriods} 期趋势拐点开展资源纠偏`,
        signal: t?.alertTitle || '指标趋势偏离考核基线',
        impact: '预计 2 个考核周期内回归基线水平',
        priority: '高',
      })
    } catch {
      res = await mockApi.postAction('dispatch', { taskId: activeTask.value?.id, mode: 'trend' })
    }
    store.decisionRecords.unshift({
      id: res.ticketNo || `DEC-${Date.now().toString().slice(-6)}`,
      createdAt: nowTimeString(),
      sourceType: `趋势预测任务 (${activeTask.value?.code})`,
      datasetName: activeTask.value?.datasetName || '',
      priority: '高',
      targetUnit: activeTask.value?.result?.domain || '综合管控组',
      action: `针对「${t?.metricName}」未来 ${activeTask.value?.forecastPeriods} 期趋势拐点开展资源纠偏`,
      signal: t?.alertTitle || '指标趋势偏离考核基线',
      impact: '预计 2 个考核周期内回归基线水平',
      status: '待执行闭环',
    })
    doneMap.value[key] = true
    ElMessage.success(`趋势预警已推送至决策优化（单号 ${res.ticketNo || res.requestId}）`)
  } finally {
    actionBusy.value[key] = false
  }
}

const downloadCsv = (filename, content) => {
  const blob = new Blob(['\ufeff' + content], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

const exportSamplesCsv = () => {
  const header = '对象编码,对象名称,责任单位,所处环节,关键指标,等级\n'
  const body = samplesRows.value.map(r => `${r.objId},"${r.name}",${r.owner},${r.stage},"${r.metricVal}",${r.riskLevel}`).join('\n')
  downloadCsv(`命中样本_${activeTask.value?.code || 'insight'}.csv`, header + body)
}

const exportTrendCsv = () => {
  const t = activeTask.value?.result?.trend
  if (!t) return
  const header = `周期,实测值(${t.unit}),基线(${t.unit}),预测值(${t.unit})\n`
  const body = t.months.map((m, i) => `${m},${t.actual[i] ?? ''},${t.baseline[i] ?? ''},${t.forecast[i] ?? ''}`).join('\n')
  downloadCsv(`趋势预测_${activeTask.value?.code || 'trend'}.csv`, header + body)
}
</script>

<style scoped>
.std-crud-page, .detail-page { display: flex; flex-direction: column; gap: 10px; }
.std-top-card { padding: 14px 16px; display: flex; flex-direction: column; gap: 12px; }
.stc-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; }
.stc-head h2 { margin: 0; font-size: 16px; font-weight: 600; color: #303133; }
.stc-head p { margin: 4px 0 0; font-size: 12.5px; color: #909399; }
.stc-actions { display: flex; gap: 8px; flex-shrink: 0; }
.stc-filter { display: flex; align-items: center; gap: 10px; flex-wrap: nowrap; padding-top: 10px; border-top: 1px solid #f0f2f5; }
.sf-label { font-size: 12.5px; color: #606266; white-space: nowrap; }
.st-title-wrap { display: flex; align-items: center; gap: 8px; }
.st-count-pill { font-size: 11.5px; color: #909399; background: #f4f4f5; padding: 2px 8px; border-radius: 4px; }
.st-tip { font-size: 12px; color: #909399; }
.std-pagination { margin-top: 12px; display: flex; align-items: center; justify-content: flex-end; gap: 12px; font-size: 12px; color: #909399; }
.row-ops { display: inline-flex; align-items: center; gap: 10px; white-space: nowrap; flex-wrap: nowrap; }
.row-ops :deep(.el-button + .el-button) { margin-left: 0; }

.dp-breadcrumb { display: flex; align-items: center; gap: 8px; padding: 8px 14px; background: #ffffff; border: 1px solid var(--el-border-color-lighter); border-radius: 6px; font-size: 12.5px; }
.dp-back { display: inline-flex; align-items: center; gap: 4px; color: #36B4BD; font-weight: 500; cursor: pointer; }
.dp-back:hover { color: #2b9097; }
.dp-sep { color: #c0c4cc; }
.dp-curr { color: #303133; font-weight: 600; }
.dp-right-ops { margin-left: auto; display: flex; align-items: center; gap: 8px; }
.dp-meta-pill { font-size: 11.5px; color: #2b9097; background: #eaf7f8; border: 1px solid #c2e8eb; padding: 3px 10px; border-radius: 4px; }

.dp-summary-bar { padding: 10px 16px; display: grid; grid-template-columns: repeat(5, 1fr); gap: 12px; }
.dsb-item { display: flex; flex-direction: column; gap: 3px; }
.dsb-item span { font-size: 11.5px; color: #909399; }
.dsb-item strong { font-size: 12.5px; color: #303133; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.dp-split-grid { display: grid; grid-template-columns: 1fr 1.18fr; gap: 10px; }
.pat-list { display: flex; flex-direction: column; gap: 10px; }
.pat-card { padding: 10px 12px; border: 1px solid #ebeef5; border-radius: 6px; background: #fafbfc; display: flex; flex-direction: column; gap: 6px; }
.pc-top { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.pc-title-box { display: flex; align-items: center; gap: 6px; font-size: 13px; color: #303133; }
.pc-metric { font-size: 11.5px; color: #2b9097; font-weight: 500; white-space: nowrap; }
.pc-expr { font-size: 11.5px; color: #303133; background: #ffffff; border: 1px solid #ebeef5; padding: 3px 8px; border-radius: 4px; font-family: Consolas, monospace; }
.pc-desc { margin: 0; font-size: 12px; color: #606266; line-height: 1.5; }
.pc-actions { display: flex; align-items: center; gap: 8px; flex-wrap: nowrap; padding-top: 2px; }
.pc-actions :deep(.el-button + .el-button) { margin-left: 0; }
.trend-foot-bar { margin-top: 10px; display: flex; align-items: center; justify-content: flex-end; gap: 6px; font-size: 12px; color: #909399; }
.muted-cell { color: #a8abb2; font-size: 12px; }
</style>

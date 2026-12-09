<script setup lang="ts">
  import { computed, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import {
    Search, RefreshLeft, View, MagicStick, Plus, Check, Close,
    Promotion, CircleCheck, Delete, Edit, RefreshRight
  } from '@element-plus/icons-vue'
  import { useEChart } from './useEChart'
  import {
    decisions, patternRecords, turningPoints,
    analysisCandidates, analysisSteps, analysisReasoning,
    type Decision
  } from './mock'

  const rows = ref<Decision[]>(JSON.parse(JSON.stringify(decisions)))
  const query = ref<Record<string, string>>({})
  const page = ref(1)
  const pageSize = ref(10)

  const filtered = computed(() =>
    rows.value.filter((r) =>
      (!query.value.priority || r.priority === query.value.priority) &&
      (!query.value.status || r.status === query.value.status) &&
      (!query.value.sourceType || r.sourceType === query.value.sourceType)
    )
  )
  const paged = computed(() => {
    const s = (page.value - 1) * pageSize.value
    return filtered.value.slice(s, s + pageSize.value)
  })

  const statCards = computed(() => {
    const by = (s: string) => rows.value.filter((r) => r.status === s).length
    return [
      { label: '待采纳', value: by('待采纳'), color: '#F6BD16' },
      { label: '已采纳', value: by('已采纳'), color: '#5B8FF9' },
      { label: '执行中', value: by('执行中'), color: '#9270CA' },
      { label: '已完成', value: by('已完成'), color: '#61DDAA' }
    ]
  })

  // 决策闭环各阶段进度（填满闭环卡片下方空白）
  const stageBars = computed(() => {
    const stages: { name: string; color: string }[] = [
      { name: '待采纳', color: '#F6BD16' },
      { name: '已采纳', color: '#5B8FF9' },
      { name: '执行中', color: '#9270CA' },
      { name: '已完成', color: '#61DDAA' },
      { name: '已驳回', color: '#909399' }
    ]
    const total = rows.value.length || 1
    return stages.map((s) => {
      const count = rows.value.filter((r) => r.status === s.name).length
      return { ...s, count, percent: Math.round((count / total) * 100) }
    })
  })

  // 决策收益概览
  const benefitSummary = computed(() => {
    const done = rows.value.filter((r) => r.status === '已完成').length
    return {
      total: rows.value.length,
      done,
      rate: rows.value.length ? Math.round((done / rows.value.length) * 100) : 0,
      highPending: rows.value.filter((r) => r.priority === '高' && (r.status === '待采纳' || r.status === '执行中')).length
    }
  })

  // 高优先级待处置清单（待采纳 / 执行中）
  const pendingHigh = computed(() =>
    rows.value
      .filter((r) => (r.priority === '高' || r.priority === '中') && (r.status === '待采纳' || r.status === '执行中'))
      .slice(0, 6)
  )

  const priorityOption = computed<echarts.EChartsOption>(() => {
    const colorOf: Record<string, string> = { 高: '#E8684A', 中: '#F6BD16', 低: '#5B8FF9' }
    const data = ['高', '中', '低'].map((p) => ({ name: `${p}优先级`, value: rows.value.filter((r) => r.priority === p).length, itemStyle: { color: colorOf[p] } }))
    return {
      tooltip: { trigger: 'item', formatter: '{b}: {c} 条 ({d}%)' },
      legend: { bottom: 0, icon: 'roundRect', itemWidth: 12, itemHeight: 12, textStyle: { fontSize: 11 } },
      series: [{ type: 'pie', radius: ['45%', '70%'], center: ['50%', '45%'], itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 }, label: { show: false }, data }]
    }
  })
  const priorityRef = ref<HTMLElement>()
  useEChart(priorityRef, priorityOption)

  // ---------- 决策依据抽屉 ----------
  const drawerVisible = ref(false)
  const current = ref<Decision | null>(null)
  const sourceDetail = computed(() => {
    if (!current.value) return null
    if (current.value.sourceType === '模式') {
      const p = patternRecords.find((x) => x.id === current.value!.sourceId)
      return p ? { title: '来源模式', name: p.name, desc: p.description } : null
    }
    const t = turningPoints.find((x) => `T-${x.time.replace(/\D/g, '')}` === current.value!.sourceId)
    return t ? { title: '来源趋势', name: `${t.metric} - ${t.type}`, desc: `${t.time} ${t.magnitude}，${t.note}` } : null
  })
  const openDetail = (row: Decision) => { current.value = row; drawerVisible.value = true }

  // ---------- 行操作 ----------
  const adopt = (row: Decision) => { row.status = '已采纳'; ElMessage.success(`已采纳 ${row.id}`) }
  const reject = (row: Decision) => {
    ElMessageBox.confirm(`确认驳回「${row.id}」吗？`, '驳回确认', { type: 'warning' })
      .then(() => { row.status = '已驳回'; ElMessage.success('已驳回') })
      .catch(() => {})
  }
  const execute = (row: Decision) => { row.status = '执行中'; ElMessage.success(`已派发执行：${row.id}`) }
  const complete = (row: Decision) => {
    ElMessageBox.confirm(`确认「${row.id}」已执行完成吗？`, '完成确认', { type: 'success' })
      .then(() => { row.status = '已完成'; ElMessage.success('已标记完成') })
      .catch(() => {})
  }
  const remove = (row: Decision) => {
    ElMessageBox.confirm(`确认删除「${row.id}」吗？`, '删除确认', { type: 'warning' })
      .then(() => {
        const i = rows.value.findIndex((r) => r.id === row.id)
        if (i >= 0) rows.value.splice(i, 1)
        ElMessage.success('已删除')
      })
      .catch(() => {})
  }

  // ---------- 编辑 ----------
  const editVisible = ref(false)
  const editForm = ref<Decision>({} as Decision)
  const openEdit = (row: Decision) => { editForm.value = { ...row }; editVisible.value = true }
  const submitEdit = () => {
    const i = rows.value.findIndex((r) => r.id === editForm.value.id)
    if (i >= 0) rows.value[i] = { ...editForm.value }
    editVisible.value = false
    ElMessage.success('已更新')
  }

  // ---------- 新增建议 ----------
  const addVisible = ref(false)
  const addForm = ref<Omit<Decision, 'id' | 'createdAt'>>({
    sourceId: '', sourceType: '模式', type: '', priority: '中', owner: '', benefit: '', status: '待采纳', content: ''
  })
  const resetAdd = () => { addForm.value = { sourceId: '', sourceType: '模式', type: '', priority: '中', owner: '', benefit: '', status: '待采纳', content: '' } }
  const submitAdd = () => {
    if (!addForm.value.type || !addForm.value.content) { ElMessage.warning('请填写建议类型与内容'); return }
    const now = new Date()
    const pad = (n: number) => String(n).padStart(2, '0')
    const id = `M-${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}-${Math.floor(Math.random() * 900 + 100)}`
    const createdAt = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
    rows.value.unshift({ ...addForm.value, id, createdAt })
    addVisible.value = false
    resetAdd()
    ElMessage.success('已新增建议')
  }

  // ---------- 智能分析生成决策 ----------
  const analysisVisible = ref(false)
  const analyzing = ref(false)
  const analyzed = ref(false)
  const currentStep = ref(-1)
  const logLines = ref<string[]>([])
  const candidates = ref<Decision[]>([])
  const selectedCandidates = ref<string[]>([])

  const openAnalysis = () => {
    analysisVisible.value = true
    analyzed.value = false
    analyzing.value = false
    currentStep.value = -1
    logLines.value = []
    candidates.value = []
    selectedCandidates.value = []
  }
  const runAnalysis = () => {
    analyzing.value = true
    analyzed.value = false
    currentStep.value = -1
    logLines.value = []
    candidates.value = []
    let i = 0
    const step = () => {
      if (i < analysisSteps.length) {
        currentStep.value = i
        logLines.value.push(analysisReasoning[i] || analysisSteps[i])
        i++
        setTimeout(step, 900)
      } else {
        candidates.value = JSON.parse(JSON.stringify(analysisCandidates))
        selectedCandidates.value = candidates.value.map((c) => c.id)
        analyzing.value = false
        analyzed.value = true
        ElMessage.success(`分析完成，生成 ${candidates.value.length} 条候选决策建议`)
      }
    }
    setTimeout(step, 500)
  }
  const toggleCandidate = (id: string) => {
    const i = selectedCandidates.value.indexOf(id)
    if (i >= 0) selectedCandidates.value.splice(i, 1)
    else selectedCandidates.value.push(id)
  }
  const confirmCandidates = () => {
    if (!selectedCandidates.value.length) { ElMessage.warning('请至少勾选一条候选决策'); return }
    const chosen = candidates.value.filter((c) => selectedCandidates.value.includes(c.id))
    rows.value = [...chosen, ...rows.value]
    analysisVisible.value = false
    ElMessage.success(`已采纳 ${chosen.length} 条分析生成的决策建议`)
  }

  const priorityTag = (p: string) => (p === '高' ? 'danger' : p === '中' ? 'warning' : 'info')
  const statusTag = (s: string) => ({ 待采纳: 'warning', 已采纳: '', 执行中: 'primary', 已完成: 'success', 已驳回: 'info' } as Record<string, any>)[s] || 'info'
</script>

<template>
  <div class="bdac-page">
    <div class="page-head">
      <div>
        <h3>决策建议</h3>
        <p>基于模式发现与趋势分析，经智能分析生成数据驱动的决策建议，跟踪采纳、执行与完成，形成业务优化闭环。</p>
      </div>
      <div class="head-actions">
        <el-button type="primary" :icon="MagicStick" @click="openAnalysis">智能分析生成决策</el-button>
        <el-button :icon="Plus" @click="addVisible = true">新增建议</el-button>
      </div>
    </div>

    <el-row :gutter="12" class="stat-row">
      <el-col v-for="c in statCards" :key="c.label" :span="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-dot" :style="{ background: c.color }"></div>
          <div>
            <div class="stat-label">{{ c.label }}</div>
            <div class="stat-value" :style="{ color: c.color }">{{ c.value }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="12">
      <el-col :span="8">
        <el-card shadow="never" class="chart-card">
          <template #header><span class="card-title">优先级分布</span></template>
          <div ref="priorityRef" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :span="16">
        <el-card shadow="never" class="loop-card">
          <template #header><span class="card-title">决策闭环</span></template>
          <div class="loop">
            <div class="loop-item"><el-icon><Connection /></el-icon><span>模式/趋势识别</span></div>
            <el-icon class="arrow"><ArrowRight /></el-icon>
            <div class="loop-item active"><el-icon><MagicStick /></el-icon><span>智能分析生成</span></div>
            <el-icon class="arrow"><ArrowRight /></el-icon>
            <div class="loop-item"><el-icon><Check /></el-icon><span>人工采纳/驳回</span></div>
            <el-icon class="arrow"><ArrowRight /></el-icon>
            <div class="loop-item"><el-icon><Promotion /></el-icon><span>派发执行</span></div>
            <el-icon class="arrow"><ArrowRight /></el-icon>
            <div class="loop-item"><el-icon><CircleCheck /></el-icon><span>完成评估</span></div>
          </div>
          <div class="stage-bars">
            <div v-for="b in stageBars" :key="b.name" class="stage-bar-item">
              <div class="sb-label"><span>{{ b.name }}</span><span class="sb-meta">{{ b.count }} 条 · {{ b.percent }}%</span></div>
              <div class="sb-track"><div class="sb-fill" :style="{ width: b.percent + '%', background: b.color }"></div></div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="12">
      <el-col :span="8">
        <el-card shadow="never" class="chart-card benefit-card">
          <template #header><span class="card-title">决策收益概览</span></template>
          <div class="benefit-top">
            <div class="bnum">{{ benefitSummary.total }}<span class="bunit">条决策</span></div>
            <div class="brate">
              <div class="brate-label">落地完成率</div>
              <el-progress :percentage="benefitSummary.rate" :stroke-width="10" color="#61DDAA" />
            </div>
          </div>
          <div class="benefit-grid">
            <div class="benefit-item"><div class="bi-num" style="color:#61DDAA">{{ benefitSummary.done }}</div><div class="bi-label">已完成</div></div>
            <div class="benefit-item"><div class="bi-num" style="color:#E8684A">{{ benefitSummary.highPending }}</div><div class="bi-label">高优待处置</div></div>
            <div class="benefit-item"><div class="bi-num" style="color:#9270CA">{{ benefitSummary.rate }}%</div><div class="bi-label">完成率</div></div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="16">
        <el-card shadow="never" class="table-card pending-card">
          <div class="card-head">
            <span class="card-title">高优先级待处置</span>
            <el-tag size="small" type="warning">{{ pendingHigh.length }} 项待跟进</el-tag>
          </div>
          <el-table :data="pendingHigh" border stripe size="small" style="width: 100%">
            <el-table-column prop="id" label="编号" width="160" />
            <el-table-column prop="type" label="类型" width="110" />
            <el-table-column prop="content" label="建议内容" min-width="220" show-overflow-tooltip />
            <el-table-column label="优先级" width="70" align="center">
              <template #default="{ row }"><el-tag size="small" :type="priorityTag(row.priority)">{{ row.priority }}</el-tag></template>
            </el-table-column>
            <el-table-column prop="owner" label="责任部门" width="100" />
            <el-table-column label="状态" width="80" align="center">
              <template #default="{ row }"><el-tag size="small" :type="statusTag(row.status)">{{ row.status }}</el-tag></template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right" align="center">
              <template #default="{ row }">
                <el-button v-if="row.status === '待采纳'" link type="success" @click="adopt(row)">采纳</el-button>
                <el-button v-if="row.status === '已采纳'" link type="primary" @click="execute(row)">派发</el-button>
                <el-button v-if="row.status === '执行中'" link type="success" @click="complete(row)">完成</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="query-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="优先级">
          <el-select v-model="query.priority" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="p in ['高', '中', '低']" :key="p" :label="p" :value="p" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="s in ['待采纳', '已采纳', '执行中', '已完成', '已驳回']" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item label="来源">
          <el-select v-model="query.sourceType" placeholder="全部" clearable style="width: 130px">
            <el-option label="模式" value="模式" />
            <el-option label="趋势" value="趋势" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search">查询</el-button>
          <el-button :icon="RefreshLeft" @click="query = {}; page = 1">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card">
      <div class="toolbar">
        <span class="card-title">决策建议清单</span>
        <el-tag size="small" type="info">共 {{ filtered.length }} 条</el-tag>
        <el-button link type="primary" :icon="MagicStick" @click="openAnalysis">智能分析</el-button>
      </div>
      <el-table :data="paged" border stripe size="small" style="width: 100%">
        <el-table-column prop="id" label="编号" width="170" />
        <el-table-column label="来源" width="150">
          <template #default="{ row }">
            <el-tag size="small" type="info">{{ row.sourceType }}</el-tag>
            <span class="src-id">{{ row.sourceId }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="type" label="建议类型" width="110" />
        <el-table-column prop="content" label="建议内容" min-width="280" show-overflow-tooltip />
        <el-table-column prop="priority" label="优先级" width="80">
          <template #default="{ row }"><el-tag size="small" :type="priorityTag(row.priority)">{{ row.priority }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="owner" label="责任部门" width="110" />
        <el-table-column prop="benefit" label="预期收益" width="170" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }"><el-tag size="small" :type="statusTag(row.status)">{{ row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" :icon="View" @click="openDetail(row)">依据</el-button>
            <el-button v-if="row.status === '待采纳'" link type="success" :icon="Check" @click="adopt(row)">采纳</el-button>
            <el-button v-if="row.status === '待采纳'" link type="danger" :icon="Close" @click="reject(row)">驳回</el-button>
            <el-button v-if="row.status === '待采纳'" link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.status === '已采纳'" link type="primary" :icon="Promotion" @click="execute(row)">派发执行</el-button>
            <el-button v-if="row.status === '执行中'" link type="success" :icon="CircleCheck" @click="complete(row)">标记完成</el-button>
            <el-button v-if="row.status === '已完成' || row.status === '已驳回'" link type="primary" :icon="RefreshRight" @click="openAnalysis">重新分析</el-button>
            <el-button v-if="row.status === '已完成' || row.status === '已驳回'" link type="danger" :icon="Delete" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-wrap">
        <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" :total="filtered.length" background />
      </div>
    </el-card>

    <!-- 决策依据抽屉 -->
    <el-drawer v-model="drawerVisible" title="决策依据" size="420px">
      <template v-if="current">
        <div class="drawer-block">
          <div class="d-label">建议编号</div><div class="d-val">{{ current.id }}</div>
          <div class="d-label">建议类型 / 优先级</div><div class="d-val">{{ current.type }} / {{ current.priority }}</div>
          <div class="d-label">责任部门</div><div class="d-val">{{ current.owner }}</div>
          <div class="d-label">预期收益</div><div class="d-val">{{ current.benefit }}</div>
          <div class="d-label">建议内容</div><div class="d-val">{{ current.content }}</div>
        </div>
        <el-divider />
        <div v-if="sourceDetail" class="drawer-block">
          <div class="d-label">{{ sourceDetail.title }}</div>
          <div class="d-val strong">{{ sourceDetail.name }}</div>
          <div class="d-label">说明</div>
          <div class="d-val">{{ sourceDetail.desc }}</div>
        </div>
        <el-empty v-else description="未找到来源记录" />
      </template>
    </el-drawer>

    <!-- 智能分析对话框 -->
    <el-dialog v-model="analysisVisible" title="智能分析 · 生成决策建议" width="820px" :close-on-click-modal="false">
      <div class="analysis-scope">
        <el-icon color="#5B8FF9"><InfoFilled /></el-icon>
        <span>将基于当前 <b>模式发现（24 条）</b> 与 <b>趋势预警（5 个）</b> 进行关联分析，推导可落地的决策建议。</span>
      </div>

      <!-- 分析过程 -->
      <div v-if="analyzing || analyzed" class="analysis-process">
        <el-steps :active="currentStep + 1" align-center finish-status="success" process-status="process">
          <el-step v-for="(s, i) in analysisSteps" :key="i" :title="s" />
        </el-steps>
        <div class="analysis-log">
          <div v-for="(l, i) in logLines" :key="i" class="log-line">
            <el-icon color="#67c23a"><CircleCheckFilled /></el-icon><span>{{ l }}</span>
          </div>
          <div v-if="analyzing" class="log-line loading"><el-icon class="is-loading"><Loading /></el-icon><span>正在分析…</span></div>
        </div>
      </div>

      <!-- 候选决策 -->
      <div v-if="analyzed" class="candidates">
        <div class="cand-head">
          <span class="card-title">分析生成的候选决策建议</span>
          <el-checkbox :model-value="selectedCandidates.length === candidates.length && candidates.length > 0"
            @change="(v: boolean) => (selectedCandidates = v ? candidates.map(c => c.id) : [])">全选</el-checkbox>
        </div>
        <el-table :data="candidates" border size="small" max-height="320" @row-click="(row: Decision) => toggleCandidate(row.id)" row-key="id" style="cursor: pointer">
          <el-table-column width="48" align="center">
            <template #default="{ row }"><el-checkbox :model-value="selectedCandidates.includes(row.id)" @click.stop /></template>
          </el-table-column>
          <el-table-column label="来源" width="120">
            <template #default="{ row }"><el-tag size="small" type="info">{{ row.sourceType }}</el-tag><span class="src-id">{{ row.sourceId }}</span></template>
          </el-table-column>
          <el-table-column prop="type" label="建议类型" width="110" />
          <el-table-column prop="content" label="建议内容" min-width="240" show-overflow-tooltip />
          <el-table-column label="优先级" width="70" align="center">
            <template #default="{ row }"><el-tag size="small" :type="priorityTag(row.priority)">{{ row.priority }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="benefit" label="预期收益" width="170" show-overflow-tooltip />
        </el-table>
      </div>

      <template #footer>
        <template v-if="!analyzing && !analyzed">
          <el-button @click="analysisVisible = false">取消</el-button>
          <el-button type="primary" :icon="MagicStick" @click="runAnalysis">开始分析</el-button>
        </template>
        <template v-else-if="analyzing">
          <el-button disabled>分析中…</el-button>
        </template>
        <template v-else>
          <el-button @click="runAnalysis">重新分析</el-button>
          <el-button type="primary" @click="confirmCandidates">采纳选中项（{{ selectedCandidates.length }}）</el-button>
        </template>
      </template>
    </el-dialog>

    <!-- 新增建议对话框 -->
    <el-dialog v-model="addVisible" title="新增决策建议" width="560px">
      <el-form :model="addForm" label-width="90px" label-position="right">
        <el-form-item label="来源类型">
          <el-radio-group v-model="addForm.sourceType">
            <el-radio label="模式">模式</el-radio><el-radio label="趋势">趋势</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="来源编号">
          <el-input v-model="addForm.sourceId" placeholder="如 P-20261126-001 / T-20261121" />
        </el-form-item>
        <el-form-item label="建议类型">
          <el-input v-model="addForm.type" placeholder="如 预防性维护、流程优化" />
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="addForm.priority" style="width: 100%">
            <el-option v-for="p in ['高', '中', '低']" :key="p" :label="p" :value="p" />
          </el-select>
        </el-form-item>
        <el-form-item label="责任部门">
          <el-input v-model="addForm.owner" placeholder="如 装备保障部" />
        </el-form-item>
        <el-form-item label="预期收益">
          <el-input v-model="addForm.benefit" placeholder="如 预计降低故障率 18%" />
        </el-form-item>
        <el-form-item label="建议内容">
          <el-input v-model="addForm.content" type="textarea" :rows="3" placeholder="请输入建议内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addVisible = false; resetAdd()">取消</el-button>
        <el-button type="primary" @click="submitAdd">保存</el-button>
      </template>
    </el-dialog>

    <!-- 编辑对话框 -->
    <el-dialog v-model="editVisible" title="编辑决策建议" width="560px">
      <el-form :model="editForm" label-width="90px" label-position="right">
        <el-form-item label="建议类型"><el-input v-model="editForm.type" /></el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="editForm.priority" style="width: 100%">
            <el-option v-for="p in ['高', '中', '低']" :key="p" :label="p" :value="p" />
          </el-select>
        </el-form-item>
        <el-form-item label="责任部门"><el-input v-model="editForm.owner" /></el-form-item>
        <el-form-item label="预期收益"><el-input v-model="editForm.benefit" /></el-form-item>
        <el-form-item label="建议内容"><el-input v-model="editForm.content" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
  .bdac-page { height: calc(100vh - 119px); padding: 15px; box-sizing: border-box; overflow: auto; background-color: #f5f7fa; }
  .page-head { display: flex; align-items: flex-start; justify-content: space-between; margin-bottom: 12px; }
  .page-head h3 { margin: 0 0 6px; font-size: 18px; font-weight: 600; color: #303133; }
  .page-head p { margin: 0; font-size: 13px; color: #909399; }
  .head-actions { display: flex; gap: 8px; }

  .stat-row { margin-bottom: 12px; }
  .stat-card { border: 1px solid #e4e7ed; border-radius: 6px; }
  .stat-card :deep(.el-card__body) { display: flex; align-items: center; gap: 12px; padding: 14px 16px; }
  .stat-dot { width: 10px; height: 36px; border-radius: 5px; }
  .stat-label { font-size: 12px; color: #909399; }
  .stat-value { font-size: 24px; font-weight: 700; }

  .chart-card, .loop-card, .query-card, .table-card { margin-bottom: 12px; border: 1px solid #e4e7ed; border-radius: 6px; }
  .card-title { font-size: 14px; font-weight: 600; color: #303133; }
  .chart { width: 100%; height: 220px; }
  .loop-card :deep(.el-card__body) { padding: 24px 16px; }
  .loop { display: flex; align-items: center; justify-content: space-between; }
  .loop-item { display: flex; flex-direction: column; align-items: center; gap: 6px; font-size: 12px; color: #909399; }
  .loop-item.active { color: #5B8FF9; font-weight: 600; }
  .loop-item .el-icon { font-size: 20px; }
  .loop-item.active .el-icon { color: #5B8FF9; }
  .arrow { color: #c0c4cc; font-size: 16px; }

  /* 决策闭环各阶段进度条 */
  .stage-bars { margin-top: 20px; display: flex; flex-direction: column; gap: 11px; }
  .stage-bar-item { display: flex; flex-direction: column; gap: 5px; }
  .sb-label { display: flex; justify-content: space-between; font-size: 12px; color: #606266; }
  .sb-meta { color: #909399; }
  .sb-track { height: 8px; background: #f0f2f5; border-radius: 4px; overflow: hidden; }
  .sb-fill { height: 100%; border-radius: 4px; transition: width .4s; }

  /* 决策收益概览 */
  .benefit-card :deep(.el-card__body) { padding: 16px; }
  .benefit-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
  .bnum { font-size: 30px; font-weight: 700; color: #303133; }
  .bunit { font-size: 13px; font-weight: 400; color: #909399; margin-left: 4px; }
  .brate { flex: 1; margin-left: 22px; }
  .brate-label { font-size: 12px; color: #909399; margin-bottom: 5px; }
  .benefit-grid { display: flex; justify-content: space-around; border-top: 1px dashed #ebeef5; padding-top: 12px; }
  .benefit-item { text-align: center; }
  .bi-num { font-size: 20px; font-weight: 700; }
  .bi-label { font-size: 12px; color: #909399; margin-top: 2px; }

  .card-head { display: flex; align-items: center; gap: 8px; padding: 4px 0 10px; }

  .query-card :deep(.el-card__body) { padding: 14px 16px 2px; }
  .table-card :deep(.el-card__body) { padding: 12px 16px; }
  .toolbar { display: flex; align-items: center; gap: 8px; padding: 4px 0 10px; }
  .src-id { margin-left: 6px; font-size: 12px; color: #909399; }
  .pagination-wrap { display: flex; justify-content: flex-end; padding-top: 10px; }

  .drawer-block { font-size: 13px; }
  .d-label { color: #909399; margin-bottom: 2px; margin-top: 10px; }
  .d-val { color: #303133; line-height: 1.6; }
  .d-val.strong { font-weight: 600; }

  .analysis-scope { display: flex; align-items: center; gap: 8px; background: #ecf5ff; border: 1px solid #d9ecff; border-radius: 6px; padding: 10px 12px; font-size: 13px; color: #606266; margin-bottom: 14px; }
  .analysis-process { margin-bottom: 14px; }
  .analysis-log { margin-top: 12px; background: #fafafa; border-radius: 6px; padding: 10px 12px; min-height: 60px; }
  .log-line { display: flex; align-items: center; gap: 6px; font-size: 12px; color: #606266; padding: 3px 0; }
  .log-line.loading { color: #5B8FF9; }
  .cand-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; }
</style>

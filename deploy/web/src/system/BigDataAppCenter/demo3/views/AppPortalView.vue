<template>
  <div class="portal-layout">
    <!-- 左侧目录过滤栏 -->
    <aside class="art-card portal-left">
      <div class="pl-head">应用目录分组</div>
      <div class="pl-cats">
        <div v-for="cat in categories" :key="cat.value" class="pl-cat-item"
          :class="{ 'is-active': categoryFilter === cat.value }" @click="categoryFilter = cat.value">
          <span>{{ cat.label }}</span>
          <span class="pl-count">{{ cat.count }}</span>
        </div>
      </div>

      <div class="pl-head" style="margin-top: 14px;">平台运行指标</div>
      <div class="pl-stats">
        <div class="pls-row"><span>数据湖规模</span><strong>1.38 亿条</strong></div>
        <div class="pls-row" @click="router.push('/bdac_analysis/bdac_app_components')"><span>分析组件</span><strong>{{
          store.componentLibrary.length }} 个</strong></div>
        <div class="pls-row" @click="router.push('/bdac_analysis/bdac_app_configurator')"><span>已配置页面</span><strong>{{
          managedApps.length }} 个</strong></div>
        <div class="pls-row" @click="router.push('/bdac_analysis/bdac_app_decisions')"><span>待处理预警</span><strong
            style="color:#f56c6c;">{{ pendingAlertCount }} 条</strong></div>
      </div>

      <div class="pl-head" style="margin-top: 14px;">最近访问</div>
      <div class="recent-list">
        <div v-for="item in recentApps" :key="item.id" class="recent-item" @click="openApp(item)">
          <div class="recent-name">{{ item.name }}</div>
          <div class="recent-meta">{{ item.version }} · {{ item.category }}</div>
        </div>
        <div v-if="!recentApps.length" class="recent-empty">进入应用后会出现在这里</div>
      </div>
    </aside>

    <!-- 中间应用列表工作区 -->
    <section class="h-panel portal-main">
      <div class="portal-title-bar">
        <div class="ptb-left">
          <h2>智慧应用</h2>
        </div>
      </div>
      <div class="h-panel-header">
        <div class="pm-filters">
          <el-input v-model="keyword" size="small" placeholder="检索应用名称、绑定模型或负责人..." clearable prefix-icon="Search"
            style="width: 240px" />
          <el-select v-model="appTypeFilter" size="small" style="width: 130px">
            <el-option label="全部类型" value="全部" />
            <el-option label="主题分析应用" value="dashboard" />
            <el-option label="专项业务应用" value="application" />
          </el-select>
          <el-select v-model="statusFilter" size="small" style="width: 115px">
            <el-option label="全部状态" value="全部" />
            <el-option label="已发布" value="已发布" />
            <el-option label="审核中" value="审核中" />
          </el-select>
        </div>
        <div class="pm-actions">
          <el-radio-group v-model="viewMode" size="small">
            <el-radio-button value="table">列表视图</el-radio-button>
            <el-radio-button value="cards">宫格视图</el-radio-button>
          </el-radio-group>
          <el-button size="small" type="primary" icon="Plus"
            @click="router.push('/bdac_analysis/bdac_app_configurator')">配置应用</el-button>
        </div>
      </div>

      <div class="h-panel-body compact-body">
        <el-table v-if="viewMode === 'table'" :data="filteredApps" size="small" style="width: 100%">
          <el-table-column label="大数据应用" min-width="235">
            <template #default="{ row }">
              <a class="app-link" @click="openApp(row)">{{ row.name }}</a>
              <div class="app-sub">{{ row.version }} · 访问 {{ row.visits }} 次 · {{ row.owner }}</div>
            </template>
          </el-table-column>
          <el-table-column label="业务场景" min-width="255">
            <template #default="{ row }">
              <div class="app-scenario">{{ row.scenario || '—' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="使用角色" width="150" show-overflow-tooltip>
            <template #default="{ row }">{{ row.persona || '—' }}</template>
          </el-table-column>
          <el-table-column label="输入条件" width="175" show-overflow-tooltip>
            <template #default="{ row }">{{ row.inputs || '—' }}</template>
          </el-table-column>
          <el-table-column label="输出产物" width="185">
            <template #default="{ row }">
              <el-tag v-for="o in row.outputs" :key="o" size="small" effect="plain" class="out-tag">{{ o }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === '已发布' ? 'success' : 'warning'" size="small">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="240" align="center" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="primary" @click="openApp(row)">手动执行</el-button>
              <el-button size="small" @click="openConfig(row)">配置</el-button>
              <el-button size="small" type="warning" @click="openSchedule(row)">定时配置</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div v-else class="apps-grid">
          <div v-for="app in filteredApps" :key="app.id" class="app-card">
            <div class="ac-top">
              <strong class="ac-name" @click="openApp(app)">{{ app.name }}</strong>
              <el-tag size="small" :type="app.status === '已发布' ? 'success' : 'warning'">{{ app.version }} · {{
                app.status
              }}</el-tag>
            </div>
            <div class="ac-meta">
              <div><span>场景：</span>{{ app.scenario }}</div>
              <div><span>角色：</span>{{ app.persona }}</div>
              <div><span>输入：</span>{{ app.inputs }}</div>
              <div class="ac-outputs">
                <span>产物：</span>
                <el-tag v-for="o in app.outputs" :key="o" size="small" effect="plain" class="out-tag">{{ o }}</el-tag>
              </div>
            </div>
            <div class="ac-foot">
              <span class="ac-owner">{{ app.visits }}次访问 · {{ app.boundModel }}</span>
              <div class="ac-btns">
                <el-button size="small" type="primary" @click="openApp(app)">手动执行</el-button>
              </div>
            </div>
          </div>
        </div>

      </div>
    </section>

    <!-- 定时配置弹窗：与数据编排的定时任务弹窗一致 -->
    <ScheduleDialog
      v-model="scheduleVisible"
      target-label="应用"
      :flow-id="scheduleApp?.id"
      :flow-name="scheduleApp?.name"
      :initial="scheduleInitial"
      @save="saveSchedule"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onActivated } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { analysisStore } from '#bdac-demo/stores/analysisStore'
import { appCenterApi } from '#bdac-demo/api/appCenterApi'
import ScheduleDialog from '../components/ScheduleDialog.vue'

const router = useRouter()
const store = analysisStore

const keyword = ref('')
const categoryFilter = ref('全部')
const statusFilter = ref('全部')
const viewMode = ref('table')
const appTypeFilter = ref('全部')

/* ---------------- 真实应用目录：配置台生成并保存的页面同步进入智慧应用中心 ---------------- */
const mapRealApp = (row) => ({
  id: row.app_id,
  name: row.app_name || row.app_id,
  category: row.category || '智慧应用',
  appType: row.app_type || 'dashboard',
  version: row.version || 'v1.0',
  status: row.status || '草稿',
  owner: row.owner || '配置台',
  datasetId: row.dataset_id || 'ds_rd_proc_v1',
  desc: row.description || '',
  scenario: row.description || row.category || '由应用与页面配置生成的智慧应用页面',
  persona: '业务分析人员',
  inputs: '分析范围 · 阈值 · 时间窗口',
  outputs: ['专题看板', 'RESTful API', '分析报告'],
  visits: Number(row.visits || 0),
  boundModel: '—',
  permission: '机载研云 · 全租户授权',
  updatedAt: row.last_updated_date || '',
  routePath: `/bdac_app/runtime/${row.app_id}`,
  _real: true,
})

const mergeRealApps = (list) => {
  list.forEach((mapped) => {
    const idx = store.apps.findIndex(a => a.id === mapped.id)
    if (idx >= 0) {
      const prev = store.apps[idx]
      store.apps[idx] = {
        ...prev,
        ...mapped,
        themeId: prev.themeId || mapped.themeId,
        scenario: prev.scenario || mapped.scenario,
        persona: prev.persona || mapped.persona,
        inputs: prev.inputs || mapped.inputs,
        outputs: prev.outputs?.length ? prev.outputs : mapped.outputs,
        boundModel: prev.boundModel && prev.boundModel !== '待绑定已发布模型' ? prev.boundModel : mapped.boundModel,
      }
    } else {
      store.apps.push(mapped)
    }
  })
}

const realAppIds = ref([])

const loadRealApps = async () => {
  try {
    const list = await appCenterApi.apps({})
    const rows = Array.isArray(list) ? list : []
    if (rows.length) {
      mergeRealApps(rows.map(mapRealApp))
    }
    realAppIds.value = rows.map(row => row.app_id)
  } catch (err) {
    console.warn('[智慧应用] 真实应用目录加载失败：', err?.message || err)
  }
}

onMounted(loadRealApps)
onActivated(loadRealApps)

/** 应用清单与「应用与页面配置」保持一致：只展示后端维护的应用（新增/删除双向同步） */
const managedApps = computed(() => store.apps.filter(app => realAppIds.value.includes(app.id)))

const publishedModelCount = computed(() => store.models.filter(m => m.status === '已发布').length)
const publishedCount = computed(() => managedApps.value.filter(a => a.status === '已发布').length)

// 待处理预警：决策台账中尚未确认的预警数量
const pendingAlertCount = computed(() => store.alerts.filter(a => !store.acknowledgedAlertIds.includes(a.id)).length)

// 最近访问：由「打开应用」写入的留痕反查，最多 5 个，去重
const recentApps = computed(() => {
  const ids = []
  store.activityLogs.forEach(log => {
    if (log.appId && !ids.includes(log.appId)) ids.push(log.appId)
  })
  return ids.slice(0, 5).map(id => managedApps.value.find(a => a.id === id)).filter(Boolean)
})

const categories = computed(() => {
  const visible = managedApps.value.filter(a => a.status !== '已停用')
  const dynamicCats = [...new Set(visible.map(a => a.category).filter(Boolean))]
  return [
    { label: '全部应用', value: '全部', count: visible.length },
    ...dynamicCats.map(c => ({
      label: c,
      value: c,
      count: visible.filter(a => a.category === c).length,
    })),
  ]
})

const filteredApps = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return managedApps.value.filter(a => {
    // 已停用应用不在门户目录出现（招标 7.2.2.3.2：停用后不可访问）
    if (a.status === '已停用') return false
    const matchCat = categoryFilter.value === '全部' || a.category === categoryFilter.value
    const matchType = appTypeFilter.value === '全部' || a.appType === appTypeFilter.value
    const matchStatus = statusFilter.value === '全部' || a.status === statusFilter.value
    const matchKw = !kw || a.name.toLowerCase().includes(kw) || a.boundModel.toLowerCase().includes(kw)
      || a.owner.toLowerCase().includes(kw) || (a.scenario || '').toLowerCase().includes(kw)
    return matchCat && matchType && matchStatus && matchKw
  })
})

// 进入应用 = 进入该应用的引导式分析（表单页 → 步骤页 → 结果页，招标 7.2.2.3.2）
const openApp = async (app) => {
  // 配置台发布的页面：直接进入组件化结果页菜单
  if (app.id.startsWith('app_pub_')) {
    app.visits += 1
    store.pushActivity({
      type: 'app',
      appId: app.id,
      title: `打开应用「${app.name}」`,
      detail: `${app.category} · ${app.version}`,
    })
    router.push(`/bdac_analysis/${app.id}`)
    return
  }
  // 飞控航电研制质量分析：独立分析页
  if (app.id === 'app_flight_rnd_quality') {
    app.visits = (app.visits || 0) + 1
    store.pushActivity({
      type: 'app',
      appId: app.id,
      title: `打开应用「${app.name}」`,
      detail: `${app.category} · ${app.version}`,
    })
    router.push('/bdac_analysis/bdac_app_flight_quality')
    return
  }
  // 配置台生成的真实应用：进入前拉取最新页面配置，运行态按真实槽位渲染
  if (app._real) {
    try {
      const cfg = await appCenterApi.pageGet({ app_id: app.id })
      if (cfg) {
        const target = store.apps.find(a => a.id === app.id)
        if (target) target.pageConfig = cfg
      }
    } catch (err) {
      console.warn('[智慧应用] 页面配置加载失败：', err?.message || err)
    }
  }
  app.visits += 1
  store.pushActivity({
    type: 'app',
    appId: app.id,
    title: `打开应用「${app.name}」`,
    detail: `${app.category} · ${app.version}`,
  })
  router.push(`/bdac_app/runtime/${app.id}`)
}

const openConfig = app => {
  store.activeConfigThemeId = app.themeId || 'theme_rd_process'
  router.push({ path: '/bdac_analysis/bdac_app_configurator', query: { themeId: app.themeId, appId: app.id } })
}

/* ---------------- 定时配置（弹窗样式与数据编排一致） ---------------- */
const scheduleVisible = ref(false)
const scheduleApp = ref(null)
const scheduleInitial = ref({})

const openSchedule = async (app) => {
  scheduleApp.value = app
  scheduleInitial.value = { enabled: false, taskName: `${app.name || app.id}定时任务` }
  try {
    const s = await appCenterApi.appScheduleGet({ app_id: app.id })
    if (s) {
      scheduleInitial.value = {
        enabled: !!s.enabled,
        taskName: s.task_name || `${app.name || app.id}定时任务`,
        cycle: s.cycle || 'day',
        cron: s.cron || '0 0 2 * * ?',
        startDate: s.start_date || '',
        endDate: s.end_date || '',
        concurrency: s.concurrency || 'sequential',
        timeoutMin: s.timeout_min ?? 30,
        retryCount: s.retry_count ?? 2,
        notifyEmail: s.notify_email || '',
        remark: s.remark || ''
      }
    }
  } catch (err) {
    console.warn('[智慧应用] 定时配置加载失败：', err?.message || err)
  }
  scheduleVisible.value = true
}

const saveSchedule = async (payload) => {
  if (!scheduleApp.value) return
  try {
    const res = await appCenterApi.appScheduleSave({ app_id: scheduleApp.value.id, ...payload })
    if (res?.success === false) throw new Error(res.message || '保存失败')
    ElMessage.success('定时配置已保存')
  } catch (err) {
    ElMessage.error(`定时配置保存失败：${err?.message || err}`)
  }
}
</script>

<style scoped>
.portal-layout {
  display: grid;
  grid-template-columns: 220px 1fr;
  gap: 10px;
  min-height: var(--art-full-height);
}

.portal-left,
.portal-right {
  padding: 12px;
  display: flex;
  flex-direction: column;
}

.pl-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13.5px;
  font-weight: 600;
  color: #323251;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  margin-bottom: 8px;
}

.portal-title-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  background: #fff;
}

.ptb-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ptb-left h2 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #323251;
}

.ptb-right {
  font-size: 12px;
  color: #909399;
}

.recent-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.recent-item {
  padding: 6px 8px;
  border-radius: 5px;
  cursor: pointer;
}

.recent-item:hover {
  background: #f5f7fa;
}

.recent-name {
  font-size: 12.5px;
  color: #323251;
}

.recent-meta {
  margin-top: 2px;
  font-size: 11px;
  color: #909399;
}

.recent-empty {
  padding: 10px 8px;
  font-size: 11.5px;
  color: #a8abb2;
}

.ac-outputs {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}

.pl-cats {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.pl-cat-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 7px 10px;
  border-radius: 6px;
  font-size: 13px;
  color: #606266;
  cursor: pointer;
}

.pl-cat-item:hover {
  background: #f5f7fa;
}

.pl-cat-item.is-active {
  background: #eaf7f8;
  color: #36B4BD;
  font-weight: 500;
}

.pl-count {
  font-size: 12px;
  color: #909399;
}

.pl-stats {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.pls-row {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  padding: 6px 8px;
  border-radius: 5px;
  background: #fafbfc;
  border: 1px solid var(--el-border-color-lighter);
  cursor: pointer;
  color: #606266;
}

.pls-row:hover {
  border-color: #36B4BD;
}

.pls-row strong {
  color: #2b9097;
}

.compact-body {
  padding: 10px 14px;
}

.pm-filters,
.pm-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.app-link {
  color: #2b9097;
  font-weight: 500;
  cursor: pointer;
}

.app-link:hover {
  text-decoration: underline;
}

.apps-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.app-card {
  padding: 12px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 8px;
}

.ac-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
}

.ac-name {
  font-size: 14px;
  color: #303133;
  cursor: pointer;
}

.ac-name:hover {
  color: #36B4BD;
}

.muted-cell { color: #a8abb2; font-size: 12px; }
.app-sub { margin-top: 2px; font-size: 11px; color: #a1a8b8; }
.app-scenario { font-size: 12.5px; color: #303133; line-height: 1.5; }
.app-bid { margin-top: 2px; font-size: 11px; color: #a1a8b8; line-height: 1.4; }
.out-tag { margin: 1px 3px 1px 0; font-size: 11px; }

.ac-meta {
  font-size: 12px;
  color: #606266;
  line-height: 1.7;
}

.ac-meta span {
  color: #909399;
}

.ac-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 6px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.ac-owner {
  font-size: 11.5px;
  color: #909399;
}

.ac-btns {
  display: flex;
  gap: 6px;
}

.pr-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.pr-alert {
  padding: 8px 10px;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background: #fafbfc;
  font-size: 12px;
}

.pr-alert.is-danger {
  border-left: 3px solid #f56c6c;
  background: #fef0f0;
}

.pr-alert.is-warning {
  border-left: 3px solid #e6a23c;
  background: #fdf6ec;
}

.pra-title {
  color: #303133;
  font-weight: 500;
  line-height: 1.4;
  margin-bottom: 3px;
}

.pra-meta {
  font-size: 11px;
  color: #7987a1;
}

.pr-log {
  padding: 8px 10px;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background: #fafbfc;
  font-size: 12px;
}

.prl-name {
  color: #303133;
  font-weight: 500;
  margin-bottom: 2px;
}

.prl-meta {
  font-size: 11px;
  color: #7987a1;
}

.portal-chart-panel {
  margin-top: 12px;
  padding: 10px 12px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}

.pcp-head {
  font-size: 13px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 6px;
}
</style>

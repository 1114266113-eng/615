<template>
  <div class="pa-page">
    <!-- 页头：应用与页面配置的装配工作台 -->
    <div class="h-panel pa-header">
      <div>
        <h2>应用与页面配置</h2>
        <p>
          页面组装：选择应用 → 配置结果页区块 → 为每个区块绑定「分析结果组件」与「已发布的数据编排流程」，
          保存后依次运行测试、提交审核、发布上线；运行态按槽位执行流程并渲染结果快照。
        </p>
      </div>
      <div class="pah-ops">
        <el-tag v-if="app" size="small" :type="app.status === '已发布' ? 'success' : 'warning'">
          {{ app.version || 'v1.0' }} · {{ app.status || '草稿' }}
        </el-tag>
        <el-button size="small" class="btn-outline-primary" :loading="previewing" :disabled="!app"
          @click="runPreview">预览结果页</el-button>
        <el-button size="small" @click="loadApps" icon="Refresh">刷新</el-button>
      </div>
    </div>

    <div class="pa-layout">
      <!-- 左：应用列表 -->
      <div class="h-panel pa-apps">
        <div class="paa-head">智慧应用（{{ apps.length }}）</div>
        <div v-for="a in apps" :key="a.app_id" class="paa-item" :class="{ 'is-active': a.app_id === appId }"
          @click="selectApp(a.app_id)">
          <div class="paa-name">{{ a.app_name }}</div>
          <div class="paa-meta">{{ a.category || '—' }} · {{ a.owner || '未指定' }}</div>
          <div class="paa-status">
            <el-tag size="small" :type="a.status === '已发布' ? 'success' : 'info'" effect="plain">{{ a.status }}</el-tag>
            <span>{{ a.version || 'v1.0' }}</span>
          </div>
        </div>
        <div v-if="!apps.length" class="pa-empty">暂无应用</div>
      </div>

      <!-- 右：装配工作区 -->
      <div class="pa-work">
        <div v-if="!app" class="h-panel pa-empty-panel">请选择左侧应用</div>
        <template v-else>
          <div class="h-panel pa-app-head">
            <div class="paah-left">
              <h3>{{ app.app_name }}</h3>
              <p>{{ app.description || '暂无应用说明' }}</p>
              <div class="paah-meta">
                <span>应用编码 {{ app.app_id }}</span>
                <span>数据源 {{ app.dataset_id }}</span>
                <span>页面版本 {{ pageConfig?.pageVersion || app.version }}</span>
                <span>页面状态 {{ pageConfig?.pageStatus || app.status }}</span>
              </div>
            </div>
            <div class="paah-actions">
              <el-button size="small" :loading="saving" @click="saveConfig">保存配置</el-button>
              <el-button size="small" class="btn-outline-primary" :loading="testing" @click="runTest">运行测试</el-button>
              <el-button size="small" :loading="submitting" @click="submitReview">提交审核</el-button>
              <el-button size="small" type="primary" :loading="publishing" @click="publish">发布上线</el-button>
              <el-button size="small" @click="rollback">版本回退</el-button>
            </div>
          </div>

          <div class="h-panel pa-slot-panel">
            <div class="pasp-head">
              <span>结果页区块装配（模板 {{ pageConfig?.result?.templateId || 'tpl_four_zone' }}）</span>
              <el-button size="small" text type="primary" @click="addSlot">+ 新增区块</el-button>
            </div>
            <div class="pasp-grid">
              <div v-for="slot in slots" :key="slot.slotKey" class="pasp-slot"
                :class="slot.span === 12 ? 'is-half' : 'is-full'">
                <div class="pasp-slot-head">
                  <div class="pasp-slot-title">
                    <span class="pasp-key">{{ slot.slotKey }}</span>
                    <el-input v-model="slot.slotLabel" size="small" class="pasp-label-input" />
                  </div>
                  <div class="pasp-slot-ops">
                    <el-radio-group v-model="slot.span" size="small">
                      <el-radio-button :value="12">半宽</el-radio-button>
                      <el-radio-button :value="24">全宽</el-radio-button>
                    </el-radio-group>
                    <el-button size="small" text type="danger" @click="removeSlot(slot)">移除</el-button>
                  </div>
                </div>

                <div class="pasp-fields">
                  <el-form label-position="top" size="small">
                    <el-form-item label="分析结果组件">
                      <el-select v-model="slot.componentId" style="width: 100%" @change="onComponentChange(slot)">
                        <el-option v-for="c in components" :key="c.id" :label="`${c.name}（${c.id}）`" :value="c.id" />
                      </el-select>
                    </el-form-item>
                    <el-form-item label="数据编排流程（已发布）">
                      <el-select v-model="slot.flowId" style="width: 100%">
                        <el-option v-for="f in flowOptions(slot)" :key="f.flow_id"
                          :label="`${f.flow_name}（${f.flow_id} · ${f.version}）`" :value="f.flow_id" />
                      </el-select>
                    </el-form-item>
                    <el-form-item label="业务数据源">
                      <el-select v-model="slot.datasetId" style="width: 100%">
                        <el-option label="治理扩建集（ds_rd_proc_v1）" value="ds_rd_proc_v1" />
                        <el-option label="原始数据集（ds_rd_proc_raw_v1）" value="ds_rd_proc_raw_v1" />
                        <el-option label="异常数据集（ds_rd_proc_anom_v1）" value="ds_rd_proc_anom_v1" />
                      </el-select>
                    </el-form-item>
                    <el-form-item label="阈值 / 排序">
                      <div class="pasp-inline">
                        <el-input-number v-model="slot.config.threshold" :min="0" :max="100" size="small"
                          style="width: 110px" />
                        <el-select v-model="slot.config.sortBy" size="small" style="flex: 1">
                          <el-option label="综合风险分" value="riskScore" />
                          <el-option label="超期天数" value="overdueDays" />
                          <el-option label="规则命中数" value="ruleCount" />
                        </el-select>
                      </div>
                    </el-form-item>
                  </el-form>
                </div>

                <div class="pasp-slot-foot">
                  <span class="pasp-output">输出：{{ outputKeyOf(slot) }}</span>
                  <el-tag size="small" effect="plain" :type="flowOf(slot)?.status === '已发布' ? 'success' : 'warning'">
                    {{ flowOf(slot)?.flow_name || '未绑定流程' }}
                  </el-tag>
                </div>
              </div>
            </div>
            <div v-if="!slots.length" class="pa-empty">尚未装配任何结果页区块</div>
          </div>

          <!-- 测试结果与变更记录 -->
          <div class="pa-bottom">
            <div class="h-panel pa-test">
              <div class="pat-head">运行测试</div>
              <div v-if="testResult" class="pat-body">
                <el-alert :type="testResult.passed ? 'success' : 'error'" :closable="false" show-icon
                  :title="testResult.passed ? '页面配置校验通过，可以提交审核' : '页面配置存在未通过项'" />
                <ul class="pat-checks">
                  <li v-for="(c, i) in testResult.checks" :key="i">{{ c }}</li>
                </ul>
              </div>
              <div v-else class="pa-empty">点击「运行测试」检查区块、组件与流程绑定是否完整</div>
            </div>
            <div class="h-panel pa-changelog">
              <div class="pat-head">变更记录</div>
              <el-table :data="changelogs" size="small" max-height="220" style="width: 100%">
                <el-table-column prop="action" label="动作" width="90" />
                <el-table-column prop="version" label="版本" width="70" />
                <el-table-column prop="operator" label="操作人" width="80" />
                <el-table-column prop="note" label="说明" min-width="160" show-overflow-tooltip />
                <el-table-column prop="created_at" label="时间" width="150" show-overflow-tooltip />
              </el-table>
              <div v-if="!changelogs.length" class="pa-empty">暂无变更记录</div>
            </div>
          </div>
        </template>
      </div>
    </div>

    <!-- 结果页预览：按槽位执行数据编排流程后渲染真实结果 -->
    <el-dialog v-model="previewVisible" title="结果页预览 · 按数据编排流程运行" width="1180px" top="5vh"
      destroy-on-close>
      <div v-if="previewJob" class="pa-preview">
        <div class="pap-head">
          <span>任务 {{ previewJob.jobNo }}</span>
          <span>完成时间 {{ previewJob.finishedAt }}</span>
          <span>区块 {{ Object.keys(previewJob.slotResults || {}).length }}</span>
        </div>
        <div class="pap-grid">
          <div v-for="slot in slots" :key="slot.slotKey"
            :class="slot.span === 12 ? 'pap-slot-12' : 'pap-slot-24'">
            <AnalysisWidgetRenderer :slot-config="previewSlotOf(slot)" :preview-mode="true" :active-dataset-id="slot.datasetId"
              :selected-metadata="slot.metadataKeys || []" :runtime-result="previewResultOf(slot)" time-range="12m" />
            <div v-if="previewErrorOf(slot)" class="pap-error">流程执行失败：{{ previewErrorOf(slot) }}</div>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
// 应用与页面配置：真实应用主数据 + 页面槽位装配 + 数据编排流程绑定 + 测试/审核/发布
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import AnalysisWidgetRenderer from '#bdac-demo/components/AnalysisWidgetRenderer.vue'
import { appCenterApi } from '#bdac-demo/api/appCenterApi'

const apps = ref([])
const appId = ref('')
const app = ref(null)
const pageConfig = ref(null)
const slots = ref([])
const components = ref([])
const flows = ref([])
const changelogs = ref([])
const testResult = ref(null)
const previewVisible = ref(false)
const previewing = ref(false)
const previewJob = ref(null)
const saving = ref(false)
const testing = ref(false)
const submitting = ref(false)
const publishing = ref(false)

const publishedFlows = computed(() => flows.value.filter(f => f.status === '已发布'))

const loadApps = async () => {
  try {
    const list = await appCenterApi.apps({})
    apps.value = Array.isArray(list) ? list : []
    if (!appId.value && apps.value.length) {
      await selectApp(apps.value[0].app_id)
    } else if (appId.value) {
      const current = apps.value.find(a => a.app_id === appId.value)
      if (current) app.value = current
    }
  } catch (err) {
    ElMessage.error(`应用列表加载失败：${err?.message || err}`)
  }
}

const loadComponents = async () => {
  try {
    const list = await appCenterApi.components({})
    components.value = Array.isArray(list) ? list : []
  } catch {
    components.value = []
  }
}

const loadFlows = async () => {
  try {
    const list = await appCenterApi.flows({})
    flows.value = Array.isArray(list) ? list : []
  } catch {
    flows.value = []
  }
}

const normalizeSlot = (slot) => ({
  slotKey: slot.slotKey || `slot_${Date.now().toString().slice(-4)}`,
  slotLabel: slot.slotLabel || '结果页区块',
  span: Number(slot.span || 12),
  componentId: slot.componentId || '',
  flowId: slot.flowId || '',
  flowVersion: slot.flowVersion || '',
  outputKey: slot.outputKey || '',
  datasetId: slot.datasetId || 'ds_rd_proc_v1',
  metadataKeys: Array.isArray(slot.metadataKeys) ? [...slot.metadataKeys] : ['计划节点', '任务类型', '超期天数'],
  config: { threshold: Number(slot.config?.threshold ?? 75), sortBy: slot.config?.sortBy || 'riskScore' },
})

const selectApp = async (id) => {
  appId.value = id
  testResult.value = null
  try {
    const detail = await appCenterApi.appGet({ app_id: id })
    if (detail) {
      app.value = { ...detail, app_id: detail.app_id || id }
    }
    const cfg = await appCenterApi.pageGet({ app_id: id })
    pageConfig.value = cfg
    slots.value = (cfg?.result?.slots || []).map(normalizeSlot)
    await Promise.all([loadComponents(), loadFlows(), loadChangelog(id)])
    ensureSlotMetadata()
  } catch (err) {
    ElMessage.error(`应用配置加载失败：${err?.message || err}`)
  }
}

const loadChangelog = async (id) => {
  try {
    const list = await appCenterApi.changelog({ app_id: id })
    changelogs.value = Array.isArray(list) ? list : []
  } catch {
    changelogs.value = []
  }
}

const flowOf = (slot) => flows.value.find(f => f.flow_id === slot.flowId)
const outputKeyOf = (slot) => slot.outputKey || `${String(slot.componentId || '').replace('cmp_', '')}_result`

const flowOptions = (slot) => {
  const list = [...publishedFlows.value]
  const current = flows.value.find(f => f.flow_id === slot.flowId)
  if (current && !list.some(f => f.flow_id === current.flow_id)) list.push(current)
  return list
}

const onComponentChange = (slot) => {
  const comp = components.value.find(c => c.id === slot.componentId)
  if (comp) {
    slot.metadataKeys = [...new Set([
      ...(slot.metadataKeys || []),
      ...(comp.defaultMetadata || []),
      ...(comp.requiredFields || []),
    ])]
    slot.datasetId = comp.defaultDatasetId || slot.datasetId
  }
  slot.outputKey = `${String(slot.componentId || '').replace('cmp_', '')}_result`
}

// 槽位元数据口径补齐：组件渲染守卫所需的默认字段与必需字段必须包含在槽位口径中
const ensureSlotMetadata = () => {
  slots.value.forEach((slot) => {
    const comp = components.value.find(c => c.id === slot.componentId)
    if (!comp) return
    slot.metadataKeys = [...new Set([
      ...(slot.metadataKeys || []),
      ...(comp.defaultMetadata || []),
      ...(comp.requiredFields || []),
    ])]
  })
}

const addSlot = () => {
  const index = slots.value.length + 1
  slots.value.push(normalizeSlot({
    slotKey: `slot_${index}`,
    slotLabel: `区块 ${index}`,
    span: 12,
    componentId: components.value[0]?.id || '',
    flowId: publishedFlows.value[0]?.flow_id || '',
    datasetId: 'ds_rd_proc_v1',
    metadataKeys: components.value[0]?.defaultMetadata || [],
  }))
}

const removeSlot = (slot) => {
  slots.value = slots.value.filter(s => s.slotKey !== slot.slotKey)
}

const buildConfig = () => {
  const base = pageConfig.value || {}
  return {
    ...base,
    datasetId: app.value?.dataset_id || base.datasetId || 'ds_rd_proc_v1',
    result: {
      ...(base.result || {}),
      templateId: base.result?.templateId || 'tpl_four_zone',
      slots: slots.value,
      outputs: base.result?.outputs || {
        dashboard: true,
        api: { enabled: true, path: '/data/AppAnalyze.json' },
        report: { enabled: true, template: `${app.value?.app_name || '应用'}分析报告`, exportable: true },
      },
    },
  }
}

const saveConfig = async () => {
  if (!app.value) return
  saving.value = true
  try {
    const cfg = await appCenterApi.pageSave({ app_id: app.value.app_id, config: buildConfig() })
    pageConfig.value = cfg
    slots.value = (cfg?.result?.slots || []).map(normalizeSlot)
    ElMessage.success('页面配置已保存为草稿')
    await loadApps()
    await loadChangelog(app.value.app_id)
  } catch (err) {
    ElMessage.error(`保存失败：${err?.message || err}`)
  } finally {
    saving.value = false
  }
}

const runTest = async () => {
  testing.value = true
  try {
    await saveConfig()
    const res = await appCenterApi.pageTest({ app_id: app.value.app_id })
    testResult.value = res
    if (res.passed) {
      ElMessage.success('运行测试通过')
    } else {
      ElMessage.warning('运行测试存在未通过项，请检查区块与流程绑定')
    }
  } catch (err) {
    ElMessage.error(`测试失败：${err?.message || err}`)
  } finally {
    testing.value = false
  }
}

const submitReview = async () => {
  submitting.value = true
  try {
    await appCenterApi.pageSubmit({ app_id: app.value.app_id })
    ElMessage.success('已提交审核')
    await loadApps()
    await loadChangelog(app.value.app_id)
  } catch (err) {
    ElMessage.error(`${err?.message || err}`)
  } finally {
    submitting.value = false
  }
}

const publish = async () => {
  if (!app.value) return
  try {
    await ElMessageBox.confirm('发布后应用进入已发布状态，页面槽位按当前流程绑定执行。确认发布？', '发布确认', {
      type: 'warning', confirmButtonText: '发布', cancelButtonText: '取消',
    })
  } catch {
    return
  }
  publishing.value = true
  try {
    const res = await appCenterApi.pagePublish({ app_id: app.value.app_id })
    ElMessage.success(`已发布：${res.version}`)
    await loadApps()
    await loadChangelog(app.value.app_id)
  } catch (err) {
    ElMessage.error(`发布失败：${err?.message || err}`)
  } finally {
    publishing.value = false
  }
}

const rollback = async () => {
  try {
    await ElMessageBox.confirm('将回退到上一个页面版本，确认继续？', '版本回退', { type: 'warning' })
  } catch {
    return
  }
  try {
    const res = await appCenterApi.pageRollback({ app_id: app.value.app_id })
    ElMessage.success(`已回退到 ${res.version}`)
    await selectApp(app.value.app_id)
    await loadApps()
  } catch (err) {
    ElMessage.error(`回退失败：${err?.message || err}`)
  }
}

const previewSlotOf = (slot) => ({ ...slot, slotKey: slot.slotKey })
const previewResultOf = (slot) => {
  const item = previewJob.value?.slotResults?.[slot.slotKey]
  return item?.result || null
}
const previewErrorOf = (slot) => previewJob.value?.slotResults?.[slot.slotKey]?.error || ''

const runPreview = async () => {
  if (!app.value) return
  previewing.value = true
  try {
    await saveConfig()
    const res = await appCenterApi.analyze({ app_id: app.value.app_id })
    previewJob.value = res
    previewVisible.value = true
  } catch (err) {
    ElMessage.error(`预览失败：${err?.message || err}`)
  } finally {
    previewing.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadComponents(), loadFlows()])
  await loadApps()
})
</script>

<style scoped>
.pa-page {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: var(--art-full-height);
}

.pa-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20px;
  padding: 14px 18px;
}

.pa-header h2 {
  margin: 0 0 6px;
  font-size: 16px;
  color: #303133;
}

.pa-header p {
  margin: 0;
  max-width: 760px;
  font-size: 12.5px;
  line-height: 1.6;
  color: #7987a1;
}

.pah-ops {
  display: flex;
  align-items: center;
  gap: 8px;
}

.pa-layout {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 10px;
}

.pa-apps {
  width: 250px;
  flex: 0 0 250px;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-height: 0;
  overflow-y: auto;
}

.paa-head {
  font-size: 13px;
  font-weight: 600;
  color: #323251;
}

.paa-item {
  padding: 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  cursor: pointer;
}

.paa-item:hover {
  border-color: #7cc9cf;
}

.paa-item.is-active {
  border-color: #36B4BD;
  background: #f2fbfb;
}

.paa-name {
  font-size: 12.5px;
  font-weight: 600;
  color: #323251;
}

.paa-meta {
  margin-top: 4px;
  font-size: 11.5px;
  color: #7987a1;
}

.paa-status {
  margin-top: 6px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11px;
  color: #a8abb2;
}

.pa-work {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.pa-app-head {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  padding: 12px 16px;
}

.paah-left h3 {
  margin: 0 0 4px;
  font-size: 14px;
  color: #323251;
}

.paah-left p {
  margin: 0;
  font-size: 12px;
  color: #7987a1;
}

.paah-meta {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
  font-size: 11.5px;
  color: #606266;
}

.paah-actions {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  flex-wrap: wrap;
  max-width: 440px;
  justify-content: flex-end;
}

.pa-slot-panel {
  padding: 12px 16px;
}

.pasp-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 10px;
}

.pasp-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.pasp-slot {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  padding: 10px 12px;
  background: #fbfcfd;
}

.pasp-slot.is-full {
  grid-column: 1 / -1;
}

.pasp-slot-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.pasp-slot-title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.pasp-key {
  font-size: 11px;
  font-family: monospace;
  color: #a8abb2;
  flex: 0 0 auto;
}

.pasp-label-input {
  max-width: 250px;
}

.pasp-slot-ops {
  display: flex;
  align-items: center;
  gap: 6px;
}

.pasp-fields :deep(.el-form-item) {
  margin-bottom: 8px;
}

.pasp-fields :deep(.el-form-item__label) {
  padding-bottom: 1px;
  font-size: 11.5px;
  color: #7987a1;
}

.pasp-inline {
  display: flex;
  gap: 6px;
  width: 100%;
}

.pasp-slot-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  border-top: 1px dashed var(--el-border-color-lighter);
  padding-top: 6px;
}

.pasp-output {
  font-size: 11px;
  font-family: monospace;
  color: #7987a1;
}

.pa-bottom {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.15fr);
  gap: 10px;
}

.pa-test,
.pa-changelog {
  padding: 12px 16px;
}

.pat-head {
  font-size: 13px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 8px;
}

.pat-checks {
  margin: 8px 0 0;
  padding-left: 18px;
  font-size: 12px;
  color: #606266;
  line-height: 1.8;
}

.pa-empty {
  padding: 22px 0;
  text-align: center;
  color: #a8abb2;
  font-size: 12px;
}

.pa-empty-panel {
  padding: 50px 0;
  text-align: center;
  color: #a8abb2;
}

.pa-preview {
  max-height: calc(88vh - 130px);
  overflow-y: auto;
}

.pap-head {
  display: flex;
  gap: 18px;
  font-size: 12px;
  color: #7987a1;
  margin-bottom: 10px;
}

.pap-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.pap-slot-24 {
  grid-column: 1 / -1;
}

.pap-error {
  margin-top: 6px;
  font-size: 12px;
  color: #f56c6c;
}
</style>

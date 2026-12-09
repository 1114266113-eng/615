<template>
  <div class="theme-dashboard-page">
    <!-- 顶部两行式控制卡片：第一行标题与操作，第二行数据源与元数据配置 -->
    <section class="art-card toolbar-panel">
      <!-- 第一行：业务页面标题 + 模板与动作按钮 -->
      <div class="toolbar-row-1">
        <div class="toolbar-left">
          <div class="topic-title-wrap">
            <span class="topic-badge">{{ activeTheme.category }}</span>
            <h2 class="topic-title">{{ activeTheme.name }}</h2>
            <el-tag size="small" type="info">{{ activeTemplate.name }}</el-tag>
          </div>
          <span class="sync-time">最近更新：{{ activeTheme.updatedAt }}</span>
        </div>

        <div class="toolbar-right">
          <el-button class="btn-outline-primary" icon="Setting" @click="goToConfigurator">
            配置当前页面
          </el-button>
          <el-button class="btn-outline-primary" icon="Download" @click="exportThemeSnapshot">
            导出快照
          </el-button>
        </div>
      </div>

      <!-- 第二行：数据源 + 元数据选择（独立占一行，避免内容过长截断） -->
      <div class="toolbar-row-2">
        <div class="config-field">
          <span class="field-label">数据源</span>
          <el-select v-model="draftDatasetId" style="width: 280px" @change="onDatasetChange">
            <el-option v-for="ds in datasets" :key="ds.id" :label="ds.name" :value="ds.id" />
          </el-select>
        </div>

        <div class="config-field config-field-meta">
          <span class="field-label">元数据</span>
          <el-select v-model="draftMetadata" multiple placeholder="请选择分析维度元数据" style="width: 100%; min-width: 360px;">
            <el-option-group v-for="grp in metadataDomains" :key="grp.domain" :label="grp.domain">
              <el-option v-for="item in grp.items" :key="item.key" :label="item.key" :value="item.key" />
            </el-option-group>
          </el-select>
        </div>

        <el-button type="primary" @click="applyThemeSource">应用配置</el-button>
      </div>
    </section>

    <!-- 按页面配置模板槽位渲染真实内容 -->
    <div class="slots-grid">
      <div v-for="slot in activeTheme.slots" :key="slot.slotKey"
        :class="slot.span === 12 ? 'grid-col-12' : 'grid-col-24'">
        <AnalysisWidgetRenderer :slot-config="slot" :preview-mode="false" :enabled-insight-types="enabledInsightTypes"
          @inspect-basis="openBasisModal" @view-all-risks="allRiskDialogVisible = true"
          @open-decision="decisionDialogVisible = true" @open-insight-config="insightConfigDialogVisible = true"
          @jump-to-risk="jumpToRiskObj" />
      </div>
    </div>

    <!-- 弹窗 1：查看依据 -->
    <el-dialog v-model="basisDialogVisible" title="智能洞察依据与样本溯源" width="660px" destroy-on-close>
      <div v-if="currentInsight">
        <div class="basis-summary-box">
          <div class="basis-row"><span class="b-label">洞察结论：</span><strong>{{ currentInsight.conclusion }}</strong>
          </div>
          <div class="basis-row">
            <span class="b-label">支撑元数据：</span>
            <span><el-tag v-for="f in currentInsight.fields" :key="f" size="small" style="margin-right: 6px;">{{ f
                }}</el-tag></span>
          </div>
          <div class="basis-row"><span class="b-label">统计方法：</span><span>{{ currentInsight.method }}（{{
            currentInsight.strength }}）</span></div>
        </div>
        <el-table :data="currentInsight.samples" style="width: 100%" max-height="240">
          <el-table-column prop="issue_id" label="问题编号" width="130" />
          <el-table-column prop="model" label="型号" width="100" />
          <el-table-column prop="stage" label="阶段" width="70" />
          <el-table-column prop="clause" label="条款类别" min-width="130" />
          <el-table-column prop="level" label="问题等级" width="100" />
          <el-table-column prop="score" label="风险评分" width="85" align="center" />
        </el-table>
      </div>
      <template #footer>
        <el-button class="btn-outline-primary" @click="copyConclusion">复制结论</el-button>
        <el-button type="primary" @click="basisDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 2：查看全部高风险对象 -->
    <el-dialog v-model="allRiskDialogVisible" title="全部高风险审查对象与规则溯源" width="940px" destroy-on-close>
      <div class="dialog-filter-bar">
        <el-select v-model="riskLevelFilter" style="width: 150px">
          <el-option label="全部等级" value="全部" />
          <el-option label="高风险" value="高风险" />
          <el-option label="中风险" value="中风险" />
        </el-select>
        <span class="filter-tip">点击任意行可在下方查看触发规则及关联二期异常集摘要</span>
      </div>
      <el-table :data="filteredRiskObjects" highlight-current-row @row-click="row => selectedRiskObj = row"
        max-height="280">
        <el-table-column prop="id" label="对象编码" width="150" />
        <el-table-column prop="targetName" label="审查对象 / 批次" min-width="220" />
        <el-table-column prop="respUnit" label="责任单位" width="125" />
        <el-table-column prop="clause" label="主导条款" width="135" />
        <el-table-column prop="riskScore" label="风险评分" width="90" sortable align="center" />
        <el-table-column prop="riskLevel" label="等级" width="85" align="center">
          <template #default="{ row }">
            <el-tag :type="row.riskLevel === '高风险' ? 'danger' : 'warning'" size="small">{{ row.riskLevel }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="selectedRiskObj" class="risk-detail-drawer">
        <div class="rd-title">对象溯源详情：{{ selectedRiskObj.targetName }}</div>
        <div class="rd-grid">
          <div>
            <div class="rd-sub">触发规则列表（{{ selectedRiskObj.triggeredRules.length }} 条）</div>
            <ul class="rd-list">
              <li v-for="(r, i) in selectedRiskObj.triggeredRules" :key="i">{{ r }}</li>
            </ul>
          </div>
          <div>
            <div class="rd-sub">关联异常结果集摘要</div>
            <p class="rd-anom">{{ selectedRiskObj.anomalySummary }}</p>
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 弹窗 3：生成决策建议 -->
    <el-dialog v-model="decisionDialogVisible" title="数据驱动决策建议单" width="760px" destroy-on-close>
      <div class="decision-list">
        <div v-for="rec in airData.diagnosisText.recommendations" :key="rec.id" class="decision-item">
          <div class="dec-head">
            <el-tag :type="rec.priority === '高' ? 'danger' : 'warning'" size="small">{{ rec.priority }}优先级</el-tag>
            <strong>{{ rec.action }}</strong>
          </div>
          <div class="dec-meta">依据信号：{{ rec.signal }}</div>
          <div class="dec-meta">预期影响：{{ rec.impact }}</div>
        </div>
      </div>
      <template #footer>
        <el-button type="primary" @click="saveDecisions">保存并下发至决策台账</el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 4：配置洞察 -->
    <el-dialog v-model="insightConfigDialogVisible" title="配置智能洞察规则" width="440px">
      <el-checkbox-group v-model="enabledInsightTypes">
        <el-checkbox label="判别模式" />
        <el-checkbox label="序列模式" />
        <el-checkbox label="关联模式" />
      </el-checkbox-group>
      <template #footer>
        <el-button type="primary" @click="insightConfigDialogVisible = false">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AnalysisWidgetRenderer from '../AnalysisWidgetRenderer.vue'
import { DATASET_CATALOG, METADATA_DOMAINS, PAGE_TEMPLATES, AIRWORTHINESS_DATA } from '../analysisData'
import { analysisStore } from '../analysisStore'
import { CONFIGURATOR_PATH } from '../nav'

const props = defineProps({ themeId: { type: String, default: 'theme_airworthiness' } })
const router = useRouter()
const store = analysisStore

const datasets = DATASET_CATALOG
const metadataDomains = METADATA_DOMAINS
const airData = AIRWORTHINESS_DATA

const activeTheme = computed(() => {
  const id = props.themeId ? String(props.themeId) : 'theme_airworthiness'
  return store.getThemeById(id)
})

const activeTemplate = computed(() => PAGE_TEMPLATES.find(t => t.id === activeTheme.value.templateId) || PAGE_TEMPLATES[0])
const currentDataset = computed(() => store.getDatasetById(activeTheme.value.datasetId))

const draftDatasetId = ref(activeTheme.value.datasetId)
const draftMetadata = ref([...activeTheme.value.metadataKeys])

watch(activeTheme, (t) => {
  draftDatasetId.value = t.datasetId
  draftMetadata.value = [...t.metadataKeys]
})

const basisDialogVisible = ref(false)
const currentInsight = ref(null)
const allRiskDialogVisible = ref(false)
const riskLevelFilter = ref('全部')
const selectedRiskObj = ref(airData.highRiskObjects[0])
const decisionDialogVisible = ref(false)
const insightConfigDialogVisible = ref(false)
const enabledInsightTypes = ref(['判别模式', '序列模式', '关联模式'])

const filteredRiskObjects = computed(() =>
  riskLevelFilter.value === '全部'
    ? airData.highRiskObjects
    : airData.highRiskObjects.filter(o => o.riskLevel === riskLevelFilter.value)
)

const onDatasetChange = (id) => {
  const ds = datasets.find(d => d.id === id)
  if (ds) draftMetadata.value = [...ds.defaultMetadata]
}

const applyThemeSource = () => {
  if (!draftMetadata.value.length) {
    ElMessage.warning('请至少选择 1 项元数据')
    return
  }
  store.applyThemeDataSource(activeTheme.value.id, draftDatasetId.value, draftMetadata.value)
  ElMessage.success(`已将数据源「${currentDataset.value.name}」应用于当前页面`)
}

const goToConfigurator = () => {
  store.activeConfigThemeId = activeTheme.value.id
  router.push({ path: CONFIGURATOR_PATH, query: { themeId: activeTheme.value.id } })
}

const openBasisModal = (ins) => {
  currentInsight.value = ins
  basisDialogVisible.value = true
}

const jumpToRiskObj = (objId) => {
  const found = airData.highRiskObjects.find(o => o.id === objId)
  if (found) selectedRiskObj.value = found
  allRiskDialogVisible.value = true
}

const copyConclusion = async () => {
  try { await navigator.clipboard?.writeText(currentInsight.value?.conclusion || '') } catch { }
  ElMessage.success('已复制洞察结论')
}

const saveDecisions = () => {
  store.saveRecommendationsToRecords(airData.diagnosisText.recommendations, currentDataset.value.name)
  decisionDialogVisible.value = false
  ElMessage.success('已保存至「决策建议与预警」台账')
}

const exportThemeSnapshot = () => {
  const payload = {
    page: activeTheme.value.name,
    template: activeTemplate.value.name,
    dataset: currentDataset.value.name,
    metadata: activeTheme.value.metadataKeys,
    slots: activeTheme.value.slots.map(s => ({ slot: s.slotLabel, component: s.customTitle }))
  }
  const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `${activeTheme.value.name}_快照.json`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出当前分析快照')
}
</script>

<style scoped>
.theme-dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.toolbar-panel {
  padding: 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.toolbar-row-1 {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.toolbar-row-2 {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  padding-top: 10px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.toolbar-left {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.topic-title-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
}

.topic-badge {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 4px;
  background: #eaf7f8;
  color: #36B4BD;
  border: 1px solid #c2e8eb;
}

.topic-title {
  margin: 0;
  font-size: 16px;
  font-weight: 500;
  color: #323251;
}

.sync-time {
  font-size: 12px;
  color: #909399;
}

.toolbar-right,
.config-field {
  display: flex;
  align-items: center;
  gap: 8px;
}

.config-field-meta {
  flex: 1;
  min-width: 380px;
}

.field-label {
  font-size: 13px;
  color: #606266;
  white-space: nowrap;
}

.slots-grid {
  display: grid;
  grid-template-columns: repeat(24, 1fr);
  gap: 10px;
}

.grid-col-12 {
  grid-column: span 12;
}

.grid-col-24 {
  grid-column: span 24;
}

@media (max-width: 1360px) {
  .grid-col-12 {
    grid-column: span 24;
  }
}

.basis-summary-box {
  padding: 12px;
  background: #fafbfc;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  margin-bottom: 12px;
}

.basis-row {
  display: flex;
  gap: 8px;
  margin-bottom: 6px;
  font-size: 13px;
}

.b-label {
  width: 88px;
  color: #7987a1;
  flex-shrink: 0;
}

.dialog-filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
}

.filter-tip {
  font-size: 12px;
  color: #909399;
}

.risk-detail-drawer {
  margin-top: 12px;
  padding: 12px;
  border-radius: 6px;
  background: #eaf7f8;
  border: 1px solid #c2e8eb;
}

.rd-title {
  font-size: 14px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 8px;
}

.rd-grid {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 14px;
}

.rd-sub {
  font-size: 12px;
  font-weight: 500;
  color: #2b9097;
  margin-bottom: 4px;
}

.rd-list {
  margin: 0;
  padding-left: 18px;
  font-size: 13px;
  line-height: 1.6;
}

.rd-anom {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
}

.decision-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.decision-item {
  padding: 12px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}

.dec-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.dec-meta {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
}
</style>

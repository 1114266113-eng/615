<template>
  <div class="cfg-workbench">
    <!-- 左栏：业务分析页面列表 -->
    <aside class="art-card cfg-theme-sidebar">
      <div class="ts-header">
        <span class="ts-title">业务分析页面</span>
        <el-button size="small" class="btn-outline-primary" icon="Plus" @click="newThemeDialogVisible = true">
          新建
        </el-button>
      </div>

      <div class="ts-group-label">智慧分析中心 · 业务场景</div>
      <div class="ts-list">
        <div v-for="theme in store.themes" :key="theme.id" class="ts-item"
          :class="{ 'is-active': theme.id === store.activeConfigThemeId }" @click="selectTheme(theme.id)">
          <div class="ts-item-name">{{ theme.name }}</div>
          <!-- <div class="ts-item-sub">{{ theme.category }} · {{ tplNameById(theme.templateId) }}</div> -->
        </div>
      </div>

      <!-- <div class="ts-tip">
        提示：每个业务分析页面独立绑定「固定模板 + 区块组件 + 数据集/元数据」，无需自由拖拽，按结构化插槽装配即可。
      </div> -->
    </aside>

    <!-- 中栏：实时所见即所得模板预览区（带虚线插槽标识） -->
    <section class="art-card cfg-preview-stage">
      <!-- 预览控制条 -->
      <div class="preview-toolbar">
        <div class="pt-left">
          <span class="pt-label">预览尺寸：</span>
          <el-radio-group v-model="previewWidthMode" size="small">
            <el-radio-button value="full">自适应全屏</el-radio-button>
            <el-radio-button value="1440">1440 × 900</el-radio-button>
            <el-radio-button value="1280">1280 × 800</el-radio-button>
          </el-radio-group>
        </div>
        <div class="pt-right">
          <span class="pt-scale-tip">点击画布中虚线框区块，右侧自动定位配置</span>
          <el-button size="small" class="btn-outline-primary" icon="Monitor" @click="openRuntimePage">
            打开正式展示页
          </el-button>
        </div>
      </div>

      <!-- 点阵背景预览画布 -->
      <div class="preview-canvas-wrap">
        <div class="preview-frame" :style="previewFrameStyle">
          <!-- 模拟页面顶栏 -->
          <div class="sim-page-header">
            <div class="sim-brand">
              <span class="sim-dot"></span>
              <strong>大数据分析系统 · {{ activeTheme.name }}</strong>
              <el-tag size="small" type="info">{{ activeTemplate.name }}</el-tag>
            </div>
            <div class="sim-meta">
              <span>主数据源：{{ store.getDatasetById(activeTheme.datasetId).name }}</span>
            </div>
          </div>

          <!-- 固定模板插槽网格 -->
          <div class="sim-slots-grid">
            <div v-for="slot in activeTheme.slots" :key="slot.slotKey" class="slot-dropzone" :class="[
              slot.span === 12 ? 'span-12' : 'span-24',
              { 'is-selected': selectedSlotKey === slot.slotKey }
            ]" @click="selectedSlotKey = slot.slotKey">
              <!-- 槽位角标 -->
              <div class="slot-corner-badge" :class="{ 'is-selected': selectedSlotKey === slot.slotKey }">
                {{ slot.slotLabel }}
              </div>

              <AnalysisWidgetRenderer :slot-config="slot" :preview-mode="true" />
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 右栏：固定模板选择 + 区块逐一装配面板 -->
    <aside class="art-card cfg-inspector">
      <div class="ins-top-bar">
        <div>
          <div class="ins-title">页面配置 · {{ activeTheme.name }}</div>
          <div class="ins-sub">先选页面模板，再配置模板每一块展示内容</div>
        </div>
        <el-button type="primary" size="small" @click="saveThemeConfig">保存配置</el-button>
      </div>

      <el-scrollbar class="ins-scroll">
        <div class="ins-body">
          <!-- 1. 页面模板选择区 -->
          <div class="ins-section">
            <div class="ins-sec-head">
              <span class="sec-title">1. 页面模板</span>
              <span class="sec-code">{{ activeTemplate.code }}</span>
            </div>

            <el-select :model-value="activeTheme.templateId" style="width: 100%; margin-bottom: 10px;"
              @change="onTemplateChange">
              <el-option v-for="tpl in pageTemplates" :key="tpl.id" :label="`${tpl.name} (${tpl.slots.length} 个区块)`"
                :value="tpl.id" />
            </el-select>

            <!-- 模板结构缩略示意图（复刻参考图蓝色块状结构卡） -->
            <div class="tpl-wireframe-card">
              <div class="tw-head">
                <strong>{{ activeTemplate.name }}</strong>
                <el-tag size="small" style="background:#eaf7f8;border-color:#c2e8eb;color:#2b9097;">
                  {{ activeTemplate.slots.length }} 个固定区块
                </el-tag>
              </div>
              <div class="tw-sketch">
                <div v-for="s in activeTemplate.slots" :key="s.slotKey" class="tw-block"
                  :class="s.span === 12 ? 'w-half' : 'w-full'">
                  {{ s.slotKey.replace('slot_', '区块') }}
                </div>
              </div>
              <div class="tw-desc">{{ activeTemplate.desc }}</div>
              <div class="tw-meta">
                <div><span>排布方式：</span><code>{{ activeTemplate.code }}</code></div>
                <div><span>组件来源：</span><code>@analysis/business-widgets</code></div>
              </div>
              <el-button class="btn-outline-primary" style="width: 100%; margin-top: 8px;" size="small"
                @click="resetByTemplate">
                按出厂模板重置该主题装配
              </el-button>
            </div>
          </div>

          <!-- 2. 模板各区块内容装配区 -->
          <div class="ins-section">
            <div class="ins-sec-head">
              <span class="sec-title">2. 模板区块装配</span>
              <span class="sec-code">{{ activeTheme.slots.length }} 个业务区块</span>
            </div>
            <div class="ins-note">
              当前模板固定拆分为 {{ activeTheme.slots.length }} 个区块，无需拖拽位置；在下方直接选择每个区块展示的分析组件、图表形态与数据源。
            </div>

            <div class="slot-forms">
              <div v-for="slot in activeTheme.slots" :key="slot.slotKey" class="slot-form-card"
                :class="{ 'is-selected': selectedSlotKey === slot.slotKey }" @click="selectedSlotKey = slot.slotKey">
                <div class="sfc-header">
                  <span class="sfc-label">{{ slot.slotLabel }}</span>
                  <el-tag type="success" size="small">已装配</el-tag>
                </div>

                <el-form label-position="top" size="small" class="sfc-form">
                  <el-form-item label="选择放入的分析组件">
                    <el-select :model-value="slot.componentId" style="width: 100%"
                      @change="(val) => onSlotComponentChange(slot.slotKey, val)">
                      <el-option-group v-for="cat in componentCategories" :key="cat" :label="cat">
                        <el-option v-for="comp in componentsByCategory(cat)" :key="comp.id" :label="comp.name"
                          :value="comp.id" />
                      </el-option-group>
                    </el-select>
                  </el-form-item>

                  <el-form-item label="展示标题（可选）">
                    <el-input v-model="slot.customTitle" placeholder="请输入区块展示标题" />
                  </el-form-item>

                  <el-form-item label="图表展现形态">
                    <el-select v-model="slot.chartType" style="width: 100%">
                      <el-option v-for="opt in chartOptionsForComponent(slot.componentId)" :key="opt.value"
                        :label="opt.label" :value="opt.value" />
                    </el-select>
                  </el-form-item>

                  <el-form-item label="绑定数据源（数据集）">
                    <el-select v-model="slot.datasetId" style="width: 100%">
                      <el-option v-for="ds in datasets" :key="ds.id" :label="ds.name" :value="ds.id" />
                    </el-select>
                  </el-form-item>

                  <el-form-item label="映射元数据字段">
                    <el-select v-model="slot.metadataKeys" multiple collapse-tags style="width: 100%">
                      <el-option-group v-for="grp in metadataDomains" :key="grp.domain" :label="grp.domain">
                        <el-option v-for="item in grp.items" :key="item.key" :label="item.key" :value="item.key" />
                      </el-option-group>
                    </el-select>
                  </el-form-item>
                </el-form>
              </div>
            </div>
          </div>
        </div>
      </el-scrollbar>
    </aside>

    <!-- 新建分析页面弹窗 -->
    <el-dialog v-model="newThemeDialogVisible" title="新建业务分析页面" width="460px">
      <el-form label-width="100px">
        <el-form-item label="页面名称">
          <el-input v-model="newThemeForm.name" placeholder="例如：机载软件适航专项分析" />
        </el-form-item>
        <el-form-item label="所属业务域">
          <el-input v-model="newThemeForm.category" placeholder="例如：软件工程质量" />
        </el-form-item>
        <el-form-item label="初始页面模板">
          <el-select v-model="newThemeForm.templateId" style="width: 100%">
            <el-option v-for="t in pageTemplates" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="newThemeDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="createTheme">创建并配置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { themePath } from '../nav'
import AnalysisWidgetRenderer from '../AnalysisWidgetRenderer.vue'
import {
  PAGE_TEMPLATES,
  COMPONENT_LIBRARY,
  DATASET_CATALOG,
  METADATA_DOMAINS
} from '../analysisData'
import { analysisStore } from '../analysisStore'

const props = defineProps({ initialThemeId: { type: String, default: '' } })
const router = useRouter()
const store = analysisStore

const pageTemplates = PAGE_TEMPLATES
const datasets = DATASET_CATALOG
const metadataDomains = METADATA_DOMAINS
const componentCategories = ['态势感知类', '异常预警类', '模式发现类', '趋势诊断类']

if (props.initialThemeId) {
  store.activeConfigThemeId = String(props.initialThemeId)
}

const activeTheme = computed(() => store.getThemeById(store.activeConfigThemeId))
const activeTemplate = computed(() => pageTemplates.find(t => t.id === activeTheme.value.templateId) || pageTemplates[0])
const selectedSlotKey = ref(activeTheme.value.slots[0]?.slotKey || 'slot_1')

const previewWidthMode = ref('full')
const newThemeDialogVisible = ref(false)
const newThemeForm = ref({ name: '', category: '专项协同分析', templateId: 'tpl_four_zone' })

watch(activeTheme, (t) => {
  selectedSlotKey.value = t.slots[0]?.slotKey || 'slot_1'
})

const previewFrameStyle = computed(() => {
  if (previewWidthMode.value === '1440') return { maxWidth: '1440px', margin: '0 auto' }
  if (previewWidthMode.value === '1280') return { maxWidth: '1280px', margin: '0 auto' }
  return { width: '100%' }
})

const tplNameById = (id) => pageTemplates.find(t => t.id === id)?.name || id
const componentsByCategory = (cat) => COMPONENT_LIBRARY.filter(c => c.category === cat)
const chartOptionsForComponent = (compId) => COMPONENT_LIBRARY.find(c => c.id === compId)?.chartOptions || []

const selectTheme = (id) => {
  store.activeConfigThemeId = id
}

const onTemplateChange = (newTplId) => {
  store.applyTemplateToTheme(activeTheme.value.id, newTplId)
  selectedSlotKey.value = activeTheme.value.slots[0]?.slotKey || 'slot_1'
  ElMessage.success(`已切换模板为「${tplNameById(newTplId)}」，请按新模板区块选择展示内容`)
}

const resetByTemplate = () => {
  store.resetThemeSlots(activeTheme.value.id)
  ElMessage.info('已按当前模板出厂规范重置区块装配')
}

const onSlotComponentChange = (slotKey, compId) => {
  store.changeSlotComponent(activeTheme.value.id, slotKey, compId)
}

const saveThemeConfig = () => {
  ElMessage.success(`已保存「${activeTheme.value.name}」模板及区块装配配置`)
}

const openRuntimePage = () => {
  router.push(themePath(activeTheme.value.id))
}

const createTheme = () => {
  if (!newThemeForm.value.name.trim()) {
    ElMessage.warning('请输入主题名称')
    return
  }
  const created = store.addCustomTheme(
    newThemeForm.value.name.trim(),
    newThemeForm.value.category.trim() || '自定义主题',
    newThemeForm.value.templateId
  )
  newThemeDialogVisible.value = false
  newThemeForm.value = { name: '', category: '专项协同分析', templateId: 'tpl_four_zone' }
  ElMessage.success(`已新建主题「${created.name}」，可立即选择各区块组件`)
}
</script>

<style scoped>
.cfg-workbench {
  display: grid;
  grid-template-columns: 210px 1fr 370px;
  gap: 10px;
  height: calc(100vh - 122px);
  min-height: 600px;
}

/* === 左栏：主题分类列表 === */
.cfg-theme-sidebar {
  padding: 12px 10px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  overflow: hidden;
}

.ts-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.ts-title {
  font-size: 15px;
  font-weight: 600;
  color: #323251;
}

.ts-group-label {
  font-size: 12px;
  color: #909399;
  padding: 0 4px;
}

.ts-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex: 1;
  overflow-y: auto;
}

.ts-item {
  padding: 10px;
  border-radius: 6px;
  border: 1px solid transparent;
  cursor: pointer;
}

.ts-item:hover {
  background-color: #f5f7fa;
}

.ts-item.is-active {
  background-color: #eaf7f8;
  border-color: #c2e8eb;
}

.ts-item-name {
  font-size: 13px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 3px;
}

.ts-item.is-active .ts-item-name {
  color: #36B4BD;
}

.ts-item-sub {
  font-size: 11px;
  color: #7987a1;
}

.ts-tip {
  font-size: 11px;
  color: #7987a1;
  line-height: 1.5;
  padding: 8px;
  background-color: #fafbfc;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
}

/* === 中栏：预览画布 === */
.cfg-preview-stage {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.preview-toolbar {
  height: 46px;
  padding: 0 14px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  background-color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
}

.pt-left,
.pt-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.pt-label,
.pt-scale-tip {
  font-size: 12px;
  color: #7987a1;
}

.preview-canvas-wrap {
  flex: 1;
  overflow-y: auto;
  padding: 14px;
  background-color: #f4f6f8;
  background-image: radial-gradient(#d8dee6 1px, transparent 1px);
  background-size: 14px 14px;
}

.preview-frame {
  background-color: #fafbfc;
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: 8px;
  padding: 12px;
}

.sim-page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background-color: #ffffff;
  border: 1px solid var(--art-card-border);
  border-radius: 6px;
  margin-bottom: 10px;
}

.sim-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #323251;
}

.sim-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background-color: #36B4BD;
}

.sim-meta {
  font-size: 12px;
  color: #7987a1;
}

.sim-slots-grid {
  display: grid;
  grid-template-columns: repeat(24, 1fr);
  gap: 12px;
}

.slot-dropzone {
  position: relative;
  padding: 6px;
  border: 1.5px dashed #f56c6c;
  border-radius: 8px;
  background-color: rgba(255, 255, 255, 0.65);
  cursor: pointer;
  transition: border-color 0.15s ease, background-color 0.15s ease;
}

.slot-dropzone.span-12 {
  grid-column: span 12;
}

.slot-dropzone.span-24 {
  grid-column: span 24;
}

.slot-dropzone.is-selected {
  border: 2px dashed #36B4BD;
  background-color: rgba(234, 247, 248, 0.5);
}

.slot-corner-badge {
  position: absolute;
  top: -10px;
  left: 10px;
  z-index: 3;
  font-size: 11px;
  font-weight: 500;
  padding: 1px 8px;
  border-radius: 4px;
  color: #ffffff;
  background-color: #f56c6c;
}

.slot-corner-badge.is-selected {
  background-color: #36B4BD;
}

/* === 右栏：模板 + 区块装配 === */
.cfg-inspector {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.ins-top-bar {
  padding: 12px 14px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.ins-title {
  font-size: 15px;
  font-weight: 600;
  color: #323251;
}

.ins-sub {
  font-size: 11px;
  color: #909399;
  margin-top: 2px;
}

.ins-scroll {
  flex: 1;
}

.ins-body {
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.ins-sec-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.sec-title {
  font-size: 13px;
  font-weight: 600;
  color: #323251;
}

.sec-code {
  font-size: 11px;
  color: #7987a1;
}

.tpl-wireframe-card {
  padding: 10px;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background-color: #fafbfc;
}

.tw-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  color: #303133;
  margin-bottom: 8px;
}

.tw-sketch {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 4px;
  padding: 6px;
  background-color: #ffffff;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 4px;
  margin-bottom: 8px;
}

.tw-block {
  height: 22px;
  border-radius: 3px;
  background-color: #c2e8eb;
  color: #206c71;
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 500;
}

.tw-block.w-half {
  grid-column: span 1;
}

.tw-block.w-full {
  grid-column: span 2;
}

.tw-desc {
  font-size: 12px;
  color: #606266;
  line-height: 1.45;
  margin-bottom: 6px;
}

.tw-meta {
  font-size: 11px;
  color: #7987a1;
  line-height: 1.6;
}

.tw-meta code {
  color: #2b9097;
}

.ins-note {
  font-size: 12px;
  color: #606266;
  line-height: 1.45;
  margin-bottom: 10px;
}

.slot-forms {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.slot-form-card {
  padding: 10px 12px;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background-color: #ffffff;
  cursor: pointer;
}

.slot-form-card.is-selected {
  border: 1.5px solid #36B4BD;
  background-color: #fbfefe;
}

.sfc-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  padding-bottom: 6px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.sfc-label {
  font-size: 13px;
  font-weight: 600;
  color: #323251;
}

.sfc-form :deep(.el-form-item) {
  margin-bottom: 8px;
}

.sfc-form :deep(.el-form-item__label) {
  font-size: 12px;
  color: #606266;
  padding-bottom: 2px;
}
</style>

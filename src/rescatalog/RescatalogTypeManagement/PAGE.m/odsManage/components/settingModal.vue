<script lang="ts" setup>
import { ref, computed } from 'vue'
import { Edit } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import {
  selectMetaDataByRescatalogId,
  qcRuleQuery,
  saveQcRule,
} from '@/api/rescatalog/rescatalogType'

const props = defineProps({})
const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
})

const emit = defineEmits(['refresh'])

// ========== 状态 ==========
const rescatalog_record_id = ref('')
const loading = ref(false)
const saveLoading = ref(false)

/** 元数据列表 */
interface MetaField {
  metadata_id: string
  metadata_code: string
  metadata_name: string
  data_type: string
}
const metaList = ref<MetaField[]>([])

/** 搜索关键词 */
const filterWord = ref('')

/** 过滤后的元数据列表 */
const filteredMetaList = computed(() => {
  if (!filterWord.value) return metaList.value
  const kw = filterWord.value.toLowerCase()
  return metaList.value.filter(
    (m) =>
      m.metadata_code.toLowerCase().includes(kw) ||
      m.metadata_name.toLowerCase().includes(kw)
  )
})

/** 当前选中字段的 metadata_id */
const activeFieldId = ref('')

/** 每个字段的规则配置 key=metadata_code（物理列名） */
interface FieldRuleConfig {
  required: boolean
  unique: boolean
  regex: string
}
const ruleMap = ref<Record<string, FieldRuleConfig>>({})

// ========== 当前字段规则 ==========

const activeField = computed(() =>
  metaList.value.find((m) => m.metadata_id === activeFieldId.value) || null
)

/** 根据 metadata_code 获取规则 */
const getRuleByCode = (code: string): FieldRuleConfig | undefined => {
  return ruleMap.value[code]
}

const activeRule = computed<FieldRuleConfig>(() => {
  if (!activeField.value) {
    return { required: false, unique: false, regex: '' }
  }
  return getRuleByCode(activeField.value.metadata_code) || {
    required: false,
    unique: false,
    regex: '',
  }
})

const setRequired = (val: boolean) => {
  if (!activeField.value) return
  ensureRule(activeField.value.metadata_code)
  ruleMap.value[activeField.value.metadata_code].required = val
}

const setUnique = (val: boolean) => {
  if (!activeField.value) return
  ensureRule(activeField.value.metadata_code)
  ruleMap.value[activeField.value.metadata_code].unique = val
}

const setRegex = (val: string) => {
  if (!activeField.value) return
  ensureRule(activeField.value.metadata_code)
  ruleMap.value[activeField.value.metadata_code].regex = val
}

const ensureRule = (code: string) => {
  if (!ruleMap.value[code]) {
    ruleMap.value[code] = { required: false, unique: false, regex: '' }
  }
}

/** 字段是否已配置规则（按 metadata_code 查） */
const isFieldConfigured = (metadataCode: string): boolean => {
  const r = ruleMap.value[metadataCode]
  if (!r) return false
  return r.required || r.unique || !!r.regex
}

const configuredCount = computed(() => {
  return metaList.value.filter((m) => isFieldConfigured(m.metadata_code)).length
})

// ========== 校验 ==========
const isValidRegex = (pattern: string): boolean => {
  if (!pattern) return true
  try {
    new RegExp(pattern)
    return true
  } catch {
    return false
  }
}

const validateBeforeSave = (): boolean => {
  for (const meta of metaList.value) {
    const r = ruleMap.value[meta.metadata_code]
    if (!r) continue
    if (r.regex && !isValidRegex(r.regex)) {
      ElMessage.warning(
        `字段「${meta.metadata_code}」的正则表达式不合法：${r.regex}`
      )
      return false
    }
  }
  return true
}

// ========== 加载数据 ==========
const loadMetaList = (id: string) => {
  if (!id) { metaList.value = []; return }
  return selectMetaDataByRescatalogId({ rescatalog_id: id }).then((res: any) => {
    metaList.value = res?.data || []
  })
}

const loadRules = (id: string) => {
  if (!id) { ruleMap.value = {}; return }
  return qcRuleQuery({ rescatalog_id: id }).then((res: any) => {
    const map: Record<string, FieldRuleConfig> = {}
    // 后端返回规则组数组，每组包含 field_rules
    const groups = res || []
    if (Array.isArray(groups)) {
      for (const group of groups) {
        const groupRequired = !!group.required
        const groupUnique = !!group.unique
        const fieldRules = group.field_rules || []
        for (const fr of fieldRules) {
          // 后端 field_code = 物理列名，与前端 metadata_code 一致
          const code = fr.field_code
          if (!code) continue
          map[code] = {
            required: groupRequired,
            unique: groupUnique,
            regex: fr.regex || '',
          }
        }
      }
    }
    ruleMap.value = map
  })
}

// ========== 保存 ==========
const handleSave = async () => {
  if (saveLoading.value || !validateBeforeSave()) return
  if (!rescatalog_record_id.value) {
    ElMessage.warning('缺少资料集ID，无法保存')
    return
  }
  saveLoading.value = true
  try {
    const fieldRules: any[] = []
    for (const meta of metaList.value) {
      const r = ruleMap.value[meta.metadata_code]
      if (!r || (!r.required && !r.unique && !r.regex)) continue
      fieldRules.push({
        field_id: meta.metadata_id,
        field_code: meta.metadata_code,
        required: r.required,
        unique: r.unique,
        regex: r.regex,
      })
    }
    const res = await saveQcRule({
      rescatalog_id: rescatalog_record_id.value,
      rule_configs: [{ field_rules: fieldRules }],
    })
    if (res?.rule_count !== undefined || res?.data) {
      ElMessage.success('保存成功')
      visible.value = false
      emit('refresh')
    }
  } catch (error: any) {
    ElMessage.error(error?.message || '保存失败')
  } finally {
    saveLoading.value = false
  }
}

// ========== 生命周期 ==========
const resetForm = () => {
  metaList.value = []
  ruleMap.value = {}
  activeFieldId.value = ''
  rescatalog_record_id.value = ''
  saveLoading.value = false
}

const handleClose = () => {
  resetForm()
  visible.value = false
}

const setRescatalogId = async (id: string) => {
  rescatalog_record_id.value = id
  loading.value = true
  activeFieldId.value = ''
  try {
    await Promise.all([loadMetaList(id), loadRules(id)])
  } finally {
    loading.value = false
  }
}

defineExpose({ resetForm, setRescatalogId })
</script>

<template>
  <ss:HDialog
    v-model="visible"
    title="数据入库设置"
    width="1100px"
    top="5vh"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div class="setting-layout" v-loading="loading">
      <!-- 左侧：元数据列表 -->
      <div class="meta-list-panel">
        <div class="meta-list-panel__header">
          <span class="meta-list-panel__title">元数据字段</span>
          <span class="meta-list-panel__badge">{{ metaList.length }} 个字段</span>
        </div>
        <div class="meta-list-panel__search">
          <ss:HInput
            v-model="filterWord"
            placeholder="搜索字段..."
            clearable
            size="small"
          />
        </div>
        <div class="meta-list-panel__body">
          <div
            v-for="meta in filteredMetaList"
            :key="meta.metadata_id"
            class="meta-item"
            :class="{
              'meta-item--active': activeFieldId === meta.metadata_id,
              'meta-item--configured': isFieldConfigured(meta.metadata_code),
            }"
            @click="activeFieldId = meta.metadata_id"
          >
            <div class="meta-item__status">
              <div
                v-if="isFieldConfigured(meta.metadata_code)"
                class="meta-item__dot meta-item__dot--done"
              />
              <div v-else class="meta-item__dot meta-item__dot--pending" />
            </div>
            <div class="meta-item__info">
              <div class="meta-item__code">{{ meta.metadata_code }}</div>
              <div class="meta-item__name">
                {{ meta.metadata_name }}
                <span class="meta-item__type">{{ meta.data_type }}</span>
              </div>
            </div>
            <div class="meta-item__action">
              <ss:HTag
                v-if="isFieldConfigured(meta.metadata_code)"
                type="success"
                size="small"
                effect="plain"
              >
                已配置
              </ss:HTag>
            </div>
          </div>
        </div>
        <div class="meta-list-panel__footer">
          已配置 {{ configuredCount }} / {{ metaList.length }} 个字段
        </div>
      </div>

      <!-- 右侧：规则配置 -->
      <div class="rule-config-panel">
        <!-- 空状态 -->
        <div v-if="!activeField" class="rule-config-panel__empty">
          <div class="empty-icon">
            <ss:HIcon :size="48"><Edit /></ss:HIcon>
          </div>
          <div class="empty-title">选择左侧字段配置规则</div>
          <div class="empty-desc">点击左侧元数据字段，在此处配置该字段的质控规则</div>
        </div>

        <!-- 规则配置表单 -->
        <div v-else class="rule-config-panel__form">
          <div class="rule-form__header">
            <div class="rule-form__field-name">
              <div
                class="rule-form__dot"
                :class="{ 'rule-form__dot--done': isFieldConfigured(activeField.metadata_code) }"
              />
              <div>
                <div class="rule-form__code">{{ activeField.metadata_code }}</div>
                <div class="rule-form__meta">
                  {{ activeField.metadata_name }} · {{ activeField.data_type }}
                </div>
              </div>
            </div>
            <ss:HTag
              v-if="isFieldConfigured(activeField.metadata_code)"
              type="success"
              size="small"
              effect="plain"
            >
              已配置
            </ss:HTag>
          </div>

          <div class="rule-form__body">
            <!-- 必填 -->
            <div class="rule-form__item">
              <div class="rule-form__item-label">必填校验</div>
              <div class="rule-form__item-content">
                <ss:HSwitch
                  :model-value="activeRule.required"
                  @update:model-value="setRequired"
                  active-text="开启"
                  inactive-text="关闭"
                />
                <div class="rule-form__item-hint">开启后，入库时该字段不允许为空值</div>
              </div>
            </div>

            <!-- 判重 -->
            <div class="rule-form__item">
              <div class="rule-form__item-label">判重校验</div>
              <div class="rule-form__item-content">
                <ss:HSwitch
                  :model-value="activeRule.unique"
                  @update:model-value="setUnique"
                  active-text="开启"
                  inactive-text="关闭"
                />
                <div class="rule-form__item-hint">开启后，入库时该字段不允许出现重复值</div>
              </div>
            </div>

            <!-- 正则 -->
            <div class="rule-form__item">
              <div class="rule-form__item-label">正则表达式</div>
              <div class="rule-form__item-content">
                <ss:HInput
                  :model-value="activeRule.regex"
                  @update:model-value="setRegex"
                  placeholder="请输入正则表达式（选填）"
                  clearable
                />
                <div class="rule-form__item-hint">入库时该字段的值必须匹配此正则表达式，留空则不校验</div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <span class="dialog-footer__hint">
          共 {{ metaList.length }} 个字段，已配置 {{ configuredCount }} 个
        </span>
        <div class="dialog-footer__buttons">
          <ss:HButton @click="handleClose">关闭</ss:HButton>
          <ss:HButton
            type="primary"
            :loading="saveLoading"
            @click="handleSave"
          >
            保存
          </ss:HButton>
        </div>
      </div>
    </template>
  </ss:HDialog>
</template>

<style scoped>
/* ===== 整体布局 ===== */
.setting-layout {
  display: flex;
  gap: 16px;
  height: calc(100vh - 280px);
  min-height: 420px;
  max-height: 600px;
}

/* ===== 左侧元数据列表 ===== */
.meta-list-panel {
  width: 400px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
  background: #fff;
}

.meta-list-panel__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: #f5f7fa;
  border-bottom: 1px solid #ebeef5;
  flex-shrink: 0;
}

.meta-list-panel__title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.meta-list-panel__badge {
  font-size: 12px;
  color: #409eff;
  background: #ecf5ff;
  padding: 2px 10px;
  border-radius: 10px;
}

.meta-list-panel__search {
  padding: 10px 12px;
  border-bottom: 1px solid #f0f0f0;
  flex-shrink: 0;
}

.meta-list-panel__body {
  flex: 1;
  overflow-y: auto;
  padding: 4px 0;
}

.meta-list-panel__footer {
  padding: 10px 16px;
  font-size: 12px;
  color: #909399;
  background: #fafbfc;
  border-top: 1px solid #ebeef5;
  flex-shrink: 0;
}

/* ===== 元数据项 ===== */
.meta-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  cursor: pointer;
  transition: background 0.15s;
  border-left: 3px solid transparent;
}

.meta-item:hover {
  background: #f5f7fa;
}

.meta-item--active {
  background: #ecf5ff;
  border-left-color: #409eff;
}

.meta-item--active:hover {
  background: #d9ecff;
}

.meta-item--configured .meta-item__code {
  color: #67c23a;
}

.meta-item__status {
  flex-shrink: 0;
}

.meta-item__dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.meta-item__dot--done {
  background: #67c23a;
}

.meta-item__dot--pending {
  background: #dcdfe6;
}

.meta-item__info {
  flex: 1;
  min-width: 0;
}

.meta-item__code {
  font-size: 13px;
  font-weight: 500;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.meta-item__name {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.meta-item__type {
  color: #b0b3b8;
  font-size: 11px;
  margin-left: 4px;
}

.meta-item__action {
  flex-shrink: 0;
}

/* ===== 右侧规则配置 ===== */
.rule-config-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
  background: #fff;
}

.rule-config-panel__empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #c0c4cc;
}

.empty-icon {
  margin-bottom: 12px;
  opacity: 0.3;
}

.empty-title {
  font-size: 15px;
  font-weight: 500;
  color: #909399;
  margin-bottom: 6px;
}

.empty-desc {
  font-size: 13px;
  color: #b0b3b8;
}

/* ===== 规则配置表单 ===== */
.rule-config-panel__form {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.rule-form__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  background: #f5f7fa;
  border-bottom: 1px solid #ebeef5;
  flex-shrink: 0;
}

.rule-form__field-name {
  display: flex;
  align-items: center;
  gap: 10px;
}

.rule-form__dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #dcdfe6;
  flex-shrink: 0;
}

.rule-form__dot--done {
  background: #67c23a;
}

.rule-form__code {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.rule-form__meta {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.rule-form__body {
  flex: 1;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.rule-form__item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.rule-form__item-label {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.rule-form__item-content {
  padding-left: 2px;
}

.rule-form__item-hint {
  font-size: 12px;
  color: #b0b3b8;
  margin-top: 6px;
}

/* ===== 底部 ===== */
.dialog-footer {
  display: flex;
  align-items: center;
  width: 100%;
}

.dialog-footer__hint {
  font-size: 12px;
  color: #909399;
}

.dialog-footer__buttons {
  display: flex;
  margin-left: auto;
}
</style>

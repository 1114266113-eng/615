<script lang="ts" setup>
  import { } from '@/api/rescatalog/datacatalogs'
  import { insertRescatalog, updateRescatalog } from '@/api/rescatalog/rescatalogType'
  import { ElMessage } from 'element-plus'
  import { watch } from 'vue'
  import TreeTransfer from './TreeTransfer/index.vue'
  import type { MateData } from './TreeTransfer/types'
  const props = defineProps({})
  const visible = defineModel({
    default: false,
    type: Boolean,
    required: true
  })

  const mode = ref('add')
  const transferRef = ref()

  const emit = defineEmits(['refresh'])

  // 表单数据
  const fieldForm = reactive({})

  // 已选元数据列表（与 TreeTransfer v-model 双向绑定）
  const selectedMetaList = ref<MateData[]>([])

  /**
   * 字段规则：单个字段在规则内的配置
   * - connector：本字段与前一个字段的连接关系（首字段忽略）
   * - regex：本字段的正则表达式
   */
  interface FieldRule {
    /** 字段 metadata_id */
    fieldId: string
    /** 与前一个字段的连接关系：and（与）/ or（或），首字段忽略 */
    connector: 'and' | 'or'
    /** 正则表达式（仅作用于本字段） */
    regex: string
  }

  /**
   * 规则组：多个字段组合形成的规则
   * - 字段间通过各自的 connector 连接
   * - required / unique 应用于整个组合
   */
  interface RuleGroup {
    /** 规则唯一 ID（前端生成） */
    id: string
    /** 字段规则列表（按顺序） */
    fields: FieldRule[]
    /** 是否必填（组合必填） */
    required: boolean
    /** 是否判重（组合唯一） */
    unique: boolean
  }

  // 规则组列表
  const ruleGroups = ref<RuleGroup[]>([])

  // 规则序号自增（用于生成稳定 ID）
  let ruleSeq = 0
  const genRuleId = () => `rule_${Date.now()}_${++ruleSeq}`

  // ===== 规则组 CRUD =====
  const addRuleGroup = () => {
    ruleGroups.value.push({
      id: genRuleId(),
      fields: [],
      required: false,
      unique: false
    })
  }

  const removeRuleGroup = (id: string) => {
    const idx = ruleGroups.value.findIndex((r) => r.id === id)
    if (idx >= 0) ruleGroups.value.splice(idx, 1)
  }

  /** 向规则末尾追加一个字段，默认与前一个字段以 AND 连接 */
  const addFieldToRule = (ruleId: string, fieldId: string) => {
    if (!fieldId) return
    const rule = ruleGroups.value.find((r) => r.id === ruleId)
    if (!rule) return
    if (rule.fields.some((f) => f.fieldId === fieldId)) return
    rule.fields.push({
      fieldId,
      connector: 'and',
      regex: ''
    })
  }

  const removeFieldFromRule = (ruleId: string, fieldId: string) => {
    const rule = ruleGroups.value.find((r) => r.id === ruleId)
    if (!rule) return
    rule.fields = rule.fields.filter((f) => f.fieldId !== fieldId)
  }

  // 根据 metadata_id 查字段名
  const getFieldLabel = (id: string): string => {
    const m = selectedMetaList.value.find((x) => x.metadata_id === id)
    return m?.metadata_code || id
  }

  // 可添加的字段选项（排除已加入此规则的）
  const getAvailableFieldOptions = (usedIds: string[]) => {
    return selectedMetaList.value
      .filter((m) => !usedIds.includes(m.metadata_id))
      .map((m) => ({ label: m.metadata_code, value: m.metadata_id }))
  }

  /**
   * 同步：selectedMetaList 变化时清理失效字段与空规则
   * - 字段被移出 TreeTransfer → 从所有规则中移除
   * - 规则无可用字段 → 自动删除
   */
  watch(
    selectedMetaList,
    (newVal) => {
      const validIds = new Set(newVal.map((m) => m.metadata_id))
      for (const rule of ruleGroups.value) {
        rule.fields = rule.fields.filter((f) => validIds.has(f.fieldId))
      }
      ruleGroups.value = ruleGroups.value.filter((r) => r.fields.length > 0)
    },
    { deep: true }
  )

  const rescatalog_record_id = ref('')

  /**
   * 校验正则表达式是否合法
   */
  const isValidRegex = (pattern: string): boolean => {
    if (!pattern) return true
    try {
      new RegExp(pattern)
      return true
    } catch {
      return false
    }
  }

  /**
   * 保存前校验：
   * - 每条规则至少 1 个字段（理论上 watch 已清空，但防御性检查）
   * - 每个字段的正则表达式合法
   */
  const validateRuleGroups = (): boolean => {
    for (const rule of ruleGroups.value) {
      if (rule.fields.length === 0) {
        ElMessage.warning('存在未配置字段的规则，请补充或删除')
        return false
      }
      for (const field of rule.fields) {
        if (field.regex && !isValidRegex(field.regex)) {
          ElMessage.warning(
            `字段「${getFieldLabel(field.fieldId)}」的正则表达式不合法：${field.regex}`
          )
          return false
        }
      }
    }
    return true
  }

  /**
   * 组装保存的规则配置列表
   * 输出形式：[{ rule_id, required, unique, field_rules: [{ field_id, field_code, connector, regex }] }]
   */
  const buildRuleConfigList = () => {
    return ruleGroups.value.map((rule) => ({
      rule_id: rule.id,
      required: rule.required,
      unique: rule.unique,
      field_rules: rule.fields.map((f) => ({
        field_id: f.fieldId,
        field_code: getFieldLabel(f.fieldId),
        connector: f.connector,
        regex: f.regex
      }))
    }))
  }

  // 保存
  const handleSave = () => {
    if (!validateRuleGroups()) return

    const metaData = transferRef.value?.getValue() || []
    const ruleConfigs = buildRuleConfigList()

    if (mode.value == 'add') {
      // TODO: 新增接口对接
      // insertRescatalog({
      //   ...fieldForm,
      //   rescatalog_record_id: rescatalog_record_id.value,
      //   metadata_list: metaData,
      //   rule_configs: ruleConfigs
      // }).then((res) => {
      //   ElMessage.success('保存成功')
      //   visible.value = false
      //   emit('refresh')
      // })
    } else {
      // TODO: 更新接口对接
      // updateRescatalog({
      //   ...fieldForm,
      //   rescatalog_record_id: rescatalog_record_id.value,
      //   metadata_list: metaData,
      //   rule_configs: ruleConfigs
      // }).then((res) => {
      //   ElMessage.success('保存成功')
      //   visible.value = false
      //   emit('refresh')
      // })
    }
  }

  // 关闭
  const handleClose = () => {
    visible.value = false
  }

  // 重置表单
  const resetForm = () => {
    ruleGroups.value = []
    selectedMetaList.value = []
  }

  // 设置表单（编辑时使用）
  const setForm = (data: any) => {
    Object.assign(fieldForm, data)
  }

  const setMode = (m: string) => {
    mode.value = m
  }

  const setRescatalogId = (id: string) => {
    rescatalog_record_id.value = id
    transferRef.value?.reset()
    transferRef.value?.reloadData(id)
  }

  defineExpose({
    resetForm,
    setForm,
    setMode,
    setRescatalogId
  })
</script>

<template>
  <ss:HDialog
    v-model="visible"
    title="数据清理配置"
    width="1000px"
    top="10px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div class="content-wrapper">
      <div class="form-wrapper">
        <ss:HFormPanel label-width="110px" :modal="fieldForm" style="height: 100%">
          <!-- 顶部说明 -->
          <div class="rule-groups__hint">
            通过下方已选元数据，添加一条或多条规则；规则内每个字段之间的
            <b>AND</b>（与）/ <b>OR</b>（或）连接关系以及<b>正则表达式</b>逐个字段独立设置；必填 / 判重 作用于整个字段组合
          </div>

          <!-- 空状态 -->
          <div v-if="ruleGroups.length === 0" class="rule-groups__empty">
            暂无规则，点击下方"添加规则"开始配置
          </div>

          <!-- 规则列表 -->
          <div v-else class="rule-groups">
            <div
              v-for="(rule, idx) in ruleGroups"
              :key="rule.id"
              class="rule-card"
            >
              <!-- 头部 -->
              <div class="rule-card__header">
                <span class="rule-card__title">规则 {{ idx + 1 }}</span>
                <ss:HButton
                  v-if="mode != 'show'"
                  size="small"
                  link
                  type="danger"
                  @click="removeRuleGroup(rule.id)"
                >
                  删除
                </ss:HButton>
              </div>

              <!-- 主体 -->
              <div class="rule-card__body">
                <!-- 组合级属性：必填 / 判重 -->
                <div class="rule-card__props">
                  <span class="rule-card__props-label">必填：</span>
                  <ss:HCheckbox v-model="rule.required" :disabled="mode == 'show'" />
                  <span class="rule-card__props-label rule-card__props-label--gap">判重：</span>
                  <ss:HCheckbox v-model="rule.unique" :disabled="mode == 'show'" />
                  <span class="rule-card__props-hint">（作用于整个字段组合）</span>
                </div>

                <!-- 字段列表：每个字段之间通过 AND/OR 连接，正则逐个设置 -->
                <div class="field-rules">
                  <div
                    v-for="(field, fIdx) in rule.fields"
                    :key="field.fieldId"
                    class="field-rule"
                  >
                    <!-- 与前一个字段的连接关系（非首字段） -->
                    <div v-if="fIdx > 0" class="field-rule__connector">
                      <ss:HComboField
                        v-model="field.connector"
                        :options="[
                          { label: 'AND', value: 'and' },
                          { label: 'OR', value: 'or' }
                        ]"
                        style="width: 80px"
                        :disabled="mode == 'show'"
                      />
                    </div>

                    <!-- 单个字段行 -->
                    <div class="field-rule__row">
                      <span class="field-rule__name">{{ getFieldLabel(field.fieldId) }}</span>
                      <span class="field-rule__label">正则：</span>
                      <ss:HInput
                        v-model="field.regex"
                        placeholder="本字段的正则表达式（选填）"
                        clearable
                        size="small"
                        style="flex: 1; min-width: 120px"
                        :disabled="mode == 'show'"
                      />
                      <span
                        v-if="mode != 'show'"
                        class="field-rule__close"
                        @click="removeFieldFromRule(rule.id, field.fieldId)"
                        title="移除"
                      >×</span>
                    </div>
                  </div>

                  <!-- 添加字段 -->
                  <ss:HSelect
                    v-if="mode != 'show'"
                    :key="`add-${rule.id}-${rule.fields.length}`"
                    :model-value="''"
                    @change="(v) => v && addFieldToRule(rule.id, v)"
                    :options="getAvailableFieldOptions(rule.fields.map(f => f.fieldId))"
                    placeholder="+ 添加字段"
                    filterable
                    size="small"
                    style="width: 200px; margin-top: 10px"
                  />
                </div>
              </div>
            </div>
          </div>

          <!-- 添加规则按钮 -->
          <div v-if="mode != 'show'" class="rule-groups__add">
            <ss:HButton
              type="primary"
              plain
              :disabled="selectedMetaList.length === 0"
              @click="addRuleGroup"
            >
              + 添加规则
            </ss:HButton>
            <span v-if="selectedMetaList.length === 0" class="rule-groups__add-hint">
              请先在下方选择元数据
            </span>
          </div>
        </ss:HFormPanel>
      </div>
      <div class="mataTranser">
        <TreeTransfer
          v-model="selectedMetaList"
          :disabled="mode == 'show'"
          leftTitle="可选元数据"
          right-title="已选元数据"
          :rescatalog_record_id="rescatalog_record_id"
          ref="transferRef"
        />
      </div>
    </div>

    <template #footer>
      <ss:HButton @click="handleClose">关闭</ss:HButton>
      <ss:HButton type="primary" @click="handleSave" v-if="mode != 'show'">保存</ss:HButton>
    </template>
  </ss:HDialog>
</template>

<style scoped>
  /* ===== 规则组说明 ===== */
  .rule-groups__hint {
    color: #909399;
    font-size: 12px;
    padding: 4px 0 12px 110px;
    line-height: 1.6;
  }

  /* ===== 空状态 ===== */
  .rule-groups__empty {
    padding: 30px 0;
    text-align: center;
    color: #c0c4cc;
    font-size: 13px;
  }

  /* ===== 规则卡片列表 ===== */
  .rule-groups {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .rule-card {
    border: 1px solid #ebeef5;
    border-radius: 4px;
    background: #fff;
    overflow: hidden;
  }

  .rule-card__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 8px 12px;
    background: #f5f7fa;
    border-bottom: 1px solid #ebeef5;
  }

  .rule-card__title {
    font-size: 13px;
    font-weight: 600;
    color: #303133;
  }

  .rule-card__body {
    padding: 12px;
  }

  /* ===== 规则组合属性（必填/判重） ===== */
  .rule-card__props {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    padding-bottom: 10px;
    margin-bottom: 10px;
    border-bottom: 1px dashed #ebeef5;
  }

  .rule-card__props-label {
    color: #606266;
    font-size: 13px;
    flex-shrink: 0;
  }

  .rule-card__props-label--gap {
    margin-left: 8px;
  }

  .rule-card__props-hint {
    color: #c0c4cc;
    font-size: 12px;
    margin-left: 8px;
  }

  /* ===== 字段规则列表 ===== */
  .field-rules {
    display: flex;
    flex-direction: column;
  }

  .field-rule {
    display: flex;
    flex-direction: column;
  }

  /* 字段间 AND/OR 连接器（左右各一条细线） */
  .field-rule__connector {
    display: flex;
    justify-content: center;
    align-items: center;
    padding: 6px 0;
    position: relative;
  }

  .field-rule__connector::before,
  .field-rule__connector::after {
    content: '';
    position: absolute;
    top: 50%;
    width: calc(50% - 60px);
    height: 1px;
    background: #ebeef5;
  }

  .field-rule__connector::before {
    left: 0;
  }

  .field-rule__connector::after {
    right: 0;
  }

  /* 单个字段行 */
  .field-rule__row {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 12px;
    background: #fafbfc;
    border: 1px solid #ebeef5;
    border-radius: 4px;
  }

  .field-rule__name {
    font-size: 13px;
    font-weight: 500;
    color: #303133;
    min-width: 100px;
    max-width: 180px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    flex-shrink: 0;
  }

  .field-rule__label {
    color: #606266;
    font-size: 13px;
    flex-shrink: 0;
  }

  .field-rule__close {
    cursor: pointer;
    color: #909399;
    font-size: 18px;
    line-height: 1;
    user-select: none;
    padding: 0 6px;
    border-radius: 2px;
    flex-shrink: 0;
  }

  .field-rule__close:hover {
    background: #f56c6c;
    color: #fff;
  }

  /* ===== 添加规则按钮 ===== */
  .rule-groups__add {
    margin-top: 12px;
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .rule-groups__add-hint {
    color: #c0c4cc;
    font-size: 12px;
  }
</style>

<style lang="scss" scoped>
  .content-wrapper {
    display: flex;
    flex-direction: column;
    max-height: calc(100vh - 300px);
    overflow: auto;

    .form-wrapper {
      height: 280px;
      margin-bottom: 10px;
      flex-shrink: 0;
    }

    .mataTranser {
      flex: 1;
      height: 100%;
      overflow: auto;
    }

    :deep() {
      .h-layout-border-center {
        height: 100%;

        .h-form-content {
          height: 100%;

          .el-form {
            height: 100%;
          }
        }
      }
    }
  }
</style>

<style>
  .mataTranser .el-transfer__buttons {
    width: 100px;
    display: inline-flex;
    flex-direction: column;
    justify-content: center;
    align-items: center;
  }

  .mataTranser .el-transfer__button:nth-child(2) {
    margin-top: 5px;
  }

  .mataTranser .el-button + .el-button {
    margin-left: 0px;
  }

  .mataTranser .el-transfer-panel {
    width: calc(50% - 60px);
  }

  .mataTranser
    .el-transfer-panel
    .el-transfer-panel__header
    .el-checkbox
    .el-checkbox__label
    span.el-transfer-panel__header-title {
    left: 25px;
  }
</style>
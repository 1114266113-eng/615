<script setup lang="ts">
  import { nextTick, reactive, ref, watch } from 'vue'
  import { ElMessage, type FormInstance } from 'element-plus'
  import { UploadFilled } from '@element-plus/icons-vue'
  import type { DialogField, DialogSection } from './types'

  const props = withDefaults(
    defineProps<{
      modelValue: boolean
      title: string
      sections: DialogSection[]
      width?: string
      initial?: Record<string, any>
      submitText?: string
      readonly?: boolean
      tip?: string
    }>(),
    {
      width: '880px',
      initial: () => ({}),
      submitText: '保存',
      readonly: false,
      tip: ''
    }
  )

  const emit = defineEmits<{
    'update:modelValue': [value: boolean]
    submit: [data: Record<string, any>]
  }>()

  const formRef = ref<FormInstance>()
  const form = reactive<Record<string, any>>({})

  const buildForm = () => {
    const data: Record<string, any> = {}
    props.sections.forEach((section) => {
      section.fields.forEach((field) => {
        if (field.default !== undefined) {
          data[field.prop] = Array.isArray(field.default) ? [...field.default] : field.default
        } else if (field.type === 'switch') {
          data[field.prop] = false
        } else if (field.type === 'checkbox-group' || field.type === 'time-range') {
          data[field.prop] = []
        } else {
          data[field.prop] = ''
        }
      })
    })
    return Object.assign(data, props.initial || {})
  }

  const resetForm = () => {
    Object.keys(form).forEach((key) => delete form[key])
    Object.assign(form, buildForm())
  }

  watch(
    () => props.modelValue,
    (visible) => {
      if (!visible) return
      resetForm()
      nextTick(() => formRef.value?.clearValidate())
    },
    { immediate: true }
  )

  const close = () => emit('update:modelValue', false)

  const submit = async () => {
    if (props.readonly) return
    const valid = await formRef.value?.validate().catch(() => false)
    if (!valid) return
    emit('submit', JSON.parse(JSON.stringify(form)))
  }

  const rulesOf = (field: DialogField) =>
    field.required
      ? [{ required: true, message: `请填写${field.label}`, trigger: ['blur', 'change'] }]
      : []

  const handleFileChange = (field: DialogField, file: any) => {
    if (file?.name) {
      form[field.prop] = file.name
      ElMessage.success(`已选择文件：${file.name}`)
    }
  }

  const isFull = (field: DialogField) => (field.span ?? 1) === 2
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    :title="title"
    :width="width"
    top="6vh"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    @update:model-value="close"
  >
    <el-form ref="formRef" :model="form" label-width="104px" label-position="left" class="fd-form">
      <template v-for="section in sections" :key="section.title">
        <div class="fd-section">
          <span class="fd-section-title">{{ section.title }}</span>
        </div>
        <div class="fd-grid">
          <el-form-item
            v-for="field in section.fields"
            :key="field.prop"
            :label="field.label"
            :prop="field.prop"
            :rules="rulesOf(field)"
            :class="{ 'is-full': isFull(field) }"
          >
            <el-input
              v-if="!field.type || field.type === 'input'"
              v-model="form[field.prop]"
              :placeholder="field.placeholder || `请输入${field.label}`"
              :disabled="readonly || field.disabled"
              clearable
            />

            <el-input
              v-else-if="field.type === 'textarea'"
              v-model="form[field.prop]"
              type="textarea"
              :rows="field.rows || 3"
              :placeholder="field.placeholder || `请输入${field.label}`"
              :disabled="readonly || field.disabled"
            />

            <div v-else-if="field.type === 'number'" class="fd-number">
              <el-input-number
                v-model="form[field.prop]"
                :min="field.min"
                :max="field.max"
                :step="field.step || 1"
                :disabled="readonly || field.disabled"
                controls-position="right"
                style="width: 100%"
              />
              <span v-if="field.unit" class="fd-unit">{{ field.unit }}</span>
            </div>

            <el-select
              v-else-if="field.type === 'select'"
              v-model="form[field.prop]"
              :placeholder="field.placeholder || `请选择${field.label}`"
              :disabled="readonly || field.disabled"
              clearable
              filterable
              style="width: 100%"
            >
              <el-option
                v-for="option in field.options"
                :key="String(option.value)"
                :label="option.label"
                :value="option.value"
              />
            </el-select>

            <el-switch
              v-else-if="field.type === 'switch'"
              v-model="form[field.prop]"
              :disabled="readonly || field.disabled"
            />

            <el-date-picker
              v-else-if="field.type === 'date'"
              v-model="form[field.prop]"
              type="date"
              value-format="YYYY-MM-DD"
              :placeholder="field.placeholder || '请选择日期'"
              :disabled="readonly || field.disabled"
              style="width: 100%"
            />

            <el-date-picker
              v-else-if="field.type === 'datetime'"
              v-model="form[field.prop]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              :placeholder="field.placeholder || '请选择时间'"
              :disabled="readonly || field.disabled"
              style="width: 100%"
            />

            <el-time-picker
              v-else-if="field.type === 'time-range'"
              v-model="form[field.prop]"
              is-range
              value-format="HH:mm"
              format="HH:mm"
              range-separator="至"
              start-placeholder="开始时间"
              end-placeholder="结束时间"
              :disabled="readonly || field.disabled"
              style="width: 100%"
            />

            <el-checkbox-group
              v-else-if="field.type === 'checkbox-group'"
              v-model="form[field.prop]"
              :disabled="readonly || field.disabled"
            >
              <el-checkbox
                v-for="option in field.options"
                :key="String(option.value)"
                :label="option.value"
              >
                {{ option.label }}
              </el-checkbox>
            </el-checkbox-group>

            <el-radio-group
              v-else-if="field.type === 'radio-group'"
              v-model="form[field.prop]"
              :disabled="readonly || field.disabled"
            >
              <el-radio
                v-for="option in field.options"
                :key="String(option.value)"
                :label="option.value"
              >
                {{ option.label }}
              </el-radio>
            </el-radio-group>

            <template v-else-if="field.type === 'upload'">
              <el-upload
                drag
                action="#"
                :auto-upload="false"
                :show-file-list="false"
                :accept="field.accept"
                :disabled="readonly"
                class="fd-upload"
                :on-change="(file: any) => handleFileChange(field, file)"
              >
                <el-icon class="fd-upload-icon"><UploadFilled /></el-icon>
                <div class="fd-upload-text">拖拽文件到此处，或点击选择</div>
                <div class="fd-upload-tip">{{ field.accept || '支持常见文件格式' }}</div>
              </el-upload>
              <div v-if="form[field.prop]" class="fd-file">已选择：{{ form[field.prop] }}</div>
            </template>

            <span v-else class="fd-static">{{ form[field.prop] ?? '-' }}</span>

            <div v-if="field.tip" class="fd-tip">{{ field.tip }}</div>
          </el-form-item>
        </div>
      </template>
    </el-form>

    <div v-if="tip" class="fd-page-tip">{{ tip }}</div>

    <template #footer>
      <div class="fd-footer">
        <el-button @click="close">{{ readonly ? '关闭' : '取消' }}</el-button>
        <el-button v-if="!readonly" type="primary" @click="submit">{{ submitText }}</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<style scoped>
  .fd-form {
    max-height: 68vh;
    padding-right: 8px;
    overflow-y: auto;
  }

  .fd-section {
    display: flex;
    align-items: center;
    margin: 4px 0 12px;
    font-size: 13px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .fd-section::after {
    flex: 1;
    height: 1px;
    margin-left: 10px;
    content: '';
    background-color: var(--default-border);
  }

  .fd-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 0 18px;
  }

  .fd-grid :deep(.el-form-item.is-full) {
    grid-column: span 2;
  }

  .fd-number {
    display: flex;
    align-items: center;
    width: 100%;
    gap: 8px;
  }

  .fd-unit {
    flex-shrink: 0;
    font-size: 12px;
    color: var(--art-gray-500);
  }

  .fd-static {
    display: block;
    min-height: 32px;
    padding: 0 11px;
    font-size: 13px;
    line-height: 32px;
    color: var(--art-gray-900);
    background-color: var(--el-fill-color-light);
    border-radius: 4px;
  }

  .fd-upload {
    width: 100%;
  }

  .fd-upload :deep(.el-upload) {
    width: 100%;
  }

  .fd-upload :deep(.el-upload-dragger) {
    padding: 14px 10px;
  }

  .fd-upload-icon {
    font-size: 26px;
    color: var(--art-gray-500);
  }

  .fd-upload-text {
    margin-top: 4px;
    font-size: 12px;
    color: var(--art-gray-700);
  }

  .fd-upload-tip {
    margin-top: 2px;
    font-size: 11px;
    color: var(--art-gray-500);
  }

  .fd-file {
    width: 100%;
    margin-top: 4px;
    font-size: 12px;
    color: var(--el-color-primary);
  }

  .fd-tip {
    width: 100%;
    margin-top: 2px;
    font-size: 11px;
    line-height: 1.5;
    color: var(--art-gray-500);
  }

  .fd-page-tip {
    padding: 9px 12px;
    margin-top: 6px;
    font-size: 12px;
    line-height: 1.7;
    color: var(--art-gray-600);
    background-color: var(--el-color-primary-light-9);
    border: 1px solid var(--el-color-primary-light-7);
    border-radius: 6px;
  }

  .fd-footer {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
  }
</style>

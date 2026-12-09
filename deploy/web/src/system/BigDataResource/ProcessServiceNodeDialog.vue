<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/http'
import { selectMetaDataByRescatalogId } from '@/api/rescatalog/rescatalogType'

const props = withDefaults(
  defineProps<{
    modelValue: boolean
    /** 服务节点已保存的配置 */
    config?: any
    /** 历史服务节点 URL：未配置通用参数时据此自动选择数据集 */
    legacyUrl?: string
  }>(),
  { config: null, legacyUrl: '' }
)
const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'confirm', config: any): void
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value)
})

/** 操作类型：查询 / 保存 */
const operation = ref<'query' | 'save'>('save')
/** 选择数据集（ODS 资料集） */
const dataset = ref('')
const datasetOptions = ref<Array<{ value: string; label: string }>>([])
const datasetLoading = ref(false)
/** 选择元数据（字段） */
const fields = ref<string[]>([])
const metadataOptions = ref<Array<{ value: string; label: string }>>([])
const metadataLoading = ref(false)
/** 保存时是否先清空目标数据集 */
const overwrite = ref(true)

const API_PREFIX = '/sunsheen_system/service/data'
const endpoint = computed(
  () => `${API_PREFIX}/${operation.value === 'save' ? 'ProcessDataSave' : 'ProcessDataQuery'}`
)

const pickValue = (row: any, key: string) => {
  if (!row) return ''
  return row[key] ?? row[key.toUpperCase()] ?? row[key.toLowerCase()] ?? ''
}

const loadDatasets = async () => {
  datasetLoading.value = true
  try {
    const res: any = await request.post({ url: '/data/ProcessDatasetQuery', data: {} })
    const rows = Array.isArray(res) ? res : res?.data || []
    datasetOptions.value = rows.map((row: any) => ({
      value: row.dataset,
      label: row.datasetName ? `${row.datasetName}（${row.tableCode || ''}）` : row.tableCode
    }))
  } catch {
    datasetOptions.value = []
  } finally {
    datasetLoading.value = false
  }
}

const loadMetadata = async (rescatalogId: string) => {
  if (!rescatalogId) {
    metadataOptions.value = []
    return
  }
  metadataLoading.value = true
  try {
    const res: any = await selectMetaDataByRescatalogId({ rescatalog_id: rescatalogId })
    const rows = Array.isArray(res?.data) ? res.data : []
    metadataOptions.value = rows.map((row: any) => {
      const code = pickValue(row, 'metadata_code')
      return {
        value: code,
        label: `${code}【${pickValue(row, 'metadata_name')}】`
      }
    })
  } catch {
    metadataOptions.value = []
  } finally {
    metadataLoading.value = false
  }
}

const onDatasetChange = async () => {
  fields.value = []
  await loadMetadata(dataset.value)
}

const currentDatasetLabel = computed(
  () => datasetOptions.value.find((item) => item.value === dataset.value)?.label || ''
)

/** 根据历史服务节点 URL 自动推断操作类型与数据集 */
const applyLegacyUrl = async () => {
  const url = String(props.legacyUrl || '').trim()
  if (!url || dataset.value) return
  const upper = url.toUpperCase()
  if (upper.includes('SAVE')) {
    operation.value = 'save'
  } else if (upper.includes('QUERY') || upper.includes('GETTABLEMESSAGE')) {
    operation.value = 'query'
  }

  let hit: { value: string; label: string } | undefined
  // 1) URL 参数中直接带资料集 ID
  const queryIndex = url.indexOf('?')
  if (queryIndex >= 0) {
    const params = new URLSearchParams(url.slice(queryIndex + 1))
    const datasetId =
      params.get('rescatalog_id') || params.get('dataset') || params.get('dataset_id')
    if (datasetId) {
      hit = datasetOptions.value.find((item) => item.value === datasetId)
    }
  }
  // 2) 已知历史接口 → 对应数据集表名
  if (!hit) {
    const rules: Array<{ keyword: string; table: string }> = [
      { keyword: 'FLIGHTCONTROLDATA', table: 'FLIGHT_CONTROL_DATA' },
      { keyword: 'DEDUPDATASAVE', table: 'DWS_FLIGHT_RND_QUALITY' },
      { keyword: 'TRANSFORMDATASAVE', table: 'DWS_FLIGHT_RND_QUALITY' },
      { keyword: 'ANOMALYDATASAVE', table: 'DWS_FLIGHT_RND_QUALITY' }
    ]
    const rule = rules.find((item) => upper.includes(item.keyword))
    if (rule) {
      hit = datasetOptions.value.find((item) => item.label.toUpperCase().includes(rule.table))
    }
  }
  // 3) URL 中包含数据集表名（取最长匹配）
  if (!hit) {
    const matched = datasetOptions.value
      .map((item) => {
        const code = (item.label.match(/（([^）]+)）$/)?.[1] || '').toUpperCase()
        return { item, code }
      })
      .filter((entry) => entry.code.length >= 6 && upper.includes(entry.code))
      .sort((a, b) => b.code.length - a.code.length)
    hit = matched[0]?.item
  }

  if (hit) {
    dataset.value = hit.value
    await loadMetadata(hit.value)
  }
}

const init = async () => {
  const cfg = props.config || {}
  operation.value = cfg.operation === 'query' ? 'query' : 'save'
  dataset.value = cfg.dataset || ''
  fields.value = Array.isArray(cfg.fields) ? [...cfg.fields] : []
  overwrite.value = cfg.overwrite !== false
  await loadDatasets()
  if (dataset.value) {
    await loadMetadata(dataset.value)
  } else {
    await applyLegacyUrl()
  }
}

watch(
  () => props.modelValue,
  (value) => {
    if (value) init()
  }
)

const confirm = () => {
  if (!dataset.value) {
    ElMessage.warning('请选择数据集')
    return
  }
  const fieldNames = fields.value.map(
    (code) => metadataOptions.value.find((item) => item.value === code)?.label || code
  )
  emit('confirm', {
    generic: true,
    operation: operation.value,
    dataset: dataset.value,
    datasetName: currentDatasetLabel.value,
    fields: [...fields.value],
    fieldNames,
    overwrite: overwrite.value,
    url: endpoint.value
  })
  visible.value = false
}
</script>

<template>
  <el-dialog
    v-model="visible"
    title="通用数据接口配置"
    width="720px"
    top="8vh"
    destroy-on-close
    append-to-body
  >
    <div class="psn-body">
      <div class="psn-row">
        <span class="psn-label">操作类型</span>
        <el-radio-group v-model="operation">
          <el-radio-button label="query">查询</el-radio-button>
          <el-radio-button label="save">保存</el-radio-button>
        </el-radio-group>
        <span class="psn-tip">{{ operation === 'save' ? '读取上一节点数据并写入所选数据集，元数据可留空（默认写入全部字段）' : '按所选数据集与字段查询数据' }}</span>
      </div>

      <div class="psn-row">
        <span class="psn-label">选择数据集</span>
        <el-select
          v-model="dataset"
          filterable
          clearable
          :loading="datasetLoading"
          placeholder="请选择数据集"
          style="width: 360px"
          @change="onDatasetChange"
        >
          <el-option v-for="item in datasetOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </div>

      <div class="psn-row psn-row--top">
        <span class="psn-label">选择元数据</span>
        <el-select
          v-model="fields"
          multiple
          filterable
          collapse-tags
          collapse-tags-tooltip
          :loading="metadataLoading"
          :disabled="!dataset"
          placeholder="请选择字段"
          style="width: 480px"
        >
          <el-option v-for="item in metadataOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </div>

      <div v-if="operation === 'save'" class="psn-row">
        <span class="psn-label">写入方式</span>
        <el-switch v-model="overwrite" />
        <span class="psn-tip">开启后先清空数据集已有数据再写入</span>
      </div>

      <div class="psn-row">
        <span class="psn-label">接口地址</span>
        <el-input :model-value="endpoint" readonly style="width: 480px" />
      </div>
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="confirm">确定</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.psn-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 4px 4px 8px;
}

.psn-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.psn-row--top {
  align-items: flex-start;
}

.psn-label {
  flex: none;
  width: 80px;
  text-align: right;
  font-size: 13px;
  color: #606266;
}

.psn-tip {
  font-size: 12px;
  color: #909399;
}
</style>

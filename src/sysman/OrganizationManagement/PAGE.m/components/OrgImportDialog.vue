<script lang="ts" setup>
import { computed, ref } from 'vue'
import { ElDialog, ElUpload, ElButton, ElTable, ElTableColumn, ElTag, ElMessage, type UploadFile } from 'element-plus'
import { Download, Upload } from '@element-plus/icons-vue'
import * as XLSX from 'xlsx'
import FileSaver from 'file-saver'
import { insertDepartmentForImport } from '../api'
import { type DepartmentItem } from '../type'

const props = defineProps<{
  visible: boolean
  orgTree: DepartmentItem[]
}>()

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void
  (e: 'success'): void
}>()

interface OrgImportRow {
  rowNo: number
  text: string
  parent_name: string
  belongto?: number | null
  tel: string
  email: string
  sequence: number
  address: string
  memo: string
  error: string
}

interface ImportResult {
  rowNo: number
  text: string
  success: boolean
  message: string
}

const MAX_ROWS = 500

const uploadRef = ref()
const fileName = ref('')
const rows = ref<OrgImportRow[]>([])
const importing = ref(false)
const results = ref<ImportResult[]>([])

const invalidRows = computed(() => rows.value.filter((row) => row.error))
const canImport = computed(() => rows.value.length > 0 && invalidRows.value.length === 0 && !importing.value)
const failedResults = computed(() => results.value.filter((item) => !item.success))

const getCell = (row: Record<string, any>, keys: string[]): string => {
  for (const key of keys) {
    const value = row[key]
    if (value !== undefined && value !== null && String(value).trim() !== '') {
      return String(value).trim()
    }
  }
  return ''
}

const flattenOrgs = (nodes: DepartmentItem[], acc: DepartmentItem[] = []): DepartmentItem[] => {
  nodes.forEach((node) => {
    acc.push(node)
    if (node.children?.length) {
      flattenOrgs(node.children, acc)
    }
  })
  return acc
}

const matchParent = (name: string): { id?: number; error?: string } => {
  const matched = flattenOrgs(props.orgTree).filter((node) => (node.text || '').trim() === name)
  if (!matched.length) {
    return { error: '上级组织不存在，请先导入上级组织' }
  }
  if (matched.length > 1) {
    return { error: '上级组织名称重复，无法唯一匹配' }
  }
  return { id: matched[0].id as number }
}

const normalizeRow = (row: Record<string, any>, rowNo: number): OrgImportRow => {
  const item: OrgImportRow = {
    rowNo,
    text: getCell(row, ['组织名称*', '组织名称', '名称']),
    parent_name: getCell(row, ['上级组织', '父组织', '父节点']),
    tel: getCell(row, ['电话', '联系电话']),
    email: getCell(row, ['邮箱', '电子邮箱']),
    sequence: 1,
    address: getCell(row, ['地址']),
    memo: getCell(row, ['备注']),
    error: ''
  }

  const errors: string[] = []
  if (!item.text) errors.push('组织名称为必填项')

  if (item.parent_name) {
    const parent = matchParent(item.parent_name)
    if (parent.error) {
      errors.push(parent.error)
    } else {
      item.belongto = parent.id as number
    }
  } else {
    item.belongto = null
  }

  const sequenceText = getCell(row, ['排序', '序号'])
  if (sequenceText) {
    const parsed = Number(sequenceText)
    if (Number.isNaN(parsed) || parsed < 0) {
      errors.push('排序必须为不小于 0 的数字')
    } else {
      item.sequence = parsed
    }
  }

  item.error = errors.join('；')
  return item
}

const handleFileChange = async (uploadFile: UploadFile) => {
  const raw = uploadFile.raw
  if (!raw) return
  uploadRef.value?.clearFiles?.()

  fileName.value = raw.name
  rows.value = []
  results.value = []

  try {
    const buffer = await raw.arrayBuffer()
    const workbook = XLSX.read(buffer, { type: 'array' })
    const sheet = workbook.Sheets[workbook.SheetNames[0]]
    const json = XLSX.utils.sheet_to_json<Record<string, any>>(sheet, { defval: '', raw: false })

    if (!json.length) {
      ElMessage.warning('文件中没有可导入的数据')
      return
    }
    if (json.length > MAX_ROWS) {
      ElMessage.warning(`单次最多导入 ${MAX_ROWS} 条，请拆分文件后重试`)
      return
    }

    rows.value = json.map((row, index) => normalizeRow(row, index + 2))

    if (invalidRows.value.length) {
      ElMessage.warning(`共 ${rows.value.length} 条，其中 ${invalidRows.value.length} 条校验不通过，请修正后再导入`)
    } else {
      ElMessage.success(`解析成功，共 ${rows.value.length} 条，可开始导入`)
    }
  } catch {
    rows.value = []
    ElMessage.error('文件解析失败，请使用模板格式（.xlsx / .csv）')
  }
}

const downloadTemplate = () => {
  const template = [
    {
      '组织名称*': '技术部',
      '上级组织': '',
      '电话': '010-00000000',
      '邮箱': 'tech@example.com',
      '排序': 1,
      '地址': '示例地址',
      '备注': '示例数据，导入前请删除'
    }
  ]
  const ws = XLSX.utils.json_to_sheet(template)
  ws['!cols'] = [{ wch: 20 }, { wch: 20 }, { wch: 18 }, { wch: 24 }, { wch: 10 }, { wch: 26 }, { wch: 28 }]

  const notes = [
    { '填写说明': '1. 表头名称请勿修改，带 * 的列为必填列。' },
    { '填写说明': '2. 上级组织需填写系统中已存在的组织名称；留空表示创建为顶级组织。' },
    { '填写说明': '3. 如需建立多级组织，请按层级从高到低分批导入，或先导入上级组织。' },
    { '填写说明': '4. 组织名称建议保持唯一，避免同名导致后续用户导入时无法唯一定位。' },
    { '填写说明': '5. 排序填写不小于 0 的整数，留空默认 1。' },
    { '填写说明': `6. 单次最多导入 ${MAX_ROWS} 条，支持 .xlsx / .csv 文件。` },
    { '填写说明': '7. 模板中的示例数据请删除后再填写真实数据。' }
  ]
  const wsNotes = XLSX.utils.json_to_sheet(notes)
  wsNotes['!cols'] = [{ wch: 90 }]

  const workbook = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(workbook, ws, '组织导入模板')
  XLSX.utils.book_append_sheet(workbook, wsNotes, '填写说明')

  const buffer = XLSX.write(workbook, { bookType: 'xlsx', type: 'array' })
  FileSaver.saveAs(new Blob([buffer], { type: 'application/octet-stream' }), '组织导入模板.xlsx')
}

const handleImport = async () => {
  if (!canImport.value) return

  importing.value = true
  results.value = []
  let successCount = 0
  let failCount = 0

  for (const row of rows.value) {
    try {
      await insertDepartmentForImport({
        belongto: row.belongto ?? null,
        text: row.text,
        tel: row.tel,
        email: row.email,
        sequence: row.sequence,
        address: row.address,
        memo: row.memo
      })
      successCount += 1
      results.value.push({ rowNo: row.rowNo, text: row.text, success: true, message: '导入成功' })
    } catch (error: any) {
      failCount += 1
      results.value.push({
        rowNo: row.rowNo,
        text: row.text,
        success: false,
        message: error?.message || '导入失败'
      })
    }
  }

  importing.value = false
  if (successCount) {
    emit('success')
  }
  if (failCount) {
    ElMessage.warning(`导入完成：成功 ${successCount} 条，失败 ${failCount} 条，请查看失败明细`)
  } else {
    ElMessage.success(`导入完成：成功 ${successCount} 条`)
  }
}

const reset = () => {
  uploadRef.value?.clearFiles?.()
  fileName.value = ''
  rows.value = []
  results.value = []
}

const handleClose = () => {
  if (importing.value) return
  reset()
  emit('update:visible', false)
}
</script>

<template>
  <ElDialog :model-value="visible" title="一键导入组织" width="880px" :close-on-click-modal="false"
    @close="handleClose">
    <div class="import-header">
      <ElUpload ref="uploadRef" :auto-upload="false" :show-file-list="false" accept=".xlsx,.csv"
        :on-change="handleFileChange">
        <ElButton type="primary">
          <el-icon>
            <Upload />
          </el-icon>
          选择文件
        </ElButton>
      </ElUpload>
      <ElButton @click="downloadTemplate">
        <el-icon>
          <Download />
        </el-icon>
        下载模板
      </ElButton>
      <span class="import-tip">
        支持 .xlsx / .csv，单次最多 {{ MAX_ROWS }} 条；请先下载模板按格式填写
      </span>
    </div>

    <div v-if="fileName" class="import-summary">
      当前文件：{{ fileName }}，共 {{ rows.length }} 条
      <span v-if="invalidRows.length" class="error-text">，校验不通过 {{ invalidRows.length }} 条</span>
    </div>

    <ElTable v-if="rows.length" :data="rows" height="320" border size="small" class="import-table">
      <ElTableColumn prop="rowNo" label="行号" width="70" />
      <ElTableColumn prop="text" label="组织名称" width="150" show-overflow-tooltip />
      <ElTableColumn prop="parent_name" label="上级组织" width="140" show-overflow-tooltip />
      <ElTableColumn prop="tel" label="电话" width="120" show-overflow-tooltip />
      <ElTableColumn prop="email" label="邮箱" min-width="150" show-overflow-tooltip />
      <ElTableColumn prop="sequence" label="排序" width="70" />
      <ElTableColumn label="校验结果" width="230">
        <template #default="{ row }">
          <ElTag v-if="row.error" type="danger" size="small">{{ row.error }}</ElTag>
          <ElTag v-else type="success" size="small">校验通过</ElTag>
        </template>
      </ElTableColumn>
    </ElTable>

    <div v-if="results.length" class="result-block">
      <div class="result-title">导入结果</div>
      <div v-if="failedResults.length" class="result-scroll">
        <div v-for="item in failedResults" :key="item.rowNo" class="result-line result-line--fail">
          第 {{ item.rowNo }} 行（{{ item.text || '-' }}）：{{ item.message }}
        </div>
      </div>
      <div v-else class="result-line result-line--success">全部导入成功</div>
    </div>

    <template #footer>
      <ElButton :disabled="importing" @click="handleClose">取消</ElButton>
      <ElButton type="primary" :loading="importing" :disabled="!canImport" @click="handleImport">
        开始导入
      </ElButton>
    </template>
  </ElDialog>
</template>

<style scoped>
.import-header {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.import-tip {
  color: #909399;
  font-size: 12px;
}

.import-summary {
  margin: 12px 0 8px;
  font-size: 13px;
  color: #303133;
}

.error-text {
  color: #f56c6c;
}

.result-block {
  margin-top: 12px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 10px 12px;
  background: #fafafa;
}

.result-title {
  font-weight: 600;
  margin-bottom: 6px;
  font-size: 13px;
}

.result-scroll {
  max-height: 110px;
  overflow-y: auto;
}

.result-line {
  font-size: 12px;
  line-height: 20px;
}

.result-line--fail {
  color: #f56c6c;
}

.result-line--success {
  color: #67c23a;
}
</style>

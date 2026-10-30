<script lang="ts" setup>
import { computed, ref } from 'vue'
import { ElDialog, ElUpload, ElButton, ElTable, ElTableColumn, ElTag, ElMessage, type UploadFile } from 'element-plus'
import { Download, Upload } from '@element-plus/icons-vue'
import * as XLSX from 'xlsx'
import FileSaver from 'file-saver'
import { insertUserForImport } from '../../api'
import { type DepartmentItem } from '../../type'

const props = defineProps<{
  visible: boolean
  departmentTree: DepartmentItem[]
}>()

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void
  (e: 'success'): void
}>()

interface UserImportRow {
  rowNo: number
  user_name: string
  account: string
  department_name: string
  department_id?: number
  phone: string
  remark: string
  error: string
}

interface ImportResult {
  rowNo: number
  account: string
  success: boolean
  message: string
}

const MAX_ROWS = 500

const uploadRef = ref()
const fileName = ref('')
const rows = ref<UserImportRow[]>([])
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

const flattenDepartments = (nodes: DepartmentItem[], acc: DepartmentItem[] = []): DepartmentItem[] => {
  nodes.forEach((node) => {
    acc.push(node)
    if (node.children?.length) {
      flattenDepartments(node.children, acc)
    }
  })
  return acc
}

const matchDepartment = (name: string): { id?: number; error?: string } => {
  const matched = flattenDepartments(props.departmentTree).filter((node) => (node.text || '').trim() === name)
  if (!matched.length) {
    return { error: '所属单位不存在，请先在组织管理中创建' }
  }
  if (matched.length > 1) {
    return { error: '所属单位名称重复，请先在组织管理中区分名称' }
  }
  return { id: matched[0].id as number }
}

const normalizeRow = (row: Record<string, any>, rowNo: number): UserImportRow => {
  const item: UserImportRow = {
    rowNo,
    user_name: getCell(row, ['姓名*', '姓名', '姓名（必填）']),
    account: getCell(row, ['账号*', '账号', '登录账号']),
    department_name: getCell(row, ['所属单位*', '所属单位', '部门', '组织']),
    phone: getCell(row, ['电话', '手机号', '手机']),
    remark: getCell(row, ['备注']),
    error: ''
  }

  const errors: string[] = []
  if (!item.user_name) errors.push('姓名为必填项')
  if (!item.account) errors.push('账号为必填项')
  if (!item.department_name) {
    errors.push('所属单位为必填项')
  } else {
    const dept = matchDepartment(item.department_name)
    if (dept.error) {
      errors.push(dept.error)
    } else {
      item.department_id = dept.id
    }
  }
  item.error = errors.join('；')
  return item
}

const checkDuplicateAccount = (list: UserImportRow[]) => {
  const accountMap = new Map<string, number[]>()
  list.forEach((item, index) => {
    if (!item.account) return
    const indexes = accountMap.get(item.account) || []
    indexes.push(index)
    accountMap.set(item.account, indexes)
  })
  accountMap.forEach((indexes) => {
    if (indexes.length > 1) {
      indexes.forEach((index) => {
        const item = list[index]
        item.error = item.error ? `${item.error}；账号在文件中重复` : '账号在文件中重复'
      })
    }
  })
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
    checkDuplicateAccount(rows.value)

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
      '姓名*': '张三',
      '账号*': 'zhangsan',
      '所属单位*': '技术部',
      '电话': '13800000000',
      '备注': '示例数据，导入前请删除'
    }
  ]
  const ws = XLSX.utils.json_to_sheet(template)
  ws['!cols'] = [{ wch: 14 }, { wch: 18 }, { wch: 28 }, { wch: 16 }, { wch: 28 }]

  const notes = [
    { '填写说明': '1. 表头名称请勿修改，带 * 的列为必填列。' },
    { '填写说明': '2. 所属单位需填写系统中已存在的组织完整名称，可在“组织管理”页面查看。' },
    { '填写说明': '3. 账号不可与现有用户重复；同一文件中账号也不能重复。' },
    { '填写说明': '4. 新增用户默认启用，密码使用系统默认初始密码，首次登录后请及时修改。' },
    { '填写说明': `5. 单次最多导入 ${MAX_ROWS} 条，支持 .xlsx / .csv 文件。` },
    { '填写说明': '6. 模板中的示例数据请删除后再填写真实数据。' }
  ]
  const wsNotes = XLSX.utils.json_to_sheet(notes)
  wsNotes['!cols'] = [{ wch: 90 }]

  const workbook = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(workbook, ws, '用户导入模板')
  XLSX.utils.book_append_sheet(workbook, wsNotes, '填写说明')

  const buffer = XLSX.write(workbook, { bookType: 'xlsx', type: 'array' })
  FileSaver.saveAs(new Blob([buffer], { type: 'application/octet-stream' }), '用户导入模板.xlsx')
}

const handleImport = async () => {
  if (!canImport.value) return

  importing.value = true
  results.value = []
  let successCount = 0
  let failCount = 0

  for (const row of rows.value) {
    try {
      await insertUserForImport({
        user_name: row.user_name,
        account: row.account,
        department_id: row.department_id as number,
        phone: row.phone,
        remark: row.remark
      })
      successCount += 1
      results.value.push({ rowNo: row.rowNo, account: row.account, success: true, message: '导入成功' })
    } catch (error: any) {
      failCount += 1
      results.value.push({
        rowNo: row.rowNo,
        account: row.account,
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
  <ElDialog :model-value="visible" title="一键导入用户" width="860px" :close-on-click-modal="false"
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
      <ElTableColumn prop="user_name" label="姓名" width="110" show-overflow-tooltip />
      <ElTableColumn prop="account" label="账号" width="130" show-overflow-tooltip />
      <ElTableColumn prop="department_name" label="所属单位" min-width="150" show-overflow-tooltip />
      <ElTableColumn prop="phone" label="电话" width="130" show-overflow-tooltip />
      <ElTableColumn prop="remark" label="备注" min-width="140" show-overflow-tooltip />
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
          第 {{ item.rowNo }} 行（{{ item.account || '-' }}）：{{ item.message }}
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

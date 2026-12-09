<script setup lang="ts">
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/http'

/** 字段元数据 */
interface ColumnMeta {
  name: string
  type: string
  length: number
  pk: boolean
  comment: string
  selected: boolean
  alias: string
}

/** 关联表 */
interface RelatedTable {
  name: string
  type: string
  fieldA: string
  fieldB: string
}

/** WHERE 条件 */
interface WhereRow {
  connector: string
  table: string
  column: string
  op: string
  value: string
  value2: string
}

/** HAVING 条件 */
interface HavingRow {
  connector: string
  table: string
  column: string
  agg: string
  op: string
  value: string
}

/** 排序 */
interface OrderRow {
  table: string
  column: string
  direction: string
}

const props = withDefaults(
  defineProps<{
    modelValue: boolean
    /** SQL加工节点已保存的配置 */
    config?: any
  }>(),
  { config: null }
)
const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'confirm', config: any): void
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value)
})

const dataSources = ref<Array<{ name: string; label: string }>>([])
const tableOptions = ref<Array<{ tableName: string }>>([])
const datasource = ref('hkbdstods')
const primaryTable = ref('')
const relatedTables = ref<RelatedTable[]>([])
const columnsMap = reactive<Record<string, ColumnMeta[]>>({})
const fieldSearch = ref('')

const whereRows = ref<WhereRow[]>([])
const groupFields = ref<Array<{ table: string; column: string }>>([])
const havingRows = ref<HavingRow[]>([])
const orderRows = ref<OrderRow[]>([])
const limitEnabled = ref(false)
const limitRows = ref(20)
const limitOffset = ref(0)

const WHERE_OPS = ['=', '>', '<', '>=', '<=', '<>', 'LIKE', 'IN', 'BETWEEN', 'IS NULL', 'IS NOT NULL']
const JOIN_TYPES = ['INNER', 'LEFT', 'RIGHT', 'FULL']
const AGG_FUNCS = ['SUM', 'COUNT', 'AVG', 'MAX', 'MIN']
const JOIN_PRIORITY = ['TASK_ID', 'FLIGHT_NO', 'PROJECT_CODE', 'DEVICE_SN', 'ORDER_NO', 'CODE', 'ID']

const allTables = computed(() =>
  [primaryTable.value, ...relatedTables.value.map((item) => item.name)].filter(Boolean)
)

const aliasOf = (tableName: string) => {
  const index = allTables.value.indexOf(tableName)
  return index < 0 ? '' : `t${index + 1}`
}

const columnsOf = (tableName: string) => columnsMap[tableName] || []

const fieldOptions = computed(() =>
  allTables.value.flatMap((table) =>
    columnsOf(table).map((column) => ({
      value: `${table}.${column.name}`,
      label: `${aliasOf(table)}.${column.name}`,
      table,
      column: column.name
    }))
  )
)

const visibleColumns = (tableName: string) => {
  const keyword = fieldSearch.value.trim().toLowerCase()
  const columns = columnsOf(tableName)
  if (!keyword) return columns
  return columns.filter(
    (column) =>
      column.name.toLowerCase().includes(keyword) ||
      (column.comment || '').toLowerCase().includes(keyword)
  )
}

const loadDataSources = async () => {
  try {
    const res: any = await request.post({ url: '/data/ProcessDataSourceQuery', data: {} })
    dataSources.value = Array.isArray(res) ? res : res?.data || []
  } catch {
    dataSources.value = []
  }
}

const loadTableOptions = async () => {
  try {
    const res: any = await request.post({
      url: '/data/ProcessTableQuery',
      data: { datasource: datasource.value }
    })
    tableOptions.value = Array.isArray(res) ? res : res?.data || []
  } catch {
    tableOptions.value = []
  }
}

const loadColumns = async (tableName: string) => {
  if (!tableName || columnsMap[tableName]) return
  try {
    const res: any = await request.post({
      url: '/data/ProcessColumnQuery',
      data: { datasource: datasource.value, table: tableName }
    })
    const rows = Array.isArray(res) ? res : res?.data || []
    columnsMap[tableName] = rows.map((row: any) => ({
      name: row.name,
      type: row.type || '',
      length: row.length || 0,
      pk: !!row.pk,
      comment: row.comment || '',
      selected: false,
      alias: 'NONE'
    }))
  } catch {
    columnsMap[tableName] = []
  }
}

/** 自动推断主表与关联表的关联字段 */
const inferJoin = (related: RelatedTable) => {
  if (!related.name || !primaryTable.value) return
  const primaryColumns = columnsOf(primaryTable.value)
  const relatedColumns = columnsOf(related.name)
  const relatedUpper = new Map(relatedColumns.map((column) => [column.name.toUpperCase(), column.name]))
  const common = primaryColumns
    .filter((column) => relatedUpper.has(column.name.toUpperCase()))
    .map((column) => column.name)
  if (!common.length) {
    related.fieldA = ''
    related.fieldB = ''
    return
  }
  const preferred = JOIN_PRIORITY.find((name) => common.some((item) => item.toUpperCase() === name))
  const chosen = preferred ? common.find((item) => item.toUpperCase() === preferred)! : common[0]
  related.fieldA = chosen
  related.fieldB = relatedUpper.get(chosen.toUpperCase()) || chosen
}

const onPrimaryChange = async () => {
  groupFields.value = []
  whereRows.value = []
  havingRows.value = []
  orderRows.value = []
  await loadColumns(primaryTable.value)
  relatedTables.value.forEach((item) => inferJoin(item))
}

const addRelatedTable = () => {
  relatedTables.value.push({ name: '', type: 'INNER', fieldA: '', fieldB: '' })
}

const onRelatedTableChange = async (row: RelatedTable) => {
  await loadColumns(row.name)
  inferJoin(row)
}

const removeRelatedTable = (index: number) => {
  const [removed] = relatedTables.value.splice(index, 1)
  groupFields.value = groupFields.value.filter((group) => group.table !== removed.name)
  whereRows.value = whereRows.value.filter((item) => item.table !== removed.name)
  havingRows.value = havingRows.value.filter((item) => item.table !== removed.name)
  orderRows.value = orderRows.value.filter((item) => item.table !== removed.name)
}

const onDataSourceChange = async () => {
  primaryTable.value = ''
  relatedTables.value = []
  Object.keys(columnsMap).forEach((key) => delete columnsMap[key])
  whereRows.value = []
  groupFields.value = []
  havingRows.value = []
  orderRows.value = []
  await loadTableOptions()
}

const selectAll = () => {
  allTables.value.forEach((table) => {
    visibleColumns(table).forEach((column) => {
      column.selected = true
    })
  })
}

const clearAll = () => {
  allTables.value.forEach((table) => {
    columnsOf(table).forEach((column) => {
      column.selected = false
    })
  })
}

/** 点击字段名切换 GROUP BY */
const toggleGroup = (table: string, column: string) => {
  const index = groupFields.value.findIndex((item) => item.table === table && item.column === column)
  if (index >= 0) {
    groupFields.value.splice(index, 1)
  } else {
    groupFields.value.push({ table, column })
  }
}

const isGrouped = (table: string, column: string) =>
  groupFields.value.some((item) => item.table === table && item.column === column)

const addWhere = () => {
  whereRows.value.push({
    connector: 'AND',
    table: primaryTable.value,
    column: '',
    op: '=',
    value: '',
    value2: ''
  })
}

const addHaving = () => {
  havingRows.value.push({
    connector: 'AND',
    table: primaryTable.value,
    column: '',
    agg: 'SUM',
    op: '>',
    value: ''
  })
}

const addOrder = () => {
  orderRows.value.push({ table: primaryTable.value, column: '', direction: 'DESC' })
}

const refOf = (table: string, column: string) => (column ? `${aliasOf(table)}.${column}` : '')

const literal = (value: string, forceString: boolean) => {
  const text = String(value ?? '').trim()
  if (text === '') return "''"
  if (!forceString && /^-?\d+(\.\d+)?$/.test(text)) return text
  return `'${text.replace(/'/g, "''")}'`
}

const whereCondition = (row: WhereRow) => {
  if (!row.column) return ''
  const left = refOf(row.table, row.column)
  if (row.op === 'IS NULL' || row.op === 'IS NOT NULL') {
    return `${left} ${row.op}`
  }
  if (row.op === 'BETWEEN') {
    return `${left} BETWEEN ${literal(row.value, false)} AND ${literal(row.value2, false)}`
  }
  if (row.op === 'IN') {
    const values = String(row.value || '')
      .split(',')
      .map((item) => item.trim())
      .filter(Boolean)
      .map((item) => literal(item, true))
    return `${left} IN (${values.join(', ')})`
  }
  return `${left} ${row.op} ${literal(row.value, row.op === 'LIKE')}`
}

const havingCondition = (row: HavingRow) => {
  if (!row.column) return ''
  return `${row.agg}(${refOf(row.table, row.column)}) ${row.op} ${literal(row.value, false)}`
}

/** 生成 SQL（纯函数，供预览与保存共用） */
const buildSqlText = () => {
  const tables = allTables.value
  if (!tables.length || !primaryTable.value) return ''
  const selectParts: string[] = []
  tables.forEach((table) => {
    columnsOf(table).forEach((column) => {
      if (column.selected) {
        const alias = column.alias && column.alias !== 'NONE' ? ` AS ${column.alias}` : ''
        selectParts.push(`${aliasOf(table)}.${column.name}${alias}`)
      }
    })
  })
  if (!selectParts.length) return ''

  let sql = `SELECT\n  ${selectParts.join(',\n  ')}\nFROM ${primaryTable.value} ${aliasOf(primaryTable.value)}`

  relatedTables.value.forEach((related) => {
    if (!related.name) return
    const alias = aliasOf(related.name)
    const on = related.fieldA && related.fieldB
      ? `${aliasOf(primaryTable.value)}.${related.fieldA} = ${alias}.${related.fieldB}`
      : '1 = 1'
    sql += `\n${related.type} JOIN ${related.name} ${alias} ON ${on}`
  })

  const whereParts = whereRows.value
    .map((row) => ({ text: whereCondition(row), connector: row.connector }))
    .filter((item) => item.text)
  if (whereParts.length) {
    const text = whereParts
      .map((item, index) => (index === 0 ? item.text : `${item.connector} ${item.text}`))
      .join('\n  ')
    sql += `\nWHERE ${text}`
  }

  const havingParts = havingRows.value
    .map((row) => ({ text: havingCondition(row), connector: row.connector }))
    .filter((item) => item.text)
  let groupRefs = groupFields.value.map((group) => refOf(group.table, group.column)).filter(Boolean)
  if (!groupRefs.length && havingParts.length) {
    groupRefs = selectParts
  }
  if (groupRefs.length) {
    sql += `\nGROUP BY ${groupRefs.join(', ')}`
  }
  if (havingParts.length) {
    const text = havingParts
      .map((item, index) => (index === 0 ? item.text : `${item.connector} ${item.text}`))
      .join('\n  ')
    sql += `\nHAVING ${text}`
  }

  const orderParts = orderRows.value
    .filter((row) => row.column)
    .map((row) => `${refOf(row.table, row.column)} ${row.direction}`)
  if (orderParts.length) {
    sql += `\nORDER BY ${orderParts.join(', ')}`
  }

  if (limitEnabled.value) {
    sql += `\nLIMIT ${Math.max(0, Number(limitRows.value) || 0)}`
    if (Number(limitOffset.value) > 0) {
      sql += ` OFFSET ${Number(limitOffset.value)}`
    }
  }
  return sql
}

const sqlText = computed(() => buildSqlText())

/** 可编辑 SQL：配置变化时自动重新生成，也允许用户手动修改 */
const sqlDraft = ref('')
/** 用户是否手动编辑过 SQL：手动编辑时不再校验主表/字段等配置 */
const sqlEdited = ref(false)
watch(
  sqlText,
  (value) => {
    sqlDraft.value = value
    sqlEdited.value = false
  },
  { immediate: true }
)

/** 左侧配置区折叠，折叠后 SQL 编辑区占满弹窗 */
const leftCollapsed = ref(false)

/** 确定：校验并回传 SQL加工节点配置 */
const confirm = () => {
  // 手动编辑过 SQL 时，以编辑后的 SQL 为准，不再校验主表/查询字段等配置
  const manualSql = sqlEdited.value ? (sqlDraft.value || '').trim() : ''
  if (!manualSql) {
    if (!primaryTable.value) {
      ElMessage.warning('请选择主表')
      return
    }
    const hasField = allTables.value.some((table) => columnsOf(table).some((column) => column.selected))
    if (!hasField) {
      ElMessage.warning('请至少勾选一个查询字段')
      return
    }
  }
  const sql = manualSql || (sqlDraft.value || '').trim() || buildSqlText()
  emit('confirm', {
    datasource: datasource.value,
    tables: allTables.value.map((table) => ({
      name: table,
      selectedColumns: columnsOf(table).filter((column) => column.selected).map((column) => column.name),
      aliases: columnsOf(table)
        .filter((column) => column.selected && column.alias !== 'NONE')
        .reduce((acc: Record<string, string>, column) => {
          acc[column.name] = column.alias
          return acc
        }, {})
    })),
    joins: relatedTables.value
      .filter((row) => row.name)
      .map((row) => ({
        type: row.type,
        tableA: primaryTable.value,
        fieldA: row.fieldA,
        op: '=',
        tableB: row.name,
        fieldB: row.fieldB,
        onExtra: ''
      })),
    where: whereRows.value,
    groupMode: groupFields.value.length ? 'group' : 'none',
    groupFields: groupFields.value,
    havings: havingRows.value,
    havingLogic: 'AND',
    orderBy: orderRows.value,
    limit: {
      enabled: limitEnabled.value,
      rows: Number(limitRows.value) || 0,
      offset: Number(limitOffset.value) || 0
    },
    sql
  })
  visible.value = false
}

const reset = () => {
  primaryTable.value = ''
  relatedTables.value = []
  Object.keys(columnsMap).forEach((key) => delete columnsMap[key])
  fieldSearch.value = ''
  whereRows.value = []
  groupFields.value = []
  havingRows.value = []
  orderRows.value = []
  limitEnabled.value = false
  limitRows.value = 20
  limitOffset.value = 0
  leftCollapsed.value = false
  sqlEdited.value = false
}

const applyAliases = (tableName: string, aliases: Record<string, string>) => {
  if (!aliases) return
  columnsOf(tableName).forEach((column) => {
    if (aliases[column.name]) {
      column.alias = aliases[column.name]
    }
  })
}

const restoreConfig = async (cfg: any) => {
  datasource.value = cfg.datasource || dataSources.value[0]?.name || 'hkbdstods'
  await loadTableOptions()

  const storedTables: any[] = cfg.tables || []
  if (storedTables.length) {
    primaryTable.value = storedTables[0].name || ''
    await loadColumns(primaryTable.value)
    storedTables[0].selectedColumns?.forEach((name: string) => {
      const column = columnsOf(primaryTable.value).find((item) => item.name === name)
      if (column) column.selected = true
    })
    applyAliases(primaryTable.value, storedTables[0].aliases)
  }

  for (let index = 1; index < storedTables.length; index++) {
    const stored = storedTables[index]
    const join = (cfg.joins || []).find((item: any) => item.tableB === stored.name)
    relatedTables.value.push({
      name: stored.name,
      type: join?.type || 'INNER',
      fieldA: join?.fieldA || '',
      fieldB: join?.fieldB || ''
    })
    await loadColumns(stored.name)
    stored.selectedColumns?.forEach((name: string) => {
      const column = columnsOf(stored.name).find((item) => item.name === name)
      if (column) column.selected = true
    })
    applyAliases(stored.name, stored.aliases)
    const related = relatedTables.value[relatedTables.value.length - 1]
    if (!related.fieldA || !related.fieldB) {
      inferJoin(related)
    }
  }
  // 缺少关联字段时自动推断
  relatedTables.value.forEach((row) => {
    if (row.name && (!row.fieldA || !row.fieldB)) {
      inferJoin(row)
    }
  })

  whereRows.value = (cfg.where || []).map((row: any) => ({
    connector: row.connector || 'AND',
    table: row.table || primaryTable.value,
    column: row.column || '',
    op: row.op || '=',
    value: row.value == null ? '' : String(row.value),
    value2: row.value2 == null ? '' : String(row.value2)
  }))
  groupFields.value = (cfg.groupFields || []).map((group: any) => ({
    table: group.table || primaryTable.value,
    column: group.column || ''
  }))
  havingRows.value = (cfg.havings || []).map((row: any) => ({
    connector: row.connector || 'AND',
    table: row.table || primaryTable.value,
    column: row.column || '',
    agg: row.agg || row.func || 'SUM',
    op: row.op || '>',
    value: row.value == null ? '' : String(row.value)
  }))
  orderRows.value = (cfg.orderBy || []).map((row: any) => ({
    table: row.table || primaryTable.value,
    column: row.column || '',
    direction: row.direction || 'DESC'
  }))
  limitEnabled.value = !!cfg.limit?.enabled
  limitRows.value = Number(cfg.limit?.rows ?? 20)
  limitOffset.value = Number(cfg.limit?.offset ?? 0)
}

const init = async () => {
  reset()
  await loadDataSources()
  if (props.config && (props.config.tables || props.config.sql)) {
    await restoreConfig(props.config)
    await nextTick()
    // 回显已保存的手动 SQL（不被配置自动生成的 SQL 覆盖）
    if (props.config.sql) {
      sqlDraft.value = props.config.sql
      sqlEdited.value = true
    }
  } else {
    await loadTableOptions()
  }
}

watch(
  () => props.modelValue,
  (value) => {
    if (value) {
      init()
    }
  }
)
</script>

<template>
  <el-dialog
    v-model="visible"
    title="SQL加工配置"
    width="1320px"
    top="3vh"
    destroy-on-close
    append-to-body
    class="sql-build-dialog"
  >
    <div class="sql-build">
      <div v-show="!leftCollapsed" class="sql-main">
        <div class="top-bar">
          <span class="top-label">数据源</span>
          <el-select v-model="datasource" filterable style="width: 240px" @change="onDataSourceChange">
            <el-option v-for="item in dataSources" :key="item.name" :label="item.label" :value="item.name" />
          </el-select>
          <span class="top-tip">选择数据源后配置表关联、字段、筛选与分组，右侧实时生成 SQL</span>
        </div>

        <!-- 1 选择表与关联 -->
        <div class="step-card">
          <div class="step-head">
            <span class="step-no">1</span>
            <span class="step-title">选择表与关联</span>
            <span class="step-desc">多表查询时自动推断关联字段，可手动调整</span>
          </div>
          <div class="step-body">
            <div class="form-row">
              <span class="form-label">主表</span>
              <el-select
                v-model="primaryTable"
                filterable
                placeholder="请选择主表"
                style="width: 360px"
                @change="onPrimaryChange"
              >
                <el-option v-for="item in tableOptions" :key="item.tableName" :label="item.tableName" :value="item.tableName" />
              </el-select>
              <span v-if="primaryTable" class="alias-tag">别名 {{ aliasOf(primaryTable) }}</span>
            </div>

            <div v-for="(related, index) in relatedTables" :key="index" class="related-block">
              <div class="form-row">
                <span class="form-label">关联表</span>
                <el-select
                  v-model="related.name"
                  filterable
                  placeholder="请选择关联表"
                  style="width: 300px"
                  @change="onRelatedTableChange(related)"
                >
                  <el-option
                    v-for="item in tableOptions"
                    :key="item.tableName"
                    :label="item.tableName"
                    :value="item.tableName"
                    :disabled="related.name !== item.tableName && allTables.includes(item.tableName)"
                  />
                </el-select>
                <el-select v-model="related.type" style="width: 130px">
                  <el-option label="INNER 内连接" value="INNER" />
                  <el-option label="LEFT 左连接" value="LEFT" />
                  <el-option label="RIGHT 右连接" value="RIGHT" />
                  <el-option label="FULL 全连接" value="FULL" />
                </el-select>
                <el-button link type="danger" @click="removeRelatedTable(index)">删除</el-button>
              </div>
              <div v-if="related.name" class="join-line">
                <span class="join-label">关联条件</span>
                <span class="join-table">{{ primaryTable }}</span>
                <el-select v-model="related.fieldA" filterable placeholder="主表字段" style="width: 190px">
                  <el-option v-for="column in columnsOf(primaryTable)" :key="column.name" :label="column.name" :value="column.name" />
                </el-select>
                <span class="join-eq">=</span>
                <span class="join-table">{{ related.name }}</span>
                <el-select v-model="related.fieldB" filterable placeholder="关联表字段" style="width: 190px">
                  <el-option v-for="column in columnsOf(related.name)" :key="column.name" :label="column.name" :value="column.name" />
                </el-select>
              </div>
            </div>

            <div class="form-row">
              <span class="form-label"></span>
              <el-button type="primary" plain size="small" @click="addRelatedTable">+ 添加表</el-button>
              <span class="step-desc">单表查询无需添加</span>
            </div>
          </div>
        </div>

        <!-- 2 查询字段 -->
        <div class="step-card">
          <div class="step-head">
            <span class="step-no">2</span>
            <span class="step-title">查询字段</span>
            <div class="step-actions">
              <el-input v-model="fieldSearch" placeholder="搜索字段名" size="small" clearable style="width: 180px" />
              <el-button size="small" @click="selectAll">全选</el-button>
              <el-button size="small" @click="clearAll">清空</el-button>
            </div>
          </div>
          <div class="step-body">
            <div v-if="!allTables.length" class="empty">请先选择主表</div>
            <div v-for="table in allTables" :key="table" class="field-group">
              <div class="field-group-head">
                <b>{{ table }}</b>
                <span class="alias-tag">别名 {{ aliasOf(table) }}</span>
              </div>
              <div class="field-grid">
                <div
                  v-for="column in visibleColumns(table)"
                  :key="column.name"
                  class="field-cell"
                  :class="{ selected: column.selected }"
                >
                  <div class="field-line">
                    <el-checkbox v-model="column.selected" />
                    <span
                      class="field-name"
                      :class="{ grouped: isGrouped(table, column.name) }"
                      :title="column.comment || column.name"
                      @click="toggleGroup(table, column.name)"
                    >
                      {{ column.name }}
                    </span>
                    <span class="field-comment">{{ column.comment || column.type }}</span>
                  </div>
                  <div class="field-line field-line--alias">
                    <el-select v-model="column.alias" size="small" filterable allow-create style="width: 150px">
                      <el-option label="NONE" value="NONE" />
                      <el-option v-for="item in columnsOf(table)" :key="item.name" :label="item.name" :value="item.name" />
                    </el-select>
                    <span class="field-comment">别名</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 3 筛选条件 -->
        <div class="step-card">
          <div class="step-head">
            <span class="step-no">3</span>
            <span class="step-title">筛选条件（WHERE）</span>
            <div class="step-actions">
              <el-button type="primary" size="small" @click="addWhere">+ 添加条件</el-button>
            </div>
          </div>
          <div class="step-body">
            <div v-if="!whereRows.length" class="empty">暂无筛选条件</div>
            <div v-for="(row, index) in whereRows" :key="index" class="condition-row">
              <span class="form-label">其中</span>
              <el-select v-if="index > 0" v-model="row.connector" style="width: 90px">
                <el-option label="AND" value="AND" />
                <el-option label="OR" value="OR" />
              </el-select>
              <el-select v-model="row.table" filterable style="width: 180px" @change="row.column = ''">
                <el-option v-for="table in allTables" :key="table" :label="table" :value="table" />
              </el-select>
              <el-select v-model="row.column" filterable style="width: 190px">
                <el-option v-for="column in columnsOf(row.table)" :key="column.name" :label="column.name" :value="column.name" />
              </el-select>
              <el-select v-model="row.op" style="width: 130px">
                <el-option v-for="op in WHERE_OPS" :key="op" :label="op" :value="op" />
              </el-select>
              <template v-if="row.op === 'BETWEEN'">
                <el-input v-model="row.value" placeholder="起始值" style="width: 130px" />
                <span class="join-eq">和</span>
                <el-input v-model="row.value2" placeholder="结束值" style="width: 130px" />
              </template>
              <el-input
                v-else-if="row.op !== 'IS NULL' && row.op !== 'IS NOT NULL'"
                v-model="row.value"
                :placeholder="row.op === 'IN' ? '多个值用逗号分隔' : '值'"
                style="width: 260px"
              />
              <el-button link type="danger" @click="whereRows.splice(index, 1)">×</el-button>
            </div>
          </div>
        </div>

        <!-- 4 分组与汇总 -->
        <div class="step-card">
          <div class="step-head">
            <span class="step-no">4</span>
            <span class="step-title">分组与汇总</span>
            <span class="step-desc">点击字段名切换 GROUP BY，聚合结果可用 HAVING 筛选</span>
          </div>
          <div class="step-body">
            <div class="sub-label">GROUP BY 字段</div>
            <div class="chip-list">
              <el-tag
                v-for="(group, index) in groupFields"
                :key="`${group.table}.${group.column}`"
                closable
                type="info"
                @close="groupFields.splice(index, 1)"
              >
                {{ aliasOf(group.table) }}.{{ group.column }}
              </el-tag>
              <span v-if="!groupFields.length" class="empty-inline">未选择分组字段，点击上方字段名即可加入分组</span>
            </div>

            <div class="sub-label sub-label--row">
              <span>HAVING 条件</span>
              <el-button link type="primary" @click="addHaving">+ 添加</el-button>
            </div>
            <div v-if="!havingRows.length" class="empty">没有 HAVING 条件</div>
            <div v-for="(row, index) in havingRows" :key="index" class="condition-row">
              <el-select v-if="index > 0" v-model="row.connector" style="width: 90px">
                <el-option label="AND" value="AND" />
                <el-option label="OR" value="OR" />
              </el-select>
              <el-select v-model="row.table" filterable style="width: 180px" @change="row.column = ''">
                <el-option v-for="table in allTables" :key="table" :label="table" :value="table" />
              </el-select>
              <el-select v-model="row.column" filterable style="width: 190px">
                <el-option v-for="column in columnsOf(row.table)" :key="column.name" :label="column.name" :value="column.name" />
              </el-select>
              <el-select v-model="row.agg" style="width: 110px">
                <el-option v-for="agg in AGG_FUNCS" :key="agg" :label="agg" :value="agg" />
              </el-select>
              <el-select v-model="row.op" style="width: 110px">
                <el-option v-for="op in ['=', '>', '<', '>=', '<=', '<>']" :key="op" :label="op" :value="op" />
              </el-select>
              <el-input v-model="row.value" placeholder="值" style="width: 150px" />
              <el-button link type="danger" @click="havingRows.splice(index, 1)">×</el-button>
            </div>
          </div>
        </div>

        <!-- 5 排序与行数 -->
        <div class="step-card">
          <div class="step-head">
            <span class="step-no">5</span>
            <span class="step-title">排序与行数</span>
            <div class="step-actions">
              <el-button size="small" @click="addOrder">+ 添加排序</el-button>
            </div>
          </div>
          <div class="step-body">
            <div v-if="!orderRows.length" class="empty">暂无排序</div>
            <div v-for="(row, index) in orderRows" :key="index" class="condition-row">
              <el-select v-model="row.table" filterable style="width: 190px" @change="row.column = ''">
                <el-option v-for="table in allTables" :key="table" :label="table" :value="table" />
              </el-select>
              <el-select v-model="row.column" filterable style="width: 200px">
                <el-option v-for="column in columnsOf(row.table)" :key="column.name" :label="column.name" :value="column.name" />
              </el-select>
              <el-select v-model="row.direction" style="width: 140px">
                <el-option label="升序 ASC" value="ASC" />
                <el-option label="降序 DESC" value="DESC" />
              </el-select>
              <el-button link type="danger" @click="orderRows.splice(index, 1)">×</el-button>
            </div>
            <div class="limit-row">
              <el-checkbox v-model="limitEnabled">限制返回行数</el-checkbox>
              <el-input-number v-model="limitRows" :min="0" :controls="false" style="width: 90px" />
              <span class="form-label">行，从</span>
              <el-input-number v-model="limitOffset" :min="0" :controls="false" style="width: 90px" />
              <span class="form-label">行开始</span>
              <span class="step-desc">生成 LIMIT n OFFSET m</span>
            </div>
          </div>
        </div>
      </div>

      <aside class="sql-side" :class="{ expanded: leftCollapsed }">
        <div class="side-head">
          <span>{{ leftCollapsed ? 'SQL 编辑（已展开）' : '生成的 SQL（可编辑）' }}</span>
          <el-button size="small" text @click="leftCollapsed = !leftCollapsed">
            {{ leftCollapsed ? '展开左侧配置' : '收起左侧配置' }}
          </el-button>
        </div>
        <textarea
          v-model="sqlDraft"
          class="sql-code"
          spellcheck="false"
          wrap="off"
          placeholder="-- 请选择主表与查询字段"
          @input="sqlEdited = true"
        ></textarea>
        <div class="side-tip">达梦 DM8 · 可直接编辑上方 SQL，确定后按编辑后的 SQL 执行</div>
      </aside>
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="confirm">确定</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
  .sql-build {
    display: flex;
    gap: 18px;
    max-height: calc(100vh - 200px);
  }

  .sql-main {
    flex: 1;
    min-width: 0;
    overflow-y: auto;
    padding-right: 4px;
    background: #f5f7fa;
    border-radius: 8px;
  }

  .top-bar {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 16px;
    background: #fff;
    border-radius: 8px;
    margin-bottom: 12px;
  }

  .top-label {
    font-size: 13px;
    color: #303133;
    font-weight: 600;
  }

  .top-tip {
    font-size: 12px;
    color: #909399;
  }

  .step-card {
    background: #fff;
    border-radius: 8px;
    margin-bottom: 12px;
    padding: 14px 16px;
  }

  .step-head {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 12px;
  }

  .step-no {
    width: 22px;
    height: 22px;
    border-radius: 50%;
    background: #1677ff;
    color: #fff;
    font-size: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex: none;
  }

  .step-title {
    font-weight: 600;
    color: #303133;
    font-size: 14px;
  }

  .step-desc {
    color: #909399;
    font-size: 12px;
  }

  .step-actions {
    margin-left: auto;
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .form-row {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 10px;
  }

  .form-label {
    font-size: 13px;
    color: #606266;
    flex: none;
  }

  .alias-tag {
    font-size: 12px;
    color: #1677ff;
    background: #ecf5ff;
    border-radius: 4px;
    padding: 2px 8px;
  }

  .related-block {
    border: 1px dashed #e4e7ed;
    border-radius: 6px;
    padding: 10px;
    margin-bottom: 10px;
  }

  .join-line {
    display: flex;
    align-items: center;
    gap: 8px;
    padding-left: 60px;
  }

  .join-label {
    font-size: 12px;
    color: #909399;
  }

  .join-table {
    font-size: 12px;
    color: #303133;
  }

  .join-eq {
    color: #909399;
    font-size: 12px;
  }

  .field-group {
    margin-bottom: 12px;
  }

  .field-group-head {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 6px 0;
    border-bottom: 1px dashed #ebeef5;
    margin-bottom: 8px;
    color: #303133;
  }

  .field-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px 18px;
  }

  .field-cell {
    border: 1px solid #ebeef5;
    border-radius: 6px;
    padding: 8px 10px;
    background: #fafafa;
  }

  .field-cell.selected {
    border-color: #b3d8ff;
    background: #f0f7ff;
  }

  .field-line {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  .field-line--alias {
    padding-left: 24px;
    margin-top: 6px;
  }

  .field-name {
    font-size: 13px;
    color: #303133;
    cursor: pointer;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .field-name.grouped {
    color: #1677ff;
    font-weight: 600;
  }

  .field-comment {
    font-size: 12px;
    color: #909399;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .condition-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
    flex-wrap: wrap;
  }

  .sub-label {
    font-size: 13px;
    color: #606266;
    margin: 6px 0 8px;
  }

  .sub-label--row {
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .chip-list {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 10px;
    min-height: 24px;
  }

  .empty {
    color: #c0c4cc;
    font-size: 12px;
    padding: 6px 0;
  }

  .empty-inline {
    color: #c0c4cc;
    font-size: 12px;
  }

  .limit-row {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 8px;
  }

  .sql-side {
    flex: 0 0 390px;
    display: flex;
    flex-direction: column;
    min-height: 480px;
  }

  .sql-side.expanded {
    flex: 1 1 auto;
    height: calc(100vh - 220px);
  }

  .side-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 8px;
    font-weight: 600;
    color: #303133;
  }

  .sql-code {
    flex: 1;
    width: 100%;
    box-sizing: border-box;
    margin: 0;
    padding: 16px;
    border: none;
    outline: none;
    resize: none;
    border-radius: 8px;
    background: #0f172a;
    color: #e2e8f0;
    font-family: 'JetBrains Mono', Menlo, Consolas, monospace;
    font-size: 12px;
    line-height: 1.7;
    overflow: auto;
    white-space: pre;
    min-height: 420px;
  }

  .sql-code::placeholder {
    color: #64748b;
  }

  .side-tip {
    margin-top: 8px;
    font-size: 12px;
    color: #909399;
  }
</style>

<script lang="ts" setup>
import { ref, reactive, computed, watch, nextTick, onMounted, onBeforeUnmount } from 'vue'
import type { PropType } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Plus, Delete, Edit, Close, Search, RefreshLeft, RefreshRight, Rank,
  FullScreen, ZoomIn, ZoomOut, Download, Upload, CopyDocument, Key, Clock,
  UploadFilled, Picture, FolderChecked
} from '@element-plus/icons-vue'
import {
  batchCreateTables,
  saveDesignVersion,
  queryDesignVersions,
  getDesignVersion,
  updateDesignVersionDescription,
  saveDesignDraft,
  getDesignDraft,
  getExistingCategoryTables
} from '@/api/rescatalog/rescatalogType'
import { selectConfigConnect } from '@/api/rescatalog/datacatalogs'
import { parseSqlSchema } from './sqlSchemaImport'

/**
 * DM资料集管理「批量新增」画布设计弹窗。
 * 参考 db-designer 的画布能力：数据表/字段设计、拖动、缩放平移、字段连线、
 * 撤销重做、自动布局、复制粘贴、SQL 导出，保存后在目标库批量建表并登记资料集。
 */

interface DesignColumn {
  id: string
  name: string
  nameCn: string
  type: string
  length: string
  scale: string
  isPk: boolean
  notNull: boolean
  comment: string
}
interface DesignTable {
  id: string
  code: string
  name: string
  comment: string
  position: { x: number; y: number }
  columns: DesignColumn[]
}
interface DesignRelation {
  id: string
  fromTable: string
  fromCol: string
  toTable: string
  toCol: string
  /** 关系映射：一对一 / 一对多 / 多对一 */
  mapping?: string
}
interface Snapshot {
  tables: DesignTable[]
  relations: DesignRelation[]
}

const props = defineProps({
  typeData: {
    type: Array as () => any[],
    default: () => []
  },
  /** 打开画布时默认带入的资料集分类（来自页面左侧当前选中的分类节点） */
  defaultCategoryId: {
    type: [String, Number] as PropType<string | number>,
    default: ''
  },
  /** 分类名称兜底：当 id 未匹配到时按名称匹配 */
  defaultCategoryName: {
    type: String,
    default: ''
  }
})

const visible = defineModel({ default: false, type: Boolean, required: true })
const emit = defineEmits(['refresh'])

const SNAP_SIZE = 20
const MIN_ZOOM = 0.2
const MAX_ZOOM = 2.5

const typeOptions = [
  'varchar', 'char', 'int', 'bigint', 'smallint', 'decimal',
  'date', 'datetime', 'text', 'boolean', 'double', 'float'
]

const tables = ref<DesignTable[]>([])
const relations = ref<DesignRelation[]>([])
const selectedTableId = ref('')
const selectedRelId = ref('')
const hoveredTableId = ref('')
const searchKeyword = ref('')
const categoryId = ref('00')
const targetConnectId = ref('14')
const connections = ref<any[]>([])
const saving = ref(false)

const containerRef = ref<HTMLElement>()

// 视口
const zoom = ref(0.8)
const pan = reactive({ x: 40, y: 30 })
const isPanning = ref(false)
const panStart = reactive({ x: 0, y: 0 })
const renderTick = ref(0)

// 拖动 / 连线
let dragState: {
  type: 'table'
  id: string
  offsetX: number
  offsetY: number
  moved: boolean
  snapshot: Snapshot
} | null = null
const connecting = ref<{
  tableId: string
  colId: string
  startX: number
  startY: number
  mouseX: number
  mouseY: number
} | null>(null)

// 撤销重做
const undoStack = ref<Snapshot[]>([])
const redoStack = ref<Snapshot[]>([])
const clipboard = ref<DesignTable | null>(null)

// 编辑弹窗
const editorVisible = ref(false)
const editorTableId = ref('')
const editor = reactive<{ code: string; name: string; comment: string; columns: DesignColumn[] }>({
  code: '',
  name: '',
  comment: '',
  columns: []
})

// 右键菜单
const contextMenu = ref<{ x: number; y: number; items: { label: string; danger?: boolean; action: () => void }[] } | null>(null)

// SQL 导出
const exportVisible = ref(false)
const exportSql = ref('')

// SQL 导入
const sqlImportVisible = ref(false)
const sqlImportText = ref('')
const sqlImportMode = ref<'append' | 'replace'>('append')
const sqlFileRef = ref<HTMLInputElement>()

// 版本历史
const versionVisible = ref(false)
const versionLoading = ref(false)
const versionSaving = ref(false)
const versionDescription = ref('')
const versions = ref<any[]>([])
const versionEditingId = ref('')
const versionEditValue = ref('')

// 按资料集分类暂存 + E-R 图
const draftSaving = ref(false)
const erDialogVisible = ref(false)
const erImage = ref('')
const erFileRef = ref<HTMLInputElement>()
const erUploading = ref(false)
let suppressCategoryWatch = false

const uid = () => {
  if (typeof crypto !== 'undefined' && (crypto as any).randomUUID) {
    return (crypto as any).randomUUID().replace(/-/g, '')
  }
  return `id${Date.now()}${Math.random().toString(16).slice(2, 10)}`
}
const deepClone = <T,>(value: T): T => JSON.parse(JSON.stringify(value))
const clamp = (value: number, min: number, max: number) => Math.min(max, Math.max(min, value))

const contentStyle = computed(() => ({
  transform: `translate(${pan.x}px, ${pan.y}px) scale(${zoom.value})`
}))

const filteredTables = computed(() => {
  const keyword = searchKeyword.value.trim().toLowerCase()
  if (!keyword) return tables.value
  return tables.value.filter(
    (t) => t.code.toLowerCase().includes(keyword) || (t.name || '').toLowerCase().includes(keyword)
  )
})

const categoryOptions = computed(() => {
  const list: any[] = []
  const walk = (nodes: any[]) => {
    nodes.forEach((node) => {
      list.push({ id: node.id, text: node.text, children: [] })
      if (node.children?.length) walk(node.children)
    })
  }
  walk(props.typeData || [])
  if (!list.length) list.push({ id: '00', text: '未分类', children: [] })
  return list
})

const targetConnectName = computed(() => {
  const item = connections.value.find((c: any) => String(c.connect_id) === String(targetConnectId.value))
  return item?.connect_name || ''
})

const connectHost = (item: any) => {
  if (!item?.db_server_ip) return ''
  return item.db_server_port ? `${item.db_server_ip}:${item.db_server_port}` : String(item.db_server_ip)
}

const connectLabel = (item: any) => {
  const type = item.database_type ? String(item.database_type).toUpperCase() : ''
  const schema = item.db_schema ? ` / ${item.db_schema}` : ''
  const host = connectHost(item) ? ` / ${connectHost(item)}` : ''
  return type ? `${item.connect_name}（${type}${schema}${host}）` : item.connect_name
}

const targetConnectHost = computed(() => {
  const item = connections.value.find(
    (c: any) => String(c.connect_id) === String(targetConnectId.value)
  )
  return connectHost(item)
})

const targetConnectDisplay = computed(() => {
  if (!targetConnectName.value) return '未选择'
  return targetConnectHost.value
    ? `${targetConnectName.value}（${targetConnectHost.value}）`
    : targetConnectName.value
})

const currentDbType = computed(() => {
  const item = connections.value.find(
    (c: any) => String(c.connect_id) === String(targetConnectId.value)
  )
  return String(item?.database_type || '').toLowerCase()
})
const isMySql = computed(() => currentDbType.value.includes('mysql'))
const isPostgres = computed(
  () => currentDbType.value.includes('postgres') || currentDbType.value.includes('kingbase')
)

/** 按关系映射计算两端基数标记：一对一 1-1、一对多 1-n、多对一 n-1 */
const relationCardinality = (mapping?: string): [string, string] => {
  if (mapping === '一对多') return ['1', 'n']
  if (mapping === '多对一') return ['n', '1']
  return ['1', '1']
}

/** 直角折线路径（圆角过渡），midX 可指定中间竖线位置用于错开重合连线 */
const orthogonalPath = (x1: number, y1: number, x2: number, y2: number, midXOverride?: number) => {
  if (Math.abs(y2 - y1) < 1 && midXOverride == null) {
    return `M ${x1} ${y1} H ${x2}`
  }
  const midX = midXOverride ?? x1 + (x2 - x1) / 2
  const dirX = x2 >= x1 ? 1 : -1
  const dirY = y2 >= y1 ? 1 : -1
  const r = Math.max(Math.min(8, Math.abs(midX - x1), Math.abs(midX - x2), Math.abs(y2 - y1) / 2), 0)
  return [
    `M ${x1} ${y1}`,
    `H ${midX - dirX * r}`,
    `Q ${midX} ${y1} ${midX} ${y1 + dirY * r}`,
    `V ${y2 - dirY * r}`,
    `Q ${midX} ${y2} ${midX + dirX * r} ${y2}`,
    `H ${x2}`
  ].join(' ')
}

/** 表在画布坐标系中的水平中心，用于判断连线应从左侧还是右侧引出 */
const tableCenterX = (tableId: string) => {
  if (!containerRef.value) return null
  const el = containerRef.value.querySelector<HTMLElement>(`[data-table-node="${tableId}"]`)
  if (!el) return null
  const rect = el.getBoundingClientRect()
  const containerRect = containerRef.value.getBoundingClientRect()
  return (rect.left + rect.width / 2 - containerRect.left - pan.x) / zoom.value
}

const relationPaths = computed(() => {
  // 依赖渲染刻度，保证拖动/缩放/平移后重新计算连线坐标
  renderTick.value
  zoom.value
  pan.value
  // 走线规则：目标表在当前表右侧时「右出左入」，目标表在左侧时「左出右入」，
  // 让连线走两表之间的空隙，避免横穿表内容
  const drafts: any[] = []
  relations.value.forEach((rel) => {
    const fromCenter = tableCenterX(rel.fromTable)
    const toCenter = tableCenterX(rel.toTable)
    const forward = fromCenter == null || toCenter == null || toCenter >= fromCenter
    const fromSide = forward ? 'right' : 'left'
    const toSide = forward ? 'left' : 'right'
    const from = dotCenter(rel.fromTable, rel.fromCol, fromSide)
    const to = dotCenter(rel.toTable, rel.toCol, toSide)
    if (!from || !to) return
    const [fromCard, toCard] = relationCardinality(rel.mapping)
    const badgeGap = 12
    drafts.push({
      id: rel.id,
      pair: [rel.fromTable, rel.toTable].sort().join('|'),
      from,
      to,
      baseMidX: from.x + (to.x - from.x) / 2,
      fromBadge: {
        x: from.x + (fromSide === 'right' ? badgeGap : -badgeGap),
        y: from.y,
        text: fromCard
      },
      toBadge: {
        x: to.x + (toSide === 'right' ? badgeGap : -badgeGap),
        y: to.y,
        text: toCard
      }
    })
  })

  // 同一对表之间的多条连线，按序号错开中间竖线，避免线体重合
  const pairTotal = new Map<string, number>()
  drafts.forEach((item) => {
    pairTotal.set(item.pair, (pairTotal.get(item.pair) || 0) + 1)
  })
  const pairIndex = new Map<string, number>()
  return drafts.map((item) => {
    const total = pairTotal.get(item.pair) || 1
    const index = pairIndex.get(item.pair) || 0
    pairIndex.set(item.pair, index + 1)
    const offset = total > 1 ? (index - (total - 1) / 2) * 14 : 0
    const minX = Math.min(item.from.x, item.to.x) + 10
    const maxX = Math.max(item.from.x, item.to.x) - 10
    let midX = item.baseMidX + offset
    midX = maxX > minX ? Math.min(Math.max(midX, minX), maxX) : item.baseMidX
    return {
      id: item.id,
      path: orthogonalPath(item.from.x, item.from.y, item.to.x, item.to.y, midX),
      selected: selectedRelId.value === item.id,
      fromBadge: item.fromBadge,
      toBadge: item.toBadge
    }
  })
})

const connectingLine = computed(() => {
  if (!connecting.value) return null
  return {
    x1: connecting.value.startX,
    y1: connecting.value.startY,
    x2: connecting.value.mouseX,
    y2: connecting.value.mouseY
  }
})

const dotCenter = (tableId: string, colId: string, side: 'left' | 'right' = 'left') => {
  if (!containerRef.value) return null
  const selector =
    side === 'right' ? `[data-dot="${tableId}:${colId}:r"]` : `[data-dot="${tableId}:${colId}"]`
  const dot = containerRef.value.querySelector<HTMLElement>(selector) as HTMLElement | null
  if (!dot) return null
  const rect = dot.getBoundingClientRect()
  const containerRect = containerRef.value.getBoundingClientRect()
  return {
    x: (rect.left + rect.width / 2 - containerRect.left - pan.x) / zoom.value,
    y: (rect.top + rect.height / 2 - containerRect.top - pan.y) / zoom.value
  }
}

const canvasPoint = (clientX: number, clientY: number) => {
  const rect = containerRef.value!.getBoundingClientRect()
  return {
    x: (clientX - rect.left - pan.x) / zoom.value,
    y: (clientY - rect.top - pan.y) / zoom.value
  }
}

const snapshot = (): Snapshot => ({ tables: deepClone(tables.value), relations: deepClone(relations.value) })

const pushHistory = () => {
  undoStack.value.push(snapshot())
  if (undoStack.value.length > 60) undoStack.value.shift()
  redoStack.value = []
}

const applySnapshot = (state: Snapshot) => {
  tables.value = deepClone(state.tables)
  relations.value = deepClone(state.relations)
  selectedRelId.value = ''
}

const handleUndo = () => {
  const state = undoStack.value.pop()
  if (!state) return
  redoStack.value.push(snapshot())
  applySnapshot(state)
  nextTick(() => renderTick.value++)
}

const handleRedo = () => {
  const state = redoStack.value.pop()
  if (!state) return
  undoStack.value.push(snapshot())
  applySnapshot(state)
  nextTick(() => renderTick.value++)
}

const typeLabel = (col: DesignColumn) => {
  const type = (col.type || '').toLowerCase()
  if (['varchar', 'char'].includes(type)) return `${type}(${col.length || (type === 'char' ? 1 : 255)})`
  if (['decimal', 'numeric'].includes(type)) return `decimal(${col.length || 18},${col.scale || 0})`
  return type || '未设置'
}

const relationCount = (tableId: string) =>
  relations.value.filter((r) => r.fromTable === tableId || r.toTable === tableId).length

const resetDesign = () => {
  tables.value = []
  relations.value = []
  undoStack.value = []
  redoStack.value = []
  selectedTableId.value = ''
  selectedRelId.value = ''
  hoveredTableId.value = ''
  searchKeyword.value = ''
  categoryId.value = '00'
  erImage.value = ''
  zoom.value = 0.8
  pan.x = 40
  pan.y = 30
  contextMenu.value = null
}

const loadConnections = async () => {
  try {
    const res: any = await selectConfigConnect()
    const list = Array.isArray(res) ? res : res?.data || []
    // DbConfig.selectConfigConnect 走 QueryDataForList，达梦返回列名为大写，统一转小写
    connections.value = list
      .map((item: any) => {
        const normalized: any = {}
        Object.keys(item || {}).forEach((key) => {
          normalized[key.toLowerCase()] = item[key]
        })
        return normalized
      })
      .filter((item: any) => item.connect_id && item.connect_name)
    if (connections.value.length) {
      const exists = connections.value.some(
        (item: any) => String(item.connect_id) === String(targetConnectId.value)
      )
      if (!exists) {
        targetConnectId.value = String(connections.value[0].connect_id)
      }
    } else {
      targetConnectId.value = ''
    }
  } catch {
    connections.value = []
    targetConnectId.value = ''
  }
}

const ensureCategory = () => {
  const real = categoryOptions.value.filter((item: any) => String(item.id) !== '00')
  if (real.length && !real.some((item: any) => String(item.id) === String(categoryId.value))) {
    categoryId.value = String(real[0].id)
  }
}

/** 解析打开画布时应默认选中的资料集分类：优先 id，其次名称兜底 */
const resolveDefaultCategory = () => {
  const presetId = props.defaultCategoryId == null ? '' : String(props.defaultCategoryId).trim()
  if (presetId && presetId !== 'C' && presetId !== '00'
    && categoryOptions.value.some((item: any) => String(item.id) === presetId)) {
    return presetId
  }
  const presetName = String(props.defaultCategoryName || '').trim()
  if (presetName) {
    const hit = categoryOptions.value.find((item: any) => String(item.text || '') === presetName)
    if (hit) return String(hit.id)
  }
  return ''
}

watch(visible, async (value) => {
  if (value) {
    suppressCategoryWatch = true
    resetDesign()
    // 优先带入页面左侧当前选中的资料集分类
    const presetCategory = resolveDefaultCategory()
    if (presetCategory) {
      categoryId.value = presetCategory
    }
    ensureCategory()
    loadConnections()
    // 打开画布时按当前分类加载暂存（表、关系、E-R 图）
    await loadDraftForCategory(categoryId.value, true)
    nextTick(() => {
      suppressCategoryWatch = false
    })
  } else {
    suppressCategoryWatch = false
    contextMenu.value = null
    editorVisible.value = false
    exportVisible.value = false
    sqlImportVisible.value = false
    versionVisible.value = false
    erDialogVisible.value = false
  }
})

// ---------------- 数据表操作 ----------------
const addTable = () => {
  const used = new Set(tables.value.map((t) => t.code.toLowerCase()))
  let no = tables.value.length + 1
  while (used.has(`table_${no}`)) no++
  pushHistory()
  const table: DesignTable = {
    id: uid(),
    code: `table_${no}`,
    name: `数据表${no}`,
    comment: '',
    position: { x: 80 + (tables.value.length % 3) * 400, y: 80 + Math.floor(tables.value.length / 3) * 340 },
    columns: [
      {
        id: uid(),
        name: 'id',
        nameCn: '主键',
        type: 'varchar',
        length: '32',
        scale: '',
        isPk: true,
        notNull: true,
        comment: ''
      }
    ]
  }
  tables.value.push(table)
  selectedTableId.value = table.id
  nextTick(() => {
    openEditor(table)
    renderTick.value++
  })
}

const removeTable = (table: DesignTable) => {
  ElMessageBox.confirm(`确定删除数据表「${table.name || table.code}」吗？`, '提示', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(() => {
      pushHistory()
      tables.value = tables.value.filter((t) => t.id !== table.id)
      relations.value = relations.value.filter((r) => r.fromTable !== table.id && r.toTable !== table.id)
      if (selectedTableId.value === table.id) selectedTableId.value = ''
      renderTick.value++
    })
    .catch(() => {})
}

const copyTable = (table?: DesignTable) => {
  const target = table || tables.value.find((t) => t.id === (hoveredTableId.value || selectedTableId.value))
  if (!target) return
  clipboard.value = deepClone(target)
  ElMessage.info(`已复制数据表：${target.name || target.code}（Ctrl+V 粘贴）`)
}

const pasteTable = () => {
  if (!clipboard.value) return
  pushHistory()
  const used = new Set(tables.value.map((t) => t.code.toLowerCase()))
  let code = `${clipboard.value.code}_copy`
  let no = 2
  while (used.has(code.toLowerCase())) code = `${clipboard.value.code}_copy${no++}`
  const table: DesignTable = deepClone(clipboard.value)
  table.id = uid()
  table.code = code
  table.name = `${clipboard.value.name || clipboard.value.code}_副本`
  table.position = { x: clipboard.value.position.x + 40, y: clipboard.value.position.y + 40 }
  table.columns = table.columns.map((col) => ({ ...col, id: uid() }))
  tables.value.push(table)
  selectedTableId.value = table.id
  clipboard.value = deepClone(table)
  nextTick(() => (renderTick.value++))
}

const togglePk = (table: DesignTable, col: DesignColumn) => {
  pushHistory()
  col.isPk = !col.isPk
  if (col.isPk) col.notNull = true
}

const removeColumn = (table: DesignTable, col: DesignColumn) => {
  pushHistory()
  table.columns = table.columns.filter((c) => c.id !== col.id)
  relations.value = relations.value.filter((r) => r.fromCol !== col.id && r.toCol !== col.id)
  renderTick.value++
}

// ---------------- 关系连线 ----------------
const startConnect = (table: DesignTable, col: DesignColumn, event: MouseEvent) => {
  event.stopPropagation()
  const point = canvasPoint(event.clientX, event.clientY)
  connecting.value = {
    tableId: table.id,
    colId: col.id,
    startX: point.x,
    startY: point.y,
    mouseX: point.x,
    mouseY: point.y
  }
}

const completeConnect = (table: DesignTable, col: DesignColumn) => {
  const from = connecting.value
  if (!from) return
  if (from.tableId === table.id) {
    connecting.value = null
    return
  }
  const duplicated = relations.value.some(
    (r) =>
      r.fromTable === from.tableId &&
      r.fromCol === from.colId &&
      r.toTable === table.id &&
      r.toCol === col.id
  )
  if (!duplicated) {
    pushHistory()
    relations.value.push({
      id: uid(),
      fromTable: from.tableId,
      fromCol: from.colId,
      toTable: table.id,
      toCol: col.id,
      mapping: '一对一'
    })
    ElMessage.success('已建立表关系')
  }
  connecting.value = null
  renderTick.value++
}

const deleteRelation = (relationId: string) => {
  pushHistory()
  relations.value = relations.value.filter((r) => r.id !== relationId)
  if (selectedRelId.value === relationId) selectedRelId.value = ''
  renderTick.value++
}

const deleteSelectedRelation = () => {
  if (selectedRelId.value) deleteRelation(selectedRelId.value)
}

/** 当前选中连线的两端信息（右侧关系属性面板使用） */
const selectedRelationInfo = computed(() => {
  if (!selectedRelId.value) return null
  const relation = relations.value.find((r) => r.id === selectedRelId.value)
  if (!relation) return null
  const fromTable = tables.value.find((t) => t.id === relation.fromTable)
  const toTable = tables.value.find((t) => t.id === relation.toTable)
  const fromCol = fromTable?.columns.find((c) => c.id === relation.fromCol)
  const toCol = toTable?.columns.find((c) => c.id === relation.toCol)
  return {
    relation,
    fromLabel: fromTable && fromCol ? `${fromTable.code}.${fromCol.name}` : '未匹配',
    toLabel: toTable && toCol ? `${toTable.code}.${toCol.name}` : '未匹配'
  }
})

/** 关系映射修改后静默保存暂存，确保重新打开画布后仍然生效 */
const autoSaveDraftForMapping = () => {
  if (!visible.value || !categoryId.value || !tables.value.length) return
  persistDraft().catch(() => {
    // 自动暂存失败时保留内存修改，用户仍可手动点击暂存
  })
}

/** 关系映射下拉：修改后写入选中关系，并纳入撤销/重做 */
const relationMapping = computed({
  get: () => selectedRelationInfo.value?.relation.mapping || '一对一',
  set: (value: string) => {
    const relation = selectedRelationInfo.value?.relation
    if (!relation || (relation.mapping || '一对一') === value) return
    pushHistory()
    relation.mapping = value
    renderTick.value++
    autoSaveDraftForMapping()
  }
})

// ---------------- 视口操作 ----------------
const handleWheel = (event: WheelEvent) => {
  event.preventDefault()
  if (!containerRef.value) return
  const rect = containerRef.value.getBoundingClientRect()
  const mouseX = event.clientX - rect.left
  const mouseY = event.clientY - rect.top
  const factor = event.deltaY > 0 ? 0.9 : 1.1
  const nextZoom = clamp(zoom.value * factor, MIN_ZOOM, MAX_ZOOM)
  pan.x = mouseX - ((mouseX - pan.x) * nextZoom) / zoom.value
  pan.y = mouseY - ((mouseY - pan.y) * nextZoom) / zoom.value
  zoom.value = nextZoom
  renderTick.value++
}

const zoomIn = () => {
  zoom.value = clamp(zoom.value * 1.2, MIN_ZOOM, MAX_ZOOM)
  renderTick.value++
}
const zoomOut = () => {
  zoom.value = clamp(zoom.value / 1.2, MIN_ZOOM, MAX_ZOOM)
  renderTick.value++
}
const resetZoom = () => {
  zoom.value = 1
  pan.x = 40
  pan.y = 30
  renderTick.value++
}

const tableRect = (table: DesignTable) => {
  const node = containerRef.value?.querySelector<HTMLElement>(`[data-table-node="${table.id}"]`)
  if (!node) return { x: table.position.x, y: table.position.y, width: 320, height: 120 }
  const rect = node.getBoundingClientRect()
  return {
    x: table.position.x,
    y: table.position.y,
    width: rect.width / zoom.value,
    height: rect.height / zoom.value
  }
}

const fitView = () => {
  if (!containerRef.value || !tables.value.length) return
  const containerRect = containerRef.value.getBoundingClientRect()
  const padding = 60
  let minX = Infinity
  let minY = Infinity
  let maxX = -Infinity
  let maxY = -Infinity
  tables.value.forEach((table) => {
    const rect = tableRect(table)
    minX = Math.min(minX, rect.x)
    minY = Math.min(minY, rect.y)
    maxX = Math.max(maxX, rect.x + rect.width)
    maxY = Math.max(maxY, rect.y + rect.height)
  })
  const width = Math.max(maxX - minX, 1)
  const height = Math.max(maxY - minY, 1)
  const nextZoom = clamp(
    Math.min((containerRect.width - padding * 2) / width, (containerRect.height - padding * 2) / height),
    MIN_ZOOM,
    0.8
  )
  zoom.value = nextZoom
  pan.x = containerRect.width / 2 - (minX + width / 2) * nextZoom
  pan.y = containerRect.height / 2 - (minY + height / 2) * nextZoom
  renderTick.value++
}

/** 画布打开/载入数据时固定按 80% 缩放展示，并居中已有内容（不按内容自适应缩放） */
const openDefaultView = () => {
  if (!containerRef.value) return
  const defaultZoom = 0.8
  const containerRect = containerRef.value.getBoundingClientRect()
  zoom.value = defaultZoom
  if (tables.value.length) {
    let minX = Infinity
    let minY = Infinity
    let maxX = -Infinity
    let maxY = -Infinity
    tables.value.forEach((table) => {
      const rect = tableRect(table)
      minX = Math.min(minX, rect.x)
      minY = Math.min(minY, rect.y)
      maxX = Math.max(maxX, rect.x + rect.width)
      maxY = Math.max(maxY, rect.y + rect.height)
    })
    pan.x = containerRect.width / 2 - ((minX + maxX) / 2) * defaultZoom
    pan.y = containerRect.height / 2 - ((minY + maxY) / 2) * defaultZoom
  }
  renderTick.value++
}

const focusTable = (table: DesignTable) => {
  selectedTableId.value = table.id
  if (!containerRef.value) return
  const containerRect = containerRef.value.getBoundingClientRect()
  const rect = tableRect(table)
  pan.x = containerRect.width / 2 - (rect.x + rect.width / 2) * zoom.value
  pan.y = containerRect.height / 2 - (rect.y + rect.height / 2) * zoom.value
  renderTick.value++
}

const autoLayout = () => {
  if (!tables.value.length) return
  pushHistory()
  const levelMap = new Map<string, number>()
  const indegree = new Map<string, number>()
  tables.value.forEach((t) => indegree.set(t.id, 0))
  relations.value.forEach((r) => {
    if (indegree.has(r.toTable)) indegree.set(r.toTable, (indegree.get(r.toTable) || 0) + 1)
  })
  const queue = tables.value.filter((t) => (indegree.get(t.id) || 0) === 0).map((t) => t.id)
  if (!queue.length && tables.value.length) queue.push(tables.value[0].id)
  queue.forEach((id) => levelMap.set(id, 0))
  const visited = new Set<string>(queue)
  let cursor = 0
  while (cursor < queue.length) {
    const current = queue[cursor++]
    const currentLevel = levelMap.get(current) || 0
    relations.value
      .filter((r) => r.fromTable === current)
      .forEach((r) => {
        if (visited.has(r.toTable)) return
        visited.add(r.toTable)
        levelMap.set(r.toTable, currentLevel + 1)
        queue.push(r.toTable)
      })
  }
  let maxLevel = 0
  levelMap.forEach((level) => (maxLevel = Math.max(maxLevel, level)))
  tables.value.forEach((t) => {
    if (!levelMap.has(t.id)) levelMap.set(t.id, ++maxLevel)
  })
  const rowMap = new Map<number, number>()
  tables.value.forEach((t) => {
    const level = levelMap.get(t.id) || 0
    const row = rowMap.get(level) || 0
    rowMap.set(level, row + 1)
    t.position = { x: 80 + level * 400, y: 80 + row * 340 }
  })
  nextTick(() => {
    renderTick.value++
    fitView()
  })
}

// ---------------- 鼠标交互 ----------------
const handleCanvasMouseDown = (event: MouseEvent) => {
  if (event.button === 2) return
  contextMenu.value = null
  const target = event.target as HTMLElement
  const onBackground =
    target === containerRef.value ||
    target.classList.contains('bt-canvas__content') ||
    target.tagName.toLowerCase() === 'svg'
  if (onBackground) {
    event.preventDefault()
    selectedRelId.value = ''
    selectedTableId.value = ''
    isPanning.value = true
    panStart.x = event.clientX - pan.x
    panStart.y = event.clientY - pan.y
  }
}

const startTableDrag = (table: DesignTable, event: MouseEvent) => {
  if (event.button !== 0) return
  const target = event.target as HTMLElement
  if (target.closest('.bt-node__action') || target.closest('.bt-dot')) return
  event.stopPropagation()
  contextMenu.value = null
  selectedTableId.value = table.id
  const point = canvasPoint(event.clientX, event.clientY)
  dragState = {
    type: 'table',
    id: table.id,
    offsetX: point.x - table.position.x,
    offsetY: point.y - table.position.y,
    moved: false,
    snapshot: snapshot()
  }
}

const handleWindowMouseMove = (event: MouseEvent) => {
  if (isPanning.value) {
    pan.x = event.clientX - panStart.x
    pan.y = event.clientY - panStart.y
    renderTick.value++
    return
  }
  if (dragState) {
    const point = canvasPoint(event.clientX, event.clientY)
    const table = tables.value.find((t) => t.id === dragState!.id)
    if (!table) return
    if (!dragState.moved) {
      dragState.moved = true
      undoStack.value.push(dragState.snapshot)
      if (undoStack.value.length > 60) undoStack.value.shift()
      redoStack.value = []
    }
    table.position = {
      x: Math.round((point.x - dragState.offsetX) / SNAP_SIZE) * SNAP_SIZE,
      y: Math.round((point.y - dragState.offsetY) / SNAP_SIZE) * SNAP_SIZE
    }
    renderTick.value++
    return
  }
  if (connecting.value) {
    const point = canvasPoint(event.clientX, event.clientY)
    connecting.value.mouseX = point.x
    connecting.value.mouseY = point.y
    renderTick.value++
  }
}

const handleWindowMouseUp = () => {
  isPanning.value = false
  dragState = null
  connecting.value = null
}

const handleCanvasContextMenu = (event: MouseEvent) => {
  event.preventDefault()
  const target = event.target as HTMLElement
  const rect = containerRef.value!.getBoundingClientRect()
  const x = event.clientX - rect.left
  const y = event.clientY - rect.top
  const tableNode = target.closest('[data-table-node]') as HTMLElement | null

  if (tableNode) {
    const tableId = tableNode.dataset.tableNode!
    const table = tables.value.find((t) => t.id === tableId)
    if (!table) return
    contextMenu.value = {
      x,
      y,
      items: [
        { label: '编辑表结构', action: () => openEditor(table) },
        { label: '复制表', action: () => copyTable(table) },
        { label: '导出该表 SQL', action: () => openTableSql(table) },
        { label: '删除表', danger: true, action: () => removeTable(table) }
      ]
    }
    return
  }

  contextMenu.value = {
    x,
    y,
    items: [
      { label: '新建表', action: addTable },
      { label: '粘贴表', action: pasteTable },
      { label: '适应画布', action: fitView }
    ]
  }
}

// ---------------- 编辑弹窗 ----------------
const openEditor = (table: DesignTable) => {
  editorTableId.value = table.id
  editor.code = table.code
  editor.name = table.name
  editor.comment = table.comment
  editor.columns = deepClone(table.columns)
  editorVisible.value = true
}

const addEditorColumn = () => {
  let no = editor.columns.length + 1
  const used = new Set(editor.columns.map((c) => c.name.toLowerCase()))
  while (used.has(`column_${no}`)) no++
  editor.columns.push({
    id: uid(),
    name: `column_${no}`,
    nameCn: '',
    type: 'varchar',
    length: '255',
    scale: '',
    isPk: false,
    notNull: false,
    comment: ''
  })
}

const removeEditorColumn = (col: DesignColumn) => {
  editor.columns = editor.columns.filter((c) => c.id !== col.id)
}

const validateEditor = () => {
  const code = (editor.code || '').trim()
  if (!code) return '请输入表编码'
  if (!/^[a-zA-Z_][a-zA-Z0-9_]{0,63}$/.test(code)) return '表编码只能包含字母、数字、下划线，且不能以数字开头'
  if (tables.value.some((t) => t.id !== editorTableId.value && t.code.toLowerCase() === code.toLowerCase())) {
    return `表编码已存在：${code}`
  }
  if (!(editor.name || '').trim()) return '请输入表名称'
  if (!editor.columns.length) return '至少需要一个字段'
  const names = new Set<string>()
  let hasPk = false
  for (const col of editor.columns) {
    const name = (col.name || '').trim()
    if (!name) return '字段编码不能为空'
    if (!/^[a-zA-Z_][a-zA-Z0-9_]{0,63}$/.test(name)) return `字段编码不合法：${name}`
    if (names.has(name.toLowerCase())) return `字段编码重复：${name}`
    names.add(name.toLowerCase())
    if (!col.type) return `请选择字段类型：${name}`
    if (col.isPk) hasPk = true
  }
  if (!hasPk) return '请至少设置一个主键字段'
  return ''
}

const saveEditor = () => {
  const error = validateEditor()
  if (error) {
    ElMessage.warning(error)
    return
  }
  const table = tables.value.find((t) => t.id === editorTableId.value)
  if (!table) return
  pushHistory()
  table.code = editor.code.trim()
  table.name = editor.name.trim()
  table.comment = (editor.comment || '').trim()
  table.columns = deepClone(editor.columns).map((col) => ({
    ...col,
    name: col.name.trim(),
    nameCn: (col.nameCn || '').trim(),
    comment: (col.comment || '').trim(),
    notNull: col.isPk ? true : col.notNull
  }))
  const columnIds = new Set(table.columns.map((c) => c.id))
  relations.value = relations.value.filter(
    (r) => (r.fromTable !== table.id || columnIds.has(r.fromCol)) && (r.toTable !== table.id || columnIds.has(r.toCol))
  )
  editorVisible.value = false
  renderTick.value++
}

// ---------------- SQL 导出 ----------------
const toSqlType = (col: DesignColumn) => {
  const type = (col.type || '').toLowerCase()
  const len = parseInt(col.length)
  const scale = parseInt(col.scale)
  switch (type) {
    case 'varchar':
      return `VARCHAR(${len > 0 ? Math.min(len, 8000) : 255})`
    case 'char':
      return `CHAR(${len > 0 ? Math.min(len, 2000) : 1})`
    case 'int':
    case 'integer':
      return 'INTEGER'
    case 'bigint':
      return 'BIGINT'
    case 'smallint':
      return 'SMALLINT'
    case 'decimal':
    case 'numeric':
      return `DECIMAL(${len > 0 ? Math.min(len, 38) : 18},${scale > 0 ? Math.min(scale, 18) : 0})`
    case 'date':
      return 'DATE'
    case 'datetime':
    case 'timestamp':
      return isMySql.value ? 'DATETIME' : 'TIMESTAMP'
    case 'text':
    case 'clob':
      return isMySql.value || isPostgres.value ? 'TEXT' : 'CLOB'
    case 'boolean':
      if (isPostgres.value) return 'BOOLEAN'
      return isMySql.value ? 'TINYINT(1)' : 'CHAR(1)'
    case 'double':
      return isMySql.value ? 'DOUBLE' : 'DOUBLE PRECISION'
    case 'float':
      return isPostgres.value ? 'REAL' : 'FLOAT'
    default:
      return 'VARCHAR(255)'
  }
}

const escapeSql = (value: string) => (value || '').replace(/'/g, "''")

const tableSql = (table: DesignTable) => {
  const lines: string[] = []
  const quote = (name: string) => (isMySql.value ? `\`${name}\`` : name)
  const columns = table.columns.map((col) => {
    const parts = [`  ${quote(col.name)} ${toSqlType(col)}`]
    if (col.notNull || col.isPk) parts.push('NOT NULL')
    if (isMySql.value && (col.comment || col.nameCn)) {
      parts.push(`COMMENT '${escapeSql(col.comment || col.nameCn)}'`)
    }
    return parts.join(' ')
  })
  const pkColumns = table.columns.filter((c) => c.isPk).map((c) => quote(c.name))
  if (pkColumns.length) {
    columns.push(
      isMySql.value
        ? `  PRIMARY KEY (${pkColumns.join(', ')})`
        : `  CONSTRAINT PK_${table.code} PRIMARY KEY (${pkColumns.join(', ')})`
    )
  }
  lines.push(`CREATE TABLE ${quote(table.code)} (`)
  lines.push(columns.join(',\n'))
  if (isMySql.value) {
    let tail = ') ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
    if (table.name || table.comment) {
      tail += ` COMMENT='${escapeSql(table.name || table.comment)}'`
    }
    lines.push(tail + ';')
    return lines.join('\n')
  }
  lines.push(');')
  if (table.name || table.comment) {
    lines.push(`COMMENT ON TABLE ${table.code} IS '${escapeSql(table.name || table.comment)}';`)
  }
  table.columns.forEach((col) => {
    if (col.comment || col.nameCn) {
      lines.push(`COMMENT ON COLUMN ${table.code}.${col.name} IS '${escapeSql(col.comment || col.nameCn)}';`)
    }
  })
  return lines.join('\n')
}

const openTableSql = (table: DesignTable) => {
  exportSql.value = `-- 数据表：${table.name || table.code}\n${tableSql(table)}`
  exportVisible.value = true
}

const openExport = () => {
  if (!tables.value.length) {
    ElMessage.warning('请先在画布中添加数据表')
    return
  }
  const parts = [
    '-- 数据库画布建表 SQL',
    `-- 目标库：${targetConnectDisplay.value}`,
    `-- 生成时间：${new Date().toLocaleString()}`
  ]
  tables.value.forEach((table) => {
    parts.push('', tableSql(table))
  })
  if (relations.value.length) {
    parts.push('', '-- 表关系设计')
    relations.value.forEach((rel) => {
      const fromTable = tables.value.find((t) => t.id === rel.fromTable)
      const toTable = tables.value.find((t) => t.id === rel.toTable)
      const fromCol = fromTable?.columns.find((c) => c.id === rel.fromCol)
      const toCol = toTable?.columns.find((c) => c.id === rel.toCol)
      if (fromTable && toTable && fromCol && toCol) {
        parts.push(`-- ${fromTable.code}.${fromCol.name} -> ${toTable.code}.${toCol.name}`)
      }
    })
  }
  exportSql.value = parts.join('\n')
  exportVisible.value = true
}

const copySql = async () => {
  try {
    await navigator.clipboard.writeText(exportSql.value)
    ElMessage.success('SQL 已复制到剪贴板')
  } catch {
    ElMessage.warning('复制失败，请手动选择文本复制')
  }
}

// ---------------- SQL 导入 ----------------
const openSqlImport = () => {
  sqlImportText.value = ''
  sqlImportVisible.value = true
}

const triggerSqlFile = () => sqlFileRef.value?.click()

const handleSqlFile = async (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  try {
    sqlImportText.value = await file.text()
    ElMessage.success(`已读取文件：${file.name}`)
  } catch {
    ElMessage.error('读取 SQL 文件失败')
  }
}

const handleSqlImport = () => {
  if (!sqlImportText.value.trim()) {
    ElMessage.warning('请粘贴 SQL 或选择 .sql 文件')
    return
  }
  const { tables: parsed, relations: parsedRelations, warnings } = parseSqlSchema(sqlImportText.value)
  if (!parsed.length) {
    ElMessage.warning('未解析到 CREATE TABLE 语句，请检查 SQL')
    return
  }
  pushHistory()
  if (sqlImportMode.value === 'replace') {
    tables.value = []
    relations.value = []
  }
  const existingCodes = new Set(tables.value.map((t) => t.code.toLowerCase()))
  const baseX = tables.value.length
    ? Math.max(...tables.value.map((t) => t.position.x + 320)) + 80
    : 80
  let added = 0
  let skipped = 0
  let index = 0
  parsed.forEach((item) => {
    if (existingCodes.has(item.code.toLowerCase())) {
      skipped++
      return
    }
    tables.value.push({
      id: uid(),
      code: item.code,
      name: item.name || item.code,
      comment: item.comment || '',
      position: { x: baseX + (index % 2) * 400, y: 80 + Math.floor(index / 2) * 340 },
      columns: item.columns.map((col) => ({ id: uid(), ...col }))
    })
    existingCodes.add(item.code.toLowerCase())
    index++
    added++
  })

  // 外键自动生成画布字段连线（被引用表 → 外键表）
  const tableByCode = new Map(tables.value.map((t) => [t.code.toLowerCase(), t]))
  const relationKey = (rel: DesignRelation) => {
    const fromTable = tables.value.find((t) => t.id === rel.fromTable)
    const toTable = tables.value.find((t) => t.id === rel.toTable)
    const fromCol = fromTable?.columns.find((c) => c.id === rel.fromCol)
    const toCol = toTable?.columns.find((c) => c.id === rel.toCol)
    return `${fromTable?.code}.${fromCol?.name}->${toTable?.code}.${toCol?.name}`.toLowerCase()
  }
  const existingRelations = new Set(relations.value.map(relationKey))
  let relationAdded = 0
  parsedRelations.forEach((rel) => {
    const parent = tableByCode.get(rel.fromTable.toLowerCase())
    const child = tableByCode.get(rel.toTable.toLowerCase())
    const parentColumn = parent?.columns.find(
      (col) => col.name.toLowerCase() === rel.fromField.toLowerCase()
    )
    const childColumn = child?.columns.find(
      (col) => col.name.toLowerCase() === rel.toField.toLowerCase()
    )
    if (!parent || !child || !parentColumn || !childColumn) return
    const key = `${parent.code}.${parentColumn.name}->${child.code}.${childColumn.name}`.toLowerCase()
    if (existingRelations.has(key)) return
    existingRelations.add(key)
    relations.value.push({
      id: uid(),
      fromTable: parent.id,
      fromCol: parentColumn.id,
      toTable: child.id,
      toCol: childColumn.id,
      mapping: '一对一'
    })
    relationAdded++
  })

  sqlImportVisible.value = false
  nextTick(() => {
    renderTick.value++
    fitView()
  })
  if (added) {
    ElMessage.success(
      `已导入 ${added} 张数据表${relationAdded ? `、${relationAdded} 条字段关系` : ''}` +
        `${skipped ? `，跳过 ${skipped} 张同名表` : ''}`
    )
  } else {
    ElMessage.warning(`没有导入新表${skipped ? `，${skipped} 张表已存在` : ''}`)
  }
  if (warnings.length) console.warn('SQL 导入提示：', warnings)
}

// ---------------- 版本历史 ----------------
const serializeDesign = () => ({
  target_connect_id: targetConnectId.value,
  category_id: categoryId.value,
  tables: tables.value.map((table) => ({
    code: table.code,
    name: table.name,
    comment: table.comment,
    position: { ...table.position },
    columns: table.columns.map((col) => ({
      name: col.name,
      nameCn: col.nameCn,
      type: col.type,
      length: col.length,
      scale: col.scale,
      isPk: col.isPk,
      notNull: col.notNull,
      comment: col.comment
    }))
  })),
  relations: relations.value
    .map((rel) => {
      const fromTable = tables.value.find((t) => t.id === rel.fromTable)
      const toTable = tables.value.find((t) => t.id === rel.toTable)
      const fromCol = fromTable?.columns.find((c) => c.id === rel.fromCol)
      const toCol = toTable?.columns.find((c) => c.id === rel.toCol)
      if (!fromTable || !toTable || !fromCol || !toCol) return null
      return {
        fromTable: fromTable.code,
        fromField: fromCol.name,
        toTable: toTable.code,
        toField: toCol.name,
        mapping: rel.mapping || '一对一'
      }
    })
    .filter(Boolean)
})

const applyDesign = (schema: any) => {
  const nextTables: DesignTable[] = (schema?.tables || []).map((table: any) => ({
    id: uid(),
    code: table.code,
    name: table.name || table.code,
    comment: table.comment || '',
    position: {
      x: Number(table.position?.x) || 80,
      y: Number(table.position?.y) || 80
    },
    columns: (table.columns || []).map((col: any) => ({
      id: uid(),
      name: col.name,
      nameCn: col.nameCn || '',
      type: col.type || 'varchar',
      length: col.length || '',
      scale: col.scale || '',
      isPk: !!col.isPk,
      notNull: !!col.notNull,
      comment: col.comment || ''
    }))
  }))
  const tableMap = new Map(nextTables.map((table) => [table.code.toLowerCase(), table]))
  const nextRelations: DesignRelation[] = []
  ;(schema?.relations || []).forEach((relation: any) => {
    const fromTable = tableMap.get(String(relation.fromTable || '').toLowerCase())
    const toTable = tableMap.get(String(relation.toTable || '').toLowerCase())
    const fromCol = fromTable?.columns.find(
      (col) => col.name.toLowerCase() === String(relation.fromField || '').toLowerCase()
    )
    const toCol = toTable?.columns.find(
      (col) => col.name.toLowerCase() === String(relation.toField || '').toLowerCase()
    )
    if (fromTable && toTable && fromCol && toCol) {
      nextRelations.push({
        id: uid(),
        fromTable: fromTable.id,
        fromCol: fromCol.id,
        toTable: toTable.id,
        toCol: toCol.id,
        mapping: relation.mapping || '一对一'
      })
    }
  })
  tables.value = nextTables
  relations.value = nextRelations
  if (schema?.target_connect_id) targetConnectId.value = String(schema.target_connect_id)
  if (schema?.category_id) categoryId.value = String(schema.category_id)
}

const loadVersions = async () => {
  versionLoading.value = true
  try {
    const res: any = await queryDesignVersions()
    const data = res?.data ?? res
    versions.value = Array.isArray(data) ? data : []
  } catch (error: any) {
    versions.value = []
    ElMessage.error(error?.message || '加载版本历史失败')
  } finally {
    versionLoading.value = false
  }
}

const openVersionHistory = () => {
  versionVisible.value = true
  versionDescription.value = ''
  versionEditingId.value = ''
  loadVersions()
}

const saveCurrentVersion = async (description = '', silent = false) => {
  if (!tables.value.length) {
    if (!silent) ElMessage.warning('画布为空，无法保存版本')
    return false
  }
  versionSaving.value = true
  try {
    await saveDesignVersion({
      schema_json: JSON.stringify(serializeDesign()),
      table_count: tables.value.length,
      description,
      publisher: 'admin'
    })
    if (!silent) {
      ElMessage.success('版本已保存')
      versionDescription.value = ''
      await loadVersions()
    }
    return true
  } catch (error: any) {
    if (!silent) ElMessage.error(error?.message || '保存版本失败')
    return false
  } finally {
    versionSaving.value = false
  }
}

const restoreVersion = async (version: any) => {
  try {
    await ElMessageBox.confirm('将此版本载入画布？可以撤销恢复操作。', '回退版本', {
      confirmButtonText: '回退',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const res: any = await getDesignVersion(version.version_id)
    const data = res?.data ?? res
    if (!data?.schema_json) throw new Error('版本数据为空')
    const schema = JSON.parse(data.schema_json)
    pushHistory()
    applyDesign(schema)
    renderTick.value++
    nextTick(() => fitView())
    versionVisible.value = false
    ElMessage.success('已回退到该版本')
  } catch (error: any) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(error?.message || '回退失败')
  }
}

const startVersionEdit = (version: any) => {
  versionEditingId.value = version.version_id
  versionEditValue.value = version.description || ''
}

const cancelVersionEdit = () => {
  versionEditingId.value = ''
  versionEditValue.value = ''
}

const saveVersionDescription = async (version: any) => {
  try {
    await updateDesignVersionDescription({
      version_id: version.version_id,
      description: versionEditValue.value
    })
    version.description = versionEditValue.value
    versionEditingId.value = ''
    ElMessage.success('备注已更新')
  } catch (error: any) {
    ElMessage.error(error?.message || '更新备注失败')
  }
}

// ---------------- 按分类暂存 + E-R 图 ----------------
const formatCategoryName = (id: string) => {
  const item = categoryOptions.value.find((c: any) => String(c.id) === String(id))
  return item?.text || '未分类'
}

/** 把分类下已登记的资料集转换为画布表 */
const buildTablesFromExisting = (rows: any[]): DesignTable[] =>
  (rows || [])
    .map((row, index) => ({
      id: uid(),
      code: String(row.code || '').toUpperCase(),
      name: row.name || row.code || '',
      comment: row.comment || '',
      position: { x: 60 + (index % 2) * 360, y: 40 + Math.floor(index / 2) * 280 },
      columns: (row.fields || []).map((field: any) => ({
        id: uid(),
        name: String(field.name || ''),
        nameCn: field.nameCn || field.comment || field.name || '',
        type: field.type || 'varchar',
        length: field.length == null ? '' : String(field.length),
        scale: field.scale == null ? '' : String(field.scale),
        isPk: !!field.pk,
        notNull: !!field.notNull,
        comment: field.comment || ''
      }))
    }))
    .filter((table) => table.code && table.columns.length)

/** 把分类下已有资料集补充进画布（画布上已存在的同编码表不重复添加） */
const loadExistingCategoryTables = async (id: string, silent = false) => {
  try {
    const res: any = await getExistingCategoryTables(id)
    const rows = Array.isArray(res) ? res : res?.data || []
    const built = buildTablesFromExisting(rows)
    if (!built.length) return false
    const codes = new Set(tables.value.map((table) => table.code.toUpperCase()))
    const missing = built.filter((table) => !codes.has(table.code))
    if (!missing.length) return false
    const start = tables.value.length
    missing.forEach((table, index) => {
      const seq = start + index
      table.position = { x: 60 + (seq % 2) * 360, y: 40 + Math.floor(seq / 2) * 280 }
    })
    tables.value = [...tables.value, ...missing]
    const connectId = rows.find((row: any) => row.target_connect_id)?.target_connect_id
    if (connectId && connections.value.some((item: any) => String(item.connect_id) === String(connectId))) {
      targetConnectId.value = String(connectId)
    }
    if (!silent) ElMessage.success(`已向画布补充 ${missing.length} 张已有表`)
    return true
  } catch {
    return false
  }
}

const loadDraftForCategory = async (id: string, silent = false) => {
  if (!id) return false
  let draftLoaded = false
  try {
    const res: any = await getDesignDraft(id)
    const data = res?.data ?? res
    if (data?.er_image) {
      erImage.value = data.er_image
    }
    if (data?.schema_json) {
      try {
        const schema = JSON.parse(data.schema_json)
        if (schema?.tables?.length) {
          applyDesign(schema)
          // 暂存快照中的分类可能来自旧数据，按本次请求的分类为准，避免被覆盖
          categoryId.value = String(id)
          draftLoaded = true
        }
      } catch {
        // 快照损坏时保留空画布
      }
    }
  } catch {
    // 暂存读取失败时继续尝试加载已有资料集
  }
  // 无论是否有暂存，都把分类下已登记的表补充到画布
  const merged = await loadExistingCategoryTables(id, true)
  const loaded = draftLoaded || merged
  if (loaded) {
    nextTick(() => {
      renderTick.value++
      openDefaultView()
    })
  }
  if (!silent) {
    if (loaded) ElMessage.success(`已加载「${formatCategoryName(id)}」的画布数据`)
    else ElMessage.info(`「${formatCategoryName(id)}」暂无已有表或暂存画布`)
  }
  return loaded
}

const persistDraft = async (erValue?: string) => {
  if (!categoryId.value) throw new Error('请先选择资料集分类')
  const payload: any = {
    category_id: categoryId.value,
    category_name: formatCategoryName(categoryId.value),
    schema_json: JSON.stringify(serializeDesign()),
    table_count: tables.value.length,
    publisher: 'admin'
  }
  if (erValue !== undefined) payload.er_image = erValue
  return saveDesignDraft(payload)
}

const handleDraftSave = async () => {
  if (!categoryId.value) {
    ElMessage.warning('请先选择资料集分类')
    return
  }
  draftSaving.value = true
  try {
    await persistDraft()
    ElMessage.success(`已暂存到「${formatCategoryName(categoryId.value)}」`)
  } catch (error: any) {
    ElMessage.error(error?.message || '暂存失败')
  } finally {
    draftSaving.value = false
  }
}

// 切换资料集分类时加载对应暂存画布
watch(categoryId, async (value, oldValue) => {
  if (!visible.value || suppressCategoryWatch || !oldValue || !value || value === oldValue) return
  try {
    if (tables.value.length) {
      await ElMessageBox.confirm(
        `切换资料集分类将加载「${formatCategoryName(value)}」的暂存画布，当前未暂存的修改会丢失，是否继续？`,
        '切换分类',
        { confirmButtonText: '继续', cancelButtonText: '取消', type: 'warning' }
      )
    }
    // 切换分类先清空上一分类的画布，再加载新分类的暂存与已有表
    tables.value = []
    relations.value = []
    erImage.value = ''
    const loaded = await loadDraftForCategory(value, true)
    if (loaded) {
      ElMessage.success(`已加载「${formatCategoryName(value)}」的暂存画布`)
    } else {
      tables.value = []
      relations.value = []
      erImage.value = ''
      renderTick.value++
      ElMessage.info(`「${formatCategoryName(value)}」暂无暂存画布，已清空画布`)
    }
  } catch {
    suppressCategoryWatch = true
    categoryId.value = oldValue
    nextTick(() => {
      suppressCategoryWatch = false
    })
  }
})

const openErDialog = async () => {
  erDialogVisible.value = true
  if (!erImage.value && categoryId.value) {
    try {
      const res: any = await getDesignDraft(categoryId.value)
      const data = res?.data ?? res
      if (data?.er_image) erImage.value = data.er_image
    } catch {
      // 忽略，按无图状态展示
    }
  }
}

const triggerErUpload = () => erFileRef.value?.click()

const handleErUpload = async (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  if (file.size > 4 * 1024 * 1024) {
    ElMessage.warning('E-R 图不能超过 4MB')
    return
  }
  if (!categoryId.value) {
    ElMessage.warning('请先选择资料集分类')
    return
  }
  erUploading.value = true
  try {
    const dataUrl = await new Promise<string>((resolve, reject) => {
      const reader = new FileReader()
      reader.onload = () => resolve(String(reader.result || ''))
      reader.onerror = () => reject(new Error('读取图片失败'))
      reader.readAsDataURL(file)
    })
    await persistDraft(dataUrl)
    erImage.value = dataUrl
    ElMessage.success('E-R 图已保存')
  } catch (error: any) {
    ElMessage.error(error?.message || 'E-R 图保存失败')
  } finally {
    erUploading.value = false
  }
}

// ---------------- 保存建表 ----------------
const validateAll = () => {
  const errors: string[] = []
  const codes = new Set<string>()
  tables.value.forEach((table) => {
    if (!/^[a-zA-Z_][a-zA-Z0-9_]{0,63}$/.test(table.code)) {
      errors.push(`表编码不合法：${table.code}`)
    }
    if (codes.has(table.code.toLowerCase())) {
      errors.push(`表编码重复：${table.code}`)
    }
    codes.add(table.code.toLowerCase())
    if (!table.columns.length) {
      errors.push(`数据表 ${table.code} 至少需要一个字段`)
      return
    }
    const names = new Set<string>()
    table.columns.forEach((col) => {
      if (!/^[a-zA-Z_][a-zA-Z0-9_]{0,63}$/.test(col.name)) {
        errors.push(`字段编码不合法：${table.code}.${col.name}`)
      }
      if (names.has(col.name.toLowerCase())) {
        errors.push(`字段编码重复：${table.code}.${col.name}`)
      }
      names.add(col.name.toLowerCase())
    })
    if (!table.columns.some((c) => c.isPk)) {
      errors.push(`数据表 ${table.code} 需要设置主键字段`)
    }
  })
  return errors
}

const handleSave = async () => {
  if (!targetConnectId.value) {
    ElMessage.warning('请选择目标库（数据源连接）')
    return
  }
  if (!tables.value.length) {
    ElMessage.warning('请先在画布中添加数据表')
    return
  }
  const errors = validateAll()
  if (errors.length) {
    ElMessageBox.alert(errors.join('；'), '校验未通过', { type: 'warning' })
    return
  }
  // 建表前自动保存画布快照，便于后续回溯
  await saveCurrentVersion(`建表前自动快照（${tables.value.length} 张表）`, true)
  const payload = {
    category_id: categoryId.value || '00',
    target_connect_id: targetConnectId.value,
    publisher: 'admin',
    tables: tables.value.map((table) => ({
      code: table.code,
      name: table.name || table.code,
      comment: table.comment || '',
      fields: table.columns.map((col) => ({
        name: col.name,
        nameCn: col.nameCn || '',
        type: col.type,
        length: col.length || '',
        scale: col.scale || '',
        pk: col.isPk,
        notNull: col.isPk || col.notNull,
        comment: col.comment || ''
      }))
    })),
    relations: relations.value
      .map((rel) => {
        const fromTable = tables.value.find((t) => t.id === rel.fromTable)
        const toTable = tables.value.find((t) => t.id === rel.toTable)
        const fromCol = fromTable?.columns.find((c) => c.id === rel.fromCol)
        const toCol = toTable?.columns.find((c) => c.id === rel.toCol)
        if (!fromTable || !toTable || !fromCol || !toCol) return null
        return {
          fromTable: fromTable.code,
          fromField: fromCol.name,
          toTable: toTable.code,
          toField: toCol.name,
          mapping: rel.mapping || '一对一'
        }
      })
      .filter(Boolean)
  }

  saving.value = true
  try {
    const res: any = await batchCreateTables(payload)
    const result = res?.result ?? res ?? {}
    const success: any[] = result.success || []
    const failure: any[] = result.errors || []
    if (success.length) emit('refresh', result)
    if (failure.length) {
      const text = failure.map((item: any) => `${item.code}：${item.message}`).join('；')
      ElMessageBox.alert(
        `成功 ${success.length} 张，失败 ${failure.length} 张。${text}`,
        '部分数据表建表失败',
        { type: 'warning' }
      ).catch(() => {})
      // 已成功的表从画布移除，避免重复保存
      const successCodes = new Set(success.map((item: any) => String(item.code).toLowerCase()))
      tables.value = tables.value.filter((t) => !successCodes.has(t.code.toLowerCase()))
      relations.value = relations.value.filter((r) => {
        const fromTable = tables.value.find((t) => t.id === r.fromTable)
        const toTable = tables.value.find((t) => t.id === r.toTable)
        return !!fromTable && !!toTable
      })
      nextTick(() => (renderTick.value++))
    } else {
      const overwritten = success.filter((item: any) => item.overwrite).length
      ElMessage.success(
        overwritten
          ? `成功创建 ${success.length} 张数据表（覆盖 ${overwritten} 张），并已登记为资料集`
          : `成功创建 ${success.length} 张数据表，并已登记为资料集`
      )
      visible.value = false
    }
  } catch (error: any) {
    ElMessage.error(error?.message || '批量建表失败')
  } finally {
    saving.value = false
  }
}

// ---------------- 快捷键 ----------------
const handleKeydown = (event: KeyboardEvent) => {
  if (!visible.value || editorVisible.value || exportVisible.value) return
  const target = event.target as HTMLElement
  if (target && target.closest('input, textarea, select, [contenteditable="true"]')) return
  const ctrl = event.ctrlKey || event.metaKey
  if (ctrl && event.key.toLowerCase() === 'z') {
    event.preventDefault()
    event.shiftKey ? handleRedo() : handleUndo()
    return
  }
  if (ctrl && event.key.toLowerCase() === 'y') {
    event.preventDefault()
    handleRedo()
    return
  }
  if (ctrl && event.key.toLowerCase() === 'c') {
    event.preventDefault()
    copyTable()
    return
  }
  if (ctrl && event.key.toLowerCase() === 'v') {
    event.preventDefault()
    pasteTable()
    return
  }
  if (event.key === 'Delete' || event.key === 'Backspace') {
    if (selectedRelId.value) {
      event.preventDefault()
      deleteSelectedRelation()
    }
    return
  }
  if (event.key.toLowerCase() === 'f' && !ctrl) {
    event.preventDefault()
    fitView()
  }
}

const closeContextMenu = () => {
  contextMenu.value = null
}

onMounted(() => {
  window.addEventListener('mousemove', handleWindowMouseMove)
  window.addEventListener('mouseup', handleWindowMouseUp)
  window.addEventListener('keydown', handleKeydown)
  window.addEventListener('click', closeContextMenu)
})

onBeforeUnmount(() => {
  window.removeEventListener('mousemove', handleWindowMouseMove)
  window.removeEventListener('mouseup', handleWindowMouseUp)
  window.removeEventListener('keydown', handleKeydown)
  window.removeEventListener('click', closeContextMenu)
})

/** 打开后按指定资料集分类加载画布（供页面「批量新增」带入左侧选中分类） */
const setCategory = async (id: string | number) => {
  let target = id == null ? '' : String(id).trim()
  if (!target || target === 'C' || target === '00'
    || !categoryOptions.value.some((item: any) => String(item.id) === target)) {
    target = resolveDefaultCategory()
  }
  if (!target) return
  suppressCategoryWatch = true
  categoryId.value = target
  try {
    await loadDraftForCategory(target, true)
  } finally {
    nextTick(() => {
      suppressCategoryWatch = false
    })
  }
}

defineExpose({ setCategory })
</script>

<template>
  <el-dialog
    v-model="visible"
    title="批量新增 - 数据库画布设计"
    width="94%"
    top="4vh"
    append-to-body
    :close-on-click-modal="false"
    @opened="openDefaultView"
  >
    <div class="bt-toolbar">
      <div class="bt-toolbar__left">
        <el-button type="primary" size="small" @click="addTable">
          <el-icon><Plus /></el-icon>
          新建表
        </el-button>
        <el-button size="small" :disabled="!undoStack.length" @click="handleUndo">
          <el-icon><RefreshLeft /></el-icon>
          撤销
        </el-button>
        <el-button size="small" :disabled="!redoStack.length" @click="handleRedo">
          <el-icon><RefreshRight /></el-icon>
          重做
        </el-button>
        <el-button size="small" @click="autoLayout">
          <el-icon><Rank /></el-icon>
          自动布局
        </el-button>
        <el-button size="small" @click="fitView">
          <el-icon><FullScreen /></el-icon>
          适应画布
        </el-button>
        <el-button size="small" @click="openExport">
          <el-icon><Download /></el-icon>
          导出 SQL
        </el-button>
        <el-button size="small" @click="openSqlImport">
          <el-icon><UploadFilled /></el-icon>
          导入 SQL
        </el-button>
        <el-button size="small" @click="openVersionHistory">
          <el-icon><Clock /></el-icon>
          版本历史
        </el-button>
        <el-button size="small" @click="openErDialog">
          <el-icon><Picture /></el-icon>
          查看 E-R 图
        </el-button>
        <el-button size="small" :loading="draftSaving" @click="handleDraftSave">
          <el-icon><FolderChecked /></el-icon>
          暂存
        </el-button>
        <el-button v-if="selectedRelId" type="danger" size="small" plain @click="deleteSelectedRelation">
          <el-icon><Delete /></el-icon>
          删除关系
        </el-button>
      </div>
      <div class="bt-toolbar__right">
        <span class="bt-toolbar__label">目标库</span>
        <el-select
          v-model="targetConnectId"
          size="small"
          style="width: 330px"
          filterable
          clearable
          placeholder="请选择目标库"
          no-data-text="暂无可选数据源，请先在 数据集成 / 数据源管理 / 数据源连接维护 中添加"
        >
          <el-option
            v-for="item in connections"
            :key="item.connect_id"
            :label="connectLabel(item)"
            :value="String(item.connect_id)"
          />
        </el-select>
        <span class="bt-toolbar__label">资料集分类</span>
        <el-tree-select
          v-model="categoryId"
          size="small"
          style="width: 180px"
          :data="categoryOptions"
          :props="{ label: 'text', children: 'children' }"
          node-key="id"
          check-strictly
          :render-after-expand="false"
          placeholder="默认未分类"
        />
      </div>
    </div>

    <div class="bt-body">
      <aside class="bt-sidebar">
        <div class="bt-sidebar__head">
          <span>数据表</span>
          <span class="bt-sidebar__count">{{ tables.length }}</span>
        </div>
        <el-input v-model="searchKeyword" size="small" clearable placeholder="搜索表名 / 编码">
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <div class="bt-sidebar__list">
          <div
            v-for="table in filteredTables"
            :key="table.id"
            class="bt-sidebar__item"
            :class="{ active: selectedTableId === table.id }"
            @click="focusTable(table)"
          >
            <div class="bt-sidebar__name">{{ table.name || table.code }}</div>
            <div class="bt-sidebar__code">{{ table.code }} · {{ table.columns.length }} 字段 · {{ relationCount(table.id) }} 关系</div>
          </div>
          <div v-if="!filteredTables.length" class="bt-sidebar__empty">暂无数据表</div>
        </div>
        <div class="bt-sidebar__hint">
          双击表头编辑字段；拖动字段两侧圆点建立表关系；空白处拖动平移，滚轮缩放；Delete 删除选中关系。
        </div>
      </aside>

      <div
        ref="containerRef"
        class="bt-canvas"
        @mousedown="handleCanvasMouseDown"
        @wheel="handleWheel"
        @contextmenu="handleCanvasContextMenu"
      >
        <div class="bt-canvas__content" :style="contentStyle">
          <svg class="bt-links">
            <g
              v-for="rel in relationPaths"
              :key="rel.id"
              class="bt-link"
              @mousedown.stop
              @click.stop="selectedRelId = rel.id"
            >
              <path :d="rel.path" stroke="transparent" stroke-width="14" fill="none" />
              <path
                :d="rel.path"
                :stroke="rel.selected ? '#f56c6c' : '#98a2b3'"
                :stroke-width="rel.selected ? 2.5 : 2"
                fill="none"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
              <!-- 连线两端的关系基数标记：1 / n -->
              <g pointer-events="none">
                <circle :cx="rel.fromBadge.x" :cy="rel.fromBadge.y" r="9"
                  :fill="rel.selected ? '#f56c6c' : '#8a94a6'" />
                <text :x="rel.fromBadge.x" :y="rel.fromBadge.y" text-anchor="middle"
                  dominant-baseline="central" fill="#ffffff" font-size="10.5" font-weight="600">
                  {{ rel.fromBadge.text }}
                </text>
                <circle :cx="rel.toBadge.x" :cy="rel.toBadge.y" r="9"
                  :fill="rel.selected ? '#f56c6c' : '#8a94a6'" />
                <text :x="rel.toBadge.x" :y="rel.toBadge.y" text-anchor="middle"
                  dominant-baseline="central" fill="#ffffff" font-size="10.5" font-weight="600">
                  {{ rel.toBadge.text }}
                </text>
              </g>
            </g>
            <line
              v-if="connectingLine"
              :x1="connectingLine.x1"
              :y1="connectingLine.y1"
              :x2="connectingLine.x2"
              :y2="connectingLine.y2"
              stroke="#409eff"
              stroke-width="2"
              stroke-dasharray="5,5"
              pointer-events="none"
            />
          </svg>

          <div
            v-for="table in tables"
            :key="table.id"
            :data-table-node="table.id"
            class="bt-node"
            :class="{ selected: selectedTableId === table.id }"
            :style="{ left: table.position.x + 'px', top: table.position.y + 'px' }"
            @mouseenter="hoveredTableId = table.id"
            @mouseleave="hoveredTableId = ''"
          >
            <div class="bt-node__header" @mousedown="startTableDrag(table, $event)" @dblclick="openEditor(table)">
              <div class="bt-node__title">
                <strong>{{ table.code }}</strong>
                <small v-if="table.name">{{ table.name }}</small>
              </div>
              <div class="bt-node__actions">
                <el-icon class="bt-node__action" title="编辑表结构" @mousedown.stop @click.stop="openEditor(table)"><Edit /></el-icon>
                <el-icon class="bt-node__action danger" title="删除表" @mousedown.stop @click.stop="removeTable(table)"><Close /></el-icon>
              </div>
            </div>
            <div class="bt-node__columns">
              <div
                v-for="col in table.columns"
                :key="col.id"
                class="bt-node__column"
                :class="{ 'is-pk': col.isPk }"
                @dblclick.stop="openEditor(table)"
              >
                <span
                  class="bt-dot left"
                  :data-dot="`${table.id}:${col.id}`"
                  title="拖动建立关系"
                  @mousedown.stop="startConnect(table, col, $event)"
                  @mouseup.stop="completeConnect(table, col)"
                />
                <span class="bt-node__key" :title="col.isPk ? '主键（点击取消）' : '点击设为主键'" @click.stop="togglePk(table, col)">
                  <el-icon v-if="col.isPk"><Key /></el-icon>
                  <span v-else class="bt-node__key-placeholder" />
                </span>
                <span class="bt-node__col-name" :title="col.nameCn || col.comment || col.name">{{ col.name }}</span>
                <span class="bt-node__col-type">{{ typeLabel(col) }}</span>
                <el-icon class="bt-node__col-del" title="删除字段" @click.stop="removeColumn(table, col)"><Close /></el-icon>
                <span
                  class="bt-dot right"
                  :data-dot="`${table.id}:${col.id}:r`"
                  title="拖动建立关系"
                  @mousedown.stop="startConnect(table, col, $event)"
                  @mouseup.stop="completeConnect(table, col)"
                />
              </div>
            </div>
            <div class="bt-node__footer">
              <span>{{ table.columns.length }} 个字段</span>
              <span>{{ relationCount(table.id) }} 条关系</span>
            </div>
          </div>
        </div>

        <!-- 选中连线后的关系属性面板 -->
        <div
          v-if="selectedRelationInfo"
          class="bt-rel-panel"
          @mousedown.stop
          @click.stop
          @wheel.stop
        >
          <div class="bt-rel-panel__head">
            <span>关系属性</span>
            <el-icon class="bt-rel-panel__close" title="关闭" @click="selectedRelId = ''"><Close /></el-icon>
          </div>
          <div class="bt-rel-panel__row">
            <span class="bt-rel-panel__label">主键</span>
            <span class="bt-rel-panel__value" :title="selectedRelationInfo.fromLabel">
              {{ selectedRelationInfo.fromLabel }}
            </span>
          </div>
          <div class="bt-rel-panel__row">
            <span class="bt-rel-panel__label">外键</span>
            <span class="bt-rel-panel__value" :title="selectedRelationInfo.toLabel">
              {{ selectedRelationInfo.toLabel }}
            </span>
          </div>
          <div class="bt-rel-panel__row">
            <span class="bt-rel-panel__label">关系映射</span>
            <el-select v-model="relationMapping" size="small" style="width: 100%">
              <el-option label="一对一" value="一对一" />
              <el-option label="一对多" value="一对多" />
              <el-option label="多对一" value="多对一" />
            </el-select>
          </div>
          <el-button
            type="danger"
            plain
            size="small"
            class="bt-rel-panel__delete"
            @click="deleteSelectedRelation"
          >
            <el-icon><Delete /></el-icon>
            删除
          </el-button>
        </div>

        <div class="bt-empty" v-if="!tables.length">
          <p class="bt-empty__title">从第一张表开始设计</p>
          <p class="bt-empty__desc">添加数据表后双击表头编辑字段，拖动字段两侧圆点建立表关系。</p>
          <el-button type="primary" @click="addTable">
            <el-icon><Plus /></el-icon>
            添加第一张表
          </el-button>
        </div>

        <div class="bt-zoombar">
          <el-button circle size="small" title="缩小" @click="zoomOut"><el-icon><ZoomOut /></el-icon></el-button>
          <span class="bt-zoombar__label" title="重置缩放" @click="resetZoom">{{ Math.round(zoom * 100) }}%</span>
          <el-button circle size="small" title="放大" @click="zoomIn"><el-icon><ZoomIn /></el-icon></el-button>
          <el-button circle size="small" title="适应画布（F）" @click="fitView"><el-icon><FullScreen /></el-icon></el-button>
        </div>

        <div
          v-if="contextMenu"
          class="bt-context"
          :style="{ left: contextMenu.x + 'px', top: contextMenu.y + 'px' }"
          @mousedown.stop
        >
          <div
            v-for="item in contextMenu.items"
            :key="item.label"
            class="bt-context__item"
            :class="{ danger: item.danger }"
            @click.stop="item.action(); contextMenu = null"
          >
            {{ item.label }}
          </div>
        </div>
      </div>
    </div>

    <template #footer>
      <div class="bt-footer">
        <span class="bt-footer__tip">
          建表目标：{{ targetConnectDisplay }}；表已存在时覆盖重建，成功后自动登记为资料集。
        </span>
        <div>
          <el-button :loading="draftSaving" @click="handleDraftSave">暂存</el-button>
          <el-button @click="visible = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="handleSave">
            <el-icon><Upload /></el-icon>
            保存并建表
          </el-button>
        </div>
      </div>
    </template>

    <!-- 编辑数据表 -->
    <el-dialog
      v-model="editorVisible"
      title="编辑数据表"
      width="1000px"
      top="6vh"
      append-to-body
      :close-on-click-modal="false"
      class="bt-editor-dialog"
    >
      <div class="bt-editor">
        <div class="bt-editor__general">
          <div class="bt-editor__field">
            <label>表编码 <em>*</em></label>
            <el-input v-model="editor.code" size="small" placeholder="字母开头，字母/数字/下划线" />
          </div>
          <div class="bt-editor__field">
            <label>表名称 <em>*</em></label>
            <el-input v-model="editor.name" size="small" placeholder="中文名称" />
          </div>
          <div class="bt-editor__field">
            <label>表说明</label>
            <el-input v-model="editor.comment" size="small" placeholder="这张表用来存储什么" />
          </div>
        </div>

        <div class="bt-editor__cols-head">
          <span class="col-name">字段名</span>
          <span class="col-cn">中文名</span>
          <span class="col-type">数据类型</span>
          <span class="col-len">长度</span>
          <span class="col-scale">小数位</span>
          <span class="col-pk">主键</span>
          <span class="col-null">非空</span>
          <span class="col-comment">说明</span>
          <span class="col-op">操作</span>
        </div>
        <div class="bt-editor__cols-body">
          <div v-for="col in editor.columns" :key="col.id" class="bt-editor__row">
            <el-input v-model="col.name" size="small" class="col-name" placeholder="字段名" />
            <el-input v-model="col.nameCn" size="small" class="col-cn" placeholder="中文名" />
            <el-select v-model="col.type" size="small" class="col-type" filterable>
              <el-option v-for="type in typeOptions" :key="type" :label="type" :value="type" />
            </el-select>
            <el-input v-model="col.length" size="small" class="col-len" placeholder="长度" />
            <el-input v-model="col.scale" size="small" class="col-scale" placeholder="精度" :disabled="!['decimal', 'numeric'].includes(col.type)" />
            <el-checkbox v-model="col.isPk" class="col-pk" @change="col.isPk && (col.notNull = true)" />
            <el-checkbox v-model="col.notNull" class="col-null" :disabled="col.isPk" />
            <el-input v-model="col.comment" size="small" class="col-comment" placeholder="字段说明" />
            <el-button class="col-op" type="danger" text size="small" @click="removeEditorColumn(col)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
          <div v-if="!editor.columns.length" class="bt-editor__empty">暂未添加字段</div>
        </div>
        <el-button class="bt-editor__add" type="primary" plain size="small" @click="addEditorColumn">
          <el-icon><Plus /></el-icon>
          添加字段
        </el-button>
      </div>
      <template #footer>
        <el-button @click="editorVisible = false">取消</el-button>
        <el-button type="primary" @click="saveEditor">应用更改</el-button>
      </template>
    </el-dialog>

    <!-- SQL 预览 -->
    <el-dialog v-model="exportVisible" title="建表 SQL 预览" width="820px" top="8vh" append-to-body>
      <el-input v-model="exportSql" type="textarea" :rows="22" readonly class="bt-sql" />
      <template #footer>
        <el-button @click="copySql">
          <el-icon><CopyDocument /></el-icon>
          复制 SQL
        </el-button>
        <el-button type="primary" @click="exportVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- SQL 导入 -->
    <el-dialog
      v-model="sqlImportVisible"
      title="通过 SQL 导入数据表"
      width="820px"
      top="6vh"
      append-to-body
      :close-on-click-modal="false"
    >
      <div class="bt-import">
        <div class="bt-import__bar">
          <el-radio-group v-model="sqlImportMode" size="small">
            <el-radio-button label="append">追加到画布</el-radio-button>
            <el-radio-button label="replace">替换画布</el-radio-button>
          </el-radio-group>
          <el-button size="small" @click="triggerSqlFile">
            <el-icon><UploadFilled /></el-icon>
            选择 .sql 文件
          </el-button>
          <input ref="sqlFileRef" type="file" accept=".sql,.txt" style="display: none" @change="handleSqlFile" />
          <span class="bt-import__tip">支持 CREATE TABLE、PRIMARY KEY、COMMENT ON 语句</span>
        </div>
        <el-input
          v-model="sqlImportText"
          type="textarea"
          :rows="18"
          class="bt-sql"
          placeholder="在此粘贴建表 SQL，例如：
CREATE TABLE flight_task (
  id VARCHAR(32) NOT NULL,
  task_name VARCHAR(64) COMMENT '任务名称',
  CONSTRAINT PK_flight_task PRIMARY KEY (id)
);"
        />
      </div>
      <template #footer>
        <el-button @click="sqlImportVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSqlImport">导入画布</el-button>
      </template>
    </el-dialog>

    <!-- 版本历史 -->
    <el-dialog v-model="versionVisible" title="版本历史" width="780px" top="6vh" append-to-body>
      <div class="bt-version">
        <div class="bt-version__intro">
          <div>
            <p class="bt-version__desc">浏览每次保存快照，也可以给关键版本补上说明后再回退。</p>
            <div class="bt-version__meta">
              <span>{{ versions.length }} 个版本</span>
              <span>批量新增画布</span>
            </div>
          </div>
          <div class="bt-version__save">
            <el-input
              v-model="versionDescription"
              size="small"
              placeholder="版本说明（可选）"
              style="width: 190px"
            />
            <el-button
              type="primary"
              size="small"
              :loading="versionSaving"
              @click="saveCurrentVersion(versionDescription)"
            >
              保存当前版本
            </el-button>
          </div>
        </div>
        <div v-loading="versionLoading" class="bt-version__list">
          <div v-for="version in versions" :key="version.version_id" class="bt-version__item">
            <div class="bt-version__main">
              <div class="bt-version__time">
                {{ version.creation_date }}
                <span class="bt-version__badge">{{ version.table_count || 0 }} 张表</span>
                <span class="bt-version__badge">{{ version.created_by || 'admin' }}</span>
              </div>
              <div v-if="versionEditingId === version.version_id" class="bt-version__edit">
                <el-input
                  v-model="versionEditValue"
                  size="small"
                  placeholder="版本说明"
                  style="width: 320px"
                  @keyup.enter="saveVersionDescription(version)"
                />
                <el-button type="primary" size="small" @click="saveVersionDescription(version)">保存</el-button>
                <el-button size="small" @click="cancelVersionEdit">取消</el-button>
              </div>
              <div v-else class="bt-version__text" title="点击修改备注" @click="startVersionEdit(version)">
                {{ version.description || '点击添加备注...' }}
              </div>
            </div>
            <el-button type="primary" plain size="small" @click="restoreVersion(version)">回退</el-button>
          </div>
          <div v-if="!versionLoading && !versions.length" class="bt-version__empty">暂无历史版本</div>
        </div>
      </div>
      <template #footer>
        <el-button type="primary" @click="versionVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- E-R 图 -->
    <el-dialog v-model="erDialogVisible" title="E-R 图" width="900px" top="6vh" append-to-body>
      <div class="bt-er">
        <div v-if="erImage" class="bt-er__preview">
          <img :src="erImage" alt="E-R 图" />
        </div>
        <div v-else class="bt-er__empty">
          <el-icon :size="42"><Picture /></el-icon>
          <p>「{{ formatCategoryName(categoryId) }}」还没有 E-R 图，请上传</p>
        </div>
        <div class="bt-er__actions">
          <input ref="erFileRef" type="file" accept="image/*" style="display: none" @change="handleErUpload" />
          <el-button type="primary" :loading="erUploading" @click="triggerErUpload">
            <el-icon><UploadFilled /></el-icon>
            {{ erImage ? '重新上传 E-R 图' : '上传 E-R 图' }}
          </el-button>
          <span class="bt-er__tip">支持 PNG / JPG，大小不超过 4MB；上传后自动按当前资料集分类保存。</span>
        </div>
      </div>
      <template #footer>
        <el-button type="primary" @click="erDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </el-dialog>
</template>

<style scoped>
.bt-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--el-border-color-light, #e4e7ed);
}
.bt-toolbar__left,
.bt-toolbar__right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.bt-toolbar__label {
  font-size: 12px;
  color: #606266;
}

.bt-body {
  display: flex;
  height: 66vh;
  margin-top: 10px;
  border: 1px solid var(--el-border-color, #dcdfe6);
  border-radius: 4px;
  overflow: hidden;
}

.bt-sidebar {
  width: 230px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 10px;
  border-right: 1px solid var(--el-border-color-light, #e4e7ed);
  background: #fafafa;
}
.bt-sidebar__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}
.bt-sidebar__count {
  display: inline-block;
  min-width: 20px;
  padding: 0 6px;
  line-height: 18px;
  text-align: center;
  font-size: 12px;
  color: #fff;
  background: #409eff;
  border-radius: 9px;
}
.bt-sidebar__list {
  flex: 1;
  overflow-y: auto;
}
.bt-sidebar__item {
  padding: 8px 10px;
  margin-bottom: 4px;
  border: 1px solid transparent;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.15s;
}
.bt-sidebar__item:hover {
  background: #ecf5ff;
}
.bt-sidebar__item.active {
  background: #ecf5ff;
  border-color: #b3d8ff;
}
.bt-sidebar__name {
  font-size: 13px;
  color: #303133;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.bt-sidebar__code {
  margin-top: 2px;
  font-size: 12px;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.bt-sidebar__empty {
  padding: 20px 0;
  text-align: center;
  font-size: 12px;
  color: #c0c4cc;
}
.bt-sidebar__hint {
  font-size: 12px;
  line-height: 1.6;
  color: #909399;
  border-top: 1px dashed var(--el-border-color-light, #e4e7ed);
  padding-top: 8px;
}

.bt-canvas {
  position: relative;
  flex: 1;
  overflow: hidden;
  background-color: #f5f7fa;
  background-image: radial-gradient(circle, #d0d5dd 1px, transparent 1px);
  background-size: 20px 20px;
  cursor: grab;
  user-select: none;
}
.bt-canvas__content {
  position: absolute;
  top: 0;
  left: 0;
  width: 0;
  height: 0;
  transform-origin: 0 0;
}
.bt-links {
  position: absolute;
  top: 0;
  left: 0;
  width: 1px;
  height: 1px;
  overflow: visible;
  pointer-events: none;
}
.bt-link {
  pointer-events: all;
  cursor: pointer;
}

.bt-node {
  position: absolute;
  width: 320px;
  background: #fff;
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.08);
  user-select: none;
  transition: box-shadow 0.15s, border-color 0.15s;
}
.bt-node:hover,
.bt-node.selected {
  border-color: #409eff;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.25);
}
.bt-node__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 10px;
  border-bottom: 1px solid #ebeef5;
  background: linear-gradient(180deg, #f7fbff, #eef6ff);
  border-radius: 6px 6px 0 0;
  cursor: move;
}
.bt-node__title {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.bt-node__title strong {
  font-size: 13px;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.bt-node__title small {
  font-size: 12px;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.bt-node__actions {
  display: flex;
  align-items: center;
  gap: 6px;
}
.bt-node__action {
  font-size: 14px;
  color: #409eff;
  cursor: pointer;
}
.bt-node__action.danger {
  color: #f56c6c;
}
.bt-node__columns {
  padding: 4px 0;
}
.bt-node__column {
  position: relative;
  display: flex;
  align-items: center;
  gap: 6px;
  height: 30px;
  padding: 0 10px;
  font-size: 12px;
  color: #606266;
}
.bt-node__column:hover {
  background: #f5f7fa;
}
.bt-node__key {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 14px;
  color: #e6a23c;
  cursor: pointer;
  flex-shrink: 0;
}
.bt-node__key-placeholder {
  display: inline-block;
  width: 14px;
}
.bt-node__col-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #303133;
}
.bt-node__column.is-pk .bt-node__col-name {
  font-weight: 600;
}
.bt-node__col-type {
  width: 92px;
  text-align: right;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.bt-node__col-del {
  display: none;
  font-size: 12px;
  color: #f56c6c;
  cursor: pointer;
}
.bt-node__column:hover .bt-node__col-del {
  display: inline-flex;
}
.bt-node__footer {
  display: flex;
  justify-content: space-between;
  padding: 6px 10px;
  font-size: 12px;
  color: #909399;
  border-top: 1px solid #ebeef5;
}
.bt-dot {
  position: absolute;
  top: 50%;
  width: 10px;
  height: 10px;
  margin-top: -5px;
  border: 2px solid #409eff;
  border-radius: 50%;
  background: #fff;
  cursor: crosshair;
  opacity: 0.35;
  z-index: 2;
}
.bt-dot:hover {
  opacity: 1;
  transform: scale(1.25);
}
.bt-dot.left {
  left: -6px;
}
.bt-dot.right {
  right: -6px;
}

.bt-empty {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  text-align: center;
  color: #909399;
}
.bt-empty__title {
  font-size: 18px;
  color: #606266;
  margin: 0 0 8px;
}
.bt-empty__desc {
  font-size: 13px;
  margin: 0 0 16px;
}

.bt-zoombar {
  position: absolute;
  right: 16px;
  bottom: 16px;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 8px;
  background: #fff;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

/* 选中连线后的关系属性面板（画布右上角） */
.bt-rel-panel {
  position: absolute;
  top: 16px;
  right: 16px;
  z-index: 20;
  width: 250px;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  background: #fff;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.12);
  font-size: 12px;
  cursor: default;
}
.bt-rel-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}
.bt-rel-panel__close {
  color: #909399;
  cursor: pointer;
}
.bt-rel-panel__close:hover {
  color: #409eff;
}
.bt-rel-panel__row {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.bt-rel-panel__label {
  color: #909399;
}
.bt-rel-panel__value {
  color: #303133;
  line-height: 1.5;
  word-break: break-all;
}
.bt-rel-panel__delete {
  width: 100%;
}
.bt-zoombar__label {
  min-width: 44px;
  text-align: center;
  font-size: 12px;
  color: #606266;
  cursor: pointer;
}

.bt-context {
  position: absolute;
  z-index: 3000;
  min-width: 130px;
  padding: 4px 0;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.15);
}
.bt-context__item {
  padding: 7px 14px;
  font-size: 13px;
  color: #606266;
  cursor: pointer;
}
.bt-context__item:hover {
  background: #ecf5ff;
  color: #409eff;
}
.bt-context__item.danger {
  color: #f56c6c;
}
.bt-context__item.danger:hover {
  background: #fef0f0;
}

.bt-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.bt-footer__tip {
  font-size: 12px;
  color: #909399;
}

.bt-editor__general {
  display: flex;
  gap: 16px;
}
.bt-editor__field {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 12px;
  color: #606266;
}
.bt-editor__field em {
  color: #f56c6c;
  font-style: normal;
}
.bt-editor__cols-head,
.bt-editor__row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
}
.bt-editor__cols-head {
  padding: 6px 4px;
  font-size: 12px;
  color: #909399;
  background: #f5f7fa;
  border-radius: 3px;
}
.bt-editor__cols-body {
  max-height: 46vh;
  overflow-y: auto;
}
.bt-editor__row {
  padding: 2px 4px;
}
.bt-editor__row:hover {
  background: #fafafa;
}
.bt-editor .col-name {
  width: 150px;
}
.bt-editor .col-cn {
  width: 120px;
}
.bt-editor .col-type {
  width: 110px;
}
.bt-editor .col-len {
  width: 72px;
}
.bt-editor .col-scale {
  width: 66px;
}
.bt-editor .col-pk,
.bt-editor .col-null {
  width: 42px;
  display: flex;
  justify-content: center;
}
.bt-editor .col-comment {
  flex: 1;
  min-width: 100px;
}
.bt-editor .col-op {
  width: 44px;
}
.bt-editor__cols-head .col-pk,
.bt-editor__cols-head .col-null {
  text-align: center;
}
.bt-editor__empty {
  padding: 24px 0;
  text-align: center;
  font-size: 12px;
  color: #c0c4cc;
}
.bt-editor__add {
  margin-top: 10px;
}
.bt-sql :deep(textarea) {
  font-family: Consolas, Monaco, monospace;
  font-size: 12px;
  line-height: 1.6;
}

.bt-import__bar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}
.bt-import__tip {
  font-size: 12px;
  color: #909399;
}

.bt-version__intro {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}
.bt-version__desc {
  margin: 0 0 8px;
  font-size: 13px;
  color: #606266;
}
.bt-version__meta {
  display: flex;
  gap: 8px;
}
.bt-version__meta span {
  padding: 1px 10px;
  font-size: 12px;
  color: #409eff;
  background: #ecf5ff;
  border-radius: 10px;
}
.bt-version__save {
  display: flex;
  gap: 8px;
}
.bt-version__list {
  max-height: 52vh;
  min-height: 160px;
  overflow-y: auto;
}
.bt-version__item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
  margin-bottom: 10px;
  background: #fafcff;
  border: 1px solid #ebeef5;
  border-radius: 10px;
}
.bt-version__main {
  flex: 1;
  min-width: 0;
}
.bt-version__time {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.bt-version__badge {
  padding: 1px 8px;
  font-size: 12px;
  font-weight: 400;
  color: #909399;
  background: #f0f2f5;
  border-radius: 10px;
}
.bt-version__text {
  margin-top: 6px;
  font-size: 13px;
  color: #606266;
  cursor: pointer;
}
.bt-version__text:hover {
  color: #409eff;
}
.bt-version__edit {
  display: flex;
  gap: 8px;
  margin-top: 6px;
}
.bt-version__empty {
  padding: 40px 0;
  text-align: center;
  font-size: 13px;
  color: #c0c4cc;
}

.bt-er__preview {
  max-height: 66vh;
  overflow: auto;
  text-align: center;
}
.bt-er__preview img {
  max-width: 100%;
  border: 1px solid #ebeef5;
  border-radius: 6px;
}
.bt-er__empty {
  padding: 60px 0;
  text-align: center;
  color: #909399;
}
.bt-er__empty p {
  margin: 12px 0 0;
  font-size: 13px;
}
.bt-er__actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 14px;
}
.bt-er__tip {
  font-size: 12px;
  color: #909399;
}
</style>

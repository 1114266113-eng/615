<script setup lang="ts">
  import { ref, computed, watch, onBeforeUnmount, onMounted } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { selectMetaDataByRescatalogId } from '@/api/rescatalog/rescatalogType'
  import request from '@/utils/http'
  import DataProcessQueryDialog from './DataProcessQueryDialog.vue'
  import ProcessServiceNodeDialog from './ProcessServiceNodeDialog.vue'
  import {
    Close,
    Delete,
    ZoomIn,
    ZoomOut,
    Grid,
    Search,
    Refresh,
    Folder,
    Document,
    Setting,
    VideoPlay
  } from '@element-plus/icons-vue'

  /** 真实流程编辑器的图标资源（取自 PM 流程画布） */
  const iconModules = import.meta.glob('./flow-icons/*.{png,svg}', {
    eager: true,
    query: '?url',
    import: 'default'
  }) as Record<string, string>

  const iconUrl = (name: string) =>
    iconModules[`./flow-icons/${name}.png`] || iconModules[`./flow-icons/${name}.svg`] || ''

  const visible = defineModel<boolean>({ default: false })
  const emit = defineEmits<{ (e: 'saved'): void }>()

  /** 画布模式：dedup=数据去重（默认） / transform=格式转换 / anomaly=异常检测 / orchestration=智慧应用中心数据编排 */
  const props = withDefaults(
    defineProps<{
      mode?: 'dedup' | 'transform' | 'anomaly' | 'orchestration'
      /** 只预置开始/结束两个节点（融合清洗新增流程使用） */
      minimal?: boolean
      /** 构件库展示全部分类（数据去重/格式转换/异常检测/数据分析），融合清洗、数据加工使用 */
      showAllScenes?: boolean
      /** 流程保存接口：dedup=数据去重流程表 / process=数据加工流程表 */
      flowApi?: 'dedup' | 'process'
    }>(),
    {
      mode: 'dedup',
      minimal: false,
      showAllScenes: false,
      flowApi: 'dedup'
    }
  )
  const isDedup = computed(() => props.mode === 'dedup')
  const isOrchestration = computed(() => props.mode === 'orchestration')

  /** 数据编排模式：流程输出组件、业务数据源 */
  const outputComponents = ref<Array<{ id: string; name: string }>>([])
  const flowType = ref('cmp_rd_kpi')
  const flowDataset = ref('ds_rd_proc_v1')

  const loadOutputComponents = async () => {
    try {
      const res: any = await request.post({ url: '/data/WidgetComponentQuery', data: {} })
      const rows = Array.isArray(res) ? res : res?.data || []
      outputComponents.value = rows.map((row: any) => ({ id: row.id, name: row.name }))
      if (outputComponents.value.length && !outputComponents.value.some((c) => c.id === flowType.value)) {
        flowType.value = outputComponents.value[0].id
      }
    } catch {
      outputComponents.value = []
    }
  }

  /** 流程属性（右下角属性面板） */
  const flowKey = ref(`bizProcess_${Date.now()}`)
  const flowName = ref('新建流程')
  const flowDesc = ref('')
  const saving = ref(false)

  /** 数据编排模式：普通作业节点双击编辑弹窗 */
  const nodeEditVisible = ref(false)
  const nodeEditId = ref('')
  const nodeEditName = ref('')
  const nodeEditDesc = ref('')

  /** 画布缩放比例 */
  const scale = ref(1)
  /** 底部页签 */
  const activeTab = ref('design')
  /** 构件库搜索关键字 */
  const keyword = ref('')
  /** 当前工具：cursor / selector / direct / direct_loop */
  const activeTool = ref('cursor')

  // ==================== 节点定义 ====================
  interface FlowNode {
    id: string
    type: string
    label: string
    x: number
    y: number
    shape: 'circle' | 'rect'
    color: string
    icon: string
    /** 节点业务配置（选择清洗数据节点使用） */
    config?: Record<string, any>
  }

  interface FlowEdge {
    id: string
    source: string
    target: string
  }

  /** 工具栏按钮（与真实流程编辑器一致，位于「新建流程」右侧） */
  const toolbarIcons: { icon: string; title: string; rotate?: number; flip?: boolean }[] = [
    { icon: 'add', title: '新建' },
    { icon: 'save', title: '保存' },
    { icon: 'save_as_new', title: '另存为' },
    { icon: 'left', title: '左对齐' },
    { icon: 'left', title: '上对齐', rotate: 90 },
    { icon: 'left', title: '右对齐', rotate: 180 },
    { icon: 'left', title: '下对齐', rotate: 270 },
    { icon: 'eq', title: '左右等间距' },
    { icon: 'eq', title: '上下等间距', rotate: -90 },
    { icon: 'undo', title: '返回' },
    { icon: 'undo', title: '前进', flip: true },
    { icon: 'copy', title: '复制文本' },
    { icon: 'clear', title: '清空' },
    { icon: 'auto_layout', title: '自动布局' }
  ]

  /** 左侧工具（与真实流程编辑器一致） */
  const tools = [
    { key: 'cursor', label: '选择指针(space)', icon: 'cursor' },
    { key: 'selector', label: '框选工具(G)', icon: 'selector' },
    { key: 'direct', label: '转换连线(C)', icon: 'direct' },
    { key: 'direct_loop', label: '循环连线', icon: 'direct_loop' }
  ]

  /** 左侧节点图标（与真实流程编辑器一致） */
  const palettes = [
    { type: 'start', label: '开始(S)', shape: 'circle', color: '#52c41a', icon: 'start' },
    { type: 'end', label: '结束(E)', shape: 'circle', color: '#f5222d', icon: 'end' },
    { type: 'job', label: '作业(J)', shape: 'rect', color: '#1677ff', icon: 'job' },
    { type: 'task', label: '人工任务(T)', shape: 'rect', color: '#1677ff', icon: 'task' },
    { type: 'fork', label: '分支(F)', shape: 'rect', color: '#1677ff', icon: 'fork' },
    { type: 'join', label: '聚合(A)', shape: 'rect', color: '#1677ff', icon: 'join' },
    { type: 'or', label: '或(O)', shape: 'rect', color: '#1677ff', icon: 'or' },
    { type: 'subprocess', label: '子作业流(P)', shape: 'rect', color: '#1677ff', icon: 'subprocess' },
    { type: 'fileEvent', label: '文件事件', shape: 'rect', color: '#1677ff', icon: 'fileEvent' },
    { type: 'timeEvent', label: '时间事件', shape: 'rect', color: '#1677ff', icon: 'timeEvent' },
    { type: 'das', label: '服务', shape: 'rect', color: '#1677ff', icon: 'das' },
    { type: 'clean', label: '选择清洗数据', shape: 'rect', color: '#1677ff', icon: 'clean' },
    { type: 'llm', label: '大模型', shape: 'rect', color: '#1677ff', icon: 'llm' },
    { type: 'chat', label: '人机对话', shape: 'rect', color: '#1677ff', icon: 'chat' },
    { type: 'message', label: '消息', shape: 'rect', color: '#1677ff', icon: 'message' },
    { type: 'shell', label: '脚本', shape: 'rect', color: '#1677ff', icon: 'shell' },
    { type: 'loop', label: '循环节点', shape: 'rect', color: '#1677ff', icon: 'loop' },
    { type: 'custom', label: '自定义', shape: 'rect', color: '#1677ff', icon: 'custom' },
    { type: 'group', label: '分组', shape: 'rect', color: '#1677ff', icon: 'group' }
  ]

  let nodeSeq = 5

  /** 默认节点：
   *  - minimal：只开始+结束（融合清洗新增）
   *  - dedup：开始 → 选择清洗数据 → 结束
   *  - transform / anomaly：开始 → 业务节点 → 结束（不带选择清洗数据）
   *  - orchestration：只开始+结束，节点由用户从左侧拖入 */
  const defaultNodes = (): FlowNode[] => {
    const start: FlowNode = { id: 'node_1', type: 'start', label: '开始', x: 110, y: 140, shape: 'circle', color: '#52c41a', icon: 'start' }
    if (props.minimal) {
      const end: FlowNode = { id: 'node_2', type: 'end', label: '结束', x: 540, y: 140, shape: 'circle', color: '#f5222d', icon: 'end' }
      return [start, end]
    }
    if (props.mode === 'orchestration') {
      const end: FlowNode = { id: 'node_2', type: 'end', label: '结束', x: 760, y: 140, shape: 'circle', color: '#f5222d', icon: 'end' }
      return [start, end]
    }
    if (props.mode === 'dedup') {
      const clean: FlowNode = { id: 'node_3', type: 'clean', label: '选择清洗数据', x: 320, y: 127, shape: 'rect', color: '#1677ff', icon: 'clean' }
      const end: FlowNode = { id: 'node_2', type: 'end', label: '结束', x: 540, y: 140, shape: 'circle', color: '#f5222d', icon: 'end' }
      return [start, clean, end]
    }
    // transform / anomaly：只保留业务节点
    const execType = props.mode === 'transform' ? 'transform' : 'anomaly'
    const execLabel = props.mode === 'transform' ? '格式转换' : '异常检测'
    const exec: FlowNode = { id: 'node_3', type: execType, label: execLabel, x: 320, y: 127, shape: 'rect', color: '#1677ff', icon: 'clean' }
    const end: FlowNode = { id: 'node_2', type: 'end', label: '结束', x: 540, y: 140, shape: 'circle', color: '#f5222d', icon: 'end' }
    return [start, exec, end]
  }

  /** 默认连线：全部连好 */
  const defaultEdges = (): FlowEdge[] => {
    if (props.minimal || props.mode === 'orchestration') {
      return []
    }
    if (props.mode === 'dedup') {
      return [
        { id: 'edge_s_clean', source: 'node_1', target: 'node_3' },
        { id: 'edge_clean_e', source: 'node_3', target: 'node_2' }
      ]
    }
    // transform / anomaly：开始 → 业务节点 → 结束
    return [
      { id: 'edge_s_exec', source: 'node_1', target: 'node_3' },
      { id: 'edge_exec_e', source: 'node_3', target: 'node_2' }
    ]
  }

  /** 画布节点 */
  const nodes = ref<FlowNode[]>(defaultNodes())

  /** 节点连线（打开画布时按模式自动预置连线） */
  const edges = ref<FlowEdge[]>(defaultEdges())

  /** 选中节点 */
  const selectedNodeId = ref('')
  /** 当前选中的连线 */
  const selectedEdgeId = ref('')

  const canvasWrap = ref<HTMLElement>()

  // ==================== 节点尺寸 / 端口 ====================
  const NODE_WIDTH_CIRCLE = 80
  const NODE_HEIGHT_CIRCLE = 62
  const NODE_WIDTH_RECT = 150
  const NODE_HEIGHT_RECT = 88
  const RECT_BODY_HEIGHT = 64
  /** 矩形节点内图标尺寸与中心位置（图标 40px 居中，连线直接贴到图标边缘） */
  const RECT_ICON_SIZE = 40
  const RECT_ICON_CENTER_X = NODE_WIDTH_RECT / 2
  const RECT_ICON_CENTER_Y = 25

  const nodeWidth = (node: FlowNode) => (node.shape === 'circle' ? NODE_WIDTH_CIRCLE : NODE_WIDTH_RECT)
  const nodeHeight = (node: FlowNode) => (node.shape === 'circle' ? NODE_HEIGHT_CIRCLE : NODE_HEIGHT_RECT)

  /** 输出端口坐标（圆形节点在圆右侧，矩形节点在图标右边缘） */
  const outPort = (node: FlowNode) => ({
    x: node.x + (node.shape === 'circle'
      ? 40 + 20
      : RECT_ICON_CENTER_X + RECT_ICON_SIZE / 2),
    y: node.y + (node.shape === 'circle' ? 20 : RECT_ICON_CENTER_Y)
  })

  /** 输入端口坐标（圆形节点在圆左侧，矩形节点在图标左边缘） */
  const inPort = (node: FlowNode) => ({
    x: node.x + (node.shape === 'circle'
      ? 40 - 20
      : RECT_ICON_CENTER_X - RECT_ICON_SIZE / 2),
    y: node.y + (node.shape === 'circle' ? 20 : RECT_ICON_CENTER_Y)
  })

  const findNode = (id: string) => nodes.value.find((n) => n.id === id)

  // ==================== 连线路径 ====================
  const edgePath = (edge: FlowEdge) => {
    const source = findNode(edge.source)
    const target = findNode(edge.target)
    if (!source || !target) return ''
    const from = outPort(source)
    const to = inPort(target)
    const dx = Math.max(40, Math.abs(to.x - from.x) / 2)
    return `M ${from.x} ${from.y} C ${from.x + dx} ${from.y}, ${to.x - dx} ${to.y}, ${to.x} ${to.y}`
  }

  // ==================== 坐标转换 ====================
  const clientToCanvas = (clientX: number, clientY: number) => {
    const rect = canvasWrap.value?.getBoundingClientRect()
    if (!rect) return { x: 0, y: 0 }
    return {
      x: (clientX - rect.left - panX.value) / scale.value,
      y: (clientY - rect.top - panY.value) / scale.value
    }
  }

  // ==================== 画布平移（拖动空白区域查看后面的节点） ====================
  /** 画布平移偏移量（屏幕像素） */
  const panX = ref(0)
  const panY = ref(0)
  /** 正在拖动画布 */
  const panning = ref(false)
  let panState: { startX: number; startY: number; originX: number; originY: number } | null = null

  const onCanvasDown = (event: MouseEvent) => {
    if (event.button !== 0) return
    panState = {
      startX: event.clientX,
      startY: event.clientY,
      originX: panX.value,
      originY: panY.value
    }
    panning.value = true
    window.addEventListener('mousemove', onPanMove)
    window.addEventListener('mouseup', onPanUp)
  }

  const onPanMove = (event: MouseEvent) => {
    if (!panState) return
    panX.value = panState.originX + (event.clientX - panState.startX)
    panY.value = panState.originY + (event.clientY - panState.startY)
  }

  const onPanUp = () => {
    panState = null
    panning.value = false
    window.removeEventListener('mousemove', onPanMove)
    window.removeEventListener('mouseup', onPanUp)
  }

  // ==================== 从左侧拖拽到画布 ====================
  const onDragStart = (event: DragEvent, palette: any) => {
    event.dataTransfer?.setData('application/pe-node', palette.type)
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'copy'
    }
  }

  /** 从构件库拖拽已上传的复杂规则 */
  const onTreeDragStart = (event: DragEvent, rule: any) => {
    event.dataTransfer?.setData('application/pe-rule', JSON.stringify(rule))
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'copy'
    }
  }

  const onDrop = (event: DragEvent) => {
    event.preventDefault()
    // 优先处理构件库中已上传的复杂规则
    const ruleJson = event.dataTransfer?.getData('application/pe-rule')
    if (ruleJson) {
      try {
        const rule = JSON.parse(ruleJson)
        const pos = clientToCanvas(event.clientX, event.clientY)
        addNode(
          { type: 'rule', label: rule.ruleName, shape: 'rect', color: '#1677ff', icon: 'custom' },
          pos.x - NODE_WIDTH_RECT / 2,
          pos.y - 24,
          {
            ruleId: rule.ruleId,
            ruleName: rule.ruleName,
            version: rule.version,
            category: rule.category,
            description: rule.description
          }
        )
      } catch {
        // 忽略无效的拖拽数据
      }
      return
    }
    const processJson = event.dataTransfer?.getData('application/pe-process-node')
    if (processJson) {
      try {
        const processNode = JSON.parse(processJson)
        const pos = clientToCanvas(event.clientX, event.clientY)
        addNode(processNode, pos.x - NODE_WIDTH_RECT / 2, pos.y - 24)
      } catch {
        // 忽略无效的拖拽数据
      }
      return
    }
    const type = event.dataTransfer?.getData('application/pe-node')
    if (!type) return
    const palette = palettes.find((p) => p.type === type)
    if (!palette) return
    const pos = clientToCanvas(event.clientX, event.clientY)
    const width = palette.shape === 'circle' ? NODE_WIDTH_CIRCLE : NODE_WIDTH_RECT
    addNode(palette, pos.x - width / 2, pos.y - 24)
  }

  /** 双击左侧图标：画布中心添加 */
  const onPaletteDblClick = (palette: any) => {
    const rect = canvasWrap.value?.getBoundingClientRect()
    if (!rect) return
    const center = clientToCanvas(rect.left + rect.width / 2, rect.top + rect.height / 2)
    const width = palette.shape === 'circle' ? NODE_WIDTH_CIRCLE : NODE_WIDTH_RECT
    addNode(palette, center.x - width / 2, center.y - 30)
  }

  const addNode = (palette: any, x: number, y: number, config?: Record<string, any>) => {
    const id = `node_${nodeSeq++}`
    nodes.value.push({
      id,
      type: palette.type,
      label: palette.label.replace(/\(.+\)$/, ''),
      x: Math.max(0, x),
      y: Math.max(0, y),
      shape: palette.shape,
      color: palette.color,
      icon: palette.icon,
      ...(config ? { config } : {})
    })
    selectedNodeId.value = id
  }

  // ==================== 节点拖动 / 连线交互 ====================
  interface DragState {
    node: FlowNode
    startX: number
    startY: number
    originX: number
    originY: number
    moved: boolean
  }
  let dragState: DragState | null = null

  interface ConnectState {
    sourceId: string
    currentX: number
    currentY: number
  }
  const connectState = ref<ConnectState | null>(null)

  const onNodeDown = (event: MouseEvent, node: FlowNode) => {
    event.stopPropagation()
    selectedNodeId.value = node.id
    dragState = {
      node,
      startX: event.clientX,
      startY: event.clientY,
      originX: node.x,
      originY: node.y,
      moved: false
    }
    window.addEventListener('mousemove', onWindowMove)
    window.addEventListener('mouseup', onWindowUp)
  }

  /** 从节点输出端口开始连线 */
  const onPortDown = (event: MouseEvent, node: FlowNode) => {
    event.stopPropagation()
    const pos = clientToCanvas(event.clientX, event.clientY)
    connectState.value = { sourceId: node.id, currentX: pos.x, currentY: pos.y }
    window.addEventListener('mousemove', onWindowMove)
    window.addEventListener('mouseup', onWindowUp)
  }

  const onWindowMove = (event: MouseEvent) => {
    if (dragState) {
      const dx = (event.clientX - dragState.startX) / scale.value
      const dy = (event.clientY - dragState.startY) / scale.value
      if (Math.abs(dx) > 1 || Math.abs(dy) > 1) dragState.moved = true
      dragState.node.x = dragState.originX + dx
      dragState.node.y = dragState.originY + dy
      return
    }
    if (connectState.value) {
      const pos = clientToCanvas(event.clientX, event.clientY)
      connectState.value.currentX = pos.x
      connectState.value.currentY = pos.y
    }
  }

  const onWindowUp = (event: MouseEvent) => {
    if (connectState.value) {
      const pos = clientToCanvas(event.clientX, event.clientY)
      const target = nodes.value.find((node) => {
        if (node.id === connectState.value?.sourceId) return false
        return (
          pos.x >= node.x &&
          pos.x <= node.x + nodeWidth(node) &&
          pos.y >= node.y &&
          pos.y <= node.y + nodeHeight(node)
        )
      })
      if (target) {
        const exists = edges.value.some(
          (e) => e.source === connectState.value?.sourceId && e.target === target.id
        )
        if (!exists) {
          edges.value.push({
            id: `edge_${Date.now()}_${Math.floor(Math.random() * 1000)}`,
            source: connectState.value.sourceId,
            target: target.id
          })
        }
      }
      connectState.value = null
    }
    dragState = null
    window.removeEventListener('mousemove', onWindowMove)
    window.removeEventListener('mouseup', onWindowUp)
  }

  /** 画布空白处点击：取消选中 */
  const onCanvasClick = () => {
    selectedNodeId.value = ''
    selectedEdgeId.value = ''
  }

  /** 临时连线路径 */
  const tempEdgePath = computed(() => {
    if (!connectState.value) return ''
    const source = findNode(connectState.value.sourceId)
    if (!source) return ''
    const from = outPort(source)
    const to = { x: connectState.value.currentX, y: connectState.value.currentY }
    const dx = Math.max(40, Math.abs(to.x - from.x) / 2)
    return `M ${from.x} ${from.y} C ${from.x + dx} ${from.y}, ${to.x - dx} ${to.y}, ${to.x} ${to.y}`
  })

  // ==================== 删除节点 / 连线 ====================
  const deleteSelected = () => {
    if (selectedEdgeId.value) {
      edges.value = edges.value.filter((e) => e.id !== selectedEdgeId.value)
      selectedEdgeId.value = ''
      return
    }
    if (!selectedNodeId.value) return
    const id = selectedNodeId.value
    nodes.value = nodes.value.filter((n) => n.id !== id)
    edges.value = edges.value.filter((e) => e.source !== id && e.target !== id)
    selectedNodeId.value = ''
    selectedEdgeId.value = ''
  }

  /** 选中连线（Delete/Backspace 或右键删除） */
  const selectEdge = (edge: FlowEdge) => {
    selectedEdgeId.value = edge.id
    selectedNodeId.value = ''
  }

  // ==================== 缩放 ====================
  const zoomIn = () => {
    scale.value = Math.min(2, Number((scale.value + 0.1).toFixed(2)))
  }
  const zoomOut = () => {
    scale.value = Math.max(0.4, Number((scale.value - 0.1).toFixed(2)))
  }

  // ==================== 键盘删除 ====================
  const onKeyDown = (event: KeyboardEvent) => {
    if (!visible.value) return
    if (event.key === 'Delete' || event.key === 'Backspace') {
      const target = event.target as HTMLElement
      if (target && ['INPUT', 'TEXTAREA'].includes(target.tagName)) return
      deleteSelected()
    }
  }

  onMounted(() => {
    window.addEventListener('keydown', onKeyDown)
    loadComponentTree()
    if (isOrchestration.value) loadOutputComponents()
  })

  // 每次打开画布时刷新构件库，确保新上传/新拆分的复杂规则都能展示
  watch(visible, (opened) => {
    if (opened) {
      loadComponentTree()
      if (isOrchestration.value) loadOutputComponents()
    }
  })
  onBeforeUnmount(() => {
    window.removeEventListener('keydown', onKeyDown)
    window.removeEventListener('mousemove', onWindowMove)
    window.removeEventListener('mouseup', onWindowUp)
  })

  // ==================== 构件库树 ====================
  /** 构件库树：展示「复杂规则管理」中上传并启用的规则 jar */
  const componentTree = ref<any[]>([])

  /** 画布构件库分组：数据去重 / 格式转换 / 异常检测 / 数据分析
   *  每条后端返回的 row.scenes 形如 'dedup,transform'（空或 NULL=全部场景） */
  const SCENE_GROUPS = [
    { key: 'dedup', label: '数据去重' },
    { key: 'transform', label: '格式转换' },
    { key: 'anomaly', label: '异常检测' },
    { key: 'analysis', label: '数据分析' }
  ]

  const matchScene = (rowScene: string | null | undefined, groupKey: string) => {
    if (!rowScene) return true // 空=全部场景
    const tokens = rowScene.split(',').map((s) => s.trim())
    return tokens.includes(groupKey)
  }

  /** 复杂规则元数据缓存：ruleId → { ruleName, category, description }（双击规则节点查看） */
  const ruleInfoMap: Record<string, any> = {}
  /** 复杂规则信息弹窗 */
  const ruleInfoVisible = ref(false)
  const ruleInfo = ref({ ruleId: '', name: '', category: '', description: '', version: '' })
  const ruleInfoNodeId = ref('')
  /** 规则参数（在画布节点上暴露：相似度阈值 / 日期格式 / 检测字段） */
  const ruleParams = ref<Record<string, any>>({})
  const DATE_FORMAT_OPTIONS = ['yyyy-MM-dd HH:mm:ss', 'yyyy-MM-dd HH:mm', 'yyyy-MM-dd', 'yyyy/MM/dd', 'yyyyMMdd']
  const NULL_CHECK_FIELDS = [
    'device_sn', 'data_ts', 'flight_no', 'link_rssi', 'flight_mode', 'ctrl_source',
    'is_armed', 'is_landed', 'roll', 'pitch', 'yaw', 'lat', 'lon', 'alt',
    'bat_volt', 'fault_code', 'warn_code', 'gps_fix', 'gps_sat_num', 'frame_seq'
  ]
  /** 当前规则是否支持参数配置 */
  const ruleHasParams = computed(() =>
    ['seed_dedup_02', 'seed_transform_02', 'seed_anomaly_02'].includes(ruleInfo.value.ruleId))

  /** 保存规则节点参数 */
  const saveRuleInfo = () => {
    const node = nodes.value.find((n) => n.id === ruleInfoNodeId.value)
    if (node) {
      node.config = { ...(node.config || {}), params: { ...ruleParams.value } }
      ElMessage.success('规则参数已保存，保存流程后生效')
    }
    ruleInfoVisible.value = false
  }

  const loadComponentTree = async () => {
    try {
      const res: any = await request.post({
        url: '/data/ComplexRuleQuery',
        data: { keyword: keyword.value.trim(), only_enabled: true }
      })
      const rows = Array.isArray(res) ? res : res?.data || []
      // 缓存规则名称/分类/说明，供双击规则节点查看
      rows.forEach((row: any) => {
        ruleInfoMap[row.rule_id] = {
          ruleName: row.rule_name,
          category: row.category,
          description: row.description
        }
      })

      // 按画布模式过滤分组：去重/转换/检测画布只显示各自分组（异常检测画布不再混入去重规则），
      // 数据编排画布、融合清洗画布显示全部分组
      const groups =
        props.mode === 'orchestration' || props.showAllScenes
          ? SCENE_GROUPS
          : SCENE_GROUPS.filter((g) => g.key === props.mode)

      componentTree.value = groups.map((group) => {
        const children = rows
          .filter((row: any) => matchScene(row.scenes, group.key))
          // 已实现的构件（有实现类）排在前面，其余保持后端返回顺序
          .sort((a: any, b: any) => {
            const aImpl = a.impl_class ? 0 : 1
            const bImpl = b.impl_class ? 0 : 1
            return aImpl - bImpl
          })
          .map((row: any) => ({
            id: row.rule_id,
            label: row.rule_name,
            scene: group.key,
            rule: {
              ruleId: row.rule_id,
              ruleName: row.rule_name,
              version: row.version,
              category: row.category,
              description: row.description
            }
          }))
        return {
          id: `rule-group-${group.key}`,
          label: `${group.label} (${children.length})`,
          sceneKey: group.key,
          children
        }
      })

      // 数据加工画布、数据分析画布：构件库固定增加「数据加工」目录（SQL加工）
      if (props.flowApi === 'process' || props.mode === 'orchestration') {
        componentTree.value = [
          {
            id: 'process-group',
            label: '数据加工 (1)',
            sceneKey: 'process',
            children: [
              { id: 'sql_process', label: 'SQL加工', processNode: PROCESS_NODES.sql_process }
            ]
          },
          ...componentTree.value
        ]
      }
    } catch {
      componentTree.value = []
    }
  }

  const close = () => {
    visible.value = false
  }

  // ==================== 节点配置弹窗（大模型 / 选择清洗数据） ====================
  const configDialogVisible = ref(false)
  const configDialogTitle = ref('')
  const configDialogWidth = ref('880px')
  const configDialogFrameHeight = ref('620px')
  const configDialogSrc = ref('')
  const configNodeId = ref('')
  const configFrame = ref<HTMLIFrameElement>()

  // ==================== 数据加工：SQL加工节点 ====================
  /** 数据加工构件（右侧构件库「数据加工」目录） */
  const PROCESS_NODES: Record<string, any> = {
    sql_process: { type: 'sql_process', label: 'SQL加工', shape: 'rect', color: '#1677ff', icon: 'custom' }
  }
  const sqlConfigVisible = ref(false)
  const sqlConfigNodeId = ref('')
  const sqlConfig = ref<any>(null)

  /** 所有画布：服务节点通用接口配置（查询 / 保存） */
  const serviceConfigVisible = ref(false)
  const serviceConfigNodeId = ref('')
  const serviceConfig = ref<any>(null)
  /** 历史服务节点 URL：打开配置时据此自动选择数据集 */
  const serviceLegacyUrl = ref('')

  /** 拼接历史服务节点 URL（兼容只存 host、协议单独存的情况） */
  const buildLegacyServiceUrl = (cfg: any) => {
    const host = String(cfg?.host || '').trim()
    if (!host) return ''
    if (/^https?:\/\//i.test(host)) return host
    return `${cfg?.protocol || 'http://'}${host}`
  }

  const onServiceConfigConfirm = (cfg: any) => {
    const node = nodes.value.find((n) => n.id === serviceConfigNodeId.value)
    if (node) {
      node.config = cfg
      // 仅默认「服务」节点按操作类型改名，保留数据编排等自定义节点名称
      if (!node.label || node.label === '服务') {
        node.label = cfg.operation === 'query' ? '服务（查询）' : '服务（保存）'
      }
    }
    ElMessage.success('服务节点配置已保存，请保存流程')
  }

  /** 保存 SQL加工 节点配置 */
  const onSqlConfigConfirm = (cfg: any) => {
    const node = nodes.value.find((n) => n.id === sqlConfigNodeId.value)
    if (node) {
      node.config = cfg
      node.label = 'SQL加工'
    }
    ElMessage.success('SQL加工配置已保存，请保存流程')
  }

  /** 从构件库拖拽数据加工节点 */
  const onProcessNodeDragStart = (event: DragEvent, item: any) => {
    event.dataTransfer?.setData('application/pe-process-node', JSON.stringify(item))
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'copy'
    }
  }

  /** 大模型默认配置：服务接口 + 令牌 */
  const DEFAULT_LLM_API_URL = 'https://api.deepseek.com/chat/completions'
  const DEFAULT_LLM_API_KEY = 'sk-04527042cfa64bb280c0245faa2c86cb'
  const DEFAULT_LLM_MODEL = 'deepseek-flash'

  /** 按画布模式返回默认提示词（去重 / 格式转换 / 异常检测） */
  const defaultLlmPrompts = () => {
    if (props.mode === 'transform') {
      return {
        system: '你是数据格式转换助手，只输出处理后的JSON数组，不输出解释或Markdown代码块。',
        user: '对输入数据执行格式转换：统一字段类型与格式（如时间戳转数值、坐标与高度转数值、字符串去首尾空格），保持原有记录条数与字段结构；不符合格式的记录按转换规则修正。'
      }
    }
    if (props.mode === 'anomaly') {
      return {
        system: '你是数据质量异常检测助手，只输出处理后的JSON数组，不输出解释或Markdown代码块。',
        user: '对输入数据做异常检测：识别关键字段缺失（device_sn/data_ts）、坐标超出[-90,90]/[-180,180]、高度超出[-1000,50000]m 等异常记录；只输出判定为异常的记录（JSON数组），保持原有字段不变；没有异常时输出 []。'
      }
    }
    if (props.mode === 'orchestration') {
      return {
        system: '你是飞控遥测数据分析助手，只输出JSON格式的分析结论，不输出解释或Markdown代码块。',
        user: '读取 flight_control_data 的真实字段（flight_no、bat_volt、warn_code、link_rssi、gps_fix），按航班架次汇总电池低电压、告警码与链路异常，输出结构化模式与优化建议。'
      }
    }
    return {
      system: '你是数据清洗助手，只输出处理后的JSON数组，不输出解释或Markdown代码块。',
      user: '对输入数据按 device_sn 去重，每个 device_sn 只保留 data_ts 最小的一条记录，其余字段保持不变。'
    }
  }

  /** 选择清洗数据弹窗 */
  const cleanDialogVisible = ref(false)
  const cleanNodeId = ref('')
  const cleanForm = ref({
    dataset: '',
    metadata: [] as string[],
    dedupStrategy: 'exact',
    keepStrategy: 'latest'
  })

  /** 目标资料集选项（来自 ODS 资料集管理） */
  const datasetOptions = ref<{ value: string; label: string }[]>([])
  const datasetLoading = ref(false)

  /** 元数据选项（按资料集查询） */
  const metadataOptions = ref<{ value: string; label: string }[]>([])
  const metadataLoading = ref(false)

  const pickValue = (row: any, key: string) => {
    if (!row) return ''
    return row[key] ?? row[key.toUpperCase()] ?? row[key.toLowerCase()] ?? ''
  }

  /**
   * 查询全部资料集（不限制资源目录根节点，包含 ODS 资料集管理 / DW 数据仓库 / DM 资料集管理全部资料集）
   * 说明：不能用 Rescatalog.selectRescatalog，该查询 INNER JOIN 了资料集分类表，
   * 而 bdst_catalog_type_rel 中存在大量指向已删除分类的孤儿记录，会把绝大多数资料集过滤掉。
   * selectDatasetCatalog 不关联分类表，只取绑定了有效目标库连接且有物理表的资料集。
   */
  const loadDatasets = async () => {
    datasetLoading.value = true
    try {
      const res: any = await request.get({
        url: '/data/QueryDataForList.json?dataId=Rescatalog.selectDatasetCatalog'
      })
      const rows = Array.isArray(res) ? res : res?.data || []
      const seen = new Set<string>()
      datasetOptions.value = rows
        .filter((row: any) => {
          const id = pickValue(row, 'rescatalog_record_id')
          if (!id || seen.has(id)) return false
          seen.add(id)
          return true
        })
        .map((row: any) => ({
          value: pickValue(row, 'rescatalog_record_id'),
          label: pickValue(row, 'rescatalog_name') || pickValue(row, 'rescatalog_code')
        }))
    } catch {
      datasetOptions.value = []
    } finally {
      datasetLoading.value = false
    }
  }

  /** 按资料集查询元数据字段 */
  const loadMetadata = async (rescatalogId: string) => {
    metadataLoading.value = true
    try {
      const res: any = await selectMetaDataByRescatalogId({ rescatalog_id: rescatalogId })
      const rows = Array.isArray(res?.data) ? res.data : []
      metadataOptions.value = rows.map((row: any) => {
        const code = pickValue(row, 'metadata_code')
        return {
          value: code,
          label: `${code}【${pickValue(row, 'metadata_name')}】`,
          metadata_code: code,
          metadata_name: pickValue(row, 'metadata_name'),
          name_item: pickValue(row, 'name_item')
        }
      })
    } catch {
      metadataOptions.value = []
    } finally {
      metadataLoading.value = false
    }
  }

  /** 切换资料集后重新加载元数据 */
  const onDatasetChange = (value: string) => {
    cleanForm.value.metadata = []
    metadataOptions.value = []
    if (value) loadMetadata(value)
  }

  /** 去重策略选项 */
  const dedupStrategyOptions = [
    { value: 'exact', label: '完全相同记录去重' },
    { value: 'fields', label: '按指定字段去重' }
  ]

  /** 保留策略选项 */
  const keepStrategyOptions = [
    { value: 'latest', label: '保留最新一条' },
    { value: 'earliest', label: '保留最早一条' }
  ]

  /** 保存清洗数据节点配置 */
  const confirmCleanConfig = () => {
    if (!cleanForm.value.dataset) {
      ElMessage.warning('请先选择目标资料集')
      return
    }
    if (cleanForm.value.dedupStrategy === 'fields' && cleanForm.value.metadata.length === 0) {
      ElMessage.warning('按指定字段去重时，必须选择元数据字段')
      return
    }
    const node = nodes.value.find((n) => n.id === cleanNodeId.value)
    if (node) {
      const dataset = datasetOptions.value.find((item) => item.value === cleanForm.value.dataset)
      node.config = {
        dataset: cleanForm.value.dataset,
        datasetName: dataset?.label || '',
        metadata: [...cleanForm.value.metadata],
        dedupStrategy: cleanForm.value.dedupStrategy,
        keepStrategy: cleanForm.value.keepStrategy
      }
    }
    cleanDialogVisible.value = false
  }

  // ==================== 格式转换 / 异常检测节点配置 ====================

  const transformTypeOptions = [
    { value: 'type', label: '类型转换' },
    { value: 'format', label: '格式标准化' },
    { value: 'unit', label: '单位换算' },
    { value: 'map', label: '编码映射' },
    { value: 'date', label: '日期格式化' },
    { value: 'precision', label: '数值精度' }
  ]
  const formatOpOptions = [
    { value: 'strip', label: '去空格与横线' },
    { value: 'trim', label: '去首尾空格' },
    { value: 'lower', label: '转小写' },
    { value: 'upper', label: '转大写' },
    { value: 'regex', label: '正则替换' }
  ]
  const detectTypeOptions = [
    { value: 'not_null', label: '非空校验' },
    { value: 'range', label: '值域检测' },
    { value: 'enum', label: '枚举校验' },
    { value: 'duplicate', label: '重复值检测' },
    { value: 'three_sigma', label: '3σ 离群点' },
    { value: 'boxplot', label: '箱线图离群点' },
    { value: 'llm', label: '大模型清洗' },
    { value: 'complex', label: '复杂规则' }
  ]
  const detectTypeLabel = (value: string) =>
    detectTypeOptions.find((item) => item.value === value)?.label || value

  const transformDialogVisible = ref(false)
  const transformNodeId = ref('')
  const transformForm = ref<any>({
    dataset: '',
    datasetName: '',
    sourceField: '',
    sourceName: '',
    transformType: 'format',
    writeMode: 'replace',
    targetField: '',
    targetComment: '',
    castType: 'NUMBER',
    formatOp: 'strip',
    pattern: '',
    replacement: '',
    factor: 1,
    offset: 0,
    decimals: 2,
    mappingText: '',
    fromFormat: 'yyyy/mm/dd hh24:mi:ss',
    toFormat: 'yyyy-mm-dd hh24:mi:ss'
  })

  const anomalyDialogVisible = ref(false)
  const anomalyNodeId = ref('')
  const anomalyForm = ref<any>({
    dataset: '',
    datasetName: '',
    fieldCode: '',
    fieldName: '',
    detectType: 'not_null',
    // 通用配置
    groupByCode: '',        // 分组字段：按业务分组独立检测（如 flight_no / device_sn）
    handleMode: 'mark',     // mark=仅标记异常 / filter=剔除异常记录
    markField: 'IS_ANOMALY',// 标记字段名
    anomalyType: '',        // 异常类型标签（写入标记值，如：离群点 / 缺失 / 重复）
    // 各检测方法参数
    nullAction: 'mark',     // 非空校验：mark=标记 / fill=填充默认值
    minValue: null,
    maxValue: null,
    enumValues: '',
    sigma: 3,
    factor: 1.5,
    fillValue: '',          // 非空校验：填充模式下的填充值
    prompt: '',             // 大模型清洗提示词
    ruleId: '',             // 复杂规则：从异常检测构件库选择的规则
    ruleName: ''
  })
  /** 异常检测构件库规则（detectType=complex 时选择） */
  const anomalyRuleOptions = ref<{ value: string; label: string }[]>([])

  const loadAnomalyRules = async () => {
    try {
      const res: any = await request.post({
        url: '/data/ComplexRuleQuery',
        data: { only_enabled: true, scene: 'anomaly' }
      })
      const rows = Array.isArray(res) ? res : res?.data || []
      anomalyRuleOptions.value = rows.map((row: any) => ({
        value: row.rule_id,
        label: row.rule_name
      }))
    } catch {
      anomalyRuleOptions.value = []
    }
  }

  const onTransformDatasetChange = (value: string) => {
    metadataOptions.value = []
    transformForm.value.sourceField = ''
    transformForm.value.targetField = ''
    if (value) loadMetadata(value)
  }

  const onAnomalyDatasetChange = (value: string) => {
    metadataOptions.value = []
    anomalyForm.value.fieldCode = ''
    if (value) loadMetadata(value)
  }

  const onTransformSourceChange = () => {
    if (transformForm.value.writeMode === 'replace') {
      const field = metadataOptions.value.find((item) => item.value === transformForm.value.sourceField)
      transformForm.value.targetField = field?.name_item || transformForm.value.sourceField
      transformForm.value.targetComment = field?.metadata_name || ''
    }
  }

  const openTransformConfig = (node: FlowNode) => {
    const cfg = node.config || {}
    const params = parseJson(cfg.params)
    transformForm.value = {
      dataset: cfg.dataset || '',
      datasetName: cfg.datasetName || '',
      sourceField: cfg.sourceField || '',
      sourceName: cfg.sourceName || '',
      transformType: cfg.transformType || 'format',
      writeMode: cfg.writeMode || 'replace',
      targetField: cfg.targetField || '',
      targetComment: cfg.targetComment || '',
      castType: params.castType || 'NUMBER',
      formatOp: params.op || 'strip',
      pattern: params.pattern || '',
      replacement: params.replacement || '',
      factor: params.factor ?? 1,
      offset: params.offset ?? 0,
      decimals: params.decimals ?? 2,
      mappingText: params.mapping || '',
      fromFormat: params.fromFormat || 'yyyy/mm/dd hh24:mi:ss',
      toFormat: params.toFormat || 'yyyy-mm-dd hh24:mi:ss'
    }
    transformNodeId.value = node.id
    metadataOptions.value = []
    transformDialogVisible.value = true
    loadDatasets()
    if (cfg.dataset) loadMetadata(cfg.dataset)
  }

  const buildTransformParams = () => {
    const form = transformForm.value
    switch (form.transformType) {
      case 'type':
        return { castType: form.castType }
      case 'format':
        return form.formatOp === 'regex'
          ? { op: 'regex', pattern: form.pattern, replacement: form.replacement }
          : { op: form.formatOp }
      case 'unit':
        return { factor: Number(form.factor), offset: Number(form.offset), decimals: Number(form.decimals) }
      case 'map':
        return { mapping: form.mappingText }
      case 'date':
        return { fromFormat: form.fromFormat, toFormat: form.toFormat }
      case 'precision':
        return { decimals: Number(form.decimals) }
      default:
        return {}
    }
  }

  const confirmTransformConfig = () => {
    const form = transformForm.value
    if (!form.dataset) {
      ElMessage.warning('请选择目标资料集')
      return
    }
    if (!form.sourceField) {
      ElMessage.warning('请选择源字段')
      return
    }
    if (form.writeMode === 'append' && !String(form.targetField || '').trim()) {
      ElMessage.warning('冗余新增字段时请填写目标字段名')
      return
    }
    if (form.transformType === 'map' && !String(form.mappingText || '').trim()) {
      ElMessage.warning('请填写编码映射关系')
      return
    }
    const field = metadataOptions.value.find((item) => item.value === form.sourceField)
    const node = nodes.value.find((n) => n.id === transformNodeId.value)
    if (node) {
      node.config = {
        dataset: form.dataset,
        datasetName: form.datasetName || datasetOptions.value.find((item) => item.value === form.dataset)?.label || '',
        sourceField: form.sourceField,
        sourceName: field?.metadata_name || form.sourceName || '',
        transformType: form.transformType,
        writeMode: form.writeMode,
        targetField: form.writeMode === 'append' ? form.targetField.trim() : (field?.name_item || form.sourceField),
        targetComment: form.writeMode === 'append' ? form.targetComment : (field?.metadata_name || ''),
        params: buildTransformParams()
      }
    }
    transformDialogVisible.value = false
  }

  const openAnomalyConfig = (node: FlowNode) => {
    const cfg = node.config || {}
    const params = parseJson(cfg.params)
    anomalyForm.value = {
      dataset: cfg.dataset || '',
      datasetName: cfg.datasetName || '',
      fieldCode: cfg.fieldCode || '',
      fieldName: cfg.fieldName || '',
      detectType: cfg.detectType || 'not_null',
      groupByCode: cfg.groupByCode || params.groupBy || '',
      handleMode: cfg.handleMode || 'mark',
      markField: cfg.markField || 'IS_ANOMALY',
      anomalyType: cfg.anomalyType || '',
      nullAction: cfg.nullAction || 'mark',
      minValue: params.min ?? null,
      maxValue: params.max ?? null,
      enumValues: params.values || '',
      sigma: params.sigma ?? 3,
      factor: params.factor ?? 1.5,
      fillValue: params.fillValue || '',
      prompt: params.prompt || '',
      ruleId: params.ruleId || cfg.ruleId || '',
      ruleName: cfg.ruleName || ''
    }
    anomalyNodeId.value = node.id
    metadataOptions.value = []
    anomalyDialogVisible.value = true
    loadDatasets()
    if (cfg.dataset) loadMetadata(cfg.dataset)
    loadAnomalyRules()
  }

  const buildAnomalyParams = () => {
    const form = anomalyForm.value
    const groupBy = form.groupByCode || ''
    switch (form.detectType) {
      case 'not_null':
        return form.nullAction === 'fill' ? { handle: 'fill', fillValue: form.fillValue } : {}
      case 'range':
        return { min: form.minValue, max: form.maxValue, groupBy }
      case 'enum':
        return { values: form.enumValues }
      case 'duplicate':
        return { groupBy }
      case 'three_sigma':
        return { sigma: Number(form.sigma), groupBy }
      case 'boxplot':
        return { factor: Number(form.factor), groupBy }
      case 'llm':
        return { prompt: form.prompt }
      case 'complex':
        return { ruleId: form.ruleId }
      default:
        return {}
    }
  }

  const confirmAnomalyConfig = () => {
    const form = anomalyForm.value
    if (!form.dataset) {
      ElMessage.warning('请选择目标资料集')
      return
    }
    if (!form.fieldCode) {
      ElMessage.warning('请选择检测字段')
      return
    }
    if (form.detectType === 'range' && form.minValue == null && form.maxValue == null) {
      ElMessage.warning('请至少填写值域下限或上限')
      return
    }
    if (form.detectType === 'enum' && !String(form.enumValues || '').trim()) {
      ElMessage.warning('请填写合法枚举值')
      return
    }
    if (form.detectType === 'not_null' && form.nullAction === 'fill' && String(form.fillValue || '') === '') {
      ElMessage.warning('请填写填充值')
      return
    }
    if (form.detectType === 'llm' && !String(form.prompt || '').trim()) {
      ElMessage.warning('请填写大模型清洗提示词')
      return
    }
    if (form.detectType === 'complex' && !form.ruleId) {
      ElMessage.warning('请选择要执行的异常检测规则')
      return
    }
    const field = metadataOptions.value.find((item) => item.value === form.fieldCode)
    const node = nodes.value.find((n) => n.id === anomalyNodeId.value)
    if (node) {
      node.config = {
        dataset: form.dataset,
        datasetName: form.datasetName || datasetOptions.value.find((item) => item.value === form.dataset)?.label || '',
        fieldCode: form.fieldCode,
        fieldName: field?.metadata_name || field?.name_item || form.fieldCode,
        detectType: form.detectType,
        groupByCode: form.groupByCode,
        handleMode: form.handleMode,
        markField: form.markField || 'IS_ANOMALY',
        anomalyType: form.anomalyType,
        nullAction: form.nullAction,
        ruleId: form.ruleId,
        ruleName: anomalyRuleOptions.value.find((r) => r.value === form.ruleId)?.label || '',
        params: buildAnomalyParams()
      }
      // 节点标题同步检测方法，画布上直接可见
      node.label = `异常检测·${detectTypeLabel(form.detectType)}`
    }
    anomalyDialogVisible.value = false
  }

  /** 保存格式转换流程（支持简单配置 / 服务+大模型 / 复杂规则三种模式） */
  const saveTransformFlow = async () => {
    const ruleNodes = nodes.value.filter((n) => n.type === 'rule')
    const dasNodes = nodes.value.filter((n) => n.type === 'das')
    const llmNode = nodes.value.find((n) => n.type === 'llm')
    const transformNode = nodes.value.find((n) => n.type === 'transform')

    let summary: Record<string, any>
    if (ruleNodes.length > 0) {
      const unconfigured = ruleNodes.find((n) => !n.config || !n.config.ruleId)
      if (unconfigured) {
        ElMessage.warning('「复杂规则」节点未绑定规则，请从右侧构件库重新拖入')
        return
      }
      summary = {
        dataset_id: '',
        dataset_name: 'flight_control_data',
        transform_type: 'complex',
        source_field: '',
        target_field: '',
        target_comment: '',
        write_mode: '',
        param_json: ''
      }
    } else if (llmNode) {
      if (!dasNodes.length) {
        ElMessage.warning('使用大模型清洗时，请添加并配置「服务」节点')
        return
      }
      if (!dasNodes[0].config || (!dasNodes[0].config.generic && !dasNodes[0].config.host)) {
        ElMessage.warning('请双击「服务」节点完成配置（数据集与元数据字段）')
        return
      }
      if (!llmNode.config) {
        ElMessage.warning('请双击「大模型」节点配置提示词与模型')
        return
      }
      summary = {
        dataset_id: '',
        dataset_name: dasNodes[0].config?.host || dasNodes[0].config?.datasetName || '',
        transform_type: 'llm',
        source_field: '',
        target_field: '',
        target_comment: '',
        write_mode: '',
        param_json: ''
      }
    } else {
      if (dasNodes.length > 0) {
        ElMessage.warning('已添加「服务」节点，请再添加「大模型」节点，或删除服务节点后使用简单配置')
        return
      }
      if (!transformNode || !transformNode.config) {
        ElMessage.warning('「格式转换」节点未配置，请双击节点完成配置后再保存')
        return
      }
      const cfg = transformNode.config
      summary = {
        dataset_id: cfg.dataset,
        dataset_name: cfg.datasetName,
        transform_type: cfg.transformType,
        source_field: cfg.sourceField,
        target_field: cfg.targetField,
        target_comment: cfg.targetComment,
        write_mode: cfg.writeMode,
        param_json: JSON.stringify(cfg.params || {})
      }
    }

    saving.value = true
    try {
      await request.post({
        url: '/data/TransformFlowSave',
        data: {
          flow_id: flowKey.value,
          flow_name: flowName.value.trim(),
          description: flowDesc.value,
          flow_json: buildFlowJson(),
          ...summary
        }
      })
      ElMessage.success('流程保存成功')
      emit('saved')
    } catch {
      // 请求层已统一提示错误
    } finally {
      saving.value = false
    }
  }

  /** 保存异常检测流程（支持简单配置 / 服务+大模型 / 复杂规则三种模式） */
  const saveAnomalyFlow = async () => {
    const ruleNodes = nodes.value.filter((n) => n.type === 'rule')
    const dasNodes = nodes.value.filter((n) => n.type === 'das')
    const llmNode = nodes.value.find((n) => n.type === 'llm')
    const anomalyNode = nodes.value.find((n) => n.type === 'anomaly')

    let summary: Record<string, any>
    if (ruleNodes.length > 0) {
      const unconfigured = ruleNodes.find((n) => !n.config || !n.config.ruleId)
      if (unconfigured) {
        ElMessage.warning('「复杂规则」节点未绑定规则，请从右侧构件库重新拖入')
        return
      }
      summary = {
        dataset_id: '',
        dataset_name: 'flight_control_data',
        detect_type: 'complex',
        field_code: '',
        field_name: '复杂规则清洗',
        param_json: ''
      }
    } else if (llmNode) {
      if (!dasNodes.length) {
        ElMessage.warning('使用大模型清洗时，请添加并配置「服务」节点')
        return
      }
      if (!dasNodes[0].config || (!dasNodes[0].config.generic && !dasNodes[0].config.host)) {
        ElMessage.warning('请双击「服务」节点完成配置（数据集与元数据字段）')
        return
      }
      if (!llmNode.config) {
        ElMessage.warning('请双击「大模型」节点配置提示词与模型')
        return
      }
      summary = {
        dataset_id: '',
        dataset_name: dasNodes[0].config?.host || dasNodes[0].config?.datasetName || '',
        detect_type: 'llm',
        field_code: '',
        field_name: '大模型清洗',
        param_json: ''
      }
    } else {
      if (dasNodes.length > 0) {
        ElMessage.warning('已添加「服务」节点，请再添加「大模型」节点，或删除服务节点后使用简单配置')
        return
      }
      if (!anomalyNode || !anomalyNode.config) {
        ElMessage.warning('「异常检测」节点未配置，请双击节点完成配置后再保存')
        return
      }
      const cfg = anomalyNode.config
      summary = {
        dataset_id: cfg.dataset,
        dataset_name: cfg.datasetName,
        detect_type: cfg.detectType,
        field_code: cfg.fieldCode,
        field_name: cfg.fieldName,
        param_json: JSON.stringify(cfg.params || {})
      }
    }

    saving.value = true
    try {
      await request.post({
        url: '/data/AnomalyFlowSave',
        data: {
          flow_id: flowKey.value,
          flow_name: flowName.value.trim(),
          description: flowDesc.value,
          flow_json: buildFlowJson(),
          ...summary
        }
      })
      ElMessage.success('流程保存成功')
      emit('saved')
    } catch {
      // 请求层已统一提示错误
    } finally {
      saving.value = false
    }
  }

  /** 画布节点与连线转流程 JSON */
  const buildFlowJson = () =>
    JSON.stringify({
      nodes: nodes.value.map((n) => ({
        id: n.id,
        type: n.type,
        label: n.label,
        x: n.x,
        y: n.y,
        config: n.config || null
      })),
      edges: edges.value
    })

  /** 智慧应用中心数据编排：保存为页面槽位可绑定的数据流程 */
  const saveOrchestrationFlow = async () => {
    if (!flowType.value) {
      ElMessage.warning('请在右下角属性中选择流程输出组件')
      return
    }
    saving.value = true
    try {
      await request.post({
        url: '/data/DataFlowSave',
        data: {
          flow_id: flowKey.value,
          flow_name: flowName.value.trim(),
          flow_type: flowType.value,
          dataset_id: flowDataset.value,
          domain: '研发过程管理域',
          description: flowDesc.value,
          flow_json: JSON.stringify({
            nodes: nodes.value.map((n) => ({
              id: n.id,
              type: n.type,
              label: n.label,
              x: n.x,
              y: n.y,
              config: n.config || null
            })),
            edges: edges.value
          }),
          output_schema_json: {
            componentId: flowType.value,
            outputKey: `${String(flowType.value).replace('cmp_', '')}_result`,
            fields: ['taskId', 'planNode', 'taskType', 'riskScore', 'overdueDays']
          }
        }
      })
      ElMessage.success('数据编排流程保存成功，可在「应用与页面配置」结果页中绑定')
      emit('saved')
    } catch {
      // 请求层已统一提示错误
    } finally {
      saving.value = false
    }
  }

  /** 保存数据加工流程：SQL加工节点生成查询 SQL，服务节点通过通用接口写入所选数据集 */
  const saveProcessFlow = async () => {
    normalizeFlowEndpoints()
    const sqlNodes = nodes.value.filter((n) => n.type === 'sql_process')
    if (!sqlNodes.length) {
      ElMessage.warning('请从右侧构件库「数据加工」目录拖入「SQL加工」节点')
      return
    }
    const unconfigured = sqlNodes.find((n) => !n.config?.sql)
    if (unconfigured) {
      ElMessage.warning('「SQL加工」节点尚未生成 SQL，请双击节点完成配置')
      return
    }
    const saveService = nodes.value.find(
      (n) => n.type === 'das' && n.config?.generic && n.config.operation === 'save'
    )
    if (!saveService) {
      ElMessage.warning('请从左侧拖入「服务」节点并双击配置为「保存」（选择数据集与元数据字段）')
      return
    }
    const sqlConfig = sqlNodes[0].config || {}
    const tableNames = (sqlConfig.tables || []).map((t: any) => t.name).join(' + ').slice(0, 1000)
    saving.value = true
    try {
      await request.post({
        url: '/data/ProcessFlowSave',
        data: {
          flow_id: flowKey.value,
          flow_name: flowName.value.trim(),
          description: flowDesc.value,
          flow_json: buildFlowJson(),
          dataset_id: sqlConfig.datasource || '',
          dataset_name: sqlConfig.datasource || '',
          dedup_strategy: 'sql',
          dedup_fields: tableNames,
          keep_strategy: '',
          clean_table: saveService.config?.datasetName || saveService.config?.dataset || ''
        }
      })
      ElMessage.success('流程保存成功')
      emit('saved')
    } catch {
      // 请求层已统一提示错误
    } finally {
      saving.value = false
    }
  }

  /** 保存流程 */
  const saveFlow = async () => {
    if (!flowName.value.trim()) {
      ElMessage.warning('请在右下角属性中填写流程名称')
      return
    }
    // 保存前确保开始/结束节点与连线完整
    normalizeFlowEndpoints()
    if (isOrchestration.value) {
      await saveOrchestrationFlow()
      return
    }
    if (props.flowApi === 'process') {
      await saveProcessFlow()
      return
    }
    if (props.mode === 'transform') {
      await saveTransformFlow()
      return
    }
    if (props.mode === 'anomaly') {
      await saveAnomalyFlow()
      return
    }
    const cleanNodes = nodes.value.filter((n) => n.type === 'clean')
    const ruleNodes = nodes.value.filter((n) => n.type === 'rule')
    const serviceNode = nodes.value.find((n) => n.type === 'das')
    const llmNode = nodes.value.find((n) => n.type === 'llm')

    if (cleanNodes.length > 0 && ruleNodes.length > 0) {
      ElMessage.warning('暂不支持将「复杂规则」与「选择清洗数据」节点放在同一流程中')
      return
    }

    let summary: Record<string, any>
    if (ruleNodes.length > 0) {
      // 复杂规则流程：上传的 jar 对 flight_control_data 执行清洗
      const unconfigured = ruleNodes.find((n) => !n.config || !n.config.ruleId)
      if (unconfigured) {
        ElMessage.warning('「复杂规则」节点未绑定规则，请从右侧构件库重新拖入')
        return
      }
      summary = {
        dataset_id: '',
        dataset_name: 'flight_control_data',
        dedup_strategy: 'complex',
        dedup_fields: '',
        keep_strategy: ''
      }
    } else if (cleanNodes.length > 0) {
      // 资料集去重流程
      const unconfigured = cleanNodes.find((n) => !n.config || !n.config.dataset)
      if (unconfigured) {
        ElMessage.warning('「选择清洗数据」节点未配置，请双击节点完成配置后再保存')
        return
      }
      const mainConfig = cleanNodes[0].config!
      summary = {
        dataset_id: mainConfig.dataset,
        dataset_name: mainConfig.datasetName,
        dedup_strategy: mainConfig.dedupStrategy,
        dedup_fields: (mainConfig.metadata || []).join(','),
        keep_strategy: mainConfig.keepStrategy
      }
    } else {
      // 服务调用 + 大模型清洗流程
      if (!serviceNode || !llmNode) {
        ElMessage.warning('请添加「选择清洗数据」节点，或同时添加「服务」与「大模型」节点')
        return
      }
      if (!serviceNode.config || (!serviceNode.config.generic && !serviceNode.config.host)) {
        ElMessage.warning('请双击「服务」节点完成配置（数据集与元数据字段）')
        return
      }
      if (!llmNode.config) {
        ElMessage.warning('请双击「大模型」节点配置提示词与模型')
        return
      }
      summary = {
        dataset_id: '',
        dataset_name: serviceNode.config.datasetName || serviceNode.config.host || '',
        dedup_strategy: 'llm',
        dedup_fields: '',
        keep_strategy: ''
      }
    }

    saving.value = true
    try {
      await request.post({
        url: props.flowApi === 'process' ? '/data/ProcessFlowSave' : '/data/DedupFlowSave.json',
        data: {
          flow_id: flowKey.value,
          flow_name: flowName.value.trim(),
          description: flowDesc.value,
          flow_json: JSON.stringify({
            nodes: nodes.value.map((n) => ({
              id: n.id,
              type: n.type,
              label: n.label,
              x: n.x,
              y: n.y,
              config: n.config || null
            })),
            edges: edges.value
          }),
          ...summary
        }
      })
      ElMessage.success('流程保存成功')
      emit('saved')
    } catch {
      // 请求层已统一提示错误
    } finally {
      saving.value = false
    }
  }

  const onToolbarClick = (item: any) => {
    if (item.title === '保存') {
      saveFlow()
    }
  }

  /** 补全开始/结束节点与连线（兼容历史规则或外部创建的流程） */
  const normalizeFlowEndpoints = () => {
    const execNodes = nodes.value.filter((n) => n.type !== 'start' && n.type !== 'end')
    const minX = execNodes.length ? Math.min(...execNodes.map((n) => n.x)) : 380
    const maxX = execNodes.length ? Math.max(...execNodes.map((n) => n.x)) : 380
    const baseY = execNodes.length ? execNodes[0].y : 127
    const nextId = () => {
      let id = `node_${nodeSeq++}`
      while (nodes.value.some((n) => n.id === id)) {
        id = `node_${nodeSeq++}`
      }
      return id
    }

    let start = nodes.value.find((n) => n.type === 'start')
    let end = nodes.value.find((n) => n.type === 'end')
    if (!start) {
      start = {
        id: nextId(),
        type: 'start',
        label: '开始',
        x: Math.max(20, minX - 220),
        y: baseY + 13,
        shape: 'circle',
        color: '#52c41a',
        icon: 'start'
      }
      nodes.value.unshift(start)
    }
    if (!end) {
      end = {
        id: nextId(),
        type: 'end',
        label: '结束',
        x: maxX + 220,
        y: baseY + 13,
        shape: 'circle',
        color: '#f5222d',
        icon: 'end'
      }
      nodes.value.push(end)
    }

    const execs = nodes.value
      .filter((n) => n.type !== 'start' && n.type !== 'end')
      .sort((a, b) => a.x - b.x)
    if (execs.length === 0) {
      if (!edges.value.some((e) => e.source === start!.id && e.target === end!.id)) {
        edges.value.push({ id: `edge_${Date.now()}_s`, source: start.id, target: end.id })
      }
      return
    }
    if (edges.value.length === 0) {
      let prev = start.id
      execs.forEach((node, index) => {
        edges.value.push({ id: `edge_${Date.now()}_${index}`, source: prev, target: node.id })
        prev = node.id
      })
      edges.value.push({ id: `edge_${Date.now()}_e`, source: prev, target: end.id })
      return
    }

    const hasIncoming = (id: string) => edges.value.some((e) => e.target === id)
    const hasOutgoing = (id: string) => edges.value.some((e) => e.source === id)
    const head = execs.find((n) => !hasIncoming(n.id)) || execs[0]
    const tail = [...execs].reverse().find((n) => !hasOutgoing(n.id)) || execs[execs.length - 1]
    if (!hasOutgoing(start.id)) {
      edges.value.push({ id: `edge_${Date.now()}_hs`, source: start.id, target: head.id })
    }
    if (!hasIncoming(end.id)) {
      edges.value.push({ id: `edge_${Date.now()}_te`, source: tail.id, target: end.id })
    }
  }

  /** 编辑流程：回显已保存的节点与连线 */
  const openFlow = (flow: any) => {
    let json: any = flow?.flow_json || {}
    if (typeof json === 'string') {
      try {
        json = JSON.parse(json)
      } catch {
        json = {}
      }
    }
    flowKey.value = flow?.flow_id || `bizProcess_${Date.now()}`
    flowName.value = flow?.flow_name || '新建流程'
    flowDesc.value = flow?.description || ''
    // 打开流程时重置画布平移
    panX.value = 0
    panY.value = 0
    if (isOrchestration.value) {
      if (flow?.flow_type) flowType.value = flow.flow_type
      if (flow?.dataset_id) flowDataset.value = flow.dataset_id
    }

    const loaded: FlowNode[] = []
    const rawNodes = Array.isArray(json.nodes) ? json.nodes : []
    let maxSeq = 0
    rawNodes.forEach((item: any, index: number) => {
      let palette = palettes.find((p) => p.type === item.type)
      // 复杂规则节点不在静态图标清单中，按已保存的节点配置还原
      if (!palette && item.type === 'rule') {
        palette = {
          type: 'rule',
          label: item.label || item.config?.ruleName || '复杂规则',
          shape: 'rect',
          color: '#1677ff',
          icon: 'custom'
        }
      }
      // 格式转换 / 异常检测业务节点不在静态图标清单中，按模式还原
      if (!palette && (item.type === 'transform' || item.type === 'anomaly')) {
        // 数据编排演示节点沿用去重节点的图标风格：复杂/简单规则用齿轮，大模型用大模型图标
        const demoNode = String(item.id || '').startsWith('demo_')
        const demoLlm = demoNode && String(item.label || '').includes('大模型')
        palette = {
          type: item.type,
          label: item.label || (item.type === 'transform' ? '格式转换' : '异常检测'),
          shape: 'rect',
          color: '#1677ff',
          icon: demoLlm ? 'llm' : (demoNode ? 'custom' : 'clean')
        }
      }
      // 数据加工节点还原
      if (!palette && item.type === 'sql_process') {
        palette = PROCESS_NODES.sql_process
      }
      // 数据编排历史节点类型映射：数据源/结果→服务节点、指标计算→大模型节点，双击可打开真实接口/提示词配置
      if (!palette && isOrchestration.value) {
        const alias = { source: 'das', compute: 'llm', output: 'das' }[item.type] || 'job'
        palette = palettes.find((p) => p.type === alias) || palettes.find((p) => p.type === 'job')
      }
      if (!palette) return
      const id = item.id || `node_${index + 1}`
      const match = /^node_(\d+)$/.exec(id)
      if (match) maxSeq = Math.max(maxSeq, Number(match[1]))
      const x = Number(item.x)
      const y = Number(item.y)
      loaded.push({
        id,
        type: isOrchestration.value && ['source', 'compute', 'output'].includes(item.type)
          ? palette.type
          : item.type,
        label: item.label || palette.label.replace(/\(.+\)$/, ''),
        x: Number.isFinite(x) ? x : 110 + index * 190,
        y: Number.isFinite(y) ? y : index < 2 ? 140 : 260,
        shape: palette.shape as 'circle' | 'rect',
        color: palette.color,
        icon: palette.icon,
        config: item.config || undefined
      })
    })
    nodes.value = loaded.length ? loaded : defaultNodes()
    nodeSeq = Math.max(5, maxSeq + 1)

    const nodeIds = new Set(nodes.value.map((n) => n.id))
    edges.value = (Array.isArray(json.edges) ? json.edges : [])
      .filter((edge: any) => edge && nodeIds.has(edge.source) && nodeIds.has(edge.target))
      .map((edge: any, index: number) => ({
        id: edge.id || `edge_${Date.now()}_${index}`,
        source: edge.source,
        target: edge.target
      }))
    // 兼容旧规则（无画布 JSON）：按平铺字段还原转换/检测节点配置
    if (!loaded.length && props.mode !== 'dedup') {
      const execType = props.mode === 'transform' ? 'transform' : 'anomaly'
      const exec = nodes.value.find((n) => n.type === execType)
      if (exec) {
        exec.config = configFromFlow(flow)
      }
      edges.value = defaultEdges()
    }
    // 历史/外部创建的流程可能缺少开始、结束或连线，统一补全
    normalizeFlowEndpoints()
    selectedNodeId.value = ''
  }

  /** 由规则平铺字段还原节点配置（兼容画布上线前保存的规则） */
  const configFromFlow = (flow: any) => {
    const params = parseJson(flow?.param_json)
    if (props.mode === 'transform') {
      return {
        dataset: flow?.dataset_id || '',
        datasetName: flow?.dataset_name || '',
        sourceField: flow?.source_field || '',
        sourceName: '',
        transformType: flow?.transform_type || 'format',
        writeMode: flow?.write_mode || 'replace',
        targetField: flow?.target_field || '',
        targetComment: flow?.target_comment || '',
        params
      }
    }
    return {
      dataset: flow?.dataset_id || '',
      datasetName: flow?.dataset_name || '',
      fieldCode: flow?.field_code || '',
      fieldName: flow?.field_name || '',
      detectType: flow?.detect_type || 'not_null',
      params
    }
  }

  const parseJson = (value: any) => {
    if (!value) return {}
    if (typeof value === 'object') return value
    try {
      return JSON.parse(value)
    } catch {
      return {}
    }
  }

  /** 新建流程：重置画布与属性 */
  const resetFlow = () => {
    const prefix = props.mode === 'transform' ? 'tf' : props.mode === 'anomaly' ? 'ad' : 'bizProcess'
    flowKey.value = `${prefix}_${Date.now()}`
    flowName.value = props.mode === 'transform' ? '新建格式转换流程'
      : props.mode === 'anomaly' ? '新建异常检测流程'
        : isOrchestration.value ? '新建数据编排流程' : '新建流程'
    flowDesc.value = ''
    if (isOrchestration.value) {
      flowType.value = outputComponents.value[0]?.id || 'cmp_rd_kpi'
      flowDataset.value = 'ds_rd_proc_v1'
    }
    nodes.value = defaultNodes()
    edges.value = defaultEdges()
    nodeSeq = 5
    selectedNodeId.value = ''
    panX.value = 0
    panY.value = 0
  }

  defineExpose({ openFlow, resetFlow })

  /** 点击节点名称：弹框修改节点名称 */
  const renameNode = async (node: FlowNode) => {
    selectedNodeId.value = node.id
    selectedEdgeId.value = ''
    try {
      const { value } = await ElMessageBox.prompt('请输入节点名称', '修改节点名称', {
        inputValue: node.label || '',
        inputPlaceholder: '请输入节点名称',
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputValidator: (val: string) => (val && val.trim() ? true : '节点名称不能为空')
      })
      const name = String(value || '').trim()
      if (name) {
        node.label = name
        ElMessage.success('节点名称已修改')
      }
    } catch {
      // 取消修改
    }
  }

  const openNodeConfig = (node: FlowNode) => {
    if (node.type === 'sql_process') {
      sqlConfigNodeId.value = node.id
      sqlConfig.value = node.config ? JSON.parse(JSON.stringify(node.config)) : null
      sqlConfigVisible.value = true
      return
    }
    if (props.mode === 'transform' && node.type === 'transform') {
      openTransformConfig(node)
      return
    }
    if (props.mode === 'anomaly' && node.type === 'anomaly') {
      openAnomalyConfig(node)
      return
    }
    // 数据编排：作业/分支/事件等普通节点双击打开节点属性，避免无响应
    if (isOrchestration.value && !['start', 'end', 'clean', 'rule', 'das', 'llm'].includes(node.type)) {
      nodeEditId.value = node.id
      nodeEditName.value = node.label
      nodeEditDesc.value = node.config?.description || ''
      nodeEditVisible.value = true
      return
    }
    const rawBase = import.meta.env.BASE_URL
    const base = rawBase.endsWith('/') ? rawBase : `${rawBase}/`
    // 所有画布：服务节点统一使用通用查询 / 保存接口配置
    if (node.type === 'das') {
      serviceConfigNodeId.value = node.id
      const cfg = node.config || {}
      serviceConfig.value = cfg.generic ? cfg : null
      serviceLegacyUrl.value = cfg.generic ? '' : buildLegacyServiceUrl(cfg)
      serviceConfigVisible.value = true
      return
    }
    if (node.type === 'llm') {
      configNodeId.value = node.id
      configDialogTitle.value = '大语言模型配置'
      configDialogWidth.value = '880px'
      configDialogFrameHeight.value = '620px'
      configDialogSrc.value = `${base}pm-config/pmui/component/llm/llmConfigWindow.html`
    } else if (node.type === 'clean') {
      cleanNodeId.value = node.id
      const cfg = node.config || {}
      cleanForm.value = {
        dataset: cfg.dataset || '',
        metadata: Array.isArray(cfg.metadata) ? [...cfg.metadata] : [],
        dedupStrategy: cfg.dedupStrategy || 'exact',
        keepStrategy: cfg.keepStrategy || 'latest'
      }
      metadataOptions.value = []
      cleanDialogVisible.value = true
      loadDatasets()
      if (cfg.dataset) loadMetadata(cfg.dataset)
      return
    } else if (node.type === 'rule') {
      // 复杂规则节点：弹出规则信息（名称 / 分类 / 说明）与可配置参数
      const cfg = node.config || {}
      const detail = ruleInfoMap[cfg.ruleId] || {}
      ruleInfoNodeId.value = node.id
      ruleInfo.value = {
        ruleId: cfg.ruleId || '',
        name: cfg.ruleName || detail.ruleName || node.label || '-',
        category: cfg.category || detail.category || '数据清洗',
        description: cfg.description || detail.description || '暂无规则说明',
        version: cfg.version ? String(cfg.version) : ''
      }
      const params = { ...(cfg.params || {}) }
      if (ruleInfo.value.ruleId === 'seed_dedup_02' && params.threshold == null) {
        params.threshold = 0.85
      }
      if (ruleInfo.value.ruleId === 'seed_transform_02' && !params.dateFormat) {
        params.dateFormat = 'yyyy-MM-dd HH:mm:ss'
      }
      if (ruleInfo.value.ruleId === 'seed_anomaly_02' && !Array.isArray(params.fields)) {
        params.fields = ['device_sn', 'data_ts']
      }
      ruleParams.value = params
      ruleInfoVisible.value = true
      return
    } else {
      return
    }
    configDialogVisible.value = true
  }

  const closeNodeConfig = () => {
    configDialogVisible.value = false
    configDialogSrc.value = ''
  }

  /** 保存数据编排普通节点属性 */
  const saveNodeEdit = () => {
    const node = nodes.value.find((n) => n.id === nodeEditId.value)
    if (!node) return
    node.label = nodeEditName.value.trim() || node.label
    node.config = { ...(node.config || {}), description: nodeEditDesc.value }
    nodeEditVisible.value = false
    ElMessage.success('节点配置已保存')
  }

  /** iframe 加载完成后回填节点已有配置 */
  const onConfigFrameLoad = () => {
    const win: any = configFrame.value?.contentWindow
    const node = nodes.value.find((n) => n.id === configNodeId.value)
    if (!win || !node) return
    const cfg = node.config || {}
    if (node.type === 'llm') {
      const defaults = defaultLlmPrompts()
      const params = [
        { key: 'LLM_MODEL_NAME', value: cfg.model || DEFAULT_LLM_MODEL },
        { key: 'LLM_API_URL', value: cfg.apiUrl || DEFAULT_LLM_API_URL },
        { key: 'LLM_API_KEY', value: cfg.apiKey || DEFAULT_LLM_API_KEY },
        { key: 'LLM_SYSTEM_PROMPT', value: cfg.systemPrompt || defaults.system },
        { key: 'LLM_USER_PROMPT', value: cfg.userPrompt || defaults.user }
      ]
      try {
        if (typeof win.init === 'function') win.init({ params })
      } catch {
        // 页面未就绪时忽略
      }
    } else if (node.type === 'das') {
      const doc: any = win.document
      if (!doc) return
      const setValue = (id: string, value?: string) => {
        if (value == null) return
        const el = doc.getElementById(id)
        if (el) el.value = value
      }
      setValue('httpProtocol', cfg.protocol || 'http://')
      // 新拖入的服务节点 URL 默认为空，由用户自行配置
      setValue('httpHost', cfg.host || '')
      setValue('httpType', cfg.method || 'POST')
      setValue('httpCode', cfg.encoding || 'utf-8')
      setValue('httpGetOption', cfg.getOption || '')
      setValue('httpJsonOption', cfg.jsonOption || '')
    }
  }

  /** 确认弹窗：读取 iframe 中的配置并保存到节点 */
  const confirmNodeConfig = () => {
    const node = nodes.value.find((n) => n.id === configNodeId.value)
    const win: any = configFrame.value?.contentWindow
    if (node && win) {
      if (node.type === 'llm') {
        try {
          const data = typeof win.collectData === 'function' ? win.collectData() : null
          if (data && Array.isArray(data.params)) {
            const flat: Record<string, any> = {}
            data.params.forEach((item: any) => {
              flat[item.key] = item.value
            })
            node.config = {
              params: data.params,
              apiUrl: flat.LLM_API_URL || DEFAULT_LLM_API_URL,
              apiKey: flat.LLM_API_KEY || DEFAULT_LLM_API_KEY,
              model: flat.LLM_MODEL_NAME || DEFAULT_LLM_MODEL,
              systemPrompt: flat.LLM_SYSTEM_PROMPT || '',
              userPrompt: flat.LLM_USER_PROMPT || ''
            }
          }
        } catch {
          // 读取失败时保留原配置
        }
      } else if (node.type === 'das') {
        try {
          const doc: any = win.document
          const valueOf = (id: string) => {
            const el = doc.getElementById(id)
            return el && el.value != null ? String(el.value) : ''
          }
          const readPairs = (selector: string) => {
            const rows: { key: string; value: string }[] = []
            doc.querySelectorAll(selector).forEach((item: any) => {
              const inputs = item.querySelectorAll('input')
              const key = inputs[0]?.value || ''
              const value = inputs[1]?.value || ''
              if (key) rows.push({ key, value })
            })
            return rows
          }
          node.config = {
            protocol: valueOf('httpProtocol') || 'http://',
            host: valueOf('httpHost'),
            method: valueOf('httpType') || 'GET',
            encoding: valueOf('httpCode') || 'utf-8',
            params: readPairs('#addOptionsBox .http-option-item'),
            headers: readPairs('#addHeadersBox .http-option-item'),
            getOption: valueOf('httpGetOption'),
            jsonOption: valueOf('httpJsonOption')
          }
        } catch {
          // 读取失败时保留原配置
        }
      }
    }
    closeNodeConfig()
  }
</script>

<template>
  <div v-if="visible" class="process-editor">
    <!-- 标题栏 -->
    <div class="pe-titlebar">
      <span class="pe-title">{{ isDedup || isOrchestration ? '流程编辑窗口' : props.mode === 'transform' ? '格式转换流程编辑' : '异常检测流程编辑' }}</span>
      <el-icon class="pe-close" @click="close"><Close /></el-icon>
    </div>

    <!-- 工具栏 -->
    <div class="pe-toolbar">
      <button class="pe-new" @click="resetFlow">新建流程</button>
      <button
        v-for="(item, index) in toolbarIcons"
        :key="index"
        class="pe-tool"
        :title="item.title"
        :disabled="saving && item.title === '保存'"
        @click="onToolbarClick(item)"
      >
        <img
          class="pe-tool-img"
          :src="iconUrl(item.icon)"
          :alt="item.title"
          :style="{ transform: `${item.flip ? 'scaleX(-1) ' : ''}rotate(${item.rotate || 0}deg)` }"
          draggable="false"
        />
      </button>
      <span class="pe-sep"></span>
      <button class="pe-tool" title="放大" @click="zoomIn">
        <el-icon><ZoomIn /></el-icon>
      </button>
      <button class="pe-tool" title="缩小" @click="zoomOut">
        <el-icon><ZoomOut /></el-icon>
      </button>
    </div>

    <!-- 主体 -->
    <div class="pe-body">
      <!-- 左侧：工具 + 节点图标（风格对齐真实流程编辑器） -->
      <div class="pe-palette">
        <div
          v-for="tool in tools"
          :key="tool.key"
          class="pe-palette-item"
          :class="{ 'is-active': activeTool === tool.key }"
          :title="tool.label"
          @click="activeTool = tool.key"
        >
          <img class="pe-palette-img" :src="iconUrl(tool.icon)" :alt="tool.label" draggable="false" />
        </div>

        <div class="pe-palette-divider"></div>

        <div
          v-for="palette in palettes"
          :key="palette.type"
          class="pe-palette-item pe-palette-item--node"
          :title="palette.label"
          draggable="true"
          @dragstart="onDragStart($event, palette)"
          @dblclick="onPaletteDblClick(palette)"
        >
          <img class="pe-palette-img" :src="iconUrl(palette.icon)" :alt="palette.label" draggable="false" />
        </div>
      </div>

      <!-- 画布 -->
      <div
        ref="canvasWrap"
        class="pe-canvas-wrap"
        :class="{ 'is-panning': panning }"
        @dragover.prevent
        @drop="onDrop"
        @mousedown="onCanvasDown"
        @click="onCanvasClick"
      >
        <div
          class="pe-canvas"
          :style="{ transform: `translate(${panX}px, ${panY}px) scale(${scale})` }"
        >
          <!-- 连线层 -->
          <svg class="pe-edges" width="4000" height="4000">
            <defs>
              <marker
                id="pe-arrow"
                viewBox="0 0 10 10"
                refX="9"
                refY="5"
                markerWidth="7"
                markerHeight="7"
                orient="auto-start-reverse"
              >
                <path d="M 0 0 L 10 5 L 0 10 z" fill="#7a9bb8" />
              </marker>
            </defs>
            <g v-for="edge in edges" :key="edge.id">
              <path
                :d="edgePath(edge)"
                fill="none"
                :stroke="selectedEdgeId === edge.id ? '#36B4BD' : '#7a9bb8'"
                :stroke-width="selectedEdgeId === edge.id ? 2.6 : 1.6"
                marker-end="url(#pe-arrow)"
                class="pe-edge"
              />
              <path
                :d="edgePath(edge)"
                fill="none"
                stroke="transparent"
                stroke-width="14"
                class="pe-edge-hit"
                @click.stop="selectEdge(edge)"
              />
            </g>
            <path
              v-if="connectState"
              :d="tempEdgePath"
              fill="none"
              stroke="#1677ff"
              stroke-width="1.6"
              stroke-dasharray="5 4"
            />
          </svg>

          <!-- 节点 -->
          <div
            v-for="node in nodes"
            :key="node.id"
            class="pe-node"
            :class="[
              node.shape === 'circle' ? 'pe-node--circle' : 'pe-node--rect',
              { 'is-selected': selectedNodeId === node.id }
            ]"
            :style="{ left: node.x + 'px', top: node.y + 'px' }"
            @mousedown.prevent="onNodeDown($event, node)"
            @click.stop="selectedNodeId = node.id; selectedEdgeId = ''"
            @dblclick.stop="openNodeConfig(node)"
          >
            <!-- 圆形节点 -->
            <template v-if="node.shape === 'circle'">
              <div class="pe-node__circle" :style="{ background: node.color }">
                <el-icon v-if="node.type === 'start'"><VideoPlay /></el-icon>
                <span v-else class="pe-node__square"></span>
              </div>
              <div
                class="pe-node__label"
                title="点击修改节点名称"
                @mousedown.stop
                @click.stop="renameNode(node)"
              >{{ node.label }}</div>
            </template>

            <!-- 矩形节点 -->
            <template v-else>
              <div class="pe-node__rect">
                <img class="pe-node__rect-icon" :src="iconUrl(node.icon)" :alt="node.label" draggable="false" />
                <span
                  class="pe-node__rect-label"
                  title="点击修改节点名称"
                  @mousedown.stop
                  @click.stop="renameNode(node)"
                >{{ node.label }}</span>
              </div>
              <div class="pe-node__id">{{ node.id }}</div>
            </template>

            <!-- 连线端口 -->
            <span class="pe-port pe-port--in" :style="{ top: (node.shape === 'circle' ? 15 : 20) + 'px' }"></span>
            <span
              class="pe-port pe-port--out"
              role="button"
              :aria-label="`从${node.label}连线`"
              :style="{ top: (node.shape === 'circle' ? 15 : 20) + 'px' }"
              title="拖拽连线到目标节点"
              @mousedown.stop="onPortDown($event, node)"
            ></span>
          </div>
        </div>

        <!-- 缩略图 -->
        <div class="pe-minimap">
          <span
            v-for="node in nodes"
            :key="node.id"
            class="pe-minimap__dot"
            :style="{
              left: Math.min(92, 4 + (node.x / 1100) * 100) + '%',
              top: Math.min(82, 8 + (node.y / 900) * 80) + '%',
              background: node.color
            }"
          ></span>
          <span class="pe-minimap__view"></span>
        </div>

        <!-- 缩放控制 -->
        <div class="pe-zoom">
          <button class="pe-zoom__btn" @click.stop="zoomOut">−</button>
          <span class="pe-zoom__value">{{ Math.round(scale * 100) }}%</span>
          <button class="pe-zoom__btn" @click.stop="zoomIn">+</button>
        </div>
      </div>

      <!-- 右侧面板 -->
      <div class="pe-right">
        <div class="pe-panel-head">
          <el-icon><Grid /></el-icon>
          <span>构件库</span>
        </div>
        <div class="pe-search">
          <el-input v-model="keyword" placeholder="请输入关键字" size="small" />
          <div class="pe-search-actions">
            <span @click="loadComponentTree"><el-icon><Search /></el-icon> 查询</span>
            <span @click="loadComponentTree"><el-icon><Refresh /></el-icon> 刷新</span>
            <span><el-icon><Delete /></el-icon> 删除</span>
          </div>
        </div>
        <div class="pe-tree">
          <el-tree
            :data="componentTree"
            :props="{ label: 'label', children: 'children' }"
            node-key="id"
            default-expand-all
            :expand-on-click-node="false"
          >
            <template #default="{ data }">
              <span
                class="pe-tree-node"
                :draggable="!!data.rule || !!data.processNode"
                :title="data.rule ? '拖拽到画布中添加复杂规则节点' : data.processNode ? '拖拽到画布中添加数据加工节点' : ''"
                @dragstart="data.rule ? onTreeDragStart($event, data.rule) : data.processNode ? onProcessNodeDragStart($event, data.processNode) : undefined"
              >
                <el-icon v-if="data.children" class="pe-tree-node__folder"><Folder /></el-icon>
                <el-icon v-else class="pe-tree-node__doc"><Document /></el-icon>
                <span>{{ data.label }}</span>
              </span>
            </template>
          </el-tree>
        </div>
        <div class="pe-panel-head pe-panel-head--prop">
          <el-icon><Setting /></el-icon>
          <span>属性</span>
        </div>
        <div class="pe-flow-prop">
          <div v-if="selectedNodeId" class="pe-prop-row">
            <span>节点ID</span><b>{{ selectedNodeId }}</b>
          </div>
          <div class="pe-prop-field">
            <label>Key:</label>
            <el-input v-model="flowKey" size="small" disabled />
          </div>
          <div class="pe-prop-field">
            <label>名称:</label>
            <el-input v-model="flowName" size="small" placeholder="请输入流程名称" />
          </div>
          <div v-if="isOrchestration" class="pe-prop-field">
            <label>输出组件:</label>
            <el-select v-model="flowType" size="small" style="width: 100%" placeholder="选择结果页组件">
              <el-option
                v-for="comp in outputComponents"
                :key="comp.id"
                :label="`${comp.name}（${comp.id}）`"
                :value="comp.id"
              />
            </el-select>
          </div>
          <div v-if="isOrchestration" class="pe-prop-field">
            <label>数据源:</label>
            <el-select v-model="flowDataset" size="small" style="width: 100%">
              <el-option label="研发过程_计划与任务_治理v2" value="ds_rd_proc_v1" />
              <el-option label="研发过程_原始集" value="ds_rd_proc_raw_v1" />
              <el-option label="研发过程_异常集" value="ds_rd_proc_anom_v1" />
            </el-select>
          </div>
          <div class="pe-prop-field pe-prop-field--desc">
            <label>说明:</label>
            <el-input
              v-model="flowDesc"
              type="textarea"
              :rows="6"
              resize="none"
              placeholder="请输入该流程的功能或业务描述和在什么情况下使用。"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- 底部页签 -->
    <div class="pe-footer">
      <span class="pe-tab" :class="{ active: activeTab === 'design' }" @click="activeTab = 'design'">设计</span>
      <span class="pe-tab" :class="{ active: activeTab === 'text' }" @click="activeTab = 'text'">文本</span>
    </div>

    <!-- 数据编排普通节点属性弹窗 -->
    <el-dialog v-model="nodeEditVisible" title="节点配置" width="460px" append-to-body destroy-on-close>
      <el-form label-width="82px" size="small">
        <el-form-item label="节点名称">
          <el-input v-model="nodeEditName" placeholder="请输入节点名称" />
        </el-form-item>
        <el-form-item label="节点说明">
          <el-input v-model="nodeEditDesc" type="textarea" :rows="4" placeholder="描述该节点的业务处理逻辑" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="nodeEditVisible = false">取消</el-button>
        <el-button size="small" type="primary" @click="saveNodeEdit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 复杂规则信息弹窗：双击规则节点查看规则名称 / 分类 / 规则说明 -->
    <el-dialog v-model="ruleInfoVisible" title="复杂规则信息" width="500px" append-to-body destroy-on-close>
      <el-form label-width="82px" size="small">
        <el-form-item label="规则名称">
          <span class="rule-info-text">{{ ruleInfo.name }}</span>
        </el-form-item>
        <el-form-item label="分类">
          <el-tag size="small" effect="plain">{{ ruleInfo.category }}</el-tag>
        </el-form-item>
        <el-form-item v-if="ruleInfo.ruleId === 'seed_dedup_02'" label="相似度阈值">
          <el-input-number v-model="ruleParams.threshold" :min="0.5" :max="1" :step="0.01"
            :precision="2" size="small" controls-position="right" />
          <span class="rule-param-hint">默认 0.85，相似度达到阈值的记录视为重复</span>
        </el-form-item>
        <el-form-item v-else-if="ruleInfo.ruleId === 'seed_transform_02'" label="日期转换格式">
          <el-select v-model="ruleParams.dateFormat" size="small" style="width: 220px">
            <el-option v-for="f in DATE_FORMAT_OPTIONS" :key="f" :label="f" :value="f" />
          </el-select>
        </el-form-item>
        <el-form-item v-else-if="ruleInfo.ruleId === 'seed_anomaly_02'" label="检测字段">
          <el-select v-model="ruleParams.fields" multiple collapse-tags collapse-tags-tooltip
            size="small" style="width: 100%" placeholder="选择需要检测的关键字段">
            <el-option v-for="f in NULL_CHECK_FIELDS" :key="f" :label="f" :value="f" />
          </el-select>
        </el-form-item>
        <el-form-item label="规则说明">
          <div class="rule-info-desc">{{ ruleInfo.description }}</div>
        </el-form-item>
        <el-form-item v-if="ruleInfo.version" label="版本">
          <span class="rule-info-text">v{{ ruleInfo.version }}</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="ruleInfoVisible = false">关闭</el-button>
        <el-button v-if="ruleHasParams" size="small" type="primary" @click="saveRuleInfo">保存参数</el-button>
      </template>
    </el-dialog>

    <!-- 节点配置弹窗（内容与外观均复制自真实流程编辑器） -->
    <teleport to="body">
      <div v-if="configDialogVisible" class="cd-mask" @mousedown.self="closeNodeConfig">
        <div class="cd-window" :style="{ width: configDialogWidth }">
          <div class="cd-titlebar">
            <span class="cd-title">{{ configDialogTitle }}</span>
            <span class="cd-close" @click="closeNodeConfig">✕</span>
          </div>
          <div class="cd-body cd-body--frame">
            <iframe
              v-if="configDialogVisible"
              ref="configFrame"
              :src="configDialogSrc"
              class="pe-config-frame"
              :style="{ height: configDialogFrameHeight }"
              frameborder="0"
              @load="onConfigFrameLoad"
            ></iframe>
          </div>
          <div class="cd-footer">
            <button class="cd-btn cd-btn--ok" @click="confirmNodeConfig">确认</button>
            <button class="cd-btn cd-btn--cancel" @click="closeNodeConfig">取消</button>
          </div>
        </div>
      </div>
    </teleport>

    <!-- 选择清洗数据弹窗（风格对齐真实系统弹窗） -->
    <teleport to="body">
      <div v-if="cleanDialogVisible" class="cd-mask" @mousedown.self="cleanDialogVisible = false">
        <div class="cd-window">
          <div class="cd-titlebar">
            <span class="cd-title">选择清洗数据</span>
            <span class="cd-close" @click="cleanDialogVisible = false">✕</span>
          </div>

          <div class="cd-body">
            <div class="cd-row">
              <label class="cd-label">目标资料集</label>
              <el-select
                v-model="cleanForm.dataset"
                filterable
                placeholder="请选择目标资料集"
                class="cd-control"
                :loading="datasetLoading"
                @change="onDatasetChange"
              >
                <el-option v-for="item in datasetOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </div>

            <div class="cd-row">
              <label class="cd-label">元数据</label>
              <el-select
                v-model="cleanForm.metadata"
                multiple
                filterable
                collapse-tags
                collapse-tags-tooltip
                :disabled="!cleanForm.dataset"
                :placeholder="cleanForm.dataset ? '请选择元数据字段' : '请先选择目标资料集'"
                class="cd-control"
                :loading="metadataLoading"
              >
                <el-option v-for="item in metadataOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </div>

            <div class="cd-section">
              <div class="cd-section__title">去重策略</div>
              <el-radio-group v-model="cleanForm.dedupStrategy">
                <el-radio v-for="item in dedupStrategyOptions" :key="item.value" :value="item.value">
                  {{ item.label }}
                </el-radio>
              </el-radio-group>
            </div>

            <div class="cd-section">
              <div class="cd-section__title">保留策略</div>
              <el-radio-group v-model="cleanForm.keepStrategy">
                <el-radio v-for="item in keepStrategyOptions" :key="item.value" :value="item.value">
                  {{ item.label }}
                </el-radio>
              </el-radio-group>
            </div>
          </div>

          <div class="cd-footer">
            <button class="cd-btn cd-btn--ok" @click="confirmCleanConfig">确认</button>
            <button class="cd-btn cd-btn--cancel" @click="cleanDialogVisible = false">取消</button>
          </div>
        </div>
      </div>
    </teleport>

    <!-- 格式转换节点配置 -->
    <teleport to="body">
      <div v-if="transformDialogVisible" class="cd-mask" @mousedown.self="transformDialogVisible = false">
        <div class="cd-window" :style="{ width: '800px' }">
          <div class="cd-titlebar">
            <span class="cd-title">格式转换配置</span>
            <span class="cd-close" @click="transformDialogVisible = false">✕</span>
          </div>
          <div class="cd-body">
            <el-form label-width="110px">
              <el-row :gutter="12">
                <el-col :span="12">
                  <el-form-item label="目标资料集" required>
                    <el-select v-model="transformForm.dataset" filterable placeholder="请选择资料集" style="width: 100%" :loading="datasetLoading" @change="onTransformDatasetChange">
                      <el-option v-for="item in datasetOptions" :key="item.value" :label="item.label" :value="item.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="源字段" required>
                    <el-select v-model="transformForm.sourceField" filterable placeholder="请选择字段" style="width: 100%" :loading="metadataLoading" @change="onTransformSourceChange">
                      <el-option v-for="item in metadataOptions" :key="item.value" :label="item.label" :value="item.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="转换类型">
                    <el-select v-model="transformForm.transformType" style="width: 100%">
                      <el-option v-for="item in transformTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="写入方式">
                    <el-select v-model="transformForm.writeMode" style="width: 100%" @change="onTransformSourceChange">
                      <el-option label="替换原字段" value="replace" />
                      <el-option label="冗余新增字段" value="append" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="目标字段">
                    <el-input v-model="transformForm.targetField" :disabled="transformForm.writeMode === 'replace'" placeholder="冗余新增时的字段名" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="目标字段注释">
                    <el-input v-model="transformForm.targetComment" placeholder="冗余新增字段的中文注释" />
                  </el-form-item>
                </el-col>

                <template v-if="transformForm.transformType === 'type'">
                  <el-col :span="12">
                    <el-form-item label="目标类型">
                      <el-select v-model="transformForm.castType" style="width: 100%">
                        <el-option label="数值 NUMBER" value="NUMBER" />
                        <el-option label="字符串 VARCHAR(200)" value="VARCHAR(200)" />
                        <el-option label="日期 DATE" value="DATE" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                </template>

                <template v-if="transformForm.transformType === 'format'">
                  <el-col :span="12">
                    <el-form-item label="处理方式">
                      <el-select v-model="transformForm.formatOp" style="width: 100%">
                        <el-option v-for="item in formatOpOptions" :key="item.value" :label="item.label" :value="item.value" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <template v-if="transformForm.formatOp === 'regex'">
                    <el-col :span="12">
                      <el-form-item label="正则表达式">
                        <el-input v-model="transformForm.pattern" placeholder="如 [^0-9]" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="替换为">
                        <el-input v-model="transformForm.replacement" placeholder="留空表示删除匹配内容" />
                      </el-form-item>
                    </el-col>
                  </template>
                </template>

                <template v-if="transformForm.transformType === 'unit'">
                  <el-col :span="8">
                    <el-form-item label="乘数">
                      <el-input-number v-model="transformForm.factor" :step="0.1" style="width: 100%" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="偏移量">
                      <el-input-number v-model="transformForm.offset" :step="0.1" style="width: 100%" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="小数位">
                      <el-input-number v-model="transformForm.decimals" :min="0" :max="8" style="width: 100%" />
                    </el-form-item>
                  </el-col>
                </template>

                <template v-if="transformForm.transformType === 'map'">
                  <el-col :span="24">
                    <el-form-item label="映射关系" required>
                      <el-input v-model="transformForm.mappingText" type="textarea" :rows="3" placeholder="格式：原值=目标值，多个用逗号或换行分隔，如：北京=110000,上海=310000" />
                    </el-form-item>
                  </el-col>
                </template>

                <template v-if="transformForm.transformType === 'date'">
                  <el-col :span="12">
                    <el-form-item label="原格式">
                      <el-input v-model="transformForm.fromFormat" placeholder="yyyy/mm/dd hh24:mi:ss" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="目标格式">
                      <el-input v-model="transformForm.toFormat" placeholder="yyyy-mm-dd hh24:mi:ss" />
                    </el-form-item>
                  </el-col>
                </template>

                <template v-if="transformForm.transformType === 'precision'">
                  <el-col :span="12">
                    <el-form-item label="小数位">
                      <el-input-number v-model="transformForm.decimals" :min="0" :max="8" style="width: 100%" />
                    </el-form-item>
                  </el-col>
                </template>
              </el-row>
            </el-form>
          </div>
          <div class="cd-footer">
            <button class="cd-btn cd-btn--ok" @click="confirmTransformConfig">确认</button>
            <button class="cd-btn cd-btn--cancel" @click="transformDialogVisible = false">取消</button>
          </div>
        </div>
      </div>
    </teleport>

    <!-- 异常检测节点配置 -->
    <teleport to="body">
      <div v-if="anomalyDialogVisible" class="cd-mask" @mousedown.self="anomalyDialogVisible = false">
        <div class="cd-window" :style="{ width: '760px' }">
          <div class="cd-titlebar">
            <span class="cd-title">异常检测配置</span>
            <span class="cd-close" @click="anomalyDialogVisible = false">✕</span>
          </div>
          <div class="cd-body">
            <el-form label-width="110px">
              <el-row :gutter="12">
                <el-col :span="12">
                  <el-form-item label="目标资料集" required>
                    <el-select v-model="anomalyForm.dataset" filterable placeholder="请选择资料集" style="width: 100%" :loading="datasetLoading" @change="onAnomalyDatasetChange">
                      <el-option v-for="item in datasetOptions" :key="item.value" :label="item.label" :value="item.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="检测字段" required>
                    <el-select v-model="anomalyForm.fieldCode" filterable placeholder="请选择字段" style="width: 100%" :loading="metadataLoading">
                      <el-option v-for="item in metadataOptions" :key="item.value" :label="item.label" :value="item.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="检测方法">
                    <el-select v-model="anomalyForm.detectType" style="width: 100%">
                      <el-option v-for="item in detectTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12" v-if="['range', 'duplicate', 'three_sigma', 'boxplot'].includes(anomalyForm.detectType)">
                  <el-form-item label="分组字段">
                    <el-select v-model="anomalyForm.groupByCode" clearable filterable placeholder="不分组=全量检测" style="width: 100%" :loading="metadataLoading">
                      <el-option v-for="item in metadataOptions" :key="item.value" :label="item.label" :value="item.value" />
                    </el-select>
                  </el-form-item>
                </el-col>

                <template v-if="anomalyForm.detectType === 'not_null'">
                  <el-col :span="12">
                    <el-form-item label="处理动作">
                      <el-radio-group v-model="anomalyForm.nullAction">
                        <el-radio value="mark">标记异常</el-radio>
                        <el-radio value="fill">填充默认值</el-radio>
                      </el-radio-group>
                    </el-form-item>
                  </el-col>
                  <el-col :span="12" v-if="anomalyForm.nullAction === 'fill'">
                    <el-form-item label="填充值" required>
                      <el-input v-model="anomalyForm.fillValue" placeholder="如：0 / 未知 / 1970-01-01" />
                    </el-form-item>
                  </el-col>
                </template>

                <template v-if="anomalyForm.detectType === 'range'">
                  <el-col :span="12">
                    <el-form-item label="下限">
                      <el-input-number v-model="anomalyForm.minValue" style="width: 100%" placeholder="可留空" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="上限">
                      <el-input-number v-model="anomalyForm.maxValue" style="width: 100%" placeholder="可留空" />
                    </el-form-item>
                  </el-col>
                </template>

                <template v-if="anomalyForm.detectType === 'enum'">
                  <el-col :span="24">
                    <el-form-item label="合法值" required>
                      <el-input v-model="anomalyForm.enumValues" type="textarea" :rows="2" placeholder="多个值用逗号分隔，如：DEBUG,INFO,WARN,ERROR" />
                    </el-form-item>
                  </el-col>
                </template>

                <template v-if="anomalyForm.detectType === 'duplicate'">
                  <el-col :span="24">
                    <el-form-item label="重复判定">
                      <span class="cd-tip">检测字段取值重复即判异常；设置分组字段后按组内判定重复，未设置则全量判定</span>
                    </el-form-item>
                  </el-col>
                </template>

                <template v-if="anomalyForm.detectType === 'three_sigma'">
                  <el-col :span="12">
                    <el-form-item label="σ 倍数">
                      <el-input-number v-model="anomalyForm.sigma" :min="1" :max="6" :step="0.5" style="width: 100%" />
                    </el-form-item>
                  </el-col>
                </template>

                <template v-if="anomalyForm.detectType === 'boxplot'">
                  <el-col :span="12">
                    <el-form-item label="IQR 系数">
                      <el-input-number v-model="anomalyForm.factor" :min="0.5" :max="3" :step="0.5" style="width: 100%" />
                    </el-form-item>
                  </el-col>
                </template>

                <template v-if="anomalyForm.detectType === 'llm'">
                  <el-col :span="24">
                    <el-form-item label="清洗提示词" required>
                      <el-input v-model="anomalyForm.prompt" type="textarea" :rows="3" placeholder="如：识别该列中的异常取值并给出修正建议，仅输出清洗后的结果" />
                    </el-form-item>
                  </el-col>
                </template>

                <template v-if="anomalyForm.detectType === 'complex'">
                  <el-col :span="24">
                    <el-form-item label="检测规则" required>
                      <el-select v-model="anomalyForm.ruleId" filterable placeholder="选择异常检测构件" style="width: 100%">
                        <el-option v-for="item in anomalyRuleOptions" :key="item.value" :label="item.label" :value="item.value" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                </template>

                <!-- 通用异常处理策略 -->
                <el-col :span="24">
                  <el-form-item label="处理方式">
                    <el-radio-group v-model="anomalyForm.handleMode">
                      <el-radio value="mark">仅标记异常</el-radio>
                      <el-radio value="filter">剔除异常记录</el-radio>
                    </el-radio-group>
                  </el-form-item>
                </el-col>
                <el-col :span="12" v-if="anomalyForm.handleMode === 'mark'">
                  <el-form-item label="标记字段">
                    <el-input v-model="anomalyForm.markField" placeholder="IS_ANOMALY" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="异常类型标签">
                    <el-input v-model="anomalyForm.anomalyType" placeholder="如：离群点 / 缺失 / 重复" />
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
          </div>
          <div class="cd-footer">
            <button class="cd-btn cd-btn--ok" @click="confirmAnomalyConfig">确认</button>
            <button class="cd-btn cd-btn--cancel" @click="anomalyDialogVisible = false">取消</button>
          </div>
        </div>
      </div>
    </teleport>

    <!-- 数据加工：SQL加工节点配置 -->
    <DataProcessQueryDialog v-model="sqlConfigVisible" :config="sqlConfig" @confirm="onSqlConfigConfirm" />

    <!-- 所有画布：服务节点通用接口配置 -->
    <ProcessServiceNodeDialog
      v-model="serviceConfigVisible"
      :config="serviceConfig"
      :legacy-url="serviceLegacyUrl"
      @confirm="onServiceConfigConfirm"
    />
  </div>
</template>

<style scoped>
  .process-editor {
    position: absolute;
    inset: 0;
    z-index: 20;
    display: flex;
    flex-direction: column;
    background: #fff;
    border: 1px solid #dcdfe6;
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.12);
  }

  /* ========== 标题栏 ========== */
  .pe-titlebar {
    height: 32px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    padding: 0 10px;
    background: #1e6fd9;
    color: #fff;
  }

  .pe-title {
    font-size: 13px;
    letter-spacing: 0.5px;
  }

  .pe-close {
    margin-left: auto;
    font-size: 15px;
    cursor: pointer;
    opacity: 0.9;
  }

  .pe-close:hover {
    opacity: 1;
  }

  /* ========== 工具栏 ========== */
  .pe-toolbar {
    height: 38px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    padding: 0 8px;
    background: #fff;
    border-bottom: 1px solid #e4e7ed;
  }

  .pe-new {
    padding: 4px 8px;
    border: none;
    background: transparent;
    color: #1677ff;
    font-size: 13px;
    white-space: nowrap;
    cursor: pointer;
    border-radius: 3px;
  }

  .pe-new:hover {
    background: #eef4ff;
  }

  .pe-sep {
    width: 1px;
    height: 18px;
    margin: 0 6px;
    background: #e4e7ed;
  }

  .pe-tool {
    width: 28px;
    height: 28px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    border: none;
    background: transparent;
    color: #5b7c99;
    font-size: 15px;
    cursor: pointer;
    border-radius: 3px;
  }

  .pe-tool:hover {
    background: #eef4ff;
    color: #1677ff;
  }

  .pe-tool-img {
    width: 16px;
    height: 16px;
    object-fit: contain;
    pointer-events: none;
  }

  /* ========== 主体 ========== */
  .pe-body {
    flex: 1;
    display: flex;
    overflow: hidden;
  }

  /* ========== 左侧图标栏 ========== */
  .pe-palette {
    width: 34px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 4px 0 8px;
    gap: 2px;
    background: #fff;
    border-right: 1px solid #e4e7ed;
    overflow-y: auto;
  }

  .pe-palette::-webkit-scrollbar {
    width: 0;
  }

  .pe-palette-item {
    width: 28px;
    height: 28px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    border: 1px solid transparent;
    border-radius: 3px;
  }

  .pe-palette-item:hover {
    background: #eef4ff;
  }

  .pe-palette-item.is-active {
    background: #e6f0ff;
    border-color: #1677ff;
  }

  .pe-palette-item--node {
    cursor: grab;
  }

  .pe-palette-item--node:active {
    cursor: grabbing;
  }

  .pe-palette-img {
    width: 20px;
    height: 20px;
    object-fit: contain;
    pointer-events: none;
  }

  .pe-palette-divider {
    width: 20px;
    height: 1px;
    margin: 3px 0;
    background: #e4e7ed;
    flex-shrink: 0;
  }

  /* ========== 画布 ========== */
  .pe-canvas-wrap {
    flex: 1;
    position: relative;
    overflow: hidden;
    background-color: #fafbfc;
    background-image: radial-gradient(circle, #d9e0ea 1px, transparent 1px);
    background-size: 12px 12px;
    /* 画布空白处可拖动平移 */
    cursor: grab;
  }

  .pe-canvas-wrap.is-panning {
    cursor: grabbing;
  }

  .pe-canvas {
    position: absolute;
    inset: 0;
    transform-origin: 0 0;
  }

  .pe-edges {
    position: absolute;
    left: 0;
    top: 0;
    overflow: visible;
    pointer-events: none;
  }

  /* 连线：可见线不响应鼠标，透明加宽路径负责选中 */
  .pe-edge {
    pointer-events: none;
  }

  .pe-edge-hit {
    pointer-events: stroke;
    cursor: pointer;
  }

  .pe-edge-hit:hover {
    stroke: rgba(54, 180, 189, 0.16);
  }

  /* ========== 节点 ========== */
  .pe-node {
    position: absolute;
    cursor: move;
    user-select: none;
  }

  .pe-node--circle {
    width: 80px;
    text-align: center;
  }

  .pe-node--rect {
    width: 150px;
  }

  .pe-node__circle {
    width: 40px;
    height: 40px;
    margin: 0 auto;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    font-size: 18px;
    box-shadow: 0 2px 6px rgba(0, 0, 0, 0.18);
    border: 2px solid transparent;
    box-sizing: border-box;
  }

  .pe-node.is-selected .pe-node__circle {
    border-color: #1677ff;
  }

  .pe-node__square {
    width: 11px;
    height: 11px;
    background: #fff;
    border-radius: 1px;
  }

  .pe-node__label {
    margin-top: 4px;
    font-size: 12px;
    color: #303133;
    cursor: pointer;
  }

  .pe-node__rect {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 2px;
    height: 64px;
    /* 去掉节点的空白底框，只保留图标与文字 */
    background: transparent;
    border: none;
    border-radius: 6px;
    box-shadow: none;
  }

  .pe-node.is-selected .pe-node__rect {
    background: rgba(22, 119, 255, 0.1);
    box-shadow: none;
  }

  .pe-node__rect-icon {
    /* 与开始/结束节点的圆形图标保持一致大小 */
    width: 40px;
    height: 40px;
    object-fit: contain;
    pointer-events: none;
  }

  .pe-node__rect-label {
    font-size: 12px;
    color: #303133;
    line-height: 1;
    cursor: pointer;
  }

  .pe-node__id {
    margin-top: 2px;
    font-size: 11px;
    color: #1677ff;
    text-align: center;
  }

  /* 连线端口 */
  .pe-port {
    position: absolute;
    width: 10px;
    height: 10px;
    border-radius: 50%;
    background: #fff;
    border: 1.5px solid #1677ff;
    opacity: 0.5;
    transition: opacity 0.15s, transform 0.15s;
    z-index: 2;
  }

  .pe-node:hover .pe-port,
  .pe-node.is-selected .pe-port {
    opacity: 1;
  }

  .pe-port--in {
    left: -5px;
  }

  .pe-port--out {
    right: -5px;
    cursor: crosshair;
  }

  /* 矩形节点：端口贴到 40px 图标左右边缘（图标居中，节点框宽 150px） */
  .pe-node--rect .pe-port--in {
    left: 50px;
  }

  .pe-node--rect .pe-port--out {
    right: 50px;
  }

  /* 缩略图 */
  .pe-minimap {
    position: absolute;
    right: 16px;
    bottom: 52px;
    width: 160px;
    height: 88px;
    background: #fff;
    border: 1px solid #3b82f6;
    border-radius: 2px;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
    overflow: hidden;
  }

  .pe-minimap__dot {
    position: absolute;
    width: 6px;
    height: 6px;
    border-radius: 50%;
  }

  .pe-minimap__view {
    position: absolute;
    inset: 6px;
    border: 1px solid rgba(59, 130, 246, 0.35);
    border-radius: 1px;
    pointer-events: none;
  }

  /* 缩放控制 */
  .pe-zoom {
    position: absolute;
    right: 16px;
    bottom: 14px;
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 2px 6px;
    background: #fff;
    border: 1px solid #e4e7ed;
    border-radius: 3px;
    font-size: 12px;
    color: #606266;
  }

  .pe-zoom__btn {
    width: 18px;
    height: 18px;
    border: none;
    background: transparent;
    color: #606266;
    font-size: 14px;
    line-height: 1;
    cursor: pointer;
    border-radius: 2px;
  }

  .pe-zoom__btn:hover {
    background: #eef4ff;
    color: #1677ff;
  }

  .pe-zoom__value {
    min-width: 40px;
    text-align: center;
  }

  /* ========== 右侧面板 ========== */
  .pe-right {
    width: 240px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    background: #fff;
    border-left: 1px solid #e4e7ed;
  }

  .pe-panel-head {
    height: 30px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 0 8px;
    font-size: 12px;
    font-weight: 600;
    color: #303133;
    background: #f7f9fc;
    border-bottom: 1px solid #eef0f4;
  }

  .pe-panel-head--prop {
    margin-top: 4px;
  }

  .pe-search {
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    gap: 4px;
    padding: 6px 8px;
    border-bottom: 1px solid #eef0f4;
  }

  .pe-search-actions {
    display: flex;
    justify-content: flex-end;
    gap: 10px;
    font-size: 11px;
    color: #5b7c99;
  }

  .pe-search-actions span {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    cursor: pointer;
  }

  .pe-search-actions span:hover {
    color: #1677ff;
  }

  .pe-tree {
    flex-shrink: 0;
    max-height: 260px;
    overflow: auto;
    padding: 4px 0;
    font-size: 12px;
  }

  .pe-tree-node {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: #303133;
  }

  .pe-tree-node__folder {
    color: #f0a020;
  }

  .pe-tree-node__doc {
    color: #3fa64c;
  }

  .pe-prop-row {
    display: flex;
    justify-content: space-between;
    padding: 2px 0 6px;
    font-size: 12px;
    color: #606266;
  }

  /* 右下角流程属性面板：Key / 名称 / 说明 */
  .pe-flow-prop {
    flex: 1;
    min-height: 0;
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 8px;
    overflow-y: auto;
    background: #f7f9fc;
  }

  .pe-prop-field {
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .pe-prop-field label {
    flex-shrink: 0;
    width: 38px;
    font-size: 12px;
    color: #3d4451;
    text-align: right;
  }

  .pe-prop-field :deep(.el-input) {
    flex: 1;
  }

  .pe-prop-field--desc {
    flex: 1;
    align-items: flex-start;
  }

  .pe-prop-field--desc label {
    padding-top: 5px;
  }

  .pe-prop-field--desc :deep(.el-textarea) {
    flex: 1;
  }

  .pe-prop-field--desc :deep(.el-textarea__inner) {
    min-height: 120px !important;
    font-size: 12px;
  }

  /* ========== 底部页签 ========== */
  .pe-footer {
    height: 30px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 0 10px;
    background: #fff;
    border-top: 1px solid #e4e7ed;
  }

  .pe-tab {
    font-size: 12px;
    color: #606266;
    cursor: pointer;
    padding: 3px 2px;
    border-bottom: 2px solid transparent;
  }

  .pe-tab.active {
    color: #1677ff;
    border-bottom-color: #1677ff;
  }

  /* ========== 节点配置弹窗 ========== */
  .pe-config-frame {
    width: 100%;
    display: block;
    border: 0;
    background: #f7f8fa;
  }

  .cd-body--frame {
    min-height: 0;
    padding: 8px;
    overflow: hidden;
  }

  /* ========== 选择清洗数据弹窗（对齐真实系统弹窗风格） ========== */
  .cd-mask {
    position: fixed;
    inset: 0;
    z-index: 3000;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(15, 23, 42, 0.18);
  }

  .cd-window {
    width: 800px;
    max-width: 92vw;
    max-height: 88vh;
    display: flex;
    flex-direction: column;
    background: #fff;
    border-radius: 2px;
    box-shadow: 0 8px 30px rgba(0, 0, 0, 0.22);
    overflow: hidden;
  }

  .cd-titlebar {
    height: 42px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    padding: 0 14px;
    background: #1e6fd9;
    color: #fff;
  }

  .cd-title {
    font-size: 15px;
    letter-spacing: 0.5px;
  }

  .cd-close {
    margin-left: auto;
    font-size: 15px;
    cursor: pointer;
    opacity: 0.9;
  }

  .cd-close:hover {
    opacity: 1;
  }

  .cd-body {
    flex: 1;
    min-height: 320px;
    overflow-y: auto;
    padding: 18px 20px 20px;
  }

  .cd-row {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 14px;
  }

  .cd-label {
    width: 82px;
    flex-shrink: 0;
    text-align: right;
    font-size: 13px;
    color: #3d4451;
  }

  .cd-tip {
    font-size: 12px;
    color: #909399;
    line-height: 1.6;
  }

  .cd-control {
    flex: 1;
  }

  .cd-section {
    position: relative;
    margin-top: 20px;
    padding: 20px 16px 16px;
    border: 1px solid #e6eaf2;
    border-radius: 4px;
    background: #fff;
  }

  .cd-section__title {
    position: absolute;
    top: -11px;
    left: 12px;
    padding: 2px 10px;
    background: #fff;
    font-size: 13px;
    font-weight: 600;
    color: #1e6fd9;
  }

  .cd-section :deep(.el-radio) {
    margin-right: 22px;
    margin-bottom: 4px;
  }

  .cd-footer {
    flex-shrink: 0;
    display: flex;
    justify-content: flex-end;
    gap: 10px;
    padding: 10px 20px 16px;
  }

  .cd-btn {
    min-width: 74px;
    height: 34px;
    border: none;
    border-radius: 3px;
    color: #fff;
    font-size: 13px;
    cursor: pointer;
    transition: filter 0.15s;
  }

  .cd-btn:hover {
    filter: brightness(1.08);
  }

  .cd-btn--ok {
    background: #1e6fd9;
  }

  .cd-btn--cancel {
    background: #4a90e2;
  }

  /* 复杂规则信息弹窗 */
  .rule-info-text {
    color: #303133;
  }

  .rule-info-desc {
    color: #606266;
    line-height: 1.7;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .rule-param-hint {
    margin-left: 8px;
    font-size: 11.5px;
    color: #909399;
  }
</style>

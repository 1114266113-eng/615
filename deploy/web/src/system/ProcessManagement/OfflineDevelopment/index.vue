<script lang="ts" setup>
  import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import LogicFlow, { RectNode, RectNodeModel } from '@logicflow/core'
  import hljs from 'highlight.js'
  import {
    Search,
    Plus,
    Refresh,
    VideoPlay,
    Select,
    Promotion,
    Close,
    Share,
    Suitcase,
    InfoFilled,
    DataLine,
    FolderOpened,
    Folder,
    DocumentCopy,
    Coin,
    Lightning,
    Document,
    Grid,
    RefreshRight,
    Upload,
    Monitor,
    List,
    Edit,
    Delete,
    Lock,
    ArrowLeft,
    ArrowRight
  } from '@element-plus/icons-vue'
  import CreateFolderDialog from './createFolderDialog.vue'
  import CreateFlowDialog from './createFlowDialog.vue'
  import CreateNodeDialog from './createNodeDialog.vue'
  import EditCatalogDialog from './editCatalogDialog.vue'
  import EditNodeDialog from './editNodeDialog.vue'
  import ScriptEditor from './scriptEditor.vue'
  import ResultSetsPanel from './ResultSetsPanel.vue'
  import { normalizeResultSets, type ResultSetView } from './resultSets'
  import SyncConfigDialog from './syncConfigDialog.vue'
  import TaskPropertyDialog from './taskPropertyDialog.vue'
  import {
    createDevNode,
    deleteDevNode,
    queryConnectOptions,
    queryDevCatalogTree,
    queryDevConfig,
    queryFlowSubmitList,
    queryFlowEdges,
    queryFlowLayout,
    queryFlowNodes,
    queryNodeUsage,
    queryNodeRunByFlowRun,
    queryOwnerOptions,
    queryProjectList,
    querySubmitRecords,
    queryTaskByCatalogId,
    runDevFlow,
    runDevNode,
    saveDevCatalog,
    saveDevFlow,
    saveDevTask,
    submitDevObject,
    type DevRunState,
    type OptionItem
  } from './api'
  import { useUserStore } from '@/store/modules/user'

  /* ============================ 类型定义 ============================ */
  /** 左侧目录树节点：root 根目录 / folder 目录 / flow 作业流程 / node 离线开发节点 */
  interface TreeNode {
    id: string
    text: string
    kind: 'root' | 'folder' | 'flow' | 'node'
    /** 离线开发节点的类型：决定脚本编辑器使用哪种语言 */
    nodeType?: string
    /** 发布状态（bdst_dev_task.release_state）：10 未发布 / 20 已发布 / 30 已下线 */
    releaseState?: string
    /** 责任人（用户 account）：树上只做展示，回填任务属性时使用 */
    ownerId?: string
    memo?: string
    /** 父节点ID：目录树按它挂 children */
    parentId?: string
    /**
     * 归属的作业流程（bdst_dev_catalog.flow_id）：历史兼容/引用标记。
     * 支持一个目录树节点同时属于多个流程画布。
     */
    flowId?: string
    /** 被引用的作业流程总数（bdst_dev_flow_node） */
    flowCount?: number
    /** 在作业流程画布上已落位的流程数量（pos_x 非空） */
    canvasCount?: number
    /** 是否已放到流程画布上（canvasCount > 0 或历史 pos_x 非空） */
    onCanvas?: boolean
    children?: TreeNode[]
  }

  /** 右侧页签：目录 / 作业流程页签展示 DAG 画布，离线开发节点页签展示脚本编辑器 */
  interface PageTab {
    id: string
    name: string
    kind: TreeNode['kind']
    /** 节点页签的节点类型（脚本语言由它决定） */
    nodeType?: string
  }

  /** 画布节点：start 开始 / end 结束 / task 任务节点 */
  interface FlowNode {
    id: string
    name: string
    kind: 'start' | 'end' | 'task'
    /** 任务节点的类型编码（对应左侧「节点类型」面板） */
    nodeType?: string
    /** 任务ID（bdst_dev_task.task_id）：已落库的节点才有，上游依赖按它取值 */
    taskId?: string
    /** LogicFlow 节点中心坐标 */
    x: number
    y: number
    /** 任务节点边框色 */
    borderColor?: string
  }

  /** 注册到 LogicFlow 的自定义节点属性 */
  interface OdNodeProperties {
    kind: 'start' | 'end' | 'task'
    nodeType?: string
    borderColor?: string
    /** 是否为运行结果面板当前展示的节点 */
    active: boolean
    width: number
    height: number
    radius: number
    [key: string]: unknown
  }

  /** 画布连线 */
  interface FlowEdge {
    from: string
    to: string
  }

  /** 节点的运行结果：状态直接用库里的 run_state 英文枚举（waiting/running/success/failed/skipped） */
  interface NodeRunResult {
    status: DevRunState
    startTime: string
    duration: string
    rows: number
    logs: string[]
    resultData?: any
    resultSets?: ResultSetView[]
  }

  /** 节点类型定义：左侧「节点类型」面板与「新建离线开发节点」弹窗共用同一份数据 */
  interface NodeTypeItem {
    value: string
    label: string
    color: string
    /** 图标组件（与 text 二选一） */
    icon?: any
    /** 没有合适图标时用文字标识，如 PySpark 的 {} */
    text?: string
  }

  /* ============================ 静态数据 ============================ */
  /** 节点类型：新建节点弹窗通过 props 复用同一份定义 */
  const NODE_TYPES: NodeTypeItem[] = [
    { value: 'hive', label: 'Hive', color: '#f0a020', icon: Coin },
    { value: 'sparksql', label: 'SparkSQL', color: '#dc2626', icon: Lightning },
    { value: 'pyspark', label: 'PySpark', color: '#8b5cf6', text: '{}' },
    // hiveddl：只允许写 SQL 语句，编辑脚本时必须先选择执行库（见 scriptEditor 的「执行库」）
    { value: 'hiveddl', label: 'HiveDDL建表', color: '#409eff', icon: Grid },
    // sync：不写脚本，点开的是「数据同步配置」弹窗（源库 → 目标库 + 字段映射）
    { value: 'sync', label: '数据同步', color: '#67c23a', icon: RefreshRight }
    // { value: "python", label: "Python", color: "#409eff", icon: Document },
    // {
    //   value: "unstructured",
    //   label: "非结构化数据同步",
    //   color: "#f56c6c",
    //   icon: Upload,
    // },
    // { value: "shell", label: "Shell", color: "#303133", icon: Monitor },
  ]

  /** 项目下拉 / 责任人下拉：全部由接口带出（value 分别取 project_id / account） */
  const projectOptions = ref<OptionItem[]>([])
  const ownerOptions = ref<OptionItem[]>([])

  /**
   * 当前登录人账号：新建作业流程时「负责人」的默认值。
   * `/data/UserInfo.json` 返回的 `account` 未在 `Api.Auth.UserInfo` 类型中声明，这里按运行时结构读取。
   */
  const userStore = useUserStore()
  const currentOwner = computed(() => String((userStore.info as any)?.account ?? ''))

  /**
   * 数据连接下拉（value 取 connect_id）：hiveddl 脚本的「执行库」与数据同步弹窗的
   * 源库 / 目标库共用同一份选项（DbConnect.selectConnect）。
   */
  const connectOptions = ref<OptionItem[]>([])

  /** 画布节点尺寸：节点在 LogicFlow 中按中心坐标 + 固定宽高渲染 */
  const NODE_WIDTH = 200
  const NODE_HEIGHT = 58

  /** 运行结果状态文案 / 标签色 */
  const RUN_STATE_TEXT: Record<string, string> = {
    waiting: '等待中',
    running: '运行中',
    success: '运行成功',
    failed: '运行失败',
    skipped: '已跳过'
  }
  const RUN_STATE_TAG: Record<string, string> = {
    waiting: 'info',
    running: 'warning',
    success: 'success',
    failed: 'danger',
    skipped: 'info'
  }

  /* ============================ 页面状态 ============================ */
  /** 左侧树搜索关键字 */
  const filterWord = ref('')
  /** 左侧树当前选中的节点 */
  const selectedNodeId = ref('')
  /** 右侧页签：点击左侧目录树追加，目录树加载完成后默认打开第一个作业流程 */
  const pageTabs = ref<PageTab[]>([])
  /** 当前激活的页签 */
  const activeTabId = ref('')
  const activeTab = computed(
    () => pageTabs.value.find((tab) => tab.id === activeTabId.value) ?? null
  )
  /** 当前页签对应的脚本编辑页签（离线开发节点），其余页签展示画布 */
  const scriptTab = computed(() => (activeTab.value?.kind === 'node' ? activeTab.value : null))
  /** 各节点页签的脚本内容：切换 / 关闭页签后仍保留编辑结果 */
  const scriptContents = ref<Record<string, string>>({})
  /**
   * 各节点页签选择的「执行库」（bdst_dev_task.target_connect_id）。
   *
   * <p>与脚本正文分开缓存：脚本编辑器里改了库但没改脚本时，也要能把库的变化单独落库。
   * 打开节点页签时由 {@link loadNodeTask} 用库里已保存的值初始化。
   */
  const scriptDatabases = ref<Record<string, string>>({})
  /** 项目空间下拉当前值（project_id） */
  const project = ref('')
  /**
   * 运行结果面板的展开状态，按流程页签记录：面板跟随页签，
   * 切到别的页签时收起展示，切回本页签时若未主动关闭则原样恢复。
   */
  const runPanelOpen = ref<Record<string, boolean>>({})
  /** 本次运行的流程ID：面板只在它自己的页签下展示，避免串到别的流程页签 */
  const runOwnerFlowId = ref('')
  /** 当前是否展示运行结果面板：面板属于当前页签且没被关闭 */
  const runPanelShown = computed(
    () =>
      !!runOwnerFlowId.value &&
      activeTabId.value === runOwnerFlowId.value &&
      !!runPanelOpen.value[runOwnerFlowId.value]
  )
  /** 本次运行的流程名（面板标题展示） */
  const runFlowName = ref('')
  /** 流程是否正在执行：由 DevFlowRun 提交 + #14 轮询结果驱动 */
  const running = ref(false)
  /** 运行结果面板当前展示的节点 */
  const activeNodeId = ref('')
  /** 各节点的运行结果 */
  const runResults = ref<Record<string, NodeRunResult>>({})
  /** 运行结果轮询定时器（#14）：页面原来的 800ms 模拟节奏换成 2s 轮询 */
  let runPollTimer: ReturnType<typeof setTimeout> | null = null
  const RUN_POLL_INTERVAL = 2000

  /* ============================ 目录树（OfflineDev.selectCatalogTree） ============================ */
  /**
   * 左侧目录树：根 = 项目，往后为目录 / 作业流程 / 离线开发节点。
   *
   * <p><b>与流程图同一份数据</b>：目录树上的离线开发节点可以同时被多个作业流程画布引用，
   * 节点定义与脚本是同一份共享数据，各个流程画布上的坐标与连线互相独立。
   * 树上改名 / 改脚本会在所有相关画布上同步反映。
   */
  const treeData = ref<TreeNode[]>([])
  const treeLoading = ref(false)

  /** 后端目录树行拍平成行列表：兼容 TreeData 的 { data:{...}, children } 包装与扁平行两种形态 */
  const flattenCatalogRows = (list: any[]): any[] => {
    const rows: any[] = []
    ;(list ?? []).forEach((item) => {
      const node = item?.data ?? item ?? {}
      rows.push(node)
      if (Array.isArray(item?.children) && item.children.length) {
        rows.push(...flattenCatalogRows(item.children))
      }
    })
    return rows
  }

  /** 扁平行按 belongto 挂成树：belongto 为空 / '0' 的行为根（项目行） */
  const buildCatalogTree = (rows: any[]): TreeNode[] => {
    const nodes = new Map<string, TreeNode>()
    const order: string[] = []
    rows.forEach((row) => {
      const id = String(row?.id ?? row?.catalog_id ?? '')
      if (!id || nodes.has(id)) return
      nodes.set(id, {
        id,
        text: String(row?.text ?? row?.node_name ?? ''),
        // 后端项目的 kind 是 project，页面统一按 root 渲染
        kind: (row?.kind === 'project' ? 'root' : (row?.kind ?? 'node')) as TreeNode['kind'],
        nodeType: row?.nodeType ?? row?.task_node_type ?? undefined,
        releaseState: row?.release_state ?? undefined,
        ownerId: row?.owner_id ?? undefined,
        memo: row?.memo ?? undefined,
        parentId: String(row?.belongto ?? row?.parent_id ?? ''),
        flowId: String(row?.flow_id ?? '') || undefined,
        flowCount: Number.isFinite(Number(row?.flow_count)) ? Number(row?.flow_count) : 0,
        canvasCount: Number.isFinite(Number(row?.canvas_count)) ? Number(row?.canvas_count) : 0,
        onCanvas:
          Number(row?.canvas_count ?? 0) > 0 ||
          (row?.pos_x !== null && row?.pos_x !== undefined && row?.pos_x !== ''),
        children: []
      })
      order.push(id)
    })
    const roots: TreeNode[] = []
    order.forEach((id) => {
      const node = nodes.get(id)
      if (!node) return
      const parentId = node.parentId ?? ''
      const parent = parentId && parentId !== '0' ? nodes.get(parentId) : undefined
      if (parent) {
        parent.children = [...(parent.children ?? []), node]
      } else {
        roots.push(node)
      }
    })
    return roots
  }

  /** 项目下拉（#1） */
  const loadProjectOptions = async () => {
    try {
      const rows = await queryProjectList()
      projectOptions.value = rows
        .filter((item) => String(item?.project_id ?? '').trim())
        .map((item) => ({
          label: String(item?.project_name ?? item?.project_id ?? ''),
          value: String(item?.project_id ?? '')
        }))
    } catch {
      projectOptions.value = []
    }
  }

  /** 责任人下拉（value 取 account，Q9 不存姓名） */
  const loadOwnerOptions = async () => {
    try {
      ownerOptions.value = await queryOwnerOptions()
    } catch {
      ownerOptions.value = []
    }
  }

  /** 数据连接下拉（SQL 节点的执行库 / 数据同步的源库与目标库），失败时保持空列表 */
  const loadConnectOptions = async () => {
    try {
      connectOptions.value = await queryConnectOptions()
    } catch {
      connectOptions.value = []
    }
  }

  /** 离线开发全局配置（HiveDDL 固定执行库等） */
  const devConfig = ref<{ hiveddl_connect_id: string; hiveddl_connect_name: string }>({
    hiveddl_connect_id: 'hive_dw',
    hiveddl_connect_name: 'Hive数据仓库'
  })

  const loadDevConfig = async () => {
    try {
      const cfg = await queryDevConfig()
      if (cfg?.hiveddl_connect_id) {
        devConfig.value = cfg
      }
    } catch {
      // 失败降级使用默认值
    }
  }

  /**
   * 执行库的默认值：数据连接列表的**第一条**。
   *
   * <p>场景是「节点库里没配执行库」（`bdst_dev_task.target_connect_id` 为空）：
   * 若不给默认值，打开 hiveddl 节点先得手动选库、保存时还要被拦一次，
   * 所以只要拿到了连接列表就默认选中第一条；用户把选择清掉后不会再被回填。
   */
  const defaultDatabase = computed(() => connectOptions.value[0]?.value ?? '')

  /**
   * 给「库里没配执行库」的节点补上默认选中值。
   *
   * <p>时机：连接列表到位（可能晚于节点页签打开）、以及节点任务配置刚拉回来时。
   * 只补空值，不覆盖用户已选 / 库里已保存的值（否则会把人工选择冲掉）。
   */
  const seedScriptDatabases = () => {
    const fallback = defaultDatabase.value
    if (!fallback) return
    const ids = new Set<string>([
      ...Object.keys(nodeTasks.value),
      ...Object.keys(scriptDatabases.value)
    ])
    if (scriptTab.value?.id) ids.add(scriptTab.value.id)
    const next = { ...scriptDatabases.value }
    let changed = false
    ids.forEach((id) => {
      const task = nodeTasks.value[id]
      const nodeType = task?.node_type || (scriptTab.value?.id === id ? scriptTab.value.nodeType : '')
      if (FIXED_DB_NODE_TYPES.includes(String(nodeType))) {
        if (next[id] !== devConfig.value.hiveddl_connect_id) {
          next[id] = devConfig.value.hiveddl_connect_id
          changed = true
        }
      } else if (SQL_NODE_TYPES.includes(String(nodeType))) {
        if (!next[id]) {
          next[id] = fallback
          changed = true
        }
      }
    })
    if (changed) scriptDatabases.value = next
  }

  // 连接列表到位（含加载失败后为空）时补默认执行库：节点页签可能比它先打开
  watch(connectOptions, seedScriptDatabases, { deep: false })

  /** 目录树 key：数据重载 / 搜索关键词变化时强制重建树，让 default-expanded-keys 生效 */
  const treeKey = ref(0)
  watch(filterWord, () => {
    treeKey.value++
  })

  /** 用户手动展开的节点 id：目录树重载后按这份集合恢复展开 / 收起状态 */
  const expandedNodeIds = ref<string[]>([])

  /** 目录树展开：记录该节点，重载后保持不变 */
  const handleTreeExpand = (payload: any) => {
    const id = payload?.data?.id
    if (!id || expandedNodeIds.value.includes(id)) return
    expandedNodeIds.value = [...expandedNodeIds.value, id]
  }

  /** 目录树收起：从展开记录中移除 */
  const handleTreeCollapse = (payload: any) => {
    const id = payload?.data?.id
    if (!id) return
    expandedNodeIds.value = expandedNodeIds.value.filter((item) => item !== id)
  }

  /** 目录树（#2）：project_id 为空时带出全部项目 */
  const loadCatalogTree = async () => {
    treeLoading.value = true
    try {
      const [res, submits]: [any, any] = await Promise.all([
        queryDevCatalogTree({ project_id: project.value }),
        queryFlowSubmitList(project.value).catch(() => [])
      ])
      const submitMap: Record<string, string> = {}
      ;(submits ?? []).forEach((item: any) => {
        const bizId = String(item?.biz_id ?? '')
        if (bizId && !(bizId in submitMap)) {
          submitMap[bizId] = String(item?.audit_state ?? '')
        }
      })
      flowSubmitStatusMap.value = submitMap
      const list = Array.isArray(res) ? res : (res?.data ?? res?.children ?? [])
      treeData.value = buildCatalogTree(flattenCatalogRows(list))
    } catch {
      treeData.value = []
    } finally {
      // 重建树以按 expandedNodeIds 恢复展开状态（el-tree 替换 data 会丢失展开状态）
      treeKey.value++
      treeLoading.value = false
    }
  }

  /** 项目切换：目录树与右侧页签一起重载，默认打开新项目的第一个作业流程 */
  const handleProjectChange = async () => {
    pageTabs.value = []
    activeTabId.value = ''
    selectedNodeId.value = ''
    flowCanvasCache.value = {}
    closeFlowCanvas()
    await loadCatalogTree()
    openDefaultFlowTab()
  }

  /**
   * 上级目录候选树（新建目录 / 新建作业流程 / 新建节点共用）。
   * 取左侧目录树数据，去掉项目根（不选即挂到根目录下）与离线开发节点（节点不作为上级）。
   */
  const parentTree = computed<TreeNode[]>(() => {
    const convert = (nodes: TreeNode[]): TreeNode[] => {
      const result: TreeNode[] = []
      nodes.forEach((node) => {
        if (node.kind === 'node') return
        if (node.kind === 'root') {
          result.push(...convert(node.children ?? []))
          return
        }
        result.push({ ...node, children: convert(node.children ?? []) })
      })
      return result
    }
    return convert(treeData.value)
  })

  /* ============================ 画布数据（OfflineDev.selectFlowNodes / selectFlowEdges） ============================ */
  /** 画布保留节点：start / end 只是出入口锚点，不进节点关联表，坐标随流程存在 bdst_dev_flow_layout */
  const RESERVED_START: FlowNode = {
    id: 'start',
    name: '开始',
    kind: 'start',
    x: 350,
    y: 307
  }
  const RESERVED_END: FlowNode = { id: 'end', name: '结束', kind: 'end', x: 1390, y: 307 }

  interface ReservedPoint {
    x: number
    y: number
  }

  /** 流程画布布局（bdst_dev_flow_layout）：出入口节点在画布上的中心坐标 */
  interface FlowLayoutRow {
    start_pos_x?: number | null
    start_pos_y?: number | null
    end_pos_x?: number | null
    end_pos_y?: number | null
  }

  /**
   * 出入口默认坐标：开始放在任务最左侧之外、结束放在任务最右侧之外（窄流程图保持原来的固定坐标）。
   * 仅用于还没有布局记录的老流程，避免默认结束节点固定 1390 时被更宽的流程图“包”在中间。
   */
  const defaultReservedPosition = (kind: 'start' | 'end', tasks: FlowNode[]): ReservedPoint => {
    const xs = tasks.map((node) => node.x)
    const minX = xs.length ? Math.min(...xs) : 350
    const maxX = xs.length ? Math.max(...xs) : 1390
    return kind === 'start'
      ? { x: Math.min(350, minX - 240), y: 307 }
      : { x: Math.max(1390, maxX + 240), y: 307 }
  }

  /**
   * 出入口节点坐标：优先取后端布局表，没有记录（老流程 / 从未保存过）时按任务节点包围盒兜底。
   * 这样用户拖动开始/结束节点后，保存、刷新、换浏览器都能还原。
   */
  const resolveReservedPositions = (layout: FlowLayoutRow | null, tasks: FlowNode[]) => {
    const hasStart = layout?.start_pos_x != null && layout?.start_pos_y != null
    const hasEnd = layout?.end_pos_x != null && layout?.end_pos_y != null
    return {
      start: hasStart
        ? { x: Number(layout!.start_pos_x), y: Number(layout!.start_pos_y) }
        : defaultReservedPosition('start', tasks),
      end: hasEnd
        ? { x: Number(layout!.end_pos_x), y: Number(layout!.end_pos_y) }
        : defaultReservedPosition('end', tasks)
    }
  }

  /** 画布节点 / 连线：由接口带出，切流程页签时重载 */
  const flowNodes = ref<FlowNode[]>([RESERVED_START, RESERVED_END])
  const flowEdges = ref<FlowEdge[]>([])
  /** 当前画布对应的流程ID（非流程页签为空） */
  const canvasFlowId = ref('')
  /** 已落库的节点ID：删除时要区分「库里已有」与「画布上新加的」 */
  const persistedNodeIds = ref<string[]>([])

  interface FlowCanvasSnapshot {
    flowId: string
    flowNodes: FlowNode[]
    flowEdges: FlowEdge[]
    persistedNodeIds: string[]
    flowLocked: boolean
    runResults: Record<string, NodeRunResult>
    activeNodeId: string
    runOwnerFlowId: string
  }

  /** 多流程页签切换缓存：缓存未保存的画布编辑状态（包含节点最新坐标、连线及已落库节点ID） */
  const flowCanvasCache = ref<Record<string, FlowCanvasSnapshot>>({})

  /** 保存指定流程的画布快照（从 LogicFlow 提取最新坐标与连线） */
  const saveFlowCanvasSnapshot = (flowId: string) => {
    if (!flowId || !lf || canvasFlowId.value !== flowId) return
    const graph: any = lf.getGraphData?.() ?? { nodes: [], edges: [] }
    const posMap = new Map<string, { x: number; y: number; name?: string }>()
    for (const node of graph.nodes ?? []) {
      posMap.set(String(node.id), {
        x: Math.round(Number(node.x ?? 0)),
        y: Math.round(Number(node.y ?? 0)),
        name: graphNodeName(node)
      })
    }
    const updatedNodes = flowNodes.value.map((node) => {
      const meta = posMap.get(node.id)
      return meta ? { ...node, x: meta.x, y: meta.y, name: meta.name || node.name } : node
    })
    const updatedEdges: FlowEdge[] = (graph.edges ?? [])
      .map((edge: any) => ({
        from: String(edge?.sourceNodeId ?? ''),
        to: String(edge?.targetNodeId ?? '')
      }))
      .filter((e: any) => e.from && e.to)

    flowCanvasCache.value = {
      ...flowCanvasCache.value,
      [flowId]: {
        flowId,
        flowNodes: updatedNodes,
        flowEdges: updatedEdges,
        persistedNodeIds: [...persistedNodeIds.value],
        flowLocked: flowLocked.value,
        runResults: { ...runResults.value },
        activeNodeId: activeNodeId.value,
        runOwnerFlowId: runOwnerFlowId.value
      }
    }
  }

  /** 恢复指定流程的画布快照；若存在快照恢复成功返回 true，否则返回 false */
  const restoreFlowCanvasSnapshot = (flowId: string): boolean => {
    const cached = flowCanvasCache.value[flowId]
    if (!cached || !lf) return false
    canvasFlowId.value = flowId
    flowNodes.value = cached.flowNodes
    flowEdges.value = cached.flowEdges
    persistedNodeIds.value = cached.persistedNodeIds
    flowLocked.value = cached.flowLocked
    runResults.value = cached.runResults
    activeNodeId.value = cached.activeNodeId
    runOwnerFlowId.value = cached.runOwnerFlowId

    renderCanvas()
    applyCanvasEditable()
    return true
  }
  /**
   * 流程是否已提交审核：待审核(10) / 已通过(20) 期间流程图只读，不允许再修改；
   * 审核驳回(30) 或从未提交过时恢复可编辑。口径与后端 DevFlowSaveComponent 的拦截一致。
   */
  const flowLocked = ref(false)

  /** 项目下各作业流程最新提交状态缓存（flowId -> audit_state） */
  const flowSubmitStatusMap = ref<Record<string, string>>({})

  /** 提交单据的审核状态是否锁定流程图（10 待审核 / 20 已通过 锁定，30 驳回 放行） */
  const isSubmitLocked = (auditState?: string) => auditState === '10' || auditState === '20'

  /** 作业流程是否已提交（只针对作业流程）：待审核(10) 或 已通过(20) */
  const isFlowSubmitted = async (flowId: string): Promise<boolean> => {
    if (isSubmitLocked(flowSubmitStatusMap.value[flowId])) {
      return true
    }
    try {
      const submits = await querySubmitRecords('flow', flowId)
      const latestState = String(submits[0]?.audit_state ?? '')
      if (latestState) {
        flowSubmitStatusMap.value = { ...flowSubmitStatusMap.value, [flowId]: latestState }
      }
      return isSubmitLocked(latestState)
    } catch {
      return false
    }
  }

  /** 判断树节点是否为已提交的作业流程（用于界面图标状态展示） */
  const isTreeFlowSubmitted = (node: TreeNode) =>
    node.kind === 'flow' && isSubmitLocked(flowSubmitStatusMap.value[node.id])

  /** 应用画布可编辑性：锁定时整块画布置为只读（不可拖动 / 连线 / 编辑，节点仍可点选查看） */
  const applyCanvasEditable = () => {
    lf?.updateEditConfig({ isSilentMode: flowLocked.value })
  }

  /** 节点类型 → 边框色（与左侧「节点类型」面板、新建弹窗共用一份定义） */
  const nodeTypeColor = (value?: string) =>
    NODE_TYPES.find((item) => item.value === value)?.color ?? '#dcdfe6'

  /** 接口行 → 画布节点：start / end 不进节点关联表，坐标取 pos_x / pos_y */
  const toFlowNode = (row: any): FlowNode => ({
    id: String(row?.node_id ?? row?.catalog_id ?? ''),
    name: String(row?.node_name ?? ''),
    kind: 'task',
    nodeType: row?.task_node_type ?? row?.node_type ?? undefined,
    taskId: row?.task_id ? String(row.task_id) : undefined,
    x: Number(row?.pos_x ?? 0),
    y: Number(row?.pos_y ?? 0),
    borderColor: nodeTypeColor(row?.task_node_type ?? row?.node_type)
  })

  /** 拉取流程画布：节点 + 连线一起重绘，并同步「是否已提交审核」的锁定状态 */
  const loadFlowCanvas = async (flowId: string) => {
    canvasFlowId.value = flowId
    try {
      // 出 / 入口节点坐标存在流程布局表里，老流程没有记录时按任务节点包围盒兜底
      const [rows, edges, submits, layout] = await Promise.all([
        queryFlowNodes(flowId),
        queryFlowEdges(flowId),
        querySubmitRecords('flow', flowId),
        queryFlowLayout(flowId)
      ])
      const nodes = rows.map(toFlowNode).filter((node) => node.id)
      persistedNodeIds.value = nodes.map((node) => node.id)
      const reservedPositions = resolveReservedPositions(layout, nodes)
      flowNodes.value = [
        { ...RESERVED_START, ...reservedPositions.start },
        ...nodes,
        { ...RESERVED_END, ...reservedPositions.end }
      ]
      flowEdges.value = edges
        .map((edge) => ({
          from: String(edge?.from_node_id ?? ''),
          to: String(edge?.to_node_id ?? '')
        }))
        .filter((edge) => edge.from && edge.to)
      // 提交记录按提交时间倒序，第一条即最近一次提交：待审核 / 已通过 → 流程图锁定
      flowLocked.value = isSubmitLocked(String(submits[0]?.audit_state ?? ''))

      // 兜底补丁：检查是否有打开的节点页签仍持有未持久化的临时 ID，尝试按名称与类型映射到新持久化的节点
      const unpersistedTabs = pageTabs.value.filter(
        (t) => t.kind === 'node' && !nodes.some((n) => n.id === t.id) && !findTreeNode(t.id)
      )
      if (unpersistedTabs.length > 0) {
        const fallbackMappings: Record<string, string> = {}
        for (const tab of unpersistedTabs) {
          const matched = nodes.find(
            (n) => n.name === tab.name && n.nodeType === tab.nodeType && !pageTabs.value.some((pt) => pt.id === n.id)
          )
          if (matched) {
            fallbackMappings[tab.id] = matched.id
          }
        }
        if (Object.keys(fallbackMappings).length > 0) {
          applyNodeIdMappings(fallbackMappings)
        }
      }
    } catch {
      persistedNodeIds.value = []
      flowNodes.value = [RESERVED_START, RESERVED_END]
      flowEdges.value = []
      flowLocked.value = false
    }
    renderCanvas()
    applyCanvasEditable()
  }

  /** 重绘画布：清空后按当前元数据重建（切换流程 / 保存后刷新共用） */
  const renderCanvas = () => {
    if (!lf) return
    lf.clearData()
    lf.render({
      nodes: flowNodes.value.map(toNodeConfig),
      edges: flowEdges.value.map((edge) => ({
        type: 'bezier',
        sourceNodeId: edge.from,
        targetNodeId: edge.to,
        ...edgeAnchorIds(edge.from, edge.to)
      }))
    })
    requestAnimationFrame(() => fitFlowView())
  }

  /** 离开流程页签 / 切换项目：清空画布与运行结果 */
  const closeFlowCanvas = () => {
    canvasFlowId.value = ''
    persistedNodeIds.value = []
    flowNodes.value = [RESERVED_START, RESERVED_END]
    flowEdges.value = []
    flowLocked.value = false
    runResults.value = {}
    activeNodeId.value = ''
    runPanelOpen.value = {}
    runOwnerFlowId.value = ''
    renderCanvas()
    applyCanvasEditable()
  }

  /**
   * 从 LogicFlow 图数据里取节点名称。
   * 注意：`getGraphData()` 的 `text` 是 `{ x, y, value }` 对象（不是字符串），
   * 直接 `String(item.text)` 会得到 "[object Object]"，节点名必须取 `text.value`。
   */
  const graphNodeName = (item: any) => {
    const text = item?.text
    if (typeof text === 'string') return text
    return String(text?.value ?? '')
  }

  /**
   * 采撷画布当前内容（含拖动后的最新坐标）：交给 DevFlowSave（#8）。
   * - 已落库节点（含从目录树拖入的引用）：catalog_id = 节点ID、node_key 为画布ID，
   *   后端只补「归属本流程」与坐标，节点在目录树里的位置不动；
   * - 画布上新加的节点：catalog_id 留空，由后端在流程目录下新建目录行与任务行，
   *   于是它在目录树里就出现在该作业流程下
   */
  const collectCanvas = () => {
    const graph: any = lf?.getGraphData?.() ?? { nodes: [], edges: [] }
    const nodes = (graph.nodes ?? []).map((item: any, index: number) => {
      const kind = item?.properties?.kind ?? 'task'
      const nodeType = item?.properties?.nodeType
      const persisted = persistedNodeIds.value.includes(item.id)
      return {
        catalog_id: persisted ? item.id : '',
        node_key: item.id,
        id: item.id,
        node_name: graphNodeName(item),
        node_type: kind === 'task' ? (nodeType ?? '') : kind,
        task_type: kind === 'task' ? (nodeType ?? '') : undefined,
        code_content: scriptContents.value[item.id] ?? '',
        pos_x: Math.round(Number(item.x ?? 0)),
        pos_y: Math.round(Number(item.y ?? 0)),
        node_order: index
      }
    })
    const edges = (graph.edges ?? []).map((item: any) => ({
      from_node_id: item.sourceNodeId,
      to_node_id: item.targetNodeId
    }))
    return { nodes, edges }
  }

  /* ============================ 左侧目录树 ============================ */
  /** 按ID在目录树里找节点（默认上级目录 / 任务属性回填用） */
  const findTreeNode = (id: string): TreeNode | undefined => {
    let found: TreeNode | undefined
    const walk = (nodes: TreeNode[]) => {
      nodes.forEach((node) => {
        if (found) return
        if (node.id === id) {
          found = node
          return
        }
        if (node.children) walk(node.children)
      })
    }
    walk(treeData.value)
    return found
  }

  /** 新建弹窗的默认上级目录：当目录树选中目录或作业流程时自动赋值为选中项，其余情况置为根目录（'0'） */
  const defaultParentId = computed(() => {
    const node = findTreeNode(selectedNodeId.value)
    if (!node || node.kind === 'root') return '0'
    if (node.kind === 'folder' || node.kind === 'flow') return node.id
    return '0'
  })

  /** 按关键字过滤目录树（父节点只要命中或存在命中的子节点就保留） */
  const filterTree = (nodes: TreeNode[], word: string): TreeNode[] => {
    if (!word) return nodes
    const result: TreeNode[] = []
    nodes.forEach((node) => {
      const children = filterTree(node.children ?? [], word)
      if (node.text.includes(word) || children.length) {
        result.push({ ...node, children })
      }
    })
    return result
  }

  /** 渲染用树：去掉项目根节点（项目已由右上角下拉选择），顶层直接展示目录 / 流程 / 节点 */
  const filteredTree = computed<TreeNode[]>(() =>
    filterTree(treeData.value, filterWord.value.trim()).flatMap((node) =>
      node.kind === 'root' ? (node.children ?? []) : [node]
    )
  )

  /** 展开节点：默认不展开；搜索过滤时自动展开命中的分支，其余按用户手动展开的记录 */
  const expandedKeys = computed(() => {
    const word = filterWord.value.trim()
    if (word) {
      const keys: string[] = []
      const walk = (nodes: TreeNode[]) => {
        nodes.forEach((node) => {
          keys.push(node.id)
          if (node.children) walk(node.children)
        })
      }
      walk(filteredTree.value)
      return keys
    }
    return expandedNodeIds.value
  })

  /** 点击目录树：选中节点并打开 / 激活对应页签（节点页签直接进入脚本编辑）
   *  兼容 HTreePanel 的两种传参形式：data 自身或 { data } */
  const handleTreeNodeClick = (param: any) => {
    const data: TreeNode = param?.data ?? param
    if (!data?.id) return
    selectedNodeId.value = data.id
    // 目录只是分类容器，本身没有内容可展示：只选中，不打开页签
    if (data.kind === 'folder') return
    activateTab({
      id: data.id,
      name: data.text,
      kind: data.kind,
      nodeType: data.nodeType
    })
  }

  /** 目录树删除：仅允许删除目录 / 作业流程 / 离线开发节点（项目根不可删） */
  const isTreeNodeDeletable = (node?: TreeNode) => !!node && node.kind !== 'root'

  /** 收集节点及其所有子孙的ID（删父节点时用于同步清理画布与页签） */
  const collectSubtreeIds = (node: TreeNode, acc: Set<string> = new Set<string>()) => {
    acc.add(node.id)
    ;(node.children ?? []).forEach((child) => collectSubtreeIds(child, acc))
    return acc
  }

  /** 收集子树里「离线开发节点」定义的ID（删目录 / 流程时要一并查它们的使用情况） */
  const collectSubtreeNodeIds = (node: TreeNode, acc: string[] = []) => {
    if (node.kind === 'node') acc.push(node.id)
    ;(node.children ?? []).forEach((child) => collectSubtreeNodeIds(child, acc))
    return acc
  }

  /**
   * 查询子树里所有节点定义被哪些作业流程使用（副本来源），按 flow_name 汇总成提示文案。
   * 失败时不阻断删除流程，只是不给「被哪些流程使用」的提示。
   */
  const inspectNodeUsage = async (data: TreeNode) => {
    const nodeIds = collectSubtreeNodeIds(data)
    if (!nodeIds.length) return { rows: [] as any[], flowIds: new Set<string>(), summary: '' }
    const lists = await Promise.all(
      nodeIds.map((id) => queryNodeUsage(id, project.value).catch(() => [] as any[]))
    )
    const rows = lists.flat()
    const flowIds = new Set(rows.map((row) => String(row?.flow_id ?? '')).filter(Boolean))
    const countByFlow = new Map<string, number>()
    rows.forEach((row) => {
      const name = String(row?.flow_name ?? '')
      if (name) countByFlow.set(name, (countByFlow.get(name) ?? 0) + 1)
    })
    const summary = [...countByFlow.entries()]
      .map(([name, count]) => `${name}（${count} 个节点）`)
      .join('、')
    return { rows, flowIds, summary }
  }

  /**
   * 删除目录树节点（#7）：删除前弹确认框；后端 cascade 软删目录 + 物理删脚本/连线，
   * 流程运行中 / 已发布时后端会拒绝（force=false），提示由 http 层统一给出。
   * 删除成功后重载目录树，并把画布 / 页签上对应的节点一并清理。
   */
  const handleTreeDelete = async (data: TreeNode) => {
    if (!isTreeNodeDeletable(data)) return
    if (data.kind === 'flow') {
      const submitted = await isFlowSubmitted(data.id)
      if (submitted) {
        ElMessage.warning('该作业流程已提交审核，不允许删除')
        return
      }
    }
    const kindText =
      data.kind === 'folder' ? '目录' : data.kind === 'flow' ? '作业流程' : '离线开发节点'
    const extra = data.kind === 'node' ? '' : '其下的子节点会一并删除，'
    // 删除前反查：该节点定义被哪些作业流程引用
    const usage = await inspectNodeUsage(data)
    const flowCount = usage.flowIds.size
    const message = usage.summary
      ? `确定删除${kindText}「${data.text}」吗？${extra}该节点已被 ${flowCount} 个作业流程引用：${usage.summary}。` +
        '节点定义与各流程画布共享，删除后它也会同时从所有相关流程画布上消失，且不可恢复。'
      : `确定删除${kindText}「${data.text}」吗？${extra}删除后不可恢复。`
    try {
      await ElMessageBox.confirm(message, '删除提示', {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消'
      })
    } catch {
      // 用户取消
      return
    }
    const removedIds = collectSubtreeIds(data)
    try {
      const res: any = await deleteDevNode({
        catalog_id: data.id,
        cascade: true,
        force: false
      })
      ElMessage.success(res?.msg ?? `已删除${kindText}「${data.text}」`)
    } catch {
      // 删除被拒绝（运行中 / 已发布）：目录树保持不变
      return
    }
    // 画布与页签：被删节点（含子孙）从画布移除、关闭对应页签
    removedIds.forEach((id) => {
      if (nodeById(id)) lf?.deleteNode(id)
      if (pageTabs.value.some((tab) => tab.id === id)) handleTabClose(id)
    })
    if (removedIds.has(selectedNodeId.value)) {
      selectedNodeId.value = ''
    }
    persistedNodeIds.value = persistedNodeIds.value.filter((id) => !removedIds.has(id))
    if (canvasFlowId.value && removedIds.has(canvasFlowId.value)) closeFlowCanvas()
    await loadCatalogTree()
    // 当前打开的画布如果正好使用了被删节点，重载画布让副本节点同步消失
    if (canvasFlowId.value && usage.flowIds.has(canvasFlowId.value)) {
      const restCache = { ...flowCanvasCache.value }
      delete restCache[canvasFlowId.value]
      flowCanvasCache.value = restCache
      await loadFlowCanvas(canvasFlowId.value)
    }
  }

  /** 页签图标：与左侧目录树的资源图标保持一致 */
  const tabIcon = (kind: TreeNode['kind']) =>
    kind === 'root'
      ? Share
      : kind === 'folder'
        ? FolderOpened
        : kind === 'flow'
          ? DocumentCopy
          : Document
  const tabIconColor = (kind: TreeNode['kind']) =>
    kind === 'root'
      ? '#409eff'
      : kind === 'folder'
        ? '#e6a23c'
        : kind === 'flow'
          ? '#409eff'
          : '#67c23a'

  /** 收起画布内的焦点：切到脚本页签后，画布不再响应 Delete 等快捷键 */
  const blurCanvasFocus = () => {
    const active = document.activeElement as HTMLElement | null
    if (active && lf?.container?.contains(active)) active.blur()
  }

  /** 打开或激活页签：左侧目录树与画布右键「编辑脚本」共用 */
  const activateTab = (tab: PageTab) => {
    closeContextMenu()
    // 数据同步节点没有脚本可编：不打开脚本页签，直接弹出结构化配置弹窗
    if (tab.kind === 'node' && tab.nodeType === SYNC_NODE_TYPE) {
      openSyncConfig({ id: tab.id, name: tab.name })
      return
    }
    if (!pageTabs.value.some((item) => item.id === tab.id)) {
      pageTabs.value = [...pageTabs.value, tab]
    }
    activeTabId.value = tab.id
    if (tab.kind === 'node') {
      blurCanvasFocus()
      // 打开节点页签时按需拉一次脚本与调度配置
      void loadNodeTask(tab.id)
      return
    }
    if (tab.kind === 'flow') {
      // 1. 若当前画布本来就是该流程（如从该流程下的节点脚本页签切回流程图），直接复用现有画布，不重新请求
      if (tab.id === canvasFlowId.value) {
        applyCanvasEditable()
        return
      }
      // 2. 若是从其它流程切过来，先保存当前流程的画布快照
      if (canvasFlowId.value) {
        saveFlowCanvasSnapshot(canvasFlowId.value)
      }
      // 3. 尝试从快照恢复目标流程；若不存在快照，再从后端拉取
      if (restoreFlowCanvasSnapshot(tab.id)) {
        return
      }
      void loadFlowCanvas(tab.id)
    }
  }

  /** 按目录树顺序深度优先找第一个作业流程（跳过项目根 / 目录 / 离线开发节点） */
  const findFirstFlow = (nodes: TreeNode[]): TreeNode | undefined => {
    for (const node of nodes) {
      if (node.kind === 'flow') return node
      const child = findFirstFlow(node.children ?? [])
      if (child) return child
    }
    return undefined
  }

  /**
   * 目录树加载完成后：默认选中第一条数据并打开第一个作业流程。
   * 选中项优先取第一个作业流程（与右侧默认打开的页签保持一致），
   * 目录树里没有作业流程时退回第一条可见数据，保证「有数据就有选中态」。
   */
  const openDefaultFlowTab = () => {
    const flow = findFirstFlow(treeData.value)
    selectedNodeId.value = flow?.id ?? filteredTree.value[0]?.id ?? ''
    if (!flow) return
    activateTab({
      id: flow.id,
      name: flow.text,
      kind: flow.kind,
      nodeType: flow.nodeType
    })
  }

  /* ============================ 节点脚本与任务属性 ============================ */
  /**
   * 节点任务配置缓存（OfflineDev.selectTaskByCatalogId）。
   * 只在首次打开页签时拉取，之后保留页面上的编辑内容（与切换页签不丢编辑一致），
   * 需要重新拉取时点工具栏「刷新」。
   */
  const nodeTasks = ref<Record<string, any>>({})

  const loadNodeTask = async (catalogId: string) => {
    if (!catalogId || nodeTasks.value[catalogId]) return
    try {
      const task = (await queryTaskByCatalogId(catalogId)) ?? {}
      nodeTasks.value = { ...nodeTasks.value, [catalogId]: task }
      const backendCode = String(task?.code_content ?? '')
      scriptContents.value = {
        ...scriptContents.value,
        [catalogId]: scriptContents.value[catalogId] || backendCode
      }
      // 执行库初值：hive / hiveddl 节点直接使用系统固定配置的执行库；
      // 其他 SQL 节点使用库里已保存的目标库或默认选中连接列表第一条
      const isFixedDb = FIXED_DB_NODE_TYPES.includes(String(task?.node_type ?? ''))
      const isSql = SQL_NODE_TYPES.includes(String(task?.node_type ?? ''))
      const initialDb = isFixedDb
        ? devConfig.value.hiveddl_connect_id
        : String(task?.target_connect_id ?? '').trim() || (isSql ? defaultDatabase.value : '')
      scriptDatabases.value = {
        ...scriptDatabases.value,
        [catalogId]: initialDb
      }
    } catch {
      // 拉取失败时保持空编辑器，错误提示由 http 层统一给出
    }
  }

  /** 调度周期文案（cron 是实际调度依据，cycle 只用于概览） */
  const CYCLE_TEXT: Record<string, string> = {
    minute: '每分钟',
    hour: '每小时',
    day: '每天',
    week: '每周',
    month: '每月'
  }
  const scheduleText = (task: any) => {
    const cycle = String(task?.cycle ?? '')
    const cron = String(task?.cron ?? '')
    if (!cycle && !cron) return '未配置调度（手工运行）'
    return `${CYCLE_TEXT[cycle] ?? '自定义周期'} cron=${cron || '未配置'}`
  }

  /** 脚本头部注释里的责任人：由节点任务的 owner_id 反查下拉里的姓名 */
  const activeOwnerLabel = computed(() => {
    const ownerId = String(nodeTasks.value[activeTabId.value]?.owner_id ?? '')
    return ownerOptions.value.find((item) => item.value === ownerId)?.label ?? ''
  })

  /** 脚本头部注释里的调度说明 */
  const activeScheduleLabel = computed(() => scheduleText(nodeTasks.value[activeTabId.value]))

  /**
   * 任务属性弹窗「上游依赖」候选：
   * 包含目录树下的所有作业流程与离线开发节点，以及当前画布节点。
   */
  const flowNodeOptions = computed<OptionItem[]>(() => {
    const result: OptionItem[] = []
    const seen = new Set<string>()

    // 1. 遍历目录树，收集所有的作业流程和离线开发节点
    const walk = (nodes: TreeNode[]) => {
      nodes.forEach((n) => {
        if ((n.kind === 'flow' || n.kind === 'node') && !seen.has(n.id)) {
          seen.add(n.id)
          result.push({
            label: n.kind === 'flow' ? `[流程] ${n.text}` : n.text,
            value: n.id
          })
        }
        if (n.children) walk(n.children)
      })
    }
    walk(treeData.value)

    // 2. 当前画布上的节点（若有 taskId/id 未包含则补充）
    flowNodes.value.forEach((node) => {
      const val = String(node.taskId || node.id || '')
      if (node.kind === 'task' && val && !seen.has(val)) {
        seen.add(val)
        result.push({ label: node.name, value: val })
      }
    })

    return result
  })

  /** 点击页签：激活页签并在目录树中同步选中项 */
  const handleTabClick = (tab: PageTab) => {
    selectedNodeId.value = tab.id
    if (activeTabId.value !== tab.id) {
      activateTab(tab)
    }
  }

  /** 关闭页签：优先激活右侧相邻页签，全部关闭后展示占位 */
  const handleTabClose = (id: string) => {
    const index = pageTabs.value.findIndex((item) => item.id === id)
    if (index < 0) return
    pageTabs.value = pageTabs.value.filter((item) => item.id !== id)
    // 页签关闭时清除对应流程的画布快照缓存
    const restCache = { ...flowCanvasCache.value }
    delete restCache[id]
    flowCanvasCache.value = restCache

    if (activeTabId.value !== id) return
    const next = pageTabs.value[index] ?? pageTabs.value[index - 1] ?? null
    activeTabId.value = next?.id ?? ''
    if (next) {
      selectedNodeId.value = next.id
      if (next.kind === 'flow') {
        if (next.id === canvasFlowId.value) {
          applyCanvasEditable()
        } else {
          if (canvasFlowId.value) saveFlowCanvasSnapshot(canvasFlowId.value)
          if (!restoreFlowCanvasSnapshot(next.id)) {
            void loadFlowCanvas(next.id)
          }
        }
      } else if (next.kind === 'node') {
        blurCanvasFocus()
        void loadNodeTask(next.id)
      }
    } else {
      closeFlowCanvas()
    }
  }

  /* ============================ 页签栏：横向滚动与右键菜单 ============================ */
  /** 页签栏容器：滚轮横向滚动、锁定后把页签滚入可视区 */
  const tabbarRef = ref<HTMLElement>()

  /** 页签右键菜单：tabId 为菜单作用的页签，x / y 为视口坐标（菜单按 fixed 定位，避免被页签栏裁剪） */
  const tabContextMenu = ref({ visible: false, x: 0, y: 0, tabId: '' })
  const TAB_MENU_WIDTH = 150
  const TAB_MENU_HEIGHT = 152

  /** 右键页签：把菜单定位到鼠标处，并收敛在视口内 */
  const openTabContextMenu = (tab: PageTab, event: MouseEvent) => {
    closeContextMenu()
    tabContextMenu.value = {
      visible: true,
      x: Math.max(4, Math.min(event.clientX, window.innerWidth - TAB_MENU_WIDTH - 4)),
      y: Math.max(4, Math.min(event.clientY, window.innerHeight - TAB_MENU_HEIGHT - 4)),
      tabId: tab.id
    }
  }

  const closeTabContextMenu = () => {
    if (tabContextMenu.value.visible) tabContextMenu.value.visible = false
  }

  /** 菜单作用的页签下标 */
  const tabMenuIndex = computed(() =>
    pageTabs.value.findIndex((tab) => tab.id === tabContextMenu.value.tabId)
  )

  /** 菜单各项是否可用：没有可关闭的页签时置灰 */
  const tabMenuState = computed(() => {
    const index = tabMenuIndex.value
    return {
      canLock: index > 0,
      canCloseLeft: index > 0,
      canCloseRight: index >= 0 && index < pageTabs.value.length - 1,
      canCloseOthers: index >= 0 && pageTabs.value.length > 1
    }
  })

  /** 把指定页签滚进页签栏可视区：页签较多时，锁定 / 关闭后仍能看到它 */
  const scrollTabIntoView = (id: string) => {
    const bar = tabbarRef.value
    if (!bar || !id) return
    const item = bar.querySelector<HTMLElement>(`[data-tab-id="${id}"]`)
    if (!item) return
    const left = item.offsetLeft
    const right = left + item.offsetWidth
    if (left < bar.scrollLeft) {
      bar.scrollLeft = Math.max(0, left - 8)
    } else if (right > bar.scrollLeft + bar.clientWidth) {
      bar.scrollLeft = right - bar.clientWidth + 8
    }
  }

  /** 页签栏滚轮：竖向滚轮转成横向滚动（页签总宽超出页签栏时） */
  const handleTabbarWheel = (event: WheelEvent) => {
    const bar = tabbarRef.value
    if (!bar || bar.scrollWidth <= bar.clientWidth) return
    // 触控板横向滑动沿用原生滚动
    if (Math.abs(event.deltaX) > Math.abs(event.deltaY)) return
    event.preventDefault()
    bar.scrollLeft += event.deltaY
  }

  /**
   * 批量关闭页签：若当前激活的页签也在关闭范围内，先切到保留页签。
   * 否则 handleTabClose 会去找相邻页签，可能落到同样要关掉的页签上。
   */
  const closeTabsByIds = (ids: string[], keep?: PageTab) => {
    const unique = [...new Set(ids)].filter((id) => pageTabs.value.some((tab) => tab.id === id))
    if (!unique.length) return 0
    if (keep && unique.includes(activeTabId.value)) {
      const stillOpen = pageTabs.value.find((tab) => tab.id === keep.id)
      if (stillOpen) activateTab(stillOpen)
    }
    unique.forEach((id) => handleTabClose(id))
    return unique.length
  }

  /** 菜单：锁定 —— 把当前页签移到第一位（固定在页签栏最左侧） */
  const handleTabLock = () => {
    const id = tabContextMenu.value.tabId
    closeTabContextMenu()
    const index = pageTabs.value.findIndex((tab) => tab.id === id)
    if (index <= 0) return
    const target = pageTabs.value[index]
    pageTabs.value = [target, ...pageTabs.value.filter((tab) => tab.id !== id)]
    requestAnimationFrame(() => scrollTabIntoView(id))
    ElMessage.success(`已锁定「${target.name}」，该页签固定在最前`)
  }

  /** 菜单：关闭左侧标签 */
  const handleTabCloseLeft = () => {
    const index = tabMenuIndex.value
    const target = pageTabs.value[index]
    closeTabContextMenu()
    if (!target || index <= 0) return
    const count = closeTabsByIds(
      pageTabs.value.slice(0, index).map((tab) => tab.id),
      target
    )
    if (count) ElMessage.success(`已关闭左侧 ${count} 个标签页`)
  }

  /** 菜单：关闭右侧标签 */
  const handleTabCloseRight = () => {
    const index = tabMenuIndex.value
    const target = pageTabs.value[index]
    closeTabContextMenu()
    if (!target || index < 0) return
    const count = closeTabsByIds(
      pageTabs.value.slice(index + 1).map((tab) => tab.id),
      target
    )
    if (count) ElMessage.success(`已关闭右侧 ${count} 个标签页`)
  }

  /** 菜单：关闭其它标签 */
  const handleTabCloseOthers = () => {
    const index = tabMenuIndex.value
    const target = pageTabs.value[index]
    closeTabContextMenu()
    if (!target) return
    const count = closeTabsByIds(
      pageTabs.value.filter((tab) => tab.id !== target.id).map((tab) => tab.id),
      target
    )
    if (count) ElMessage.success(`已关闭其它 ${count} 个标签页`)
  }

  /** 脚本编辑器内容变化：按页签缓存 */
  const handleScriptUpdate = (value: string) => {
    const tab = scriptTab.value
    if (!tab) return
    scriptContents.value = { ...scriptContents.value, [tab.id]: value }
  }

  /**
   * 节点是否已落库（能存脚本的前提）：后端按 `bdst_dev_task` 配置行更新，
   * 库里没有这一行的节点（画布上刚拖出来、还没点「保存」的节点）存不进去。
   *
   * <p>三种判据取并集（画布上的节点现在也在目录树里，先命中第一种；画布上刚新建、
   * 还没点「保存」的节点三种都不命中，会被拦下并提示先保存）。
   */
  const isPersistedNode = (nodeId: string) =>
    !!findTreeNode(nodeId) ||
    persistedNodeIds.value.includes(nodeId) ||
    !!String(nodeTasks.value[nodeId]?.task_id ?? '')

  /**
   * 节点类型常量：页面里需要按类型分流的只有 sync（数据同步走弹窗而不是脚本编辑器），
   * 其余 SQL / Python 类型沿用 NODE_TYPES 的定义，不额外维护一份。
   */
  const SYNC_NODE_TYPE = 'sync'

  /** SQL 类节点（执行脚本时需要目标库）：与后端 DevNodeConstants.SQL_NODE_TYPES 一致 */
  const SQL_NODE_TYPES = ['hive', 'sparksql', 'hiveddl']

  /** 执行库由系统配置文件固定指定的节点类型：与后端 DevNodeConstants.FIXED_CONNECT_NODE_TYPES 一致 */
  const FIXED_DB_NODE_TYPES = ['hive', 'hiveddl']

  /** 当前脚本页签的执行库（hive / hiveddl 固定取系统配置，其余 SQL 节点选填） */
  const scriptDatabase = computed(() => scriptDatabases.value[scriptTab.value?.id ?? ''] ?? '')

  /** 脚本编辑器里选择执行库：按页签缓存，保存脚本时与 code_content 一起提交 */
  const handleScriptDatabaseUpdate = (value: string) => {
    const tab = scriptTab.value
    if (!tab) return
    scriptDatabases.value = { ...scriptDatabases.value, [tab.id]: value }
  }

  /**
   * 执行库校验：hive / hiveddl 由配置文件固定绑定执行库，无需页面手动选择；
   * 保存/运行前需校验当前登录人是否有该库权限（在已授权执行库列表中找到对应的库）；
   * 其他 SQL 节点选填（留空按系统主库）。
   */
  const ensureScriptDatabase = (tab: PageTab) => {
    if (FIXED_DB_NODE_TYPES.includes(String(tab.nodeType))) {
      const targetId = String(devConfig.value.hiveddl_connect_id ?? '').trim()
      const found = connectOptions.value.some(
        (item) => String(item.value).trim() === targetId
      )
      if (!found) {
        const dbName = devConfig.value.hiveddl_connect_name || targetId
        ElMessage.warning(`您没有执行库「${dbName}」的权限，无法保存`)
        return false
      }
      if (!scriptDatabases.value[tab.id]) {
        scriptDatabases.value[tab.id] = devConfig.value.hiveddl_connect_id
      }
    }
    return true
  }

  /**
   * 脚本落库（#11）：只传 catalog_id + code_content（SQL 节点可带 target_connect_id），其余字段不动。
   *
   * <p>**不要求节点已归属流程**：挂在目录下的节点同样是可执行的节点定义，也要能存脚本
   * （否则它既进不了流程运行、又永远没有内容可供正式运行/试跑）。
   * 只拦住「还没落库」的节点（画布上刚拖出来、未点「保存」）。
   *
   * @param silent true 时不弹成功提示（流程运行前自动保存用）
   * @param targetConnectId 执行库（SQL 节点）：非空时与脚本一起落库（hiveddl 必传）
   * @return 是否已成功落库
   */
  const persistScript = async (
    nodeId: string,
    nodeName: string,
    value: string,
    silent = false,
    targetConnectId = ''
  ): Promise<boolean> => {
    if (!isPersistedNode(nodeId)) {
      ElMessage.warning('该节点还没保存到流程，请先在画布上点「保存」再提交脚本')
      return false
    }
    const isFixedDb =
      (scriptTab.value?.id === nodeId && FIXED_DB_NODE_TYPES.includes(String(scriptTab.value?.nodeType)))
      || FIXED_DB_NODE_TYPES.includes(String(nodeTasks.value[nodeId]?.node_type ?? ''))
    if (isFixedDb) {
      const targetId = String(devConfig.value.hiveddl_connect_id ?? '').trim()
      const found = connectOptions.value.some(
        (item) => String(item.value).trim() === targetId
      )
      if (!found) {
        const dbName = devConfig.value.hiveddl_connect_name || targetId
        if (!silent) ElMessage.warning(`您没有执行库「${dbName}」的权限，无法保存`)
        return false
      }
    }
    try {
      const payload: Parameters<typeof saveDevTask>[0] = {
        catalog_id: nodeId,
        code_content: value
      }
      if (isFixedDb) {
        payload.target_connect_id = devConfig.value.hiveddl_connect_id
      } else if (targetConnectId !== undefined && targetConnectId !== null) {
        payload.target_connect_id = targetConnectId
      }
      await saveDevTask(payload)
      await loadNodeTaskAfterSave(nodeId)
      if (!silent) ElMessage.success(`节点「${nodeName}」脚本已保存`)
      return true
    } catch {
      // 保存失败：保留编辑器内容，提示由 http 层统一给出
      return false
    }
  }

  /** 脚本提交（#11）：编辑器「保存」按钮 */
  const handleScriptSubmit = async (value: string) => {
    const tab = scriptTab.value
    if (!tab) return
    scriptContents.value = { ...scriptContents.value, [tab.id]: value }
    if (!ensureScriptDatabase(tab)) return
    await persistScript(tab.id, tab.name, value, false, scriptDatabase.value)
  }

  /** 脚本保存后同步一次任务配置缓存（把最新的 code_content 写回缓存） */
  const loadNodeTaskAfterSave = async (catalogId: string) => {
    const rest = { ...nodeTasks.value }
    delete rest[catalogId]
    nodeTasks.value = rest
    await loadNodeTask(catalogId)
  }

  /* ============================ 画布：LogicFlow 节点模型 ============================ */
  const nodeById = (id: string) => flowNodes.value.find((item) => item.id === id)

  /** 任务节点可双击打开编辑节点弹窗，开始/结束节点不可编辑 */
  const isTaskNode = (node: FlowNode) => node.kind === 'task'

  /** 自定义节点 Model：按节点类型着色、固定尺寸与左右锚点，并支持运行高亮 */
  class OdNodeModel extends RectNodeModel<OdNodeProperties> {
    setAttributes() {
      super.setAttributes()
      this.radius = 8
      this.minWidth = NODE_WIDTH
      this.maxWidth = NODE_WIDTH
      this.minHeight = NODE_HEIGHT
      this.maxHeight = NODE_HEIGHT
      this.textHeight = 34
    }

    getNodeStyle() {
      const style = super.getNodeStyle()
      const { kind, borderColor, active } = this.properties
      style.radius = 8
      style.strokeWidth = active ? 3 : 2
      if (active) {
        // 运行结果面板当前展示的节点：蓝色描边高亮
        style.fill = '#ffffff'
        style.stroke = '#409eff'
        return style
      }
      if (kind === 'start') {
        style.fill = '#f0f9eb'
        style.stroke = '#95d475'
      } else if (kind === 'end') {
        style.fill = '#f5f7fa'
        style.stroke = '#dcdfe6'
      } else {
        style.fill = '#ffffff'
        style.stroke = borderColor ?? '#dcdfe6'
      }
      if (this.isSelected) {
        // 选中态不用外框表达，直接让节点本身描边高亮
        style.stroke = '#409eff'
        style.strokeWidth = 3
      }
      return style
    }

    /** 选中 / 悬浮时 LogicFlow 会额外画一层 outline，这里返回透明样式，选中效果只由节点自身高亮表达 */
    getOutlineStyle() {
      return { fill: 'none', stroke: 'transparent', strokeWidth: 0 }
    }

    getTextStyle() {
      const style = super.getTextStyle()
      style.fontSize = 12
      style.color = '#303133'
      style.overflowMode = 'autoWrap'
      style.textWidth = NODE_WIDTH - 24
      style.lineHeight = 1.3
      return style
    }

    getDefaultAnchor() {
      const anchors = super.getDefaultAnchor()
      // 仅保留左右锚点：开始节点只有右侧出口，结束节点只有左侧入口
      const left = anchors[3]
      const right = anchors[1]
      if (this.properties.kind === 'start') return [right]
      if (this.properties.kind === 'end') return [left]
      return [left, right]
    }
  }

  /** 自定义节点 View：复用内置矩形节点渲染 */
  class OdNodeView extends RectNode {}
  // 置为 false 以便 LogicFlow 自动包裹 mobx observer，从而响应属性变化
  OdNodeView.isObserved = false

  /* ============================ 画布：LogicFlow 实例 ============================ */
  const canvasRef = ref<HTMLDivElement>()
  /** 画布外层容器：节点右键菜单相对它定位，避免菜单超出画布范围 */
  const canvasWrapRef = ref<HTMLDivElement>()
  let lf: LogicFlow | null = null

  /** FlowNode 元数据 → LogicFlow 节点配置 */
  const toNodeConfig = (node: FlowNode) => ({
    id: node.id,
    type: 'od-node',
    x: node.x,
    y: node.y,
    text: node.name,
    properties: {
      kind: node.kind,
      nodeType: node.nodeType,
      borderColor: node.borderColor,
      active: node.id === activeNodeId.value,
      width: NODE_WIDTH,
      height: NODE_HEIGHT,
      radius: 8
    } as OdNodeProperties
  })

  /**
   * 连线锚点：默认「右侧出口 → 左侧入口」；目标节点在左侧时反向。
   *
   * <p>LogicFlow 在不指定锚点时按「离目标最近」自动挑锚点，两节点上下对齐时左右锚点距离相同，
   * 会挑到数组里靠前的左侧锚点，导致刷新后连线的出入方向与画布上拖出来的方向不一致。
   * 这里按节点相对位置显式指定锚点，保证连线方向稳定。
   */
  const edgeAnchorIds = (from: string, to: string) => {
    const fromNode = flowNodes.value.find((item) => item.id === from)
    const toNode = flowNodes.value.find((item) => item.id === to)
    // 开始节点只有右侧出口、结束节点只有左侧入口：固定使用各自唯一的锚点
    const fixedForward = fromNode?.kind === 'start' || toNode?.kind === 'end'
    const backward = !fixedForward && !!fromNode && !!toNode && toNode.x < fromNode.x
    return backward
      ? { sourceAnchorId: `${from}_3`, targetAnchorId: `${to}_1` }
      : { sourceAnchorId: `${from}_1`, targetAnchorId: `${to}_3` }
  }

  /**
   * 画布自适应：只在流程图超出视口时缩小到一屏可见，小于视口时保持 1:1。
   *
   * <p>不使用 LogicFlow 内置 fitView：它会把小流程图放大，节点尺寸与位置观感会跟着变；
   * 另外内置缩放下限为 0.2，超宽流程图会缩不动而停留在 1:1。
   */
  const fitFlowView = () => {
    if (!lf) return
    const model = lf.graphModel
    const rect = model.getVirtualRectSize()
    const width = Number(rect?.width ?? 0)
    const height = Number(rect?.height ?? 0)
    const containerWidth = Number(model.width ?? 0)
    const containerHeight = Number(model.height ?? 0)
    if (!width || !height || !containerWidth || !containerHeight) return
    const padding = 40
    const ratio = Math.min(
      1,
      (containerWidth - padding) / width,
      (containerHeight - padding) / height
    )
    lf.zoom(Math.max(ratio, 0.05))
    lf.translateCenter()
  }

  /** 初始化画布并渲染初始流程图 */
  const initFlow = () => {
    if (!canvasRef.value) return
    lf = new LogicFlow({
      container: canvasRef.value,
      grid: {
        size: 16,
        visible: true,
        type: 'dot',
        config: { color: '#dcdfe6', thickness: 1 }
      },
      edgeType: 'bezier',
      textEdit: false,
      adjustEdge: false,
      allowRotate: false,
      allowResize: false,
      history: false,
      // 开启画布键盘操作：Delete / Backspace 删除选中节点、连线
      keyboard: {
        enabled: true,
        shortcuts: [
          // 覆盖内置的复制 / 粘贴 / 撤销 / 重做快捷键，避免出现 flowNodes 之外的元素
          {
            keys: [
              'ctrl + c',
              'cmd + c',
              'ctrl + v',
              'cmd + v',
              'ctrl + z',
              'cmd + z',
              'ctrl + y',
              'cmd + y'
            ],
            callback: () => true
          },
          { keys: ['delete', 'backspace'], callback: () => handleDeleteSelected() }
        ]
      },
      style: {
        baseEdge: { stroke: '#b1b3b8', strokeWidth: 2 },
        bezier: { stroke: '#b1b3b8', strokeWidth: 2 },
        anchor: { stroke: '#409eff', fill: '#ffffff', r: 4 }
      }
    })
    lf.register({ type: 'od-node', view: OdNodeView, model: OdNodeModel })
    // 允许缩到更小，超宽流程图初始化时才能一屏显示全部内容
    lf.setZoomMiniSize(0.05)
    renderCanvas()
    lf.on('node:click', ({ data }) => {
      closeContextMenu()
      handleNodeClick(data.id)
    })
    // 节点双击不再打开任何弹窗，所有操作通过右键菜单选项进行
    // 节点被删除（键盘 / 右键菜单）：同步画布元数据与运行结果
    lf.on('node:delete', ({ data }) => handleNodeDeleted(data.id))
    // 右键节点弹出「编辑 / 删除」菜单，右键或点击空白处关闭
    lf.on('node:contextmenu', ({ data, e }) => openContextMenu(data.id, e.clientX, e.clientY))
    lf.on('blank:click', () => closeContextMenu())
    lf.on('blank:contextmenu', () => closeContextMenu())
  }

  /* ============================ 新建弹窗 ============================ */
  const createFolderRef = ref()
  const createFlowRef = ref()
  const createNodeRef = ref()
  const editNodeRef = ref()
  /** 编辑目录 / 离线开发节点弹窗（名称、负责人、描述） */
  const editCatalogRef = ref()
  const editCatalogVisible = ref(false)
  /** 四个弹窗的显示状态：弹窗组件内部通过 open() 置为 true */
  const createFolderVisible = ref(false)
  const createFlowVisible = ref(false)
  const createNodeVisible = ref(false)
  const editNodeVisible = ref(false)
  /** 任务属性弹窗：画布节点右键菜单 / 目录树上「离线开发节点」右侧的图标均可打开 */
  const taskPropRef = ref()
  const taskPropVisible = ref(false)
  /** 数据同步配置弹窗（sync 节点专用：不写脚本，配置源库 / 目标库 / 字段映射） */
  const syncConfigRef = ref()
  const syncConfigVisible = ref(false)

  type CreateCommand = 'folder' | 'flow' | 'node'

  /** 左侧「+」按钮：三个入口都通过弹窗采集信息 */
  const handleCreateCommand = (command: CreateCommand) => {
    const targetParent = defaultParentId.value
    if (command === 'folder') {
      createFolderRef.value?.open(targetParent)
    } else if (command === 'flow') {
      createFlowRef.value?.open(targetParent)
    } else {
      createNodeRef.value?.open(targetParent)
    }
  }

  /** 打开任务属性弹窗：作业流程ID与名称 */
  const handleOpenTaskProperty = async (node: TreeNode) => {
    if (node.kind === 'flow') {
      const submitted = await isFlowSubmitted(node.id)
      if (submitted) {
        ElMessage.warning('该作业流程已提交审核，不允许编辑任务属性')
        return
      }
    }
    taskPropRef.value?.open({
      catalog_id: node.id,
      name: node.text
    })
  }

  /** 画布工具栏：打开当前作业流程的任务属性弹窗 */
  const handleOpenCurrentFlowProperty = async () => {
    const flowId = activeTab.value?.id
    if (!flowId) return
    if (flowLocked.value || (await isFlowSubmitted(flowId))) {
      ElMessage.warning('该作业流程已提交审核，不允许编辑任务属性')
      return
    }
    taskPropRef.value?.open({
      catalog_id: flowId,
      name: activeTab.value.name
    })
  }

  /** 打开编辑弹窗：回填目录树上的名称、负责人、描述 */
  const handleOpenCatalogEdit = (node: TreeNode) => {
    editCatalogRef.value?.open({
      id: node.id,
      kind: node.kind,
      name: node.text,
      owner: node.ownerId ?? '',
      memo: node.memo ?? ''
    })
  }

  /**
   * 编辑保存：目录走 DevCatalogSave，节点复用 DevTaskSave。
   * 节点的名称改了要同步画布文字与页签，所以交给任务属性同一条成功回调处理。
   */
  const handleCatalogEditSubmit = async (payload: any) => {
    if (payload.kind === 'folder') {
      await saveDevCatalog({
        catalog_id: payload.id,
        node_name: payload.name,
        owner_id: payload.owner || undefined,
        memo: payload.memo
      })
      await loadCatalogTree()
      return
    }
    const res: any = await saveDevTask({
      catalog_id: payload.id,
      node_name: payload.name,
      owner_id: payload.owner || undefined,
      memo: payload.memo
    })
    await handleTaskPropertySuccess(res)
  }

  /**
   * 打开数据同步配置弹窗（sync 节点）：sync 节点不写脚本，
   * 源库 / 目标库 / 表 / 字段映射都在弹窗里配置，保存时编译成执行器的 JSON 规格。
   */
  const openSyncConfig = (node: { id: string; name: string }) => {
    if (!node?.id) return
    syncConfigRef.value?.open({ catalog_id: node.id, name: node.name })
  }

  /* ============================ 新建：DevNode（#5） ============================ */
  /** 新建目录：上级只能是项目根 / 目录，落库后重载目录树 */
  const handleFolderSubmit = async (payload: any) => {
    await createDevNode({
      project_id: project.value,
      parent_id: payload.parentId,
      node_type: 'folder',
      node_name: payload.name,
      owner_id: payload.owner,
      memo: payload.memo
    })
    await loadCatalogTree()
  }

  /** 新建作业流程：落库后重载目录树 */
  const handleFlowSubmit = async (payload: any) => {
    await createDevNode({
      project_id: project.value,
      parent_id: payload.parentId,
      node_type: 'flow',
      node_name: payload.name,
      owner_id: payload.owner,
      memo: payload.memo
    })
    await loadCatalogTree()
  }

  /**
   * 新建离线开发节点：目录行 + 任务行一次建好（DevNodeComponent 内部先校验上级与同级重名）。
   * 画布上的节点走「左侧节点类型 → 工具栏保存（#8）」这条路，这里不再往画布上追加，
   * 否则新建的目录行会挂在目录/项目根下，与画布所在的流程对不上。
   */
  const handleNodeSubmit = async (payload: any) => {
    await createDevNode({
      project_id: project.value,
      parent_id: payload.parentId,
      node_type: 'node',
      node_name: payload.name,
      owner_id: payload.owner,
      memo: payload.memo,
      task_type: payload.nodeType
    })
    await loadCatalogTree()
  }

  /**
   * 任务属性保存后：发布状态 / 责任人 / 节点名称都可能变。
   * 名称改的就是树上那一行（画布与目录树同一份数据），所以顺手把当前画布上的节点文字、
   * 页签标题、脚本缓存里的名称一起换掉，避免「树上已改名、画布还是旧名」，最后重载目录树。
   */
  const handleTaskPropertySuccess = async (payload?: any) => {
    const nodeId = String(payload?.catalog_id ?? '')
    const newName = String(payload?.node_name ?? '')
    const node = nodeId ? nodeById(nodeId) : undefined
    if (node && newName && node.name !== newName) {
      node.name = newName
      lf?.updateText(nodeId, newName)
      pageTabs.value = pageTabs.value.map((tab) =>
        tab.id === nodeId ? { ...tab, name: newName } : tab
      )
    }
    const task = nodeId ? nodeTasks.value[nodeId] : undefined
    if (task && newName && String(task.node_name ?? '') !== newName) {
      nodeTasks.value = { ...nodeTasks.value, [nodeId]: { ...task, node_name: newName } }
    }
    await loadCatalogTree()
  }

  /**
   * 数据同步配置保存后：失效该节点的任务配置缓存，下次打开弹窗按库里最新的 JSON 规格回填。
   * 同步配置不改节点名称与归属，目录树无需重载。
   */
  const handleSyncConfigSuccess = async (payload?: any) => {
    const nodeId = String(payload?.catalog_id ?? '')
    if (!nodeId) return
    await loadNodeTaskAfterSave(nodeId)
  }

  /* ============================ 画布：编辑节点 ============================ */
  /** 双击任务节点打开「编辑节点」弹窗 */
  const handleNodeDblClick = (nodeId: string) => {
    const node = nodeById(nodeId)
    if (!node || !isTaskNode(node)) return
    editNodeRef.value?.open({ id: node.id, name: node.name })
  }

  /** 编辑节点保存：先同步画布，改名由工具栏「保存」（#8）落库 */
  const handleNodeEditSuccess = (payload: { id: string; name: string }) => {
    const node = nodeById(payload.id)
    if (node) node.name = payload.name
    lf?.updateText(payload.id, payload.name)
    // 已打开的脚本页签（文件名取自节点名称）跟随改名
    pageTabs.value = pageTabs.value.map((tab) =>
      tab.id === payload.id ? { ...tab, name: payload.name } : tab
    )
  }

  /* ============================ 画布：节点右键菜单与删除 ============================ */
  /** 右键菜单尺寸：用于把菜单收敛在画布内 */
  const MENU_WIDTH = 140

  /** 节点右键菜单状态：nodeId 为菜单作用的节点，x / y 为相对画布的坐标 */
  const contextMenu = ref({
    visible: false,
    x: 0,
    y: 0,
    nodeId: ''
  })
  /** 菜单作用的节点 */
  const contextMenuNode = computed(() =>
    contextMenu.value.nodeId ? nodeById(contextMenu.value.nodeId) : undefined
  )

  /** 开始 / 结束节点是流程出入口，不参与删除 */
  const isNodeDeletable = (node?: FlowNode) => !!node && node.kind === 'task'

  const closeContextMenu = () => {
    if (contextMenu.value.visible) contextMenu.value.visible = false
  }

  /** 打开节点右键菜单：把鼠标位置换算成相对画布的坐标并收敛在画布内 */
  const openContextMenu = (nodeId: string, clientX: number, clientY: number) => {
    const node = nodeById(nodeId)
    if (!node) return
    // start / end 出入口节点没有任务属性与脚本，不弹出右键菜单
    if (node.kind !== 'task') return
    // 已提交流程只保留「查看脚本」，无 nodeType 节点不弹出
    if (flowLocked.value && !node.nodeType) return

    const rect = canvasWrapRef.value?.getBoundingClientRect()
    const width = rect?.width ?? 0
    const height = rect?.height ?? 0
    // 已提交时菜单仅保留「查看脚本」1项(~42px)，未提交时为 4 项(~150px)
    const menuHeight = flowLocked.value ? 42 : 150
    contextMenu.value = {
      visible: true,
      x: Math.max(4, Math.min(clientX - (rect?.left ?? 0), Math.max(4, width - MENU_WIDTH - 4))),
      y: Math.max(4, Math.min(clientY - (rect?.top ?? 0), Math.max(4, height - menuHeight - 4))),
      nodeId
    }
  }

  /** 节点脚本查看弹窗状态 */
  const viewScriptDialog = ref({
    visible: false,
    name: '',
    nodeType: '',
    content: '',
    loading: false
  })

  const escapeHtml = (value: string) =>
    value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')

  const NODE_TYPE_HLJS_LANG: Record<string, string> = {
    hive: 'sql',
    sparksql: 'sql',
    hiveddl: 'sql',
    hive_ddl: 'sql',
    pyspark: 'python',
    python: 'python',
    shell: 'bash',
    sync: 'json',
    unstructured: 'json',
    unstructured_sync: 'json'
  }

  const highlightScriptCode = (code: string, nodeType?: string) => {
    if (!code) return ''
    const lang = NODE_TYPE_HLJS_LANG[String(nodeType ?? '').toLowerCase()] ?? ''
    try {
      if (lang && hljs.getLanguage(lang)) {
        return hljs.highlight(code, { language: lang, ignoreIllegals: true }).value
      }
      return hljs.highlightAuto(code).value
    } catch {
      return escapeHtml(code)
    }
  }

  const viewScriptHighlighted = computed(() => {
    return highlightScriptCode(viewScriptDialog.value.content, viewScriptDialog.value.nodeType)
  })

  const viewScriptLines = computed(() => {
    const lines = (viewScriptDialog.value.content || '').split('\n').length
    return lines > 0 ? lines : 1
  })

  /** 菜单：查看脚本（只读弹窗，支持未提交及已提交流程查看节点脚本） */
  const handleContextMenuViewScript = async () => {
    const node = contextMenuNode.value
    closeContextMenu()
    if (!node?.nodeType) return

    viewScriptDialog.value = {
      visible: true,
      name: node.name,
      nodeType: node.nodeType,
      content: scriptContents.value[node.id] ?? '',
      loading: false
    }

    // 如果当前尚未加载过该节点的脚本内容，则向后端请求
    if (!(node.id in scriptContents.value)) {
      viewScriptDialog.value.loading = true
      try {
        const task = await queryTaskByCatalogId(node.id)
        const code = String(task?.code_content ?? '')
        scriptContents.value = { ...scriptContents.value, [node.id]: code }
        if (task) {
          nodeTasks.value = { ...nodeTasks.value, [node.id]: task }
          // 执行库一起回填：否则先看脚本、再打开编辑器时会显示成「未选库」（缓存已命中，不会重新拉）
          const isFixedDb = FIXED_DB_NODE_TYPES.includes(String(task.node_type ?? ''))
          scriptDatabases.value = {
            ...scriptDatabases.value,
            [node.id]: isFixedDb
              ? devConfig.value.hiveddl_connect_id
              : String(task.target_connect_id ?? '').trim() || defaultDatabase.value
          }
          seedScriptDatabases()
        }
        viewScriptDialog.value.content = code
      } catch {
        viewScriptDialog.value.content = ''
      } finally {
        viewScriptDialog.value.loading = false
      }
    }
  }

  /** 复制脚本内容到剪贴板 */
  const handleCopyScript = async () => {
    if (!viewScriptDialog.value.content) return
    try {
      if (navigator?.clipboard?.writeText) {
        await navigator.clipboard.writeText(viewScriptDialog.value.content)
        ElMessage.success('脚本内容已复制到剪贴板')
      } else {
        const textarea = document.createElement('textarea')
        textarea.value = viewScriptDialog.value.content
        textarea.style.position = 'fixed'
        textarea.style.opacity = '0'
        document.body.appendChild(textarea)
        textarea.select()
        document.execCommand('copy')
        document.body.removeChild(textarea)
        ElMessage.success('脚本内容已复制到剪贴板')
      }
    } catch {
      ElMessage.error('复制失败，请手动复制')
    }
  }

  /** 菜单：编辑节点（等价于双击节点） */
  const handleContextMenuEdit = () => {
    const node = contextMenuNode.value
    closeContextMenu()
    if (!node || !isTaskNode(node)) return
    editNodeRef.value?.open({ id: node.id, name: node.name })
  }

  /** 菜单：编辑脚本（按节点类型打开对应语言的脚本编辑器） */
  const handleContextMenuScript = () => {
    const node = contextMenuNode.value
    closeContextMenu()
    if (!node?.nodeType) return
    activateTab({
      id: node.id,
      name: node.name,
      kind: 'node',
      nodeType: node.nodeType
    })
  }

  /** 菜单：删除节点 */
  const handleContextMenuDelete = () => {
    const node = contextMenuNode.value
    closeContextMenu()
    if (node) handleDeleteNodes([node.id])
  }

  /**
   * 删除画布节点：只从画布上移除，节点定义、脚本、调度配置全部保留在目录树里。
   * 已落库的节点在点「保存」时由后端把坐标清掉（节点仍归属本流程，只是不在画布上），
   * 之后还可以从树里再拖回画布；画布上新加、还没保存的节点直接移除。
   * 与节点相连的连线由 LogicFlow 级联删除，保存时后端会整流程重建连线。
   */
  const handleDeleteNodes = (nodeIds: string[]) => {
    if (!lf) return
    if (flowLocked.value) {
      ElMessage.warning('该作业流程已提交审核，不允许再修改流程图；请等待审核结果')
      return
    }
    const deletable = nodeIds.filter((id) => isNodeDeletable(nodeById(id)))
    if (deletable.length !== nodeIds.length) {
      ElMessage.warning('开始 / 结束节点不可删除')
    }
    if (!deletable.length) return
    const names = deletable.map((id) => nodeById(id)?.name ?? '')
    deletable.forEach((id) => lf?.deleteNode(id))
    // 画布节点被移除后关闭对应的脚本页签
    deletable.forEach((id) => handleTabClose(id))
    ElMessage.success(
      deletable.length > 1
        ? `已从画布移除 ${deletable.length} 个节点（节点定义与脚本仍保留在左侧目录树中）`
        : `已从画布移除节点「${names[0]}」（节点定义与脚本仍保留在左侧目录树中，可随时拖回画布复用）`
    )
  }

  /** 节点从画布移除后同步画布元数据与运行结果，保证视图与数据一致 */
  const handleNodeDeleted = (nodeId: string) => {
    // 注意：persistedNodeIds 不在这里清理——从画布移除的已落库节点直到「保存」前仍归属本流程，
    // 保留它可避免「删除后立刻把同名节点再拖一遍」被当成新节点（保存时后端会把坐标清掉，
    // 节点与脚本仍留在目录树里，下次拖回画布会被「同名复用」重新落位）。
    flowNodes.value = flowNodes.value.filter((node) => node.id !== nodeId)
    const results = { ...runResults.value }
    delete results[nodeId]
    runResults.value = results
    if (activeNodeId.value === nodeId) activeNodeId.value = ''
  }

  /** 键盘 Delete / Backspace：删除画布中选中的节点与连线 */
  const handleDeleteSelected = () => {
    // 已提交审核的流程图只读：不接受键盘删除（画布此时也处于 silent 只读模式）
    if (flowLocked.value) return false
    // 传 true：选中的节点/连线之外，同时带上两端未被选中的连线
    const elements = lf?.getSelectElements(true)
    if (!elements) return true
    const nodeIds = (elements.nodes ?? []).map((node) => node.id)
    const edgeIds = (elements.edges ?? []).map((edge) => edge.id)
    if (!nodeIds.length && !edgeIds.length) return true
    edgeIds.forEach((id) => lf?.deleteEdge(id))
    handleDeleteNodes(nodeIds)
    // 返回 false 阻止浏览器默认行为（Backspace 回退页面）
    return false
  }

  /* ============================ 画布：节点类型面板 ============================ */
  /** 点击左侧节点类型，在画布空白处追加一个节点 */
  const handleAddNodeToCanvas = (type?: NodeTypeItem, presetName?: string) => {
    if (!type || !lf) return
    if (flowLocked.value) {
      ElMessage.warning('该作业流程已提交审核，不允许再修改流程图；请等待审核结果')
      return
    }
    const taskIndex = flowNodes.value.filter((item) => item.kind === 'task').length
    const node: FlowNode = {
      id: `${type.value}_${Date.now()}`,
      name: presetName ?? `${type.label} 节点`,
      kind: 'task',
      nodeType: type.value,
      // 排在既有任务节点下方，避免与开始 / 结束节点重叠
      x: 350 + (taskIndex % 4) * 260,
      y: 579 + Math.floor(taskIndex / 4) * 90,
      borderColor: type.color
    }
    flowNodes.value = [...flowNodes.value, node]
    lf.addNode(toNodeConfig(node))
  }

  /* ============================ 画布：目录树节点拖入 ============================ */
  /** 拖拽源：仅左侧目录树里的离线开发节点可拖入画布 */
  const dragTreeNode = ref<TreeNode | null>(null)

  /**
   * 把目录树节点拖到画布上（引用，不是复制）：
   * - 节点就挂在本流程目录下（在目录树里新建、还没放上画布）：原地「落位」；
   * - 节点挂在别的目录下：同样沿用它的 catalog_id，保存时后端只补「归属本流程」与坐标，
   *   节点在目录树里的位置不变——树上改名 / 改脚本，各流程画布上这个节点跟着变（同一份共享定义）。
   * 支持同一个目录树节点同时属于多个流程画布，各流程画布上的坐标与连线彼此独立。
   */
  const addTreeNodeToCanvas = (source: TreeNode, x: number, y: number) => {
    if (!lf) return
    if (flowNodes.value.some((node) => node.id === source.id)) return
    const type = NODE_TYPES.find((item) => item.value === source.nodeType)
    const node: FlowNode = {
      id: source.id,
      name: source.text,
      kind: 'task',
      nodeType: source.nodeType,
      x: Math.round(x),
      y: Math.round(y),
      borderColor: type?.color ?? nodeTypeColor(source.nodeType)
    }
    // 记成「已落库」：collectCanvas 据此回传真实 catalog_id，后端只写归属流程与坐标
    if (!persistedNodeIds.value.includes(source.id)) {
      persistedNodeIds.value = [...persistedNodeIds.value, source.id]
    }
    flowNodes.value = [...flowNodes.value, node]
    lf.addNode(toNodeConfig(node))
  }

  /**
   * 目录树节点开始拖拽：非离线开发节点 / 未打开流程画布 / 流程已锁定 / 已在当前画布上时不参与。
   * 允许一个节点同时出现在多个流程画布上，节点定义与脚本共享，各画布独立排布。
   */
  const handleTreeDragStart = (data: TreeNode, event: DragEvent) => {
    if (data.kind !== 'node' || !isFlowTab.value || !canvasFlowId.value) {
      event.preventDefault()
      return
    }
    if (flowLocked.value) {
      ElMessage.warning('该作业流程已提交审核，不允许再修改流程图；请等待审核结果')
      event.preventDefault()
      return
    }
    if (flowNodes.value.some((node) => node.id === data.id)) {
      ElMessage.warning(`节点「${data.text}」已在当前流程画布上`)
      event.preventDefault()
      return
    }
    dragTreeNode.value = data
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'copy'
      event.dataTransfer.setData('text/plain', data.id)
    }
  }

  const handleTreeDragEnd = () => {
    dragTreeNode.value = null
  }

  const handleCanvasDragOver = (event: DragEvent) => {
    if (!dragTreeNode.value) return
    // 阻止默认行为，drop 才会触发
    event.preventDefault()
    if (event.dataTransfer) event.dataTransfer.dropEffect = 'copy'
  }

  /** 松开鼠标：按落点在画布上的坐标新建节点（坐标已换算到画布坐标系） */
  const handleCanvasDrop = (event: DragEvent) => {
    const source = dragTreeNode.value
    dragTreeNode.value = null
    if (!source || !lf) return
    event.preventDefault()
    if (flowLocked.value) return
    const point = lf.getPointByClient({ x: event.clientX, y: event.clientY })
    const { x, y } = point.canvasOverlayPosition
    addTreeNodeToCanvas(source, x, y)
  }

  /* ============================ 运行流程与运行结果（#13 → #14） ============================ */
  /** 把 #14 的逐节点结果写到面板数据上（状态就是库里的 run_state 英文枚举） */
  const applyNodeRunRows = (rows: any[]) => {
    const results: Record<string, NodeRunResult> = {}
    rows.forEach((row) => {
      const logs = String(row?.log_text ?? '')
        .split('\n')
        .map((line) => line.trim())
        .filter(Boolean)
      // 执行器已把同一条报错写进 log_text 时不再重复追加，避免日志区出现两遍同样的 [ERROR]
      const failLine = row?.error_msg ? `[ERROR] ${row.error_msg}` : ''
      if (failLine && !logs.includes(failLine)) logs.push(failLine)
      let resultData: any = null
      let resultSets: ResultSetView[] = []
      if (row?.result_json) {
        try {
          const parsed =
            typeof row.result_json === 'string' ? JSON.parse(row.result_json) : row.result_json
          resultSets = normalizeResultSets(parsed)
          resultData = parsed?.data ?? parsed
        } catch {}
      }
      results[String(row?.node_id ?? '')] = {
        status: String(row?.run_state ?? 'waiting') as DevRunState,
        startTime: String(row?.start_time ?? '-'),
        duration:
          row?.duration_sec === null || row?.duration_sec === undefined
            ? '-'
            : `${row.duration_sec}s`,
        rows: Number(row?.write_rows ?? 0),
        logs,
        resultData,
        resultSets
      }
    })
    runResults.value = results
    // 默认展示第一个有运行结果的节点，点击画布其它节点可切换
    if (!activeNodeId.value || !results[activeNodeId.value]) {
      setActiveNode(Object.keys(results)[0] ?? '')
    }
  }

  /** 轮询运行结果：只要还有 waiting / running 的节点就继续（2s 一次） */
  const pollRun = async (runId: string) => {
    try {
      const rows = await queryNodeRunByFlowRun(runId)
      applyNodeRunRows(rows)
      const busy = rows.some((row) => ['waiting', 'running'].includes(String(row?.run_state ?? '')))
      running.value = busy
      if (busy) {
        runPollTimer = setTimeout(() => void pollRun(runId), RUN_POLL_INTERVAL)
        return
      }
      runPollTimer = null
      const failed = rows.filter((row) => row?.run_state === 'failed').length
      if (failed) {
        ElMessage.warning(`本次执行有 ${failed} 个节点失败，可在运行结果面板查看日志`)
      } else {
        ElMessage.success('本次执行已全部完成')
        if (activeResultSets.value.length > 0 || isNodeTableData.value) {
          activeRunDetailTab.value = 'result'
        }
      }
    } catch {
      running.value = false
      runPollTimer = null
    }
  }

  const stopRunPolling = () => {
    if (runPollTimer) clearTimeout(runPollTimer)
    runPollTimer = null
  }

  /**
   * 运行流程（#13）：建实例后由后端异步执行，前端轮询 #14。
   * flowId 缺省取当前画布流程；脚本编辑器运行节点时传入该节点归属的流程。
   */
  const runFlow = async (flowId = canvasFlowId.value) => {
    if (!flowId) {
      ElMessage.warning('请先打开作业流程页签')
      return
    }
    running.value = true
    try {
      const res: any = await runDevFlow({
        flow_id: flowId,
        trigger_type: 'manual'
      })
      // 面板跟随页签：记下本次运行所属流程并展开它，切到别的页签只是收起展示
      runOwnerFlowId.value = flowId
      runPanelOpen.value = { ...runPanelOpen.value, [flowId]: true }
      runFlowName.value = findTreeNode(flowId)?.text ?? ''
      activeRunDetailTab.value = 'log'
      stopRunPolling()
      // 先把任务节点都置为等待中，再按轮询结果覆盖
      const pending: Record<string, NodeRunResult> = {}
      flowNodes.value.forEach((node) => {
        if (node.kind !== 'task') return
        pending[node.id] = {
          status: 'waiting',
          startTime: '-',
          duration: '-',
          rows: 0,
          logs: ['[INFO] 已提交，等待执行...']
        }
      })
      runResults.value = pending
      activeNodeId.value = Object.keys(pending)[0] ?? ''
      updateNodeActive(activeNodeId.value, true)
      ElMessage.success(res?.msg ?? '已提交运行')
      void pollRun(String(res?.run_id ?? ''))
    } catch {
      running.value = false
    }
  }

  /** 工具栏「运行」：按当前画布上的作业流程运行 */
  const handleRunFlow = () => runFlow(canvasFlowId.value)

  /**
   * 脚本编辑器「运行」：只执行当前节点（#21 试跑）。
   *
   * <p>不按归属流程整体运行——整条流程请用画布工具栏「运行流程」。
   * 试跑把编辑器当前内容随请求发给后端执行（不落库），所以同流程其它节点缺脚本、
   * 或本节点改动还没提交，都不影响本次单节点验证。
   */
  const handleScriptRun = () => {
    const node = scriptTab.value
    if (!node) return
    void runNodeTrial(node)
  }

  /** 运行结果/脚本日志按节点ID写入（画布面板与编辑器日志共用同一份数据） */
  const setNodeRunResult = (nodeId: string, result: NodeRunResult) => {
    runResults.value = { ...runResults.value, [nodeId]: result }
  }

  /**
   * 试跑单个节点（#21）：脚本编辑器「运行」走这里——不建运行实例、单次执行，
   * 返回的 log_text 直接展示在脚本编辑器的运行日志区。
   *
   * 脚本正文随请求发送（`script_source='draft'`）：试跑执行的就是编辑器里此刻的内容，
   * 不需要先点「提交」；代价是它不落库，正式运行仍以库里的版本为准（日志里会标出来）。
   */
  const runNodeTrial = async (node: PageTab) => {
    if (!ensureScriptDatabase(node)) return
    running.value = true
    if (node.nodeType === 'hiveddl') {
      scriptDatabases.value[node.id] = devConfig.value.hiveddl_connect_id
    }
    const trialDatabase = String(scriptDatabases.value[node.id] ?? '')
    const draftCode = scriptContents.value[node.id] ?? ''
    const savedCode = String(nodeTasks.value[node.id]?.code_content ?? '')
    /** 编辑器内容与库里脚本不一致：试跑跑的是草稿，正式运行仍会用库里那版 */
    const unsaved = draftCode !== savedCode
    setNodeRunResult(node.id, {
      status: 'running',
      startTime: '-',
      duration: '-',
      rows: 0,
      logs: [
        draftCode.trim()
          ? '[INFO] 试跑使用编辑器当前内容（未落库）'
          : '[INFO] 编辑器内容为空，试跑将按空脚本处理',
        ...(unsaved ? ['[INFO] 注意：此内容尚未保存，正式运行仍以库里的脚本为准'] : []),
        '[INFO] 试跑中，等待执行结果...'
      ]
    })
    try {
      const res: any = await runDevNode({
        node_id: node.id,
        code_content: draftCode,
        script_source: 'draft',
        // 执行库随草稿一起送：编辑器里刚改的库直接对本次试跑生效（不落库）
        ...(trialDatabase && (SQL_NODE_TYPES.includes(String(node.nodeType)) || String(node.nodeType) === 'pyspark')
          ? { target_connect_id: trialDatabase }
          : {})
      })
      const logs = String(res?.log_text ?? '')
        .split('\n')
        .map((line) => line.trim())
        .filter(Boolean)
      // 驱动返回的报错常是多行（如达梦的「第N 行附近出现错误:\n无效的模式名[...]」），拆开逐行展示
      if (res?.error_msg) {
        String(res.error_msg)
          .split('\n')
          .map((line) => line.trim())
          .filter(Boolean)
          // 执行器已把同一条报错写进 log_text 时不再重复追加，避免日志区出现两遍同样的 [ERROR]
          .filter((line) => !logs.includes(`[ERROR] ${line}`))
          .forEach((line) => logs.push(`[ERROR] ${line}`))
      }
      let trialResultData: any = null
      let trialResultSets: ResultSetView[] = []
      if (res?.result_json) {
        try {
          const parsed =
            typeof res.result_json === 'string' ? JSON.parse(res.result_json) : res.result_json
          trialResultSets = normalizeResultSets(parsed)
          trialResultData = parsed?.data ?? parsed
        } catch {}
      }
      if (!trialResultSets.length && res?.result_data) {
        trialResultData = res.result_data
        trialResultSets = normalizeResultSets(res.result_data)
      }
      setNodeRunResult(node.id, {
        status: (res?.success ? 'success' : 'failed') as DevRunState,
        startTime: '-',
        duration:
          res?.duration_sec === null || res?.duration_sec === undefined
            ? '-'
            : `${res.duration_sec}s`,
        rows: Number(res?.write_rows ?? 0),
        logs,
        resultData: trialResultData,
        resultSets: trialResultSets
      })
      if (res?.success) {
        // 跑的是草稿时把话说明白：试跑通过 ≠ 正式运行通过，没保存就还是旧脚本
        ElMessage.success(
          `节点「${node.name}」试跑成功${unsaved ? '（执行的是未保存的编辑器内容，点「提交」保存后才会对正式运行生效）' : ''}`
        )
      } else {
        ElMessage.warning(res?.error_msg || '试跑失败，请查看运行日志')
      }
    } catch {
      // 失败提示由 http 层统一给出，这里只把日志区置为失败态
      setNodeRunResult(node.id, {
        status: 'failed',
        startTime: '-',
        duration: '-',
        rows: 0,
        logs: ['[ERROR] 试跑请求失败，请查看提示信息'],
        resultData: null,
        resultSets: []
      })
    } finally {
      running.value = false
    }
  }

  /** 脚本编辑器展示的本节点运行结果（轮询结果按 node_id 命中当前节点） */
  const scriptRunResult = computed(() =>
    scriptTab.value ? (runResults.value[scriptTab.value.id] ?? null) : null
  )

  /** 同步画布节点的运行高亮状态 */
  const updateNodeActive = (nodeId: string, active: boolean) => {
    if (!lf || !nodeId || !lf.getNodeModelById(nodeId)) return
    lf.setProperties(nodeId, { active })
  }

  /** 切换运行结果面板展示的节点，并同步画布高亮 */
  const setActiveNode = (nodeId: string) => {
    if (activeNodeId.value === nodeId) return
    updateNodeActive(activeNodeId.value, false)
    activeNodeId.value = nodeId
    updateNodeActive(nodeId, true)
  }

  /** 点击画布节点：运行结果面板切换显示该节点的结果 */
  const handleNodeClick = (nodeId: string) => {
    if (runPanelShown.value) setActiveNode(nodeId)
  }

  /** 可运行的节点：画布上的任务节点（start / end 是保留节点，不参与运行） */
  const runNodeList = computed(() => flowNodes.value.filter((node) => node.kind === 'task'))
  /** 运行结果面板当前展示的节点 */
  const activeRunNode = computed(
    () => runNodeList.value.find((node) => node.id === activeNodeId.value) ?? null
  )
  const activeResult = computed(() => runResults.value[activeNodeId.value] ?? null)

  /** 运行结果面板右侧详情页签：result 运行结果 / log 运行日志 */
  const activeRunDetailTab = ref<'result' | 'log'>('result')

  /** 当前选中节点的原始运行结果数据 */
  const activeNodeRawResult = computed(() => activeResult.value?.resultData)

  /** 当前选中节点的结果集列表 */
  const activeResultSets = computed<ResultSetView[]>(() => {
    if (activeResult.value?.resultSets && activeResult.value.resultSets.length > 0) {
      return activeResult.value.resultSets
    }
    if (activeResult.value?.resultData !== undefined) {
      return normalizeResultSets(activeResult.value.resultData)
    }
    return []
  })

  /** 一级「运行结果」Tab 的角标：结果集数 > 1 时显示个数，否则维持行数（无结果时隐藏） */
  const runResultBadge = computed(() => {
    const sets = activeResultSets.value
    if (sets.length > 1) {
      return String(sets.length)
    }
    if (sets.length === 1) {
      return String(sets[0].rowCount ?? sets[0].rows?.length ?? 0)
    }
    return null
  })

  /** 判断当前节点结果是否包含结果集数据 */
  const isNodeTableData = computed(() => activeResultSets.value.length > 0)

  const handleCloseRunPanel = () => {
    // 只收起本次运行所属流程的面板：后台轮询继续跑完，避免「关了面板就以为跑完了」；
    // 只影响这个流程页签，以后切回来也不再弹出（直到下次运行）
    const owner = runOwnerFlowId.value
    if (owner) runPanelOpen.value = { ...runPanelOpen.value, [owner]: false }
    updateNodeActive(activeNodeId.value, false)
    activeNodeId.value = ''
  }

  /* ============================ 工具栏 ============================ */
  /** 当前页签是否为作业流程：只有流程页签才有画布工具栏与运行 / 保存 / 提交 */
  const isFlowTab = computed(() => activeTab.value?.kind === 'flow')

  /** 刷新：流程页签重载画布，节点页签重新拉脚本（会丢弃未保存的编辑） */
  const handleRefresh = async () => {
    if (scriptTab.value) {
      const rest = { ...nodeTasks.value }
      delete rest[scriptTab.value.id]
      nodeTasks.value = rest
      await loadNodeTask(scriptTab.value.id)
      ElMessage.success('脚本已重新加载')
      return
    }
    if (canvasFlowId.value) {
      const restCache = { ...flowCanvasCache.value }
      delete restCache[canvasFlowId.value]
      flowCanvasCache.value = restCache
      await loadFlowCanvas(canvasFlowId.value)
      ElMessage.success('画布已刷新')
    }
  }

  /**
   * 将画布新增节点的临时 ID 映射为落库后的真实 catalog_id，
   * 同步更新已打开的页签、草稿代码、执行库及持久化集合，
   * 避免用户在画布点保存后，切回脚本页签仍提示「未保存到流程」。
   */
  const applyNodeIdMappings = (mappings: Record<string, string>) => {
    if (!mappings || Object.keys(mappings).length === 0) return

    // 1. 更新 pageTabs 中的页签 ID，确保打开的脚本页签与持久化后的节点 ID 一致
    pageTabs.value = pageTabs.value.map((tab) => {
      const newId = mappings[tab.id]
      if (newId) {
        return { ...tab, id: newId }
      }
      return tab
    })

    // 2. 更新 activeTabId
    if (activeTabId.value && mappings[activeTabId.value]) {
      activeTabId.value = mappings[activeTabId.value]
    }

    // 3. 更新 selectedNodeId / activeNodeId
    if (selectedNodeId.value && mappings[selectedNodeId.value]) {
      selectedNodeId.value = mappings[selectedNodeId.value]
    }
    if (activeNodeId.value && mappings[activeNodeId.value]) {
      activeNodeId.value = mappings[activeNodeId.value]
    }

    // 4. 迁移 scriptContents 缓存（保留用户在临时 ID 对应页签中编辑的代码草稿）
    const newScriptContents = { ...scriptContents.value }
    for (const [oldId, newId] of Object.entries(mappings)) {
      if (oldId in newScriptContents) {
        newScriptContents[newId] = newScriptContents[oldId]
        delete newScriptContents[oldId]
      }
    }
    scriptContents.value = newScriptContents

    // 5. 迁移 scriptDatabases 缓存
    const newScriptDatabases = { ...scriptDatabases.value }
    for (const [oldId, newId] of Object.entries(mappings)) {
      if (oldId in newScriptDatabases) {
        newScriptDatabases[newId] = newScriptDatabases[oldId]
        delete newScriptDatabases[oldId]
      }
    }
    scriptDatabases.value = newScriptDatabases

    // 6. 迁移 nodeTasks 缓存
    const newNodeTasks = { ...nodeTasks.value }
    for (const [oldId, newId] of Object.entries(mappings)) {
      if (oldId in newNodeTasks) {
        newNodeTasks[newId] = newNodeTasks[oldId]
        delete newNodeTasks[oldId]
      }
    }
    nodeTasks.value = newNodeTasks

    // 7. 迁移 runResults 缓存
    const newRunResults = { ...runResults.value }
    for (const [oldId, newId] of Object.entries(mappings)) {
      if (oldId in newRunResults) {
        newRunResults[newId] = newRunResults[oldId]
        delete newRunResults[oldId]
      }
    }
    runResults.value = newRunResults

    // 8. 同步更新 persistedNodeIds
    const newPersisted = new Set(persistedNodeIds.value)
    for (const [oldId, newId] of Object.entries(mappings)) {
      newPersisted.delete(oldId)
      newPersisted.add(newId)
    }
    persistedNodeIds.value = Array.from(newPersisted)
  }

  /** 保存流程（#8）：节点增删改 + 连线重建一次提交，保存后重载画布与目录树 */
  const handleSave = async () => {
    const flowId = canvasFlowId.value
    if (!flowId) {
      ElMessage.warning('请先打开作业流程页签')
      return
    }
    if (flowLocked.value) {
      ElMessage.warning('该作业流程已提交审核，不允许再修改流程图；请等待审核结果')
      return
    }
    const { nodes, edges } = collectCanvas()
    if (!nodes.length) {
      ElMessage.warning('画布上没有节点，无法保存')
      return
    }
    try {
      const res: any = await saveDevFlow({
        flow_id: flowId,
        project_id: project.value,
        nodes,
        edges
      })
      ElMessage.success(res?.msg ?? '流程已保存')
      if (res?.node_mappings) {
        applyNodeIdMappings(res.node_mappings)
      }
      const restCache = { ...flowCanvasCache.value }
      delete restCache[flowId]
      flowCanvasCache.value = restCache
      await loadFlowCanvas(flowId)
      await loadCatalogTree()
    } catch {
      // 校验失败（同名 / 有环 / 未命名等）：提示由 http 层统一给出，画布保持原样
    }
  }

  /** 提交（#10）：把流程送进审核，已有待审核单据时后端会拒绝重复提交 */
  const handleSubmit = async () => {
    const flowId = canvasFlowId.value
    if (!flowId) {
      ElMessage.warning('请先打开作业流程页签')
      return
    }
    if (flowLocked.value) {
      ElMessage.warning('该作业流程已提交审核，请等待审核结果后再提交')
      return
    }
    try {
      const res: any = await submitDevObject({ biz_type: 'flow', biz_id: flowId })
      ElMessage.success(res?.msg ?? '已提交审核')
      flowLocked.value = true
      flowSubmitStatusMap.value = { ...flowSubmitStatusMap.value, [flowId]: '10' }
      applyCanvasEditable()
    } catch {
      // 提示由 http 层统一给出
    }
  }

  onMounted(async () => {
    initFlow()
    // 点击页面其他区域时关闭画布右键菜单
    document.addEventListener('click', closeContextMenu)
    // 点击页面其他区域时关闭页签右键菜单
    document.addEventListener('click', closeTabContextMenu)
    // 等容器完成布局后再自适应缩放，保证流程图完整可见
    requestAnimationFrame(() => fitFlowView())

    // 项目下拉与责任人下拉并行拉取，默认选中第一个项目并打开它的目录树
    await Promise.all([loadProjectOptions(), loadOwnerOptions(), loadConnectOptions(), loadDevConfig()])
    project.value = projectOptions.value[0]?.value ?? ''
    // 项目下拉只含当前登录人有权限的项目：一个都没有时不再按 project_id='' 拉全量目录树
    if (!project.value) {
      treeData.value = []
      ElMessage.warning(
        '当前账号没有可访问的项目，请在「角色项目权限 / 人员项目权限」中授权后再使用离线开发'
      )
    } else {
      await loadCatalogTree()
    }
    openDefaultFlowTab()
  })

  onBeforeUnmount(() => {
    stopRunPolling()
    document.removeEventListener('click', closeContextMenu)
    document.removeEventListener('click', closeTabContextMenu)
    lf?.destroy()
    lf = null
  })
</script>

<template>
  <ss:HViewPort class="h-offline-dev-container" :gap="10" layout="border" :border="false">
    <!-- 左侧目录树 -->
    <template #west>
      <div :attrs="{ width: 320 }" class="od-tree-panel">
        <div class="od-header-left">
          <ss:HInput v-model="filterWord" placeholder="搜索目录/节点" clearable class="od-search">
            <template #prefix>
              <ss:HIcon><Search /></ss:HIcon>
            </template>
          </ss:HInput>
          <!-- 新增入口：新建目录 / 新建作业流程 / 新建离线开发节点 -->
          <ss:HDropdown trigger="click" @command="handleCreateCommand">
            <ss:HButton type="primary" class="od-add-btn" size="middle">
              <ss:HIcon><Plus /></ss:HIcon>
            </ss:HButton>
            <template #dropdown>
              <ss:HDropdownMenu>
                <ss:HDropdownItem command="folder">新建目录</ss:HDropdownItem>
                <ss:HDropdownItem command="flow">新建作业流程</ss:HDropdownItem>
                <ss:HDropdownItem command="node"> 新建离线开发节点 </ss:HDropdownItem>
              </ss:HDropdownMenu>
            </template>
          </ss:HDropdown>
        </div>
        <div v-loading="treeLoading" class="od-tree-body">
          <ss:HTreePanel
            :key="treeKey"
            :tree-data="filteredTree"
            :tree-props="{ label: 'text', children: 'children' }"
            node-key="id"
            :current-node-key="selectedNodeId"
            :default-expanded-keys="expandedKeys"
            :highlight-current="true"
            :border="false"
            :expand-on-click-node="false"
            @node-click="handleTreeNodeClick"
            @node-expand="handleTreeExpand"
            @node-collapse="handleTreeCollapse"
          >
            <template #default="{ data }">
              <div
                class="od-tree-node"
                :class="{
                  'is-draggable': data.kind === 'node',
                  'is-selected': data.id === selectedNodeId
                }"
                :draggable="data.kind === 'node'"
                @click="handleTreeNodeClick(data)"
                @dragstart="handleTreeDragStart(data, $event)"
                @dragend="handleTreeDragEnd"
              >
                <div class="tree-node-title">
                  <ss:HIcon v-if="data.kind === 'root'" color="#409eff" :size="16">
                    <Share />
                  </ss:HIcon>
                  <ss:HIcon v-else-if="data.kind === 'folder'" color="#e6a23c" :size="16">
                    <FolderOpened />
                  </ss:HIcon>
                  <ss:HIcon v-else-if="data.kind === 'flow'" color="#409eff" :size="16">
                    <Share />
                  </ss:HIcon>
                  <ss:HIcon v-else color="#67c23a" :size="16">
                    <Document />
                  </ss:HIcon>
                  <span class="od-tree-label" :title="data.text">{{ data.text }}</span>
                  <!-- 节点归属流程画布标签：展示归属画布数量（同一节点可被多个流程画布引用） -->
                  <!-- <span
                  v-if="data.kind === 'node' && (data.onCanvas || (data.flowCount ?? 0) > 0)"
                  class="od-tree-canvas"
                  :title="
                    (data.flowCount ?? 0) > 1
                      ? `已归属 ${(data.flowCount ?? 0)} 个作业流程画布（节点定义与脚本共享）`
                      : '已放到作业流程画布上'
                  "
                >
                  {{ (data.flowCount ?? 0) > 1 ? `画布×${data.flowCount}` : "画布" }}
                </span> -->
                </div>
                <div class="od-tree-actions">
                  <!-- 作业流程节点：右侧的「任务属性」入口 -->
                  <span
                    v-if="data.kind === 'flow'"
                    class="od-tree-prop"
                    :class="{ 'is-disabled': isTreeFlowSubmitted(data) }"
                    :title="isTreeFlowSubmitted(data) ? '该作业流程已提交审核，不允许编辑任务属性' : '任务属性'"
                    @click.stop="handleOpenTaskProperty(data)"
                  >
                    <ss:HIcon :size="15"><List /></ss:HIcon>
                  </span>
                  <!-- 目录 / 离线开发节点：编辑名称、负责人、描述 -->
                  <span
                    v-if="data.kind === 'folder' || data.kind === 'node'"
                    class="od-tree-prop"
                    title="编辑"
                    @click.stop="handleOpenCatalogEdit(data)"
                  >
                    <ss:HIcon :size="15"><Edit /></ss:HIcon>
                  </span>
                  <!-- 删除目录 / 流程 / 节点（项目根不可删），删除前有确认提示 -->
                  <span
                    v-if="data.kind !== 'root'"
                    class="od-tree-delete"
                    :class="{ 'is-disabled': isTreeFlowSubmitted(data) }"
                    :title="isTreeFlowSubmitted(data) ? '该作业流程已提交审核，不允许删除' : '删除'"
                    @click.stop="handleTreeDelete(data)"
                  >
                    <ss:HIcon :size="15"><Delete /></ss:HIcon>
                  </span>
                </div>
              </div>
            </template>
          </ss:HTreePanel>
        </div>
      </div>
    </template>

    <!-- 右侧：页签 + 工具栏 + 画布 -->
    <div class="od-main">
      <div class="flex">
        <!-- 页签：目录 / 作业流程为画布，离线开发节点为脚本编辑 -->
        <div ref="tabbarRef" class="od-tabbar flex-1" @wheel="handleTabbarWheel">
          <div
            v-for="tab in pageTabs"
            :key="tab.id"
            :data-tab-id="tab.id"
            class="od-tab"
            :class="{ 'is-active': tab.id === activeTabId }"
            @click="handleTabClick(tab)"
            @contextmenu.prevent="openTabContextMenu(tab, $event)"
          >
            <ss:HIcon :color="tabIconColor(tab.kind)" :size="14">
              <component :is="tabIcon(tab.kind)" />
            </ss:HIcon>
            <span class="od-tab-label">{{ tab.name }}</span>
            <ss:HIcon class="od-tab-close" :size="12" @click.stop="handleTabClose(tab.id)">
              <Close />
            </ss:HIcon>
          </div>
        </div>
        <!-- 页签右键菜单：锁定（移到第一位）/ 关闭左侧 / 关闭右侧 / 关闭其它 -->
        <div
          v-if="tabContextMenu.visible"
          class="od-tab-menu"
          :style="{ left: `${tabContextMenu.x}px`, top: `${tabContextMenu.y}px` }"
          @click.stop
          @contextmenu.prevent
        >
          <div
            class="od-tab-menu-item"
            :class="{ 'is-disabled': !tabMenuState.canLock }"
            title="把当前标签页移到第一位"
            @click="handleTabLock"
          >
            <ss:HIcon :size="14"><Lock /></ss:HIcon>
            锁定
          </div>
          <div
            class="od-tab-menu-item"
            :class="{ 'is-disabled': !tabMenuState.canCloseLeft }"
            @click="handleTabCloseLeft"
          >
            <ss:HIcon :size="14"><ArrowLeft /></ss:HIcon>
            关闭左侧标签
          </div>
          <div
            class="od-tab-menu-item"
            :class="{ 'is-disabled': !tabMenuState.canCloseRight }"
            @click="handleTabCloseRight"
          >
            <ss:HIcon :size="14"><ArrowRight /></ss:HIcon>
            关闭右侧标签
          </div>
          <div
            class="od-tab-menu-item"
            :class="{ 'is-disabled': !tabMenuState.canCloseOthers }"
            @click="handleTabCloseOthers"
          >
            <ss:HIcon :size="14"><Close /></ss:HIcon>
            关闭其它标签
          </div>
        </div>
        <div class="od-header-right">
          <ss:HSelect
            v-model="project"
            placeholder="请选择项目"
            class="od-project"
            @change="handleProjectChange"
          >
            <ss:HOption
              v-for="item in projectOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </div>
      </div>

      <div class="od-body">
        <!-- 节点类型 -->
        <div class="od-palette">
          <div class="od-palette-title">节点类型</div>
          <div class="od-palette-list">
            <div
              v-for="item in NODE_TYPES"
              :key="item.value"
              class="od-palette-item"
              @click="handleAddNodeToCanvas(item)"
            >
              <span class="od-type-icon" :style="{ color: item.color }">
                <component v-if="item.icon" :is="item.icon" />
                <span v-else class="od-type-text">{{ item.text }}</span>
              </span>
              <span class="od-palette-label">{{ item.label }}</span>
            </div>
          </div>
          <div class="od-palette-hint">
            <ss:HIcon :size="13"><InfoFilled /></ss:HIcon>
            <span v-if="flowLocked"
              >该作业流程已提交审核，流程图暂不可修改；审核驳回后可继续编辑</span
            >
            <span v-else
              >点击添加到画布；点「保存」后节点会同步到目录树下该作业流程里；从画布移除只摘下节点（定义与脚本仍留在目录树）；目录树节点可直接拖入（引用，不是复制）</span
            >
          </div>
        </div>

        <!-- 画布（LogicFlow）：目录树里的离线开发节点可直接拖入 -->
        <div
          ref="canvasWrapRef"
          class="od-canvas-wrap"
          @dragover="handleCanvasDragOver"
          @drop="handleCanvasDrop"
        >
          <!-- 画布工具栏：打开脚本编辑器或页签全部关闭时隐藏，避免按钮穿透占位层 -->
          <div v-show="isFlowTab && !scriptTab" class="od-toolbar">
            <div class="od-toolbar-left">
              <ss:HText class="od-toolbar-title">{{ activeTab?.name }}</ss:HText>
              <ss:HTag size="small" type="info">DAG作业流程</ss:HTag>
              <!-- 已提交审核的流程图锁定：画布只读，保存 / 提交均不可用 -->
              <ss:HTag v-if="flowLocked" size="small" type="warning">
                已提交审核，暂不可修改
              </ss:HTag>
            </div>
            <div class="od-toolbar-right">
              <ss:HButton @click="handleRefresh" size="small">
                <ss:HIcon><Refresh /></ss:HIcon>
                刷新
              </ss:HButton>
              <ss:HButton :loading="running" @click="handleRunFlow" size="small">
                <ss:HIcon><VideoPlay /></ss:HIcon>
                运行流程
              </ss:HButton>
              <ss:HButton type="primary" :disabled="flowLocked" @click="handleSave" size="small">
                <ss:HIcon><Select /></ss:HIcon>
                保存
              </ss:HButton>
              <ss:HButton type="primary" :disabled="flowLocked" @click="handleSubmit" size="small">
                <ss:HIcon><Promotion /></ss:HIcon>
                提交
              </ss:HButton>
              <!-- <ss:HButton
                size="small"
                @click="handleOpenCurrentFlowProperty"
              >
                <ss:HIcon><Operation /></ss:HIcon>
                任务属性
              </ss:HButton> -->
            </div>
          </div>

          <div ref="canvasRef" class="od-canvas"></div>

          <!-- 节点右键菜单：右键画布节点弹出 -->
          <div
            v-if="contextMenu.visible"
            class="od-node-menu"
            :style="{ left: `${contextMenu.x}px`, top: `${contextMenu.y}px` }"
            @contextmenu.prevent
          >
            <!-- 查看脚本：无论流程是否已提交，只要是任务节点都提供「查看脚本」入口 -->
            <div
              v-if="contextMenuNode?.nodeType"
              class="od-node-menu-item"
              @click="handleContextMenuViewScript"
            >
              <ss:HIcon :size="14"><DocumentCopy /></ss:HIcon>
              查看脚本
            </div>

            <!-- 未提交流程：保留编辑脚本、编辑节点、任务属性、删除节点；已提交流程只保留「查看脚本」 -->
            <template v-if="!flowLocked">
              <div
                v-if="contextMenuNode?.nodeType"
                class="od-node-menu-item"
                @click="handleContextMenuScript"
              >
                <ss:HIcon :size="14"><Document /></ss:HIcon>
                {{ contextMenuNode?.nodeType === SYNC_NODE_TYPE ? '配置数据同步' : '编辑脚本' }}
              </div>
              <div
                v-if="contextMenuNode?.kind === 'task'"
                class="od-node-menu-item"
                @click="handleContextMenuEdit"
              >
                <ss:HIcon :size="14"><Edit /></ss:HIcon>
                编辑节点属性
              </div>
              <!-- 调度 / 重试 / 依赖 / 名称等任务属性由此进入（目录树上同名节点右侧也是这个弹窗） -->
              <!-- <div
                v-if="contextMenuNode?.kind === 'task'"
                class="od-node-menu-item"
                @click="handleOpenCanvasTaskProperty"
              >
                <ss:HIcon :size="14"><List /></ss:HIcon>
                任务属性
              </div> -->
              <div class="od-node-menu-item od-node-menu-danger" @click="handleContextMenuDelete">
                <ss:HIcon :size="14"><Delete /></ss:HIcon>
                删除节点
              </div>
            </template>
          </div>

          <!-- 运行结果：跟随页签展示（切走收起、切回恢复），浮在内容区底部，不超出页面，可关闭（与离线开发审核页展示一致） -->
          <div v-if="runPanelShown" class="od-run-panel">
            <div class="od-run-panel-header">
              <span class="od-run-title">
                <ss:HIcon color="#409eff" :size="15"><DataLine /></ss:HIcon>
                运行结果
              </span>
              <ss:HText v-if="runFlowName" class="od-run-flow"> 流程：{{ runFlowName }} </ss:HText>
              <span class="od-run-close" @click="handleCloseRunPanel">
                <ss:HIcon :size="14"><Close /></ss:HIcon>
              </span>
            </div>

            <div class="od-run-layout">
              <div class="od-run-list">
                <div
                  v-for="node in runNodeList"
                  :key="node.id"
                  class="od-run-item"
                  :class="{ 'is-active': node.id === activeNodeId }"
                  @click="setActiveNode(node.id)"
                >
                  <span class="od-run-item-name">{{ node.name }}</span>
                  <ss:HTag
                    v-if="runResults[node.id]"
                    size="small"
                    :type="RUN_STATE_TAG[runResults[node.id].status]"
                  >
                    {{ RUN_STATE_TEXT[runResults[node.id].status] }}
                  </ss:HTag>
                </div>
                <div v-if="!runNodeList.length" class="od-run-none"> 该流程没有可运行的节点 </div>
              </div>

              <div class="od-run-detail">
                <template v-if="activeResult">
                  <div class="od-run-summary">
                    <div class="od-run-cell">
                      <span class="od-run-cell-label">节点</span>
                      <span class="od-run-cell-value">
                        {{ activeRunNode?.name ?? '-' }}
                      </span>
                    </div>
                    <div class="od-run-cell">
                      <span class="od-run-cell-label">开始时间</span>
                      <span class="od-run-cell-value">
                        {{ activeResult.startTime }}
                      </span>
                    </div>
                    <div class="od-run-cell">
                      <span class="od-run-cell-label">耗时</span>
                      <span class="od-run-cell-value">
                        {{ activeResult.duration }}
                      </span>
                    </div>
                    <div class="od-run-cell">
                      <span class="od-run-cell-label">处理行数</span>
                      <span class="od-run-cell-value">
                        {{ activeResult.rows.toLocaleString() }}
                      </span>
                    </div>
                  </div>
                  <!-- 结果与日志 Tab 栏 -->
                  <div class="od-run-detail-tabs">
                    <div class="od-run-detail-tabs-left">
                      <div
                        class="od-run-detail-tab"
                        :class="{ 'is-active': activeRunDetailTab === 'result' }"
                        @click="activeRunDetailTab = 'result'"
                      >
                        运行结果
                        <span v-if="runResultBadge !== null" class="od-run-badge">
                          {{ runResultBadge }}
                        </span>
                      </div>
                      <div
                        class="od-run-detail-tab"
                        :class="{ 'is-active': activeRunDetailTab === 'log' }"
                        @click="activeRunDetailTab = 'log'"
                      >
                        运行日志
                      </div>
                    </div>
                  </div>

                  <!-- Tab 内容区 -->
                  <div class="od-run-detail-content">
                    <!-- Tab 1: 运行结果 -->
                    <div v-show="activeRunDetailTab === 'result'" class="od-run-result-pane">
                      <ResultSetsPanel
                        :sets="activeResultSets"
                        :node-name="activeRunNode?.name"
                        :node-id="activeNodeId"
                        :write-rows="activeResult?.rows"
                        :raw-result="activeNodeRawResult"
                      />
                    </div>

                    <!-- Tab 2: 运行日志 -->
                    <div v-show="activeRunDetailTab === 'log'" class="od-run-logs">
                      <div
                        v-for="(line, index) in activeResult.logs"
                        :key="index"
                        class="od-run-log"
                      >
                        {{ line }}
                      </div>
                    </div>
                  </div>
                </template>
                <div v-else class="od-run-empty">暂无运行结果</div>
              </div>
            </div>
          </div>
        </div>

        <!-- 脚本编辑器：节点页签时覆盖在画布之上（画布保持挂载，LogicFlow 无需重新初始化） -->
        <ScriptEditor
          v-if="scriptTab"
          :key="scriptTab.id"
          class="od-script-panel"
          :model-value="scriptContents[scriptTab?.id ?? '']"
          :name="scriptTab?.name ?? ''"
          :node-type="scriptTab?.nodeType"
          :owner="activeOwnerLabel"
          :schedule="activeScheduleLabel"
          :database="scriptDatabase"
          :database-options="connectOptions"
          :hiveddl-connect-id="devConfig.hiveddl_connect_id"
          :hiveddl-connect-name="devConfig.hiveddl_connect_name"
          @update:model-value="handleScriptUpdate"
          @update:database="handleScriptDatabaseUpdate"
          @submit="handleScriptSubmit"
          @run="handleScriptRun"
          :running="running"
          :run-result="scriptRunResult"
        />
        <!-- 目录 / 项目根没有可编辑内容，以及所有页签关闭后的占位 -->
        <div v-else-if="!isFlowTab" class="od-empty">
          {{
            pageTabs.length
              ? '当前页签没有画布内容，请选择作业流程或离线开发节点'
              : '请从左侧目录树打开作业流程或离线开发节点'
          }}
        </div>
      </div>
    </div>

    <!-- 新建目录 -->
    <CreateFolderDialog
      ref="createFolderRef"
      v-model="createFolderVisible"
      :parent-tree="parentTree"
      :owner-options="ownerOptions"
      :default-parent="defaultParentId"
      :default-owner="currentOwner"
      :submit="handleFolderSubmit"
    />
    <!-- 新建作业流程 -->
    <CreateFlowDialog
      ref="createFlowRef"
      v-model="createFlowVisible"
      :parent-tree="parentTree"
      :owner-options="ownerOptions"
      :default-parent="defaultParentId"
      :default-owner="currentOwner"
      :submit="handleFlowSubmit"
    />
    <!-- 新建离线开发节点 -->
    <CreateNodeDialog
      ref="createNodeRef"
      v-model="createNodeVisible"
      :parent-tree="parentTree"
      :owner-options="ownerOptions"
      :node-types="NODE_TYPES"
      :default-parent="defaultParentId"
      :default-owner="currentOwner"
      :submit="handleNodeSubmit"
    />
    <!-- 编辑节点 -->
    <EditNodeDialog ref="editNodeRef" v-model="editNodeVisible" @success="handleNodeEditSuccess" />
    <!-- 编辑目录 / 离线开发节点（名称、负责人、描述） -->
    <EditCatalogDialog
      ref="editCatalogRef"
      v-model="editCatalogVisible"
      :owner-options="ownerOptions"
      :submit="handleCatalogEditSubmit"
    />
    <!-- 数据同步配置（sync 节点：不写脚本，配置源库 / 目标库 / 字段映射） -->
    <SyncConfigDialog
      ref="syncConfigRef"
      v-model="syncConfigVisible"
      :connect-options="connectOptions"
      @success="handleSyncConfigSuccess"
    />
    <!-- 任务属性：脚本 / 调度配置 / 上游依赖（#12） -->
    <TaskPropertyDialog
      ref="taskPropRef"
      v-model="taskPropVisible"
      :owner-options="ownerOptions"
      :node-options="flowNodeOptions"
      @success="handleTaskPropertySuccess"
    />
    <!-- 查看脚本弹窗（画布节点右键「查看脚本」） -->
    <ss:HDialog
      v-model="viewScriptDialog.visible"
      :title="`查看脚本 - ${viewScriptDialog.name}`"
      width="820px"
      append-to-body
      destroy-on-close
      class="od-dialog"
    >
      <template #header>
        <span class="od-view-script-title">
          <ss:HIcon color="#409eff" :size="18"><Document /></ss:HIcon>
          <span>{{ viewScriptDialog.name }}</span>
          <ss:HTag v-if="viewScriptDialog.nodeType" size="small" type="info">
            {{ viewScriptDialog.nodeType }}
          </ss:HTag>
        </span>
      </template>

      <div v-loading="viewScriptDialog.loading" class="od-view-script-container">
        <div v-if="viewScriptDialog.content" class="od-view-script-editor">
          <div class="od-view-script-gutter" aria-hidden="true">
            <div
              v-for="line in viewScriptLines"
              :key="line"
              class="od-view-script-lineno"
            >
              {{ line }}
            </div>
          </div>
          <div class="od-view-script-code-wrap">
            <pre class="od-view-script-code"><code
              class="hljs"
              v-html="viewScriptHighlighted"
            ></code></pre>
          </div>
        </div>
        <div v-else class="od-view-script-empty">该节点暂未配置脚本内容</div>
      </div>

      <template #footer>
        <div class="od-view-script-footer">
          <ss:HButton
            v-if="viewScriptDialog.content"
            type="primary"
            size="small"
            @click="handleCopyScript"
          >
            <ss:HIcon><DocumentCopy /></ss:HIcon>
            复制脚本
          </ss:HButton>
          <ss:HButton size="small" @click="viewScriptDialog.visible = false">关闭</ss:HButton>
        </div>
      </template>
    </ss:HDialog>
  </ss:HViewPort>
</template>

<style scoped>
  .h-offline-dev-container {
    padding: 15px;
    box-sizing: border-box;
    height: calc(-119px + 100vh) !important;
    background-color: transparent;
  }

  .h-offline-dev-container :deep(.h-panel-body) {
    background-color: transparent;
  }

  .h-offline-dev-container :deep(.h-layout-border-center) {
    padding: 0;
  }

  /* 页头 */
  .od-header {
    display: flex;
    align-items: center;
    width: 100%;
  }

  .od-header-left {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .od-search {
    width: 280px;
  }

  .od-add-btn {
    padding: 8px 12px;
  }

  .od-header-title {
    margin-left: 16px;
    font-size: 16px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .od-header-right {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-left: auto;
  }

  .od-project {
    width: 170px;
  }

  /* 左侧目录树 */
  .od-tree-panel {
    display: flex;
    flex-direction: column;
    height: 100%;
    padding: 10px;
    box-sizing: border-box;
    background-color: #fff;
    /* border: 1px solid var(--default-border); */
    border-radius: 4px;
    overflow: hidden;
  }

  .od-tree-body {
    flex: 1;
    min-height: 0;
    margin-top: 10px;
    overflow-y: auto;
    overflow-x: hidden;
  }

  .od-tree-body :deep(.el-tree-node) {
    min-width: 0;
  }

  .od-tree-body :deep(.el-tree-node__content) {
    width: 100%;
    min-width: 0;
    box-sizing: border-box;
    padding-right: 6px;
  }

  .od-tree-node {
    flex: 1;
    width: 100%;
    min-width: 0;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 6px;
    border-radius: 4px;
    overflow: hidden;
  }

  /* 选中态：默认选中第一条数据 / 点击后的高亮效果 */
  .od-tree-node.is-selected {
    background-color: var(--el-color-primary-light-9);
  }

  .od-tree-node.is-selected .od-tree-label {
    color: var(--el-color-primary);
    font-weight: 500;
  }

  /* 离线开发节点支持拖入画布 */
  .od-tree-node.is-draggable {
    cursor: grab;
  }

  .od-tree-node.is-draggable:active {
    cursor: grabbing;
  }

  .tree-node-title {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
    gap: 5px;
    overflow: hidden;
  }

  .tree-node-title :deep(.ss-h-icon),
  .tree-node-title :deep(.el-icon) {
    flex-shrink: 0;
  }

  .od-tree-label {
    flex: 1;
    min-width: 0;
    text-overflow: ellipsis;
    white-space: nowrap;
    overflow: hidden;
    font-size: 13px;
    color: var(--art-gray-900);
  }

  /* 「画布」标：节点已放到流程画布上（画布与目录树是同一份数据） */
  .od-tree-canvas {
    flex: 0 0 auto;
    padding: 0 4px;
    margin-left: 4px;
    font-size: 11px;
    line-height: 15px;
    color: #409eff;
    background-color: var(--el-color-primary-light-9);
    border: 1px solid var(--el-color-primary-light-7);
    border-radius: 3px;
  }

  /* 目录树行的操作区（任务属性 / 删除）：靠右、不被挤压、悬停显示完整操作图标 */
  .od-tree-actions {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    justify-content: flex-end;
    gap: 2px;
    margin-left: 4px;
  }

  /* 「任务属性」与「删除」入口：默认隐藏，悬停整行时显示，占位防止文字抖动 */
  .od-tree-prop,
  .od-tree-delete {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    padding: 0 2px;
    color: #909399;
    cursor: pointer;
    visibility: hidden;
    border-radius: 3px;
    transition:
      color 0.15s,
      background-color 0.15s;
  }

  .od-tree-node:hover .od-tree-prop,
  .od-tree-node:hover .od-tree-delete {
    visibility: visible;
  }

  .od-tree-prop.is-disabled,
  .od-tree-delete.is-disabled {
    color: #c0c4cc !important;
    cursor: not-allowed !important;
    background-color: transparent !important;
  }

  .od-tree-prop:not(.is-disabled):hover {
    color: var(--el-color-primary);
    background-color: var(--el-color-primary-light-9);
  }

  .od-tree-delete:not(.is-disabled):hover {
    color: var(--el-color-danger);
    background-color: var(--el-color-danger-light-9);
  }

  /* 右侧主体 */
  .od-main {
    display: flex;
    flex-direction: column;
    height: 100%;
    min-width: 0;
  }

  .od-tabbar {
    display: flex;
    flex: 1 1 auto;
    position: relative;
    gap: 4px;
    /* 页签超出宽度时横向滚动：min-width:0 让 flex 子项能收缩，否则会撑开父级而不滚动 */
    min-width: 0;
    max-width: 100%;
    padding: 0 4px;
    overflow-x: auto;
    overflow-y: hidden;
    scrollbar-width: thin;
    border-bottom: 1px solid var(--default-border);
  }

  .od-tabbar::-webkit-scrollbar {
    height: 6px;
  }

  .od-tabbar::-webkit-scrollbar-thumb {
    background-color: #dcdfe6;
    border-radius: 3px;
  }

  .od-tabbar::-webkit-scrollbar-thumb:hover {
    background-color: #c0c4cc;
  }

  .od-tab {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    gap: 6px;
    padding: 6px 10px;
    font-size: 13px;
    color: #909399;
    cursor: pointer;
    background-color: #f5f7fa;
    border: 1px solid var(--default-border);
    border-bottom: none;
    border-radius: 4px 4px 0 0;
  }

  .od-tab.is-active {
    color: var(--el-color-primary);
    background-color: #fff;
  }

  .od-tab-label {
    max-width: 160px;
    overflow: hidden;
    font-weight: 500;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .od-tab-close {
    color: #c0c4cc;
    cursor: pointer;
  }

  .od-tab-close:hover {
    color: var(--el-color-danger);
  }

  /* 页签右键菜单：fixed 定位，避开页签栏的 overflow 裁剪 */
  .od-tab-menu {
    position: fixed;
    z-index: 3000;
    min-width: 150px;
    padding: 4px 0;
    background-color: #fff;
    border: 1px solid var(--default-border);
    border-radius: 4px;
    box-shadow: 0 4px 12px rgb(0 0 0 / 12%);
  }

  .od-tab-menu-item {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 7px 12px;
    font-size: 13px;
    color: var(--art-gray-900);
    cursor: pointer;
    white-space: nowrap;
  }

  .od-tab-menu-item:hover {
    color: var(--el-color-primary);
    background-color: #f5f7fa;
  }

  .od-tab-menu-item.is-disabled {
    color: #c0c4cc;
    cursor: not-allowed;
  }

  .od-tab-menu-item.is-disabled:hover {
    color: #c0c4cc;
    background-color: transparent;
  }

  .od-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 10px 12px;
    background-color: #fff;
    border-bottom: 1px solid var(--default-border);
    border-top: none;
  }

  .od-toolbar-left {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .od-toolbar-title {
    font-size: 15px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .od-toolbar-right {
    display: flex;
    align-items: center;
    /* gap: 8px; */
  }

  /* 节点类型 + 画布 */
  .od-body {
    position: relative;
    display: flex;
    flex: 1;
    min-height: 0;
    margin-top: 10px;
  }

  .od-palette {
    display: flex;
    flex-direction: column;
    width: 190px;
    padding: 12px;
    box-sizing: border-box;
    background-color: #fff;
    border: 1px solid var(--default-border);
    border-radius: 4px;
    border-top-right-radius: 0px;
    border-bottom-right-radius: 0px;
  }

  .od-palette-title {
    padding-bottom: 10px;
    margin-bottom: 10px;
    font-size: 14px;
    font-weight: 600;
    color: var(--art-gray-900);
    border-bottom: 1px solid var(--default-border);
  }

  .od-palette-list {
    display: flex;
    flex: 1;
    flex-direction: column;
    gap: 8px;
    min-height: 0;
    overflow-y: auto;
  }

  .od-palette-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 8px 10px;
    cursor: pointer;
    border: 1px solid var(--default-border);
    border-radius: 4px;
    transition: all 0.2s;
  }

  .od-palette-item:hover {
    color: var(--el-color-primary);
    border-color: var(--el-color-primary);
  }

  .od-type-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    font-size: 18px;
    line-height: 1;
  }

  .od-type-text {
    font-size: 13px;
    font-weight: 700;
  }

  .od-palette-label {
    font-size: 13px;
    color: var(--art-gray-900);
  }

  .od-palette-hint {
    display: flex;
    align-items: center;
    gap: 4px;
    padding-top: 10px;
    margin-top: 10px;
    font-size: 12px;
    color: #909399;
    border-top: 1px solid var(--default-border);
  }

  /* 画布（LogicFlow） */
  .od-canvas-wrap {
    position: relative;
    flex: 1;
    display: flex;
    flex-direction: column;
    min-width: 0;
    overflow: hidden;
    background-color: #fff;
    border: 1px solid var(--default-border);
    border-radius: 4px;
    border-left: 0px;
    border-top-left-radius: 0px;
    border-bottom-left-radius: 0px;
  }

  .od-canvas {
    width: 100%;
    height: 0;
    flex: 1;
    background-color: #fafbfc;
  }

  /* 脚本编辑页签：盖住画布（画布保持挂载，LogicFlow 无需重新初始化） */
  .od-script-panel {
    position: absolute;
    z-index: 5;
    inset: 0;
    border: 1px solid var(--default-border);
    border-radius: 4px;
  }

  /* 所有页签关闭后的占位 */
  .od-empty {
    position: absolute;
    z-index: 5;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 13px;
    color: #909399;
    background-color: #fff;
    border: 1px solid var(--default-border);
    border-radius: 4px;
  }

  /* 节点右键菜单 */
  .od-node-menu {
    position: absolute;
    z-index: 10;
    min-width: 140px;
    padding: 4px 0;
    background-color: #fff;
    border: 1px solid var(--default-border);
    border-radius: 4px;
    box-shadow: 0 4px 12px rgb(0 0 0 / 12%);
  }

  .od-node-menu-item {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 7px 12px;
    font-size: 13px;
    color: var(--art-gray-900);
    cursor: pointer;
    white-space: nowrap;
  }

  .od-node-menu-item:hover {
    color: var(--el-color-primary);
    background-color: #f5f7fa;
  }

  .od-node-menu-danger:hover {
    color: var(--el-color-danger);
  }

  /* 运行结果面板：浮在内容区底部，左侧节点列表 + 右侧状态 / 结果 / 日志（与离线开发审核页展示一致） */
  .od-run-panel {
    position: absolute;
    right: 10px;
    bottom: 10px;
    left: 10px;
    display: flex;
    flex-direction: column;
    height: 380px;
    max-height: 55vh;
    min-height: 300px;
    overflow: hidden;
    background-color: #fff;
    border: 1px solid var(--default-border);
    border-radius: 4px;
    box-shadow: 0 6px 18px rgb(0 0 0 / 12%);
  }

  .od-run-panel-header {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 8px 12px;
    border-bottom: 1px solid var(--default-border);
  }

  .od-run-title {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 14px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .od-run-flow {
    font-size: 12px;
    font-weight: 400;
    color: #909399;
  }

  .od-run-close {
    display: inline-flex;
    align-items: center;
    padding: 2px;
    margin-left: auto;
    color: #909399;
    cursor: pointer;
  }

  .od-run-close:hover {
    color: var(--el-color-primary);
  }

  .od-run-layout {
    display: flex;
    flex: 1;
    gap: 12px;
    min-height: 0;
    padding: 10px 12px;
  }

  .od-run-list {
    flex: 0 0 240px;
    padding: 6px;
    overflow-y: auto;
    background-color: #f8fafc;
    border: 1px solid var(--default-border);
    border-radius: 4px;
  }

  .od-run-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding: 8px 10px;
    font-size: 13px;
    color: var(--art-gray-900);
    cursor: pointer;
    border-radius: 4px;
  }

  .od-run-item:hover {
    background-color: #eef4ff;
  }

  .od-run-item.is-active {
    background-color: #e6f0ff;
  }

  .od-run-item-name {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .od-run-none {
    padding: 18px 8px;
    font-size: 13px;
    color: #909399;
    text-align: center;
  }

  .od-run-detail {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-width: 0;
    min-height: 0;
  }

  .od-run-summary {
    display: flex;
    flex-wrap: wrap;
    gap: 24px;
    padding-bottom: 8px;
    margin-bottom: 6px;
    border-bottom: 1px solid var(--default-border);
  }

  .od-run-cell {
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .od-run-cell-label {
    font-size: 12px;
    color: #909399;
  }

  .od-run-cell-value {
    font-size: 13px;
    color: var(--art-gray-900);
  }

  /* 详情区 Tab 切换栏（运行结果 / 运行日志） */
  .od-run-detail-tabs {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 32px;
    margin-bottom: 8px;
    border-bottom: 1px solid var(--default-border);
  }

  .od-run-detail-tabs-left {
    display: flex;
    align-items: center;
    gap: 16px;
    height: 100%;
  }

  .od-run-detail-tab {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 100%;
    font-size: 13px;
    color: #606266;
    cursor: pointer;
    border-bottom: 2px solid transparent;
    transition: all 0.2s;
  }

  .od-run-detail-tab:hover {
    color: var(--el-color-primary);
  }

  .od-run-detail-tab.is-active {
    font-weight: 500;
    color: var(--el-color-primary);
    border-bottom-color: var(--el-color-primary);
  }

  .od-run-badge {
    display: inline-block;
    padding: 0 6px;
    font-size: 11px;
    line-height: 14px;
    color: var(--el-color-primary);
    background-color: var(--el-color-primary-light-9);
    border-radius: 10px;
  }

  .od-run-detail-tabs-right {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .od-run-detail-content {
    flex: 1;
    min-height: 0;
    overflow: hidden;
  }

  .od-run-result-pane {
    display: flex;
    flex-direction: column;
    height: 100%;
    background-color: #0f172a;
    border-radius: 4px;
    overflow: hidden;
  }

  .od-run-table-wrap {
    flex: 1;
    min-height: 0;
    overflow: auto;
    background-color: #0f172a;
  }

  /* 深色表格适配：与运行日志背景（#0f172a）保持一致 */
  .od-run-table-wrap :deep(.el-table) {
    --el-table-border-color: #334155;
    --el-table-header-bg-color: #1e293b;
    --el-table-header-text-color: #cbd5e1;
    --el-table-row-hover-bg-color: #1e293b;
    --el-table-tr-bg-color: #0f172a;
    --el-table-text-color: #e2e8f0;
    --el-table-bg-color: #0f172a;
    background-color: #0f172a;
    color: #e2e8f0;
  }

  .od-run-table-wrap :deep(.el-table th.el-table__cell) {
    background-color: #1e293b;
    color: #cbd5e1;
    border-bottom: 1px solid #334155;
    border-right: 1px solid #334155;
  }

  .od-run-table-wrap :deep(.el-table td.el-table__cell) {
    background-color: #0f172a;
    color: #e2e8f0;
    border-bottom: 1px solid #334155;
    border-right: 1px solid #334155;
  }

  .od-run-table-wrap
    :deep(.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell) {
    background-color: #1e293b;
  }

  .od-run-table-wrap :deep(.el-table__inner-wrapper::before) {
    background-color: #334155;
  }

  .od-run-table-wrap :deep(.el-table__border-left-patch) {
    background-color: #334155;
  }

  .od-run-table-wrap :deep(.el-table--border .el-table__inner-wrapper::after) {
    background-color: #334155;
  }

  .od-run-table-wrap :deep(.el-table__empty-block) {
    background-color: #0f172a;
  }

  .od-run-table-wrap :deep(.el-table__empty-text) {
    color: #94a3b8;
  }

  .od-run-result-raw {
    height: 100%;
    padding: 10px 14px;
    margin: 0;
    overflow: auto;
    font-family: Consolas, Monaco, 'Courier New', monospace;
    font-size: 12px;
    line-height: 1.6;
    color: #e2e8f0;
    background-color: #0f172a;
    border-radius: 4px;
  }

  .od-run-result-empty {
    display: flex;
    align-items: center;
    justify-content: center;
    height: 100%;
    font-size: 13px;
    color: #94a3b8;
    background-color: #0f172a;
    border-radius: 4px;
  }

  .od-run-logs {
    height: 100%;
    padding: 10px 12px;
    overflow: auto;
    font-family: Consolas, Monaco, 'Courier New', monospace;
    font-size: 12.5px;
    line-height: 1.7;
    background-color: #0f172a;
    border-radius: 4px;
  }

  .od-run-log {
    color: #e2e8f0;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .od-run-empty {
    display: flex;
    flex: 1;
    align-items: center;
    justify-content: center;
    font-size: 13px;
    color: #909399;
    background-color: #f8fafc;
    border: 1px solid var(--default-border);
    border-radius: 4px;
  }

  :deep(.lf-graph) {
    height: 100%;
  }

  /* LogicFlow 自身样式未引入时，点击节点浏览器会给 SVG 节点加默认 focus 黑框，这里禁用；
   选中效果改由节点描边高亮（OdNodeModel.getNodeStyle）表达 */
  :deep(.lf-node:focus),
  :deep(.lf-node-selected) {
    outline: none !important;
    border: none !important;
  }

  /* 连线同理：点击连线后 LogicFlow 会把焦点落到连线所在的 svg 组，浏览器随即画出
   一圈黑色聚焦框；连线本不需要选中反馈，这里把 focus / 选中态的框一并去掉 */
  :deep(.lf-edge:focus),
  :deep(.lf-edge:focus-visible),
  :deep(.lf-edge-selected) {
    outline: none !important;
    border: none !important;
    box-shadow: none !important;
  }

  /* 连线被选中 / 悬浮时，LogicFlow 的 OutlineOverlay 会沿起止点再画一圈虚线外框
   （默认 #757575，视觉上就是个黑框），这里整层隐藏；节点的 outline 本身已返回透明样式 */
  :deep(.lf-outline) {
    display: none !important;
  }

  /* 流程节点文字两行省略与居中显示，确保超出换行且绝不溢出节点 */
  :deep(foreignObject) {
    overflow: hidden !important;
  }

  :deep(.lf-node-text-auto-wrap) {
    box-sizing: border-box !important;
    overflow: hidden !important;
    max-height: 100% !important;
    width: 100% !important;
    display: flex !important;
    align-items: center !important;
    justify-content: center !important;
  }

  :deep(.lf-node-text-auto-wrap-content) {
    width: 100% !important;
    max-height: 100% !important;
    display: -webkit-box !important;
    -webkit-line-clamp: 2 !important;
    -webkit-box-orient: vertical !important;
    overflow: hidden !important;
    text-overflow: ellipsis !important;
    word-break: break-all !important;
    white-space: normal !important;
    line-height: 1.3 !important;
    text-align: center !important;
  }

  :deep(.lf-node-text--auto-wrap-inner) {
    display: inline !important;
    word-break: break-all !important;
  }

  /* 查看脚本弹窗 */
  .od-view-script-title {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    font-size: 15px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .od-view-script-container {
    min-height: 180px;
  }

  /* 查看脚本深色代码区（与 scriptEditor 语法高亮保持一致） */
  .od-view-script-editor {
    display: flex;
    max-height: 56vh;
    min-height: 220px;
    background-color: #1e1e1e;
    border: 1px solid #2c313a;
    border-radius: 6px;
    overflow: hidden;
    font-family: Consolas, Monaco, 'Courier New', monospace;
    font-size: 13px;
    line-height: 22px;
  }

  .od-view-script-gutter {
    flex: 0 0 52px;
    padding: 12px 8px 12px 0;
    overflow: hidden;
    color: #5c6370;
    text-align: right;
    background-color: #1a1d24;
    border-right: 1px solid #2c313a;
    user-select: none;
  }

  .od-view-script-lineno {
    height: 22px;
  }

  .od-view-script-code-wrap {
    flex: 1;
    min-width: 0;
    overflow: auto;
  }

  .od-view-script-code {
    margin: 0;
    padding: 12px 16px;
    font-family: inherit;
    font-size: inherit;
    line-height: inherit;
    white-space: pre;
    color: #a6accd;
    tab-size: 4;
  }

  .od-view-script-code code {
    font-family: inherit;
    font-size: inherit;
  }

  /* 语法高亮主题配色（one-dark-pro） */
  .od-view-script-editor :deep(.hljs) {
    color: #a6accd;
  }

  .od-view-script-editor :deep(.hljs-comment),
  .od-view-script-editor :deep(.hljs-quote) {
    color: #6f747d;
    font-style: italic;
  }

  .od-view-script-editor :deep(.hljs-keyword),
  .od-view-script-editor :deep(.hljs-doctag),
  .od-view-script-editor :deep(.hljs-formula) {
    color: #c792ea;
    font-weight: 500;
  }

  .od-view-script-editor :deep(.hljs-string),
  .od-view-script-editor :deep(.hljs-regexp),
  .od-view-script-editor :deep(.hljs-meta-string) {
    color: #aed07e;
  }

  .od-view-script-editor :deep(.hljs-number),
  .od-view-script-editor :deep(.hljs-attr),
  .od-view-script-editor :deep(.hljs-variable),
  .od-view-script-editor :deep(.hljs-template-variable) {
    color: #de7e61;
  }

  .od-view-script-editor :deep(.hljs-title),
  .od-view-script-editor :deep(.hljs-built_in),
  .od-view-script-editor :deep(.hljs-class) {
    color: #82aaff;
  }

  .od-view-script-editor :deep(.hljs-type),
  .od-view-script-editor :deep(.hljs-name),
  .od-view-script-editor :deep(.hljs-selector-tag),
  .od-view-script-editor :deep(.hljs-deletion),
  .od-view-script-editor :deep(.hljs-subst) {
    color: #f07178;
  }

  .od-view-script-editor :deep(.hljs-literal) {
    color: #56b6c2;
  }

  .od-view-script-editor :deep(.hljs-symbol),
  .od-view-script-editor :deep(.hljs-bullet),
  .od-view-script-editor :deep(.hljs-link),
  .od-view-script-editor :deep(.hljs-meta),
  .od-view-script-editor :deep(.hljs-selector-id) {
    color: #61aeee;
  }

  .od-view-script-editor :deep(.hljs-section),
  .od-view-script-editor :deep(.hljs-attribute),
  .od-view-script-editor :deep(.hljs-selector-class) {
    color: #aed07e;
  }

  .od-view-script-editor :deep(.hljs-operator) {
    color: #89ddff;
  }

  .od-view-script-editor :deep(.hljs-strong) {
    font-weight: 700;
  }

  .od-view-script-empty {
    padding: 32px 0;
    font-size: 13px;
    color: #909399;
    text-align: center;
    background-color: #f8fafc;
    border: 1px solid var(--default-border);
    border-radius: 4px;
  }

  .od-view-script-footer {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 10px;
  }
</style>

<style>
  /* 弹窗内部结构由 Element Plus 渲染且经过 teleport，scoped 样式无法命中，
   这里以 .od-dialog 作命名空间统一约束弹窗头部、内容区与表单项间距 */
  .od-dialog .el-dialog__header {
    padding-bottom: 14px;
    border-bottom: 1px solid var(--default-border);
  }

  .od-dialog .el-dialog__body {
    max-height: 64vh;
    padding-top: 14px;
    overflow-y: auto;
  }

  .od-dialog .el-form-item {
    margin-bottom: 16px;
  }

  .od-dialog .el-form-item:last-child {
    margin-bottom: 4px;
  }
</style>

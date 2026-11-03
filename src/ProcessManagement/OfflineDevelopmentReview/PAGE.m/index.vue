<script lang="ts" setup>
  import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import {
    ArrowRight,
    Box,
    Close,
    DataLine,
    Document,
    DocumentCopy,
    Folder,
    FolderOpened,
    Operation,
    Search,
    Share
  } from '@element-plus/icons-vue'
  import hljs from 'highlight.js'
  import FlowReviewPanel from './flowReviewPanel.vue'
  import ReviewEditor from './reviewEditor.vue'
  import TaskPropertyDialog from './taskPropertyDialog.vue'
  import ResultSetsPanel from './ResultSetsPanel.vue'
  import { normalizeResultSets, type ResultSetView } from './resultSets'
  import {
    auditDevSubmit,
    queryFlowEdges,
    queryFlowNodes,
    queryNodeRunByFlowRun,
    queryProjectRows,
    queryReviewTree,
    querySubmitById,
    queryTaskByCatalogId,
    runDevFlow
  } from './api'

  /* ============================ 类型定义 ============================ */
  /** 数仓目录节点：project 项目 / folder 目录 / flow 作业流程 / node 离线开发节点 */
  type ReviewNodeType = 'project' | 'folder' | 'flow' | 'node'

  interface ReviewTreeNode {
    id: string
    name: string
    type: ReviewNodeType
    /** 默认展开状态（仅项目 / 目录使用） */
    expanded?: boolean
    /** 提交人（作业流程展示在名称右侧） */
    owner?: string
    /** 执行频率（作业流程的调度展示文案 = 流程级 cron） */
    schedule?: string
    /** 流程级调度 cron（审核页调度弹窗用；存在流程自己的目录行） */
    cron?: string
    /** 流程级调度周期（审核页调度弹窗用） */
    cycle?: string
    /** 离线开发节点的类型：决定代码编辑器使用的脚本语言 */
    nodeType?: string
    /** 提交单ID：审核通过 / 驳回按它提交（bdst_dev_submit.submit_id） */
    submitId?: string
    /** 审核状态：10 待审核 / 20 已通过 / 30 已驳回 */
    auditState?: string
    /** 提交时间（bdst_dev_submit.submit_date）：目录树展示 + 同级排序依据 */
    submitTime?: string
    children?: ReviewTreeNode[]
  }

  /* ============================ 审核树（OfflineSubmit.selectReviewTree） ============================ */
  /** 审核树：只挂「已提交」的流程 / 节点，节点上带 audit_state 与 submit_id */
  const treeData = ref<ReviewTreeNode[]>([])
  const treeLoading = ref(false)
  /** 项目名映射：审核树行里只有 project_id，项目名从 DevProject.selectProjectsByCurrentUser 取 */
  const projectNames = ref<Record<string, string>>({})

  /** 审核状态文案 / 标签色（10 待审核 / 20 已通过 / 30 已驳回） */
  const AUDIT_TEXT: Record<string, string> = {
    '10': '待审核',
    '20': '已通过',
    '30': '已驳回'
  }
  const AUDIT_TAG: Record<string, string> = {
    '10': 'warning',
    '20': 'success',
    '30': 'danger'
  }

  /**
   * 后端行 → 三级树：项目 → 流程 → 节点。
   * 流程行 biz_type='flow'，节点行 biz_type='node' 且 parent_id 指向所属流程；
   * 父流程不在审核树里（只提交了节点）时把节点挂到项目下，避免丢行。
   */
  const buildReviewTree = (rows: any[]): ReviewTreeNode[] => {
    const buckets = new Map<
      string,
      { flows: Map<string, ReviewTreeNode>; orphans: ReviewTreeNode[] }
    >()
    const bucketOf = (projectId: string) => {
      if (!buckets.has(projectId)) buckets.set(projectId, { flows: new Map(), orphans: [] })
      return buckets.get(projectId) as {
        flows: Map<string, ReviewTreeNode>
        orphans: ReviewTreeNode[]
      }
    }

    rows.forEach((row) => {
      if (String(row?.biz_type ?? '') !== 'flow') return
      const bizId = String(row?.biz_id ?? '')
      if (!bizId) return
      bucketOf(String(row?.project_id ?? '')).flows.set(bizId, {
        id: bizId,
        name: String(row?.biz_name ?? ''),
        type: 'flow',
        // 提交人（Q9：库里不落姓名，由 selectReviewTree join ts_user 带出）
        owner: String(row?.submit_user_name ?? ''),
        // 流程级调度：cron / cycle 落在流程自己的目录行（cron 非空即已配定时任务）
        schedule: String(row?.cron ?? ''),
        cron: String(row?.cron ?? ''),
        cycle: String(row?.cycle ?? ''),
        submitId: String(row?.submit_id ?? ''),
        auditState: String(row?.audit_state ?? '10'),
        submitTime: String(row?.submit_date ?? ''),
        children: []
      })
    })

    rows.forEach((row) => {
      if (String(row?.biz_type ?? '') !== 'node') return
      const bizId = String(row?.biz_id ?? '')
      if (!bizId) return
      const bucket = bucketOf(String(row?.project_id ?? ''))
      const node: ReviewTreeNode = {
        id: bizId,
        name: String(row?.biz_name ?? ''),
        type: 'node',
        nodeType: String(row?.task_node_type ?? row?.node_type ?? ''),
        submitId: String(row?.submit_id ?? ''),
        auditState: String(row?.audit_state ?? '10'),
        submitTime: String(row?.submit_date ?? '')
      }
      const flow = bucket.flows.get(String(row?.parent_id ?? ''))
      if (flow) flow.children = [...(flow.children ?? []), node]
      else bucket.orphans.push(node)
    })

    return [...buckets.entries()].map(([projectId, bucket]) => ({
      id: projectId,
      name: projectNames.value[projectId] ?? projectId,
      type: 'project',
      expanded: true,
      // 同级排序：待审核优先，其余按提交时间倒序；流程下的节点同样排序
      children: sortReviewNodes([
        ...[...bucket.flows.values()].map((flow) => ({
          ...flow,
          children: sortReviewNodes(flow.children ?? [])
        })),
        ...bucket.orphans
      ])
    }))
  }

  /** 提交时间转排序值：兼容「YYYY-MM-DD HH:mm:ss」等格式，空值 / 非法值按最早处理 */
  const submitTimeValue = (node: ReviewTreeNode) => {
    const text = String(node.submitTime ?? '').trim()
    if (!text) return 0
    const value = new Date(text.replace(/-/g, '/')).getTime()
    return Number.isNaN(value) ? 0 : value
  }

  /** 审核树排序：待审核（10）排最前，其余按提交时间倒序（时间越近越靠前） */
  const sortReviewNodes = (nodes: ReviewTreeNode[]): ReviewTreeNode[] =>
    [...nodes].sort((a, b) => {
      const pendingDiff =
        Number(b.auditState === '10') - Number(a.auditState === '10')
      if (pendingDiff) return pendingDiff
      return submitTimeValue(b) - submitTimeValue(a)
    })

  /** 目录树上的提交时间：完整展示「年-月-日 时:分:秒」，无法解析时原样展示 */
  const formatSubmitTime = (raw?: string) => {
    const text = String(raw ?? '').trim()
    if (!text) return ''
    const match = text.match(/^(\d{4})-(\d{2})-(\d{2})[ T](\d{2}:\d{2}:\d{2})/)
    if (!match) return text
    return `${match[1]}-${match[2]}-${match[3]} ${match[4]}`
  }

  const loadReviewTree = async () => {
    treeLoading.value = true
    try {
      const [rows, projects] = await Promise.all([queryReviewTree(), queryProjectRows()])
      const names: Record<string, string> = {}
      projects.forEach((item) => {
        const id = String(item?.project_id ?? '')
        if (id) names[id] = String(item?.project_name ?? id)
      })
      projectNames.value = names
      treeData.value = buildReviewTree(rows)
      expandedIds.value = treeData.value.map((node) => node.id)
      // 默认选中第一个流程（当前选中项还在树里就保持不动）
      if (!findNode(activeId.value)) {
        const flat = treeData.value.flatMap((project) => project.children ?? [])
        // 默认选中第一条数据：优先第一条作业流程（与右侧默认内容一致），否则退回第一条可见数据
        const first = flat.find((node) => node.type === 'flow') ?? flat[0]
        selectedId.value = first?.id ?? ''
        activeId.value = first?.id ?? ''
      }
    } catch {
      treeData.value = []
    } finally {
      treeLoading.value = false
    }
  }

  /* ============================ 右侧只读内容 ============================ */
  /** 流程 DAG 节点（画布坐标即节点中心） */
  const flowNodes = ref<any[]>([])
  /** 流程连线 */
  const flowEdges = ref<[string, string][]>([])
  const flowGraphLoading = ref(false)
  /** 节点脚本：优先用提交快照，其次用当前任务配置 */
  const reviewScript = ref('')
  /** 提交快照里各节点的任务配置（catalog_id → task）：画布右键「查看脚本」取它 */
  const snapshotTasks = ref<Record<string, any>>({})

  /** content_snapshot 是 JSON 字符串（DevSubmitComponent 用 Hutool 序列化） */
  const parseSnapshot = (raw: any) => {
    if (!raw) return null
    if (typeof raw === 'object') return raw
    try {
      return JSON.parse(String(raw))
    } catch {
      return null
    }
  }

  /** 快照节点行 → 任务配置映射（catalog_id → task）：右键「查看脚本」取的就是提交时点的那一版 */
  const snapshotNodeTasks = (rows: any[]): Record<string, any> => {
    const tasks: Record<string, any> = {}
    rows.forEach((row) => {
      const id = String(row?.catalog_id ?? row?.node_id ?? '')
      if (id && row?.task) tasks[id] = row.task
    })
    return tasks
  }

  /**
   * 只读 DAG：优先用提交快照里的节点与连线（审核看到的就是提交时的样子），
   * 快照里没有时才退回当前流程定义。
   */
  const loadFlowGraph = async (flow: ReviewTreeNode) => {
    flowGraphLoading.value = true
    try {
      const snapshot = flow.submitId
        ? parseSnapshot((await querySubmitById(flow.submitId))?.content_snapshot)
        : null
      const snapshotNodes: any[] = Array.isArray(snapshot?.nodes) ? snapshot.nodes : []
      snapshotTasks.value = snapshotNodeTasks(snapshotNodes)
      // 快照里的 edges 与节点同一次提交，更贴近审核时点；缺失时再读流程当前连线
      const edges =
        Array.isArray(snapshot?.edges) && snapshot.edges.length
          ? snapshot.edges
          : await queryFlowEdges(flow.id)
      const rows = snapshotNodes.length ? snapshotNodes : await queryFlowNodes(flow.id)
      const nodes = rows
        .map((row) => ({
          id: String(row?.node_id ?? row?.catalog_id ?? ''),
          label: String(row?.node_name ?? ''),
          kind: 'task' as const,
          type: String(row?.task_node_type ?? row?.node_type ?? ''),
          x: Number(row?.pos_x ?? 0),
          y: Number(row?.pos_y ?? 0)
        }))
        .filter((node) => node.id && node.label)

      const xs = nodes.map((node) => node.x)
      const ys = nodes.map((node) => node.y)
      const avgY = ys.length ? ys.reduce((sum, y) => sum + y, 0) / ys.length : 307
      // start / end 不落库（Q8）：按首尾任务节点位置补出入口锚点
      const graphNodes = [
        {
          id: 'start',
          label: '开始',
          kind: 'start',
          x: (xs.length ? Math.min(...xs) : 350) - 240,
          y: avgY
        },
        ...nodes,
        {
          id: 'end',
          label: '结束',
          kind: 'end',
          x: (xs.length ? Math.max(...xs) : 350) + 240,
          y: avgY
        }
      ]
      const links: [string, string][] = edges
        .map(
          (row) =>
            [String(row?.from_node_id ?? ''), String(row?.to_node_id ?? '')] as [string, string]
        )
        .filter(
          ([from, to]) =>
            from &&
            to &&
            graphNodes.some((node) => node.id === from) &&
            graphNodes.some((node) => node.id === to)
        )
      const hasIn = new Set(links.map(([, to]) => to))
      const hasOut = new Set(links.map(([from]) => from))
      nodes.forEach((node) => {
        if (!hasIn.has(node.id)) links.push(['start', node.id])
        if (!hasOut.has(node.id)) links.push([node.id, 'end'])
      })
      flowNodes.value = graphNodes
      flowEdges.value = links
    } catch {
      flowNodes.value = []
      flowEdges.value = []
      snapshotTasks.value = {}
    } finally {
      flowGraphLoading.value = false
    }
  }

  /* ============================ 查看脚本（画布节点右键） ============================ */
  /**
   * 查看脚本弹窗。审核左侧树只挂「自己有提交单」的节点（流程级提交时节点不在树上），
   * 所以画布节点的脚本从右键菜单进入：内容优先取提交快照（审核看的就是提交时点那版），
   * 快照里没有时才回退当前任务配置，并在弹窗里标明来源。
   */
  const scriptDialog = ref({
    visible: false,
    name: '',
    nodeType: '',
    /** 脚本来源文案：提交快照 / 当前任务配置 / 未填写脚本 */
    source: '',
    /** 需要提醒审核人的情况（快照缺失、退到现状等） */
    hint: '',
    content: ''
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

  const scriptDialogHighlighted = computed(() => {
    return highlightScriptCode(scriptDialog.value.content, scriptDialog.value.nodeType)
  })

  const scriptDialogLines = computed(() => {
    const lines = (scriptDialog.value.content || '').split('\n').length
    return lines > 0 ? lines : 1
  })

  const handleCopyScript = async (text: string) => {
    if (!text) return
    try {
      if (navigator?.clipboard?.writeText) {
        await navigator.clipboard.writeText(text)
        ElMessage.success('脚本内容已复制到剪贴板')
      } else {
        const textarea = document.createElement('textarea')
        textarea.value = text
        document.body.appendChild(textarea)
        textarea.select()
        document.execCommand('copy')
        document.body.removeChild(textarea)
        ElMessage.success('脚本内容已复制到剪贴板')
      }
    } catch {
      ElMessage.error('复制失败，请手动选中文本复制')
    }
  }

  const handleViewScript = async (nodeId: string) => {
    const node = flowNodes.value.find((item) => item.id === nodeId)
    const name = String(node?.label ?? nodeId)
    const nodeType = String(node?.type ?? '')
    const snapshotTask = snapshotTasks.value[nodeId]
    const snapshotCode = String(snapshotTask?.code_content ?? '')
    if (snapshotCode) {
      scriptDialog.value = {
        visible: true,
        name,
        nodeType,
        source: '提交快照',
        hint: '',
        content: snapshotCode
      }
      return
    }

    let currentCode = ''
    try {
      currentCode = String((await queryTaskByCatalogId(nodeId))?.code_content ?? '')
    } catch {
      // 读不到就按「未填写脚本」提示，错误提示由 http 层统一给出
    }
    if (currentCode) {
      scriptDialog.value = {
        visible: true,
        name,
        nodeType,
        source: '当前任务配置',
        hint: '提交快照里该节点没有脚本，下方内容取的是当前任务配置，可能已晚于提交时点。',
        content: currentCode
      }
      return
    }
    scriptDialog.value = {
      visible: true,
      name,
      nodeType,
      source: '未填写脚本',
      hint: snapshotTask
        ? '提交快照里该节点没有脚本。'
        : '提交快照里没有该节点的任务配置，当前任务配置也没有脚本。',
      content: ''
    }
  }

  /** 节点脚本：先看提交快照，快照没有脚本再退回当前任务配置 */
  const loadNodeScript = async (node: ReviewTreeNode) => {
    if (node.submitId) {
      try {
        const submit = await querySubmitById(node.submitId)
        const snapshot = parseSnapshot(submit?.content_snapshot)
        const code = String(snapshot?.task?.code_content ?? '')
        if (code) {
          reviewScript.value = code
          return
        }
      } catch {
        // 快照读不到：继续退回当前任务配置
      }
    }
    try {
      const task = await queryTaskByCatalogId(node.id)
      reviewScript.value = String(task?.code_content ?? '')
    } catch {
      reviewScript.value = ''
    }
  }

  /** 切换右侧内容：流程拉 DAG，节点拉脚本 */
  const loadActiveContent = async (id: string) => {
    flowNodes.value = []
    flowEdges.value = []
    reviewScript.value = ''
    // 切换内容时收起运行结果面板，避免浮层残留在其它内容之上
    runVisible.value = false
    const node = findNode(id)
    if (node?.type === 'flow') await loadFlowGraph(node)
    if (node?.type === 'node') await loadNodeScript(node)
  }

  /* ============================ 页面状态 ============================ */
  /** 左侧目录树搜索关键字 */
  const filterWord = ref('')
  /** 当前激活的目录节点（决定右侧内容区展示作业流程还是代码编辑器） */
  const activeId = ref('ao')
  /** 目录树当前高亮的节点 */
  const selectedId = ref('ao')
  /** 已展开的项目 / 目录节点 id */
  const expandedIds = ref<string[]>(['proj_default'])
  /** 变更展开状态时强制重建树，让 default-expanded-keys 生效 */
  const treeKey = ref(0)

  /* ============================ 运行结果（#13 → #14） ============================ */
  /** 节点运行状态：直接用库里的 run_state 英文枚举 */
  type DevRunState = 'waiting' | 'running' | 'success' | 'failed' | 'skipped'
  /** 单个节点的运行结果 */
  interface NodeRunResult {
    status: DevRunState
    startTime: string
    duration: string
    rows: number
    logs: string[]
    resultData?: any
    resultSets?: ResultSetView[]
  }
  /** 运行结果面板是否显示 */
  const runVisible = ref(false)
  /** 本次运行的流程名（面板标题展示） */
  const runFlowName = ref('')
  /** 运行结果面板当前展示的节点 */
  const activeRunNodeId = ref('')
  /** 运行结果面板当前二级页签：运行结果 / 运行日志 */
  const activeRunDetailTab = ref<'result' | 'log'>('result')
  /** 各节点运行结果 */
  const runResults = ref<Record<string, NodeRunResult>>({})
  /** 运行结果轮询定时器（#14）：2s 一次 */
  let runPollTimer: ReturnType<typeof setTimeout> | null = null
  const RUN_POLL_INTERVAL = 2000

  /** 运行结果状态文案 / 标签色（与离线开发页保持一致） */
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

  /** 可运行的节点：画布上的任务节点（start / end 是保留节点，不参与运行） */
  const runNodeList = computed(() => flowNodes.value.filter((node) => node.kind === 'task'))
  /** 当前展示的节点及其结果 */
  const activeRunNode = computed(
    () => runNodeList.value.find((node) => node.id === activeRunNodeId.value) ?? null
  )
  const activeRunResult = computed(() => runResults.value[activeRunNodeId.value] ?? null)

  /** 当前选中节点的结果集列表 */
  const activeResultSets = computed<ResultSetView[]>(() => {
    if (!activeRunResult.value) return []
    return (
      activeRunResult.value.resultSets ??
      normalizeResultSets(activeRunResult.value.resultData) ??
      []
    )
  })

  /** 运行结果 Tab 徽标：多结果集显示个数，单结果集显示记录数 */
  const runResultBadge = computed<number | null>(() => {
    const sets = activeResultSets.value
    if (sets.length > 1) return sets.length
    if (sets.length === 1) return sets[0].rowCount
    return null
  })

  /* ============================ 目录树工具 ============================ */
  /** 递归查找节点 */
  const findNode = (
    id: string,
    nodes: ReviewTreeNode[] = treeData.value
  ): ReviewTreeNode | null => {
    for (const node of nodes) {
      if (node.id === id) return node
      if (node.children) {
        const hit = findNode(id, node.children)
        if (hit) return hit
      }
    }
    return null
  }

  /** 从根到目标节点的路径（用于面包屑） */
  const findPath = (
    id: string,
    nodes: ReviewTreeNode[] = treeData.value,
    path: ReviewTreeNode[] = []
  ): ReviewTreeNode[] => {
    for (const node of nodes) {
      const next = [...path, node]
      if (node.id === id) return next
      if (node.children) {
        const hit = findPath(id, node.children, next)
        if (hit.length) return hit
      }
    }
    return []
  }

  /** 按关键字过滤目录树（父节点命中或存在命中的子节点则保留） */
  const filterTree = (nodes: ReviewTreeNode[], keyword: string): ReviewTreeNode[] => {
    const result: ReviewTreeNode[] = []
    nodes.forEach((node) => {
      const children = filterTree(node.children ?? [], keyword)
      if (node.name.toLowerCase().includes(keyword)) {
        result.push({ ...node })
      } else if (children.length) {
        result.push({ ...node, children })
      }
    })
    return result
  }

  /** 目录树渲染数据：过滤后去掉项目根节点（项目名改由面包屑体现），顶层直接展示流程 / 节点
   *  顶层再统一排序：待审核在前，其余按提交时间倒序 */
  const displayTree = computed<ReviewTreeNode[]>(() =>
    sortReviewNodes(
      filterTree(treeData.value, filterWord.value.trim().toLowerCase()).flatMap((node) =>
        node.type === 'project' ? (node.children ?? []) : [node]
      )
    )
  )

  /** 展开的节点：搜索时全部展开，便于看到命中的流程 */
  const expandedKeys = computed<string[]>(() => {
    if (!filterWord.value.trim()) return expandedIds.value
    const ids: string[] = []
    const walk = (nodes: ReviewTreeNode[]) => {
      nodes.forEach((node) => {
        ids.push(node.id)
        if (node.children) walk(node.children)
      })
    }
    walk(displayTree.value)
    return ids
  })

  const isExpanded = (id: string) => expandedIds.value.includes(id)

  /** 展开 / 收起项目、目录 */
  const toggleExpand = (id: string) => {
    expandedIds.value = isExpanded(id)
      ? expandedIds.value.filter((item) => item !== id)
      : [...expandedIds.value, id]
    treeKey.value += 1
  }

  /** 点击目录树：项目 / 目录展开收起，流程 / 节点则打开右侧内容
   *  注意：HTreePanel 的 node-click 回调参数形如 `{ data }` */
  const handleTreeNodeClick = ({ data }: { data: ReviewTreeNode }) => {
    if (data.type === 'project' || data.type === 'folder') {
      toggleExpand(data.id)
      return
    }
    selectedId.value = data.id
    activeId.value = data.id
  }

  /* ============================ 右侧内容 ============================ */
  const activeNode = computed(() => findNode(activeId.value))
  /** 作业流程节点：展示只读 DAG 审核视图 */
  const activeFlow = computed(() => (activeNode.value?.type === 'flow' ? activeNode.value : null))
  /** 离线开发节点：展示代码编辑器 */
  const activeScript = computed(() => (activeNode.value?.type === 'node' ? activeNode.value : null))
  /** 面包屑路径 */
  const crumbPath = computed(() => (activeNode.value ? findPath(activeNode.value.id) : []))

  /** 树节点图标：项目 / 目录为文件夹，流程为流程图，节点为代码文件 */
  const treeIcon = (type: ReviewNodeType) =>
    type === 'flow' ? Share : type === 'node' ? Document : Folder
  const treeIconColor = (type: ReviewNodeType) =>
    type === 'flow' ? '#8b5cf6' : type === 'node' ? '#10b981' : '#f0b429'

  /** 切换节点时加载右侧只读内容（流程 DAG / 节点脚本） */
  watch(activeId, (id) => void loadActiveContent(id))

  /* ============================ 运行结果（#14 轮询） ============================ */
  /** 把 #14 的逐节点结果写到弹窗数据上（状态就是库里的 run_state 英文枚举） */
  const applyNodeRunRows = (rows: any[]) => {
    const results: Record<string, NodeRunResult> = {}
    rows.forEach((row) => {
      const logs = String(row?.log_text ?? '')
        .split('\n')
        .map((line) => line.trim())
        .filter(Boolean)
      if (row?.error_msg) logs.push(`[ERROR] ${row.error_msg}`)

      let resultData: any = null
      let resultSets: ResultSetView[] = []
      const raw = row?.result_json
      if (raw !== null && raw !== undefined) {
        if (typeof raw === 'object') {
          resultData = raw
        } else {
          const str = String(raw).trim()
          if (str) {
            try {
              resultData = JSON.parse(str)
            } catch {
              resultData = str
            }
          }
        }
        resultSets = normalizeResultSets(resultData)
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
    if (!activeRunNodeId.value || !results[activeRunNodeId.value]) {
      activeRunNodeId.value = Object.keys(results)[0] ?? ''
    }
  }

  /** 弹出运行结果：先把任务节点置为等待中，再按轮询结果覆盖 */
  const openRunPanelWithPending = () => {
    stopRunPolling()
    const pending: Record<string, NodeRunResult> = {}
    runNodeList.value.forEach((node) => {
      pending[node.id] = {
        status: 'waiting',
        startTime: '-',
        duration: '-',
        rows: 0,
        logs: ['[INFO] 已提交，等待执行...'],
        resultData: null,
        resultSets: []
      }
    })
    runResults.value = pending
    activeRunNodeId.value = runNodeList.value[0]?.id ?? ''
    activeRunDetailTab.value = 'result'
    runVisible.value = true
  }

  /** 轮询运行结果：只要还有 waiting / running 的节点就继续（2s 一次） */
  const pollRun = async (runId: string) => {
    if (!runId) {
      runPollTimer = null
      return
    }
    try {
      const rows = await queryNodeRunByFlowRun(runId)
      applyNodeRunRows(rows)
      const busy = rows.some((row) => ['waiting', 'running'].includes(String(row?.run_state ?? '')))
      if (busy) {
        runPollTimer = setTimeout(() => void pollRun(runId), RUN_POLL_INTERVAL)
        return
      }
      runPollTimer = null
      const failed = rows.filter((row) => row?.run_state === 'failed').length
      if (failed) {
        ElMessage.warning(`本次执行有 ${failed} 个节点失败，可在运行结果中查看日志`)
      } else {
        ElMessage.success('本次执行已全部完成')
      }
    } catch {
      runPollTimer = null
    }
  }

  const stopRunPolling = () => {
    if (runPollTimer) clearTimeout(runPollTimer)
    runPollTimer = null
  }

  /* ============================ 审核操作 ============================ */
  /** 运行（#13）：按当前已保存的流程定义起一次实例（审核的是快照，运行的是现行定义）
   *  运行成功后弹出「运行结果」，由 #14 轮询填充每个节点的状态与日志 */
  const handleRun = async (name: string) => {
    const target = activeNode.value
    if (!target || target.type !== 'flow') return
    try {
      await ElMessageBox.confirm(
        `将按当前已保存的流程定义运行「${name}」，确认继续？`,
        '运行流程',
        { type: 'warning' }
      )
    } catch {
      return
    }
    try {
      const res: any = await runDevFlow({ flow_id: target.id, trigger_type: 'manual' })
      runFlowName.value = name
      openRunPanelWithPending()
      ElMessage.success(res?.msg ?? '已提交运行')
      void pollRun(String(res?.run_id ?? ''))
    } catch {
      // 节点脚本为空 / 正在运行：提示由 http 层统一给出
    }
  }

  /** 审核通过（#18）：通过即把该流程下的任务置为已发布，进入调度范围 */
  const handleApprove = async (name: string) => {
    const target = activeNode.value
    if (!target?.submitId) {
      ElMessage.warning('该对象没有待审核的提交单')
      return
    }
    try {
      await ElMessageBox.confirm(
        `确认通过「${name}」？通过后该流程下的任务将进入定时调度范围。`,
        '审核通过',
        { type: 'warning' }
      )
    } catch {
      return
    }
    try {
      const res: any = await auditDevSubmit({
        submit_id: target.submitId,
        audit_state: '20'
      })
      ElMessage.success(res?.msg ?? '审核通过')
      await loadReviewTree()
    } catch {
      // 已被他人处理 / 状态不对：提示由 http 层统一给出
    }
  }

  /** 驳回（#18）：驳回原因必填（后端也校必填），提交后任务保持未发布 */
  const handleReject = async (name: string) => {
    const target = activeNode.value
    if (!target?.submitId) {
      ElMessage.warning('该对象没有待审核的提交单')
      return
    }
    let reason = ''
    try {
      const result = (await ElMessageBox.prompt('请输入驳回原因（必填）', `驳回「${name}」`, {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputPlaceholder: '请说明驳回原因，最多 200 字',
        inputValidator: (value: string) => (value && value.trim() ? true : '驳回必须填写审核意见')
      })) as { value?: string }
      reason = String(result?.value ?? '').trim()
    } catch {
      // 取消驳回
      return
    }
    try {
      const res: any = await auditDevSubmit({
        submit_id: target.submitId,
        audit_state: '30',
        audit_reason: reason
      })
      ElMessage.success(res?.msg ?? '已驳回')
      await loadReviewTree()
    } catch {
      // 提示由 http 层统一给出
    }
  }

  /* ============================ 任务属性弹窗 ============================ */
  const propRef = ref()
  const propVisible = ref(false)

  /** 打开任务属性弹窗：优先使用树节点（节点右侧图标点击），否则退回当前激活节点（页头按钮） */
  const handleOpenProperty = (node?: ReviewTreeNode) => {
    const target = node ?? activeNode.value
    propRef.value?.open({
      catalog_id: target?.id,
      name: target?.name,
      nodeType: target?.nodeType
    })
  }

  onMounted(async () => {
    await loadReviewTree()
    if (activeId.value) await loadActiveContent(activeId.value)
  })

  /** 离开页面：停掉运行结果轮询，避免定时器泄漏 */
  onBeforeUnmount(() => {
    stopRunPolling()
  })
</script>

<template>
  <ss:HViewPort class="h-offline-review-container" :gap="10" layout="border" :border="false">
    <!-- 左侧：数仓目录 -->
    <template #west>
      <div :attrs="{ width: 600 }" class="odr-tree-panel">
        <ss:HInput v-model="filterWord" placeholder="搜索目录 / 节点" clearable class="odr-search">
          <template #prefix>
            <ss:HIcon><Search /></ss:HIcon>
          </template>
        </ss:HInput>
        <div v-loading="treeLoading" class="odr-tree-body">
          <ss:HTreePanel
            :key="treeKey"
            :tree-data="displayTree"
            :tree-props="{ label: 'name', children: 'children' }"
            node-key="id"
            :default-expanded-keys="expandedKeys"
            :highlight-current="true"
            :border="false"
            @node-click="handleTreeNodeClick"
          >
            <template #default="{ data }">
              <span class="odr-tree-node" :class="{ 'is-selected': data.id === selectedId }">
                <ss:HIcon :color="treeIconColor(data.type)" :size="15">
                  <FolderOpened v-if="data.type === 'project' && isExpanded(data.id)" />
                  <component v-else :is="treeIcon(data.type)" />
                </ss:HIcon>
                <span class="odr-tree-label" :title="data.name">
                  {{ data.name }}
                </span>
                <!-- 提交时间：完整展示年月日时分秒，时间越近越靠前 -->
                <span
                  v-if="data.submitTime"
                  class="odr-tree-time"
                  :title="`提交时间：${data.submitTime}`"
                >
                  {{ formatSubmitTime(data.submitTime) }}
                </span>
                <!-- 提交人：外层固定列宽保证左对齐，owner 自身宽度随内容 -->
                <span v-if="data.type === 'flow' && data.owner" class="odr-tree-owner-wrap">
                  <span class="odr-tree-owner">{{ data.owner }}</span>
                </span>
                <!-- 审核状态：10 待审核 / 20 已通过 / 30 已驳回 -->
                <span v-if="data.auditState" class="odr-tree-audit">
                  <ss:HTag size="small" :type="AUDIT_TAG[data.auditState] || 'info'">
                    {{ AUDIT_TEXT[data.auditState] || data.auditState }}
                  </ss:HTag>
                </span>
                <!-- 离线开发节点：右侧的「任务属性」入口 -->
                <span
                  v-if="data.type === 'node'"
                  class="odr-tree-prop"
                  title="任务属性"
                  @click.stop="handleOpenProperty(data)"
                >
                  <ss:HIcon :size="15"><Operation /></ss:HIcon>
                </span>
              </span>
            </template>
          </ss:HTreePanel>
        </div>
      </div>
    </template>

    <!-- 右侧：面包屑 + 内容区 -->
    <div class="odr-main">
      <div class="odr-content-header">
        <div v-if="crumbPath.length" class="odr-crumb">
          <template v-for="(item, index) in crumbPath" :key="item.id">
            <span class="odr-crumb-item" :class="{ 'is-current': index === crumbPath.length - 1 }">
              {{ item.name }}
            </span>
            <ss:HIcon v-if="index < crumbPath.length - 1" class="odr-crumb-sep" :size="10">
              <ArrowRight />
            </ss:HIcon>
          </template>
        </div>
        <div v-else class="odr-crumb">
          <span class="odr-crumb-item">数仓目录 / 请选择节点</span>
        </div>

        <!-- <button
          v-if="activeNode"
          class="odr-prop-tag"
          type="button"
          @click="handleOpenProperty"
        >
          <ss:HIcon :size="14"><Operation /></ss:HIcon>
          <span>任务属性</span>
        </button> -->
      </div>

      <div class="odr-content-body">
        <!-- 作业流程：只读 DAG 审核视图 -->
        <FlowReviewPanel
          v-if="activeFlow"
          :key="activeFlow.id"
          :flow="activeFlow"
          :nodes="flowNodes"
          :edges="flowEdges"
          :loading="flowGraphLoading"
          :audit-state="activeFlow.auditState"
          @run="handleRun"
          @approve="handleApprove"
          @reject="handleReject"
          @view-script="handleViewScript"
        />
        <!-- 离线开发节点：代码编辑器（内容取提交快照） -->
        <ReviewEditor
          v-else-if="activeScript"
          :key="activeScript.id"
          v-model="reviewScript"
          :name="activeScript.name"
          :node-type="activeScript.nodeType"
          :audit-state="activeScript.auditState"
          @approve="handleApprove"
          @reject="handleReject"
        />
        <!-- 未选中任何节点 -->
        <div v-else class="odr-empty">
          <ss:HIcon :size="46"><Box /></ss:HIcon>
          <p>请从左侧选择一个作业流程或离线开发节点</p>
        </div>

        <!-- 运行结果：浮在内容区底部，不超出页面，可关闭（与离线开发页位置一致） -->
        <div v-if="runVisible" class="odr-run-panel">
          <div class="odr-run-panel-header">
            <span class="odr-run-title">
              <ss:HIcon color="#409eff" :size="15"><DataLine /></ss:HIcon>
              运行结果
            </span>
            <ss:HText v-if="runFlowName" class="odr-run-flow"> 流程：{{ runFlowName }} </ss:HText>
            <span class="odr-run-close" @click="runVisible = false">
              <ss:HIcon :size="14"><Close /></ss:HIcon>
            </span>
          </div>

          <div class="odr-run-layout">
            <div class="odr-run-list">
              <div
                v-for="node in runNodeList"
                :key="node.id"
                class="odr-run-item"
                :class="{ 'is-active': node.id === activeRunNodeId }"
                @click="activeRunNodeId = node.id"
              >
                <span class="odr-run-item-name">{{ node.label }}</span>
                <ss:HTag
                  v-if="runResults[node.id]"
                  size="small"
                  :type="RUN_STATE_TAG[runResults[node.id].status]"
                >
                  {{ RUN_STATE_TEXT[runResults[node.id].status] }}
                </ss:HTag>
              </div>
              <div v-if="!runNodeList.length" class="odr-run-none"> 该流程没有可运行的节点 </div>
            </div>

            <div class="odr-run-detail">
              <template v-if="activeRunResult">
                <div class="odr-run-summary">
                  <div class="odr-run-cell">
                    <span class="odr-run-cell-label">节点</span>
                    <span class="odr-run-cell-value">{{ activeRunNode?.label ?? '-' }}</span>
                  </div>
                  <div class="odr-run-cell">
                    <span class="odr-run-cell-label">开始时间</span>
                    <span class="odr-run-cell-value">{{ activeRunResult.startTime }}</span>
                  </div>
                  <div class="odr-run-cell">
                    <span class="odr-run-cell-label">耗时</span>
                    <span class="odr-run-cell-value">{{ activeRunResult.duration }}</span>
                  </div>
                  <div class="odr-run-cell">
                    <span class="odr-run-cell-label">处理行数</span>
                    <span class="odr-run-cell-value">
                      {{ activeRunResult.rows.toLocaleString() }}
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
                      :node-name="activeRunNode?.label"
                      :node-id="activeRunNodeId"
                      :write-rows="activeRunResult.rows"
                      :raw-result="activeRunResult.resultData"
                      theme="slate"
                    />
                  </div>

                  <!-- Tab 2: 运行日志 -->
                  <div v-show="activeRunDetailTab === 'log'" class="odr-run-logs">
                    <div
                      v-for="(line, index) in activeRunResult.logs"
                      :key="index"
                      class="odr-run-log"
                    >
                      {{ line }}
                    </div>
                    <div v-if="!activeRunResult.logs.length" class="od-run-result-empty">
                      暂无运行日志
                    </div>
                  </div>
                </div>
              </template>
              <div v-else class="odr-run-empty">暂无运行结果</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 查看脚本：画布节点右键菜单的内容展示（只读，优先提交快照） -->
    <ss:HDialog
      v-model="scriptDialog.visible"
      width="820px"
      :close-on-click-modal="true"
      class="odr-dialog"
    >
      <template #header>
        <span class="odr-script-title">
          <ss:HIcon color="#409eff" :size="18"><Document /></ss:HIcon>
          {{ scriptDialog.name }}
          <ss:HTag v-if="scriptDialog.nodeType" size="small" type="info">
            {{ scriptDialog.nodeType }}
          </ss:HTag>
          <ss:HTag size="small" :type="scriptDialog.source === '提交快照' ? 'success' : 'warning'">
            {{ scriptDialog.source }}
          </ss:HTag>
        </span>
      </template>

      <p v-if="scriptDialog.hint" class="odr-script-hint">
        {{ scriptDialog.hint }}
      </p>
      <div v-if="scriptDialog.content" class="odr-view-script-editor">
        <div class="odr-view-script-gutter" aria-hidden="true">
          <div
            v-for="line in scriptDialogLines"
            :key="line"
            class="odr-view-script-lineno"
          >
            {{ line }}
          </div>
        </div>
        <div class="odr-view-script-code-wrap">
          <pre class="odr-view-script-code"><code
            class="hljs"
            v-html="scriptDialogHighlighted"
          ></code></pre>
        </div>
      </div>
      <div v-else class="odr-script-empty">该节点没有脚本内容</div>

      <template #footer>
        <ss:HButton
          v-if="scriptDialog.content"
          type="primary"
          size="small"
          @click="handleCopyScript(scriptDialog.content)"
        >
          <ss:HIcon><DocumentCopy /></ss:HIcon>
          复制脚本
        </ss:HButton>
        <ss:HButton size="small" @click="scriptDialog.visible = false">关闭</ss:HButton>
      </template>
    </ss:HDialog>

    <!-- 任务属性 -->
    <TaskPropertyDialog ref="propRef" v-model="propVisible" />
  </ss:HViewPort>
</template>

<style scoped>
  .h-offline-review-container {
    padding: 15px;
    box-sizing: border-box;
    height: calc(-119px + 100vh) !important;
    background-color: transparent;
  }

  .h-offline-review-container :deep(.h-panel-body) {
    background-color: transparent;
  }

  .h-offline-review-container :deep(.h-layout-border-center) {
    padding: 0;
  }

  /* 左侧数仓目录 */
  .odr-tree-panel {
    display: flex;
    flex-direction: column;
    height: 100%;
    padding: 10px;
    box-sizing: border-box;
    background-color: #fff;
    border-radius: 4px;
  }

  .odr-search {
    width: 100%;
  }

  .odr-tree-body {
    flex: 1;
    min-height: 0;
    margin-top: 10px;
  }

  .odr-tree-node {
    display: flex;
    align-items: center;
    gap: 6px;
    width: 100%;
    border-radius: 4px;
  }

  /* 选中态：默认选中第一条数据 / 点击后的高亮效果 */
  .odr-tree-node.is-selected {
    background-color: var(--el-color-primary-light-9);
  }

  .odr-tree-node.is-selected .odr-tree-label {
    color: var(--el-color-primary);
    font-weight: 500;
  }

  .odr-tree-label {
    flex: 1;
    overflow: hidden;
    font-size: 13px;
    color: var(--art-gray-900);
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  /* 提交人外层：固定列宽，保证各行的提交人列左对齐 */
  .odr-tree-owner-wrap {
    display: flex;
    flex: 0 0 100px;
    width: 100px;
    box-sizing: border-box;
    justify-content: flex-start;
    overflow: hidden;
  }

  .odr-tree-owner {
    flex: 0 0 auto;
    width: auto;
    max-width: 100%;
    padding: 0 8px;
    overflow: hidden;
    font-size: 12px;
    line-height: 18px;
    color: #909399;
    text-overflow: ellipsis;
    white-space: nowrap;
    background-color: #f3f4f6;
    border: 1px solid #e9eaec;
    border-radius: 10px;
  }

  /* 目录树上的提交时间：完整展示，右列固定宽度并左对齐 */
  .odr-tree-time {
    flex: 0 0 120px;
    width: 120px;
    font-size: 12px;
    color: #a0a3a8;
    text-align: left;
    white-space: nowrap;
  }

  /* 目录树上的审核状态：固定列宽，标签统一从左侧开始 */
  .odr-tree-audit {
    flex: 0 0 64px;
    width: 64px;
    box-sizing: border-box;
    text-align: left;
  }

  /* 目录树上「离线开发节点」右侧的任务属性入口：默认淡显，悬停变主题色 */
  .odr-tree-prop {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    padding: 0 2px;
    color: #909399;
    cursor: pointer;
    transition: color 0.15s;
  }

  .odr-tree-prop:hover {
    color: var(--el-color-primary);
  }

  /* 右侧主体 */
  .odr-main {
    display: flex;
    flex-direction: column;
    height: 100%;
    min-width: 0;
  }

  .odr-content-header {
    display: flex;
    flex: 0 0 48px;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    height: 48px;
    padding: 0 16px;
    background-color: #fff;
    border: 1px solid var(--default-border);
    border-radius: 4px;
  }

  .odr-crumb {
    display: flex;
    align-items: center;
    overflow: hidden;
    font-size: 13px;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .odr-crumb-item {
    color: #909399;
  }

  .odr-crumb-item.is-current {
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .odr-crumb-sep {
    margin: 0 4px;
    color: #c0c4cc;
  }

  .odr-prop-tag {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    gap: 6px;
    padding: 5px 13px;
    font-size: 13px;
    color: var(--el-color-primary);
    cursor: pointer;
    background-color: #eef4ff;
    border: 1px solid #d3e2ff;
    border-radius: 16px;
    transition: all 0.15s;
  }

  .odr-prop-tag:hover {
    background-color: #dfeaff;
    border-color: #b6d0ff;
  }

  .odr-content-body {
    position: relative;
    flex: 1;
    min-height: 0;
    margin-top: 10px;
  }

  /* 未选中节点 */
  .odr-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 10px;
    height: 100%;
    color: #909399;
    background-color: #fff;
    border: 1px solid var(--default-border);
    border-radius: 4px;
  }

  .odr-empty p {
    margin: 0;
    font-size: 13px;
  }

  /* 查看脚本弹窗：标题行 + 来源提醒 + 只读脚本正文 */
  .odr-script-title {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    font-size: 16px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .odr-script-hint {
    margin: 0 0 10px;
    padding: 8px 12px;
    font-size: 12.5px;
    line-height: 1.7;
    color: #b45309;
    background-color: #fffbeb;
    border: 1px solid #fde68a;
    border-radius: 4px;
  }

  /* 查看脚本深色代码区（与 scriptEditor 语法高亮保持一致） */
  .odr-view-script-editor {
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

  .odr-view-script-gutter {
    flex: 0 0 52px;
    padding: 12px 8px 12px 0;
    overflow: hidden;
    color: #5c6370;
    text-align: right;
    background-color: #1a1d24;
    border-right: 1px solid #2c313a;
    user-select: none;
  }

  .odr-view-script-lineno {
    height: 22px;
  }

  .odr-view-script-code-wrap {
    flex: 1;
    min-width: 0;
    overflow: auto;
  }

  .odr-view-script-code {
    margin: 0;
    padding: 12px 16px;
    font-family: inherit;
    font-size: inherit;
    line-height: inherit;
    white-space: pre;
    color: #a6accd;
    tab-size: 4;
  }

  .odr-view-script-code code {
    font-family: inherit;
    font-size: inherit;
  }

  /* 语法高亮主题配色（one-dark-pro） */
  .odr-view-script-editor :deep(.hljs) {
    color: #a6accd;
  }

  .odr-view-script-editor :deep(.hljs-comment),
  .odr-view-script-editor :deep(.hljs-quote) {
    color: #6f747d;
    font-style: italic;
  }

  .odr-view-script-editor :deep(.hljs-keyword),
  .odr-view-script-editor :deep(.hljs-doctag),
  .odr-view-script-editor :deep(.hljs-formula) {
    color: #c792ea;
    font-weight: 500;
  }

  .odr-view-script-editor :deep(.hljs-string),
  .odr-view-script-editor :deep(.hljs-regexp),
  .odr-view-script-editor :deep(.hljs-meta-string) {
    color: #aed07e;
  }

  .odr-view-script-editor :deep(.hljs-number),
  .odr-view-script-editor :deep(.hljs-attr),
  .odr-view-script-editor :deep(.hljs-variable),
  .odr-view-script-editor :deep(.hljs-template-variable) {
    color: #de7e61;
  }

  .odr-view-script-editor :deep(.hljs-title),
  .odr-view-script-editor :deep(.hljs-built_in),
  .odr-view-script-editor :deep(.hljs-class) {
    color: #82aaff;
  }

  .odr-view-script-editor :deep(.hljs-type),
  .odr-view-script-editor :deep(.hljs-name),
  .odr-view-script-editor :deep(.hljs-selector-tag),
  .odr-view-script-editor :deep(.hljs-deletion),
  .odr-view-script-editor :deep(.hljs-subst) {
    color: #f07178;
  }

  .odr-view-script-editor :deep(.hljs-literal) {
    color: #56b6c2;
  }

  .odr-view-script-editor :deep(.hljs-symbol),
  .odr-view-script-editor :deep(.hljs-bullet),
  .odr-view-script-editor :deep(.hljs-link),
  .odr-view-script-editor :deep(.hljs-meta),
  .odr-view-script-editor :deep(.hljs-selector-id) {
    color: #61aeee;
  }

  .odr-view-script-editor :deep(.hljs-section),
  .odr-view-script-editor :deep(.hljs-attribute),
  .odr-view-script-editor :deep(.hljs-selector-class) {
    color: #aed07e;
  }

  .odr-view-script-editor :deep(.hljs-operator) {
    color: #89ddff;
  }

  .odr-view-script-editor :deep(.hljs-strong) {
    font-weight: 700;
  }

  /* 运行结果面板：浮在内容区底部（与离线开发页位置一致），左侧节点列表 + 右侧状态 / 日志 */
  .odr-run-panel {
    position: absolute;
    right: 10px;
    bottom: 10px;
    left: 10px;
    z-index: 6;
    display: flex;
    flex-direction: column;
    max-height: 400px;
    min-height: 300px;
    overflow: hidden;
    background-color: #fff;
    border: 1px solid var(--default-border);
    border-radius: 4px;
    box-shadow: 0 6px 18px rgb(0 0 0 / 12%);
  }

  .odr-run-panel-header {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 8px 12px;
    border-bottom: 1px solid var(--default-border);
  }

  .odr-run-title {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 14px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .odr-run-flow {
    font-size: 12px;
    font-weight: 400;
    color: #909399;
  }

  .odr-run-close {
    display: inline-flex;
    align-items: center;
    padding: 2px;
    margin-left: auto;
    color: #909399;
    cursor: pointer;
  }

  .odr-run-close:hover {
    color: var(--el-color-primary);
  }

  .odr-run-layout {
    display: flex;
    flex: 1;
    gap: 12px;
    min-height: 0;
    padding: 10px 12px;
  }

  .odr-run-list {
    flex: 0 0 240px;
    padding: 6px;
    overflow-y: auto;
    background-color: #f8fafc;
    border: 1px solid var(--default-border);
    border-radius: 4px;
  }

  .odr-run-item {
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

  .odr-run-item:hover {
    background-color: #eef4ff;
  }

  .odr-run-item.is-active {
    background-color: #e6f0ff;
  }

  .odr-run-item-name {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .odr-run-none {
    padding: 18px 8px;
    font-size: 13px;
    color: #909399;
    text-align: center;
  }

  .odr-run-detail {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-width: 0;
    min-height: 0;
  }

  .odr-run-summary {
    display: flex;
    flex-wrap: wrap;
    gap: 24px;
    padding-bottom: 10px;
    margin-bottom: 10px;
    border-bottom: 1px solid var(--default-border);
  }

  .odr-run-cell {
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .odr-run-cell-label {
    font-size: 12px;
    color: #909399;
  }

  .odr-run-cell-value {
    font-size: 13px;
    color: var(--art-gray-900);
  }

  .odr-run-logs {
    flex: 1;
    min-height: 0;
    padding: 10px 12px;
    overflow: auto;
    font-family: Consolas, Monaco, 'Courier New', monospace;
    font-size: 12.5px;
    line-height: 1.7;
    background-color: #0f172a;
    border-radius: 4px;
  }

  .odr-run-log {
    color: #e2e8f0;
    white-space: pre-wrap;
    word-break: break-word;
  }

  /* 详情区 Tab 切换栏（运行日志 / 运行结果） */
  .od-run-detail-tabs {
    display: flex;
    flex: 0 0 30px;
    align-items: center;
    justify-content: space-between;
    height: 30px;
    margin-bottom: 6px;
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

  .od-run-detail-content {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-height: 0;
    overflow: hidden;
  }

  .od-run-result-pane {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-height: 0;
    overflow: hidden;
    background-color: #0f172a;
    border-radius: 4px;
  }

  .od-run-result-empty {
    display: flex;
    flex: 1;
    align-items: center;
    justify-content: center;
    font-size: 13px;
    color: #94a3b8;
    background-color: #0f172a;
    border-radius: 4px;
  }

  .odr-run-empty {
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

  .odr-script-empty {
    padding: 22px 0;
    font-size: 13px;
    color: #909399;
    text-align: center;
    background-color: #f8fafc;
    border: 1px solid var(--default-border);
    border-radius: 4px;
  }

  .h-offline-review-container :deep(.lf-anchor),
  .h-offline-review-container :deep(.lf-node-anchor),
  .h-offline-review-container :deep(.lf-anchor-group) {
    display: none;
  }

  :deep(.popup-main .popup-result:nth-child(2)) {
    display: none;
  }
</style>

<style>
  /* 弹窗内容经过 teleport，scoped 样式无法命中，这里以 .odr-dialog 作命名空间统一约束 */
  .odr-dialog .el-dialog__header {
    padding-bottom: 14px;
    border-bottom: 1px solid var(--default-border);
  }

  .odr-dialog .el-dialog__body {
    max-height: 64vh;
    padding-top: 14px;
    overflow-y: auto;
  }

  .odr-dialog .el-form-item {
    margin-bottom: 16px;
  }

  .odr-dialog .el-form-item:last-child {
    margin-bottom: 4px;
  }
</style>

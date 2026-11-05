<script lang="ts" setup>
import {
  computed,
  nextTick,
  onBeforeUnmount,
  onMounted,
  reactive,
  ref,
  watch,
} from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import LogicFlow, {
  RectNode,
  RectNodeModel,
  BezierEdge,
  BezierEdgeModel,
} from "@logicflow/core";
import * as LogicFlowCore from "@logicflow/core";
import hljs from "highlight.js";
import {
  Search,
  Refresh,
  VideoPlay,
  Document,
  DocumentCopy,
  Grid,
  Connection,
  Clock,
  ArrowRight,
} from "@element-plus/icons-vue";
import BottomPanel from "./bottomPanel.vue";
import {
  queryConnectOptions,
  queryFlowEdges,
  queryFlowRunById,
  queryFlowRunFlows,
  queryFlowRunList,
  queryNodeRunByFlowRun,
  queryTaskByCatalogId,
  rerunDevFlow,
  type DevRunState,
} from "./api";

/* ============================ 类型定义 ============================ */
/** 节点 / 时次运行状态：成功 / 失败 / 运行中 / 等待 */
type RunStatus = "ok" | "fail" | "run" | "pending";
/** 底部面板页签 */
type BottomTab = "log" | "result";

/** 左侧任务树中的执行时次 */
interface RunItem {
  id: string;
  label: string;
  status: RunStatus;
}

/** 左侧任务树中的流程任务 */
interface TaskItem {
  id: string;
  name: string;
  icon: any;
  iconColor: string;
  runs: RunItem[];
  /** 时次是否已按需加载：根层摘要不带时次明细，首次展开该流程才查 */
  runsLoaded: boolean;
  /** 时次总数（根层摘要聚合值，不受懒加载影响） */
  runCount: number;
  /** 最近一次时次：首屏默认选中与轮询状态同步用 */
  latestRunId: string;
  /** 根节点徽标状态：有等待 / 运行中 → run；否则取最近一次时次状态 */
  status: RunStatus;
}

/** 渲染到 HTreePanel 的树节点：task 任务 / run 时次 */
interface TreeItem {
  id: string;
  name: string;
  kind: "task" | "run";
  status?: RunStatus;
  icon?: any;
  iconColor?: string;
  count?: number;
  /** 懒加载树用：false 表示还有子节点，展开时由 load 回调拉取 */
  isLeaf?: boolean;
  children?: TreeItem[];
}

/** 画布节点 */
interface FlowNodeItem {
  id: string;
  name: string;
  /** 节点类型编码：start / end / ods / hive / sparksql / pyspark */
  type: string;
  /** 相对画布左上角的坐标 */
  x: number;
  y: number;
  status: RunStatus;
}

/** 画布连线 */
interface FlowEdgeItem {
  from: string;
  to: string;
}

/** 单个执行时次的流程图 */
interface FlowDef {
  nodes: FlowNodeItem[];
  edges: FlowEdgeItem[];
}

/** 注册到 LogicFlow 的自定义节点属性 */
interface MonitorNodeProps {
  status: RunStatus;
  type: string;
  typeLabel: string;
  selected: boolean;
  [key: string]: unknown;
}

/* ============================ 运行数据（FlowMonitor） ============================ */
/** 左侧任务树：流程 → 时次，由 selectFlowRunList + 目录树（流程名）带出 */
const tasks = ref<TaskItem[]>([]);
/** 各时次的画布定义：切换时次时按逐节点运行结果重建 */
const flows = ref<Record<string, FlowDef>>({});
/** 时次原始行（run_id → bdst_dev_flow_run）：重跑、徽标与流程ID都从它取 */
const runRows = ref<Record<string, any>>({});
/** 节点运行结果原始行（node_id → bdst_dev_node_run）：底部面板的日志 / 结果用 */
const nodeRunRows = ref<Record<string, any>>({});
/** 运行中时次的轮询定时器 */
let runPollTimer: ReturnType<typeof setTimeout> | null = null;
const RUN_POLL_INTERVAL = 2000;

/** run_state（英文枚举）→ 画布状态 */
const RUN_STATE_STATUS: Record<string, RunStatus> = {
  waiting: "pending",
  running: "run",
  success: "ok",
  failed: "fail",
  skipped: "fail",
};
const runStatusOf = (state?: DevRunState | string): RunStatus =>
  RUN_STATE_STATUS[String(state ?? "")] ?? "pending";
/** 时次是否还在跑（决定要不要继续轮询） */
const isRunningState = (state?: string) =>
  ["waiting", "running"].includes(String(state ?? ""));

/** 懒加载中的流程：避免同一流程被重复请求（展开与搜索并发时） */
const loadingFlows = new Set<string>();
/** 流程节点 / 时次节点引用：轮询时原地改状态，避免整树重建（重建会丢掉已展开节点） */
const taskNodeRefs = new Map<string, TreeItem>();
const runNodeRefs = new Map<string, TreeItem>();

/** 根层徽标：有等待 / 运行中的时次 → 运行中；否则取最近一次时次状态 */
const summaryStatusOf = (row: any): RunStatus =>
  Number(row?.running_count ?? 0) > 0 ? "run" : runStatusOf(row?.latest_state);

/** 构建流程节点：reactive 包装，便于轮询时原地更新徽标 */
const buildTaskNode = (task: TaskItem, withChildren: boolean): TreeItem => {
  const node = reactive<TreeItem>({
    id: task.id,
    name: task.name,
    kind: "task",
    icon: task.icon,
    iconColor: task.iconColor,
    count: task.runCount,
    status: task.status,
    isLeaf: false,
  });
  if (withChildren) node.children = task.runs.map((run) => buildRunNode(run));
  taskNodeRefs.set(task.id, node);
  return node;
};

/** 构建时次节点 */
const buildRunNode = (run: RunItem): TreeItem => {
  const node = reactive<TreeItem>({
    id: run.id,
    name: run.label,
    kind: "run",
    status: run.status,
    isLeaf: true,
  });
  runNodeRefs.set(run.id, node);
  return node;
};

/** 当前是否处于搜索态：搜索时一次性给出子节点（配合默认展开）；平时交给懒加载 */
const isSearching = computed(() => !!filterWord.value.trim());

/** 按流程懒加载时次：首次展开才请求，之后走内存 */
const loadFlowRuns = async (task: TaskItem, force = false): Promise<RunItem[]> => {
  if (task.runsLoaded && !force) return task.runs;
  if (loadingFlows.has(task.id)) return task.runs;
  loadingFlows.add(task.id);
  try {
    const rows = await queryFlowRunList({ flow_id: task.id });
    const runs: RunItem[] = [];
    rows.forEach((row) => {
      const runId = String(row?.run_id ?? "");
      if (!runId) return;
      runRows.value[runId] = row;
      runs.push({
        id: runId,
        // 时次标签直接用 run_batch（20260916_0100 形态）
        label: String(row?.run_batch ?? ""),
        status: runStatusOf(row?.run_state),
      });
    });
    task.runs = runs;
    task.runsLoaded = true;
    return runs;
  } catch {
    task.runsLoaded = true;
    return task.runs;
  } finally {
    loadingFlows.delete(task.id);
  }
};

/**
 * 非搜索态的 tree-data 占位。
 * 必须保持同一个数组引用：HTreePanel 深度监听 tree-data，挂载后会把 el-tree 的 data
 * 同步成该数组（内部走 setData，会清空懒加载已生成的根节点）；引用不变就不会触发同步。
 */
const EMPTY_TREE: TreeItem[] = [];

/**
 * 重建搜索态的树数据。
 * 非搜索时 tree-data 留空，根节点交给 HTreePanel 的 load 回调按需构建。
 */
const rebuildTree = () => {
  taskNodeRefs.clear();
  runNodeRefs.clear();
  const word = filterWord.value.trim().toLowerCase();
  if (!word) {
    treeData.value = EMPTY_TREE;
    return;
  }
  treeData.value = tasks.value
    .map((task) => {
      const matchTask = task.name.toLowerCase().includes(word);
      const runs = task.runs.filter(
        (run) => matchTask || run.label.toLowerCase().includes(word),
      );
      return { task, matchTask, runs };
    })
    .filter(({ matchTask, runs }) => matchTask || runs.length)
    .map(({ task, matchTask, runs }) => {
      const node = buildTaskNode(task, false);
      // 流程名命中时展示全部时次，否则只展示命中的时次
      node.children = (matchTask ? task.runs : runs).map((run) =>
        buildRunNode(run),
      );
      return node;
    });
};

/** HTreePanel 懒加载：根层给流程，展开流程时才查该流程的时次 */
const loadTreeChildren = async (
  node: { level?: number; data?: TreeItem },
  resolve: (items: TreeItem[]) => void,
) => {
  if (node?.level === 0) {
    // HTreePanel 挂载后会把 displayData 同步成 tree-data，这次同步会走 el-tree 的
    // setData，把懒加载刚生成的根节点清空（表现就是「暂无数据」）。
    // 连续两拍再 resolve：第一拍避开挂载时的同步调用，第二拍避开它触发的 watch 冲刷。
    await nextTick();
    await nextTick();
    taskNodeRefs.clear();
    resolve(tasks.value.map((task) => buildTaskNode(task, false)));
    return;
  }
  const data = node?.data;
  if (!data || data.kind !== "task") {
    resolve([]);
    return;
  }
  const task = tasks.value.find((item) => item.id === data.id);
  if (!task) {
    resolve([]);
    return;
  }
  resolve((await loadFlowRuns(task)).map((run) => buildRunNode(run)));
};

/** 搜索时才把各流程时次补齐（平时按展开懒加载）；拉一次后复用 */
let searchRunsLoaded = false;
let searchRunsPromise: Promise<void> | null = null;
const fetchAllFlowRuns = async () => {
  try {
    const rows = await queryFlowRunList();
    const groups = new Map<string, RunItem[]>();
    rows.forEach((row) => {
      const runId = String(row?.run_id ?? "");
      if (!runId) return;
      runRows.value[runId] = row;
      const flowId = String(row?.flow_id ?? "");
      const list = groups.get(flowId) ?? [];
      list.push({
        id: runId,
        label: String(row?.run_batch ?? ""),
        status: runStatusOf(row?.run_state),
      });
      groups.set(flowId, list);
    });
    tasks.value.forEach((task) => {
      task.runs = groups.get(task.id) ?? [];
      task.runsLoaded = true;
    });
    searchRunsLoaded = true;
  } catch {
    // 搜索失败时按已加载的时次过滤
  }
};
const ensureSearchRuns = async () => {
  if (searchRunsLoaded) return;
  // 连续输入时复用同一次请求，避免每敲一个字就全量查一遍
  if (!searchRunsPromise) {
    searchRunsPromise = fetchAllFlowRuns().finally(() => {
      searchRunsPromise = null;
    });
  }
  await searchRunsPromise;
};

/** 拉取左树根层：只查「有运行时次的流程」摘要，不再把历史时次全量拉回来 */
const loadRunTree = async () => {
  try {
    const rows = await queryFlowRunFlows();
    const prev = new Map(tasks.value.map((task) => [task.id, task]));
    const next: TaskItem[] = [];
    rows.forEach((row) => {
      const flowId = String(row?.flow_id ?? "");
      if (!flowId) return;
      const latestRunId = String(row?.latest_run_id ?? "");
      // 最近一次时次的详情先补进 runRows，首屏选中它时不用再单独查一次
      if (latestRunId && !runRows.value[latestRunId]) {
        runRows.value[latestRunId] = {
          run_id: latestRunId,
          flow_id: flowId,
          run_batch: String(row?.latest_batch ?? ""),
          run_state: String(row?.latest_state ?? ""),
        };
      }
      const old = prev.get(flowId);
      next.push({
        id: flowId,
        name: String(row?.flow_name ?? flowId),
        icon: Connection,
        iconColor: "#8b5cf6",
        // 已加载过的时次继续保留，根层只更新总数与状态
        runs: old?.runs ?? [],
        runsLoaded: old?.runsLoaded ?? false,
        runCount: Number(row?.run_count ?? 0),
        latestRunId,
        status: summaryStatusOf(row),
      });
    });
    tasks.value = next;
    // 当前时次失效（首次加载 / 流程被删）时回落到第一个流程的最近一次时次
    if (!runRows.value[currentRun.value]) {
      currentRun.value = next.find((task) => task.latestRunId)?.latestRunId ?? "";
    }
    rebuildTree();
    // 懒加载模式下根节点由 load 回调构建，重建树才会重新拉根层
    treeKey.value++;
  } catch {
    tasks.value = [];
    runRows.value = {};
    treeData.value = EMPTY_TREE;
    treeKey.value++;
  }
};

/* ============================ 画布数据（#14） ============================ */
/**
 * 逐节点运行结果 → 画布定义。
 * start / end 不落库（设计文档 Q8），按首尾任务节点的位置补出入口锚点；
 * 连线取流程自身的连线（实例上不存连线），没有入边 / 出边的任务节点分别接到出入口。
 */
const buildFlowDef = (
  nodeRuns: any[],
  edges: any[],
  flowStatus: RunStatus,
): FlowDef => {
  const nodes: FlowNodeItem[] = nodeRuns
    .map((row) => ({
      id: String(row?.node_id ?? ""),
      name: String(row?.node_name ?? ""),
      type: String(row?.node_type ?? ""),
      x: Number(row?.pos_x ?? 0),
      y: Number(row?.pos_y ?? 0),
      status: runStatusOf(row?.run_state),
    }))
    .filter((node) => node.id && node.name);

  const edgeItems: FlowEdgeItem[] = edges
    .map((row) => ({
      from: String(row?.from_node_id ?? ""),
      to: String(row?.to_node_id ?? ""),
    }))
    .filter(
      (edge) =>
        edge.from &&
        edge.to &&
        nodes.some((node) => node.id === edge.from) &&
        nodes.some((node) => node.id === edge.to),
    );

  const xs = nodes.map((node) => node.x);
  const ys = nodes.map((node) => node.y);
  const avgY = ys.length ? ys.reduce((sum, y) => sum + y, 0) / ys.length : 307;

  const hasIn = new Set(edgeItems.map((edge) => edge.to));
  const hasOut = new Set(edgeItems.map((edge) => edge.from));

  // 开始节点：只要流程已有节点开始或执行过，开始阶段即视为已完成(ok)；完全未开始时跟随整时次状态
  const hasStarted = nodes.some(
    (n) => n.status === "ok" || n.status === "run" || n.status === "fail",
  );
  const startStatus: RunStatus = hasStarted ? "ok" : flowStatus;

  // 结束节点：
  // - 流程运行中(flowStatus === 'run')时，只有直接连入结束节点的末级节点正在运行才显示为 'run'；
  //   若末级节点未在跑，根据末级节点状态决定，避免重跑局部节点时结束节点瞬间闪黄；
  // - 流程处于非运行态时直接对齐整流程终态。
  let endStatus: RunStatus = flowStatus;
  if (flowStatus === "run") {
    const tailNodes = nodes.filter((n) => !hasOut.has(n.id));
    if (tailNodes.some((n) => n.status === "run")) {
      endStatus = "run";
    } else if (tailNodes.length > 0 && tailNodes.every((n) => n.status === "ok")) {
      endStatus = "ok";
    } else if (tailNodes.some((n) => n.status === "fail")) {
      endStatus = "fail";
    } else {
      endStatus = "pending";
    }
  }

  const startNode: FlowNodeItem = {
    id: "start",
    name: "开始",
    type: "start",
    x: (xs.length ? Math.min(...xs) : 350) - 240,
    y: avgY,
    status: startStatus,
  };
  const endNode: FlowNodeItem = {
    id: "end",
    name: "结束",
    type: "end",
    x: (xs.length ? Math.max(...xs) : 350) + 240,
    y: avgY,
    status: endStatus,
  };
  nodes.forEach((node) => {
    if (!hasIn.has(node.id)) edgeItems.push({ from: startNode.id, to: node.id });
    if (!hasOut.has(node.id)) edgeItems.push({ from: node.id, to: endNode.id });
  });
  return { nodes: [startNode, ...nodes, endNode], edges: edgeItems };
};

/** 拉取某个时次的画布与底部面板数据 */
const loadRun = async (runId: string) => {
  const row = runRows.value[runId];
  if (!row) return;
  currentRun.value = runId;
  activeNodeId.value = "";
  try {
    const [nodeRuns, edges] = await Promise.all([
      queryNodeRunByFlowRun(runId),
      queryFlowEdges(String(row?.flow_id ?? "")),
    ]);
    const rows: Record<string, any> = {};
    nodeRuns.forEach((item) => {
      rows[String(item?.node_id ?? "")] = item;
    });
    // 底部面板只看当前时次：整体替换，避免上一个时次的行残留
    nodeRunRows.value = rows;
    const flowDef = buildFlowDef(nodeRuns, edges, runStatusOf(row?.run_state));
    flows.value = {
      ...flows.value,
      [runId]: flowDef,
    };
    const taskNodes = flowDef.nodes.filter(
      (n) => n.type !== "start" && n.type !== "end",
    );
    if (!bottomNodeId.value || !taskNodes.some((n) => n.id === bottomNodeId.value)) {
      bottomNodeId.value = taskNodes[0]?.id ?? "";
    }
  } catch {
    flows.value = { ...flows.value, [runId]: { nodes: [], edges: [] } };
    bottomNodeId.value = "";
  }
  renderGraph();
};

/** 节点类型展示文案：与 bdst_dev_task.node_type 的 8 种取值对齐 */
const TYPE_NAME: Record<string, string> = {
  start: "开始",
  end: "结束",
  hive: "Hive",
  sparksql: "SparkSQL",
  pyspark: "PySpark",
  python: "Python",
  hiveddl: "HiveDDL建表",
  sync: "数据同步",
  unstructured: "非结构化同步",
  shell: "Shell",
};

/** 状态描边色 / 填充色 */
const STATUS_STROKE: Record<RunStatus, string> = {
  ok: "#22c55e",
  fail: "#ef4444",
  run: "#f59e0b",
  pending: "#cbd5e1",
};
const STATUS_FILL: Record<RunStatus, string> = {
  ok: "#e9f9f0",
  fail: "#fef2f2",
  run: "#fff7ed",
  pending: "#f3f4f6",
};

/** 画布节点尺寸 */
const NODE_WIDTH = 170;
const NODE_HEIGHT = 56;

/** 未选中节点时的底部提示 */
const RIGHT_CLICK_TIP =
  "右键点击流程图中的节点，选择「查看执行日志」或「查看执行结果」";

/** LogicFlow 的 h 函数：用于自定义节点渲染；缺失时回退到内置节点形状 */
const h: any = (LogicFlowCore as any).h;

/* ============================ 页面状态 ============================ */
/** 左侧树搜索关键字 */
const filterWord = ref("");
/** 当前查看的执行时次（run_id）：加载时次列表后落到第一个时次 */
const currentRun = ref("");
/** 画布中选中的节点 */
const activeNodeId = ref("");
/** 底部面板状态 */
const bottomTab = ref<BottomTab>("log");
const bottomCollapsed = ref(false);
const bottomNodeId = ref("");
const bottomHint = ref(RIGHT_CLICK_TIP);
/** 是否已手动打开过底部面板（未打开时标题固定为「执行详情」） */
const bottomOpened = ref(false);
/** 节点右键菜单状态（fixed 定位，使用鼠标视口坐标） */
const contextMenu = reactive({ visible: false, x: 0, y: 0, nodeId: "" });

/* ============================ 计算属性 ============================ */
const currentFlow = computed(() => flows.value[currentRun.value]);
/** 当前时次所属流程：时次明细按需加载，所以从 runRows 取 flow_id，而不是遍历各流程的 runs */
const currentTask = computed(() => {
  const flowId = String(runRows.value[currentRun.value]?.flow_id ?? "");
  return tasks.value.find((task) => task.id === flowId) ?? null;
});
const currentRunItem = computed<RunItem | null>(() => {
  const row = runRows.value[currentRun.value];
  if (!row) return null;
  const loaded = currentTask.value?.runs.find((run) => run.id === currentRun.value);
  if (loaded) return loaded;
  // 时次列表还没展开加载时，用已拿到的运行行兜底
  return {
    id: currentRun.value,
    label: String(row?.run_batch ?? ""),
    status: runStatusOf(row?.run_state),
  };
});
/** 画布标题：流程名 · 时次 执行流程 */
const flowTitle = computed(() =>
  currentTask.value
    ? `${currentTask.value.name} · ${currentRunItem.value?.label} 执行流程`
    : "",
);

const nodeById = (id: string) =>
  currentFlow.value?.nodes.find((node) => node.id === id);

/** 可运行的任务节点列表（画布上的任务节点，排除 start / end） */
const runNodeList = computed(() =>
  (currentFlow.value?.nodes ?? []).filter(
    (node) => node.type !== "start" && node.type !== "end",
  ),
);

/** 各状态节点数量 */
const counts = computed(() => {
  const result: Record<RunStatus, number> = { ok: 0, fail: 0, run: 0, pending: 0 };
  currentFlow.value?.nodes.forEach((node) => {
    result[node.status] += 1;
  });
  return result;
});

/** 头部运行状态徽标 */
const runStatusBadge = computed(() => {
  const nodes = currentFlow.value?.nodes ?? [];
  const fail = nodes.filter((node) => node.status === "fail").length;
  const run = nodes.filter((node) => node.status === "run").length;
  const pending = nodes.filter((node) => node.status === "pending").length;
  if (fail) return { tone: "fail", text: "存在失败" };
  if (run) return { tone: "run", text: "运行中" };
  if (nodes.length && pending === nodes.length) return { tone: "pending", text: "等待" };
  return { tone: "ok", text: "成功" };
});
/** 徽标样式类：等待态复用运行中（橙色）样式 */
const badgeClass = computed(() =>
  runStatusBadge.value.tone === "pending" ? "run" : runStatusBadge.value.tone,
);
const badgeDotColor = computed(() =>
  runStatusBadge.value.tone === "ok"
    ? "#22c55e"
    : runStatusBadge.value.tone === "fail"
      ? "#ef4444"
      : "#f59e0b",
);

/**
 * 左侧树数据：
 * - 平时留空，交给 HTreePanel 懒加载（根节点由 load 回调构建）；
 * - 搜索时一次性给出完整分支，配合默认展开显示命中结果。
 */
const treeData = ref<TreeItem[]>([]);

/** 目录树 key，用于搜索关键词变化时强制重建树以生效展开状态 */
const treeKey = ref(0);
watch(filterWord, async () => {
  // 搜索要按全量时次过滤；平时不预取，展开哪个流程才拉哪个流程
  if (isSearching.value) await ensureSearchRuns();
  rebuildTree();
  treeKey.value++;
});

/**
 * 展开节点：默认不展开；仅在搜索过滤时自动展开命中的分支。
 * 注意：不能再用 current-node-key 绑定时次（子节点），
 * Element Plus 设置当前节点时会自动展开其父节点，导致默认展开。
 */
const expandedKeys = computed(() => {
  const word = filterWord.value.trim();
  if (!word) return [];
  return treeData.value
    .filter((item) => item.children?.length)
    .map((item) => item.id);
});

/* ============================ 交互：左侧树 ============================ */
/** 点击树节点：仅时次节点打开对应流程图 */
const handleTreeNodeClick = ({ data }: { data: TreeItem }) => {
  if (data.kind === "run") loadRun(data.id);
};



/* ============================ 画布：LogicFlow 节点 / 连线模型 ============================ */
/** 自定义节点 Model：按状态着色、固定尺寸、左右锚点 */
class MonitorNodeModel extends RectNodeModel<MonitorNodeProps> {
  setAttributes() {
    super.setAttributes();
    // 节点宽高必须与 MonitorNodeView 绘制用的 NODE_WIDTH / NODE_HEIGHT 一致：
    // 锚点（连线端点）是按 model 的 width / height 算的，只设 min / max 时 model 还是默认尺寸，
    // 锚点就会落在实际矩形的内部，看起来像「连线从节点里面出发 / 指到节点里面」。
    this.width = NODE_WIDTH;
    this.height = NODE_HEIGHT;
    this.radius = 8;
    this.minWidth = NODE_WIDTH;
    this.maxWidth = NODE_WIDTH;
    this.minHeight = NODE_HEIGHT;
    this.maxHeight = NODE_HEIGHT;
    this.textHeight = 34;
  }

  getNodeStyle() {
    const style = super.getNodeStyle() as any;
    const status = (this.properties?.status ?? "pending") as RunStatus;
    const selected = !!this.properties?.selected;
    style.radius = 8;
    style.fill = STATUS_FILL[status];
    style.stroke = selected ? "#2563eb" : STATUS_STROKE[status];
    style.strokeWidth = selected ? 2.4 : 1.8;
    return style;
  }

  getTextStyle() {
    const style = super.getTextStyle() as any;
    style.fontSize = 12;
    style.color = "#1f2937";
    style.overflowMode = "autoWrap";
    style.textWidth = NODE_WIDTH - 28;
    style.lineHeight = 1.3;
    return style;
  }

  getDefaultAnchor() {
    const anchors = super.getDefaultAnchor();
    // 仅保留左右锚点：开始节点只有右侧出口，结束节点只有左侧入口
    const left = anchors[3];
    const right = anchors[1];
    if (this.properties?.type === "start") return [right];
    if (this.properties?.type === "end") return [left];
    return [left, right];
  }
}

/**
 * 自定义节点 View：在矩形上叠加状态圆点 + 类型标签。
 * 注意：节点名称由 LogicFlow 内置文本渲染（在 getShape 之外），
 * 此处不可再绘制名称，否则会出现文字重复重叠。
 */
class MonitorNodeView extends RectNode {
  getShape() {
    // h 不可用时回退到内置矩形 + 文本渲染
    if (typeof h !== "function") return super.getShape();
    const model = (this as any).props.model;
    const { x, y } = model;
    const style = model.getNodeStyle();
    const status = (model.properties?.status ?? "pending") as RunStatus;
    return h("g", {}, [
      h("rect", {
        ...style,
        x: x - NODE_WIDTH / 2,
        y: y - NODE_HEIGHT / 2,
        width: NODE_WIDTH,
        height: NODE_HEIGHT,
        rx: 8,
        ry: 8,
      }),
      h("circle", {
        cx: x + NODE_WIDTH / 2 - 10,
        cy: y - NODE_HEIGHT / 2 + 12,
        r: 5,
        fill: STATUS_STROKE[status],
        stroke: "#fff",
        strokeWidth: 1.5,
      }),
    ]);
  }
}
// 置为 false 以便 LogicFlow 自动包裹 mobx observer，从而响应属性变化
MonitorNodeView.isObserved = false;

/** 自定义连线 Model：运行中节点相连的连线用橙色虚线 */
class MonitorEdgeModel extends BezierEdgeModel {
  getEdgeStyle() {
    const style = super.getEdgeStyle() as any;
    style.fill = "none";
    style.stroke = "#b9c2cf";
    style.strokeWidth = 1.8;
    if ((this.properties as any)?.running) {
      style.stroke = "#f59e0b";
      style.strokeDasharray = "6 3";
    }
    return style;
  }

  /** 连线箭头：显式绘制实心箭头并加深、放大，明确节点流转方向（缩放展示时也能看清） */
  getArrowStyle() {
    const style = super.getArrowStyle();
    const arrowColor = (this.properties as any)?.running ? "#d97706" : "#94a3b8";
    style.fill = arrowColor;
    style.stroke = arrowColor;
    style.startArrowType = "none";
    style.endArrowType = "solid";
    style.offset = 14;
    style.verticalLength = 7;
    return style;
  }
}

/** 自定义连线 View：复用内置贝塞尔渲染 */
class MonitorEdgeView extends BezierEdge {}
MonitorEdgeView.isObserved = false;

/* ============================ 画布：渲染与同步 ============================ */
const dagCanvasRef = ref<HTMLDivElement>();
let lf: LogicFlow | null = null;
let resizeObserver: ResizeObserver | null = null;

/** 连线 ID：由两端节点 ID 拼成，便于按状态更新 */
const edgeKey = (from: string, to: string) => `${from}__${to}`;

/** 连线是否处于运行中（两端任一节点运行中即高亮） */
const isEdgeRunning = (edge: FlowEdgeItem) => {
  const from = nodeById(edge.from);
  const to = nodeById(edge.to);
  return from?.status === "run" || to?.status === "run";
};

/** FlowNodeItem → LogicFlow 节点配置（画布坐标为节点中心） */
const toNodeConfig = (node: FlowNodeItem) => ({
  id: node.id,
  type: "monitor-node",
  // 画布坐标即节点中心（与离线开发页共用 bdst_dev_catalog.pos_x / pos_y）
  x: node.x,
  y: node.y,
  text: node.name,
  properties: {
    status: node.status,
    type: node.type,
    typeLabel: TYPE_NAME[node.type] ?? node.type,
    selected: node.id === activeNodeId.value,
  } as MonitorNodeProps,
});

/**
 * 连线锚点：默认「右侧出口 → 左侧入口」；目标节点在左侧时反向。
 *
 * <p>不指定锚点时 LogicFlow 按「离目标最近」自动挑锚点，两节点上下对齐时左右锚点距离相同，
 * 会挑到数组里靠前的左侧锚点，导致连线出入方向与离线开发画布上保存时不一致。
 */
const edgeAnchorIds = (from: string, to: string, nodes: FlowNodeItem[]) => {
  const fromNode = nodes.find((item) => item.id === from);
  const toNode = nodes.find((item) => item.id === to);
  // 开始节点只有右侧出口、结束节点只有左侧入口：固定使用各自唯一的锚点
  const fixedForward = fromNode?.type === "start" || toNode?.type === "end";
  const backward = !fixedForward && !!fromNode && !!toNode && toNode.x < fromNode.x;
  return backward
    ? { sourceAnchorId: `${from}_3`, targetAnchorId: `${to}_1` }
    : { sourceAnchorId: `${from}_1`, targetAnchorId: `${to}_3` };
};

const renderGraph = () => {
  if (!lf) return;
  const flow = currentFlow.value;
  if (!flow) return;
  lf.clearData();
  lf.render({
    nodes: flow.nodes.map(toNodeConfig),
    edges: flow.edges.map((edge) => ({
      id: edgeKey(edge.from, edge.to),
      type: "monitor-edge",
      sourceNodeId: edge.from,
      targetNodeId: edge.to,
      ...edgeAnchorIds(edge.from, edge.to, flow.nodes),
      properties: { running: isEdgeRunning(edge) },
    })),
  });
  requestAnimationFrame(() => lf?.fitView(20, 20));
};

/** 初始化画布并绑定节点交互 */
const initFlow = () => {
  if (!dagCanvasRef.value) return;
  lf = new LogicFlow({
    container: dagCanvasRef.value,
    grid: {
      size: 18,
      visible: true,
      type: "dot",
      config: { color: "#e9edf4", thickness: 1 },
    },
    edgeType: "monitor-edge",
    textEdit: false,
    adjustEdge: false,
    allowRotate: false,
    allowResize: false,
    history: false,
    nodeMovable: false,
    edgeMovable: false,
    // 只读展示：隐藏节点锚点，避免鼠标悬停时出现可连线的小圆点
    hideAnchors: true,
    style: {
      baseEdge: { stroke: "#b9c2cf", strokeWidth: 1.8 },
      bezier: { stroke: "#b9c2cf", strokeWidth: 1.8 },
    },
  });
  lf.register({
    type: "monitor-node",
    view: MonitorNodeView,
    model: MonitorNodeModel,
  });
  lf.register({
    type: "monitor-edge",
    view: MonitorEdgeView,
    model: MonitorEdgeModel,
  });
  renderGraph();
  lf.on("node:click", ({ data }) => {
    closeContextMenu();
    if (activeNodeId.value === data.id) {
      setSelectedNode("");
    } else {
      setSelectedNode(data.id);
      if (data.id !== "start" && data.id !== "end") {
        bottomNodeId.value = data.id;
      }
    }
  });
  lf.on("node:dbclick", ({ data }) => {
    if (data.id === "start" || data.id === "end") return;
    setSelectedNode(data.id);
    bottomNodeId.value = data.id;
    openBottom("log", data.id);
  });
  lf.on("node:contextmenu", ({ data, e }) => {
    setSelectedNode(data.id);
    if (data.id !== "start" && data.id !== "end") {
      bottomNodeId.value = data.id;
    }
    openContextMenu(data.id, e.clientX, e.clientY);
  });
  lf.on("blank:click", () => {
    closeContextMenu();
    setSelectedNode("");
  });
  lf.on("blank:contextmenu", () => closeContextMenu());
};

/** 选中节点：同步画布高亮 */
const setSelectedNode = (nodeId: string) => {
  if (activeNodeId.value === nodeId) return;
  const prev = activeNodeId.value;
  activeNodeId.value = nodeId;
  if (prev) lf?.setProperties(prev, { selected: false });
  if (nodeId) lf?.setProperties(nodeId, { selected: true });
};

/* ============================ 右键菜单 ============================ */
const canViewScript = computed(() => {
  const id = contextMenu.nodeId;
  return !!id && id !== "start" && id !== "end";
});

/** 是否为可单独重跑的节点（非开始/结束任务节点） */
const canRerunSingle = computed(() => {
  const id = contextMenu.nodeId;
  return !!id && id !== "start" && id !== "end";
});

/** 当前右键选中的节点或整时次是否正在运行中 */
const isTargetRunning = computed(() => {
  const flowRunState = runRows.value[currentRun.value]?.run_state;
  if (isRunningState(flowRunState)) return true;
  const nodeState = nodeRunRows.value[contextMenu.nodeId]?.run_state;
  return isRunningState(nodeState);
});

/** 节点脚本查看弹窗状态 */
const viewScriptDialog = ref({
  visible: false,
  name: "",
  nodeType: "",
  content: "",
  loading: false,
});

/** 脚本内容缓存：避免重复请求 */
const scriptContents = ref<Record<string, string>>({});

const escapeHtml = (value: string) =>
  value.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");

const NODE_TYPE_HLJS_LANG: Record<string, string> = {
  hive: "sql",
  sparksql: "sql",
  hiveddl: "sql",
  hive_ddl: "sql",
  pyspark: "python",
  python: "python",
  shell: "bash",
  sync: "json",
  unstructured: "json",
  unstructured_sync: "json",
};

const highlightScriptCode = (code: string, nodeType?: string) => {
  if (!code) return "";
  const lang = NODE_TYPE_HLJS_LANG[String(nodeType ?? "").toLowerCase()] ?? "";
  try {
    if (lang && hljs.getLanguage(lang)) {
      return hljs.highlight(code, { language: lang, ignoreIllegals: true }).value;
    }
    return hljs.highlightAuto(code).value;
  } catch {
    return escapeHtml(code);
  }
};

const viewScriptHighlighted = computed(() => {
  return highlightScriptCode(viewScriptDialog.value.content, viewScriptDialog.value.nodeType);
});

const viewScriptLines = computed(() => {
  const lines = (viewScriptDialog.value.content || "").split("\n").length;
  return lines > 0 ? lines : 1;
});

/** 写入方式文案：与离线开发「数据同步配置」弹窗的选项文案一致 */
const SYNC_WRITE_MODE_LABELS: Record<string, string> = {
  append: "追加（append）",
  overwrite: "覆盖（overwrite，先清空目标表）",
};

const syncWriteModeLabel = (mode: string) => SYNC_WRITE_MODE_LABELS[mode] ?? mode;

/** 数据同步节点的结构化配置：字段口径与离线开发「数据同步配置」弹窗一一对应 */
interface SyncSpecPreview {
  sourceConnectId: string;
  sourceTable: string;
  sourceWhere: string;
  targetConnectId: string;
  targetTable: string;
  writeMode: string;
  concurrency: string;
  mappings: Array<{ source: string; target: string }>;
}

const readText = (value: any) => String(value ?? "").trim();

/**
 * 解析数据同步节点的内容（`bdst_dev_task.code_content` 里的 JSON 规格）。
 *
 * <p>同步节点不写脚本，内容是「源库 → 目标库 + 字段映射」的规格；监控页「查看脚本」
 * 按离线开发弹窗的配置项展示它，不再直接抛 JSON 原文。非同步节点（SQL / PySpark / Shell）
 * 或规格不完整时返回 null，弹窗按脚本正文展示。
 */
const parseSyncSpec = (content: string): SyncSpecPreview | null => {
  const text = readText(content);
  if (!text.startsWith("{")) return null;
  let spec: any = null;
  try {
    spec = JSON.parse(text);
  } catch {
    return null;
  }
  const source = spec?.source;
  const target = spec?.target;
  if (!source || !target) return null;
  const sourceTable = readText(source.table);
  const targetTable = readText(target.table);
  if (!sourceTable || !targetTable) return null;

  const rawRows: any[] = Array.isArray(spec.columnMapping)
    ? spec.columnMapping
    : Array.isArray(source.columns)
      ? source.columns.map((col: any, index: number) => ({
          source: col,
          target: Array.isArray(target.columns) ? target.columns[index] ?? col : col,
        }))
      : [];
  const mappings = rawRows
    .map((row) => ({ source: readText(row?.source), target: readText(row?.target) }))
    .filter((row) => row.source);

  return {
    sourceConnectId: readText(source.connect_id ?? source.connectId),
    sourceTable,
    sourceWhere: readText(source.where ?? source.sourceWhere),
    targetConnectId: readText(target.connect_id ?? target.connectId),
    targetTable,
    writeMode: readText(target.writeMode ?? target.write_mode) || "append",
    concurrency: readText(spec.concurrency) || "1",
    mappings,
  };
};

/** 当前查看节点的同步配置：有值时「查看脚本」按配置项展示，不走代码高亮 */
const viewScriptSyncSpec = computed(() => parseSyncSpec(viewScriptDialog.value.content));

/** 数据连接 connect_id → 连接名称：同步配置里的源库 / 目标库按名称展示 */
const connectNames = ref<Record<string, string>>({});
const connectNamesLoaded = ref(false);

/** 加载数据连接名称（只拉一次，失败下次打开重试）：取不到名称的连接由页面回落显示 connect_id */
const ensureConnectNames = async () => {
  if (connectNamesLoaded.value) return;
  connectNamesLoaded.value = true;
  try {
    const options = await queryConnectOptions();
    connectNames.value = Object.fromEntries(options.map((item) => [item.value, item.label]));
  } catch {
    connectNamesLoaded.value = false;
  }
};

/** 连接展示文案：优先连接名称，没有名称时退回 connect_id */
const connectDisplayName = (connectId: string) => connectNames.value[connectId] || "—";

// 打开同步节点的配置视图时补连接名称：名称到位后由 connectNames 驱动刷新
watch(viewScriptSyncSpec, (spec) => {
  if (spec) ensureConnectNames();
});

/** 复制脚本内容到剪贴板 */
const handleCopyScript = async () => {
  if (!viewScriptDialog.value.content) return;
  try {
    if (navigator?.clipboard?.writeText) {
      await navigator.clipboard.writeText(viewScriptDialog.value.content);
          ElMessage.success("内容已复制到剪贴板");
    } else {
      const textarea = document.createElement("textarea");
      textarea.value = viewScriptDialog.value.content;
      document.body.appendChild(textarea);
      textarea.select();
      document.execCommand("copy");
      document.body.removeChild(textarea);
      ElMessage.success("内容已复制到剪贴板");
    }
  } catch {
    ElMessage.error("复制失败，请手动选中文本复制");
  }
};

/** 菜单：查看脚本（只读弹窗，支持查看节点脚本） */
const handleMenuViewScript = async () => {
  const nodeId = contextMenu.nodeId;
  closeContextMenu();
  if (!nodeId || nodeId === "start" || nodeId === "end") return;
  setSelectedNode(nodeId);
  const node = nodeById(nodeId);
  const name = node?.name ?? nodeId;
  const nodeType = node?.type ?? "";

  viewScriptDialog.value = {
    visible: true,
    name,
    nodeType,
    content: scriptContents.value[nodeId] ?? "",
    loading: false,
  };

  if (!(nodeId in scriptContents.value)) {
    viewScriptDialog.value.loading = true;
    try {
      const task = await queryTaskByCatalogId(nodeId);
      const code = String(task?.code_content ?? "");
      scriptContents.value[nodeId] = code;
      viewScriptDialog.value.content = code;
    } catch {
      viewScriptDialog.value.content = "";
    } finally {
      viewScriptDialog.value.loading = false;
    }
  }
};

const closeContextMenu = () => {
  if (contextMenu.visible) contextMenu.visible = false;
};

const openContextMenu = (nodeId: string, clientX: number, clientY: number) => {
  contextMenu.nodeId = nodeId;
  contextMenu.x = clientX;
  contextMenu.y = clientY;
  contextMenu.visible = true;
};

const handleMenuLog = () => {
  const nodeId = contextMenu.nodeId;
  closeContextMenu();
  setSelectedNode(nodeId);
  bottomNodeId.value = nodeId;
  openBottom("log", nodeId);
};

const handleMenuResult = () => {
  const nodeId = contextMenu.nodeId;
  closeContextMenu();
  setSelectedNode(nodeId);
  bottomNodeId.value = nodeId;
  openBottom("result", nodeId);
};

/* ============================ 底部执行详情 ============================ */
/** 底部面板标题 */
const bottomTitle = computed(() => "执行详情");

/** 处理底部面板选中节点事件：同步高亮画布 */
const handleBottomSelectNode = (nodeId: string) => {
  bottomNodeId.value = nodeId;
  setSelectedNode(nodeId);
};

/** 打开底部面板：未指定节点时回退到画布选中节点或第一个任务节点 */
const openBottom = (tab: BottomTab, nodeId?: string) => {
  bottomTab.value = tab;
  bottomCollapsed.value = false;
  bottomOpened.value = true;
  const target = nodeId ?? activeNodeId.value;
  if (target && target !== "start" && target !== "end" && nodeById(target)) {
    bottomNodeId.value = target;
    return;
  }
  if (!bottomNodeId.value && runNodeList.value.length) {
    bottomNodeId.value = runNodeList.value[0].id;
  }
};

/** 底部页签切换 */
const handleSelectBottomTab = (tab: BottomTab) => openBottom(tab);

/* ============================ 头部操作 ============================ */
const stopRunPolling = () => {
  if (runPollTimer) clearTimeout(runPollTimer);
  runPollTimer = null;
};

/** 时次还在跑就继续轮询（2s 一次），跑完自动刷新左树状态 */
const syncPolling = (runId: string) => {
  stopRunPolling();
  if (!runId || !isRunningState(runRows.value[runId]?.run_state)) return;
  runPollTimer = setTimeout(() => void pollRun(runId), RUN_POLL_INTERVAL);
};

/**
 * 只刷新当前时次行和对应的树节点。
 * 原来每 2s 调 loadRunTree() 会把全量时次重查一遍，现在按需懒加载后不再这么做。
 */
const refreshRunRow = async (runId: string): Promise<any | null> => {
  const row = await queryFlowRunById(runId);
  if (!row) return null;
  runRows.value = { ...runRows.value, [runId]: row };
  const status = runStatusOf(row.run_state);
  const flowId = String(row.flow_id ?? "");
  const task = tasks.value.find((item) => item.id === flowId);
  if (task) {
    const run = task.runs.find((item) => item.id === runId);
    if (run) run.status = status;
    // 轮询的时次是最新一次（或又跑起来了）时，同步流程节点徽标
    if (task.latestRunId === runId || status === "run") task.status = status;
    const node = taskNodeRefs.get(flowId);
    if (node) node.status = task.status;
  }
  const runNode = runNodeRefs.get(runId);
  if (runNode) runNode.status = status;
  return row;
};

const pollRun = async (runId: string) => {
  runPollTimer = null;
  await refreshRunRow(runId);
  await loadRun(runId);
  if (currentRun.value !== runId) return;
  const busy =
    isRunningState(runRows.value[runId]?.run_state) ||
    Object.values(nodeRunRows.value).some((row: any) =>
      isRunningState(row?.run_state),
    );
  if (busy) {
    runPollTimer = setTimeout(() => void pollRun(runId), RUN_POLL_INTERVAL);
    return;
  }
  await refreshRunRow(runId);
  await loadRun(runId);
  ElMessage.success("本次执行已结束，画布状态已刷新");
};

/** 刷新：重载当前流程的时次与该时次画布 */
const handleRefresh = async () => {
  if (!currentRun.value) return;
  const flowId = String(runRows.value[currentRun.value]?.flow_id ?? "");
  const task = tasks.value.find((item) => item.id === flowId);
  await Promise.all([
    refreshRunRow(currentRun.value),
    task ? loadFlowRuns(task, true) : Promise.resolve([]),
  ]);
  await loadRun(currentRun.value);
  // 时次列表可能新增了记录，重建树让懒加载节点重新拉取
  treeKey.value++;
  ElMessage.success("流程图已刷新");
};

/** 画布选中的、可重跑的任务节点（开始 / 结束是保留节点，不参与运行，视为未选中） */
const selectedRunNode = computed(() => {
  if (!activeNodeId.value) return null;
  const node = nodeById(activeNodeId.value);
  if (!node || node.type === "start" || node.type === "end") return null;
  return node;
});

/** 是否处于重跑提交中（防止并发连击） */
const isRerunSubmitting = ref(false);

/**
 * 重跑：同一实例内重跑，随后轮询节点状态。
 *
 * 1. 当未选中某个节点时，重跑整个流程（全部节点）；
 * 2. 当选中某个节点时：
 *    - singleNode = true：单独重跑当前这一个节点（不级联下游，上游若被依赖沿用上次结果）；
 *    - singleNode = false：从这个节点开始一直跑到整个流程结束（下游节点会一并执行）。
 */
const submitRerun = async (nodeId?: string, singleNode = false) => {
  if (isRerunSubmitting.value) return;
  const runId = currentRun.value;
  if (!runId) return;

  const flowRunRow = runRows.value[runId];
  if (isRunningState(flowRunRow?.run_state)) {
    ElMessage.warning(`流程实例正在运行中（时次 ${flowRunRow?.run_batch ?? ""}），无法重跑；请等待执行结束后再重跑，或在监控页先终止`);
    return;
  }

  const node = nodeId ? nodeById(nodeId) : selectedRunNode.value;
  const target = node && node.type !== "start" && node.type !== "end" ? node : null;

  let tip: string;
  if (target) {
    if (singleNode) {
      tip = `已选中节点「${target.name}」，将单独重跑该节点（下游节点不会被级联执行；上游节点若被依赖，默认沿用上次运行结果）。确认继续？`;
    } else {
      tip = `已选中节点「${target.name}」，将从该节点开始重跑至流程结束（下游节点会一并执行；上游节点若被依赖，默认沿用上次运行结果）。确认继续？`;
    }
  } else if (activeNodeId.value) {
    tip = "当前选中的是流程出入口（开始 / 结束），将重跑整个流程（全部节点）。确认继续？";
  } else {
    tip = "当前未选中任何节点，将重跑整个流程（全部节点）。确认继续？";
  }

  try {
    await ElMessageBox.confirm(tip, "重跑确认", {
      type: "warning",
      confirmButtonText: "确定",
      cancelButtonText: "取消",
    });
  } catch {
    return;
  }

  isRerunSubmitting.value = true;
  try {
    const res: any = await rerunDevFlow({
      run_id: runId,
      node_ids: target ? [target.id] : undefined,
      rerun_mode: singleNode ? "SINGLE_NODE" : (target ? "DOWNSTREAM" : "ALL"),
      cascade_downstream: !singleNode,
    });
    ElMessage.success(res?.msg ?? "已提交重跑");
    // 只刷新这一条时次的状态与画布，不整树重查
    await refreshRunRow(runId);
    await loadRun(runId);
    // 重跑后实例回到 waiting，直接排一次轮询等后端刷状态
    stopRunPolling();
    runPollTimer = setTimeout(() => void pollRun(runId), RUN_POLL_INTERVAL);
  } catch {
    // 实例正在运行 / 不存在：提示由 http 层统一给出
  } finally {
    isRerunSubmitting.value = false;
  }
};

/** 工具栏「重跑」：有选中节点就从该节点开始重跑，否则重跑整流程 */
const handleRerun = () => submitRerun();

/** 右键菜单「重跑该节点」：单独重跑当前这一节点（不级联下游） */
const handleMenuRerunSingle = () => {
  const nodeId = contextMenu.nodeId;
  closeContextMenu();
  setSelectedNode(nodeId);
  void submitRerun(nodeId, true);
};

/** 右键菜单「从该节点开始重跑」：选中该节点后按单节点提交重跑并级联下游 */
const handleMenuRerun = () => {
  const nodeId = contextMenu.nodeId;
  closeContextMenu();
  setSelectedNode(nodeId);
  void submitRerun(nodeId, false);
};

onMounted(async () => {
  initFlow();
  // 底部面板折叠 / 窗口缩放时，同步画布尺寸
  if (dagCanvasRef.value) {
    resizeObserver = new ResizeObserver(() => lf?.resize());
    resizeObserver.observe(dagCanvasRef.value);
  }
  // 点击页面其他区域时关闭节点右键菜单
  document.addEventListener("click", closeContextMenu);
  // 先取时次列表，再打开默认时次；时次还在跑就自动轮询
  await loadRunTree();
  if (currentRun.value) {
    await loadRun(currentRun.value);
    syncPolling(currentRun.value);
  }
});

onBeforeUnmount(() => {
  stopRunPolling();
  document.removeEventListener("click", closeContextMenu);
  resizeObserver?.disconnect();
  resizeObserver = null;
  lf?.destroy();
  lf = null;
});
</script>

<template>
  <ss:HViewPort class="pm-viewport" :gap="10" layout="border" :border="false">
    <!-- 左侧：流程任务 / 执行时次树 -->
    <template #west>
      <div :attrs="{ width: 300 }" class="pm-tree-panel">
        <div class="pm-tree-header">
          <ss:HInput
            v-model="filterWord"
            placeholder="搜索任务 / 时次"
            clearable
            class="pm-search"
          >
            <template #prefix>
              <ss:HIcon><Search /></ss:HIcon>
            </template>
          </ss:HInput>
        </div>
        <div class="pm-tree-title">
          <ss:HIcon color="#8b5cf6" :size="15"><Connection /></ss:HIcon>
          <span>流程任务</span>
        </div>
        <div class="pm-tree-body">
          <ss:HTreePanel
            :key="treeKey"
            :tree-data="treeData"
            :tree-props="{ label: 'name', children: 'children', isLeaf: 'isLeaf' }"
            node-key="id"
            :lazy="!isSearching"
            :load="loadTreeChildren"
            :default-expanded-keys="expandedKeys"
            :highlight-current="true"
            :border="false"
            @node-click="handleTreeNodeClick"
          >
            <template #default="{ data }">
              <span
                class="pm-tree-node"
                :class="{ 'is-active': data.id === currentRun }"
              >
                <ss:HIcon
                  v-if="data.kind === 'task'"
                  :color="data.iconColor"
                  :size="14"
                >
                  <component :is="data.icon" />
                </ss:HIcon>
                <ss:HIcon v-else :size="13"><Clock /></ss:HIcon>
                <span class="pm-tree-label">{{ data.name }}</span>
                <span class="pm-tree-stat">
                  <i class="pm-dot" :class="`is-${data.status}`"></i>
                  <template v-if="data.kind === 'task'">{{ data.count }}</template>
                </span>
              </span>
            </template>
          </ss:HTreePanel>
        </div>
      </div>
    </template>

    <!-- 右侧：面包屑 + 流程图 + 底部执行详情 -->
    <div class="pm-main">
      <div class="pm-content-header">
        <div class="pm-crumb">
          <span>{{ currentTask?.name }}</span>
          <ss:HIcon class="pm-crumb-sep" :size="12"><ArrowRight /></ss:HIcon>
          <span>{{ currentRunItem?.label }}</span>
        </div>
        <div class="pm-header-actions">
          <span class="pm-badge" :class="`is-${badgeClass}`">
            <i class="pm-badge-dot" :style="{ background: badgeDotColor }"></i>
            {{ runStatusBadge.text }}
          </span>
          <ss:HButton size="small" @click="handleRefresh">
            <ss:HIcon><Refresh /></ss:HIcon>
            刷新
          </ss:HButton>
          <ss:HButton type="primary" size="small" @click="handleRerun">
            <ss:HIcon><VideoPlay /></ss:HIcon>
            重跑
          </ss:HButton>
        </div>
      </div>

      <div class="pm-content-body">
        <div class="pm-designer">
          <div class="pm-dag-toolbar">
            <span class="pm-dag-title">{{ flowTitle }}</span>
            <div class="pm-legend">
              <span><i class="pm-legend-square is-ok"></i>成功</span>
              <span><i class="pm-legend-square is-fail"></i>失败</span>
              <span><i class="pm-legend-square is-run"></i>运行中</span>
              <span><i class="pm-legend-square is-pending"></i>等待</span>
            </div>
          </div>
          <div ref="dagCanvasRef" class="pm-dag-canvas"></div>
          <div class="pm-statusbar">
            <span class="pm-sb-item">
              <i class="pm-dot is-ok"></i>成功 <b>{{ counts.ok }}</b>
            </span>
            <span class="pm-sb-item">
              <i class="pm-dot is-fail"></i>失败 <b>{{ counts.fail }}</b>
            </span>
            <span class="pm-sb-item">
              <i class="pm-dot is-run"></i>运行中 <b>{{ counts.run }}</b>
            </span>
            <span class="pm-sb-item">
              <i class="pm-dot is-pending"></i>等待 <b>{{ counts.pending }}</b>
            </span>
            <span class="pm-sb-item pm-sb-right">
              已选择 <b>{{ selectedRunNode ? `1 (${selectedRunNode.name})` : '0' }}</b> 个节点
            </span>
          </div>
        </div>
      </div>

      <BottomPanel
        :title="bottomTitle"
        :flow-name="flowTitle"
        :nodes="runNodeList"
        :node-run-rows="nodeRunRows"
        :active-node-id="bottomNodeId"
        :tab="bottomTab"
        :collapsed="bottomCollapsed"
        @select-node="handleBottomSelectNode"
        @select-tab="bottomTab = $event"
        @update:collapsed="bottomCollapsed = $event"
      />
    </div>

    <!-- 节点右键菜单：teleport 到 body，使用视口坐标定位 -->
    <Teleport to="body">
      <div
        v-if="contextMenu.visible"
        class="pm-context-menu"
        :style="{ left: `${contextMenu.x}px`, top: `${contextMenu.y}px` }"
        @contextmenu.prevent
      >
        <div v-if="canViewScript" class="pm-ctx-item" @click="handleMenuViewScript">
          <ss:HIcon :size="14"><Document /></ss:HIcon>
          查看脚本
        </div>
        <div v-if="canViewScript" class="pm-ctx-divider"></div>
        <div
          v-if="canRerunSingle"
          class="pm-ctx-item"
          :class="{ 'is-disabled': isTargetRunning }"
          @click="!isTargetRunning && handleMenuRerunSingle()"
        >
          <ss:HIcon :size="14"><Refresh /></ss:HIcon>
          重跑该节点
        </div>
        <div
          class="pm-ctx-item"
          :class="{ 'is-disabled': isTargetRunning }"
          @click="!isTargetRunning && handleMenuRerun()"
        >
          <ss:HIcon :size="14"><VideoPlay /></ss:HIcon>
          从该节点开始重跑
        </div>
        <div class="pm-ctx-divider"></div>
        <div class="pm-ctx-item" @click="handleMenuLog">
          <ss:HIcon :size="14"><Document /></ss:HIcon>
          查看执行日志
        </div>
        <div class="pm-ctx-item" @click="handleMenuResult">
          <ss:HIcon :size="14"><Grid /></ss:HIcon>
          查看执行结果
        </div>
      </div>
    </Teleport>

    <!-- 查看脚本弹窗（画布节点右键「查看脚本」） -->
    <ss:HDialog
      v-model="viewScriptDialog.visible"
      :title="`查看脚本 - ${viewScriptDialog.name}`"
      width="820px"
      append-to-body
      destroy-on-close
      class="pm-dialog"
    >
      <template #header>
        <span class="pm-view-script-title">
          <ss:HIcon color="#409eff" :size="18"><Document /></ss:HIcon>
          <span>{{ viewScriptDialog.name }}</span>
          <ss:HTag v-if="viewScriptDialog.nodeType" size="small" type="info">
            {{ viewScriptDialog.nodeType }}
          </ss:HTag>
        </span>
      </template>

      <div v-loading="viewScriptDialog.loading" class="pm-view-script-container">
        <!-- 数据同步节点：按离线开发「数据同步配置」弹窗的配置项展示（不再展示 JSON 原文） -->
        <div v-if="viewScriptSyncSpec" class="pm-sync-view">
          <div class="pm-sync-grid">
            <div class="pm-sync-item">
              <span class="pm-sync-label">源库连接</span>
              <span class="pm-sync-value">{{ connectDisplayName(viewScriptSyncSpec.sourceConnectId) }}</span>
            </div>
            <div class="pm-sync-item">
              <span class="pm-sync-label">目标库连接</span>
              <span class="pm-sync-value">{{ connectDisplayName(viewScriptSyncSpec.targetConnectId) }}</span>
            </div>
            <div class="pm-sync-item">
              <span class="pm-sync-label">源表名</span>
              <span class="pm-sync-value">{{ viewScriptSyncSpec.sourceTable }}</span>
            </div>
            <div class="pm-sync-item">
              <span class="pm-sync-label">目标表名</span>
              <span class="pm-sync-value">{{ viewScriptSyncSpec.targetTable }}</span>
            </div>
            <div class="pm-sync-item">
              <span class="pm-sync-label">抽取条件</span>
              <span class="pm-sync-value">{{ viewScriptSyncSpec.sourceWhere || '—' }}</span>
            </div>
            <div class="pm-sync-item">
              <span class="pm-sync-label">写入方式</span>
              <span class="pm-sync-value">{{ syncWriteModeLabel(viewScriptSyncSpec.writeMode) }}</span>
            </div>
            <div class="pm-sync-item">
              <span class="pm-sync-label">并发度</span>
              <span class="pm-sync-value">{{ viewScriptSyncSpec.concurrency }}</span>
            </div>
          </div>
          <div class="pm-sync-map-title">字段映射（源字段 → 目标字段）</div>
          <div class="pm-sync-map">
            <div class="pm-sync-map-head">
              <span>源字段</span>
              <span>目标字段</span>
            </div>
            <div
              v-for="(row, index) in viewScriptSyncSpec.mappings"
              :key="index"
              class="pm-sync-map-row"
            >
              <span>{{ row.source }}</span>
              <span>{{ row.target || row.source }}</span>
            </div>
          </div>
          <div v-if="!viewScriptSyncSpec.mappings.length" class="pm-sync-map-empty">
            未配置字段映射（执行时按源表全部字段顺序对齐）
          </div>
        </div>
        <div v-else-if="viewScriptDialog.content" class="pm-view-script-editor">
          <div class="pm-view-script-gutter" aria-hidden="true">
            <div
              v-for="line in viewScriptLines"
              :key="line"
              class="pm-view-script-lineno"
            >
              {{ line }}
            </div>
          </div>
          <div class="pm-view-script-code-wrap">
            <pre class="pm-view-script-code"><code
              class="hljs"
              v-html="viewScriptHighlighted"
            ></code></pre>
          </div>
        </div>
        <div v-else class="pm-view-script-empty">该节点暂未配置脚本内容</div>
      </div>

      <template #footer>
        <div class="pm-view-script-footer">
          <ss:HButton
            v-if="viewScriptDialog.content"
            type="primary"
            size="small"
            @click="handleCopyScript"
          >
            <ss:HIcon><DocumentCopy /></ss:HIcon>
            {{ viewScriptSyncSpec ? '复制配置' : '复制脚本' }}
          </ss:HButton>
          <ss:HButton size="small" @click="viewScriptDialog.visible = false">关闭</ss:HButton>
        </div>
      </template>
    </ss:HDialog>
  </ss:HViewPort>
</template>

<style scoped>
.pm-viewport {
  height: calc(-119px + 100vh) !important;
  padding: 15px;
  box-sizing: border-box;
  background-color: transparent;
}

.pm-viewport :deep(.h-panel-body) {
  background-color: transparent;
}

.pm-viewport :deep(.h-layout-border-center) {
  padding: 0;
}

/* 左侧任务树 */
.pm-tree-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
  box-sizing: border-box;
  background-color: #fff;
  border-radius: 4px;
}

.pm-tree-header {
  padding: 10px 12px;
  border-bottom: 1px solid var(--default-border);
}

.pm-search {
  width: 100%;
}

.pm-tree-title {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  font-size: 13px;
  font-weight: 600;
  color: var(--art-gray-900);
  border-bottom: 1px solid var(--default-border);
}

.pm-tree-body {
  flex: 1;
  min-height: 0;
  padding: 4px 0 12px;
  overflow: auto;
}

.pm-tree-node {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100%;
  box-sizing: border-box;
  font-size: 13px;
  color: var(--art-gray-900);
}

.pm-tree-node.is-active {
  font-weight: 500;
  color: var(--el-color-primary);
}

.pm-tree-label {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pm-tree-stat {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  margin-left: auto;
  padding: 1px 6px;
  font-size: 11px;
  color: #6b7280;
  background-color: #f3f4f6;
  border-radius: 8px;
}

.pm-dot {
  display: inline-block;
  flex: 0 0 auto;
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.pm-dot.is-ok {
  background-color: #22c55e;
}

.pm-dot.is-fail {
  background-color: #ef4444;
}

.pm-dot.is-run {
  background-color: #f59e0b;
}

.pm-dot.is-pending {
  background-color: #cbd5e1;
}

/* 右侧主体 */
.pm-main {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-width: 0;
}

.pm-content-header {
  display: flex;
  flex: 0 0 48px;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  height: 48px;
  padding: 0 16px;
  box-sizing: border-box;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 4px;
}

.pm-crumb {
  display: flex;
  align-items: center;
  gap: 6px;
  overflow: hidden;
  font-size: 13px;
  color: var(--art-gray-900);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pm-crumb-sep {
  color: #9ca3af;
}

.pm-header-actions {
  display: flex;
  align-items: center;
  /* gap: 8px; */
}

.pm-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-right: 10px;
  padding: 4px 10px;
  font-size: 12px;
  font-weight: 500;
  border-radius: 14px;
}

.pm-badge-dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

.pm-badge.is-ok {
  color: #16a34a;
  background-color: #e9f9f0;
}

.pm-badge.is-fail {
  color: #dc2626;
  background-color: #fef2f2;
}

.pm-badge.is-run {
  color: #d97706;
  background-color: #fff7ed;
}

/* 流程图 */
.pm-content-body {
  display: flex;
  flex: 1;
  min-height: 0;
}

.pm-designer {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  margin: 10px 0;
  overflow: hidden;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 8px;
}

.pm-dag-toolbar {
  display: flex;
  flex: 0 0 46px;
  align-items: center;
  justify-content: space-between;
  height: 46px;
  padding: 0 14px;
  box-sizing: border-box;
  background-color: #fafbfc;
  border-bottom: 1px solid var(--default-border);
}

.pm-dag-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--art-gray-900);
}

.pm-legend {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #6b7280;
}

.pm-legend span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.pm-legend-square {
  display: inline-block;
  width: 9px;
  height: 9px;
}

.pm-legend-square.is-ok {
  background-color: #22c55e;
}

.pm-legend-square.is-fail {
  background-color: #ef4444;
}

.pm-legend-square.is-run {
  background-color: #f59e0b;
}

.pm-legend-square.is-pending {
  background-color: #cbd5e1;
}

.pm-dag-canvas {
  flex: 1;
  width: 100%;
  height: 0;
  background-color: #fdfefe;
}

.pm-statusbar {
  display: flex;
  flex: 0 0 30px;
  align-items: center;
  gap: 18px;
  height: 30px;
  padding: 0 16px;
  box-sizing: border-box;
  font-size: 12px;
  color: #6b7280;
  background-color: #fafbfc;
  border-top: 1px solid var(--default-border);
}

.pm-sb-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.pm-sb-item b {
  color: var(--art-gray-900);
}

.pm-sb-right {
  margin-left: auto;
}

/* 节点右键菜单 */
.pm-context-menu {
  position: fixed;
  z-index: 5000;
  width: 200px;
  padding: 6px;
  font-size: 13px;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 8px;
  box-shadow: 0 10px 30px rgb(15 23 42 / 16%);
}

.pm-ctx-item {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 7px 10px;
  color: var(--art-gray-900);
  cursor: pointer;
  border-radius: 6px;
}

.pm-ctx-item:hover {
  color: #2563eb;
  background-color: #f1f5fd;
}

.pm-ctx-item.is-danger {
  color: #dc2626;
}

.pm-ctx-item.is-danger:hover {
  color: #dc2626;
  background-color: #fef2f2;
}

.pm-ctx-item.is-disabled {
  color: var(--art-gray-400, #94a3b8);
  cursor: not-allowed;
}

.pm-ctx-item.is-disabled:hover {
  color: var(--art-gray-400, #94a3b8);
  background-color: transparent;
}

.pm-ctx-divider {
  height: 1px;
  margin: 4px 2px;
  background-color: var(--default-border);
}

:deep(.lf-graph) {
  width: 100%;
  height: 100%;
}

/* 只读监控页不需要连线锚点，兜底隐藏悬停时出现的锚点圆点 */
:deep(.lf-anchor),
:deep(.lf-node-anchor),
:deep(.lf-anchor-group) {
  display: none;
}

/* LogicFlow 自身样式未引入时，点击节点浏览器会给 SVG 节点加默认 focus 黑框，这里禁用 */
:deep(.lf-node:focus),
:deep(.lf-node-selected) {
  outline: none !important;
  border: none !important;
}

/* 连线同理：点击连线后 LogicFlow 会 focus 到连线所在的 svg 组，浏览器会画出黑色聚焦框；
   连线不需要选中反馈，这里把 focus / 选中态的框一并去掉 */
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
.pm-view-script-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: var(--art-gray-900);
}

.pm-view-script-container {
  min-height: 180px;
}

/* 数据同步节点配置展示：字段与离线开发「数据同步配置」弹窗一致 */
.pm-sync-view {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 56vh;
  overflow: auto;
}

.pm-sync-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 18px;
  padding: 14px 16px;
  background-color: #f8f9fb;
  border: 1px solid #e5e8ef;
  border-radius: 6px;
}

.pm-sync-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
}

.pm-sync-label {
  flex: 0 0 72px;
  color: #6b7280;
}

.pm-sync-value {
  min-width: 0;
  color: var(--art-gray-900);
  font-weight: 500;
  word-break: break-all;
}

.pm-sync-map-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--art-gray-900);
}

.pm-sync-map {
  overflow: hidden;
  border: 1px solid #e5e8ef;
  border-radius: 6px;
}

.pm-sync-map-head,
.pm-sync-map-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  padding: 8px 14px;
  font-size: 13px;
}

.pm-sync-map-head {
  font-weight: 600;
  color: #6b7280;
  background-color: #f8f9fb;
}

.pm-sync-map-row {
  color: var(--art-gray-900);
  border-top: 1px solid #e5e8ef;
}

.pm-sync-map-empty {
  padding: 10px 14px;
  font-size: 13px;
  color: #9ca3af;
}

/* 查看脚本深色代码区（与离线开发模块及 scriptEditor 语法高亮保持一致） */
.pm-view-script-editor {
  display: flex;
  max-height: 56vh;
  min-height: 220px;
  background-color: #1e1e1e;
  border: 1px solid #2c313a;
  border-radius: 6px;
  overflow: hidden;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 13px;
  line-height: 22px;
}

.pm-view-script-gutter {
  flex: 0 0 52px;
  padding: 12px 8px 12px 0;
  overflow: hidden;
  color: #5c6370;
  text-align: right;
  background-color: #1a1d24;
  border-right: 1px solid #2c313a;
  user-select: none;
}

.pm-view-script-lineno {
  height: 22px;
}

.pm-view-script-code-wrap {
  flex: 1;
  min-width: 0;
  overflow: auto;
}

.pm-view-script-code {
  margin: 0;
  padding: 12px 16px;
  font-family: inherit;
  font-size: inherit;
  line-height: inherit;
  white-space: pre;
  color: #a6accd;
  tab-size: 4;
}

.pm-view-script-code code {
  font-family: inherit;
  font-size: inherit;
}

/* 语法高亮主题配色（one-dark-pro） */
.pm-view-script-editor :deep(.hljs) {
  color: #a6accd;
}

.pm-view-script-editor :deep(.hljs-comment),
.pm-view-script-editor :deep(.hljs-quote) {
  color: #6f747d;
  font-style: italic;
}

.pm-view-script-editor :deep(.hljs-keyword),
.pm-view-script-editor :deep(.hljs-doctag),
.pm-view-script-editor :deep(.hljs-formula) {
  color: #c792ea;
  font-weight: 500;
}

.pm-view-script-editor :deep(.hljs-string),
.pm-view-script-editor :deep(.hljs-regexp),
.pm-view-script-editor :deep(.hljs-meta-string) {
  color: #aed07e;
}

.pm-view-script-editor :deep(.hljs-number),
.pm-view-script-editor :deep(.hljs-attr),
.pm-view-script-editor :deep(.hljs-variable),
.pm-view-script-editor :deep(.hljs-template-variable) {
  color: #de7e61;
}

.pm-view-script-editor :deep(.hljs-title),
.pm-view-script-editor :deep(.hljs-built_in),
.pm-view-script-editor :deep(.hljs-class) {
  color: #82aaff;
}

.pm-view-script-editor :deep(.hljs-type),
.pm-view-script-editor :deep(.hljs-name),
.pm-view-script-editor :deep(.hljs-selector-tag),
.pm-view-script-editor :deep(.hljs-deletion),
.pm-view-script-editor :deep(.hljs-subst) {
  color: #f07178;
}

.pm-view-script-editor :deep(.hljs-literal) {
  color: #56b6c2;
}

.pm-view-script-editor :deep(.hljs-symbol),
.pm-view-script-editor :deep(.hljs-bullet),
.pm-view-script-editor :deep(.hljs-link),
.pm-view-script-editor :deep(.hljs-meta),
.pm-view-script-editor :deep(.hljs-selector-id) {
  color: #61aeee;
}

.pm-view-script-editor :deep(.hljs-section),
.pm-view-script-editor :deep(.hljs-attribute),
.pm-view-script-editor :deep(.hljs-selector-class) {
  color: #aed07e;
}

.pm-view-script-editor :deep(.hljs-operator) {
  color: #89ddff;
}

.pm-view-script-editor :deep(.hljs-strong) {
  font-weight: 700;
}

.pm-view-script-empty {
  padding: 32px 0;
  font-size: 13px;
  color: #909399;
  text-align: center;
  background-color: #f8fafc;
  border: 1px solid var(--default-border);
  border-radius: 4px;
}

.pm-view-script-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
}
</style>
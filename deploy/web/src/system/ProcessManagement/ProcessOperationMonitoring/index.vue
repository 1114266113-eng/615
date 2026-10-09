<script lang="ts" setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import LogicFlow, {
  RectNode,
  RectNodeModel,
  BezierEdge,
  BezierEdgeModel,
} from "@logicflow/core";
import * as LogicFlowCore from "@logicflow/core";
import {
  Search,
  Refresh,
  VideoPlay,
  VideoPause,
  Document,
  Grid,
  CircleCloseFilled,
  Connection,
  DataLine,
  Histogram,
  User,
  Clock,
  ArrowRight,
} from "@element-plus/icons-vue";
import BottomPanel from "./bottomPanel.vue";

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

/* ============================ 静态数据 ============================ */
/** 左侧任务树：父节点=流程任务，子节点=执行时次 */
const TASKS: TaskItem[] = [
  {
    id: "task_ao",
    name: "AO数据整合",
    icon: Connection,
    iconColor: "#8b5cf6",
    runs: [
      { id: "20260916_0100", label: "2026-09-16 01:00", status: "fail" },
      { id: "20260915_0100", label: "2026-09-15 01:00", status: "ok" },
      { id: "20260914_0100", label: "2026-09-14 01:00", status: "ok" },
    ],
  },
  {
    id: "task_dwd",
    name: "DWD订单明细清洗",
    icon: DataLine,
    iconColor: "#0ea5e9",
    runs: [
      { id: "20260916_0200", label: "2026-09-16 02:00", status: "run" },
      { id: "20260915_0200", label: "2026-09-15 02:00", status: "ok" },
    ],
  },
  {
    id: "task_adm",
    name: "ADM汇总指标计算",
    icon: Histogram,
    iconColor: "#10b981",
    runs: [
      { id: "20260916_0300", label: "2026-09-16 03:00", status: "ok" },
      { id: "20260915_0300", label: "2026-09-15 03:00", status: "fail" },
    ],
  },
  {
    id: "task_user",
    name: "用户画像宽表",
    icon: User,
    iconColor: "#f59e0b",
    runs: [{ id: "20260916_0400", label: "2026-09-16 04:00", status: "pending" }],
  },
];

/** 各个执行时次的流程图（每次切换时次重新渲染画布） */
const createFlows = (): Record<string, FlowDef> => ({
  "20260916_0100": {
    nodes: [
      { id: "start", name: "开始", type: "start", x: 60, y: 180, status: "ok" },
      { id: "ods", name: "ODS 数据抽取", type: "ods", x: 250, y: 180, status: "ok" },
      { id: "dwd1", name: "DWD 订单明细清洗", type: "hive", x: 480, y: 90, status: "fail" },
      { id: "dwd2", name: "DWD 用户维度加工", type: "sparksql", x: 480, y: 280, status: "ok" },
      { id: "adm", name: "ADM 汇总指标计算", type: "pyspark", x: 720, y: 180, status: "pending" },
      { id: "end", name: "结束", type: "end", x: 900, y: 180, status: "pending" },
    ],
    edges: [
      { from: "start", to: "ods" },
      { from: "ods", to: "dwd1" },
      { from: "ods", to: "dwd2" },
      { from: "dwd1", to: "adm" },
      { from: "dwd2", to: "adm" },
      { from: "adm", to: "end" },
    ],
  },
  "20260915_0100": {
    nodes: [
      { id: "start", name: "开始", type: "start", x: 60, y: 180, status: "ok" },
      { id: "ods", name: "ODS 数据抽取", type: "ods", x: 250, y: 180, status: "ok" },
      { id: "dwd1", name: "DWD 订单明细清洗", type: "hive", x: 480, y: 90, status: "ok" },
      { id: "dwd2", name: "DWD 用户维度加工", type: "sparksql", x: 480, y: 280, status: "ok" },
      { id: "adm", name: "ADM 汇总指标计算", type: "pyspark", x: 720, y: 180, status: "ok" },
      { id: "end", name: "结束", type: "end", x: 900, y: 180, status: "ok" },
    ],
    edges: [
      { from: "start", to: "ods" },
      { from: "ods", to: "dwd1" },
      { from: "ods", to: "dwd2" },
      { from: "dwd1", to: "adm" },
      { from: "dwd2", to: "adm" },
      { from: "adm", to: "end" },
    ],
  },
  "20260914_0100": {
    nodes: [
      { id: "start", name: "开始", type: "start", x: 60, y: 180, status: "ok" },
      { id: "ods", name: "ODS 数据抽取", type: "ods", x: 250, y: 180, status: "ok" },
      { id: "dwd1", name: "DWD 订单明细清洗", type: "hive", x: 480, y: 90, status: "ok" },
      { id: "dwd2", name: "DWD 用户维度加工", type: "sparksql", x: 480, y: 280, status: "ok" },
      { id: "adm", name: "ADM 汇总指标计算", type: "pyspark", x: 720, y: 180, status: "ok" },
      { id: "end", name: "结束", type: "end", x: 900, y: 180, status: "ok" },
    ],
    edges: [
      { from: "start", to: "ods" },
      { from: "ods", to: "dwd1" },
      { from: "ods", to: "dwd2" },
      { from: "dwd1", to: "adm" },
      { from: "dwd2", to: "adm" },
      { from: "adm", to: "end" },
    ],
  },
  "20260916_0200": {
    nodes: [
      { id: "start", name: "开始", type: "start", x: 60, y: 180, status: "ok" },
      { id: "ods", name: "ODS 数据抽取", type: "ods", x: 250, y: 180, status: "ok" },
      { id: "dwd1", name: "DWD 订单明细清洗", type: "hive", x: 480, y: 180, status: "run" },
      { id: "adm", name: "ADM 汇总指标计算", type: "pyspark", x: 720, y: 180, status: "pending" },
      { id: "end", name: "结束", type: "end", x: 900, y: 180, status: "pending" },
    ],
    edges: [
      { from: "start", to: "ods" },
      { from: "ods", to: "dwd1" },
      { from: "dwd1", to: "adm" },
      { from: "adm", to: "end" },
    ],
  },
  "20260915_0200": {
    nodes: [
      { id: "start", name: "开始", type: "start", x: 60, y: 180, status: "ok" },
      { id: "ods", name: "ODS 数据抽取", type: "ods", x: 250, y: 180, status: "ok" },
      { id: "dwd1", name: "DWD 订单明细清洗", type: "hive", x: 480, y: 180, status: "ok" },
      { id: "adm", name: "ADM 汇总指标计算", type: "pyspark", x: 720, y: 180, status: "ok" },
      { id: "end", name: "结束", type: "end", x: 900, y: 180, status: "ok" },
    ],
    edges: [
      { from: "start", to: "ods" },
      { from: "ods", to: "dwd1" },
      { from: "dwd1", to: "adm" },
      { from: "adm", to: "end" },
    ],
  },
  "20260916_0300": {
    nodes: [
      { id: "start", name: "开始", type: "start", x: 60, y: 180, status: "ok" },
      { id: "ods", name: "ODM 数据抽取", type: "ods", x: 250, y: 180, status: "ok" },
      { id: "adm", name: "ADM 汇总指标计算", type: "pyspark", x: 520, y: 180, status: "ok" },
      { id: "end", name: "结束", type: "end", x: 760, y: 180, status: "ok" },
    ],
    edges: [
      { from: "start", to: "ods" },
      { from: "ods", to: "adm" },
      { from: "adm", to: "end" },
    ],
  },
  "20260915_0300": {
    nodes: [
      { id: "start", name: "开始", type: "start", x: 60, y: 180, status: "ok" },
      { id: "ods", name: "ODM 数据抽取", type: "ods", x: 250, y: 180, status: "ok" },
      { id: "adm", name: "ADM 汇总指标计算", type: "pyspark", x: 520, y: 180, status: "fail" },
      { id: "end", name: "结束", type: "end", x: 760, y: 180, status: "pending" },
    ],
    edges: [
      { from: "start", to: "ods" },
      { from: "ods", to: "adm" },
      { from: "adm", to: "end" },
    ],
  },
  "20260916_0400": {
    nodes: [
      { id: "start", name: "开始", type: "start", x: 60, y: 180, status: "pending" },
      { id: "ods", name: "ODS 数据采集", type: "ods", x: 300, y: 180, status: "pending" },
      { id: "end", name: "结束", type: "end", x: 600, y: 180, status: "pending" },
    ],
    edges: [
      { from: "start", to: "ods" },
      { from: "ods", to: "end" },
    ],
  },
});

/** 节点类型展示文案 */
const TYPE_NAME: Record<string, string> = {
  start: "开始",
  end: "结束",
  ods: "ODS",
  hive: "Hive",
  sparksql: "SparkSQL",
  pyspark: "PySpark",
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
/** 当前查看的执行时次 */
const currentRun = ref("20260916_0100");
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

/** 画布数据：切换时次或暂停/激活/终止节点时更新 */
const flows = reactive<Record<string, FlowDef>>(createFlows());

/* ============================ 计算属性 ============================ */
const currentFlow = computed(() => flows[currentRun.value]);
const currentTask = computed(
  () => TASKS.find((task) => task.runs.some((run) => run.id === currentRun.value)) ?? null,
);
const currentRunItem = computed(() => {
  for (const task of TASKS) {
    const run = task.runs.find((item) => item.id === currentRun.value);
    if (run) return run;
  }
  return null;
});
/** 画布标题：任务名 · 时次 执行流程 */
const flowTitle = computed(() =>
  currentTask.value ? `${currentTask.value.name} · ${currentRunItem.value?.label} 执行流程` : "",
);

const nodeById = (id: string) =>
  currentFlow.value?.nodes.find((node) => node.id === id);

const bottomNodeName = computed(() => nodeById(bottomNodeId.value)?.name ?? "");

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

/** 左侧树：按关键字过滤任务名 / 时次标签 */
const treeData = computed<TreeItem[]>(() => {
  const word = filterWord.value.trim().toLowerCase();
  const result: TreeItem[] = [];
  TASKS.forEach((task) => {
    const matchTask = !word || task.name.toLowerCase().includes(word);
    const runs = task.runs.filter(
      (run) => !word || run.label.toLowerCase().includes(word) || matchTask,
    );
    if (word && !runs.length) return;
    const stat: Record<string, number> = {};
    task.runs.forEach((run) => {
      stat[run.status] = (stat[run.status] ?? 0) + 1;
    });
    result.push({
      id: task.id,
      name: task.name,
      kind: "task",
      icon: task.icon,
      iconColor: task.iconColor,
      count: task.runs.length,
      status: stat.fail ? "fail" : stat.run ? "run" : "ok",
      children: runs.map((run) => ({
        id: run.id,
        name: run.label,
        kind: "run" as const,
        status: run.status,
      })),
    });
  });
  return result;
});

/** 默认展开全部任务节点 */
const expandedKeys = computed(() =>
  treeData.value.filter((item) => item.children?.length).map((item) => item.id),
);

/* ============================ 交互：左侧树 ============================ */
/** 点击树节点：仅时次节点打开对应流程图 */
const handleTreeNodeClick = ({ data }: { data: TreeItem }) => {
  if (data.kind === "run") loadRun(data.id);
};

/** 切换执行时次：重置选中节点与底部面板，并重新渲染画布 */
const loadRun = (runId: string) => {
  if (!flows[runId]) return;
  currentRun.value = runId;
  activeNodeId.value = "";
  bottomNodeId.value = "";
  bottomHint.value = RIGHT_CLICK_TIP;
  bottomOpened.value = false;
  renderGraph();
};

/* ============================ 画布：LogicFlow 节点 / 连线模型 ============================ */
/** 自定义节点 Model：按状态着色、固定尺寸、左右锚点 */
class MonitorNodeModel extends RectNodeModel<MonitorNodeProps> {
  setAttributes() {
    super.setAttributes();
    this.radius = 8;
    this.minWidth = NODE_WIDTH;
    this.maxWidth = NODE_WIDTH;
    this.minHeight = NODE_HEIGHT;
    this.maxHeight = NODE_HEIGHT;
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
    style.fontSize = 13;
    style.color = "#1f2937";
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
    const label = (model.properties?.typeLabel as string) ?? "";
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
      h(
        "text",
        {
          x,
          y: y + 16,
          textAnchor: "middle",
          fontSize: 10,
          fill: "#9ca3af",
          fontFamily: "inherit",
        },
        label,
      ),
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
  x: node.x + NODE_WIDTH / 2,
  y: node.y + NODE_HEIGHT / 2,
  text: node.name,
  properties: {
    status: node.status,
    type: node.type,
    typeLabel: TYPE_NAME[node.type] ?? node.type,
    selected: node.id === activeNodeId.value,
  } as MonitorNodeProps,
});

const renderGraph = () => {
  if (!lf) return;
  const flow = currentFlow.value;
  if (!flow) return;
  lf.render({
    nodes: flow.nodes.map(toNodeConfig),
    edges: flow.edges.map((edge) => ({
      id: edgeKey(edge.from, edge.to),
      type: "monitor-edge",
      sourceNodeId: edge.from,
      targetNodeId: edge.to,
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
    setSelectedNode(data.id);
  });
  lf.on("node:dbclick", ({ data }) => {
    setSelectedNode(data.id);
    openBottom("log", data.id);
  });
  lf.on("node:contextmenu", ({ data, e }) => {
    setSelectedNode(data.id);
    openContextMenu(data.id, e.clientX, e.clientY);
  });
  lf.on("blank:click", () => closeContextMenu());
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

/** 更新节点状态：同步画布节点样式与相连连线的运行态 */
const applyNodeStatus = (nodeId: string, status: RunStatus) => {
  const node = nodeById(nodeId);
  if (!node) return;
  node.status = status;
  lf?.setProperties(nodeId, { status });
  currentFlow.value.edges.forEach((edge) => {
    lf?.setProperties(edgeKey(edge.from, edge.to), { running: isEdgeRunning(edge) });
  });
};

/* ============================ 右键菜单 ============================ */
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
  openBottom("log", nodeId);
};

const handleMenuResult = () => {
  const nodeId = contextMenu.nodeId;
  closeContextMenu();
  openBottom("result", nodeId);
};

const handleMenuPause = () => {
  const node = nodeById(contextMenu.nodeId);
  closeContextMenu();
  if (!node) return;
  applyNodeStatus(node.id, "pending");
  ElMessage.success(`已暂停节点「${node.name}」`);
};

const handleMenuResume = () => {
  const node = nodeById(contextMenu.nodeId);
  closeContextMenu();
  if (!node) return;
  applyNodeStatus(node.id, "run");
  ElMessage.success(`已激活节点「${node.name}」`);
};

const handleMenuKill = () => {
  const node = nodeById(contextMenu.nodeId);
  closeContextMenu();
  if (!node) return;
  applyNodeStatus(node.id, "fail");
  ElMessage.success(`已终止节点「${node.name}」`);
};

/* ============================ 底部执行详情 ============================ */
/** 底部面板标题：未打开时为「执行详情」，打开后为「节点名 - 页签」或页签名 */
const bottomTitle = computed(() => {
  if (!bottomOpened.value) return "执行详情";
  const label = bottomTab.value === "result" ? "执行结果" : "执行日志";
  return bottomNodeName.value ? `${bottomNodeName.value} - ${label}` : label;
});

/** 打开底部面板：未指定节点时回退到画布选中节点 */
const openBottom = (tab: BottomTab, nodeId?: string) => {
  bottomTab.value = tab;
  bottomCollapsed.value = false;
  bottomOpened.value = true;
  const target = nodeId ?? activeNodeId.value;
  if (target && nodeById(target)) {
    bottomNodeId.value = target;
    return;
  }
  bottomNodeId.value = "";
  bottomHint.value = "请先选择一个流程节点";
};

/** 底部页签切换 */
const handleSelectBottomTab = (tab: BottomTab) => openBottom(tab);

/* ============================ 头部操作 ============================ */
const handleRefresh = () => {
  renderGraph();
  ElMessage.success("流程图已刷新");
};

const handleRerun = () => {
  ElMessage.success("已触发重跑");
};

onMounted(() => {
  initFlow();
  // 底部面板折叠 / 窗口缩放时，同步画布尺寸
  if (dagCanvasRef.value) {
    resizeObserver = new ResizeObserver(() => lf?.resize());
    resizeObserver.observe(dagCanvasRef.value);
  }
  // 点击页面其他区域时关闭节点右键菜单
  document.addEventListener("click", closeContextMenu);
});

onBeforeUnmount(() => {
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
            :tree-data="treeData"
            :tree-props="{ label: 'name', children: 'children' }"
            node-key="id"
            :default-expanded-keys="expandedKeys"
            :current-node-key="currentRun"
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
              已选择 <b>{{ activeNodeId ? 1 : 0 }}</b> 个节点
            </span>
          </div>
        </div>
      </div>

      <BottomPanel
        :title="bottomTitle"
        :tab="bottomTab"
        :collapsed="bottomCollapsed"
        :node-name="bottomNodeName"
        :hint="bottomHint"
        :run-id="currentRun"
        @select-tab="handleSelectBottomTab"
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
        <div class="pm-ctx-item" @click="handleMenuLog">
          <ss:HIcon :size="14"><Document /></ss:HIcon>
          查看执行日志
        </div>
        <div class="pm-ctx-item" @click="handleMenuResult">
          <ss:HIcon :size="14"><Grid /></ss:HIcon>
          查看执行结果
        </div>
        <div class="pm-ctx-divider"></div>
        <div class="pm-ctx-item" @click="handleMenuPause">
          <ss:HIcon :size="14"><VideoPause /></ss:HIcon>
          暂停
        </div>
        <div class="pm-ctx-item" @click="handleMenuResume">
          <ss:HIcon :size="14"><VideoPlay /></ss:HIcon>
          激活
        </div>
        <div class="pm-ctx-divider"></div>
        <div class="pm-ctx-item is-danger" @click="handleMenuKill">
          <ss:HIcon :size="14"><CircleCloseFilled /></ss:HIcon>
          终止
        </div>
      </div>
    </Teleport>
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
</style>
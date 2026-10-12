<script lang="ts" setup>
import { ref, computed, onMounted, onBeforeUnmount } from "vue";
import { ElMessage } from "element-plus";
import LogicFlow, { RectNode, RectNodeModel } from "@logicflow/core";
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
  CircleCheckFilled,
  Loading,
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
  Operation,
  Edit,
  Delete,
} from "@element-plus/icons-vue";
import CreateFolderDialog from "./createFolderDialog.vue";
import CreateFlowDialog from "./createFlowDialog.vue";
import CreateNodeDialog from "./createNodeDialog.vue";
import EditNodeDialog from "./editNodeDialog.vue";
import ScriptEditor from "./scriptEditor.vue";
import TaskPropertyDialog from "./taskPropertyDialog.vue";

/* ============================ 类型定义 ============================ */
/** 左侧目录树节点：root 根目录 / folder 目录 / flow 作业流程 / node 离线开发节点 */
interface TreeNode {
  id: string;
  text: string;
  kind: "root" | "folder" | "flow" | "node";
  /** 离线开发节点的类型：决定脚本编辑器使用哪种语言 */
  nodeType?: string;
  children?: TreeNode[];
}

/** 右侧页签：目录 / 作业流程页签展示 DAG 画布，离线开发节点页签展示脚本编辑器 */
interface PageTab {
  id: string;
  name: string;
  kind: TreeNode["kind"];
  /** 节点页签的节点类型（脚本语言由它决定） */
  nodeType?: string;
}

/** 画布节点：start 开始 / end 结束 / task 任务节点 */
interface FlowNode {
  id: string;
  name: string;
  kind: "start" | "end" | "task";
  /** 任务节点的类型编码（对应左侧「节点类型」面板） */
  nodeType?: string;
  /** LogicFlow 节点中心坐标 */
  x: number;
  y: number;
  /** 任务节点边框色 */
  borderColor?: string;
}

/** 注册到 LogicFlow 的自定义节点属性 */
interface OdNodeProperties {
  kind: "start" | "end" | "task";
  nodeType?: string;
  borderColor?: string;
  /** 是否为运行结果面板当前展示的节点 */
  active: boolean;
  width: number;
  height: number;
  radius: number;
  [key: string]: unknown;
}

/** 画布连线 */
interface FlowEdge {
  from: string;
  to: string;
}

/** 节点的运行结果 */
interface NodeRunResult {
  status: "running" | "success" | "failed";
  startTime: string;
  duration: string;
  rows: number;
  logs: string[];
}

/** 节点类型定义：左侧「节点类型」面板与「新建离线开发节点」弹窗共用同一份数据 */
interface NodeTypeItem {
  value: string;
  label: string;
  color: string;
  /** 图标组件（与 text 二选一） */
  icon?: any;
  /** 没有合适图标时用文字标识，如 PySpark 的 {} */
  text?: string;
}

/* ============================ 静态数据 ============================ */
/** 节点类型：新建节点弹窗通过 props 复用同一份定义 */
const NODE_TYPES: NodeTypeItem[] = [
  { value: "hive", label: "Hive", color: "#f0a020", icon: Coin },
  { value: "sparksql", label: "SparkSQL", color: "#f56c6c", icon: Lightning },
  { value: "pyspark", label: "PySpark", color: "#8b5cf6", text: "{}" },
  { value: "python", label: "Python", color: "#409eff", icon: Document },
  { value: "hiveddl", label: "HiveDDL建表", color: "#409eff", icon: Grid },
  { value: "sync", label: "数据同步", color: "#67c23a", icon: RefreshRight },
  {
    value: "unstructured",
    label: "非结构化数据同步",
    color: "#f56c6c",
    icon: Upload,
  },
  { value: "shell", label: "Shell", color: "#303133", icon: Monitor },
];

/** 项目空间下拉候选 */
const PROJECTS = ["AO数据整合", "财务数据域", "人力资源数据域"];

/** 负责人候选 */
const OWNERS = ["张伟", "李强", "王芳", "刘洋"];

/** 画布节点尺寸：节点在 LogicFlow 中按中心坐标 + 固定宽高渲染 */
const NODE_WIDTH = 200;
const NODE_HEIGHT = 58;

/** 运行结果状态文案 / 标签色 */
const RUN_STATE_TEXT: Record<string, string> = {
  running: "运行中",
  success: "运行成功",
  failed: "运行失败",
};
const RUN_STATE_TAG: Record<string, string> = {
  running: "warning",
  success: "success",
  failed: "danger",
};

/* ============================ 页面状态 ============================ */
/** 左侧树搜索关键字 */
const filterWord = ref("");
/** 左侧树当前选中的节点 */
const selectedNodeId = ref("ao_data");
/** 右侧页签：默认打开根节点与作业流程，点击左侧目录树继续追加页签 */
const pageTabs = ref<PageTab[]>([
  { id: "ao_data", name: "AO数据整合", kind: "root" },
  { id: "ao_task_data", name: "ao_task数据整合", kind: "flow" },
]);
/** 当前激活的页签 */
const activeTabId = ref("ao_task_data");
const activeTab = computed(
  () => pageTabs.value.find((tab) => tab.id === activeTabId.value) ?? null,
);
/** 当前页签对应的脚本编辑页签（离线开发节点），其余页签展示画布 */
const scriptTab = computed(() =>
  activeTab.value?.kind === "node" ? activeTab.value : null,
);
/** 各节点页签的脚本内容：切换 / 关闭页签后仍保留编辑结果 */
const scriptContents = ref<Record<string, string>>({});
/** 项目空间下拉当前值 */
const project = ref("AO数据整合");
/** 运行结果面板是否显示 */
const runVisible = ref(false);
/** 流程是否正在执行（静态演示：仅用于按钮 loading 与状态展示） */
const running = ref(false);
/** 运行结果面板当前展示的节点 */
const activeNodeId = ref("");
/** 各节点的运行结果 */
const runResults = ref<Record<string, NodeRunResult>>({});
let runTimer: ReturnType<typeof setTimeout> | null = null;

/** 左侧目录树：目录 / 作业流程 / 离线开发节点混排 */
const treeData = ref<TreeNode[]>([
  {
    id: "ao_data",
    text: "AO数据整合",
    kind: "root",
    children: [
      {
        id: "dwd",
        text: "DWD",
        kind: "folder",
        children: [
          { id: "ao_task_data", text: "ao_task数据整合", kind: "flow" },
          {
            id: "ao_node_order",
            text: "ao_node订单清洗",
            kind: "node",
            nodeType: "sparksql",
          },
          {
            id: "ao_node_feature",
            text: "ao_node用户特征计算",
            kind: "node",
            nodeType: "pyspark",
          },
        ],
      },
      {
        id: "adm",
        text: "ADM",
        kind: "folder",
        children: [
          { id: "ao_task_storage", text: "ao_task数据入库", kind: "flow" },
          {
            id: "ao_node_storage",
            text: "ao_task数据入库",
            kind: "node",
            nodeType: "hive",
          },
          {
            id: "ao_node_sync",
            text: "ao_node订单数据同步",
            kind: "node",
            nodeType: "sync",
          },
          {
            id: "ao_node_archive",
            text: "ao_node历史数据归档",
            kind: "node",
            nodeType: "shell",
          },
        ],
      },
    ],
  },
]);

/** 目录下拉选项（新建目录 / 新建作业流程 / 新建节点共用） */
const folderOptions = computed(() => {
  const options: { label: string; value: string }[] = [];
  const walk = (nodes: TreeNode[]) => {
    nodes.forEach((node) => {
      if (node.kind === "root" || node.kind === "folder") {
        options.push({ label: node.text, value: node.id });
      }
      if (node.children) walk(node.children);
    });
  };
  walk(treeData.value);
  return options;
});

/* ============================ 画布数据 ============================ */
/** 任务节点默认边框色（橙 / 紫，与设计稿一致） */
const ORANGE = "#f0a020";
const PURPLE = "#9333ea";

const flowNodes = ref<FlowNode[]>([
  { id: "start", name: "开始", kind: "start", x: 350, y: 307 },
  {
    id: "node_ods",
    name: "ODS 数据抽取",
    kind: "task",
    nodeType: "hive",
    x: 615,
    y: 307,
    borderColor: ORANGE,
  },
  {
    id: "node_dwd_order",
    name: "DWD 订单明细清洗",
    kind: "task",
    nodeType: "sparksql",
    x: 872,
    y: 174,
    borderColor: ORANGE,
  },
  {
    id: "node_dwd_user",
    name: "DWD 用户维度加工",
    kind: "task",
    nodeType: "pyspark",
    x: 872,
    y: 447,
    borderColor: PURPLE,
  },
  {
    id: "node_adm",
    name: "ADM 汇总指标计算",
    kind: "task",
    nodeType: "sparksql",
    x: 1130,
    y: 307,
    borderColor: ORANGE,
  },
  { id: "end", name: "结束", kind: "end", x: 1390, y: 307 },
]);

const flowEdges: FlowEdge[] = [
  { from: "start", to: "node_ods" },
  { from: "node_ods", to: "node_dwd_order" },
  { from: "node_ods", to: "node_dwd_user" },
  { from: "node_dwd_order", to: "node_adm" },
  { from: "node_dwd_user", to: "node_adm" },
  { from: "node_adm", to: "end" },
];

/* ============================ 左侧目录树 ============================ */
/** 按关键字过滤目录树（父节点只要命中或存在命中的子节点就保留） */
const filterTree = (nodes: TreeNode[], word: string): TreeNode[] => {
  if (!word) return nodes;
  const result: TreeNode[] = [];
  nodes.forEach((node) => {
    const children = filterTree(node.children ?? [], word);
    if (node.text.includes(word) || children.length) {
      result.push({ ...node, children });
    }
  });
  return result;
};

const filteredTree = computed(() =>
  filterTree(treeData.value, filterWord.value.trim()),
);

/** 展开全部节点：搜索过滤后自动展开命中的分支 */
const expandedKeys = computed(() => {
  const keys: string[] = [];
  const walk = (nodes: TreeNode[]) => {
    nodes.forEach((node) => {
      keys.push(node.id);
      if (node.children) walk(node.children);
    });
  };
  walk(filteredTree.value);
  return keys;
});

/** 点击目录树：选中节点并打开 / 激活对应页签（节点页签直接进入脚本编辑）
 *  注意：HTreePanel 的 node-click 回调参数形如 `{ data }` */
const handleTreeNodeClick = ({ data }: { data: TreeNode }) => {
  selectedNodeId.value = data.id;
  activateTab({
    id: data.id,
    name: data.text,
    kind: data.kind,
    nodeType: data.nodeType,
  });
};

/** 页签图标：与左侧目录树的资源图标保持一致 */
const tabIcon = (kind: TreeNode["kind"]) =>
  kind === "root"
    ? Share
    : kind === "folder"
      ? FolderOpened
      : kind === "flow"
        ? DocumentCopy
        : Document;
const tabIconColor = (kind: TreeNode["kind"]) =>
  kind === "root"
    ? "#409eff"
    : kind === "folder"
      ? "#e6a23c"
      : kind === "flow"
        ? "#409eff"
        : "#67c23a";

/** 收起画布内的焦点：切到脚本页签后，画布不再响应 Delete 等快捷键 */
const blurCanvasFocus = () => {
  const active = document.activeElement as HTMLElement | null;
  if (active && lf?.container?.contains(active)) active.blur();
};

/** 打开或激活页签：左侧目录树与画布右键「编辑脚本」共用 */
const activateTab = (tab: PageTab) => {
  closeContextMenu();
  if (!pageTabs.value.some((item) => item.id === tab.id)) {
    pageTabs.value = [...pageTabs.value, tab];
  }
  activeTabId.value = tab.id;
  if (tab.kind === "node") blurCanvasFocus();
};

/** 关闭页签：优先激活右侧相邻页签，全部关闭后展示占位 */
const handleTabClose = (id: string) => {
  const index = pageTabs.value.findIndex((item) => item.id === id);
  if (index < 0) return;
  pageTabs.value = pageTabs.value.filter((item) => item.id !== id);
  if (activeTabId.value !== id) return;
  const next = pageTabs.value[index] ?? pageTabs.value[index - 1] ?? null;
  activeTabId.value = next?.id ?? "";
};

/** 脚本编辑器内容变化：按页签缓存 */
const handleScriptUpdate = (value: string) => {
  const tab = scriptTab.value;
  if (!tab) return;
  scriptContents.value = { ...scriptContents.value, [tab.id]: value };
};

/** 脚本提交：静态演示只缓存内容与提示 */
const handleScriptSubmit = (value: string) => {
  const tab = scriptTab.value;
  if (!tab) return;
  scriptContents.value = { ...scriptContents.value, [tab.id]: value };
  ElMessage.success(`节点「${tab.name}」脚本已提交`);
};

/** 在指定目录下追加节点 */
const appendTreeNode = (parentId: string, node: TreeNode) => {
  const walk = (nodes: TreeNode[]): boolean => {
    for (const item of nodes) {
      if (item.id === parentId) {
        item.children = [...(item.children ?? []), node];
        return true;
      }
      if (item.children && walk(item.children)) return true;
    }
    return false;
  };
  if (!walk(treeData.value)) {
    // 找不到上级目录时兜底挂到根目录下
    treeData.value[0].children = [...(treeData.value[0].children ?? []), node];
  }
  // 展开上级目录，保证新建的节点可见
  selectedNodeId.value = parentId;
};

/* ============================ 画布：LogicFlow 节点模型 ============================ */
const nodeById = (id: string) => flowNodes.value.find((item) => item.id === id);

/** 节点标题右侧的类型图标（画布节点只展示名称，这里供节点内小图标使用） */
const nodeTypeItem = (value?: string) =>
  NODE_TYPES.find((item) => item.value === value);

/** 任务节点可双击打开编辑节点弹窗，开始/结束节点不可编辑 */
const isTaskNode = (node: FlowNode) => node.kind === "task";

/** 自定义节点 Model：按节点类型着色、固定尺寸与左右锚点，并支持运行高亮 */
class OdNodeModel extends RectNodeModel<OdNodeProperties> {
  setAttributes() {
    super.setAttributes();
    this.radius = 8;
    this.minWidth = NODE_WIDTH;
    this.maxWidth = NODE_WIDTH;
    this.minHeight = NODE_HEIGHT;
    this.maxHeight = NODE_HEIGHT;
  }

  getNodeStyle() {
    const style = super.getNodeStyle();
    const { kind, borderColor, active } = this.properties;
    style.radius = 8;
    style.strokeWidth = active ? 3 : 2;
    if (active) {
      // 运行结果面板当前展示的节点：蓝色描边高亮
      style.fill = "#ffffff";
      style.stroke = "#409eff";
      return style;
    }
    if (kind === "start") {
      style.fill = "#f0f9eb";
      style.stroke = "#95d475";
    } else if (kind === "end") {
      style.fill = "#f5f7fa";
      style.stroke = "#dcdfe6";
    } else {
      style.fill = "#ffffff";
      style.stroke = borderColor ?? "#dcdfe6";
    }
    return style;
  }

  getTextStyle() {
    const style = super.getTextStyle();
    style.fontSize = 14;
    style.color = "#303133";
    style.overflowMode = "ellipsis";
    style.textWidth = NODE_WIDTH - 20;
    return style;
  }

  getDefaultAnchor() {
    const anchors = super.getDefaultAnchor();
    // 仅保留左右锚点：开始节点只有右侧出口，结束节点只有左侧入口
    const left = anchors[3];
    const right = anchors[1];
    if (this.properties.kind === "start") return [right];
    if (this.properties.kind === "end") return [left];
    return [left, right];
  }
}

/** 自定义节点 View：复用内置矩形节点渲染 */
class OdNodeView extends RectNode {}
// 置为 false 以便 LogicFlow 自动包裹 mobx observer，从而响应属性变化
OdNodeView.isObserved = false;

/* ============================ 画布：LogicFlow 实例 ============================ */
const canvasRef = ref<HTMLDivElement>();
/** 画布外层容器：节点右键菜单相对它定位，避免菜单超出画布范围 */
const canvasWrapRef = ref<HTMLDivElement>();
let lf: LogicFlow | null = null;

/** FlowNode 元数据 → LogicFlow 节点配置 */
const toNodeConfig = (node: FlowNode) => ({
  id: node.id,
  type: "od-node",
  x: node.x,
  y: node.y,
  text: node.name,
  properties: {
    kind: node.kind,
    nodeType: node.nodeType,
    borderColor: node.borderColor,
    active: false,
    width: NODE_WIDTH,
    height: NODE_HEIGHT,
    radius: 8,
  } as OdNodeProperties,
});

/** 初始化画布并渲染初始流程图 */
const initFlow = () => {
  if (!canvasRef.value) return;
  lf = new LogicFlow({
    container: canvasRef.value,
    grid: {
      size: 16,
      visible: true,
      type: "dot",
      config: { color: "#dcdfe6", thickness: 1 },
    },
    edgeType: "bezier",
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
            "ctrl + c",
            "cmd + c",
            "ctrl + v",
            "cmd + v",
            "ctrl + z",
            "cmd + z",
            "ctrl + y",
            "cmd + y",
          ],
          callback: () => true,
        },
        { keys: ["delete", "backspace"], callback: () => handleDeleteSelected() },
      ],
    },
    style: {
      baseEdge: { stroke: "#b1b3b8", strokeWidth: 2 },
      bezier: { stroke: "#b1b3b8", strokeWidth: 2 },
      anchor: { stroke: "#409eff", fill: "#ffffff", r: 4 },
    },
  });
  lf.register({ type: "od-node", view: OdNodeView, model: OdNodeModel });
  lf.render({
    nodes: flowNodes.value.map(toNodeConfig),
    edges: flowEdges.map((edge) => ({
      type: "bezier",
      sourceNodeId: edge.from,
      targetNodeId: edge.to,
    })),
  });
  lf.on("node:click", ({ data }) => {
    closeContextMenu();
    handleNodeClick(data.id);
  });
  lf.on("node:dbclick", ({ data }) => handleNodeDblClick(data.id));
  // 节点被删除（键盘 / 右键菜单）：同步画布元数据与运行结果
  lf.on("node:delete", ({ data }) => handleNodeDeleted(data.id));
  // 右键节点弹出「编辑 / 删除」菜单，右键或点击空白处关闭
  lf.on("node:contextmenu", ({ data, e }) =>
    openContextMenu(data.id, e.clientX, e.clientY),
  );
  lf.on("blank:click", () => closeContextMenu());
  lf.on("blank:contextmenu", () => closeContextMenu());
};

/* ============================ 新建弹窗 ============================ */
const createFolderRef = ref();
const createFlowRef = ref();
const createNodeRef = ref();
const editNodeRef = ref();
/** 四个弹窗的显示状态：弹窗组件内部通过 open() 置为 true */
const createFolderVisible = ref(false);
const createFlowVisible = ref(false);
const createNodeVisible = ref(false);
const editNodeVisible = ref(false);
/** 任务属性弹窗：由左侧目录树上「离线开发节点」右侧的图标打开 */
const taskPropRef = ref();
const taskPropVisible = ref(false);

type CreateCommand = "folder" | "flow" | "node";

/** 左侧「+」按钮：三个入口都通过弹窗采集信息 */
const handleCreateCommand = (command: CreateCommand) => {
  if (command === "folder") {
    createFolderRef.value?.open();
  } else if (command === "flow") {
    createFlowRef.value?.open();
  } else {
    createNodeRef.value?.open();
  }
};

/** 打开任务属性弹窗：带入树节点的名称与节点类型（后者用于预选任务类型） */
const handleOpenTaskProperty = (node: TreeNode) => {
  taskPropRef.value?.open({ name: node.text, nodeType: node.nodeType });
};

/** 新建目录成功：挂到上级目录下 */
const handleFolderSuccess = (payload: any) => {
  appendTreeNode(payload.parentId, {
    id: `folder_${Date.now()}`,
    text: payload.name,
    kind: "folder",
    children: [],
  });
};

/** 新建作业流程成功：挂到上级目录下 */
const handleFlowSuccess = (payload: any) => {
  appendTreeNode(payload.parentId, {
    id: `flow_${Date.now()}`,
    text: payload.name,
    kind: "flow",
  });
};

/** 新建离线开发节点成功：挂到上级目录下 */
const handleNodeSuccess = (payload: any) => {
  appendTreeNode(payload.parentId, {
    id: `node_${Date.now()}`,
    text: payload.name,
    kind: "node",
    nodeType: payload.nodeType,
  });
  // 同时按所选类型在画布上追加一个节点，方便直接连流程
  handleAddNodeToCanvas(nodeTypeItem(payload.nodeType), payload.name);
};

/* ============================ 画布：编辑节点 ============================ */
/** 双击任务节点打开「编辑节点」弹窗 */
const handleNodeDblClick = (nodeId: string) => {
  const node = nodeById(nodeId);
  if (!node || !isTaskNode(node)) return;
  editNodeRef.value?.open({ id: node.id, name: node.name });
};

/** 编辑节点保存：同步画布节点名称 */
const handleNodeEditSuccess = (payload: { id: string; name: string }) => {
  const node = nodeById(payload.id);
  if (node) node.name = payload.name;
  lf?.updateText(payload.id, payload.name);
  // 已打开的脚本页签（文件名取自节点名称）跟随改名
  pageTabs.value = pageTabs.value.map((tab) =>
    tab.id === payload.id ? { ...tab, name: payload.name } : tab,
  );
};

/* ============================ 画布：节点右键菜单与删除 ============================ */
/** 右键菜单尺寸：用于把菜单收敛在画布内 */
const MENU_WIDTH = 132;
/** 三项菜单（编辑脚本 / 编辑节点 / 删除节点）的高度，用于收敛在画布内 */
const MENU_HEIGHT = 104;

/** 节点右键菜单状态：nodeId 为菜单作用的节点，x / y 为相对画布的坐标 */
const contextMenu = ref({
  visible: false,
  x: 0,
  y: 0,
  nodeId: "",
});
/** 菜单作用的节点 */
const contextMenuNode = computed(() =>
  contextMenu.value.nodeId ? nodeById(contextMenu.value.nodeId) : undefined,
);

/** 开始 / 结束节点是流程出入口，不参与删除 */
const isNodeDeletable = (node?: FlowNode) => !!node && node.kind === "task";

const closeContextMenu = () => {
  if (contextMenu.value.visible) contextMenu.value.visible = false;
};

/** 打开节点右键菜单：把鼠标位置换算成相对画布的坐标并收敛在画布内 */
const openContextMenu = (nodeId: string, clientX: number, clientY: number) => {
  const rect = canvasWrapRef.value?.getBoundingClientRect();
  const width = rect?.width ?? 0;
  const height = rect?.height ?? 0;
  contextMenu.value = {
    visible: true,
    x: Math.max(
      4,
      Math.min(clientX - (rect?.left ?? 0), Math.max(4, width - MENU_WIDTH - 4)),
    ),
    y: Math.max(
      4,
      Math.min(
        clientY - (rect?.top ?? 0),
        Math.max(4, height - MENU_HEIGHT - 4),
      ),
    ),
    nodeId,
  };
};

/** 菜单：编辑节点（等价于双击节点） */
const handleContextMenuEdit = () => {
  const node = contextMenuNode.value;
  closeContextMenu();
  if (!node || !isTaskNode(node)) return;
  editNodeRef.value?.open({ id: node.id, name: node.name });
};

/** 菜单：编辑脚本（按节点类型打开对应语言的脚本编辑器） */
const handleContextMenuScript = () => {
  const node = contextMenuNode.value;
  closeContextMenu();
  if (!node?.nodeType) return;
  activateTab({
    id: node.id,
    name: node.name,
    kind: "node",
    nodeType: node.nodeType,
  });
};

/** 菜单：删除节点 */
const handleContextMenuDelete = () => {
  const node = contextMenuNode.value;
  closeContextMenu();
  if (node) handleDeleteNodes([node.id]);
};

/** 删除节点：只负责调用 LogicFlow，元数据统一在 node:delete 事件中同步 */
const handleDeleteNodes = (nodeIds: string[]) => {
  if (!lf) return;
  const deletable = nodeIds.filter((id) => isNodeDeletable(nodeById(id)));
  if (deletable.length !== nodeIds.length) {
    ElMessage.warning("开始 / 结束节点不可删除");
  }
  if (!deletable.length) return;
  const names = deletable.map((id) => nodeById(id)?.name ?? "");
  // 与节点相连的连线由 LogicFlow 级联删除
  deletable.forEach((id) => lf?.deleteNode(id));
  // 画布节点被删除后关闭对应的脚本页签
  deletable.forEach((id) => handleTabClose(id));
  ElMessage.success(
    deletable.length > 1
      ? `已删除 ${deletable.length} 个节点`
      : `已删除节点「${names[0]}」`,
  );
};

/** 节点删除后同步画布元数据与运行结果，保证视图与数据一致 */
const handleNodeDeleted = (nodeId: string) => {
  flowNodes.value = flowNodes.value.filter((node) => node.id !== nodeId);
  const results = { ...runResults.value };
  delete results[nodeId];
  runResults.value = results;
  if (activeNodeId.value === nodeId) activeNodeId.value = "";
};

/** 键盘 Delete / Backspace：删除画布中选中的节点与连线 */
const handleDeleteSelected = () => {
  // 传 true：选中的节点/连线之外，同时带上两端未被选中的连线
  const elements = lf?.getSelectElements(true);
  if (!elements) return true;
  const nodeIds = (elements.nodes ?? []).map((node) => node.id);
  const edgeIds = (elements.edges ?? []).map((edge) => edge.id);
  if (!nodeIds.length && !edgeIds.length) return true;
  edgeIds.forEach((id) => lf?.deleteEdge(id));
  handleDeleteNodes(nodeIds);
  // 返回 false 阻止浏览器默认行为（Backspace 回退页面）
  return false;
};

/* ============================ 画布：节点类型面板 ============================ */
/** 点击左侧节点类型，在画布空白处追加一个节点 */
const handleAddNodeToCanvas = (type?: NodeTypeItem, presetName?: string) => {
  if (!type || !lf) return;
  const taskIndex = flowNodes.value.filter(
    (item) => item.kind === "task",
  ).length;
  const node: FlowNode = {
    id: `${type.value}_${Date.now()}`,
    name: presetName ?? `${type.label} 节点`,
    kind: "task",
    nodeType: type.value,
    // 排在既有任务节点下方，避免与开始 / 结束节点重叠
    x: 350 + (taskIndex % 4) * 260,
    y: 579 + Math.floor(taskIndex / 4) * 90,
    borderColor: type.color,
  };
  flowNodes.value = [...flowNodes.value, node];
  lf.addNode(toNodeConfig(node));
};

/* ============================ 运行流程与运行结果 ============================ */
const formatNow = () => {
  const date = new Date();
  const pad = (value: number) => String(value).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
};

/** 演示用的节点运行结果：静态页面不调用后端，按节点生成稳定的模拟数据 */
const buildRunResult = (node: FlowNode, index: number): NodeRunResult => {
  const rows =
    node.kind === "start" || node.kind === "end"
      ? 0
      : 12000 + index * 18760 + node.name.length * 137;
  const duration =
    node.kind === "start" ? "0.2" : (1.6 + index * 3.4).toFixed(1);
  const typeLabel = nodeTypeItem(node.nodeType)?.label ?? "流程";
  return {
    status: "success",
    startTime: formatNow(),
    duration: `${duration}s`,
    rows,
    logs: [
      `[INFO] 开始执行「${node.name}」`,
      `[INFO] 节点类型：${typeLabel}`,
      node.kind === "start"
        ? "[INFO] 流程启动，开始调度下游节点"
        : `[INFO] 读取上游数据 ${rows} 行`,
      node.kind === "end"
        ? "[INFO] 流程结束，全部节点执行完成"
        : `[INFO] 输出结果 ${rows} 行，耗时 ${duration}s`,
      "[INFO] 节点执行成功",
    ],
  };
};

/** 运行流程：面板浮在画布下方，先整体置为运行中，再产出各节点结果 */
const handleRunFlow = () => {
  if (runTimer) clearTimeout(runTimer);
  runVisible.value = true;
  running.value = true;
  const pending: Record<string, NodeRunResult> = {};
  flowNodes.value.forEach((node) => {
    pending[node.id] = {
      status: "running",
      startTime: formatNow(),
      duration: "-",
      rows: 0,
      logs: [`[INFO] 正在执行「${node.name}」...`],
    };
  });
  runResults.value = pending;
  // 默认展示开始节点的运行结果，点击其他节点可切换
  setActiveNode(flowNodes.value[0]?.id ?? "");
  runTimer = setTimeout(() => {
    const results: Record<string, NodeRunResult> = {};
    flowNodes.value.forEach((node, index) => {
      results[node.id] = buildRunResult(node, index);
    });
    runResults.value = results;
    running.value = false;
    runTimer = null;
  }, 800);
};

/** 同步画布节点的运行高亮状态 */
const updateNodeActive = (nodeId: string, active: boolean) => {
  if (!lf || !nodeId || !lf.getNodeModelById(nodeId)) return;
  lf.setProperties(nodeId, { active });
};

/** 切换运行结果面板展示的节点，并同步画布高亮 */
const setActiveNode = (nodeId: string) => {
  if (activeNodeId.value === nodeId) return;
  updateNodeActive(activeNodeId.value, false);
  activeNodeId.value = nodeId;
  updateNodeActive(nodeId, true);
};

/** 点击画布节点：运行结果面板切换显示该节点的结果 */
const handleNodeClick = (nodeId: string) => {
  if (runVisible.value) setActiveNode(nodeId);
};

const activeNode = computed(() => nodeById(activeNodeId.value) ?? null);
const activeResult = computed(
  () => runResults.value[activeNodeId.value] ?? null,
);
/** 运行结果面板展示的节点标题 */
const activeNodeTitle = computed(() =>
  activeNode.value
    ? `当前节点：${activeNode.value.name}`
    : "点击画布中的节点可切换查看对应节点的运行结果",
);

const handleCloseRunPanel = () => {
  runVisible.value = false;
  updateNodeActive(activeNodeId.value, false);
  activeNodeId.value = "";
  if (runTimer) {
    clearTimeout(runTimer);
    runTimer = null;
  }
  running.value = false;
};

/* ============================ 工具栏 ============================ */
const handleRefresh = () => {
  ElMessage.success("画布已刷新");
};

const handleSave = () => {
  ElMessage.success("流程已保存");
};

const handleSubmit = () => {
  ElMessage.success("流程已提交");
};

onMounted(() => {
  initFlow();
  // 点击页面其他区域时关闭画布右键菜单
  document.addEventListener("click", closeContextMenu);
  // 等容器完成布局后再自适应缩放，保证流程图完整可见
  requestAnimationFrame(() => lf?.fitView(20, 20));
});

onBeforeUnmount(() => {
  if (runTimer) clearTimeout(runTimer);
  document.removeEventListener("click", closeContextMenu);
  lf?.destroy();
  lf = null;
});
</script>

<template>
  <ss:HViewPort
    class="h-offline-dev-container"
    :gap="10"
    layout="border"
    :border="false"
  >
    <!-- 左侧目录树 -->
    <template #west>
      <div :attrs="{ width: 320 }" class="od-tree-panel">
        <div class="od-header-left">
          <ss:HInput
            v-model="filterWord"
            placeholder="搜索目录/节点"
            clearable
            class="od-search"
          >
            <template #prefix>
              <ss:HIcon><Search /></ss:HIcon>
            </template>
          </ss:HInput>
          <!-- 新增入口：新建目录 / 新建作业流程 / 新建离线开发节点 -->
          <ss:HDropdown trigger="click" @command="handleCreateCommand">
            <ss:HButton type="primary" class="od-add-btn">
              <ss:HIcon><Plus /></ss:HIcon>
            </ss:HButton>
            <template #dropdown>
              <ss:HDropdownMenu>
                <ss:HDropdownItem command="folder">新建目录</ss:HDropdownItem>
                <ss:HDropdownItem command="flow">新建作业流程</ss:HDropdownItem>
                <ss:HDropdownItem command="node">
                  新建离线开发节点
                </ss:HDropdownItem>
              </ss:HDropdownMenu>
            </template>
          </ss:HDropdown>
        </div>
        <div class="od-tree-body">
          <ss:HTreePanel
            :tree-data="filteredTree"
            :tree-props="{ label: 'text', children: 'children' }"
            node-key="id"
            :default-expanded-keys="expandedKeys"
            :highlight-current="true"
            :border="false"
            @node-click="handleTreeNodeClick"
          >
            <template #default="{ data }">
              <span class="od-tree-node">
                <ss:HIcon
                  v-if="data.kind === 'root'"
                  color="#409eff"
                  :size="16"
                >
                  <Share />
                </ss:HIcon>
                <ss:HIcon
                  v-else-if="data.kind === 'folder'"
                  color="#e6a23c"
                  :size="16"
                >
                  <FolderOpened />
                </ss:HIcon>
                <ss:HIcon
                  v-else-if="data.kind === 'flow'"
                  color="#409eff"
                  :size="16"
                >
                  <DocumentCopy />
                </ss:HIcon>
                <ss:HIcon v-else color="#67c23a" :size="16">
                  <Folder />
                </ss:HIcon>
                <span class="od-tree-label">{{ data.text }}</span>
                <!-- 离线开发节点：右侧的「任务属性」入口 -->
                <span
                  v-if="data.kind === 'node'"
                  class="od-tree-prop"
                  title="任务属性"
                  @click.stop="handleOpenTaskProperty(data)"
                >
                  <ss:HIcon :size="15"><Operation /></ss:HIcon>
                </span>
              </span>
            </template>
          </ss:HTreePanel>
        </div>
      </div>
    </template>

    <!-- 右侧：页签 + 工具栏 + 画布 -->
    <div class="od-main">
      <div class="flex">
        <!-- 页签：目录 / 作业流程为画布，离线开发节点为脚本编辑 -->
        <div class="od-tabbar flex-1">
          <div
            v-for="tab in pageTabs"
            :key="tab.id"
            class="od-tab"
            :class="{ 'is-active': tab.id === activeTabId }"
            @click="activeTabId = tab.id"
          >
            <ss:HIcon :color="tabIconColor(tab.kind)" :size="14">
              <component :is="tabIcon(tab.kind)" />
            </ss:HIcon>
            <span class="od-tab-label">{{ tab.name }}</span>
            <ss:HIcon
              class="od-tab-close"
              :size="12"
              @click.stop="handleTabClose(tab.id)"
            >
              <Close />
            </ss:HIcon>
          </div>
        </div>
        <div class="od-header-right">
          <ss:HSelect
            v-model="project"
            placeholder="请选择项目"
            class="od-project"
          >
            <ss:HOption
              v-for="item in PROJECTS"
              :key="item"
              :label="item"
              :value="item"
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
            <span>点击添加到画布，右键节点或按 Delete 键删除</span>
          </div>
        </div>

        <!-- 画布（LogicFlow） -->
        <div ref="canvasWrapRef" class="od-canvas-wrap">
          <!-- 画布工具栏：打开脚本编辑器或页签全部关闭时隐藏，避免按钮穿透占位层 -->
          <div v-show="activeTab && !scriptTab" class="od-toolbar">
            <div class="od-toolbar-left">
              <ss:HText class="od-toolbar-title">{{ activeTab?.name }}</ss:HText>
              <ss:HTag size="small" type="info">DAG作业流程</ss:HTag>
            </div>
            <div class="od-toolbar-right">
              <ss:HButton @click="handleRefresh" size="small">
                <ss:HIcon><Refresh /></ss:HIcon>
                刷新
              </ss:HButton>
              <ss:HButton
                :loading="running"
                @click="handleRunFlow"
                size="small"
              >
                <ss:HIcon><VideoPlay /></ss:HIcon>
                运行流程
              </ss:HButton>
              <ss:HButton type="primary" @click="handleSave" size="small">
                <ss:HIcon><Select /></ss:HIcon>
                保存
              </ss:HButton>
              <ss:HButton type="primary" @click="handleSubmit" size="small">
                <ss:HIcon><Promotion /></ss:HIcon>
                提交
              </ss:HButton>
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
            <div
              v-if="contextMenuNode?.nodeType"
              class="od-node-menu-item"
              @click="handleContextMenuScript"
            >
              <ss:HIcon :size="14"><Document /></ss:HIcon>
              编辑脚本
            </div>
            <div
              v-if="contextMenuNode?.kind === 'task'"
              class="od-node-menu-item"
              @click="handleContextMenuEdit"
            >
              <ss:HIcon :size="14"><Edit /></ss:HIcon>
              编辑节点
            </div>
            <div
              class="od-node-menu-item od-node-menu-danger"
              @click="handleContextMenuDelete"
            >
              <ss:HIcon :size="14"><Delete /></ss:HIcon>
              删除节点
            </div>
          </div>

          <!-- 运行结果：浮在画布下方，不超出页面，可关闭 -->
          <div v-if="runVisible" class="od-run-panel">
            <div class="od-run-header">
              <span class="od-run-title">
                <ss:HIcon color="#409eff" :size="15"><DataLine /></ss:HIcon>
                运行结果
              </span>
              <ss:HText class="od-run-node">{{ activeNodeTitle }}</ss:HText>
              <ss:HTag
                v-if="activeResult"
                :type="RUN_STATE_TAG[activeResult.status]"
              >
                <ss:HIcon v-if="activeResult.status === 'running'">
                  <Loading />
                </ss:HIcon>
                <ss:HIcon v-else><CircleCheckFilled /></ss:HIcon>
                {{ RUN_STATE_TEXT[activeResult.status] }}
              </ss:HTag>
              <span class="od-run-close" @click="handleCloseRunPanel">
                <ss:HIcon :size="14"><Close /></ss:HIcon>
              </span>
            </div>
            <div v-if="activeResult" class="od-run-body">
              <div class="od-run-summary">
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
                <div class="od-run-cell">
                  <span class="od-run-cell-label">节点类型</span>
                  <span class="od-run-cell-value">
                    {{
                      activeNode?.kind === "task"
                        ? nodeTypeItem(activeNode?.nodeType)?.label
                        : activeNode?.kind === "start"
                          ? "开始"
                          : "结束"
                    }}
                  </span>
                </div>
              </div>
              <div class="od-run-logs">
                <div
                  v-for="(line, index) in activeResult.logs"
                  :key="index"
                  class="od-run-log"
                >
                  {{ line }}
                </div>
              </div>
            </div>
            <div v-else class="od-run-empty">暂无运行结果</div>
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
          :owner="OWNERS[0]"
          @update:model-value="handleScriptUpdate"
          @submit="handleScriptSubmit"
        />
        <!-- 所有页签关闭后的占位 -->
        <div v-else-if="!pageTabs.length" class="od-empty">
          请从左侧目录树打开作业流程或离线开发节点
        </div>
      </div>
    </div>

    <!-- 新建目录 -->
    <CreateFolderDialog
      ref="createFolderRef"
      v-model="createFolderVisible"
      :folder-options="folderOptions"
      :owner-options="OWNERS"
      :default-parent="selectedNodeId"
      :default-owner="OWNERS[0]"
      @success="handleFolderSuccess"
    />
    <!-- 新建作业流程 -->
    <CreateFlowDialog
      ref="createFlowRef"
      v-model="createFlowVisible"
      :folder-options="folderOptions"
      :owner-options="OWNERS"
      :default-parent="selectedNodeId"
      :default-owner="OWNERS[0]"
      @success="handleFlowSuccess"
    />
    <!-- 新建离线开发节点 -->
    <CreateNodeDialog
      ref="createNodeRef"
      v-model="createNodeVisible"
      :folder-options="folderOptions"
      :owner-options="OWNERS"
      :node-types="NODE_TYPES"
      :default-parent="selectedNodeId"
      :default-owner="OWNERS[0]"
      @success="handleNodeSuccess"
    />
    <!-- 编辑节点 -->
    <EditNodeDialog
      ref="editNodeRef"
      v-model="editNodeVisible"
      @success="handleNodeEditSuccess"
    />
    <!-- 任务属性 -->
    <TaskPropertyDialog
      ref="taskPropRef"
      v-model="taskPropVisible"
      :owner-options="OWNERS"
    />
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
}

.od-tree-body {
  flex: 1;
  min-height: 0;
  margin-top: 10px;
}

.od-tree-node {
  display: flex;
  align-items: center;
  gap: 6px;
}

.od-tree-label {
  font-size: 13px;
  color: var(--art-gray-900);
}

/* 目录树上「离线开发节点」右侧的任务属性入口：靠右、默认淡显，悬停变主题色 */
.od-tree-prop {
  display: inline-flex;
  align-items: center;
  margin-left: auto;
  padding: 0 2px;
  color: #909399;
  cursor: pointer;
  transition: color 0.15s;
}

.od-tree-prop:hover {
  color: var(--el-color-primary);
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
  gap: 4px;
  padding: 0 4px;
  overflow-x: auto;
  border-bottom: 1px solid var(--default-border);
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
  min-width: 132px;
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
}

.od-node-menu-item:hover {
  color: var(--el-color-primary);
  background-color: #f5f7fa;
}

.od-node-menu-danger:hover {
  color: var(--el-color-danger);
}

/* 运行结果面板 */
.od-run-panel {
  position: absolute;
  right: 10px;
  bottom: 10px;
  left: 10px;
  max-height: 52%;
  overflow: hidden;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 4px;
  box-shadow: 0 6px 18px rgb(0 0 0 / 12%);
}

.od-run-header {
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

.od-run-node {
  font-size: 12px;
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

.od-run-body {
  max-height: 300px;
  padding: 10px 12px;
  overflow-y: auto;
}

.od-run-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 24px;
  margin-bottom: 10px;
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
  font-weight: 500;
  color: var(--art-gray-900);
}

.od-run-logs {
  max-height: 300px;
  padding: 8px 10px;
  overflow-y: auto;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 12px;
  line-height: 1.8;
  color: #606266;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.od-run-log {
  white-space: pre-wrap;
  word-break: break-all;
}

.od-run-empty {
  padding: 20px;
  font-size: 13px;
  color: #909399;
  text-align: center;
}

:deep(.lf-graph) {
  height: 100%;
}

/* 覆盖选中节点外框的样式 */
:deep(.lf-node-selected) {
  border-color: #1890FF !important;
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

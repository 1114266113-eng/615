<script lang="ts" setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from "vue";
import LogicFlow, { RectNode, RectNodeModel } from "@logicflow/core";
import {
  CircleCheck,
  CircleClose,
  Clock,
  Document,
  Share,
  VideoPlay,
} from "@element-plus/icons-vue";

/* ============================ 类型与数据 ============================ */
type ReviewNodeKind = "start" | "end" | "task";

/** 画布节点：x / y 为设计稿中的左上角坐标（渲染时转换成 LogicFlow 的中心坐标） */
interface ReviewFlowNode {
  id: string;
  label: string;
  kind: ReviewNodeKind;
  /** 任务节点的类型编码（决定描边色） */
  type?: string;
  x: number;
  y: number;
}

/** 注册到 LogicFlow 的节点属性 */
interface ReviewNodeProperties {
  kind: ReviewNodeKind;
  color?: string;
  width: number;
  height: number;
  [key: string]: unknown;
}

const props = withDefaults(
  defineProps<{
    /** 当前审核的作业流程 */
    flow: { id: string; name: string; schedule?: string };
    /** 只读 DAG 节点：x / y 即画布中心坐标（与 LogicFlow 渲染坐标一致） */
    nodes?: ReviewFlowNode[];
    /** 只读 DAG 连线：[上游节点 id, 下游节点 id] */
    edges?: [string, string][];
    /** 画布数据加载中 */
    loading?: boolean;
    /** 审核状态：10 待审核 / 20 已通过 / 30 已驳回；仅「待审核」才展示通过 / 驳回 */
    auditState?: string;
  }>(),
  { nodes: () => [], edges: () => [], loading: false, auditState: "10" },
);

const emit = defineEmits<{
  run: [name: string];
  approve: [name: string];
  reject: [name: string];
  /** 右键节点「查看脚本」：把节点ID交给父组件取脚本（优先提交快照，兑底当前任务配置） */
  viewScript: [nodeId: string];
}>();

/** 节点类型描边色：与左侧节点类型 / 设计稿保持一致 */
const TYPE_COLOR: Record<string, string> = {
  hive: "#f0a020",
  sparksql: "#dc2626",
  pyspark: "#7c3aed",
  python: "#2563eb",
  /** 与离线开发的节点类型口径对齐（hive_ddl / unstructured_sync 为历史别名，保留兼容） */
  hiveddl: "#0891b2",
  hive_ddl: "#0891b2",
  sync: "#059669",
  unstructured: "#db2777",
  unstructured_sync: "#db2777",
  shell: "#6b7280",
};

const NODE_W = 150;
const NODE_H = 48;

/** 画布是否有节点：无节点时展示空态而不是空白画布 */
const hasGraph = computed(() => props.nodes.length > 0);

/** 是否可审核：只有「待审核」（10）才展示通过 / 驳回，已通过 / 已驳回后隐藏 */
const canAudit = computed(() => (props.auditState ?? "10") === "10");

const nodeColor = (node: ReviewFlowNode) =>
  node.kind === "start"
    ? "#4ade80"
    : node.kind === "end"
      ? "#b6bdc7"
      : (TYPE_COLOR[node.type ?? ""] ?? "#9dbcf7");

/** 画布节点：接口返回的 pos_x / pos_y 就是画布中心坐标，直接透传 */
const toNodeConfig = (node: ReviewFlowNode) => ({
  id: node.id,
  type: "review-node",
  x: node.x,
  y: node.y,
  text: node.label,
  properties: {
    kind: node.kind,
    color: nodeColor(node),
    width: NODE_W,
    height: NODE_H,
  } as ReviewNodeProperties,
});

/* ============================ LogicFlow 节点模型 ============================ */
/** 自定义节点 Model：按节点类型着色、固定尺寸，节点名称由 LogicFlow 内置文本渲染 */
class ReviewNodeModel extends RectNodeModel<ReviewNodeProperties> {
  setAttributes() {
    super.setAttributes();
    this.radius = 8;
    this.minWidth = NODE_W;
    this.maxWidth = NODE_W;
    this.minHeight = NODE_H;
    this.maxHeight = NODE_H;
    this.textHeight = 32;
  }

  getNodeStyle() {
    const style = super.getNodeStyle();
    const { kind, color } = this.properties;
    style.radius = 8;
    style.strokeWidth = 1.6;
    if (kind === "start") {
      style.fill = "#e9f9f0";
      style.stroke = "#4ade80";
    } else if (kind === "end") {
      style.fill = "#f3f4f6";
      style.stroke = "#b6bdc7";
    } else {
      style.fill = "#f7faff";
      style.stroke = color ?? "#9dbcf7";
    }
    if (this.isSelected) {
      // 选中态不用外框表达，直接让节点本身描边高亮（与离线开发画布一致）
      style.stroke = "#409eff";
      style.strokeWidth = 3;
    }
    return style;
  }

  /** 选中 / 悬浮时 LogicFlow 会额外画一层 outline，这里返回透明样式，选中效果只由节点自身高亮表达 */
  getOutlineStyle() {
    return { fill: "none", stroke: "transparent", strokeWidth: 0 };
  }

  getTextStyle() {
    const style = super.getTextStyle();
    style.fontSize = 12;
    style.color = "#374151";
    style.overflowMode = "autoWrap";
    style.textWidth = NODE_W - 20;
    style.lineHeight = 1.3;
    return style;
  }
}

/** 自定义节点 View：复用内置矩形节点渲染
 *  置为 false 以便 LogicFlow 自动包裹 mobx observer，从而响应属性变化 */
class ReviewNodeView extends RectNode {}
ReviewNodeView.isObserved = false;

/* ============================ 节点右键菜单 ============================ */
/**
 * 只读视图里唯一可用的节点操作：「查看脚本」。
 *
 * <p>审核左侧树只挂「有自己提交单」的节点（流程级提交时节点不在树上），所以脚本入口放在画布节点上：
 * 右键任务节点 → 查看脚本 → 由父组件弹窗展示（内容取提交快照，审核看的就是提交时点的那一版）。
 * 开始 / 结束是画布保留节点（不落库、没有脚本），不给菜单。
 */
const MENU_WIDTH = 132;
const MENU_HEIGHT = 40;
const canvasWrapRef = ref<HTMLDivElement>();
const contextMenu = ref({ visible: false, x: 0, y: 0, nodeId: "" });

const contextMenuNode = computed(
  () => props.nodes.find((node) => node.id === contextMenu.value.nodeId) ?? null,
);

const closeContextMenu = () => {
  if (contextMenu.value.visible) contextMenu.value.visible = false;
};

/** 打开节点右键菜单：把鼠标位置换算成相对画布的坐标并收敛在画布内 */
const openContextMenu = (node: ReviewFlowNode, clientX: number, clientY: number) => {
  if (node.kind !== "task") {
    closeContextMenu();
    return;
  }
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
    nodeId: node.id,
  };
};

/** 菜单：查看脚本（脚本读取与弹窗展示由父组件负责） */
const handleViewScript = () => {
  const node = contextMenuNode.value;
  closeContextMenu();
  if (!node || node.kind !== "task") return;
  emit("viewScript", node.id);
};

/* ============================ 画布 ============================ */
const canvasRef = ref<HTMLDivElement>();
let lf: LogicFlow | null = null;

/** 初始化只读画布并渲染流程图 */
const initFlow = () => {
  if (!canvasRef.value) return;
  lf = new LogicFlow({
    container: canvasRef.value,
    grid: {
      size: 18,
      visible: true,
      type: "dot",
      config: { color: "#e9edf4", thickness: 1 },
    },
    edgeType: "bezier",
    // 审核视图只读：关闭编辑、快捷键、锚点
    isSilentMode: true,
    hideAnchors: true,
    textEdit: false,
    adjustEdge: false,
    allowRotate: false,
    allowResize: false,
    history: false,
    keyboard: { enabled: false },
    style: {
      baseEdge: { stroke: "#b9c2cf", strokeWidth: 1.6 },
      bezier: { stroke: "#b9c2cf", strokeWidth: 1.6 },
    },
  });
  lf.register({ type: "review-node", view: ReviewNodeView, model: ReviewNodeModel });
  // 节点右键：Readonly 画布也能拿到 node:contextmenu（LogicFlow 已在内部 preventDefault）
  lf.on("node:contextmenu", ({ data, e }) => {
    const node = props.nodes.find((item) => item.id === data.id);
    if (node) openContextMenu(node, e.clientX, e.clientY);
  });
  // 点节点 / 点空白：关掉菜单（与离线开发画布同一套交互）
  lf.on("node:click", () => closeContextMenu());
  lf.on("blank:click", () => closeContextMenu());
  lf.on("blank:contextmenu", () => closeContextMenu());
};

/**
 * 用接口数据渲染画布（切换流程 / 数据晚于挂载返回时都会重渲染）。
 * 连线两端都必须存在于节点集合中，否则 LogicFlow 会因找不到端点报错。
 */
const renderGraph = () => {
  if (!lf) return;
  const nodes = props.nodes.map(toNodeConfig);
  const ids = new Set(nodes.map((node) => node.id));
  lf.render({
    nodes,
    edges: props.edges
      .filter(([from, to]) => ids.has(from) && ids.has(to))
      .map(([from, to]) => ({
        type: "bezier",
        sourceNodeId: from,
        targetNodeId: to,
      })),
  });
  // 等渲染完成再自适应缩放，保证流程图完整可见
  requestAnimationFrame(() => lf?.fitView(20, 20));
};

onMounted(() => {
  initFlow();
  renderGraph();
  // 点击页面其它区域也关闭菜单（画布内的事件由 LogicFlow 处理）
  document.addEventListener("click", closeContextMenu);
});

/** 接口数据到达 / 切换流程后重建视图 */
watch(
  () => [props.nodes, props.edges] as const,
  () => nextTick(renderGraph),
);

onBeforeUnmount(() => {
  document.removeEventListener("click", closeContextMenu);
  lf?.destroy();
  lf = null;
});
</script>

<template>
  <div class="odr-flow">
    <div class="odr-flow-toolbar">
      <div class="odr-flow-title">
        <ss:HIcon color="#409eff" :size="16"><Share /></ss:HIcon>
        <span class="odr-flow-name">{{ flow.name }}</span>
        <ss:HTag size="small" type="info">DAG 作业流程</ss:HTag>
        <span
          class="odr-schedule"
          :class="{ 'is-none': !flow.schedule }"
          title="调度Cron表达式"
        >
          <ss:HIcon :size="13"><Clock /></ss:HIcon>
          {{ flow.schedule || "未配置" }}
        </span>
      </div>
      <div class="odr-flow-actions">
        <ss:HButton size="small" @click="emit('run', flow.name)">
          <ss:HIcon><VideoPlay /></ss:HIcon>
          运行
        </ss:HButton>
        <ss:HButton
          v-if="canAudit"
          size="small"
          type="success"
          @click="emit('approve', flow.name)"
        >
          <ss:HIcon><CircleCheck /></ss:HIcon>
          通过
        </ss:HButton>
        <ss:HButton
          v-if="canAudit"
          size="small"
          type="danger"
          @click="emit('reject', flow.name)"
        >
          <ss:HIcon><CircleClose /></ss:HIcon>
          驳回
        </ss:HButton>
      </div>
    </div>
    <div ref="canvasWrapRef" class="odr-flow-canvas-wrap">
      <div
        ref="canvasRef"
        v-loading="loading"
        class="odr-flow-canvas"
        element-loading-text="流程定义加载中…"
      ></div>
      <!-- 节点右键菜单（只读视图的唯一节点操作：查看脚本） -->
      <div
        v-if="contextMenu.visible"
        class="odr-node-menu"
        :style="{ left: `${contextMenu.x}px`, top: `${contextMenu.y}px` }"
        @click.stop
      >
        <div class="odr-node-menu-item" @click="handleViewScript">
          <ss:HIcon :size="14"><Document /></ss:HIcon>
          查看脚本
        </div>
      </div>
    </div>
    <!-- 流程还没有节点：接口返回空时给出明确提示，避免空白画布 -->
    <div v-if="!hasGraph && !loading" class="odr-flow-empty">
      <ss:HIcon :size="40"><Share /></ss:HIcon>
      <p>该流程暂无节点，请在离线开发页维护流程后再提交审核</p>
    </div>
  </div>
</template>

<style scoped>
.odr-flow {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 4px;
}

.odr-flow-toolbar {
  display: flex;
  flex: 0 0 48px;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  height: 48px;
  padding: 0 14px;
  border-bottom: 1px solid var(--default-border);
}

.odr-flow-title {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.odr-flow-name {
  overflow: hidden;
  font-size: 14px;
  font-weight: 600;
  color: var(--art-gray-900);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.odr-schedule {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 10px;
  font-size: 12.5px;
  color: #475569;
  white-space: nowrap;
  background-color: #f1f5f9;
  border: 1px solid #e2e8f0;
  border-radius: 5px;
}

.odr-schedule.is-none {
  color: #94a3b8;
  background-color: #f8fafc;
}

.odr-flow-actions {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  /* gap: 8px; */
}

/* 画布容器：LogicFlow 自己会清空 canvasRef 的 innerHTML，右键菜单挂在它的父层，避免被清掉 */
.odr-flow-canvas-wrap {
  position: relative;
  flex: 1;
  min-height: 0;
}

.odr-flow-canvas {
  width: 100%;
  height: 100%;
  background-color: #fdfefe;
}

/* 节点右键菜单：样式与离线开发画布保持一致 */
.odr-node-menu {
  position: absolute;
  z-index: 20;
  min-width: 120px;
  padding: 4px;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 6px;
  box-shadow: 0 4px 14px rgb(15 23 42 / 12%);
}

.odr-node-menu-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 7px 10px;
  font-size: 13px;
  color: var(--art-gray-900);
  cursor: pointer;
  border-radius: 4px;
}

.odr-node-menu-item:hover {
  color: var(--el-color-primary);
  background-color: #f2f7ff;
}

/* 空态：与画布同区域，提示接口未返回节点 */
.odr-flow-empty {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-height: 0;
  font-size: 13px;
  color: #94a3b8;
}

.odr-flow-empty p {
  margin: 0;
}

:deep(.lf-graph) {
  height: 100%;
}

/* 只读审核视图：兜底隐藏节点锚点 */
:deep(.lf-anchor),
:deep(.lf-node-anchor),
:deep(.lf-anchor-group) {
  display: none;
}

/* LogicFlow 自身样式未引入时，点击节点浏览器会给 SVG 节点加默认 focus 黑框，这里禁用；
   选中效果改由节点描边高亮（ReviewNodeModel.getNodeStyle）表达，与离线开发画布一致 */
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
</style>
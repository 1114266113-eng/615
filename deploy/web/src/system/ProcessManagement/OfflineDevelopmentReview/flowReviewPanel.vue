<script lang="ts" setup>
import { onBeforeUnmount, onMounted, ref } from "vue";
import LogicFlow, { RectNode, RectNodeModel } from "@logicflow/core";
import {
  CircleCheck,
  CircleClose,
  Clock,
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

defineProps<{
  /** 当前审核的作业流程 */
  flow: { id: string; name: string; schedule?: string };
}>();

const emit = defineEmits<{
  run: [name: string];
  approve: [name: string];
  reject: [name: string];
}>();

/** 节点类型描边色：与左侧节点类型 / 设计稿保持一致 */
const TYPE_COLOR: Record<string, string> = {
  hive: "#d97706",
  sparksql: "#ea580c",
  pyspark: "#7c3aed",
  python: "#2563eb",
  hive_ddl: "#0891b2",
  sync: "#059669",
  unstructured_sync: "#db2777",
  shell: "#6b7280",
};

const NODE_W = 150;
const NODE_H = 48;

const FLOW_NODES: ReviewFlowNode[] = [
  { id: "start", label: "开始", kind: "start", x: 40, y: 140 },
  { id: "ods", label: "ODS 数据抽取", kind: "task", type: "hive", x: 230, y: 140 },
  { id: "dwd_o", label: "DWD 订单明细清洗", kind: "task", type: "sparksql", x: 420, y: 40 },
  { id: "dwd_u", label: "DWD 用户维度加工", kind: "task", type: "pyspark", x: 420, y: 240 },
  { id: "adm", label: "ADM 汇总指标计算", kind: "task", type: "sparksql", x: 610, y: 140 },
  { id: "end", label: "结束", kind: "end", x: 800, y: 140 },
];

const FLOW_EDGES: [string, string][] = [
  ["start", "ods"],
  ["ods", "dwd_o"],
  ["ods", "dwd_u"],
  ["dwd_o", "adm"],
  ["dwd_u", "adm"],
  ["adm", "end"],
];

const nodeColor = (node: ReviewFlowNode) =>
  node.kind === "start"
    ? "#4ade80"
    : node.kind === "end"
      ? "#b6bdc7"
      : (TYPE_COLOR[node.type ?? ""] ?? "#9dbcf7");

/** 画布节点：中心坐标 = 左上角坐标 + 半个宽高 */
const toNodeConfig = (node: ReviewFlowNode) => ({
  id: node.id,
  type: "review-node",
  x: node.x + NODE_W / 2,
  y: node.y + NODE_H / 2,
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
    return style;
  }

  getTextStyle() {
    const style = super.getTextStyle();
    style.fontSize = 13;
    style.color = "#374151";
    style.overflowMode = "ellipsis";
    style.textWidth = NODE_W - 16;
    return style;
  }
}

/** 自定义节点 View：复用内置矩形节点渲染
 *  置为 false 以便 LogicFlow 自动包裹 mobx observer，从而响应属性变化 */
class ReviewNodeView extends RectNode {}
ReviewNodeView.isObserved = false;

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
  lf.render({
    nodes: FLOW_NODES.map(toNodeConfig),
    edges: FLOW_EDGES.map(([from, to]) => ({
      type: "bezier",
      sourceNodeId: from,
      targetNodeId: to,
    })),
  });
};

onMounted(() => {
  initFlow();
  // 等容器完成布局后再自适应缩放，保证流程图完整可见
  requestAnimationFrame(() => lf?.fitView(20, 20));
});

onBeforeUnmount(() => {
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
        <span class="odr-schedule" :class="{ 'is-none': !flow.schedule }">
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
          size="small"
          type="success"
          @click="emit('approve', flow.name)"
        >
          <ss:HIcon><CircleCheck /></ss:HIcon>
          通过
        </ss:HButton>
        <ss:HButton
          size="small"
          type="danger"
          @click="emit('reject', flow.name)"
        >
          <ss:HIcon><CircleClose /></ss:HIcon>
          驳回
        </ss:HButton>
      </div>
    </div>
    <div ref="canvasRef" class="odr-flow-canvas"></div>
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

.odr-flow-canvas {
  flex: 1;
  min-height: 0;
  background-color: #fdfefe;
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
</style>
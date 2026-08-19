<template>
  <div class="workflow-instance-page">
    <!-- 左右分栏 -->
    <div class="page-body">
      <!-- 左侧区域 -->
      <div class="left-panel" :style="{ width: leftWidth + 'px' }">
        <!-- 顶部标签过滤 -->
        <el-tabs v-model="activeTab" class="filter-tabs">
          <el-tab-pane label="按名称" name="name" />
          <el-tab-pane label="按日期" name="date" />
          <el-tab-pane label="运行中" name="running" />
          <el-tab-pane label="子流程" name="subProcess" />
        </el-tabs>

        <!-- 工具栏 -->
        <div class="tree-toolbar">
          <el-tooltip content="刷新" placement="top">
            <el-button size="small" icon="Refresh" circle @click="refreshTree" />
          </el-tooltip>
          <el-tooltip content="全部展开" placement="top">
            <el-button size="small" icon="Expand" circle @click="expandAll" />
          </el-tooltip>
          <el-tooltip content="全部折叠" placement="top">
            <el-button size="small" icon="Shrink" circle @click="collapseAll" />
          </el-tooltip>
          <el-input
            v-model="treeKeyword"
            size="small"
            placeholder="搜索实例"
            clearable
            style="width: 130px"
          />
          <el-tooltip content="上一页" placement="top">
            <el-button size="small" icon="ArrowLeft" circle />
          </el-tooltip>
          <el-tooltip content="下一页" placement="top">
            <el-button size="small" icon="ArrowRight" circle />
          </el-tooltip>
        </div>

        <!-- 流程实例树 -->
        <el-tree
          ref="instanceTreeRef"
          :data="instanceTreeData"
          :filter-node-method="filterTreeNode"
          node-key="id"
          highlight-current
          default-expand-all
          @node-click="onTreeNodeClick"
          class="instance-tree"
        >
          <template #default="{ data }">
            <span class="tree-node-text" :class="data.statusClass">
              {{ data.label }}
            </span>
          </template>
        </el-tree>
      </div>

      <!-- 拖拽分隔条 -->
      <div class="resizer" @mousedown="startResize" />

      <!-- 右侧详情区域 -->
      <div class="right-panel">
        <h2 class="process-title">{{ currentProcessInfo.title }}</h2>

        <!-- BPMN 流程图画布 -->
        <div class="bpmn-canvas" v-loading="bpmnLoading">
          <div ref="bpmnRef" class="bpmn-container"></div>
        </div>

        <!-- 任务实例表格 -->
        <div class="table-wrap">
          <el-table
            :data="taskTableData"
            border
            stripe
            style="width: 100%"
            v-loading="taskLoading"
          >
            <el-table-column label="ID" prop="id" width="200" show-overflow-tooltip />
            <el-table-column label="任务名称" prop="taskName" width="110" />
            <el-table-column label="办理人" prop="assignee" width="140" />
            <el-table-column label="开始时间" prop="startTime" width="170" />
            <el-table-column label="结束时间" prop="endTime" width="170" />
            <el-table-column label="类型" prop="type" width="90" />
            <el-table-column label="备注信息" prop="remark" show-overflow-tooltip />
          </el-table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onBeforeUnmount, watch, nextTick } from "vue";
import { ElMessage } from "element-plus";
import BpmnJS from "bpmn-js/lib/Modeler";
import "bpmn-js/dist/assets/diagram-js.css";
import "bpmn-js/dist/assets/bpmn-font/css/bpmn.css";

// ========== 布局拖拽 ==========
const leftWidth = ref(320);
const startResize = (e: MouseEvent) => {
  const startX = e.clientX;
  const startW = leftWidth.value;
  const onMove = (ev: MouseEvent) => {
    const delta = ev.clientX - startX;
    leftWidth.value = Math.min(600, Math.max(220, startW + delta));
  };
  const onUp = () => {
    document.removeEventListener("mousemove", onMove);
    document.removeEventListener("mouseup", onUp);
  };
  document.addEventListener("mousemove", onMove);
  document.addEventListener("mouseup", onUp);
};

// ========== 左侧树 ==========
const activeTab = ref("name");
const treeKeyword = ref("");
const instanceTreeRef = ref<any>(null);

const instanceTreeData = ref([
  {
    id: "root",
    label: "流程实例树 [102(1-102)/102条]",
    children: [
      { id: "inst_001", label: "辅料管理-辅料出库", statusClass: "" },
      { id: "inst_002", label: "备品备件入库单流程", statusClass: "" },
      { id: "inst_003", label: "槽液管理-槽液加料管理", statusClass: "node-blue" },
      { id: "inst_004", label: "备品出库审批流程", statusClass: "" },
      { id: "inst_005", label: "槽液任务分析审核", statusClass: "node-pink" },
      { id: "inst_006", label: "成像仪全盘产品处理流程", statusClass: "node-red" },
      { id: "inst_007", label: "辅料管理-辅料入库", statusClass: "node-blue" },
      { id: "inst_008", label: "张三请假流程", statusClass: "" },
    ],
  },
]);

watch(treeKeyword, (val) => {
  instanceTreeRef.value?.filter(val);
});
const filterTreeNode = (value: string, data: any) => {
  if (!value) return true;
  return data.label?.includes(value);
};
const expandAll = () => {
  const nodes = instanceTreeRef.value?.store?.nodesMap || {};
  Object.values(nodes).forEach((n: any) => n.expanded && (n.expanded = true));
};
const collapseAll = () => {
  instanceTreeRef.value?.store?.root?.childNodes?.forEach((n: any) => {
    n.expanded = false;
  });
};
const refreshTree = () => {
  ElMessage.success("流程实例树已刷新");
};

// ========== 右侧详情 ==========
const currentProcessInfo = reactive({
  title: "辅料管理-辅料出库",
  instanceId: "inst_001",
});

const bpmnRef = ref<HTMLElement>();
let bpmnModeler: BpmnJS | null = null;
const bpmnLoading = ref(false);
const taskLoading = ref(false);

const taskTableData = ref<any[]>([]);

// ========== 模拟接口 ==========
// 实际项目替换为 axios 请求
const mockFetchProcessDetail = (instanceId: string) => {
  return new Promise<{ bpmnXml: string; tasks: any[]; title: string }>((resolve) => {
    setTimeout(() => {
      // 不同实例返回不同标题和任务
      const titleMap: Record<string, string> = {
        inst_001: "辅料管理-辅料出库",
        inst_002: "备品备件入库单流程",
        inst_003: "槽液管理-槽液加料管理",
        inst_004: "备品出库审批流程",
        inst_005: "槽液任务分析审核",
        inst_006: "成像仪全盘产品处理流程",
        inst_007: "辅料管理-辅料入库",
        inst_008: "张三请假流程",
      };
      resolve({
        title: titleMap[instanceId] || "流程实例",
        bpmnXml: sampleBpmnXml,
        tasks: [
          {
            id: "244704534709014528",
            taskName: "发起",
            assignee: "最高权限账号",
            startTime: "2026-06-26 16:08:27",
            endTime: "2026-06-26 16:08:27",
            type: "正常",
            remark: "",
            // 对应 bpmn 节点 id，用于高亮
            bpmnNodeId: "Activity_发起",
          },
          {
            id: "244704536441262080",
            taskName: "审批",
            assignee: "最高权限账号",
            startTime: "2026-06-26 16:08:28",
            endTime: "2026-06-26 16:08:31",
            type: "正常",
            remark: "",
            bpmnNodeId: "Activity_审批",
          },
        ],
      });
    }, 300);
  });
};

// 示例 BPMN XML（开始 -> 发起 -> 审批 -> 结束）
const sampleBpmnXml = `<?xml version="1.0" encoding="UTF-8"?>
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
  xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
  xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
  xmlns:di="http://www.omg.org/spec/DD/20100524/DI"
  id="Definitions_1" targetNamespace="http://bpmn.io/schema/bpmn">
  <bpmn:process id="Process_1" isExecutable="true">
    <bpmn:startEvent id="StartEvent_1" name="开始" />
    <bpmn:userTask id="Activity_发起" name="发起" />
    <bpmn:userTask id="Activity_审批" name="审批" />
    <bpmn:endEvent id="EndEvent_1" name="结束" />
    <bpmn:sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="Activity_发起" />
    <bpmn:sequenceFlow id="Flow_2" sourceRef="Activity_发起" targetRef="Activity_审批" />
    <bpmn:sequenceFlow id="Flow_3" sourceRef="Activity_审批" targetRef="EndEvent_1" />
  </bpmn:process>
  <bpmndi:BPMNDiagram id="BPMNDiagram_1">
    <bpmndi:BPMNPlane id="BPMNPlane_1" bpmnElement="Process_1">
      <bpmndi:BPMNShape id="StartEvent_1_di" bpmnElement="StartEvent_1">
        <dc:Bounds x="150" y="120" width="36" height="36" />
        <bpmndi:BPMNLabel><dc:Bounds x="155" y="160" width="26" height="14" /></bpmndi:BPMNLabel>
      </bpmndi:BPMNShape>
      <bpmndi:BPMNShape id="Activity_发起_di" bpmnElement="Activity_发起">
        <dc:Bounds x="240" y="98" width="100" height="80" />
      </bpmndi:BPMNShape>
      <bpmndi:BPMNShape id="Activity_审批_di" bpmnElement="Activity_审批">
        <dc:Bounds x="400" y="98" width="100" height="80" />
      </bpmndi:BPMNShape>
      <bpmndi:BPMNShape id="EndEvent_1_di" bpmnElement="EndEvent_1">
        <dc:Bounds x="560" y="120" width="36" height="36" />
        <bpmndi:BPMNLabel><dc:Bounds x="565" y="160" width="26" height="14" /></bpmndi:BPMNLabel>
      </bpmndi:BPMNShape>
      <bpmndi:BPMNEdge id="Flow_1_di" bpmnElement="Flow_1">
        <di:waypoint x="186" y="138" /><di:waypoint x="240" y="138" />
      </bpmndi:BPMNEdge>
      <bpmndi:BPMNEdge id="Flow_2_di" bpmnElement="Flow_2">
        <di:waypoint x="340" y="138" /><di:waypoint x="400" y="138" />
      </bpmndi:BPMNEdge>
      <bpmndi:BPMNEdge id="Flow_3_di" bpmnElement="Flow_3">
        <di:waypoint x="500" y="138" /><di:waypoint x="560" y="138" />
      </bpmndi:BPMNEdge>
    </bpmndi:BPMNPlane>
  </bpmndi:BPMNDiagram>
</bpmn:definitions>`;

// ========== bpmn-js 初始化 ==========
const initBpmn = () => {
  if (!bpmnRef.value) return;
  bpmnModeler = new BpmnJS({
    container: bpmnRef.value,
    // 只读模式，隐藏左侧工具栏
    keyboard: { bindTo: document },
  });
};

// 加载流程图并高亮已执行节点
const loadBpmn = async (xml: string, executedNodeIds: string[]) => {
  if (!bpmnModeler) return;
  bpmnLoading.value = true;
  try {
    await bpmnModeler.importXML(xml);
    const canvas: any = bpmnModeler.get("canvas");
    canvas.zoom("fit-viewport");

    // 清除旧高亮
    const elementRegistry: any = bpmnModeler.get("elementRegistry");
    elementRegistry.forEach((el: any) => {
      const gfx = elementRegistry.getGraphics(el);
      if (gfx) gfx.classList.remove("executed-node");
    });

    // 高亮已执行节点
    executedNodeIds.forEach((nodeId) => {
      const gfx = elementRegistry.getGraphics(nodeId);
      if (gfx) gfx.classList.add("executed-node");
    });
  } catch (err) {
    console.error("BPMN 渲染失败:", err);
    ElMessage.error("流程图渲染失败");
  } finally {
    bpmnLoading.value = false;
  }
};

// ========== 树节点点击：加载详情 ==========
const onTreeNodeClick = async (data: any) => {
  if (data.children) return; // 根节点不加载
  currentProcessInfo.instanceId = data.id;
  currentProcessInfo.title = data.label;

  taskLoading.value = true;
  try {
    const res = await mockFetchProcessDetail(data.id);
    currentProcessInfo.title = res.title;
    taskTableData.value = res.tasks;

    // 提取已执行节点 id
    const executedIds = res.tasks
      .map((t) => t.bpmnNodeId)
      .filter(Boolean) as string[];

    await nextTick();
    await loadBpmn(res.bpmnXml, executedIds);
  } finally {
    taskLoading.value = false;
  }
};

// ========== 生命周期 ==========
onMounted(async () => {
  initBpmn();
  // 默认选中第一条
  await nextTick();
  const firstNode = instanceTreeData.value[0].children?.[0];
  if (firstNode) {
    instanceTreeRef.value?.setCurrentKey(firstNode.id);
    onTreeNodeClick(firstNode);
  }
  window.addEventListener("resize", handleResize);
});

onBeforeUnmount(() => {
  window.removeEventListener("resize", handleResize);
  bpmnModeler?.destroy();
  bpmnModeler = null;
});

const handleResize = () => {
  const canvas: any = bpmnModeler?.get("canvas");
  canvas?.resize?.();
};
</script>

<style scoped>
.workflow-instance-page {
  height: calc(100vh - 119px);
  box-sizing: border-box;
  background: var(--default-bg-color);
}
.page-body {
  display: flex;
  height: 100%;
  overflow: hidden;
}

/* ========== 左侧 ========== */
.left-panel {
  background: var(--default-box-color);
  border-right: 1px solid var(--default-border);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  overflow: hidden;
}
.filter-tabs {
  flex-shrink: 0;
  padding: 0 8px;
}
.filter-tabs :deep(.el-tabs__item) {
  padding: 0 10px;
  font-size: 13px;
}
.tree-toolbar {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 8px;
  flex-shrink: 0;
  border-top: 1px solid var(--default-border);
  border-bottom: 1px solid var(--default-border);
}
.instance-tree {
  flex: 1;
  overflow-y: auto;
  padding: 8px 4px;
}
.tree-node-text {
  font-size: 13px;
  color: var(--art-gray-800);
}
:deep(.node-blue) {
  color: #004fc4;
}
:deep(.node-pink) {
  color: #d84890;
}
:deep(.node-red) {
  color: #e53935;
}

/* ========== 拖拽条 ========== */
.resizer {
  width: 4px;
  cursor: col-resize;
  background: transparent;
  flex-shrink: 0;
  transition: background 0.2s;
}
.resizer:hover {
  background: var(--theme-color);
}

/* ========== 右侧 ========== */
.right-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 12px 16px;
  box-sizing: border-box;
  overflow: hidden;
}
.process-title {
  text-align: center;
  margin: 0 0 12px;
  font-size: 18px;
  font-weight: 600;
  color: var(--art-gray-900);
  flex-shrink: 0;
}
.bpmn-canvas {
  flex-shrink: 0;
  height: 300px;
  border: 1px solid var(--default-border);
  border-radius: 4px;
  margin-bottom: 12px;
  background: #fff;
  overflow: hidden;
}
.bpmn-container {
  width: 100%;
  height: 100%;
}
.table-wrap {
  flex: 1;
  min-height: 0;
  overflow: auto;
}

/* ========== bpmn 已执行节点高亮（全局样式，scoped 内用 :deep） ========== */
:deep(.executed-node .djs-visual > rect) {
  stroke: #52c41a !important;
  stroke-width: 3px !important;
}
:deep(.executed-node .djs-visual > circle) {
  stroke: #52c41a !important;
  stroke-width: 3px !important;
}
:deep(.executed-node .djs-visual > path) {
  stroke: #52c41a !important;
  stroke-width: 3px !important;
}
</style>
<script lang="ts" setup>
import { computed, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  ArrowRight,
  Box,
  Document,
  Folder,
  FolderOpened,
  Operation,
  Search,
  Share,
} from "@element-plus/icons-vue";
import FlowReviewPanel from "./flowReviewPanel.vue";
import ReviewEditor from "./reviewEditor.vue";
import TaskPropertyDialog from "./taskPropertyDialog.vue";

/* ============================ 类型定义 ============================ */
/** 数仓目录节点：project 项目 / folder 目录 / flow 作业流程 / node 离线开发节点 */
type ReviewNodeType = "project" | "folder" | "flow" | "node";

interface ReviewTreeNode {
  id: string;
  name: string;
  type: ReviewNodeType;
  /** 默认展开状态（仅项目 / 目录使用） */
  expanded?: boolean;
  /** 提交人（作业流程展示在名称右侧） */
  owner?: string;
  /** 执行频率（作业流程的调度周期） */
  schedule?: string;
  /** 离线开发节点的类型：决定代码编辑器使用的脚本语言 */
  nodeType?: string;
  children?: ReviewTreeNode[];
}

/* ============================ 静态数据 ============================ */
/** 数仓目录：项目 → 作业流程 → 离线开发节点三级；节点右侧的图标可打开任务属性弹窗 */
const TREE_DATA: ReviewTreeNode[] = [
  {
    id: "proj_default",
    name: "默认项目空间",
    type: "project",
    expanded: true,
    children: [
      {
        id: "ao",
        name: "AO数据整合",
        type: "flow",
        owner: "张伟",
        schedule: "每天 01:00",
        children: [
          {
            id: "task_ao_dwd",
            name: "ao_task数据整合",
            type: "node",
            nodeType: "hive",
          },
        ],
      },
      {
        id: "adm",
        name: "ADM汇总指标",
        type: "flow",
        owner: "李娜",
        schedule: "每天 02:30",
        children: [
          {
            id: "task_ao_adm",
            name: "ao_task数据入库",
            type: "node",
            nodeType: "sparksql",
          },
        ],
      },
    ],
  },
  {
    id: "proj_finance",
    name: "财务数据域",
    type: "project",
    expanded: false,
    children: [
      {
        id: "fin_daily",
        name: "财务日账单核对",
        type: "flow",
        owner: "王强",
        schedule: "每月 1 日 06:00",
        children: [],
      },
    ],
  },
  {
    id: "proj_hr",
    name: "人力资源数据域",
    type: "project",
    expanded: false,
    children: [
      {
        id: "hr_sync",
        name: "人事异动数据同步",
        type: "flow",
        owner: "刘敏",
        schedule: "每小时 00 分",
        children: [],
      },
    ],
  },
];

/* ============================ 页面状态 ============================ */
/** 左侧目录树搜索关键字 */
const filterWord = ref("");
/** 当前激活的目录节点（决定右侧内容区展示作业流程还是代码编辑器） */
const activeId = ref("ao");
/** 目录树当前高亮的节点 */
const selectedId = ref("ao");
/** 已展开的项目 / 目录节点 id */
const expandedIds = ref<string[]>(["proj_default"]);
/** 变更展开状态时强制重建树，让 default-expanded-keys 生效 */
const treeKey = ref(0);

/* ============================ 目录树工具 ============================ */
/** 递归查找节点 */
const findNode = (id: string, nodes: ReviewTreeNode[] = TREE_DATA): ReviewTreeNode | null => {
  for (const node of nodes) {
    if (node.id === id) return node;
    if (node.children) {
      const hit = findNode(id, node.children);
      if (hit) return hit;
    }
  }
  return null;
};

/** 从根到目标节点的路径（用于面包屑） */
const findPath = (
  id: string,
  nodes: ReviewTreeNode[] = TREE_DATA,
  path: ReviewTreeNode[] = [],
): ReviewTreeNode[] => {
  for (const node of nodes) {
    const next = [...path, node];
    if (node.id === id) return next;
    if (node.children) {
      const hit = findPath(id, node.children, next);
      if (hit.length) return hit;
    }
  }
  return [];
};

/** 按关键字过滤目录树（父节点命中或存在命中的子节点则保留） */
const filterTree = (nodes: ReviewTreeNode[], keyword: string): ReviewTreeNode[] => {
  const result: ReviewTreeNode[] = [];
  nodes.forEach((node) => {
    const children = filterTree(node.children ?? [], keyword);
    if (node.name.toLowerCase().includes(keyword)) {
      result.push({ ...node });
    } else if (children.length) {
      result.push({ ...node, children });
    }
  });
  return result;
};

/** 目录树渲染数据：过滤后直接使用，离线开发节点作为第三级展示（任务属性入口挂在它上面） */
const displayTree = computed(() =>
  filterTree(TREE_DATA, filterWord.value.trim().toLowerCase()),
);

/** 展开的节点：搜索时全部展开，便于看到命中的流程 */
const expandedKeys = computed<string[]>(() => {
  if (!filterWord.value.trim()) return expandedIds.value;
  const ids: string[] = [];
  const walk = (nodes: ReviewTreeNode[]) => {
    nodes.forEach((node) => {
      ids.push(node.id);
      if (node.children) walk(node.children);
    });
  };
  walk(displayTree.value);
  return ids;
});

const isExpanded = (id: string) => expandedIds.value.includes(id);

/** 展开 / 收起项目、目录 */
const toggleExpand = (id: string) => {
  expandedIds.value = isExpanded(id)
    ? expandedIds.value.filter((item) => item !== id)
    : [...expandedIds.value, id];
  treeKey.value += 1;
};

/** 点击目录树：项目 / 目录展开收起，流程 / 节点则打开右侧内容
 *  注意：HTreePanel 的 node-click 回调参数形如 `{ data }` */
const handleTreeNodeClick = ({ data }: { data: ReviewTreeNode }) => {
  if (data.type === "project" || data.type === "folder") {
    toggleExpand(data.id);
    return;
  }
  selectedId.value = data.id;
  activeId.value = data.id;
};

/* ============================ 右侧内容 ============================ */
const activeNode = computed(() => findNode(activeId.value));
/** 作业流程节点：展示只读 DAG 审核视图 */
const activeFlow = computed(() =>
  activeNode.value?.type === "flow" ? activeNode.value : null,
);
/** 离线开发节点：展示代码编辑器 */
const activeScript = computed(() =>
  activeNode.value?.type === "node" ? activeNode.value : null,
);
/** 面包屑路径 */
const crumbPath = computed(() =>
  activeNode.value ? findPath(activeNode.value.id) : [],
);

/** 树节点图标：项目 / 目录为文件夹，流程为流程图，节点为代码文件 */
const treeIcon = (type: ReviewNodeType) =>
  type === "flow" ? Share : type === "node" ? Document : Folder;
const treeIconColor = (type: ReviewNodeType) =>
  type === "flow" ? "#8b5cf6" : type === "node" ? "#10b981" : "#f0b429";

/* ============================ 审核操作 ============================ */
const handleRun = (name: string) => {
  ElMessage.success(`开始运行：${name}`);
};

const handleApprove = (name: string) => {
  ElMessage.success(`「${name}」已通过审核`);
};

/** 驳回：填写原因（选填）后提示，取消则不做任何处理 */
const handleReject = async (name: string) => {
  try {
    const result = (await ElMessageBox.prompt(
      "请输入驳回原因（选填）",
      `驳回「${name}」`,
      {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        inputPlaceholder: "选填，最多 200 字",
        inputValidator: () => true,
      },
    )) as { value?: string };
    const reason = result?.value ?? "";
    ElMessage.success(`「${name}」已驳回${reason ? `：${reason}` : ""}`);
  } catch {
    // 取消驳回
  }
};

/* ============================ 任务属性弹窗 ============================ */
const propRef = ref();
const propVisible = ref(false);

/** 打开任务属性弹窗：优先使用树节点（节点右侧图标点击），否则退回当前激活节点（页头按钮） */
const handleOpenProperty = (node?: ReviewTreeNode) => {
  const target = node ?? activeNode.value;
  propRef.value?.open({ name: target?.name, nodeType: target?.nodeType });
};
</script>

<template>
  <ss:HViewPort
    class="h-offline-review-container"
    :gap="10"
    layout="border"
    :border="false"
  >
    <!-- 左侧：数仓目录 -->
    <template #west>
      <div :attrs="{ width: 288 }" class="odr-tree-panel">
        <ss:HInput
          v-model="filterWord"
          placeholder="搜索目录 / 节点"
          clearable
          class="odr-search"
        >
          <template #prefix>
            <ss:HIcon><Search /></ss:HIcon>
          </template>
        </ss:HInput>
        <div class="odr-tree-body">
          <ss:HTreePanel
            :key="treeKey"
            :tree-data="displayTree"
            :tree-props="{ label: 'name', children: 'children' }"
            node-key="id"
            :default-expanded-keys="expandedKeys"
            :current-node-key="selectedId"
            :highlight-current="true"
            :border="false"
            @node-click="handleTreeNodeClick"
          >
            <template #default="{ data }">
              <span class="odr-tree-node">
                <ss:HIcon :color="treeIconColor(data.type)" :size="15">
                  <FolderOpened
                    v-if="data.type === 'project' && isExpanded(data.id)"
                  />
                  <component v-else :is="treeIcon(data.type)" />
                </ss:HIcon>
                <span class="odr-tree-label" :title="data.name">
                  {{ data.name }}
                </span>
                <span
                  v-if="data.type === 'flow' && data.owner"
                  class="odr-tree-owner"
                >
                  {{ data.owner }}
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
            <span
              class="odr-crumb-item"
              :class="{ 'is-current': index === crumbPath.length - 1 }"
            >
              {{ item.name }}
            </span>
            <ss:HIcon
              v-if="index < crumbPath.length - 1"
              class="odr-crumb-sep"
              :size="10"
            >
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
          @run="handleRun"
          @approve="handleApprove"
          @reject="handleReject"
        />
        <!-- 离线开发节点：代码编辑器 -->
        <ReviewEditor
          v-else-if="activeScript"
          :key="activeScript.id"
          :name="activeScript.name"
          :node-type="activeScript.nodeType"
          @approve="handleApprove"
          @reject="handleReject"
        />
        <!-- 未选中任何节点 -->
        <div v-else class="odr-empty">
          <ss:HIcon :size="46"><Box /></ss:HIcon>
          <p>请从左侧选择一个作业流程或离线开发节点</p>
        </div>
      </div>
    </div>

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
}

.odr-tree-label {
  flex: 1;
  overflow: hidden;
  font-size: 13px;
  color: var(--art-gray-900);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.odr-tree-owner {
  flex: 0 0 auto;
  padding: 0 8px;
  font-size: 12px;
  line-height: 18px;
  color: #909399;
  background-color: #f3f4f6;
  border: 1px solid #e9eaec;
  border-radius: 10px;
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

.h-offline-review-container :deep(.lf-anchor),
.h-offline-review-container :deep(.lf-node-anchor),
.h-offline-review-container :deep(.lf-anchor-group) {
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
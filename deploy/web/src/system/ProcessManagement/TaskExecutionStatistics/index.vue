<script lang="ts" setup>
import { computed, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { Download, Link, RefreshLeft, Search } from "@element-plus/icons-vue";
import ProjectPieChart from "./projectPieChart.vue";
import TaskBarChart from "./taskBarChart.vue";
import DetailTrendChart from "./detailTrendChart.vue";

/* ============================ 类型定义 ============================ */
interface Project {
  id: string;
  name: string;
  color: string;
}

interface TaskStat {
  id: string;
  name: string;
  projectId: string;
  /** 执行次数 */
  execCount: number;
  /** 成功次数 */
  successCount: number;
  /** 平均耗时（秒） */
  avgDur: number;
  /** 产出数据量 */
  outputRows: number;
  /** 失败数据量 */
  failedRows?: number;
}

interface DetailRecord {
  batchId: string;
  project: string;
  projectId: string;
  task: string;
  taskId: string;
  status: "success" | "failed";
  startTime: string;
  duration: number;
  readRows: number;
  writeRows: number;
  failedRows: number;
}

type LinkType = "project" | "task" | "batch";

/* ============================ 模拟数据 ============================ */
const PROJECTS: Project[] = [
  { id: "p1", name: "科研生产部", color: "#3b82f6" },
  { id: "p2", name: "流程与信息化部", color: "#8b5cf6" },
  { id: "p3", name: "总装厂", color: "#10b981" },
  { id: "p4", name: "部装厂", color: "#f59e0b" },
];

const TASKS: TaskStat[] = [
  { id: "t1", name: "AO数据整合", projectId: "p1", execCount: 168, successCount: 165, avgDur: 270, outputRows: 11800000 },
  { id: "t2", name: "ADM汇总指标", projectId: "p1", execCount: 168, successCount: 160, avgDur: 372, outputRows: 3200000, failedRows: 120 },
  { id: "t3", name: "DWD订单明细清洗", projectId: "p1", execCount: 168, successCount: 168, avgDur: 502, outputRows: 31000000 },
  { id: "t4", name: "财务日账单核对", projectId: "p2", execCount: 31, successCount: 31, avgDur: 138, outputRows: 780000 },
  { id: "t5", name: "人事异动同步", projectId: "p2", execCount: 168, successCount: 155, avgDur: 225, outputRows: 120000, failedRows: 450 },
  { id: "t6", name: "生产计划下发", projectId: "p3", execCount: 14, successCount: 12, avgDur: 90, outputRows: 32000, failedRows: 2800 },
  { id: "t7", name: "物料库存同步", projectId: "p3", execCount: 168, successCount: 166, avgDur: 110, outputRows: 500000 },
  { id: "t8", name: "质量检验回写", projectId: "p4", execCount: 31, successCount: 28, avgDur: 200, outputRows: 80000, failedRows: 890 },
];

/** 生成执行明细记录（每个任务 15 条） */
const createDetails = (): DetailRecord[] => {
  const list: DetailRecord[] = [];
  let bid = 1;
  PROJECTS.forEach((project) => {
    TASKS.filter((task) => task.projectId === project.id).forEach((task) => {
      for (let i = 0; i < 15; i += 1) {
        const isFailed = i % 7 === 0 && (task.failedRows ?? 0) > 0;
        const date = new Date(2025, 0, 20 - i);
        list.push({
          batchId: `B${String(bid).padStart(6, "0")}`,
          project: project.name,
          projectId: project.id,
          task: task.name,
          taskId: task.id,
          status: isFailed ? "failed" : "success",
          startTime:
            date.toISOString().slice(0, 10) +
            " " +
            String(2 + (i % 4)).padStart(2, "0") +
            ":" +
            String(i % 60).padStart(2, "0"),
          duration: task.avgDur + (Math.random() * 60 - 30),
          readRows: Math.round(task.outputRows * (1 + Math.random() * 0.1)),
          writeRows: isFailed ? Math.round(task.outputRows * 0.6) : task.outputRows,
          failedRows: isFailed ? Math.round((task.failedRows ?? 0) * (0.5 + Math.random())) : 0,
        });
        bid += 1;
      }
    });
  });
  return list;
};

const DETAILS: DetailRecord[] = createDetails();

/* ============================ 筛选 ============================ */
const TIME_OPTIONS = [
  { label: "近 7 天", value: "7d" },
  { label: "近 30 天", value: "30d" },
  { label: "今日", value: "today" },
];
const STATUS_OPTIONS = [
  { label: "全部", value: "all" },
  { label: "成功", value: "success" },
  { label: "失败", value: "failed" },
];

const filterForm = reactive({ timeRange: "7d", status: "all" });

const applyFilter = () => {
  ElMessage.success("筛选已应用");
};

const resetFilter = () => {
  filterForm.timeRange = "7d";
  filterForm.status = "all";
  resetAll();
};

const handleExport = () => {
  ElMessage.info("导出功能开发中");
};

/* ============================ 联动状态 ============================ */
const linkState = reactive<{
  projectId: string | null;
  taskId: string | null;
  batchId: string | null;
}>({ projectId: null, taskId: null, batchId: null });

/** 联动提示条上的标签 */
const linkTags = computed(() => {
  const tags: { type: LinkType; label: string }[] = [];
  if (linkState.projectId) {
    const project = PROJECTS.find((item) => item.id === linkState.projectId);
    tags.push({ type: "project", label: `项目: ${project?.name ?? ""}` });
  }
  if (linkState.taskId) {
    const task = TASKS.find((item) => item.id === linkState.taskId);
    tags.push({ type: "task", label: `任务: ${task?.name ?? ""}` });
  }
  if (linkState.batchId) {
    tags.push({ type: "batch", label: `批次: ${linkState.batchId}` });
  }
  return tags;
});

/** 取消联动：按层级向下级联清除 */
const clearLink = (type: LinkType) => {
  if (type === "project") {
    linkState.projectId = null;
    linkState.taskId = null;
    linkState.batchId = null;
  }
  if (type === "task") {
    linkState.taskId = null;
    linkState.batchId = null;
  }
  if (type === "batch") {
    linkState.batchId = null;
  }
  resetPage();
};

const resetAll = () => {
  linkState.projectId = null;
  linkState.taskId = null;
  linkState.batchId = null;
  resetPage();
};

/* ============================ 图表数据 ============================ */
/** 项目维度：按项目汇总执行次数 */
const projectStats = computed(() =>
  PROJECTS.map((project) => ({
    ...project,
    execCount: TASKS.filter((task) => task.projectId === project.id).reduce(
      (sum, task) => sum + task.execCount,
      0,
    ),
  })).filter((project) => project.execCount > 0),
);

/** 任务维度：按成功率倒序 */
const barTasks = computed(() => {
  const list = linkState.projectId
    ? TASKS.filter((task) => task.projectId === linkState.projectId)
    : TASKS;
  return [...list]
    .sort((a, b) => b.successCount / b.execCount - a.successCount / a.execCount)
    .map((task) => {
      const project = PROJECTS.find((item) => item.id === task.projectId);
      return {
        id: task.id,
        name: task.name,
        rate: task.successCount / task.execCount,
        color: project?.color ?? "#3b82f6",
        projectName: project?.name ?? "",
      };
    });
});

/** 执行明细趋势：优先任务、其次项目，取最近 30 条 */
const trendPoints = computed(() => {
  let list = DETAILS;
  if (linkState.taskId) list = list.filter((item) => item.taskId === linkState.taskId);
  else if (linkState.projectId) list = list.filter((item) => item.projectId === linkState.projectId);
  return list.slice(0, 30);
});

const projectName = computed(
  () => PROJECTS.find((item) => item.id === linkState.projectId)?.name ?? "",
);
const taskName = computed(
  () => TASKS.find((item) => item.id === linkState.taskId)?.name ?? "",
);

/** 图表右上角提示文案 */
const taskHint = computed(() =>
  linkState.projectId ? `${projectName.value} · 点击柱子查看执行明细` : "点击柱子查看执行明细",
);
const detailHint = computed(() => {
  if (linkState.taskId) return `${taskName.value} · 点击点定位到表格`;
  if (linkState.projectId) return `${projectName.value} · 点击点定位到表格`;
  return "点击点定位到表格";
});

/* ============================ 明细表格 ============================ */
const page = ref(1);
const pageSize = ref(20);

/** 明细记录：优先批次、其次任务、再次项目，按时间倒序 */
const filteredDetails = computed(() => {
  let list = DETAILS;
  if (linkState.batchId) list = list.filter((item) => item.batchId === linkState.batchId);
  else if (linkState.taskId) list = list.filter((item) => item.taskId === linkState.taskId);
  else if (linkState.projectId) list = list.filter((item) => item.projectId === linkState.projectId);
  return [...list].sort((a, b) => b.startTime.localeCompare(a.startTime));
});

const pagedRows = computed(() =>
  filteredDetails.value.slice((page.value - 1) * pageSize.value, page.value * pageSize.value),
);

const resetPage = () => {
  page.value = 1;
};

/* ============================ 图表 / 表格交互 ============================ */
const selectProject = (id: string) => {
  if (linkState.projectId === id) {
    linkState.projectId = null;
  } else {
    linkState.projectId = id;
    linkState.taskId = null;
    linkState.batchId = null;
  }
  resetPage();
};

const selectTask = (id: string) => {
  if (linkState.taskId === id) {
    linkState.taskId = null;
  } else {
    linkState.taskId = id;
    linkState.batchId = null;
  }
  resetPage();
};

/** 选中批次：表格收敛为该批次记录并高亮 */
const selectBatch = (batchId: string) => {
  linkState.batchId = batchId;
  resetPage();
};

const rowClassName = ({ row }: { row: DetailRecord }) =>
  row.batchId === linkState.batchId ? "tes-row-highlight" : "";

const handleRowClick = (row: DetailRecord) => {
  selectBatch(row.batchId);
};

/** 每页条数变化后回到第一页 */
const handleSizeChange = () => {
  resetPage();
};
</script>

<template>
  <ss:HViewPort class="tes-container" layout="border" :border="false" :gap="10">
      <div class="tes-body">
        <!-- 筛选 -->
        <div class="tes-card tes-filter">
          <ss:HFormPanel :model="filterForm">
            <ss:HComboField
              v-model="filterForm.timeRange"
              label="时间范围"
              label-width="90px"
              :options="TIME_OPTIONS"
            />
            <ss:HComboField
              v-model="filterForm.status"
              label="执行状态"
              label-width="90px"
              :options="STATUS_OPTIONS"
            />
            <ss:HFormItem label-width="0px" style="width: 400px;">
              <ss:HButton type="primary" @click="applyFilter">
                <ss:HIcon><Search /></ss:HIcon>
                查询
              </ss:HButton>
              <ss:HButton @click="resetFilter">
                <ss:HIcon><RefreshLeft /></ss:HIcon>
                重置
              </ss:HButton>
              <ss:HButton @click="resetAll">
                <ss:HIcon><RefreshLeft /></ss:HIcon>
                重置联动
              </ss:HButton>
              <ss:HButton type="primary" plain @click="handleExport">
                <ss:HIcon><Download /></ss:HIcon>
                导出
              </ss:HButton>
            </ss:HFormItem>
          </ss:HFormPanel>
        </div>

        <!-- 联动提示条 -->
        <div v-if="linkTags.length" class="tes-link-bar">
          <ss:HIcon color="#2563eb" :size="14"><Link /></ss:HIcon>
          <span>当前联动：</span>
          <ss:HTag
            v-for="tag in linkTags"
            :key="tag.type"
            type="primary"
            effect="light"
            closable
            @close="clearLink(tag.type)"
          >
            {{ tag.label }}
          </ss:HTag>
        </div>

        <!-- 项目维度 / 任务维度 -->
        <div class="tes-chart-row">
          <div class="tes-card">
            <div class="tes-card-head">
              <h4>项目维度</h4>
              <span class="tes-card-sub">点击扇区下钻到任务</span>
            </div>
            <ProjectPieChart
              :stats="projectStats"
              :active-id="linkState.projectId"
              @select="selectProject"
            />
          </div>

          <div class="tes-card">
            <div class="tes-card-head">
              <h4>任务维度</h4>
              <span class="tes-card-sub">{{ taskHint }}</span>
            </div>
            <TaskBarChart
              :tasks="barTasks"
              :active-id="linkState.taskId"
              @select="selectTask"
            />
          </div>
        </div>

        <!-- 执行明细趋势 -->
        <div class="tes-card">
          <div class="tes-card-head">
            <h4>执行明细趋势</h4>
            <span class="tes-card-sub">{{ detailHint }}</span>
          </div>
          <DetailTrendChart
            :points="trendPoints"
            :active-id="linkState.batchId"
            @select="selectBatch"
          />
        </div>

        <!-- 执行明细记录 -->
        <div class="tes-card tes-grid-card">
          <div class="tes-card-head">
            <h4>执行明细记录</h4>
            <!-- <span class="tes-card-sub">共 {{ filteredDetails.length }} 条</span> -->
          </div>
          <ss:HGridPanel
            :data="pagedRows"
            border
            stripe
            :row-class-name="rowClassName"
            @row-click="handleRowClick"
            height="500px"
          >
            <ss:HGridColumn prop="batchId" label="批次ID" width="120" />
            <ss:HGridColumn prop="project" label="项目" width="140" />
            <ss:HGridColumn
              prop="task"
              label="任务"
              min-width="160"
              show-overflow-tooltip
            />
            <ss:HGridColumn prop="status" label="状态" width="100">
              <template #default="{ row }">
                <span class="tes-status-dot" :class="row.status"></span>
                {{ row.status === "success" ? "成功" : "失败" }}
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn prop="startTime" label="开始时间" width="150">
              <template #default="{ row }">
                <span class="tes-muted">{{ row.startTime }}</span>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn prop="duration" label="耗时" width="90" align="right">
              <template #default="{ row }">{{ Math.round(row.duration) }}s</template>
            </ss:HGridColumn>
            <ss:HGridColumn prop="readRows" label="读取" width="120" align="right">
              <template #default="{ row }">
                {{ row.readRows.toLocaleString() }}
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn prop="writeRows" label="写入" width="120" align="right">
              <template #default="{ row }">
                {{ row.writeRows.toLocaleString() }}
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn prop="failedRows" label="失败" width="100" align="right">
              <template #default="{ row }">
                <span :class="{ 'tes-failed': row.failedRows > 0 }">
                  {{ row.failedRows > 0 ? row.failedRows.toLocaleString() : "-" }}
                </span>
              </template>
            </ss:HGridColumn>

            <template #paging>
              <ss:HPagination
                v-model:current-page="page"
                v-model:page-size="pageSize"
                :page-sizes="[10, 20, 50]"
                :total="filteredDetails.length"
                layout="total, sizes, prev, pager, next"
                @size-change="handleSizeChange"
              />
            </template>
          </ss:HGridPanel>
        </div>
      </div>
    </ss:HViewPort>
</template>

<style scoped>
.tes-container {
  padding: 15px;
  box-sizing: border-box;
  height: calc(-119px + 100vh) !important;
  background-color: transparent;
}

.tes-container :deep(.h-panel-body) {
  background-color: transparent;
}

.tes-container :deep(.h-layout-border-center) {
  padding: 0;
}

/* 内容区：整体竖向滚动 */
.tes-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
  height: 100%;
  min-height: 0;
  overflow: auto;
}

.tes-card {
  padding: 14px 16px;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 6px;
}

.tes-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.tes-card-head h4 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--art-gray-900);
}

.tes-card-sub {
  font-size: 11px;
  color: #9ca3af;
}

.tes-filter {
  padding-bottom: 2px;
}

.tes-filter :deep(.h-form-panel) {
  height: 98px !important;
}

.tes-btn-wrapper {
  width: 100%;
  display: flex;
  justify-content: center;
  gap: 12px;
}

.tes-btn-wrapper :deep(.el-form-item__content) {
  justify-content: center;
  gap: 12px;
}

/* 联动提示条 */
.tes-link-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding: 8px 14px;
  font-size: 12px;
  color: #1e40af;
  background-color: #eff6ff;
  border: 1px solid #bfdbfe;
  border-radius: 6px;
}

/* 图表 */
.tes-chart-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

/* 表格卡片：HGridPanel 会在运行时把自身高度写死为 100%，
   本页内容区为自适应高度 + 整页滚动，需要还原为内容高度，
   否则表格与分页会在纵向 flex 布局中被压缩 */
.tes-grid-card :deep(.h-panel-grid-container),
.tes-grid-card :deep(.h-vbox-layout) {
  height: auto !important;
}

.tes-grid-card :deep(.h-vbox-cell) {
  flex: 0 0 auto !important;
  min-height: 0;
}

/* 表格 */
.tes-status-dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  margin-right: 6px;
  border-radius: 50%;
}

.tes-status-dot.success {
  background-color: #10b981;
}

.tes-status-dot.failed {
  background-color: #ef4444;
}

.tes-muted {
  font-size: 12px;
  color: #9ca3af;
}

.tes-failed {
  color: #dc2626;
}

/* el-table 行样式：高亮当前联动批次
   行经过 teleport/深层渲染，需要穿透作用域样式 */
.tes-container :deep(.tes-row-highlight) td {
  background-color: #fef9c3 !important;
}
</style>
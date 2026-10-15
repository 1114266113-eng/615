<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { Download, Link, RefreshLeft, Search } from "@element-plus/icons-vue";
import * as XLSX from "xlsx";
import FileSaver from "file-saver";
import ProjectPieChart from "./projectPieChart.vue";
import TaskBarChart from "./taskBarChart.vue";
import DetailTrendChart from "./detailTrendChart.vue";
import {
  EXPORT_ROW_LIMIT,
  queryProjectStat,
  queryRunDetailPage,
  queryRunExport,
  queryRunTrend,
  queryTaskStat,
  type RunExportRow,
  type StatQuery,
} from "./api";

/* ============================ 类型定义 ============================ */
/** 饼图 / 柱状图 / 趋势图的入参形状（与子组件 props 对齐） */
interface Project {
  id: string;
  name: string;
  color: string;
  execCount: number;
}

interface TaskStat {
  id: string;
  name: string;
  projectId: string;
  projectName: string;
  /** 柱色：继承所属项目配色 */
  color: string;
  /** 成功率 0~1 */
  rate: number;
}

interface TrendPoint {
  batchId: string;
  task: string;
  status: "success" | "failed";
  /** 耗时（秒） */
  duration: number;
  startTime: string;
}

/** 明细表格行 */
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

/** 项目配色：按接口返回顺序取色，任务继承所属项目颜色 */
const PALETTE = [
  "#3b82f6",
  "#8b5cf6",
  "#10b981",
  "#f59e0b",
  "#06b6d4",
  "#ef4444",
  "#84cc16",
  "#ec4899",
];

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

const pad2 = (value: number) => String(value).padStart(2, "0");
const formatDate = (date: Date) =>
  `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())}`;

/** 时间范围 → begin_time / end_time（都含当天，映射里对 end_time 做了 “< end + 1”） */
const dateRange = computed(() => {
  const today = new Date();
  const endTime = formatDate(today);
  if (filterForm.timeRange === "today") return { beginTime: endTime, endTime };
  const days = filterForm.timeRange === "30d" ? 30 : 7;
  const begin = new Date(today.getTime() - (days - 1) * 24 * 60 * 60 * 1000);
  return { beginTime: formatDate(begin), endTime };
});

/** 筛选条件（三条统计接口共用） */
const baseQuery = computed<StatQuery>(() => ({
  ...dateRange.value,
  runState: filterForm.status === "all" ? "" : filterForm.status,
}));

/* ============================ 接口数据 ============================ */
const projectRows = ref<Awaited<ReturnType<typeof queryProjectStat>>>([]);
const taskRows = ref<Awaited<ReturnType<typeof queryTaskStat>>>([]);
const trendRows = ref<Awaited<ReturnType<typeof queryRunTrend>>>([]);
const detailRows = ref<Awaited<ReturnType<typeof queryRunDetailPage>>["rows"]>([]);
const detailTotal = ref(0);

const loading = reactive({
  project: false,
  task: false,
  trend: false,
  detail: false,
  exporting: false,
});

/** 项目维度：按项目聚合执行次数 */
const loadProjectStat = async () => {
  loading.project = true;
  try {
    projectRows.value = await queryProjectStat(baseQuery.value);
  } catch {
    projectRows.value = [];
  } finally {
    loading.project = false;
  }
};

/** 任务维度：联动项目时只取该项目下的任务 */
const loadTaskStat = async () => {
  loading.task = true;
  try {
    taskRows.value = await queryTaskStat({
      ...baseQuery.value,
      projectId: linkState.projectId ?? "",
    });
  } catch {
    taskRows.value = [];
  } finally {
    loading.task = false;
  }
};

/** 明细趋势：最近 30 次执行（联动批次时仍按项目 / 任务口径看趋势） */
const loadTrend = async () => {
  loading.trend = true;
  try {
    trendRows.value = await queryRunTrend({
      ...baseQuery.value,
      projectId: linkState.projectId ?? "",
      taskId: linkState.taskId ?? "",
    });
  } catch {
    trendRows.value = [];
  } finally {
    loading.trend = false;
  }
};

/** 明细列表：分页由后端返回 count，前后端一起分页 */
const loadDetails = async () => {
  loading.detail = true;
  try {
    const { rows, total } = await queryRunDetailPage({
      ...baseQuery.value,
      projectId: linkState.projectId ?? "",
      taskId: linkState.taskId ?? "",
      runBatch: linkState.batchId ?? "",
      page: page.value,
      pageSize: pageSize.value,
    });
    detailRows.value = rows;
    detailTotal.value = total;
  } catch {
    detailRows.value = [];
    detailTotal.value = 0;
  } finally {
    loading.detail = false;
  }
};

/* ============================ 联动状态 ============================ */
const linkState = reactive<{
  projectId: string | null;
  taskId: string | null;
  batchId: string | null;
}>({ projectId: null, taskId: null, batchId: null });

const projectName = computed(
  () =>
    projectRows.value.find((row) => row.project_id === linkState.projectId)
      ?.project_name ?? "",
);
const taskName = computed(
  () =>
    taskRows.value.find((row) => row.task_id === linkState.taskId)?.task_name ??
    "",
);

/** 联动提示条上的标签 */
const linkTags = computed(() => {
  const tags: { type: LinkType; label: string }[] = [];
  if (linkState.projectId) {
    tags.push({
      type: "project",
      label: `项目: ${projectName.value || linkState.projectId}`,
    });
  }
  if (linkState.taskId) {
    tags.push({
      type: "task",
      label: `任务: ${taskName.value || linkState.taskId}`,
    });
  }
  if (linkState.batchId) {
    tags.push({ type: "batch", label: `批次: ${linkState.batchId}` });
  }
  return tags;
});

/** 取消联动：按层级向下级联清除，并刷新受影响的图与表 */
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
  void Promise.all([loadTaskStat(), loadTrend(), loadDetails()]);
};

/** 重置联动：清掉全部选中并整页刷新 */
const resetAll = () => {
  linkState.projectId = null;
  linkState.taskId = null;
  linkState.batchId = null;
  void reloadAll();
};

/* ============================ 图表数据 ============================ */
/** 项目配色：接口返回顺序即排序顺序 */
const colorOf = (projectId: string) => {
  const index = projectRows.value.findIndex(
    (row) => row.project_id === projectId,
  );
  return PALETTE[(index < 0 ? 0 : index) % PALETTE.length];
};

const projectStats = computed<Project[]>(() =>
  projectRows.value.map((row) => ({
    id: row.project_id,
    name: row.project_name,
    color: colorOf(row.project_id),
    execCount: row.exec_count,
  })),
);

/** 任务维度：按成功率倒序 */
const barTasks = computed<TaskStat[]>(() =>
  taskRows.value
    .map((row) => ({
      id: row.task_id,
      name: row.task_name,
      projectId: row.project_id,
      projectName: row.project_name,
      color: colorOf(row.project_id),
      rate: row.exec_count > 0 ? row.success_count / row.exec_count : 0,
    }))
    .sort((a, b) => b.rate - a.rate),
);

const trendPoints = computed<TrendPoint[]>(() =>
  trendRows.value.map((row) => ({
    batchId: row.run_batch,
    task: row.task_name,
    status: row.run_state === "success" ? "success" : "failed",
    duration: row.duration_sec,
    startTime: row.start_time,
  })),
);

/** 图表右上角提示文案 */
const taskHint = computed(() =>
  linkState.projectId
    ? `${projectName.value} · 点击柱子查看执行明细`
    : "点击柱子查看执行明细",
);
const detailHint = computed(() => {
  if (linkState.taskId) return `${taskName.value} · 点击点定位到表格`;
  if (linkState.projectId) return `${projectName.value} · 点击点定位到表格`;
  return "点击点定位到表格";
});

/* ============================ 明细表格 ============================ */
const page = ref(1);
const pageSize = ref(20);

/** 接口行 → 表格行 */
const detailTableRows = computed<DetailRecord[]>(() =>
  detailRows.value.map((row) => ({
    batchId: row.run_batch,
    project: row.project_name,
    projectId: row.project_id,
    task: row.task_name,
    taskId: row.task_id,
    status: row.run_state === "success" ? "success" : "failed",
    startTime: row.start_time,
    duration: row.duration_sec,
    readRows: row.read_rows,
    writeRows: row.write_rows,
    failedRows: row.fail_rows,
  })),
);

const resetPage = () => {
  page.value = 1;
};

/** 翻页：明细列表走后端分页 */
const handlePageChange = () => {
  void loadDetails();
};

/** 每页条数变化后回到第一页 */
const handleSizeChange = () => {
  resetPage();
  void loadDetails();
};

/* ============================ 图表 / 表格交互 ============================ */
const selectProject = (id: string) => {
  if (linkState.projectId === id) {
    linkState.projectId = null;
  } else {
    linkState.projectId = id;
    linkState.taskId = null;
  }
  linkState.batchId = null;
  resetPage();
  void Promise.all([loadTaskStat(), loadTrend(), loadDetails()]);
};

const selectTask = (id: string) => {
  if (linkState.taskId === id) {
    linkState.taskId = null;
  } else {
    linkState.taskId = id;
  }
  linkState.batchId = null;
  resetPage();
  void Promise.all([loadTrend(), loadDetails()]);
};

/** 选中批次：表格收敛为该批次记录并高亮 */
const selectBatch = (batchId: string) => {
  linkState.batchId = batchId;
  resetPage();
  void loadDetails();
};

const rowClassName = ({ row }: { row: DetailRecord }) =>
  row.batchId === linkState.batchId ? "tes-row-highlight" : "";

const handleRowClick = (row: DetailRecord) => {
  selectBatch(row.batchId);
};

/* ============================ 查询 / 重置 / 导出 ============================ */
/** 整页刷新：筛选条件变化后图表与明细一起重来 */
const reloadAll = async () => {
  resetPage();
  await Promise.all([
    loadProjectStat(),
    loadTaskStat(),
    loadTrend(),
    loadDetails(),
  ]);
};

const applyFilter = async () => {
  await reloadAll();
  const range =
    TIME_OPTIONS.find((item) => item.value === filterForm.timeRange)?.label ??
    "";
  ElMessage.success(`已按「${range}」查询`);
};

const resetFilter = async () => {
  filterForm.timeRange = "7d";
  filterForm.status = "all";
  linkState.projectId = null;
  linkState.taskId = null;
  linkState.batchId = null;
  await reloadAll();
};

/** 导出列：字段 → 表头 */
const EXPORT_COLUMNS: { key: keyof RunExportRow; title: string }[] = [
  { key: "run_batch", title: "批次ID" },
  { key: "project_name", title: "项目" },
  { key: "task_name", title: "任务" },
  { key: "run_state", title: "状态" },
  { key: "start_time", title: "开始时间" },
  { key: "end_time", title: "结束时间" },
  { key: "duration_sec", title: "耗时(秒)" },
  { key: "read_rows", title: "读取" },
  { key: "write_rows", title: "写入" },
  { key: "fail_rows", title: "失败" },
  { key: "error_msg", title: "错误信息" },
];

/**
 * 导出：按当前筛选 + 联动条件取全量明细（后端单次上限 5000 条），
 * 前端用 xlsx 生成表格文件，不落服务器文件。
 */
const handleExport = async () => {
  if (loading.exporting) return;
  loading.exporting = true;
  try {
    const rows = await queryRunExport({
      ...baseQuery.value,
      projectId: linkState.projectId ?? "",
      taskId: linkState.taskId ?? "",
      runBatch: linkState.batchId ?? "",
    });
    if (!rows.length) {
      ElMessage.warning("当前筛选条件下没有可导出的执行明细");
      return;
    }
    const sheetRows = rows.map((row) =>
      Object.fromEntries(
        EXPORT_COLUMNS.map((column) => [
          column.title,
          row[column.key] ?? "",
        ]),
      ),
    );
    const worksheet = XLSX.utils.json_to_sheet(sheetRows, {
      header: EXPORT_COLUMNS.map((column) => column.title),
    });
    const workbook = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(workbook, worksheet, "执行明细");
    const buffer = XLSX.write(workbook, { bookType: "xlsx", type: "array" });
    FileSaver.saveAs(
      new Blob([buffer], { type: "application/octet-stream" }),
      `任务执行明细_${formatDate(new Date())}.xlsx`,
    );
    if (rows.length >= EXPORT_ROW_LIMIT) {
      ElMessage.warning(
        `已导出 ${rows.length} 条（单次上限 ${EXPORT_ROW_LIMIT} 条），如需更早数据请缩小时间范围`,
      );
    } else {
      ElMessage.success(`已导出 ${rows.length} 条执行明细`);
    }
  } catch (error: any) {
    ElMessage.error(error?.message || "导出失败，请稍后重试");
  } finally {
    loading.exporting = false;
  }
};

onMounted(() => {
  void reloadAll();
});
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
              <ss:HButton
                type="primary"
                plain
                :loading="loading.exporting"
                @click="handleExport"
              >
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
          <div v-loading="loading.project" class="tes-card">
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

          <div v-loading="loading.task" class="tes-card">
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
        <div v-loading="loading.trend" class="tes-card">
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
            <span class="tes-card-sub">共 {{ detailTotal }} 条</span>
          </div>
          <ss:HGridPanel
            v-loading="loading.detail"
            :data="detailTableRows"
            border
            stripe
            :row-class-name="rowClassName"
            @row-click="handleRowClick"
            height="500px"
          >
            <ss:HGridColumn prop="batchId" label="批次ID" width="200" />
            <ss:HGridColumn prop="project" label="项目" width="140" />
            <ss:HGridColumn
              prop="task"
              label="任务"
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
                :total="detailTotal"
                layout="total, sizes, prev, pager, next"
                @size-change="handleSizeChange"
                @current-change="handlePageChange"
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

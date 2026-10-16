<script lang="ts" setup>
import { ref, reactive, computed } from "vue";
import { Search, RefreshLeft } from "@element-plus/icons-vue";
import request from "@/utils/http";

/* ============================ cron 下一次执行时间 ============================
 * 口径与「数据接入配置」一致：6 段「秒 分 时 日 月 周」，秒位固定 0（后端按分钟粒度扫描）。
 * 仅供展示，不参与调度。 */

/** 月/周字段的英文名（Spring CronExpression 支持） */
const CRON_MONTH_NAMES: Record<string, number> = { jan: 1, feb: 2, mar: 3, apr: 4, may: 5, jun: 6, jul: 7, aug: 8, sep: 9, oct: 10, nov: 11, dec: 12 };
const CRON_WEEK_NAMES: Record<string, number> = { sun: 0, mon: 1, tue: 2, wed: 3, thu: 4, fri: 5, sat: 6 };

/** 规范化：去多余空白、? 转 *、去掉第 7 位年份、秒位固定 0 */
const normalizeCron = (expr: any) => {
  const text = (expr === null || expr === undefined ? "" : String(expr)).trim().replace(/\s+/g, " ");
  if (!text) return "";
  const fields = text.split(" ");
  if (fields.length === 7) fields.pop();
  if (fields.length !== 6) return text;
  fields[0] = "0";
  return fields.map((field) => (field === "?" ? "*" : field)).join(" ");
};

/** 解析单段为取值数组：支持 *、单值、区间、步长、逗号列表与英文名；不支持 L/W/#（后端同样不支持） */
const parseCronField = (field: string, min: number, max: number, names?: Record<string, number>) => {
  const toNumber = (text: string) => {
    const key = text.trim().toLowerCase();
    if (names && names[key] !== undefined) return names[key];
    return /^\d+$/.test(key) ? Number(key) : null;
  };
  const values = new Set<number>();
  for (const rawItem of field.split(",")) {
    const item = rawItem.trim();
    const segments = item.split("/");
    if (!item || segments.length > 2) return null;
    const step = segments.length === 2 ? Number(segments[1]) : 1;
    if (!Number.isInteger(step) || step <= 0) return null;
    let from = min;
    let to = max;
    if (segments[0] !== "*") {
      const range = segments[0].split("-");
      if (range.length > 2) return null;
      const start = toNumber(range[0]);
      if (start === null || start < min || start > max) return null;
      from = start;
      if (range.length === 1) {
        to = segments.length === 2 ? max : start;
      } else {
        const end = toNumber(range[1]);
        if (end === null || end < min || end > max || end < start) return null;
        to = end;
      }
    }
    for (let value = from; value <= to; value += step) values.add(value);
  }
  return values.size ? Array.from(values).sort((a, b) => a - b) : null;
};

/** 计算 cron 下一次执行时间；非法表达式返回 null */
const nextCronTime = (expr: any): Date | null => {
  const text = normalizeCron(expr);
  if (!text) return null;
  const parts = text.split(" ");
  if (parts.length !== 6) return null;
  const ranges = [[0, 59], [0, 59], [0, 23], [1, 31], [1, 12], [0, 7]];
  const fields: number[][] = [];
  for (let i = 0; i < 6; i++) {
    const parsed = parseCronField(
      parts[i],
      ranges[i][0],
      ranges[i][1],
      i === 4 ? CRON_MONTH_NAMES : i === 5 ? CRON_WEEK_NAMES : undefined,
    );
    if (!parsed) return null;
    fields.push(parsed);
  }

  const matcher = {
    minutes: new Set(fields[1]),
    hours: new Set(fields[2]),
    days: new Set(fields[3]),
    months: new Set(fields[4]),
    weekdays: new Set(fields[5].map((value) => (value === 7 ? 0 : value))),
    domAny: parts[3] === "*",
    dowAny: parts[5] === "*",
  };
  const matchDay = (date: Date) => {
    if (matcher.domAny && matcher.dowAny) return true;
    const dom = matcher.days.has(date.getDate());
    const dow = matcher.weekdays.has(date.getDay());
    if (matcher.domAny) return dow;
    if (matcher.dowAny) return dom;
    return dom || dow; // 日与周都限定时按「任一匹配」（同 Unix cron）
  };

  const cursor = new Date();
  cursor.setSeconds(0, 0);
  cursor.setMinutes(cursor.getMinutes() + 1);
  const limitYear = cursor.getFullYear() + 5;
  while (cursor.getFullYear() <= limitYear) {
    if (!matcher.months.has(cursor.getMonth() + 1)) {
      cursor.setMonth(cursor.getMonth() + 1, 1);
      cursor.setHours(0, 0, 0, 0);
      continue;
    }
    if (!matchDay(cursor)) {
      cursor.setDate(cursor.getDate() + 1);
      cursor.setHours(0, 0, 0, 0);
      continue;
    }
    if (!matcher.hours.has(cursor.getHours())) {
      cursor.setHours(cursor.getHours() + 1, 0, 0, 0);
      continue;
    }
    if (!matcher.minutes.has(cursor.getMinutes())) {
      cursor.setMinutes(cursor.getMinutes() + 1);
      continue;
    }
    return new Date(cursor.getTime());
  }
  return null;
};

const pad = (value: number) => (value < 10 ? `0${value}` : `${value}`);
const formatDateTime = (date: Date) =>
  `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;

/** 已上线且配置了 cron 的任务才展示下一次执行时间 */
const resolveNextTime = (row: any) => {
  if (!row.cron_expr) return "-";
  if (String(row.publish_state) !== "1") return "未上线";
  const next = nextCronTime(row.cron_expr);
  return next ? formatDateTime(next) : "-";
};

const formatGatherMode = (mode: any) => {
  if (mode === "2") return "增量";
  if (mode === "0") return "全量（每次清空表）";
  return "全量（不清空表）";
};

/* ============================ 顶部：采集任务列表 ============================ */
const taskLoading = ref(false);
const taskList = ref<any[]>([]);
const taskPage = ref(1);
const taskPageSize = ref(10);
const selectedTask = ref<any>(null);

/* 查询条件：任务名称 / 资料集名称（后端 LIKE 匹配） */
const taskSearchForm = reactive({
  in_db_config_name: "",
  rescatalog_name: "",
});

const taskTotal = computed(() => taskList.value.length);
const taskRows = computed(() => {
  const start = (taskPage.value - 1) * taskPageSize.value;
  return taskList.value.slice(start, start + taskPageSize.value);
});

const loadTaskList = async () => {
  taskLoading.value = true;
  try {
    const res: any = await request.get({
      url: "/data/QueryDataForList.json",
      params: {
        dataId: "StructuredGather.selectDbConfigAll",
        in_db_config_name: taskSearchForm.in_db_config_name,
        rescatalog_name: taskSearchForm.rescatalog_name,
      },
    });
    taskList.value = (res || []).map((row: any) => ({
      ...row,
      next_time: resolveNextTime(row),
    }));
  } catch (e) {
    console.error("加载采集任务失败:", e);
  } finally {
    taskLoading.value = false;
  }
};

const handleTaskSearch = () => {
  taskPage.value = 1;
  loadTaskList();
};

const handleTaskReset = () => {
  taskSearchForm.in_db_config_name = "";
  taskSearchForm.rescatalog_name = "";
  taskPage.value = 1;
  loadTaskList();
};

const handleTaskPageChange = (val: number) => {
  taskPage.value = val;
};

/* ============================ 底部：采集记录 ============================ */
const recordLoading = ref(false);
const recordList = ref<any[]>([]);
const recordPage = ref(1);
const recordPageSize = ref(10);
const recordTotal = ref(0);

/** 标题跟随选中任务变化，未选中时只显示「采集记录」 */
const recordPanelTitle = computed(() =>
  selectedTask.value ? `采集记录（${selectedTask.value.in_db_config_name}）` : "采集记录",
);

const loadRecordList = async () => {
  if (!selectedTask.value) {
    recordList.value = [];
    recordTotal.value = 0;
    return;
  }
  recordLoading.value = true;
  try {
    const res: any = await request.get({
      url: "/data/GridData.json",
      params: {
        dataId: "StructuredGather.selectConfigRecord",
        in_db_config_id: selectedTask.value.in_db_config_id,
        start: recordPage.value,
        limit: recordPageSize.value,
      },
    });
    recordList.value = res?.data || [];
    recordTotal.value = res?.count || 0;
  } catch (e) {
    console.error("加载采集记录失败:", e);
  } finally {
    recordLoading.value = false;
  }
};

const handleTaskRowClick = (row: any) => {
  selectedTask.value = row;
  recordPage.value = 1;
  loadRecordList();
};

const handleRecordPageChange = (val: number) => {
  recordPage.value = val;
  loadRecordList();
};

const formatDuration = (val: number | undefined) => {
  if (val == null) return "-";
  if (val < 1000) return `${val} ms`;
  return `${(val / 1000).toFixed(2)} s`;
};

// 初始加载
loadTaskList();
</script>

<template>
  <ss:HViewPort
    class="h-gather-monitor-container"
    :border="false"
    layout="vbox"
    :gap="10"
  >
    <!-- 采集任务列表：标题栏下方即查询条件，点击任务行联动下方采集记录 -->
    <template #cell-0>
      <ss:HPanel
        :attrs="{ flex: 4 }"
        title="采集任务列表"
        :border="false"
        class="hpanel-box"
      >
        <div class="panel-body">
          <!-- 查询条件：任务名称 / 资料集名称
               此处刻意不用 ss:HFormPanel —— 它内部渲染的是 HPanel，
               库 CSS 里 .h-panel-body 自带 overflow:auto，嵌在面板体内必然出现滚动条；
               改用原生 Element Plus 表单可完全避开这个问题 -->
          <div class="task-query">
            <el-form :model="taskSearchForm" label-width="100px" class="query-form">
              <el-form-item label="任务名称">
                <el-input
                  v-model="taskSearchForm.in_db_config_name"
                  placeholder="请输入任务名称"
                  clearable
                  style="width: 240px"
                />
              </el-form-item>
              <el-form-item label="资料集名称">
                <el-input
                  v-model="taskSearchForm.rescatalog_name"
                  placeholder="请输入资料集名称"
                  clearable
                  style="width: 240px"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :icon="Search" @click="handleTaskSearch">
                  查询
                </el-button>
                <el-button :icon="RefreshLeft" @click="handleTaskReset">
                  重置
                </el-button>
              </el-form-item>
            </el-form>
          </div>
          <div class="table-box">
            <ss:HGridPanel
              v-loading="taskLoading"
              :data="taskRows"
              border
              stripe
              height="100%"
              highlight-current-row
              @row-click="handleTaskRowClick"
            >
              <ss:HGridColumn type="index" label="序号" width="60" align="center" />
              <ss:HGridColumn
                prop="in_db_config_name"
                label="任务名称"
                min-width="180"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="rescatalog_name"
                label="资料集名称"
                min-width="160"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.rescatalog_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="source_table_name"
                label="源表"
                min-width="140"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.source_table_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="target_table_name"
                label="目标表"
                min-width="140"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.target_table_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn prop="gather_mode" label="采集方式" width="130">
                <template #default="{ row }">
                  {{ formatGatherMode(row.gather_mode) }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn prop="cron_expr" label="定时规则" width="150" show-overflow-tooltip>
                <template #default="{ row }">
                  {{ row.cron_expr || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn prop="next_time" label="下一次执行时间" width="170" />
              <ss:HGridColumn prop="publish_state" label="状态" width="100" align="center">
                <template #default="{ row }">
                  <span
                    :style="{
                      color: String(row.publish_state) === '1' ? '#67C23A' : '#909399',
                      fontWeight: 500,
                    }"
                  >
                    {{ String(row.publish_state) === "1" ? "已上线" : "未上线" }}
                  </span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn prop="created_user_name" label="创建人" width="120">
                <template #default="{ row }">
                  {{ row.created_user_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn prop="created_date" label="创建时间" width="170" />
              <template #paging>
                <ss:HPagination
                  v-model:current-page="taskPage"
                  v-model:page-size="taskPageSize"
                  :page-sizes="[10, 20, 50, 100]"
                  :total="taskTotal"
                  layout="total, prev, pager, next, jumper"
                  @current-change="handleTaskPageChange"
                />
              </template>
            </ss:HGridPanel>
          </div>
        </div>
      </ss:HPanel>
    </template>

    <!-- 采集记录：随上方选中的采集任务联动 -->
    <template #cell-1>
      <ss:HPanel
        :attrs="{ flex: 5 }"
        :title="recordPanelTitle"
        :border="false"
        class="hpanel-box"
      >
        <div class="panel-body">
          <div class="table-box">
            <ss:HGridPanel
              v-loading="recordLoading"
              :data="recordList"
              border
              stripe
              height="100%"
              scrollbar-always-on
            >
              <ss:HGridColumn type="index" label="序号" width="60" align="center" />
              <ss:HGridColumn
                prop="rescatalog_name"
                label="资料集名称"
                min-width="150"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.rescatalog_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="in_db_config_name"
                label="采集任务"
                min-width="150"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="source_connect_name"
                label="源库"
                min-width="130"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.source_connect_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="source_table_name"
                label="源表"
                min-width="140"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.source_table_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="target_connect_name"
                label="目标库"
                min-width="130"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.target_connect_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="target_table_name"
                label="目标表"
                min-width="140"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.target_table_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn prop="data_count" label="总数据条数" width="110" align="right" />
              <ss:HGridColumn prop="success_data_count" label="成功条数" width="110" align="right">
                <template #default="{ row }">
                  <span
                    :style="{
                      color: row.success_data_count === row.data_count ? '#67C23A' : '#E6A23C',
                      fontWeight: 500,
                    }"
                  >
                    {{ row.success_data_count ?? 0 }}
                  </span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn label="成功率" width="100" align="center">
                <template #default="{ row }">
                  <span v-if="row.data_count > 0">
                    {{ ((row.success_data_count / row.data_count) * 100).toFixed(1) }}%
                  </span>
                  <span v-else>-</span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn prop="duration_time" label="耗时" width="110" align="right">
                <template #default="{ row }">
                  {{ formatDuration(row.duration_time) }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn prop="date_time" label="采集时间" width="170" />
              <ss:HGridColumn prop="created_user_name" label="创建人" width="120" />
              <template #paging>
                <ss:HPagination
                  v-model:current-page="recordPage"
                  v-model:page-size="recordPageSize"
                  :page-sizes="[10, 20, 50, 100]"
                  :total="recordTotal"
                  layout="total, prev, pager, next, jumper"
                  @current-change="handleRecordPageChange"
                />
              </template>
            </ss:HGridPanel>
          </div>
        </div>
      </ss:HPanel>
    </template>
  </ss:HViewPort>
</template>

<style scoped lang="scss">
.h-gather-monitor-container {
  height: calc(-119px + 100vh) !important;
  padding: 15px;
  box-sizing: border-box;
  background-color: transparent;
}

.h-gather-monitor-container :deep(.h-panel-body) {
  background-color: transparent;
}

.hpanel-box :deep(.h-vbox-cell) {
  border: none;
}

.panel-body {
  height: 100%;
  display: flex;
  flex-direction: column;
}

/* 查询区：原生 Element Plus 表单，固定一行、自身不会产生任何滚动条
 * （原先的 ss:HFormPanel 内部是 HPanel，.h-panel-body 自带 overflow:auto，
 * 嵌在面板体内高度稍有出入就会冒出滚动条，故此处不再使用该组件） */
.task-query {
  flex-shrink: 0;
  height: 52px;
  padding: 0 12px;
  display: flex;
  align-items: center;
}

.query-form {
  width: 100%;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.query-form :deep(.el-form-item) {
  margin-bottom: 0;
}

/* 表格区：与查询区左右对齐（10px） */
.table-box {
  flex: 1;
  min-height: 0;
  padding: 6px 10px 6px;
}
</style>
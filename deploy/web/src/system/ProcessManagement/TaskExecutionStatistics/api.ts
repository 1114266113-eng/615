/**
 * 任务执行统计模块接口（对应后端 src/ProcessManagement/TaskExecutionStatistics/DATA.m/DevStat.ns）
 *
 * 口径说明：
 * - 一条执行 = bdst_dev_node_run 的一行（节点级运行实例，join bdst_dev_flow_run 取时次与项目）；
 * - 只统计已结束的执行：run_state IN ('success', 'failed')；
 * - 执行时间取 NVL(start_time, creation_date)，这样「重跑」的节点也能落到新的时间窗口里；
 * - 不建统计表，全部实时聚合（与《离线开发-后端服务设计.md》第 9 章的口径一致）。
 *
 * 5 个接口：
 * - DevStat.selectProjectStat        项目维度：按项目聚合执行数 / 成功数 / 失败数 / 平均耗时 / 读写行
 * - DevStat.selectTaskStat           任务维度：按节点聚合（可只取某项目）
 * - DevStat.selectTaskRunTrend       明细趋势：最近 30 次执行，按时间升序（折线图）
 * - DevStat.selectTaskRunDetailList  明细列表：GridData 分页（start / limit 由通用件处理）
 * - DevStat.selectTaskRunExport      导出：同明细口径，单次上限 5000 条
 */
import request from "@/utils/http";

/** dataId 常量：与 DevStat.ns 下的映射文件一一对应 */
export const STAT_DATA_ID = {
  projectStat: "DevStat.selectProjectStat",
  taskStat: "DevStat.selectTaskStat",
  runTrend: "DevStat.selectTaskRunTrend",
  runDetailList: "DevStat.selectTaskRunDetailList",
  runExport: "DevStat.selectTaskRunExport",
} as const;

/** 导出单次上限：与 selectTaskRunExport 里的 LIMIT 5000 保持一致，用于前端提示 */
export const EXPORT_ROW_LIMIT = 5000;

/** 统计查询条件：时间/项目/任务/时次/状态都可不传 */
export interface StatQuery {
  /** 起（含当天），yyyy-MM-dd */
  beginTime?: string;
  /** 止（含当天），yyyy-MM-dd */
  endTime?: string;
  /** 项目ID */
  projectId?: string;
  /** 任务（节点）ID：bdst_dev_node_run.node_id */
  taskId?: string;
  /** 时次：bdst_dev_flow_run.run_batch */
  runBatch?: string;
  /** 执行状态：success / failed，空表示全部 */
  runState?: string;
  /** 关键字：任务名 / 时次模糊匹配（映射已支持，页面暂未开放入口） */
  keyword?: string;
}

/** 项目维度行 */
export interface ProjectStatRow {
  project_id: string;
  project_name: string;
  exec_count: number;
  success_count: number;
  fail_count: number;
  task_count: number;
  avg_duration_sec: number;
  write_rows: number;
  fail_rows: number;
}

/** 任务维度行 */
export interface TaskStatRow {
  task_id: string;
  task_name: string;
  project_id: string;
  project_name: string;
  exec_count: number;
  success_count: number;
  fail_count: number;
  avg_duration_sec: number;
  write_rows: number;
  fail_rows: number;
}

/** 明细行（趋势与列表共用同一套字段） */
export interface RunDetailRow {
  run_batch: string;
  run_id?: string;
  node_run_id?: string;
  task_id: string;
  task_name: string;
  project_id: string;
  project_name: string;
  run_state: string;
  start_time: string;
  end_time?: string;
  duration_sec: number;
  read_rows: number;
  write_rows: number;
  fail_rows: number;
  error_msg?: string;
}

/** 导出明细行（不含 id，只保留报表需要的列） */
export interface RunExportRow {
  run_batch: string;
  project_name: string;
  task_name: string;
  run_state: string;
  start_time: string;
  end_time?: string;
  duration_sec: number;
  read_rows: number;
  write_rows: number;
  fail_rows: number;
  error_msg?: string;
}

/** 平台列表响应：QueryDataForList 直接返回数组，兼容被包一层的写法 */
const readList = (res: any): any[] => {
  if (Array.isArray(res)) return res;
  if (Array.isArray(res?.data)) return res.data;
  return [];
};

/** 查询条件 → 映射里的入参（空值传空串，映射内用 #if 判断） */
const toParams = (query: StatQuery = {}) => ({
  begin_time: query.beginTime ?? "",
  end_time: query.endTime ?? "",
  project_id: query.projectId ?? "",
  task_id: query.taskId ?? "",
  run_batch: query.runBatch ?? "",
  run_state: query.runState ?? "",
  keyword: query.keyword ?? "",
});

/** 数值兜底：DM 的 SUM / COUNT 可能回传字符串或 BigDecimal */
const num = (value: any) => {
  const parsed = Number(value);
  return Number.isFinite(parsed) ? parsed : 0;
};

/**
 * 键名统一小写：达梦对未加引号的别名可能回大写（PROJECT_ID），
 * 页面统一按小写字段取值，这里先归一化再返回。
 */
const lowKey = (row: any): any =>
  Object.fromEntries(
    Object.entries(row ?? {}).map(([key, value]) => [key.toLowerCase(), value]),
  );

/** 明细行归一化：明细趋势与明细列表共用（同一套映射列） */
const toRunRow = (raw: any): RunDetailRow => {
  const row = lowKey(raw);
  return {
    run_batch: String(row?.run_batch ?? ""),
    run_id: row?.run_id ? String(row.run_id) : undefined,
    node_run_id: row?.node_run_id ? String(row.node_run_id) : undefined,
    task_id: String(row?.task_id ?? ""),
    task_name: String(row?.task_name ?? ""),
    project_id: String(row?.project_id ?? ""),
    project_name: String(row?.project_name ?? ""),
    run_state: String(row?.run_state ?? ""),
    start_time: String(row?.start_time ?? ""),
    end_time: row?.end_time ? String(row.end_time) : undefined,
    duration_sec: num(row?.duration_sec),
    read_rows: num(row?.read_rows),
    write_rows: num(row?.write_rows),
    fail_rows: num(row?.fail_rows),
    error_msg: row?.error_msg ? String(row.error_msg) : undefined,
  };
};

/** 项目维度统计（饼图：各项目执行次数） */
export const queryProjectStat = async (
  query: StatQuery = {},
): Promise<ProjectStatRow[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: STAT_DATA_ID.projectStat, ...toParams(query) },
  });
  return readList(res).map((raw) => {
    const row = lowKey(raw);
    return {
      project_id: String(row?.project_id ?? ""),
      project_name: String(row?.project_name ?? ""),
      exec_count: num(row?.exec_count),
      success_count: num(row?.success_count),
      fail_count: num(row?.fail_count),
      task_count: num(row?.task_count),
      avg_duration_sec: num(row?.avg_duration_sec),
      write_rows: num(row?.write_rows),
      fail_rows: num(row?.fail_rows),
    };
  }) as ProjectStatRow[];
};

/** 任务维度统计（柱状图：各任务成功率） */
export const queryTaskStat = async (
  query: StatQuery = {},
): Promise<TaskStatRow[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: STAT_DATA_ID.taskStat, ...toParams(query) },
  });
  return readList(res).map((raw) => {
    const row = lowKey(raw);
    return {
      task_id: String(row?.task_id ?? ""),
      task_name: String(row?.task_name ?? ""),
      project_id: String(row?.project_id ?? ""),
      project_name: String(row?.project_name ?? ""),
      exec_count: num(row?.exec_count),
      success_count: num(row?.success_count),
      fail_count: num(row?.fail_count),
      avg_duration_sec: num(row?.avg_duration_sec),
      write_rows: num(row?.write_rows),
      fail_rows: num(row?.fail_rows),
    };
  }) as TaskStatRow[];
};

/** 明细趋势：最近 30 次执行（按时间升序） */
export const queryRunTrend = async (
  query: StatQuery = {},
): Promise<RunDetailRow[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: STAT_DATA_ID.runTrend, ...toParams(query) },
  });
  return readList(res).map(toRunRow) as RunDetailRow[];
};

/**
 * 明细列表：GridData 分页，start 从 1 开始。
 * http 层已解包一层，返回 { data: 当前页, count: 总条数 }。
 */
export const queryRunDetailPage = async (
  query: StatQuery & { page: number; pageSize: number },
): Promise<{ rows: RunDetailRow[]; total: number }> => {
  const res: any = await request.get({
    url: "/data/GridData.json",
    params: {
      dataId: STAT_DATA_ID.runDetailList,
      start: query.page,
      limit: query.pageSize,
      ...toParams(query),
    },
  });
  const rows = readList(res?.data ?? res).map(toRunRow) as RunDetailRow[];
  return { rows, total: num(res?.count ?? rows.length) };
};

/** 导出明细：同筛选条件，单次最多 EXPORT_ROW_LIMIT 条 */
export const queryRunExport = async (
  query: StatQuery = {},
): Promise<RunExportRow[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: STAT_DATA_ID.runExport, ...toParams(query) },
  });
  return readList(res).map((raw) => {
    const row = lowKey(raw);
    return {
      run_batch: String(row?.run_batch ?? ""),
      project_name: String(row?.project_name ?? ""),
      task_name: String(row?.task_name ?? ""),
      run_state: String(row?.run_state ?? ""),
      start_time: String(row?.start_time ?? ""),
      end_time: row?.end_time ? String(row.end_time) : "",
      duration_sec: num(row?.duration_sec),
      read_rows: num(row?.read_rows),
      write_rows: num(row?.write_rows),
      fail_rows: num(row?.fail_rows),
      error_msg: row?.error_msg ? String(row.error_msg) : "",
    };
  }) as RunExportRow[];
};

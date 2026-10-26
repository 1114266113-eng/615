/**
 * 离线开发模块接口（对应后端 src/ProcessManagement/OfflineDevelopment 与 docs/离线开发-后端服务设计.md）
 *
 * 查询类（无构件，前端直连平台通用件）：
 * - DevProject.selectProjectsByCurrentUser  项目下拉（仅当前登录人有权限的项目）
 * - OfflineDev.selectCatalogTree     左侧目录树（TreeData，根节点由项目行合成 kind=project）
 * - OfflineDev.selectFlowNodes       流程下的画布节点（含 pos_x / pos_y）
 * - OfflineDev.selectFlowEdges       流程连线
 * - OfflineDev.selectTaskByCatalogId 节点脚本 + 调度配置
 * - selectUser.selectUser            责任人下拉（value 取 account，Q9 不存姓名）
 * - DbConnect.selectConnect          任务属性弹窗的「目标库」下拉（value 取 connect_id）
 * - FlowMonitor.selectNodeRunByFlowRun / selectFlowRunStat   运行结果与汇总
 *
 * 写入类（构件，URL 名 = @Component 名去掉 Component 后缀，与 Api.json / ExcelImportParse.json 同口径）：
 * - DevNode.json       新建目录 / 作业流程 / 离线开发节点（#5）
 * - DevCatalogSave.json 编辑目录属性（名称 / 负责人 / 描述）
 * - DevNodeDelete.json 删除节点（#7，软删 + 物理删脚本/连线；节点即画布上的那个节点，删掉后画布上也没了）
 * - DevNodeUsage.json  删除前查询节点归属哪个作业流程（#7）
 * - DevFlowSave.json   保存 DAG（#8）
 * - DevTaskSave.json   节点脚本 / 调度配置 / 上游依赖（#10-#12）
 * - DevSubmit.json     提交流程 / 节点进入审核（#10）
 * - DevFlowRun.json    运行作业流程（#13）
 * - DevFlowRerun.json  重跑时次（#20）
 */
import request from "@/utils/http";

/** dataId 常量：与 DATA.m 下的映射文件一一对应，避免散落字符串 */
export const DEV_DATA_ID = {
  project: "DevProject.selectProjectsByCurrentUser",
  catalogTree: "OfflineDev.selectCatalogTree",
  catalogById: "OfflineDev.selectCatalogById",
  flowNodes: "OfflineDev.selectFlowNodes",
  flowEdges: "OfflineDev.selectFlowEdges",
  submitByBiz: "OfflineSubmit.selectSubmitByBiz",
  taskByCatalogId: "OfflineDev.selectTaskByCatalogId",
  catalogNameCount: "OfflineDev.selectCatalogNameCount",
  taskDepByTaskId: "OfflineDev.selectTaskDepByTaskId",
  flowCronNodes: "OfflineDev.selectFlowCronNodes",
  user: "selectUser.selectUser",
  connect: "DbConnect.selectConnect",
  rescatalog: "Rescatalog.selectRescatalog",
  nodeRunByFlowRun: "FlowMonitor.selectNodeRunByFlowRun",
  flowRunStat: "FlowMonitor.selectFlowRunStat",
  nodeOutputLatest: "OfflineDev.selectLatestNodeOutput",
  nodeOutputByFlowRun: "FlowMonitor.selectNodeOutputByFlowRun",
  nodeOutputActive: "OfflineDev.selectActiveNodeOutput",
} as const;

/**
 * 运行状态：库里 bdst_dev_flow_run.run_state / bdst_dev_node_run.run_state 就是英文枚举
 * （waiting / running / success / failed / skipped），与页面状态天然一致，不需要码值映射。
 */
export type DevRunState = "waiting" | "running" | "success" | "failed" | "skipped";

/**
 * 节点输出产出方：
 * engine 引擎捕获结果集 / script 脚本自己写引擎分配的表 / external 业务表 /
 * value 脚本返回命名标量 / inline 脚本返回 JSON 数组 / file 脚本产出文件 / none 无输出
 */
export type DevOutputProvider =
  | "engine"
  | "script"
  | "external"
  | "value"
  | "inline"
  | "file"
  | "none";

/** 节点输出存储介质：auto 自动物化 / inline 仅内联 / table 仅建表 */
export type DevOutputMode = "auto" | "inline" | "table";

/**
 * 空输出策略（与后端 DevNodeConstants.EMPTY_POLICY_* 一致）：
 * empty 产出空结构、下游照常执行 / fail 上游直接失败（避免下游拿空数据覆盖目标表）。
 * 注意：这里不能再放 empty_dataset / skip —— 后端只认 empty / fail。
 */
export type DevOutputEmptyPolicy = "empty" | "fail";

/** 节点输出详情（bdst_dev_node_output） */
export interface DevNodeOutputItem {
  output_id: string;
  run_id: string;
  node_run_id?: string;
  /** 产出节点ID（bdst_dev_node_output.node_id） */
  node_id?: string;
  catalog_id?: string;
  node_alias?: string;
  output_name: string;
  output_kind: string;
  provider: DevOutputProvider;
  managed: string;
  /** 后端实际取值 creating / active / failed；保留旧状态兼容历史页面判断 */
  status: "creating" | "active" | "failed" | "pending" | "ready" | "abandoned" | "cleaned";
  connect_id?: string;
  table_name?: string;
  row_count?: number;
  column_json?: string;
  inline_json?: string;
  source_sql?: string;
  error_msg?: string;
  creation_date?: string;
  expire_date?: string;
}

/** 下拉项：label 展示、value 回传后端（责任人取 account、目标库取 connect_id） */
export interface OptionItem {
  label: string;
  value: string;
}

/** 平台 GridData 分页响应：http 层已解包一层，形如 { data: 当前页, count: 总条数 } */
const readGridPage = (res: any) => {
  const rows: any[] = Array.isArray(res?.data) ? res.data : [];
  const raw = res?.count ?? res?.totalCount;
  return {
    rows,
    total: Number.isFinite(Number(raw)) ? Number(raw) : rows.length,
  };
};

/** 平台列表响应：QueryDataForList 直接返回数组，兼容被包一层的写法 */
const readList = (res: any): any[] => {
  if (Array.isArray(res)) return res;
  if (Array.isArray(res?.data)) return res.data;
  return [];
};

/**
 * 列表行键名统一小写：DevProject.selectProjectsByCurrentUser 映射里的列名是大写
 * （PROJECT_ID / PROJECT_NAME…），页面按小写字段取值，这里先归一化再返回。
 */
const lowerCaseKeys = (row: any): any =>
  Object.fromEntries(
    Object.entries(row ?? {}).map(([key, value]) => [key.toLowerCase(), value]),
  );

/* ============================ 查询类 ============================ */

/**
 * 项目下拉（#1）：用 DevProject.selectProjectsByCurrentUser 取当前登录人有权访问的项目
 * （人员项目权限 ∪ 角色项目权限，且 project_state='10'），页面不再展示全部项目
 */
export const queryProjectList = async (): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: DEV_DATA_ID.project },
  });
  return readList(res).map(lowerCaseKeys);
};

/** 目录树（#2）：project_id 为空时返回全部项目及其目录 */
export const queryDevCatalogTree = (params: { project_id?: string; node_name?: string } = {}) => {
  return request.get({
    url: "/data/TreeData.json",
    params: {
      dataId: DEV_DATA_ID.catalogTree,
      project_id: params.project_id ?? "",
      node_name: params.node_name ?? "",
    },
  });
};

/**
 * 节点使用情况（#7）：该离线开发节点被哪个作业流程引用。
 * 引用 = `bdst_dev_catalog.flow_id`（画布节点就是节点定义本身，不再有副本），
 * 返回空数组表示它没上任何流程画布；每条结果含 flow_id / flow_name / node_id / node_name。
 *
 * 走构件而不是直连 dataId：构件在查询失败时降级成空列表并记告警，删除前的提示不会因此报错。
 */
export const queryNodeUsage = async (catalogId: string, projectId?: string): Promise<any[]> => {
  const res: any = await request.post({
    url: "/data/DevNodeUsage.json",
    data: { catalog_id: catalogId, project_id: projectId ?? "" },
  });
  return readList(res);
};

/** 单节点详情 */
export const queryCatalogById = (catalogId: string) => {
  return request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: DEV_DATA_ID.catalogById, catalog_id: catalogId },
  });
};

/** 流程下的画布节点（含坐标） */
export const queryFlowNodes = async (flowId: string): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: DEV_DATA_ID.flowNodes, flow_id: flowId },
  });
  return readList(res);
};

/** 流程连线 */
export const queryFlowEdges = async (flowId: string): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: DEV_DATA_ID.flowEdges, flow_id: flowId },
  });
  return readList(res);
};

/**
 * 流程 / 节点的提交审核记录（最近一次在最前）：用于判断「已提交」。
 * 已提交审核（待审核 / 已通过）的流程图锁定，不允许再修改。
 */
export const querySubmitRecords = async (
  bizType: "flow" | "node",
  bizId: string,
): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: DEV_DATA_ID.submitByBiz, biz_type: bizType, biz_id: bizId },
  });
  return readList(res);
};

/** 节点脚本 + 调度配置 */
export const queryTaskByCatalogId = async (catalogId: string): Promise<any | null> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: DEV_DATA_ID.taskByCatalogId, catalog_id: catalogId },
  });
  return readList(res)[0] ?? null;
};

/** 上游依赖节点（task_id 列表） */
export const queryTaskDeps = async (taskId: string): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: DEV_DATA_ID.taskDepByTaskId, task_id: taskId },
  });
  return readList(res);
};

/** 责任人下拉：value 取 account（Q9 人员标识口径） */
export const queryOwnerOptions = async (): Promise<OptionItem[]> => {
  const res: any = await request.get({
    url: "/data/GridData.json",
    params: { dataId: DEV_DATA_ID.user, start: 1, limit: 500 },
  });
  return readGridPage(res).rows
    .filter((item) => String(item?.account ?? "").trim())
    .map((item) => ({
      label: String(item?.user_name ?? item?.account ?? ""),
      value: String(item?.account ?? ""),
    }));
};

/** 目标库下拉：value 取 connect_id，留空表示系统主库 */
export const queryConnectOptions = async (): Promise<OptionItem[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: DEV_DATA_ID.connect },
  });
  return readList(res)
    .filter((item) => String(item?.connect_id ?? "").trim())
    .map((item) => ({
      label: String(item?.connect_name ?? item?.connect_id ?? ""),
      value: String(item?.connect_id ?? ""),
    }));
};

/**
 * 资料集/数据集下拉候选（上游依赖）：
 * 对应 odsManage 页面列表数据接口（Rescatalog.selectRescatalog）
 */
export const queryRescatalogDatasets = async (
  params: { root_id?: string; belongto?: string } = {},
): Promise<OptionItem[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: {
      dataId: DEV_DATA_ID.rescatalog,
      ...params,
    },
  });
  return readList(res)
    .filter((item) => String(item?.rescatalog_record_id ?? "").trim())
    .map((item) => {
      const id = String(item?.rescatalog_record_id ?? "").trim();
      const label = item.table_code ? `${item.rescatalog_name} (${item.table_code})` : item.rescatalog_name;
      return {
        label,
        value: id,
      };
    });
};

/**
 * 根据数据连接ID查询该连接下的可用表列表（SelectTarget）
 */
export const queryConnectTables = async (connectId: string): Promise<OptionItem[]> => {
  if (!connectId) return [];
  try {
    const res: any = await request.get({
      url: `/data/SelectTarget.json?connectId=${encodeURIComponent(connectId)}`,
    });
    const list = Array.isArray(res) ? res : Array.isArray(res?.data) ? res.data : [];
    return list
      .map((item: any) => {
        const name = String(item?.table_name ?? item?.tableName ?? "").trim();
        const comment = String(item?.table_comment ?? item?.tableComment ?? "").trim();
        return {
          label: comment ? `${name} (${comment})` : name,
          value: name,
        };
      })
      .filter((item: OptionItem) => item.value);
  } catch {
    return [];
  }
};

/**
 * 根据数据连接ID与表名查询表字段列表（SelectTableColumns）
 */
export const queryTableColumns = async (
  connectId: string,
  tableName: string,
): Promise<string[]> => {
  if (!connectId || !tableName) return [];
  try {
    const res: any = await request.get({
      url: `/data/SelectTableColumns.json?rescatalog_id=&connectId=${encodeURIComponent(
        connectId,
      )}&tableName=${encodeURIComponent(tableName)}`,
    });
    const fields =
      res?.table_all_fields ||
      res?.field_mappings ||
      (Array.isArray(res) ? res : Array.isArray(res?.data) ? res.data : []);
    const columns: string[] = [];
    (fields || []).forEach((item: any) => {
      const col = String(
        item?.source_field ??
          item?.field_name ??
          item?.column_name ??
          (typeof item === "string" ? item : ""),
      ).trim();
      if (col && !columns.includes(col)) {
        columns.push(col);
      }
    });
    return columns;
  } catch {
    return [];
  }
};

/** 逐节点运行结果（#14）：result_json / log_text 都已落库 */
export const queryNodeRunByFlowRun = async (runId: string): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: DEV_DATA_ID.nodeRunByFlowRun, run_id: runId },
  });
  return readList(res);
};

/** 时次级汇总（节点数 / 成功数 / 失败数）：表里没有计数列，一律由节点实例聚合 */
/** 查询节点最新输出记录（一期：节点数据传递） */
export const queryLatestNodeOutput = async (
  catalogId: string,
  outputName: string = "result",
): Promise<DevNodeOutputItem | null> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: {
      dataId: DEV_DATA_ID.nodeOutputLatest,
      node_id: catalogId,
      catalog_id: catalogId,
      output_name: outputName,
    },
  });
  return readList(res)[0] ?? null;
};

/** 查询指定时次全部节点的产出记录 */
export const queryNodeOutputsByFlowRun = async (
  runId: string,
): Promise<DevNodeOutputItem[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: DEV_DATA_ID.nodeOutputByFlowRun, run_id: runId },
  });
  return readList(res);
};

export const queryFlowRunStat = async (runId: string): Promise<any | null> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: DEV_DATA_ID.flowRunStat, run_id: runId },
  });
  return readList(res)[0] ?? null;
};

/* ============================ 写入类 ============================ */

/** 新建目录 / 作业流程 / 离线开发节点（#5） */
export const createDevNode = (payload: {
  project_id: string;
  parent_id: string;
  /** folder 目录 / flow 作业流程 / node 离线开发节点 */
  node_type: "folder" | "flow" | "node";
  node_name: string;
  owner_id?: string;

  memo?: string;
  /** node_type=node 时必传：hive/sparksql/pyspark/python/hiveddl/sync/unstructured/shell */
  task_type?: string;
}) => {
  return request.post({ url: "/data/DevNode.json", data: payload });
};

/**
 * 删除节点（#7）：cascade 默认 true，force=false 时运行中 / 已发布会被拒绝。
 * 节点定义就是画布上的那个节点，删除后它会从引用它的流程画布上一并消失（无需额外参数）。
 */
export const deleteDevNode = (payload: {
  catalog_id: string;
  cascade?: boolean;
  force?: boolean;
}) => {
  return request.post({ url: "/data/DevNodeDelete.json", data: payload });
};

/**
 * 编辑目录属性：名称 / 负责人 / 描述（只适用于目录，流程与节点走各自的保存构件）。
 * 不传的字段不更新。
 */
export const saveDevCatalog = (payload: {
  catalog_id: string;
  /** 目录名称：改名，选填 */
  node_name?: string;
  owner_id?: string;

  memo?: string;
}) => {
  return request.post({ url: "/data/DevCatalogSave.json", data: payload });
};

/** 保存 DAG（#8）：start / end 只是画布保留节点，不落库 */
export const saveDevFlow = (payload: {
  flow_id: string;
  project_id?: string;
  nodes: any[];
  edges: any[];
}) => {
  return request.post({ url: "/data/DevFlowSave.json", data: payload });
};

/** 节点脚本 / 名称 / 调度配置 / 上游依赖（#10-#12）：不传的字段不更新 */
export const saveDevTask = (payload: {
  catalog_id: string;
  /** 节点名称：改名（目录树与流程图同步），选填 */
  node_name?: string;
  code_content?: string;
  cycle?: string;
  cron?: string;
  retry_times?: number;
  retry_interval?: number;
  timeout_value?: number;
  timeout_unit?: string;
  resource_group?: string;
  target_connect_id?: string;
  output_provider?: DevOutputProvider;
  output_mode?: DevOutputMode;
  output_statement?: number;
  output_table?: string;
  output_empty_policy?: DevOutputEmptyPolicy;
  /** 输出 schema 契约：JSON 字符串，空串表示不校验 */
  output_schema?: string;
  owner_id?: string;

  memo?: string;
  up_task_ids?: string[];
}) => {
  return request.post({ url: "/data/DevTaskSave.json", data: payload });
};

/**
 * 设置流程级定时任务 / 流程属性：cron / cycle 落在流程自己的目录行。
 * cron 传空串表示清空流程调度；与节点级 cron 互斥（一个流程只能有一个调度入口）。
 */
export const saveDevFlowSchedule = (payload: {
  flow_id?: string;
  catalog_id?: string;
  node_name?: string;
  owner_id?: string;

  memo?: string;
  cycle?: string;
  cron?: string;
  up_task_ids?: string[];
}) => {
  return request.post({ url: "/data/DevFlowSchedule.json", data: payload });
};

/** 提交流程 / 节点进入审核（#10）：已有待审核单据时后端会拒绝重复提交 */
export const submitDevObject = (payload: { biz_type: "flow" | "node"; biz_id: string }) => {
  return request.post({ url: "/data/DevSubmit.json", data: payload });
};

/** 运行作业流程（#13）：返回 run_id，前端随后轮询 #14 */
export const runDevFlow = (payload: {
  flow_id: string;
  biz_date?: string;
  trigger_type?: "manual" | "schedule";
}) => {
  return request.post({ url: "/data/DevFlowRun.json", data: payload });
};

/**
 * 试跑单个节点（#21）：节点未纳入作业流程时使用；同步执行，直接返回日志与结果。
 *
 * script_source='draft' + code_content=编辑器当前内容 → 后端直接跑这段脚本（不落库、优先于库里脚本）；
 * 省略这两个字段 → 跑库里已保存的脚本。
 */
export const runDevNode = (payload: {
  node_id: string;
  code_content?: string;
  script_source?: "draft" | "saved";
  /** 本次试跑的执行库（SQL 节点，随草稿一起送，不落库），选填 */
  target_connect_id?: string;
  output_provider?: DevOutputProvider;
  output_mode?: DevOutputMode;
  output_statement?: number;
  output_table?: string;
  output_empty_policy?: DevOutputEmptyPolicy;
  biz_date?: string;
  /** 脚本含 ${up...} 时：是否用上次成功运行的上游输出试跑 */
  use_last_output?: boolean;
}) => {
  return request.post({ url: "/data/DevNodeRun.json", data: payload });
};

/** 重跑时次（#20）：node_ids 省略或为空 = 重跑整个时次 */
export const rerunDevFlow = (payload: { run_id: string; node_ids?: string[] }) => {
  return request.post({ url: "/data/DevFlowRerun.json", data: payload });
};

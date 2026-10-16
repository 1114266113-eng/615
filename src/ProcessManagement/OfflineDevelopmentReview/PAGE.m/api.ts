/**
 * 离线开发审核模块接口（对应后端 OfflineSubmit.ns / OfflineDev.ns 与 DevAudit 构件）
 *
 * 查询：
 * - OfflineSubmit.selectReviewTree  审核树（项目 → 流程 → 节点，带 audit_state 与 submit_id）
 * - OfflineSubmit.selectSubmitById  提交详情（content_snapshot 是提交时的快照）
 * - DevProject.selectProjectsByCurrentUser  项目名（审核树只有 project_id）
 * - OfflineDev.selectCatalogTree    流程 / 节点名称与类型
 * - OfflineDev.selectFlowNodes / selectFlowEdges   只读 DAG
 * - OfflineDev.selectTaskByCatalogId               节点脚本（快照缺失时的兜底）
 * - FlowMonitor.selectNodeRunByFlowRun             逐节点运行结果（运行后轮询）
 *
 * 写入（构件）：
 * - DevAudit.json  审核通过 / 驳回（#18）：通过即把该流程下的任务置为已发布
 */
import request from "@/utils/http";

/** dataId 常量：与 DATA.m 下的映射文件一一对应 */
export const REVIEW_DATA_ID = {
  reviewTree: "OfflineSubmit.selectReviewTree",
  submitById: "OfflineSubmit.selectSubmitById",
  project: "DevProject.selectProjectsByCurrentUser",
  catalogTree: "OfflineDev.selectCatalogTree",
  flowNodes: "OfflineDev.selectFlowNodes",
  flowEdges: "OfflineDev.selectFlowEdges",
  taskByCatalogId: "OfflineDev.selectTaskByCatalogId",
  taskDepByTaskId: "OfflineDev.selectTaskDepByTaskId",
  user: "selectUser.selectUser",
  connect: "DbConnect.selectConnect",
  nodeRunByFlowRun: "FlowMonitor.selectNodeRunByFlowRun",
} as const;

/** 审核状态：10 待审核 / 20 已通过 / 30 已驳回 */
export type AuditState = "10" | "20" | "30";

/** 下拉项：label 展示、value 回传后端 */
export interface OptionItem {
  label: string;
  value: string;
}

/** 平台列表响应：QueryDataForList 直接返回数组，兼容被包一层的写法 */
const readList = (res: any): any[] => {
  if (Array.isArray(res)) return res;
  if (Array.isArray(res?.data)) return res.data;
  return [];
};

/** 平台 GridData 分页响应：http 层已解包一层，形如 { data: 当前页, count: 总条数 } */
const readGridPage = (res: any) => {
  const rows: any[] = Array.isArray(res?.data) ? res.data : [];
  return { rows };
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

/** 审核树（#17/#19）：project_id / audit_state / biz_type 都可选 */
export const queryReviewTree = async (params: {
  project_id?: string;
  audit_state?: string;
  biz_type?: string;
} = {}): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/TreeData.json",
    params: {
      dataId: REVIEW_DATA_ID.reviewTree,
      project_id: params.project_id ?? "",
      audit_state: params.audit_state ?? "",
      biz_type: params.biz_type ?? "",
    },
  });
  const rows: any[] = [];
  const flatten = (list: any[]) => {
    (list ?? []).forEach((item) => {
      rows.push(item?.data ?? item ?? {});
      if (Array.isArray(item?.children) && item.children.length) flatten(item.children);
    });
  };
  flatten(Array.isArray(res) ? res : (res?.data ?? res?.children ?? []));
  return rows;
};

/** 提交详情：含 content_snapshot（提交时的流程 / 脚本快照） */
export const querySubmitById = async (submitId: string): Promise<any | null> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: REVIEW_DATA_ID.submitById, submit_id: submitId },
  });
  return readList(res)[0] ?? null;
};

/**
 * 项目列表：审核树只有 project_id，项目名在这里取。
 * 只含当前登录人有权访问的项目，因此无权项目的审核记录会退回用 project_id 展示。
 * 映射文件里列名是大写（PROJECT_ID / PROJECT_NAME…），这里统一小写化。
 */
export const queryProjectRows = async (): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: REVIEW_DATA_ID.project },
  });
  return readList(res).map(lowerCaseKeys);
};

/** 流程 / 节点名称与类型（审核树带 biz_name，节点类型需要它兜底） */
export const queryCatalogRows = async (): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/TreeData.json",
    params: { dataId: REVIEW_DATA_ID.catalogTree, project_id: "", node_name: "" },
  });
  const rows: any[] = [];
  const flatten = (list: any[]) => {
    (list ?? []).forEach((item) => {
      rows.push(item?.data ?? item ?? {});
      if (Array.isArray(item?.children) && item.children.length) flatten(item.children);
    });
  };
  flatten(Array.isArray(res) ? res : (res?.data ?? res?.children ?? []));
  return rows;
};

/** 只读 DAG：流程下的节点（含坐标） */
export const queryFlowNodes = async (flowId: string): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: REVIEW_DATA_ID.flowNodes, flow_id: flowId },
  });
  return readList(res);
};

/** 只读 DAG：流程连线 */
export const queryFlowEdges = async (flowId: string): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: REVIEW_DATA_ID.flowEdges, flow_id: flowId },
  });
  return readList(res);
};

/** 节点任务配置（脚本 + 调度）：快照缺失时兜底 */
export const queryTaskByCatalogId = async (catalogId: string): Promise<any | null> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: REVIEW_DATA_ID.taskByCatalogId, catalog_id: catalogId },
  });
  return readList(res)[0] ?? null;
};

/** 逐节点运行结果（#14）：运行后轮询它把每个任务节点的状态 / 日志填进「运行结果」弹窗 */
export const queryNodeRunByFlowRun = async (runId: string): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: REVIEW_DATA_ID.nodeRunByFlowRun, run_id: runId },
  });
  return readList(res);
};

/** 上游依赖（task_id 列表） */
export const queryTaskDeps = async (taskId: string): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: REVIEW_DATA_ID.taskDepByTaskId, task_id: taskId },
  });
  return readList(res);
};

/** 责任人下拉（value 取 account） */
export const queryOwnerOptions = async (): Promise<OptionItem[]> => {
  const res: any = await request.get({
    url: "/data/GridData.json",
    params: { dataId: REVIEW_DATA_ID.user, start: 1, limit: 500 },
  });
  return readGridPage(res).rows
    .filter((item) => String(item?.account ?? "").trim())
    .map((item) => ({
      label: String(item?.user_name ?? item?.account ?? ""),
      value: String(item?.account ?? ""),
    }));
};

/** 目标库下拉（value 取 connect_id，留空表示系统主库） */
export const queryConnectOptions = async (): Promise<OptionItem[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: REVIEW_DATA_ID.connect },
  });
  return readList(res)
    .filter((item) => String(item?.connect_id ?? "").trim())
    .map((item) => ({
      label: String(item?.connect_name ?? item?.connect_id ?? ""),
      value: String(item?.connect_id ?? ""),
    }));
};

/* ============================ 写入类（构件） ============================ */

/**
 * 审核通过 / 驳回（#18）。
 * audit_state=20 时后端会把该流程下所有任务置为已发布并进入调度范围；
 * audit_state=30 时保持未发布，且驳回必须填 audit_reason。
 */
export const auditDevSubmit = (payload: {
  submit_id: string;
  audit_state: "20" | "30";
  audit_reason?: string;
}) => {
  return request.post({ url: "/data/DevAudit.json", data: payload });
};

/** 运行作业流程（#13）：审核页的「运行」按当前已保存的流程定义起一次实例 */
export const runDevFlow = (payload: { flow_id: string; trigger_type?: "manual" }) => {
  return request.post({ url: "/data/DevFlowRun.json", data: payload });
};

/** 保存节点任务配置（#12）：审核页的任务属性弹窗复用同一构件 */
export const saveDevTask = (payload: Record<string, any>) => {
  return request.post({ url: "/data/DevTaskSave.json", data: payload });
};

/**
 * 设置流程级定时任务：cron / cycle 落在流程自己的目录行（审核页流程调度标签的弹窗）。
 * cron 传空串表示清空流程调度；与节点级 cron 互斥（一个流程只能有一个调度入口）。
 */
export const saveDevFlowSchedule = (payload: {
  flow_id: string;
  cycle?: string;
  cron?: string;
}) => {
  return request.post({ url: "/data/DevFlowSchedule.json", data: payload });
};

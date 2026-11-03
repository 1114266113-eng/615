/**
 * 流程运行监控模块接口（对应后端 src/ProcessManagement/OfflineDevelopment 的 FlowMonitor.ns）
 *
 * 查询：
 * - FlowMonitor.selectFlowRunList      左树：项目 → 流程 → 时次（run_batch），按 run_batch 倒序
 * - FlowMonitor.selectNodeRunByFlowRun #14 画布逐节点结果（含 pos_x / pos_y、日志、错误码）
 * - FlowMonitor.selectFlowRunById      单个时次详情（重跑前的状态判断）
 * - OfflineDev.selectCatalogTree       流程名（目录树行 kind=flow）
 * - OfflineDev.selectFlowEdges         时次对应的连线（连线权重在流程上，不在实例上）
 *
 * 写入（构件）：
 * - DevFlowRerun.json  重跑时次（#20）：同一实例内把节点重置为 waiting 再执行，不新建实例
 */
import request from "@/utils/http";

/** dataId 常量：与 DATA.m 下的映射文件一一对应 */
export const MONITOR_DATA_ID = {
  flowRunList: "FlowMonitor.selectFlowRunList",
  nodeRunByFlowRun: "FlowMonitor.selectNodeRunByFlowRun",
  flowRunById: "FlowMonitor.selectFlowRunById",
  catalogTree: "OfflineDev.selectCatalogTree",
  flowEdges: "OfflineDev.selectFlowEdges",
} as const;

/** 时次状态：库里 run_state 就是英文枚举，页面状态由它映射 */
export type DevRunState = "waiting" | "running" | "success" | "failed" | "skipped";

/** 下拉项：label 展示、value 回传后端（数据连接取 connect_id） */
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

/** 时次列表：project_id / flow_id / run_state 都可选，不传则返回全部 */
export const queryFlowRunList = async (params: {
  project_id?: string;
  flow_id?: string;
  run_state?: string;
} = {}): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: {
      dataId: MONITOR_DATA_ID.flowRunList,
      project_id: params.project_id ?? "",
      flow_id: params.flow_id ?? "",
      run_state: params.run_state ?? "",
    },
  });
  return readList(res);
};

/** 单个时次详情 */
export const queryFlowRunById = async (runId: string): Promise<any | null> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: MONITOR_DATA_ID.flowRunById, run_id: runId },
  });
  return readList(res)[0] ?? null;
};

/** 逐节点运行结果（#14） */
export const queryNodeRunByFlowRun = async (runId: string): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: MONITOR_DATA_ID.nodeRunByFlowRun, run_id: runId },
  });
  return readList(res);
};

/**
 * 目录树（只用来查流程名）。
 * 走 TreeData.json 与离线开发页同一口径；返回值可能已嵌套，这里拍平成行列表。
 */
export const queryCatalogRows = async (): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/TreeData.json",
    params: { dataId: MONITOR_DATA_ID.catalogTree, project_id: "", node_name: "" },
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

/** 流程连线：绘制时次画布用（时次本身不存连线，连线挂在流程上） */
export const queryFlowEdges = async (flowId: string): Promise<any[]> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: MONITOR_DATA_ID.flowEdges, flow_id: flowId },
  });
  return readList(res);
};

/** 重跑（#20）：
 * - node_ids 省略或为空 = 重跑整个时次
 * - rerun_mode = "SINGLE_NODE" 或 cascade_downstream = false：单独重跑当前节点，下游不执行
 * - rerun_mode = "DOWNSTREAM" 或 cascade_downstream = true：从该节点开始重跑，下游级联执行
 */
export const rerunDevFlow = (payload: {
  run_id: string;
  node_ids?: string[];
  rerun_mode?: "SINGLE_NODE" | "DOWNSTREAM" | "ALL";
  cascade_downstream?: boolean;
}) => {
  return request.post({ url: "/data/DevFlowRerun.json", data: payload });
};

/** 查询节点脚本与任务配置 */
export const queryTaskByCatalogId = async (catalogId: string): Promise<any | null> => {
  const res: any = await request.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: "OfflineDev.selectTaskByCatalogId", catalog_id: catalogId },
  });
  return readList(res)[0] ?? null;
};

/**
 * 数据连接候选（当前登录人可用的数据连接）：value 取 connect_id，label 取 connect_name。
 *
 * <p>与离线开发页同一口径（`SelectGrantedDbView`），用来把同步节点规格里的 connect_id
 * 还原成页面上的连接名称；未授权的连接取不到名称时由页面回落展示 connect_id。
 */
export const queryConnectOptions = async (): Promise<OptionItem[]> => {
  const res: any = await request.get({ url: "/data/SelectGrantedDbView.json" });
  const seen = new Set<string>();
  const list: OptionItem[] = [];
  readList(res)
    .map((item: any) =>
      Object.fromEntries(
        Object.entries(item ?? {}).map(([key, value]) => [key.toLowerCase(), value]),
      ),
    )
    .forEach((item: any) => {
      const id = String(item?.connect_id ?? "").trim();
      if (id && !seen.has(id)) {
        seen.add(id);
        list.push({ label: String(item?.connect_name ?? id), value: id });
      }
    });
  return list;
};

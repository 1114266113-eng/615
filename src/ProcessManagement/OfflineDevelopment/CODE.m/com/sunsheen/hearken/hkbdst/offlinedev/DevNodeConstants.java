package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 离线开发模块常量：表名 / 字段口径 / 状态字典 / 节点类型 / 调度周期 / dataId（对齐 {@code ImportRecordState} 的写法）。
 *
 * <p>状态口径在两张运行表与三张配置表之间并不一致，这里集中写明：
 * <ul>
 *   <li>{@code bdst_dev_flow_run.run_state} / {@code bdst_dev_node_run.run_state} 是<b>英文枚举</b>
 *       （waiting / running / success / failed / skipped），页面直接用，不做码值映射；</li>
 *   <li>{@code release_state} / {@code audit_state} / {@code rerun_flag} / {@code node_state}
 *       是 {@code 10/20/30} 码值。</li>
 * </ul>
 *
 * <p>人员标识口径（Q9）：{@code owner_id} / {@code created_user_id} / {@code submit_user_id} /
 * {@code auditor_id} 一律存用户 {@code account}，需要姓名时 {@code LEFT JOIN ts_user} 带出，库里不落姓名。
 */
public final class DevNodeConstants {

    private DevNodeConstants() {
    }

    // ==================== 表名 ====================

    public static final String TABLE_PROJECT = "bdst_dev_project";
    public static final String TABLE_CATALOG = "bdst_dev_catalog";
    public static final String TABLE_FLOW_NODE = "bdst_dev_flow_node";
    public static final String TABLE_TASK = "bdst_dev_task";
    public static final String TABLE_TASK_DEP = "bdst_dev_task_dep";
    public static final String TABLE_FLOW_EDGE = "bdst_dev_flow_edge";
    public static final String TABLE_SUBMIT = "bdst_dev_submit";
    public static final String TABLE_FLOW_RUN = "bdst_dev_flow_run";
    public static final String TABLE_NODE_RUN = "bdst_dev_node_run";
    public static final String TABLE_NODE_OUTPUT = "bdst_dev_node_output";

    // ==================== bdst_dev_catalog.node_type / node_state ====================

    /** 目录树节点类型：目录 */
    public static final String KIND_FOLDER = "folder";

    /** 目录树节点类型：作业流程 */
    public static final String KIND_FLOW = "flow";

    /** 目录树节点类型：离线开发节点 */
    public static final String KIND_NODE = "node";

    /** 目录树节点类型：项目（树根，只由查询 SQL 合成，不落 bdst_dev_catalog） */
    public static final String KIND_PROJECT = "project";

    /** 节点状态：正常 */
    public static final String NODE_STATE_NORMAL = "10";

    /** 节点状态：已删除（软删） */
    public static final String NODE_STATE_DELETED = "00";

    /** 画布保留节点：开始（Q8：不落库，只作画布出入口锚点） */
    public static final String NODE_ID_START = "start";

    /** 画布保留节点：结束（Q8：不落库） */
    public static final String NODE_ID_END = "end";

    // ==================== bdst_dev_task.node_type（页面 8 种） ====================

    public static final String HIVE = "hive";
    public static final String SPARKSQL = "sparksql";
    public static final String PYSPARK = "pyspark";
    public static final String PYTHON = "python";
    public static final String HIVEDDL = "hiveddl";
    public static final String SYNC = "sync";
    public static final String UNSTRUCTURED = "unstructured";
    public static final String SHELL = "shell";

    /** 全部节点类型（新建节点 / 保存 DAG 时校验用） */
    public static final List<String> TASK_NODE_TYPES = Collections.unmodifiableList(Arrays.asList(
            HIVE, SPARKSQL, PYSPARK, PYTHON, HIVEDDL, SYNC, UNSTRUCTURED, SHELL));

    /** 走 SQL 执行器的节点类型 */
    public static final List<String> SQL_NODE_TYPES = Collections.unmodifiableList(Arrays.asList(
            HIVE, SPARKSQL, HIVEDDL));

    /** 走数据同步执行器的节点类型 */
    public static final List<String> SYNC_NODE_TYPES = Collections.unmodifiableList(Arrays.asList(
            SYNC, UNSTRUCTURED));

    /** 走本地脚本进程执行的节点类型（pyspark / python / shell，本地独立进程执行，支持跨数据源表句柄传递） */
    public static final List<String> SCRIPT_NODE_TYPES = Collections.unmodifiableList(Arrays.asList(
            PYSPARK, PYTHON, SHELL));

    public static boolean isScriptNode(String nodeType) {
        if (nodeType == null || nodeType.trim().isEmpty()) {
            return false;
        }
        for (String type : SCRIPT_NODE_TYPES) {
            if (type.equalsIgnoreCase(nodeType.trim())) {
                return true;
            }
        }
        return false;
    }

    // ==================== 调度周期（bdst_dev_task.cycle） ====================

    public static final String CYCLE_MINUTE = "minute";
    public static final String CYCLE_HOUR = "hour";
    public static final String CYCLE_DAY = "day";
    public static final String CYCLE_WEEK = "week";
    public static final String CYCLE_MONTH = "month";

    /** 全部调度周期 */
    public static final List<String> CYCLE_TYPES = Collections.unmodifiableList(Arrays.asList(
            CYCLE_MINUTE, CYCLE_HOUR, CYCLE_DAY, CYCLE_WEEK, CYCLE_MONTH));

    // ==================== 运行状态（bdst_dev_flow_run / bdst_dev_node_run.run_state） ====================

    public static final String RUN_WAITING = "waiting";
    public static final String RUN_RUNNING = "running";
    public static final String RUN_SUCCESS = "success";
    public static final String RUN_FAILED = "failed";

    /** 上游失败导致的下游跳过（D1 确认新增的第 5 个状态值） */
    public static final String RUN_SKIPPED = "skipped";

    // ==================== 发布状态（bdst_dev_task.release_state） ====================

    public static final String RELEASE_UNPUBLISHED = "10";
    public static final String RELEASE_PUBLISHED = "20";

    /** 已下线：本期不做（Q7），仅保留语义 */
    public static final String RELEASE_OFFLINE = "30";

    // ==================== 审核状态（bdst_dev_submit.audit_state） ====================

    public static final String AUDIT_WAIT = "10";
    public static final String AUDIT_PASS = "20";
    public static final String AUDIT_REJECT = "30";

    // ==================== 提交对象 / 触发方式 / 重跑标识 ====================

    public static final String BIZ_FLOW = "flow";
    public static final String BIZ_NODE = "node";

    public static final String TRIGGER_MANUAL = "manual";
    public static final String TRIGGER_SCHEDULE = "schedule";

    public static final String RERUN_NO = "00";
    public static final String RERUN_YES = "10";

    // ==================== 节点执行错误码（bdst_dev_node_run.error_code） ====================

    /** 节点执行超时 */
    public static final String ERR_TIMEOUT = "TIMEOUT";

    /** 上游失败导致跳过 */
    public static final String ERR_UPSTREAM_FAILED = "UPSTREAM_FAILED";

    /** 流程上游依赖数据集最近一次采集未成功：流程未开始执行，节点置跳过 */
    public static final String ERR_UPSTREAM_NOT_READY = "UPSTREAM_NOT_READY";

    /** 未部署执行运行时（python / shell 节点，Q4；pyspark 节点缺 spark-submit 配置时也落此码） */
    public static final String ERR_RUNTIME_NOT_DEPLOYED = "RUNTIME_NOT_DEPLOYED";

    /** 应用重启导致执行中断（B5 启动自愈） */
    public static final String ERR_PROCESS_RESTARTED = "PROCESS_RESTARTED";

    /** 节点未填写脚本 */
    public static final String ERR_EMPTY_SCRIPT = "EMPTY_SCRIPT";

    /** 流程存在环（拓扑排序失败） */
    public static final String ERR_FLOW_CYCLE = "FLOW_CYCLE";

    /** 执行异常（节点执行器抛出的其它异常） */
    public static final String ERR_EXECUTE_FAILED = "EXECUTE_FAILED";

    /** 找不到上游输出或指定的列 */
    public static final String ERR_INPUT_MISSING = "INPUT_MISSING";

    /** 上游输出为空结果集，无法提取标量 */
    public static final String ERR_INPUT_EMPTY = "INPUT_EMPTY";

    /** 上游输出已过期或物化表已被清理 */
    public static final String ERR_INPUT_EXPIRED = "INPUT_EXPIRED";

    /** .table 引用跨不同数据源连接 */
    public static final String ERR_CROSS_CONNECT = "CROSS_CONNECT";

    /** 节点输出物化/建表/写表失败 */
    public static final String ERR_OUTPUT_FAILED = "OUTPUT_FAILED";

    /** empty_policy=fail 且上游输出为 0 行 */
    public static final String ERR_EMPTY_OUTPUT = "EMPTY_OUTPUT";

    /** 试跑脚本中包含 ${up...} 引用 */
    public static final String ERR_TRIAL_NEEDS_FLOW = "TRIAL_NEEDS_FLOW";

    /** 输出与声明的 schema（output_schema）不一致 */
    public static final String ERR_OUTPUT_SCHEMA = "OUTPUT_SCHEMA";

    /** 输出 provider 与节点类型不匹配 / 脚本未按契约产出 */
    public static final String ERR_OUTPUT_CONTRACT = "OUTPUT_CONTRACT";

    // ==================== 节点输出契约（bdst_dev_task / bdst_dev_node_output） ====================

    /** 数据来源：引擎捕获结果集 */
    public static final String OUTPUT_PROVIDER_ENGINE = "engine";

    /** 数据来源：脚本自行写入 staging 表（二期） */
    public static final String OUTPUT_PROVIDER_SCRIPT = "script";

    /** 数据来源：已写入业务表 */
    public static final String OUTPUT_PROVIDER_EXTERNAL = "external";

    /** 数据来源：不输出 */
    public static final String OUTPUT_PROVIDER_NONE = "none";

    /** 数据来源：结构化值（三期） */
    public static final String OUTPUT_PROVIDER_VALUE = "value";

    /** 数据来源：脚本产出的文件（三期，仅脚本类节点） */
    public static final String OUTPUT_PROVIDER_FILE = "file";

    /** 数据来源：脚本直接输出 JSON 数组（三期，仅脚本类节点） */
    public static final String OUTPUT_PROVIDER_INLINE = "inline";

    /** 交付形态：自动（<=1000行且<=1MB则inline，否则table） */
    public static final String OUTPUT_MODE_AUTO = "auto";

    /** 交付形态：内联 JSON */
    public static final String OUTPUT_MODE_INLINE = "inline";

    /** 交付形态：物化 staging 表 */
    public static final String OUTPUT_MODE_TABLE = "table";

    /** 输出类型：表句柄 */
    public static final String OUTPUT_KIND_TABLE = "table";

    /** 输出类型：内联 JSON */
    public static final String OUTPUT_KIND_INLINE = "inline";

    /** 输出记录状态：建表中 */
    public static final String OUTPUT_STATUS_CREATING = "creating";

    /** 输出记录状态：可用 */
    public static final String OUTPUT_STATUS_ACTIVE = "active";

    /** 输出记录状态：失败 */
    public static final String OUTPUT_STATUS_FAILED = "failed";

    /** 输出类型：脚本内联产出（value 也存 inline） */
    public static final String OUTPUT_FILE_KEY = "file";

    /** 代管类型：引擎代管的 staging 表（清理任务按 expire_date 清理） */
    public static final String OUTPUT_MANAGED_STAGING = "10";

    /** 代管类型：业务表（external，永不清理） */
    public static final String OUTPUT_MANAGED_EXTERNAL = "00";

    /** 空结果策略：空结果下游照常执行 */
    public static final String EMPTY_POLICY_EMPTY = "empty";

    /** 空结果策略：空结果上游判失败 */
    public static final String EMPTY_POLICY_FAIL = "fail";

    /** 默认输出名称 */
    public static final String DEFAULT_OUTPUT_NAME = "result";

    // ==================== 时次 / 业务日期格式 ====================

    /** 手工运行：触发时刻（秒级，天然唯一） */
    public static final String BATCH_MANUAL_PATTERN = "yyyyMMdd_HHmmss";

    /** 分钟调度时次 */
    public static final String BATCH_MINUTE_PATTERN = "yyyyMMdd_HHmm";

    /** 小时调度时次 */
    public static final String BATCH_HOUR_PATTERN = "yyyyMMdd_HH00";

    /** 天/周/月调度时次（严格时次，一天一个） */
    public static final String BATCH_DAY_PATTERN = "yyyyMMdd_0000";

    /** 业务日期（biz_date，脚本 ${bizdate} 占位符用） */
    public static final String BIZ_DATE_PATTERN = "yyyyMMdd";

    /** 执行日志落库前的截断上限（1MB，超出保留头尾，避免一个刷卡 SQL 把行写爆） */
    public static final int LOG_MAX_LENGTH = 1024 * 1024;

    /** 数据同步节点写库批量大小 */
    public static final int SYNC_BATCH_SIZE = 500;

    /** 数据同步节点的写入方式（bdst_dev_task.code_content 的 JSON 规格里 target.writeMode） */
    public static final String SYNC_WRITE_APPEND = "append";

    /** 追加改覆盖：先清空目标表再写入 */
    public static final String SYNC_WRITE_OVERWRITE = "overwrite";

    // ==================== dataId：OfflineDev.ns（项目 / 目录树 / 节点配置 / DAG） ====================

    public static final String ID_SELECT_PROJECT = "OfflineDev.selectProject";
    public static final String ID_SELECT_CATALOG_TREE = "OfflineDev.selectCatalogTree";
    public static final String ID_SELECT_CATALOG_BY_ID = "OfflineDev.selectCatalogById";
    public static final String ID_SELECT_CATALOG_CHILDREN = "OfflineDev.selectCatalogChildren";
    public static final String ID_SELECT_CATALOG_NAME_COUNT = "OfflineDev.selectCatalogNameCount";
    public static final String ID_SELECT_CATALOG_TASK_IDS = "OfflineDev.selectCatalogTaskIds";
    public static final String ID_SELECT_FLOW_NODES = "OfflineDev.selectFlowNodes";
    public static final String ID_SELECT_FLOW_OWNED_NODES = "OfflineDev.selectFlowOwnedNodes";
    public static final String ID_SELECT_FLOW_EDGES = "OfflineDev.selectFlowEdges";
    public static final String ID_SELECT_FLOW_NODE_IDS = "OfflineDev.selectFlowNodeIds";
    public static final String ID_SELECT_NODE_USAGE = "OfflineDev.selectNodeUsage";
    public static final String ID_SELECT_TASK_BY_CATALOG_ID = "OfflineDev.selectTaskByCatalogId";
    public static final String ID_SELECT_TASK_DEP_BY_TASK_ID = "OfflineDev.selectTaskDepByTaskId";
    public static final String ID_SELECT_TASK_DEP_BY_FLOW = "OfflineDev.selectTaskDepByFlow";
    public static final String ID_SELECT_SCHEDULABLE_TASKS = "OfflineDev.selectSchedulableTasks";
    public static final String ID_SELECT_FLOW_CRON_NODES = "OfflineDev.selectFlowCronNodes";
    public static final String ID_SELECT_FLOW_SCHEDULE = "OfflineDev.selectFlowSchedule";
    public static final String ID_SELECT_USER_BY_ACCOUNT = "OfflineDev.selectUserByAccount";
    public static final String ID_INSERT_CATALOG = "OfflineDev.insertCatalog";
    public static final String ID_INSERT_TASK = "OfflineDev.insertTask";
    public static final String ID_UPDATE_CATALOG_NAME = "OfflineDev.updateCatalogName";
    /** @deprecated 改用 ID_UPDATE_FLOW_NODE_POS */
    @Deprecated
    public static final String ID_UPDATE_CATALOG_POS = "OfflineDev.updateCatalogPos";
    /** @deprecated 改用 ID_CLEAR_FLOW_NODE_POS */
    @Deprecated
    public static final String ID_CLEAR_CATALOG_POS = "OfflineDev.clearCatalogPos";
    public static final String ID_UPDATE_CATALOG_MEMO = "OfflineDev.updateCatalogMemo";
    public static final String ID_UPDATE_CATALOG_OWNER = "OfflineDev.updateCatalogOwner";
    public static final String ID_UPDATE_CATALOG_PARENT = "OfflineDev.updateCatalogParent";
    /** @deprecated 节点支持多流程引用，改用 bdst_dev_flow_node */
    @Deprecated
    public static final String ID_UPDATE_CATALOG_FLOW = "OfflineDev.updateCatalogFlow";
    public static final String ID_SELECT_FLOW_NODE = "OfflineDev.selectFlowNode";
    public static final String ID_INSERT_FLOW_NODE = "OfflineDev.insertFlowNode";
    public static final String ID_UPDATE_FLOW_NODE_POS = "OfflineDev.updateFlowNodePos";
    public static final String ID_CLEAR_FLOW_NODE_POS = "OfflineDev.clearFlowNodePos";
    public static final String ID_DELETE_FLOW_NODE = "OfflineDev.deleteFlowNode";
    public static final String ID_DELETE_FLOW_NODES_BY_FLOW = "OfflineDev.deleteFlowNodesByFlow";
    public static final String ID_DELETE_FLOW_NODES_BY_CATALOG = "OfflineDev.deleteFlowNodesByCatalog";
    public static final String ID_SELECT_FLOW_EDGES_BY_NODE = "OfflineDev.selectFlowEdgesByNode";
    public static final String ID_UPDATE_TASK_SCRIPT = "OfflineDev.updateTaskScript";
    /** 只改执行库（SQL 节点在脚本编辑器里选库后随脚本一起落库，不动其它调度字段） */
    public static final String ID_UPDATE_TASK_TARGET_CONNECT = "OfflineDev.updateTaskTargetConnect";
    public static final String ID_UPDATE_TASK_SCHEDULE = "OfflineDev.updateTaskSchedule";
    public static final String ID_UPDATE_FLOW_SCHEDULE = "OfflineDev.updateFlowSchedule";
    public static final String ID_DELETE_CATALOG = "OfflineDev.deleteCatalog";
    public static final String ID_DELETE_TASK = "OfflineDev.deleteTask";
    public static final String ID_DELETE_FLOW_EDGES = "OfflineDev.deleteFlowEdges";
    public static final String ID_DELETE_EDGES_BY_NODE_ID = "OfflineDev.deleteEdgesByNodeId";
    public static final String ID_INSERT_EDGE = "OfflineDev.insertEdge";
    public static final String ID_DELETE_TASK_DEP = "OfflineDev.deleteTaskDep";
    public static final String ID_INSERT_TASK_DEP = "OfflineDev.insertTaskDep";
    public static final String ID_UPDATE_FLOW_NODE_ALIAS = "OfflineDev.updateFlowNodeAlias";
    public static final String ID_UPDATE_TASK_OUTPUT = "OfflineDev.updateTaskOutput";
    public static final String ID_INSERT_NODE_OUTPUT = "OfflineDev.insertNodeOutput";
    public static final String ID_UPDATE_NODE_OUTPUT_STATUS = "OfflineDev.updateNodeOutputStatus";
    public static final String ID_SELECT_ACTIVE_NODE_OUTPUT = "OfflineDev.selectActiveNodeOutput";
    public static final String ID_SELECT_NODE_OUTPUT_BY_TOKEN = "OfflineDev.selectNodeOutputByToken";
    public static final String ID_SELECT_LATEST_NODE_OUTPUT = "OfflineDev.selectLatestNodeOutput";
    public static final String ID_DELETE_NODE_OUTPUT = "OfflineDev.deleteNodeOutput";
    public static final String ID_SELECT_EXPIRED_NODE_OUTPUT = "OfflineDev.selectExpiredNodeOutput";

    // ==================== dataId：OfflineSubmit.ns（提交 + 审核） ====================

    public static final String ID_INSERT_SUBMIT = "OfflineSubmit.insertSubmit";
    public static final String ID_SELECT_SUBMIT_LIST = "OfflineSubmit.selectSubmitList";
    public static final String ID_SELECT_SUBMIT_BY_ID = "OfflineSubmit.selectSubmitById";
    public static final String ID_SELECT_SUBMIT_BY_BIZ = "OfflineSubmit.selectSubmitByBiz";
    public static final String ID_SELECT_REVIEW_TREE = "OfflineSubmit.selectReviewTree";
    public static final String ID_UPDATE_AUDIT = "OfflineSubmit.updateAudit";
    public static final String ID_PUBLISH_FLOW_TASKS = "OfflineSubmit.publishFlowTasks";
    public static final String ID_PUBLISH_NODE_TASK = "OfflineSubmit.publishNodeTask";

    // ==================== dataId：FlowMonitor.ns（运行实例） ====================

    public static final String ID_INSERT_FLOW_RUN = "FlowMonitor.insertFlowRun";
    public static final String ID_INSERT_NODE_RUN = "FlowMonitor.insertNodeRun";
    public static final String ID_UPDATE_FLOW_RUN_START = "FlowMonitor.updateFlowRunStart";
    public static final String ID_UPDATE_FLOW_RUN_STATE = "FlowMonitor.updateFlowRunState";
    public static final String ID_UPDATE_FLOW_RUN_RERUN = "FlowMonitor.updateFlowRunRerun";
    public static final String ID_UPDATE_FLOW_RUN_FAIL_AFTER_RESTART = "FlowMonitor.updateFlowRunFailAfterRestart";
    public static final String ID_UPDATE_NODE_RUN_START = "FlowMonitor.updateNodeRunStart";
    public static final String ID_UPDATE_NODE_RUN_FINISH = "FlowMonitor.updateNodeRunFinish";
    public static final String ID_UPDATE_NODE_RUN_FAIL = "FlowMonitor.updateNodeRunFail";
    public static final String ID_UPDATE_NODE_RUN_FAIL_WAITING = "FlowMonitor.updateNodeRunFailWaiting";
    public static final String ID_UPDATE_NODE_RUN_RETRY = "FlowMonitor.updateNodeRunRetry";
    public static final String ID_UPDATE_NODE_RUN_SKIP = "FlowMonitor.updateNodeRunSkip";
    public static final String ID_UPDATE_NODE_RUN_RERUN_ALL = "FlowMonitor.updateNodeRunRerunAll";
    public static final String ID_UPDATE_NODE_RUN_RERUN_ONE = "FlowMonitor.updateNodeRunRerunOne";
    public static final String ID_UPDATE_NODE_RUN_FAIL_AFTER_RESTART = "FlowMonitor.updateNodeRunFailAfterRestart";
    public static final String ID_SELECT_FLOW_RUN_BY_BATCH = "FlowMonitor.selectFlowRunByBatch";
    public static final String ID_SELECT_FLOW_RUN_BY_ID = "FlowMonitor.selectFlowRunById";
    public static final String ID_SELECT_FLOW_RUN_BY_FLOW = "FlowMonitor.selectFlowRunByFlow";
    public static final String ID_SELECT_FLOW_RUN_LIST = "FlowMonitor.selectFlowRunList";
    public static final String ID_SELECT_FLOW_RUN_STAT = "FlowMonitor.selectFlowRunStat";
    public static final String ID_SELECT_RUNNING_FLOW_RUN_BY_FLOW = "FlowMonitor.selectRunningFlowRunByFlow";
    public static final String ID_SELECT_RUNNING_FLOW_RUNS = "FlowMonitor.selectRunningFlowRuns";
    public static final String ID_SELECT_RUNNING_NODE_RUNS = "FlowMonitor.selectRunningNodeRuns";
    public static final String ID_SELECT_NODE_RUN_BY_FLOW_RUN = "FlowMonitor.selectNodeRunByFlowRun";
    public static final String ID_SELECT_NODE_RUN_STATE = "FlowMonitor.selectNodeRunState";
    public static final String ID_SELECT_FLOW_NODES_WITH_TASK = "FlowMonitor.selectFlowNodesWithTask";
    public static final String ID_SELECT_NODE_OUTPUT_BY_FLOW_RUN = "FlowMonitor.selectNodeOutputByFlowRun";
}

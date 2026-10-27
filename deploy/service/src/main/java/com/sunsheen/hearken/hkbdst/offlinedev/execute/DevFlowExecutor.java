package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.offlinedev.DevDataPort;
import com.sunsheen.hearken.hkbdst.offlinedev.DevFlowUpstreamCheck;
import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;

/**
 * 流程执行体（异步）：一次运行的完整执行过程（设计 §5.2、§5.3、§6）。
 *
 * <pre>
 * 抢占（CAS running）→ 装图（节点+脚本+连线+依赖+数据引用隐式边）→ 拓扑分层 → 逐层执行
 *   → 层内并发（同层无依赖）/ 层间等待 → 节点级重试与超时 → 上游失败则下游 skipped
 *   → 节点终态 CAS（带 execution_token）→ 发布 active 输出 → 流程终态（success / failed）
 * </pre>
 */
@Service("DevFlowExecutor")
public class DevFlowExecutor {

    private static final Logger logger = LoggerFactory.getLogger(DevFlowExecutor.class);

    @Autowired
    private DevDataPort dataPort;

    @Autowired
    private DevNodeExecutorFactory executorFactory;

    @Autowired
    private DevFlowUpstreamCheck upstreamCheck;

    @Autowired
    private DevOutputResolver outputResolver;

    @Autowired
    private DevNodeOutputStore outputStore;

    @Autowired
    private DevTargetResolver targetResolver;

    @Autowired
    @Qualifier("devFlowExecutor")
    private Executor devFlowExecutor;

    @Autowired
    @Qualifier("devFlowNodeExecutor")
    private Executor devFlowNodeExecutor;

    /** 同层并发开关：false 表示退化为串行执行（目标库连接数是硬约束时的逃生开关） */
    @Value("${dev.flow.parallel:true}")
    private boolean parallel;

    /** 同层最大并发度 */
    @Value("${dev.flow.max-parallel:4}")
    private int maxParallel;

    /** 重试等待上限（秒）：重试间隔以分钟配置，这里兜一个上限，避免长时间占用执行线程 */
    @Value("${dev.flow.retry-wait-max-seconds:600}")
    private int retryWaitMaxSeconds;

    /** 未配置超时的节点的等待上限（秒）：层内 Future.get 的兜底 */
    @Value("${dev.flow.node-wait-ceiling-seconds:7200}")
    private long nodeWaitCeilingSeconds;

    /** 输出保留天数（默认 7 天） */
    @Value("${dev.flow.output-retention-days:7}")
    private int outputRetentionDays = 7;

    @Autowired
    private Environment environment;

    @Value("${spring.profiles.active:dev}")
    private String activeProfile;

    /**
     * 判断当前是否为生产环境（prod）：流程执行器仅允许在 prod 环境运行。
     */
    private boolean isProd() {
        if (environment != null && environment.acceptsProfiles(Profiles.of("prod"))) {
            return true;
        }
        if (activeProfile != null) {
            for (String p : activeProfile.split("[,;\\s]+")) {
                if ("prod".equalsIgnoreCase(p.trim())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 提交异步执行（提交接口、重跑接口与调度器共用；失败不抛回调用方） */
    public void executeAsync(String runId) {
        if (!isProd()) {
            logger.warn("当前环境[{}]非生产环境(prod)，流程执行器放弃执行：run_id={}", activeProfile, runId);
            return;
        }
        try {
            devFlowExecutor.execute(() -> {
                try {
                    execute(runId);
                } catch (Throwable e) {
                    logger.error("流程运行异常：run_id={}", runId, e);
                    finishRun(runId, DevNodeConstants.RUN_FAILED, "执行体异常：" + rootMessage(e));
                }
            });
        } catch (TaskRejectedException e) {
            logger.error("流程执行线程池已满，实例直接置失败：run_id={}", runId, e);
            finishRun(runId, DevNodeConstants.RUN_FAILED, "执行线程池已满，请稍后重试");
        }
    }

    /** 同步执行一次（供内部调用与联调；正常入口是 {@link #executeAsync}） */
    public void execute(String runId) {
        if (!isProd()) {
            logger.warn("当前环境[{}]非生产环境(prod)，流程执行器放弃执行：run_id={}", activeProfile, runId);
            return;
        }
        Map<String, Object> run = dataPort.selectById(DevNodeConstants.ID_SELECT_FLOW_RUN_BY_ID, "run_id", runId);
        if (run.isEmpty()) {
            logger.warn("运行实例不存在，放弃执行：run_id={}", runId);
            return;
        }
        String flowId = DevValues.str(run.get("flow_id"));
        if (DevNodeConstants.RUN_RUNNING.equals(DevValues.str(run.get("run_state")))) {
            logger.warn("运行实例已在执行中，放弃本次执行：run_id={}", runId);
            return;
        }

        // 0. 抢占执行权（CAS：影响 0 行说明已有执行线程在跑）
        dataPort.save(DevNodeConstants.ID_UPDATE_FLOW_RUN_START, single("run_id", runId));

        // 1. 进程内并发防重
        if (DevFlowRunningRegistry.isRunning(flowId)) {
            logger.warn("流程[{}]已有运行中的执行体，实例置失败：run_id={}", flowId, runId);
            markWaitingNodesFailed(runId, DevNodeConstants.ERR_EXECUTE_FAILED,
                    "相同流程正在运行，本次执行被跳过");
            finishRun(runId, DevNodeConstants.RUN_FAILED, "相同流程正在运行");
            return;
        }
        DevFlowRunningRegistry.register(flowId);
        try {
            runLevels(runId, run);
        } finally {
            DevFlowRunningRegistry.release(flowId);
        }
    }

    /** 分层执行主体 */
    private void runLevels(String runId, Map<String, Object> run) {
        String flowId = DevValues.str(run.get("flow_id"));
        String bizDate = DevValues.str(run.get("biz_date"));
        String runBatch = DevValues.str(run.get("run_batch"));

        // 1. 上游依赖门禁
        DevFlowUpstreamCheck.Result upstream = upstreamCheck.check(flowId);
        if (!upstream.isPassed()) {
            String message = upstream.getMessage();
            logger.warn("流程[{}]上游依赖未就绪，本次运行不执行节点：run_id={}，{}", flowId, runId, message);
            int skipped = markWaitingNodesSkipped(runId, DevNodeConstants.ERR_UPSTREAM_NOT_READY, message);
            logger.info("流程[{}]上游依赖未就绪，已记录运行日志并将 {} 个节点置为 skipped：run_id={}",
                    flowId, skipped, runId);
            finishRun(runId, DevNodeConstants.RUN_FAILED, message);
            return;
        }

        // 2. 装图：节点 + 脚本 + 连线 + 依赖 + 数据引用隐式边
        Map<String, CatalogNode> nodes = new LinkedHashMap<>();
        Map<String, DevTask> tasks = new LinkedHashMap<>();
        Map<String, String> aliasToCatalogId = new LinkedHashMap<>();

        for (Map<String, Object> row : dataPort.selectListById(
                DevNodeConstants.ID_SELECT_FLOW_NODES_WITH_TASK, "flow_id", flowId)) {
            CatalogNode node = CatalogNode.of(row);
            if (node.getCatalogId().isEmpty()) {
                continue;
            }
            nodes.put(node.getCatalogId(), node);
            tasks.put(node.getCatalogId(), DevTask.of(row));
            if (node.getNodeAlias() != null && !node.getNodeAlias().trim().isEmpty()) {
                aliasToCatalogId.put(node.getNodeAlias().trim(), node.getCatalogId());
            }
            aliasToCatalogId.put(node.getCatalogId(), node.getCatalogId());
        }
        if (tasks.isEmpty()) {
            markWaitingNodesFailed(runId, DevNodeConstants.ERR_EXECUTE_FAILED, "流程下没有可执行的节点");
            finishRun(runId, DevNodeConstants.RUN_FAILED, "流程下没有可执行的节点");
            return;
        }

        List<String[]> edges = new ArrayList<>();
        for (Map<String, Object> edge : dataPort.selectListById(DevNodeConstants.ID_SELECT_FLOW_EDGES, "flow_id", flowId)) {
            String from = DevValues.str(edge.get("from_node_id"));
            String to = DevValues.str(edge.get("to_node_id"));
            if (tasks.containsKey(from) && tasks.containsKey(to)) {
                edges.add(new String[] { from, to });
            }
        }
        // 任务属性里的上游依赖也算依赖边
        for (Map<String, Object> dep : dataPort.selectListById(DevNodeConstants.ID_SELECT_TASK_DEP_BY_FLOW, "flow_id", flowId)) {
            String up = DevValues.str(dep.get("up_task_id"));
            String task = DevValues.str(dep.get("task_id"));
            if (tasks.containsKey(up) && tasks.containsKey(task)) {
                edges.add(new String[] { up, task });
            }
        }

        // 引用即依赖：扫描脚本与同步规格里的数据流引用，作为隐式依赖边加入 DAG
        for (Map.Entry<String, DevTask> entry : tasks.entrySet()) {
            String toNodeId = entry.getKey();
            DevTask task = entry.getValue();
            Set<String> upAliases = DevReferenceParser.extractUpstreamNodes(task.getCodeContent());
            for (String alias : upAliases) {
                String fromNodeId = aliasToCatalogId.get(alias);
                if (fromNodeId != null && tasks.containsKey(fromNodeId)) {
                    if (fromNodeId.equals(toNodeId)) {
                        String msg = "节点[" + nodes.get(toNodeId).getNodeName() + "]不能引用自己的输出";
                        markWaitingNodesFailed(runId, DevNodeConstants.ERR_FLOW_CYCLE, msg);
                        finishRun(runId, DevNodeConstants.RUN_FAILED, msg);
                        return;
                    }
                    edges.add(new String[] { fromNodeId, toNodeId });
                }
            }
        }

        Map<String, Set<String>> upstreams = new LinkedHashMap<>();
        for (String nodeId : tasks.keySet()) {
            upstreams.put(nodeId, new LinkedHashSet<>());
        }
        for (String[] edge : edges) {
            upstreams.get(edge[1]).add(edge[0]);
        }

        DevFlowDag dag = DevFlowDag.of(tasks.keySet(), edges);
        if (dag.hasCycle()) {
            String message = "作业流程存在环，无法执行：" + String.join(" → ", dag.cycleNodes());
            logger.error("{}（run_id={}）", message, runId);
            markWaitingNodesFailed(runId, DevNodeConstants.ERR_FLOW_CYCLE, message);
            finishRun(runId, DevNodeConstants.RUN_FAILED, message);
            return;
        }

        // 3. 逐层执行
        Semaphore permits = new Semaphore(Math.max(1, maxParallel));
        Set<String> dirty = new LinkedHashSet<>();
        boolean anyFailed = false;
        for (List<String> level : dag.getLevels()) {
            Map<String, Map<String, Object>> nodeRunIndex = indexNodeRuns(runId);
            List<String> pending = new ArrayList<>();
            for (String nodeId : level) {
                Map<String, Object> nodeRun = nodeRunIndex.get(nodeId);
                if (nodeRun == null) {
                    logger.warn("节点[{}]在本实例里没有对应的节点实例，跳过：run_id={}", nodeId, runId);
                    continue;
                }
                boolean waiting = DevNodeConstants.RUN_WAITING.equals(DevValues.str(nodeRun.get("run_state")));
                if (!waiting && !isDirtyDownstream(nodeId, upstreams, dirty)) {
                    continue;
                }
                pending.add(nodeId);
            }
            if (pending.isEmpty()) {
                continue;
            }
            List<NodeExecution> executions = executeLevel(runId, flowId, runBatch, bizDate,
                    pending, nodes, tasks, nodeRunIndex, upstreams, aliasToCatalogId, permits);
            for (NodeExecution execution : executions) {
                if (execution.abandoned) {
                    logger.info("节点执行权已转移，本轮执行体退出：run_id={}，node_id={}", runId, execution.nodeId);
                    return;
                }
                if (execution.success) {
                    dirty.add(execution.nodeId);
                } else {
                    anyFailed = true;
                }
            }
            if (anyFailed) {
                break;
            }
        }

        // 4. 终态
        if (anyFailed) {
            int skipped = markWaitingNodesSkipped(runId);
            finishRun(runId, DevNodeConstants.RUN_FAILED,
                    "存在执行失败的节点" + (skipped > 0 ? "，下游 " + skipped + " 个节点已跳过" : ""));
        } else {
            finishRun(runId, DevNodeConstants.RUN_SUCCESS, "全部节点执行成功");
        }
    }

    private boolean isDirtyDownstream(String nodeId, Map<String, Set<String>> upstreams, Set<String> dirty) {
        for (String up : upstreams.get(nodeId)) {
            if (dirty.contains(up)) {
                return true;
            }
        }
        return false;
    }

    /** 执行一层：层内并发（可开关），层间等待 */
    private List<NodeExecution> executeLevel(String runId, String flowId, String runBatch, String bizDate,
                                             List<String> pending, Map<String, CatalogNode> nodes,
                                             Map<String, DevTask> tasks,
                                             Map<String, Map<String, Object>> nodeRunIndex,
                                             Map<String, Set<String>> upstreams,
                                             Map<String, String> aliasToCatalogId,
                                             Semaphore permits) {
        List<NodeExecution> executions = new ArrayList<>();
        Map<CompletableFuture<DevNodeResult>, NodeExecution> futures = new LinkedHashMap<>();
        Map<NodeExecution, Long> waits = new LinkedHashMap<>();
        for (String nodeId : pending) {
            String nodeRunId = DevValues.str(nodeRunIndex.get(nodeId).get("node_run_id"));
            if (nodeRunId.isEmpty()) {
                logger.warn("节点[{}]在本实例里没有对应的节点实例，跳过：run_id={}", nodeId, runId);
                continue;
            }
            NodeExecution execution = new NodeExecution(nodeId, nodeRunId);
            executions.add(execution);
            CatalogNode node = nodes.get(nodeId);
            DevTask task = tasks.get(nodeId);
            List<Map<String, Object>> upstreamResults = upstreamRows(upstreams.get(nodeId), nodeRunIndex);
            if (!parallel) {
                collect(execution, runGuarded(permits, upstreamResults, runId, flowId, runBatch, bizDate,
                        node, task, nodeRunId, aliasToCatalogId));
                continue;
            }
            futures.put(CompletableFuture.supplyAsync(
                    () -> runGuarded(permits, upstreamResults, runId, flowId, runBatch, bizDate, node, task, nodeRunId, aliasToCatalogId),
                    devFlowNodeExecutor), execution);
            waits.put(execution, waitSeconds(task));
        }
        for (Map.Entry<CompletableFuture<DevNodeResult>, NodeExecution> entry : futures.entrySet()) {
            NodeExecution execution = entry.getValue();
            try {
                collect(execution, entry.getKey().get(waits.get(execution), TimeUnit.SECONDS));
            } catch (TimeoutException e) {
                entry.getKey().cancel(true);
                String message = "节点执行超时（层内等待上限 " + waits.get(execution) + " 秒），已判定失败";
                logger.error("{}：run_id={}，node_id={}", message, runId, execution.nodeId);
                markTimeout(execution.nodeRunId, waits.get(execution), message);
                execution.success = false;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                execution.success = false;
                execution.result = DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, "执行被中断");
            } catch (Exception e) {
                logger.error("等待节点执行结果异常：run_id={}，node_id={}", runId, execution.nodeId, e);
                execution.success = false;
                execution.result = DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, rootMessage(e));
            }
        }
        return executions;
    }

    private void collect(NodeExecution execution, DevNodeResult result) {
        execution.result = result;
        execution.abandoned = result != null && result.isAbandoned();
        execution.success = result != null && result.isSuccess();
    }

    private long waitSeconds(DevTask task) {
        int timeout = task == null ? 0 : task.timeoutSeconds();
        return timeout > 0 ? timeout + 30L : Math.max(60L, nodeWaitCeilingSeconds);
    }

    private DevNodeResult runGuarded(Semaphore permits, List<Map<String, Object>> upstreamResults,
                                     String runId, String flowId, String runBatch,
                                     String bizDate, CatalogNode node, DevTask task, String nodeRunId,
                                     Map<String, String> aliasToCatalogId) {
        boolean acquired = false;
        try {
            permits.acquire();
            acquired = true;
            return runNode(upstreamResults, runId, flowId, runBatch, bizDate, node, task, nodeRunId, aliasToCatalogId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, "等待执行许可被中断");
        } catch (Throwable t) {
            logger.error("节点执行异常：run_id={}，node_id={}", runId, node == null ? "" : node.getCatalogId(), t);
            return DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, rootMessage(t));
        } finally {
            if (acquired) {
                permits.release();
            }
        }
    }

    /** 执行单个节点：置 running（带 token） → 执行 → CAS 写终态 → 发布 active 输出 */
    private DevNodeResult runNode(List<Map<String, Object>> upstreamResults, String runId, String flowId,
                                  String runBatch, String bizDate, CatalogNode node, DevTask task,
                                  String nodeRunId, Map<String, String> aliasToCatalogId) {
        String executionToken = DevValues.newId();
        dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_START, row(
                "node_run_id", nodeRunId,
                "execution_token", executionToken));

        DevNodeContext ctx = new DevNodeContext(node, task, runId, flowId, bizDate, runBatch, nodeRunId);
        ctx.setExecutionToken(executionToken);
        ctx.setOutputResolver(outputResolver);
        ctx.setUpstreamCatalogMap(aliasToCatalogId);
        ctx.setUpstreamResults(upstreamResults);
        ctx.logUpstreamReuse();

        int retryTimes = task.retryTimesValue();
        int retryInterval = task.retryIntervalValue();
        DevNodeResult result = null;
        for (int attempt = 0; attempt <= retryTimes; attempt++) {
            String state = readNodeRunState(nodeRunId);
            if (!DevNodeConstants.RUN_RUNNING.equals(state)) {
                return DevNodeResult.abandon("节点执行权已转移（当前状态 " + state + "），本轮执行体放弃");
            }
            ctx.beginAttempt(attempt);
            try {
                result = executorFactory.of(task.getNodeType()).execute(ctx);
            } catch (Throwable t) {
                result = DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, rootMessage(t));
            }
            if (result.isSuccess()) {
                break;
            }
            if (attempt < retryTimes) {
                dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_RETRY, row(
                        "node_run_id", nodeRunId,
                        "retry_count", attempt + 1,
                        "log_text", DevValues.cutLog(ctx.logText())));
                int waitSeconds = Math.min(retryInterval * 60, Math.max(retryWaitMaxSeconds, 0));
                ctx.warn("执行失败：" + result.getErrorMsg() + "；等待 " + retryInterval
                        + " 分钟后重试（第 " + (attempt + 1) + "/" + retryTimes + " 次）");
                sleepQuietly(waitSeconds);
            }
        }

        int duration = ctx.durationSeconds();
        if (result != null && result.isSuccess()) {
            // CAS 写终态：带 execution_token，确保当前线程仍然持有该执行权
            int updated = dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_FINISH, row(
                    "node_run_id", nodeRunId,
                    "duration_sec", duration,
                    "read_rows", result.getReadRows(),
                    "write_rows", result.getWriteRows(),
                    "fail_rows", result.getFailRows(),
                    "log_text", DevValues.cutLog(ctx.logText()),
                    "result_json", result.getResultJson(),
                    "execution_token", executionToken));
            // 落库返回值不一定是「影响行数」（平台可能只给统一响应体，拿不到时为 -1），
            // 因此以「回查终态 + 令牌」为准：只有真的写成 success 且 token 仍是本轮，才发布输出
            if (!ownsNodeRun(nodeRunId, executionToken, DevNodeConstants.RUN_SUCCESS)) {
                logger.warn("节点终态未能写成本轮 success（落库返回 {}），说明已被重跑接管：node_run_id={}，token={}",
                        updated, nodeRunId, executionToken);
                cleanupAbandonedOutputs(result.getOutputs());
                return DevNodeResult.abandon("节点执行权已转移，放弃发布输出");
            }

            // CAS 成功后发布 active 输出
            publishActiveOutputs(result.getOutputs());
            return result;
        }

        String errorCode = result == null ? DevNodeConstants.ERR_EXECUTE_FAILED : DevValues.str(result.getErrorCode());
        String errorMsg = result == null ? "节点执行失败" : DevValues.str(result.getErrorMsg());
        int updated = dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_FAIL, row(
                "node_run_id", nodeRunId,
                "duration_sec", duration,
                "read_rows", result == null ? 0L : result.getReadRows(),
                "write_rows", result == null ? 0L : result.getWriteRows(),
                "fail_rows", result == null ? 0L : result.getFailRows(),
                "error_code", errorCode.isEmpty() ? DevNodeConstants.ERR_EXECUTE_FAILED : errorCode,
                "error_msg", cut(errorMsg, 1000),
                "log_text", DevValues.cutLog(ctx.logText()),
                "execution_token", executionToken));

        if (result != null) {
            for (DevNodeOutput out : result.getOutputs()) {
                outputStore.markFailed(out.getOutputId(), errorMsg);
            }
        }
        return result == null ? DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, errorMsg) : result;
    }

    /** 发布 active 输出 */
    private void publishActiveOutputs(List<DevNodeOutput> outputs) {
        if (outputs == null || outputs.isEmpty()) return;
        LocalDateTime expireDate = LocalDateTime.now().plusDays(Math.max(1, outputRetentionDays));
        for (DevNodeOutput out : outputs) {
            outputStore.markActive(out.getOutputId(), out.getRowCount(),
                    out.getColumnJson(), out.getInlineJson(), out.getSourceSql(),
                    DevNodeConstants.OUTPUT_MANAGED_STAGING.equals(out.getManaged()) ? expireDate : null);
        }
    }

    /** 清理失去执行权或重跑接管时的废弃 staging 表与输出记录 */
    private void cleanupAbandonedOutputs(List<DevNodeOutput> outputs) {
        if (outputs == null || outputs.isEmpty()) return;
        for (DevNodeOutput out : outputs) {
            outputStore.markFailed(out.getOutputId(), "节点执行权已转移，输出被丢弃");
            if (out.isTable() && DevNodeConstants.OUTPUT_MANAGED_STAGING.equals(out.getManaged())
                    && out.getTableName() != null && out.getTableName().contains("bdst_stg_")) {
                try {
                    DevTargetResolver.Target target = targetResolver.resolve(out.getConnectId());
                    try (Connection conn = target.getDataSource().getConnection()) {
                        DevStagingTables.dropStagingTable(conn, out.getTableName());
                    }
                } catch (Exception e) {
                    logger.warn("清理废弃 staging 表异常: {}", out.getTableName(), e);
                }
            }
        }
    }

    private void markTimeout(String nodeRunId, long waitSeconds, String message) {
        dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_FAIL, row(
                "node_run_id", nodeRunId,
                "duration_sec", waitSeconds,
                "read_rows", 0L,
                "write_rows", 0L,
                "fail_rows", 0L,
                "error_code", DevNodeConstants.ERR_TIMEOUT,
                "error_msg", cut(message, 1000),
                "log_text", DevValues.cutLog("[ERROR] " + message + "\n")));
    }

    private void finishRun(String runId, String runState, String note) {
        Map<String, Object> run = dataPort.selectById(DevNodeConstants.ID_SELECT_FLOW_RUN_BY_ID, "run_id", runId);
        if (run.isEmpty()) {
            return;
        }
        String current = DevValues.str(run.get("run_state"));
        if (!DevNodeConstants.RUN_RUNNING.equals(current)) {
            logger.info("实例[{}]当前状态为 {}（可能已被重跑接管），不再写终态：{}", runId, current, note);
            return;
        }
        int duration = DevValues.secondsBetween(DevValues.toLocalDateTime(run.get("start_time")), LocalDateTime.now());
        dataPort.save(DevNodeConstants.ID_UPDATE_FLOW_RUN_STATE, row(
                "run_id", runId,
                "run_state", runState,
                "duration_sec", duration));
        logger.info("流程运行结束：run_id={}，状态={}，耗时={}s，{}", runId, runState, duration, note);
    }

    private void markWaitingNodesFailed(String runId, String errorCode, String message) {
        for (Map<String, Object> nodeRun : nodeRuns(runId)) {
            if (!DevNodeConstants.RUN_WAITING.equals(DevValues.str(nodeRun.get("run_state")))) {
                continue;
            }
            dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_FAIL_WAITING, row(
                    "node_run_id", DevValues.str(nodeRun.get("node_run_id")),
                    "error_code", errorCode,
                    "error_msg", cut(message, 1000),
                    "log_text", DevValues.cutLog("[ERROR] " + message + "\n")));
        }
    }

    private int markWaitingNodesSkipped(String runId) {
        return markWaitingNodesSkipped(runId, DevNodeConstants.ERR_UPSTREAM_FAILED, "上游节点执行失败，本节点未执行");
    }

    private int markWaitingNodesSkipped(String runId, String errorCode, String message) {
        int count = 0;
        for (Map<String, Object> nodeRun : nodeRuns(runId)) {
            if (!DevNodeConstants.RUN_WAITING.equals(DevValues.str(nodeRun.get("run_state")))) {
                continue;
            }
            dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_SKIP, row(
                    "node_run_id", DevValues.str(nodeRun.get("node_run_id")),
                    "error_code", errorCode,
                    "error_msg", message,
                    "log_text", DevValues.cutLog("[WARN] " + message + "（error_code=" + errorCode + "）\n")));
            count++;
        }
        return count;
    }

    private List<Map<String, Object>> nodeRuns(String runId) {
        return dataPort.selectListById(DevNodeConstants.ID_SELECT_NODE_RUN_BY_FLOW_RUN, "run_id", runId);
    }

    private Map<String, Map<String, Object>> indexNodeRuns(String runId) {
        Map<String, Map<String, Object>> index = new LinkedHashMap<>();
        for (Map<String, Object> nodeRun : nodeRuns(runId)) {
            index.put(DevValues.str(nodeRun.get("node_id")), nodeRun);
        }
        return index;
    }

    private List<Map<String, Object>> upstreamRows(Set<String> upstreamIds,
                                                   Map<String, Map<String, Object>> nodeRunIndex) {
        List<Map<String, Object>> rows = new ArrayList<>();
        if (upstreamIds == null) {
            return rows;
        }
        for (String upstreamId : upstreamIds) {
            Map<String, Object> row = nodeRunIndex.get(upstreamId);
            if (row != null) {
                rows.add(row);
            }
        }
        return rows;
    }

    private String readNodeRunState(String nodeRunId) {
        Map<String, Object> row = dataPort.selectById(DevNodeConstants.ID_SELECT_NODE_RUN_STATE, "node_run_id", nodeRunId);
        return DevValues.str(row.get("run_state"));
    }

    /**
     * 回查节点实例：状态与执行令牌都仍是本轮，才认为本轮仍持有执行权。
     * 不依赖 {@code DevDataPort.save()} 的返回值（平台可能只返回统一响应体，拿不到影响行数）。
     */
    private boolean ownsNodeRun(String nodeRunId, String executionToken, String expectedState) {
        Map<String, Object> row = dataPort.selectById(DevNodeConstants.ID_SELECT_NODE_RUN_STATE, "node_run_id", nodeRunId);
        String state = DevValues.str(row.get("run_state"));
        String token = DevValues.str(row.get("execution_token"));
        return expectedState.equalsIgnoreCase(state) && executionToken != null && executionToken.equals(token);
    }

    private void sleepQuietly(int seconds) {
        if (seconds <= 0) {
            return;
        }
        try {
            TimeUnit.SECONDS.sleep(seconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String cut(String message, int maxLength) {
        String text = message == null ? "" : message;
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    private String rootMessage(Throwable e) {
        Throwable current = e;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.trim().isEmpty() ? current.getClass().getSimpleName() : message;
    }

    private Map<String, Object> single(String key, Object value) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(key, value);
        return map;
    }

    private Map<String, Object> row(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }

    private static final class NodeExecution {
        private final String nodeId;
        private final String nodeRunId;
        private DevNodeResult result;
        private boolean success;
        private boolean abandoned;

        private NodeExecution(String nodeId, String nodeRunId) {
            this.nodeId = nodeId;
            this.nodeRunId = nodeRunId;
        }
    }
}

package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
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
 * 流程执行体（异步）：一次运行的完整执行过程（设计 §5.2、§5.3）。
 *
 * <pre>
 * 抢占（CAS running）→ 装图（节点+脚本+连线+依赖）→ 拓扑分层 → 逐层执行
 *   → 层内并发（同层无依赖）/ 层间等待 → 节点级重试与超时 → 上游失败则下游 skipped
 *   → 流程终态（success / failed）→ 释放进程内登记
 * </pre>
 *
 * <p><b>状态写入规则</b>：节点终态一律带 CAS（{@code WHERE run_state='running'}），
 * 只有「当前执行体」能写；流程终态同样带 CAS（{@code WHERE run_state='running'}），
 * 所以重跑把状态置回 {@code waiting} 后，旧的僵尸线程回来写不进任何状态（§5.8 B1/B2）。
 * 节点执行权已转移时执行体返回 {@link DevNodeResult#abandon}，本轮直接退出、不写终态。
 *
 * <p><b>重跑语义</b>：只执行 {@code waiting} 的节点（重跑会把目标节点重置为 waiting）
 * 以及这些节点的下游；正常运行时全部节点都是 waiting，与「从第一层跑到最后一层」等价。
 *
 * <p><b>线程池</b>：执行体本身跑在 {@code devFlowExecutor}（流程级），节点任务提交到
 * {@code devFlowNodeExecutor}（节点级）——两者分开是为了避免「流程线程等自己线程池里的任务」
 * 造成死锁（流程线程会阻塞等待同层节点结果）。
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
        executeAsync(runId, true, Collections.emptyList());
    }

    public void executeAsync(String runId, boolean cascadeDownstream) {
        executeAsync(runId, cascadeDownstream, Collections.emptyList());
    }

    public void executeAsync(String runId, boolean cascadeDownstream, Collection<String> targetNodeIds) {
        if (!isProd()) {
            logger.warn("当前环境[{}]非生产环境(prod)，流程执行器放弃执行：run_id={}", activeProfile, runId);
            return;
        }
        try {
            devFlowExecutor.execute(() -> {
                try {
                    execute(runId, cascadeDownstream, targetNodeIds);
                } catch (Throwable e) {
                    logger.error("流程运行异常：run_id={}", runId, e);
                    finishRun(runId, DevNodeConstants.RUN_FAILED, "执行体异常：" + rootMessage(e));
                }
            });
        } catch (TaskRejectedException e) {
            // 流程级线程池已满：实例已落库，明确置失败比静默排队更可查
            logger.error("流程执行线程池已满，实例直接置失败：run_id={}", runId, e);
            finishRun(runId, DevNodeConstants.RUN_FAILED, "执行线程池已满，请稍后重试");
        }
    }

    /** 同步执行一次（供内部调用与联调；正常入口是 {@link #executeAsync}） */
    public void execute(String runId) {
        execute(runId, true, Collections.emptyList());
    }

    public void execute(String runId, boolean cascadeDownstream) {
        execute(runId, cascadeDownstream, Collections.emptyList());
    }

    public void execute(String runId, boolean cascadeDownstream, Collection<String> targetNodeIds) {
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

        // 1. 进程内并发防重（重启即失忆，主防线是库里的 waiting/running 校验）
        if (DevFlowRunningRegistry.isRunning(flowId)) {
            logger.warn("流程[{}]已有运行中的执行体，实例置失败：run_id={}", flowId, runId);
            markWaitingNodesFailed(runId, DevNodeConstants.ERR_EXECUTE_FAILED,
                    "相同流程正在运行，本次执行被跳过");
            finishRun(runId, DevNodeConstants.RUN_FAILED, "相同流程正在运行");
            return;
        }
        DevFlowRunningRegistry.register(flowId);
        try {
            runLevels(runId, run, cascadeDownstream, targetNodeIds);
        } finally {
            DevFlowRunningRegistry.release(flowId);
        }
    }

    /** 分层执行主体 */
    private void runLevels(String runId, Map<String, Object> run, boolean cascadeDownstream, Collection<String> targetNodeIds) {
        String flowId = DevValues.str(run.get("flow_id"));
        String bizDate = DevValues.str(run.get("biz_date"));
        String runBatch = DevValues.str(run.get("run_batch"));

        // 1. 上游依赖门禁：任务属性里绑定的数据集最近一次采集全部成功后才允许开始执行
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

        // 2. 装图：节点 + 脚本 + 连线 + 依赖一次取全（运行期间的用户改动不影响本轮，B6）
        Map<String, CatalogNode> nodes = new LinkedHashMap<>();
        Map<String, DevTask> tasks = new LinkedHashMap<>();
        for (Map<String, Object> row : dataPort.selectListById(
                DevNodeConstants.ID_SELECT_FLOW_NODES_WITH_TASK, "flow_id", flowId)) {
            CatalogNode node = CatalogNode.of(row);
            if (node.getCatalogId().isEmpty()) {
                continue;
            }
            nodes.put(node.getCatalogId(), node);
            tasks.put(node.getCatalogId(), DevTask.of(row));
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
        // 任务属性里的上游依赖也算依赖边（画布连线与依赖配置两种表达都生效）
        for (Map<String, Object> dep : dataPort.selectListById(DevNodeConstants.ID_SELECT_TASK_DEP_BY_FLOW, "flow_id", flowId)) {
            String up = DevValues.str(dep.get("up_task_id"));
            String task = DevValues.str(dep.get("task_id"));
            if (tasks.containsKey(up) && tasks.containsKey(task)) {
                edges.add(new String[] { up, task });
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
        Set<String> targets = targetNodeIds != null ? new LinkedHashSet<>(targetNodeIds) : Collections.emptySet();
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
                // 单节点重跑模式：严格限制只有白名单内的目标节点允许加入 pending，下游节点一律忽略
                if (!cascadeDownstream && !targets.isEmpty() && !targets.contains(nodeId)) {
                    continue;
                }
                boolean waiting = DevNodeConstants.RUN_WAITING.equals(DevValues.str(nodeRun.get("run_state")));
                if (!waiting && (!cascadeDownstream || !isDirtyDownstream(nodeId, upstreams, dirty))) {
                    continue;
                }
                pending.add(nodeId);
            }
            if (pending.isEmpty()) {
                continue;
            }
            List<NodeExecution> executions = executeLevel(runId, flowId, runBatch, bizDate,
                    pending, nodes, tasks, nodeRunIndex, upstreams, permits);
            for (NodeExecution execution : executions) {
                if (execution.abandoned) {
                    logger.info("节点执行权已转移，本轮执行体退出：run_id={}，node_id={}", runId, execution.nodeId);
                    return;
                }
                if (execution.success) {
                    // 仅当允许级联重跑时，才将成功节点记入 dirty 以触发下游节点
                    if (cascadeDownstream) {
                        dirty.add(execution.nodeId);
                    }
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
            // 重新聚合流程下所有节点状态：只有所有节点均为 success 时，流程整体才为 success
            boolean hasOtherFailure = false;
            for (Map<String, Object> nr : nodeRuns(runId)) {
                String st = DevValues.str(nr.get("run_state"));
                if (!DevNodeConstants.RUN_SUCCESS.equals(st)) {
                    hasOtherFailure = true;
                    break;
                }
            }
            if (hasOtherFailure) {
                finishRun(runId, DevNodeConstants.RUN_FAILED, "部分节点重跑完成，流程中仍有未成功的节点");
            } else {
                finishRun(runId, DevNodeConstants.RUN_SUCCESS, "全部节点执行成功");
            }
        }
    }

    /** 上游是否在本轮被执行过（重跑指定节点时，下游跟着一起重跑） */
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
                                             Map<String, Set<String>> upstreams, Semaphore permits) {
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
            // 前置节点结果：重跑单个节点时上游不重新执行，直接把当时保存的结果交给本节点沿用
            List<Map<String, Object>> upstreamResults = upstreamRows(upstreams.get(nodeId), nodeRunIndex);
            if (!parallel) {
                collect(execution, runGuarded(permits, upstreamResults, runId, flowId, runBatch, bizDate,
                        node, task, nodeRunId));
                continue;
            }
            futures.put(CompletableFuture.supplyAsync(
                    () -> runGuarded(permits, upstreamResults, runId, flowId, runBatch, bizDate, node, task, nodeRunId),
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

    /** 层内等待上限：节点自身超时 + 30 秒缓冲；没配超时的节点用兜底上限 */
    private long waitSeconds(DevTask task) {
        int timeout = task == null ? 0 : task.timeoutSeconds();
        return timeout > 0 ? timeout + 30L : Math.max(60L, nodeWaitCeilingSeconds);
    }

    /** 取执行许可后再执行节点：并发度受 {@code dev.flow.max-parallel} 限制 */
    private DevNodeResult runGuarded(Semaphore permits, List<Map<String, Object>> upstreamResults,
                                     String runId, String flowId, String runBatch,
                                     String bizDate, CatalogNode node, DevTask task, String nodeRunId) {
        boolean acquired = false;
        try {
            permits.acquire();
            acquired = true;
            return runNode(upstreamResults, runId, flowId, runBatch, bizDate, node, task, nodeRunId);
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

    /** 执行单个节点：置 running → 尝试执行（含重试）→ 写终态（CAS） */
    private DevNodeResult runNode(List<Map<String, Object>> upstreamResults, String runId, String flowId,
                                  String runBatch, String bizDate, CatalogNode node, DevTask task,
                                  String nodeRunId) {
        dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_START, single("node_run_id", nodeRunId));
        DevNodeContext ctx = new DevNodeContext(node, task, runId, flowId, bizDate, runBatch, nodeRunId);
        // 重跑单个节点时，上游沿用「当时保存的执行结果」，本节点在此基础上执行；日志会写明沿用了哪些上游
        ctx.setUpstreamResults(upstreamResults);
        ctx.logUpstreamReuse();
        int retryTimes = task.retryTimesValue();
        int retryInterval = task.retryIntervalValue();
        DevNodeResult result = null;
        for (int attempt = 0; attempt <= retryTimes; attempt++) {
            String state = readNodeRunState(nodeRunId);
            if (!DevNodeConstants.RUN_RUNNING.equals(state)) {
                // B2：节点被重跑置回 waiting 或已被别的执行体接管 → 本轮不再写任何终态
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
            dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_FINISH, row(
                    "node_run_id", nodeRunId,
                    "duration_sec", duration,
                    "read_rows", result.getReadRows(),
                    "write_rows", result.getWriteRows(),
                    "fail_rows", result.getFailRows(),
                    "log_text", DevValues.cutLog(ctx.logText()),
                    "result_json", result.getResultJson()));
            return result;
        }

        String errorCode = result == null ? DevNodeConstants.ERR_EXECUTE_FAILED : DevValues.str(result.getErrorCode());
        String errorMsg = result == null ? "节点执行失败" : DevValues.str(result.getErrorMsg());
        dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_FAIL, row(
                "node_run_id", nodeRunId,
                "duration_sec", duration,
                "read_rows", result == null ? 0L : result.getReadRows(),
                "write_rows", result == null ? 0L : result.getWriteRows(),
                "fail_rows", result == null ? 0L : result.getFailRows(),
                "error_code", errorCode.isEmpty() ? DevNodeConstants.ERR_EXECUTE_FAILED : errorCode,
                "error_msg", cut(errorMsg, 1000),
                "log_text", DevValues.cutLog(ctx.logText())));
        return result == null ? DevNodeResult.fail(DevNodeConstants.ERR_EXECUTE_FAILED, errorMsg) : result;
    }

    /** 层内等待超时：节点自身线程可能还在跑，靠 CAS 保证它回来时写不进状态（B1） */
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

    /** 流程终态（CAS：重跑已把状态置回 waiting 时不再覆盖） */
    private void finishRun(String runId, String runState, String note) {
        Map<String, Object> run = dataPort.selectById(DevNodeConstants.ID_SELECT_FLOW_RUN_BY_ID, "run_id", runId);
        if (run.isEmpty()) {
            return;
        }
        String current = DevValues.str(run.get("run_state"));
        if (!DevNodeConstants.RUN_RUNNING.equals(current)) {
            logger.info("实例[{}]当前状态为 {}（可能已被重跑或其它执行体接管），不再写终态：{}", runId, current, note);
            return;
        }
        int duration = DevValues.secondsBetween(DevValues.toLocalDateTime(run.get("start_time")), LocalDateTime.now());
        dataPort.save(DevNodeConstants.ID_UPDATE_FLOW_RUN_STATE, row(
                "run_id", runId,
                "run_state", runState,
                "duration_sec", duration));
        logger.info("流程运行结束：run_id={}，状态={}，耗时={}s，{}", runId, runState, duration, note);
    }

    /** 尚未开始的节点置失败（装图失败、流程有环、并发被跳过等入口级异常） */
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

    /** 上游失败后仍未开始的节点置 skipped（能区分「跳过」与「失败」，D1） */
    private int markWaitingNodesSkipped(String runId) {
        return markWaitingNodesSkipped(runId, DevNodeConstants.ERR_UPSTREAM_FAILED, "上游节点执行失败，本节点未执行");
    }

    /**
     * 仍未开始的节点置 skipped，并把原因写进节点日志。
     *
     * <p>error_code 由调用方区分：{@code UPSTREAM_FAILED}（上游节点执行失败）/
     * {@code UPSTREAM_NOT_READY}（流程上游依赖数据集最近一次采集未成功，整条流程未开始执行）。
     */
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

    /** 节点实例按 node_id 建索引（每层执行前重读一次，拿到最新状态） */
    private Map<String, Map<String, Object>> indexNodeRuns(String runId) {
        Map<String, Map<String, Object>> index = new LinkedHashMap<>();
        for (Map<String, Object> nodeRun : nodeRuns(runId)) {
            index.put(DevValues.str(nodeRun.get("node_id")), nodeRun);
        }
        return index;
    }

    /** 上游节点在本实例中已落库的结果行（按上游ID从节点实例索引里取；重跑时就是历史保存值） */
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

    /** 重读节点实例状态（重试每轮开始前调用，B2） */
    private String readNodeRunState(String nodeRunId) {
        Map<String, Object> row = dataPort.selectById(DevNodeConstants.ID_SELECT_NODE_RUN_STATE, "node_run_id", nodeRunId);
        return DevValues.str(row.get("run_state"));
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

    /** 错误信息截断（{@code error_msg} 是 VARCHAR(1000)） */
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

    /** 单节点执行结果（层内汇总用） */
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

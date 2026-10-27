package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;
import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevReferenceParser.ParsedReference;

/**
 * 节点执行上下文：执行一个节点需要的全部信息 + 本轮日志 + 输出契约与引用解析。
 *
 * <p>日志同时进 slf4j 与内存 {@link StringBuilder}，节点结束时一次性写
 * {@code bdst_dev_node_run.log_text}（LONGTEXT，落库前按 1MB 截断，见 {@code DevValues.cutLog}）。
 *
 * <p>脚本占位符统一在这里替换，执行器只关心 SQL / JSON 本身：
 * {@code ${bizdate}} / {@code ${bizDate}} → 业务日期 {@code yyyyMMdd}；
 * {@code ${run_batch}} / {@code ${runBatch}} → 执行时次；
 * {@code ${up.<别名>.<输出>.<选择器>}} → 上游表名或值文本。
 */
public class DevNodeContext {

    private static final Logger logger = LoggerFactory.getLogger(DevNodeContext.class);

    private final CatalogNode node;
    private final DevTask task;
    private final String flowRunId;
    private final String flowId;
    private final String bizDate;
    private final String runBatch;
    private final String nodeRunId;
    private final StringBuilder log = new StringBuilder();
    private final long startMillis = System.currentTimeMillis();
    private long attemptStartMillis = startMillis;

    private int attemptNo = 0;
    private String executionToken;
    private DevOutputResolver outputResolver;
    private Map<String, String> upstreamCatalogMap = new HashMap<>();
    private final List<DevNodeOutput> declaredOutputs = new ArrayList<>();

    /** 本节点声明的输出名 → 引擎生成的物理表名（二期 script provider） */
    private final Map<String, String> outputTables = new HashMap<>();

    /** 试跑时是否使用「上次运行」的上游输出（二期） */
    private boolean trialUsingLastOutput = false;

    /** 试跑沿用输出的来源运行实例（仅用于日志/提示） */
    private String trialRunId;

    /**
     * 前置节点（上游）在本实例中已落库的执行结果（{@code bdst_dev_node_run} 行）。
     */
    private List<Map<String, Object>> upstreamResults = new ArrayList<>();

    public DevNodeContext(CatalogNode node, DevTask task, String flowRunId, String flowId, String bizDate,
                          String runBatch, String nodeRunId) {
        this.node = node;
        this.task = task;
        this.flowRunId = flowRunId;
        this.flowId = flowId;
        this.bizDate = bizDate == null ? "" : bizDate;
        this.runBatch = runBatch == null ? "" : runBatch;
        this.nodeRunId = nodeRunId;
    }

    /** 开始一轮尝试：写分隔日志，便于重试后仍能分辨每轮输出 */
    public void beginAttempt(int attempt) {
        this.attemptNo = attempt;
        attemptStartMillis = System.currentTimeMillis();
        if (attempt > 0) {
            info("========== 第 " + (attempt + 1) + " 次执行 ==========");
        }
    }

    /** 普通日志 */
    public void info(String message) {
        append("INFO", message);
    }

    /** 警告日志（例如未指定目标库回落系统主库） */
    public void warn(String message) {
        append("WARN", message);
    }

    /** 错误日志 */
    public void error(String message) {
        append("ERROR", message);
    }

    private void append(String level, String message) {
        String line = "[" + level + "] " + message;
        log.append(line).append('\n');
        logger.info("离线开发节点[{}] {}", node == null ? "" : node.getNodeName(), line);
    }

    /**
     * 是否具有流程运行上下文（试跑为 false，正式运行为 true）
     */
    public boolean hasRunContext() {
        return flowRunId != null && !flowRunId.trim().isEmpty();
    }

    /** 是否可以解析上游引用：正式运行，或「带上次运行数据试跑」 */
    public boolean canResolveReferences() {
        return hasRunContext() || trialUsingLastOutput;
    }

    /** 登记本节点输出表（引擎生成物理名后交给脚本 / 解析 ${out...}） */
    public void registerOutputTable(String outputName, String physicalTable) {
        if (outputName == null || outputName.isEmpty()) {
            return;
        }
        outputTables.put(outputName, physicalTable);
    }

    /** 解析 ${out.<输出>.<选择器>}：二期只支持 table（rows/columns 需要脚本执行后才能确定） */
    public String resolveOutputReference(String outputSelector) {
        String text = outputSelector == null ? "" : outputSelector;
        int dot = text.lastIndexOf('.');
        String outputName = dot <= 0 ? DevNodeConstants.DEFAULT_OUTPUT_NAME : text.substring(0, dot);
        String selector = dot <= 0 ? text : text.substring(dot + 1);
        if (!"table".equalsIgnoreCase(selector)) {
            throw new RuntimeException("本节点输出引用 ${out." + text + "} 只支持 .table（rows / columns 需执行完成后才能确定）");
        }
        String table = outputTables.get(outputName);
        if (table == null || table.isEmpty()) {
            throw new RuntimeException("本节点没有生成输出[" + outputName + "]的表名：请确认已配置 output_provider=script，"
                    + "且脚本里使用 ${out." + outputName + ".table} 写入数据");
        }
        return table;
    }

    /**
     * 解析单个 ${up...} 引用表达式：返回表名或已转义的标量值文本
     */
    public String resolveReference(String expr) {
        if (!canResolveReferences()) {
            throw new RuntimeException("该脚本依赖上游数据[" + expr + "]，请在流程内运行（" + DevNodeConstants.ERR_TRIAL_NEEDS_FLOW + "）");
        }
        if (outputResolver == null) {
            throw new RuntimeException("执行上下文未注入 DevOutputResolver，无法解析引用: " + expr);
        }
        List<ParsedReference> refs = DevReferenceParser.extractReferences(expr);
        if (refs.isEmpty()) {
            return expr;
        }
        return outputResolver.resolve(refs.get(0), this, upstreamCatalogMap);
    }

    /**
     * 统一替换脚本占位符：$${ 转义、${bizdate}、${run_batch} 以及 ${up...}
     */
    public String resolvePlaceholders(String script) {
        if (script == null || script.isEmpty()) {
            return "";
        }
        return DevReferenceParser.resolvePlaceholders(script, bizDate, runBatch, ref -> {
            if (outputResolver == null) {
                if (!canResolveReferences()) {
                    throw new RuntimeException("该脚本依赖上游数据[" + ref.getRaw() + "]，请在流程内运行（" + DevNodeConstants.ERR_TRIAL_NEEDS_FLOW + "）");
                }
                throw new RuntimeException("执行上下文未注入 DevOutputResolver，无法解析引用: " + ref.getRaw());
            }
            return outputResolver.resolve(ref, this, upstreamCatalogMap);
        }, this::resolveOutputReference);
    }

    /**
     * 补齐输出的归属信息（run / flow / node / 别名 / 令牌 / 尝试轮次）。
     *
     * <p>「写表前登记 creating」的执行器需要在 {@link #declareOutput} 之前拿到这些字段，
     * 所以单独抽出来：{@code DevFlowExecutor} 才是发布者，执行器只负责登记。
     */
    public void fillOutputOrigin(DevNodeOutput output) {
        if (output == null) {
            return;
        }
        if (output.getRunId() == null || output.getRunId().isEmpty()) {
            output.setRunId(flowRunId);
        }
        if (output.getFlowId() == null || output.getFlowId().isEmpty()) {
            output.setFlowId(flowId);
        }
        if (output.getNodeId() == null || output.getNodeId().isEmpty()) {
            output.setNodeId(node == null ? "" : node.getCatalogId());
        }
        if (output.getNodeAlias() == null || output.getNodeAlias().isEmpty()) {
            output.setNodeAlias(node == null ? "" : node.getNodeAlias());
        }
        if (output.getExecutionToken() == null || output.getExecutionToken().isEmpty()) {
            output.setExecutionToken(executionToken);
        }
        output.setAttemptNo(attemptNo);
    }

    /**
     * 执行器登记本次产出（引擎负责发布，执行器不写运行表）
     */
    public void declareOutput(DevNodeOutput output) {
        if (output != null) {
            fillOutputOrigin(output);
            declaredOutputs.add(output);
        }
    }

    /** 本轮已声明的输出列表 */
    public List<DevNodeOutput> getDeclaredOutputs() {
        return Collections.unmodifiableList(declaredOutputs);
    }

    /** 本节点分配到的输出表（输出名 → 物理表名），试跑结束后由调用方清理 */
    public Map<String, String> getOutputTables() {
        return Collections.unmodifiableMap(outputTables);
    }

    /** 本轮节点执行耗时（秒，含重试等待） */
    public int durationSeconds() {
        return (int) ((System.currentTimeMillis() - startMillis) / 1000);
    }

    /** 当前这一轮尝试的耗时（秒） */
    public int attemptSeconds() {
        return (int) ((System.currentTimeMillis() - attemptStartMillis) / 1000);
    }

    /** 设置本轮沿用的上游执行结果（执行体在节点开始前调用） */
    public void setUpstreamResults(List<Map<String, Object>> results) {
        this.upstreamResults = results == null ? new ArrayList<>() : results;
    }

    /** 上游（前置节点）已落库的执行结果 */
    public List<Map<String, Object>> getUpstreamResults() {
        return upstreamResults;
    }

    /** 把本轮沿用的上游执行结果写进日志 */
    public void logUpstreamReuse() {
        if (upstreamResults.isEmpty()) {
            return;
        }
        StringBuilder summary = new StringBuilder();
        for (Map<String, Object> row : upstreamResults) {
            if (summary.length() > 0) {
                summary.append("；");
            }
            summary.append(DevValues.str(row.get("node_name")))
                    .append("（").append(DevValues.str(row.get("run_state")))
                    .append("，写入 ").append(DevValues.intValue(row.get("write_rows"), 0)).append(" 行）");
        }
        info("沿用前置节点执行结果：" + summary);
    }

    public String logText() {
        return log.toString();
    }

    public CatalogNode getNode() {
        return node;
    }

    public DevTask getTask() {
        return task;
    }

    public String getFlowRunId() {
        return flowRunId;
    }

    public String getFlowId() {
        return flowId;
    }

    public String getBizDate() {
        return bizDate;
    }

    public String getRunBatch() {
        return runBatch;
    }

    public String getNodeRunId() {
        return nodeRunId;
    }

    public int getAttemptNo() {
        return attemptNo;
    }

    public String getExecutionToken() {
        return executionToken;
    }

    public void setExecutionToken(String executionToken) {
        this.executionToken = executionToken;
    }

    public boolean isTrialUsingLastOutput() {
        return trialUsingLastOutput;
    }

    public void setTrialUsingLastOutput(boolean trialUsingLastOutput) {
        this.trialUsingLastOutput = trialUsingLastOutput;
    }

    public String getTrialRunId() {
        return trialRunId;
    }

    public void setTrialRunId(String trialRunId) {
        this.trialRunId = trialRunId;
    }

    public DevOutputResolver getOutputResolver() {
        return outputResolver;
    }

    public void setOutputResolver(DevOutputResolver outputResolver) {
        this.outputResolver = outputResolver;
    }

    public Map<String, String> getUpstreamCatalogMap() {
        return upstreamCatalogMap;
    }

    public void setUpstreamCatalogMap(Map<String, String> upstreamCatalogMap) {
        this.upstreamCatalogMap = upstreamCatalogMap == null ? new HashMap<>() : upstreamCatalogMap;
    }
}

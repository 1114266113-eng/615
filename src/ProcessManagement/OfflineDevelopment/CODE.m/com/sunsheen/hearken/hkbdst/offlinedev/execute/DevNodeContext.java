package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;

/**
 * 节点执行上下文：执行一个节点需要的全部信息 + 本轮日志。
 *
 * <p>日志同时进 slf4j 与内存 {@link StringBuilder}，节点结束时一次性写
 * {@code bdst_dev_node_run.log_text}（LONGTEXT，落库前按 1MB 截断，见 {@code DevValues.cutLog}）。
 *
 * <p>脚本占位符统一在这里替换，执行器只关心 SQL / JSON 本身：
 * {@code ${bizdate}} / {@code ${bizDate}} → 业务日期 {@code yyyyMMdd}；
 * {@code ${run_batch}} / {@code ${runBatch}} → 执行时次。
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
    /**
     * 前置节点（上游）在本实例中已落库的执行结果（{@code bdst_dev_node_run} 行）。
     *
     * <p>重跑单个节点时上游不会被重新执行，本节点就<b>基于这些「当时保存的前置节点结果」</b>运行：
     * 执行体在执行前把它们塞进来，执行器可据此取用上游的输出 / 行数，日志里也会写明沿用了哪些上游结果。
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
        logger.info("离线开发节点[{}] {}", node.getNodeName(), line);
    }

    /** 替换脚本占位符 */
    public String resolvePlaceholders(String script) {
        if (script == null || script.isEmpty()) {
            return "";
        }
        return script
                .replace("${bizdate}", bizDate)
                .replace("${bizDate}", bizDate)
                .replace("${run_batch}", runBatch)
                .replace("${runBatch}", runBatch);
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

    /** 上游（前置节点）已落库的执行结果；正常运行时来自本轮已完成的同层/上层节点，重跑时来自历史保存值 */
    public List<Map<String, Object>> getUpstreamResults() {
        return upstreamResults;
    }

    /** 把本轮沿用的上游执行结果写进日志（无上游时不输出，避免正常运行日志被噪声淹没） */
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
}

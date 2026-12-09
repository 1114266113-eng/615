package com.sunsheen.hearken.hkbdst.dedup.service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

import jakarta.annotation.PreDestroy;

/**
 * 去重流程执行实例服务。
 *
 * <p>负责创建执行实例、维护每个节点的运行状态/行数/日志，以及提供执行进度查询。
 * 执行实例保存在 BDST_DEDUP_FLOW_RUN，节点进度保存在 BDST_DEDUP_NODE_RUN。
 */
@Service
public class DedupFlowRunService {

    private static final Logger log = LoggerFactory.getLogger(DedupFlowRunService.class);

    /** 新库业务主库持久化单元名 */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    /** 系统主库持久化单元名，作为回退 */
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";

    /** 执行状态：排队中 */
    public static final String RUN_QUEUED = "00";
    /** 执行状态：运行中 */
    public static final String RUN_RUNNING = "10";
    /** 执行状态：成功 */
    public static final String RUN_SUCCESS = "20";
    /** 执行状态：失败 */
    public static final String RUN_FAILED = "30";
    /** 执行状态：已取消 */
    public static final String RUN_CANCELED = "40";

    /** 节点状态：等待 */
    public static final String NODE_PENDING = "00";
    /** 节点状态：运行中 */
    public static final String NODE_RUNNING = "10";
    /** 节点状态：成功 */
    public static final String NODE_SUCCESS = "20";
    /** 节点状态：失败 */
    public static final String NODE_FAILED = "30";
    /** 节点状态：跳过 */
    public static final String NODE_SKIPPED = "40";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @Autowired
    private DedupFlowService dedupFlowService;

    /** 流程执行线程池：异步执行，避免前端长请求等待 */
    private final ExecutorService executor = Executors.newFixedThreadPool(2,
            runnable -> new Thread(runnable, "dedup-flow-run"));

    /** 运行实例开始时间（毫秒） */
    private final Map<String, Long> runStartMillis = new ConcurrentHashMap<>();
    /** 节点开始时间（毫秒），key = runId#nodeId */
    private final Map<String, Long> nodeStartMillis = new ConcurrentHashMap<>();
    /** 已取消的执行实例 */
    private final java.util.Set<String> canceledRuns = ConcurrentHashMap.newKeySet();
    /** 执行实例对应的执行线程 */
    private final Map<String, Thread> runThreads = new ConcurrentHashMap<>();

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }

    public ExecutorService executor() {
        return executor;
    }

    // ==================== 执行实例 ====================

    /** 创建执行实例及全部节点记录，返回 runId */
    public String createRun(String flowId, String flowName, List<JsonNode> orderedNodes) {
        String runId = "run_" + System.currentTimeMillis();
        while (count("SELECT COUNT(*) FROM BDST_DEDUP_FLOW_RUN WHERE RUN_ID = ?", runId) > 0) {
            runId = "run_" + (System.currentTimeMillis() + 1);
        }
        String now = now();
        jdbc().update("INSERT INTO BDST_DEDUP_FLOW_RUN (RUN_ID, FLOW_ID, FLOW_NAME, STATUS, START_TIME) "
                + "VALUES (?,?,?,?,?)", runId, flowId, flowName, RUN_QUEUED, now);

        int seq = 1;
        for (JsonNode node : orderedNodes) {
            String nodeId = node.path("id").asText();
            String type = node.path("type").asText();
            String name = node.path("label").asText(nodeId);
            if (nodeId.isEmpty()) {
                continue;
            }
            jdbc().update("INSERT INTO BDST_DEDUP_NODE_RUN (NODE_RUN_ID, RUN_ID, NODE_ID, NODE_NAME, NODE_TYPE, "
                            + "SEQ, STATUS) VALUES (?,?,?,?,?,?,?)",
                    runId + "_" + nodeId, runId, nodeId, name, type, seq++,
                    "start".equals(type) ? NODE_SUCCESS : NODE_PENDING);
        }
        log.info("创建流程执行实例 runId={}, flowId={}, flowName={}", runId, flowId, flowName);
        return runId;
    }

    /** 标记执行实例开始运行 */
    public void startRun(String runId) {
        runStartMillis.put(runId, System.currentTimeMillis());
        jdbc().update("UPDATE BDST_DEDUP_FLOW_RUN SET STATUS = ?, START_TIME = ? WHERE RUN_ID = ?",
                RUN_RUNNING, now(), runId);
        jdbc().update("UPDATE BDST_DEDUP_NODE_RUN SET START_TIME = ?, END_TIME = ?, DURATION_MS = 0 "
                + "WHERE RUN_ID = ? AND NODE_TYPE = 'start'", now(), now(), runId);
    }

    /** 标记节点开始运行 */
    public void markNodeRunning(String runId, String nodeId, String nodeName) {
        nodeStartMillis.put(runId + "#" + nodeId, System.currentTimeMillis());
        String now = now();
        jdbc().update("UPDATE BDST_DEDUP_NODE_RUN SET STATUS = ?, START_TIME = ? WHERE RUN_ID = ? AND NODE_ID = ?",
                NODE_RUNNING, now, runId, nodeId);
        jdbc().update("UPDATE BDST_DEDUP_FLOW_RUN SET CURRENT_NODE = ? WHERE RUN_ID = ?", nodeName, runId);
    }

    /** 标记节点执行成功 */
    public void markNodeSuccess(String runId, String nodeId, long inputRows, long outputRows,
                                long removedRows, String message) {
        long duration = durationOf(nodeStartMillis.remove(runId + "#" + nodeId));
        jdbc().update("UPDATE BDST_DEDUP_NODE_RUN SET STATUS = ?, END_TIME = ?, DURATION_MS = ?, "
                        + "INPUT_ROWS = ?, OUTPUT_ROWS = ?, REMOVED_ROWS = ?, MESSAGE = ? "
                        + "WHERE RUN_ID = ? AND NODE_ID = ?",
                NODE_SUCCESS, now(), duration, inputRows, outputRows, removedRows, message, runId, nodeId);
    }

    /** 标记节点执行失败 */
    public void markNodeFailed(String runId, String nodeId, String error) {
        long duration = durationOf(nodeStartMillis.remove(runId + "#" + nodeId));
        jdbc().update("UPDATE BDST_DEDUP_NODE_RUN SET STATUS = ?, END_TIME = ?, DURATION_MS = ?, "
                        + "ERROR_MSG = ? WHERE RUN_ID = ? AND NODE_ID = ?",
                NODE_FAILED, now(), duration, cut(error, 1800), runId, nodeId);
    }

    /** 标记节点跳过（例如未配置 URL 的服务节点） */
    public void markNodeSkipped(String runId, String nodeId, String message) {
        jdbc().update("UPDATE BDST_DEDUP_NODE_RUN SET STATUS = ?, END_TIME = ?, MESSAGE = ? "
                + "WHERE RUN_ID = ? AND NODE_ID = ?", NODE_SKIPPED, now(), cut(message, 1800), runId, nodeId);
    }

    /** 追加节点日志（保留最近 3800 字符） */
    public void appendNodeLog(String runId, String nodeId, String line) {
        try {
            String existing = jdbc().queryForObject(
                    "SELECT NODE_LOG FROM BDST_DEDUP_NODE_RUN WHERE RUN_ID = ? AND NODE_ID = ?",
                    String.class, runId, nodeId);
            String text = (existing == null ? "" : existing)
                    + "[" + new SimpleDateFormat("HH:mm:ss").format(new Date()) + "] " + line + "\n";
            if (text.length() > 3800) {
                text = text.substring(text.length() - 3800);
            }
            jdbc().update("UPDATE BDST_DEDUP_NODE_RUN SET NODE_LOG = ? WHERE RUN_ID = ? AND NODE_ID = ?",
                    text, runId, nodeId);
        } catch (Exception e) {
            log.warn("写入节点日志失败 runId={}, nodeId={}：{}", runId, nodeId, e.getMessage());
        }
    }

    /** 标记执行实例结束 */
    public void finishRun(String runId, String status, String cleanTable, Long totalRows, String error) {
        Long startMillis = runStartMillis.remove(runId);
        long start = startMillis == null ? System.currentTimeMillis() : startMillis;
        long duration = Math.max(0, System.currentTimeMillis() - start);
        jdbc().update("UPDATE BDST_DEDUP_FLOW_RUN SET STATUS = ?, END_TIME = ?, DURATION_MS = ?, "
                        + "TOTAL_ROWS = ?, CLEAN_TABLE = ?, ERROR_MSG = ? WHERE RUN_ID = ?",
                status, now(), duration, totalRows, cleanTable, cut(error, 1800), runId);
        // 结束节点跟随整体结果
        String endStatus = RUN_SUCCESS.equals(status) ? NODE_SUCCESS
                : (RUN_CANCELED.equals(status) ? NODE_SKIPPED : NODE_FAILED);
        jdbc().update("UPDATE BDST_DEDUP_NODE_RUN SET STATUS = ?, START_TIME = ?, END_TIME = ?, DURATION_MS = ?, "
                        + "OUTPUT_ROWS = ? WHERE RUN_ID = ? AND NODE_TYPE = 'end'",
                endStatus, now(), now(), duration, totalRows, runId);
        // 未执行到的节点保持等待状态
        log.info("流程执行实例结束 runId={}, status={}, totalRows={}, cleanTable={}, error={}",
                runId, status, totalRows, cleanTable, error);
    }

    // ==================== 查询 ====================

    /** 查询执行实例详情（含节点进度与流程定义） */
    public Map<String, Object> getRun(String runId) {
        if (runId == null || runId.trim().isEmpty()) {
            return null;
        }
        List<Map<String, Object>> rows = jdbc().queryForList(
                "SELECT RUN_ID, FLOW_ID, FLOW_NAME, STATUS, START_TIME, END_TIME, DURATION_MS, CURRENT_NODE, "
                        + "TOTAL_ROWS, CLEAN_TABLE, ERROR_MSG, CREATE_BY FROM BDST_DEDUP_FLOW_RUN WHERE RUN_ID = ?",
                runId.trim());
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> run = lowerKeys(rows.get(0));
        List<Map<String, Object>> nodes = new ArrayList<>();
        for (Map<String, Object> row : jdbc().queryForList(
                "SELECT NODE_ID, NODE_NAME, NODE_TYPE, SEQ, STATUS, START_TIME, END_TIME, DURATION_MS, "
                        + "INPUT_ROWS, OUTPUT_ROWS, REMOVED_ROWS, MESSAGE, ERROR_MSG, NODE_LOG "
                        + "FROM BDST_DEDUP_NODE_RUN WHERE RUN_ID = ? ORDER BY SEQ", runId.trim())) {
            nodes.add(lowerKeys(row));
        }
        run.put("nodes", nodes);
        // 附带流程定义，前端据此渲染流程图与节点配置摘要
        Map<String, Object> flow = dedupFlowService.get(str(run.get("flow_id")));
        if (flow != null) {
            run.put("flow_json", flow.get("flow_json"));
            run.put("dataset_name", flow.get("dataset_name"));
            run.put("dedup_strategy", flow.get("dedup_strategy"));
            run.put("dedup_fields", flow.get("dedup_fields"));
            run.put("keep_strategy", flow.get("keep_strategy"));
        }
        return run;
    }

    /** 查询历史执行记录（按开始时间倒序，最多 limit 条） */
    public List<Map<String, Object>> listRuns(String flowId, int limit) {
        StringBuilder sql = new StringBuilder(
                "SELECT RUN_ID, FLOW_ID, FLOW_NAME, STATUS, START_TIME, END_TIME, DURATION_MS, "
                        + "TOTAL_ROWS, CLEAN_TABLE, ERROR_MSG FROM BDST_DEDUP_FLOW_RUN");
        List<Object> args = new ArrayList<>();
        if (flowId != null && !flowId.trim().isEmpty()) {
            sql.append(" WHERE FLOW_ID = ?");
            args.add(flowId.trim());
        }
        sql.append(" ORDER BY START_TIME DESC");
        List<Map<String, Object>> rows = jdbc().queryForList(sql.toString(), args.toArray());
        List<Map<String, Object>> result = new ArrayList<>();
        int max = limit <= 0 ? 20 : limit;
        for (Map<String, Object> row : rows) {
            if (result.size() >= max) {
                break;
            }
            result.add(lowerKeys(row));
        }
        return result;
    }

    // ==================== 取消执行 ====================

    /** 登记执行线程，供取消时中断 */
    public void registerThread(String runId, Thread thread) {
        runThreads.put(runId, thread);
    }

    /** 注销执行线程 */
    public void unregisterThread(String runId) {
        runThreads.remove(runId);
    }

    /** 执行是否已被取消 */
    public boolean isCanceled(String runId) {
        return canceledRuns.contains(runId);
    }

    /** 取消执行：标记取消并中断执行线程，执行器会在节点间检查并停止 */
    public void cancelRun(String runId) {
        if (runId == null || runId.trim().isEmpty()) {
            throw new RuntimeException("run_id 不能为空");
        }
        String id = runId.trim();
        List<Map<String, Object>> rows = jdbc().queryForList(
                "SELECT STATUS FROM BDST_DEDUP_FLOW_RUN WHERE RUN_ID = ?", id);
        if (rows.isEmpty()) {
            throw new RuntimeException("执行实例不存在：" + id);
        }
        String status = str(rows.get(0).get("STATUS"));
        if (!RUN_QUEUED.equals(status) && !RUN_RUNNING.equals(status)) {
            throw new RuntimeException("执行已结束，无法取消");
        }
        canceledRuns.add(id);
        jdbc().update("UPDATE BDST_DEDUP_FLOW_RUN SET STATUS = ?, END_TIME = ?, ERROR_MSG = ? WHERE RUN_ID = ?",
                RUN_CANCELED, now(), "用户取消执行", id);
        Thread thread = runThreads.get(id);
        if (thread != null) {
            thread.interrupt();
        }
        log.info("执行实例已请求取消 runId={}", id);
    }

    /** 取消后的收尾：更新实例与当前运行节点状态 */
    public void finishRunCanceled(String runId) {
        Long startMillis = runStartMillis.remove(runId);
        long duration = startMillis == null ? 0 : Math.max(0, System.currentTimeMillis() - startMillis);
        String now = now();
        jdbc().update("UPDATE BDST_DEDUP_FLOW_RUN SET STATUS = ?, END_TIME = ?, DURATION_MS = ?, ERROR_MSG = ? "
                        + "WHERE RUN_ID = ? AND STATUS = ?",
                RUN_CANCELED, now, duration, "用户取消执行", runId, RUN_CANCELED);
        jdbc().update("UPDATE BDST_DEDUP_NODE_RUN SET STATUS = ?, END_TIME = ?, MESSAGE = ? "
                        + "WHERE RUN_ID = ? AND STATUS = ?",
                NODE_SKIPPED, now, "用户取消执行", runId, NODE_RUNNING);
        jdbc().update("UPDATE BDST_DEDUP_NODE_RUN SET STATUS = ?, END_TIME = ?, DURATION_MS = ? "
                        + "WHERE RUN_ID = ? AND NODE_TYPE = 'end'",
                NODE_SKIPPED, now, duration, runId);
        canceledRuns.remove(runId);
        runThreads.remove(runId);
        log.info("执行实例已取消 runId={}", runId);
    }

    // ==================== 工具方法 ====================

    private long durationOf(Long startMillis) {
        return startMillis == null ? 0 : Math.max(0, System.currentTimeMillis() - startMillis);
    }

    private int count(String sql, Object arg) {
        Integer value = jdbc().queryForObject(sql, Integer.class, arg);
        return value == null ? 0 : value;
    }

    private Map<String, Object> lowerKeys(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            result.put(entry.getKey() == null ? "" : entry.getKey().toLowerCase(),
                    entry.getValue() instanceof java.sql.Clob clob ? clobText(clob) : entry.getValue());
        }
        return result;
    }

    private String clobText(java.sql.Clob clob) {
        try {
            return clob.getSubString(1, (int) clob.length());
        } catch (Exception e) {
            return "";
        }
    }

    private String cut(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() > max ? text.substring(0, max) : text;
    }

    private String str(Object value) {
        return value == null ? "" : value.toString();
    }

    private String now() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    private DataSource bizDataSource() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = findDataSource(all, BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = findDataSource(all, DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到新库业务主库数据源[name=" + BIZ_PERSISTENCE_UNIT + "]");
        }
        return ds;
    }

    private DataSource findDataSource(Map<String, DataSource> all, String name) {
        if (all == null) {
            return null;
        }
        DataSource ds = all.get(name);
        if (ds != null) {
            return ds;
        }
        for (Map.Entry<String, DataSource> entry : all.entrySet()) {
            if (entry.getKey() != null && name.equalsIgnoreCase(entry.getKey().trim())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private JdbcTemplate jdbc() {
        return new JdbcTemplate(bizDataSource());
    }
}

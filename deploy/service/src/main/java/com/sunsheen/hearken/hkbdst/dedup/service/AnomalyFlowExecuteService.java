package com.sunsheen.hearken.hkbdst.dedup.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * 异常检测执行服务。
 *
 * <p>按规则对目标资料集字段做非空校验、值域检测、枚举校验、3σ 离群点检测或箱线图离群点检测，
 * 异常记录写入异常结果表（附异常类型/字段/值/原因），并生成执行前后快照供追踪回看。
 */
@Service
public class AnomalyFlowExecuteService {

    private static final Logger log = LoggerFactory.getLogger(AnomalyFlowExecuteService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 大模型检测：单批最多记录数与字符数，避免一次提交全部记录导致请求超时 */
    private static final int LLM_BATCH_ROWS = 20;
    private static final int LLM_BATCH_CHARS = 20_000;
    /** 大模型检测：分批调用的并行度 */
    private static final int LLM_PARALLELISM = 6;

    @Autowired
    private AnomalyFlowService anomalyFlowService;

    @Autowired
    private DedupFlowRunService dedupFlowRunService;

    @Autowired
    private DedupTraceService dedupTraceService;

    @Autowired
    private CleanFlowSupport support;

    @Autowired
    private ServiceLlmSupport serviceLlmSupport;

    @Autowired
    private DedupJsonTableService dedupJsonTableService;

    @Autowired
    private com.sunsheen.hearken.hkbdst.clean.service.ComplexRuleService complexRuleService;

    /** 触发执行 */
    public Map<String, Object> execute(String flowId) {
        Map<String, Object> flow = anomalyFlowService.get(flowId);
        if (flow == null) {
            throw new RuntimeException("异常检测规则不存在：" + flowId);
        }
        String type = str(flow.get("detect_type"));
        boolean simpleMode = !"llm".equals(type) && !"complex".equals(type);
        if (simpleMode) {
            if (str(flow.get("dataset_id")).isEmpty()) {
                throw new RuntimeException("规则未配置目标资料集");
            }
            if (str(flow.get("field_code")).isEmpty()) {
                throw new RuntimeException("规则未配置检测字段");
            }
        }
        List<JsonNode> nodes = buildNodes(type, flow);
        String runId = dedupFlowRunService.createRun(flowId, str(flow.get("flow_name")), nodes);
        dedupFlowRunService.startRun(runId);
        dedupFlowRunService.executor().submit(() -> executeAsync(runId, flow));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("run_id", runId);
        result.put("flow_id", flowId);
        result.put("msg", "异常检测已开始执行");
        return result;
    }

    /**
     * 构建执行弹窗中的流程节点。
     *
     * <p>服务 + 大模型模式按画布中真实的「服务 → 大模型 → 服务」节点展示，
     * 其余模式仍使用单个「异常检测」节点。
     */
    private List<JsonNode> buildNodes(String type, Map<String, Object> flow) {
        ArrayNode nodes = MAPPER.createArrayNode();
        addNode(nodes, "node_start", "start", "开始");
        if ("llm".equals(type)) {
            JsonNode root = serviceLlmSupport.parseFlow(str(flow.get("flow_json")));
            for (JsonNode node : serviceLlmSupport.nodes(root)) {
                String nodeType = node.path("type").asText();
                boolean fetchService = "das".equals(nodeType)
                        && (node.path("config").path("generic").asBoolean(false)
                            || !node.path("config").path("host").asText("").trim().isEmpty());
                if ("llm".equals(nodeType) || fetchService) {
                    nodes.add(node.deepCopy());
                }
            }
        } else {
            addNode(nodes, "node_exec", "anomaly", "异常检测");
        }
        addNode(nodes, "node_end", "end", "结束");
        List<JsonNode> list = new ArrayList<>();
        nodes.forEach(list::add);
        return list;
    }

    private void addNode(ArrayNode nodes, String id, String type, String label) {
        ObjectNode node = nodes.addObject();
        node.put("id", id);
        node.put("type", type);
        node.put("label", label);
    }

    private void executeAsync(String runId, Map<String, Object> flow) {
        String flowId = str(flow.get("flow_id"));
        AtomicReference<String> currentNode = new AtomicReference<>("node_exec");
        try {
            String flowType = str(flow.get("detect_type"));
            if ("llm".equals(flowType)) {
                runLlmMode(runId, flow, currentNode);
                return;
            }
            String nodeId = "node_exec";
            dedupFlowRunService.markNodeRunning(runId, nodeId, "异常检测");
            if ("complex".equals(flowType)) {
                runComplexMode(runId, nodeId, flow);
                return;
            }
            String datasetId = str(flow.get("dataset_id"));
            Map<String, Object> rescatalog = support.getRescatalog(datasetId);
            if (rescatalog == null) {
                throw new RuntimeException("未找到目标资料集：" + datasetId);
            }
            String tableCode = support.getStr(rescatalog, "table_code");
            String connectId = support.getStr(rescatalog, "target_connect_id");
            if (tableCode.isEmpty() || connectId.isEmpty()) {
                throw new RuntimeException("资料集未发布或缺少目标库配置：" + datasetId);
            }
            Map<String, Object> connect = support.getConnect(connectId);
            String dbType = support.getStr(connect, "database_type").toLowerCase();
            String dbSchema = support.getStr(connect, "db_schema");
            DataSource ds = support.resolveDataSource(dbSchema, dbType);
            CleanFlowSupport.TableMeta tableMeta = support.resolveTableMeta(ds, tableCode);
            if (tableMeta == null) {
                throw new RuntimeException("目标库中不存在表：" + tableCode);
            }
            List<Map<String, Object>> fields = support.getMetadataFields(datasetId);
            String fieldCode = str(flow.get("field_code"));
            Map<String, Object> field = findField(fields, fieldCode);
            String physical = field != null ? support.getStr(field, "name_item") : "";
            if (physical.isEmpty()) {
                physical = tableMeta.columnByUpper.get(fieldCode.toUpperCase());
            }
            if (physical == null || physical.isEmpty()) {
                throw new RuntimeException("目标表中不存在检测字段：" + fieldCode);
            }
            String fieldName = support.getStr(flow, "field_name");
            if (fieldName.isEmpty() && field != null) {
                fieldName = support.getStr(field, "metadata_name");
            }
            if (fieldName.isEmpty()) {
                fieldName = fieldCode;
            }

            Map<String, Object> params = parseParams(str(flow.get("param_json")));
            String detectType = str(flow.get("detect_type"));
            String quotedColumn = support.quote(physical, dbType);
            String sourceSql = support.quote(tableMeta.tableName, dbType);
            JdbcTemplate jt = new JdbcTemplate(ds);
            DetectionCondition condition = buildCondition(jt, detectType, quotedColumn, physical,
                    fieldName, params, sourceSql);
            dedupFlowRunService.appendNodeLog(runId, nodeId,
                    "检测字段 " + fieldCode + "（物理列 " + physical + "），方法=" + detectType);
            dedupFlowRunService.appendNodeLog(runId, nodeId, "判定条件：" + condition.rules);

            long inputRows = count(jt, "SELECT COUNT(*) FROM " + sourceSql);
            if (dedupFlowRunService.isCanceled(runId)) {
                dedupFlowRunService.finishRunCanceled(runId);
                return;
            }
            String sourceSnapshot = dedupTraceService.snapshotName("SRC_" + tableMeta.tableName, runId);
            dedupTraceService.createSnapshot(ds, dbType, tableMeta.tableName, sourceSnapshot);

            String resultTable = buildResultTableName(tableMeta.tableName, flowId);
            String resultSql = support.quote(resultTable, dbType);
            try {
                jt.execute("DROP TABLE " + resultSql);
            } catch (Exception ignore) {
                // 结果表不存在时忽略
            }
            String createSql = "CREATE TABLE " + resultSql + " AS SELECT t.*, "
                    + literal(condition.typeLabel) + " AS \"__anomaly_type\", "
                    + literal(fieldName) + " AS \"__anomaly_field\", "
                    + "CAST(t." + quotedColumn + " AS VARCHAR(2000)) AS \"__anomaly_value\", "
                    + literal(condition.reason) + " AS \"__anomaly_reason\""
                    + " FROM " + sourceSql + " t WHERE " + condition.where;
            log.info("执行异常检测SQL: {}", createSql);
            try {
                jt.execute(createSql);
            } catch (Exception e) {
                throw new RuntimeException("异常检测执行失败：" + e.getMessage(), e);
            }
            long anomalyRows = count(jt, "SELECT COUNT(*) FROM " + resultSql);
            String resultSnapshot = dedupTraceService.createSnapshot(ds, dbType, resultTable,
                    dedupTraceService.snapshotName(resultTable, runId));

            String dsName = support.resolveDataSourceName(dbSchema, dbType);
            dedupTraceService.recordAnomalyTrace(runId, flowId, str(flow.get("flow_name")),
                    tableMeta.tableName, resultTable, sourceSnapshot, resultSnapshot,
                    dsName, dbType, detectType, fieldCode, fieldName, inputRows, anomalyRows);
            anomalyFlowService.markExecuted(flowId, resultTable, inputRows, anomalyRows);

            dedupFlowRunService.appendNodeLog(runId, nodeId,
                    "检测完成：读取 " + inputRows + " 条，异常 " + anomalyRows + " 条");
            dedupFlowRunService.markNodeSuccess(runId, nodeId, inputRows, anomalyRows,
                    Math.max(0, inputRows - anomalyRows), "异常结果写入 " + resultTable);
            dedupFlowRunService.finishRun(runId, DedupFlowRunService.RUN_SUCCESS, resultTable, anomalyRows, null);
        } catch (RuntimeException e) {
            String failNodeId = currentNode.get();
            if (dedupFlowRunService.isCanceled(runId)) {
                dedupFlowRunService.appendNodeLog(runId, failNodeId, "用户取消执行");
                dedupFlowRunService.markNodeSkipped(runId, failNodeId, "用户取消执行");
                dedupFlowRunService.finishRunCanceled(runId);
                return;
            }
            log.error("异常检测执行失败 flowId={}, runId={}：{}", flowId, runId, e.getMessage(), e);
            dedupFlowRunService.appendNodeLog(runId, failNodeId, "执行失败：" + e.getMessage());
            dedupFlowRunService.markNodeFailed(runId, failNodeId, e.getMessage());
            dedupFlowRunService.finishRun(runId, DedupFlowRunService.RUN_FAILED, null, null, e.getMessage());
        } finally {
            dedupFlowRunService.unregisterThread(runId);
        }
    }

    /** 服务 + 大模型清洗模式：按「服务 → 大模型 → 服务」三个节点依次执行 */
    private void runLlmMode(String runId, Map<String, Object> flow, AtomicReference<String> currentNode) {
        String flowId = str(flow.get("flow_id"));
        JsonNode root = serviceLlmSupport.parseFlow(str(flow.get("flow_json")));
        List<JsonNode> serviceNodes = serviceLlmSupport.serviceNodes(root);
        JsonNode llmNode = serviceLlmSupport.llmNode(root);
        if (serviceNodes.isEmpty()) {
            throw new RuntimeException("流程中没有已配置的「服务」节点");
        }
        if (llmNode == null) {
            throw new RuntimeException("流程中没有「大模型」节点");
        }

        // 1. 取数服务
        JsonNode fetchNode = serviceNodes.get(0);
        String fetchNodeId = fetchNode.path("id").asText("node_1");
        String fetchNodeName = fetchNode.path("label").asText("服务");
        currentNode.set(fetchNodeId);
        dedupFlowRunService.markNodeRunning(runId, fetchNodeId, fetchNodeName);
        dedupFlowRunService.appendNodeLog(runId, fetchNodeId, "请求服务："
                + serviceLlmSupport.describe(fetchNode.path("config")));
        List<JsonNode> records = serviceLlmSupport.callService(fetchNode.path("config"));
        if (records.isEmpty()) {
            throw new RuntimeException("服务接口未返回数据，无法继续检测");
        }
        long inputRows = records.size();
        dedupFlowRunService.appendNodeLog(runId, fetchNodeId, "服务返回 " + inputRows + " 条");
        dedupFlowRunService.markNodeSuccess(runId, fetchNodeId, inputRows, inputRows, 0,
                "服务返回 " + inputRows + " 条");

        // 2. 大模型检测
        String llmNodeId = llmNode.path("id").asText("node_2");
        String llmNodeName = llmNode.path("label").asText("大模型");
        currentNode.set(llmNodeId);
        dedupFlowRunService.markNodeRunning(runId, llmNodeId, llmNodeName);
        dedupFlowRunService.appendNodeLog(runId, llmNodeId, "调用大模型 model="
                + serviceLlmSupport.text(llmNode.path("config"), "model", ServiceLlmSupport.DEFAULT_LLM_MODEL)
                + "，输入 " + inputRows + " 条");
        List<JsonNode> anomalies = callAnomalyLlm(runId, llmNodeId, llmNode.path("config"), records);
        long anomalyRows = anomalies.size();
        dedupFlowRunService.appendNodeLog(runId, llmNodeId, "大模型返回异常记录 " + anomalyRows + " 条");
        dedupFlowRunService.markNodeSuccess(runId, llmNodeId, inputRows, anomalyRows,
                Math.max(0, inputRows - anomalyRows), "大模型返回异常记录 " + anomalyRows + " 条");

        String tableName = serviceLlmSupport.text(llmNode.path("config"), "targetTable", "");
        if (tableName.isEmpty()) {
            tableName = "ANOMALY_CLEAN_LLM_" + flowSuffix(flowId);
        }
        Map<String, Object> res;
        if (anomalies.isEmpty()) {
            dedupFlowRunService.appendNodeLog(runId, llmNodeId, "大模型未返回异常记录");
            res = new LinkedHashMap<>();
            res.put("clean_table", tableName);
            res.put("row_count", 0);
        } else if (serviceNodes.size() >= 2) {
            JsonNode saveNode = serviceNodes.get(1);
            String saveNodeId = saveNode.path("id").asText("node_3");
            String saveNodeName = saveNode.path("label").asText("服务");
            currentNode.set(saveNodeId);
            dedupFlowRunService.markNodeRunning(runId, saveNodeId, saveNodeName);
            dedupFlowRunService.appendNodeLog(runId, saveNodeId, "调用保存服务："
                    + serviceLlmSupport.describe(saveNode.path("config"))
                    + "，待保存 " + anomalies.size() + " 条");
            res = serviceLlmSupport.callSaveService(saveNode.path("config"), tableName, anomalies);
            long rows = num(res.get("row_count"));
            dedupFlowRunService.appendNodeLog(runId, saveNodeId,
                    "保存完成，写入 " + str(res.get("clean_table")) + " " + rows + " 行");
            dedupFlowRunService.markNodeSuccess(runId, saveNodeId, anomalies.size(), rows, 0,
                    "保存服务写入 " + str(res.get("clean_table")) + " " + rows + " 行");
        } else {
            res = dedupJsonTableService.writeRecords(tableName, anomalies);
        }
        String cleanTable = str(res.get("clean_table"));

        String resultSnapshot = null;
        try {
            DataSource ds = support.dataSourceByName("hkbdstods");
            resultSnapshot = dedupTraceService.createSnapshot(ds, "dm8", cleanTable,
                    dedupTraceService.snapshotName(cleanTable, runId));
        } catch (Exception e) {
            log.warn("创建大模型检测结果快照失败 cleanTable={}：{}", cleanTable, e.getMessage());
        }
        dedupTraceService.recordAnomalyTrace(runId, flowId, str(flow.get("flow_name")),
                "", cleanTable, null, resultSnapshot, "hkbdstods", "dm8",
                "llm", "", "大模型清洗", inputRows, anomalyRows);
        anomalyFlowService.markExecuted(flowId, cleanTable, inputRows, anomalyRows);

        dedupFlowRunService.appendNodeLog(runId, currentNode.get(),
                "大模型检测完成：输入 " + inputRows + " 条，异常 " + anomalyRows + " 条，写入 " + cleanTable);
        dedupFlowRunService.finishRun(runId, DedupFlowRunService.RUN_SUCCESS, cleanTable, anomalyRows, null);
    }

    /**
     * 分批调用大模型做异常检测：避免一次提交全部记录导致请求体过大、响应超时；
     * 单批失败时跳过该批并记录日志，不影响其余批次。
     */
    private List<JsonNode> callAnomalyLlm(String runId, String nodeId, JsonNode cfg, List<JsonNode> records) {
        if (records.size() <= LLM_BATCH_ROWS) {
            return serviceLlmSupport.callLlm(cfg, records);
        }
        List<List<JsonNode>> batches = splitAnomalyBatches(records);
        dedupFlowRunService.appendNodeLog(runId, nodeId,
                "数据分 " + batches.size() + " 批调用大模型");
        ExecutorService pool = Executors.newFixedThreadPool(Math.min(LLM_PARALLELISM, batches.size()));
        try {
            List<Future<List<JsonNode>>> futures = new ArrayList<>();
            for (List<JsonNode> batch : batches) {
                futures.add(pool.submit(() -> serviceLlmSupport.callLlm(cfg, batch)));
            }
            List<JsonNode> anomalies = new ArrayList<>();
            for (int i = 0; i < futures.size(); i++) {
                try {
                    anomalies.addAll(futures.get(i).get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("调用大模型被中断", e);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    dedupFlowRunService.appendNodeLog(runId, nodeId,
                            "第 " + (i + 1) + " 批大模型检测失败，已跳过："
                                    + (cause == null || cause.getMessage() == null ? "未知错误" : cause.getMessage()));
                }
            }
            return anomalies;
        } finally {
            pool.shutdown();
        }
    }

    /** 按记录数/字符数切分批次 */
    private List<List<JsonNode>> splitAnomalyBatches(List<JsonNode> rows) {
        List<List<JsonNode>> batches = new ArrayList<>();
        List<JsonNode> current = new ArrayList<>();
        int chars = 0;
        for (JsonNode row : rows) {
            int size = row.toString().length();
            if (!current.isEmpty()
                    && (current.size() >= LLM_BATCH_ROWS || chars + size > LLM_BATCH_CHARS)) {
                batches.add(current);
                current = new ArrayList<>();
                chars = 0;
            }
            current.add(row);
            chars += size;
        }
        if (!current.isEmpty()) {
            batches.add(current);
        }
        return batches;
    }

    /** 复杂规则清洗模式 */
    private void runComplexMode(String runId, String nodeId, Map<String, Object> flow) {
        String flowId = str(flow.get("flow_id"));
        JsonNode root = serviceLlmSupport.parseFlow(str(flow.get("flow_json")));
        List<JsonNode> ruleNodes = serviceLlmSupport.ruleNodes(root);
        if (ruleNodes.isEmpty()) {
            throw new RuntimeException("流程中没有「复杂规则」节点");
        }
        List<Map<String, Object>> rows = complexRuleService.readFlightControlData();
        long inputRows = rows.size();
        dedupFlowRunService.appendNodeLog(runId, nodeId, "读取 flight_control_data " + inputRows + " 条");
        for (JsonNode ruleNode : ruleNodes) {
            String ruleId = ruleNode.path("config").path("ruleId").asText("");
            if (ruleId.isEmpty()) {
                throw new RuntimeException("「复杂规则」节点未绑定规则");
            }
            dedupFlowRunService.appendNodeLog(runId, nodeId, "调用复杂规则 jar："
                    + ruleNode.path("config").path("ruleName").asText(ruleNode.path("label").asText("复杂规则")));
            rows = complexRuleService.execute(ruleId, rows);
        }
        if (rows == null || rows.isEmpty()) {
            throw new RuntimeException("复杂规则清洗后没有数据");
        }
        String resultTable = "FLIGHT_CONTROL_DATA_ANOMALY_RULE_" + flowSuffix(flowId);
        Map<String, Object> res = complexRuleService.writeCleanTable(resultTable, rows);
        String actualTable = str(res.get("clean_table"));
        long outputRows = num(res.get("row_count"));
        long anomalyRows = Math.max(0, inputRows - outputRows);

        String sourceSnapshot = null;
        String sourceTable = "";
        String resultSnapshot = null;
        try {
            DataSource ds = support.dataSourceByName("hkbdstods");
            CleanFlowSupport.TableMeta meta = support.resolveTableMeta(ds, "flight_control_data");
            if (meta != null) {
                sourceTable = meta.tableName;
                sourceSnapshot = dedupTraceService.createSnapshot(ds, "dm8", meta.tableName,
                        dedupTraceService.snapshotName("SRC_" + meta.tableName, runId));
            }
            resultSnapshot = dedupTraceService.createSnapshot(ds, "dm8", actualTable,
                    dedupTraceService.snapshotName(actualTable, runId));
        } catch (Exception e) {
            log.warn("创建复杂规则快照失败：{}", e.getMessage());
        }
        dedupTraceService.recordAnomalyTrace(runId, flowId, str(flow.get("flow_name")),
                sourceTable, actualTable, sourceSnapshot, resultSnapshot, "hkbdstods", "dm8",
                "complex", "", "复杂规则清洗", inputRows, anomalyRows);
        anomalyFlowService.markExecuted(flowId, actualTable, inputRows, anomalyRows);

        dedupFlowRunService.appendNodeLog(runId, nodeId,
                "复杂规则检测完成：输入 " + inputRows + " 条，异常 " + anomalyRows + " 条，写入 " + actualTable);
        dedupFlowRunService.markNodeSuccess(runId, nodeId, inputRows, anomalyRows,
                Math.max(0, inputRows - anomalyRows), "复杂规则清洗完成，写入 " + actualTable);
        dedupFlowRunService.finishRun(runId, DedupFlowRunService.RUN_SUCCESS, actualTable, anomalyRows, null);
    }

    private String flowSuffix(String flowId) {
        String suffix = flowId == null ? "" : flowId.replaceAll("[^A-Za-z0-9_]", "_").toUpperCase();
        if (suffix.isEmpty()) {
            suffix = String.valueOf(System.currentTimeMillis());
        }
        return suffix.length() > 40 ? suffix.substring(0, 40) : suffix;
    }

    /** 检测条件（WHERE 子句 + 展示文案） */
    private static class DetectionCondition {
        private String where;
        private String rules;
        private String typeLabel;
        private String reason;
    }

    private DetectionCondition buildCondition(JdbcTemplate jt, String type, String column, String physical,
                                              String fieldName, Map<String, Object> params, String sourceSql) {
        DetectionCondition condition = new DetectionCondition();
        String columnList = "t." + column;
        switch (type == null ? "" : type) {
            case "not_null":
                condition.where = "(" + columnList + " IS NULL OR TRIM(CAST(" + columnList
                        + " AS VARCHAR(4000))) = '')";
                condition.rules = "字段 " + fieldName + " 为空";
                condition.typeLabel = "缺失值";
                condition.reason = fieldName + " 为必填字段，但该记录为空";
                break;
            case "range": {
                Double min = paramDouble(params, "min");
                Double max = paramDouble(params, "max");
                if (min == null && max == null) {
                    throw new RuntimeException("值域检测未配置上下限");
                }
                List<String> conditions = new ArrayList<>();
                if (min != null) {
                    conditions.add(columnList + " < " + min);
                }
                if (max != null) {
                    conditions.add(columnList + " > " + max);
                }
                condition.where = String.join(" OR ", conditions);
                condition.rules = (min == null ? "" : "下限 " + min + " ") + (max == null ? "" : "上限 " + max);
                condition.typeLabel = "超出值域";
                condition.reason = fieldName + " 超出值域"
                        + (min == null ? "" : "，下限 " + min) + (max == null ? "" : "，上限 " + max);
                break;
            }
            case "enum": {
                String values = paramStr(params, "values", "");
                List<String> literals = new ArrayList<>();
                for (String value : values.split("[,，;；\\n]")) {
                    String trimmed = value.trim();
                    if (!trimmed.isEmpty()) {
                        literals.add(literal(trimmed));
                    }
                }
                if (literals.isEmpty()) {
                    throw new RuntimeException("枚举校验未配置合法值");
                }
                condition.where = "(" + columnList + " IS NULL OR " + columnList
                        + " NOT IN (" + String.join(", ", literals) + "))";
                condition.rules = "合法值：" + values;
                condition.typeLabel = "枚举异常";
                condition.reason = fieldName + " 不在合法枚举范围内";
                break;
            }
            case "three_sigma": {
                double sigma = paramDoubleOr(params, "sigma", 3);
                double[] stat = meanAndStd(jt, sourceSql, column);
                if (stat[1] <= 0) {
                    throw new RuntimeException("字段标准差为 0，无法进行 3σ 离群点检测");
                }
                double lower = stat[0] - sigma * stat[1];
                double upper = stat[0] + sigma * stat[1];
                condition.where = "(" + columnList + " < " + lower + " OR " + columnList + " > " + upper + ")";
                condition.rules = "均值 " + round(stat[0]) + "，标准差 " + round(stat[1])
                        + "，区间 [" + round(lower) + ", " + round(upper) + "]";
                condition.typeLabel = "离群点";
                condition.reason = fieldName + " 偏离均值超过 " + sigma + " 倍标准差";
                break;
            }
            case "boxplot": {
                double factor = paramDoubleOr(params, "factor", 1.5);
                double[] quartile = quartiles(jt, sourceSql, column);
                double iqr = quartile[1] - quartile[0];
                if (iqr <= 0) {
                    throw new RuntimeException("字段四分位距为 0，无法进行箱线图离群点检测");
                }
                double lower = quartile[0] - factor * iqr;
                double upper = quartile[1] + factor * iqr;
                condition.where = "(" + columnList + " < " + lower + " OR " + columnList + " > " + upper + ")";
                condition.rules = "Q1=" + round(quartile[0]) + "，Q3=" + round(quartile[1])
                        + "，区间 [" + round(lower) + ", " + round(upper) + "]";
                condition.typeLabel = "离群点";
                condition.reason = fieldName + " 超出箱线图正常区间";
                break;
            }
            default:
                throw new RuntimeException("不支持的检测方法：" + type);
        }
        return condition;
    }

    private double[] meanAndStd(JdbcTemplate jt, String sourceSql, String column) {
        Map<String, Object> row = jt.queryForMap("SELECT AVG(" + column + ") AS AVG_V, STDDEV(" + column
                + ") AS STD_V FROM " + sourceSql);
        return new double[]{number(row, "AVG_V"), number(row, "STD_V")};
    }

    private double[] quartiles(JdbcTemplate jt, String sourceSql, String column) {
        Map<String, Object> row = jt.queryForMap("SELECT PERCENTILE_CONT(0.25) WITHIN GROUP (ORDER BY "
                + column + ") AS Q1_V, PERCENTILE_CONT(0.75) WITHIN GROUP (ORDER BY " + column
                + ") AS Q3_V FROM " + sourceSql);
        return new double[]{number(row, "Q1_V"), number(row, "Q3_V")};
    }

    private double number(Map<String, Object> row, String key) {
        Object value = row.get(key);
        if (value == null) {
            value = row.get(key.toLowerCase());
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null ? 0 : Double.parseDouble(value.toString());
        } catch (Exception e) {
            return 0;
        }
    }

    private double round(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }

    private Map<String, Object> parseParams(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new HashMap<>();
        }
        try {
            JsonNode node = MAPPER.readTree(json);
            Map<String, Object> result = new HashMap<>();
            node.fields().forEachRemaining(entry -> {
                JsonNode value = entry.getValue();
                result.put(entry.getKey(), value.isNumber() ? value.numberValue() : value.asText(""));
            });
            return result;
        } catch (Exception e) {
            throw new RuntimeException("检测参数解析失败：" + e.getMessage());
        }
    }

    private Map<String, Object> findField(List<Map<String, Object>> fields, String code) {
        for (Map<String, Object> field : fields) {
            String metadataCode = support.getStr(field, "metadata_code");
            String nameItem = support.getStr(field, "name_item");
            if (code.equalsIgnoreCase(metadataCode) || code.equalsIgnoreCase(nameItem)) {
                return field;
            }
        }
        return null;
    }

    private String buildResultTableName(String tableName, String flowId) {
        String marker = "_ANOMALY_";
        String suffix = flowId == null ? "" : flowId.replaceAll("[^A-Za-z0-9_]", "_").toUpperCase();
        if (suffix.isEmpty()) {
            suffix = String.valueOf(System.currentTimeMillis());
        }
        String name = tableName + marker + suffix;
        return name.length() > 100 ? name.substring(0, 100) : name;
    }

    private long count(JdbcTemplate jt, String sql) {
        Long value = jt.queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }

    private long num(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? 0L : Long.parseLong(value.toString());
        } catch (Exception e) {
            return 0L;
        }
    }

    private String literal(String value) {
        return "'" + (value == null ? "" : value.replace("'", "''")) + "'";
    }

    private String paramStr(Map<String, Object> params, String key, String defaultValue) {
        Object value = params.get(key);
        String text = value == null ? "" : value.toString();
        return text.isEmpty() ? defaultValue : text;
    }

    private Double paramDouble(Map<String, Object> params, String key) {
        Object value = params.get(key);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null || value.toString().trim().isEmpty() ? null
                    : Double.parseDouble(value.toString().trim());
        } catch (Exception e) {
            return null;
        }
    }

    private double paramDoubleOr(Map<String, Object> params, String key, double defaultValue) {
        Double value = paramDouble(params, key);
        return value == null ? defaultValue : value;
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}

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
 * 格式转换执行服务。
 *
 * <p>按规则对目标资料集字段做类型转换/格式标准化/单位换算/编码映射/日期格式化/数值精度处理，
 * 转换结果写入清洗表，并在执行前后分别生成源数据快照与结果快照，供「转换效果追踪」回看。
 */
@Service
public class TransformFlowExecuteService {

    private static final Logger log = LoggerFactory.getLogger(TransformFlowExecuteService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 单次执行最多记录的变更明细行数（避免百万级全量变更撑大追踪库） */
    private static final int DETAIL_LIMIT = 100_000;
    /** 大模型转换：单批最多记录数与字符数，避免一次提交过多数据导致模型处理超时 */
    private static final int CONVERT_BATCH_ROWS = 50;
    private static final int CONVERT_BATCH_CHARS = 20_000;
    /** 大模型转换：分批调用的并行度 */
    private static final int CONVERT_PARALLELISM = 6;

    @Autowired
    private TransformFlowService transformFlowService;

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

    /** 触发执行：创建执行实例并异步运行 */
    public Map<String, Object> execute(String flowId) {
        Map<String, Object> flow = transformFlowService.get(flowId);
        if (flow == null) {
            throw new RuntimeException("格式转换规则不存在：" + flowId);
        }
        String type = str(flow.get("transform_type"));
        boolean simpleMode = !"llm".equals(type) && !"complex".equals(type);
        if (simpleMode) {
            if (str(flow.get("dataset_id")).isEmpty()) {
                throw new RuntimeException("规则未配置目标资料集");
            }
            if (str(flow.get("source_field")).isEmpty()) {
                throw new RuntimeException("规则未配置源字段");
            }
            if (str(flow.get("target_field")).isEmpty()) {
                throw new RuntimeException("规则未配置目标字段");
            }
        }
        List<JsonNode> nodes = buildNodes(type, flow);
        String runId = dedupFlowRunService.createRun(flowId, str(flow.get("flow_name")), nodes);
        dedupFlowRunService.startRun(runId);
        dedupFlowRunService.executor().submit(() -> executeAsync(runId, flow));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("run_id", runId);
        result.put("flow_id", flowId);
        result.put("msg", "格式转换已开始执行");
        return result;
    }

    /**
     * 构建执行弹窗中的流程节点。
     *
     * <p>服务 + 大模型模式按画布中真实的「服务 → 大模型 → 服务」节点展示，
     * 其余模式仍使用单个「格式转换」节点。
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
            addNode(nodes, "node_exec", "transform", "格式转换");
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
            String transformType = str(flow.get("transform_type"));
            if ("llm".equals(transformType)) {
                runLlmMode(runId, flow, currentNode);
                return;
            }
            dedupFlowRunService.markNodeRunning(runId, "node_exec", "格式转换");
            if ("complex".equals(transformType)) {
                runComplexMode(runId, "node_exec", flow);
                return;
            }
            String nodeId = "node_exec";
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
            String sourceCode = str(flow.get("source_field"));
            Map<String, Object> sourceField = findField(fields, sourceCode);
            if (sourceField == null) {
                throw new RuntimeException("资料集中不存在源字段：" + sourceCode);
            }
            String sourcePhysical = tableMeta.columnByUpper.get(
                    support.getStr(sourceField, "name_item").toUpperCase());
            if (sourcePhysical == null) {
                sourcePhysical = tableMeta.columnByUpper.get(sourceCode.toUpperCase());
            }
            if (sourcePhysical == null) {
                throw new RuntimeException("目标表中不存在源字段物理列：" + sourceCode);
            }
            String sourceComment = support.getStr(sourceField, "metadata_name");
            String writeMode = str(flow.get("write_mode"));
            boolean append = "append".equalsIgnoreCase(writeMode);
            String targetPhysical = append ? sanitizeColumn(str(flow.get("target_field"))) : sourcePhysical;
            String targetComment = support.getStr(flow, "target_comment");
            if (targetComment.isEmpty()) {
                targetComment = sourceComment;
            }

            dedupFlowRunService.appendNodeLog(runId, nodeId, "解析到源字段 " + sourceCode + "（物理列 "
                    + sourcePhysical + "），转换类型=" + str(flow.get("transform_type")));
            Map<String, Object> params = parseParams(str(flow.get("param_json")));
            String expression = buildExpression(sourcePhysical, dbType, str(flow.get("transform_type")), params);
            String cleanTable = buildCleanTableName(tableMeta.tableName, flowId);
            String sourceSql = support.quote(tableMeta.tableName, dbType);
            String cleanSql = support.quote(cleanTable, dbType);

            JdbcTemplate jt = new JdbcTemplate(ds);
            long inputRows = count(jt, "SELECT COUNT(*) FROM " + sourceSql);
            if (dedupFlowRunService.isCanceled(runId)) {
                dedupFlowRunService.finishRunCanceled(runId);
                return;
            }

            // 执行前快照：源数据（用于历史回看转换前数据）
            String sourceSnapshot = dedupTraceService.snapshotName("SRC_" + tableMeta.tableName, runId);
            dedupTraceService.createSnapshot(ds, dbType, tableMeta.tableName, sourceSnapshot);
            dedupFlowRunService.appendNodeLog(runId, nodeId, "源数据快照已创建：" + sourceSnapshot);

            try {
                jt.execute("DROP TABLE " + cleanSql);
            } catch (Exception ignore) {
                // 清洗表不存在时忽略
            }
            String selectSql = buildSelectSql(tableMeta.columns, sourcePhysical, targetPhysical,
                    expression, append, dbType);
            String createSql = "CREATE TABLE " + cleanSql + " AS SELECT " + selectSql + " FROM " + sourceSql;
            log.info("执行格式转换SQL: {}", createSql);
            try {
                jt.execute(createSql);
            } catch (Exception e) {
                throw new RuntimeException("格式转换执行失败：" + e.getMessage(), e);
            }
            long outputRows = count(jt, "SELECT COUNT(*) FROM " + cleanSql);

            // 执行后快照
            String resultSnapshot = dedupTraceService.createSnapshot(ds, dbType, cleanTable,
                    dedupTraceService.snapshotName(cleanTable, runId));
            if (resultSnapshot == null) {
                resultSnapshot = dedupTraceService.snapshotName(cleanTable, runId);
            }

            // 变更行统计与明细
            String idColumn = support.findIdColumn(tableMeta.columns);
            Long changedRows = null;
            if (idColumn != null) {
                String compareSql = buildCompareSql(tableMeta.tableName, cleanTable, idColumn,
                        sourcePhysical, targetPhysical, append, dbType);
                long exact = count(jt, "SELECT COUNT(*) FROM (" + compareSql + ") t");
                changedRows = exact;
                long written = dedupTraceService.writeTransformChanged(runId, ds,
                        compareSql + " OFFSET 0 ROWS FETCH NEXT " + DETAIL_LIMIT + " ROWS ONLY",
                        append ? targetPhysical : sourcePhysical);
                dedupFlowRunService.appendNodeLog(runId, nodeId,
                        "转换完成：读取 " + inputRows + " 条，变更 " + exact + " 条，记录明细 " + written + " 条");
            } else {
                dedupFlowRunService.appendNodeLog(runId, nodeId,
                        "转换完成：读取 " + inputRows + " 条；源表缺少 id 列，未记录变更明细");
            }

            String dsName = support.resolveDataSourceName(dbSchema, dbType);
            dedupTraceService.recordTransformTrace(runId, flowId, str(flow.get("flow_name")),
                    tableMeta.tableName, cleanTable, sourceSnapshot, resultSnapshot,
                    dsName, dbType, idColumn == null ? "" : idColumn,
                    str(flow.get("transform_type")), sourceCode, append ? targetPhysical : sourcePhysical,
                    writeMode, inputRows, outputRows, changedRows);
            transformFlowService.markExecuted(flowId, cleanTable, outputRows,
                    changedRows == null ? 0L : changedRows);

            dedupFlowRunService.markNodeSuccess(runId, nodeId, inputRows, outputRows, 0,
                    "转换完成，结果写入 " + cleanTable);
            dedupFlowRunService.finishRun(runId, DedupFlowRunService.RUN_SUCCESS, cleanTable, outputRows, null);
        } catch (RuntimeException e) {
            String failNodeId = currentNode.get();
            if (dedupFlowRunService.isCanceled(runId)) {
                dedupFlowRunService.appendNodeLog(runId, failNodeId, "用户取消执行");
                dedupFlowRunService.markNodeSkipped(runId, failNodeId, "用户取消执行");
                dedupFlowRunService.finishRunCanceled(runId);
                return;
            }
            log.error("格式转换执行失败 flowId={}, runId={}：{}", flowId, runId, e.getMessage(), e);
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
            throw new RuntimeException("服务接口未返回数据，无法继续清洗");
        }
        dedupFlowRunService.appendNodeLog(runId, fetchNodeId, "服务返回 " + records.size() + " 条");
        dedupFlowRunService.markNodeSuccess(runId, fetchNodeId, records.size(), records.size(), 0,
                "服务返回 " + records.size() + " 条");

        // 2. 大模型转换
        String llmNodeId = llmNode.path("id").asText("node_2");
        String llmNodeName = llmNode.path("label").asText("大模型");
        currentNode.set(llmNodeId);
        dedupFlowRunService.markNodeRunning(runId, llmNodeId, llmNodeName);
        dedupFlowRunService.appendNodeLog(runId, llmNodeId, "调用大模型 model="
                + serviceLlmSupport.text(llmNode.path("config"), "model", ServiceLlmSupport.DEFAULT_LLM_MODEL)
                + "，输入 " + records.size() + " 条");
        List<JsonNode> rawCleaned = callLlmForConvert(runId, llmNodeId, llmNode.path("config"), records);
        if (rawCleaned.isEmpty()) {
            throw new RuntimeException("大模型返回数据为空");
        }
        // 格式转换保持行数不变：模型未返回的记录保留原始数据
        List<JsonNode> cleaned = rawCleaned;
        dedupFlowRunService.appendNodeLog(runId, llmNodeId,
                "大模型转换完成，输出 " + cleaned.size() + " 条");
        dedupFlowRunService.markNodeSuccess(runId, llmNodeId, records.size(), cleaned.size(), 0,
                "大模型返回 " + cleaned.size() + " 条");

        // 3. 保存服务（流程未配置保存服务时直接写入清洗表）
        String tableName = serviceLlmSupport.text(llmNode.path("config"), "targetTable", "");
        if (tableName.isEmpty()) {
            tableName = "TRANS_CLEAN_LLM_" + flowSuffix(flowId);
        }
        Map<String, Object> res;
        String outputRows;
        if (serviceNodes.size() >= 2) {
            JsonNode saveNode = serviceNodes.get(1);
            String saveNodeId = saveNode.path("id").asText("node_3");
            String saveNodeName = saveNode.path("label").asText("服务");
            currentNode.set(saveNodeId);
            dedupFlowRunService.markNodeRunning(runId, saveNodeId, saveNodeName);
            dedupFlowRunService.appendNodeLog(runId, saveNodeId, "调用保存服务："
                    + serviceLlmSupport.describe(saveNode.path("config"))
                    + "，待保存 " + cleaned.size() + " 条");
            res = serviceLlmSupport.callSaveService(saveNode.path("config"), tableName, cleaned);
            long rows = num(res.get("row_count"));
            dedupFlowRunService.appendNodeLog(runId, saveNodeId,
                    "保存完成，写入 " + str(res.get("clean_table")) + " " + rows + " 行");
            dedupFlowRunService.markNodeSuccess(runId, saveNodeId, cleaned.size(), rows, 0,
                    "保存服务写入 " + str(res.get("clean_table")) + " " + rows + " 行");
            outputRows = String.valueOf(rows);
        } else {
            res = dedupJsonTableService.writeRecords(tableName, cleaned);
            outputRows = String.valueOf(num(res.get("row_count")));
        }
        String cleanTable = str(res.get("clean_table"));
        long inputRowCount = records.size();
        long outputRowCount = Long.parseLong(outputRows);

        String resultSnapshot = null;
        try {
            DataSource ds = support.dataSourceByName("hkbdstods");
            resultSnapshot = dedupTraceService.createSnapshot(ds, "dm8", cleanTable,
                    dedupTraceService.snapshotName(cleanTable, runId));
        } catch (Exception e) {
            log.warn("创建大模型清洗结果快照失败 cleanTable={}：{}", cleanTable, e.getMessage());
        }
        dedupTraceService.recordTransformTrace(runId, flowId, str(flow.get("flow_name")),
                "", cleanTable, null, resultSnapshot, "hkbdstods", "dm8", "",
                "llm", "", "", "", inputRowCount, outputRowCount, null);
        transformFlowService.markExecuted(flowId, cleanTable, outputRowCount, 0L);

        dedupFlowRunService.appendNodeLog(runId, currentNode.get(),
                "大模型清洗完成：输入 " + inputRowCount + " 条，输出 " + outputRowCount + " 条，写入 " + cleanTable);
        dedupFlowRunService.finishRun(runId, DedupFlowRunService.RUN_SUCCESS, cleanTable, outputRowCount, null);
    }

    /**
     * 大模型转换：只把文本字段提交给模型（数值/布尔字段无需模型处理），
     * 并按批并行调用，避免一次提交全部记录导致请求体过大而长时间超时；
     * 模型返回后按行序回填到完整记录，保证转换前后行数一致。
     */
    private List<JsonNode> callLlmForConvert(String runId, String nodeId, JsonNode cfg, List<JsonNode> records) {
        List<JsonNode> payloads = new ArrayList<>();
        for (int i = 0; i < records.size(); i++) {
            JsonNode row = records.get(i);
            if (!row.isObject()) {
                continue;
            }
            ObjectNode reduced = MAPPER.createObjectNode();
            reduced.put("__row_index", i);
            row.fields().forEachRemaining(entry -> {
                JsonNode value = entry.getValue();
                if (value != null && value.isTextual()) {
                    reduced.set(entry.getKey(), value);
                }
            });
            // 除行号外没有文本字段时无需提交模型
            if (reduced.size() > 1) {
                payloads.add(reduced);
            }
        }
        if (payloads.isEmpty()) {
            dedupFlowRunService.appendNodeLog(runId, nodeId, "没有需要转换的文本字段，跳过模型调用");
            return records;
        }
        List<List<JsonNode>> batches = splitConvertBatches(payloads);
        dedupFlowRunService.appendNodeLog(runId, nodeId,
                "提交 " + payloads.size() + " 条记录的文本字段，分 " + batches.size() + " 批调用大模型");
        ExecutorService pool = Executors.newFixedThreadPool(Math.min(CONVERT_PARALLELISM, batches.size()));
        try {
            List<Future<List<JsonNode>>> futures = new ArrayList<>();
            for (List<JsonNode> batch : batches) {
                futures.add(pool.submit(() -> serviceLlmSupport.callLlm(cfg, batch)));
            }
            List<JsonNode> converted = new ArrayList<>();
            for (int i = 0; i < futures.size(); i++) {
                try {
                    converted.addAll(futures.get(i).get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("调用大模型被中断", e);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    dedupFlowRunService.appendNodeLog(runId, nodeId,
                            "第 " + (i + 1) + " 批大模型调用失败，该批记录保留原值："
                                    + (cause == null || cause.getMessage() == null ? "未知错误" : cause.getMessage()));
                }
            }
            return mergeConvertedRows(records, converted);
        } finally {
            pool.shutdown();
        }
    }

    /** 按记录数/字符数切分批次 */
    private List<List<JsonNode>> splitConvertBatches(List<JsonNode> rows) {
        List<List<JsonNode>> batches = new ArrayList<>();
        List<JsonNode> current = new ArrayList<>();
        int chars = 0;
        for (JsonNode row : rows) {
            int size = row.toString().length();
            if (!current.isEmpty()
                    && (current.size() >= CONVERT_BATCH_ROWS || chars + size > CONVERT_BATCH_CHARS)) {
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

    /** 把模型返回的文本字段按行号合并回原始记录 */
    private List<JsonNode> mergeConvertedRows(List<JsonNode> input, List<JsonNode> output) {
        Map<Integer, JsonNode> byIndex = new HashMap<>();
        for (JsonNode row : output) {
            if (row == null || !row.isObject()) {
                continue;
            }
            JsonNode index = row.get("__row_index");
            if (index != null && index.canConvertToInt()) {
                byIndex.put(index.asInt(), row);
            }
        }
        List<JsonNode> merged = new ArrayList<>(input.size());
        for (int i = 0; i < input.size(); i++) {
            JsonNode origin = input.get(i);
            JsonNode converted = byIndex.get(i);
            if (converted == null || !origin.isObject()) {
                merged.add(origin);
                continue;
            }
            ObjectNode copy = origin.deepCopy();
            converted.fields().forEachRemaining(entry -> {
                String key = entry.getKey();
                if ("__row_index".equals(key) || "id".equalsIgnoreCase(key)) {
                    return;
                }
                copy.set(key, entry.getValue());
            });
            merged.add(copy);
        }
        return merged;
    }

    /** 复杂规则转换：按 id 将规则返回的记录合并回原始记录，保证转换前后行数一致 */
    private List<Map<String, Object>> preserveMapRowCount(List<Map<String, Object>> input,
                                                          List<Map<String, Object>> output) {
        List<Map<String, Object>> merged = new ArrayList<>(input.size());
        boolean allHasId = input.stream().allMatch(row -> !mapRowKey(row).isEmpty())
                && output.stream().allMatch(row -> !mapRowKey(row).isEmpty());
        if (allHasId) {
            Map<String, Map<String, Object>> byId = new LinkedHashMap<>();
            for (Map<String, Object> row : output) {
                byId.putIfAbsent(mapRowKey(row), row);
            }
            for (Map<String, Object> row : input) {
                merged.add(byId.getOrDefault(mapRowKey(row), row));
            }
        } else {
            for (int i = 0; i < input.size(); i++) {
                merged.add(i < output.size() ? output.get(i) : input.get(i));
            }
        }
        return merged;
    }

    private String mapRowKey(Map<String, Object> row) {
        if (row == null) {
            return "";
        }
        for (String field : new String[]{"id", "ID", "Id"}) {
            Object value = row.get(field);
            if (value != null && !value.toString().trim().isEmpty()) {
                return value.toString().trim();
            }
        }
        return "";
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
        List<Map<String, Object>> sourceRows = rows;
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
        // 格式转换保持行数不变：规则过滤/去重掉的记录按原始数据回填
        List<Map<String, Object>> convertedRows = preserveMapRowCount(sourceRows, rows);
        dedupFlowRunService.appendNodeLog(runId, nodeId,
                "规则返回 " + rows.size() + " 条，按原始记录回填后 " + convertedRows.size() + " 条");
        rows = convertedRows;
        String cleanTable = "FLIGHT_CONTROL_DATA_TRANS_RULE_" + flowSuffix(flowId);
        Map<String, Object> res = complexRuleService.writeCleanTable(cleanTable, rows);
        String actualTable = str(res.get("clean_table"));
        long outputRows = num(res.get("row_count"));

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
        dedupTraceService.recordTransformTrace(runId, flowId, str(flow.get("flow_name")),
                sourceTable, actualTable, sourceSnapshot, resultSnapshot, "hkbdstods", "dm8", "",
                "complex", "", "", "", inputRows, outputRows, null);
        transformFlowService.markExecuted(flowId, actualTable, outputRows, 0L);

        dedupFlowRunService.appendNodeLog(runId, nodeId,
                "复杂规则清洗完成：输入 " + inputRows + " 条，输出 " + outputRows + " 条，写入 " + actualTable);
        dedupFlowRunService.markNodeSuccess(runId, nodeId, inputRows, outputRows,
                Math.max(0, inputRows - outputRows), "复杂规则清洗完成，写入 " + actualTable);
        dedupFlowRunService.finishRun(runId, DedupFlowRunService.RUN_SUCCESS, actualTable, outputRows, null);
    }

    private String flowSuffix(String flowId) {
        String suffix = flowId == null ? "" : flowId.replaceAll("[^A-Za-z0-9_]", "_").toUpperCase();
        if (suffix.isEmpty()) {
            suffix = String.valueOf(System.currentTimeMillis());
        }
        return suffix.length() > 40 ? suffix.substring(0, 40) : suffix;
    }

    /** 组装 SELECT 列表：替换模式覆盖原列，冗余模式在末尾追加目标列 */
    private String buildSelectSql(List<String> columns, String sourceColumn, String targetColumn,
                                  String expression, boolean append, String dbType) {
        List<String> selects = new ArrayList<>();
        for (String column : columns) {
            if (!append && column.equalsIgnoreCase(sourceColumn)) {
                selects.add(expression + " AS " + support.quote(column, dbType));
            } else {
                selects.add(support.quote(column, dbType));
            }
        }
        if (append) {
            selects.add(expression + " AS " + support.quote(targetColumn, dbType));
        }
        return String.join(", ", selects);
    }

    /** 变更行对比 SQL（返回 ROW_ID、转换前值、转换后值） */
    private String buildCompareSql(String sourceTable, String cleanTable, String idColumn,
                                   String sourceColumn, String targetColumn, boolean append, String dbType) {
        String id = support.quote(idColumn, dbType);
        if (append) {
            return "SELECT r." + id + " AS ROW_ID, CAST(NULL AS VARCHAR(2000)) AS BEFORE_VALUE, "
                    + "CAST(r." + support.quote(targetColumn, dbType) + " AS VARCHAR(2000)) AS AFTER_VALUE "
                    + "FROM " + support.quote(cleanTable, dbType) + " r "
                    + "WHERE r." + support.quote(targetColumn, dbType) + " IS NOT NULL";
        }
        String col = support.quote(sourceColumn, dbType);
        return "SELECT s." + id + " AS ROW_ID, CAST(s." + col + " AS VARCHAR(2000)) AS BEFORE_VALUE, "
                + "CAST(r." + col + " AS VARCHAR(2000)) AS AFTER_VALUE "
                + "FROM " + support.quote(sourceTable, dbType) + " s JOIN "
                + support.quote(cleanTable, dbType) + " r ON s." + id + " = r." + id
                + " WHERE NVL(CAST(s." + col + " AS VARCHAR(4000)), '') <> "
                + "NVL(CAST(r." + col + " AS VARCHAR(4000)), '')";
    }

    /** 按转换类型生成 SQL 表达式 */
    private String buildExpression(String column, String dbType, String type, Map<String, Object> params) {
        String col = support.quote(column, dbType);
        switch (type == null ? "" : type) {
            case "type": {
                String castType = paramStr(params, "castType", "VARCHAR(200)").toUpperCase();
                if (!castType.matches("[A-Z0-9(), ]+")) {
                    throw new RuntimeException("不支持的类型转换目标类型：" + castType);
                }
                return "CAST(" + col + " AS " + castType + ")";
            }
            case "format": {
                String op = paramStr(params, "op", "strip");
                switch (op) {
                    case "trim":
                        return "TRIM(" + col + ")";
                    case "lower":
                        return "LOWER(TRIM(" + col + "))";
                    case "upper":
                        return "UPPER(TRIM(" + col + "))";
                    case "regex":
                        return "REGEXP_REPLACE(" + col + ", " + literal(paramStr(params, "pattern", ""))
                                + ", " + literal(paramStr(params, "replacement", "")) + ")";
                    case "strip":
                    default:
                        return "REPLACE(REPLACE(REPLACE(" + col + ", ' ', ''), '-', ''), '　', '')";
                }
            }
            case "unit": {
                double factor = paramDouble(params, "factor", 1);
                double offset = paramDouble(params, "offset", 0);
                int decimals = (int) paramDouble(params, "decimals", 2);
                return "ROUND(" + col + " * " + factor + " + " + offset + ", " + decimals + ")";
            }
            case "precision": {
                int decimals = (int) paramDouble(params, "decimals", 2);
                return "ROUND(" + col + ", " + decimals + ")";
            }
            case "map": {
                String mapping = paramStr(params, "mapping", "");
                StringBuilder sql = new StringBuilder("CASE ").append(col);
                int count = 0;
                for (String pair : mapping.split("[,，;；\\n]")) {
                    int index = Math.max(pair.indexOf('='), pair.indexOf('：'));
                    if (index < 0) {
                        index = pair.indexOf(':');
                    }
                    if (index <= 0) {
                        continue;
                    }
                    String key = pair.substring(0, index).trim();
                    String value = pair.substring(index + 1).trim();
                    if (!key.isEmpty()) {
                        sql.append(" WHEN ").append(literal(key)).append(" THEN ").append(literal(value));
                        count++;
                    }
                }
                if (count == 0) {
                    throw new RuntimeException("编码映射未配置有效的映射关系");
                }
                return sql.append(" ELSE ").append(col).append(" END").toString();
            }
            case "date": {
                String from = paramStr(params, "fromFormat", "yyyy/mm/dd hh24:mi:ss");
                String to = paramStr(params, "toFormat", "yyyy-mm-dd hh24:mi:ss");
                return "TO_CHAR(TO_DATE(" + col + ", " + literal(from) + "), " + literal(to) + ")";
            }
            default:
                throw new RuntimeException("不支持的转换类型：" + type);
        }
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
            throw new RuntimeException("转换参数解析失败：" + e.getMessage());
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

    private String sanitizeColumn(String name) {
        String column = name == null ? "" : name.trim();
        if (!column.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new RuntimeException("目标字段名不合法：" + name);
        }
        return column;
    }

    private String buildCleanTableName(String tableName, String flowId) {
        String marker = "_TRANS_";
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

    private double paramDouble(Map<String, Object> params, String key, double defaultValue) {
        Object value = params.get(key);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null ? defaultValue : Double.parseDouble(value.toString().trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}

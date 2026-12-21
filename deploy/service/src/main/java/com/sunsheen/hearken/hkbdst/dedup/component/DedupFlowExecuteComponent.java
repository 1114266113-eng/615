package com.sunsheen.hearken.hkbdst.dedup.component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowRunService;
import com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowService;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 数据去重流程执行构件。
 *
 * <p>按保存的流程 JSON 中的「选择清洗数据」节点配置执行去重：
 * <ul>
 *   <li>目标资料集必选；</li>
 *   <li>完全相同记录去重：按除 id 外全部字段分组，仅保留一条；</li>
 *   <li>按指定字段去重：按所选元数据字段分组，仅保留一条；</li>
 *   <li>保留策略：保留最新一条（按 id 倒序）/ 保留最早一条（按 id 正序）；</li>
 *   <li>去重结果写入清洗表 {table_code}_dedup（存放在资料集目标库）。</li>
 * </ul>
 * 请求方式 POST /data/DedupFlowExecute.json
 */
@Service("DedupFlowExecuteComponent")
@BixComponentPackage(dirname = "hkbdst/dedup", type = "SYSTEM")
public class DedupFlowExecuteComponent extends ABaseComponent {

    private static final Logger log = LoggerFactory.getLogger(DedupFlowExecuteComponent.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    private DedupFlowService dedupFlowService;

    @Autowired
    private com.sunsheen.hearken.hkbdst.dedup.service.DedupJsonTableService dedupJsonTableService;

    @Autowired
    private com.sunsheen.hearken.hkbdst.clean.service.ComplexRuleService complexRuleService;

    @Autowired
    private com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowRunService dedupFlowRunService;

    @Autowired
    private com.sunsheen.hearken.hkbdst.dedup.service.DedupTraceService dedupTraceService;

    @Autowired
    private com.sunsheen.hearken.hkbdst.dedup.service.ProcessSqlService processSqlService;

    /** 记录复杂规则 / 大模型执行的追踪信息（失败仅记日志，不影响流程结果） */
    private void recordBasicTrace(String runId, String flowId, String flowName, boolean ruleMode,
                                  List<Map<String, Object>> ruleInputRows,
                                  List<Map<String, Object>> ruleOutputRows,
                                  String cleanTable, long inputRows, long outputRows,
                                  String traceSourceTable, String traceSourceDs, String traceSourceSnapshot) {
        try {
            String traceType = ruleMode
                    ? com.sunsheen.hearken.hkbdst.dedup.service.DedupTraceService.TYPE_RULE
                    : com.sunsheen.hearken.hkbdst.dedup.service.DedupTraceService.TYPE_LLM;
            String sourceTable = ruleMode
                    ? (traceSourceTable == null || traceSourceTable.isEmpty()
                        ? "FLIGHT_CONTROL_DATA" : traceSourceTable)
                    : "";
            String idColumn = ruleMode ? findRowIdKey(ruleInputRows) : "";
            List<Object[]> removedPairs = idColumn.isEmpty() ? null
                    : diffRemovedRows(ruleInputRows, ruleOutputRows, idColumn);
            dedupTraceService.recordBasicTrace(runId, flowId, flowName, traceType, sourceTable, cleanTable,
                    traceSourceDs == null || traceSourceDs.isEmpty() ? "hkbdstods" : traceSourceDs, "dm8", idColumn,
                    inputRows > 0 ? inputRows : outputRows, outputRows, traceSourceSnapshot, removedPairs);
        } catch (Exception e) {
            log.warn("记录清洗执行追踪失败 runId={}：{}", runId, e.getMessage());
        }
    }

    /** 查找行数据中的行标识列名（用于复杂规则被移除行对比） */
    private String findRowIdKey(List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return "";
        }
        // 优先使用业务唯一标识，其次才是通用 ID
        String[] candidates = {"WIDE_ID", "FLIGHT_CONTROL_DATA_ID", "ID"};
        for (String candidate : candidates) {
            for (String key : rows.get(0).keySet()) {
                if (key != null && key.equalsIgnoreCase(candidate)) {
                    return key;
                }
            }
        }
        // 兜底：任意以 _ID 结尾的字段
        for (String key : rows.get(0).keySet()) {
            if (key != null && key.toUpperCase().endsWith("_ID")) {
                return key;
            }
        }
        return "";
    }

    /** 复杂规则清洗前后按 id 求差集，得到被移除行标识 */
    private List<Object[]> diffRemovedRows(List<Map<String, Object>> input,
                                           List<Map<String, Object>> output, String idColumn) {
        List<Object[]> pairs = new ArrayList<>();
        if (input == null || input.isEmpty()) {
            return pairs;
        }
        Set<String> keptIds = new HashSet<>();
        if (output != null) {
            for (Map<String, Object> row : output) {
                Object value = rowValue(row, idColumn);
                if (value != null) {
                    keptIds.add(value.toString());
                }
            }
        }
        for (Map<String, Object> row : input) {
            Object value = rowValue(row, idColumn);
            if (value == null) {
                continue;
            }
            String id = value.toString();
            if (!keptIds.contains(id)) {
                pairs.add(new Object[]{id, null});
            }
        }
        return pairs;
    }

    private Object rowValue(Map<String, Object> row, String key) {
        Object value = row.get(key);
        if (value != null) {
            return value;
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DedupFlowExecuteComponent", memo = "执行数据去重流程", type = "data")
    @Params({
        @ParamItem(type = "String", name = "flow_id", comment = "流程Key")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "执行结果")
    })
    public Object run(Map param) {
        String flowId = param == null || param.get("flow_id") == null ? "" : param.get("flow_id").toString().trim();
        if (flowId.isEmpty()) {
            throw new RuntimeException("flow_id 不能为空");
        }
        return startExecute(flowId, DedupFlowService.FLOW_TABLE);
    }

    /**
     * 启动流程执行。
     *
     * @param flowId    流程Key
     * @param flowTable 流程定义所在表（BDST_DEDUP_FLOW 数据去重 / BDST_PROCESS_FLOW 数据加工）
     */
    public Map<String, Object> startExecute(String flowId, String flowTable) {
        Map<String, Object> flow = dedupFlowService.getFrom(flowTable, flowId);
        if (flow == null) {
            throw new RuntimeException("流程不存在：" + flowId);
        }

        JsonNode root;
        try {
            root = MAPPER.readTree(str(flow.get("flow_json")));
        } catch (Exception e) {
            throw new RuntimeException("流程定义解析失败：" + e.getMessage(), e);
        }
        JsonNode nodes = root.path("nodes");
        if (nodes == null || !nodes.isArray() || nodes.isEmpty()) {
            throw new RuntimeException("流程中没有可执行的节点");
        }

        List<JsonNode> ordered = orderedNodes(nodes, root.path("edges"));
        int cleanCount = 0;
        int ruleCount = 0;
        int serviceCount = 0;
        int llmCount = 0;
        int sqlCount = 0;
        int sqlSaveCount = 0;
        for (JsonNode node : ordered) {
            String type = node.path("type").asText();
            if ("clean".equals(type)) {
                cleanCount++;
            } else if ("rule".equals(type)) {
                ruleCount++;
            } else if ("das".equals(type)) {
                JsonNode cfg = node.path("config");
                if (cfg.path("generic").asBoolean(false)) {
                    if ("save".equals(cfg.path("operation").asText(""))) {
                        sqlSaveCount++;
                    } else {
                        serviceCount++;
                    }
                } else if (!cfg.path("host").asText("").trim().isEmpty()) {
                    serviceCount++;
                }
            } else if ("llm".equals(type)) {
                llmCount++;
            } else if ("sql_process".equals(type)) {
                sqlCount++;
            } else if ("sql_save".equals(type)) {
                sqlSaveCount++;
            }
        }

        // 执行模式校验：复杂规则可搭配服务节点（取数 / 保存），但不能与选择清洗数据、大模型混用
        boolean sqlMode = sqlCount > 0;
        boolean ruleMode = !sqlMode && ruleCount > 0;
        boolean cleanMode = !sqlMode && cleanCount > 0;
        boolean serviceLlmMode = !sqlMode && serviceCount > 0 && llmCount > 0;
        if (sqlMode) {
            if (sqlSaveCount == 0) {
                throw new RuntimeException("请在「SQL加工」节点后添加「服务」节点并配置为保存（选择数据集与元数据字段）");
            }
        } else if (ruleMode) {
            if (cleanMode || llmCount > 0) {
                throw new RuntimeException("暂不支持将「复杂规则」与「选择清洗数据」或「大模型」节点放在同一流程中");
            }
        } else if (cleanMode) {
            // 清洗数据节点优先，服务/大模型节点执行时跳过
        } else if (!serviceLlmMode) {
            throw new RuntimeException("流程中没有可执行节点：请配置「选择清洗数据」，或「服务 + 大模型」，或「复杂规则」，或「SQL加工」节点");
        }

        // 节点配置校验（同步报错，避免创建无效执行实例）
        for (JsonNode node : ordered) {
            String type = node.path("type").asText();
            JsonNode cfg = node.path("config");
            if ("clean".equals(type)) {
                if (cfg.path("dataset").asText("").isEmpty()) {
                    throw new RuntimeException("「选择清洗数据」节点未配置目标资料集");
                }
                if ("fields".equals(cfg.path("dedupStrategy").asText("exact"))
                        && !cfg.path("metadata").isArray()) {
                    throw new RuntimeException("按指定字段去重时必须选择元数据字段");
                }
            } else if ("rule".equals(type)
                    && cfg.path("ruleId").asText("").trim().isEmpty()) {
                throw new RuntimeException("「复杂规则」节点未绑定规则，请重新从构件库拖入规则");
            } else if ("sql_process".equals(type)
                    && cfg.path("sql").asText("").trim().isEmpty()) {
                throw new RuntimeException("「SQL加工」节点尚未生成 SQL，请双击节点完成配置");
            }
        }

        String flowName = str(flow.get("flow_name"));
        String runId = dedupFlowRunService.createRun(flowId, flowName, ordered);
        dedupFlowRunService.startRun(runId);
        dedupFlowRunService.executor().submit(() -> executeFlowAsync(runId, flowId, flowName, ordered, flowTable));

        Map<String, Object> result = new HashMap<>();
        result.put("run_id", runId);
        result.put("flow_id", flowId);
        result.put("msg", "流程已开始执行");
        return result;
    }

    /**
     * 异步执行流程：逐节点执行并实时更新执行实例、节点状态、行数与日志。
     */
    private void executeFlowAsync(String runId, String flowId, String flowName, List<JsonNode> ordered,
                                  String flowTable) {
        dedupFlowRunService.registerThread(runId, Thread.currentThread());
        try {
            List<Map<String, Object>> executed = new ArrayList<>();
            List<JsonNode> records = null;
            List<Map<String, Object>> ruleRows = null;
            List<Map<String, Object>> ruleInputRows = null;
            String saveTableName = null;
            int dasIndex = 0;
            int dasTotal = 0;
            int ruleTotal = 0;
            int ruleSeen = 0;
            long traceInputRows = 0;
            boolean cleanMode = false;
            boolean llmMode = false;
            boolean sqlMode = false;
            List<Map<String, Object>> sqlRows = null;
            // 规则链的源表与执行前源表快照（结果覆盖源表时用于追溯被移除行）
            String traceSourceTable = "";
            String traceSourceDs = "";
            String traceSourceSnapshot = "";
            boolean hasRuleNode = false;
            for (JsonNode node : ordered) {
                if ("rule".equals(node.path("type").asText())) {
                    hasRuleNode = true;
                    break;
                }
            }
            for (JsonNode node : ordered) {
                String type = node.path("type").asText();
                if ("clean".equals(type)) {
                    cleanMode = true;
                } else if ("llm".equals(type)) {
                    llmMode = true;
                } else if ("sql_process".equals(type)) {
                    sqlMode = true;
                } else if ("das".equals(type)
                        && (node.path("config").path("generic").asBoolean(false)
                            || !node.path("config").path("host").asText("").trim().isEmpty())) {
                    dasTotal++;
                } else if ("rule".equals(type)) {
                    ruleTotal++;
                }
            }

            for (JsonNode node : ordered) {
                String type = node.path("type").asText();
                if ("start".equals(type) || "end".equals(type)) {
                    continue;
                }
                String nodeId = node.path("id").asText();
                String nodeName = node.path("label").asText(nodeId);
                JsonNode cfg = node.path("config");

                // 未配置 URL 的普通服务节点直接跳过（通用数据接口节点除外）
                if ("das".equals(type) && !cfg.path("generic").asBoolean(false)
                        && cfg.path("host").asText("").trim().isEmpty()) {
                    dedupFlowRunService.markNodeSkipped(runId, nodeId, "服务节点未配置数据源 URL，已跳过");
                    continue;
                }
                // SQL加工模式：只执行 SQL加工 与通用数据接口（服务）节点
                if (sqlMode && !"sql_process".equals(type) && !"sql_save".equals(type)
                        && !("das".equals(type) && cfg.path("generic").asBoolean(false))) {
                    dedupFlowRunService.markNodeSkipped(runId, nodeId, "当前流程按「SQL加工」执行，本节点已跳过");
                    continue;
                }
                // 清洗数据节点优先时，服务/大模型节点跳过
                if (cleanMode && ("das".equals(type) || "llm".equals(type))) {
                    dedupFlowRunService.markNodeSkipped(runId, nodeId, "当前流程按「选择清洗数据」节点执行，本节点已跳过");
                    continue;
                }
                // 服务+大模型模式忽略选择清洗数据节点（正常不会出现）
                if (!cleanMode && "clean".equals(type)) {
                    dedupFlowRunService.markNodeSkipped(runId, nodeId, "当前流程按「服务 + 大模型」执行，本节点已跳过");
                    continue;
                }
                if (dedupFlowRunService.isCanceled(runId)) {
                    throw new RunCanceledException();
                }

                dedupFlowRunService.markNodeRunning(runId, nodeId, nodeName);
                try {
                    if ("clean".equals(type)) {
                        String datasetId = cfg.path("dataset").asText("");
                        String strategy = cfg.path("dedupStrategy").asText("exact");
                        String keep = cfg.path("keepStrategy").asText("latest");
                        List<String> metadataCodes = new ArrayList<>();
                        JsonNode metaNode = cfg.path("metadata");
                        if (metaNode.isArray()) {
                            metaNode.forEach(item -> metadataCodes.add(item.asText()));
                        }
                        dedupFlowRunService.appendNodeLog(runId, nodeId, "开始读取资料集数据并去重，策略=" + strategy);
                        Map<String, Object> res = executeClean(flowId, flowName, runId, datasetId,
                                metadataCodes, strategy, keep);
                        long input = num(res.get("input_rows"));
                        long output = num(res.get("row_count"));
                        dedupFlowRunService.markNodeSuccess(runId, nodeId, input, output,
                                Math.max(0, input - output), "写入清洗表 " + str(res.get("clean_table")));
                        dedupFlowRunService.appendNodeLog(runId, nodeId,
                                "读取 " + input + " 条，去重后 " + output + " 条，写入 " + str(res.get("clean_table")));
                        executed.add(res);
                    } else if ("das".equals(type) && cfg.path("generic").asBoolean(false)) {
                        String operation = cfg.path("operation").asText("save");
                        String datasetId = cfg.path("dataset").asText("");
                        List<String> fieldCodes = new ArrayList<>();
                        JsonNode fieldNode = cfg.path("fields");
                        if (fieldNode.isArray()) {
                            fieldNode.forEach(item -> fieldCodes.add(item.asText()));
                        }
                        dedupFlowRunService.appendNodeLog(runId, nodeId,
                                ("query".equals(operation) ? "通用数据查询，数据集 " : "通用数据保存，数据集 ")
                                        + datasetId);
                        if ("query".equals(operation)) {
                            Map<String, Object> queryResult = processSqlService.queryByDataset(
                                    datasetId, fieldCodes, null, null);
                            @SuppressWarnings("unchecked")
                            List<Map<String, Object>> fetched =
                                    (List<Map<String, Object>>) queryResult.get("rows");
                            sqlRows = fetched;
                            int count = fetched == null ? 0 : fetched.size();
                            records = new ArrayList<>();
                            if (fetched != null) {
                                for (Map<String, Object> row : fetched) {
                                    records.add(MAPPER.valueToTree(row));
                                }
                            }
                            if (traceInputRows == 0) {
                                traceInputRows = count;
                            }
                            // 规则链会覆盖写入源表，取数后先为源表创建快照，供效果追踪还原被移除行
                            if (hasRuleNode && traceSourceTable.isEmpty()) {
                                traceSourceTable = str(queryResult.get("table"));
                                traceSourceDs = str(queryResult.get("ds"));
                                if (!traceSourceTable.isEmpty()) {
                                    traceSourceSnapshot = dedupTraceService.createSourceSnapshot(
                                            traceSourceDs.isEmpty() ? "hkbdstods" : traceSourceDs,
                                            "dm8", traceSourceTable, runId);
                                }
                            }
                            dedupFlowRunService.markNodeSuccess(runId, nodeId, 0, count, 0,
                                    "通用接口查询 " + count + " 条");
                            dedupFlowRunService.appendNodeLog(runId, nodeId, "查询结果 " + count + " 条");
                        } else {
                            List<Map<String, Object>> saveRows;
                            if (records != null && !records.isEmpty()) {
                                saveRows = new ArrayList<>();
                                for (JsonNode item : records) {
                                    @SuppressWarnings("unchecked")
                                    Map<String, Object> map = MAPPER.convertValue(item, Map.class);
                                    saveRows.add(map);
                                }
                            } else if (sqlRows != null) {
                                saveRows = sqlRows;
                            } else {
                                throw new RuntimeException("保存节点前没有可保存的查询结果");
                            }
                            boolean overwrite = cfg.path("overwrite").asBoolean(true);
                            Map<String, Object> res = processSqlService.saveByDataset(
                                    datasetId, fieldCodes, saveRows, overwrite);
                            executed.add(res);
                            long savedRows = num(res.get("row_count"));
                            dedupFlowRunService.markNodeSuccess(runId, nodeId, saveRows.size(), savedRows, 0,
                                    "通用接口写入 " + str(res.get("clean_table")) + " " + savedRows + " 行");
                            dedupFlowRunService.appendNodeLog(runId, nodeId,
                                    "保存完成，写入 " + str(res.get("clean_table")) + " " + savedRows + " 行");
                        }
                    } else if ("das".equals(type)) {
                        if (dasIndex == 0) {
                            dedupFlowRunService.appendNodeLog(runId, nodeId, "请求服务："
                                    + text(cfg, "method", "GET") + " " + text(cfg, "host", ""));
                            List<JsonNode> fetched = callService(cfg);
                            if (fetched.isEmpty()) {
                                throw new RuntimeException("服务接口未返回数据，无法继续清洗");
                            }
                            records = fetched;
                            if (traceInputRows == 0) {
                                traceInputRows = fetched.size();
                            }
                            dedupFlowRunService.markNodeSuccess(runId, nodeId,
                                    fetched.size(), fetched.size(), 0, "服务返回 " + fetched.size() + " 条");
                            dedupFlowRunService.appendNodeLog(runId, nodeId, "服务返回 " + fetched.size() + " 条");
                        } else {
                            // 规则链之后的保存节点：优先保存规则链处理结果，其次才是服务节点原始数据
                            List<JsonNode> saveRows = null;
                            if (ruleRows != null) {
                                saveRows = new ArrayList<>();
                                for (Map<String, Object> row : ruleRows) {
                                    saveRows.add(MAPPER.valueToTree(row));
                                }
                            } else {
                                saveRows = records;
                            }
                            if (saveRows == null) {
                                throw new RuntimeException("保存节点前没有可保存的数据");
                            }
                            String tableName = saveTableName != null ? saveTableName
                                    : ruleTotal > 0 ? "FLIGHT_CONTROL_DATA_CLEAN_" + flowSuffix(flowId)
                                    : "LLM_CLEAN_" + flowSuffix(flowId);
                            dedupFlowRunService.appendNodeLog(runId, nodeId, "调用保存服务："
                                    + text(cfg, "host", "") + "，待保存 " + saveRows.size() + " 条");
                            Map<String, Object> res = callSaveService(cfg, tableName, saveRows);
                            long rows = num(res.get("row_count"));
                            dedupFlowRunService.markNodeSuccess(runId, nodeId, saveRows.size(), rows, 0,
                                    "保存服务写入 " + str(res.get("clean_table")) + " " + rows + " 行");
                            dedupFlowRunService.appendNodeLog(runId, nodeId,
                                    "保存完成，写入 " + str(res.get("clean_table")) + " " + rows + " 行");
                            executed.add(res);
                        }
                        dasIndex++;
                    } else if ("llm".equals(type)) {
                        if (records == null) {
                            throw new RuntimeException("大模型节点前没有取数服务节点");
                        }
                        int input = records.size();
                        if (traceInputRows == 0) {
                            traceInputRows = input;
                        }
                        dedupFlowRunService.appendNodeLog(runId, nodeId,
                                "调用大模型 model=" + text(cfg, "model", DEFAULT_LLM_MODEL) + "，输入 " + input + " 条");
                        List<JsonNode> cleaned = callLlm(cfg, records);
                        records = cleaned;
                        saveTableName = resolveCleanTableName(cfg, flowId);
                        int output = cleaned.size();
                        if (dasTotal < 2) {
                            Map<String, Object> res = dedupJsonTableService.writeRecords(saveTableName, cleaned);
                            executed.add(res);
                            dedupFlowRunService.markNodeSuccess(runId, nodeId, input, output,
                                    Math.max(0, input - output), "清洗完成，写入 " + saveTableName);
                            dedupFlowRunService.appendNodeLog(runId, nodeId,
                                    "大模型返回 " + output + " 条，已写入 " + saveTableName);
                        } else {
                            dedupFlowRunService.markNodeSuccess(runId, nodeId, input, output,
                                    Math.max(0, input - output), "清洗完成，输出 " + output + " 条，等待保存");
                            dedupFlowRunService.appendNodeLog(runId, nodeId, "大模型返回 " + output + " 条");
                        }
                    } else if ("rule".equals(type)) {
                        ruleSeen++;
                        String ruleId = cfg.path("ruleId").asText("").trim();
                        if (ruleRows == null) {
                            // 优先使用「服务」节点取回的数据；没有服务节点时回退读取 flight_control_data
                            if (records != null && !records.isEmpty()) {
                                ruleRows = new ArrayList<>();
                                for (JsonNode item : records) {
                                    @SuppressWarnings("unchecked")
                                    Map<String, Object> map = MAPPER.convertValue(item, Map.class);
                                    ruleRows.add(map);
                                }
                                dedupFlowRunService.appendNodeLog(runId, nodeId,
                                        "使用服务节点返回的 " + ruleRows.size() + " 条数据");
                            } else {
                                dedupFlowRunService.appendNodeLog(runId, nodeId, "开始读取 flight_control_data 数据");
                                ruleRows = complexRuleService.readFlightControlData();
                                if (traceSourceTable.isEmpty()) {
                                    traceSourceTable = "FLIGHT_CONTROL_DATA";
                                    traceSourceDs = "hkbdstods";
                                }
                                dedupFlowRunService.appendNodeLog(runId, nodeId, "读取到 " + ruleRows.size() + " 条");
                            }
                            if (ruleInputRows == null) {
                                ruleInputRows = ruleRows;
                            }
                        }
                        int input = ruleRows.size();
                        dedupFlowRunService.appendNodeLog(runId, nodeId, "调用复杂规则 jar："
                                + cfg.path("ruleName").asText(nodeName) + " v" + cfg.path("version").asText(""));
                        // 规则参数（画布节点上配置：相似度阈值 / 日期格式 / 检测字段等）
                        Map<String, Object> ruleParams = new LinkedHashMap<>();
                        JsonNode paramsNode = cfg.path("params");
                        if (paramsNode.isObject()) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> converted = MAPPER.convertValue(paramsNode, Map.class);
                            ruleParams.putAll(converted);
                        }
                        if (!ruleParams.isEmpty()) {
                            dedupFlowRunService.appendNodeLog(runId, nodeId,
                                    "规则参数：" + MAPPER.writeValueAsString(ruleParams));
                        }
                        ruleRows = complexRuleService.execute(ruleId, ruleRows, ruleParams);
                        int output = ruleRows == null ? 0 : ruleRows.size();
                        // 最后一个规则节点输出即为流程最终数据，覆盖结果集供后续保存节点使用
                        records = new ArrayList<>();
                        if (ruleRows != null) {
                            for (Map<String, Object> row : ruleRows) {
                                records.add(MAPPER.valueToTree(row));
                            }
                        }
                        if (ruleSeen >= ruleTotal) {
                            if (output == 0) {
                                throw new RuntimeException("复杂规则清洗后没有数据");
                            }
                            String cleanTable = "FLIGHT_CONTROL_DATA_CLEAN_" + flowSuffix(flowId);
                            Map<String, Object> res = complexRuleService.writeCleanTable(cleanTable, ruleRows);
                            executed.add(res);
                            dedupFlowRunService.markNodeSuccess(runId, nodeId, input, output,
                                    Math.max(0, input - output), "清洗完成，写入 " + cleanTable);
                            dedupFlowRunService.appendNodeLog(runId, nodeId,
                                    "清洗后 " + output + " 条，写入 " + cleanTable);
                        } else {
                            dedupFlowRunService.markNodeSuccess(runId, nodeId, input, output,
                                    Math.max(0, input - output), "清洗完成，输出 " + output + " 条");
                            dedupFlowRunService.appendNodeLog(runId, nodeId, "清洗后 " + output + " 条");
                        }
                    } else if ("sql_process".equals(type)) {
                        String datasource = cfg.path("datasource").asText("");
                        String sql = cfg.path("sql").asText("");
                        dedupFlowRunService.appendNodeLog(runId, nodeId,
                                "执行查询 SQL（数据源 " + datasource + "）");
                        sqlRows = processSqlService.runQuery(datasource, sql);
                        dedupFlowRunService.markNodeSuccess(runId, nodeId, 0, sqlRows.size(), 0,
                                "查询结果 " + sqlRows.size() + " 条，等待保存");
                        dedupFlowRunService.appendNodeLog(runId, nodeId, "查询结果 " + sqlRows.size() + " 条");
                    } else if ("sql_save".equals(type)) {
                        if (sqlRows == null) {
                            throw new RuntimeException("「保存宽表」节点前没有 SQL加工 查询结果");
                        }
                        String targetTable = cfg.path("targetTable").asText("");
                        if (targetTable.isEmpty()) {
                            targetTable = com.sunsheen.hearken.hkbdst.dedup.service.ProcessSqlService.DEFAULT_TARGET_TABLE;
                        }
                        String saveDatasource = "";
                        for (JsonNode prev : ordered) {
                            if ("sql_process".equals(prev.path("type").asText())) {
                                saveDatasource = prev.path("config").path("datasource").asText("");
                                break;
                            }
                        }
                        dedupFlowRunService.appendNodeLog(runId, nodeId,
                                "保存查询结果到宽表 " + targetTable);
                        Map<String, Object> res = processSqlService.saveRecords(saveDatasource, targetTable, sqlRows);
                        executed.add(res);
                        long savedRows = num(res.get("row_count"));
                        dedupFlowRunService.markNodeSuccess(runId, nodeId, sqlRows.size(), savedRows, 0,
                                "写入 " + targetTable + " " + savedRows + " 行");
                        dedupFlowRunService.appendNodeLog(runId, nodeId,
                                "保存完成，写入 " + targetTable + " " + savedRows + " 行");
                    }
                } catch (RuntimeException e) {
                    if (dedupFlowRunService.isCanceled(runId)) {
                        dedupFlowRunService.appendNodeLog(runId, nodeId, "用户取消执行");
                        dedupFlowRunService.markNodeSkipped(runId, nodeId, "用户取消执行");
                        throw new RunCanceledException();
                    }
                    dedupFlowRunService.appendNodeLog(runId, nodeId, "执行失败：" + e.getMessage());
                    dedupFlowRunService.markNodeFailed(runId, nodeId, e.getMessage());
                    throw e;
                }
            }

            if (executed.isEmpty()) {
                // SQL加工流程未配置保存服务节点：仅查询时也视为执行成功
                if (sqlMode && sqlRows != null) {
                    dedupFlowService.markExecutedIn(flowTable, flowId, "", sqlRows.size());
                    dedupFlowRunService.finishRun(runId, DedupFlowRunService.RUN_SUCCESS, "",
                            (long) sqlRows.size(), null);
                    return;
                }
                throw new RuntimeException("流程中没有可执行节点");
            }
            if (dedupFlowRunService.isCanceled(runId)) {
                dedupFlowRunService.finishRunCanceled(runId);
                return;
            }
            Map<String, Object> last = executed.get(executed.size() - 1);
            String cleanTable = str(last.get("clean_table"));
            long rowCount = num(last.get("row_count"));
            // 复杂规则 / 大模型模式：记录本次执行追踪（快照 + 行数 + 可选的被移除行标识）
            // 按规则去重模式已在 executeClean 内记录，此处不重复
            if (!cleanMode && !sqlMode) {
                long inputRows = ruleTotal > 0 && ruleInputRows != null ? ruleInputRows.size() : traceInputRows;
                recordBasicTrace(runId, flowId, flowName, ruleTotal > 0, ruleInputRows, ruleRows,
                        cleanTable, inputRows, rowCount, traceSourceTable, traceSourceDs, traceSourceSnapshot);
            }
            dedupFlowService.markExecutedIn(flowTable, flowId, cleanTable, rowCount);
            dedupFlowRunService.finishRun(runId, DedupFlowRunService.RUN_SUCCESS, cleanTable, rowCount, null);
            log.info("流程执行成功 flowId={}, runId={}, cleanTable={}, rowCount={}",
                    flowId, runId, cleanTable, rowCount);
        } catch (RunCanceledException e) {
            log.info("流程执行已取消 flowId={}, runId={}", flowId, runId);
            dedupFlowRunService.finishRunCanceled(runId);
        } catch (Exception e) {
            if (dedupFlowRunService.isCanceled(runId)) {
                log.info("流程执行已取消 flowId={}, runId={}", flowId, runId);
                dedupFlowRunService.finishRunCanceled(runId);
            } else {
                log.error("流程执行失败 flowId={}, runId={}：{}", flowId, runId, e.getMessage(), e);
                dedupFlowRunService.finishRun(runId, DedupFlowRunService.RUN_FAILED, null, null, e.getMessage());
            }
        } finally {
            dedupFlowRunService.unregisterThread(runId);
        }
    }

    /** 用户取消执行的内部信号 */
    private static class RunCanceledException extends RuntimeException {
        RunCanceledException() {
            super("用户取消执行");
        }
    }

    // ==================== 服务 + 大模型流程 ====================

    private static final String DEFAULT_LLM_API_URL = "https://api.deepseek.com/chat/completions";
    private static final String DEFAULT_LLM_API_KEY =
            "sk-04527042cfa64bb280c0245faa2c86cb";
    private static final String DEFAULT_LLM_MODEL = "deepseek-flash";
    /** 大模型清洗结果表前缀：每个流程（规则）一张独立表，便于按规则追踪清洗效果 */
    private static final String LLM_CLEAN_TABLE_PREFIX = "LLM_CLEAN_";

    /** 清洗结果表名：默认 LLM_CLEAN_{流程KEY}（每个规则一张表），支持大模型配置 targetTable 覆盖 */
    private String resolveCleanTableName(JsonNode llmCfg, String flowId) {
        String table = text(llmCfg, "targetTable", "");
        if (table.isEmpty()) {
            table = LLM_CLEAN_TABLE_PREFIX + flowSuffix(flowId);
        }
        return table.toUpperCase();
    }

    /** 流程 KEY 转表名后缀：仅保留字母数字下划线并转大写，空时用时间戳兜底 */
    private String flowSuffix(String flowId) {
        String suffix = flowId == null ? "" : flowId.replaceAll("[^A-Za-z0-9_]", "_").toUpperCase();
        if (suffix.isEmpty()) {
            suffix = new java.text.SimpleDateFormat("yyyyMMddHHmmss").format(new java.util.Date());
        }
        return suffix;
    }

    /** 调用保存服务 URL，把大模型清洗后的数据作为 JSON 请求体提交 */
    private Map<String, Object> callSaveService(JsonNode cfg, String tableName, List<JsonNode> cleaned) {
        String protocol = text(cfg, "protocol", "http://");
        String host = text(cfg, "host", "");
        if (host.isEmpty()) {
            throw new RuntimeException("保存节点未配置服务 URL");
        }
        String method = text(cfg, "method", "POST").toUpperCase();
        if ("GET".equals(method)) {
            method = "POST";
        }
        String url = host.startsWith("http://") || host.startsWith("https://") ? host : protocol + host;
        url = normalizeSelfUrl(url);
        try {
            ObjectNode payload = MAPPER.createObjectNode();
            payload.put("table_name", tableName);
            payload.set("rows", MAPPER.valueToTree(cleaned));

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(20)).build();
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(180))
                    .header("Content-Type", "application/json;charset=UTF-8")
                    .method(method, HttpRequest.BodyPublishers.ofString(
                            MAPPER.writeValueAsString(payload), StandardCharsets.UTF_8));
            pairsMap(cfg.path("headers")).forEach(builder::header);
            log.info("调用保存服务：{} {}，待保存 {} 条", method, url, cleaned.size());
            HttpResponse<String> response = client.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RuntimeException("保存服务返回状态 " + response.statusCode()
                        + "：" + snippet(response.body()));
            }
            JsonNode root = MAPPER.readTree(response.body());
            JsonNode data = root.has("data") && root.get("data").isObject() ? root.get("data") : root;
            String cleanTable = data.path("clean_table").asText("");
            if (cleanTable.isEmpty()) {
                cleanTable = data.path("table_name").asText(tableName);
            }
            long rowCount = data.path("row_count").asLong(cleaned.size());
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("clean_table", cleanTable);
            result.put("row_count", rowCount);
            result.put("msg", "清洗结果已通过保存服务写入 " + cleanTable + "，共 " + rowCount + " 行");
            return result;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("调用保存服务失败：" + e.getMessage(), e);
        }
    }

    /** 服务节点由后端发起调用：URL 指向本机公网地址时改用回环地址，避免服务器无法回连自身公网 IP */
    private String normalizeSelfUrl(String url) {
        if (url == null || url.isEmpty()) {
            return url;
        }
        return url.replace("47.108.116.189", "127.0.0.1");
    }

    /** 调用服务节点配置的 URL 获取数据 */
    private List<JsonNode> callService(JsonNode cfg) {
        String protocol = text(cfg, "protocol", "http://");
        String host = text(cfg, "host", "");
        if (host.isEmpty()) {
            throw new RuntimeException("「服务」节点未配置数据源 URL");
        }
        String method = text(cfg, "method", "GET").toUpperCase();
        String url = host.startsWith("http://") || host.startsWith("https://") ? host : protocol + host;
        url = normalizeSelfUrl(url);
        List<Map<String, String>> params = pairs(cfg.path("params"));
        Map<String, String> headers = pairsMap(cfg.path("headers"));
        String getOption = text(cfg, "getOption", "");
        String jsonOption = text(cfg, "jsonOption", "");
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(20)).build();
            HttpRequest.Builder builder;
            if ("GET".equals(method)) {
                StringBuilder sb = new StringBuilder(url);
                List<String> query = new ArrayList<>();
                for (Map<String, String> pair : params) {
                    if (!pair.get("key").isEmpty()) {
                        query.add(encode(pair.get("key")) + "=" + encode(pair.get("value")));
                    }
                }
                if (!getOption.trim().isEmpty()) {
                    query.add(getOption.trim());
                }
                if (!query.isEmpty()) {
                    sb.append(url.contains("?") ? "&" : "?").append(String.join("&", query));
                }
                builder = HttpRequest.newBuilder(URI.create(sb.toString())).GET();
            } else {
                String body;
                if (!jsonOption.trim().isEmpty()) {
                    body = jsonOption.trim();
                } else {
                    Map<String, String> bodyMap = new LinkedHashMap<>();
                    for (Map<String, String> pair : params) {
                        if (!pair.get("key").isEmpty()) {
                            bodyMap.put(pair.get("key"), pair.get("value"));
                        }
                    }
                    body = MAPPER.writeValueAsString(bodyMap);
                }
                builder = HttpRequest.newBuilder(URI.create(url))
                        .method(method, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
                builder.header("Content-Type", "application/json;charset=UTF-8");
            }
            headers.forEach(builder::header);
            builder.timeout(Duration.ofSeconds(60));
            log.info("调用服务接口：{} {}", method, url);
            HttpResponse<String> response = client.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RuntimeException("服务接口返回状态 " + response.statusCode()
                        + "：" + snippet(response.body()));
            }
            // 单次返回行数限制：默认 300；FlightControlDataQuery 接口要求查询全部数据
            int maxRows = 300;
            String maxRowsCfg = text(cfg, "maxRows", "");
            if (!maxRowsCfg.isEmpty()) {
                try {
                    maxRows = Integer.parseInt(maxRowsCfg.trim());
                } catch (Exception ignore) {
                    // 配置非法时使用默认值
                }
            } else if (host.contains("FlightControlDataQuery")) {
                maxRows = Integer.MAX_VALUE;
            }
            return parseRecords(response.body(), maxRows);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("调用服务接口失败：" + e.getMessage(), e);
        }
    }

    /** 解析服务返回的 JSON，兼容数组或 data/rows/result 包装（maxRows 为最大返回行数） */
    private List<JsonNode> parseRecords(String body, int maxRows) {
        if (body == null || body.trim().isEmpty()) {
            throw new RuntimeException("服务接口返回内容为空");
        }
        try {
            JsonNode root = MAPPER.readTree(body);
            JsonNode array = null;
            if (root.isArray()) {
                array = root;
            } else {
                for (String key : new String[]{"data", "rows", "result", "records", "list"}) {
                    JsonNode value = root.get(key);
                    if (value == null) {
                        continue;
                    }
                    if (value.isArray()) {
                        array = value;
                        break;
                    }
                    if (value.isObject()) {
                        JsonNode inner = value.get("rows");
                        if (inner == null || !inner.isArray()) {
                            inner = value.get("data");
                        }
                        if (inner != null && inner.isArray()) {
                            array = inner;
                            break;
                        }
                    }
                }
            }
            if (array == null) {
                // 平台接口失败时返回 {code:0, msg:...}，不能当作一条数据继续处理
                int code = root.path("code").asInt(1);
                String msg = root.path("msg").asText("");
                boolean success = root.path("success").asBoolean(true);
                if ((code == 0 || !success) && !msg.isEmpty()) {
                    throw new RuntimeException("服务接口返回失败：" + snippet(msg));
                }
                array = MAPPER.createArrayNode().add(root);
            }
            List<JsonNode> list = new ArrayList<>();
            array.forEach(list::add);
            if (maxRows > 0 && list.size() > maxRows) {
                list = new ArrayList<>(list.subList(0, maxRows));
            }
            return list;
        } catch (Exception e) {
            throw new RuntimeException("服务接口返回的不是有效JSON：" + snippet(body), e);
        }
    }

    /** 调用大模型接口，按提示词处理数据 */
    private List<JsonNode> callLlm(JsonNode cfg, List<JsonNode> records) {
        String apiUrl = text(cfg, "apiUrl", DEFAULT_LLM_API_URL);
        String apiKey = text(cfg, "apiKey", DEFAULT_LLM_API_KEY);
        String model = text(cfg, "model", DEFAULT_LLM_MODEL);
        String systemPrompt = text(cfg, "systemPrompt", "");
        String userPrompt = text(cfg, "userPrompt", "");
        try {
            ObjectNode payload = MAPPER.createObjectNode();
            payload.put("model", model);
            // DeepSeek 接口参数：关闭思考模式、低推理强度、非流式
            payload.putObject("thinking").put("type", text(cfg, "thinking", "disabled"));
            payload.put("reasoning_effort", text(cfg, "reasoningEffort", "low"));
            payload.put("stream", false);
            ArrayNode messages = payload.putArray("messages");
            if (!systemPrompt.trim().isEmpty()) {
                ObjectNode sys = messages.addObject();
                sys.put("role", "system");
                sys.put("content", systemPrompt.trim());
            }
            StringBuilder content = new StringBuilder();
            if (!userPrompt.trim().isEmpty()) {
                content.append(userPrompt.trim()).append("\n\n");
            }
            content.append("待处理数据（JSON数组）：\n")
                    .append(MAPPER.writeValueAsString(records))
                    .append("\n\n请按上述要求处理数据，只输出处理后的JSON数组，不要输出解释或Markdown代码块。");
            ObjectNode user = messages.addObject();
            user.put("role", "user");
            user.put("content", content.toString());

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(20)).build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(apiUrl))
                    .timeout(Duration.ofSeconds(300))
                    .header("Content-Type", "application/json;charset=UTF-8")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(
                            MAPPER.writeValueAsString(payload), StandardCharsets.UTF_8))
                    .build();
            log.info("调用大模型接口：{}，model={}，输入 {} 条", apiUrl, model, records.size());
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RuntimeException("大模型接口返回状态 " + response.statusCode()
                        + "：" + snippet(response.body()));
            }
            JsonNode root = MAPPER.readTree(response.body());
            String reply = root.path("choices").path(0).path("message").path("content").asText("");
            if (reply.trim().isEmpty()) {
                throw new RuntimeException("大模型未返回内容：" + snippet(response.body()));
            }
            return parseLlmJson(reply);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("调用大模型失败：" + e.getMessage(), e);
        }
    }

    /** 解析大模型回复中的 JSON 数组 */
    private List<JsonNode> parseLlmJson(String reply) {
        String text = reply.trim();
        if (text.startsWith("```")) {
            int firstLine = text.indexOf('\n');
            if (firstLine > 0) {
                text = text.substring(firstLine + 1);
            }
            if (text.endsWith("```")) {
                text = text.substring(0, text.length() - 3);
            }
            text = text.trim();
        }
        int start = text.indexOf('[');
        int end = text.lastIndexOf(']');
        if (start >= 0 && end > start) {
            text = text.substring(start, end + 1);
        }
        try {
            JsonNode array = MAPPER.readTree(text);
            if (!array.isArray()) {
                throw new RuntimeException("大模型返回的不是JSON数组：" + snippet(reply));
            }
            List<JsonNode> list = new ArrayList<>();
            array.forEach(list::add);
            return list;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("大模型返回内容解析失败：" + snippet(reply), e);
        }
    }

    /**
     * 按连线顺序排列节点（无连线时按节点数组顺序）。
     */
    private List<JsonNode> orderedNodes(JsonNode nodes, JsonNode edges) {
        Map<String, JsonNode> byId = new LinkedHashMap<>();
        for (JsonNode node : nodes) {
            String id = node.path("id").asText();
            if (!id.isEmpty()) {
                byId.put(id, node);
            }
        }
        Map<String, String> next = new LinkedHashMap<>();
        if (edges != null && edges.isArray()) {
            for (JsonNode edge : edges) {
                String source = edge.path("source").asText();
                String target = edge.path("target").asText();
                if (!source.isEmpty() && !target.isEmpty()) {
                    next.put(source, target);
                }
            }
        }
        Set<String> visited = new LinkedHashSet<>();
        List<JsonNode> ordered = new ArrayList<>();
        Set<String> targets = new java.util.HashSet<>(next.values());
        for (JsonNode node : nodes) {
            String id = node.path("id").asText();
            if (id.isEmpty() || !targets.contains(id)) {
                walkNode(node, byId, next, visited, ordered);
            }
        }
        for (JsonNode node : nodes) {
            walkNode(node, byId, next, visited, ordered);
        }
        return ordered;
    }

    private void walkNode(JsonNode node, Map<String, JsonNode> byId, Map<String, String> next,
                          Set<String> visited, List<JsonNode> ordered) {
        String id = node.path("id").asText();
        if (id.isEmpty()) {
            ordered.add(node);
            return;
        }
        if (visited.contains(id)) {
            return;
        }
        visited.add(id);
        ordered.add(node);
        String nextId = next.get(id);
        while (nextId != null && !nextId.isEmpty() && !visited.contains(nextId)) {
            JsonNode nextNode = byId.get(nextId);
            if (nextNode == null) {
                break;
            }
            visited.add(nextId);
            ordered.add(nextNode);
            nextId = next.get(nextId);
        }
    }

    private List<Map<String, String>> pairs(JsonNode arrayNode) {
        List<Map<String, String>> list = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode item : arrayNode) {
                Map<String, String> pair = new LinkedHashMap<>();
                pair.put("key", item.path("key").asText(""));
                pair.put("value", item.path("value").asText(""));
                list.add(pair);
            }
        }
        return list;
    }

    private Map<String, String> pairsMap(JsonNode arrayNode) {
        Map<String, String> map = new LinkedHashMap<>();
        for (Map<String, String> pair : pairs(arrayNode)) {
            if (!pair.get("key").isEmpty()) {
                map.put(pair.get("key"), pair.get("value"));
            }
        }
        return map;
    }

    private String text(JsonNode node, String key, String defaultValue) {
        if (node == null) {
            return defaultValue;
        }
        JsonNode value = node.get(key);
        if (value == null || value.isNull()) {
            return defaultValue;
        }
        String text = value.asText("");
        return text.isEmpty() ? defaultValue : text;
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String snippet(String value) {
        if (value == null) {
            return "";
        }
        return value.length() > 300 ? value.substring(0, 300) + "..." : value;
    }

    // ==================== 单节点去重 ====================

    private Map<String, Object> executeClean(String flowId, String flowName, String runId, String datasetId,
                                             List<String> metadataCodes,
                                             String strategy, String keepStrategy) {
        Map<String, Object> rescatalog = getRescatalog(datasetId);
        if (rescatalog == null) {
            throw new RuntimeException("未找到目标资料集：" + datasetId);
        }
        String tableCode = getStr(rescatalog, "table_code");
        String targetConnectId = getStr(rescatalog, "target_connect_id");
        if (tableCode.isEmpty()) {
            throw new RuntimeException("资料集未配置表编码，无法执行：" + datasetId);
        }
        if (targetConnectId.isEmpty()) {
            throw new RuntimeException("资料集未发布/未配置目标库，无法执行：" + tableCode);
        }

        Map<String, Object> connect = getConnect(targetConnectId);
        String dbType = getStr(connect, "database_type").toLowerCase();
        String dbSchema = getStr(connect, "db_schema");
        DataSource ds = resolveDataSource(dbSchema, dbType);

        // 以目标库实际表结构为准（表名大小写、物理列名可能与元数据不一致）
        TableMeta tableMeta = resolveTableMeta(ds, tableCode);
        if (tableMeta == null) {
            throw new RuntimeException("目标库中不存在表：" + tableCode);
        }

        List<Map<String, Object>> fields = getMetadataFields(datasetId);
        if (fields == null || fields.isEmpty()) {
            throw new RuntimeException("资料集没有元数据字段，无法执行去重：" + tableCode);
        }

        List<String> allColumns = new ArrayList<>();
        Map<String, String> columnByCode = new LinkedHashMap<>();
        Map<String, String> typeByColumn = new HashMap<>();
        for (Map<String, Object> field : fields) {
            String col = getStr(field, "name_item");
            if (col.isEmpty()) {
                col = getStr(field, "metadata_code");
            }
            if (col.isEmpty()) {
                continue;
            }
            String actual = tableMeta.columnByUpper.get(col.toUpperCase());
            if (actual == null) {
                String code = getStr(field, "metadata_code");
                if (!code.isEmpty()) {
                    actual = tableMeta.columnByUpper.get(code.toUpperCase());
                }
            }
            if (actual == null) {
                // 元数据字段在物理表中不存在，跳过
                continue;
            }
            allColumns.add(actual);
            typeByColumn.put(actual, tableMeta.typeByUpper.getOrDefault(actual.toUpperCase(), ""));
            String code = getStr(field, "metadata_code");
            if (!code.isEmpty()) {
                columnByCode.put(code, actual);
            }
        }
        if (allColumns.isEmpty()) {
            throw new RuntimeException("资料集没有有效物理字段，无法执行去重：" + tableCode);
        }

        String idColumn = findIdColumn(allColumns);
        List<String> partitionColumns;
        if ("fields".equals(strategy)) {
            Set<String> cols = new LinkedHashSet<>();
            for (String code : metadataCodes) {
                String col = columnByCode.get(code);
                if (col == null) {
                    for (String candidate : allColumns) {
                        if (candidate.equalsIgnoreCase(code)) {
                            col = candidate;
                            break;
                        }
                    }
                }
                if (col == null) {
                    throw new RuntimeException("去重字段不存在于资料集中：" + code);
                }
                cols.add(col);
            }
            partitionColumns = new ArrayList<>(cols);
        } else {
            partitionColumns = new ArrayList<>();
            for (String col : allColumns) {
                if (col.equalsIgnoreCase(idColumn) || isLobColumn(typeByColumn.get(col))) {
                    continue;
                }
                partitionColumns.add(col);
            }
        }
        if (partitionColumns.isEmpty()) {
            throw new RuntimeException("没有可用于去重的字段（可能仅剩主键或大字段）");
        }

        String cleanTable = buildCleanTableName(tableMeta.tableName, flowId);
        String orderColumn = idColumn != null ? idColumn : allColumns.get(0);
        String orderDir = "earliest".equals(keepStrategy) ? "ASC" : "DESC";
        String sql = buildDedupSql(tableMeta.tableName, cleanTable, allColumns, partitionColumns,
                orderColumn, orderDir, dbType);

        JdbcTemplate jt = new JdbcTemplate(ds);
        // 记录源表行数，供执行进度展示
        Long inputRows;
        try {
            inputRows = jt.queryForObject("SELECT COUNT(*) FROM " + quote(tableMeta.tableName, dbType), Long.class);
        } catch (Exception e) {
            inputRows = 0L;
        }
        try {
            jt.execute("DROP TABLE " + quote(cleanTable, dbType));
        } catch (Exception ignore) {
            // 清洗表不存在时忽略
        }
        log.info("执行去重SQL: {}", sql);
        try {
            jt.execute(sql);
        } catch (Exception e) {
            throw new RuntimeException("去重执行失败：" + e.getMessage(), e);
        }
        Long rowCount;
        try {
            rowCount = jt.queryForObject("SELECT COUNT(*) FROM " + quote(cleanTable, dbType), Long.class);
        } catch (Exception e) {
            rowCount = 0L;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dataset_id", datasetId);
        result.put("table_code", tableCode);
        result.put("clean_table", cleanTable);
        result.put("row_count", rowCount == null ? 0L : rowCount);
        result.put("input_rows", inputRows == null ? 0L : inputRows);
        result.put("removed_rows", Math.max(0, (inputRows == null ? 0L : inputRows)
                - (rowCount == null ? 0L : rowCount)));
        // 记录清洗追踪：结果快照 + 被移除行明细 + 本次输入/输出汇总（失败不影响主流程）
        try {
            String dsName = resolveDataSourceName(dbSchema, dbType);
            result.put("ds_name", dsName);
            dedupTraceService.recordDedupTrace(runId, flowId, flowName, tableMeta.tableName,
                    cleanTable, dsName, dbType, idColumn == null ? "" : idColumn,
                    strategy, String.join(",", metadataCodes), keepStrategy,
                    inputRows == null ? 0L : inputRows, rowCount == null ? 0L : rowCount,
                    partitionColumns, orderDir);
        } catch (Exception te) {
            log.warn("记录清洗追踪失败 runId={}：{}", runId, te.getMessage());
        }
        return result;
    }

    /**
     * 去重 SQL：按分组字段分区，按保留策略取每组一条，结果写入清洗表。
     */
    private String buildDedupSql(String sourceTable, String cleanTable, List<String> allColumns,
                                 List<String> partitionColumns, String orderColumn, String orderDir,
                                 String dbType) {
        List<String> selectCols = new ArrayList<>();
        for (String col : allColumns) {
            selectCols.add("x." + quote(col, dbType));
        }
        List<String> partitionCols = new ArrayList<>();
        for (String col : partitionColumns) {
            partitionCols.add("t." + quote(col, dbType));
        }
        return "CREATE TABLE " + quote(cleanTable, dbType) + " AS SELECT "
                + String.join(", ", selectCols)
                + " FROM (SELECT t.*, ROW_NUMBER() OVER (PARTITION BY "
                + String.join(", ", partitionCols)
                + " ORDER BY t." + quote(orderColumn, dbType) + " " + orderDir
                + ") AS RN FROM " + quote(sourceTable, dbType) + " t) x WHERE x.RN = 1";
    }

    private String buildCleanTableName(String tableName, String flowId) {
        // 每个流程（规则）一张清洗表，避免不同规则的结果互相覆盖
        // 与源表保持大小写风格：源表为全大写（未加引号创建）时清洗表也用大写
        String marker = tableName.equals(tableName.toUpperCase()) ? "_DEDUP_" : "_dedup_";
        String suffix = flowSuffix(flowId);
        String name = tableName + marker + suffix;
        if (name.length() > 100) {
            int keep = Math.max(1, 100 - marker.length() - suffix.length());
            name = tableName.substring(0, Math.min(keep, tableName.length())) + marker + suffix;
        }
        return name;
    }

    /**
     * 读取目标库实际表名与列名（修正元数据中表名/列名大小写与物理存储不一致的问题）。
     */
    private TableMeta resolveTableMeta(DataSource ds, String tableCode) {
        try (Connection conn = ds.getConnection()) {
            DatabaseMetaData md = conn.getMetaData();
            String currentSchema = null;
            try {
                currentSchema = conn.getSchema();
            } catch (Exception ignore) {
                // 部分驱动不支持 getSchema
            }
            String actualTable = null;
            try (ResultSet rs = md.getTables(null, null, null, new String[]{"TABLE"})) {
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    if (tableName == null || !tableName.equalsIgnoreCase(tableCode)) {
                        continue;
                    }
                    String schema = rs.getString("TABLE_SCHEM");
                    if (currentSchema != null && schema != null && !schema.equalsIgnoreCase(currentSchema)) {
                        continue;
                    }
                    actualTable = tableName;
                    break;
                }
            }
            if (actualTable == null) {
                return null;
            }
            TableMeta meta = new TableMeta();
            meta.tableName = actualTable;
            try (ResultSet rs = md.getColumns(null, null, actualTable, "%")) {
                while (rs.next()) {
                    String column = rs.getString("COLUMN_NAME");
                    if (column == null) {
                        continue;
                    }
                    String type = rs.getString("TYPE_NAME");
                    meta.columnByUpper.put(column.toUpperCase(), column);
                    meta.typeByUpper.put(column.toUpperCase(), type == null ? "" : type.toUpperCase());
                }
            }
            return meta;
        } catch (Exception e) {
            throw new RuntimeException("读取目标表结构失败：" + e.getMessage(), e);
        }
    }

    /** 目标表物理结构 */
    private static class TableMeta {
        private String tableName;
        private final Map<String, String> columnByUpper = new HashMap<>();
        private final Map<String, String> typeByUpper = new HashMap<>();
    }

    private String findIdColumn(List<String> columns) {
        for (String col : columns) {
            if ("id".equalsIgnoreCase(col)) {
                return col;
            }
        }
        return null;
    }

    private boolean isLobColumn(String dataType) {
        if (dataType == null) {
            return false;
        }
        return dataType.contains("CLOB") || dataType.contains("BLOB")
                || dataType.contains("TEXT") || dataType.contains("IMAGE")
                || dataType.contains("LONGVAR");
    }

    private String quote(String name, String dbType) {
        if ("mysql".equals(dbType)) {
            return "`" + name + "`";
        }
        return "\"" + name + "\"";
    }

    // ==================== 元数据 / 连接解析 ====================

    private Map<String, Object> getRescatalog(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "Rescatalog.selectRescatalog");
        return firstRow(param);
    }

    private Map<String, Object> getConnect(String connectId) {
        Map<String, Object> param = new HashMap<>();
        param.put("connect_id", connectId);
        param.put("dataId", "Connention.getConfigById");
        Map<String, Object> row = firstRow(param);
        return row == null ? new HashMap<>() : row;
    }

    private List<Map<String, Object>> getMetadataFields(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectMetadataFields");
        return (List<Map<String, Object>>) queryDataForList.run(param);
    }

    private Map<String, Object> firstRow(Map<String, Object> param) {
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list != null && !list.isEmpty()) {
            return list.get(0);
        }
        return null;
    }

    /**
     * 按资料集目标连接的 schema 解析数据源名（兼容 hkbdst_ods / hkbdst-ods 两种写法）。
     */
    private DataSource resolveDataSource(String dbSchema, String dbType) {
        String dsName = resolveDataSourceName(dbSchema, dbType);
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = findDataSource(all, dsName);
        if (ds == null) {
            throw new RuntimeException("未找到目标库数据源[" + dsName + "]，请检查数据库配置");
        }
        return ds;
    }

    /** 按资料集目标连接的 schema 解析数据源名（兼容 hkbdst_ods / hkbdst-ods 两种写法） */
    private String resolveDataSourceName(String dbSchema, String dbType) {
        String key = dbSchema == null ? "" : dbSchema.toLowerCase().trim().replace('_', '-');
        switch (key) {
            case "hkbdst-db":
                return "default";
            case "hkbdst-ods":
                return "hkbdstods";
            case "hkbdst-dm":
                return "hkbdstdm";
            case "hkbdst-dw":
                return "hkbdstdw";
            default:
                return dbType != null && dbType.contains("mysql") ? "hkbdstods" : "default";
        }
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

    private String getStr(Map<String, Object> row, String key) {
        if (row == null) {
            return "";
        }
        Object value = row.get(key);
        if (value == null) {
            value = row.get(key.toUpperCase());
        }
        return value == null ? "" : value.toString().trim();
    }

    private String str(Object value) {
        return value == null ? "" : value.toString();
    }

    private long num(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }
}

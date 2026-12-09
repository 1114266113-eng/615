package com.sunsheen.hearken.hkbdst.fq.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunsheen.hearken.hkbdst.appcenter.service.DataFlowService;
import com.sunsheen.hearken.hkbdst.clean.service.ComplexRuleService;
import com.sunsheen.hearken.hkbdst.dedup.service.DedupJsonTableService;

/**
 * 页面编排流程执行服务。
 *
 * <p>按「数据编排」保存的流程图执行：服务节点查询源表 → 复杂规则节点计算
 * （处理分析构件管理中上传的规则 jar）→ 服务节点保存到规则配置的目标表。
 * 供分析结果页在绑定页面编排流程后刷新数据使用。
 */
@Service
public class PageFlowService {

    private static final Logger log = LoggerFactory.getLogger(PageFlowService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired
    private DataFlowService dataFlowService;

    @Autowired
    private ComplexRuleService complexRuleService;

    @Autowired
    private DedupJsonTableService dedupJsonTableService;

    @Autowired
    private FlightQualityService flightQualityService;

    @Autowired
    private com.sunsheen.hearken.hkbdst.dedup.service.ProcessSqlService processSqlService;

    /**
     * 是否为「页面编排」流程：流程中存在 SQL 加工节点、通用服务节点（查询/保存）或带目标表的保存服务节点。
     * 用于数据编排「试运行」时切换到页面编排执行引擎，而不是按分析组件计算。
     */
    public boolean supports(String flowId) {
        if (flowId == null || flowId.trim().isEmpty()) {
            return false;
        }
        Map<String, Object> flow = dataFlowService.get(flowId.trim());
        if (flow == null) {
            return false;
        }
        JsonNode nodes = toJson(flow.get("flow_json")).path("nodes");
        if (!nodes.isArray()) {
            return false;
        }
        for (JsonNode node : nodes) {
            String type = node.path("type").asText();
            if ("sql_process".equals(type)) {
                return true;
            }
            if ("das".equals(type)) {
                JsonNode cfg = node.path("config");
                if (cfg.path("generic").asBoolean(false) || !text(cfg, "targetTable").isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 执行页面编排流程，返回各目标表写入行数 */
    public Map<String, Object> execute(String flowId) {
        Map<String, Object> flow = dataFlowService.get(flowId);
        if (flow == null) {
            throw new RuntimeException("流程不存在：" + flowId);
        }
        JsonNode root = toJson(flow.get("flow_json"));
        JsonNode nodes = root.path("nodes");
        JsonNode edges = root.path("edges");
        if (!nodes.isArray() || nodes.isEmpty()) {
            throw new RuntimeException("流程中没有可执行的节点");
        }
        Map<String, JsonNode> byId = new LinkedHashMap<>();
        for (JsonNode node : nodes) {
            String id = node.path("id").asText();
            if (!id.isEmpty()) {
                byId.put(id, node);
            }
        }
        Map<String, List<String>> next = new LinkedHashMap<>();
        Map<String, String> prev = new HashMap<>();
        if (edges.isArray()) {
            for (JsonNode edge : edges) {
                String source = edge.path("source").asText();
                String target = edge.path("target").asText();
                if (!source.isEmpty() && !target.isEmpty()) {
                    next.computeIfAbsent(source, key -> new ArrayList<>()).add(target);
                    prev.put(target, source);
                }
            }
        }
        List<JsonNode> ordered = orderNodes(nodes, next);

        List<Map<String, Object>> sourceRows = null;
        Map<String, List<Map<String, Object>>> outputs = new HashMap<>();
        Map<String, Object> tables = new LinkedHashMap<>();
        List<Map<String, Object>> executed = new ArrayList<>();

        for (JsonNode node : ordered) {
            String type = node.path("type").asText();
            if ("start".equals(type) || "end".equals(type)) {
                continue;
            }
            String nodeId = node.path("id").asText();
            String nodeName = node.path("label").asText(nodeId);
            JsonNode cfg = node.path("config");
            if ("das".equals(type)) {
                String host = text(cfg, "host");
                boolean generic = cfg.path("generic").asBoolean(false);
                String operation = text(cfg, "operation");
                if (generic && "query".equals(operation)) {
                    String dataset = text(cfg, "dataset");
                    if (dataset.isEmpty()) {
                        throw new RuntimeException("查询节点「" + nodeName + "」未选择数据集");
                    }
                    Map<String, Object> query = processSqlService.queryByDataset(
                            dataset, jsonList(cfg.path("fields")), null, null);
                    List<Map<String, Object>> rows = castRows(query.get("rows"));
                    outputs.put(nodeId, rows);
                    if (sourceRows == null) {
                        sourceRows = rows;
                    }
                    executed.add(step(nodeId, nodeName, "query:" + text(cfg, "datasetName"), rows.size()));
                } else if (generic && "save".equals(operation)) {
                    String prevId = prev.get(nodeId);
                    List<Map<String, Object>> rows = prevId == null ? sourceRows : outputs.get(prevId);
                    if (rows == null || rows.isEmpty()) {
                        throw new RuntimeException("保存节点「" + nodeName + "」前没有可保存的数据");
                    }
                    String dataset = text(cfg, "dataset");
                    if (dataset.isEmpty()) {
                        throw new RuntimeException("保存节点「" + nodeName + "」未选择数据集");
                    }
                    boolean overwrite = !cfg.has("overwrite") || cfg.path("overwrite").asBoolean(true);
                    Map<String, Object> saved = processSqlService.saveByDataset(
                            dataset, jsonList(cfg.path("fields")), rows, overwrite);
                    String table = String.valueOf(saved.getOrDefault("clean_table", text(cfg, "datasetName")));
                    tables.put(table, saved.getOrDefault("row_count", rows.size()));
                    executed.add(step(nodeId, nodeName, "save:" + table, rows.size()));
                } else if (sourceRows == null && !host.isEmpty()) {
                    sourceRows = fetchSource(host);
                    outputs.put(nodeId, sourceRows);
                    executed.add(step(nodeId, nodeName, "source", sourceRows.size()));
                } else {
                    String prevId = prev.get(nodeId);
                    List<Map<String, Object>> rows = prevId == null ? null : outputs.get(prevId);
                    if (rows == null || rows.isEmpty()) {
                        throw new RuntimeException("保存节点「" + nodeName + "」前没有可保存的数据");
                    }
                    String table = resolveTargetTable(prevId == null ? null : byId.get(prevId), cfg);
                    if (table.isEmpty()) {
                        throw new RuntimeException("保存节点「" + nodeName + "」未配置目标表");
                    }
                    List<JsonNode> jsonRows = new ArrayList<>();
                    for (Map<String, Object> row : rows) {
                        jsonRows.add(MAPPER.valueToTree(row));
                    }
                    Map<String, Object> saved = dedupJsonTableService.writeRecords(table, jsonRows);
                    tables.put(table, saved.get("row_count"));
                    executed.add(step(nodeId, nodeName, "save:" + table, rows.size()));
                }
            } else if ("sql_process".equals(type)) {
                String sql = text(cfg, "sql");
                if (sql.isEmpty()) {
                    throw new RuntimeException("「SQL加工」节点「" + nodeName + "」尚未配置 SQL");
                }
                String dsName = text(cfg, "datasource");
                List<Map<String, Object>> rows = processSqlService.runQuery(dsName, stripSemicolon(sql));
                outputs.put(nodeId, rows);
                executed.add(step(nodeId, nodeName, "sql", rows.size()));
            } else if ("rule".equals(type)) {
                String ruleId = text(cfg, "ruleId");
                if (ruleId.isEmpty()) {
                    throw new RuntimeException("规则节点「" + nodeName + "」未绑定复杂规则");
                }
                String prevId = prev.get(nodeId);
                List<Map<String, Object>> input = prevId == null ? null : outputs.get(prevId);
                if (input == null) {
                    input = sourceRows != null ? sourceRows : flightQualityService.readDwsRows();
                }
                // 规则参数（画布节点上配置：相似度阈值 / 日期格式 / 检测字段等）
                Map<String, Object> ruleParams = new LinkedHashMap<>();
                JsonNode paramsNode = cfg.path("params");
                if (paramsNode.isObject()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> converted = MAPPER.convertValue(paramsNode, Map.class);
                    ruleParams.putAll(converted);
                }
                List<Map<String, Object>> output = complexRuleService.execute(ruleId, input, ruleParams);
                outputs.put(nodeId, output);
                executed.add(step(nodeId, nodeName, "rule:" + ruleId, output.size()));
            }
        }
        if (tables.isEmpty()) {
            throw new RuntimeException("流程未产生可保存的结果");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("flow_id", flowId);
        result.put("flow_name", flow.get("flow_name"));
        result.put("source_rows", sourceRows == null ? 0 : sourceRows.size());
        result.put("tables", tables);
        result.put("steps", executed);
        log.info("页面编排流程执行完成 flowId={}，写入表 {}", flowId, tables.keySet());
        return result;
    }

    private Map<String, Object> step(String nodeId, String nodeName, String action, int rows) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("node_id", nodeId);
        item.put("node_name", nodeName);
        item.put("action", action);
        item.put("rows", rows);
        return item;
    }

    /** 保存节点目标表：优先节点配置，其次规则登记的目标表 */
    private String resolveTargetTable(JsonNode prevNode, JsonNode saveCfg) {
        String table = text(saveCfg, "targetTable");
        if (!table.isEmpty()) {
            return table;
        }
        if (prevNode != null && "rule".equals(prevNode.path("type").asText())) {
            String ruleId = text(prevNode.path("config"), "ruleId");
            return complexRuleService.targetTable(ruleId);
        }
        return "";
    }

    /** 源表查询：飞控质量接口本地读取，其余服务按 HTTP GET 拉取 */
    private List<Map<String, Object>> fetchSource(String host) {
        if (host.contains("FlightQualityDataQuery")) {
            return flightQualityService.readDwsRows();
        }
        try {
            String url = host.startsWith("http://") || host.startsWith("https://") ? host
                    : "http://" + host;
            url = url.replace("47.108.116.189", "127.0.0.1");
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(120)).GET().build();
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RuntimeException("服务接口返回状态 " + response.statusCode());
            }
            JsonNode root = MAPPER.readTree(response.body());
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
                        if (inner != null && inner.isArray()) {
                            array = inner;
                            break;
                        }
                    }
                }
            }
            if (array == null) {
                throw new RuntimeException("服务接口未返回数据数组");
            }
            List<Map<String, Object>> rows = new ArrayList<>();
            for (JsonNode item : array) {
                @SuppressWarnings("unchecked")
                Map<String, Object> row = MAPPER.convertValue(item, Map.class);
                rows.add(row);
            }
            return rows;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("调用服务接口失败：" + e.getMessage(), e);
        }
    }

    /** 从开始节点按连线深度优先排序，未连线的节点按数组顺序补充 */
    private List<JsonNode> orderNodes(JsonNode nodes, Map<String, List<String>> next) {
        Map<String, JsonNode> byId = new LinkedHashMap<>();
        for (JsonNode node : nodes) {
            byId.put(node.path("id").asText(), node);
        }
        Set<String> visited = new LinkedHashSet<>();
        List<JsonNode> ordered = new ArrayList<>();
        JsonNode start = null;
        for (JsonNode node : nodes) {
            if ("start".equals(node.path("type").asText())) {
                start = node;
                break;
            }
        }
        if (start != null) {
            walk(start.path("id").asText(), byId, next, visited, ordered);
        }
        for (JsonNode node : nodes) {
            walk(node.path("id").asText(), byId, next, visited, ordered);
        }
        return ordered;
    }

    private void walk(String id, Map<String, JsonNode> byId, Map<String, List<String>> next,
                      Set<String> visited, List<JsonNode> ordered) {
        if (id == null || id.isEmpty() || visited.contains(id) || !byId.containsKey(id)) {
            return;
        }
        visited.add(id);
        ordered.add(byId.get(id));
        for (String target : next.getOrDefault(id, new ArrayList<>())) {
            walk(target, byId, next, visited, ordered);
        }
    }

    private JsonNode toJson(Object value) {
        try {
            if (value == null) {
                return MAPPER.createObjectNode();
            }
            if (value instanceof JsonNode) {
                return (JsonNode) value;
            }
            if (value instanceof String) {
                return MAPPER.readTree((String) value);
            }
            return MAPPER.valueToTree(value);
        } catch (Exception e) {
            throw new RuntimeException("流程定义解析失败：" + e.getMessage(), e);
        }
    }

    private String text(JsonNode node, String key) {
        if (node == null) {
            return "";
        }
        JsonNode value = node.get(key);
        return value == null || value.isNull() ? "" : value.asText("").trim();
    }

    /** 节点配置的字段编码列表 */
    private List<String> jsonList(JsonNode node) {
        List<String> values = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                String value = item.asText("").trim();
                if (!value.isEmpty()) {
                    values.add(value);
                }
            }
        }
        return values;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castRows(Object value) {
        return value instanceof List<?> ? (List<Map<String, Object>>) value : new ArrayList<>();
    }

    /** 去掉 SQL 末尾分号，避免 JDBC 执行报错 */
    private String stripSemicolon(String sql) {
        String value = sql == null ? "" : sql.trim();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).trim();
        }
        return value;
    }
}

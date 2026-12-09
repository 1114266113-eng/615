package com.sunsheen.hearken.hkbdst.dedup.service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * 服务 + 大模型清洗流程公共支撑：调用取数服务、调用大模型、调用保存服务。
 *
 * <p>格式转换、异常检测等流程复用与数据去重一致的服务/大模型节点执行逻辑。
 */
@Service
public class ServiceLlmSupport {

    private static final Logger log = LoggerFactory.getLogger(ServiceLlmSupport.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static final String DEFAULT_LLM_API_URL = "https://api.deepseek.com/chat/completions";
    public static final String DEFAULT_LLM_API_KEY = "sk-04527042cfa64bb280c0245faa2c86cb";
    public static final String DEFAULT_LLM_MODEL = "deepseek-flash";

    @Autowired
    private ProcessSqlService processSqlService;

    /** 解析流程 JSON */
    public JsonNode parseFlow(String json) {
        try {
            return MAPPER.readTree(json == null || json.trim().isEmpty() ? "{}" : json);
        } catch (Exception e) {
            throw new RuntimeException("流程定义解析失败：" + e.getMessage(), e);
        }
    }

    /** 流程节点列表 */
    public List<JsonNode> nodes(JsonNode root) {
        List<JsonNode> list = new ArrayList<>();
        JsonNode nodes = root == null ? null : root.path("nodes");
        if (nodes != null && nodes.isArray()) {
            nodes.forEach(list::add);
        }
        return list;
    }

    /** 已配置的服务节点（通用数据接口 或 历史 URL） */
    public List<JsonNode> serviceNodes(JsonNode root) {
        List<JsonNode> result = new ArrayList<>();
        for (JsonNode node : nodes(root)) {
            if ("das".equals(node.path("type").asText())) {
                JsonNode cfg = node.path("config");
                if (cfg.path("generic").asBoolean(false)
                        || !cfg.path("host").asText("").trim().isEmpty()) {
                    result.add(node);
                }
            }
        }
        return result;
    }

    /** 大模型节点 */
    public JsonNode llmNode(JsonNode root) {
        for (JsonNode node : nodes(root)) {
            if ("llm".equals(node.path("type").asText())) {
                return node;
            }
        }
        return null;
    }

    /** 复杂规则节点 */
    public List<JsonNode> ruleNodes(JsonNode root) {
        List<JsonNode> result = new ArrayList<>();
        for (JsonNode node : nodes(root)) {
            if ("rule".equals(node.path("type").asText())) {
                result.add(node);
            }
        }
        return result;
    }

    /** 调用服务节点获取数据（通用数据接口直接查询数据集，历史节点调用 URL） */
    public List<JsonNode> callService(JsonNode cfg) {
        if (cfg.path("generic").asBoolean(false)) {
            String operation = text(cfg, "operation", "query");
            if ("save".equals(operation)) {
                throw new RuntimeException("取数「服务」节点请配置为「查询」操作");
            }
            String datasetId = text(cfg, "dataset", "");
            if (datasetId.isEmpty()) {
                throw new RuntimeException("「服务」节点未选择数据集");
            }
            Map<String, Object> result = processSqlService.queryByDataset(
                    datasetId, stringList(cfg.path("fields")), null, null);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> rows = (List<Map<String, Object>>) result.get("rows");
            List<JsonNode> list = new ArrayList<>();
            if (rows != null) {
                for (Map<String, Object> row : rows) {
                    list.add(MAPPER.valueToTree(row));
                }
            }
            return list;
        }
        String protocol = text(cfg, "protocol", "http://");
        String host = text(cfg, "host", "");
        if (host.isEmpty()) {
            throw new RuntimeException("「服务」节点未配置数据源 URL");
        }
        String method = text(cfg, "method", "GET").toUpperCase();
        String url = host.startsWith("http://") || host.startsWith("https://") ? host : protocol + host;
        List<Map<String, String>> params = pairs(cfg.path("params"));
        Map<String, String> headers = pairsMap(cfg.path("headers"));
        String getOption = text(cfg, "getOption", "");
        String jsonOption = text(cfg, "jsonOption", "");
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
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
            return parseRecords(response.body());
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("调用服务接口失败：" + e.getMessage(), e);
        }
    }

    /** 调用大模型接口，按提示词处理数据 */
    public List<JsonNode> callLlm(JsonNode cfg, List<JsonNode> records) {        String apiUrl = text(cfg, "apiUrl", DEFAULT_LLM_API_URL);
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
            var messages = payload.putArray("messages");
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

            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(apiUrl))
                    .timeout(Duration.ofSeconds(600))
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

    /** 调用保存服务，把清洗结果写入目标数据集（通用接口）或提交给历史保存服务 */
    public Map<String, Object> callSaveService(JsonNode cfg, String tableName, List<JsonNode> cleaned) {
        if (cfg.path("generic").asBoolean(false)) {
            String operation = text(cfg, "operation", "save");
            if ("query".equals(operation)) {
                throw new RuntimeException("保存「服务」节点请配置为「保存」操作");
            }
            String datasetId = text(cfg, "dataset", "");
            if (datasetId.isEmpty()) {
                throw new RuntimeException("保存「服务」节点未选择数据集");
            }
            List<Map<String, Object>> rows = new ArrayList<>();
            for (JsonNode item : cleaned) {
                @SuppressWarnings("unchecked")
                Map<String, Object> map = MAPPER.convertValue(item, Map.class);
                rows.add(map);
            }
            boolean overwrite = cfg.path("overwrite").asBoolean(true);
            Map<String, Object> saved = processSqlService.saveByDataset(
                    datasetId, stringList(cfg.path("fields")), rows, overwrite);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("clean_table", saved.get("clean_table"));
            result.put("row_count", saved.get("row_count"));
            result.put("msg", "清洗结果已写入 " + saved.get("clean_table")
                    + "，共 " + saved.get("row_count") + " 行");
            return result;
        }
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
        try {
            ObjectNode payload = MAPPER.createObjectNode();
            payload.put("table_name", tableName);
            payload.set("rows", MAPPER.valueToTree(cleaned));

            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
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

    private List<JsonNode> parseRecords(String body) {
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
            if (list.size() > 300) {
                list = new ArrayList<>(list.subList(0, 300));
            }
            return list;
        } catch (Exception e) {
            throw new RuntimeException("服务接口返回的不是有效JSON：" + snippet(body), e);
        }
    }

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

    /** 服务节点描述：通用数据接口显示数据集，历史节点显示 URL */
    public String describe(JsonNode cfg) {
        if (cfg != null && cfg.path("generic").asBoolean(false)) {
            String name = text(cfg, "datasetName", "");
            String dataset = text(cfg, "dataset", "");
            return name.isEmpty() ? "数据集 " + dataset : "数据集 " + name;
        }
        return text(cfg, "host", "");
    }

    private List<String> stringList(JsonNode arrayNode) {
        List<String> list = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode item : arrayNode) {
                String value = item.asText("");
                if (!value.isEmpty()) {
                    list.add(value);
                }
            }
        }
        return list;
    }

    public String text(JsonNode node, String key, String defaultValue) {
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
}

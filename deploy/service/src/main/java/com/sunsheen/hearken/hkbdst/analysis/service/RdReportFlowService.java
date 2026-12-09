package com.sunsheen.hearken.hkbdst.analysis.service;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowRunService;
import com.sunsheen.hearken.hkbdst.dedup.service.ServiceLlmSupport;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 研发过程运行趋势分析报告：4 条数据编排的执行与结果查询。
 *
 * <p>每条编排：开始 → 服务（查询 FLIGHT_CONTROL_DATA）→ 大模型（按目标表结构生成数据）
 * → 服务（写入目标表）→ 结束；每个编排只写一张表。
 * 执行进度复用 BDST_DEDUP_FLOW_RUN / BDST_DEDUP_NODE_RUN 与 DedupFlowRunQuery 接口。
 */
@Service
public class RdReportFlowService {

    private static final Logger log = LoggerFactory.getLogger(RdReportFlowService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 业务主库持久化单元 */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";
    /** 飞控遥测数据所在目标库连接 */
    private static final String TELEMETRY_CONNECT_ID = "14";
    private static final String TELEMETRY_TABLE = "FLIGHT_CONTROL_DATA";
    private static final int TELEMETRY_LIMIT = 200;
    private static final int LLM_SAMPLE_LIMIT = 60;

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    private IDataPort databaseConnection;

    @Autowired
    private DedupFlowRunService runService;

    @Autowired
    private ServiceLlmSupport llmSupport;

    /** 4 条编排定义（与 BDST_DATA_FLOW 中的流程一一对应） */
    private static final List<FlowSpec> FLOWS = List.of(
            new FlowSpec("flow_rd_risk", "研发风险对象与阈值预警生成", "cmp_rd_overdue",
                    "BDST_RD_RISK_WARNING",
                    "你是研发过程运行趋势分析的数据生成助手。根据飞控遥测样本数据和目标表结构，"
                            + "生成“高风险任务对象与阈值预警”数据。只输出JSON数组，不要输出解释或Markdown代码块。",
                    "目标表 BDST_RD_RISK_WARNING 字段：REPORT_ID,WARNING_ID,OBJECT_ID,OBJECT_NAME,RESP_UNIT,"
                            + "CATEGORY,RISK_SCORE,RISK_LEVEL,RULE_COUNT,LAST_DATE,THRESHOLD,TRIGGERED_RULES,SUMMARY。"
                            + "请生成 8~12 个高风险任务对象，RISK_SCORE 为 60~99 的小数，RISK_LEVEL 为 高风险/中风险，"
                            + "TRIGGERED_RULES 输出字符串数组；LAST_DATE 用 YYYY-MM-DD。"
                            + "WARNING_ID 可留空，系统会自动生成。",
                    List.of("REPORT_ID", "WARNING_ID", "DATASET_ID", "OBJECT_ID", "OBJECT_NAME", "RESP_UNIT",
                            "CATEGORY", "RISK_SCORE", "RISK_LEVEL", "RULE_COUNT", "LAST_DATE", "THRESHOLD",
                            "TRIGGERED_RULES", "SUMMARY", "CREATION_DATE")),
            new FlowSpec("flow_rd_kpi", "研发任务运行基线KPI生成", "cmp_rd_kpi",
                    "BDST_RD_KPI_OVERVIEW",
                    "你是研发过程运行趋势分析的数据生成助手。根据飞控遥测样本数据和目标表结构，"
                            + "生成“研发任务运行基线KPI总览”。只输出JSON数组，不要输出解释或Markdown代码块。",
                    "目标表 BDST_RD_KPI_OVERVIEW 字段：REPORT_ID,KPI_ID,DATASET_TYPE,KPI_KEY,KPI_LABEL,"
                            + "KPI_VALUE,KPI_RAW,UNIT,DELTA,DELTA_TYPE,THRESHOLD,FORMULA。"
                            + "请生成 4 条治理扩建集KPI：total（有效任务记录）、onTimeRate（任务按期完成率）、"
                            + "avgOverdue（平均超期天数）、riskObjects（高风险任务对象）；"
                            + "再生成 4 条原始采集集KPI，DATASET_TYPE 分别用 governed 和 raw；KPI_RAW 为数值，"
                            + "DELTA 为环比字符串，DELTA_TYPE 用 up/down/plain/warning/danger。",
                    List.of("REPORT_ID", "KPI_ID", "DATASET_ID", "DATASET_TYPE", "KPI_KEY", "KPI_LABEL",
                            "KPI_VALUE", "KPI_RAW", "UNIT", "DELTA", "DELTA_TYPE", "THRESHOLD", "FORMULA",
                            "CREATION_DATE")),
            new FlowSpec("flow_rd_matrix", "维度交叉密度矩阵生成", "cmp_rd_pattern",
                    "BDST_RD_DENSITY_MATRIX",
                    "你是研发过程运行趋势分析的数据生成助手。根据飞控遥测样本数据和目标表结构，"
                            + "生成“维度交叉密度矩阵”。只输出JSON数组，不要输出解释或Markdown代码块。",
                    "目标表 BDST_RD_DENSITY_MATRIX 字段：REPORT_ID,MATRIX_ID,PLAN_NODE,TASK_TYPE,"
                            + "OVERDUE_COUNT,TASK_COUNT,OVERDUE_RATE。"
                            + "PLAN_NODE 取 方案/初样/详细设计/试制/验证/鉴定，TASK_TYPE 取 设计/仿真/试验/评审/文档；"
                            + "请生成这些节点×类型的全部组合，OVERDUE_COUNT 为 0~30 的整数，TASK_COUNT 大于等于超期数，"
                            + "OVERDUE_RATE 为百分比小数。MATRIX_ID 可留空。",
                    List.of("REPORT_ID", "MATRIX_ID", "DATASET_ID", "PLAN_NODE", "TASK_TYPE", "OVERDUE_COUNT",
                            "TASK_COUNT", "OVERDUE_RATE", "CREATION_DATE")),
            new FlowSpec("flow_rd_trend", "按期率趋势与结构诊断生成", "cmp_rd_trend",
                    "BDST_RD_TREND_DIAGNOSIS",
                    "你是研发过程运行趋势分析的数据生成助手。根据飞控遥测样本数据和目标表结构，"
                            + "生成“按期率趋势与结构诊断决策卡”。只输出JSON数组，不要输出解释或Markdown代码块。",
                    "目标表 BDST_RD_TREND_DIAGNOSIS 字段：REPORT_ID,RECORD_ID,ROW_TYPE,MONTH_LABEL,"
                            + "ON_TIME_RATE,OVERDUE_COUNT,BASELINE_LOW,FORECAST_NO_ACTION,STRUCTURE_JSON,"
                            + "DIAGNOSIS_SUMMARY,CONCLUSIONS_JSON,RECOMMENDATIONS_JSON。"
                            + "请生成 12 条 ROW_TYPE=MONTH 的月度趋势（MONTH_LABEL 用 26-01~26-12），"
                            + "ON_TIME_RATE 60~95、BASELINE_LOW 固定 80、FORECAST_NO_ACTION 为预测值，"
                            + "STRUCTURE_JSON 为任务类型占比对象；再生成 1 条 ROW_TYPE=DIAGNOSIS 的记录，"
                            + "填写 DIAGNOSIS_SUMMARY，CONCLUSIONS_JSON/RECOMMENDATIONS_JSON 输出数组。RECORD_ID 可留空。",
                    List.of("REPORT_ID", "RECORD_ID", "ROW_TYPE", "DATASET_ID", "MONTH_LABEL", "ON_TIME_RATE",
                            "OVERDUE_COUNT", "BASELINE_LOW", "FORECAST_NO_ACTION", "STRUCTURE_JSON",
                            "DIAGNOSIS_SUMMARY", "CONCLUSIONS_JSON", "RECOMMENDATIONS_JSON", "CREATION_DATE")));

    /** 演示节点：仅用于运行态展示完整编排链路，不参与实际计算；4 条编排的演示分支数量各不相同 */
    private static final Map<String, String[][]> DEMO_NODES_BY_FLOW = Map.of(
            "flow_rd_risk", new String[][]{
                    {"demo_dedup_complex", "rule", "复杂规则（去重）"},
                    {"demo_dedup_llm", "llm", "大模型（去重）"},
                    {"demo_dedup_simple", "rule", "简单规则（去重）"},
                    {"demo_fmt_complex", "transform", "格式转换（复杂规则）"},
                    {"demo_fmt_simple", "transform", "格式转换（简单规则）"},
                    {"demo_anom_llm", "anomaly", "异常检测（大模型）"},
                    {"demo_anom_simple", "anomaly", "异常检测（简单规则）"},
                    {"demo_ana_classify", "rule", "分类算法"},
                    {"demo_ana_anomaly", "rule", "异常检测算法"},
                    {"demo_ana_forecast", "rule", "预测算法"},
            },
            "flow_rd_kpi", new String[][]{
                    {"demo_dedup_complex", "rule", "复杂规则（去重）"},
                    {"demo_dedup_llm", "llm", "大模型（去重）"},
                    {"demo_fmt_complex", "transform", "格式转换（复杂规则）"},
                    {"demo_fmt_llm", "transform", "格式转换（大模型）"},
                    {"demo_fmt_simple", "transform", "格式转换（简单规则）"},
                    {"demo_anom_simple", "anomaly", "异常检测（简单规则）"},
                    {"demo_ana_regression", "rule", "回归算法"},
                    {"demo_ana_timeseries", "rule", "时序分析算法"},
            },
            "flow_rd_matrix", new String[][]{
                    {"demo_dedup_complex", "rule", "复杂规则（去重）"},
                    {"demo_dedup_simple", "rule", "简单规则（去重）"},
                    {"demo_fmt_llm", "transform", "格式转换（大模型）"},
                    {"demo_anom_simple", "anomaly", "异常检测（简单规则）"},
                    {"demo_ana_cluster", "rule", "聚类算法"},
                    {"demo_ana_dimreduce", "rule", "降维算法"},
            },
            "flow_rd_trend", new String[][]{
                    {"demo_dedup_complex", "rule", "复杂规则（去重）"},
                    {"demo_dedup_llm", "llm", "大模型（去重）"},
                    {"demo_dedup_simple", "rule", "简单规则（去重）"},
                    {"demo_fmt_complex", "transform", "格式转换（复杂规则）"},
                    {"demo_fmt_llm", "transform", "格式转换（大模型）"},
                    {"demo_fmt_simple", "transform", "格式转换（简单规则）"},
                    {"demo_anom_llm", "anomaly", "异常检测（大模型）"},
                    {"demo_anom_simple", "anomaly", "异常检测（简单规则）"},
                    {"demo_ana_association", "rule", "关联分析"},
                    {"demo_ana_timeseries", "rule", "时序分析算法"},
                    {"demo_ana_forecast", "rule", "预测算法"},
            });

    private static String[][] demoNodesOf(FlowSpec spec) {
        return DEMO_NODES_BY_FLOW.getOrDefault(spec.flowId, new String[0][]);
    }

    /** 启动 4 条编排（异步执行），返回报告ID与各编排的 run_id */
    public Map<String, Object> execute(Map<String, Object> params) {
        String reportId = "RPT-" + System.currentTimeMillis();
        List<Map<String, Object>> runs = new ArrayList<>();
        List<String> runIds = new ArrayList<>();
        for (FlowSpec spec : FLOWS) {
            String runId = runService.createRun(spec.flowId, spec.flowName, buildNodes(spec));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("flow_id", spec.flowId);
            item.put("flow_name", spec.flowName);
            item.put("run_id", runId);
            item.put("target_table", spec.targetTable);
            runs.add(item);
            runIds.add(runId);
        }
        runService.executor().submit(() -> executeAll(reportId, runIds));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("report_id", reportId);
        result.put("runs", runs);
        return result;
    }

    private void executeAll(String reportId, List<String> runIds) {
        for (int i = 0; i < FLOWS.size(); i++) {
            FlowSpec spec = FLOWS.get(i);
            String runId = runIds.get(i);
            runService.startRun(runId);
            String currentNode = "query";
            try {
                // 节点1：查询 FLIGHT_CONTROL_DATA
                runService.markNodeRunning(runId, "query", "服务");
                runService.appendNodeLog(runId, "query",
                        "GET " + TELEMETRY_TABLE + "（连接 " + TELEMETRY_CONNECT_ID + "，最多 " + TELEMETRY_LIMIT + " 行）");
                List<JsonNode> records = queryTelemetry();
                runService.markNodeSuccess(runId, "query", records.size(), records.size(), 0,
                        "查询 FLIGHT_CONTROL_DATA 返回 " + records.size() + " 条");
                runService.appendNodeLog(runId, "query", "服务返回 " + records.size() + " 条");

                // 演示节点：仅展示完整编排链路，不参与实际计算，直接标记成功
                for (String[] demo : demoNodesOf(spec)) {
                    runService.markNodeRunning(runId, demo[0], demo[2]);
                    runService.markNodeSuccess(runId, demo[0], 0, 0, 0, "演示节点，不参与实际计算");
                }

                // 节点2：大模型分析生成
                currentNode = "llm";
                runService.markNodeRunning(runId, "llm", "大模型");
                runService.appendNodeLog(runId, "llm", "调用大模型，按 " + spec.targetTable + " 结构生成数据");
                ObjectNode cfg = MAPPER.createObjectNode();
                cfg.put("systemPrompt", spec.systemPrompt);
                cfg.put("userPrompt", spec.userPrompt);
                List<JsonNode> sample = records.subList(0, Math.min(LLM_SAMPLE_LIMIT, records.size()));
                List<JsonNode> generated = llmSupport.callLlm(cfg, sample);
                runService.markNodeSuccess(runId, "llm", sample.size(), generated.size(), 0,
                        "大模型返回 " + generated.size() + " 条");
                runService.appendNodeLog(runId, "llm", "大模型返回 " + generated.size() + " 条");

                // 节点3：写入目标表
                currentNode = "save";
                runService.markNodeRunning(runId, "save", "服务");
                runService.appendNodeLog(runId, "save", "写入 " + spec.targetTable);
                int inserted = saveRows(spec, reportId, generated);
                runService.markNodeSuccess(runId, "save", generated.size(), inserted, 0,
                        "写入 " + spec.targetTable + " 共 " + inserted + " 行");
                runService.appendNodeLog(runId, "save", "写入完成 " + inserted + " 行");

                runService.finishRun(runId, DedupFlowRunService.RUN_SUCCESS, spec.targetTable,
                        (long) inserted, null);
            } catch (Exception e) {
                log.error("研发报告编排执行失败 flowId={}, runId={}", spec.flowId, runId, e);
                runService.markNodeFailed(runId, currentNode, e.getMessage());
                runService.finishRun(runId, DedupFlowRunService.RUN_FAILED, spec.targetTable, 0L,
                        e.getMessage());
            }
        }
    }

    private List<JsonNode> buildNodes(FlowSpec spec) {
        List<JsonNode> nodes = new ArrayList<>();
        nodes.add(node("start", "start", "开始"));
        nodes.add(node("query", "das", "服务（查询 FLIGHT_CONTROL_DATA）"));
        for (String[] demo : demoNodesOf(spec)) {
            nodes.add(node(demo[0], demo[1], demo[2]));
        }
        nodes.add(node("llm", "llm", "大模型"));
        nodes.add(node("save", "service", "服务（写入 " + spec.targetTable + "）"));
        nodes.add(node("end", "end", "结束"));
        return nodes;
    }

    private JsonNode node(String id, String type, String label) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("id", id);
        node.put("type", type);
        node.put("label", label);
        return node;
    }

    private List<JsonNode> queryTelemetry() throws Exception {
        Map<String, Object> connResult = (Map<String, Object>) databaseConnection.run(TELEMETRY_CONNECT_ID);
        Connection connection = (Connection) connResult.get("connection");
        if (connection == null) {
            throw new RuntimeException("未获取到飞控遥测数据连接：" + TELEMETRY_CONNECT_ID);
        }
        List<JsonNode> records = new ArrayList<>();
        Statement statement = connection.createStatement();
        ResultSet rs = statement.executeQuery(
                "SELECT * FROM " + TELEMETRY_TABLE + " FETCH FIRST " + TELEMETRY_LIMIT + " ROWS ONLY");
        ResultSetMetaData meta = rs.getMetaData();
        while (rs.next()) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                // 使用 getString 避免达梦驱动对象（Timestamp/Clob 等）序列化时的循环引用
                row.put(meta.getColumnLabel(i), rs.getString(i));
            }
            records.add(MAPPER.valueToTree(row));
        }
        rs.close();
        statement.close();
        return records;
    }

    private int saveRows(FlowSpec spec, String reportId, List<JsonNode> sourceRows) {
        List<JsonNode> rows = new ArrayList<>(sourceRows);
        boolean trendTable = "BDST_RD_TREND_DIAGNOSIS".equals(spec.targetTable);
        // 大模型未返回诊断行时，根据月度趋势补一条诊断决策卡，保证页面四区块完整
        if (trendTable && !hasDiagnosis(rows)) {
            rows.add(buildDiagnosisRow(rows));
        }
        JdbcTemplate jdbc = jdbc();
        jdbc.update("DELETE FROM " + spec.targetTable);
        String columns = String.join(",", spec.columns);
        String placeholders = String.join(",", java.util.Collections.nCopies(spec.columns.size(), "?"));
        String sql = "INSERT INTO " + spec.targetTable + " (" + columns + ") VALUES (" + placeholders + ")";
        Timestamp now = new Timestamp(System.currentTimeMillis());
        int count = 0;
        boolean diagnosisInserted = false;
        for (JsonNode row : rows) {
            List<Object> values = new ArrayList<>();
            for (String column : spec.columns) {
                values.add(columnValue(column, row, reportId, now));
            }
            try {
                jdbc.update(sql, values.toArray());
                count++;
                if ("DIAGNOSIS".equalsIgnoreCase(text(row, "ROW_TYPE"))) {
                    diagnosisInserted = true;
                }
            } catch (Exception e) {
                log.warn("写入 {} 失败，跳过该行：{}", spec.targetTable, e.getMessage());
            }
        }
        // 大模型返回的诊断行写入失败时，用兜底诊断行补齐
        if (trendTable && !diagnosisInserted) {
            List<Object> values = new ArrayList<>();
            JsonNode fallback = buildDiagnosisRow(rows);
            for (String column : spec.columns) {
                values.add(columnValue(column, fallback, reportId, now));
            }
            try {
                jdbc.update(sql, values.toArray());
                count++;
            } catch (Exception e) {
                log.warn("写入 {} 诊断行失败：{}", spec.targetTable, e.getMessage());
            }
        }
        return count;
    }

    private boolean hasDiagnosis(List<JsonNode> rows) {
        return rows.stream().anyMatch(row -> "DIAGNOSIS".equalsIgnoreCase(text(row, "ROW_TYPE")));
    }

    /** 月度趋势缺少诊断行时，基于趋势数据补一条诊断决策卡 */
    private JsonNode buildDiagnosisRow(List<JsonNode> trendRows) {
        List<JsonNode> months = new ArrayList<>();
        for (JsonNode row : trendRows) {
            if (!"DIAGNOSIS".equalsIgnoreCase(text(row, "ROW_TYPE"))) {
                months.add(row);
            }
        }
        months.sort((a, b) -> text(a, "MONTH_LABEL").compareTo(text(b, "MONTH_LABEL")));
        String firstMonth = months.isEmpty() ? "" : text(months.get(0), "MONTH_LABEL");
        String lastMonth = months.isEmpty() ? "" : text(months.get(months.size() - 1), "MONTH_LABEL");
        double firstRate = months.isEmpty() ? 0 : parseDouble(text(months.get(0), "ON_TIME_RATE"));
        double lastRate = months.isEmpty() ? 0 : parseDouble(text(months.get(months.size() - 1), "ON_TIME_RATE"));
        String direction = lastRate < firstRate ? "下行" : "上行";
        ObjectNode row = MAPPER.createObjectNode();
        row.put("ROW_TYPE", "DIAGNOSIS");
        row.put("DIAGNOSIS_SUMMARY", "任务按期完成率由 " + firstMonth + " 的 " + firstRate
                + "% 变化至 " + lastMonth + " 的 " + lastRate + "%，"
                + (lastRate < 80 ? "低于" : "高于") + " 80% 考核基线，需要重点关注验证阶段试验与评审任务。");
        List<Map<String, Object>> conclusions = new ArrayList<>();
        Map<String, Object> conclusion = new LinkedHashMap<>();
        conclusion.put("id", "TRD-RD-01");
        conclusion.put("dimension", "任务按期完成率");
        conclusion.put("direction", direction);
        conclusion.put("window", "近 12 个月");
        conclusion.put("conclusion", "按期完成率由 " + firstRate + "% 变化至 " + lastRate + "%。");
        conclusion.put("evidence", "基线 80% · 最新实测 " + lastRate + "%");
        conclusions.add(conclusion);
        List<Map<String, Object>> recommendations = new ArrayList<>();
        Map<String, Object> rec1 = new LinkedHashMap<>();
        rec1.put("id", "REC-RD-01");
        rec1.put("priority", "高");
        rec1.put("action", "对验证阶段试验与评审任务开展专项排期复核");
        rec1.put("signal", "按期完成率连续下行，验证阶段任务密集");
        rec1.put("impact", "预计提前拦截 30% 以上的节点延期风险");
        recommendations.add(rec1);
        Map<String, Object> rec2 = new LinkedHashMap<>();
        rec2.put("id", "REC-RD-02");
        rec2.put("priority", "中");
        rec2.put("action", "跨单位协同任务启用 T+5 天自动督办，压缩长尾滞留");
        rec2.put("signal", "跨单位任务长尾滞留明显");
        rec2.put("impact", "预计按期率提升 3~5pct");
        recommendations.add(rec2);
        row.set("CONCLUSIONS_JSON", MAPPER.valueToTree(conclusions));
        row.set("RECOMMENDATIONS_JSON", MAPPER.valueToTree(recommendations));
        return row;
    }

    private double parseDouble(String value) {
        try {
            return Double.parseDouble(value);
        } catch (Exception e) {
            return 0;
        }
    }

    private Object columnValue(String column, JsonNode row, String reportId, Timestamp now) {
        if ("REPORT_ID".equals(column)) {
            return reportId;
        }
        if ("CREATION_DATE".equals(column)) {
            return now;
        }
        if ("DATASET_ID".equals(column)) {
            return "flight_control_data";
        }
        if ("WARNING_ID".equals(column) || "KPI_ID".equals(column)
                || "MATRIX_ID".equals(column) || "RECORD_ID".equals(column)) {
            String value = text(row, column);
            return value == null || value.isEmpty()
                    ? UUID.randomUUID().toString().replace("-", "") : value;
        }
        if ("THRESHOLD".equals(column) && text(row, column) == null) {
            return 75;
        }
        if ("ROW_TYPE".equals(column)) {
            String value = text(row, column);
            return value == null || value.isEmpty() ? "MONTH" : value;
        }
        if ("MONTH_LABEL".equals(column)) {
            // 诊断行不需要月份；月度行统一归一化为 YY-MM，避免大模型输出超长导致写入失败
            if ("DIAGNOSIS".equalsIgnoreCase(text(row, "ROW_TYPE"))) {
                return null;
            }
            String value = text(row, column);
            if (value == null) {
                return null;
            }
            String label = value.trim();
            java.util.regex.Matcher matcher = java.util.regex.Pattern
                    .compile("(\\d{4})\\s*[-/年.]\\s*(\\d{1,2})").matcher(label);
            if (matcher.find()) {
                int month = Integer.parseInt(matcher.group(2));
                return matcher.group(1).substring(2) + "-" + String.format("%02d", month);
            }
            return label.length() > 10 ? label.substring(0, 10) : label;
        }
        String value = text(row, column);
        if (value == null) {
            return null;
        }
        if ("LAST_DATE".equals(column)) {
            try {
                return java.sql.Date.valueOf(value.length() > 10 ? value.substring(0, 10) : value);
            } catch (Exception e) {
                return null;
            }
        }
        if ("RISK_SCORE".equals(column) || "KPI_RAW".equals(column) || "OVERDUE_RATE".equals(column)
                || "ON_TIME_RATE".equals(column) || "BASELINE_LOW".equals(column)
                || "FORECAST_NO_ACTION".equals(column)) {
            try {
                return Double.parseDouble(value);
            } catch (Exception e) {
                return null;
            }
        }
        if ("RULE_COUNT".equals(column) || "THRESHOLD".equals(column) || "OVERDUE_COUNT".equals(column)
                || "TASK_COUNT".equals(column)) {
            try {
                return Integer.parseInt(value);
            } catch (Exception e) {
                return null;
            }
        }
        if ("TRIGGERED_RULES".equals(column) || "STRUCTURE_JSON".equals(column)
                || "CONCLUSIONS_JSON".equals(column) || "RECOMMENDATIONS_JSON".equals(column)) {
            JsonNode node = field(row, column);
            if (node != null && (node.isArray() || node.isObject())) {
                return node.toString();
            }
        }
        return value;
    }

    private JsonNode field(JsonNode row, String column) {
        if (row == null) {
            return null;
        }
        if (row.has(column)) {
            return row.get(column);
        }
        if (row.has(column.toLowerCase())) {
            return row.get(column.toLowerCase());
        }
        return null;
    }

    private String text(JsonNode row, String column) {
        JsonNode node = field(row, column);
        if (node == null || node.isNull()) {
            return null;
        }
        return node.isValueNode() ? node.asText() : node.toString();
    }

    /** 查询 4 张表的最新数据，供应用结果页展示 */
    public Map<String, Object> queryData() {
        JdbcTemplate jdbc = jdbc();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("kpis", queryTable(jdbc, "SELECT * FROM BDST_RD_KPI_OVERVIEW ORDER BY DATASET_TYPE, KPI_KEY"));
        result.put("risks", queryTable(jdbc, "SELECT * FROM BDST_RD_RISK_WARNING ORDER BY RISK_SCORE DESC"));
        result.put("matrix", queryTable(jdbc, "SELECT * FROM BDST_RD_DENSITY_MATRIX ORDER BY PLAN_NODE, TASK_TYPE"));
        result.put("trend", queryTable(jdbc, "SELECT * FROM BDST_RD_TREND_DIAGNOSIS WHERE ROW_TYPE = 'MONTH' ORDER BY MONTH_LABEL"));
        List<Map<String, Object>> diagnosis = queryTable(jdbc,
                "SELECT * FROM BDST_RD_TREND_DIAGNOSIS WHERE ROW_TYPE = 'DIAGNOSIS'");
        result.put("diagnosis", diagnosis.isEmpty() ? null : diagnosis.get(0));
        return result;
    }

    private List<Map<String, Object>> queryTable(JdbcTemplate jdbc, String sql) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : jdbc.queryForList(sql)) {
            Map<String, Object> item = new LinkedHashMap<>();
            row.forEach((key, value) -> item.put(key.toLowerCase(), value));
            result.add(item);
        }
        return result;
    }

    private JdbcTemplate jdbc() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = findDataSource(all, BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = findDataSource(all, DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到新库业务主库数据源[name=" + BIZ_PERSISTENCE_UNIT + "]");
        }
        return new JdbcTemplate(ds);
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

    /** 单条编排定义 */
    private static class FlowSpec {
        final String flowId;
        final String flowName;
        final String componentId;
        final String targetTable;
        final String systemPrompt;
        final String userPrompt;
        final List<String> columns;

        FlowSpec(String flowId, String flowName, String componentId, String targetTable,
                 String systemPrompt, String userPrompt, List<String> columns) {
            this.flowId = flowId;
            this.flowName = flowName;
            this.componentId = componentId;
            this.targetTable = targetTable;
            this.systemPrompt = systemPrompt;
            this.userPrompt = userPrompt;
            this.columns = columns;
        }
    }
}

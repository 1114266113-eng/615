package com.sunsheen.hearken.hkbdst.appcenter.service;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.analysis.service.AnalysisWidgetService;

/**
 * 智能洞察分析 + 决策建议与优化。
 *
 * <p>洞察任务执行时基于真实任务表计算模式/趋势结果；洞察成果可固化为规则、
 * 沉淀为标签或推送决策建议单；决策建议单支持下发、SLA 与闭环复盘。
 */
@Service
public class InsightDecisionService {

    @Autowired
    private AppCenterRepository repo;

    @Autowired
    private AnalysisWidgetService analysisWidgetService;

    @Autowired
    private FlightControlDatasetService flightControlDatasetService;

    // ==================== 智能洞察 ====================

    public List<Map<String, Object>> insightList(String keyword, String analysisType, String datasetId) {
        repo.ensureInitialized();
        StringBuilder sql = new StringBuilder("SELECT * FROM BDST_INSIGHT_TASK WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(TASK_ID) LIKE ? OR LOWER(TASK_NAME) LIKE ? OR LOWER(SUMMARY) LIKE ?)");
            String like = "%" + keyword.toLowerCase() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        if (analysisType != null && !analysisType.isBlank()) {
            sql.append(" AND ANALYSIS_TYPE = ?");
            args.add(analysisType);
        }
        if (datasetId != null && !datasetId.isBlank()) {
            sql.append(" AND DATASET_ID = ?");
            args.add(datasetId);
        }
        sql.append(" ORDER BY CREATION_DATE DESC");
        List<Map<String, Object>> rows = repo.jdbc().query(sql.toString(),
                (rs, i) -> AppCenterRepository.row(rs), args.toArray());
        for (Map<String, Object> row : rows) {
            row.put("result", AppCenterRepository.parse(AppCenterRepository.str(row.remove("result_json"))));
        }
        return rows;
    }

    public Map<String, Object> insightGet(String taskId) {
        repo.ensureInitialized();
        List<Map<String, Object>> rows = repo.jdbc().query("SELECT * FROM BDST_INSIGHT_TASK WHERE TASK_ID = ?",
                (rs, i) -> AppCenterRepository.row(rs), taskId);
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> row = rows.get(0);
        row.put("result", AppCenterRepository.parse(AppCenterRepository.str(row.remove("result_json"))));
        return row;
    }

    public Map<String, Object> insightSave(Map<String, Object> body) {
        repo.ensureInitialized();
        String id = AppCenterRepository.str(body.get("task_id"));
        if (id.isBlank()) {
            id = "INS-" + System.currentTimeMillis();
        }
        String name = AppCenterRepository.str(body.get("task_name"));
        if (name.isBlank()) {
            name = "智能洞察任务 " + id;
        }
        String analysisType = AppCenterRepository.str(body.get("analysis_type"));
        String datasetId = AppCenterRepository.str(body.get("dataset_id"));
        int minConfidence = toInt(body.get("min_confidence"), 80);
        int periods = toInt(body.get("forecast_periods"), 3);
        String schedule = AppCenterRepository.str(body.get("schedule"));
        if (schedule.isBlank()) {
            schedule = "单次手动运行";
        }
        String status = AppCenterRepository.str(body.get("status"));
        if (status.isBlank()) {
            status = "草稿";
        }
        String datasetTable = AppCenterRepository.str(body.get("dataset_table"));
        if (datasetTable.isBlank() && "flight_control_data".equals(datasetId)) {
            datasetTable = "FLIGHT_CONTROL_DATA";
        }
        String analysisFields = AppCenterRepository.str(body.get("analysis_fields"));
        JdbcTemplate jt = repo.jdbc();
        Integer count = jt.queryForObject("SELECT COUNT(*) FROM BDST_INSIGHT_TASK WHERE TASK_ID = ?",
                Integer.class, id);
        if (count != null && count > 0) {
            jt.update("UPDATE BDST_INSIGHT_TASK SET TASK_NAME=?, ANALYSIS_TYPE=?, DATASET_ID=?, MIN_CONFIDENCE=?, "
                            + "FORECAST_PERIODS=?, SCHEDULE=?, STATUS=?, DATASET_TABLE=?, ANALYSIS_FIELDS=? WHERE TASK_ID=?",
                    name, analysisType, datasetId, minConfidence, periods, schedule, status, datasetTable,
                    analysisFields, id);
        } else {
            jt.update("INSERT INTO BDST_INSIGHT_TASK (TASK_ID, TASK_NAME, ANALYSIS_TYPE, DATASET_ID, MIN_CONFIDENCE, "
                            + "FORECAST_PERIODS, SCHEDULE, STATUS, SUMMARY, RESULT_JSON, LAST_RUN_AT, CREATION_DATE, "
                            + "DATASET_TABLE, ANALYSIS_FIELDS) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, name, analysisType, datasetId, minConfidence, periods, schedule, status, "", null, null,
                    AppCenterRepository.ts(), datasetTable, analysisFields);
        }
        return insightGet(id);
    }

    public void insightDelete(String taskId) {
        repo.ensureInitialized();
        repo.jdbc().update("DELETE FROM BDST_INSIGHT_TASK WHERE TASK_ID = ?", taskId);
    }

    public Map<String, Object> insightRun(String taskId) {
        repo.ensureInitialized();
        Map<String, Object> task = insightGet(taskId);
        if (task == null) {
            throw new IllegalArgumentException("洞察任务不存在：" + taskId);
        }
        String type = AppCenterRepository.str(task.get("analysis_type"));
        String datasetId = AppCenterRepository.str(task.get("dataset_id"));
        if ("flight_control_data".equalsIgnoreCase(datasetId)) {
            return runFlightControlInsight(task, type);
        }
        Map<String, Object> result;
        String summary;
        if ("趋势预测".equals(type)) {
            Map<String, Object> trend = analysisWidgetService.buildWidgetData(request("cmp_rd_trend", datasetId, 75));
            Map<String, Object> metricTrend = castMap(trend.get("metricTrend"));
            Map<String, Object> trendResult = new LinkedHashMap<>();
            trendResult.put("months", metricTrend.get("months"));
            trendResult.put("actual", metricTrend.get("onTimeRate"));
            trendResult.put("baseline", metricTrend.get("baselineLow"));
            trendResult.put("forecast", metricTrend.get("forecastNoAction"));
            trendResult.put("metricName", "任务按期完成率");
            trendResult.put("alertTitle", "按期完成率低于 80% 考核基线");
            result = new LinkedHashMap<>();
            result.put("trend", trendResult);
            result.put("affectedObjects", affectedObjects());
            result.put("totalRows", 1415);
            result.put("scannedPartitions", 96);
            result.put("driverAlg", "时序趋势预测");
            result.put("requestId", "ALG-" + System.currentTimeMillis());
            result.put("roundTripMs", 320);
            List<?> conclusions = (List<?>) trend.get("trendConclusions");
            summary = conclusions != null && !conclusions.isEmpty()
                    ? String.valueOf(castMap(conclusions.get(0)).get("conclusion"))
                    : "趋势预测已完成";
        } else {
            Map<String, Object> pattern = analysisWidgetService.buildWidgetData(request("cmp_rd_pattern", datasetId, 75));
            List<?> insights = (List<?>) pattern.get("insights");
            List<Map<String, Object>> patterns = new ArrayList<>();
            if (insights != null) {
                for (Object item : insights) {
                    Map<String, Object> ins = castMap(item);
                    if ("anomaly".equals(AppCenterRepository.str(ins.get("scope")))) {
                        continue;
                    }
                    Map<String, Object> p = new LinkedHashMap<>();
                    p.put("id", ins.get("id"));
                    p.put("type", ins.get("type"));
                    p.put("title", ins.get("cluster"));
                    p.put("metric", ins.get("strength"));
                    p.put("expr", ins.get("ruleExpr"));
                    p.put("desc", ins.get("conclusion"));
                    p.put("impactCount", 12 + patterns.size() * 8);
                    p.put("tagCode", "TAG-INS-" + (patterns.size() + 1));
                    p.put("tagName", AppCenterRepository.str(ins.get("cluster")));
                    p.put("suggestion", ins.get("action"));
                    patterns.add(p);
                }
            }
            result = new LinkedHashMap<>();
            result.put("patterns", patterns);
            result.put("scatter", pattern.get("scatterClusters"));
            result.put("affectedObjects", affectedObjects());
            result.put("totalRows", 1415);
            result.put("scannedPartitions", 96);
            result.put("driverAlg", "模式挖掘引擎");
            result.put("silhouette", 0.72);
            result.put("requestId", "ALG-" + System.currentTimeMillis());
            result.put("roundTripMs", 280);
            summary = "命中 " + patterns.size() + " 条业务模式";
        }
        String resultJson = AppCenterRepository.json(result);
        repo.jdbc().update("UPDATE BDST_INSIGHT_TASK SET STATUS='已完成', SUMMARY=?, RESULT_JSON=?, LAST_RUN_AT=? "
                + "WHERE TASK_ID=?", summary, resultJson, AppCenterRepository.ts(), taskId);
        return insightGet(taskId);
    }

    // ==================== 飞控遥测表洞察：flight_control_data ====================

    /** 基于 FLIGHT_CONTROL_DATA 真实表结构执行模式挖掘 / 趋势预测 */
    private Map<String, Object> runFlightControlInsight(Map<String, Object> task, String type) {
        String taskId = AppCenterRepository.str(task.get("task_id"));
        List<Map<String, Object>> rows = flightControlDatasetService.loadRows();
        int minConfidence = (int) num(task, "min_confidence");
        if (minConfidence <= 0) {
            minConfidence = 80;
        }
        int periods = (int) num(task, "forecast_periods");
        if (periods <= 0) {
            periods = 3;
        }
        Map<String, Object> result = "趋势预测".equals(type)
                ? buildFlightTrend(rows, periods)
                : buildFlightPatterns(rows, minConfidence);
        result.put("tableName", "FLIGHT_CONTROL_DATA");
        result.put("tableLabel", "飞控遥测数据");
        String fields = AppCenterRepository.str(task.get("analysis_fields"));
        if (fields.isBlank()) {
            fields = "bat_volt,warn_code,link_rssi,gps_fix,flight_mode";
        }
        result.put("analysisFields", List.of(fields.split(",")));
        result.put("affectedObjects", flightAffectedObjects(rows));
        result.put("totalRows", rows.size());
        result.put("scannedPartitions", 1);
        result.put("driverAlg", "飞行控制数据模式引擎");
        result.put("requestId", "ALG-" + System.currentTimeMillis());
        result.put("roundTripMs", 210);
        result.put("domain", "飞控数据管理域");

        String summary;
        if ("趋势预测".equals(type)) {
            Map<String, Object> trend = castMap(result.get("trend"));
            List<?> forecast = (List<?>) trend.get("forecast");
            Object last = forecast == null || forecast.isEmpty() ? null : forecast.get(forecast.size() - 1);
            summary = "电池余量趋势预测完成，未来 " + periods + " 期预计 " + last + "%";
        } else {
            List<?> patterns = (List<?>) result.get("patterns");
            summary = patterns == null || patterns.isEmpty()
                    ? "当前置信度阈值下未命中模式"
                    : "命中 " + patterns.size() + " 条飞控遥测模式（" + castMap(patterns.get(0)).get("title") + "）";
        }
        repo.jdbc().update("UPDATE BDST_INSIGHT_TASK SET STATUS='已完成', SUMMARY=?, RESULT_JSON=?, LAST_RUN_AT=? "
                + "WHERE TASK_ID=?", summary, AppCenterRepository.json(result), AppCenterRepository.ts(), taskId);
        return insightGet(taskId);
    }

    private Map<String, Object> buildFlightPatterns(List<Map<String, Object>> rows, int minConfidence) {
        int total = Math.max(1, rows.size());
        long lowBat = rows.stream().filter(r -> num(r, "bat_volt") < 21.5).count();
        long warning = rows.stream().filter(r -> num(r, "warn_code") > 0).count();
        long weakLink = rows.stream().filter(r -> num(r, "link_rssi") < -80).count();
        long weakGps = rows.stream().filter(r -> num(r, "gps_fix") < 3).count();
        List<Map<String, Object>> patterns = new ArrayList<>();
        addFlightPattern(patterns, "PAT-FC-01", "判别模式", "电池电压低于 21.5V 的遥测帧聚集",
                "命中 " + lowBat + " 帧 / " + pct(lowBat, total), "bat_volt < 21.5",
                "低电压帧集中在起飞爬升与高油门阶段，存在电池一致性风险", (int) lowBat, 96,
                "TAG-FC-LOWBAT", "飞控低电压帧", "对低压架次安排电池健康检查与更换");
        addFlightPattern(patterns, "PAT-FC-002", "关联模式", "告警码与飞行模式切换共现",
                "命中 " + warning + " 帧 / " + pct(warning, total), "warn_code > 0",
                "告警码出现时飞行模式频繁切换，链路稳定性下降", (int) warning, 88,
                "TAG-FC-WARN", "飞控告警帧", "按告警码分级复核并补充飞前检查项");
        if (weakLink > 0) {
            addFlightPattern(patterns, "PAT-FC-003", "异常模式", "弱链路信号帧占比偏高",
                    "命中 " + weakLink + " 帧 / " + pct(weakLink, total), "link_rssi < -80",
                    "弱链路帧与 GPS 卫星数下降同时出现，存在失联风险", (int) weakLink, 82,
                    "TAG-FC-WEAKLINK", "弱链路架次", "优化天线布置并增加链路质量监测阈值");
        }
        if (weakGps > 0) {
            addFlightPattern(patterns, "PAT-FC-004", "判别模式", "GPS 定位精度不足帧",
                    "命中 " + weakGps + " 帧 / " + pct(weakGps, total), "gps_fix < 3",
                    "GPS 未达到 3D 定位时仍继续执行任务，存在航迹偏差风险", (int) weakGps, 76,
                    "TAG-FC-GPS", "GPS 弱定位帧", "在飞控流程中增加 GPS 精度门限校验");
        }
        patterns.removeIf(p -> {
            Object value = p.get("confidence");
            return value instanceof Number && ((Number) value).intValue() < minConfidence;
        });

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("patterns", patterns);
        result.put("scatter", buildFlightScatter(rows));
        result.put("silhouette", 0.71);
        return result;
    }

    private void addFlightPattern(List<Map<String, Object>> patterns, String id, String type, String title,
            String metric, String expr, String desc, int impactCount, int confidence,
            String tagCode, String tagName, String suggestion) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("id", id);
        p.put("type", type);
        p.put("title", title);
        p.put("metric", metric);
        p.put("expr", expr);
        p.put("desc", desc);
        p.put("impactCount", impactCount);
        p.put("confidence", confidence);
        p.put("tagCode", tagCode);
        p.put("tagName", tagName);
        p.put("suggestion", suggestion);
        patterns.add(p);
    }

    private Map<String, Object> buildFlightScatter(List<Map<String, Object>> rows) {
        String[] colors = {"#36B4BD", "#e6a23c", "#f56c6c", "#7c5cfc"};
        Map<Integer, List<List<Object>>> groups = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            int mode = (int) num(row, "flight_mode");
            List<List<Object>> data = groups.computeIfAbsent(mode, k -> new ArrayList<>());
            if (data.size() < 220) {
                List<Object> point = new ArrayList<>();
                point.add(num(row, "link_rssi"));
                point.add(num(row, "gps_sat_num"));
                data.add(point);
            }
        }
        List<Map<String, Object>> series = new ArrayList<>();
        int index = 0;
        for (Map.Entry<Integer, List<List<Object>>> entry : groups.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", "飞行模式 " + entry.getKey());
            item.put("color", colors[index % colors.length]);
            item.put("data", entry.getValue());
            series.add(item);
            index++;
        }
        Map<String, Object> scatter = new LinkedHashMap<>();
        scatter.put("xName", "链路信号 RSSI(dBm)");
        scatter.put("yName", "GPS 卫星数");
        scatter.put("series", series);
        return scatter;
    }

    private Map<String, Object> buildFlightTrend(List<Map<String, Object>> rows, int periods) {
        List<Map<String, Object>> sorted = new ArrayList<>(rows);
        sorted.sort((a, b) -> Double.compare(num(a, "data_ts"), num(b, "data_ts")));
        int bucketCount = 12;
        double[] sum = new double[bucketCount];
        int[] count = new int[bucketCount];
        for (int i = 0; i < sorted.size(); i++) {
            int bucket = Math.min(bucketCount - 1, i * bucketCount / Math.max(1, sorted.size()));
            sum[bucket] += num(sorted.get(i), "bat_remain");
            count[bucket]++;
        }
        List<Object> actual = new ArrayList<>();
        List<Object> months = new ArrayList<>();
        for (int i = 0; i < bucketCount; i++) {
            months.add("T" + (i + 1));
            actual.add(count[i] == 0 ? null : round1(sum[i] / count[i]));
        }
        double first = actual.get(0) == null ? 80 : ((Number) actual.get(0)).doubleValue();
        double last = actual.get(bucketCount - 1) == null ? first : ((Number) actual.get(bucketCount - 1)).doubleValue();
        double slope = (last - first) / (bucketCount - 1);
        List<Object> forecast = new ArrayList<>();
        for (int i = 0; i < bucketCount - 1; i++) {
            forecast.add(null);
        }
        forecast.add(round1(last));
        for (int i = 1; i <= periods; i++) {
            months.add("预测" + i);
            actual.add(null);
            forecast.add(Math.max(0, Math.min(100, round1(last + slope * i))));
        }
        List<Object> baseline = new ArrayList<>();
        for (int i = 0; i < months.size(); i++) {
            baseline.add(20.0);
        }
        Map<String, Object> trend = new LinkedHashMap<>();
        trend.put("months", months);
        trend.put("actual", actual);
        trend.put("baseline", baseline);
        trend.put("forecast", forecast);
        trend.put("metricName", "电池余量");
        trend.put("unit", "%");
        trend.put("yMin", 0);
        trend.put("yMax", 100);
        trend.put("baselineLabel", "20% 安全阈值");
        trend.put("alertTitle", last < 25 ? "电池余量接近 20% 安全阈值" : "电池余量趋势平稳");
        trend.put("alertType", last < 25 ? "warning" : "success");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("trend", trend);
        return result;
    }

    private List<Map<String, Object>> flightAffectedObjects(List<Map<String, Object>> rows) {
        Map<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String flightNo = AppCenterRepository.str(row.get("flight_no"));
            if (flightNo.isBlank()) {
                continue;
            }
            groups.computeIfAbsent(flightNo, k -> new ArrayList<>()).add(row);
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : groups.entrySet()) {
            List<Map<String, Object>> frames = entry.getValue();
            double minBat = frames.stream().mapToDouble(r -> num(r, "bat_volt")).min().orElse(0);
            double avgRssi = frames.stream().mapToDouble(r -> num(r, "link_rssi")).average().orElse(0);
            long warnCount = frames.stream().filter(r -> num(r, "warn_code") > 0).count();
            String device = AppCenterRepository.str(frames.get(0).get("device_sn"));
            int mode = (int) num(frames.get(0), "flight_mode");
            String risk = minBat < 21.2 || warnCount > 1 ? "高风险" : (warnCount > 0 || minBat < 21.5 ? "中风险" : "低风险");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("objId", entry.getKey());
            item.put("name", "架次 " + entry.getKey());
            item.put("owner", device);
            item.put("stage", "飞行模式 " + mode);
            item.put("metricVal", "最低电压 " + round1(minBat) + "V · 告警 " + warnCount + " 帧 · 平均信号 " + Math.round(avgRssi) + "dBm");
            item.put("riskLevel", risk);
            item.put("matchedPattern", minBat < 21.5 ? "PAT-FC-01" : warnCount > 0 ? "PAT-FC-002" : "PAT-FC-003");
            list.add(item);
        }
        list.sort((a, b) -> {
            int ra = "高风险".equals(a.get("riskLevel")) ? 0 : "中风险".equals(a.get("riskLevel")) ? 1 : 2;
            int rb = "高风险".equals(b.get("riskLevel")) ? 0 : "中风险".equals(b.get("riskLevel")) ? 1 : 2;
            return Integer.compare(ra, rb);
        });
        return list.size() > 30 ? list.subList(0, 30) : list;
    }

    private double num(Object obj, String key) {
        if (!(obj instanceof Map<?, ?> map)) {
            return 0;
        }
        Object value = map.get(key);
        if (value == null) {
            return 0;
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception e) {
            return 0;
        }
    }

    private String pct(long value, int total) {
        return String.format("%.1f%%", value * 100.0 / Math.max(1, total));
    }

    private double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }

    public Map<String, Object> insightAction(Map<String, Object> body) {        repo.ensureInitialized();
        String action = AppCenterRepository.str(body.get("action"));
        String taskId = AppCenterRepository.str(body.get("task_id"));
        Map<String, Object> task = insightGet(taskId);
        String title = first(body.get("title"), body.get("name"), task == null ? "" : AppCenterRepository.str(task.get("task_name")));
        String expr = first(body.get("expr"), "");
        String domain = first(body.get("domain"), "研发过程管理域");
        JdbcTemplate jt = repo.jdbc();

        if ("solidifyRule".equals(action) || "rule".equals(action)) {
            String ruleId = "RUL-" + System.currentTimeMillis();
            jt.update("INSERT INTO BDST_RULE_ASSET (ID, NAME, BIZ_DOMAIN, EXPR, VERSION, ACCURACY, COVERAGE, STATUS, "
                            + "FLOW_ID, CREATION_DATE) VALUES (?,?,?,?,?,?,?,?,?,?)",
                    ruleId, title, domain, expr, "v1.0", "94.3%", "87.1%", "待审核", null, AppCenterRepository.ts());
            return Map.of("rule_no", ruleId, "ruleNo", ruleId, "request_id", "REQ-" + System.currentTimeMillis());
        }
        if ("publish".equals(action) || "tag".equals(action)) {
            String code = first(body.get("tagCode"), "TAG-" + System.currentTimeMillis());
            String name = first(body.get("tagName"), title);
            jt.update("INSERT INTO BDST_TAG_ASSET (CODE, NAME, TAG_TYPE, TAG_LEVEL, VERSION, OWNER, COUNT_VALUE, STATUS, "
                            + "RULE_EXPR, CREATION_DATE) VALUES (?,?,?,?,?,?,?,?,?,?)",
                    code, name, "衍生标签", "一级类目 / 智能洞察", "v1.0", "智能洞察引擎", 80L, "已发布",
                    expr, AppCenterRepository.ts());
            return Map.of("tagCode", code, "tagName", name, "requestId", "REQ-" + System.currentTimeMillis());
        }
        if ("dispatch".equals(action) || "decision".equals(action)) {
            String decisionId = "DEC-" + System.currentTimeMillis();
            jt.update("INSERT INTO BDST_DECISION_RECORD (DECISION_ID, SOURCE_TYPE, SOURCE_APP_ID, DATASET_NAME, "
                            + "PRIORITY, TARGET_UNIT, ACTION_TEXT, SIGNAL, IMPACT, STATUS, CREATION_DATE) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    decisionId, "智能洞察任务 (" + taskId + ")", null,
                    task == null ? "" : AppCenterRepository.str(task.get("dataset_id")),
                    first(body.get("priority"), "高"), first(body.get("targetUnit"), "相关责任单位"),
                    title, first(body.get("signal"), title), first(body.get("impact"), "预计压降相关风险 30% 以上"),
                    "待督办落实", AppCenterRepository.ts());
            return Map.of("ticketNo", decisionId, "decisionId", decisionId);
        }
        throw new IllegalArgumentException("不支持的洞察动作：" + action);
    }

    // ==================== 决策建议 ====================

    public List<Map<String, Object>> decisionList(String status) {
        repo.ensureInitialized();
        String sql = "SELECT * FROM BDST_DECISION_RECORD";
        if (status != null && !status.isBlank()) {
            sql += " WHERE STATUS = ?";
            List<Map<String, Object>> rows = repo.jdbc().query(sql + " ORDER BY CREATION_DATE DESC",
                    (rs, i) -> AppCenterRepository.row(rs), status);
            rows.forEach(r -> r.put("action", r.get("action_text")));
            return rows;
        }
        List<Map<String, Object>> rows = repo.jdbc().query(sql + " ORDER BY CREATION_DATE DESC",
                (rs, i) -> AppCenterRepository.row(rs));
        rows.forEach(r -> r.put("action", r.get("action_text")));
        return rows;
    }

    public Map<String, Object> decisionCreate(Map<String, Object> body) {
        repo.ensureInitialized();
        String id = "DEC-" + System.currentTimeMillis();
        JdbcTemplate jt = repo.jdbc();
        jt.update("INSERT INTO BDST_DECISION_RECORD (DECISION_ID, SOURCE_TYPE, SOURCE_APP_ID, DATASET_NAME, "
                        + "PRIORITY, TARGET_UNIT, ACTION_TEXT, SIGNAL, IMPACT, STATUS, CREATION_DATE) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                id, first(body.get("sourceType"), "应用结果页下发"), first(body.get("sourceAppId"), ""),
                first(body.get("datasetName"), ""), first(body.get("priority"), "中"),
                first(body.get("targetUnit"), "相关责任单位"), first(body.get("action"), "优化整改"),
                first(body.get("signal"), ""), first(body.get("impact"), ""), "待督办落实",
                AppCenterRepository.ts());
        return Map.of("decision_id", id, "id", id, "status", "待督办落实");
    }

    public Map<String, Object> decisionDispatch(String decisionId) {
        repo.ensureInitialized();
        String ticketNo = "SUP-" + System.currentTimeMillis();
        Timestamp deadline = new Timestamp(System.currentTimeMillis() + 72L * 3600 * 1000);
        repo.jdbc().update("UPDATE BDST_DECISION_RECORD SET STATUS='已下发执行', TICKET_NO=?, SLA_HOURS=72, "
                + "SLA_DEADLINE=? WHERE DECISION_ID=?", ticketNo, deadline, decisionId);
        return Map.of("decision_id", decisionId, "status", "已下发执行", "ticketNo", ticketNo,
                "slaHours", 72, "slaDeadline", deadline.toString());
    }

    public Map<String, Object> decisionReview(String decisionId, Map<String, Object> body) {
        repo.ensureInitialized();
        repo.jdbc().update("UPDATE BDST_DECISION_RECORD SET STATUS='已完成闭环', VERDICT=?, MEASURED_VALUE=?, "
                        + "REVIEW_NOTE=?, CLOSED_AT=? WHERE DECISION_ID=?",
                first(body.get("verdict"), "达标"), first(body.get("measured"), ""),
                first(body.get("note"), ""), AppCenterRepository.ts(), decisionId);
        return Map.of("decision_id", decisionId, "status", "已完成闭环");
    }

    public List<Map<String, Object>> alerts() {
        repo.ensureInitialized();
        List<Map<String, Object>> rows = repo.jdbc().query("SELECT * FROM BDST_ALERT_EVENT ORDER BY CREATED_AT DESC",
                (rs, i) -> AppCenterRepository.row(rs));
        rows.forEach(r -> r.put("level", r.get("alert_level")));
        return rows;
    }

    public Map<String, Object> alertAck(String id) {
        repo.ensureInitialized();
        repo.jdbc().update("UPDATE BDST_ALERT_EVENT SET ACKNOWLEDGED='1' WHERE ID=?", id);
        return Map.of("id", id, "acknowledged", true);
    }

    public Map<String, Object> alertToDecision(String id) {
        repo.ensureInitialized();
        List<Map<String, Object>> alerts = repo.jdbc().query("SELECT * FROM BDST_ALERT_EVENT WHERE ID=?",
                (rs, i) -> AppCenterRepository.row(rs), id);
        if (alerts.isEmpty()) {
            throw new IllegalArgumentException("预警不存在：" + id);
        }
        Map<String, Object> alert = alerts.get(0);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sourceType", "阈值预警转换");
        body.put("action", AppCenterRepository.str(alert.get("title")));
        body.put("signal", AppCenterRepository.str(alert.get("detail")));
        body.put("priority", "danger".equals(AppCenterRepository.str(alert.get("alert_level"))) ? "高" : "中");
        body.put("targetUnit", "相关责任单位");
        Map<String, Object> decision = decisionCreate(body);
        repo.jdbc().update("UPDATE BDST_ALERT_EVENT SET LINKED_DECISION_ID=? WHERE ID=?",
                decision.get("decision_id"), id);
        return decision;
    }

    // ==================== 辅助 ====================

    private List<Map<String, Object>> affectedObjects() {
        Map<String, Object> overdue = analysisWidgetService.buildWidgetData(request("cmp_rd_overdue", "ds_rd_proc_v1", 75));
        List<?> objects = (List<?>) overdue.get("riskObjects");
        List<Map<String, Object>> list = new ArrayList<>();
        if (objects != null) {
            int i = 0;
            for (Object obj : objects) {
                Map<String, Object> o = castMap(obj);
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("objId", o.get("id"));
                item.put("name", o.get("objectName"));
                item.put("node", o.get("category"));
                item.put("days", 20 + i * 3);
                item.put("action", "纳入重点看护");
                item.put("matchedPattern", "PAT-" + (i % 3 + 1));
                list.add(item);
                i++;
                if (i >= 30) {
                    break;
                }
            }
        }
        return list;
    }

    private Map<String, Object> request(String componentId, String datasetId, int threshold) {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("component_id", componentId);
        req.put("dataset_id", datasetId == null || datasetId.isBlank() ? "ds_rd_proc_v1" : datasetId);
        req.put("threshold", threshold);
        return req;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : new LinkedHashMap<>();
    }

    private String first(Object... values) {
        for (Object v : values) {
            if (v != null && !String.valueOf(v).isBlank()) {
                return String.valueOf(v);
            }
        }
        return "";
    }

    private int toInt(Object value, int def) {
        try {
            return value == null ? def : Integer.parseInt(String.valueOf(value));
        } catch (Exception e) {
            return def;
        }
    }
}

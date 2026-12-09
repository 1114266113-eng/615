package com.sunsheen.hearken.hkbdst.appcenter.service;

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
 * 数据编排流程：流程定义、发布、执行与运行结果。
 *
 * <p>当前执行引擎按流程类型（flow_type，对应组件编码）复用分析组件计算服务，
 * 从 BDST_RD_TASK 等真实业务表聚合结果，并把结果写入 BDST_DATA_FLOW_RUN。
 */
@Service
public class DataFlowService {

    @Autowired
    private AppCenterRepository repo;

    @Autowired
    private AnalysisWidgetService analysisWidgetService;

    public List<Map<String, Object>> list(String keyword) {
        repo.ensureInitialized();
        String sql = "SELECT FLOW_ID, FLOW_NAME, BIZ_DOMAIN, FLOW_TYPE, DATASET_ID, STATUS, VERSION, DESCRIPTION, "
                + "SORT_NO, CREATION_DATE, LAST_UPDATED_DATE FROM BDST_DATA_FLOW";
        if (keyword != null && !keyword.isBlank()) {
            sql += " WHERE LOWER(FLOW_NAME) LIKE ? OR LOWER(FLOW_ID) LIKE ?";
            String like = "%" + keyword.toLowerCase() + "%";
            List<Map<String, Object>> rows = repo.jdbc().query(sql + " ORDER BY SORT_NO, CREATION_DATE",
                    (rs, i) -> AppCenterRepository.row(rs), like, like);
            rows.forEach(r -> r.put("domain", r.get("biz_domain")));
            return rows;
        }
        List<Map<String, Object>> rows = repo.jdbc().query(sql + " ORDER BY SORT_NO, CREATION_DATE",
                (rs, i) -> AppCenterRepository.row(rs));
        rows.forEach(r -> r.put("domain", r.get("biz_domain")));
        return rows;
    }

    public Map<String, Object> get(String flowId) {
        repo.ensureInitialized();
        List<Map<String, Object>> rows = repo.jdbc().query(
                "SELECT * FROM BDST_DATA_FLOW WHERE FLOW_ID = ?", (rs, i) -> AppCenterRepository.row(rs), flowId);
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> row = rows.get(0);
        row.put("domain", row.get("biz_domain"));
        row.put("flow_json", AppCenterRepository.parse(AppCenterRepository.str(row.get("flow_json"))));
        row.put("output_schema_json", AppCenterRepository.parse(AppCenterRepository.str(row.get("output_schema_json"))));
        return row;
    }

    public void save(Map<String, Object> body) {
        repo.ensureInitialized();
        String flowId = AppCenterRepository.str(body.get("flow_id"));
        if (flowId.isBlank()) {
            throw new IllegalArgumentException("flow_id 不能为空");
        }
        JdbcTemplate jt = repo.jdbc();
        Integer count = jt.queryForObject("SELECT COUNT(*) FROM BDST_DATA_FLOW WHERE FLOW_ID = ?", Integer.class, flowId);
        Object flowJson = body.get("flow_json");
        String json = flowJson instanceof String ? (String) flowJson : AppCenterRepository.json(flowJson);
        String outputSchema = AppCenterRepository.json(body.get("output_schema_json"));
        if (count != null && count > 0) {
            jt.update("UPDATE BDST_DATA_FLOW SET FLOW_NAME=?, BIZ_DOMAIN=?, FLOW_TYPE=?, DATASET_ID=?, FLOW_JSON=?, "
                            + "OUTPUT_SCHEMA_JSON=?, DESCRIPTION=?, LAST_UPDATED_DATE=? WHERE FLOW_ID=?",
                    AppCenterRepository.str(body.get("flow_name")), AppCenterRepository.str(body.get("domain")),
                    AppCenterRepository.str(body.get("flow_type")), AppCenterRepository.str(body.get("dataset_id")),
                    json, outputSchema, AppCenterRepository.str(body.get("description")),
                    AppCenterRepository.ts(), flowId);
        } else {
            Integer nextSort = jt.queryForObject(
                    "SELECT COALESCE(MAX(SORT_NO), 0) + 1 FROM BDST_DATA_FLOW", Integer.class);
            jt.update("INSERT INTO BDST_DATA_FLOW (FLOW_ID, FLOW_NAME, BIZ_DOMAIN, FLOW_TYPE, DATASET_ID, FLOW_JSON, "
                            + "OUTPUT_SCHEMA_JSON, STATUS, VERSION, DESCRIPTION, SORT_NO, CREATION_DATE, LAST_UPDATED_DATE) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    flowId, AppCenterRepository.str(body.get("flow_name")), AppCenterRepository.str(body.get("domain")),
                    AppCenterRepository.str(body.get("flow_type")), AppCenterRepository.str(body.get("dataset_id")),
                    json, outputSchema, "草稿", "v1.0", AppCenterRepository.str(body.get("description")),
                    nextSort == null ? 1 : nextSort,
                    AppCenterRepository.ts(), AppCenterRepository.ts());
        }
    }

    /** 删除流程及其运行记录 */
    public void delete(String flowId) {
        repo.ensureInitialized();
        if (flowId == null || flowId.isBlank()) {
            throw new IllegalArgumentException("flow_id 不能为空");
        }
        JdbcTemplate jt = repo.jdbc();
        jt.update("DELETE FROM BDST_DATA_FLOW_RUN WHERE FLOW_ID = ?", flowId.trim());
        jt.update("DELETE FROM BDST_DATA_FLOW WHERE FLOW_ID = ?", flowId.trim());
    }

    /** 按前端拖拽后的顺序保存流程排序 */
    public void reorder(List<String> flowIds) {
        repo.ensureInitialized();
        if (flowIds == null || flowIds.isEmpty()) {
            return;
        }
        JdbcTemplate jt = repo.jdbc();
        for (int i = 0; i < flowIds.size(); i++) {
            jt.update("UPDATE BDST_DATA_FLOW SET SORT_NO = ? WHERE FLOW_ID = ?", i + 1, flowIds.get(i));
        }
    }

    /** 定时任务配置写回 BDST_DATA_FLOW.cycle/cron/concurrency/timeout_min/retry_count */
    public void updateSchedule(String flowId, String cycle, String cron, String concurrency,
                               Integer timeoutMin, Integer retryCount) {
        repo.ensureInitialized();
        JdbcTemplate jt = repo.jdbc();
        jt.update("UPDATE BDST_DATA_FLOW SET CYCLE=?, CRON=?, CONCURRENCY=?, TIMEOUT_MIN=?, RETRY_COUNT=?, LAST_UPDATED_DATE=? WHERE FLOW_ID=?",
                cycle, cron, concurrency, timeoutMin, retryCount, AppCenterRepository.ts(), flowId);
    }

    public Map<String, Object> publish(String flowId) {
        repo.ensureInitialized();
        JdbcTemplate jt = repo.jdbc();
        List<Map<String, Object>> rows = jt.query("SELECT * FROM BDST_DATA_FLOW WHERE FLOW_ID = ?",
                (rs, i) -> AppCenterRepository.row(rs), flowId);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("流程不存在：" + flowId);
        }
        Map<String, Object> row = rows.get(0);
        String version = bumpVersion(AppCenterRepository.str(row.get("version")));
        jt.update("UPDATE BDST_DATA_FLOW SET STATUS='已发布', VERSION=?, LAST_UPDATED_DATE=? WHERE FLOW_ID=?",
                version, AppCenterRepository.ts(), flowId);
        return Map.of("flow_id", flowId, "status", "已发布", "version", version);
    }

    public Map<String, Object> execute(String flowId, Map<String, Object> params) {
        repo.ensureInitialized();
        Map<String, Object> flow = get(flowId);
        if (flow == null) {
            throw new IllegalArgumentException("流程不存在：" + flowId);
        }
        String componentId = AppCenterRepository.str(flow.get("flow_type"));
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("component_id", componentId);
        request.put("dataset_id", params.getOrDefault("dataset_id",
                params.getOrDefault("datasetId", flow.get("dataset_id"))));
        request.put("threshold", params.getOrDefault("threshold", 75));
        request.put("sort_by", params.getOrDefault("sort_by", params.getOrDefault("sortBy", "riskScore")));
        Map<String, Object> result = analysisWidgetService.buildWidgetData(request);
        int rowCount = countRows(result);
        String runId = recordRun(flowId, params, result, rowCount, "成功", null);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("run_id", runId);
        out.put("flow_id", flowId);
        out.put("flow_version", flow.get("version"));
        out.put("component_id", componentId);
        out.put("row_count", rowCount);
        out.put("result", result);
        return out;
    }

    /** 记录一次流程运行结果（试运行 / 页面编排执行），返回运行编号 */
    public String recordRun(String flowId, Map<String, Object> params, Object result, int rowCount,
                            String status, String errorMsg) {
        repo.ensureInitialized();
        Map<String, Object> flow = get(flowId);
        Object datasetValue = params == null ? null
                : params.getOrDefault("dataset_id", params.get("datasetId"));
        String datasetId = datasetValue == null
                ? (flow == null ? "" : AppCenterRepository.str(flow.get("dataset_id")))
                : AppCenterRepository.str(datasetValue);
        String runId = "RUN-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 6);
        repo.jdbc().update("INSERT INTO BDST_DATA_FLOW_RUN (RUN_ID, FLOW_ID, FLOW_VERSION, DATASET_ID, PARAMS_JSON, "
                        + "STATUS, RESULT_JSON, ROW_COUNT, STARTED_AT, FINISHED_AT, ERROR_MSG) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                runId, flowId, flow == null ? "" : flow.get("version"), datasetId,
                AppCenterRepository.json(params), status, AppCenterRepository.json(result), rowCount,
                AppCenterRepository.ts(), AppCenterRepository.ts(), errorMsg);
        return runId;
    }

    public List<Map<String, Object>> runs(String flowId) {
        repo.ensureInitialized();
        return repo.jdbc().query("SELECT RUN_ID, FLOW_ID, FLOW_VERSION, DATASET_ID, STATUS, ROW_COUNT, "
                        + "STARTED_AT, FINISHED_AT, ERROR_MSG FROM BDST_DATA_FLOW_RUN WHERE FLOW_ID = ? "
                        + "ORDER BY STARTED_AT DESC",
                (rs, i) -> AppCenterRepository.row(rs), flowId);
    }

    public Map<String, Object> runResult(String runId) {
        repo.ensureInitialized();
        List<Map<String, Object>> rows = repo.jdbc().query("SELECT * FROM BDST_DATA_FLOW_RUN WHERE RUN_ID = ?",
                (rs, i) -> AppCenterRepository.row(rs), runId);
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> row = rows.get(0);
        return AppCenterRepository.parse(AppCenterRepository.str(row.get("result_json")));
    }

    private int countRows(Map<String, Object> result) {
        Object risk = result.get("riskObjects");
        if (risk instanceof List<?> list) {
            return list.size();
        }
        Object blocks = result.get("blocks");
        if (blocks instanceof List<?> list && !list.isEmpty()) {
            return list.size();
        }
        Object trend = result.get("metricTrend");
        if (trend instanceof Map<?, ?> map) {
            Object months = map.get("months");
            return months instanceof List<?> list ? list.size() : 0;
        }
        return 1;
    }

    private String bumpVersion(String version) {
        try {
            String v = version == null || version.isBlank() ? "v1.0" : version.trim();
            String num = v.startsWith("v") ? v.substring(1) : v;
            double value = Double.parseDouble(num);
            return String.format("v%.1f", Math.round((value + 0.1) * 10) / 10.0);
        } catch (Exception e) {
            return "v1.1";
        }
    }
}

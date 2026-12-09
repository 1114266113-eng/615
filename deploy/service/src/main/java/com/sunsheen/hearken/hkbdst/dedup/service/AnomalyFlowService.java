package com.sunsheen.hearken.hkbdst.dedup.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

/**
 * 异常检测规则存储服务（BDST_ANOMALY_FLOW，库 hkbdst_db）。
 */
@Service
public class AnomalyFlowService {

    private static final Logger log = LoggerFactory.getLogger(AnomalyFlowService.class);

    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";

    public static final String STATUS_DRAFT = "00";
    public static final String STATUS_EXECUTED = "20";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    public void save(Map<String, Object> flow) {
        String flowId = str(flow.get("flow_id"));
        if (flowId.isEmpty()) {
            flowId = "ad_" + System.currentTimeMillis();
        }
        JdbcTemplate jt = jdbc();
        Integer count = jt.queryForObject(
                "SELECT COUNT(*) FROM BDST_ANOMALY_FLOW WHERE FLOW_ID = ?", Integer.class, flowId);
        String now = now();
        if (count != null && count > 0) {
            jt.update("UPDATE BDST_ANOMALY_FLOW SET FLOW_NAME=?, DESCRIPTION=?, DATASET_ID=?, DATASET_NAME=?, "
                            + "DETECT_TYPE=?, FIELD_CODE=?, FIELD_NAME=?, PARAM_JSON=?, FLOW_JSON=?, "
                            + "LAST_UPDATED_DATE=? WHERE FLOW_ID=?",
                    str(flow.get("flow_name")), str(flow.get("description")), str(flow.get("dataset_id")),
                    str(flow.get("dataset_name")), str(flow.get("detect_type")), str(flow.get("field_code")),
                    str(flow.get("field_name")), str(flow.get("param_json")), str(flow.get("flow_json")),
                    now, flowId);
        } else {
            jt.update("INSERT INTO BDST_ANOMALY_FLOW (FLOW_ID, FLOW_NAME, DESCRIPTION, DATASET_ID, DATASET_NAME, "
                            + "DETECT_TYPE, FIELD_CODE, FIELD_NAME, PARAM_JSON, FLOW_JSON, STATUS, CREATION_DATE, "
                            + "LAST_UPDATED_DATE) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    flowId, str(flow.get("flow_name")), str(flow.get("description")), str(flow.get("dataset_id")),
                    str(flow.get("dataset_name")), str(flow.get("detect_type")), str(flow.get("field_code")),
                    str(flow.get("field_name")), str(flow.get("param_json")), str(flow.get("flow_json")),
                    STATUS_DRAFT, now, now);
        }
        flow.put("flow_id", flowId);
        log.info("异常检测规则已保存 flowId={}, name={}", flowId, flow.get("flow_name"));
    }

    public List<Map<String, Object>> list() {
        return jdbc().queryForList(
                        "SELECT FLOW_ID, FLOW_NAME, DESCRIPTION, DATASET_ID, DATASET_NAME, DETECT_TYPE, "
                                + "FIELD_CODE, FIELD_NAME, PARAM_JSON, STATUS, RESULT_TABLE, ROW_COUNT, "
                                + "ANOMALY_COUNT, LAST_EXECUTE_TIME, CREATION_DATE, LAST_UPDATED_DATE "
                                + "FROM BDST_ANOMALY_FLOW ORDER BY LAST_UPDATED_DATE DESC")
                .stream().map(this::lowerKeys).toList();
    }

    public Map<String, Object> get(String flowId) {
        List<Map<String, Object>> rows = jdbc().queryForList(
                "SELECT * FROM BDST_ANOMALY_FLOW WHERE FLOW_ID = ?", flowId);
        return rows.isEmpty() ? null : lowerKeys(rows.get(0));
    }

    public void delete(String flowId) {
        jdbc().update("DELETE FROM BDST_ANOMALY_FLOW WHERE FLOW_ID = ?", flowId);
    }

    public void markExecuted(String flowId, String resultTable, long rowCount, long anomalyCount) {
        String now = now();
        jdbc().update("UPDATE BDST_ANOMALY_FLOW SET STATUS=?, RESULT_TABLE=?, ROW_COUNT=?, ANOMALY_COUNT=?, "
                        + "LAST_EXECUTE_TIME=?, LAST_UPDATED_DATE=? WHERE FLOW_ID=?",
                STATUS_EXECUTED, resultTable, rowCount, anomalyCount, now, now, flowId);
    }

    private DataSource bizDataSource() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = find(all, BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = find(all, DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到新库业务主库数据源[name=" + BIZ_PERSISTENCE_UNIT + "]");
        }
        return ds;
    }

    private DataSource find(Map<String, DataSource> all, String name) {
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

    private String str(Object value) {
        return value == null ? "" : value.toString();
    }

    private String now() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }
}

package com.sunsheen.hearken.hkbdst.dedup.service;

import java.sql.Clob;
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
 * 数据去重流程存储服务。
 *
 * <p>流程定义保存在新库 hkbdst_db 的 BDST_DEDUP_FLOW 表：
 * Key、名称、说明、节点连线 JSON 及清洗节点摘要（资料集、去重策略、保留策略）。
 */
@Service
public class DedupFlowService {

    private static final Logger logger = LoggerFactory.getLogger(DedupFlowService.class);

    /** 新库业务主库持久化单元名 */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    /** 系统主库持久化单元名，作为回退 */
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    /** 状态：草稿 */
    public static final String STATUS_DRAFT = "00";
    /** 状态：已执行 */
    public static final String STATUS_EXECUTED = "20";

    /** 数据去重流程表 */
    public static final String FLOW_TABLE = "BDST_DEDUP_FLOW";
    /** 数据加工流程表 */
    public static final String PROCESS_FLOW_TABLE = "BDST_PROCESS_FLOW";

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

    /**
     * 保存或更新流程定义。
     */
    public void save(Map<String, Object> flow) {
        saveTo(FLOW_TABLE, flow);
    }

    /**
     * 保存或更新指定流程表的流程定义（数据去重 / 数据加工各自独立一张流程表）。
     */
    public void saveTo(String table, Map<String, Object> flow) {
        String flowId = str(flow.get("flow_id"));
        if (flowId.isEmpty()) {
            throw new RuntimeException("flow_id 不能为空");
        }
        JdbcTemplate jt = jdbc();
        Integer count = jt.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE FLOW_ID = ?", Integer.class, flowId);
        String now = now();
        if (count != null && count > 0) {
            jt.update("UPDATE " + table + " SET FLOW_NAME=?, DESCRIPTION=?, FLOW_JSON=?, "
                            + "DATASET_ID=?, DATASET_NAME=?, DEDUP_STRATEGY=?, DEDUP_FIELDS=?, "
                            + "KEEP_STRATEGY=?, LAST_UPDATED_DATE=? WHERE FLOW_ID=?",
                    str(flow.get("flow_name")), str(flow.get("description")), str(flow.get("flow_json")),
                    str(flow.get("dataset_id")), str(flow.get("dataset_name")),
                    str(flow.get("dedup_strategy")), str(flow.get("dedup_fields")),
                    str(flow.get("keep_strategy")), now, flowId);
        } else {
            jt.update("INSERT INTO " + table + " (FLOW_ID, FLOW_NAME, DESCRIPTION, FLOW_JSON, "
                            + "DATASET_ID, DATASET_NAME, DEDUP_STRATEGY, DEDUP_FIELDS, KEEP_STRATEGY, "
                            + "STATUS, CREATION_DATE, LAST_UPDATED_DATE) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                    flowId, str(flow.get("flow_name")), str(flow.get("description")), str(flow.get("flow_json")),
                    str(flow.get("dataset_id")), str(flow.get("dataset_name")),
                    str(flow.get("dedup_strategy")), str(flow.get("dedup_fields")),
                    str(flow.get("keep_strategy")), STATUS_DRAFT, now, now);
        }
        logger.info("流程已保存 table={}, flowId={}, name={}", table, flowId, flow.get("flow_name"));
    }

    /**
     * 查询流程列表（不包含流程 JSON 大字段）。
     */
    public List<Map<String, Object>> list() {
        return listFrom(FLOW_TABLE);
    }

    /** 查询指定流程表的流程列表 */
    public List<Map<String, Object>> listFrom(String table) {
        List<Map<String, Object>> rows = jdbc().queryForList(
                "SELECT FLOW_ID, FLOW_NAME, DESCRIPTION, DATASET_ID, DATASET_NAME, DEDUP_STRATEGY, "
                        + "DEDUP_FIELDS, KEEP_STRATEGY, CLEAN_TABLE, ROW_COUNT, STATUS, "
                        + "LAST_EXECUTE_TIME, CREATION_DATE, LAST_UPDATED_DATE "
                        + "FROM " + table + " ORDER BY LAST_UPDATED_DATE DESC");
        return rows.stream().map(this::lowerKeys).toList();
    }

    /**
     * 按 flowId 查询流程（含流程 JSON）。
     */
    public Map<String, Object> get(String flowId) {
        return getFrom(FLOW_TABLE, flowId);
    }

    /** 按 flowId 查询指定流程表的流程（含流程 JSON） */
    public Map<String, Object> getFrom(String table, String flowId) {
        List<Map<String, Object>> rows = jdbc().queryForList(
                "SELECT FLOW_ID, FLOW_NAME, DESCRIPTION, FLOW_JSON, DATASET_ID, DATASET_NAME, "
                        + "DEDUP_STRATEGY, DEDUP_FIELDS, KEEP_STRATEGY, CLEAN_TABLE, ROW_COUNT, STATUS "
                        + "FROM " + table + " WHERE FLOW_ID = ?", flowId);
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> row = rows.get(0);
        Map<String, Object> result = lowerKeys(row);
        Object json = row.get("FLOW_JSON");
        if (json instanceof Clob clob) {
            try {
                result.put("flow_json", clob.getSubString(1, (int) clob.length()));
            } catch (Exception e) {
                logger.warn("读取流程JSON失败 flowId={}", flowId, e);
                result.put("flow_json", "");
            }
        }
        return result;
    }

    /**
     * 删除流程定义。
     */
    public void delete(String flowId) {
        deleteFrom(FLOW_TABLE, flowId);
    }

    /** 删除指定流程表的流程定义 */
    public void deleteFrom(String table, String flowId) {
        if (flowId == null || flowId.trim().isEmpty()) {
            throw new RuntimeException("flow_id 不能为空");
        }
        jdbc().update("DELETE FROM " + table + " WHERE FLOW_ID = ?", flowId.trim());
        logger.info("流程已删除 table={}, flowId={}", table, flowId);
    }

    /**
     * 执行完成后回写清洗结果信息。
     */
    public void markExecuted(String flowId, String cleanTable, long rowCount) {
        markExecutedIn(FLOW_TABLE, flowId, cleanTable, rowCount);
    }

    /** 执行完成后回写指定流程表的结果信息 */
    public void markExecutedIn(String table, String flowId, String cleanTable, long rowCount) {
        String now = now();
        jdbc().update("UPDATE " + table + " SET STATUS=?, CLEAN_TABLE=?, ROW_COUNT=?, "
                        + "LAST_EXECUTE_TIME=?, LAST_UPDATED_DATE=? WHERE FLOW_ID=?",
                STATUS_EXECUTED, cleanTable, rowCount, now, now, flowId);
    }

    private Map<String, Object> lowerKeys(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            result.put(entry.getKey() == null ? "" : entry.getKey().toLowerCase(), entry.getValue());
        }
        return result;
    }

    private String str(Object value) {
        return value == null ? "" : value.toString();
    }

    private String now() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }
}

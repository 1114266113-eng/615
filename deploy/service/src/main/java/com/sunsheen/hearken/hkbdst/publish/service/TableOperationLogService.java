package com.sunsheen.hearken.hkbdst.publish.service;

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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

/**
 * 表操作日志服务。
 *
 * <p>记录对数据表的任何 DDL / 发布类操作（创建表、新增字段、删除字段、创建版本快照、撤回发布等），
 * 供「大数据资源管理系统 / 多维度建模版本管理 / 变更管理」页面展示。
 *
 * <p>日志存放在系统主库（hearken.database.default）的 {@code BDST_TABLE_OPERATION_LOG} 表。
 */
@Service
public class TableOperationLogService {

    private static final Logger logger = LoggerFactory.getLogger(TableOperationLogService.class);

    /** 新库业务主库持久化单元名（操作日志统一写新库） */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    /** 系统主库持久化单元名，作为新库数据源未配置时的回退 */
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";

    /** 操作类型：创建表 */
    public static final String OP_CREATE_TABLE = "CREATE_TABLE";
    /** 操作类型：新增字段 */
    public static final String OP_ADD_COLUMN = "ADD_COLUMN";
    /** 操作类型：删除字段 */
    public static final String OP_DROP_COLUMN = "DROP_COLUMN";
    /** 操作类型：创建版本快照表 */
    public static final String OP_CREATE_VERSION = "CREATE_VERSION";
    /** 操作类型：删除表 */
    public static final String OP_DROP_TABLE = "DROP_TABLE";
    /** 操作类型：撤回发布 */
    public static final String OP_UNPUBLISH = "UNPUBLISH";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    private DataSource defaultDataSource() {
        Map<String, DataSource> all = dataSources.getDataSources();
        // 优先使用新库业务主库；未配置时回退系统主库
        DataSource ds = findDataSource(all, BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = findDataSource(all, DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到新库业务主库数据源[name=" + BIZ_PERSISTENCE_UNIT
                    + "]，请检查 hearken.database." + BIZ_PERSISTENCE_UNIT + " 配置");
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

    /**
     * 记录一条表操作日志。日志写入失败不影响主流程，仅打印告警。
     */
    public void record(String rescatalogRecordId, String tableCode, String tableName,
                       String operationType, String operationDesc, String columnName,
                       String operator, String targetConnectId) {
        try {
            JdbcTemplate jt = new JdbcTemplate(defaultDataSource());
            String logId = "ol" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
            Timestamp now = new Timestamp(System.currentTimeMillis());
            String op = (operator == null || operator.trim().isEmpty()) ? "admin" : operator;

            jt.update("INSERT INTO BDST_TABLE_OPERATION_LOG "
                            + "(LOG_ID, TABLE_CODE, TABLE_NAME, RESCATALOG_RECORD_ID, OPERATION_TYPE, "
                            + " OPERATION_DESC, COLUMN_NAME, OPERATOR, TARGET_CONNECT_ID, OPERATION_TIME, CREATION_DATE) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    logId, tableCode, tableName, rescatalogRecordId, operationType,
                    operationDesc, columnName, op, targetConnectId, now, now);
        } catch (Exception e) {
            logger.warn("记录表操作日志失败：table={}，操作={}，原因={}", tableCode, operationType, e.getMessage());
        }
    }

    /**
     * 查询操作日志列表。
     *
     * @param tableCode     表编码，可选，模糊匹配
     * @param operationType 操作类型，可选，精确匹配
     */
    public List<Map<String, Object>> listLogs(String tableCode, String operationType) {
        JdbcTemplate jt = new JdbcTemplate(defaultDataSource());

        StringBuilder sql = new StringBuilder("SELECT * FROM BDST_TABLE_OPERATION_LOG WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (tableCode != null && !tableCode.trim().isEmpty()) {
            sql.append(" AND (UPPER(TABLE_CODE) LIKE UPPER(?) OR UPPER(TABLE_NAME) LIKE UPPER(?))");
            String like = "%" + tableCode.trim() + "%";
            args.add(like);
            args.add(like);
        }
        if (operationType != null && !operationType.trim().isEmpty()) {
            sql.append(" AND OPERATION_TYPE = ?");
            args.add(operationType.trim());
        }
        sql.append(" ORDER BY OPERATION_TIME DESC");

        List<Map<String, Object>> logs = jt.queryForList(sql.toString(), args.toArray());

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> log : logs) {
            Map<String, Object> row = new LinkedHashMap<>();
            String type = (String) log.get("OPERATION_TYPE");
            row.put("logId", log.get("LOG_ID"));
            row.put("tableCode", log.get("TABLE_CODE"));
            row.put("tableName", log.get("TABLE_NAME"));
            row.put("rescatalogRecordId", log.get("RESCATALOG_RECORD_ID"));
            row.put("operationType", type);
            row.put("operationTypeText", operationTypeText(type));
            row.put("operationDesc", log.get("OPERATION_DESC"));
            row.put("columnName", log.get("COLUMN_NAME"));
            row.put("operator", log.get("OPERATOR"));
            row.put("targetConnectId", log.get("TARGET_CONNECT_ID"));
            row.put("operationTime", formatTime(log.get("OPERATION_TIME")));
            result.add(row);
        }
        return result;
    }

    /** 操作类型中文名 */
    public static String operationTypeText(String type) {
        if (type == null) {
            return "";
        }
        switch (type) {
            case OP_CREATE_TABLE:
                return "创建表";
            case OP_ADD_COLUMN:
                return "新增字段";
            case OP_DROP_COLUMN:
                return "删除字段";
            case OP_CREATE_VERSION:
                return "创建版本快照";
            case OP_DROP_TABLE:
                return "删除表";
            case OP_UNPUBLISH:
                return "撤回发布";
            default:
                return type;
        }
    }

    private String formatTime(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Timestamp) {
            return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((Timestamp) value);
        }
        return String.valueOf(value);
    }
}

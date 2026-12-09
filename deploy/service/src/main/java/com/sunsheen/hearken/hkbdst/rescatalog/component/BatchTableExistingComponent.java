package com.sunsheen.hearken.hkbdst.rescatalog.component;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * DM资料集管理「批量新增」画布：读取指定资料集分类下已登记的资料集及其字段定义。
 *
 * <p>字段优先取 BDST_METADATA 登记信息，缺失时回退到目标库物理表结构，
 * 供画布打开时还原已有的数据表。
 */
@Service("BatchTableExistingComponent")
@BixComponentPackage(dirname = "hkbdst/rescatalog", type = "SYSTEM")
public class BatchTableExistingComponent extends ABaseComponent {

    private static final Logger log = LoggerFactory.getLogger(BatchTableExistingComponent.class);

    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    private IDataPort databaseConnection;

    @Override
    @WebRemote
    @Component(name = "BatchTableExistingComponent", memo = "批量新增画布：读取分类下已有资料集及字段", type = "data")
    @Params({
            @ParamItem(type = "String", name = "category_id", comment = "资料集分类ID")
    })
    @Returns({ @ReturnItem(type = "java.util.List", name = "tables", comment = "已有数据表定义") })
    public Object run(Map param) {
        String categoryId = str(param.get("category_id"));
        if (categoryId == null || categoryId.isEmpty() || "C".equalsIgnoreCase(categoryId)) {
            return new ArrayList<Map<String, Object>>();
        }
        JdbcTemplate jdbc = jdbc();
        List<Map<String, Object>> records = jdbc.query(
                "SELECT DISTINCT R.RESCATALOG_RECORD_ID, R.RESCATALOG_CODE, R.RESCATALOG_NAME, "
                        + "R.TABLE_CODE, R.TABLE_NAME, R.MEMO, R.TARGET_CONNECT_ID, R.CREATION_DATE "
                        + "FROM BDST_RESCATALOG_RECORD R WHERE R.RESCATALOG_STATE = '20' AND ("
                        + "R.RESCATALOG_TYPE = ? OR EXISTS (SELECT 1 FROM BDST_CATALOG_TYPE_REL REL "
                        + "WHERE REL.RESCATALOG_ID = R.RESCATALOG_RECORD_ID AND REL.RESCATALOG_TYPE_ID = ?)) "
                        + "ORDER BY R.CREATION_DATE",
                (rs, rowNum) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("record_id", rs.getString("RESCATALOG_RECORD_ID"));
                    row.put("code", rs.getString("TABLE_CODE"));
                    row.put("rescatalog_code", rs.getString("RESCATALOG_CODE"));
                    row.put("name", rs.getString("TABLE_NAME"));
                    row.put("rescatalog_name", rs.getString("RESCATALOG_NAME"));
                    row.put("comment", rs.getString("MEMO"));
                    row.put("target_connect_id", rs.getString("TARGET_CONNECT_ID"));
                    return row;
                }, categoryId, categoryId);

        List<Map<String, Object>> tables = new ArrayList<>();
        for (Map<String, Object> record : records) {
            String tableCode = str(record.get("code"));
            if (tableCode == null || tableCode.isEmpty()) {
                tableCode = str(record.get("rescatalog_code"));
            }
            if (tableCode == null || tableCode.isEmpty()) {
                continue;
            }
            List<Map<String, Object>> fields = loadMetadataFields(jdbc, str(record.get("record_id")));
            if (fields.isEmpty()) {
                fields = loadPhysicalFields(str(record.get("target_connect_id")), tableCode);
            }
            Map<String, Object> table = new LinkedHashMap<>();
            table.put("code", tableCode);
            table.put("name", textOrDefault(record.get("name"), record.get("rescatalog_name"), tableCode));
            table.put("comment", textOrDefault(record.get("comment")));
            table.put("target_connect_id", str(record.get("target_connect_id")));
            table.put("fields", fields);
            tables.add(table);
        }
        return tables;
    }

    private List<Map<String, Object>> loadMetadataFields(JdbcTemplate jdbc, String recordId) {
        List<Map<String, Object>> fields = new ArrayList<>();
        if (recordId == null || recordId.isEmpty()) {
            return fields;
        }
        jdbc.query("SELECT M.METADATA_CODE, M.METADATA_NAME, M.METADATA_NAME_EN, M.DATA_TYPE, M.DATA_LENGTH, "
                        + "M.DATA_SCALE, M.METADATA_MEMO, CM.METADATA_SEQ "
                        + "FROM BDST_CATALOG_METADATA_REL_RECORD CM "
                        + "JOIN BDST_METADATA M ON M.METADATA_ID = CM.METADATA_ID "
                        + "WHERE CM.RESCATALOG_ID = ? ORDER BY CM.METADATA_SEQ",
                rs -> {
                    Map<String, Object> field = new LinkedHashMap<>();
                    field.put("name", rs.getString("METADATA_CODE"));
                    field.put("nameCn", textOrDefault(rs.getString("METADATA_NAME"),
                            rs.getString("METADATA_NAME_EN"), rs.getString("METADATA_CODE")));
                    field.put("type", normalizeType(rs.getString("DATA_TYPE")));
                    field.put("length", rs.getObject("DATA_LENGTH"));
                    field.put("scale", rs.getObject("DATA_SCALE"));
                    field.put("pk", rs.getInt("METADATA_SEQ") == 1);
                    field.put("notNull", rs.getInt("METADATA_SEQ") == 1);
                    field.put("comment", textOrDefault(rs.getString("METADATA_MEMO")));
                    fields.add(field);
                }, recordId);
        return fields;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> loadPhysicalFields(String connectId, String tableCode) {
        List<Map<String, Object>> fields = new ArrayList<>();
        if (connectId == null || connectId.isEmpty()) {
            return fields;
        }
        try {
            Map<String, Object> connResult = (Map<String, Object>) databaseConnection.run(connectId);
            Connection connection = (Connection) connResult.get("connection");
            DatabaseType dbType = (DatabaseType) connResult.get("dbType");
            if (connection == null) {
                return fields;
            }
            Map<String, Object> detail = DatabaseUtil.getTableDetail(
                    connection, dbType, str(connResult.get("db_username")), tableCode);
            if (detail == null) {
                return fields;
            }
            List<Map<String, Object>> columns = (List<Map<String, Object>>) detail.get("columns");
            if (columns == null) {
                return fields;
            }
            for (Map<String, Object> column : columns) {
                Map<String, Object> field = new LinkedHashMap<>();
                field.put("name", str(column.get("columnName")));
                field.put("nameCn", textOrDefault(column.get("columnComment"), column.get("columnName")));
                field.put("type", normalizeType(str(column.get("dataType"))));
                field.put("length", column.get("columnSize"));
                field.put("scale", column.get("decimalDigits"));
                field.put("pk", Boolean.TRUE.equals(column.get("isPrimaryKey")));
                field.put("notNull", !Boolean.TRUE.equals(column.get("nullable")));
                field.put("comment", textOrDefault(column.get("columnComment")));
                fields.add(field);
            }
        } catch (Exception e) {
            log.warn("读取资料集 {} 物理表字段失败：{}", tableCode, e.getMessage());
        }
        return fields;
    }

    /** 目标库字段类型统一为画布使用的类型 */
    private String normalizeType(String rawType) {
        String type = rawType == null ? "" : rawType.trim().toUpperCase();
        if (type.startsWith("VARCHAR") || type.startsWith("NVARCHAR")) {
            return "varchar";
        }
        if (type.startsWith("CHAR") || type.startsWith("NCHAR")) {
            return "char";
        }
        if (type.equals("BIGINT")) {
            return "bigint";
        }
        if (type.equals("INT") || type.equals("INTEGER")) {
            return "int";
        }
        if (type.equals("SMALLINT") || type.equals("TINYINT")) {
            return "smallint";
        }
        if (type.startsWith("DECIMAL") || type.startsWith("NUMERIC") || type.equals("NUMBER")) {
            return "decimal";
        }
        if (type.startsWith("TIMESTAMP") || type.equals("DATETIME")) {
            return "datetime";
        }
        if (type.equals("DATE")) {
            return "date";
        }
        if (type.contains("CLOB") || type.contains("TEXT") || type.contains("LONGVARCHAR")) {
            return "text";
        }
        if (type.equals("BOOLEAN") || type.equals("BIT")) {
            return "boolean";
        }
        if (type.equals("DOUBLE") || type.equals("DOUBLE PRECISION")) {
            return "double";
        }
        if (type.equals("FLOAT") || type.equals("REAL")) {
            return "float";
        }
        return "varchar";
    }

    private String textOrDefault(Object... values) {
        for (Object value : values) {
            String text = str(value);
            if (text != null && !text.isEmpty()) {
                return text;
            }
        }
        return "";
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value).trim();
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
}

package com.sunsheen.hearken.Sunsheen_system.component;

import com.sunsheen.hearken.Sunsheen_system.login.common.DatabaseHelper;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import io.micrometer.common.util.StringUtils;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

@Service("SelectTableColumnsComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class SelectTableColumnsComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Autowired
    private DatabaseHelper sselectTargetComponent;

    /**
     * 根据rescatalog_id获取表字段信息并匹配元数据（以元数据为准）
     * @param param 参数包含 connectId, tableName, rescatalog_id
     * @return 字段映射列表及表所有字段信息
     */
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "SelectTableColumnsComponent", memo = "获取指定表的字段信息并与元数据匹配", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "connectId", comment = "连接id"),
            @ParamItem(type = "java.lang.String", name = "tableName", comment = "表名"),
            @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资源目录ID")
    })
    @Returns({@ReturnItem(type = "java.util.List", name = "columns", comment = "返回字段映射列表")})
    public Object run(Map param) {
        // 1. 获取参数
        String connectId = MapUtils.getString(param, "connectId");
        if (StringUtils.isBlank(connectId)) {
            throw new RuntimeException("连接id不能为空");
        }

        String tableName = MapUtils.getString(param, "tableName");
        if (StringUtils.isBlank(tableName)) {
            throw new RuntimeException("表名不能为空");
        }

        String rescatalogId = MapUtils.getString(param, "rescatalog_id");
        if (StringUtils.isBlank(rescatalogId)) {
            throw new RuntimeException("资源目录ID不能为空");
        }

        // 2. 查询元数据字段信息（目的字段）
        Map<String, Object> queryParam = new HashMap<>(param);
        queryParam.put("dataId", "Rescatalog.selectMetaDataByRescatalogId");
        List<Map> metadataList = (List<Map>) queryData.run(queryParam);

        List<Map<String, Object>> metadataFields = new ArrayList<>();
        if (!CollectionUtils.isEmpty(metadataList)) {
            for (Map metadataItem : metadataList) {
                Map<String, Object> field = new LinkedHashMap<>();
                // 目的字段信息（元数据）- 使用表字段名
                field.put("target_field_name", MapUtils.getString(metadataItem, "metadata_name"));      // 目的字段中文名
                field.put("target_field", MapUtils.getString(metadataItem, "name_item"));                // 目的字段英文名（用于匹配）
                field.put("target_field_type", MapUtils.getString(metadataItem, "data_type"));          // 目的字段类型
                field.put("target_field_length", MapUtils.getString(metadataItem, "data_length"));      // 目的字段长度
                field.put("source_field", MapUtils.getString(metadataItem, "name_item"));               // 源字段英文名（用于匹配）

                metadataFields.add(field);
            }
        }

        if (metadataFields.isEmpty()) {
            throw new RuntimeException("未找到有效的元数据字段信息，rescatalog_id:" + rescatalogId);
        }

        // 3. 根据connectId查询数据库连接信息
        Map<String, Object> connectParam = new HashMap<>(param);
        connectParam.put("dataId", "StructuredGather.selectConfigById");
        List<Map> run = (List<Map>) queryData.run(connectParam);
        if (CollectionUtils.isEmpty(run)) {
            throw new RuntimeException("未找到对应的连接配置，connectId:" + connectId);
        }

        Map<String, Object> connectInfo = run.get(0);

        // 打印调试信息
        sselectTargetComponent.printDebugInfo(connectInfo);

        // 4. 动态加载驱动
        String databaseType = MapUtils.getString(connectInfo, "database_type");
        String driverClass = sselectTargetComponent.getDriverClass(databaseType, connectInfo);
        if (StringUtils.isNotBlank(driverClass)) {
            try {
                Class.forName(driverClass);
            } catch (ClassNotFoundException e) {
                throw new RuntimeException("加载数据库驱动失败: " + driverClass + ", 数据库类型: " + databaseType, e);
            }
        }

        // 5. 构建连接并查询表字段信息（源字段）
        String jdbcUrl = buildJdbcUrl(connectInfo);
        String username = MapUtils.getString(connectInfo, "db_username");
        String password = MapUtils.getString(connectInfo, "db_password");

        // 构建表字段映射（字段名 -> 表字段信息）
        Map<String, Map<String, Object>> tableFieldMap = new LinkedHashMap<>();
        List<Map<String, Object>> allTableFields = new ArrayList<>();

        try (Connection conn = DriverManager.getConnection(jdbcUrl, username, password)) {
            // 查询表所有字段信息
            String sql = getTableColumnsSql(databaseType, connectInfo, tableName);

            System.out.println("执行SQL: " + sql);

            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {

                ResultSetMetaData metaData = rs.getMetaData();
                int columnCount = metaData.getColumnCount();

                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    String columnName = null;
                    for (int i = 1; i <= columnCount; i++) {
                        String colName = metaData.getColumnName(i);
                        Object value = rs.getObject(i);
                        row.put(colName, value);
                        if ("COLUMN_NAME".equalsIgnoreCase(colName)) {
                            columnName = value != null ? value.toString() : null;
                        }
                    }
                    if (columnName != null) {
                        tableFieldMap.put(columnName, row);
                        allTableFields.add(row);
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询表字段信息失败：" + e.getMessage(), e);
        }

        // 6. 以元数据为准，构建字段映射结果（使用表字段名）
        List<Map<String, Object>> fieldMappings = new ArrayList<>();
        int matchedCount = 0;

        for (Map<String, Object> metadataField : metadataFields) {
            // 获取用于匹配的字段名（target_field 或 source_field）
            String matchFieldName = MapUtils.getString(metadataField, "target_field");
            if (StringUtils.isBlank(matchFieldName)) {
                matchFieldName = MapUtils.getString(metadataField, "source_field");
            }

            // 查找匹配的表字段
            Map<String, Object> matchedTableField = null;
            if (StringUtils.isNotBlank(matchFieldName)) {
                matchedTableField = tableFieldMap.get(matchFieldName);
            }

            Map<String, Object> fieldMapping = new LinkedHashMap<>();

            // 目的字段信息（元数据）- 使用表字段名
            fieldMapping.put("target_field_name", MapUtils.getString(metadataField, "target_field_name"));
            fieldMapping.put("target_field", MapUtils.getString(metadataField, "target_field"));
            fieldMapping.put("target_field_type", MapUtils.getString(metadataField, "target_field_type"));
            fieldMapping.put("target_field_length", MapUtils.getString(metadataField, "target_field_length"));

            if (matchedTableField != null) {
                // 匹配成功，添加源字段信息
                fieldMapping.put("source_field_name", MapUtils.getString(matchedTableField, "COLUMN_COMMENT"));
                fieldMapping.put("source_field", MapUtils.getString(matchedTableField, "COLUMN_NAME"));
                fieldMapping.put("source_field_type", MapUtils.getString(matchedTableField, "DATA_TYPE"));
                fieldMapping.put("source_field_length", getFieldLength(matchedTableField));
                matchedCount++;
            } else {
                // 未匹配
                fieldMapping.put("source_field_name", "");
                fieldMapping.put("source_field", "");
                fieldMapping.put("source_field_type", "");
                fieldMapping.put("source_field_length", "");
            }

            fieldMappings.add(fieldMapping);
        }

        // 7. 构建表所有字段信息列表（使用表字段名）
        List<Map<String, Object>> formattedTableFields = new ArrayList<>();
        for (Map<String, Object> tableField : allTableFields) {
            Map<String, Object> formattedField = new LinkedHashMap<>();
            formattedField.put("source_field", MapUtils.getString(tableField, "COLUMN_NAME"));
            formattedField.put("source_field_name", MapUtils.getString(tableField, "COLUMN_COMMENT"));
            formattedField.put("source_field_type", MapUtils.getString(tableField, "DATA_TYPE"));
            formattedField.put("source_field_length", getFieldLength(tableField));
            formattedTableFields.add(formattedField);
        }

        // 8. 构建最终返回结果
        Map<String, Object> finalResult = new LinkedHashMap<>();
        finalResult.put("rescatalog_id", rescatalogId);
        finalResult.put("in_db_config_id", rescatalogId);  // 使用配置ID
        finalResult.put("target_table_name", tableName);
        finalResult.put("total_metadata_fields", metadataFields.size());
        finalResult.put("matched_count", matchedCount);
        finalResult.put("unmatched_count", metadataFields.size() - matchedCount);

        // 字段映射结果
        finalResult.put("field_mappings", fieldMappings);

        // 表的所有字段信息
        finalResult.put("table_all_fields", formattedTableFields);
        finalResult.put("total_table_fields", allTableFields.size());

        return finalResult;
    }

    /**
     * 获取字段长度/精度
     */
    private String getFieldLength(Map<String, Object> tableField) {
        Object dataLength = tableField.get("DATA_LENGTH");
        Object scale = tableField.get("SCALE");

        if (dataLength != null && scale != null) {
            try {
                int len = Integer.parseInt(dataLength.toString());
                int sc = Integer.parseInt(scale.toString());
                if (sc > 0) {
                    return len + "," + sc;
                }
                return String.valueOf(len);
            } catch (NumberFormatException e) {
                return dataLength.toString();
            }
        } else if (dataLength != null) {
            return dataLength.toString();
        } else if (scale != null) {
            return scale.toString();
        }
        return "";
    }

    /**
     * 获取表字段信息SQL（包含完整字段信息）
     */
    private String getTableColumnsSql(String databaseType, Map<String, Object> connectInfo, String tableName) {
        String dbSchema = MapUtils.getString(connectInfo, "db_schema");

        if (StringUtils.isBlank(dbSchema)) {
            throw new RuntimeException("数据库实例(db_schema)不能为空");
        }

        switch (databaseType.toLowerCase()) {
            case "mysql":
            case "mariadb":
                return "SELECT " +
                        "  column_name AS COLUMN_NAME, " +
                        "  data_type AS DATA_TYPE, " +
                        "  CASE " +
                        "    WHEN data_type IN ('varchar', 'char', 'tinytext', 'text', 'mediumtext', 'longtext', 'enum', 'set') " +
                        "      THEN character_maximum_length " +
                        "    WHEN data_type IN ('tinyint', 'smallint', 'mediumint', 'int', 'bigint', 'float', 'double', 'decimal', 'numeric') " +
                        "      THEN numeric_precision " +
                        "    ELSE NULL " +
                        "  END AS DATA_LENGTH, " +
                        "  numeric_scale AS SCALE, " +
                        "  column_comment AS COLUMN_COMMENT " +
                        "FROM information_schema.`COLUMNS` " +
                        "WHERE table_schema = '" + dbSchema + "' " +
                        "  AND table_name = '" + tableName + "' " +
                        "ORDER BY ordinal_position";

            case "oracle":
                String owner = dbSchema.toUpperCase();
                String upperTableName = tableName.toUpperCase();
                return "SELECT " +
                        "  a.column_name AS COLUMN_NAME, " +
                        "  a.data_type AS DATA_TYPE, " +
                        "  a.data_length AS DATA_LENGTH, " +
                        "  a.data_scale AS SCALE, " +
                        "  b.comments AS COLUMN_COMMENT " +
                        "FROM all_tab_columns a " +
                        "LEFT JOIN all_col_comments b " +
                        "  ON a.owner = b.owner " +
                        "  AND a.table_name = b.table_name " +
                        "  AND a.column_name = b.column_name " +
                        "WHERE a.owner = '" + owner + "' " +
                        "  AND a.table_name = '" + upperTableName + "' " +
                        "ORDER BY a.column_id";

            case "postgresql":
                return "SELECT " +
                        "  a.attname AS COLUMN_NAME, " +
                        "  pg_catalog.format_type(a.atttypid, a.atttypmod) AS DATA_TYPE, " +
                        "  CASE " +
                        "    WHEN pg_catalog.format_type(a.atttypid, a.atttypmod) IN ('character varying', 'character', 'text') " +
                        "      THEN a.atttypmod - 4 " +
                        "    ELSE NULL " +
                        "  END AS DATA_LENGTH, " +
                        "  CASE " +
                        "    WHEN pg_catalog.format_type(a.atttypid, a.atttypmod) IN ('numeric', 'decimal') " +
                        "      THEN (a.atttypmod >> 16) & 65535 " +
                        "    ELSE NULL " +
                        "  END AS SCALE, " +
                        "  pg_catalog.col_description(a.attrelid, a.attnum) AS COLUMN_COMMENT " +
                        "FROM pg_catalog.pg_attribute a " +
                        "JOIN pg_catalog.pg_class c ON a.attrelid = c.oid " +
                        "JOIN pg_catalog.pg_namespace n ON c.relnamespace = n.oid " +
                        "WHERE n.nspname = '" + dbSchema + "' " +
                        "  AND c.relname = '" + tableName + "' " +
                        "  AND a.attnum > 0 " +
                        "  AND NOT a.attisdropped " +
                        "ORDER BY a.attnum";

            case "sqlserver":
                return "SELECT " +
                        "  c.name AS COLUMN_NAME, " +
                        "  t.name AS DATA_TYPE, " +
                        "  c.max_length AS DATA_LENGTH, " +
                        "  c.scale AS SCALE, " +
                        "  CAST(ep.value AS VARCHAR(500)) AS COLUMN_COMMENT " +
                        "FROM " + dbSchema + ".sys.tables tbl " +
                        "JOIN " + dbSchema + ".sys.columns c ON tbl.object_id = c.object_id " +
                        "LEFT JOIN " + dbSchema + ".sys.types t ON c.user_type_id = t.user_type_id " +
                        "LEFT JOIN " + dbSchema + ".sys.extended_properties ep " +
                        "  ON ep.major_id = c.object_id " +
                        "  AND ep.minor_id = c.column_id " +
                        "  AND ep.name = 'MS_Description' " +
                        "WHERE tbl.name = '" + tableName + "' " +
                        "ORDER BY c.column_id";

            case "dm":
                String dmOwner = dbSchema.toUpperCase();
                String dmTableName = tableName.toUpperCase();
                return "SELECT " +
                        "  a.column_name AS COLUMN_NAME, " +
                        "  a.data_type AS DATA_TYPE, " +
                        "  a.data_length AS DATA_LENGTH, " +
                        "  a.data_scale AS SCALE, " +
                        "  b.comments AS COLUMN_COMMENT " +
                        "FROM all_tab_columns a " +
                        "LEFT JOIN all_col_comments b " +
                        "  ON a.owner = b.owner " +
                        "  AND a.table_name = b.table_name " +
                        "  AND a.column_name = b.column_name " +
                        "WHERE a.owner = '" + dmOwner + "' " +
                        "  AND a.table_name = '" + dmTableName + "' " +
                        "ORDER BY a.column_id";

            default:
                return "SELECT " +
                        "  column_name AS COLUMN_NAME, " +
                        "  data_type AS DATA_TYPE, " +
                        "  CASE " +
                        "    WHEN data_type IN ('varchar', 'char', 'tinytext', 'text', 'mediumtext', 'longtext', 'enum', 'set') " +
                        "      THEN character_maximum_length " +
                        "    WHEN data_type IN ('tinyint', 'smallint', 'mediumint', 'int', 'bigint', 'float', 'double', 'decimal', 'numeric') " +
                        "      THEN numeric_precision " +
                        "    ELSE NULL " +
                        "  END AS DATA_LENGTH, " +
                        "  numeric_scale AS SCALE, " +
                        "  column_comment AS COLUMN_COMMENT " +
                        "FROM information_schema.`COLUMNS` " +
                        "WHERE table_schema = '" + dbSchema + "' " +
                        "  AND table_name = '" + tableName + "' " +
                        "ORDER BY ordinal_position";
        }
    }

    private String buildJdbcUrl(Map<String, Object> connectInfo) {
        String databaseType = MapUtils.getString(connectInfo, "database_type");
        String ip = MapUtils.getString(connectInfo, "db_server_ip");
        String port = MapUtils.getString(connectInfo, "db_server_port");
        String dbSchema = MapUtils.getString(connectInfo, "db_schema");
        String urlConfig = MapUtils.getString(connectInfo, "url_config");
        String encoded = MapUtils.getString(connectInfo, "db_encoded");

        if (StringUtils.isBlank(dbSchema)) {
            throw new RuntimeException("数据库实例(db_schema)不能为空");
        }

        String prefix;
        if (StringUtils.isNotBlank(urlConfig)) {
            prefix = urlConfig;
        } else {
            prefix = sselectTargetComponent.getDefaultPrefix(databaseType);
        }

        if (!prefix.endsWith("://") && !prefix.endsWith(":") && !prefix.endsWith("@")) {
            prefix = prefix + "://";
        }

        String address = prefix + ip + ":" + port;
        String jdbcUrl;

        switch (databaseType.toLowerCase()) {
            case "mysql":
            case "mariadb":
                jdbcUrl = address + "/" + dbSchema + sselectTargetComponent.getMysqlParams(encoded);
                break;
            case "oracle":
                jdbcUrl = address + ":" + dbSchema;
                break;
            case "postgresql":
                jdbcUrl = address + "/" + dbSchema;
                break;
            case "sqlserver":
                jdbcUrl = address + ";databaseName=" + dbSchema;
                break;
            case "dm":
                jdbcUrl = address + "/" + dbSchema;
                break;
            default:
                jdbcUrl = address + "/" + dbSchema;
                break;
        }

        System.out.println("构建的JDBC URL: " + jdbcUrl);
        return jdbcUrl;
    }
}
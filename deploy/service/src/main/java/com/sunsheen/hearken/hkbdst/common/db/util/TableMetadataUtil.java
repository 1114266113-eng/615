package com.sunsheen.hearken.hkbdst.common.db.util;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 表元数据工具类（统一版本）
 * 整合catalog和publish的表相关功能
 */
public class TableMetadataUtil {

    /**
     * 获取所有表名称列表（包含表备注）
     * 使用DatabaseMetaData获取表信息
     *
     * @param connection 数据库连接
     * @param dbType    数据库类型
     * @param username  用户名
     * @return 表信息列表
     */
    public static List<Map<String, Object>> getTableNames(Connection connection, DatabaseType dbType, String username) throws SQLException {
        List<Map<String, Object>> tableList = new ArrayList<>();
        DatabaseMetaData metaData = connection.getMetaData();

        String catalog = connection.getCatalog();
        String schema = DatabaseDialect.getSchema(dbType, username);

        ResultSet tables = metaData.getTables(catalog, schema, "%", new String[]{"TABLE"});
        while (tables.next()) {
            Map<String, Object> tableInfo = new HashMap<>();
            String tableName = tables.getString("TABLE_NAME");
            String tableComment = tables.getString("REMARKS");

            // 如果元数据中的备注为空，尝试从SQL查询获取
            if (tableComment == null || tableComment.isEmpty()) {
                tableComment = getTableCommentFromDB(connection, dbType, tableName);
            }

            tableInfo.put("tableName", tableName);
            tableInfo.put("tableComment", tableComment != null ? tableComment : "");
            tableList.add(tableInfo);
        }
        tables.close();

        return tableList;
    }

    /**
     * 从数据库获取单个表的注释
     */
    private static String getTableCommentFromDB(Connection connection, DatabaseType dbType, String tableName) throws SQLException {
        String sql = getTableCommentSql(dbType);
        if (sql == null) {
            return null;
        }
        try (java.sql.PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, tableName);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("table_comment");
                }
            }
        }
        return null;
    }

    private static String getTableCommentSql(DatabaseType dbType) {
        switch (dbType) {
            case MYSQL:
                return "SELECT table_comment FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?";
            case ORACLE:
            case DM8:
                return "SELECT comments AS table_comment FROM user_tab_comments WHERE table_name = ?";
            case POSTGRESQL:
            case KINGBASE:
                return "SELECT obj_description(c.oid) AS table_comment FROM pg_class c WHERE c.relname = ? AND c.relkind = 'r'";
            case SQLSERVER:
                return "SELECT CAST(ep.value AS NVARCHAR(500)) AS table_comment FROM sys.tables t INNER JOIN sys.extended_properties ep ON t.object_id = ep.major_id AND ep.minor_id = 0 WHERE t.name = ?";
            default:
                return null;
        }
    }

    /**
     * 获取指定表的详细信息
     */
    public static Map<String, Object> getTableDetail(Connection connection, DatabaseType dbType, 
                                                      String username, String tableName) throws SQLException {
        List<Map<String, Object>> tableList = getTableDetails(connection, dbType, username, 
                java.util.Arrays.asList(tableName));
        return tableList.isEmpty() ? null : tableList.get(0);
    }

    /**
     * 获取指定表列表的详细信息（批量查询）
     */
    public static List<Map<String, Object>> getTableDetails(Connection connection, DatabaseType dbType, 
                                                             String username, List<String> tableNames) throws SQLException {
        List<Map<String, Object>> tableList = new ArrayList<>();
        if (tableNames == null || tableNames.isEmpty()) {
            return tableList;
        }

        DatabaseMetaData metaData = connection.getMetaData();
        String catalog = connection.getCatalog();
        String schema = DatabaseDialect.getSchema(dbType, username);

        Map<String, String> commentMap = loadAllTableComments(connection, dbType);

        java.util.Set<String> tableNameSet = tableNames.stream()
                .map(String::toLowerCase)
                .collect(java.util.stream.Collectors.toSet());

        ResultSet tables = metaData.getTables(catalog, schema, "%", new String[]{"TABLE"});
        while (tables.next()) {
            String currentTableName = tables.getString("TABLE_NAME");
            if (tableNameSet.contains(currentTableName.toLowerCase())) {
                Map<String, Object> tableInfo = extractTableInfo(metaData, tables, catalog, schema, commentMap);
                if (tableInfo != null) {
                    tableList.add(tableInfo);
                }
            }
        }
        tables.close();

        return tableList;
    }

    /**
     * 获取所有表的详细信息
     */
    public static List<Map<String, Object>> getAllTableDetails(Connection connection, DatabaseType dbType, 
                                                                String username) throws SQLException {
        List<Map<String, Object>> tableList = new ArrayList<>();
        DatabaseMetaData metaData = connection.getMetaData();

        String catalog = connection.getCatalog();
        String schema = DatabaseDialect.getSchema(dbType, username);

        Map<String, String> commentMap = loadAllTableComments(connection, dbType);

        ResultSet tables = metaData.getTables(catalog, schema, "%", new String[]{"TABLE"});
        while (tables.next()) {
            Map<String, Object> tableInfo = extractTableInfo(metaData, tables, catalog, schema, commentMap);
            if (tableInfo != null) {
                tableList.add(tableInfo);
            }
        }
        tables.close();

        return tableList;
    }

    /**
     * 提取表信息
     */
    private static Map<String, Object> extractTableInfo(DatabaseMetaData metaData, ResultSet tables,
                                                         String catalog, String schema, 
                                                         Map<String, String> commentMap) throws SQLException {
        String tableName = tables.getString("TABLE_NAME");
        String tableType = tables.getString("TABLE_TYPE");

        if (!"TABLE".equals(tableType)) {
            return null;
        }

        Map<String, Object> tableInfo = new HashMap<>();
        String tableComment = tables.getString("REMARKS");

        if (tableComment == null || tableComment.isEmpty()) {
            tableComment = commentMap.get(tableName.toLowerCase());
            if (tableComment == null) {
                tableComment = "";
            }
        }

        tableInfo.put("tableName", tableName);
        tableInfo.put("tableComment", tableComment);

        // 获取主键信息
        List<String> primaryKeys = extractPrimaryKeys(metaData, catalog, schema, tableName);

        // 获取字段信息
        List<Map<String, Object>> columns = extractColumns(metaData, catalog, schema, tableName, primaryKeys);
        tableInfo.put("columns", columns);

        return tableInfo;
    }

    /**
     * 提取主键信息
     */
    private static List<String> extractPrimaryKeys(DatabaseMetaData metaData, String catalog,
                                                    String schema, String tableName) throws SQLException {
        List<String> primaryKeys = new ArrayList<>();
        ResultSet pkRs = metaData.getPrimaryKeys(catalog, schema, tableName);

        while (pkRs.next()) {
            primaryKeys.add(pkRs.getString("COLUMN_NAME"));
        }
        pkRs.close();
        return primaryKeys;
    }

    /**
     * 提取字段信息
     */
    private static List<Map<String, Object>> extractColumns(DatabaseMetaData metaData, String catalog,
                                                             String schema, String tableName, 
                                                             List<String> primaryKeys) throws SQLException {
        List<Map<String, Object>> columns = new ArrayList<>();
        ResultSet columnsRs = metaData.getColumns(catalog, schema, tableName, "%");

        while (columnsRs.next()) {
            Map<String, Object> columnInfo = new HashMap<>();
            String columnName = columnsRs.getString("COLUMN_NAME");

            columnInfo.put("columnName", columnName);
            columnInfo.put("dataType", columnsRs.getString("TYPE_NAME"));
            columnInfo.put("columnSize", columnsRs.getInt("COLUMN_SIZE"));
            columnInfo.put("decimalDigits", columnsRs.getInt("DECIMAL_DIGITS"));
            columnInfo.put("nullable", columnsRs.getInt("NULLABLE") == 1);
            columnInfo.put("columnComment", columnsRs.getString("REMARKS"));
            columnInfo.put("columnDefault", columnsRs.getString("COLUMN_DEF"));
            columnInfo.put("ordinalPosition", columnsRs.getInt("ORDINAL_POSITION"));
            columnInfo.put("isPrimaryKey", primaryKeys.contains(columnName));

            columns.add(columnInfo);
        }
        columnsRs.close();
        return columns;
    }

    /**
     * 批量加载所有表注释
     */
    public static Map<String, String> loadAllTableComments(Connection connection, DatabaseType dbType) throws SQLException {
        Map<String, String> commentMap = new HashMap<>();

        String sql = getCommentQuerySql(dbType);
        if (sql == null) {
            return commentMap;
        }

        try (java.sql.PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String tableName = rs.getString("table_name");
                String comment = rs.getString("table_comment");
                if (tableName != null && comment != null) {
                    commentMap.put(tableName.toLowerCase(), comment);
                }
            }
        }
        return commentMap;
    }

    private static String getCommentQuerySql(DatabaseType dbType) {
        switch (dbType) {
            case MYSQL:
                return "SELECT table_name, table_comment FROM information_schema.tables WHERE table_schema = DATABASE() AND table_comment IS NOT NULL AND table_comment != ''";
            case ORACLE:
            case DM8:
                return "SELECT table_name, comments as table_comment FROM user_tab_comments WHERE comments IS NOT NULL";
            case POSTGRESQL:
            case KINGBASE:
                return "SELECT c.relname AS table_name, obj_description(c.oid) AS table_comment FROM pg_class c WHERE c.relkind = 'r' AND obj_description(c.oid) IS NOT NULL";
            case SQLSERVER:
                return "SELECT t.name AS table_name, CAST(ep.value AS NVARCHAR(500)) AS table_comment FROM sys.tables t INNER JOIN sys.extended_properties ep ON t.object_id = ep.major_id AND ep.minor_id = 0 AND ep.value IS NOT NULL";
            default:
                return null;
        }
    }
}

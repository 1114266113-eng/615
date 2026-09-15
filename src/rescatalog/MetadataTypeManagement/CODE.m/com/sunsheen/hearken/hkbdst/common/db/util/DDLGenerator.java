package com.sunsheen.hearken.hkbdst.common.db.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * DDL生成工具类（统一版本）
 * 整合catalog和publish的DDL生成功能
 */
public class DDLGenerator {

    /**
     * 获取单张表的DDL
     */
    public static String getTableDDL(Connection connection, DatabaseType dbType, String tableName) throws SQLException {
        Map<String, String> ddlMap = getTablesDDL(connection, dbType, java.util.Arrays.asList(tableName));
        return ddlMap.get(tableName);
    }

    /**
     * 获取多张表的DDL
     */
    public static Map<String, String> getTablesDDL(Connection connection, DatabaseType dbType, 
                                                    List<String> tableNames) throws SQLException {
        Map<String, String> ddlMap = new HashMap<>();

        if (tableNames == null || tableNames.isEmpty()) {
            return ddlMap;
        }

        switch (dbType) {
            case MYSQL:
                for (String tableName : tableNames) {
                    String sql = "SHOW CREATE TABLE " + DatabaseDialect.quoteIdentifier(tableName, dbType);
                    try (PreparedStatement stmt = connection.prepareStatement(sql);
                         ResultSet rs = stmt.executeQuery()) {
                        if (rs.next()) {
                            ddlMap.put(tableName, rs.getString("Create Table"));
                        }
                    }
                }
                break;
            case ORACLE:
            case DM8:
                // 达梦与 Oracle 一致：user_tables + DBMS_METADATA
                String oracleSql = "SELECT table_name, DBMS_METADATA.GET_DDL('TABLE', table_name) AS DDL " +
                        "FROM user_tables WHERE table_name IN (" +
                        tableNames.stream().map(t -> "?").collect(Collectors.joining(",")) + ")";
                try (PreparedStatement stmt = connection.prepareStatement(oracleSql)) {
                    for (int i = 0; i < tableNames.size(); i++) {
                        stmt.setString(i + 1, tableNames.get(i).toUpperCase());
                    }
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            ddlMap.put(rs.getString("table_name"), rs.getString("DDL"));
                        }
                    }
                }
                break;
            case POSTGRESQL:
            case KINGBASE:
                // 人大金仓与 PostgreSQL 一致：pg_tables + pg_get_ddl
                String pgSql = "SELECT tablename, pg_get_ddl('table', tablename) AS DDL " +
                        "FROM pg_tables WHERE tablename IN (" +
                        tableNames.stream().map(t -> "?").collect(Collectors.joining(",")) + ")";
                try (PreparedStatement stmt = connection.prepareStatement(pgSql)) {
                    for (int i = 0; i < tableNames.size(); i++) {
                        stmt.setString(i + 1, tableNames.get(i));
                    }
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            ddlMap.put(rs.getString("tablename"), rs.getString("DDL"));
                        }
                    }
                }
                break;
            case SQLSERVER:
                for (String tableName : tableNames) {
                    String sql = buildSQLServerDDLSql(tableName);
                    try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                        stmt.setString(1, tableName);
                        try (ResultSet rs = stmt.executeQuery()) {
                            if (rs.next()) {
                                ddlMap.put(tableName, rs.getString("DDL"));
                            }
                        }
                    }
                }
                break;
            default:
                throw new UnsupportedOperationException("不支持的数据库类型: " + dbType);
        }

        return ddlMap;
    }

    /**
     * 获取所有表的DDL
     */
    public static Map<String, String> getAllTablesDDL(Connection connection, DatabaseType dbType) throws SQLException {
        Map<String, String> ddlMap = new HashMap<>();

        switch (dbType) {
            case MYSQL:
                String mysqlSql = "SELECT table_name, CONCAT('CREATE TABLE `', table_name, '` (', " +
                        "GROUP_CONCAT(CONCAT('`', column_name, '` ', column_type, " +
                        "CASE WHEN is_nullable = 'NO' THEN ' NOT NULL' ELSE '' END, " +
                        "CASE WHEN column_default IS NOT NULL THEN CONCAT(' DEFAULT ', column_default) ELSE '' END) " +
                        "ORDER BY ordinal_position SEPARATOR ', '), ')') AS ddl " +
                        "FROM information_schema.columns WHERE table_schema = DATABASE() " +
                        "GROUP BY table_name";
                try (PreparedStatement stmt = connection.prepareStatement(mysqlSql);
                     ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        ddlMap.put(rs.getString("table_name"), rs.getString("ddl"));
                    }
                }
                break;
            case ORACLE:
            case DM8:
                // 达梦与 Oracle 一致
                String oracleSql = "SELECT table_name, DBMS_METADATA.GET_DDL('TABLE', table_name) AS DDL " +
                        "FROM user_tables";
                try (PreparedStatement stmt = connection.prepareStatement(oracleSql);
                     ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        ddlMap.put(rs.getString("table_name"), rs.getString("DDL"));
                    }
                }
                break;
            case POSTGRESQL:
            case KINGBASE:
                // 人大金仓与 PostgreSQL 一致
                String pgSql = "SELECT tablename, pg_get_ddl('table', tablename) AS DDL " +
                        "FROM pg_tables WHERE schemaname = 'public'";
                try (PreparedStatement stmt = connection.prepareStatement(pgSql);
                     ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        ddlMap.put(rs.getString("tablename"), rs.getString("DDL"));
                    }
                }
                break;
            case SQLSERVER:
                String sqlServerSql = buildSQLServerAllTablesDDLSql();
                try (PreparedStatement stmt = connection.prepareStatement(sqlServerSql);
                     ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        ddlMap.put(rs.getString("table_name"), rs.getString("ddl"));
                    }
                }
                break;
            default:
                throw new UnsupportedOperationException("不支持的数据库类型: " + dbType);
        }

        return ddlMap;
    }

    private static String buildSQLServerDDLSql(String tableName) {
        return "DECLARE @sql NVARCHAR(MAX); " +
                "SET @sql = ''; " +
                "SELECT @sql = @sql + 'CREATE TABLE [' + t.name + '] (' + CHAR(13) + " +
                "(SELECT STRING_AGG('    [' + c.name + '] ' + ty.name + " +
                "CASE WHEN ty.name IN ('varchar', 'nvarchar', 'char', 'nchar') THEN '(' + CAST(c.max_length AS VARCHAR) + ')' " +
                "WHEN ty.name IN ('decimal', 'numeric') THEN '(' + CAST(c.precision AS VARCHAR) + ',' + CAST(c.scale AS VARCHAR) + ')' " +
                "ELSE '' END + " +
                "CASE WHEN c.is_nullable = 0 THEN ' NOT NULL' ELSE '' END, ',' + CHAR(13)) " +
                "FROM sys.columns c JOIN sys.types ty ON c.user_type_id = ty.user_type_id " +
                "WHERE c.object_id = t.object_id) + CHAR(13) + ');' " +
                "FROM sys.tables t WHERE t.name = ?; " +
                "SELECT @sql AS DDL";
    }

    private static String buildSQLServerAllTablesDDLSql() {
        return "SELECT t.name AS table_name, " +
                "'CREATE TABLE [' + t.name + '] (' + CHAR(13) + " +
                "(SELECT STRING_AGG('    [' + c.name + '] ' + ty.name + " +
                "CASE WHEN ty.name IN ('varchar', 'nvarchar', 'char', 'nchar') THEN '(' + CAST(c.max_length AS VARCHAR) + ')' " +
                "WHEN ty.name IN ('decimal', 'numeric') THEN '(' + CAST(c.precision AS VARCHAR) + ',' + CAST(c.scale AS VARCHAR) + ')' " +
                "ELSE '' END + " +
                "CASE WHEN c.is_nullable = 0 THEN ' NOT NULL' ELSE '' END, ',' + CHAR(13)) " +
                "FROM sys.columns c JOIN sys.types ty ON c.user_type_id = ty.user_type_id " +
                "WHERE c.object_id = t.object_id) + CHAR(13) + ');' AS ddl " +
                "FROM sys.tables t";
    }
}

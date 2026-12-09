package com.sunsheen.hearken.hkbdst.common.db.util;

import java.sql.Connection;
import java.util.List;
import java.util.Map;

/**
 * 数据库工具类统一入口
 * 整合catalog和publish的所有数据库相关功能
 */
public class DatabaseUtil {

    // ==================== 方言工具 ====================

    /**
     * 标识符引号处理
     */
    public static String quoteIdentifier(String identifier, DatabaseType dbType) {
        return DatabaseDialect.quoteIdentifier(identifier, dbType);
    }

    /**
     * 数据类型转换
     */
    public static String convertDataType(String dataType, String dataLength, DatabaseType dbType) {
        return DatabaseDialect.convertDataType(dataType, dataLength, dbType);
    }

    /**
     * 获取Schema
     */
    public static String getSchema(DatabaseType dbType, String username) {
        return DatabaseDialect.getSchema(dbType, username);
    }

    // ==================== 表元数据 ====================

    /**
     * 获取所有表名称列表
     */
    public static List<Map<String, Object>> getTableNames(Connection connection, DatabaseType dbType, String username) throws Exception {
        return TableMetadataUtil.getTableNames(connection, dbType, username);
    }

    /**
     * 获取指定表详情
     */
    public static Map<String, Object> getTableDetail(Connection connection, DatabaseType dbType, String username, String tableName) throws Exception {
        return TableMetadataUtil.getTableDetail(connection, dbType, username, tableName);
    }

    /**
     * 获取多个表详情
     */
    public static List<Map<String, Object>> getTableDetails(Connection connection, DatabaseType dbType, String username, List<String> tableNames) throws Exception {
        return TableMetadataUtil.getTableDetails(connection, dbType, username, tableNames);
    }

    /**
     * 获取所有表详情
     */
    public static List<Map<String, Object>> getAllTableDetails(Connection connection, DatabaseType dbType, String username) throws Exception {
        return TableMetadataUtil.getAllTableDetails(connection, dbType, username);
    }

    // ==================== DDL生成 ====================

    /**
     * 获取单表DDL
     */
    public static String getTableDDL(Connection connection, DatabaseType dbType, String tableName) throws Exception {
        return DDLGenerator.getTableDDL(connection, dbType, tableName);
    }

    /**
     * 获取多表DDL
     */
    public static Map<String, String> getTablesDDL(Connection connection, DatabaseType dbType, List<String> tableNames) throws Exception {
        return DDLGenerator.getTablesDDL(connection, dbType, tableNames);
    }

    /**
     * 获取所有表DDL
     */
    public static Map<String, String> getAllTablesDDL(Connection connection, DatabaseType dbType) throws Exception {
        return DDLGenerator.getAllTablesDDL(connection, dbType);
    }

    // ==================== SQL执行 ====================

    /**
     * 批量执行SQL
     */
    public static void executeBatch(Connection connection, List<String> sqls) throws Exception {
        SqlExecutor.executeBatch(connection, sqls);
    }

    /**
     * 执行单条SQL
     */
    public static void execute(Connection connection, String sql) throws Exception {
        SqlExecutor.execute(connection, sql);
    }

    // ==================== 表操作 ====================

    /**
     * 删除表
     *
     * @param connection 数据库连接
     * @param tableName  表名
     * @param dbType     数据库类型
     * @throws Exception 删除失败时抛出异常
     */
    public static void dropTable(Connection connection, String tableName, DatabaseType dbType) throws Exception {
        // 达梦/Oracle 未加引号创建的标识符为大写，加双引号引用时必须同样大写，否则会报"无效的表或视图名"
        String identifier = (dbType == DatabaseType.DM8 || dbType == DatabaseType.ORACLE)
                ? tableName.toUpperCase()
                : tableName;
        String dropSql = "DROP TABLE " + quoteIdentifier(identifier, dbType);
        execute(connection, dropSql);
    }
}

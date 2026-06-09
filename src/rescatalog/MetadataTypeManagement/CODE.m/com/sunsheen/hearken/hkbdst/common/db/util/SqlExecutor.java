package com.sunsheen.hearken.hkbdst.common.db.util;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQL执行工具类（统一版本）
 * 整合publish的执行功能
 */
public class SqlExecutor {

    /**
     * 批量执行SQL语句
     */
    public static void executeBatch(Connection connection, List<String> sqls) throws SQLException {
        Statement statement = null;
        try {
            statement = connection.createStatement();
            for (String sql : sqls) {
                System.out.println(sql);
                statement.execute(sql);
            }
        } finally {
            if (statement != null) {
                try {
                    statement.close();
                } catch (SQLException e) {
                    // 忽略
                }
            }
        }
    }

    /**
     * 执行单条SQL
     */
    public static void execute(Connection connection, String sql) throws SQLException {
        Statement statement = null;
        try {
            statement = connection.createStatement();
            statement.execute(sql);
        } finally {
            if (statement != null) {
                try {
                    statement.close();
                } catch (SQLException e) {
                    // 忽略
                }
            }
        }
    }

    /**
     * 根据表名查询数据
     *
     * @param connection 数据库连接
     * @param tableName  表名
     * @return 数据列表，每条记录为一个Map（key为列名，value为列值）
     * @throws SQLException 查询失败时抛出异常
     */
    public static List<Map<String, Object>> queryTableData(Connection connection, String tableName) throws SQLException {
        String sql = "SELECT * FROM " + tableName;
        List<Map<String, Object>> resultList = new ArrayList<>();

        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {

            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    String columnName = metaData.getColumnLabel(i);
                    Object value = rs.getObject(i);
                    row.put(columnName, value);
                }
                resultList.add(row);
            }
        }

        return resultList;
    }
}

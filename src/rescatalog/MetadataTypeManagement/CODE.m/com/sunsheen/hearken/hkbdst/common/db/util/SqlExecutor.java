package com.sunsheen.hearken.hkbdst.common.db.util;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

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
}

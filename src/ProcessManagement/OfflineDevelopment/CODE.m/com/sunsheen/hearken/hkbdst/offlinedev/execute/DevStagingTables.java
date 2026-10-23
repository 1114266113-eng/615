package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;

import cn.hutool.crypto.SecureUtil;
import cn.hutool.json.JSONUtil;

/**
 * Staging 物化表工具类（设计 §3.3、§4.3）：
 * 负责 staging 表命名、方言建表、批量写入与销毁。
 */
public final class DevStagingTables {

    private static final Logger logger = LoggerFactory.getLogger(DevStagingTables.class);

    private DevStagingTables() {
    }

    /**
     * 生成 staging 表名：
     * bdst_stg_<hash12>
     * hash12 = sha1(runId + '|' + nodeId + '|' + outputName + '|' + attemptNo) 的前 12 位小写十六进制
     */
    public static String stagingTableName(String runId, String nodeId, String outputName, int attemptNo) {
        String raw = (runId == null ? "" : runId) + "|"
                + (nodeId == null ? "" : nodeId) + "|"
                + (outputName == null ? DevNodeConstants.DEFAULT_OUTPUT_NAME : outputName) + "|"
                + attemptNo;
        String hash12 = SecureUtil.sha1(raw).substring(0, 12).toLowerCase();
        return "bdst_stg_" + hash12;
    }

    /**
     * 表名包含 schema（如配置了 stagingSchema）
     */
    public static String qualifyTableName(String schema, String tableName) {
        if (schema == null || schema.trim().isEmpty()) {
            return tableName;
        }
        return schema.trim() + "." + tableName;
    }

    /**
     * 删除 staging 表（安全检查：只删 bdst_stg_ 开头的表）
     */
    public static void dropStagingTable(Connection conn, String tableName) {
        if (tableName == null || !tableName.contains("bdst_stg_")) {
            logger.warn("拒绝删除非 staging 表：{}", tableName);
            return;
        }
        String sql = "DROP TABLE IF EXISTS " + tableName;
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
            logger.info("已删除 staging 表：{}", tableName);
        } catch (SQLException e) {
            // 某些数据库不支持 DROP TABLE IF EXISTS，降级为普通 DROP
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("DROP TABLE " + tableName);
                logger.info("已删除 staging 表（fallback）：{}", tableName);
            } catch (SQLException ex) {
                logger.warn("删除 staging 表失败（可能已被清理或不存在）：{}，错误：{}", tableName, ex.getMessage());
            }
        }
    }

    /**
     * 判断表是否存在
     */
    public static boolean exists(Connection conn, String tableName) {
        String cleanName = tableName;
        String schema = null;
        if (tableName.contains(".")) {
            int dot = tableName.indexOf('.');
            schema = tableName.substring(0, dot);
            cleanName = tableName.substring(dot + 1);
        }
        try {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(null, schema, cleanName, new String[] { "TABLE" })) {
                if (rs.next()) {
                    return true;
                }
            }
            // 达梦/Oracle 默认大写
            try (ResultSet rs = meta.getTables(null, schema == null ? null : schema.toUpperCase(),
                    cleanName.toUpperCase(), new String[] { "TABLE" })) {
                if (rs.next()) {
                    return true;
                }
            }
            // MySQL 某些配置下大小写敏感或全小写
            try (ResultSet rs = meta.getTables(null, schema == null ? null : schema.toLowerCase(),
                    cleanName.toLowerCase(), new String[] { "TABLE" })) {
                if (rs.next()) {
                    return true;
                }
            }
        } catch (SQLException ignored) {
        }
        return false;
    }

    /**
     * 抽取列元数据
     */
    public static List<ColumnMeta> extractColumns(ResultSetMetaData metaData) throws SQLException {
        int count = metaData.getColumnCount();
        List<ColumnMeta> columns = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i = 1; i <= count; i++) {
            String name = metaData.getColumnLabel(i);
            if (name == null || name.trim().isEmpty()) {
                name = metaData.getColumnName(i);
            }
            // 重名列自动加序号归一（避免下游引用歧义）
            String finalName = name;
            int seq = 2;
            while (seen.contains(finalName.toLowerCase())) {
                finalName = name + "_" + seq++;
            }
            seen.add(finalName.toLowerCase());

            int jdbcType = metaData.getColumnType(i);
            String typeName = metaData.getColumnTypeName(i);
            columns.add(new ColumnMeta(finalName, typeName, jdbcType));
        }
        return columns;
    }

    /**
     * 创建 staging 表并返回 DDL
     */
    public static void createStagingTable(Connection conn, String fullTableName, List<ColumnMeta> columns) throws SQLException {
        dropStagingTable(conn, fullTableName);

        StringBuilder sb = new StringBuilder();
        sb.append("CREATE TABLE ").append(fullTableName).append(" (");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            ColumnMeta col = columns.get(i);
            DevReferenceParser.validateIdentifier(col.getName());
            sb.append(col.getName()).append(" ").append(mapDataType(col.getJdbcType()));
        }
        sb.append(")");

        String ddl = sb.toString();
        logger.debug("创建 staging 表 DDL: {}", ddl);
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(ddl);
        }
    }

    /**
     * 将 JDBC 类型映射为兼容 DM8/MySQL/Hive 的建表类型
     */
    private static String mapDataType(int jdbcType) {
        switch (jdbcType) {
            case Types.BIT:
            case Types.BOOLEAN:
            case Types.TINYINT:
            case Types.SMALLINT:
            case Types.INTEGER:
                return "INT";
            case Types.BIGINT:
                return "BIGINT";
            case Types.FLOAT:
            case Types.REAL:
            case Types.DOUBLE:
            case Types.NUMERIC:
            case Types.DECIMAL:
                return "DECIMAL(28, 6)";
            case Types.DATE:
                return "DATE";
            case Types.TIME:
            case Types.TIMESTAMP:
                return "DATETIME";
            case Types.CHAR:
                return "VARCHAR(256)";
            case Types.VARCHAR:
            case Types.LONGVARCHAR:
            default:
                return "VARCHAR(4000)";
        }
    }

    /**
     * 写入 staging 表，返回实际写入行数
     */
    public static long writeStagingTable(Connection conn, String fullTableName, List<ColumnMeta> columns,
                                        List<Map<String, Object>> bufferedRows, ResultSet remainingResultSet) throws SQLException {
        StringBuilder insertSql = new StringBuilder();
        insertSql.append("INSERT INTO ").append(fullTableName).append(" (");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) insertSql.append(", ");
            insertSql.append(columns.get(i).getName());
        }
        insertSql.append(") VALUES (");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) insertSql.append(", ");
            insertSql.append("?");
        }
        insertSql.append(")");

        long rowCount = 0;
        int batchSize = DevNodeConstants.SYNC_BATCH_SIZE;
        try (PreparedStatement ps = conn.prepareStatement(insertSql.toString())) {
            int pending = 0;
            // 1. 写入已在内存中缓冲的行
            if (bufferedRows != null && !bufferedRows.isEmpty()) {
                for (Map<String, Object> row : bufferedRows) {
                    for (int i = 0; i < columns.size(); i++) {
                        ps.setObject(i + 1, row.get(columns.get(i).getName()));
                    }
                    ps.addBatch();
                    pending++;
                    rowCount++;
                    if (pending >= batchSize) {
                        ps.executeBatch();
                        pending = 0;
                    }
                }
            }

            // 2. 写入剩余 ResultSet 中的行
            if (remainingResultSet != null) {
                while (remainingResultSet.next()) {
                    for (int i = 0; i < columns.size(); i++) {
                        ps.setObject(i + 1, remainingResultSet.getObject(i + 1));
                    }
                    ps.addBatch();
                    pending++;
                    rowCount++;
                    if (pending >= batchSize) {
                        ps.executeBatch();
                        pending = 0;
                    }
                }
            }

            if (pending > 0) {
                ps.executeBatch();
            }
        }
        return rowCount;
    }

    /**
     * 统计 staging 表行数
     */
    public static long countRows(Connection conn, String fullTableName) {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + fullTableName)) {
            if (rs.next()) {
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            logger.warn("统计 staging 表行数失败: {}，错误: {}", fullTableName, e.getMessage());
        }
        return -1L;
    }

    /**
     * 列元信息
     */
    public static class ColumnMeta {
        private String name;
        private String type;
        private int jdbcType;

        public ColumnMeta() {
        }

        public ColumnMeta(String name, String type, int jdbcType) {
            this.name = name;
            this.type = type;
            this.jdbcType = jdbcType;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public int getJdbcType() {
            return jdbcType;
        }

        public void setJdbcType(int jdbcType) {
            this.jdbcType = jdbcType;
        }
    }
}

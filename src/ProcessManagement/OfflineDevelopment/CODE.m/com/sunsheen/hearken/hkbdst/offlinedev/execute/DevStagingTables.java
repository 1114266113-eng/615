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

import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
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
     * hash12 = sha1(runId|nodeId|outputName|executionToken|attemptNo) 的前 12 位小写十六进制
     *
     * <p>必须带上 {@code executionToken}：同一 run 内重跑单节点时 attemptNo 会从 0 重来，
     * 只用 attemptNo 会与上一次尝试得到同名表，旧执行体（超时后才回来）就会写进新表。
     */
    public static String stagingTableName(String runId, String nodeId, String outputName,
                                          String executionToken, int attemptNo) {
        String raw = (runId == null ? "" : runId) + "|"
                + (nodeId == null ? "" : nodeId) + "|"
                + (outputName == null ? DevNodeConstants.DEFAULT_OUTPUT_NAME : outputName) + "|"
                + (executionToken == null ? "" : executionToken) + "|"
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
            String label = metaData.getColumnLabel(i);
            if (label == null || label.trim().isEmpty()) {
                label = metaData.getColumnName(i);
            }
            String name = safeColumnName(label, i);
            // 重名列自动加序号归一（避免下游引用歧义）
            String finalName = name;
            int seq = 2;
            while (seen.contains(finalName.toLowerCase())) {
                finalName = name + "_" + seq++;
            }
            seen.add(finalName.toLowerCase());

            int jdbcType = metaData.getColumnType(i);
            String typeName = metaData.getColumnTypeName(i);
            int length = metaData.getPrecision(i);
            if (length <= 0) {
                // 部分驱动（Hive / 视图列）不给 precision，用展示宽度兜底
                length = metaData.getColumnDisplaySize(i);
            }
            columns.add(new ColumnMeta(finalName, typeName, jdbcType, length, metaData.getScale(i)));
        }
        return columns;
    }

    /**
     * 结果集列名 → 合法标识符。
     *
     * <p>{@code SELECT COUNT(*)} / {@code SUM(amount)} 不给别名时，列名是表达式而不是标识符，
     * 直接当成建表列名会失败（也不可能被下游引用）。这里按白名单归一：非法字符换成下划线、
     * 数字开头补 {@code c_} 前缀、超长截断，而不是抛错——查询能跑通就不该因列名写法判节点失败。
     */
    private static String safeColumnName(String label, int index) {
        String text = label == null ? "" : label.trim();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            boolean allowed = (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z')
                    || (ch >= '0' && ch <= '9') || ch == '_';
            sb.append(allowed ? ch : '_');
        }
        String name = sb.toString();
        if (name.isEmpty()) {
            return "col_" + index;
        }
        char first = name.charAt(0);
        if (!((first >= 'a' && first <= 'z') || (first >= 'A' && first <= 'Z') || first == '_')) {
            name = "c_" + name;
        }
        return name.length() > 60 ? name.substring(0, 60) : name;
    }

    /**
     * 创建 staging 表并返回 DDL
     */
    public static void createStagingTable(Connection conn, String fullTableName, List<ColumnMeta> columns) throws SQLException {
        dropStagingTable(conn, fullTableName);

        DatabaseType dbType = SyncTableCreator.resolveDatabaseType(conn);
        StringBuilder sb = new StringBuilder();
        sb.append("CREATE TABLE ").append(fullTableName).append(" (");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            ColumnMeta col = columns.get(i);
            DevReferenceParser.validateIdentifier(col.getName());
            sb.append(col.getName()).append(" ").append(mapDataType(col, dbType));
        }
        sb.append(")");

        String ddl = sb.toString();
        logger.debug("创建 staging 表 DDL: {}", ddl);
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(ddl);
        }
    }

    /**
     * 将列类型映射为目标库的 DDL 类型。
     *
     * <p>直接复用数据同步建表的方言映射（{@link SyncTableCreator}）：源库与 staging 所在库
     * 可能不是同一种数据库（DM / MySQL / Hive），按方言落类型名才不会建表失败
     * （例如 Hive 没有 {@code DATETIME}，精度/小数位也必须保留）。
     */
    private static String mapDataType(ColumnMeta col, DatabaseType dbType) {
        int length = col.getLength() == null ? 0 : col.getLength();
        int scale = col.getScale() == null ? 0 : col.getScale();
        return SyncTableCreator.toTargetType(col.getJdbcType(), length, scale, dbType);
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
        /** 字符长度 / 数值精度（旧记录可能没有，用 null 表示未知） */
        private Integer length;
        /** 小数位（旧记录可能没有） */
        private Integer scale;

        public ColumnMeta() {
        }

        public ColumnMeta(String name, String type, int jdbcType) {
            this(name, type, jdbcType, null, null);
        }

        public ColumnMeta(String name, String type, int jdbcType, Integer length, Integer scale) {
            this.name = name;
            this.type = type;
            this.jdbcType = jdbcType;
            this.length = length;
            this.scale = scale;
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

        public Integer getLength() {
            return length;
        }

        public void setLength(Integer length) {
            this.length = length;
        }

        public Integer getScale() {
            return scale;
        }

        public void setScale(Integer scale) {
            this.scale = scale;
        }
    }
}

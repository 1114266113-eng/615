package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;

/**
 * 数据同步的「目标表不存在时自动建表」辅助类（{@code SyncNodeExecutor} 专用）。
 *
 * <p>数据同步节点允许把目标表名直接手输成一张还不存在的表：执行时先按字段映射建出目标表，
 * 再把数据导入进去。建表口径：
 * <ul>
 *   <li>列名取字段映射的<b>目标字段</b>（留空时页面上已按同名补齐），列顺序与映射一致；</li>
 *   <li>列类型取字段映射中<b>对应源字段</b>的字段类型：用 {@code SELECT ... WHERE 1=0} 从源库
 *       读 JDBC 元数据（类型 + 长度 / 精度），再按目标库方言落成目标端类型。
 *       源库与目标库可能不是同一种数据库，直接照搬源端类型名会建表失败，所以统一走
 *       {@link DatabaseDialect#convertDataType} 的方言映射；</li>
 *   <li>只建普通列，不追加主键 / 非空约束：同步写入不提供平台主键列，加了约束反而会整批失败；</li>
 *   <li>表名 / 字段名沿用执行器与 {@code DevSyncSpec} 的白名单校验，拼进 DDL 前已确保安全。</li>
 * </ul>
 *
 * <p>{@code schema.table} 形式的表名按原样建表（各库由当前连接的默认 schema 决定），
 * 与执行器里 {@code INSERT INTO <table>} 的口径保持一致。
 */
final class SyncTableCreator {

    /** 字符列长度无法从元数据取到时的兜底长度 */
    private static final int DEFAULT_VARCHAR_LENGTH = 255;

    private SyncTableCreator() {
    }

    /**
     * 目标表是否已存在。
     *
     * <p>用 {@code SELECT * FROM <table> WHERE 1=0} 探一次：只取元数据、不扫数据，
     * 各家方言都支持，也不用区分 MySQL 的 catalog / Oracle 的 schema。
     * 查询失败（表不存在 / 无权限 / 连接异常）一律按「不存在」处理，
     * 由调用方建表；建表失败时会再确认一次，避免把并发建表误判成失败。
     */
    static boolean exists(Connection connection, String table) {
        try (Statement statement = connection.createStatement()) {
            statement.executeQuery("SELECT * FROM " + table + " WHERE 1=0").close();
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * 按字段映射建目标表。
     *
     * @param targetConnection 目标库连接
     * @param targetTable      目标表名
     * @param targetColumns    目标字段名（与 sourceColumns 一一对应）
     * @param sourceConnection 源库连接（读字段类型用）
     * @param sourceTable      源表名
     * @param sourceColumns    源字段名（与 targetColumns 一一对应）
     * @return 实际执行的建表 DDL（写进节点日志，便于排查）
     */
    static String create(Connection targetConnection, String targetTable, List<String> targetColumns,
                         Connection sourceConnection, String sourceTable, List<String> sourceColumns)
            throws SQLException {
        if (targetColumns.isEmpty() || targetColumns.size() != sourceColumns.size()) {
            throw new SQLException("字段映射为空或源 / 目标字段数量不一致，无法自动建表");
        }
        List<String> columnTypes = readSourceTypes(sourceConnection, sourceTable, sourceColumns, targetConnection);

        StringBuilder ddl = new StringBuilder("CREATE TABLE ").append(targetTable).append(" (");
        for (int index = 0; index < targetColumns.size(); index++) {
            if (index > 0) {
                ddl.append(", ");
            }
            ddl.append(targetColumns.get(index)).append(' ').append(columnTypes.get(index));
        }
        ddl.append(')');

        try (Statement statement = targetConnection.createStatement()) {
            statement.execute(ddl.toString());
        }
        return ddl.toString();
    }

    /**
     * 读源字段类型并转换成目标库类型（顺序与 sourceColumns 一致）。
     *
     * <p>{@code WHERE 1=0} 只取结果集元数据：不会真正搬运数据，对源表也只是一次轻量查询。
     */
    private static List<String> readSourceTypes(Connection sourceConnection, String sourceTable,
                                                List<String> sourceColumns, Connection targetConnection)
            throws SQLException {
        DatabaseType targetType = resolveDatabaseType(targetConnection);
        String sql = "SELECT " + String.join(", ", sourceColumns) + " FROM " + sourceTable + " WHERE 1=0";
        List<String> types = new ArrayList<>();
        try (Statement statement = sourceConnection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            ResultSetMetaData meta = resultSet.getMetaData();
            for (int index = 1; index <= meta.getColumnCount(); index++) {
                types.add(toTargetType(meta, index, targetType));
            }
        }
        if (types.size() != sourceColumns.size()) {
            throw new SQLException("读取源表[" + sourceTable + "]字段类型数量不一致（"
                    + types.size() + " / " + sourceColumns.size() + "），无法自动建表");
        }
        return types;
    }

    /** 源端 JDBC 类型 → 目标库 DDL 类型（沿用源字段的类型语义，按目标方言落类型名） */
    private static String toTargetType(ResultSetMetaData meta, int index, DatabaseType dbType)
            throws SQLException {
        int length = meta.getPrecision(index);
        if (length <= 0) {
            // 部分驱动（如 Hive / 视图列）不给 precision，用展示宽度兜底
            length = meta.getColumnDisplaySize(index);
        }
        return toTargetType(meta.getColumnType(index), length, meta.getScale(index), dbType);
    }

    /**
     * 源端 JDBC 类型 + 长度/精度 → 目标库 DDL 类型。
     *
     * <p>数据同步的自动建表与离线开发 staging 物化（{@code DevStagingTables}）共用这一套口径，
     * 避免两处各写一套类型映射（Hive 没有 DATETIME、DM 的 VARCHAR 上限等都只在该处维护）。
     */
    static String toTargetType(int jdbcType, int length, int scale, DatabaseType dbType) {
        switch (jdbcType) {
            case Types.CHAR:
            case Types.NCHAR:
            case Types.VARCHAR:
            case Types.NVARCHAR:
                if (length <= 0) {
                    return DatabaseDialect.convertDataType("varchar", String.valueOf(DEFAULT_VARCHAR_LENGTH), dbType);
                }
                if (length > varcharLimit(dbType)) {
                    // 超出目标库 VARCHAR 上限：退化成大文本列，避免建表直接报长度非法
                    return DatabaseDialect.convertDataType("text", null, dbType);
                }
                return DatabaseDialect.convertDataType("varchar", String.valueOf(length), dbType);
            case Types.LONGVARCHAR:
            case Types.LONGNVARCHAR:
            case Types.CLOB:
            case Types.NCLOB:
                return DatabaseDialect.convertDataType("text", null, dbType);
            case Types.BINARY:
            case Types.VARBINARY:
            case Types.LONGVARBINARY:
            case Types.BLOB:
                return DatabaseDialect.convertDataType("blob", null, dbType);
            case Types.TINYINT:
            case Types.SMALLINT:
            case Types.INTEGER:
                return DatabaseDialect.convertDataType("int", null, dbType);
            case Types.BIGINT:
                return DatabaseDialect.convertDataType("bigint", null, dbType);
            case Types.NUMERIC:
            case Types.DECIMAL:
                return DatabaseDialect.convertDataType("decimal", decimalLength(dbType, length, scale), dbType);
            case Types.REAL:
            case Types.FLOAT:
            case Types.DOUBLE:
                return DatabaseDialect.convertDataType("double", null, dbType);
            case Types.BIT:
            case Types.BOOLEAN:
                return DatabaseDialect.convertDataType("boolean", null, dbType);
            case Types.DATE:
                return DatabaseDialect.convertDataType("date", null, dbType);
            case Types.TIME:
            case Types.TIME_WITH_TIMEZONE:
                return DatabaseDialect.convertDataType("time", null, dbType);
            case Types.TIMESTAMP:
            case Types.TIMESTAMP_WITH_TIMEZONE:
                return DatabaseDialect.convertDataType("timestamp", null, dbType);
            default:
                // 未识别的类型（JSON / 数组 / 自定义类型等）按字符列兜底，保证建表可执行
                int fallback = length > 0 && length <= varcharLimit(dbType) ? length : DEFAULT_VARCHAR_LENGTH;
                return DatabaseDialect.convertDataType("varchar", String.valueOf(fallback), dbType);
        }
    }

    /** 目标库单个字符列允许的最大长度（超出改用大文本列） */
    private static int varcharLimit(DatabaseType dbType) {
        switch (dbType) {
            case ORACLE:
            case DM8:
            case SQLSERVER:
                return 4000;
            case MYSQL:
                // utf8mb4 下单列 VARCHAR 最多 16383 个字符，超出改用 TEXT
                return 16383;
            default:
                return 10485760;
        }
    }

    /** 小数精度 / 小数位按目标库的有效范围钳制（Oracle 系列 NUMBER 精度上限 38） */
    private static String decimalLength(DatabaseType dbType, int precision, int scale) {
        int maxPrecision = dbType == DatabaseType.MYSQL ? 65 : 38;
        int safePrecision = precision <= 0 ? 10 : Math.min(precision, maxPrecision);
        int safeScale = Math.max(scale, 0);
        if (safeScale > safePrecision) {
            safeScale = safePrecision;
        }
        return safePrecision + "," + safeScale;
    }

    /**
     * 识别目标库类型：优先按 JDBC 产品名（达梦驱动返回 "DM DBMS"），
     * 识别失败时由 {@link DatabaseType#fromType} 兜底为 MySQL 口径。
     */
    static DatabaseType resolveDatabaseType(Connection connection) {
        try {
            return DatabaseType.fromType(connection.getMetaData().getDatabaseProductName());
        } catch (SQLException e) {
            return DatabaseType.MYSQL;
        }
    }
}

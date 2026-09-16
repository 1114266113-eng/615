package com.sunsheen.hearken.hkbdst.gather.incremental;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 增量方言抽象基类：承载五库公共逻辑，子类只需给出「标识符引用」「源表字段元数据 dataId」
 * 与「是否需要服务端游标（autoCommit=false）」，避免五个实现重复。
 */
public abstract class AbstractIncrementalDialect implements IncrementalDialect {

    /** 服务端游标的默认 fetchSize（Oracle/PostgreSQL/达梦/人大金仓） */
    protected static final int DEFAULT_FETCH_SIZE = 1000;

    @Override
    public String buildWhere(String quotedField) {
        return quotedField + " > ?";
    }

    @Override
    public void bindWatermark(PreparedStatement ps, int index, String value, String fieldType) throws SQLException {
        if (isNumeric(fieldType)) {
            try {
                ps.setBigDecimal(index, new BigDecimal(value));
                return;
            } catch (NumberFormatException ignore) {
                // 水位值与声明类型不一致时退回字符串绑定，交由数据库隐式转换
            }
        }
        ps.setString(index, value);
    }

    @Override
    public void configureStreaming(Connection conn, PreparedStatement ps, String databaseType) throws SQLException {
        if (requireAutoCommitOff() && conn.getAutoCommit()) {
            // PostgreSQL / 达梦 / 人大金仓：只有关闭自动提交才会走服务端游标，否则 fetchSize 被忽略、结果集全量入内存
            conn.setAutoCommit(false);
        }
        ps.setFetchSize(fetchSize());
    }

    @Override
    public void releaseStreaming(Connection conn) throws SQLException {
        if (requireAutoCommitOff() && conn != null && !conn.getAutoCommit()) {
            conn.setAutoCommit(true);
        }
    }

    @Override
    public String resolveSourceSchema(IDataPort queryPort, Map<String, Object> connectInfo,
                                      String table, String connectId) {
        // 默认只有一个候选（MySQL / Oracle / 达梦）：直接取 db_schema，不做探测，避免多一次元数据查询；
        // PG 系由 PostgreSqlIncrementalDialect 覆盖为按候选逐个探测
        return str(connectInfo.get("db_schema"));
    }

    @Override
    public Set<String> loadSourceColumns(IDataPort queryPort, Map<String, Object> connectInfo,
                                         String table, String connectId, String schema) {
        if (str(schema).isEmpty()) {
            return new HashSet<>();
        }
        return loadColumns(queryPort, connectInfo, table, connectId, schema);
    }

    /** 读取指定 schema 下的源表字段（统一小写）；PG 系探测候选 schema 时复用 */
    protected Set<String> loadColumns(IDataPort queryPort, Map<String, Object> connectInfo,
                                      String table, String connectId, String schemaParam) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", columnsDataId());
        param.put("persistenceUnit", connectId);
        param.put("tableName", table);
        param.put("dbSchema", schemaParam);
        fillColumnParams(param, connectInfo, table, connectId);

        List<Map<String, Object>> rows = (List<Map<String, Object>>) queryPort.run(param);
        Set<String> columns = new HashSet<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String name = str(row.get("COLUMN_NAME"));
                if (!name.isEmpty()) {
                    columns.add(name.toLowerCase());
                }
            }
        }
        return columns;
    }

    /**
     * 源表字段查询用的 schema（命名空间）候选，默认取 {@code db_schema}。
     * PG 系（PostgreSQL / 人大金仓）需覆盖：那里 {@code db_schema} 是库名，schema 应取
     * {@code db_public} → {@code public} → {@code db_schema} 依次尝试。
     */
    protected List<String> schemaCandidates(Map<String, Object> connectInfo) {
        return Collections.singletonList(str(connectInfo.get("db_schema")));
    }

    /** 源表字段元数据查询的 dataId（selectTableColumns.*） */
    protected abstract String columnsDataId();

    /** 子类按需补齐元数据查询参数（如 Oracle / 达梦 需要 owner） */
    protected void fillColumnParams(Map<String, Object> param, Map<String, Object> connectInfo,
                                    String table, String connectId) {
        // 默认无额外参数
    }

    /** 服务端游标 fetchSize，子类可按库调整 */
    protected int fetchSize() {
        return DEFAULT_FETCH_SIZE;
    }

    /** 是否需要关闭自动提交才走服务端游标 */
    protected boolean requireAutoCommitOff() {
        return false;
    }

    /** 增量字段类型是否为数值型（数值型水位转 BigDecimal 绑定，避免隐式转换失败） */
    protected static boolean isNumeric(String fieldType) {
        if (fieldType == null) {
            return false;
        }
        String type = fieldType.toLowerCase();
        return type.contains("int") || type.contains("decimal") || type.contains("numeric")
                || type.contains("number") || type.contains("float") || type.contains("double")
                || type.contains("real") || type.contains("money") || type.contains("serial");
    }

    protected static String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
